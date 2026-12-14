package archi.docgen;

import java.util.ArrayList;
import java.util.HashMap;
import java.util.LinkedHashMap;
import java.util.List;
import java.util.Map;
import java.util.Optional;

import com.fasterxml.jackson.core.JsonProcessingException;
import com.fasterxml.jackson.databind.ObjectMapper;
import com.fasterxml.jackson.databind.SerializationFeature;
import org.eclipse.rdf4j.model.IRI;
import org.eclipse.rdf4j.model.Literal;
import org.eclipse.rdf4j.model.Model;
import org.eclipse.rdf4j.model.Resource;
import org.eclipse.rdf4j.model.Value;
import org.eclipse.rdf4j.model.util.Models;
import org.eclipse.rdf4j.model.vocabulary.DCAT;
import org.eclipse.rdf4j.model.vocabulary.DCTERMS;
import org.eclipse.rdf4j.model.vocabulary.FOAF;
import org.eclipse.rdf4j.model.vocabulary.OWL;

import static org.eclipse.rdf4j.model.util.Values.iri;

/**
 * What the index page and the catalogue page say about the catalogue, read
 * from the catalogue itself ({@link CatalogBuilder}'s model) — so they name
 * the datasets {@code /catalog} has, by the same IRIs:
 *
 * <ul>
 *   <li>{@link #dcatSummary} — the catalogue and each dataset's IRI and title,
 *       in DCAT, for agents that read the page's HTML;</li>
 *   <li>{@link #inlineCatalog} — the same datasets typed for both DCAT and
 *       schema.org, with name, description and version;</li>
 *   <li>{@link #schemaOrg} — a schema.org {@code DataCatalog} with a
 *       {@code Dataset} per dataset, for search engines;</li>
 *   <li>{@link #pageDatasets} — the rows of the catalogue page.</li>
 * </ul>
 */
public final class CatalogJsonLd {

    private static final ObjectMapper JSON = new ObjectMapper().enable(SerializationFeature.INDENT_OUTPUT);
    private static final String ARCH = "https://meta.linked.archi/core#";
    private static final String SCHEMA = "https://schema.org/";
    private static final String CREATOR_URL = "https://linked.zone#me";
    private static final String CREATOR_NAME = "Kalin Maldzhanski";

    private CatalogJsonLd() {}

    /** One dataset of the catalogue, as the pages show it. */
    record Dataset(String iri, String title, String description, String version, String modified,
                   String license, String creator, String landingPage, String conformsTo,
                   String namespace, List<String> mediaTypes) {}

    /** The catalogue's datasets, in its order. */
    static List<Dataset> datasets(Model catalog) {
        List<Dataset> out = new ArrayList<>();
        for (Value v : catalog.filter(iri(CatalogBuilder.CATALOG), DCAT.HAS_DATASET, null).objects()) {
            if (!(v instanceof IRI ds)) continue;
            List<String> mediaTypes = new ArrayList<>();
            for (Value dist : catalog.filter(ds, DCAT.HAS_DISTRIBUTION, null).objects()) {
                if (dist instanceof Resource r) {
                    Models.objectIRI(catalog.filter(r, DCAT.MEDIA_TYPE, null))
                        .ifPresent(mt -> mediaTypes.add(mt.stringValue().substring(mt.stringValue().indexOf("media-types/") + 12)));
                }
            }
            String creator = Models.objectResource(catalog.filter(ds, DCTERMS.CREATOR, null))
                .flatMap(c -> Models.objectString(catalog.filter(c, FOAF.NAME, null)))
                .orElse(null);
            out.add(new Dataset(
                ds.stringValue(),
                string(catalog, ds, DCTERMS.TITLE).orElse(ds.stringValue()),
                string(catalog, ds, DCTERMS.DESCRIPTION).orElse(null),
                string(catalog, ds, OWL.VERSIONINFO).orElse(null),
                string(catalog, ds, DCTERMS.MODIFIED).orElse(null),
                Models.objectIRI(catalog.filter(ds, DCTERMS.LICENSE, null)).map(IRI::stringValue).orElse(null),
                creator,
                Models.objectIRI(catalog.filter(ds, DCAT.LANDING_PAGE, null)).map(IRI::stringValue).orElse(ds.stringValue()),
                Models.objectIRI(catalog.filter(ds, DCTERMS.CONFORMS_TO, null)).map(IRI::stringValue).orElse(""),
                string(catalog, ds, org.eclipse.rdf4j.model.vocabulary.VANN.PREFERRED_NAMESPACE_URI).orElse(""),
                mediaTypes));
        }
        return out;
    }

    /** The compact DCAT block: the catalogue, and each dataset's IRI and title. */
    public static String dcatSummary(Model catalog) {
        Map<String, Object> root = catalogHead(catalog);
        root.put("dcat:dataset", datasets(catalog).stream().map(d -> {
            Map<String, Object> ds = new LinkedHashMap<>();
            ds.put("@id", d.iri());
            ds.put("@type", "dcat:Dataset");
            ds.put("dct:title", d.title());
            return ds;
        }).toList());
        return write(root);
    }

    /** The inline block: the catalogue as {@code dcat:Catalog} and {@code schema:DataCatalog}. */
    public static String inlineCatalog(Model catalog) {
        Map<String, Object> root = new LinkedHashMap<>();
        root.put("@context", ordered(
            "schema", SCHEMA,
            "dcat", DCAT.NAMESPACE,
            "dcterms", DCTERMS.NAMESPACE,
            "owl", OWL.NAMESPACE,
            "skos", "http://www.w3.org/2004/02/skos/core#"));
        root.put("@id", CatalogBuilder.CATALOG);
        root.put("@type", List.of("dcat:Catalog", "schema:DataCatalog"));
        string(catalog, iri(CatalogBuilder.CATALOG), DCTERMS.TITLE).ifPresent(t -> root.put("schema:name", t));
        string(catalog, iri(CatalogBuilder.CATALOG), DCTERMS.DESCRIPTION).ifPresent(t -> root.put("schema:description", t));
        root.put("schema:url", CatalogBuilder.BASE);
        root.put("schema:publisher", ordered("@type", "schema:Organization", "schema:name", "Linked.Archi", "schema:url", "https://linked.archi"));
        root.put("dcat:dataset", datasets(catalog).stream().map(d -> {
            Map<String, Object> ds = new LinkedHashMap<>();
            List<String> types = new ArrayList<>(List.of("dcat:Dataset"));
            types.addAll(schemaTypes(d.conformsTo()));
            ds.put("@type", types);
            ds.put("@id", d.iri());
            ds.put("schema:name", d.title());
            if (d.description() != null) ds.put("schema:description", d.description());
            if (d.version() != null) ds.put("schema:version", d.version());
            ds.put("schema:url", d.landingPage());
            return ds;
        }).toList());
        return write(root);
    }

    /** The schema.org block for search engines: the organisation, and the catalogue with a Dataset each. */
    public static String schemaOrg(Model catalog) {
        Map<String, Object> organisation = new LinkedHashMap<>();
        organisation.put("@type", "Organization");
        organisation.put("@id", "https://linked.archi/#org");
        organisation.put("name", "Linked.Archi");
        organisation.put("url", "https://linked.archi");
        organisation.put("sameAs", List.of("https://gitlab.com/linked-archi", CatalogBuilder.BASE));

        Map<String, Object> dataCatalog = new LinkedHashMap<>();
        dataCatalog.put("@type", "DataCatalog");
        dataCatalog.put("@id", CatalogBuilder.CATALOG);
        IRI c = iri(CatalogBuilder.CATALOG);
        string(catalog, c, DCTERMS.TITLE).ifPresent(t -> dataCatalog.put("name", t));
        string(catalog, c, DCTERMS.DESCRIPTION).ifPresent(t -> dataCatalog.put("description", t));
        dataCatalog.put("url", CatalogBuilder.BASE);
        Models.objectIRI(catalog.filter(c, DCTERMS.LICENSE, null)).ifPresent(l -> dataCatalog.put("license", l.stringValue()));
        string(catalog, c, DCTERMS.MODIFIED).ifPresent(m -> dataCatalog.put("dateModified", m));
        dataCatalog.put("inLanguage", "en");
        dataCatalog.put("sameAs", "https://github.com/linked-archi/meta-index");
        dataCatalog.put("creator", person(CREATOR_NAME));
        dataCatalog.put("publisher", ordered("@id", "https://linked.archi/#org"));
        dataCatalog.put("dataset", datasets(catalog).stream().map(d -> {
            Map<String, Object> ds = new LinkedHashMap<>();
            ds.put("@type", "Dataset");
            ds.put("@id", d.iri());
            ds.put("name", d.title());
            // Google's Dataset results require a description.
            ds.put("description", d.description() != null ? d.description()
                : d.title() + " — a Linked.Archi semantic asset for enterprise architecture knowledge graphs.");
            ds.put("url", d.landingPage());
            if (d.license() != null) ds.put("license", d.license());
            if (d.version() != null) ds.put("version", d.version());
            if (d.modified() != null) ds.put("dateModified", d.modified());
            ds.put("creator", person(d.creator() != null ? d.creator() : CREATOR_NAME));
            if (!d.mediaTypes().isEmpty()) ds.put("encodingFormat", d.mediaTypes().get(0));
            return ds;
        }).toList());

        Map<String, Object> root = new LinkedHashMap<>();
        root.put("@context", "https://schema.org");
        root.put("@graph", List.of(organisation, dataCatalog));
        return write(root);
    }

    /** The catalogue page's rows: what the catalogue has, linked to each dataset's page. */
    public static List<Map<String, Object>> pageDatasets(Model catalog) {
        List<Map<String, Object>> rows = new ArrayList<>();
        for (Dataset d : datasets(catalog)) {
            Map<String, Object> row = new HashMap<>();
            row.put("iri", d.iri());
            row.put("namespace", d.namespace());
            row.put("title", d.title());
            row.put("description", d.description() != null ? d.description() : "");
            row.put("version", d.version() != null ? d.version() : "");
            row.put("modified", d.modified() != null ? d.modified() : "");
            row.put("type", typeLabel(d.conformsTo()));
            row.put("docLink", d.landingPage());
            row.put("distributions", d.mediaTypes().stream().map(mt -> ordered("mediaType", mt)).toList());
            rows.add(row);
        }
        return rows;
    }

    /** The catalogue's {@code dcterms:modified}, or null. */
    public static String modified(Model catalog) {
        return string(catalog, iri(CatalogBuilder.CATALOG), DCTERMS.MODIFIED).orElse(null);
    }

    private static Map<String, Object> catalogHead(Model catalog) {
        IRI c = iri(CatalogBuilder.CATALOG);
        Map<String, Object> root = new LinkedHashMap<>();
        root.put("@context", ordered("dcat", DCAT.NAMESPACE, "dct", DCTERMS.NAMESPACE, "foaf", FOAF.NAMESPACE));
        root.put("@id", CatalogBuilder.CATALOG);
        root.put("@type", "dcat:Catalog");
        string(catalog, c, DCTERMS.TITLE).ifPresent(t -> root.put("dct:title", t));
        string(catalog, c, DCTERMS.DESCRIPTION).ifPresent(t -> root.put("dct:description", t));
        root.put("dct:language", "en");
        Models.objectIRI(catalog.filter(c, DCTERMS.LICENSE, null)).ifPresent(l -> root.put("dct:license", ordered("@id", l.stringValue())));
        string(catalog, c, DCTERMS.MODIFIED).ifPresent(m -> root.put("dct:modified", m));
        root.put("dct:publisher", ordered("@type", "foaf:Organization", "foaf:name", "Linked.Archi",
            "foaf:homepage", ordered("@id", "https://linked.archi")));
        root.put("foaf:homepage", ordered("@id", CatalogBuilder.BASE));
        return root;
    }

    /** A map that keeps its keys in the order given, so the JSON is the same on every run. */
    private static Map<String, Object> ordered(Object... keysAndValues) {
        Map<String, Object> map = new LinkedHashMap<>();
        for (int i = 0; i < keysAndValues.length; i += 2) map.put((String) keysAndValues[i], keysAndValues[i + 1]);
        return map;
    }

    private static Map<String, Object> person(String name) {
        Map<String, Object> p = new LinkedHashMap<>();
        p.put("@type", "Person");
        p.put("name", name);
        if (CREATOR_NAME.equals(name)) p.put("url", CREATOR_URL);
        return p;
    }

    private static Optional<String> string(Model m, Resource s, IRI p) {
        return Models.objectLiteral(m.filter(s, p, null)).map(Literal::getLabel);
    }

    /** schema.org types for a dataset that conforms to {@code conformsTo}. */
    private static List<String> schemaTypes(String conformsTo) {
        return switch (conformsTo) {
            case "http://www.w3.org/2002/07/owl#Ontology" -> List.of("owl:Ontology", "schema:DefinedTermSet");
            case "http://www.w3.org/2004/02/skos/core#ConceptScheme" -> List.of("skos:ConceptScheme", "schema:DefinedTermSet");
            case ARCH + "DeliverableTemplate", ARCH + "QuestionSet" -> List.of("schema:CreativeWork");
            case ARCH + "Model" -> List.of("schema:Dataset");
            default -> List.of("schema:DigitalDocument");
        };
    }

    /** The asset type a dataset conforms to, as the pages name it. */
    private static String typeLabel(String conformsTo) {
        return switch (conformsTo) {
            case "http://www.w3.org/2002/07/owl#Ontology" -> AssetType.OWL_ONTOLOGY.getLabel();
            case "http://www.w3.org/ns/shacl#" -> AssetType.SHACL_SHAPES.getLabel();
            case "http://www.w3.org/2004/02/skos/core#ConceptScheme" -> "SKOS Concept Scheme";
            case ARCH + "Metamodel" -> AssetType.METAMODEL_MANIFEST.getLabel();
            case ARCH + "Viewpoint" -> AssetType.VIEWPOINT_DEFINITIONS.getLabel();
            case ARCH + "DeliverableTemplate" -> AssetType.DELIVERABLE_TEMPLATES.getLabel();
            case ARCH + "QuestionSet" -> AssetType.QUESTION_SET.getLabel();
            case ARCH + "PresentationContext" -> AssetType.PRESENTATION_CONTEXTS.getLabel();
            case "https://meta.linked.archi/core-vis#NotationSet" -> AssetType.VISUAL_NOTATION.getLabel();
            case ARCH + "Model" -> AssetType.MODEL.getLabel();
            default -> "Resource";
        };
    }

    private static String write(Object json) {
        try {
            return JSON.writeValueAsString(json);
        } catch (JsonProcessingException e) {
            throw new IllegalStateException("Could not write the catalogue's JSON-LD", e);
        }
    }
}
