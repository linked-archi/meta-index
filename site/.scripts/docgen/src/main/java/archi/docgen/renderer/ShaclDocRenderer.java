package archi.docgen.renderer;

import archi.docgen.*;
import org.eclipse.rdf4j.model.IRI;
import org.eclipse.rdf4j.repository.RepositoryConnection;

import java.io.IOException;
import java.util.*;

public class ShaclDocRenderer {

    private static final String SH = "http://www.w3.org/ns/shacl#";
    private final TemplateEngine engine;

    public ShaclDocRenderer(TemplateEngine engine) {
        this.engine = engine;
    }

    public String render(RepositoryConnection conn, IRI graphIRI, MetadataExtractor.Metadata meta, CrossReferenceResolver xref, String ttlFileName) throws IOException {
        return render(conn, graphIRI, meta, xref, ttlFileName, null);
    }

    public String render(RepositoryConnection conn, IRI graphIRI, MetadataExtractor.Metadata meta, CrossReferenceResolver xref, String ttlFileName, String ttlContent) throws IOException {
        String g = graphIRI.stringValue();
        List<ShapeInfo> propShapes = queryShapes(conn, g);
        List<SparqlShapeInfo> sparqlShapes = querySparqlShapes(conn, g);
        List<SourceTargetPair> sourceTargetPairs = queryTopLevelOrShapes(conn, g);

        // Collect all unique shape names in order
        Set<String> allNames = new LinkedHashSet<>();
        for (var s : propShapes) allNames.add(s.shapeName);
        for (var s : sparqlShapes) allNames.add(s.shapeName);
        for (var s : sourceTargetPairs) allNames.add(s.shapeName);

        // Build shape name list for TOC
        List<Map<String, String>> shapeNames = new ArrayList<>();
        for (String name : allNames) {
            shapeNames.add(Map.of("localName", localName(name), "anchor", toAnchor(name)));
        }

        // Build shape data
        List<Map<String, Object>> shapes = new ArrayList<>();
        Set<String> rendered = new HashSet<>();

        // Group property shapes by shape name
        Map<String, List<ShapeInfo>> propsByShape = new LinkedHashMap<>();
        for (var s : propShapes) propsByShape.computeIfAbsent(s.shapeName, k -> new ArrayList<>()).add(s);

        // Group sparql shapes by shape name
        Map<String, List<SparqlShapeInfo>> sparqlByShape = new LinkedHashMap<>();
        for (var s : sparqlShapes) sparqlByShape.computeIfAbsent(s.shapeName, k -> new ArrayList<>()).add(s);

        // Group source-target pairs by shape name
        Map<String, List<SourceTargetPair>> pairsByShape = new LinkedHashMap<>();
        for (var s : sourceTargetPairs) pairsByShape.computeIfAbsent(s.shapeName, k -> new ArrayList<>()).add(s);

        for (String name : allNames) {
            if (!rendered.add(name)) continue;
            Map<String, Object> shape = new HashMap<>();
            shape.put("localName", localName(name));
            shape.put("anchor", toAnchor(name));

            // Target class link
            List<ShapeInfo> props = propsByShape.getOrDefault(name, List.of());
            String targetClass = props.isEmpty() ? "" : props.get(0).targetClass;
            if (targetClass.isEmpty()) {
                List<SparqlShapeInfo> sqs = sparqlByShape.getOrDefault(name, List.of());
                if (!sqs.isEmpty()) targetClass = sqs.get(0).targetClass;
            }
            if (targetClass.isEmpty()) {
                List<SourceTargetPair> pairs = pairsByShape.getOrDefault(name, List.of());
                if (!pairs.isEmpty()) targetClass = pairs.get(0).targetClass;
            }
            shape.put("targetLink", targetClass.isEmpty() ? "" : xref.resolve(targetClass, localName(targetClass)));

            // Property constraints
            List<Map<String, String>> properties = new ArrayList<>();
            for (var p : props) {
                if (p.propertyPath.isEmpty()) continue;
                if (p.constraintType.isEmpty() && p.constraintValue.isEmpty()) continue;
                properties.add(Map.of(
                    "path", localName(p.propertyPath),
                    "constraintType", p.constraintType,
                    "constraintValue", formatValue(p.constraintValue, xref),
                    "severity", severityLabel(p.severity),
                    "message", p.message
                ));
            }
            shape.put("hasProperties", !properties.isEmpty());
            shape.put("properties", properties);

            // Source-target pair constraints (from top-level sh:or)
            List<SourceTargetPair> pairs = pairsByShape.getOrDefault(name, List.of());
            List<Map<String, String>> sourceTargetRows = new ArrayList<>();
            for (var pair : pairs) {
                sourceTargetRows.add(Map.of(
                    "source", xref.resolve(pair.sourceClass, localName(pair.sourceClass)),
                    "target", formatClassList(pair.targetClasses, xref)
                ));
            }
            shape.put("hasSourceTargetPairs", !sourceTargetRows.isEmpty());
            shape.put("sourceTargetPairs", sourceTargetRows);

            // SPARQL constraints
            List<Map<String, String>> sparqlConstraints = new ArrayList<>();
            for (var sq : sparqlByShape.getOrDefault(name, List.of())) {
                sparqlConstraints.add(Map.of("message", sq.message, "query", sq.sparqlQuery, "severity", severityLabel(sq.severity)));
            }
            shape.put("sparqlConstraints", sparqlConstraints);
            shapes.add(shape);
        }

        Map<String, Object> data = new HashMap<>();
        data.put("title", meta.title == null ? "SHACL Shapes" : meta.title);
        data.put("assetTypeLabel", "SHACL Shapes");
        data.put("meta", meta);
        data.put("shapeNames", shapeNames);
        data.put("shapes", shapes);
        data.put("ttlFile", ttlFileName);

        // Embed TTL and JSON-LD content for the viewers
        TemplateEngine.embedSourceViewers(ttlContent, meta.namespaceUri, data);

        return engine.renderPage("shacl", data);
    }

    private List<ShapeInfo> queryShapes(RepositoryConnection conn, String g) {
        List<ShapeInfo> shapes = new ArrayList<>();
        // Basic property constraints
        String query = "SELECT DISTINCT ?shape ?targetClass ?path ?constraintType ?constraintValue ?severity ?message WHERE { "
                + "GRAPH <" + g + "> { "
                + "?shape a <" + SH + "NodeShape> . "
                + "OPTIONAL { ?shape <" + SH + "targetClass> ?targetClass } "
                + "OPTIONAL { ?shape <" + SH + "property> ?prop . "
                + "  ?prop <" + SH + "path> ?path . "
                + "  { ?prop <" + SH + "minCount> ?constraintValue . BIND(\"minCount\" AS ?constraintType) } UNION "
                + "  { ?prop <" + SH + "maxCount> ?constraintValue . BIND(\"maxCount\" AS ?constraintType) } UNION "
                + "  { ?prop <" + SH + "datatype> ?constraintValue . BIND(\"datatype\" AS ?constraintType) } UNION "
                + "  { ?prop <" + SH + "class> ?constraintValue . BIND(\"class\" AS ?constraintType) } UNION "
                + "  { ?prop <" + SH + "pattern> ?constraintValue . BIND(\"pattern\" AS ?constraintType) } UNION "
                + "  { ?prop <" + SH + "hasValue> ?constraintValue . BIND(\"hasValue\" AS ?constraintType) } UNION "
                + "  { ?prop <" + SH + "in> ?constraintValue . BIND(\"in\" AS ?constraintType) } UNION "
                + "  { ?prop <" + SH + "message> ?message } "
                + "} "
                + "OPTIONAL { ?shape <" + SH + "severity> ?severity } "
                + "} } ORDER BY ?shape ?path";
        try (var result = conn.prepareTupleQuery(query).evaluate()) {
            while (result.hasNext()) {
                var bs = result.next();
                ShapeInfo si = new ShapeInfo();
                si.shapeName = str(bs, "shape");
                si.targetClass = str(bs, "targetClass");
                si.propertyPath = str(bs, "path");
                si.constraintType = str(bs, "constraintType");
                si.constraintValue = str(bs, "constraintValue");
                si.severity = str(bs, "severity");
                si.message = str(bs, "message");
                shapes.add(si);
            }
        }

        // sh:or constraints — extract class values from the RDF list
        String orQuery = "SELECT ?shape ?targetClass ?path ?orClass ?severity ?message WHERE { "
                + "GRAPH <" + g + "> { "
                + "?shape a <" + SH + "NodeShape> . "
                + "OPTIONAL { ?shape <" + SH + "targetClass> ?targetClass } "
                + "?shape <" + SH + "property> ?prop . "
                + "?prop <" + SH + "path> ?path . "
                + "?prop <" + SH + "or> ?orList . "
                + "?orList <http://www.w3.org/1999/02/22-rdf-syntax-ns#rest>*/<http://www.w3.org/1999/02/22-rdf-syntax-ns#first> ?orItem . "
                + "?orItem <" + SH + "class> ?orClass . "
                + "OPTIONAL { ?prop <" + SH + "message> ?message } "
                + "OPTIONAL { ?shape <" + SH + "severity> ?severity } "
                + "} } ORDER BY ?shape ?path ?orClass";
        try (var result = conn.prepareTupleQuery(orQuery).evaluate()) {
            // Group by shape+path, collect all orClass values
            Map<String, List<String>> orClasses = new LinkedHashMap<>();
            Map<String, ShapeInfo> orBase = new LinkedHashMap<>();
            while (result.hasNext()) {
                var bs = result.next();
                String key = str(bs, "shape") + "|" + str(bs, "path");
                orClasses.computeIfAbsent(key, k -> new ArrayList<>()).add(str(bs, "orClass"));
                orBase.computeIfAbsent(key, k -> {
                    ShapeInfo si = new ShapeInfo();
                    si.shapeName = str(bs, "shape");
                    si.targetClass = str(bs, "targetClass");
                    si.propertyPath = str(bs, "path");
                    si.severity = str(bs, "severity");
                    si.message = str(bs, "message");
                    return si;
                });
            }
            for (var entry : orClasses.entrySet()) {
                ShapeInfo si = orBase.get(entry.getKey());
                si.constraintType = "sh:or class";
                si.constraintValue = String.join(" | ", entry.getValue());
                shapes.add(si);
            }
        }

        // sh:and constraints — same pattern
        String andQuery = "SELECT ?shape ?targetClass ?path ?andClass ?severity ?message WHERE { "
                + "GRAPH <" + g + "> { "
                + "?shape a <" + SH + "NodeShape> . "
                + "OPTIONAL { ?shape <" + SH + "targetClass> ?targetClass } "
                + "?shape <" + SH + "property> ?prop . "
                + "?prop <" + SH + "path> ?path . "
                + "?prop <" + SH + "and> ?andList . "
                + "?andList <http://www.w3.org/1999/02/22-rdf-syntax-ns#rest>*/<http://www.w3.org/1999/02/22-rdf-syntax-ns#first> ?andItem . "
                + "?andItem <" + SH + "class> ?andClass . "
                + "OPTIONAL { ?prop <" + SH + "message> ?message } "
                + "OPTIONAL { ?shape <" + SH + "severity> ?severity } "
                + "} } ORDER BY ?shape ?path ?andClass";
        try (var result = conn.prepareTupleQuery(andQuery).evaluate()) {
            Map<String, List<String>> andClasses = new LinkedHashMap<>();
            Map<String, ShapeInfo> andBase = new LinkedHashMap<>();
            while (result.hasNext()) {
                var bs = result.next();
                String key = str(bs, "shape") + "|" + str(bs, "path");
                andClasses.computeIfAbsent(key, k -> new ArrayList<>()).add(str(bs, "andClass"));
                andBase.computeIfAbsent(key, k -> {
                    ShapeInfo si = new ShapeInfo();
                    si.shapeName = str(bs, "shape");
                    si.targetClass = str(bs, "targetClass");
                    si.propertyPath = str(bs, "path");
                    si.severity = str(bs, "severity");
                    si.message = str(bs, "message");
                    return si;
                });
            }
            for (var entry : andClasses.entrySet()) {
                ShapeInfo si = andBase.get(entry.getKey());
                si.constraintType = "sh:and class";
                si.constraintValue = String.join(" & ", entry.getValue());
                shapes.add(si);
            }
        }

        return shapes;
    }

    private List<SparqlShapeInfo> querySparqlShapes(RepositoryConnection conn, String g) {
        List<SparqlShapeInfo> shapes = new ArrayList<>();
        String query = "SELECT ?shape ?targetClass ?sparql ?message ?severity WHERE { "
                + "GRAPH <" + g + "> { "
                + "?shape a <" + SH + "NodeShape> . "
                + "?shape <" + SH + "sparql> ?constraint . "
                + "?constraint <" + SH + "select> ?sparql . "
                + "OPTIONAL { ?constraint <" + SH + "message> ?message } "
                + "OPTIONAL { ?shape <" + SH + "targetClass> ?targetClass } "
                + "OPTIONAL { ?shape <" + SH + "severity> ?severity } "
                + "} } ORDER BY ?shape";
        try (var result = conn.prepareTupleQuery(query).evaluate()) {
            while (result.hasNext()) {
                var bs = result.next();
                SparqlShapeInfo si = new SparqlShapeInfo();
                si.shapeName = str(bs, "shape");
                si.targetClass = str(bs, "targetClass");
                si.sparqlQuery = str(bs, "sparql");
                si.message = str(bs, "message");
                si.severity = str(bs, "severity");
                shapes.add(si);
            }
        }
        return shapes;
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

    private String toAnchor(String uri) {
        return localName(uri).replaceAll("[^a-zA-Z0-9_-]", "_");
    }

    private String severityLabel(String severity) {
        if (severity.isEmpty()) return "Violation";
        if (severity.contains("Warning")) return "Warning";
        if (severity.contains("Info")) return "Info";
        return "Violation";
    }

    /**
     * Query shapes that use top-level sh:or with sh:and blocks containing sh:property constraints.
     * This handles the pattern: shape sh:or ( [ sh:and ( [ sh:property [ sh:path X ; sh:class Y ] ] ... ) ] ... )
     * Extracts source/target class pairs grouped by source.
     */
    private List<SourceTargetPair> queryTopLevelOrShapes(RepositoryConnection conn, String g) {
        List<SourceTargetPair> pairs = new ArrayList<>();

        // Query for shapes with top-level sh:or → sh:and → sh:property patterns
        // This extracts source class and target class from each sh:and block
        String query = "SELECT ?shape ?targetClass ?sourceClass ?targetValueClass WHERE { "
                + "GRAPH <" + g + "> { "
                + "?shape a <" + SH + "NodeShape> . "
                + "OPTIONAL { ?shape <" + SH + "targetClass> ?targetClass } "
                + "?shape <" + SH + "or> ?orList . "
                + "?orList <http://www.w3.org/1999/02/22-rdf-syntax-ns#rest>*/<http://www.w3.org/1999/02/22-rdf-syntax-ns#first> ?orItem . "
                + "?orItem <" + SH + "and> ?andList . "
                + "?andList <http://www.w3.org/1999/02/22-rdf-syntax-ns#rest>*/<http://www.w3.org/1999/02/22-rdf-syntax-ns#first> ?andItem . "
                + "?andItem <" + SH + "property> ?sourceProp . "
                + "?sourceProp <" + SH + "path> ?sourcePath . "
                + "?sourceProp <" + SH + "class> ?sourceClass . "
                + "FILTER(STRENDS(STR(?sourcePath), \"source\")) "
                // Now find the target property in the same sh:and block
                + "?andList <http://www.w3.org/1999/02/22-rdf-syntax-ns#rest>*/<http://www.w3.org/1999/02/22-rdf-syntax-ns#first> ?andItem2 . "
                + "?andItem2 <" + SH + "property> ?targetProp . "
                + "?targetProp <" + SH + "path> ?targetPath . "
                + "FILTER(STRENDS(STR(?targetPath), \"target\")) "
                + "{ ?targetProp <" + SH + "class> ?targetValueClass } "
                + "UNION "
                + "{ ?targetProp <" + SH + "or> ?targetOrList . "
                + "  ?targetOrList <http://www.w3.org/1999/02/22-rdf-syntax-ns#rest>*/<http://www.w3.org/1999/02/22-rdf-syntax-ns#first> ?targetOrItem . "
                + "  ?targetOrItem <" + SH + "class> ?targetValueClass } "
                + "} } ORDER BY ?shape ?sourceClass ?targetValueClass";

        // Collect results grouped by shape + source
        Map<String, Map<String, Set<String>>> shapeSourceTargets = new LinkedHashMap<>();
        Map<String, String> shapeTargetClass = new LinkedHashMap<>();

        try (var result = conn.prepareTupleQuery(query).evaluate()) {
            while (result.hasNext()) {
                var bs = result.next();
                String shapeName = str(bs, "shape");
                String targetClass = str(bs, "targetClass");
                String sourceClass = str(bs, "sourceClass");
                String targetValueClass = str(bs, "targetValueClass");

                if (sourceClass.isEmpty() || targetValueClass.isEmpty()) continue;

                shapeTargetClass.putIfAbsent(shapeName, targetClass);
                shapeSourceTargets
                    .computeIfAbsent(shapeName, k -> new LinkedHashMap<>())
                    .computeIfAbsent(sourceClass, k -> new LinkedHashSet<>())
                    .add(targetValueClass);
            }
        }

        // Build SourceTargetPair list — one entry per source class, with all its targets
        for (var shapeEntry : shapeSourceTargets.entrySet()) {
            String shapeName = shapeEntry.getKey();
            String targetClass = shapeTargetClass.getOrDefault(shapeName, "");
            for (var sourceEntry : shapeEntry.getValue().entrySet()) {
                SourceTargetPair pair = new SourceTargetPair();
                pair.shapeName = shapeName;
                pair.targetClass = targetClass;
                pair.sourceClass = sourceEntry.getKey();
                pair.targetClasses = String.join(" | ", sourceEntry.getValue());
                pairs.add(pair);
            }
        }

        return pairs;
    }

    private String formatClassList(String classListStr, CrossReferenceResolver xref) {
        if (classListStr == null || classListStr.isEmpty()) return "";
        String[] parts = classListStr.split(" \\| ");
        StringBuilder sb = new StringBuilder();
        for (int i = 0; i < parts.length; i++) {
            if (i > 0) sb.append(", ");
            String part = parts[i].trim();
            if (part.startsWith("http")) {
                sb.append(xref.resolve(part, localName(part)));
            } else {
                sb.append(HtmlTemplate.esc(part));
            }
        }
        return sb.toString();
    }

    private String formatValue(String value, CrossReferenceResolver xref) {
        if (value == null || value.isEmpty()) return "";
        // Handle sh:or/sh:and lists (pipe or ampersand separated URIs)
        if (value.contains(" | ") || value.contains(" & ")) {
            String sep = value.contains(" | ") ? " \\| " : " & ";
            String htmlSep = value.contains(" | ") ? " | " : " &amp; ";
            String[] parts = value.split(sep);
            StringBuilder sb = new StringBuilder();
            for (int i = 0; i < parts.length; i++) {
                if (i > 0) sb.append(htmlSep);
                String part = parts[i].trim();
                if (part.startsWith("http")) {
                    sb.append(xref.resolve(part, localName(part)));
                } else {
                    sb.append("<code>").append(HtmlTemplate.esc(part)).append("</code>");
                }
            }
            return sb.toString();
        }
        if (value.startsWith("http")) return xref.resolve(value, localName(value));
        return "<code>" + HtmlTemplate.esc(value) + "</code>";
    }

    static class ShapeInfo {
        String shapeName = "", targetClass = "", propertyPath = "", constraintType = "", constraintValue = "", severity = "", message = "";
    }

    static class SparqlShapeInfo {
        String shapeName = "", targetClass = "", sparqlQuery = "", message = "", severity = "";
    }

    static class SourceTargetPair {
        String shapeName = "", targetClass = "", sourceClass = "", targetClasses = "";
    }
}
