# Site validation and generation tools

Run the tools from a combined scratch tree containing the assembled module sources and the site input files. See the [Meta Index build instructions](../../README.md) to create the tree.

| Tool | Purpose |
| --- | --- |
| `validate.sh --ci` | Syntax, SHACL profiles, registration, references, mappings, relationship order, taxonomies and model questions |
| `crossmappings.py --check` | Verify each mapping document and the registrations in its metamodel manifests |
| [`docgen/generate-docs.sh`](docgen/README.md) | Generate asset pages and the DCAT catalogue, then validate the catalogue |
| `copy-ttl-sources.sh` and `copy-icon-assets.sh` | Copy Turtle sources and SVGs into the public tree |
| `build-webmcp.py` | Generate the WebMCP index and add the tool loader to the public HTML |
| `check-site.py --base URL` | Check published routes, redirects and RDF responses at a deployment root |

Use Java 25 for validation and generation. `rdf4j-env.sh` pins the RDF4J SDK and verifies the download by SHA-256.
