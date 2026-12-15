package archi.docgen;

import archi.docgen.renderer.*;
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
import org.eclipse.rdf4j.rio.RDFFormat;
import org.eclipse.rdf4j.rio.Rio;
import org.eclipse.rdf4j.rio.WriterConfig;
import org.eclipse.rdf4j.rio.helpers.BasicWriterSettings;
import org.eclipse.rdf4j.rio.jsonld.JSONLDMode;
import org.eclipse.rdf4j.rio.jsonld.JSONLDSettings;
import org.eclipse.rdf4j.sail.memory.MemoryStore;

import java.io.File;
import java.io.FileInputStream;
import java.io.IOException;
import java.io.StringReader;
import java.io.StringWriter;
import java.nio.file.*;
import java.nio.file.attribute.BasicFileAttributes;
import java.util.*;
import java.util.logging.Logger;
import java.util.regex.Matcher;
import java.util.regex.Pattern;
import java.util.stream.Collectors;
import java.util.stream.Stream;

public class DocGenerator {

    private static final Logger LOG = Logger.getLogger(DocGenerator.class.getName());
    private static final SimpleValueFactory VF = SimpleValueFactory.getInstance();

    public static void main(String[] args) {
        String inputPath = null;
        String outputPath = null;
        String indexConfig = null;
        boolean filenameFallback = true;

        // Parse CLI arguments
        for (int i = 0; i < args.length; i++) {
            switch (args[i]) {
                case "--input" -> { if (i + 1 < args.length) inputPath = args[++i]; }
                case "--output" -> { if (i + 1 < args.length) outputPath = args[++i]; }
                case "--index" -> { if (i + 1 < args.length) indexConfig = args[++i]; }
                case "--no-filename-fallback" -> filenameFallback = false;
            }
        }

        if (inputPath == null || outputPath == null) {
            System.err.println("Usage: DocGenerator --input <path> --output <path> [--index <yaml>] [--no-filename-fallback]");
            System.exit(1);
        }

        int exitCode = new DocGenerator().run(Path.of(inputPath), Path.of(outputPath), filenameFallback, indexConfig);
        System.exit(exitCode);
    }

    public int run(Path inputPath, Path outputPath, boolean filenameFallback, String indexConfigPath) {
        try {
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
                    }
                }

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
                ShaclDocRenderer shaclRenderer = new ShaclDocRenderer(templateEngine);
                SkosDocRenderer skosRenderer = new SkosDocRenderer(templateEngine);
                MetamodelDocRenderer metamodelRenderer = new MetamodelDocRenderer(templateEngine);
                ViewpointDocRenderer viewpointRenderer = new ViewpointDocRenderer(templateEngine);
                TemplateDocRenderer templateRenderer = new TemplateDocRenderer(templateEngine);
                QuestionSetDocRenderer questionRenderer = new QuestionSetDocRenderer(templateEngine);
                RelationshipTablesDocRenderer tablesRenderer = new RelationshipTablesDocRenderer(templateEngine);
                PresentationDocRenderer presentationRenderer = new PresentationDocRenderer(templateEngine);
                NotationDocRenderer notationRenderer = new NotationDocRenderer(templateEngine);
                ModelDocRenderer modelRenderer = new ModelDocRenderer(templateEngine);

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
                        String html = switch (type) {
                            case OWL_ONTOLOGY -> {
                                yield generateOwlDoc(file, outputPath.resolve(relPath), widocoConfig);
                            }
                            case SHACL_SHAPES, SHACL_DERIVATION_RULES -> shaclRenderer.render(conn, graphIRI, meta, xref, ttlFileName, Files.readString(file));
                            case RELATIONSHIP_TABLES -> tablesRenderer.render(conn, graphIRI, meta, xref, ttlFileName);
                            case SKOS_TAXONOMY, REFERENCE_DATA -> skosRenderer.render(conn, graphIRI, meta, xref, ttlFileName, Files.readString(file));
                            case METAMODEL_MANIFEST -> metamodelRenderer.render(conn, graphIRI, meta, xref, ttlFileName, Files.readString(file));
                            case VIEWPOINT_DEFINITIONS -> viewpointRenderer.render(conn, graphIRI, meta, xref, ttlFileName, Files.readString(file));
                            case DELIVERABLE_TEMPLATES -> templateRenderer.render(conn, graphIRI, meta, xref, ttlFileName, file);
                            case QUESTION_SET -> questionRenderer.render(conn, graphIRI, meta, xref, ttlFileName, Files.readString(file));
                            case PRESENTATION_CONTEXTS -> presentationRenderer.render(conn, graphIRI, meta, xref, ttlFileName, Files.readString(file));
                            case VISUAL_NOTATION -> notationRenderer.render(conn, graphIRI, meta, xref, ttlFileName, Files.readString(file));
                            case MODEL -> modelRenderer.render(conn, graphIRI, meta, xref, ttlFileName, Files.readString(file));
                            default -> null;
                        };

                        if (html != null) {
                            Path outDir = outputPath.resolve(relPath);
                            Files.createDirectories(outDir);
                            // Copy source TTL file alongside the HTML
                            Path ttlCopy = outDir.resolve(file.getFileName().toString());
                            Files.copy(file, ttlCopy, java.nio.file.StandardCopyOption.REPLACE_EXISTING);
                            // Copy associated template files (for deliverable templates)
                            if (type == AssetType.DELIVERABLE_TEMPLATES) {
                                copyTemplateFiles(conn, graphMap.get(file), file, outDir);
                            }
                            Files.writeString(outDir.resolve("index.html"), html);
                            LOG.info("Generated: " + outDir.resolve("index.html"));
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

                // 7. No page may carry the path it was generated at
                replaceLocalPaths(outputPath);

                // 8. Nor link back from its provenance with a Windows path
                fixProvenanceBackLinks(outputPath);

                return errors > 0 ? 1 : 0;

            } finally {
                repo.shutDown();
            }

        } catch (Exception e) {
            LOG.severe("Fatal error: " + e.getMessage());
            e.printStackTrace();
            return 1;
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

    private String generateOwlDoc(Path ttlFile, Path outputDir, IndexConfig.WidocoConfig wc) {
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
            // or if it replaces a namespace
            Path effectiveOntFile = ttlFile.toAbsolutePath();
            Path tempOntFile = null;
            Replaces replaces = stripReplaces(ttlFile);
            if (wc.excludeImports || wc.directSubClassOnly || !replaces.statements().isEmpty()) {
                tempOntFile = Files.createTempFile("widoco-preprocessed-", ".ttl");
                String content = replaces.turtle();

                if (wc.excludeImports) {
                    // Remove lines containing owl:imports (prefixed or full URI form)
                    // These lines end with ; or . and may contain URIs with dots inside <...>
                    String before = content;
                    content = content.replaceAll("(?m)^.*\\bowl:imports\\b.*[;.]\\s*$\\n?", "");
                    content = content.replaceAll("(?m)^.*<http://www\\.w3\\.org/2002/07/owl#imports>.*[;.]\\s*$\\n?", "");
                    if (!content.equals(before)) {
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
            try (var reader = proc.inputReader()) {
                String line;
                while ((line = reader.readLine()) != null) {
                    if (!line.contains("entityExpansionLimit") && !line.contains("SAXParsers")) {
                        if (line.contains("ERROR") || line.contains("Exception")) {
                            LOG.warning("WIDOCO: " + line);
                        }
                    }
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
                if (!replaces.statements().isEmpty()) {
                    showReplaces(outputDir, replaces);
                }
            } else {
                LOG.warning("WIDOCO did not produce index-en.html for: " + ttlFile.getFileName() + " (exit=" + exitCode + ")");
            }
        } catch (Exception e) {
            LOG.warning("WIDOCO failed for " + ttlFile.getFileName() + ": " + e.getMessage());
            return generateOwlPlaceholder(ttlFile, e.getMessage());
        }
        return null;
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
     * and every build asked the site for it. {@link #showReplaces} puts the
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
     * Put back what {@link #stripReplaces} took out: into the page head, as text
     * under "Replaces", since a replaced namespace is no longer served; and into the
     * N-Triples, RDF/XML and JSON-LD that WIDOCO wrote. The Turtle needs nothing,
     * as the source file replaces it.
     */
    private void showReplaces(Path outputDir, Replaces replaces) throws IOException {
        Path page = outputDir.resolve("index-en.html");
        if (!replaces.head().isEmpty()) {
            String html = Files.readString(page);
            String entry = "<dt>Replaces:</dt>\n" + replaces.head().stream()
                .map(iri -> "<dd>" + HtmlTemplate.esc(iri) + "</dd>")
                .collect(Collectors.joining()) + "\n";
            // Where WIDOCO puts "Previous version": before the revision, or failing
            // that the authors, the publisher, or the end of the head
            Optional<String> anchor = Stream.of("<dt>Revision:</dt>", "<dt>Authors:</dt>", "<dt>Publisher:</dt>", "</dl>")
                .filter(html::contains)
                .findFirst();
            if (anchor.isPresent()) {
                int at = html.indexOf(anchor.get());
                Files.writeString(page, html.substring(0, at) + entry + html.substring(at));
            } else {
                LOG.warning("No head to show dcterms:replaces in: " + page);
            }
        }

        Path nt = outputDir.resolve("ontology.nt");
        if (!Files.exists(nt)) {
            LOG.warning("No " + nt + " to put dcterms:replaces back into");
            return;
        }
        Model widoco;
        try (var in = Files.newInputStream(nt)) {
            widoco = Rio.parse(in, "", RDFFormat.NTRIPLES);
        }
        widoco.addAll(replaces.statements());
        // Each subject's statements together, so the ontology stays one node in RDF/XML
        Map<org.eclipse.rdf4j.model.Resource, List<Statement>> bySubject = new LinkedHashMap<>();
        widoco.forEach(st -> bySubject.computeIfAbsent(st.getSubject(), s -> new ArrayList<>()).add(st));
        Model model = new LinkedHashModel();
        bySubject.values().forEach(model::addAll);
        replaces.statements().getNamespaces().forEach(model::setNamespace);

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
        LOG.info("Showed dcterms:replaces as text in " + page + " and put it back into its serializations");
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
