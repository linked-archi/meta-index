package archi.docgen;

import org.eclipse.rdf4j.model.IRI;
import org.eclipse.rdf4j.repository.RepositoryConnection;

import java.util.ArrayList;
import java.util.List;

/**
 * The taxonomies a page groups a document's types by: those named with {@code arch:conceptClassification} by the
 * metamodels that name the document. A metamodel names a document by naming a resource the document declares:
 * ArchiMate 3.2's names its notation set with {@code arch:notationSet} and its relationship tables with
 * {@code arch:formalRules}, and its taxonomy is {@code <https://meta.linked.archi/archimate3/tax#>}.
 *
 * <p>Another taxonomy may classify the same types under groups of its own: ArchiMate 3.0's and 3.1's classify
 * 3.2's. A page that read every document would show the groups of whichever file the generator loaded first, in
 * the order the file system lists them, which is not the same on every computer. Read from these, the groups are
 * the metamodel's own.
 */
public final class MetamodelTaxonomies {

    private static final String ARCH = "https://meta.linked.archi/core#";
    private static final String SKOS = "http://www.w3.org/2004/02/skos/core#";
    private static final String RDF_TYPE = "http://www.w3.org/1999/02/22-rdf-syntax-ns#type";

    private MetamodelTaxonomies() {}

    /**
     * The graphs holding the taxonomies of the metamodels that name the document in {@code graphIRI}, in the order
     * of their IRIs, which are file paths. Empty when no metamodel names the document, or none that does names a
     * taxonomy the generator has loaded: the page then reads every document, as before.
     */
    public static List<IRI> of(RepositoryConnection conn, IRI graphIRI) {
        String query = "SELECT DISTINCT ?taxonomy WHERE { "
                + "GRAPH <" + graphIRI.stringValue() + "> { ?named a ?kind } "
                + "?metamodel a <" + ARCH + "Metamodel> ; ?names ?named ; <" + ARCH + "conceptClassification> ?scheme . "
                + "FILTER(?names != <" + RDF_TYPE + ">) "
                + "GRAPH ?taxonomy { ?scheme a <" + SKOS + "ConceptScheme> } "
                + "} ORDER BY ?taxonomy";
        List<IRI> taxonomies = new ArrayList<>();
        try (var result = conn.prepareTupleQuery(query).evaluate()) {
            while (result.hasNext()) {
                if (result.next().getValue("taxonomy") instanceof IRI taxonomy) taxonomies.add(taxonomy);
            }
        }
        return taxonomies;
    }
}
