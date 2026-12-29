package archi.docgen.renderer;

import archi.docgen.*;
import org.eclipse.rdf4j.model.IRI;
import org.eclipse.rdf4j.repository.RepositoryConnection;

import java.io.IOException;
import java.util.*;

/**
 * Renders HTML documentation for arch:Model instance model assets.
 * Produces sections: Element Inventory, Relationship Summary, Views, Statistics, and Source.
 */
public class ModelDocRenderer {

    private static final String ARCH = "https://meta.linked.archi/core#";
    private static final String SKOS = "http://www.w3.org/2004/02/skos/core#";
    private static final String DCTERMS = "http://purl.org/dc/terms/";
    private static final String RDF = "http://www.w3.org/1999/02/22-rdf-syntax-ns#";
    private static final String OWL = "http://www.w3.org/2002/07/owl#";
    private static final String RDFS = "http://www.w3.org/2000/01/rdf-schema#";

    /** The three kinds of view, for a SPARQL IN list. */
    private static final String VIEW_KINDS = "<" + ARCH + "Catalog>, <" + ARCH + "Matrix>, <" + ARCH + "Diagram>";
    /** Every class that a model may state for a view, for a SPARQL VALUES block. */
    private static final String VIEW_CLASSES = "<" + ARCH + "View> " + VIEW_KINDS.replace(",", "");

    private final TemplateEngine engine;

    public ModelDocRenderer(TemplateEngine engine) {
        this.engine = engine;
    }

    public String render(RepositoryConnection conn, IRI graphIRI, MetadataExtractor.Metadata meta,
                         CrossReferenceResolver xref, String ttlFileName, String ttlContent) throws IOException {
        String g = graphIRI.stringValue();

        // Query the arch:Model individual. The metamodel's label is in the metamodel's
        // own graph, so it is looked up in any graph, but only for a metamodel the model
        // states: outside that group an unbound ?conformsTo would match any labelled
        // resource of the store.
        String modelQuery = "SELECT ?model ?label ?def ?creator ?created ?conformsTo ?conformsToLabel WHERE { GRAPH <" + g + "> { "
                + "?model a <" + ARCH + "Model> . "
                + "OPTIONAL { ?model <" + SKOS + "prefLabel> ?label } "
                + "OPTIONAL { ?model <" + DCTERMS + "title> ?titleFallback } "
                + "OPTIONAL { ?model <" + DCTERMS + "description> ?def } "
                + "OPTIONAL { ?model <" + SKOS + "definition> ?defFallback } "
                + "OPTIONAL { ?model <" + DCTERMS + "creator> ?creator } "
                + "OPTIONAL { ?model <" + DCTERMS + "created> ?created } "
                + "} "
                + "OPTIONAL { GRAPH <" + g + "> { ?model <" + ARCH + "modelConformsToMetamodel> ?conformsTo } "
                + "OPTIONAL { ?conformsTo <" + SKOS + "prefLabel> ?conformsToLabel } } "
                + "} LIMIT 1";

        String modelUri = "";
        String modelLabel = "";
        String modelDef = "";
        String modelCreator = "";
        String modelCreated = "";
        String conformsToUri = "";
        String conformsToLabel = "";

        try (var result = conn.prepareTupleQuery(modelQuery).evaluate()) {
            if (result.hasNext()) {
                var bs = result.next();
                modelUri = str(bs, "model");
                modelLabel = coalesce(str(bs, "label"), str(bs, "titleFallback"));
                modelDef = coalesce(str(bs, "def"), str(bs, "defFallback"));
                modelCreator = str(bs, "creator");
                modelCreated = str(bs, "created");
                conformsToUri = str(bs, "conformsTo");
                conformsToLabel = str(bs, "conformsToLabel");
            }
        }

        // Section 1: Element Inventory — group individuals by rdf:type
        List<Map<String, Object>> elementGroups = buildElementInventory(conn, g, modelUri);

        // Section 2: Relationship Summary — object property assertions between model individuals
        List<Map<String, Object>> relationshipGroups = buildRelationshipSummary(conn, g, modelUri);

        // Section 3: Views
        List<Map<String, String>> views = buildViews(conn, g);

        // Section 4: Statistics
        Map<String, Object> statistics = buildStatistics(elementGroups, relationshipGroups, conformsToUri, conformsToLabel);

        // Build template data
        Map<String, Object> data = new HashMap<>();
        data.put("title", meta.title != null ? meta.title : (modelLabel.isEmpty() ? "Architecture Model" : modelLabel));
        data.put("assetTypeLabel", "Model");
        data.put("meta", meta);
        data.put("description", modelDef);
        data.put("modelUri", modelUri);
        data.put("creator", modelCreator);
        data.put("created", modelCreated);
        data.put("conformsToUri", conformsToUri);
        data.put("conformsToLabel", conformsToLabel.isEmpty() ? localName(conformsToUri) : conformsToLabel);
        data.put("hasConformsTo", !conformsToUri.isEmpty());
        data.put("elementGroups", elementGroups);
        data.put("hasElements", !elementGroups.isEmpty());
        data.put("relationshipGroups", relationshipGroups);
        data.put("hasRelationships", !relationshipGroups.isEmpty());
        data.put("views", views);
        data.put("hasViews", !views.isEmpty());
        data.put("hasViewKinds", views.stream().anyMatch(view -> !view.get("kind").isEmpty()));
        data.put("statistics", statistics);
        data.put("ttlFile", ttlFileName);

        // Embed TTL and JSON-LD content for the viewers
        TemplateEngine.embedSourceViewers(ttlContent, meta.namespaceUri, data);

        return engine.renderPage("model", data);
    }

    /**
     * Build element inventory grouped by rdf:type.
     * Excludes arch:Model, owl:Ontology, and other infrastructure types, and every view, which has its own section.
     */
    private List<Map<String, Object>> buildElementInventory(RepositoryConnection conn, String g, String modelUri) {
        // Query all individuals in the graph with their types and labels
        String query = "SELECT ?individual ?type ?label ?def WHERE { GRAPH <" + g + "> { "
                + "?individual a ?type . "
                + "OPTIONAL { ?individual <" + SKOS + "prefLabel> ?label } "
                + "OPTIONAL { ?individual <" + SKOS + "definition> ?def } "
                + "OPTIONAL { ?individual <" + DCTERMS + "description> ?defAlt } "
                + "FILTER(?type != <" + OWL + "Ontology>) "
                + "FILTER(?type != <" + OWL + "NamedIndividual>) "
                + "FILTER(?type != <" + ARCH + "Model>) "
                + "FILTER NOT EXISTS { ?individual a ?viewClass . VALUES ?viewClass { " + VIEW_CLASSES + " } } "
                + "FILTER(?type != <" + RDFS + "Class>) "
                + "FILTER(?type != <" + OWL + "Class>) "
                + "FILTER(?individual != <" + modelUri + ">) "
                + "FILTER(isIRI(?type)) "
                + "} }";

        // Group by type
        Map<String, List<Map<String, String>>> grouped = new LinkedHashMap<>();
        Set<String> seen = new HashSet<>();

        try (var result = conn.prepareTupleQuery(query).evaluate()) {
            while (result.hasNext()) {
                var bs = result.next();
                String individual = str(bs, "individual");
                String type = str(bs, "type");
                String label = coalesce(str(bs, "label"), localName(individual));
                String def = coalesce(str(bs, "def"), str(bs, "defAlt"));

                // Deduplicate by individual+type
                String key = individual + "|" + type;
                if (seen.contains(key)) continue;
                seen.add(key);

                // Truncate definition to ~200 chars
                if (def != null && def.length() > 200) {
                    def = def.substring(0, 197) + "...";
                }

                String typeName = localName(type);
                grouped.computeIfAbsent(typeName, k -> new ArrayList<>()).add(Map.of(
                        "label", label != null ? label : "",
                        "definition", def != null ? def : "",
                        "uri", individual
                ));
            }
        }

        // Convert to template-friendly list
        List<Map<String, Object>> groups = new ArrayList<>();
        for (var entry : grouped.entrySet()) {
            Map<String, Object> group = new HashMap<>();
            group.put("typeName", entry.getKey());
            group.put("count", entry.getValue().size());
            group.put("elements", entry.getValue());
            groups.add(group);
        }

        // Sort by type name
        groups.sort(Comparator.comparing(g2 -> (String) g2.get("typeName")));
        return groups;
    }

    /**
     * Build relationship summary — object property assertions between model individuals.
     * Groups by relationship type.
     */
    private List<Map<String, Object>> buildRelationshipSummary(RepositoryConnection conn, String g, String modelUri) {
        // Query object property assertions between individuals in the graph
        // Exclude rdf:type, owl:*, rdfs:*, skos:*, dcterms:* predicates
        String query = "SELECT ?source ?sourceLabel ?rel ?target ?targetLabel WHERE { GRAPH <" + g + "> { "
                + "?source ?rel ?target . "
                + "FILTER(isIRI(?target)) "
                + "FILTER(isIRI(?source)) "
                + "FILTER(?source != <" + modelUri + ">) "
                + "FILTER(?rel != <" + RDF + "type>) "
                + "FILTER(!STRSTARTS(STR(?rel), \"" + OWL + "\")) "
                + "FILTER(!STRSTARTS(STR(?rel), \"" + RDFS + "\")) "
                + "FILTER(!STRSTARTS(STR(?rel), \"" + SKOS + "\")) "
                + "FILTER(!STRSTARTS(STR(?rel), \"" + DCTERMS + "\")) "
                + "FILTER(!STRSTARTS(STR(?rel), \"http://purl.org/vocab/vann/\")) "
                + "OPTIONAL { ?source <" + SKOS + "prefLabel> ?sourceLabel } "
                + "OPTIONAL { ?target <" + SKOS + "prefLabel> ?targetLabel } "
                + "} }";

        Map<String, List<Map<String, String>>> grouped = new LinkedHashMap<>();

        try (var result = conn.prepareTupleQuery(query).evaluate()) {
            while (result.hasNext()) {
                var bs = result.next();
                String source = str(bs, "source");
                String sourceLabel = coalesce(str(bs, "sourceLabel"), localName(source));
                String rel = str(bs, "rel");
                String target = str(bs, "target");
                String targetLabel = coalesce(str(bs, "targetLabel"), localName(target));

                String relName = localName(rel);
                grouped.computeIfAbsent(relName, k -> new ArrayList<>()).add(Map.of(
                        "source", sourceLabel != null ? sourceLabel : "",
                        "relationship", relName,
                        "target", targetLabel != null ? targetLabel : "",
                        "sourceUri", source,
                        "targetUri", target
                ));
            }
        }

        List<Map<String, Object>> groups = new ArrayList<>();
        for (var entry : grouped.entrySet()) {
            Map<String, Object> group = new HashMap<>();
            group.put("relName", entry.getKey());
            group.put("count", entry.getValue().size());
            group.put("relationships", entry.getValue());
            groups.add(group);
        }

        groups.sort(Comparator.comparing(g2 -> (String) g2.get("relName")));
        return groups;
    }

    /**
     * Build views list — arch:View instances with their kind (catalog, matrix or diagram) and their conforming viewpoint.
     * The viewpoint's label is looked up in any graph, like the metamodel's, but only
     * for a viewpoint the view states.
     */
    private List<Map<String, String>> buildViews(RepositoryConnection conn, String g) {
        String query = "SELECT DISTINCT ?view ?viewLabel ?kind ?viewpoint ?vpLabel WHERE { GRAPH <" + g + "> { "
                + "?view a ?viewClass . VALUES ?viewClass { " + VIEW_CLASSES + " } "
                + "OPTIONAL { ?view a ?kind . FILTER(?kind IN (" + VIEW_KINDS + ")) } "
                + "OPTIONAL { ?view <" + SKOS + "prefLabel> ?viewLabel } "
                + "} "
                + "OPTIONAL { GRAPH <" + g + "> { ?view <" + ARCH + "viewConformsToViewpoint> ?viewpoint } "
                + "OPTIONAL { ?viewpoint <" + SKOS + "prefLabel> ?vpLabel } } "
                + "}";

        List<Map<String, String>> views = new ArrayList<>();
        try (var result = conn.prepareTupleQuery(query).evaluate()) {
            while (result.hasNext()) {
                var bs = result.next();
                String viewLabel = coalesce(str(bs, "viewLabel"), localName(str(bs, "view")));
                String vpLabel = coalesce(str(bs, "vpLabel"), localName(str(bs, "viewpoint")));
                String kind = str(bs, "kind");
                views.add(Map.of(
                        "viewLabel", viewLabel != null ? viewLabel : "",
                        "kind", kind != null && !kind.isEmpty() ? localName(kind) : "",
                        "viewpointLabel", vpLabel != null ? vpLabel : ""
                ));
            }
        }
        return views;
    }

    /**
     * Build statistics summary.
     */
    private Map<String, Object> buildStatistics(List<Map<String, Object>> elementGroups,
                                                 List<Map<String, Object>> relationshipGroups,
                                                 String conformsToUri, String conformsToLabel) {
        Map<String, Object> stats = new HashMap<>();

        // Total elements
        int totalElements = 0;
        List<Map<String, Object>> elementStats = new ArrayList<>();
        for (var group : elementGroups) {
            int count = (int) group.get("count");
            totalElements += count;
            elementStats.add(Map.of("typeName", group.get("typeName"), "count", count));
        }
        stats.put("totalElements", totalElements);
        stats.put("elementsByType", elementStats);

        // Total relationships
        int totalRelationships = 0;
        List<Map<String, Object>> relStats = new ArrayList<>();
        for (var group : relationshipGroups) {
            int count = (int) group.get("count");
            totalRelationships += count;
            relStats.add(Map.of("relName", group.get("relName"), "count", count));
        }
        stats.put("totalRelationships", totalRelationships);
        stats.put("relationshipsByType", relStats);

        stats.put("conformsToUri", conformsToUri);
        stats.put("conformsToLabel", conformsToLabel);
        stats.put("hasConformsTo", !conformsToUri.isEmpty());

        return stats;
    }

    private String str(org.eclipse.rdf4j.query.BindingSet bs, String name) {
        var v = bs.getValue(name);
        return v != null ? v.stringValue() : "";
    }

    private String coalesce(String... values) {
        for (String v : values) {
            if (v != null && !v.isEmpty()) return v;
        }
        return null;
    }

    private String localName(String uri) {
        if (uri == null || uri.isEmpty()) return "";
        int h = uri.lastIndexOf('#');
        if (h >= 0) {
            String local = uri.substring(h + 1);
            if (!local.isEmpty()) return local;
        }
        int s = uri.lastIndexOf('/');
        if (s >= 0) return uri.substring(s + 1);
        return uri;
    }
}
