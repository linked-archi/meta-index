package archi.docgen.renderer;

import archi.docgen.*;
import org.eclipse.rdf4j.model.IRI;
import org.eclipse.rdf4j.repository.RepositoryConnection;

import java.io.IOException;
import java.util.*;

public class MetamodelDocRenderer {

    private static final String ARCH = "https://meta.linked.archi/core#";
    private static final String SKOS = "http://www.w3.org/2004/02/skos/core#";
    private final TemplateEngine engine;

    // Ordered: ontology first, then shapes, derivation, taxonomy, viewpoints, templates, reference data, presentation
    private static final List<Map.Entry<String, String>> COMPOSITION_PROPERTIES = List.of(
            Map.entry(ARCH + "modelConcepts", "Model Concepts (OWL Ontology)"),
            Map.entry(ARCH + "formalRules", "Formal Rules (SHACL Shapes)"),
            Map.entry(ARCH + "architectureViewpointsRestrictions", "Viewpoint Conformance Rules (SHACL)"),
            Map.entry(ARCH + "derivationRules", "Derivation Rules"),
            Map.entry(ARCH + "conceptClassification", "Concept Classification (SKOS)"),
            Map.entry(ARCH + "architectureViewpoints", "Architecture Viewpoints"),
            Map.entry(ARCH + "viewpointLibrary", "Viewpoint Library (SKOS)"),
            Map.entry(ARCH + "hasDeliverableTemplate", "Deliverable Templates"),
            Map.entry(ARCH + "referenceData", "Reference Data"),
            Map.entry(ARCH + "referenceModels", "Reference Models"),
            Map.entry(ARCH + "presentationContextScheme", "Presentation Contexts")
    );

    public MetamodelDocRenderer(TemplateEngine engine) {
        this.engine = engine;
    }

    public String render(RepositoryConnection conn, IRI graphIRI, MetadataExtractor.Metadata meta, CrossReferenceResolver xref, String ttlFileName) throws IOException {
        return render(conn, graphIRI, meta, xref, ttlFileName, null);
    }

    public String render(RepositoryConnection conn, IRI graphIRI, MetadataExtractor.Metadata meta, CrossReferenceResolver xref, String ttlFileName, String ttlContent) throws IOException {
        String g = graphIRI.stringValue();

        // Query metamodel instance
        String mmQuery = "SELECT ?mm ?label ?def WHERE { GRAPH <" + g + "> { "
                + "?mm a <" + ARCH + "Metamodel> . "
                + "OPTIONAL { ?mm <" + SKOS + "prefLabel> ?label } "
                + "OPTIONAL { ?mm <" + SKOS + "definition> ?def } "
                + "} } LIMIT 1";

        String mmUri = "", mmDef = "";
        try (var result = conn.prepareTupleQuery(mmQuery).evaluate()) {
            if (result.hasNext()) {
                var bs = result.next();
                mmUri = str(bs, "mm");
                mmDef = str(bs, "def");
            }
        }

        // Framework
        Map<String, String> framework = null;
        String fwQuery = "SELECT ?fw ?label ?def WHERE { GRAPH <" + g + "> { "
                + "<" + mmUri + "> <" + ARCH + "basedOnFramework> ?fw . "
                + "OPTIONAL { ?fw <" + SKOS + "prefLabel> ?label } "
                + "OPTIONAL { ?fw <" + SKOS + "definition> ?def } "
                + "} } LIMIT 1";
        try (var result = conn.prepareTupleQuery(fwQuery).evaluate()) {
            if (result.hasNext()) {
                var bs = result.next();
                framework = Map.of("label", str(bs, "label"), "definition", str(bs, "def"));
            }
        }

        // Resources — query composition properties and fetch descriptions from all loaded graphs
        List<Map<String, String>> resources = new ArrayList<>();
        String DC = "http://purl.org/dc/elements/1.1/";
        for (var entry : COMPOSITION_PROPERTIES) {
            String prop = entry.getKey();
            String categoryLabel = entry.getValue();
            String resQuery = "SELECT ?res ?label ?desc ?def WHERE { GRAPH <" + g + "> { "
                    + "<" + mmUri + "> <" + prop + "> ?res . "
                    + "} "
                    + "OPTIONAL { ?res <" + SKOS + "prefLabel> ?label } "
                    + "OPTIONAL { ?res <" + DC + "description> ?desc } "
                    + "OPTIONAL { ?res <" + SKOS + "definition> ?def } "
                    + "}";
            try (var result = conn.prepareTupleQuery(resQuery).evaluate()) {
                while (result.hasNext()) {
                    var bs = result.next();
                    String resUri = str(bs, "res");
                    String resLabel = str(bs, "label");
                    if (resLabel.isEmpty()) resLabel = localName(resUri);
                    String description = str(bs, "desc");
                    if (description.isEmpty()) description = str(bs, "def");
                    Map<String, String> card = new HashMap<>();
                    card.put("category", categoryLabel);
                    card.put("link", xref.resolveRelative(resUri, resLabel));
                    card.put("uri", resUri);
                    card.put("description", description);
                    resources.add(card);
                }
            }
        }

        // Stakeholders & Concerns
        List<String> stakeholders = queryLabelList(conn, g, mmUri, ARCH + "metamodelIdentifiesStakeholder");
        List<String> concerns = queryLabelList(conn, g, mmUri, ARCH + "metamodelIdentifiesConsideration");

        Map<String, Object> data = new HashMap<>();
        data.put("title", meta.title == null ? "Metamodel Manifest" : meta.title);
        data.put("assetTypeLabel", "Metamodel Manifest");
        data.put("meta", meta);
        data.put("description", mmDef);
        data.put("framework", framework);
        data.put("resources", resources);
        data.put("stakeholders", stakeholders);
        data.put("concerns", concerns);
        data.put("ttlFile", ttlFileName);

        // Embed TTL and JSON-LD content for the viewers
        TemplateEngine.embedSourceViewers(ttlContent, meta.namespaceUri, data);

        return engine.renderPage("metamodel", data);
    }

    private List<String> queryLabelList(RepositoryConnection conn, String g, String mmUri, String property) {
        List<String> items = new ArrayList<>();
        String query = "SELECT ?item ?label WHERE { GRAPH <" + g + "> { "
                + "<" + mmUri + "> <" + property + "> ?item . "
                + "OPTIONAL { ?item <" + SKOS + "prefLabel> ?label } "
                + "} } ORDER BY ?label";
        try (var result = conn.prepareTupleQuery(query).evaluate()) {
            while (result.hasNext()) {
                var bs = result.next();
                String label = str(bs, "label");
                if (label.isEmpty()) label = localName(str(bs, "item"));
                items.add(label);
            }
        }
        return items;
    }

    private String str(org.eclipse.rdf4j.query.BindingSet bs, String name) {
        var v = bs.getValue(name);
        return v != null ? v.stringValue() : "";
    }

    private String localName(String uri) {
        int h = uri.lastIndexOf('#');
        if (h >= 0) {
            String local = uri.substring(h + 1);
            if (!local.isEmpty()) return local;
            String before = uri.substring(0, h);
            int s = before.lastIndexOf('/');
            return s >= 0 ? before.substring(s + 1) : before;
        }
        int s = uri.lastIndexOf('/');
        if (s >= 0) return uri.substring(s + 1);
        return uri;
    }
}
