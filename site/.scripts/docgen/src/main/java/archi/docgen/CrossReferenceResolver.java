package archi.docgen;

import java.util.HashMap;
import java.util.Map;

public class CrossReferenceResolver {

    private final Map<String, String> nsToPath = new HashMap<>();
    private final Map<String, AssetType> nsToType = new HashMap<>();
    private String currentPagePath = "";

    /**
     * Register a namespace URI and its corresponding output path and asset type.
     */
    public void register(String namespaceUri, String outputPath, AssetType type) {
        nsToPath.put(normalize(namespaceUri), outputPath);
        nsToType.put(normalize(namespaceUri), type);
    }

    /**
     * Set the current page's output path (e.g. "archimate/shapes") so relative links are computed correctly.
     */
    public void setCurrentPage(String pagePath) {
        this.currentPagePath = pagePath;
    }

    /**
     * Resolve a URI to an HTML link using the actual IRI as the href.
     * The web server handles content negotiation to serve the HTML page.
     */
    public String resolve(String uri, String label) {
        if (uri != null && !uri.isEmpty()) {
            return "<a href=\"" + HtmlTemplate.esc(uri) + "\">" + HtmlTemplate.esc(label) + "</a>";
        }
        return HtmlTemplate.esc(label);
    }

    /**
     * Resolve a URI to an HTML link using the actual IRI as the href.
     * The web server handles content negotiation to serve the HTML page.
     * Used for navigation within the generated doc set (e.g. metamodel resource cards).
     * Always uses the IRI directly — the server handles content negotiation.
     */
    public String resolveRelative(String uri, String label) {
        return resolve(uri, label);
    }

    /**
     * Get all registered paths (for index page generation).
     */
    public Map<String, String> getAllPaths() {
        return Map.copyOf(nsToPath);
    }

    /**
     * Check if a URI has a known documentation page.
     */
    public boolean hasPage(String uri) {
        String ns = extractNamespace(uri);
        return nsToPath.containsKey(normalize(ns));
    }

    /**
     * Get the relative path for a URI, or null if not found.
     */
    public String getPath(String uri) {
        String ns = extractNamespace(uri);
        return nsToPath.get(normalize(ns));
    }

    private String normalize(String uri) {
        if (uri == null) return "";
        if (uri.endsWith("#")) return uri.substring(0, uri.length() - 1);
        if (uri.endsWith("/")) return uri.substring(0, uri.length() - 1);
        return uri;
    }

    private String extractNamespace(String uri) {
        if (uri == null) return "";
        int hash = uri.lastIndexOf('#');
        if (hash >= 0) return uri.substring(0, hash);
        int slash = uri.lastIndexOf('/');
        if (slash >= 0) return uri.substring(0, slash);
        return uri;
    }
}
