package archi.docgen;

import org.eclipse.rdf4j.model.Model;
import org.eclipse.rdf4j.model.impl.DynamicModelFactory;
import org.eclipse.rdf4j.rio.RDFFormat;
import org.eclipse.rdf4j.rio.Rio;
import org.eclipse.rdf4j.rio.WriterConfig;
import org.eclipse.rdf4j.rio.helpers.JSONLDMode;
import org.eclipse.rdf4j.rio.helpers.JSONLDSettings;

import java.io.StringReader;
import java.io.StringWriter;
import java.util.logging.Logger;

/**
 * Converts Turtle (TTL) content to JSON-LD serialization.
 * Used to embed a JSON-LD representation alongside the TTL source viewer.
 */
public class TurtleToJsonLdConverter {

    private static final Logger LOG = Logger.getLogger(TurtleToJsonLdConverter.class.getName());

    /**
     * Convert a TTL string to compact JSON-LD.
     *
     * @param ttlContent the Turtle source content
     * @param baseUri    the base URI for relative IRI resolution (can be empty string)
     * @return JSON-LD string, or null if conversion fails
     */
    @SuppressWarnings("removal")
    public static String convert(String ttlContent, String baseUri) {
        if (ttlContent == null || ttlContent.isEmpty()) return null;

        try {
            // Parse TTL into an RDF4J Model
            Model model = Rio.parse(new StringReader(ttlContent), baseUri != null ? baseUri : "", RDFFormat.TURTLE);

            // Serialize to JSON-LD
            StringWriter out = new StringWriter();
            WriterConfig config = new WriterConfig();
            config.set(JSONLDSettings.JSONLD_MODE, JSONLDMode.COMPACT);

            Rio.write(model, out, RDFFormat.JSONLD, config);
            return out.toString();
        } catch (Exception e) {
            LOG.warning("TTL to JSON-LD conversion failed: " + e.getMessage());
            return null;
        }
    }
}
