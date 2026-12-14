import org.eclipse.rdf4j.model.Value;
import org.eclipse.rdf4j.query.BindingSet;
import org.eclipse.rdf4j.query.TupleQuery;
import org.eclipse.rdf4j.query.TupleQueryResult;
import org.eclipse.rdf4j.repository.Repository;
import org.eclipse.rdf4j.repository.RepositoryConnection;
import org.eclipse.rdf4j.repository.sail.SailRepository;
import org.eclipse.rdf4j.rio.RDFFormat;
import org.eclipse.rdf4j.sail.memory.MemoryStore;

import java.io.File;
import java.io.IOException;
import java.nio.file.Files;
import java.nio.file.Path;
import java.util.ArrayList;
import java.util.List;

/**
 * Executes a SPARQL SELECT query against one or more Turtle files.
 *
 * Usage:
 *   java SparqlQuery <query-file.rq> <data1.ttl> [data2.ttl ...]
 *   java SparqlQuery --inline "<sparql>" <data1.ttl> [data2.ttl ...]
 *
 * Output: TSV (tab-separated values) with header row.
 */
public class SparqlQuery {

    public static void main(String[] args) throws Exception {
        if (args.length < 2) {
            System.err.println("Usage: java SparqlQuery <query.rq> <data.ttl> [data2.ttl ...]");
            System.err.println("       java SparqlQuery --inline \"<sparql>\" <data.ttl> [...]");
            System.exit(2);
        }

        String query;
        int dataStart;

        if ("--inline".equals(args[0])) {
            query = args[1];
            dataStart = 2;
        } else {
            query = Files.readString(Path.of(args[0]));
            dataStart = 1;
        }

        if (dataStart >= args.length) {
            System.err.println("Error: no data files specified.");
            System.exit(2);
        }

        Repository repo = new SailRepository(new MemoryStore());
        repo.init();

        try (RepositoryConnection conn = repo.getConnection()) {
            // Load all Turtle files into the default graph
            for (int i = dataStart; i < args.length; i++) {
                File f = new File(args[i]);
                if (!f.exists()) {
                    System.err.println("File not found: " + args[i]);
                    System.exit(1);
                }
                conn.add(f, RDFFormat.TURTLE);
            }

            // Execute query
            TupleQuery tq = conn.prepareTupleQuery(query);
            try (TupleQueryResult result = tq.evaluate()) {
                List<String> bindingNames = result.getBindingNames();

                // Header
                System.out.println(String.join("\t", bindingNames));

                // Rows
                while (result.hasNext()) {
                    BindingSet bs = result.next();
                    List<String> row = new ArrayList<>();
                    for (String name : bindingNames) {
                        Value v = bs.getValue(name);
                        row.add(v != null ? v.stringValue() : "");
                    }
                    System.out.println(String.join("\t", row));
                }
            }
        } finally {
            repo.shutDown();
        }
    }
}
