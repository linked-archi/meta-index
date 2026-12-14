package archi.docgen.renderer;

import archi.docgen.*;
import org.eclipse.rdf4j.model.IRI;
import org.eclipse.rdf4j.repository.RepositoryConnection;

import java.io.IOException;
import java.util.*;

public class ViewpointDocRenderer {

    private static final String ARCH = "https://meta.linked.archi/core#";
    private static final String SKOS = "http://www.w3.org/2004/02/skos/core#";
    private final TemplateEngine engine;

    public ViewpointDocRenderer(TemplateEngine engine) {
        this.engine = engine;
    }

    public String render(RepositoryConnection conn, IRI graphIRI, MetadataExtractor.Metadata meta, CrossReferenceResolver xref, String ttlFileName) throws IOException {
        return render(conn, graphIRI, meta, xref, ttlFileName, null);
    }

    public String render(RepositoryConnection conn, IRI graphIRI, MetadataExtractor.Metadata meta, CrossReferenceResolver xref, String ttlFileName, String ttlContent) throws IOException {
        String g = graphIRI.stringValue();
        List<ViewpointInfo> viewpoints = queryViewpoints(conn, g);

        // Group by primary concern
        Map<String, List<ViewpointInfo>> byConcern = new LinkedHashMap<>();
        for (var vp : viewpoints) {
            String concern = vp.concerns.isEmpty() ? "Other" : vp.concerns.get(0);
            byConcern.computeIfAbsent(concern, k -> new ArrayList<>()).add(vp);
        }

        // Build template data
        List<Map<String, Object>> groups = new ArrayList<>();
        for (var entry : byConcern.entrySet()) {
            Map<String, Object> group = new HashMap<>();
            group.put("concern", entry.getKey());
            group.put("anchor", toAnchor(entry.getKey()));

            List<Map<String, Object>> vpList = new ArrayList<>();
            for (var vp : entry.getValue()) {
                Map<String, Object> vpData = new HashMap<>();
                vpData.put("label", vp.label);
                vpData.put("anchor", toAnchor(vp.uri));
                vpData.put("definition", vp.definition);
                vpData.put("purposes", String.join(", ", vp.purposes));
                vpData.put("concerns", String.join(", ", vp.concerns));
                vpData.put("viewType", vp.viewType);
                vpData.put("concepts", !vp.concepts.isEmpty());
                List<String> conceptLinks = new ArrayList<>();
                for (String c : vp.concepts) {
                    conceptLinks.add(xref.resolve(c, localName(c)));
                }
                vpData.put("conceptLinks", conceptLinks);
                vpList.add(vpData);
            }
            group.put("viewpoints", vpList);
            groups.add(group);
        }

        Map<String, Object> data = new HashMap<>();
        data.put("title", meta.title == null ? "Viewpoint Definitions" : meta.title);
        data.put("assetTypeLabel", "Viewpoint Definitions");
        data.put("meta", meta);
        data.put("groups", groups);
        data.put("ttlFile", ttlFileName);

        // Embed TTL and JSON-LD content for the viewers
        TemplateEngine.embedSourceViewers(ttlContent, meta.namespaceUri, data);

        return engine.renderPage("viewpoints", data);
    }

    private List<ViewpointInfo> queryViewpoints(RepositoryConnection conn, String g) {
        Map<String, ViewpointInfo> vpMap = new LinkedHashMap<>();

        String query = "SELECT ?vp ?label ?def WHERE { GRAPH <" + g + "> { "
                + "?vp a <" + ARCH + "Viewpoint> . "
                + "OPTIONAL { ?vp <" + SKOS + "prefLabel> ?label } "
                + "OPTIONAL { ?vp <" + SKOS + "definition> ?def } "
                + "} } ORDER BY ?label";

        try (var result = conn.prepareTupleQuery(query).evaluate()) {
            while (result.hasNext()) {
                var bs = result.next();
                String uri = str(bs, "vp");
                ViewpointInfo vp = vpMap.computeIfAbsent(uri, k -> new ViewpointInfo());
                vp.uri = uri;
                vp.label = str(bs, "label");
                vp.definition = str(bs, "def");
            }
        }

        for (var vp : vpMap.values()) {
            queryLabels(conn, g, vp.uri, ARCH + "viewpointHasPurpose", vp.purposes);
            queryLabels(conn, g, vp.uri, ARCH + "viewpointFramesConcern", vp.concerns);
            queryUris(conn, g, vp.uri, ARCH + "includesConcept", vp.concepts);
            String vtQuery = "SELECT ?vt WHERE { GRAPH <" + g + "> { <" + vp.uri + "> <" + ARCH + "viewType> ?vt } }";
            try (var result = conn.prepareTupleQuery(vtQuery).evaluate()) {
                List<String> types = new ArrayList<>();
                while (result.hasNext()) types.add(localName(result.next().getValue("vt").stringValue()));
                vp.viewType = String.join(", ", types);
            }
        }
        return new ArrayList<>(vpMap.values());
    }

    private void queryLabels(RepositoryConnection conn, String g, String subjectUri, String property, List<String> target) {
        String query = "SELECT ?obj ?label WHERE { GRAPH <" + g + "> { "
                + "<" + subjectUri + "> <" + property + "> ?obj . "
                + "OPTIONAL { ?obj <" + SKOS + "prefLabel> ?label } "
                + "} }";
        try (var result = conn.prepareTupleQuery(query).evaluate()) {
            while (result.hasNext()) {
                var bs = result.next();
                String label = str(bs, "label");
                if (label.isEmpty()) label = localName(str(bs, "obj"));
                target.add(label);
            }
        }
    }

    private void queryUris(RepositoryConnection conn, String g, String subjectUri, String property, List<String> target) {
        String query = "SELECT ?obj WHERE { GRAPH <" + g + "> { <" + subjectUri + "> <" + property + "> ?obj } }";
        try (var result = conn.prepareTupleQuery(query).evaluate()) {
            while (result.hasNext()) target.add(result.next().getValue("obj").stringValue());
        }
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

    private String toAnchor(String s) {
        return localName(s).replaceAll("[^a-zA-Z0-9_-]", "_");
    }

    static class ViewpointInfo {
        String uri = "", label = "", definition = "", viewType = "";
        List<String> purposes = new ArrayList<>(), concerns = new ArrayList<>(), concepts = new ArrayList<>();
    }
}
