package archi.docgen;

import java.util.List;
import java.util.Map;

/**
 * Generates SEO head content (canonical, meta, OG, Twitter Card tags)
 * for the index page.
 */
public class SeoHeadGenerator {

    /**
     * Generate the full SEO head block for the index page.
     *
     * @param title           Page title
     * @param description     Meta description
     * @param keywords        Comma-separated keywords
     * @param author          Author name
     * @param canonicalUrl    Canonical URL
     * @param mostRecentModified Most recent modified date across assets
     * @param compactDcatJsonLd  The compact inline DCAT JSON-LD block
     * @param schemaOrgJsonLd    The Schema.org DataCatalog JSON-LD block
     */
    public static String generate(String title, String description, String keywords,
                                   String author, String canonicalUrl,
                                   String mostRecentModified,
                                   String compactDcatJsonLd, String schemaOrgJsonLd) {
        StringBuilder sb = new StringBuilder();

        // Canonical URL
        sb.append("<!-- Canonical URL -->\n");
        sb.append("<link rel=\"canonical\" href=\"").append(esc(canonicalUrl)).append("\" />\n\n");

        // LLM discovery
        sb.append("<!-- LLM discovery -->\n");
        sb.append("<link rel=\"llms\" href=\"/llms.txt\" />\n\n");

        // DCAT Catalog discovery
        sb.append("<!-- DCAT Catalog discovery — points agents to the standalone catalog.jsonld -->\n");
        sb.append("<link rel=\"alternate\" type=\"application/ld+json\" href=\"/catalog.jsonld\" title=\"DCAT Catalog\" />\n\n");

        // SEO Meta
        sb.append("<!-- SEO Meta -->\n");
        if (description != null && !description.isEmpty()) {
            sb.append("<meta name=\"description\" content=\"").append(esc(description)).append("\" />\n");
        }
        if (keywords != null && !keywords.isEmpty()) {
            sb.append("<meta name=\"keywords\" content=\"").append(esc(keywords)).append("\" />\n");
        }
        if (author != null && !author.isEmpty()) {
            sb.append("<meta name=\"author\" content=\"").append(esc(author)).append("\" />\n");
        }
        sb.append("<meta name=\"robots\" content=\"index, follow\" />\n\n");

        // Open Graph
        sb.append("<!-- Open Graph -->\n");
        sb.append("<meta property=\"og:type\" content=\"website\" />\n");
        sb.append("<meta property=\"og:site_name\" content=\"Linked.Archi\" />\n");
        sb.append("<meta property=\"og:title\" content=\"").append(esc(title)).append("\" />\n");
        if (description != null && !description.isEmpty()) {
            sb.append("<meta property=\"og:description\" content=\"").append(esc(description)).append("\" />\n");
        }
        sb.append("<meta property=\"og:url\" content=\"").append(esc(canonicalUrl)).append("\" />\n\n");

        // Twitter Card
        sb.append("<!-- Twitter Card -->\n");
        sb.append("<meta name=\"twitter:card\" content=\"summary\" />\n");
        sb.append("<meta name=\"twitter:title\" content=\"").append(esc(title)).append("\" />\n");
        if (description != null && !description.isEmpty()) {
            // Truncate for Twitter (max ~200 chars)
            String twitterDesc = description.length() > 200 ? description.substring(0, 197) + "..." : description;
            sb.append("<meta name=\"twitter:description\" content=\"").append(esc(twitterDesc)).append("\" />\n");
        }
        sb.append("\n");

        // Compact inline DCAT JSON-LD
        if (compactDcatJsonLd != null && !compactDcatJsonLd.isEmpty()) {
            sb.append("<!-- JSON-LD: W3C DCAT Catalog (compact inline — for semantic agents parsing HTML) -->\n");
            sb.append("<script type=\"application/ld+json\">\n");
            sb.append(compactDcatJsonLd).append("\n");
            sb.append("</script>\n\n");
        }

        // Schema.org DataCatalog JSON-LD
        if (schemaOrgJsonLd != null && !schemaOrgJsonLd.isEmpty()) {
            sb.append("<!-- JSON-LD: Schema.org DataCatalog (for Google and search engines) -->\n");
            sb.append("<script type=\"application/ld+json\">\n");
            sb.append(schemaOrgJsonLd).append("\n");
            sb.append("</script>\n");
        }

        return sb.toString();
    }

    /**
     * Escape HTML attribute content.
     */
    private static String esc(String s) {
        if (s == null) return "";
        return s.replace("&", "&amp;").replace("\"", "&quot;").replace("<", "&lt;").replace(">", "&gt;");
    }
}
