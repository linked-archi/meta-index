package archi.docgen.renderer;

import archi.docgen.*;
import org.eclipse.rdf4j.model.IRI;
import org.eclipse.rdf4j.repository.RepositoryConnection;

import java.io.IOException;
import java.util.*;

public class PresentationDocRenderer {

    private static final String SKOS = "http://www.w3.org/2004/02/skos/core#";
    private static final String ARCH = "https://meta.linked.archi/core#";
    private final TemplateEngine engine;

    public PresentationDocRenderer(TemplateEngine engine) {
        this.engine = engine;
    }

    public String render(RepositoryConnection conn, IRI graphIRI, MetadataExtractor.Metadata meta, CrossReferenceResolver xref, String ttlFileName) throws IOException {
        return render(conn, graphIRI, meta, xref, ttlFileName, null);
    }

    public String render(RepositoryConnection conn, IRI graphIRI, MetadataExtractor.Metadata meta, CrossReferenceResolver xref, String ttlFileName, String ttlContent) throws IOException {
        String g = graphIRI.stringValue();
        List<Map<String, Object>> schemes = new ArrayList<>();

        String schemeQuery = "SELECT ?scheme ?label ?def WHERE { GRAPH <" + g + "> { "
                + "?scheme a <" + SKOS + "ConceptScheme> . "
                + "OPTIONAL { ?scheme <" + SKOS + "prefLabel> ?label } "
                + "OPTIONAL { ?scheme <" + SKOS + "definition> ?def } "
                + "} }";

        try (var result = conn.prepareTupleQuery(schemeQuery).evaluate()) {
            while (result.hasNext()) {
                var bs = result.next();
                String schemeUri = str(bs, "scheme");
                Map<String, Object> scheme = new HashMap<>();
                scheme.put("label", nonEmpty(str(bs, "label"), localName(schemeUri)));
                scheme.put("definition", str(bs, "def"));

                List<Map<String, Object>> concepts = new ArrayList<>();
                String topQuery = "SELECT ?concept ?label ?def ?notationSet WHERE { GRAPH <" + g + "> { "
                        + "<" + schemeUri + "> <" + SKOS + "hasTopConcept> ?concept . "
                        + "OPTIONAL { ?concept <" + SKOS + "prefLabel> ?label } "
                        + "OPTIONAL { ?concept <" + SKOS + "definition> ?def } "
                        + "OPTIONAL { ?concept <" + ARCH + "usesNotationSet> ?notationSet } "
                        + "} }";
                try (var topResult = conn.prepareTupleQuery(topQuery).evaluate()) {
                    while (topResult.hasNext()) {
                        var tbs = topResult.next();
                        Map<String, Object> concept = new HashMap<>();
                        concept.put("label", nonEmpty(str(tbs, "label"), localName(str(tbs, "concept"))));
                        concept.put("definition", str(tbs, "def"));
                        String notationSetUri = str(tbs, "notationSet");
                        if (!notationSetUri.isEmpty()) {
                            concept.put("hasNotationSet", true);
                            concept.put("notationSetLink", xref.resolveRelative(notationSetUri, localName(notationSetUri)));
                        }
                        concepts.add(concept);
                    }
                }
                scheme.put("concepts", concepts);
                schemes.add(scheme);
            }
        }

        Map<String, Object> data = new HashMap<>();
        data.put("title", meta.title == null ? "Presentation Contexts" : meta.title);
        data.put("assetTypeLabel", "Presentation Contexts");
        data.put("meta", meta);
        data.put("schemes", schemes);
        data.put("ttlFile", ttlFileName);

        // Embed TTL and JSON-LD content for the viewers
        TemplateEngine.embedSourceViewers(ttlContent, meta.namespaceUri, data);

        return engine.renderPage("presentation", data);
    }

    private String str(org.eclipse.rdf4j.query.BindingSet bs, String name) {
        var v = bs.getValue(name);
        return v != null ? v.stringValue() : "";
    }

    private String localName(String uri) {
        int h = uri.lastIndexOf('#');
        if (h >= 0) return uri.substring(h + 1);
        int s = uri.lastIndexOf('/');
        if (s >= 0) return uri.substring(s + 1);
        return uri;
    }

    private String nonEmpty(String val, String fallback) {
        return val.isEmpty() ? fallback : val;
    }
}
