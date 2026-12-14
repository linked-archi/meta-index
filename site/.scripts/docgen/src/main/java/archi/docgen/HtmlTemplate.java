package archi.docgen;

public class HtmlTemplate {

    public static String page(String title, String assetTypeLabel, String bodyContent, String extraHead) {
        var meta = new MetadataExtractor.Metadata();
        return page(title, assetTypeLabel, meta, bodyContent, extraHead, true);
    }

    public static String pageNoNav(String title, String assetTypeLabel, String bodyContent, String extraHead) {
        var meta = new MetadataExtractor.Metadata();
        return page(title, assetTypeLabel, meta, bodyContent, extraHead, false);
    }

    public static String page(String title, String assetTypeLabel, MetadataExtractor.Metadata meta, String bodyContent, String extraHead) {
        return page(title, assetTypeLabel, meta, bodyContent, extraHead, true);
    }

    public static String page(String title, String assetTypeLabel, MetadataExtractor.Metadata meta, String bodyContent, String extraHead, boolean showNav) {
        StringBuilder sb = new StringBuilder();
        sb.append("<!DOCTYPE html>\n<html lang=\"en\">\n<head>\n");
        sb.append("    <meta charset=\"UTF-8\">\n");
        sb.append("    <meta name=\"viewport\" content=\"width=device-width, initial-scale=1.0\">\n");
        sb.append("    <title>").append(esc(title)).append(" — Linked.Archi</title>\n");
        sb.append("    <style>\n").append(CssProvider.getCss()).append("\n    </style>\n");
        if (extraHead != null && !extraHead.isEmpty()) {
            sb.append(extraHead).append("\n");
        }
        sb.append("</head>\n<body>\n");

        // Header
        sb.append("    <div class=\"header\">\n");
        sb.append("        <img src=\"https://linked.archi/img/la-logo-v1.png\" alt=\"Linked.Archi\" onerror=\"this.style.display='none'\">\n");
        sb.append("        <h1>").append(esc(title)).append("</h1>\n");
        sb.append("        <p class=\"asset-type\">").append(esc(assetTypeLabel)).append("</p>\n");
        if (showNav) {
            sb.append("        <nav><a href=\"../index.html\">&larr; All Documentation</a></nav>\n");
        }
        sb.append("    </div>\n");

        // Container
        sb.append("    <div class=\"container\">\n");

        // Metadata section
        if (meta.title != null || meta.version != null) {
            sb.append(metadataSection(meta));
        }

        sb.append(bodyContent);
        sb.append("\n    </div>\n");

        // Footer
        sb.append("    <div class=\"footer\">\n");
        sb.append("        Source: <a href=\"https://github.com/linked-archi/meta-index\">meta-index</a> &bull;\n");
        sb.append("        <a href=\"https://linked.archi\">Linked.Archi</a>\n");
        sb.append("    </div>\n");
        sb.append("</body>\n</html>\n");
        return sb.toString();
    }

    public static String metadataSection(MetadataExtractor.Metadata m) {
        StringBuilder sb = new StringBuilder();
        sb.append("        <div class=\"metadata\">\n");
        sb.append("            <h2>Metadata</h2>\n");
        sb.append("            <table>\n");
        if (!m.description.isEmpty()) row(sb, "Description", m.description);
        if (!m.version.isEmpty()) row(sb, "Version", m.version);
        if (!m.creator.isEmpty()) row(sb, "Creator", m.creator);
        if (!m.publisher.isEmpty()) row(sb, "Publisher", m.publisher);
        if (!m.status.isEmpty()) row(sb, "Status", m.status);
        if (!m.created.isEmpty()) row(sb, "Created", m.created);
        if (!m.modified.isEmpty()) row(sb, "Modified", m.modified);
        if (!m.license.isEmpty()) row(sb, "License", "<a href=\"" + esc(m.license) + "\">" + esc(m.license) + "</a>");
        sb.append("            </table>\n");
        sb.append("        </div>\n");
        return sb.toString();
    }

    private static void row(StringBuilder sb, String label, String value) {
        sb.append("                <tr><th>").append(esc(label)).append("</th><td>").append(value).append("</td></tr>\n");
    }

    public static String esc(String s) {
        if (s == null) return "";
        return s.replace("&", "&amp;").replace("<", "&lt;").replace(">", "&gt;").replace("\"", "&quot;");
    }
}
