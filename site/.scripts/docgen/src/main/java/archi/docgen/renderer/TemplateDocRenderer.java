package archi.docgen.renderer;

import archi.docgen.*;
import org.eclipse.rdf4j.model.IRI;
import org.eclipse.rdf4j.repository.RepositoryConnection;

import java.io.IOException;
import java.util.*;

public class TemplateDocRenderer {

    private static final String ARCH = "https://meta.linked.archi/core#";
    private static final String SKOS = "http://www.w3.org/2004/02/skos/core#";
    private static final String RDF = "http://www.w3.org/1999/02/22-rdf-syntax-ns#";
    private static final String SH = "http://www.w3.org/ns/shacl#";
    private final TemplateEngine engine;
    private java.nio.file.Path currentTtlPath;

    public TemplateDocRenderer(TemplateEngine engine) {
        this.engine = engine;
    }

    public String render(RepositoryConnection conn, IRI graphIRI, MetadataExtractor.Metadata meta, CrossReferenceResolver xref, String ttlFileName, java.nio.file.Path ttlFilePath) throws IOException {
        this.currentTtlPath = ttlFilePath;
        String g = graphIRI.stringValue();
        List<Map<String, Object>> templates = new ArrayList<>();
        Set<String> anchors = new HashSet<>();

        String query = "SELECT ?tmpl ?label ?def WHERE { GRAPH <" + g + "> { "
                + "?tmpl a <" + ARCH + "DeliverableTemplate> . "
                + "OPTIONAL { ?tmpl <" + SKOS + "prefLabel> ?label } "
                + "OPTIONAL { ?tmpl <" + SKOS + "definition> ?def } "
                + "} }";

        try (var result = conn.prepareTupleQuery(query).evaluate()) {
            while (result.hasNext()) {
                var bs = result.next();
                String uri = str(bs, "tmpl");
                Map<String, Object> tmpl = new HashMap<>();
                tmpl.put("anchor", anchorOf(uri, anchors));
                tmpl.put("label", str(bs, "label"));
                tmpl.put("definition", str(bs, "def"));

                // Template resource path (Handlebars template file)
                String templateResource = querySingleValue(conn, g, uri, ARCH + "templateResource");
                tmpl.put("templateResource", templateResource);
                // Read the template file content for preview
                if (!templateResource.isEmpty()) {
                    tmpl.put("templateContent", loadTemplateContent(ttlFileName, templateResource));
                }

                // Viewpoints
                List<String> vpUris = queryUris(conn, g, uri, ARCH + "templateRequiresViewpoint");
                List<String> vpLinks = new ArrayList<>();
                for (String vp : vpUris) vpLinks.add(xref.resolve(vp, localName(vp)));
                tmpl.put("viewpoints", !vpUris.isEmpty());
                tmpl.put("viewpointLinks", vpLinks);

                // Purposes & Formats
                List<String> purposes = queryUris(conn, g, uri, ARCH + "templateTargetsPurpose");
                tmpl.put("purposes", String.join(", ", purposes.stream().map(this::localName).toList()));
                List<String> formats = queryUris(conn, g, uri, ARCH + "templateHasFormat");
                tmpl.put("formats", String.join(", ", formats.stream().map(this::localName).toList()));

                // What the deliverable is produced for
                tmpl.put("parameters", queryParameters(conn, g, uri));

                // Sections
                List<Map<String, Object>> sections = querySections(conn, g, uri, anchors, xref);
                tmpl.put("sections", sections);
                templates.add(tmpl);
            }
        }

        Map<String, Object> data = new HashMap<>();
        data.put("title", meta.title == null ? "Deliverable Templates" : meta.title);
        data.put("assetTypeLabel", "Deliverable Templates");
        data.put("meta", meta);
        data.put("templates", templates);
        data.put("ttlFile", ttlFileName);

        // Embed TTL and JSON-LD content for the viewers
        if (ttlFilePath != null && java.nio.file.Files.exists(ttlFilePath)) {
            String ttlContent = java.nio.file.Files.readString(ttlFilePath);
            TemplateEngine.embedSourceViewers(ttlContent, meta.namespaceUri, data);
        }

        return engine.renderPage("templates", data);
    }

    private List<Map<String, Object>> querySections(RepositoryConnection conn, String g, String tmplUri, Set<String> anchors, CrossReferenceResolver xref) {
        List<Map<String, Object>> sections = new ArrayList<>();
        String query = "SELECT ?sec ?order ?label ?def ?vp ?resultKey ?sparqlQuery WHERE { GRAPH <" + g + "> { "
                + "<" + tmplUri + "> <" + ARCH + "templateHasSection> ?sec . "
                + "OPTIONAL { ?sec <" + ARCH + "sectionOrder> ?order } "
                + "OPTIONAL { ?sec <" + SKOS + "prefLabel> ?label } "
                + "OPTIONAL { ?sec <" + SKOS + "definition> ?def } "
                + "OPTIONAL { ?sec <" + ARCH + "sectionViewpoint> ?vp } "
                + "OPTIONAL { ?sec <" + ARCH + "sectionResultKey> ?resultKey } "
                + "OPTIONAL { ?sec <" + ARCH + "sectionQuery> ?sparqlQuery } "
                + "} }";
        try (var result = conn.prepareTupleQuery(query).evaluate()) {
            while (result.hasNext()) {
                var bs = result.next();
                Map<String, Object> sec = new HashMap<>();
                String orderStr = str(bs, "order");
                sec.put("order", orderStr.isEmpty() ? 0 : Integer.parseInt(orderStr));
                sec.put("label", str(bs, "label"));
                sec.put("definition", str(bs, "def"));
                String vp = str(bs, "vp");
                sec.put("viewpointLink", vp.isEmpty() ? "" : xref.resolve(vp, localName(vp)));
                sec.put("resultKey", str(bs, "resultKey"));
                sec.put("sparqlQuery", str(bs, "sparqlQuery"));
                String secUri = str(bs, "sec");
                sec.put("anchor", anchorOf(secUri, anchors));
                List<String> concernLinks = new ArrayList<>();
                for (String c : queryUris(conn, g, secUri, ARCH + "sectionAddressesConcern")) concernLinks.add(xref.resolve(c, localName(c)));
                Collections.sort(concernLinks);
                sec.put("concernLinks", concernLinks);
                sec.put("askLinks", queryAsks(conn, g, secUri, xref));
                sections.add(sec);
            }
        }
        sections.sort(Comparator.comparingInt(s -> (int) s.get("order")));
        return sections;
    }

    /**
     * Returns the id that makes a link to a template or a section land on it, or an empty string where the page
     * already has that id: a section with two viewpoints is listed twice. A blank node has no address to link to.
     */
    private String anchorOf(String uri, Set<String> anchors) {
        return uri.contains(":") && anchors.add(localName(uri)) ? localName(uri) : "";
    }

    /**
     * The questions a section asks (arch:sectionAsks, an rdf:List), in reading order: each linked to
     * its entry on its Question Set page and named by its label, from whichever document holds it.
     */
    private List<String> queryAsks(RepositoryConnection conn, String g, String secUri, CrossReferenceResolver xref) {
        List<String> links = new ArrayList<>();
        String query = "SELECT ?q (COUNT(?step) AS ?position) WHERE { GRAPH <" + g + "> { "
                + "<" + secUri + "> <" + ARCH + "sectionAsks> ?list . "
                + "?list <" + RDF + "rest>* ?step . ?step <" + RDF + "rest>* ?node . ?node <" + RDF + "first> ?q "
                + "} } GROUP BY ?node ?q ORDER BY ?position";
        try (var result = conn.prepareTupleQuery(query).evaluate()) {
            while (result.hasNext()) {
                String q = str(result.next(), "q");
                String label = "";
                String labelQuery = "SELECT ?l WHERE { GRAPH ?any { <" + q + "> <" + SKOS + "prefLabel> ?l } } LIMIT 1";
                try (var labels = conn.prepareTupleQuery(labelQuery).evaluate()) {
                    if (labels.hasNext()) label = str(labels.next(), "l");
                }
                links.add(xref.resolve(q, label.isEmpty() ? localName(q) : label));
            }
        }
        return links;
    }

    /** The template's parameters (arch:templateParameter): the variable each binds, in order. */
    private List<Map<String, Object>> queryParameters(RepositoryConnection conn, String g, String tmplUri) {
        List<Map<String, Object>> params = new ArrayList<>();
        String query = "SELECT DISTINCT ?path ?optional ?order ?desc WHERE { GRAPH <" + g + "> { "
                + "<" + tmplUri + "> <" + ARCH + "templateParameter> ?p . ?p <" + SH + "path> ?path . "
                + "OPTIONAL { ?p <" + SH + "optional> ?optional } "
                + "OPTIONAL { ?p <" + SH + "order> ?order } "
                + "OPTIONAL { ?p <" + SH + "description> ?desc } "
                + "} } ORDER BY ?order";
        try (var result = conn.prepareTupleQuery(query).evaluate()) {
            while (result.hasNext()) {
                var bs = result.next();
                Map<String, Object> p = new HashMap<>();
                p.put("variable", "?" + localName(str(bs, "path")));
                p.put("optional", "true".equals(str(bs, "optional")));
                p.put("description", str(bs, "desc"));
                params.add(p);
            }
        }
        return params;
    }

    /**
     * Load the content of a template file referenced by arch:templateResource.
     * The path is relative to the TTL file's directory.
     */
    private String loadTemplateContent(String ttlFileName, String templateResource) {
        try {
            // templateResource is relative to the TTL file — find it via the input path
            // We store the source TTL path on the thread for this purpose
            java.nio.file.Path ttlPath = currentTtlPath;
            if (ttlPath != null) {
                java.nio.file.Path templatePath = ttlPath.getParent().resolve(templateResource);
                if (java.nio.file.Files.exists(templatePath)) {
                    return java.nio.file.Files.readString(templatePath);
                }
            }
        } catch (Exception e) {
            // Ignore — template preview is optional
        }
        return "";
    }

    private String querySingleValue(RepositoryConnection conn, String g, String uri, String property) {
        String q = "SELECT ?val WHERE { GRAPH <" + g + "> { <" + uri + "> <" + property + "> ?val } } LIMIT 1";
        try (var result = conn.prepareTupleQuery(q).evaluate()) {
            if (result.hasNext()) return result.next().getValue("val").stringValue();
        }
        return "";
    }

    private List<String> queryUris(RepositoryConnection conn, String g, String subjectUri, String property) {
        List<String> uris = new ArrayList<>();
        String query = "SELECT ?obj WHERE { GRAPH <" + g + "> { <" + subjectUri + "> <" + property + "> ?obj } }";
        try (var result = conn.prepareTupleQuery(query).evaluate()) {
            while (result.hasNext()) uris.add(result.next().getValue("obj").stringValue());
        }
        return uris;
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
}
