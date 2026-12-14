package archi.docgen;

import java.io.IOException;
import java.io.Writer;
import java.nio.file.Files;
import java.nio.file.Path;
import java.util.Comparator;
import java.util.List;
import java.util.logging.Logger;
import java.util.regex.Pattern;

import org.eclipse.rdf4j.model.BNode;
import org.eclipse.rdf4j.model.IRI;
import org.eclipse.rdf4j.model.Model;
import org.eclipse.rdf4j.model.Resource;
import org.eclipse.rdf4j.model.impl.LinkedHashModel;
import org.eclipse.rdf4j.model.vocabulary.DCAT;
import org.eclipse.rdf4j.model.vocabulary.DCTERMS;
import org.eclipse.rdf4j.model.vocabulary.FOAF;
import org.eclipse.rdf4j.model.vocabulary.OWL;
import org.eclipse.rdf4j.model.vocabulary.RDF;
import org.eclipse.rdf4j.model.vocabulary.SKOS;
import org.eclipse.rdf4j.model.vocabulary.VANN;
import org.eclipse.rdf4j.model.vocabulary.XSD;
import org.eclipse.rdf4j.rio.RDFFormat;
import org.eclipse.rdf4j.rio.Rio;
import org.eclipse.rdf4j.rio.WriterConfig;
import org.eclipse.rdf4j.rio.helpers.BasicWriterSettings;
import org.eclipse.rdf4j.rio.jsonld.JSONLDMode;
import org.eclipse.rdf4j.rio.jsonld.JSONLDSettings;

import static org.eclipse.rdf4j.model.util.Values.bnode;
import static org.eclipse.rdf4j.model.util.Values.iri;
import static org.eclipse.rdf4j.model.util.Values.literal;

/**
 * The DCAT catalogue of the site's semantic assets, built as RDF and written as
 * {@code catalog.ttl} and {@code catalog.jsonld} — the data behind
 * {@code https://meta.linked.archi/catalog}.
 *
 * <p>A dataset is one published document: its IRI is the document's URL (the
 * namespace without a trailing {@code #}), and it carries the namespace and
 * prefix, the HTML page, one distribution per file served beside it, and its
 * section of the index page as {@code dcat:theme}. A metamodel manifest's
 * dataset also names its {@code arch:Metamodel} with {@code foaf:primaryTopic},
 * with that metamodel's label, so a tool can list the metamodels from the
 * catalogue alone. Left out: assets whose namespace is not on this site
 * (nothing here serves them), and assets with no namespace — one ending in
 * neither {@code #} nor {@code /}, such as an ontology IRI the generator fell
 * back to because the file declares no {@code vann:preferredNamespaceUri}.
 *
 * <p>Datasets are written in IRI order, so the output does not depend on the
 * order the files were found in. {@code catalog-shapes.ttl} next to the
 * generator states what the catalogue must hold; {@code generate-docs.sh}
 * checks it after every run.
 */
public final class CatalogBuilder {

    private static final Logger LOG = Logger.getLogger(CatalogBuilder.class.getName());

    public static final String BASE = "https://meta.linked.archi/";
    public static final String CATALOG = BASE + "catalog";
    public static final String THEMES = CATALOG + "#themes";

    private static final String ARCH = "https://meta.linked.archi/core#";
    private static final String ADMS = "http://www.w3.org/ns/adms#";
    private static final String ADMS_STATUS = "http://purl.org/adms/status/";
    private static final String IANA = "http://www.iana.org/assignments/media-types/";
    private static final IRI CC_BY_4 = iri("https://creativecommons.org/licenses/by/4.0/");
    private static final Pattern DATE = Pattern.compile("\\d{4}-\\d{2}-\\d{2}");

    /** A section of the index page, the theme of the datasets listed in it. */
    public record Theme(String id, String label) {
        IRI iri() { return org.eclipse.rdf4j.model.util.Values.iri(CATALOG + "#" + id); }
    }

    /** A metamodel a manifest declares. */
    public record MetamodelRef(String iri, String label) {}

    /** What the catalogue says about one asset. */
    public record Asset(
            String namespace, String relPath, AssetType type,
            String title, String description, String version, String modified,
            String status, String creator, String license, String prefix,
            List<String> files, Theme theme, String keyword, List<MetamodelRef> metamodels) {}

    private CatalogBuilder() {}

    /** The catalogue: its own description, the theme scheme, and a dataset per asset on this site. */
    public static Model build(String title, String description, String issued,
                              List<Theme> themes, List<Asset> assets) {
        Model m = new LinkedHashModel();
        m.setNamespace("dcat", DCAT.NAMESPACE);
        m.setNamespace("dcterms", DCTERMS.NAMESPACE);
        m.setNamespace("foaf", FOAF.NAMESPACE);
        m.setNamespace("skos", SKOS.NAMESPACE);
        m.setNamespace("vann", VANN.NAMESPACE);
        m.setNamespace("owl", OWL.NAMESPACE);
        m.setNamespace("xsd", XSD.NAMESPACE);
        m.setNamespace("adms", ADMS);
        m.setNamespace("arch", ARCH);

        IRI catalog = iri(CATALOG);
        IRI scheme = iri(THEMES);
        List<Asset> onSite = assets.stream()
                .filter(a -> {
                    String ns = a.namespace();
                    if (!ns.startsWith(BASE)) {
                        LOG.info("Not in the catalogue (namespace not on " + BASE + "): " + ns);
                        return false;
                    }
                    if (!ns.endsWith("#") && !ns.endsWith("/")) {
                        LOG.info("Not in the catalogue (no namespace, only " + ns + "): " + a.relPath());
                        return false;
                    }
                    return true;
                })
                .sorted(Comparator.comparing(a -> documentIri(a.namespace())))
                .toList();
        String modified = onSite.stream()
                .map(Asset::modified)
                .filter(d -> d != null && DATE.matcher(d).matches())
                .max(Comparator.naturalOrder())
                .orElse(issued);

        m.add(catalog, RDF.TYPE, DCAT.CATALOG);
        m.add(catalog, DCTERMS.TITLE, literal(title, "en"));
        if (description != null && !description.isBlank()) m.add(catalog, DCTERMS.DESCRIPTION, literal(description, "en"));
        m.add(catalog, DCTERMS.LANGUAGE, iri("http://id.loc.gov/vocabulary/iso639-1/en"));
        m.add(catalog, DCTERMS.LICENSE, CC_BY_4);
        m.add(catalog, DCTERMS.ISSUED, literal(issued, XSD.DATE));
        m.add(catalog, DCTERMS.MODIFIED, literal(modified, XSD.DATE));
        IRI publisher = iri("https://linked.archi");
        m.add(catalog, DCTERMS.PUBLISHER, publisher);
        m.add(publisher, RDF.TYPE, FOAF.ORGANIZATION);
        m.add(publisher, FOAF.NAME, literal("Linked.Archi"));
        m.add(catalog, FOAF.HOMEPAGE, iri(BASE));
        m.add(catalog, DCAT.THEME_TAXONOMY, scheme);

        m.add(scheme, RDF.TYPE, SKOS.CONCEPT_SCHEME);
        m.add(scheme, SKOS.PREF_LABEL, literal("Sections of the Linked.Archi catalogue", "en"));
        for (Theme theme : themes) {
            IRI t = theme.iri();
            m.add(t, RDF.TYPE, SKOS.CONCEPT);
            m.add(t, SKOS.PREF_LABEL, literal(theme.label(), "en"));
            m.add(t, SKOS.NOTATION, literal(theme.id()));
            m.add(t, SKOS.IN_SCHEME, scheme);
            m.add(t, SKOS.TOP_CONCEPT_OF, scheme);
            m.add(scheme, SKOS.HAS_TOP_CONCEPT, t);
        }

        for (Asset a : onSite) {
            IRI ds = iri(documentIri(a.namespace()));
            m.add(catalog, DCAT.HAS_DATASET, ds);
            m.add(ds, RDF.TYPE, DCAT.DATASET);
            m.add(ds, DCTERMS.TITLE, literal(a.title(), "en"));
            if (notBlank(a.description())) m.add(ds, DCTERMS.DESCRIPTION, literal(a.description().strip(), "en"));
            m.add(ds, DCTERMS.CONFORMS_TO, iri(conformsTo(a.type())));
            m.add(ds, VANN.PREFERRED_NAMESPACE_URI, literal(a.namespace()));
            if (notBlank(a.prefix())) m.add(ds, VANN.PREFERRED_NAMESPACE_PREFIX, literal(a.prefix()));
            if (notBlank(a.version())) m.add(ds, OWL.VERSIONINFO, literal(a.version()));
            if (notBlank(a.modified()) && DATE.matcher(a.modified()).matches()) {
                m.add(ds, DCTERMS.MODIFIED, literal(a.modified(), XSD.DATE));
            }
            IRI status = admsStatus(a.status());
            if (status != null) m.add(ds, iri(ADMS + "status"), status);
            m.add(ds, DCTERMS.LICENSE, license(a.license()));
            if (notBlank(a.creator())) {
                BNode creator = bnode();
                m.add(ds, DCTERMS.CREATOR, creator);
                m.add(creator, RDF.TYPE, FOAF.PERSON);
                m.add(creator, FOAF.NAME, literal(a.creator()));
            }
            if (a.theme() != null) m.add(ds, DCAT.THEME, a.theme().iri());
            if (notBlank(a.keyword())) m.add(ds, DCAT.KEYWORD, literal(a.keyword(), "en"));
            String page = BASE + a.relPath() + "/";
            m.add(ds, DCAT.LANDING_PAGE, iri(page));
            for (String file : a.files().stream().sorted().toList()) {
                String mediaType = mediaType(file);
                if (mediaType == null) continue;
                BNode dist = bnode();
                m.add(ds, DCAT.HAS_DISTRIBUTION, dist);
                m.add(dist, RDF.TYPE, DCAT.DISTRIBUTION);
                m.add(dist, DCAT.ACCESS_URL, iri(page + file));
                m.add(dist, DCAT.DOWNLOAD_URL, iri(page + file));
                m.add(dist, DCAT.MEDIA_TYPE, iri(IANA + mediaType));
            }
            for (MetamodelRef mm : a.metamodels()) {
                IRI subject = iri(mm.iri());
                m.add(ds, FOAF.PRIMARY_TOPIC, subject);
                m.add(subject, RDF.TYPE, iri(ARCH + "Metamodel"));
                if (notBlank(mm.label())) m.add(subject, SKOS.PREF_LABEL, literal(mm.label(), "en"));
            }
        }
        return m;
    }

    /** Write the catalogue as {@code catalog.ttl} and {@code catalog.jsonld} into {@code dir}. */
    public static void write(Model catalog, Path dir) throws IOException {
        WriterConfig turtle = new WriterConfig();
        turtle.set(BasicWriterSettings.PRETTY_PRINT, true);
        turtle.set(BasicWriterSettings.INLINE_BLANK_NODES, true);
        try (Writer out = Files.newBufferedWriter(dir.resolve("catalog.ttl"))) {
            Rio.write(catalog, out, RDFFormat.TURTLE, turtle);
        }
        WriterConfig jsonld = new WriterConfig();
        jsonld.set(JSONLDSettings.JSONLD_MODE, JSONLDMode.COMPACT);
        jsonld.set(BasicWriterSettings.PRETTY_PRINT, true);
        try (Writer out = Files.newBufferedWriter(dir.resolve("catalog.jsonld"))) {
            Rio.write(catalog, out, RDFFormat.JSONLD, jsonld);
        }
        LOG.info("Generated: " + dir.resolve("catalog.ttl") + ", " + dir.resolve("catalog.jsonld"));
    }

    /** The document a namespace names: the namespace without a trailing {@code #}. */
    static String documentIri(String namespace) {
        return namespace.endsWith("#") ? namespace.substring(0, namespace.length() - 1) : namespace;
    }

    private static boolean notBlank(String s) {
        return s != null && !s.isBlank();
    }

    private static String conformsTo(AssetType type) {
        return switch (type) {
            // The relationship tables are an OWL ontology document (they declare the properties they use);
            // only their page differs.
            case OWL_ONTOLOGY, RELATIONSHIP_TABLES -> OWL.NAMESPACE + "Ontology";
            case SHACL_SHAPES, SHACL_DERIVATION_RULES -> "http://www.w3.org/ns/shacl#";
            case SKOS_TAXONOMY, REFERENCE_DATA -> SKOS.NAMESPACE + "ConceptScheme";
            case METAMODEL_MANIFEST -> ARCH + "Metamodel";
            case VIEWPOINT_DEFINITIONS -> ARCH + "Viewpoint";
            case DELIVERABLE_TEMPLATES -> ARCH + "DeliverableTemplate";
            case QUESTION_SET -> ARCH + "QuestionSet";
            case PRESENTATION_CONTEXTS -> ARCH + "PresentationContext";
            case VISUAL_NOTATION -> "https://meta.linked.archi/core-vis#NotationSet";
            case MODEL -> ARCH + "Model";
            case UNKNOWN -> DCAT.NAMESPACE + "Resource";
        };
    }

    /** ADMS status for {@code bibo:status}; none when the asset does not say. */
    private static IRI admsStatus(String status) {
        if (!notBlank(status)) return null;
        String s = status.strip().toLowerCase();
        if (s.contains("draft") || s.contains("unstable") || s.contains("testing") || s.contains("development")) {
            return iri(ADMS_STATUS + "UnderDevelopment");
        }
        if (s.contains("deprecated")) return iri(ADMS_STATUS + "Deprecated");
        if (s.contains("withdrawn")) return iri(ADMS_STATUS + "Withdrawn");
        return iri(ADMS_STATUS + "Completed");
    }

    /** The asset's licence as an IRI, CC BY 4.0 when it names none. */
    private static Resource license(String license) {
        if (notBlank(license) && license.strip().matches("https?://\\S+")) return iri(license.strip());
        return CC_BY_4;
    }

    /** The IANA media type of a file served beside a page, or null for one that is not RDF. */
    private static String mediaType(String file) {
        if (file.endsWith(".ttl")) return "text/turtle";
        if (file.endsWith(".jsonld")) return "application/ld+json";
        if (file.endsWith(".owl")) return "application/rdf+xml";
        if (file.endsWith(".nt")) return "application/n-triples";
        return null;
    }
}
