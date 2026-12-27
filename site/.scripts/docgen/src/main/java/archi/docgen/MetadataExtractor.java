package archi.docgen;

import org.eclipse.rdf4j.model.IRI;
import org.eclipse.rdf4j.model.Resource;
import org.eclipse.rdf4j.model.Value;
import org.eclipse.rdf4j.repository.RepositoryConnection;

import java.util.List;
import java.util.Map;

public class MetadataExtractor {

    private static final String DCTERMS = "http://purl.org/dc/terms/";
    private static final String OWL = "http://www.w3.org/2002/07/owl#";
    private static final String CC = "http://creativecommons.org/ns#";
    private static final String BIBO = "http://purl.org/ontology/bibo/";
    private static final String SKOS = "http://www.w3.org/2004/02/skos/core#";
    private static final String VANN = "http://purl.org/vocab/vann/";
    private static final String ARCH = "https://meta.linked.archi/core#";

    public static class Metadata {
        public String title;
        public String description;
        public String version;
        public String creator;
        public String license;
        /** What the file says about rights, such as who owns the trademark of the standard it is about. */
        public List<String> rights = List.of();
        public String created;
        public String modified;
        public String publisher;
        public String status;
        public String namespaceUri;
        public String namespacePrefix;
        public String conformsToMetamodel;
        public String conformsToMetamodelLabel;
    }

    public Metadata extract(RepositoryConnection conn, IRI graphIRI) {
        Metadata m = new Metadata();
        String g = graphIRI.stringValue();

        // Try owl:Ontology first
        if (!tryExtractFrom(conn, g, OWL + "Ontology", m)) {
            // Fallback: try skos:ConceptScheme
            if (!tryExtractFrom(conn, g, SKOS + "ConceptScheme", m)) {
                // Fallback: a question set's root, then arch:Model
                if (!tryExtractFrom(conn, g, ARCH + "QuestionSet", m)
                        && !tryExtractFrom(conn, g, ARCH + "Model", m)) {
                    // Fallback: try any subject with dcterms:title
                    tryExtractAny(conn, g, m);
                }
            }
        }

        // For arch:Model, also extract conformsToMetamodel
        tryExtractModelConformance(conn, g, m);

        return m;
    }

    private boolean tryExtractFrom(RepositoryConnection conn, String g, String rdfType, Metadata m) {
        String query = "SELECT * WHERE { GRAPH <" + g + "> { "
                + "?s a <" + rdfType + "> . "
                + "OPTIONAL { ?s <" + DCTERMS + "title> ?title } "
                + "OPTIONAL { ?s <" + SKOS + "prefLabel> ?prefLabel } "
                + "OPTIONAL { ?s <" + DCTERMS + "description> ?description } "
                + "OPTIONAL { ?s <" + SKOS + "definition> ?definition } "
                + "OPTIONAL { ?s <" + OWL + "versionInfo> ?version } "
                + "OPTIONAL { ?s <" + DCTERMS + "creator> ?creator } "
                + "OPTIONAL { ?s <" + CC + "license> ?license } "
                + "OPTIONAL { ?s <" + DCTERMS + "created> ?created } "
                + "OPTIONAL { ?s <" + DCTERMS + "modified> ?modified } "
                + "OPTIONAL { ?s <" + DCTERMS + "publisher> ?publisher } "
                + "OPTIONAL { ?s <" + BIBO + "status> ?status } "
                + "OPTIONAL { ?s <" + VANN + "preferredNamespaceUri> ?nsUri } "
                + "OPTIONAL { ?s <" + VANN + "preferredNamespacePrefix> ?nsPrefix } "
                + "} } LIMIT 1";

        try (var result = conn.prepareTupleQuery(query).evaluate()) {
            if (result.hasNext()) {
                var bs = result.next();
                m.title = coalesce(str(bs, "title"), str(bs, "prefLabel"));
                m.description = coalesce(str(bs, "description"), str(bs, "definition"));
                m.version = str(bs, "version");
                m.creator = str(bs, "creator");
                m.license = str(bs, "license");
                m.rights = rights(conn, g, bs.getValue("s"));
                m.created = str(bs, "created");
                m.modified = str(bs, "modified");
                m.publisher = str(bs, "publisher");
                m.status = str(bs, "status");
                m.namespaceUri = str(bs, "nsUri");
                m.namespacePrefix = str(bs, "nsPrefix");
                return m.title != null || m.description != null;
            }
        }
        return false;
    }

    private boolean tryExtractAny(RepositoryConnection conn, String g, Metadata m) {
        String query = "SELECT ?s ?title ?description ?creator WHERE { GRAPH <" + g + "> { "
                + "?s <" + DCTERMS + "title> ?title . "
                + "OPTIONAL { ?s <" + DCTERMS + "description> ?description } "
                + "OPTIONAL { ?s <" + DCTERMS + "creator> ?creator } "
                + "} } LIMIT 1";
        try (var result = conn.prepareTupleQuery(query).evaluate()) {
            if (result.hasNext()) {
                var bs = result.next();
                m.title = str(bs, "title");
                m.description = str(bs, "description");
                m.creator = str(bs, "creator");
                m.rights = rights(conn, g, bs.getValue("s"));
                return m.title != null;
            }
        }
        return false;
    }

    /**
     * Returns every {@code dcterms:rights} statement of the resource that the metadata is read from,
     * with its line breaks replaced by spaces. The list is empty if the resource has none.
     */
    private List<String> rights(RepositoryConnection conn, String g, Value subject) {
        if (!(subject instanceof Resource resource)) return List.of();
        var vf = conn.getValueFactory();
        try (var statements = conn.getStatements(resource, vf.createIRI(DCTERMS + "rights"), null, vf.createIRI(g))) {
            return statements.stream()
                    .map(statement -> statement.getObject().stringValue().strip().replaceAll("\\s+", " "))
                    .filter(text -> !text.isEmpty())
                    .distinct()
                    .toList();
        }
    }

    /**
     * Extract arch:modelConformsToMetamodel from an arch:Model individual.
     */
    private void tryExtractModelConformance(RepositoryConnection conn, String g, Metadata m) {
        String query = "SELECT ?mm ?mmLabel WHERE { GRAPH <" + g + "> { "
                + "?model a <" + ARCH + "Model> . "
                + "?model <" + ARCH + "modelConformsToMetamodel> ?mm . "
                + "OPTIONAL { ?mm <" + SKOS + "prefLabel> ?mmLabel } "
                + "} } LIMIT 1";
        try (var result = conn.prepareTupleQuery(query).evaluate()) {
            if (result.hasNext()) {
                var bs = result.next();
                m.conformsToMetamodel = str(bs, "mm");
                m.conformsToMetamodelLabel = str(bs, "mmLabel");
            }
        }
    }

    private String str(org.eclipse.rdf4j.query.BindingSet bs, String name) {
        var v = bs.getValue(name);
        if (v == null) return null;
        String s = v.stringValue();
        return s.isEmpty() ? null : s;
    }

    private String coalesce(String... values) {
        for (String v : values) {
            if (v != null) return v;
        }
        return null;
    }
}
