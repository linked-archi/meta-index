package archi.docgen.renderer;

import archi.docgen.*;
import org.eclipse.rdf4j.model.IRI;
import org.eclipse.rdf4j.model.Statement;
import org.eclipse.rdf4j.model.TripleTerm;
import org.eclipse.rdf4j.model.impl.SimpleValueFactory;
import org.eclipse.rdf4j.repository.RepositoryConnection;

import java.io.IOException;
import java.util.*;
import java.util.function.Function;

/**
 * The page of relationship tables (a language's {@code *-relationship-tables.ttl}): for each element type, the
 * relationships it may have to each other type, as the specification's relationship tables print them — one
 * letter per relationship (its class's {@code skos:notation}), upper case where a modeller may draw it, lower case
 * where only a derivation concludes it, underlined where a figure of the specification's metamodel draws it.
 *
 * <p>The tables name their own properties, in their namespace: for each relationship's unqualified predicate,
 * {@code permittedBy} the annotation listing the types it may go to, {@code permittedDirectlyBy} those a modeller
 * may draw, {@code drawnBy} those a figure draws; each drawn triple's reifier cites its figures with
 * {@code dcterms:source}. As a value, {@code arch:Element} stands for every element type,
 * {@code arch:ModelConcept} for every element type and relationship, {@code arch:QualifiedRelationship} for a
 * relationship. Rows and columns are grouped along the taxonomy axis that classifies the most of the types —
 * by layer in ArchiMate 3.2, by domain in 4.0 — in the taxonomy of the metamodel that names the tables.
 *
 * <p>The page leaves out the source viewers other pages embed: the Turtle is large, and the tables are what it
 * shows. The Turtle is offered as a download.
 */
public class RelationshipTablesDocRenderer {

    private static final String ARCH = "https://meta.linked.archi/core#";
    private static final String SKOS = "http://www.w3.org/2004/02/skos/core#";
    private static final String DCTERMS = "http://purl.org/dc/terms/";
    private static final String RDF = "http://www.w3.org/1999/02/22-rdf-syntax-ns#";
    private static final String OWL = "http://www.w3.org/2002/07/owl#";
    private static final String RELATIONSHIP = ARCH + "QualifiedRelationship";
    private static final String ANY_ELEMENT = ARCH + "Element";
    private static final String ANY_CONCEPT = ARCH + "ModelConcept";

    private final TemplateEngine engine;

    public RelationshipTablesDocRenderer(TemplateEngine engine) {
        this.engine = engine;
    }

    /** A relationship of the tables: its predicate, the annotations holding its permissions, its letter and name. */
    private record Relationship(String predicate, String permits, String direct, String draws, String letter, String name) {}

    /** What the tables say about one ordered pair of types. */
    private static final class Cell {
        final Set<Relationship> permitted = new TreeSet<>(Comparator.comparing(Relationship::letter));
        final Set<Relationship> direct = new HashSet<>();
        final Map<Relationship, List<String>> drawn = new HashMap<>();
    }

    public String render(RepositoryConnection conn, IRI graphIRI, MetadataExtractor.Metadata meta,
                         CrossReferenceResolver xref, String ttlFileName) throws IOException {
        String g = graphIRI.stringValue();
        List<Relationship> relationships = relationships(conn, g, meta.namespaceUri == null ? "" : meta.namespaceUri);
        Map<String, Relationship> byPermits = index(relationships, Relationship::permits);
        Map<String, Relationship> byDirect = index(relationships, Relationship::direct);
        Map<String, Relationship> byDraws = index(relationships, Relationship::draws);

        // The statements, as stated.
        List<String[]> statements = new ArrayList<>();
        Set<String> properties = new HashSet<>();
        properties.addAll(byPermits.keySet());
        properties.addAll(byDirect.keySet());
        properties.addAll(byDraws.keySet());
        if (!properties.isEmpty()) {
            String query = "SELECT ?s ?p ?o WHERE { GRAPH <" + g + "> { ?s ?p ?o } VALUES ?p { "
                    + String.join(" ", properties.stream().map(p -> "<" + p + ">").toList()) + " } }";
            try (var result = conn.prepareTupleQuery(query).evaluate()) {
                while (result.hasNext()) {
                    var bs = result.next();
                    statements.add(new String[]{bs.getValue("s").stringValue(), bs.getValue("p").stringValue(),
                            bs.getValue("o").stringValue()});
                }
            }
        }

        // The element types: every type the tables name, but the core classes standing for a kind of concept.
        Set<String> core = Set.of(ANY_ELEMENT, ANY_CONCEPT, RELATIONSHIP);
        Set<String> elementTypes = new HashSet<>();
        boolean relationshipRow = false;
        for (String[] st : statements) {
            if (!core.contains(st[0])) elementTypes.add(st[0]); else if (st[0].equals(RELATIONSHIP)) relationshipRow = true;
            if (!core.contains(st[2])) elementTypes.add(st[2]);
        }

        // The cells, the values standing for every element type (and relationship) spread over their columns.
        Map<String, Map<String, List<String>>> figures = figures(conn, graphIRI);
        Map<String, Map<String, Cell>> cells = new HashMap<>();
        boolean relationshipColumn = false;
        for (String[] st : statements) {
            List<String> targets = switch (st[2]) {
                case ANY_ELEMENT -> new ArrayList<>(elementTypes);
                case ANY_CONCEPT -> {
                    List<String> all = new ArrayList<>(elementTypes);
                    all.add(RELATIONSHIP);
                    yield all;
                }
                default -> List.of(st[2]);
            };
            for (String target : targets) {
                if (target.equals(RELATIONSHIP)) relationshipColumn = true;
                Cell cell = cells.computeIfAbsent(st[0], k -> new HashMap<>()).computeIfAbsent(target, k -> new Cell());
                Relationship r;
                if ((r = byPermits.get(st[1])) != null) cell.permitted.add(r);
                if ((r = byDirect.get(st[1])) != null) {
                    cell.permitted.add(r);
                    cell.direct.add(r);
                }
                if ((r = byDraws.get(st[1])) != null) {
                    cell.permitted.add(r);
                    cell.drawn.put(r, figures.getOrDefault(st[0] + " " + st[1], Map.of()).getOrDefault(st[2], List.of()));
                }
            }
        }

        // Names, and the groups of the taxonomy axis that classifies the most of the types.
        Set<String> named = new HashSet<>(elementTypes);
        named.add(RELATIONSHIP);
        Map<String, String> labels = labels(conn, named);
        labels.put(RELATIONSHIP, "Relationship");
        Groups groups = groups(conn, elementTypes, MetamodelTaxonomies.of(conn, graphIRI));
        Map<String, String> groupOf = groups.of();
        Comparator<String> byLabel = Comparator.comparing((String t) -> labels.getOrDefault(t, localName(t)).toLowerCase());
        Map<String, List<String>> grouped = new LinkedHashMap<>();
        for (String group : groups.order()) grouped.put(group, new ArrayList<>());
        for (String type : elementTypes) grouped.computeIfAbsent(groupOf.getOrDefault(type, "Other"), k -> new ArrayList<>()).add(type);
        grouped.values().removeIf(List::isEmpty);
        grouped.values().forEach(list -> list.sort(byLabel));

        List<String> columns = new ArrayList<>();
        Map<String, Integer> columnGroup = new HashMap<>();
        int groupIndex = 0;
        for (var entry : grouped.entrySet()) {
            for (String type : entry.getValue()) {
                columns.add(type);
                columnGroup.put(type, groupIndex);
            }
            groupIndex++;
        }
        if (relationshipColumn) {
            columns.add(RELATIONSHIP);
            columnGroup.put(RELATIONSHIP, groupIndex);
        }

        // The table.
        StringBuilder table = new StringBuilder();
        table.append("<table id=\"rt\" class=\"rt\"><thead><tr><th class=\"corner\">From ↓ · To →</th>");
        for (String column : columns) {
            String label = esc(labels.getOrDefault(column, localName(column)));
            table.append("<th class=\"col g").append(columnGroup.get(column) % 2).append("\" title=\"")
                    .append(esc(groupOf.getOrDefault(column, column.equals(RELATIONSHIP) ? "Relationships" : "Other")))
                    .append(" · ").append(label).append("\"><span>").append(label).append("</span></th>");
        }
        table.append("</tr></thead><tbody>");
        Map<String, List<String>> rowGroups = new LinkedHashMap<>(grouped);
        if (relationshipRow) rowGroups.put("Relationships", List.of(RELATIONSHIP));
        int pairs = 0, directPairs = 0, drawnPairs = 0;
        for (var entry : rowGroups.entrySet()) {
            table.append("<tr class=\"grp\"><th class=\"row grp\">").append(esc(entry.getKey()))
                    .append("</th><td class=\"grp\" colspan=\"").append(columns.size()).append("\"></td></tr>");
            for (String row : entry.getValue()) {
                String rowLabel = labels.getOrDefault(row, localName(row));
                String header = row.equals(RELATIONSHIP) ? esc(rowLabel) : xref.resolve(row, rowLabel);
                table.append("<tr><th class=\"row\">").append(header).append("</th>");
                for (String column : columns) {
                    Cell cell = cells.getOrDefault(row, Map.of()).get(column);
                    String shade = " g" + (columnGroup.get(column) % 2) + (row.equals(column) ? " self" : "");
                    if (cell == null || cell.permitted.isEmpty()) {
                        table.append("<td class=\"").append(shade.strip()).append("\"></td>");
                        continue;
                    }
                    StringBuilder title = new StringBuilder(rowLabel).append(" → ").append(labels.getOrDefault(column, localName(column)));
                    StringBuilder letters = new StringBuilder();
                    for (Relationship r : cell.permitted) {
                        boolean isDirect = cell.direct.contains(r);
                        List<String> drawnBy = cell.drawn.get(r);
                        pairs++;
                        if (isDirect) directPairs++;
                        if (drawnBy != null) drawnPairs++;
                        letters.append("<span class=\"L r-").append(r.letter()).append(isDirect ? " direct" : " derived")
                                .append(drawnBy != null ? " drawn" : "").append("\">")
                                .append(isDirect ? r.letter().toUpperCase() : r.letter()).append("</span>");
                        title.append("\n").append(r.letter()).append("  ").append(r.name())
                                .append(isDirect ? " — may be drawn" : " — derived only");
                        if (drawnBy != null) {
                            title.append("; drawn by ").append(drawnBy.isEmpty() ? "a metamodel figure"
                                    : String.join(", ", drawnBy.stream().map(RelationshipTablesDocRenderer::figureName).toList()));
                        }
                    }
                    table.append("<td class=\"").append(shade.strip()).append("\" title=\"").append(esc(title.toString()))
                            .append("\">").append(letters).append("</td>");
                }
                table.append("</tr>");
            }
        }
        table.append("</tbody></table>");

        List<Map<String, Object>> legend = new ArrayList<>();
        for (Relationship r : relationships) {
            legend.add(Map.of("letter", r.letter(), "upper", r.letter().toUpperCase(), "name", r.name()));
        }
        legend.sort(Comparator.comparing(m -> (String) m.get("letter")));

        Map<String, Object> data = new HashMap<>();
        data.put("title", meta.title == null ? "Relationship Tables" : meta.title);
        data.put("assetTypeLabel", "Relationship Tables");
        data.put("meta", meta);
        data.put("ttlFile", ttlFileName);
        data.put("relationships", legend);
        data.put("tableHtml", table.toString());
        data.put("typeCount", elementTypes.size());
        data.put("pairCount", pairs);
        data.put("directCount", directPairs);
        data.put("drawnCount", drawnPairs);
        data.put("properties", properties(conn, g));
        return engine.renderPage("relationship-tables", data);
    }

    /**
     * The relationships the tables hold: each unqualified predicate with a {@code permittedBy} annotation, and the
     * letter and name of the relationship class it is the unqualified form of, from whichever document defines it.
     */
    private List<Relationship> relationships(RepositoryConnection conn, String g, String ns) {
        String query = "SELECT ?pred ?permits ?direct ?draws ?letter ?name WHERE { "
                + "GRAPH <" + g + "> { ?pred <" + ns + "permittedBy> ?permits . "
                + "  OPTIONAL { ?pred <" + ns + "permittedDirectlyBy> ?direct } "
                + "  OPTIONAL { ?pred <" + ns + "drawnBy> ?draws } } "
                + "OPTIONAL { GRAPH ?ontology { ?class <" + ARCH + "unqualifiedForm> ?pred ; <" + SKOS + "notation> ?letter . "
                + "  OPTIONAL { ?class <" + SKOS + "prefLabel> ?name FILTER(lang(?name) = \"\" || langMatches(lang(?name), \"en\")) } } } "
                + "} ORDER BY ?letter";
        Map<String, Relationship> byPredicate = new LinkedHashMap<>();
        try (var result = conn.prepareTupleQuery(query).evaluate()) {
            while (result.hasNext()) {
                var bs = result.next();
                String pred = str(bs, "pred");
                if (byPredicate.containsKey(pred)) continue;
                String name = str(bs, "name").isEmpty() ? localName(str(bs, "permits")).replaceFirst("^permits", "") : str(bs, "name");
                String letter = str(bs, "letter").isEmpty() ? name.substring(0, 1).toLowerCase() : str(bs, "letter");
                byPredicate.put(pred, new Relationship(pred, str(bs, "permits"), str(bs, "direct"), str(bs, "draws"), letter, name));
            }
        }
        return new ArrayList<>(byPredicate.values());
    }

    /** The figures each drawn triple's reifier cites: subject and predicate, then object, to figure IRIs. */
    private Map<String, Map<String, List<String>>> figures(RepositoryConnection conn, IRI graphIRI) {
        var vf = SimpleValueFactory.getInstance();
        Map<String, Map<String, List<String>>> figures = new HashMap<>();
        try (var reifiers = conn.getStatements(null, vf.createIRI(RDF + "reifies"), null, graphIRI)) {
            for (Statement st : reifiers) {
                if (!(st.getObject() instanceof TripleTerm triple)) continue;
                List<String> sources = new ArrayList<>();
                try (var cited = conn.getStatements(st.getSubject(), vf.createIRI(DCTERMS + "source"), null, graphIRI)) {
                    for (Statement source : cited) sources.add(source.getObject().stringValue());
                }
                Collections.sort(sources);
                figures.computeIfAbsent(triple.getSubject().stringValue() + " " + triple.getPredicate().stringValue(), k -> new HashMap<>())
                        .put(triple.getObject().stringValue(), sources);
            }
        }
        return figures;
    }

    /** Each type's name, from any document: English or untagged. */
    private Map<String, String> labels(RepositoryConnection conn, Set<String> types) {
        Map<String, String> labels = new HashMap<>();
        if (types.isEmpty()) return labels;
        String query = "SELECT ?c ?label WHERE { GRAPH ?any { ?c <" + SKOS + "prefLabel> ?label } "
                + "FILTER(lang(?label) = \"\" || langMatches(lang(?label), \"en\")) "
                + "VALUES ?c { " + String.join(" ", types.stream().map(t -> "<" + t + ">").toList()) + " } }";
        try (var result = conn.prepareTupleQuery(query).evaluate()) {
            while (result.hasNext()) {
                var bs = result.next();
                labels.putIfAbsent(str(bs, "c"), str(bs, "label"));
            }
        }
        return labels;
    }

    /**
     * Each type's group along the taxonomy axis that classifies the most of the types: a concept that lists the
     * type as {@code skos:narrower} and has the axis as {@code skos:broader} (ArchiMate 3.2's Business Layer, under
     * Layer). A type that axis leaves out takes its group from the axis that classifies the most of
     * those left — ArchiMate 3.2's motivation elements are no layer's, and Aspect groups them as
     * Motivation. What no axis classifies is left out, to be shown as "Other". The axes are those of the given
     * taxonomies, the metamodel's ({@link MetamodelTaxonomies}): ArchiMate 3.0's and 3.1's classify 3.2's types
     * as well, by layer as many as 3.2's. With none given, every taxonomy's.
     */
    private Groups groups(RepositoryConnection conn, Set<String> types, List<IRI> taxonomies) {
        if (types.isEmpty()) return new Groups(Map.of(), List.of());
        String query = "SELECT ?type ?group ?groupLabel ?axis WHERE { "
                + "GRAPH ?taxonomy { ?group <" + SKOS + "narrower> ?type ; <" + SKOS + "broader> ?axis } "
                + "OPTIONAL { GRAPH ?named { ?group <" + SKOS + "prefLabel> ?groupLabel } "
                + "  FILTER(lang(?groupLabel) = \"\" || langMatches(lang(?groupLabel), \"en\")) } "
                + (taxonomies.isEmpty() ? "" : "VALUES ?taxonomy { "
                        + String.join(" ", taxonomies.stream().map(t -> "<" + t.stringValue() + ">").toList()) + " } ")
                + "VALUES ?type { " + String.join(" ", types.stream().map(t -> "<" + t + ">").toList()) + " } }";
        Map<String, Map<String, String>> byAxis = new HashMap<>();
        try (var result = conn.prepareTupleQuery(query).evaluate()) {
            while (result.hasNext()) {
                var bs = result.next();
                String group = str(bs, "groupLabel").isEmpty() ? localName(str(bs, "group")) : str(bs, "groupLabel");
                byAxis.computeIfAbsent(str(bs, "axis"), k -> new HashMap<>())
                        .merge(str(bs, "type"), group, (a, b) -> a.compareToIgnoreCase(b) <= 0 ? a : b);
            }
        }
        Map<String, String> groupOf = new HashMap<>();
        List<String> order = new ArrayList<>();
        Set<String> left = new HashSet<>(types);
        while (!left.isEmpty() && !byAxis.isEmpty()) {
            var best = byAxis.entrySet().stream()
                    .max(Comparator.comparingLong((Map.Entry<String, Map<String, String>> e) ->
                            e.getValue().keySet().stream().filter(left::contains).count()))
                    .orElseThrow();
            byAxis.remove(best.getKey());
            TreeSet<String> axisGroups = new TreeSet<>(String.CASE_INSENSITIVE_ORDER);
            for (var assignment : best.getValue().entrySet()) {
                if (left.remove(assignment.getKey())) {
                    groupOf.put(assignment.getKey(), assignment.getValue());
                    axisGroups.add(assignment.getValue());
                }
            }
            if (axisGroups.isEmpty()) break;
            for (String group : axisGroups) if (!order.contains(group)) order.add(group);
        }
        return new Groups(groupOf, order);
    }

    /** Each type's group, and the groups in order: the main axis's, then each fallback axis's, by name. */
    private record Groups(Map<String, String> of, List<String> order) {}

    /** The properties the tables declare, with their definitions. */
    private List<Map<String, Object>> properties(RepositoryConnection conn, String g) {
        List<Map<String, Object>> list = new ArrayList<>();
        String query = "SELECT ?p ?definition WHERE { GRAPH <" + g + "> { "
                + "{ ?p a <" + OWL + "AnnotationProperty> } UNION { ?p a <" + OWL + "ObjectProperty> } "
                + "OPTIONAL { ?p <" + SKOS + "definition> ?definition } } } ORDER BY ?p";
        Set<String> seen = new HashSet<>();
        try (var result = conn.prepareTupleQuery(query).evaluate()) {
            while (result.hasNext()) {
                var bs = result.next();
                String p = str(bs, "p");
                if (!seen.add(p)) continue;
                list.add(Map.of("name", localName(p), "definition", str(bs, "definition")));
            }
        }
        return list;
    }

    private static Map<String, Relationship> index(List<Relationship> relationships, Function<Relationship, String> key) {
        Map<String, Relationship> map = new HashMap<>();
        for (Relationship r : relationships) if (!key.apply(r).isEmpty()) map.put(key.apply(r), r);
        return map;
    }

    /** A figure's name from its IRI: the fragment without "fig-", its hyphens as spaces. */
    private static String figureName(String iri) {
        int h = iri.lastIndexOf('#');
        if (h < 0) return iri;
        return iri.substring(h + 1).replaceFirst("^fig-", "").replace('-', ' ');
    }

    private static String esc(String s) {
        return s.replace("&", "&amp;").replace("<", "&lt;").replace(">", "&gt;").replace("\"", "&quot;");
    }

    private static String str(org.eclipse.rdf4j.query.BindingSet bs, String name) {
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
