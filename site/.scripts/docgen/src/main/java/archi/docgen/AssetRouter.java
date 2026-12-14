package archi.docgen;

import org.eclipse.rdf4j.model.IRI;
import org.eclipse.rdf4j.model.impl.SimpleValueFactory;
import org.eclipse.rdf4j.repository.RepositoryConnection;

import java.nio.file.Path;
import java.util.*;
import java.util.logging.Logger;

public class AssetRouter {

    private static final Logger LOG = Logger.getLogger(AssetRouter.class.getName());
    private static final SimpleValueFactory VF = SimpleValueFactory.getInstance();

    private static final String ARCH = "https://meta.linked.archi/core#";
    private static final String ARCH_VIS = "https://meta.linked.archi/core-vis#";
    private static final String SH = "http://www.w3.org/ns/shacl#";
    private static final String SKOS = "http://www.w3.org/2004/02/skos/core#";
    private static final String OWL = "http://www.w3.org/2002/07/owl#";
    private static final String RDFS = "http://www.w3.org/2000/01/rdf-schema#";

    private final boolean filenameFallbackEnabled;

    public AssetRouter(boolean filenameFallbackEnabled) {
        this.filenameFallbackEnabled = filenameFallbackEnabled;
    }

    /**
     * Classify all loaded TTL files by asset type.
     * @param conn Repository connection with all TTL files loaded into named graphs
     * @param graphMap Map of file path → graph IRI
     * @return Map of file path → asset type
     */
    public Map<Path, AssetType> classifyAll(RepositoryConnection conn, Map<Path, IRI> graphMap) {
        // Step 1: Metamodel-driven detection
        Map<String, AssetType> metamodelMap = buildMetamodelMap(conn);

        Map<Path, AssetType> result = new LinkedHashMap<>();
        NamespaceResolver nsResolver = new NamespaceResolver();

        for (var entry : graphMap.entrySet()) {
            Path filePath = entry.getKey();
            IRI graphIRI = entry.getValue();

            AssetType type = AssetType.UNKNOWN;

            // Relationship tables first: a manifest lists them under arch:formalRules, with the shapes, and
            // their content is an owl:Ontology (they declare the permits… properties they use), so neither
            // of the rules below tells them apart. They are lookups, documented as tables.
            if (isRelationshipTables(filePath)) {
                type = AssetType.RELATIONSHIP_TABLES;
            }

            // Priority 1: Metamodel-driven
            if (type == AssetType.UNKNOWN) {
                Optional<String> ns = nsResolver.resolve(conn, graphIRI);
                if (ns.isPresent()) {
                    String nsUri = normalizeNs(ns.get());
                    if (metamodelMap.containsKey(nsUri)) {
                        type = metamodelMap.get(nsUri);
                    }
                }
            }

            // Priority 2: Content-based
            if (type == AssetType.UNKNOWN) {
                type = detectByContent(conn, graphIRI);
            }

            // Priority 3: Explicit declaration
            if (type == AssetType.UNKNOWN) {
                type = detectByExplicitDeclaration(conn, graphIRI);
            }

            // Priority 4: Filename fallback
            if (type == AssetType.UNKNOWN && filenameFallbackEnabled) {
                type = detectByFilename(filePath);
            }

            if (type == AssetType.UNKNOWN) {
                LOG.warning("Could not classify: " + filePath + " — skipping.");
            } else {
                LOG.info("Classified " + filePath.getFileName() + " as " + type.getLabel());
            }

            result.put(filePath, type);
        }
        return result;
    }

    private Map<String, AssetType> buildMetamodelMap(RepositoryConnection conn) {
        Map<String, AssetType> map = new HashMap<>();
        String query = "SELECT ?property ?target WHERE { "
                + "?metamodel a <" + ARCH + "Metamodel> . "
                + "?metamodel ?property ?target . "
                + "VALUES ?property { "
                + "  <" + ARCH + "modelConcepts> "
                + "  <" + ARCH + "formalRules> "
                + "  <" + ARCH + "derivationRules> "
                + "  <" + ARCH + "conceptClassification> "
                + "  <" + ARCH + "architectureViewpoints> "
                + "  <" + ARCH + "hasDeliverableTemplate> "
                + "  <" + ARCH + "hasQuestionSet> "
                + "  <" + ARCH + "referenceData> "
                + "  <" + ARCH + "referenceModels> "
                + "  <" + ARCH + "presentationContextScheme> "
                + "  <" + ARCH + "viewpointLibrary> "
                + "  <" + ARCH + "architectureViewpointsRestrictions> "
                + "  <" + ARCH + "notationSet> "
                + "} }";

        try (var result = conn.prepareTupleQuery(query).evaluate()) {
            while (result.hasNext()) {
                var bs = result.next();
                String prop = bs.getValue("property").stringValue();
                String target = bs.getValue("target").stringValue();
                String targetNs = normalizeNs(target);

                AssetType assetType = switch (prop) {
                    case ARCH + "modelConcepts" -> AssetType.OWL_ONTOLOGY;
                    case ARCH + "formalRules" -> AssetType.SHACL_SHAPES;
                    case ARCH + "derivationRules" -> AssetType.SHACL_DERIVATION_RULES;
                    case ARCH + "conceptClassification" -> AssetType.SKOS_TAXONOMY;
                    case ARCH + "architectureViewpoints" -> AssetType.VIEWPOINT_DEFINITIONS;
                    case ARCH + "hasDeliverableTemplate" -> AssetType.DELIVERABLE_TEMPLATES;
                    case ARCH + "hasQuestionSet" -> AssetType.QUESTION_SET;
                    case ARCH + "referenceData" -> AssetType.REFERENCE_DATA;
                    case ARCH + "referenceModels" -> AssetType.REFERENCE_DATA;
                    case ARCH + "presentationContextScheme" -> AssetType.PRESENTATION_CONTEXTS;
                    case ARCH + "viewpointLibrary" -> AssetType.SKOS_TAXONOMY;
                    case ARCH + "architectureViewpointsRestrictions" -> AssetType.SHACL_SHAPES;
                    case ARCH + "notationSet" -> AssetType.VISUAL_NOTATION;
                    default -> AssetType.UNKNOWN;
                };

                if (assetType != AssetType.UNKNOWN) {
                    map.put(targetNs, assetType);
                }
            }
        }
        LOG.info("Metamodel-driven detection found " + map.size() + " namespace mappings.");
        return map;
    }

    private AssetType detectByContent(RepositoryConnection conn, IRI graphIRI) {
        String g = graphIRI.stringValue();

        // Check for arch:Metamodel first (most specific)
        if (ask(conn, "ASK { GRAPH <" + g + "> { ?s a <" + ARCH + "Metamodel> } }")) {
            return AssetType.METAMODEL_MANIFEST;
        }
        // Check for arch:QuestionSet — a set of model questions (instance data, not an ontology)
        if (ask(conn, "ASK { GRAPH <" + g + "> { ?s a <" + ARCH + "QuestionSet> } }")) {
            return AssetType.QUESTION_SET;
        }
        // Check for arch:Model — instance model
        if (ask(conn, "ASK { GRAPH <" + g + "> { ?s a <" + ARCH + "Model> } }")) {
            return AssetType.MODEL;
        }
        // Check for arch:DeliverableTemplate
        if (ask(conn, "ASK { GRAPH <" + g + "> { ?s a <" + ARCH + "DeliverableTemplate> } }")) {
            return AssetType.DELIVERABLE_TEMPLATES;
        }
        // An OWL ontology — owl:Ontology with classes or properties — stays one when it also holds
        // individuals the checks below look for: the core's question stages (a skos:ConceptScheme), an
        // extension's own viewpoints. Shapes files declare owl:Ontology too; their shapes tell them apart.
        if (ask(conn, "ASK { GRAPH <" + g + "> { ?o a <" + OWL + "Ontology> . "
                + "{ ?c a <" + OWL + "Class> } UNION { ?c a <" + OWL + "ObjectProperty> } UNION { ?c a <" + OWL + "DatatypeProperty> } } }")
                && !ask(conn, "ASK { GRAPH <" + g + "> { { ?s a <" + SH + "NodeShape> } UNION { ?s a <" + SH + "PropertyShape> } } }")) {
            return AssetType.OWL_ONTOLOGY;
        }
        // Check for arch:Viewpoint
        if (ask(conn, "ASK { GRAPH <" + g + "> { ?s a <" + ARCH + "Viewpoint> } }")) {
            return AssetType.VIEWPOINT_DEFINITIONS;
        }
        // Check for arch-vis:NotationSet → Visual Notation
        if (ask(conn, "ASK { GRAPH <" + g + "> { ?s a <" + ARCH_VIS + "NotationSet> } }")) {
            return AssetType.VISUAL_NOTATION;
        }
        // Check for sh:NodeShape or sh:PropertyShape → SHACL
        if (ask(conn, "ASK { GRAPH <" + g + "> { { ?s a <" + SH + "NodeShape> } UNION { ?s a <" + SH + "PropertyShape> } } }")) {
            return AssetType.SHACL_SHAPES;
        }
        // Check for skos:ConceptScheme → SKOS taxonomy
        if (ask(conn, "ASK { GRAPH <" + g + "> { ?s a <" + SKOS + "ConceptScheme> } }")) {
            return AssetType.SKOS_TAXONOMY;
        }
        // Check for owl:Ontology declaration → OWL ontology
        // This is the standard way to identify an OWL ontology file
        if (ask(conn, "ASK { GRAPH <" + g + "> { ?s a <" + OWL + "Ontology> } }")) {
            return AssetType.OWL_ONTOLOGY;
        }
        return AssetType.UNKNOWN;
    }

    private AssetType detectByExplicitDeclaration(RepositoryConnection conn, IRI graphIRI) {
        String query = "SELECT ?type WHERE { GRAPH <" + graphIRI + "> { ?s <" + ARCH + "assetType> ?type } } LIMIT 1";
        try (var result = conn.prepareTupleQuery(query).evaluate()) {
            if (result.hasNext()) {
                String typeStr = result.next().getValue("type").stringValue();
                return parseAssetType(typeStr);
            }
        }
        return AssetType.UNKNOWN;
    }

    private static boolean isRelationshipTables(Path filePath) {
        return filePath.getFileName().toString().toLowerCase().endsWith("-relationship-tables.ttl");
    }

    private AssetType detectByFilename(Path filePath) {
        String name = filePath.getFileName().toString().toLowerCase();
        if (name.endsWith("-shapes.ttl") || name.endsWith("-shacl.ttl")) return AssetType.SHACL_SHAPES;
        if (name.endsWith("-tax.ttl")) return AssetType.SKOS_TAXONOMY;
        if (name.endsWith("-onto.ttl")) return AssetType.OWL_ONTOLOGY;
        if (name.endsWith("-metamodel.ttl")) return AssetType.METAMODEL_MANIFEST;
        if (name.endsWith("-viewpoints.ttl")) return AssetType.VIEWPOINT_DEFINITIONS;
        if (name.endsWith("-deliverable-templates.ttl")) return AssetType.DELIVERABLE_TEMPLATES;
        if (name.endsWith("-questions.ttl")) return AssetType.QUESTION_SET;
        if (name.endsWith("-reference-data.ttl")) return AssetType.REFERENCE_DATA;
        if (name.endsWith("-presentation-contexts.ttl")) return AssetType.PRESENTATION_CONTEXTS;
        if (name.endsWith("-derivation-rules.ttl")) return AssetType.SHACL_DERIVATION_RULES;
        if (name.endsWith("-notation.ttl")) return AssetType.VISUAL_NOTATION;
        if (name.endsWith("-model.ttl")) return AssetType.MODEL;
        return AssetType.UNKNOWN;
    }

    private boolean ask(RepositoryConnection conn, String query) {
        try {
            return conn.prepareBooleanQuery(query).evaluate();
        } catch (Exception e) {
            return false;
        }
    }

    private AssetType parseAssetType(String typeStr) {
        String lower = typeStr.toLowerCase();
        if (lower.contains("ontology") || lower.contains("owl")) return AssetType.OWL_ONTOLOGY;
        if (lower.contains("shacl") || lower.contains("shape")) return AssetType.SHACL_SHAPES;
        if (lower.contains("taxonomy") || lower.contains("skos")) return AssetType.SKOS_TAXONOMY;
        if (lower.contains("viewpoint")) return AssetType.VIEWPOINT_DEFINITIONS;
        if (lower.contains("metamodel")) return AssetType.METAMODEL_MANIFEST;
        if (lower.contains("template") || lower.contains("deliverable")) return AssetType.DELIVERABLE_TEMPLATES;
        if (lower.contains("question")) return AssetType.QUESTION_SET;
        if (lower.contains("reference")) return AssetType.REFERENCE_DATA;
        if (lower.contains("presentation")) return AssetType.PRESENTATION_CONTEXTS;
        if (lower.contains("derivation")) return AssetType.SHACL_DERIVATION_RULES;
        if (lower.contains("relationship tables")) return AssetType.RELATIONSHIP_TABLES;
        if (lower.contains("notation") || lower.contains("visual")) return AssetType.VISUAL_NOTATION;
        if (lower.contains("model") && !lower.contains("metamodel")) return AssetType.MODEL;
        return AssetType.UNKNOWN;
    }

    private String normalizeNs(String uri) {
        if (uri.endsWith("#")) return uri.substring(0, uri.length() - 1);
        if (uri.endsWith("/")) return uri.substring(0, uri.length() - 1);
        return uri;
    }
}
