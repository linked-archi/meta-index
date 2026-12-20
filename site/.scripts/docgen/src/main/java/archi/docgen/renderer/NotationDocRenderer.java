package archi.docgen.renderer;

import archi.docgen.*;
import org.eclipse.rdf4j.model.IRI;
import org.eclipse.rdf4j.repository.RepositoryConnection;

import java.io.IOException;
import java.util.*;

/**
 * Renders documentation for Visual Notation semantic assets.
 * These files define the visual appearance (shape, color, icon, line style) for
 * model concepts using the arch-vis: (core-vis) vocabulary.
 */
public class NotationDocRenderer {

    private static final String ARCH_VIS = "https://meta.linked.archi/core-vis#";
    private static final String ARCH = "https://meta.linked.archi/core#";
    private static final String SKOS = "http://www.w3.org/2004/02/skos/core#";

    private final TemplateEngine engine;

    public NotationDocRenderer(TemplateEngine engine) {
        this.engine = engine;
    }

    public String render(RepositoryConnection conn, IRI graphIRI, MetadataExtractor.Metadata meta,
                         CrossReferenceResolver xref, String ttlFileName) throws IOException {
        return render(conn, graphIRI, meta, xref, ttlFileName, null);
    }

    public String render(RepositoryConnection conn, IRI graphIRI, MetadataExtractor.Metadata meta,
                         CrossReferenceResolver xref, String ttlFileName, String ttlContent) throws IOException {
        String g = graphIRI.stringValue();

        // 1. Extract NotationSet(s)
        List<Map<String, Object>> notationSets = new ArrayList<>();
        String setQuery = "SELECT ?set ?label ?def WHERE { GRAPH <" + g + "> { "
                + "?set a <" + ARCH_VIS + "NotationSet> . "
                + "OPTIONAL { ?set <" + SKOS + "prefLabel> ?label } "
                + "OPTIONAL { ?set <" + SKOS + "definition> ?def } "
                + "} }";

        try (var result = conn.prepareTupleQuery(setQuery).evaluate()) {
            while (result.hasNext()) {
                var bs = result.next();
                Map<String, Object> set = new HashMap<>();
                set.put("uri", str(bs, "set"));
                set.put("label", nonEmpty(str(bs, "label"), localName(str(bs, "set"))));
                set.put("definition", str(bs, "def"));
                notationSets.add(set);
            }
        }

        // 2. Extract element notations (those with defaultStyle)
        List<Map<String, Object>> elementNotations = new ArrayList<>();
        String elemQuery = "SELECT ?notation ?target ?icon ?altIcon ?shapeType ?fillColor ?lineColor "
                + "?renderingMode ?iconSymbol ?iconPlacement ?width ?height WHERE { GRAPH <" + g + "> { "
                + "?notation a <" + ARCH_VIS + "VisualNotation> . "
                + "?notation <" + ARCH_VIS + "notationFor> ?target . "
                + "?notation <" + ARCH_VIS + "defaultStyle> ?style . "
                + "OPTIONAL { ?notation <" + ARCH + "prefVisNotation> ?icon } "
                + "OPTIONAL { ?notation <" + ARCH + "altVisNotation> ?altIcon } "
                + "OPTIONAL { ?style <" + ARCH_VIS + "shapeType> ?shapeType } "
                + "OPTIONAL { ?style <" + ARCH_VIS + "fillColor> ?fillColor } "
                + "OPTIONAL { ?style <" + ARCH_VIS + "lineColor> ?lineColor } "
                + "OPTIONAL { ?style <" + ARCH_VIS + "renderingMode> ?renderingMode } "
                + "OPTIONAL { ?style <" + ARCH_VIS + "iconSymbol> ?iconSymbol } "
                + "OPTIONAL { ?style <" + ARCH_VIS + "iconPlacement> ?iconPlacement } "
                + "OPTIONAL { ?style <" + ARCH_VIS + "defaultWidth> ?width } "
                + "OPTIONAL { ?style <" + ARCH_VIS + "defaultHeight> ?height } "
                + "} }";

        try (var result = conn.prepareTupleQuery(elemQuery).evaluate()) {
            // Use a map to deduplicate by notation URI (altVisNotation can produce multiple rows)
            Map<String, Map<String, Object>> notationMap = new LinkedHashMap<>();
            while (result.hasNext()) {
                var bs = result.next();
                String notationUri = str(bs, "notation");
                Map<String, Object> entry = notationMap.get(notationUri);
                if (entry == null) {
                    entry = new LinkedHashMap<>();
                    String targetUri = str(bs, "target");
                    entry.put("localName", localName(notationUri));
                    entry.put("targetUri", targetUri);
                    entry.put("targetLabel", xref.resolveRelative(targetUri, localName(targetUri)));
                    String prefIcon = str(bs, "icon");
                    entry.put("iconUri", prefIcon);
                    entry.put("hasIconUri", !prefIcon.isEmpty());
                    entry.put("altIconUris", new ArrayList<Map<String, String>>());
                    entry.put("shapeType", localName(str(bs, "shapeType")));
                    entry.put("fillColor", str(bs, "fillColor"));
                    entry.put("lineColor", str(bs, "lineColor"));
                    entry.put("renderingMode", localName(str(bs, "renderingMode")));
                    entry.put("iconSymbol", str(bs, "iconSymbol"));
                    entry.put("iconPlacement", localName(str(bs, "iconPlacement")));
                    entry.put("defaultWidth", str(bs, "width"));
                    entry.put("defaultHeight", str(bs, "height"));
                    entry.put("hasFillColor", !str(bs, "fillColor").isEmpty());
                    notationMap.put(notationUri, entry);
                }
                // Collect altVisNotation values (may be multiple)
                String altIcon = str(bs, "altIcon");
                if (!altIcon.isEmpty()) {
                    @SuppressWarnings("unchecked")
                    List<Map<String, String>> altIcons = (List<Map<String, String>>) entry.get("altIconUris");
                    // Avoid duplicates
                    boolean alreadyAdded = altIcons.stream().anyMatch(m -> altIcon.equals(m.get("uri")));
                    if (!alreadyAdded) {
                        Map<String, String> altEntry = new LinkedHashMap<>();
                        altEntry.put("uri", altIcon);
                        altIcons.add(altEntry);
                    }
                }
            }
            // Finalize: set hasAltIconUris flag
            for (var entry : notationMap.values()) {
                @SuppressWarnings("unchecked")
                List<Map<String, String>> altIcons = (List<Map<String, String>>) entry.get("altIconUris");
                entry.put("hasAltIconUris", !altIcons.isEmpty());
            }
            elementNotations.addAll(notationMap.values());
        }

        // Group element notations: taxonomy → parent class → fill color (fallback)
        List<Map<String, Object>> groupedElements = groupElements(conn, elementNotations,
                MetamodelTaxonomies.of(conn, graphIRI));

        // 3. Extract relationship notations (those with lineStyle but no defaultStyle)
        List<Map<String, Object>> relationshipNotations = new ArrayList<>();
        String relQuery = "SELECT ?notation ?target ?lineStyle ?sourceDecor ?targetDecor WHERE { GRAPH <" + g + "> { "
                + "?notation a <" + ARCH_VIS + "VisualNotation> . "
                + "?notation <" + ARCH_VIS + "notationFor> ?target . "
                + "?notation <" + ARCH_VIS + "lineStyle> ?lineStyle . "
                + "OPTIONAL { ?notation <" + ARCH_VIS + "sourceDecor> ?sourceDecor } "
                + "OPTIONAL { ?notation <" + ARCH_VIS + "targetDecor> ?targetDecor } "
                + "FILTER NOT EXISTS { ?notation <" + ARCH_VIS + "defaultStyle> ?s } "
                + "} } ORDER BY ?target";

        try (var result = conn.prepareTupleQuery(relQuery).evaluate()) {
            while (result.hasNext()) {
                var bs = result.next();
                Map<String, Object> entry = new LinkedHashMap<>();
                String targetUri = str(bs, "target");
                entry.put("localName", localName(str(bs, "notation")));
                entry.put("targetUri", targetUri);
                entry.put("targetLabel", xref.resolveRelative(targetUri, localName(targetUri)));
                entry.put("lineStyle", localName(str(bs, "lineStyle")));
                entry.put("sourceDecor", localName(str(bs, "sourceDecor")));
                entry.put("targetDecor", localName(str(bs, "targetDecor")));
                relationshipNotations.add(entry);
            }
        }

        // 4. Build template data
        Map<String, Object> data = new HashMap<>();
        data.put("title", meta.title == null ? "Visual Notation" : meta.title);
        data.put("assetTypeLabel", "Visual Notation");
        data.put("meta", meta);
        data.put("ttlFile", ttlFileName);
        data.put("notationSets", notationSets);
        data.put("elementGroups", groupedElements);
        data.put("hasElementNotations", !elementNotations.isEmpty());
        data.put("elementCount", elementNotations.size());
        data.put("relationshipNotations", relationshipNotations);
        data.put("hasRelationshipNotations", !relationshipNotations.isEmpty());
        data.put("relationshipCount", relationshipNotations.size());
        data.put("guideUrl", "https://meta.linked.archi/docs/guide/visual-notation-guide/");

        // Embed TTL and JSON-LD content for the viewers
        TemplateEngine.embedSourceViewers(ttlContent, meta.namespaceUri, data);

        return engine.renderPage("notation", data);
    }

    private String str(org.eclipse.rdf4j.query.BindingSet bs, String name) {
        var v = bs.getValue(name);
        return v != null ? v.stringValue() : "";
    }

    private String localName(String uri) {
        if (uri == null || uri.isEmpty()) return "";
        int h = uri.lastIndexOf('#');
        if (h >= 0) return uri.substring(h + 1);
        int s = uri.lastIndexOf('/');
        if (s >= 0) return uri.substring(s + 1);
        return uri;
    }

    private String nonEmpty(String val, String fallback) {
        return val.isEmpty() ? fallback : val;
    }

    /**
     * Group element notations using a priority-based strategy:
     * 1. Taxonomy (skos:narrower) — find which SKOS concept lists the target as narrower: in the
     *    taxonomies of the metamodel that names the notation ({@link MetamodelTaxonomies}), else in any graph
     * 2. Parent class (rdfs:subClassOf) — use the direct superclass as group
     * 3. Fill color — last resort fallback
     *
     * Searches across all graphs in the repository (taxonomy/ontology may be in different graphs).
     */
    private List<Map<String, Object>> groupElements(RepositoryConnection conn, List<Map<String, Object>> elements,
                                                    List<IRI> taxonomies) {
        // Strategy 1: Build taxonomy map (target URI → group label) from skos:narrower
        Map<String, String> taxonomyGroups = buildTaxonomyGroupMap(conn, taxonomies);

        // Strategy 2: Build parent class map (target URI → parent class label) from rdfs:subClassOf
        Map<String, String> parentClassGroups = buildParentClassGroupMap(conn);

        // Assign each element to a group
        Map<String, List<Map<String, Object>>> grouped = new LinkedHashMap<>();
        for (var elem : elements) {
            String targetUri = (String) elem.getOrDefault("targetUri", "");
            String groupLabel = taxonomyGroups.get(targetUri);
            if (groupLabel == null) {
                groupLabel = parentClassGroups.get(targetUri);
            }
            if (groupLabel == null) {
                String fillColor = (String) elem.getOrDefault("fillColor", "");
                groupLabel = fillColor.isEmpty() ? "Other" : fillColor;
            }
            grouped.computeIfAbsent(groupLabel, k -> new ArrayList<>()).add(elem);
        }

        // Sort elements within each group alphabetically by target local name
        for (var group : grouped.values()) {
            group.sort((a, b) -> {
                String aName = localName((String) a.getOrDefault("targetUri", ""));
                String bName = localName((String) b.getOrDefault("targetUri", ""));
                return aName.compareToIgnoreCase(bName);
            });
        }

        // Build result list
        List<Map<String, Object>> result = new ArrayList<>();
        for (var entry : grouped.entrySet()) {
            Map<String, Object> group = new LinkedHashMap<>();
            group.put("groupLabel", entry.getKey());
            group.put("count", entry.getValue().size());
            // Use the fill color of the first element for the swatch
            String firstColor = (String) entry.getValue().get(0).getOrDefault("fillColor", "");
            group.put("fillColor", firstColor);
            group.put("hasFillColor", !firstColor.isEmpty());
            group.put("notations", entry.getValue());
            result.add(group);
        }
        return result;
    }

    /**
     * Build a map of target class URI → taxonomy group label.
     * Queries for skos:narrower relationships where the broader concept
     * has a skos:prefLabel (these are the domain/aspect groupings): in each of the given
     * taxonomies in turn, the first that groups a target deciding, or in all graphs when none is given.
     */
    private Map<String, String> buildTaxonomyGroupMap(RepositoryConnection conn, List<IRI> taxonomies) {
        Map<String, String> map = new HashMap<>();
        String pattern = "?concept <" + SKOS + "narrower> ?target . "
                + "?concept <" + SKOS + "prefLabel> ?label . ";
        List<String> queries = new ArrayList<>();
        if (taxonomies.isEmpty()) {
            queries.add("SELECT ?concept ?target ?label WHERE { " + pattern + "}");
        }
        for (IRI taxonomy : taxonomies) {
            queries.add("SELECT ?concept ?target ?label WHERE { GRAPH <" + taxonomy.stringValue() + "> { " + pattern + "} }");
        }
        for (String query : queries) {
            try (var result = conn.prepareTupleQuery(query).evaluate()) {
                while (result.hasNext()) {
                    var bs = result.next();
                    String target = str(bs, "target");
                    String label = str(bs, "label");
                    // Only use the first (most specific) mapping found
                    if (!target.isEmpty() && !label.isEmpty() && !map.containsKey(target)) {
                        map.put(target, label);
                    }
                }
            } catch (Exception e) {
                // Taxonomy not available — fall through to next strategy
            }
        }
        return map;
    }

    /**
     * Build a map of class URI → direct parent class label.
     * Uses rdfs:subClassOf to find the immediate superclass, then uses
     * rdfs:label or the local name as the group label.
     */
    private Map<String, String> buildParentClassGroupMap(RepositoryConnection conn) {
        Map<String, String> map = new HashMap<>();
        String query = "SELECT ?child ?parent ?label WHERE { "
                + "?child <http://www.w3.org/2000/01/rdf-schema#subClassOf> ?parent . "
                + "OPTIONAL { ?parent <http://www.w3.org/2000/01/rdf-schema#label> ?label } "
                + "FILTER(isIRI(?parent)) "
                + "}";
        try (var result = conn.prepareTupleQuery(query).evaluate()) {
            while (result.hasNext()) {
                var bs = result.next();
                String child = str(bs, "child");
                String parent = str(bs, "parent");
                String label = str(bs, "label");
                if (!child.isEmpty() && !parent.isEmpty() && !map.containsKey(child)) {
                    map.put(child, label.isEmpty() ? localName(parent) : label);
                }
            }
        } catch (Exception e) {
            // Ontology not available — fall through to fill color
        }
        return map;
    }
}
