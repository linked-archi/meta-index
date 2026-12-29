package archi.docgen.renderer;

import archi.docgen.*;
import org.eclipse.rdf4j.model.IRI;
import org.eclipse.rdf4j.model.Resource;
import org.eclipse.rdf4j.model.Value;
import org.eclipse.rdf4j.model.vocabulary.RDF;
import org.eclipse.rdf4j.repository.RepositoryConnection;

import java.io.IOException;
import java.util.*;

public class SkosDocRenderer {

    private static final String SKOS = "http://www.w3.org/2004/02/skos/core#";
    private static final String RDFS = "http://www.w3.org/2000/01/rdf-schema#";
    private static final String DCTERMS = "http://purl.org/dc/terms/";
    private final TemplateEngine engine;

    public SkosDocRenderer(TemplateEngine engine) {
        this.engine = engine;
    }

    public String render(RepositoryConnection conn, IRI graphIRI, MetadataExtractor.Metadata meta, CrossReferenceResolver xref, String ttlFileName) throws IOException {
        return render(conn, graphIRI, meta, xref, ttlFileName, null);
    }

    public String render(RepositoryConnection conn, IRI graphIRI, MetadataExtractor.Metadata meta, CrossReferenceResolver xref, String ttlFileName, String ttlContent) throws IOException {
        String g = graphIRI.stringValue();
        List<SchemeTree> schemes = buildSchemes(conn, g);
        // Collect scheme namespaces for cross-namespace detection
        Set<String> schemeNamespaces = new HashSet<>();
        for (var st : schemes) {
            schemeNamespaces.add(namespaceOf(st.uri));
        }

        String jsonData = serializeToJson(schemes, schemeNamespaces);

        // Build template data for static list
        List<Map<String, Object>> schemeData = new ArrayList<>();
        for (var st : schemes) {
            Map<String, Object> sd = new HashMap<>();
            sd.put("label", st.label.isEmpty() ? localName(st.uri) : st.label);
            sd.put("definition", st.definition);
            sd.put("children", conceptsToData(st.children));
            schemeData.add(sd);
        }

        String extraHead = "<script src=\"https://d3js.org/d3.v7.min.js\"></script>\n"
                + "<script type=\"application/json\" id=\"tree-data\">\n" + jsonData + "\n</script>\n";

        // Embed TTL content for the viewer if available
        boolean hasJsonLd = false;
        if (ttlContent != null && !ttlContent.isEmpty()) {
            // Escape for safe embedding in a script tag
            String escapedTtl = ttlContent.replace("\\", "\\\\").replace("`", "\\`").replace("${", "\\${").replace("</script>", "<\\/script>");
            extraHead += "<script type=\"text/plain\" id=\"ttl-source\">\n" + escapedTtl + "\n</script>\n";

            // Convert to JSON-LD and embed
            String jsonLdContent = TurtleToJsonLdConverter.convert(ttlContent, meta.namespaceUri != null ? meta.namespaceUri : "");
            if (jsonLdContent != null && !jsonLdContent.isEmpty()) {
                String escapedJsonLd = jsonLdContent.replace("</script>", "<\\/script>");
                extraHead += "<script type=\"text/plain\" id=\"jsonld-source\">\n" + escapedJsonLd + "\n</script>\n";
                hasJsonLd = true;
            }
        }

        // Read the D3 script template
        String d3Script;
        try (var is = getClass().getResourceAsStream("/templates/skos-d3.hbs")) {
            d3Script = is != null ? new String(is.readAllBytes()) : "";
        }

        Map<String, Object> data = new HashMap<>();
        data.put("title", meta.title == null ? "SKOS Taxonomy" : meta.title);
        data.put("assetTypeLabel", "SKOS Taxonomy");
        data.put("meta", meta);
        data.put("extraHead", extraHead);
        data.put("staticListHtml", buildStaticListHtml(schemes, xref) + buildCollectionsHtml(conn, g));
        data.put("d3Script", d3Script);
        data.put("ttlFile", ttlFileName);
        data.put("hasTtlViewer", ttlContent != null && !ttlContent.isEmpty());
        data.put("hasJsonLdViewer", hasJsonLd);

        // Render body from skos template, then append D3 script
        String html = engine.renderPage("skos", data);
        // Inject D3 script before closing </body>
        html = html.replace("</body>", d3Script + "\n</body>");
        return html;
    }

    private String buildStaticListHtml(List<SchemeTree> schemes) {
        return buildStaticListHtml(schemes, null);
    }

    private String buildStaticListHtml(List<SchemeTree> schemes, CrossReferenceResolver xref) {
        // Collect scheme namespaces to detect cross-namespace concepts
        Set<String> schemeNamespaces = new HashSet<>();
        for (var st : schemes) {
            schemeNamespaces.add(namespaceOf(st.uri));
        }

        StringBuilder sb = new StringBuilder();
        // Add the expand/collapse toggle script
        sb.append("<script>\n");
        sb.append("function toggleConcept(el) {\n");
        sb.append("  const children = el.parentElement.querySelector('.concept-children');\n");
        sb.append("  const arrow = el.querySelector('.arrow');\n");
        sb.append("  if (children) {\n");
        sb.append("    const hidden = children.style.display === 'none';\n");
        sb.append("    children.style.display = hidden ? 'block' : 'none';\n");
        sb.append("    arrow.textContent = hidden ? '▼' : '▶';\n");
        sb.append("  }\n");
        sb.append("}\n");
        sb.append("function expandAll() { document.querySelectorAll('.concept-children').forEach(e => e.style.display='block'); document.querySelectorAll('.arrow').forEach(e => e.textContent='▼'); }\n");
        sb.append("function collapseAll() { document.querySelectorAll('.concept-children').forEach(e => e.style.display='none'); document.querySelectorAll('.arrow').forEach(e => e.textContent='▶'); }\n");
        sb.append("</script>\n");
        sb.append("<div style=\"margin-bottom:0.8rem;\"><button onclick=\"expandAll()\" class=\"view-toggle\" style=\"padding:0.3rem 0.8rem;border:1px solid #1565c0;background:white;color:#1565c0;border-radius:4px;cursor:pointer;font-size:0.82rem;margin-right:0.4rem;\">Expand All</button>");
        sb.append("<button onclick=\"collapseAll()\" class=\"view-toggle\" style=\"padding:0.3rem 0.8rem;border:1px solid #1565c0;background:white;color:#1565c0;border-radius:4px;cursor:pointer;font-size:0.82rem;\">Collapse All</button></div>\n");

        Set<String> anchors = new HashSet<>();
        for (var st : schemes) {
            sb.append("<h3").append(anchorAttribute(st.uri, anchors)).append(">").append(esc(st.label.isEmpty() ? localName(st.uri) : st.label)).append("</h3>\n");
            if (!st.definition.isEmpty()) sb.append("<p style=\"margin:0.4rem 0 0.8rem 0;color:#555;\">").append(esc(st.definition)).append("</p>\n");
            sb.append("<ul class=\"concept-tree\">\n");
            for (var cn : st.children) buildConceptItem(sb, cn, 0, schemeNamespaces, anchors, xref);
            sb.append("</ul>\n");
        }
        return sb.toString();
    }

    /**
     * Returns the id attribute that makes a link to a term land on its entry. A concept with two broader
     * concepts is listed twice, and an id may occur only once in a page, so the second entry gets none.
     * An IRI without a local name, such as that of a scheme that is the ontology itself, gets none either.
     */
    private String anchorAttribute(String uri, Set<String> anchors) {
        String name = localName(uri);
        return name.isEmpty() || !anchors.add(name) ? "" : " id=\"" + esc(name) + "\"";
    }

    /**
     * The graph's ordered collections — skos:OrderedCollection, members in skos:memberList order — such as
     * ArchiMate's order of relationship strength. They are not concepts, so the concept trees above do not
     * reach them. Each gets a numbered list and an anchor, so a concept's link to one lands on it.
     */
    private String buildCollectionsHtml(RepositoryConnection conn, String g) {
        String query = "SELECT ?collection WHERE { GRAPH <" + g + "> { ?collection a <" + SKOS + "OrderedCollection> } } ORDER BY ?collection";
        List<String> collections = new ArrayList<>();
        try (var result = conn.prepareTupleQuery(query).evaluate()) {
            while (result.hasNext()) {
                Value v = result.next().getValue("collection");
                if (v instanceof IRI) collections.add(v.stringValue());
            }
        }
        if (collections.isEmpty()) return "";

        StringBuilder sb = new StringBuilder("<h3>Ordered Collections</h3>\n");
        for (String uri : collections) {
            String label = querySingleValue(conn, g, uri, SKOS + "prefLabel");
            String definition = querySingleValue(conn, g, uri, SKOS + "definition");
            String source = querySingleValue(conn, g, uri, DCTERMS + "source");
            sb.append("<div id=\"").append(esc(localName(uri))).append("\" class=\"ordered-collection\" style=\"margin:0.6rem 0;\">\n");
            sb.append("  <strong>").append(esc(label.isEmpty() ? localName(uri) : label)).append("</strong>\n");
            if (!definition.isEmpty()) {
                sb.append("  <div style=\"color:#555;font-size:0.88rem;\">").append(esc(definition)).append("</div>\n");
            }
            sb.append("  <ol style=\"margin:0.3rem 0 0.3rem 1.4rem;font-size:0.88rem;\">\n");
            for (String member : listMembers(conn, g, uri)) {
                sb.append("    <li><a href=\"").append(esc(member)).append("\" target=\"_blank\" rel=\"noopener\">")
                        .append(esc(localName(member))).append("</a></li>\n");
            }
            sb.append("  </ol>\n");
            if (!source.isEmpty()) detailRowLink(sb, "Source", source);
            sb.append("  <div style=\"color:#aaa;font-size:0.75rem;font-family:monospace;\">").append(esc(uri)).append("</div>\n");
            sb.append("</div>\n");
        }
        return sb.toString();
    }

    /** An ordered collection's members, in order: its skos:memberList, walked by rdf:first and rdf:rest. */
    private List<String> listMembers(RepositoryConnection conn, String g, String collection) {
        var vf = conn.getValueFactory();
        IRI graph = vf.createIRI(g);
        List<String> members = new ArrayList<>();
        Value node = objectOf(conn, vf.createIRI(collection), vf.createIRI(SKOS + "memberList"), graph);
        // Bounded, so a malformed list that loops back on itself cannot hang the generator.
        for (int i = 0; i < 1000 && node instanceof Resource r && !RDF.NIL.equals(r); i++) {
            Value member = objectOf(conn, r, RDF.FIRST, graph);
            if (member != null) members.add(member.stringValue());
            node = objectOf(conn, r, RDF.REST, graph);
        }
        return members;
    }

    private Value objectOf(RepositoryConnection conn, Resource subject, IRI predicate, IRI graph) {
        try (var statements = conn.getStatements(subject, predicate, null, graph)) {
            return statements.hasNext() ? statements.next().getObject() : null;
        }
    }

    private void buildConceptItem(StringBuilder sb, ConceptNode cn, int depth, Set<String> schemeNamespaces, Set<String> anchors, CrossReferenceResolver xref) {
        String label = cn.label.isEmpty() ? localName(cn.uri) : cn.label;
        boolean hasChildren = !cn.children.isEmpty();
        boolean expanded = depth < 3; // match the D3 tree: 3 levels expanded
        boolean isExternal = isExternalConcept(cn.uri, schemeNamespaces);

        // A concept of another namespace is described on that namespace's own page.
        sb.append("<li class=\"concept-item\"").append(isExternal ? "" : anchorAttribute(cn.uri, anchors)).append(">\n");

        // Clickable header with arrow
        sb.append("  <div class=\"concept-header\" onclick=\"toggleConcept(this)\" style=\"cursor:pointer;padding:0.3rem 0;\">");
        if (hasChildren) {
            sb.append("<span class=\"arrow\" style=\"display:inline-block;width:1em;font-size:0.75rem;color:#999;\">").append(expanded ? "▼" : "▶").append("</span>");
        } else {
            sb.append("<span style=\"display:inline-block;width:1em;\"></span>");
        }
        // Notation badge
        if (!cn.notation.isEmpty()) {
            sb.append("<code style=\"background:#e3f2fd;color:#0d47a1;padding:0.1rem 0.4rem;border-radius:3px;font-size:0.78rem;margin-right:0.4rem;\">").append(esc(cn.notation)).append("</code>");
        }
        // Label — link to IRI if external namespace
        if (isExternal) {
            sb.append("<a href=\"").append(esc(cn.uri)).append("\" target=\"_blank\" rel=\"noopener\" style=\"color:#1565c0;text-decoration:none;\"><strong>").append(esc(label)).append("</strong></a>");
            sb.append(" <span style=\"font-size:0.72rem;color:#999;\" title=\"External concept\">↗</span>");
        } else {
            sb.append("<strong>").append(esc(label)).append("</strong>");
        }
        // Alt labels
        for (String alt : cn.altLabels) {
            sb.append(" <span style=\"color:#888;font-size:0.82rem;\">(").append(esc(alt)).append(")</span>");
        }
        sb.append("</div>\n");

        // Detail panel — always visible
        boolean hasDetails = !cn.definition.isEmpty() || !cn.scopeNote.isEmpty() || !cn.editorialNote.isEmpty()
                || !cn.example.isEmpty() || !cn.seeAlso.isEmpty() || !cn.related.isEmpty()
                || !cn.exactMatch.isEmpty() || !cn.closeMatch.isEmpty()
                || !cn.changeNote.isEmpty() || !cn.historyNote.isEmpty()
                || !cn.usesNotationSet.isEmpty();

        if (hasDetails) {
            sb.append("  <div class=\"concept-details\" style=\"margin-left:1.2rem;padding:0.2rem 0 0.4rem 0;font-size:0.88rem;\">\n");
            if (!cn.definition.isEmpty()) {
                sb.append("    <div style=\"color:#555;margin-bottom:0.2rem;\">").append(esc(cn.definition)).append("</div>\n");
            }
            if (!cn.scopeNote.isEmpty()) detailRow(sb, "Scope Note", cn.scopeNote);
            if (!cn.editorialNote.isEmpty()) detailRow(sb, "Editorial Note", cn.editorialNote);
            if (!cn.example.isEmpty()) detailRow(sb, "Example", cn.example);
            if (!cn.changeNote.isEmpty()) detailRow(sb, "Change Note", cn.changeNote);
            if (!cn.historyNote.isEmpty()) detailRow(sb, "History Note", cn.historyNote);
            if (!cn.seeAlso.isEmpty()) detailRowLink(sb, "See Also", cn.seeAlso);
            if (!cn.related.isEmpty()) detailRowLinks(sb, "Related", cn.related);
            if (!cn.exactMatch.isEmpty()) detailRowLinks(sb, "Exact Match", cn.exactMatch);
            if (!cn.closeMatch.isEmpty()) detailRowLinks(sb, "Close Match", cn.closeMatch);
            if (!cn.broadMatch.isEmpty()) detailRowLinks(sb, "Broad Match", cn.broadMatch);
            if (!cn.narrowMatch.isEmpty()) detailRowLinks(sb, "Narrow Match", cn.narrowMatch);
            // Notation set reference
            if (!cn.usesNotationSet.isEmpty()) {
                sb.append("    <div style=\"margin-top:0.3rem;font-size:0.82rem;color:#555;\"><span style=\"color:#777;font-size:0.78rem;\">Notation Set:</span> ");
                if (xref != null) {
                    sb.append(xref.resolveRelative(cn.usesNotationSet, localName(cn.usesNotationSet)));
                } else {
                    sb.append("<a href=\"").append(esc(cn.usesNotationSet)).append("\">").append(esc(localName(cn.usesNotationSet))).append("</a>");
                }
                sb.append("</div>\n");
            }
            // URI
            sb.append("    <div style=\"color:#aaa;font-size:0.75rem;font-family:monospace;\">").append(esc(cn.uri)).append("</div>\n");
            sb.append("  </div>\n");
        }

        // Children (collapsible)
        if (hasChildren) {
            sb.append("  <ul class=\"concept-children\" style=\"display:").append(expanded ? "block" : "none").append(";\">\n");
            for (var child : cn.children) buildConceptItem(sb, child, depth + 1, schemeNamespaces, anchors, xref);
            sb.append("  </ul>\n");
        }

        sb.append("</li>\n");
    }

    private void detailRow(StringBuilder sb, String label, String value) {
        sb.append("    <div style=\"color:#666;font-size:0.82rem;\"><em>").append(esc(label)).append(":</em> ").append(esc(value)).append("</div>\n");
    }

    private void detailRowLink(StringBuilder sb, String label, String uri) {
        sb.append("    <div style=\"color:#666;font-size:0.82rem;\"><em>").append(esc(label)).append(":</em> <a href=\"").append(esc(uri)).append("\" target=\"_blank\" rel=\"noopener\">").append(esc(localName(uri))).append("</a></div>\n");
    }

    private void detailRowLinks(StringBuilder sb, String label, List<String> uris) {
        sb.append("    <div style=\"color:#666;font-size:0.82rem;\"><em>").append(esc(label)).append(":</em> ");
        for (int i = 0; i < uris.size(); i++) {
            if (i > 0) sb.append(", ");
            String u = uris.get(i);
            if (u.startsWith("http")) {
                sb.append("<a href=\"").append(esc(u)).append("\" target=\"_blank\" rel=\"noopener\">").append(esc(localName(u))).append("</a>");
            } else {
                sb.append(esc(u));
            }
        }
        sb.append("</div>\n");
    }

    private String esc(String s) {
        if (s == null) return "";
        return s.replace("&", "&amp;").replace("<", "&lt;").replace(">", "&gt;").replace("\"", "&quot;");
    }

    private List<Map<String, Object>> conceptsToData(List<ConceptNode> concepts) {
        List<Map<String, Object>> list = new ArrayList<>();
        for (var cn : concepts) {
            Map<String, Object> m = new HashMap<>();
            m.put("label", cn.label.isEmpty() ? localName(cn.uri) : cn.label);
            m.put("definition", cn.definition);
            m.put("children", conceptsToData(cn.children));
            list.add(m);
        }
        return list;
    }

    private List<SchemeTree> buildSchemes(RepositoryConnection conn, String g) {
        List<SchemeTree> schemes = new ArrayList<>();
        String schemeQuery = "SELECT ?scheme ?label ?def WHERE { GRAPH <" + g + "> { "
                + "?scheme a <" + SKOS + "ConceptScheme> . "
                + "OPTIONAL { ?scheme <" + SKOS + "prefLabel> ?label } "
                + "OPTIONAL { ?scheme <" + SKOS + "definition> ?def } "
                + "} }";
        try (var result = conn.prepareTupleQuery(schemeQuery).evaluate()) {
            while (result.hasNext()) {
                var bs = result.next();
                SchemeTree st = new SchemeTree();
                st.uri = str(bs, "scheme");
                st.label = str(bs, "label");
                st.definition = str(bs, "def");
                st.children = getTopConcepts(conn, g, st.uri);
                schemes.add(st);
            }
        }
        return schemes;
    }

    private List<ConceptNode> getTopConcepts(RepositoryConnection conn, String g, String schemeUri) {
        List<ConceptNode> tops = new ArrayList<>();
        String query = "SELECT DISTINCT ?concept WHERE { GRAPH <" + g + "> { "
                + "{ <" + schemeUri + "> <" + SKOS + "hasTopConcept> ?concept } "
                + "UNION "
                + "{ ?concept <" + SKOS + "topConceptOf> <" + schemeUri + "> } "
                + "} }";
        try (var result = conn.prepareTupleQuery(query).evaluate()) {
            while (result.hasNext()) {
                String conceptUri = result.next().getValue("concept").stringValue();
                ConceptNode cn = loadConceptDetails(conn, g, conceptUri);
                cn.children = getNarrower(conn, g, cn.uri, new HashSet<>());
                tops.add(cn);
            }
        }
        return tops;
    }

    private List<ConceptNode> getNarrower(RepositoryConnection conn, String g, String conceptUri, Set<String> visited) {
        if (visited.contains(conceptUri)) return List.of();
        visited.add(conceptUri);
        List<ConceptNode> children = new ArrayList<>();
        // Follow both skos:narrower (parent→child) and inverse skos:broader (child→parent)
        String query = "SELECT DISTINCT ?concept WHERE { GRAPH <" + g + "> { "
                + "{ <" + conceptUri + "> <" + SKOS + "narrower> ?concept } "
                + "UNION "
                + "{ ?concept <" + SKOS + "broader> <" + conceptUri + "> } "
                + "} }";
        try (var result = conn.prepareTupleQuery(query).evaluate()) {
            while (result.hasNext()) {
                String childUri = result.next().getValue("concept").stringValue();
                ConceptNode cn = loadConceptDetails(conn, g, childUri);
                cn.children = getNarrower(conn, g, cn.uri, visited);
                children.add(cn);
            }
        }
        return children;
    }

    /** Load all SKOS properties for a single concept */
    private ConceptNode loadConceptDetails(RepositoryConnection conn, String g, String uri) {
        ConceptNode cn = new ConceptNode();
        cn.uri = uri;

        // Core properties
        cn.label = querySingleValue(conn, g, uri, SKOS + "prefLabel");
        cn.definition = querySingleValue(conn, g, uri, SKOS + "definition");
        cn.notation = querySingleValue(conn, g, uri, SKOS + "notation");
        cn.seeAlso = querySingleValue(conn, g, uri, RDFS + "seeAlso");

        // Notes
        cn.scopeNote = querySingleValue(conn, g, uri, SKOS + "scopeNote");
        cn.editorialNote = querySingleValue(conn, g, uri, SKOS + "editorialNote");
        cn.example = querySingleValue(conn, g, uri, SKOS + "example");
        cn.changeNote = querySingleValue(conn, g, uri, SKOS + "changeNote");
        cn.historyNote = querySingleValue(conn, g, uri, SKOS + "historyNote");

        // Alternative labels
        cn.altLabels = queryMultiValues(conn, g, uri, SKOS + "altLabel");

        // Notation set reference (arch:usesNotationSet)
        cn.usesNotationSet = querySingleValue(conn, g, uri, "https://meta.linked.archi/core#usesNotationSet");

        // Mapping relations
        cn.related = queryMultiValues(conn, g, uri, SKOS + "related");
        cn.exactMatch = queryMultiValues(conn, g, uri, SKOS + "exactMatch");
        cn.closeMatch = queryMultiValues(conn, g, uri, SKOS + "closeMatch");
        cn.broadMatch = queryMultiValues(conn, g, uri, SKOS + "broadMatch");
        cn.narrowMatch = queryMultiValues(conn, g, uri, SKOS + "narrowMatch");

        return cn;
    }

    private String querySingleValue(RepositoryConnection conn, String g, String uri, String property) {
        String q = "SELECT ?val WHERE { GRAPH <" + g + "> { <" + uri + "> <" + property + "> ?val } } LIMIT 1";
        try (var result = conn.prepareTupleQuery(q).evaluate()) {
            if (result.hasNext()) return result.next().getValue("val").stringValue();
        }
        return "";
    }

    private List<String> queryMultiValues(RepositoryConnection conn, String g, String uri, String property) {
        List<String> vals = new ArrayList<>();
        String q = "SELECT ?val WHERE { GRAPH <" + g + "> { <" + uri + "> <" + property + "> ?val } }";
        try (var result = conn.prepareTupleQuery(q).evaluate()) {
            while (result.hasNext()) vals.add(result.next().getValue("val").stringValue());
        }
        return vals;
    }

    private String serializeToJson(List<SchemeTree> schemes, Set<String> schemeNamespaces) {
        // Collect all top concepts across all schemes
        List<ConceptNode> allTopConcepts = new ArrayList<>();
        for (var st : schemes) allTopConcepts.addAll(st.children);

        if (allTopConcepts.size() == 1) {
            // Single top concept — use it as root directly
            return conceptToJson(allTopConcepts.get(0), schemeNamespaces);
        }
        // Multiple top concepts — group under a virtual root using the scheme name
        String rootName = schemes.size() == 1
            ? (schemes.get(0).label.isEmpty() ? localName(schemes.get(0).uri) : schemes.get(0).label)
            : "Concept Schemes";
        StringBuilder sb = new StringBuilder("{\"name\":").append(jsonStr(rootName)).append(",\"children\":[");
        for (int i = 0; i < allTopConcepts.size(); i++) {
            if (i > 0) sb.append(",");
            sb.append(conceptToJson(allTopConcepts.get(i), schemeNamespaces));
        }
        return sb.append("]}").toString();
    }

    private String schemeToJson(SchemeTree st, Set<String> schemeNamespaces) {
        StringBuilder sb = new StringBuilder();
        sb.append("{\"name\":").append(jsonStr(st.label.isEmpty() ? localName(st.uri) : st.label));
        sb.append(",\"uri\":").append(jsonStr(st.uri));
        if (!st.definition.isEmpty()) sb.append(",\"definition\":").append(jsonStr(st.definition));
        if (!st.children.isEmpty()) {
            sb.append(",\"children\":[");
            for (int i = 0; i < st.children.size(); i++) {
                if (i > 0) sb.append(",");
                sb.append(conceptToJson(st.children.get(i), schemeNamespaces));
            }
            sb.append("]");
        }
        return sb.append("}").toString();
    }

    private String conceptToJson(ConceptNode cn, Set<String> schemeNamespaces) {
        StringBuilder sb = new StringBuilder();
        sb.append("{\"name\":").append(jsonStr(cn.label.isEmpty() ? localName(cn.uri) : cn.label));
        sb.append(",\"uri\":").append(jsonStr(cn.uri));
        if (isExternalConcept(cn.uri, schemeNamespaces)) sb.append(",\"external\":true");
        if (!cn.definition.isEmpty()) sb.append(",\"definition\":").append(jsonStr(cn.definition));
        if (!cn.notation.isEmpty()) sb.append(",\"notation\":").append(jsonStr(cn.notation));
        if (!cn.seeAlso.isEmpty()) sb.append(",\"seeAlso\":").append(jsonStr(cn.seeAlso));
        if (!cn.altLabels.isEmpty()) {
            sb.append(",\"altLabels\":[");
            for (int i = 0; i < cn.altLabels.size(); i++) {
                if (i > 0) sb.append(",");
                sb.append(jsonStr(cn.altLabels.get(i)));
            }
            sb.append("]");
        }
        if (!cn.scopeNote.isEmpty()) sb.append(",\"scopeNote\":").append(jsonStr(cn.scopeNote));
        if (!cn.editorialNote.isEmpty()) sb.append(",\"editorialNote\":").append(jsonStr(cn.editorialNote));
        if (!cn.example.isEmpty()) sb.append(",\"example\":").append(jsonStr(cn.example));
        if (!cn.changeNote.isEmpty()) sb.append(",\"changeNote\":").append(jsonStr(cn.changeNote));
        if (!cn.historyNote.isEmpty()) sb.append(",\"historyNote\":").append(jsonStr(cn.historyNote));
        if (!cn.related.isEmpty()) {
            sb.append(",\"related\":[");
            for (int i = 0; i < cn.related.size(); i++) { if (i > 0) sb.append(","); sb.append(jsonStr(cn.related.get(i))); }
            sb.append("]");
        }
        if (!cn.exactMatch.isEmpty()) {
            sb.append(",\"exactMatch\":[");
            for (int i = 0; i < cn.exactMatch.size(); i++) { if (i > 0) sb.append(","); sb.append(jsonStr(cn.exactMatch.get(i))); }
            sb.append("]");
        }
        if (!cn.closeMatch.isEmpty()) {
            sb.append(",\"closeMatch\":[");
            for (int i = 0; i < cn.closeMatch.size(); i++) { if (i > 0) sb.append(","); sb.append(jsonStr(cn.closeMatch.get(i))); }
            sb.append("]");
        }
        if (!cn.children.isEmpty()) {
            sb.append(",\"children\":[");
            for (int i = 0; i < cn.children.size(); i++) {
                if (i > 0) sb.append(",");
                sb.append(conceptToJson(cn.children.get(i), schemeNamespaces));
            }
            sb.append("]");
        }
        return sb.append("}").toString();
    }

    private String jsonStr(String s) {
        if (s == null) return "\"\"";
        return "\"" + s.replace("\\", "\\\\").replace("\"", "\\\"").replace("\n", "\\n").replace("\r", "") + "\"";
    }

    private String localName(String uri) {
        int h = uri.lastIndexOf('#');
        if (h >= 0) return uri.substring(h + 1);
        int s = uri.lastIndexOf('/');
        if (s >= 0) return uri.substring(s + 1);
        return uri;
    }

    /** Extract namespace from a URI (everything up to and including # or last /) */
    private String namespaceOf(String uri) {
        int h = uri.lastIndexOf('#');
        if (h >= 0) return uri.substring(0, h + 1);
        int s = uri.lastIndexOf('/');
        if (s >= 0) return uri.substring(0, s + 1);
        return uri;
    }

    /** Check if a concept URI belongs to a different namespace than the scheme(s) */
    private boolean isExternalConcept(String conceptUri, Set<String> schemeNamespaces) {
        String conceptNs = namespaceOf(conceptUri);
        return !schemeNamespaces.contains(conceptNs);
    }

    private String str(org.eclipse.rdf4j.query.BindingSet bs, String name) {
        var v = bs.getValue(name);
        return v != null ? v.stringValue() : "";
    }

    static class SchemeTree {
        String uri = "", label = "", definition = "";
        List<ConceptNode> children = new ArrayList<>();
    }

    static class ConceptNode {
        String uri = "", label = "", definition = "", notation = "", seeAlso = "";
        List<String> altLabels = new ArrayList<>();
        String scopeNote = "", editorialNote = "", example = "", changeNote = "", historyNote = "";
        String usesNotationSet = "";
        List<String> related = new ArrayList<>();
        List<String> exactMatch = new ArrayList<>();
        List<String> closeMatch = new ArrayList<>();
        List<String> broadMatch = new ArrayList<>();
        List<String> narrowMatch = new ArrayList<>();
        List<ConceptNode> children = new ArrayList<>();
    }
}
