package archi.docgen.renderer;

import archi.docgen.*;
import org.eclipse.rdf4j.model.IRI;
import org.eclipse.rdf4j.repository.RepositoryConnection;

import java.io.IOException;
import java.util.*;

public class ViewpointDocRenderer {

    private static final String ARCH = "https://meta.linked.archi/core#";
    private static final String SKOS = "http://www.w3.org/2004/02/skos/core#";
    private static final String DCTERMS = "http://purl.org/dc/terms/";
    private static final String RDF = "http://www.w3.org/1999/02/22-rdf-syntax-ns#";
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

        // Each viewpoint stands under its first concern. A viewpoint without a concern stands under the group that its
        // catalogue files it in, such as a phase of the TOGAF ADM. Without a group either, it stands under "Other".
        // A viewpoint in several groups is described under the first of them, and the others link to it.
        Map<Heading, List<ViewpointInfo>> byHeading = new LinkedHashMap<>();
        Map<Heading, List<ViewpointInfo>> byGroup = new LinkedHashMap<>();
        Map<Heading, List<ViewpointInfo>> alsoUnder = new HashMap<>();
        for (Heading group : queryGroups(conn, g)) byGroup.put(group, new ArrayList<>());
        List<ViewpointInfo> other = new ArrayList<>();
        for (var vp : viewpoints) {
            var groupsOf = byGroup.keySet().stream().filter(h -> vp.groups.contains(h.uri())).toList();
            if (!vp.concerns.isEmpty()) {
                byHeading.computeIfAbsent(new Heading(vp.concerns.get(0), vp.concerns.get(0)), k -> new ArrayList<>()).add(vp);
            } else if (!groupsOf.isEmpty()) {
                byGroup.get(groupsOf.get(0)).add(vp);
                for (Heading group : groupsOf.subList(1, groupsOf.size())) {
                    alsoUnder.computeIfAbsent(group, k -> new ArrayList<>()).add(vp);
                }
            } else {
                other.add(vp);
            }
        }
        byHeading.putAll(byGroup);
        byHeading.put(new Heading("Other", "Other"), other);
        byHeading.entrySet().removeIf(e -> e.getValue().isEmpty() && !alsoUnder.containsKey(e.getKey()));

        // Build template data
        List<Map<String, Object>> groups = new ArrayList<>();
        for (var entry : byHeading.entrySet()) {
            Map<String, Object> group = new HashMap<>();
            group.put("heading", entry.getKey().label());
            group.put("anchor", toAnchor(entry.getKey().uri()));

            List<Map<String, Object>> vpList = new ArrayList<>();
            for (var vp : entry.getValue()) {
                Map<String, Object> vpData = new HashMap<>();
                vpData.put("label", vp.label);
                vpData.put("anchor", toAnchor(vp.uri));
                vpData.put("definition", vp.definition);
                vpData.put("purposes", String.join(", ", vp.purposes));
                vpData.put("concerns", String.join(", ", vp.concerns));
                vpData.put("viewType", vp.viewType);
                vpData.put("sources", vp.sources);
                vpData.put("concepts", !vp.concepts.isEmpty());
                List<String> conceptLinks = new ArrayList<>();
                for (String c : vp.concepts) {
                    conceptLinks.add(xref.resolve(c, localName(c)));
                }
                vpData.put("conceptLinks", conceptLinks);
                vpList.add(vpData);
            }
            group.put("viewpoints", vpList);
            List<ViewpointInfo> also = alsoUnder.getOrDefault(entry.getKey(), List.of());
            group.put("alsoHere", links(also));
            List<ViewpointInfo> all = new ArrayList<>(entry.getValue());
            all.addAll(also);
            all.sort(Comparator.comparing(vp -> vp.label));
            group.put("contents", links(all));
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

    /** The label and the anchor of each viewpoint, for a list of links. */
    private List<Map<String, String>> links(List<ViewpointInfo> viewpoints) {
        List<Map<String, String>> links = new ArrayList<>();
        for (var vp : viewpoints) links.add(Map.of("label", vp.label, "anchor", toAnchor(vp.uri)));
        return links;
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
            queryUris(conn, g, vp.uri, SKOS + "broader", vp.groups);
            queryUris(conn, g, vp.uri, DCTERMS + "source", vp.sources);
            String vtQuery = "SELECT ?vt WHERE { GRAPH <" + g + "> { <" + vp.uri + "> <" + ARCH + "viewType> ?vt } }";
            try (var result = conn.prepareTupleQuery(vtQuery).evaluate()) {
                List<String> types = new ArrayList<>();
                while (result.hasNext()) types.add(localName(result.next().getValue("vt").stringValue()));
                vp.viewType = String.join(", ", types);
            }
        }
        return new ArrayList<>(vpMap.values());
    }

    /**
     * Returns the groups that the catalogue files its viewpoints in. If a skos:OrderedCollection lists the groups, they
     * come in its order. Otherwise they are sorted by label.
     */
    private List<Heading> queryGroups(RepositoryConnection conn, String g) {
        // A member's place in the list is the number of list nodes from which it can be reached.
        String query = "SELECT ?group ?label (COUNT(DISTINCT ?node) AS ?place) WHERE { GRAPH <" + g + "> { "
                + "?vp a <" + ARCH + "Viewpoint> ; <" + SKOS + "broader> ?group . "
                + "OPTIONAL { ?group <" + SKOS + "prefLabel> ?label } "
                + "OPTIONAL { ?order <" + SKOS + "memberList>/<" + RDF + "rest>* ?node . ?node <" + RDF + "rest>*/<" + RDF + "first> ?group } "
                + "} } GROUP BY ?group ?label ORDER BY ?place ?label";
        List<Heading> groups = new ArrayList<>();
        try (var result = conn.prepareTupleQuery(query).evaluate()) {
            while (result.hasNext()) {
                var bs = result.next();
                String uri = str(bs, "group"), label = str(bs, "label");
                groups.add(new Heading(uri, label.isEmpty() ? localName(uri) : label));
            }
        }
        return groups;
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

    /** A heading of the page: a concern or a group of the catalogue. The anchor is made from the URI. */
    private record Heading(String uri, String label) {}

    static class ViewpointInfo {
        String uri = "", label = "", definition = "", viewType = "";
        List<String> purposes = new ArrayList<>(), concerns = new ArrayList<>(), concepts = new ArrayList<>();
        List<String> groups = new ArrayList<>(), sources = new ArrayList<>();
    }
}
