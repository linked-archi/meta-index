import org.eclipse.rdf4j.model.IRI;
import org.eclipse.rdf4j.model.Model;
import org.eclipse.rdf4j.model.ValueFactory;
import org.eclipse.rdf4j.model.impl.LinkedHashModel;
import org.eclipse.rdf4j.model.impl.SimpleValueFactory;
import org.eclipse.rdf4j.rio.RDFFormat;
import org.eclipse.rdf4j.rio.RDFParser;
import org.eclipse.rdf4j.rio.Rio;
import org.eclipse.rdf4j.rio.helpers.StatementCollector;

import java.io.FileInputStream;
import java.io.InputStream;

/**
 * Every document that declares SHACL shapes names its graph: it types an
 * owl:Ontology (or a skos:ConceptScheme) in itself. Tools load a shapes document
 * into the graph its header names - la-gram, and la-gram-git's --shapes, refuse
 * one without - and the documentation and the catalogue read its metadata there.
 *
 * A document declares shapes when it types an sh:NodeShape or sh:PropertyShape,
 * or gives an sh:targetClass, sh:targetNode, sh:targetSubjectsOf,
 * sh:targetObjectsOf or sh:rule.
 *
 * Usage: java ShapesDocumentCheck <file.ttl>...
 * Prints each file that declares shapes and names no graph, then a summary.
 * Exit 0 = every one names its graph, 1 = some do not (or do not parse), 2 = usage.
 */
public class ShapesDocumentCheck {
    private static final ValueFactory VF = SimpleValueFactory.getInstance();
    private static final String SH = "http://www.w3.org/ns/shacl#";
    private static final IRI RDF_TYPE = VF.createIRI("http://www.w3.org/1999/02/22-rdf-syntax-ns#type");
    private static final IRI[] SHAPE_TYPES = {VF.createIRI(SH + "NodeShape"), VF.createIRI(SH + "PropertyShape")};
    private static final IRI[] SHAPE_PROPERTIES = {
        VF.createIRI(SH + "targetClass"), VF.createIRI(SH + "targetNode"), VF.createIRI(SH + "targetSubjectsOf"),
        VF.createIRI(SH + "targetObjectsOf"), VF.createIRI(SH + "rule"),
    };
    private static final IRI[] GRAPH_NAMES = {
        VF.createIRI("http://www.w3.org/2002/07/owl#Ontology"),
        VF.createIRI("http://www.w3.org/2004/02/skos/core#ConceptScheme"),
    };

    public static void main(String[] args) {
        if (args.length == 0) {
            System.err.println("Usage: java ShapesDocumentCheck <file.ttl>...");
            System.exit(2);
        }
        int withShapes = 0;
        int failed = 0;
        for (String path : args) {
            Model model = new LinkedHashModel();
            try (InputStream is = new FileInputStream(path)) {
                RDFParser parser = Rio.createParser(RDFFormat.TURTLE);
                parser.setRDFHandler(new StatementCollector(model));
                parser.parse(is, "urn:base:");
            } catch (Exception e) {
                System.out.println("  ✗ " + path + " does not parse: " + e.getMessage());
                failed++;
                continue;
            }
            if (!declaresShapes(model)) continue;
            withShapes++;
            if (!namesGraph(model)) {
                System.out.println("  ✗ " + path + " declares shapes and no owl:Ontology to name its graph");
                failed++;
            }
        }
        System.out.println("Shapes documents: " + args.length + " files read, " + withShapes + " with shapes, " + failed + " failed.");
        System.exit(failed == 0 ? 0 : 1);
    }

    private static boolean declaresShapes(Model model) {
        for (IRI type : SHAPE_TYPES) if (model.contains(null, RDF_TYPE, type)) return true;
        for (IRI property : SHAPE_PROPERTIES) if (model.contains(null, property, null)) return true;
        return false;
    }

    private static boolean namesGraph(Model model) {
        for (IRI type : GRAPH_NAMES) if (model.contains(null, RDF_TYPE, type)) return true;
        return false;
    }
}
