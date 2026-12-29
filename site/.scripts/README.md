# Site validation and generation tools

Run the tools from a combined scratch tree containing the assembled module sources and the site input files. See the [Meta Index build instructions](../../README.md) to create the tree.

| Tool | Purpose |
| --- | --- |
| `validate.sh --ci` | Syntax, SHACL profiles, registration, references, mappings and the queries beside them, relationship order, taxonomies and model questions |
| `crossmappings.py --check` | Verify each mapping document and the registrations in its metamodel manifests |
| `crossmapping-queries.py` | Run the queries published beside a mapping document (`doc/assets/queries/`) over their test models in `fixtures/`, with pyoxigraph |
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

## Diagram rendering (D2)

Diagrams are authored as [D2](https://d2lang.com/) source files and rendered to SVG locally: the build
does not render them. Both the `.d2` source and the generated `.svg` are committed together.
`render-diagrams.sh` runs in the repository, not in a tree, because it writes each SVG beside its source
under `site/doc/assets/diagrams/`:

```bash
site/.scripts/render-diagrams.sh           # render all, skipping SVGs newer than their source
site/.scripts/render-diagrams.sh --force   # render everything again
site/.scripts/render-diagrams.sh --watch   # render on save (needs fswatch)
```

It needs D2 (`brew install d2`) and macOS's `sed`, and uses the ELK layout, theme `0` (Neutral Default)
and 20px of padding. [The D2 conventions](../../contributing/d2-diagram-conventions.md) give the palette,
the two metadata lines and the directory layout. A `.d2` file edited and not rendered again leaves the
stale SVG on the site.

## Model diagram rendering (TTL → SVG)

For notation-faithful ArchiMate diagrams, use TTL model files with `core-vis` coordinates.
`render-model-diagrams.py` reads these models and renders SVG using the ArchiMate notation icons from
the notation files. It reads the notation files and the icons from the tree it is in, so run the copy of
an assembled tree, and give it the model's path in the repository to have the SVG written beside it:

```bash
# in build/<name>/tree
python3 .scripts/render-model-diagrams.py ../../../site/doc/assets/diagrams/guide/archimate/archimate-3.2-vs-4.0/archimate-3.2-vs-4.0-model.ttl

# the tree's own copies of the models under doc/assets/diagrams/: a scratch render
python3 .scripts/render-model-diagrams.py --all
```

It needs rdflib and pyoxigraph, both pinned in `site/requirements.txt`. A model is RDF 1.2 Turtle as soon
as a qualified relationship reifies its triple (`rdf:reifies <<( … )>>`), and rdflib cannot parse that:
pyoxigraph reads the file, and the renderer works on its statements without a triple term. Without
pyoxigraph, only RDF 1.1 Turtle renders. With `--all`, a model that fails is reported, the others are
rendered, and the exit code is 1.

### How it works

1. Parses the TTL model (elements, relationships, view, diagram nodes with coordinates)
2. Resolves visual notation from `archimate4-notation.ttl` via `arch-vis:notationFor`
3. Embeds the ArchiMate icon SVGs as node shapes at the specified coordinates
4. Draws relationship lines with proper ArchiMate arrowheads/decorations
5. Outputs a self-contained SVG with embedded fonts and icons

### Model file format

Models use the `core-vis` ontology for explicit layout:

- `arch-vis:ArchNode` — links a diagram node to an architecture element with bounds (x, y, w, h)
- `arch-vis:Link` — connects two nodes (source → target), relationship type resolved from direct predicates
- `arch:Diagram` — the view definition with a `skos:prefLabel` used as the SVG title

```turtle
:node-x a arch-vis:ArchNode ;
    arch-vis:archElement :myElement ;
    arch-vis:view :myView ;
    arch-vis:bounds-x "20.0"^^xsd:double ;    # core-vis types bounds as xsd:double
    arch-vis:bounds-y "20.0"^^xsd:double ;
    arch-vis:bounds-w "140.0"^^xsd:double ;
    arch-vis:bounds-h "55.0"^^xsd:double .

:link-x a arch-vis:Link ;
    arch-vis:source :node-a ;
    arch-vis:target :node-b ;
    arch-vis:view :myView ;
    arch-vis:bendPoint-x 200.0 ;  # optional: orthogonal routing (90° turns at this x)
    arch-vis:bendPoint-y 80.0 .
```

### When to use which renderer

| Use case | Tool | Source format |
| --- | --- | --- |
| Conceptual/flow diagrams | `render-diagrams.sh` (D2) | `.d2` files |
| Notation-faithful ArchiMate views | `render-model-diagrams.py` | `.ttl` model files |

### Multi-view models

A single TTL file can contain multiple views. The renderer produces one SVG per view,
named `{model-stem}-{view-local-name}.svg`:

```bash
python3 .scripts/render-model-diagrams.py my-article-model.ttl
# → my-article-model-view-overview.svg
# → my-article-model-view-detail.svg
```

This keeps all elements and relationships in one place (DRY) while producing
separate diagrams for different aspects of the same story.

## Checking the site

`check-site.py` checks what meta.linked.archi serves against what it promises: about 1,400 requests,
each with an `Accept` header and an expected answer — HTML, Turtle, or anything that is not an
error — and, where it is known, the path it must end at after redirects:

- every dataset of the DCAT catalogue, as Turtle and as HTML, and every file it offers for download;
- every rule of `.site-root/_redirects`: nginx must answer each path as its rule says;
- every `owl:versionIRI` the sources declare: the current document of its namespace, or the release
  itself when it is published at its own path (`/archimate3/onto/3.0`);
- every language's or framework's root, which has no page of its own: its metamodel's page;
- `/catalog` (Turtle, JSON-LD, HTML), `/` for RDF clients, and the site's fixed files.

```bash
python3 .scripts/check-site.py            # the live site
python3 .scripts/check-site.py --local CONF   # the nginx configuration CONF over the tree's generated site, in Docker
python3 .scripts/check-site.py --base http://localhost:8080   # another deployment, at a domain's root
python3 .scripts/check-site.py --report check.tsv   # also every check, as TSV
```

It exits 1 when a check fails, and lists each failure with what came back. Run it with `--local`
after changing `.site-root/_redirects`, `copy-ttl-sources.sh`, the generator or the site's nginx
configuration, before the change is released, and without arguments after each release. `--local`
needs Docker, the tree of a finished `build.py build` and the site's nginx configuration, the
meta.linked.archi server block and the map it uses; it serves them with nginx 1.24, the host's
version, minus the `subs_filter` lines (a module the image lacks; they only touch HTML), and skips
the files the generator does not write (`sitemap.xml`, `robots.txt`, `favicon.svg`, `llms.txt`,
`llms-full.txt`, `/docs/`).

**AI hook.** An agent that edits `.site-root/_redirects`, `copy-ttl-sources.sh`, the generator or
`check-site.py` is reminded to run the check:
`.ai/hooks/site-routing-changed.sh` answers Claude Code after Edit and Write (`.claude/settings.json`)
and Kiro after a file is edited (`.kiro/hooks/site-routing-changed.kiro.hook`); any other edit, it
says nothing.

## Other tools

| Tool | Purpose |
| --- | --- |
| `generate-archimate-tree.py` | Write an interactive tree and a full SKOS classification of ArchiMate 3.2 to `.generated/archimate/` of the tree; neither is published |
| `test-presentation-metadata.py` | Unit checks of the display annotations of the ArchiMate 4.0 element shapes; needs rdflib |
| `brit_convert.py FILE…` | Convert American to Oxford British spelling in the prose of Markdown files, leaving code, links, IRIs and paths as they are ([writing style](../../contributing/writing-style.md)) |
