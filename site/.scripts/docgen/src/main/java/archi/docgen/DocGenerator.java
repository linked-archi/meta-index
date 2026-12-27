package archi.docgen;

import archi.docgen.renderer.*;
import com.sun.net.httpserver.HttpServer;
import org.eclipse.rdf4j.model.BNode;
import org.eclipse.rdf4j.model.IRI;
import org.eclipse.rdf4j.model.Model;
import org.eclipse.rdf4j.model.Namespace;
import org.eclipse.rdf4j.model.Statement;
import org.eclipse.rdf4j.model.impl.LinkedHashModel;
import org.eclipse.rdf4j.model.impl.SimpleValueFactory;
import org.eclipse.rdf4j.model.util.Models;
import org.eclipse.rdf4j.model.vocabulary.DCTERMS;
import org.eclipse.rdf4j.model.vocabulary.OWL;
import org.eclipse.rdf4j.model.vocabulary.RDF;
import org.eclipse.rdf4j.repository.Repository;
import org.eclipse.rdf4j.repository.RepositoryConnection;
import org.eclipse.rdf4j.repository.sail.SailRepository;
import org.eclipse.rdf4j.rio.ParserConfig;
import org.eclipse.rdf4j.rio.RDFFormat;
import org.eclipse.rdf4j.rio.Rio;
import org.eclipse.rdf4j.rio.WriterConfig;
import org.eclipse.rdf4j.rio.helpers.BasicParserSettings;
import org.eclipse.rdf4j.rio.helpers.BasicWriterSettings;
import org.eclipse.rdf4j.rio.helpers.ParseErrorCollector;
import org.eclipse.rdf4j.rio.jsonld.JSONLDMode;
import org.eclipse.rdf4j.rio.jsonld.JSONLDSettings;
import org.eclipse.rdf4j.sail.memory.MemoryStore;
import org.yaml.snakeyaml.Yaml;

import java.io.File;
import java.io.FileInputStream;
import java.io.IOException;
import java.io.StringReader;
import java.io.StringWriter;
import java.net.InetAddress;
import java.net.InetSocketAddress;
import java.nio.charset.StandardCharsets;
import java.nio.file.*;
import java.nio.file.attribute.BasicFileAttributes;
import java.util.*;
import java.util.concurrent.ConcurrentHashMap;
import java.util.logging.Logger;
import java.util.regex.Matcher;
import java.util.regex.Pattern;
import java.util.stream.Collectors;
import java.util.stream.Stream;

public class DocGenerator {

    private static final Logger LOG = Logger.getLogger(DocGenerator.class.getName());
    private static final SimpleValueFactory VF = SimpleValueFactory.getInstance();

    /** What WIDOCO takes for an ontology's previous version, besides dcterms:replaces. */
    private static final List<IRI> PREVIOUS_VERSION_PROPERTIES = List.of(
        OWL.PRIORVERSION,
        VF.createIRI("http://purl.org/dc/elements/1.1/replaces"),
        VF.createIRI("http://purl.org/pav/previousVersion"),
        VF.createIRI("http://www.w3.org/ns/prov#wasRevisionOf"));

    /** A version of an ontology that the build keeps, published at its address. */
    private record KeptVersion(String address, String namespace, String version, Path file) {}

    /** The kept versions, by address without its "#". */
    private Map<String, KeptVersion> keptVersions = Map.of();
    /** A file of this build for each namespace, version IRI and kept version, without "#". */
    private final Map<String, Path> localVersions = new HashMap<>();
    /** Serves WIDOCO the previous versions it compares with, from this build's files. */
    private PreviousVersionServer previousVersionServer;

    public static void main(String[] args) {
        String inputPath = null;
        String outputPath = null;
        String indexConfig = null;
        String versions = null;
        String versionsOutput = null;
        boolean filenameFallback = true;

        // Parse CLI arguments
        for (int i = 0; i < args.length; i++) {
            switch (args[i]) {
                case "--input" -> { if (i + 1 < args.length) inputPath = args[++i]; }
                case "--output" -> { if (i + 1 < args.length) outputPath = args[++i]; }
                case "--index" -> { if (i + 1 < args.length) indexConfig = args[++i]; }
                case "--versions" -> { if (i + 1 < args.length) versions = args[++i]; }
                case "--versions-output" -> { if (i + 1 < args.length) versionsOutput = args[++i]; }
                case "--no-filename-fallback" -> filenameFallback = false;
            }
        }

        if (inputPath == null || outputPath == null || (versions == null) != (versionsOutput == null)) {
            System.err.println("Usage: DocGenerator --input <path> --output <path> [--index <yaml>]"
                + " [--versions <versions.json> --versions-output <path>] [--no-filename-fallback]");
            System.exit(1);
        }

        int exitCode = new DocGenerator().run(Path.of(inputPath), Path.of(outputPath), filenameFallback, indexConfig,
            versions == null ? null : Path.of(versions), versionsOutput == null ? null : Path.of(versionsOutput));
        System.exit(exitCode);
    }

    public int run(Path inputPath, Path outputPath, boolean filenameFallback, String indexConfigPath) {
        return run(inputPath, outputPath, filenameFallback, indexConfigPath, null, null);
    }

    /**
     * @param versionsManifest the kept versions, as the assembly lists them, or null
     * @param versionsOutput where their pages go, apart from the others, or null
     */
    public int run(Path inputPath, Path outputPath, boolean filenameFallback, String indexConfigPath,
                   Path versionsManifest, Path versionsOutput) {
        try {
            if (versionsManifest != null) {
                keptVersions = loadKeptVersions(versionsManifest);
                LOG.info("Keeps " + keptVersions.size() + " previous versions, from " + versionsManifest);
            }
            // 1. Discover TTL files
            List<Path> ttlFiles = discoverTtlFiles(inputPath);
            if (ttlFiles.isEmpty()) {
                LOG.warning("No .ttl files found in: " + inputPath);
                return 0;
            }
            LOG.info("Found " + ttlFiles.size() + " TTL files.");

            // 2. Create RDF4J repository and load all files
            Repository repo = new SailRepository(new MemoryStore());
            repo.init();

            Map<Path, IRI> graphMap = new LinkedHashMap<>();
            try (RepositoryConnection conn = repo.getConnection()) {
                for (Path file : ttlFiles) {
                    IRI graphIRI = VF.createIRI("file://" + file.toAbsolutePath().toString());
                    try (var in = new FileInputStream(file.toFile())) {
                        conn.add(in, "", RDFFormat.TURTLE, graphIRI);
                        graphMap.put(file, graphIRI);
                    } catch (Exception e) {
                        LOG.warning("Failed to parse: " + file + " — " + e.getMessage());
                    }
                }

                // 3. Classify all files
                AssetRouter router = new AssetRouter(filenameFallback);
                Map<Path, AssetType> classifications = router.classifyAll(conn, graphMap);

                // 4. Build cross-reference resolver
                NamespaceResolver nsResolver = new NamespaceResolver();
                CrossReferenceResolver xref = new CrossReferenceResolver();
                Map<Path, String> outputPaths = new LinkedHashMap<>();

                // Build output paths — detect namespace collisions and disambiguate
                // Process metamodel manifests first so they get the primary namespace path
                Map<String, Path> pathOwner = new LinkedHashMap<>();
                Set<String> documented = new HashSet<>();
                List<Map.Entry<Path, AssetType>> sorted = new ArrayList<>(classifications.entrySet());
                sorted.sort((a, b) -> {
                    // Metamodel manifests first, then by path
                    int aPri = a.getValue() == AssetType.METAMODEL_MANIFEST ? 0 : 1;
                    int bPri = b.getValue() == AssetType.METAMODEL_MANIFEST ? 0 : 1;
                    if (aPri != bPri) return aPri - bPri;
                    return a.getKey().compareTo(b.getKey());
                });
                for (var entry : sorted) {
                    if (entry.getValue() == AssetType.UNKNOWN) continue;
                    IRI graphIRI = graphMap.get(entry.getKey());
                    Optional<String> nsUri = nsResolver.resolveNamespaceUri(conn, graphIRI);
                    if (nsUri.isPresent()) {
                        String relPath = NamespaceResolver.namespaceToPath(nsUri.get());
                        Path file = entry.getKey();

                        if (pathOwner.containsKey(relPath)) {
                            // Collision — use filename (without .ttl) as the output path
                            String fileName = file.getFileName().toString().replaceAll("\\.ttl$", "");
                            relPath = fileName;
                            // Register individual resource URIs from this file so the metamodel
                            // can link to this page when referencing those individuals
                            registerIndividualUris(conn, graphIRI, relPath, entry.getValue(), xref);
                        } else {
                            pathOwner.put(relPath, file);
                            // Primary owner registers for cross-reference resolution
                            xref.register(nsUri.get(), relPath, entry.getValue());
                        }

                        outputPaths.put(file, relPath);
                        documented.add(nsUri.get());
                    }
                }

                // A file of this build for each namespace and version IRI, and the kept
                // versions: WIDOCO reads an ontology's previous version from these
                for (var entry : graphMap.entrySet()) {
                    nsResolver.resolveNamespaceUri(conn, entry.getValue())
                        .ifPresent(ns -> localVersions.putIfAbsent(withoutHash(ns), entry.getKey()));
                    for (String iri : versionIris(conn, entry.getValue())) {
                        localVersions.putIfAbsent(withoutHash(iri), entry.getKey());
                    }
                }
                keptVersions.values().forEach(kept -> localVersions.put(kept.address(), kept.file()));

                // 5. Generate documentation for each file
                // Load index config early — needed for WIDOCO parameters
                IndexConfig idxConfig = null;
                if (indexConfigPath != null) {
                    idxConfig = IndexConfig.load(Path.of(indexConfigPath));
                }
                if (idxConfig == null && Files.isDirectory(inputPath)) {
                    idxConfig = IndexConfig.load(inputPath.resolve("docgen-index.yaml"));
                }
                IndexConfig.WidocoConfig widocoConfig = idxConfig != null ? idxConfig.widoco : new IndexConfig.WidocoConfig();

                TemplateEngine templateEngine = new TemplateEngine();
                MetadataExtractor metaExtractor = new MetadataExtractor();
                Renderers renderers = new Renderers(templateEngine);

                int errors = 0;
                for (var entry : classifications.entrySet()) {
                    Path file = entry.getKey();
                    AssetType type = entry.getValue();
                    if (type == AssetType.UNKNOWN) continue;

                    String relPath = outputPaths.get(file);
                    if (relPath == null) {
                        LOG.warning("No output path for: " + file);
                        errors++;
                        continue;
                    }

                    IRI graphIRI = graphMap.get(file);
                    MetadataExtractor.Metadata meta = metaExtractor.extract(conn, graphIRI);
                    // Ensure namespace URI is set (from resolver if not in metadata)
                    if (meta.namespaceUri == null) {
                        Optional<String> nsUri = nsResolver.resolveNamespaceUri(conn, graphIRI);
                        nsUri.ifPresent(uri -> meta.namespaceUri = uri);
                    }

                    try {
                        String ttlFileName = file.getFileName().toString();
                        xref.setCurrentPage(relPath);
                        templateEngine.setCurrentPagePath(relPath);
                        templateEngine.setJsonLd(JsonLdGenerator.assetJsonLd(
                            type, meta, CatalogBuilder.BASE + relPath + "/", ttlFileName));
                        Path outDir = outputPath.resolve(relPath);
                        String html = renderPage(type, file, conn, graphIRI, meta, xref, renderers, outDir, widocoConfig, null);
                        if (html != null) {
                            writeRenderedPage(html, type, file, conn, graphIRI, outDir);
                        }
                    } catch (Exception e) {
                        LOG.severe("Error generating docs for " + file + ": " + e.getMessage());
                        e.printStackTrace();
                        errors++;
                    }
                }

                LOG.info("Documentation generation complete. " + (classifications.size() - errors) + " succeeded, " + errors + " failed.");

                // 6. Generate index page
                generateIndexPage(outputPath, classifications, outputPaths, conn, graphMap, metaExtractor, nsResolver, idxConfig);

                // 7. The kept versions, each at its address, outside the index and the
                //    catalogue, after the pages of the current versions
                if (versionsOutput != null) {
                    errors += generateKeptVersions(conn, new AssetRouter(filenameFallback), metaExtractor, xref,
                        templateEngine, renderers, widocoConfig, versionsOutput, documented);
                }

                // 8. No page may carry the path it was generated at
                replaceLocalPaths(outputPath);

                // 9. Nor link back from its provenance with a Windows path
                fixProvenanceBackLinks(outputPath);

                if (versionsOutput != null && Files.isDirectory(versionsOutput)) {
                    replaceLocalPaths(versionsOutput);
                    fixProvenanceBackLinks(versionsOutput);
                }

                return errors > 0 ? 1 : 0;

            } finally {
                repo.shutDown();
                if (previousVersionServer != null) previousVersionServer.stop();
            }

        } catch (Exception e) {
            LOG.severe("Fatal error: " + e.getMessage());
            e.printStackTrace();
            return 1;
        }
    }

    /** The renderers of every asset type but OWL ontologies, which WIDOCO documents. */
    private record Renderers(ShaclDocRenderer shacl, SkosDocRenderer skos, MetamodelDocRenderer metamodel,
                             ViewpointDocRenderer viewpoint, TemplateDocRenderer template,
                             QuestionSetDocRenderer question, RelationshipTablesDocRenderer tables,
                             PresentationDocRenderer presentation, NotationDocRenderer notation,
                             ModelDocRenderer model) {
        Renderers(TemplateEngine engine) {
            this(new ShaclDocRenderer(engine), new SkosDocRenderer(engine), new MetamodelDocRenderer(engine),
                new ViewpointDocRenderer(engine), new TemplateDocRenderer(engine),
                new QuestionSetDocRenderer(engine), new RelationshipTablesDocRenderer(engine),
                new PresentationDocRenderer(engine), new NotationDocRenderer(engine),
                new ModelDocRenderer(engine));
        }
    }

    /**
     * The page of an asset: WIDOCO writes an ontology's into {@code outDir} and this
     * returns null; for the other types, the HTML of their renderer.
     *
     * @param kept the version the file is, if it is a kept one, else null
     */
    private String renderPage(AssetType type, Path file, RepositoryConnection conn, IRI graphIRI,
                              MetadataExtractor.Metadata meta, CrossReferenceResolver xref, Renderers renderers,
                              Path outDir, IndexConfig.WidocoConfig wc, KeptVersion kept) throws Exception {
        String ttlFileName = file.getFileName().toString();
        return switch (type) {
            case OWL_ONTOLOGY -> generateOwlDoc(file, outDir, wc, meta.rights, kept);
            case SHACL_SHAPES, SHACL_DERIVATION_RULES -> renderers.shacl().render(conn, graphIRI, meta, xref, ttlFileName, Files.readString(file));
            case RELATIONSHIP_TABLES -> renderers.tables().render(conn, graphIRI, meta, xref, ttlFileName);
            case SKOS_TAXONOMY, REFERENCE_DATA -> renderers.skos().render(conn, graphIRI, meta, xref, ttlFileName, Files.readString(file));
            case METAMODEL_MANIFEST -> renderers.metamodel().render(conn, graphIRI, meta, xref, ttlFileName, Files.readString(file));
            case VIEWPOINT_DEFINITIONS -> renderers.viewpoint().render(conn, graphIRI, meta, xref, ttlFileName, Files.readString(file));
            case DELIVERABLE_TEMPLATES -> renderers.template().render(conn, graphIRI, meta, xref, ttlFileName, file);
            case QUESTION_SET -> renderers.question().render(conn, graphIRI, meta, xref, ttlFileName, Files.readString(file));
            case PRESENTATION_CONTEXTS -> renderers.presentation().render(conn, graphIRI, meta, xref, ttlFileName, Files.readString(file));
            case VISUAL_NOTATION -> renderers.notation().render(conn, graphIRI, meta, xref, ttlFileName, Files.readString(file));
            case MODEL -> renderers.model().render(conn, graphIRI, meta, xref, ttlFileName, Files.readString(file));
            default -> null;
        };
    }

    /** A renderer's page, with its source Turtle, and a template's files, beside it. */
    private void writeRenderedPage(String html, AssetType type, Path file, RepositoryConnection conn,
                                   IRI graphIRI, Path outDir) throws IOException {
        Files.createDirectories(outDir);
        Files.copy(file, outDir.resolve(file.getFileName().toString()), StandardCopyOption.REPLACE_EXISTING);
        if (type == AssetType.DELIVERABLE_TEMPLATES) {
            copyTemplateFiles(conn, graphIRI, file, outDir);
        }
        Files.writeString(outDir.resolve("index.html"), html);
        LOG.info("Generated: " + outDir.resolve("index.html"));
    }

    /**
     * The kept versions, as the assembly lists them in {@code .versions/versions.json}:
     * each file's path is relative to the assembled tree, the folder above the list.
     */
    private Map<String, KeptVersion> loadKeptVersions(Path manifest) throws IOException {
        Path tree = manifest.toAbsolutePath().getParent().getParent();
        Map<String, Object> listing = new Yaml().load(Files.readString(manifest));
        Map<String, KeptVersion> kept = new LinkedHashMap<>();
        for (var entry : listing.entrySet()) {
            if (!(entry.getValue() instanceof Map<?, ?> fields)) {
                throw new IOException("Not a kept version in " + manifest + ": " + entry.getKey());
            }
            Path file = tree.resolve(String.valueOf(fields.get("file"))).normalize();
            if (!file.startsWith(tree) || !Files.isRegularFile(file)) {
                throw new IOException("No file for the kept version " + entry.getKey() + ": " + file);
            }
            kept.put(withoutHash(entry.getKey()), new KeptVersion(withoutHash(entry.getKey()),
                String.valueOf(fields.get("namespace")), String.valueOf(fields.get("version")), file));
        }
        return kept;
    }

    /**
     * A page for each kept version of an asset this run documents, at the version's
     * address under {@code versionsOutput}: the page its renderer or WIDOCO writes,
     * with a note that it is a kept version, and the file as kept for its RDF. Each
     * file is in the store only while its page is made, so it reaches no other page.
     */
    private int generateKeptVersions(RepositoryConnection conn, AssetRouter router, MetadataExtractor metaExtractor,
                                     CrossReferenceResolver xref, TemplateEngine templateEngine, Renderers renderers,
                                     IndexConfig.WidocoConfig wc, Path versionsOutput, Set<String> documented)
            throws IOException {
        int generated = 0;
        int errors = 0;
        for (KeptVersion kept : keptVersions.values()) {
            if (!documented.contains(kept.namespace())) continue;
            String relPath = kept.address().substring(CatalogBuilder.BASE.length());
            Path outDir = versionsOutput.resolve(relPath);
            IRI graphIRI = VF.createIRI("file://" + kept.file().toAbsolutePath());
            try {
                try (var in = new FileInputStream(kept.file().toFile())) {
                    conn.add(in, "", RDFFormat.TURTLE, graphIRI);
                }
                AssetType type = router.classifyAll(conn, Map.of(kept.file(), graphIRI)).get(kept.file());
                MetadataExtractor.Metadata meta = metaExtractor.extract(conn, graphIRI);
                if (meta.namespaceUri == null) meta.namespaceUri = kept.namespace();
                String ttlFileName = kept.file().getFileName().toString();
                xref.setCurrentPage(relPath);
                templateEngine.setCurrentPagePath(relPath);
                templateEngine.setJsonLd(JsonLdGenerator.assetJsonLd(
                    type, meta, CatalogBuilder.BASE + relPath + "/", ttlFileName));
                String html = renderPage(type, kept.file(), conn, graphIRI, meta, xref, renderers, outDir, wc, kept);
                if (html != null) {
                    writeRenderedPage(html, type, kept.file(), conn, graphIRI, outDir);
                }
                Path page = outDir.resolve(type == AssetType.OWL_ONTOLOGY ? "index-en.html" : "index.html");
                if (!Files.isRegularFile(page)) {
                    throw new IOException("no page for " + kept.file().getFileName() + " (" + type + ")");
                }
                // The RDF at the address is the file as kept, as for a current version
                Files.copy(kept.file(), outDir.resolve("ontology.ttl"), StandardCopyOption.REPLACE_EXISTING);
                markKeptVersion(page, kept, type == AssetType.OWL_ONTOLOGY ? relPath : null);
                generated++;
            } catch (Exception e) {
                LOG.severe("Error generating the kept version " + kept.address() + ": " + e.getMessage());
                errors++;
            } finally {
                conn.clear(graphIRI);
            }
        }
        LOG.info("Kept versions: " + generated + " generated, " + errors + " failed.");
        return errors;
    }

    /**
     * Say on a kept version's page which version it is and where the current one is.
     * Its WIDOCO page gets the canonical link that build-site.sh gives the current
     * ones, which are in the site before the kept versions are.
     */
    private void markKeptVersion(Path page, KeptVersion kept, String canonicalRoute) throws IOException {
        String html = Files.readString(page);
        Matcher body = Pattern.compile("<body[^>]*>").matcher(html);
        if (!body.find()) throw new IOException("No <body> in " + page);
        String current = "/" + NamespaceResolver.namespaceToPath(kept.namespace());
        String note = "\n<p class=\"kept-version\" style=\"margin:0;padding:.6em 1em;background:#fff4ce;"
            + "border-bottom:1px solid #e3cf8a;font:15px/1.45 system-ui,sans-serif;color:#3d3200\">"
            + "This is version " + HtmlTemplate.esc(kept.version()) + ", kept as it was published. "
            + "The current version is at <a href=\"" + HtmlTemplate.esc(current) + "\">"
            + HtmlTemplate.esc(kept.namespace()) + "</a>.</p>";
        html = html.substring(0, body.end()) + note + html.substring(body.end());
        if (canonicalRoute != null) {
            int head = html.indexOf("</head>");
            if (head < 0) throw new IOException("No </head> in " + page);
            html = html.substring(0, head) + "<link rel=\"canonical\" href=\"" + CatalogBuilder.BASE
                + canonicalRoute + "\">" + html.substring(head);
        }
        Files.writeString(page, html);
    }

    /** The version IRIs that a file's ontologies state. */
    private List<String> versionIris(RepositoryConnection conn, IRI graphIRI) {
        String query = "SELECT ?v WHERE { GRAPH <" + graphIRI + "> { ?o <" + OWL.VERSIONIRI + "> ?v } }";
        List<String> iris = new ArrayList<>();
        try (var result = conn.prepareTupleQuery(query).evaluate()) {
            result.forEach(row -> iris.add(row.getValue("v").stringValue()));
        }
        return iris;
    }

    private static String withoutHash(String iri) {
        return iri.endsWith("#") ? iri.substring(0, iri.length() - 1) : iri;
    }

    /**
     * Serves WIDOCO the previous version it compares an ontology with, on this
     * computer: WIDOCO downloads a previous version over HTTP and cannot read a file.
     * Each address on the site maps to the same path here, so putting the site's
     * address back in what WIDOCO wrote is one replacement of {@link #base()}.
     */
    private static final class PreviousVersionServer {
        private final HttpServer server;
        private final Map<String, byte[]> documents = new ConcurrentHashMap<>();

        PreviousVersionServer() throws IOException {
            server = HttpServer.create(new InetSocketAddress(InetAddress.getLoopbackAddress(), 0), 0);
            server.createContext("/", exchange -> {
                byte[] body = documents.get(exchange.getRequestURI().getPath());
                if (body == null) {
                    exchange.sendResponseHeaders(404, -1);
                } else {
                    exchange.getResponseHeaders().set("Content-Type", "text/turtle; charset=utf-8");
                    exchange.sendResponseHeaders(200, body.length);
                    try (var out = exchange.getResponseBody()) {
                        out.write(body);
                    }
                }
                exchange.close();
            });
            server.start();
        }

        /** Where the server's paths start, with its port: http://127.0.0.1:PORT/ */
        String base() {
            return "http://" + server.getAddress().getAddress().getHostAddress() + ":"
                + server.getAddress().getPort() + "/";
        }

        /** Serve a document for a site address, and return its address here. */
        String serve(String siteAddress, String turtle) {
            String path = withoutHash(siteAddress).substring(CatalogBuilder.BASE.length() - 1);
            documents.put(path, turtle.getBytes(StandardCharsets.UTF_8));
            return base() + siteAddress.substring(CatalogBuilder.BASE.length());
        }

        void stop() {
            server.stop(0);
        }
    }

    /**
     * Replace the output directory's absolute path with the site's URL in every
     * generated text file. WIDOCO titles an ontology's provenance page with its
     * {@code owl:versionIRI} and, for an ontology without one, with the folder it
     * wrote the page to — which would publish the build machine's file path.
     */
    private void replaceLocalPaths(Path outputPath) throws IOException {
        String local = outputPath.toAbsolutePath().normalize() + "/";
        int replaced = 0;
        try (var files = Files.walk(outputPath)) {
            for (Path file : files.filter(Files::isRegularFile).toList()) {
                String name = file.getFileName().toString();
                if (!name.matches(".*\\.(html|ttl|jsonld|json|owl|nt)$")) continue;
                String text;
                try {
                    text = Files.readString(file);
                } catch (java.nio.charset.MalformedInputException e) {
                    continue; // not UTF-8 text, so not a page
                }
                if (!text.contains(local)) continue;
                Files.writeString(file, text.replace(local, CatalogBuilder.BASE));
                replaced++;
            }
        }
        if (replaced > 0) LOG.info("Replaced the local output path with " + CatalogBuilder.BASE + " in " + replaced + " files");
    }

    /**
     * WIDOCO links an ontology's provenance page, and the page's Turtle, back to
     * the ontology's page with a Windows path, {@code ..\index-en.html}. A browser
     * reads the backslash as a slash; a crawler or a link checker asks for the
     * path as written and gets a 404, and the Turtle is not valid with it.
     */
    private void fixProvenanceBackLinks(Path outputPath) throws IOException {
        int fixed = 0;
        try (var files = Files.walk(outputPath)) {
            for (Path file : files.filter(Files::isRegularFile).toList()) {
                if (!file.getFileName().toString().matches("provenance-[a-z]{2}\\.(html|ttl)")) continue;
                String text;
                try {
                    text = Files.readString(file);
                } catch (java.nio.charset.MalformedInputException e) {
                    continue; // not UTF-8 text, so not WIDOCO's page
                }
                String slashed = text.replaceAll("\\.\\.\\\\(index-[a-z]{2}\\.html)", "../$1");
                if (slashed.equals(text)) continue;
                Files.writeString(file, slashed);
                fixed++;
            }
        }
        if (fixed > 0) LOG.info("Linked the provenance back to its ontology with a slash in " + fixed + " files");
    }

    private List<Path> discoverTtlFiles(Path inputPath) throws IOException {
        if (Files.isRegularFile(inputPath)) {
            return inputPath.toString().endsWith(".ttl") ? List.of(inputPath) : List.of();
        }
        List<Path> files = new ArrayList<>();
        Files.walkFileTree(inputPath, new SimpleFileVisitor<>() {
            @Override
            public FileVisitResult visitFile(Path file, BasicFileAttributes attrs) {
                if (file.toString().endsWith(".ttl")) {
                    files.add(file);
                }
                return FileVisitResult.CONTINUE;
            }
        });
        return files;
    }

    /**
     * Copy template files referenced by arch:templateResource to the output directory.
     */
    private void copyTemplateFiles(RepositoryConnection conn, IRI graphIRI, Path ttlFile, Path outDir) {
        String ARCH = "https://meta.linked.archi/core#";
        String query = "SELECT ?res WHERE { GRAPH <" + graphIRI + "> { ?s <" + ARCH + "templateResource> ?res } }";
        try (var result = conn.prepareTupleQuery(query).evaluate()) {
            while (result.hasNext()) {
                String resourcePath = result.next().getValue("res").stringValue();
                Path sourcePath = ttlFile.getParent().resolve(resourcePath);
                if (Files.exists(sourcePath)) {
                    Path destPath = outDir.resolve(resourcePath);
                    Files.createDirectories(destPath.getParent());
                    Files.copy(sourcePath, destPath, java.nio.file.StandardCopyOption.REPLACE_EXISTING);
                    LOG.info("Copied template: " + resourcePath);
                }
            }
        } catch (Exception e) {
            LOG.warning("Failed to copy template files: " + e.getMessage());
        }
    }

    /**
     * Register individual resource URIs from a collision file so the metamodel
     * renderer can create relative links to this page.
     */
    private void registerIndividualUris(RepositoryConnection conn, IRI graphIRI,
                                        String outputPath, AssetType type,
                                        CrossReferenceResolver xref) {
        // Find all subject URIs in this graph that are in the base namespace
        String query = "SELECT DISTINCT ?s WHERE { GRAPH <" + graphIRI + "> { ?s ?p ?o } }";
        try (var result = conn.prepareTupleQuery(query).evaluate()) {
            while (result.hasNext()) {
                String uri = result.next().getValue("s").stringValue();
                // Register each individual URI — resolveRelative will match on exact URI
                if (uri.startsWith("https://meta.linked.archi/")) {
                    xref.register(uri, outputPath, type);
                }
            }
        }
    }

    /**
     * @param rights the file's {@code dcterms:rights} statements, which WIDOCO does not show
     * @param kept the version the file is, if it is a kept one, else null
     * @throws IllegalStateException if the page would carry an address on this computer, or if it
     *         would not show the rights statements
     */
    private String generateOwlDoc(Path ttlFile, Path outputDir, IndexConfig.WidocoConfig wc, List<String> rights,
                                  KeptVersion kept) {
        LOG.info("Running WIDOCO for: " + ttlFile.getFileName());
        try {
            Files.createDirectories(outputDir);

            // WIDOCO runs as a separate java -jar process (same as widoco.sh)
            String widocoJar = System.getProperty("widoco.jar", "");
            if (widocoJar.isEmpty()) {
                // Fallback: look in build/widoco/
                Path fallback = Path.of("build", "widoco").toAbsolutePath();
                if (Files.isDirectory(fallback)) {
                    try (var stream = Files.list(fallback)) {
                        widocoJar = stream
                            .filter(p -> p.getFileName().toString().startsWith("widoco-") && p.toString().endsWith(".jar"))
                            .map(p -> p.toAbsolutePath().toString())
                            .findFirst().orElse("");
                    }
                }
            }
            // Ensure absolute path (subprocess runs in a temp directory)
            if (!widocoJar.isEmpty() && !widocoJar.startsWith("/")) {
                widocoJar = Path.of(widocoJar).toAbsolutePath().toString();
            }

            if (widocoJar.isEmpty()) {
                LOG.warning("WIDOCO JAR not found — skipping OWL doc for: " + ttlFile.getFileName());
                return generateOwlPlaceholder(ttlFile, "WIDOCO JAR not found. Run: ./gradlew downloadWidoco");
            }

            List<String> cmd = new ArrayList<>(List.of(
                ProcessHandle.current().info().command().orElse("java"),
                "-Dsun.net.client.defaultConnectTimeout=" + wc.connectTimeoutMs,
                "-Dsun.net.client.defaultReadTimeout=" + wc.readTimeoutMs,
                "-jar", widocoJar,
                "-ontFile", ttlFile.toAbsolutePath().toString(),
                "-outFolder", outputDir.toAbsolutePath().toString()
            ));
            cmd.addAll(wc.flags);

            // Pre-process the ontology if excludeImports or directSubClassOnly is set,
            // or if it replaces a namespace or names a previous version
            Path effectiveOntFile = ttlFile.toAbsolutePath();
            Path tempOntFile = null;
            Model imports = new LinkedHashModel();
            Replaces replaces = stripReplaces(ttlFile);
            Previous previous = previousVersion(ttlFile.getFileName().toString(), replaces.turtle(), kept != null);
            if (wc.excludeImports || wc.directSubClassOnly || !replaces.statements().isEmpty() || previous.changed()) {
                tempOntFile = Files.createTempFile("widoco-preprocessed-", ".ttl");
                String content = previous.turtle();

                if (wc.excludeImports) {
                    String before = content;
                    content = withoutImports(content, ttlFile.getFileName().toString());
                    if (!content.equals(before)) {
                        imports = importsOf(before, ttlFile.getFileName().toString());
                        LOG.info("Stripped owl:imports from: " + ttlFile.getFileName());
                    }
                }

                if (wc.directSubClassOnly) {
                    content = removeRedundantSubClassAxioms(content);
                }

                Files.writeString(tempOntFile, content);
                effectiveOntFile = tempOntFile.toAbsolutePath();
                // Replace -ontFile in the command
                int ontFileIdx = cmd.indexOf("-ontFile");
                if (ontFileIdx >= 0 && ontFileIdx + 1 < cmd.size()) {
                    cmd.set(ontFileIdx + 1, effectiveOntFile.toString());
                }
            }

            ProcessBuilder pb = new ProcessBuilder(cmd);
            // Run WIDOCO in a temp directory so its tmp* dirs don't pollute the project root
            Path widocoWorkDir = Files.createTempDirectory("widoco-work");
            pb.directory(widocoWorkDir.toFile());
            // Redirect WIDOCO output — suppress noisy OWLAPI warnings
            pb.redirectErrorStream(true);
            Process proc = pb.start();
            // Consume output to prevent blocking
            boolean changeLog = false;
            try (var reader = proc.inputReader()) {
                String line;
                while ((line = reader.readLine()) != null) {
                    if (!line.contains("entityExpansionLimit") && !line.contains("SAXParsers")) {
                        if (line.contains("ERROR") || line.contains("Exception")) {
                            LOG.warning("WIDOCO: " + line);
                        }
                    }
                    changeLog |= line.contains("Changelog successfully created");
                }
            }
            int exitCode = proc.waitFor();
            // Clean up WIDOCO's working directory
            try (var walk = Files.walk(widocoWorkDir)) {
                walk.sorted(Comparator.reverseOrder()).map(Path::toFile).forEach(File::delete);
            }
            // Clean up temp ontology file (excludeImports)
            if (tempOntFile != null) {
                Files.deleteIfExists(tempOntFile);
            }

            Path indexEn = outputDir.resolve("index-en.html");
            if (Files.exists(indexEn)) {
                LOG.info("WIDOCO completed for: " + ttlFile.getFileName());
                // The page documents the file alone; its RDF still says what it imports
                if (!imports.isEmpty() && putBack(outputDir, "owl:imports", imports)) {
                    LOG.info("Put owl:imports back into the serializations of " + ttlFile.getFileName());
                }
                if (!replaces.statements().isEmpty()) {
                    showAsText(outputDir, "Replaces:", replaces.head(), replaces.statements());
                }
                if (!previous.statements().isEmpty()) {
                    showAsText(outputDir, "Previous version:", previous.head(), previous.statements());
                }
                // The entry goes after the licence, because a statement can speak of
                // "the cc:license above"
                if (!rights.isEmpty() && !addToHead(indexEn, "Rights:", rights,
                        "<dt>Visualization:</dt>", "<dt>Cite as:</dt>", "</dl>")) {
                    throw new IllegalStateException("No head to show the rights statement in: " + indexEn);
                }
                if (previous.served() != null) {
                    restoreSiteAddresses(outputDir);
                    if (changeLog) {
                        LOG.info("Compared " + ttlFile.getFileName() + " with " + previous.served() + " from this build");
                    } else {
                        LOG.warning("No change log for " + ttlFile.getFileName() + ": WIDOCO could not compare it with "
                            + previous.served());
                    }
                }
            } else {
                LOG.warning("WIDOCO did not produce index-en.html for: " + ttlFile.getFileName() + " (exit=" + exitCode + ")");
            }
        } catch (IllegalStateException e) {
            throw e;
        } catch (Exception e) {
            LOG.warning("WIDOCO failed for " + ttlFile.getFileName() + ": " + e.getMessage());
            return generateOwlPlaceholder(ttlFile, e.getMessage());
        }
        return null;
    }

    /**
     * The {@code owl:imports} statements of a file, with its namespaces, to put back
     * into the serializations of its page. One whose subject is a blank node has no
     * name there to go back to, and is left out with a warning.
     */
    private static Model importsOf(String turtle, String name) throws IOException {
        Model all = readInOrder(turtle);
        Model imports = new LinkedHashModel();
        for (Statement st : all.filter(null, OWL.IMPORTS, null)) {
            if (st.getSubject() instanceof IRI) {
                imports.add(st);
            } else {
                LOG.warning(name + ": an owl:imports of a blank node is not put back into its serializations");
            }
        }
        all.getNamespaces().forEach(imports::setNamespace);
        return imports;
    }

    /**
     * Turtle read so that the same text gives the same blank nodes: labels as
     * written, the others numbered in the order they are read. Text taken out that
     * holds no blank node leaves every other one as it was, so what is left compares
     * with what is expected as a set, where {@link Models#isomorphic} can take
     * minutes on a file of many blank nodes.
     */
    private static Model readInOrder(String turtle) throws IOException {
        SimpleValueFactory numbered = new SimpleValueFactory() {
            private int next;

            @Override
            public BNode createBNode() {
                // "#" is no part of a Turtle label, so a number is no label of the file
                return createBNode("read#" + next++);
            }
        };
        ParserConfig config = new ParserConfig();
        config.set(BasicParserSettings.PRESERVE_BNODE_IDS, true);
        return Rio.parse(new StringReader(turtle), "", RDFFormat.TURTLE, config, numbered, new ParseErrorCollector());
    }

    /** The same statements, blank nodes compared by name: see {@link #readInOrder}. */
    private static boolean sameStatements(Model left, Model expected) {
        return left.size() == expected.size() && left.containsAll(expected);
    }

    /** An object in Turtle that names an IRI: in full, or a prefixed name. */
    private static final String TURTLE_IRI =
        "(?:<[^>\\s]*>|(?:[A-Za-z](?:[\\w.-]*[\\w-])?)?:(?:[\\w:%-](?:[\\w.:%-]*[\\w:%-])?)?)";

    /**
     * The Turtle without its {@code owl:imports} statements. WIDOCO loads every
     * import, and the modules' own from the site, so a page would depend on what
     * the site serves while the build runs. With {@code excludeImports} the page
     * documents the file alone, and a previous version is served without them.
     *
     * <p>The property is removed where it starts a line, with its objects, IRIs in
     * full or prefixed, over as many lines as they take. A ";" goes with it; a "."
     * that ends the subject stays, after the ";" of the line before.
     *
     * @throws IllegalStateException unless the Turtle left is the file without
     *     exactly those statements
     */
    private static String withoutImports(String turtle, String name) {
        if (!turtle.contains("imports")) return turtle;
        try {
            Model all = readInOrder(turtle);
            Model imports = new LinkedHashModel(all.filter(null, OWL.IMPORTS, null));
            if (imports.isEmpty()) return turtle;

            List<String> names = new ArrayList<>(List.of(Pattern.quote("<" + OWL.IMPORTS.stringValue() + ">")));
            for (Namespace ns : all.getNamespaces()) {
                if (ns.getName().equals(OWL.NAMESPACE)) names.add(Pattern.quote(ns.getPrefix() + ":imports"));
            }
            Pattern property = Pattern.compile("(?m)^([ \\t]*)(?:" + String.join("|", names) + ")\\s+"
                + TURTLE_IRI + "(?:\\s*,\\s*" + TURTLE_IRI + ")*\\s*([;.])[ \\t]*(\\r?\\n)?");
            String stripped = property.matcher(turtle).replaceAll(m -> m.group(2).equals(";") ? ""
                : Matcher.quoteReplacement(m.group(1) + "." + Objects.requireNonNullElse(m.group(3), "")));

            Model expected = new LinkedHashModel(all);
            expected.removeAll(imports);
            if (sameStatements(readInOrder(stripped), expected)) {
                return stripped;
            }
        } catch (IOException | RuntimeException e) {
            throw new IllegalStateException("Could not take owl:imports out of " + name + ": " + e.getMessage(), e);
        }
        throw new IllegalStateException("Could not take owl:imports out of " + name + " for WIDOCO, which would"
            + " load them from the site: start each owl:imports on a line of its own, its objects IRIs, and end"
            + " it with ; or .");
    }

    /**
     * What WIDOCO reads for an ontology's previous version: the Turtle; the
     * statements taken out of it, with the IRIs to show as text on the page; and the
     * site address of the previous version it is given from this build, or null.
     */
    private record Previous(String turtle, Model statements, List<String> head, String served) {
        boolean changed() {
            return !statements.isEmpty() || served != null;
        }
    }

    /**
     * WIDOCO takes {@code owl:priorVersion} and four other properties for an
     * ontology's previous version, and downloads it for the change log. Asked of
     * the site, the log compared the build with whatever the site served then.
     *
     * <p>A current ontology's {@code owl:priorVersion} on this site that the build
     * holds, as a namespace, version IRI or kept version, is served from this computer
     * ({@link PreviousVersionServer}); one the build does not hold is shown as text,
     * with no change log. A kept version gets no change log: the version before it is
     * not kept. The other properties are shown as text. An {@code owl:priorVersion}
     * elsewhere is left to WIDOCO.
     *
     * @throws IllegalStateException if the Turtle left is not the ontology less, or
     *     with the address changed in, exactly those statements
     */
    private Previous previousVersion(String name, String turtle, boolean kept) throws IOException {
        Previous none = new Previous(turtle, new LinkedHashModel(), List.of(), null);
        if (PREVIOUS_VERSION_PROPERTIES.stream().noneMatch(p -> turtle.contains(p.getLocalName()))) return none;
        Model all = readInOrder(turtle);
        Set<org.eclipse.rdf4j.model.Resource> ontologies = all.filter(null, RDF.TYPE, OWL.ONTOLOGY).subjects();

        Model strip = new LinkedHashModel();
        Statement serve = null;
        for (IRI property : PREVIOUS_VERSION_PROPERTIES) {
            for (Statement st : all.filter(null, property, null)) {
                if (!ontologies.contains(st.getSubject())) continue;
                boolean prior = property.equals(OWL.PRIORVERSION);
                boolean ours = st.getObject() instanceof IRI iri && iri.stringValue().startsWith(CatalogBuilder.BASE);
                if (!kept && prior && ours && serve == null
                        && localVersions.containsKey(withoutHash(st.getObject().stringValue()))) {
                    serve = st;
                } else if (kept || !prior || ours) {
                    if (!kept && prior) {
                        LOG.warning(name + " names " + st.getObject() + " as its previous version, which this build"
                            + " does not hold: shown as text, with no change log");
                    }
                    strip.add(st);
                }
            }
        }
        if (strip.isEmpty() && serve == null) return none;
        all.getNamespaces().forEach(strip::setNamespace);

        String edited = turtle;
        if (!strip.isEmpty()) {
            List<String> names = new ArrayList<>();
            for (IRI property : strip.predicates()) {
                names.add(Pattern.quote("<" + property.stringValue() + ">"));
                for (Namespace ns : all.getNamespaces()) {
                    if (ns.getName().equals(property.getNamespace())) {
                        names.add(Pattern.quote(ns.getPrefix() + ":" + property.getLocalName()));
                    }
                }
            }
            // As in stripReplaces: a ";" goes with the property; a "." that ends the
            // subject stays, after the ";" of the line before
            Pattern line = Pattern.compile("(?m)^([ \\t]*)(?:" + String.join("|", names) + ")"
                + "\\s+(?:<[^>\\s]*>\\s*,\\s*)*<[^>\\s]*>\\s*([;.])[ \\t]*(\\r?\\n)?");
            edited = line.matcher(edited).replaceAll(m -> m.group(2).equals(";") ? ""
                : Matcher.quoteReplacement(m.group(1) + "." + Objects.requireNonNullElse(m.group(3), "")));
        }
        Model expected = new LinkedHashModel(all);
        expected.removeAll(strip);
        String served = null;
        if (serve != null) {
            served = serve.getObject().stringValue();
            Path file = localVersions.get(withoutHash(served));
            if (previousVersionServer == null) previousVersionServer = new PreviousVersionServer();
            // Served without its imports, so that loading it fetches nothing either
            String local = previousVersionServer.serve(served,
                withoutImports(Files.readString(file), file.getFileName().toString()));
            edited = edited.replace("<" + served + ">", "<" + local + ">");
            expected.remove(serve);
            expected.add(serve.getSubject(), serve.getPredicate(), VF.createIRI(local));
            LOG.info(name + ": WIDOCO compares it with " + served + " from " + file.getFileName());
        }
        if (!sameStatements(readInOrder(edited), expected)) {
            throw new IllegalStateException("Could not give WIDOCO the previous version of " + name
                + " without asking the site");
        }
        List<String> head = strip.stream()
            .map(st -> st.getObject().stringValue())
            .distinct()
            .toList();
        return new Previous(edited, strip, head, served);
    }

    /**
     * Put the site's addresses back where WIDOCO wrote the address of the
     * previous version on this computer: in the page, the change log, the
     * provenance and the serializations.
     *
     * @throws IllegalStateException if an address on this computer is left
     */
    private void restoreSiteAddresses(Path outputDir) throws IOException {
        String local = previousVersionServer.base();
        String escaped = local.replace("/", "\\/");
        String site = CatalogBuilder.BASE;
        String host = local.substring("http://".length(), local.length() - 1);
        String encodedHost = host.replace(":", "%3A");
        List<Path> left = new ArrayList<>();
        try (var files = Files.walk(outputDir)) {
            for (Path file : files.filter(Files::isRegularFile).toList()) {
                String text;
                try {
                    text = Files.readString(file);
                } catch (java.nio.charset.MalformedInputException e) {
                    continue; // not UTF-8 text
                }
                if (!text.contains(host) && !text.contains(encodedHost)) continue;
                String restored = text.replace(local, site).replace(escaped, site.replace("/", "\\/"));
                if (!restored.equals(text)) Files.writeString(file, restored);
                if (restored.contains(host) || restored.contains(encodedHost)) left.add(file);
            }
        }
        if (!left.isEmpty()) {
            throw new IllegalStateException("An address on this computer is left in " + left);
        }
    }

    /**
     * The Turtle WIDOCO reads, without the ontology's {@code dcterms:replaces}
     * statements; the statements, with the file's namespaces; and the namespaces
     * the ontology itself replaces, for its page.
     */
    private record Replaces(String turtle, Model statements, List<String> head) {}

    /**
     * Take an ontology's {@code dcterms:replaces} statements out of what WIDOCO reads.
     *
     * <p>WIDOCO takes {@code dcterms:replaces} for the ontology's previous version: it
     * links the replaced namespace under "Previous version", calls the ontology a
     * revision of it on the provenance page, and fetches it from the site for a
     * change log, which reads "null" when the fetch fails. A namespace that a file
     * replaces is retired and answers 404, so the page linked to a missing address
     * and every build asked the site for it. {@link #showAsText} puts the
     * statements back, into the page as text and into the serializations.
     *
     * <p>The property is removed where it starts a line and names its objects by
     * IRI. Unless the Turtle left is the ontology without exactly those statements,
     * WIDOCO is given the file as it is. The property stays declared, so the page
     * still lists it among the annotation properties.
     */
    private Replaces stripReplaces(Path ttlFile) throws IOException {
        String turtle = Files.readString(ttlFile);
        Replaces none = new Replaces(turtle, new LinkedHashModel(), List.of());
        if (!turtle.contains("replaces")) return none;
        try {
            Model all = Rio.parse(new StringReader(turtle), "", RDFFormat.TURTLE);
            Model statements = new LinkedHashModel(all.filter(null, DCTERMS.REPLACES, null));
            if (statements.isEmpty()) return none;
            all.getNamespaces().forEach(statements::setNamespace);

            List<String> names = new ArrayList<>(List.of(Pattern.quote("<" + DCTERMS.REPLACES.stringValue() + ">")));
            for (Namespace ns : all.getNamespaces()) {
                if (ns.getName().equals(DCTERMS.NAMESPACE)) names.add(Pattern.quote(ns.getPrefix() + ":replaces"));
            }
            Pattern property = Pattern.compile("(?m)^([ \\t]*)(?:" + String.join("|", names) + ")"
                + "\\s+(?:<[^>\\s]*>\\s*,\\s*)*<[^>\\s]*>\\s*([;.])[ \\t]*(\\r?\\n)?");
            // A ";" goes with the property; a "." that ends the subject stays,
            // after the ";" of the line before, which Turtle allows
            String stripped = property.matcher(turtle).replaceAll(m -> m.group(2).equals(";") ? ""
                : Matcher.quoteReplacement(m.group(1) + "." + Objects.requireNonNullElse(m.group(3), "")));

            Model expected = new LinkedHashModel(all);
            expected.removeAll(statements);
            Model left = Rio.parse(new StringReader(stripped), "", RDFFormat.TURTLE);
            if (!Models.isomorphic(left, expected)) {
                LOG.warning("Could not take dcterms:replaces out of " + ttlFile.getFileName()
                    + "; WIDOCO links the replaced namespace as its previous version");
                return none;
            }

            Set<org.eclipse.rdf4j.model.Resource> ontologies = all.filter(null, RDF.TYPE, OWL.ONTOLOGY).subjects();
            List<String> head = statements.stream()
                .filter(st -> ontologies.contains(st.getSubject()))
                .map(st -> st.getObject().stringValue())
                .distinct()
                .toList();
            LOG.info("Took dcterms:replaces out of " + ttlFile.getFileName() + " for WIDOCO");
            String declared = stripped + "\n<" + DCTERMS.REPLACES.stringValue() + "> a <"
                + OWL.ANNOTATIONPROPERTY.stringValue() + "> .\n";
            return new Replaces(declared, statements, head);
        } catch (Exception e) {
            LOG.warning("Could not take dcterms:replaces out of " + ttlFile.getFileName() + ": " + e.getMessage());
            return none;
        }
    }

    /**
     * Put back what {@link #stripReplaces} or {@link #previousVersion} took out: into
     * the page head, as text under {@code label} ("Replaces:", "Previous version:"),
     * since what it names is not served, or not as it was; and with {@link #putBack}
     * into the serializations that WIDOCO wrote.
     */
    private void showAsText(Path outputDir, String label, List<String> head, Model statements) throws IOException {
        Path page = outputDir.resolve("index-en.html");
        // Where WIDOCO puts "Previous version": before the revision, or failing
        // that the authors, the publisher, or the end of the head
        if (!head.isEmpty() && !addToHead(page, label, head,
                "<dt>Revision:</dt>", "<dt>Authors:</dt>", "<dt>Publisher:</dt>", "</dl>")) {
            LOG.warning("No head to show " + label + " in: " + page);
        }
        if (putBack(outputDir, label, statements)) {
            LOG.info("Showed " + label + " as text in " + page + " and put it back into its serializations");
        }
    }

    /**
     * Adds an entry with these values, as text, to the list in the head of a page that WIDOCO
     * wrote. The entry goes in front of the first of {@code places} that the page has.
     *
     * @return false if the page has none of them, and is left as it is
     */
    private static boolean addToHead(Path page, String label, List<String> values, String... places)
            throws IOException {
        String html = Files.readString(page);
        Optional<String> place = Stream.of(places).filter(html::contains).findFirst();
        if (place.isEmpty()) return false;
        String entry = "<dt>" + label + "</dt>\n" + values.stream()
            .map(value -> "<dd>" + HtmlTemplate.esc(value) + "</dd>")
            .collect(Collectors.joining()) + "\n";
        int at = html.indexOf(place.get());
        Files.writeString(page, html.substring(0, at) + entry + html.substring(at));
        return true;
    }

    /**
     * Put statements taken out for WIDOCO back into the N-Triples, RDF/XML and
     * JSON-LD it wrote, so that each says what the source file says. The Turtle
     * needs nothing, as the source file replaces it.
     *
     * @return false if WIDOCO wrote no N-Triples to put them into
     */
    private boolean putBack(Path outputDir, String what, Model statements) throws IOException {
        Path nt = outputDir.resolve("ontology.nt");
        if (!Files.exists(nt)) {
            LOG.warning("No " + nt + " to put " + what + " back into");
            return false;
        }
        Model widoco;
        try (var in = Files.newInputStream(nt)) {
            widoco = Rio.parse(in, "", RDFFormat.NTRIPLES);
        }
        widoco.addAll(statements);
        // Each subject's statements together, so the ontology stays one node in RDF/XML
        Map<org.eclipse.rdf4j.model.Resource, List<Statement>> bySubject = new LinkedHashMap<>();
        widoco.forEach(st -> bySubject.computeIfAbsent(st.getSubject(), s -> new ArrayList<>()).add(st));
        Model model = new LinkedHashModel();
        bySubject.values().forEach(model::addAll);
        statements.getNamespaces().forEach(model::setNamespace);

        WriterConfig config = new WriterConfig();
        config.set(BasicWriterSettings.PRETTY_PRINT, true);
        config.set(JSONLDSettings.JSONLD_MODE, JSONLDMode.EXPAND);
        Map<String, RDFFormat> serializations = new LinkedHashMap<>();
        serializations.put("ontology.nt", RDFFormat.NTRIPLES);
        serializations.put("ontology.owl", RDFFormat.RDFXML);
        serializations.put("ontology.jsonld", RDFFormat.JSONLD);
        for (var serialization : serializations.entrySet()) {
            Path file = outputDir.resolve(serialization.getKey());
            if (!Files.exists(file)) continue;
            StringWriter out = new StringWriter();
            Rio.write(model, out, serialization.getValue(), config);
            Files.writeString(file, out.toString());
        }
        return true;
    }

    private String generateOwlPlaceholder(Path ttlFile, String error) {
        try {
            TemplateEngine engine = new TemplateEngine();
            Map<String, Object> data = new HashMap<>();
            data.put("title", "OWL Ontology — " + ttlFile.getFileName());
            data.put("assetTypeLabel", "OWL Ontology");
            data.put("error", error);
            data.put("sourceFile", ttlFile.getFileName().toString());
            return engine.renderPage("owl-placeholder", data);
        } catch (IOException e) {
            return "<html><body><p>Error: " + error + "</p></body></html>";
        }
    }

    /**
     * Remove redundant (transitive) rdfs:subClassOf axioms from TTL content.
     * Two strategies:
     * 1. If a class has both local and external (different namespace) parents,
     *    remove the external ones (they're reachable via the local hierarchy).
     * 2. Among remaining parents, remove any that are ancestors of another parent
     *    (classic transitive reduction).
     */
    private String removeRedundantSubClassAxioms(String ttlContent) {
        try {
            var modelRepo = new SailRepository(new MemoryStore());
            modelRepo.init();
            try (var conn = modelRepo.getConnection()) {
                conn.add(new java.io.StringReader(ttlContent), "", RDFFormat.TURTLE);

                org.eclipse.rdf4j.model.IRI subClassOf = VF.createIRI("http://www.w3.org/2000/01/rdf-schema#subClassOf");

                // Determine the ontology's own namespace (from owl:Ontology declaration or base)
                String ontologyNs = null;
                String nsQuery = "SELECT ?ont WHERE { ?ont a <http://www.w3.org/2002/07/owl#Ontology> }";
                try (var result = conn.prepareTupleQuery(nsQuery).evaluate()) {
                    if (result.hasNext()) {
                        String ontUri = result.next().getValue("ont").stringValue();
                        // Namespace is everything up to and including # or trailing /
                        int hashIdx = ontUri.indexOf('#');
                        ontologyNs = hashIdx >= 0 ? ontUri.substring(0, hashIdx + 1) : ontUri;
                    }
                }
                final String localNs = ontologyNs;

                // Collect all subClassOf triples
                Set<org.eclipse.rdf4j.model.Statement> allSubClass = new HashSet<>();
                try (var stmts = conn.getStatements(null, subClassOf, null)) {
                    stmts.forEach(allSubClass::add);
                }

                // Build adjacency: subject → set of parent values
                Map<org.eclipse.rdf4j.model.Resource, Set<org.eclipse.rdf4j.model.Value>> directParents = new HashMap<>();
                for (var stmt : allSubClass) {
                    directParents.computeIfAbsent(stmt.getSubject(), k -> new HashSet<>()).add(stmt.getObject());
                }

                Set<org.eclipse.rdf4j.model.Statement> redundant = new HashSet<>();

                for (var stmt : allSubClass) {
                    org.eclipse.rdf4j.model.Resource subject = stmt.getSubject();
                    org.eclipse.rdf4j.model.Value target = stmt.getObject();
                    Set<org.eclipse.rdf4j.model.Value> parents = directParents.getOrDefault(subject, Set.of());

                    if (parents.size() <= 1) continue;

                    // Strategy 1: If subject is in the ontology namespace and target is external,
                    // and there's at least one local parent, the external one is redundant
                    if (localNs != null) {
                        String subjectUri = subject.stringValue();
                        String targetUri = target.stringValue();
                        if (subjectUri.startsWith(localNs) && !targetUri.startsWith(localNs)) {
                            // Check if there's at least one local parent
                            boolean hasLocalParent = parents.stream()
                                .anyMatch(p -> p.stringValue().startsWith(localNs));
                            if (hasLocalParent) {
                                redundant.add(stmt);
                                continue;
                            }
                        }
                    }

                    // Strategy 2: Classic transitive reduction among local parents
                    for (org.eclipse.rdf4j.model.Value intermediate : parents) {
                        if (intermediate.equals(target)) continue;
                        if (isAncestor(intermediate, target, directParents, new HashSet<>())) {
                            redundant.add(stmt);
                            break;
                        }
                    }
                }

                if (redundant.isEmpty()) {
                    return ttlContent;
                }

                // Remove redundant statements
                for (var stmt : redundant) {
                    conn.remove(stmt);
                }
                LOG.info("Removed " + redundant.size() + " redundant subClassOf axioms");

                // Serialize back to TTL
                var out = new java.io.StringWriter();
                var writer = org.eclipse.rdf4j.rio.Rio.createWriter(RDFFormat.TURTLE, out);
                conn.export(writer);
                return out.toString();
            } finally {
                modelRepo.shutDown();
            }
        } catch (Exception e) {
            LOG.warning("Failed to reduce subClassOf axioms: " + e.getMessage() + " — using original");
            return ttlContent;
        }
    }

    /**
     * Check if 'target' is reachable from 'current' by following rdfs:subClassOf.
     */
    private boolean isAncestor(org.eclipse.rdf4j.model.Value current, org.eclipse.rdf4j.model.Value target,
                               Map<org.eclipse.rdf4j.model.Resource, Set<org.eclipse.rdf4j.model.Value>> directParents,
                               Set<org.eclipse.rdf4j.model.Value> visited) {
        if (current.equals(target)) return true;
        if (!(current instanceof org.eclipse.rdf4j.model.Resource res)) return false;
        if (!visited.add(current)) return false;
        Set<org.eclipse.rdf4j.model.Value> parents = directParents.getOrDefault(res, Set.of());
        for (var parent : parents) {
            if (isAncestor(parent, target, directParents, visited)) return true;
        }
        return false;
    }

    private void generateIndexPage(Path outputPath, Map<Path, AssetType> classifications,
                                   Map<Path, String> outputPaths, RepositoryConnection conn,
                                   Map<Path, IRI> graphMap, MetadataExtractor metaExtractor,
                                   NamespaceResolver nsResolver, IndexConfig idxConfig) throws IOException {
        // Build a lookup: namespace URI → IndexEntry (with extended metadata)
        Map<String, IndexEntry> assetsByNs = new LinkedHashMap<>();
        // The catalogue's themes are the index page's sections; its keyword, the subsection.
        List<CatalogBuilder.Theme> themes = new ArrayList<>();
        Map<String, CatalogBuilder.Theme> themeByNs = new HashMap<>();
        Map<String, String> subsectionByNs = new HashMap<>();
        collectThemes(idxConfig, themes, themeByNs, subsectionByNs);
        List<CatalogBuilder.Asset> catalogEntries = new ArrayList<>();

        for (var entry : classifications.entrySet()) {
            AssetType type = entry.getValue();
            if (type == AssetType.UNKNOWN) continue;
            String relPath = outputPaths.get(entry.getKey());
            if (relPath == null) continue;

            Path indexFile = outputPath.resolve(relPath).resolve("index.html");
            Path indexEnFile = outputPath.resolve(relPath).resolve("index-en.html");
            if (!Files.exists(indexFile) && !Files.exists(indexEnFile)) continue;

            IRI graphIRI = graphMap.get(entry.getKey());
            MetadataExtractor.Metadata meta = metaExtractor.extract(conn, graphIRI);
            // Ensure namespace URI is set
            if (meta.namespaceUri == null) {
                Optional<String> nsUri = nsResolver.resolveNamespaceUri(conn, graphIRI);
                nsUri.ifPresent(uri -> meta.namespaceUri = uri);
            }
            String title = meta.title == null ? entry.getKey().getFileName().toString() : meta.title;
            String desc = meta.description != null ? meta.description : "";
            String nsUri = meta.namespaceUri != null ? meta.namespaceUri : "";
            String version = meta.version != null ? meta.version : "";
            IndexEntry ie = new IndexEntry(title, relPath, type, desc, nsUri, version);
            if (!nsUri.isEmpty()) {
                assetsByNs.put(normalizeNs(nsUri), ie);
                // The RDF files served beside the page are the catalogue's distributions
                List<String> files = discoverDistributions(outputPath.resolve(relPath));
                String nsKey = normalizeNs(nsUri);
                catalogEntries.add(new CatalogBuilder.Asset(
                    nsUri, relPath, type, title, desc, version, meta.modified, meta.status, meta.creator,
                    meta.license, meta.namespacePrefix, files, themeByNs.get(nsKey),
                    subsectionByNs.get(nsKey),
                    type == AssetType.METAMODEL_MANIFEST ? metamodelsIn(conn, graphIRI) : List.of()));
            }
        }

        TemplateEngine engine = new TemplateEngine();
        Map<String, Object> data = new HashMap<>();
        data.put("showExternalNav", true);

        // Build navLinks from IndexConfig links (or use defaults)
        List<Map<String, Object>> navLinks = new ArrayList<>();
        if (idxConfig != null && idxConfig.links != null && !idxConfig.links.isEmpty()) {
            for (var linkEntry : idxConfig.links.entrySet()) {
                Map<String, Object> link = new HashMap<>();
                link.put("label", linkEntry.getKey());
                link.put("url", linkEntry.getValue());
                link.put("external", linkEntry.getValue().startsWith("http"));
                navLinks.add(link);
            }
        } else {
            navLinks.add(Map.of("label", "📖 Documentation", "url", "docs/", "external", false));
            navLinks.add(Map.of("label", "🌐 Website", "url", "https://linked.archi", "external", true));
            navLinks.add(Map.of("label", "📦 Source", "url", "https://github.com/linked-archi/meta-index", "external", true));
        }
        data.put("navLinks", navLinks);

        String catalogTitle = idxConfig != null ? idxConfig.title : "Linked.Archi Documentation";
        String catalogDesc = idxConfig != null && idxConfig.description != null ? idxConfig.description : "";

        // --- The DCAT catalogue, as RDF: catalog.ttl and catalog.jsonld ---
        Model catalog = CatalogBuilder.build(catalogTitle, catalogDesc, "2024-06-01", themes, catalogEntries);
        CatalogBuilder.write(catalog, outputPath);
        String fullCatalogJson = Files.readString(outputPath.resolve("catalog.jsonld"));

        // --- SEO head content, read from the catalogue: the same datasets, by the same IRIs ---
        String catalogModified = CatalogJsonLd.modified(catalog);
        String compactDcat = CatalogJsonLd.dcatSummary(catalog);
        String schemaOrgBlock = CatalogJsonLd.schemaOrg(catalog);

        String seoDescription = "Linked.Archi semantic assets — OWL ontologies, SHACL shapes, SKOS taxonomies, "
            + "and metamodels for enterprise architecture knowledge graphs. ArchiMate, BPMN, C4, Backstage, TOGAF, LeanIX.";
        String seoKeywords = "ontology, enterprise architecture, ArchiMate, BPMN, C4, TOGAF, Backstage, LeanIX, "
            + "OWL, SHACL, SKOS, RDF, knowledge graph, semantic web";

        String seoHead = SeoHeadGenerator.generate(
            catalogTitle, seoDescription, seoKeywords,
            "Kalin Maldzhanski", "https://meta.linked.archi/",
            catalogModified, compactDcat, schemaOrgBlock);
        data.put("extraHead", seoHead);
        engine.setJsonLd(CatalogJsonLd.inlineCatalog(catalog));

        if (idxConfig != null) {
            // Structured mode — use YAML config
            data.put("title", idxConfig.title);
            data.put("assetTypeLabel", idxConfig.description != null ? idxConfig.description : "Semantic Asset Documentation");
            data.put("configDescription", idxConfig.description);

            // Build sections data
            Set<String> listedNamespaces = new HashSet<>();
            List<Map<String, Object>> sections = new ArrayList<>();

            for (var section : idxConfig.sections) {
                Map<String, Object> sData = new HashMap<>();
                sData.put("title", section.title);
                sData.put("description", section.description);

                if (section.assets != null) {
                    sData.put("assets", resolveAssetRefs(section.assets, assetsByNs, listedNamespaces));
                }
                if (section.subsections != null) {
                    List<Map<String, Object>> subs = new ArrayList<>();
                    for (var sub : section.subsections) {
                        Map<String, Object> subData = new HashMap<>();
                        subData.put("title", sub.title);
                        subData.put("suite", sub.suite);
                        subData.put("assets", resolveAssetRefs(sub.assets, assetsByNs, listedNamespaces));
                        subs.add(subData);
                    }
                    sData.put("subsections", subs);
                }
                sections.add(sData);
            }
            data.put("sections", sections);

            // Collect unlisted assets into "Other"
            List<Map<String, Object>> otherAssets = new ArrayList<>();
            for (var ie : assetsByNs.values()) {
                if (!listedNamespaces.contains(normalizeNs(ie.namespaceUri))) {
                    otherAssets.add(assetToMap(ie));
                }
            }
            if (!otherAssets.isEmpty()) data.put("otherAssets", otherAssets);

            String html = engine.renderPageNoNav("index-structured", data);
            Files.createDirectories(outputPath);
            Files.writeString(outputPath.resolve("index.html"), html);
        } else {
            // Flat mode — group by asset type (original behavior)
            data.put("title", "Linked.Archi Documentation");
            data.put("assetTypeLabel", "Semantic Asset Documentation");

            Map<AssetType, List<IndexEntry>> byType = new LinkedHashMap<>();
            for (var ie : assetsByNs.values()) {
                byType.computeIfAbsent(ie.type, k -> new ArrayList<>()).add(ie);
            }

            List<AssetType> order = List.of(
                AssetType.METAMODEL_MANIFEST, AssetType.OWL_ONTOLOGY,
                AssetType.SHACL_SHAPES, AssetType.SHACL_DERIVATION_RULES, AssetType.RELATIONSHIP_TABLES,
                AssetType.SKOS_TAXONOMY, AssetType.VIEWPOINT_DEFINITIONS,
                AssetType.DELIVERABLE_TEMPLATES, AssetType.QUESTION_SET, AssetType.REFERENCE_DATA,
                AssetType.PRESENTATION_CONTEXTS, AssetType.VISUAL_NOTATION,
                AssetType.MODEL
            );

            List<Map<String, Object>> sections = new ArrayList<>();
            for (AssetType type : order) {
                List<IndexEntry> entries = byType.get(type);
                if (entries == null || entries.isEmpty()) continue;
                List<Map<String, String>> entryData = new ArrayList<>();
                for (var ie : entries) {
                    Map<String, String> em = new HashMap<>();
                    em.put("title", ie.title);
                    em.put("path", ie.path);
                    em.put("htmlFile", ie.type == AssetType.OWL_ONTOLOGY ? "index-en.html" : "index.html");
                    em.put("description", ie.description);
                    em.put("namespaceUri", ie.namespaceUri);
                    entryData.add(em);
                }
                sections.add(Map.of("typeLabel", type.getLabel(), "entries", entryData));
            }
            data.put("sections", sections);
            String html = engine.renderPageNoNav("index", data);
            Files.createDirectories(outputPath);
            Files.writeString(outputPath.resolve("index.html"), html);
        }

        LOG.info("Generated index: " + outputPath.resolve("index.html"));

        // --- Generate catalog/index.html — dereferenceable page for https://meta.linked.archi/catalog ---
        generateCatalogPage(outputPath, catalogTitle, catalogDesc, catalog, fullCatalogJson, engine);
    }

    /**
     * Generate catalog/index.html — the HTML page of https://meta.linked.archi/catalog:
     * the catalogue's datasets, read from the catalogue, with its JSON-LD embedded.
     */
    private void generateCatalogPage(Path outputPath, String title, String description, Model catalog,
                                     String fullCatalogJsonLd, TemplateEngine engine) throws IOException {
        List<Map<String, Object>> datasets = CatalogJsonLd.pageDatasets(catalog);
        String modified = CatalogJsonLd.modified(catalog);
        Map<String, Object> data = new HashMap<>();
        data.put("title", "DCAT Catalog");
        data.put("assetTypeLabel", "W3C DCAT Catalog");
        data.put("catalogTitle", title);
        data.put("catalogDescription", description != null ? description : "");
        data.put("mostRecentModified", modified != null ? modified : "");
        data.put("datasetCount", datasets.size());
        data.put("datasets", datasets);

        // The catalogue's RDF, also reachable by content negotiation on /catalog
        data.put("extraHead", "<link rel=\"alternate\" type=\"text/turtle\" href=\"/catalog.ttl\" title=\"DCAT Catalog (Turtle)\" />\n"
            + "<link rel=\"alternate\" type=\"application/ld+json\" href=\"/catalog.jsonld\" title=\"DCAT Catalog (JSON-LD)\" />\n"
            + "<meta name=\"description\" content=\"W3C DCAT catalog of Linked.Archi semantic assets\" />\n");

        engine.setCurrentPagePath("catalog");
        engine.setJsonLd(fullCatalogJsonLd);
        String html = engine.renderPage("catalog", data);

        Path catalogDir = outputPath.resolve("catalog");
        Files.createDirectories(catalogDir);
        Files.writeString(catalogDir.resolve("index.html"), html);
        LOG.info("Generated: " + catalogDir.resolve("index.html"));
    }

    private List<Map<String, Object>> resolveAssetRefs(List<IndexConfig.AssetRef> refs,
                                                        Map<String, IndexEntry> assetsByNs,
                                                        Set<String> listedNamespaces) {
        List<Map<String, Object>> result = new ArrayList<>();
        if (refs == null) return result;
        for (var ref : refs) {
            String nsKey = normalizeNs(ref.namespace);
            listedNamespaces.add(nsKey);
            IndexEntry ie = assetsByNs.get(nsKey);
            Map<String, Object> m = new HashMap<>();
            m.put("namespace", ref.namespace);
            m.put("featured", ref.featured);
            if (ie != null) {
                m.put("found", true);
                m.put("assetTitle", ie.title);
                String desc = ie.description;
                if ((desc == null || desc.isEmpty()) && ref.description != null) {
                    desc = ref.description;
                }
                m.put("assetDescription", desc);
                m.put("typeBadge", ie.type.getLabel());
                m.put("version", ie.version);
                String htmlFile = ie.type == AssetType.OWL_ONTOLOGY ? "index-en.html" : "index.html";
                m.put("link", ie.path + "/" + htmlFile);
            } else {
                m.put("found", false);
                if (ref.description != null) {
                    m.put("assetDescription", ref.description);
                }
            }
            result.add(m);
        }
        return result;
    }

    private Map<String, Object> assetToMap(IndexEntry ie) {
        Map<String, Object> m = new HashMap<>();
        m.put("found", true);
        m.put("namespace", ie.namespaceUri);
        m.put("assetTitle", ie.title);
        m.put("assetDescription", ie.description);
        m.put("typeBadge", ie.type.getLabel());
        String htmlFile = ie.type == AssetType.OWL_ONTOLOGY ? "index-en.html" : "index.html";
        m.put("link", ie.path + "/" + htmlFile);
        return m;
    }

    /** The sections of the index config as catalogue themes, and each listed namespace's theme and subsection. */
    private void collectThemes(IndexConfig idxConfig, List<CatalogBuilder.Theme> themes,
                               Map<String, CatalogBuilder.Theme> themeByNs, Map<String, String> subsectionByNs) {
        if (idxConfig == null || idxConfig.sections == null) return;
        for (var section : idxConfig.sections) {
            var theme = new CatalogBuilder.Theme(section.id, section.title);
            themes.add(theme);
            if (section.assets != null) {
                for (var ref : section.assets) themeByNs.putIfAbsent(normalizeNs(ref.namespace), theme);
            }
            if (section.subsections != null) {
                for (var sub : section.subsections) {
                    if (sub.assets == null) continue;
                    for (var ref : sub.assets) {
                        themeByNs.putIfAbsent(normalizeNs(ref.namespace), theme);
                        if (sub.title != null && !sub.title.isBlank()) {
                            subsectionByNs.putIfAbsent(normalizeNs(ref.namespace), sub.title);
                        }
                    }
                }
            }
        }
    }

    /** The {@code arch:Metamodel} subjects a manifest declares, with their English label. */
    private List<CatalogBuilder.MetamodelRef> metamodelsIn(RepositoryConnection conn, IRI graphIRI) {
        String query = "SELECT ?mm (SAMPLE(?l) AS ?label) WHERE { GRAPH <" + graphIRI + "> { "
            + "?mm a <https://meta.linked.archi/core#Metamodel> . FILTER(isIRI(?mm)) "
            + "OPTIONAL { ?mm <http://www.w3.org/2004/02/skos/core#prefLabel> ?l . "
            + "FILTER(lang(?l) = \"en\" || lang(?l) = \"\") } } } GROUP BY ?mm ORDER BY ?mm";
        List<CatalogBuilder.MetamodelRef> refs = new ArrayList<>();
        try (var result = conn.prepareTupleQuery(query).evaluate()) {
            while (result.hasNext()) {
                var row = result.next();
                var label = row.getValue("label");
                refs.add(new CatalogBuilder.MetamodelRef(row.getValue("mm").stringValue(),
                    label != null ? label.stringValue() : null));
            }
        }
        return refs;
    }

    private String normalizeNs(String uri) {
        if (uri == null) return "";
        if (uri.endsWith("#")) return uri.substring(0, uri.length() - 1);
        if (uri.endsWith("/")) return uri.substring(0, uri.length() - 1);
        return uri;
    }

    /**
     * Discover available serialization files in an asset output directory.
     * Returns filenames like "ontology.ttl", "ontology.jsonld", etc.
     */
    private List<String> discoverDistributions(Path assetOutDir) {
        List<String> distributions = new ArrayList<>();
        if (!Files.isDirectory(assetOutDir)) return distributions;
        String[] extensions = {".ttl", ".jsonld", ".owl", ".nt"};
        try (var stream = Files.list(assetOutDir)) {
            stream.forEach(p -> {
                String name = p.getFileName().toString();
                for (String ext : extensions) {
                    if (name.endsWith(ext)) {
                        distributions.add(name);
                        break;
                    }
                }
            });
        } catch (IOException e) {
            LOG.warning("Failed to scan distributions in: " + assetOutDir + " — " + e.getMessage());
        }
        return distributions;
    }

    record IndexEntry(String title, String path, AssetType type, String description, String namespaceUri, String version) {}
}
