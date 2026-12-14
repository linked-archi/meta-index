package archi.docgen.renderer;

import archi.docgen.*;
import org.eclipse.rdf4j.model.IRI;
import org.eclipse.rdf4j.repository.RepositoryConnection;

import java.io.IOException;
import java.util.*;

/**
 * The page of a question set (arch:QuestionSet): its model questions by stage, each with what it answers
 * and does not prove, the concerns, stakeholders and viewpoints it is bound to, its parameters, and its
 * SPARQL.
 */
public class QuestionSetDocRenderer {

    private static final String ARCH = "https://meta.linked.archi/core#";
    private static final String SKOS = "http://www.w3.org/2004/02/skos/core#";
    private static final String DCTERMS = "http://purl.org/dc/terms/";
    private static final String SH = "http://www.w3.org/ns/shacl#";

    /** The stages in the order an investigation moves through them (arch:QuestionStageScheme). */
    private static final List<String> STAGES = List.of(
            "OrientationStage", "ResolutionStage", "DiscoveryStage", "AnalysisStage",
            "EnrichmentStage", "QualityStage", "ViewsStage");

    private final TemplateEngine engine;

    public QuestionSetDocRenderer(TemplateEngine engine) {
        this.engine = engine;
    }

    public String render(RepositoryConnection conn, IRI graphIRI, MetadataExtractor.Metadata meta,
                         CrossReferenceResolver xref, String ttlFileName, String ttlContent) throws IOException {
        String g = graphIRI.stringValue();
        Map<String, List<Map<String, Object>>> byStage = new LinkedHashMap<>();
        for (String stage : STAGES) byStage.put(stage, new ArrayList<>());
        byStage.put("", new ArrayList<>());

        String query = "SELECT ?q ?label ?id ?desc ?answers ?notProve ?stage ?finding ?severity ?focus ?dataset ?select WHERE { GRAPH <" + g + "> { "
                + "?q a <" + ARCH + "ModelQuestion> . "
                + "OPTIONAL { ?q <" + SKOS + "prefLabel> ?label } "
                + "OPTIONAL { ?q <" + DCTERMS + "identifier> ?id } "
                + "OPTIONAL { ?q <" + DCTERMS + "description> ?desc } "
                + "OPTIONAL { ?q <" + ARCH + "answers> ?answers } "
                + "OPTIONAL { ?q <" + ARCH + "doesNotProve> ?notProve } "
                + "OPTIONAL { ?q <" + ARCH + "questionStage> ?stage } "
                + "OPTIONAL { ?q <" + ARCH + "resultIsFinding> ?finding } "
                + "OPTIONAL { ?q <" + ARCH + "findingSeverity> ?severity } "
                + "OPTIONAL { ?q <" + ARCH + "findingFocus> ?focus } "
                + "OPTIONAL { ?q <" + ARCH + "requiresDataset> ?dataset } "
                + "OPTIONAL { ?q <" + SH + "select> ?select } "
                + "} } ORDER BY ?label";

        Set<String> seen = new HashSet<>();
        try (var result = conn.prepareTupleQuery(query).evaluate()) {
            while (result.hasNext()) {
                var bs = result.next();
                String uri = str(bs, "q");
                if (!seen.add(uri)) continue;
                Map<String, Object> q = new HashMap<>();
                q.put("anchor", localName(uri));
                q.put("label", str(bs, "label"));
                q.put("identifier", str(bs, "id"));
                q.put("description", str(bs, "desc"));
                q.put("answers", str(bs, "answers"));
                q.put("doesNotProve", str(bs, "notProve"));
                boolean finding = "true".equals(str(bs, "finding"));
                q.put("finding", finding);
                q.put("severity", finding ? localName(str(bs, "severity")) : "");
                q.put("focus", str(bs, "focus"));
                q.put("dataset", str(bs, "dataset").endsWith("ModelAndMetamodelDataset") ? "Model and metamodel" : "Model data");
                q.put("query", dedent(str(bs, "select")));
                q.put("concerns", links(conn, g, uri, ARCH + "questionAddressesConcern", xref));
                q.put("stakeholders", links(conn, g, uri, ARCH + "questionTargetsStakeholder", xref));
                q.put("viewpoints", links(conn, g, uri, ARCH + "questionFitsViewpoint", xref));
                q.put("purposes", links(conn, g, uri, ARCH + "questionHasPurpose", xref));
                q.put("parameters", parameters(conn, g, uri));
                String stage = localName(str(bs, "stage"));
                byStage.computeIfAbsent(STAGES.contains(stage) ? stage : "", k -> new ArrayList<>()).add(q);
            }
        }

        List<Map<String, Object>> stages = new ArrayList<>();
        int count = 0;
        for (var entry : byStage.entrySet()) {
            if (entry.getValue().isEmpty()) continue;
            count += entry.getValue().size();
            String name = entry.getKey().isEmpty() ? "Other" : entry.getKey().replace("Stage", "");
            stages.add(Map.of("stage", name, "questions", entry.getValue()));
        }

        Map<String, Object> data = new HashMap<>();
        data.put("title", meta.title == null ? "Question Set" : meta.title);
        data.put("assetTypeLabel", "Question Set");
        data.put("meta", meta);
        data.put("stages", stages);
        data.put("questionCount", count);
        data.put("ttlFile", ttlFileName);
        TemplateEngine.embedSourceViewers(ttlContent, meta.namespaceUri, data);
        return engine.renderPage("questions", data);
    }

    private List<Map<String, Object>> parameters(RepositoryConnection conn, String g, String uri) {
        List<Map<String, Object>> params = new ArrayList<>();
        String query = "SELECT ?path ?optional ?order ?desc WHERE { GRAPH <" + g + "> { "
                + "<" + uri + "> <" + SH + "parameter> ?p . ?p <" + SH + "path> ?path . "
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

    private List<String> links(RepositoryConnection conn, String g, String uri, String property, CrossReferenceResolver xref) {
        List<String> links = new ArrayList<>();
        String query = "SELECT ?o WHERE { GRAPH <" + g + "> { <" + uri + "> <" + property + "> ?o } } ORDER BY ?o";
        try (var result = conn.prepareTupleQuery(query).evaluate()) {
            while (result.hasNext()) {
                String o = result.next().getValue("o").stringValue();
                links.add(xref.resolve(o, localName(o)));
            }
        }
        return links;
    }

    /** The query as written, without the indentation the Turtle long string adds. */
    private static String dedent(String text) {
        String[] lines = text.replaceAll("^\\s*\\n", "").replaceAll("\\s+$", "").split("\n");
        int cut = Integer.MAX_VALUE;
        for (String line : lines) {
            if (line.isBlank()) continue;
            int indent = 0;
            while (indent < line.length() && line.charAt(indent) == ' ') indent++;
            cut = Math.min(cut, indent);
        }
        if (cut == Integer.MAX_VALUE) cut = 0;
        StringBuilder out = new StringBuilder();
        for (String line : lines) out.append(line.length() >= cut ? line.substring(cut) : line.strip()).append('\n');
        return out.toString().stripTrailing();
    }

    private String str(org.eclipse.rdf4j.query.BindingSet bs, String name) {
        var v = bs.getValue(name);
        return v != null ? v.stringValue() : "";
    }

    private static String localName(String uri) {
        int h = uri.lastIndexOf('#');
        if (h >= 0) return uri.substring(h + 1);
        int s = uri.lastIndexOf('/');
        if (s >= 0) return uri.substring(s + 1);
        return uri;
    }
}
