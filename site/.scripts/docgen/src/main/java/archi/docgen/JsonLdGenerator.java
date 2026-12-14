package archi.docgen;

import java.util.*;

/**
 * Generates JSON-LD metadata blocks for embedding in HTML pages.
 * Uses DCAT, schema.org, OWL, and SKOS vocabularies.
 */
public class JsonLdGenerator {

    /**
     * Generate JSON-LD for an individual asset page.
     * Produces a schema.org Dataset block optimized for Google Dataset Search,
     * plus site-wide Organization and WebSite (with SearchAction) blocks. The
     * Dataset is the one the DCAT catalogue lists, by the same IRI — the
     * document's URL, the namespace without its {@code #} — with the page as its
     * URL and the source file served beside it as its download.
     *
     * @param pageUrl    the page's URL ({@code https://meta.linked.archi/{path}/})
     * @param sourceFile the Turtle file served beside the page
     */
    public static String assetJsonLd(AssetType type, MetadataExtractor.Metadata meta, String pageUrl, String sourceFile) {
        StringBuilder sb = new StringBuilder();
        sb.append("{\n");
        sb.append("  \"@context\": \"https://schema.org\",\n");
        sb.append("  \"@graph\": [\n");

        // 1. Organization block (site-wide)
        sb.append("    {\n");
        sb.append("      \"@type\": \"Organization\",\n");
        sb.append("      \"@id\": \"https://linked.archi/#org\",\n");
        sb.append("      \"name\": \"Linked.Archi\",\n");
        sb.append("      \"url\": \"https://linked.archi\",\n");
        sb.append("      \"logo\": \"https://linked.archi/img/la-logo-v1.png\",\n");
        sb.append("      \"sameAs\": [\"https://gitlab.com/linked-archi\", \"https://meta.linked.archi\"]\n");
        sb.append("    },\n");

        // 2. WebSite block with SearchAction (site-wide)
        sb.append("    {\n");
        sb.append("      \"@type\": \"WebSite\",\n");
        sb.append("      \"@id\": \"https://meta.linked.archi/#website\",\n");
        sb.append("      \"name\": \"Linked.Archi Semantic Assets\",\n");
        sb.append("      \"url\": \"https://meta.linked.archi/\",\n");
        sb.append("      \"publisher\": { \"@id\": \"https://linked.archi/#org\" },\n");
        sb.append("      \"potentialAction\": {\n");
        sb.append("        \"@type\": \"SearchAction\",\n");
        sb.append("        \"target\": \"https://meta.linked.archi/?q={search_term_string}\",\n");
        sb.append("        \"query-input\": \"required name=search_term_string\"\n");
        sb.append("      }\n");
        sb.append("    },\n");

        // 3. Dataset block for this asset
        sb.append("    {\n");
        sb.append("      \"@type\": \"Dataset\",\n");
        if (meta.namespaceUri != null) {
            sb.append("      \"@id\": ").append(jsonStr(CatalogBuilder.documentIri(meta.namespaceUri))).append(",\n");
            sb.append("      \"identifier\": ").append(jsonStr(meta.namespaceUri)).append(",\n");
        }
        sb.append("      \"url\": ").append(jsonStr(pageUrl)).append(",\n");
        if (meta.title != null) {
            sb.append("      \"name\": ").append(jsonStr(meta.title)).append(",\n");
        }
        // description — required by Google Dataset Search
        if (meta.description != null) {
            sb.append("      \"description\": ").append(jsonStr(meta.description)).append(",\n");
        } else if (meta.title != null) {
            String fallbackDesc = meta.title + " — a Linked.Archi semantic asset for enterprise architecture knowledge graphs.";
            sb.append("      \"description\": ").append(jsonStr(fallbackDesc)).append(",\n");
        }
        // creator
        if (meta.creator != null) {
            sb.append("      \"creator\": { \"@type\": \"Person\", \"name\": ").append(jsonStr(meta.creator)).append(", \"url\": \"https://linked.zone#me\" },\n");
        } else {
            sb.append("      \"creator\": { \"@type\": \"Person\", \"name\": \"Kalin Maldzhanski\", \"url\": \"https://linked.zone#me\" },\n");
        }
        // publisher
        sb.append("      \"publisher\": { \"@id\": \"https://linked.archi/#org\" },\n");
        // license
        String licenseUrl = meta.license != null ? meta.license : "https://creativecommons.org/licenses/by/4.0/";
        sb.append("      \"license\": ").append(jsonStr(licenseUrl)).append(",\n");
        // version
        if (meta.version != null) {
            sb.append("      \"version\": ").append(jsonStr(meta.version)).append(",\n");
        }
        // dates
        if (meta.created != null) {
            sb.append("      \"dateCreated\": ").append(jsonStr(meta.created)).append(",\n");
        }
        if (meta.modified != null) {
            sb.append("      \"dateModified\": ").append(jsonStr(meta.modified)).append(",\n");
        }
        // inLanguage
        sb.append("      \"inLanguage\": \"en\",\n");
        // keywords — derived from asset type
        sb.append("      \"keywords\": ").append(keywordsForType(type)).append(",\n");
        // isPartOf — link to the catalog
        sb.append("      \"isPartOf\": { \"@type\": \"DataCatalog\", \"@id\": \"").append(CatalogBuilder.CATALOG).append("\", \"name\": \"Linked.Archi Semantic Assets\", \"url\": \"https://meta.linked.archi/\" },\n");
        // distribution — Turtle serialization (always available)
        sb.append("      \"distribution\": [\n");
        sb.append("        {\n");
        sb.append("          \"@type\": \"DataDownload\",\n");
        sb.append("          \"encodingFormat\": \"text/turtle\",\n");
        sb.append("          \"contentUrl\": ").append(jsonStr(pageUrl + sourceFile)).append("\n");
        sb.append("        }\n");
        sb.append("      ]\n");
        sb.append("    }\n");

        sb.append("  ]\n");
        sb.append("}");
        return sb.toString();
    }

    /**
     * Generate keywords array for schema.org Dataset based on asset type.
     */
    private static String keywordsForType(AssetType type) {
        String base = "\"ontology\", \"semantic web\", \"RDF\", \"enterprise architecture\", \"knowledge graph\"";
        String specific = switch (type) {
            case OWL_ONTOLOGY -> ", \"OWL\", \"vocabulary\", \"linked data\"";
            case SHACL_SHAPES, SHACL_DERIVATION_RULES -> ", \"SHACL\", \"validation\", \"constraints\", \"data quality\"";
            case RELATIONSHIP_TABLES -> ", \"relationship tables\", \"metamodel\", \"permitted relationships\", \"lookup\"";
            case SKOS_TAXONOMY -> ", \"SKOS\", \"taxonomy\", \"classification\", \"controlled vocabulary\"";
            case METAMODEL_MANIFEST -> ", \"metamodel\", \"modeling language\", \"architecture framework\"";
            case VIEWPOINT_DEFINITIONS -> ", \"viewpoint\", \"architecture view\", \"stakeholder concern\"";
            case DELIVERABLE_TEMPLATES -> ", \"template\", \"architecture deliverable\", \"documentation\"";
            case QUESTION_SET -> ", \"competency questions\", \"SPARQL\", \"stakeholder concern\", \"model analysis\"";
            case REFERENCE_DATA -> ", \"reference data\", \"SKOS\", \"controlled vocabulary\"";
            case PRESENTATION_CONTEXTS -> ", \"presentation\", \"visualization\", \"diagram context\"";
            case VISUAL_NOTATION -> ", \"notation\", \"visual language\", \"diagram symbols\"";
            case MODEL -> ", \"architecture model\", \"instance data\", \"design artifact\"";
            default -> "";
        };
        return "[" + base + specific + "]";
    }

    private static String jsonStr(String s) {
        if (s == null) return "\"\"";
        return "\"" + s.replace("\\", "\\\\").replace("\"", "\\\"").replace("\n", "\\n").replace("\r", "") + "\"";
    }
}
