import org.eclipse.rdf4j.model.vocabulary.RDF4J;
import org.eclipse.rdf4j.repository.RepositoryConnection;
import org.eclipse.rdf4j.repository.sail.SailRepository;
import org.eclipse.rdf4j.rio.RDFFormat;
import org.eclipse.rdf4j.rio.Rio;
import org.eclipse.rdf4j.sail.memory.MemoryStore;
import org.eclipse.rdf4j.sail.shacl.ShaclSail;
import org.eclipse.rdf4j.sail.shacl.ShaclSailValidationException;
import org.eclipse.rdf4j.model.IRI;
import org.eclipse.rdf4j.model.Model;
import org.eclipse.rdf4j.model.Resource;
import org.eclipse.rdf4j.model.Value;
import org.eclipse.rdf4j.model.vocabulary.RDF;
import org.eclipse.rdf4j.model.vocabulary.SHACL;

import java.io.*;
import java.nio.file.*;
import java.util.*;

/**
 * Standalone SHACL validator using RDF4J ShaclSail + MemoryStore.
 *
 * Usage:
 *   java ShaclValidator [--expect=<results.tsv>] <data.ttl>[,data2.ttl,...] <shapes1.ttl> [shapes2.ttl ...]
 *
 * Multiple data files can be specified as a comma-separated list in the first argument.
 * Loads shapes into the SHACL shapes graph, then loads data.
 * Violations are reported on stdout. Exit code 0 = valid, 1 = violations.
 *
 * With --expect, the data is meant to break the shapes, and the run passes when the
 * results are exactly the ones listed: one per line, the source shape's local name and
 * the focus node's, separated by a tab (blank lines and lines starting with # are
 * skipped). ShaclSail fails a commit on any result, whatever its severity, so this is
 * how shapes that only warn or inform get tested. Every result then comes from the
 * same commit, so the data that breaks the shapes goes last.
 */
public class ShaclValidator {

    public static void main(String[] args) throws Exception {
        Path expectFile = null;
        if (args.length > 0 && args[0].startsWith("--expect=")) {
            expectFile = Paths.get(args[0].substring("--expect=".length()));
            args = Arrays.copyOfRange(args, 1, args.length);
        }
        if (args.length < 2) {
            System.err.println("Usage: java ShaclValidator [--expect=<results.tsv>] <data.ttl>[,data2.ttl,...] <shapes1.ttl> [shapes2.ttl ...]");
            System.exit(2);
        }

        String[] dataFiles = args[0].split(",");
        String[] shapesFiles = new String[args.length - 1];
        System.arraycopy(args, 1, shapesFiles, 0, shapesFiles.length);

        ShaclSail shaclSail = new ShaclSail(new MemoryStore());
        SailRepository repo = new SailRepository(shaclSail);
        repo.init();

        try (RepositoryConnection conn = repo.getConnection()) {
            // Load shapes into the SHACL shapes graph
            for (String sf : shapesFiles) {
                System.out.println("Loading shapes: " + sf);
                try (InputStream is = new FileInputStream(sf)) {
                    conn.begin();
                    conn.add(is, RDFFormat.TURTLE, RDF4J.SHACL_SHAPE_GRAPH);
                    conn.commit();
                }
            }

            // Load data — violations will be thrown here
            for (String dataFile : dataFiles) {
                dataFile = dataFile.trim();
                System.out.println("Loading data: " + dataFile);
                try (InputStream is = new FileInputStream(dataFile)) {
                    conn.begin();
                    conn.add(is, RDFFormat.TURTLE);
                    conn.commit();
                }
            }

            if (expectFile != null) {
                System.exit(compare(expectFile, new TreeSet<>()) ? 0 : 1);
            }
            System.out.println("✓ Validation passed — no SHACL violations.");

        } catch (Exception e) {
            // RDF4J wraps the validation exception in a RepositoryException on commit,
            // so the report is only reachable by walking the cause chain.
            ShaclSailValidationException ve = findValidationException(e);
            if (ve != null && expectFile != null) {
                boolean same = compare(expectFile, results(ve.validationReportAsModel()));
                repo.shutDown();
                System.exit(same ? 0 : 1);
            }
            if (ve != null) {
                Model report = ve.validationReportAsModel();
                System.err.println("✗ SHACL violations found:");
                System.err.println();
                Rio.write(report, System.err, RDFFormat.TURTLE);
            } else {
                System.err.println("✗ Error: " + e.getMessage());
            }
            repo.shutDown();
            System.exit(1);
        }

        repo.shutDown();
    }

    /** The report's results as "shape<TAB>focus node", by local name. */
    private static SortedSet<String> results(Model report) {
        SortedSet<String> rows = new TreeSet<>();
        for (Resource r : report.filter(null, RDF.TYPE, SHACL.VALIDATION_RESULT).subjects()) {
            Value shape = report.filter(r, SHACL.SOURCE_SHAPE, null).objects().stream().findFirst().orElse(null);
            Value focus = report.filter(r, SHACL.FOCUS_NODE, null).objects().stream().findFirst().orElse(null);
            rows.add(localName(shape) + "\t" + localName(focus));
        }
        return rows;
    }

    private static String localName(Value v) {
        if (v instanceof IRI) return ((IRI) v).getLocalName();
        return v == null ? "-" : v.stringValue();
    }

    /** Prints what differs from the expected results; true when nothing does. */
    private static boolean compare(Path expectFile, SortedSet<String> actual) throws IOException {
        SortedSet<String> expected = new TreeSet<>();
        for (String line : Files.readAllLines(expectFile)) {
            String row = line.strip().replaceAll("\\s+", "\t");
            if (!row.isEmpty() && !row.startsWith("#")) expected.add(row);
        }
        SortedSet<String> missing = new TreeSet<>(expected);
        missing.removeAll(actual);
        SortedSet<String> unexpected = new TreeSet<>(actual);
        unexpected.removeAll(expected);
        if (missing.isEmpty() && unexpected.isEmpty()) {
            System.out.println("✓ Validation reported the " + expected.size() + " expected results.");
            return true;
        }
        for (String row : missing) System.out.println("✗ expected, not reported: " + row.replace('\t', ' '));
        for (String row : unexpected) System.out.println("✗ reported, not expected: " + row.replace('\t', ' '));
        return false;
    }

    /** Walks the cause chain looking for the SHACL validation exception. */
    private static ShaclSailValidationException findValidationException(Throwable t) {
        for (Throwable c = t; c != null; c = c.getCause()) {
            if (c instanceof ShaclSailValidationException) {
                return (ShaclSailValidationException) c;
            }
        }
        return null;
    }
}
