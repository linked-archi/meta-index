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

## ArchiMate relationship matrices and the derivation table check

The ArchiMate relationship shapes and tables of `meta-archimate` are generated from five input files, the
relationship matrices. They are not distributed with these repositories. The scripts that read them take
their folder from `ARCHIMATE_MATRICES`, an absolute path, and without it look in `.scripts/archimate/` of
the tree.

| File | What it is | Read by |
| --- | --- | --- |
| `relationships-3.2-archi.xml` | The Archi tool's `com.archimatetool.model/model/relationships.xml` ([archimatetool/archi](https://github.com/archimatetool/archi), MIT licence), unchanged: the 3.2 tables' letters, all lower case, with the relationship and junction rows | `generate-archimate-shapes.py` (shapes, `permits…`), the 3.2 check |
| `relationships-3.2.xml` | The 3.2 tables with the specification's case — upper case direct, lower case derived — read from the text of the specification's PDF, every cell between elements checked against Archi's letters | `generate-archimate-shapes.py` (`permitsDirect…`), the 3.2 check |
| `relationships-4.0.xml` | The 4.0 tables with the specification's case, read from its table images | `generate-archimate4-shapes.py`, the 4.0 check |
| `metamodel-figures-4.0.xml` | The relationships 4.0's metamodel figures draw, edge by edge, each figure with its number, section and URL, read from the figure images | `generate-archimate4-shapes.py` (`draws…` in the relationship tables, a reifier per relationship citing its figures) |
| `metamodel-figures-3.2.xml` | The same for 3.2's metamodel figures | `generate-archimate-shapes.py` (`draws…` in the 3.2 relationship tables) |

The format is Archi's: one `<source concept>` per element, one `<target concept relations>` per cell,
the columns of the specification's tables ("From →") as sources. After changing a matrix, regenerate in
an assembled tree, then copy the generated files from the tree into `meta-archimate`:

```bash
export ARCHIMATE_MATRICES=/path/to/the/matrices
python3 .scripts/generate-archimate-shapes.py        # 3.2 relationship shapes and tables
python3 .scripts/generate-archimate4-shapes.py       # 4.0 relationship shapes and tables
```

To refresh Archi's matrix, download it from Archi's repository (it uses CRLF line ends; the copy the
generators read has LF), and regenerate: the 3.2 generator stops on a cell whose letters the two 3.2
matrices do not share.

### The derivation table check

`check-archimate-derivation-tables.sh 4.0|3.2` runs the derivation rules over a model with one element
of each type and every relationship the tables print as direct, and compares what they derive with what
the tables print as derived. It passes when nothing derived is outside the tables and what the tables
print as derived but the rules do not derive is exactly the documented list,
`examples/archimate<version>-derivation-tables.differences.tsv` (38 for 4.0, 25 for 3.2: relationships the
tables reach only through a potential one, and one that needs two nodes).

It is slow, about a quarter of an hour for 4.0 and much longer for 3.2, so the build does not run it. Run
it in an assembled tree, with `ARCHIMATE_MATRICES` set, when one of its inputs changes: a matrix, a shapes
or derivation-rule generator, `DeriveRules.java`, the check itself, or a differences file. When a change
is meant to alter the result, update the differences file, with a comment explaining each new line.

**The pre-commit hook.** `.githooks/pre-commit` stops a commit that stages one of those inputs before the
check has passed on it. It sees the inputs in this repository; a matrix is not one, so run the check after
changing a matrix. The check records the inputs it passed on in the tree (`.scripts/.build/`) and, when
the tree is under this repository's `build/`, in `build/` as well, where `derivation-tables-due.sh` reads
them from the repository. Enable the hook once per clone, and commit past it when you mean to:

```bash
git config core.hooksPath .githooks
git commit --no-verify                    # commit anyway
site/.scripts/derivation-tables-due.sh    # which version is due, for the working tree
```
