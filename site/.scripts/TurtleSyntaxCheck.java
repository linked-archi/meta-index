import org.eclipse.rdf4j.rio.RDFFormat;
import org.eclipse.rdf4j.rio.RDFParser;
import org.eclipse.rdf4j.rio.Rio;
import org.eclipse.rdf4j.rio.helpers.StatementCollector;
import org.eclipse.rdf4j.model.impl.LinkedHashModel;

import java.io.*;
import java.nio.charset.StandardCharsets;

/**
 * Validates Turtle syntax using RDF4J Rio parser.
 * Exit 0 = valid, Exit 1 = parse error.
 */
public class TurtleSyntaxCheck {
    public static void main(String[] args) throws Exception {
        if (args.length == 0) {
            System.err.println("Usage: java TurtleSyntaxCheck <file.ttl> | --files0 <root>");
            System.exit(2);
        }
        if (args.length == 2 && args[0].equals("--files0")) {
            System.exit(checkBatch(args[1]));
        }
        try (InputStream is = new FileInputStream(args[0])) {
            parse(is);
        } catch (Exception e) {
            System.err.println(e.getMessage());
            System.exit(1);
        }
    }

    private static void parse(InputStream input) throws IOException {
        RDFParser parser = Rio.createParser(RDFFormat.TURTLE);
        parser.setRDFHandler(new StatementCollector(new LinkedHashModel()));
        parser.parse(input, "urn:base:");
    }

    private static int checkBatch(String root) throws IOException {
        String prefix = root + File.separator;
        ByteArrayOutputStream filename = new ByteArrayOutputStream();
        int checked = 0;
        int errors = 0;
        int nextByte;
        while ((nextByte = System.in.read()) != -1) {
            if (nextByte != 0) {
                filename.write(nextByte);
                continue;
            }
            String path = filename.toString(StandardCharsets.UTF_8);
            filename.reset();
            String displayPath = path.startsWith(prefix) ? path.substring(prefix.length()) : path;
            checked++;
            try (InputStream input = new FileInputStream(path)) {
                parse(input);
                System.out.println("  ✓ " + displayPath);
            } catch (Exception e) {
                System.out.println("  ✗ " + displayPath);
                System.err.println("    " + e.getMessage());
                errors++;
            }
        }
        if (filename.size() != 0) {
            System.err.println("Expected a NUL delimiter after the last filename.");
            return 2;
        }
        System.out.printf("%nSyntax: %d files checked, %d errors.%n", checked, errors);
        return errors == 0 ? 0 : 1;
    }
}
