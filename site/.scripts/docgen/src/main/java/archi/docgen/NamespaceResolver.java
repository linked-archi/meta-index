package archi.docgen;

import org.eclipse.rdf4j.model.IRI;
import org.eclipse.rdf4j.model.Namespace;
import org.eclipse.rdf4j.model.impl.SimpleValueFactory;
import org.eclipse.rdf4j.repository.RepositoryConnection;
import org.eclipse.rdf4j.model.vocabulary.VANN;

import java.nio.file.Path;
import java.util.Optional;
import java.util.logging.Logger;

public class NamespaceResolver {

    private static final Logger LOG = Logger.getLogger(NamespaceResolver.class.getName());
    private static final String BASE_URI = "https://meta.linked.archi/";
    private static final SimpleValueFactory VF = SimpleValueFactory.getInstance();

    /**
     * Resolve the namespace URI for a TTL file.
     * Returns empty if no namespace can be determined.
     */
    public Optional<String> resolveNamespaceUri(RepositoryConnection conn, IRI graphIRI) {
        // 1. Try @prefix : (default namespace)
        Optional<String> ns = getDefaultNamespace(conn, graphIRI);
        if (ns.isEmpty()) {
            // 2. Fallback to vann:preferredNamespaceUri
            ns = getVannNamespace(conn, graphIRI);
        }
        if (ns.isEmpty()) {
            LOG.warning("No namespace found for graph: " + graphIRI + " — skipping.");
        }
        return ns;
    }

    /**
     * Resolve the output directory path for a TTL file based on its namespace.
     * Returns empty if no namespace can be determined.
     */
    public Optional<String> resolve(RepositoryConnection conn, IRI graphIRI) {
        return resolveNamespaceUri(conn, graphIRI).map(NamespaceResolver::namespaceToPath);
    }

    /**
     * Convert a namespace URI to a relative output path.
     * Strips the base URI prefix and trailing # fragment.
     * Preserves the path hierarchy so output mirrors the IRI structure.
     * e.g. https://meta.linked.archi/archimate/shapes# → archimate/shapes
     */
    public static String namespaceToPath(String namespaceUri) {
        String path = namespaceUri;
        if (path.startsWith(BASE_URI)) {
            path = path.substring(BASE_URI.length());
        }
        // Remove fragment (everything after #)
        int hash = path.indexOf('#');
        if (hash >= 0) {
            path = path.substring(0, hash);
        }
        if (path.endsWith("/")) {
            path = path.substring(0, path.length() - 1);
        }
        return path;
    }

    private Optional<String> getDefaultNamespace(RepositoryConnection conn, IRI graphIRI) {
        // 1. Try owl:Ontology resource in the graph
        String query = "SELECT ?ont WHERE { GRAPH <" + graphIRI + "> { ?ont a <http://www.w3.org/2002/07/owl#Ontology> } } LIMIT 1";
        try (var result = conn.prepareTupleQuery(query).evaluate()) {
            if (result.hasNext()) {
                String ontUri = result.next().getValue("ont").stringValue();
                if (ontUri.startsWith(BASE_URI)) {
                    return Optional.of(ontUri);
                }
            }
        }

        // 2. Try arch:Model resource in the graph (instance models use / namespaces)
        String modelQuery = "SELECT ?model WHERE { GRAPH <" + graphIRI + "> { ?model a <https://meta.linked.archi/core#Model> } } LIMIT 1";
        try (var result = conn.prepareTupleQuery(modelQuery).evaluate()) {
            if (result.hasNext()) {
                String modelUri = result.next().getValue("model").stringValue();
                if (modelUri.startsWith(BASE_URI)) {
                    // Check for vann:preferredNamespaceUri on the model
                    String vannQuery = "SELECT ?ns WHERE { GRAPH <" + graphIRI + "> { <" + modelUri + "> <" + VANN.PREFERRED_NAMESPACE_URI + "> ?ns } } LIMIT 1";
                    try (var vannResult = conn.prepareTupleQuery(vannQuery).evaluate()) {
                        if (vannResult.hasNext()) {
                            return Optional.of(vannResult.next().getValue("ns").stringValue());
                        }
                    }
                    // Derive namespace from model URI — strip local name
                    if (modelUri.contains("#")) {
                        return Optional.of(modelUri.substring(0, modelUri.indexOf('#') + 1));
                    }
                    // For slash-based URIs, strip the last path segment
                    int lastSlash = modelUri.lastIndexOf('/');
                    if (lastSlash > 0 && lastSlash < modelUri.length() - 1) {
                        return Optional.of(modelUri.substring(0, lastSlash + 1));
                    }
                    return Optional.of(modelUri);
                }
            }
        }

        // 3. Try finding any subject with the base URI prefix in the graph
        // This handles files that use @prefix : but don't declare owl:Ontology
        String subjectQuery = "SELECT DISTINCT ?s WHERE { GRAPH <" + graphIRI + "> { ?s ?p ?o } } LIMIT 100";
        try (var result = conn.prepareTupleQuery(subjectQuery).evaluate()) {
            while (result.hasNext()) {
                String s = result.next().getValue("s").stringValue();
                if (s.startsWith(BASE_URI) && s.contains("#")) {
                    // Extract namespace (everything up to and including #)
                    return Optional.of(s.substring(0, s.indexOf('#') + 1));
                }
            }
        }

        return Optional.empty();
    }

    private Optional<String> getVannNamespace(RepositoryConnection conn, IRI graphIRI) {
        String query = "SELECT ?ns WHERE { GRAPH <" + graphIRI + "> { ?s <" + VANN.PREFERRED_NAMESPACE_URI + "> ?ns } } LIMIT 1";
        try (var result = conn.prepareTupleQuery(query).evaluate()) {
            if (result.hasNext()) {
                return Optional.of(result.next().getValue("ns").stringValue());
            }
        }
        return Optional.empty();
    }
}
