package archi.docgen;

import org.yaml.snakeyaml.Yaml;
import org.yaml.snakeyaml.constructor.Constructor;
import org.yaml.snakeyaml.LoaderOptions;

import java.io.IOException;
import java.nio.file.Files;
import java.nio.file.Path;
import java.util.*;

/**
 * Parsed representation of docgen-index.yaml.
 * Controls the structure and grouping of the index page.
 */
public class IndexConfig {

    public String title = "Linked.Archi — Semantic Assets";
    public String description;
    public String logo;
    public Map<String, String> links;
    public WidocoConfig widoco = new WidocoConfig();
    public List<Section> sections = new ArrayList<>();

    public static class Section {
        /** Stable identifier — the catalogue's theme IRI ends in it; a slug of the title when not given. */
        public String id;
        public String title;
        public String description;
        public List<AssetRef> assets;
        public List<Subsection> subsections;
    }

    public static class Subsection {
        public String title;
        public String suite;
        public List<AssetRef> assets = new ArrayList<>();
    }

    public static class AssetRef {
        public String namespace;
        public boolean featured;
        public String description;
    }

    /**
     * Configuration for WIDOCO OWL documentation generation.
     * {@code flags} contains WIDOCO CLI flags exactly as they appear in WIDOCO docs.
     * {@code connectTimeoutMs}/{@code readTimeoutMs} control JVM network timeouts.
     * {@code excludeImports}/{@code directSubClassOnly} are pre-processing steps
     * applied to the TTL before passing it to WIDOCO.
     */
    public static class WidocoConfig {
        public int connectTimeoutMs = 5000;
        public int readTimeoutMs = 5000;
        /** WIDOCO CLI flags — passed directly to the WIDOCO JAR as-is. */
        public List<String> flags = new ArrayList<>(List.of(
            "-getOntologyMetadata",
            "-rewriteAll",
            "-webVowl",
            "-displayDirectImportsOnly",
            "-noPlaceHolderText",
            "-uniteSections",
            "-doNotDisplaySerializations"
        ));
        /** Strip owl:imports from the source before running WIDOCO (hides imports from HTML and WebVOWL). */
        public boolean excludeImports = false;
        /** Remove redundant (transitive) rdfs:subClassOf axioms — keeps only direct subclass relationships. */
        public boolean directSubClassOnly = false;
    }

    /**
     * Load config from a YAML file. Returns null if file doesn't exist.
     */
    @SuppressWarnings("unchecked")
    public static IndexConfig load(Path yamlFile) throws IOException {
        if (!Files.exists(yamlFile)) return null;

        Yaml yaml = new Yaml();
        Map<String, Object> raw = yaml.load(Files.readString(yamlFile));
        if (raw == null) return null;

        IndexConfig config = new IndexConfig();
        config.title = strVal(raw, "title", config.title);
        config.description = strVal(raw, "description", null);
        config.logo = strVal(raw, "logo", null);

        if (raw.get("links") instanceof Map<?,?> linksMap) {
            config.links = new LinkedHashMap<>();
            linksMap.forEach((k, v) -> config.links.put(k.toString(), v.toString()));
        }

        if (raw.get("widoco") instanceof Map<?,?> wMap) {
            @SuppressWarnings("unchecked")
            Map<String, Object> wm = (Map<String, Object>) wMap;
            WidocoConfig wc = config.widoco;
            if (wm.get("connectTimeoutMs") instanceof Number n) wc.connectTimeoutMs = n.intValue();
            if (wm.get("readTimeoutMs") instanceof Number n) wc.readTimeoutMs = n.intValue();
            if (wm.get("flags") instanceof List<?> flagsList) {
                wc.flags = flagsList.stream().map(Object::toString).toList();
            }
            if (wm.get("excludeImports") instanceof Boolean b) wc.excludeImports = b;
            if (wm.get("directSubClassOnly") instanceof Boolean b) wc.directSubClassOnly = b;
        }

        if (raw.get("sections") instanceof List<?> sectionsList) {
            for (Object sObj : sectionsList) {
                if (sObj instanceof Map<?,?> sMap) {
                    Section section = new Section();
                    section.title = strVal((Map<String,Object>) sMap, "title", "");
                    section.id = strVal((Map<String,Object>) sMap, "id", slug(section.title));
                    section.description = strVal((Map<String,Object>) sMap, "description", null);
                    section.assets = parseAssetRefs((List<?>) sMap.get("assets"));
                    section.subsections = parseSubsections((List<?>) sMap.get("subsections"));
                    config.sections.add(section);
                }
            }
        }
        return config;
    }

    @SuppressWarnings("unchecked")
    private static List<Subsection> parseSubsections(List<?> list) {
        if (list == null) return null;
        List<Subsection> result = new ArrayList<>();
        for (Object obj : list) {
            if (obj instanceof Map<?,?> map) {
                Subsection sub = new Subsection();
                sub.title = strVal((Map<String,Object>) map, "title", "");
                sub.suite = strVal((Map<String,Object>) map, "suite", null);
                sub.assets = parseAssetRefs((List<?>) map.get("assets"));
                result.add(sub);
            }
        }
        return result;
    }

    @SuppressWarnings("unchecked")
    private static List<AssetRef> parseAssetRefs(List<?> list) {
        if (list == null) return null;
        List<AssetRef> result = new ArrayList<>();
        for (Object obj : list) {
            if (obj instanceof Map<?,?> map) {
                AssetRef ref = new AssetRef();
                ref.namespace = strVal((Map<String,Object>) map, "namespace", "");
                Object feat = map.get("featured");
                ref.featured = feat instanceof Boolean b && b;
                ref.description = strVal((Map<String,Object>) map, "description", null);
                result.add(ref);
            }
        }
        return result;
    }

    /** Lower case, words joined by hyphens: "Modeling Languages" → "modeling-languages". */
    static String slug(String title) {
        return title.toLowerCase(Locale.ROOT).replaceAll("[^a-z0-9]+", "-").replaceAll("^-|-$", "");
    }

    private static String strVal(Map<String, Object> map, String key, String defaultVal) {
        Object v = map.get(key);
        return v != null ? v.toString() : defaultVal;
    }
}
