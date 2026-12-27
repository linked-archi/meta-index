package archi.docgen;

import com.github.jknack.handlebars.Handlebars;
import com.github.jknack.handlebars.Template;
import com.github.jknack.handlebars.io.ClassPathTemplateLoader;

import java.io.IOException;
import java.util.HashMap;
import java.util.Map;

public class TemplateEngine {

    private final Handlebars handlebars;
    private String currentPagePath = "";
    private String currentJsonLd = "";

    public TemplateEngine() {
        var loader = new ClassPathTemplateLoader("/templates", ".hbs");
        this.handlebars = new Handlebars(loader);
    }

    public void setCurrentPagePath(String pagePath) {
        this.currentPagePath = pagePath != null ? pagePath : "";
    }

    /**
     * Set JSON-LD metadata to embed in the page head.
     */
    public void setJsonLd(String jsonLd) {
        this.currentJsonLd = jsonLd != null ? jsonLd : "";
    }

    /**
     * Build the extraHead content for embedding TTL and JSON-LD source viewers.
     *
     * @param ttlContent  raw Turtle source content
     * @param baseUri     base URI for JSON-LD conversion (namespace URI or empty)
     * @param data        template data map — sets extraHead, hasTtlViewer, hasJsonLdViewer
     */
    public static void embedSourceViewers(String ttlContent, String baseUri, Map<String, Object> data) {
        if (ttlContent == null || ttlContent.isEmpty()) return;

        StringBuilder head = new StringBuilder();

        // TTL source
        String escapedTtl = ttlContent.replace("\\", "\\\\").replace("`", "\\`").replace("${", "\\${").replace("</script>", "<\\/script>");
        head.append("<script type=\"text/plain\" id=\"ttl-source\">\n").append(escapedTtl).append("\n</script>\n");
        data.put("hasTtlViewer", true);

        // JSON-LD source
        String jsonLd = TurtleToJsonLdConverter.convert(ttlContent, baseUri != null ? baseUri : "");
        if (jsonLd != null && !jsonLd.isEmpty()) {
            String escapedJsonLd = jsonLd.replace("</script>", "<\\/script>");
            head.append("<script type=\"text/plain\" id=\"jsonld-source\">\n").append(escapedJsonLd).append("\n</script>\n");
            data.put("hasJsonLdViewer", true);
        }

        data.put("extraHead", head.toString());
    }

    /**
     * Render a page using the layout template with the given body template and data.
     */
    public String renderPage(String bodyTemplateName, Map<String, Object> data) throws IOException {
        convertMetadataToMap(data);

        // Compute rootPath — relative path from current page back to output root
        data.putIfAbsent("rootPath", computeRootPath(currentPagePath));

        Template bodyTemplate = handlebars.compile(bodyTemplateName);
        String bodyHtml = bodyTemplate.apply(data);

        Map<String, Object> layoutData = new HashMap<>(data);
        layoutData.put("body", bodyHtml);
        layoutData.putIfAbsent("showNav", true);
        layoutData.putIfAbsent("hasMetadata", data.get("meta") != null);
        if (!currentJsonLd.isEmpty()) {
            layoutData.put("jsonLd", currentJsonLd);
        }

        Template layout = handlebars.compile("layout");
        return layout.apply(layoutData);
    }

    /**
     * Render a page with no nav link (for the index page).
     */
    public String renderPageNoNav(String bodyTemplateName, Map<String, Object> data) throws IOException {
        data.put("showNav", false);
        return renderPage(bodyTemplateName, data);
    }

    private boolean hasMetadata(Map<String, Object> data) {
        Object meta = data.get("meta");
        if (meta instanceof MetadataExtractor.Metadata m) {
            return m.title != null || m.version != null || m.description != null;
        }
        if (meta instanceof Map<?,?> m) {
            return m.get("title") != null || m.get("version") != null;
        }
        return false;
    }

    /**
     * Compute relative path from a page back to the output root.
     * e.g. "archimate/shapes" → "../../"
     * e.g. "core" → "../"
     */
    private String computeRootPath(String pagePath) {
        if (pagePath == null || pagePath.isEmpty()) return "";
        int depth = pagePath.split("/").length;
        return "../".repeat(depth);
    }

    private void convertMetadataToMap(Map<String, Object> data) {
        Object meta = data.get("meta");
        if (meta instanceof MetadataExtractor.Metadata m) {
            Map<String, Object> map = new HashMap<>();
            map.put("title", m.title);
            map.put("description", m.description);
            map.put("version", m.version);
            map.put("creator", m.creator);
            map.put("license", m.license);
            map.put("rights", m.rights);
            map.put("created", m.created);
            map.put("modified", m.modified);
            map.put("publisher", m.publisher);
            map.put("status", m.status);
            map.put("namespaceUri", m.namespaceUri);
            map.put("namespacePrefix", m.namespacePrefix);
            map.put("conformsToMetamodel", m.conformsToMetamodel);
            map.put("conformsToMetamodelLabel", m.conformsToMetamodelLabel);
            data.put("meta", map);
        }
    }
}
