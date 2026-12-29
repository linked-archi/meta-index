# Linked.Archi Documentation Generator

Generates the semantic asset part of meta.linked.archi: a page for every asset (OWL ontologies,
SHACL shapes, relationship tables, SKOS taxonomies, metamodels, viewpoints, deliverable templates,
question sets, reference data, presentation contexts, notation sets, example models), the index page
with its SEO metadata,
and the DCAT catalogue (`catalog.ttl`, `catalog.jsonld`) — built as RDF and checked against
`catalog-shapes.ttl` after every run (see [DCAT-GENERATION.md](DCAT-GENERATION.md)).

`generate-docs.sh` compiles the generator from the checked-out source when its code changes. Run it
in the assembled scratch tree so that it can read the pinned asset modules and the site inputs.

## Prerequisites

- Java 25 — found as for the validation tools (`rdf4j-env.sh`: the `java` on `PATH`, `JAVA_HOME`,
  or macOS's `java_home`)
- Network access on the first run, for the RDF4J SDK and the jars pinned in `generate-docs.sh`

## Directory Contents

```
.scripts/docgen/
├── generate-docs.sh        # Entry point: compiles the generator when its source changed, then runs it
├── docgen-index.yaml       # The index page: sections, subsections and the assets in each
├── catalog-shapes.ttl      # What the generated DCAT catalogue must hold
├── INDEX-CONFIG.md         # Guide for configuring the index page
├── DCAT-GENERATION.md      # What the DCAT catalogue and SEO metadata contain
├── MODEL-ASSET-SUPPORT.md  # How example models and deliverable templates are documented
├── README.md               # This file
└── src/main/
    ├── java/archi/docgen/  # The generator (main class archi.docgen.DocGenerator)
    └── resources/templates/ # Handlebars templates, read from here at run time
```

## Usage

From the assembled scratch tree:

```bash
# Generate docs for all .ttl files
.scripts/docgen/generate-docs.sh

# Open the result
open .onto-docs/index.html

# Generate docs for a single modeling language
.scripts/docgen/generate-docs.sh modelingLanguages/archimate

# Generate docs for a single file
.scripts/docgen/generate-docs.sh core/core-onto.ttl
```

A template change takes effect on the next run without a compile: the templates are read from
`src/main/resources` on the class path.

## Dependencies

| What | Where it comes from |
|------|---------------------|
| RDF4J, and the libraries the SDK bundles (SLF4J, Logback, Commons Lang and Text) | The RDF4J SDK of `rdf4j-env.sh`, shared with the validation tools |
| Handlebars 4.4.0, SnakeYAML 2.2 | Maven Central, pinned with their SHA-256 in `generate-docs.sh` |
| WIDOCO 1.4.25 (run as a separate process for OWL ontologies) | Its GitHub release, pinned the same way |

The pinned jars are downloaded once into `.scripts/.lib/docgen/` (gitignored), checked against
their SHA-256 on every run, and replaced if a copy does not match; a jar no longer pinned is
removed. A runner can cache `.scripts/.lib/` keyed by `rdf4j-env.sh` and this script. The compiled classes go to
`.scripts/.build/<RDF4J version>/docgen/`. To change a version, change it here with its SHA-256 —
nothing else names it.

## Output

Documentation is generated into `.onto-docs/` mirroring the namespace IRI structure:

```
.onto-docs/
├── index.html                    # Index page with all assets, and the SEO metadata
├── catalog.ttl, catalog.jsonld   # DCAT catalogue of all assets (https://meta.linked.archi/catalog)
├── archimate4/
│   ├── onto/index-en.html        # OWL ontology (WIDOCO)
│   ├── shapes/index.html         # SHACL constraints
│   ├── relationship-tables/index.html  # The relationship tables as a matrix, by layer or domain
│   ├── tax/index.html            # SKOS tree (D3.js)
│   ├── metamodel/index.html      # Metamodel dashboard
│   └── ...
├── core/index-en.html
└── ...
```

The pages of ontologies, shapes, viewpoints, questions, taxonomies and deliverable templates have a
place for each entry, with the term's local name as its id, so that the IRI of the term opens the page
at the entry. On the page of a taxonomy these places are in the static
list: a link to a concept opens the list in place of the tree, and unfolds what is above the concept.
A concept from another namespace has its place on the page of that namespace.

No generated file carries the path it was generated at: after a run, the generator replaces the
output directory's absolute path with `https://meta.linked.archi/` wherever it appears — WIDOCO
titles the provenance page of an ontology without `owl:versionIRI` with the folder it wrote to.

A page shows what its file says about rights: each `dcterms:rights` statement of the resource that
the page takes its title from. An ontology's page has it under "Rights:" in the page head, after the
licence. The generator adds that entry, because WIDOCO does not show the property, and the build
fails if the page has no place for it. Every other page has the statement below the description.

With `excludeImports: true` (`docgen-index.yaml`), WIDOCO gets each ontology without its
`owl:imports`: a page documents its own file, and WIDOCO loads nothing from the site, which
would make the page depend on what the site serves while the build runs. The generator takes
each `owl:imports` out where it starts a line, with its objects, IRIs in full or prefixed, over
as many lines as they take, and checks by parsing that exactly those statements are gone. A file
it cannot strip so fails the build: write each `owl:imports` at the start of a line, its objects
IRIs, ending with `;` or `.`. Afterwards it puts them back into `ontology.nt`, `ontology.owl` and
`ontology.jsonld`, so that every format states what the file imports.

WIDOCO reads `dcterms:replaces` as an ontology's previous version: it links the namespace, and
fetches it from the site for a change log. A namespace that a file replaces is retired and no
longer served, so the generator gives WIDOCO the file without those statements. Afterwards it
shows each replaced namespace as text under "Replaces:" in the page head, and puts the statements
back into `ontology.nt`, `ontology.owl` and `ontology.jsonld`.

WIDOCO also takes `owl:priorVersion`, `dc:replaces`, `pav:previousVersion` and
`prov:wasRevisionOf` for the previous version, and downloads it over HTTP to write the change
log. The generator gives it the version from this build instead, so the log compares the
ontology with the version it names, whatever the site serves at the time. It serves that file
on this computer, without its `owl:imports`, and gives WIDOCO that address. It is one of three
kinds of file:

- a namespace of the build (`archimate3/onto/3.1`);
- a version IRI of the build (`archimate3/onto/3.2`, the current ArchiMate 3);
- a kept previous version (`core/0.7.0`).

Afterwards the generator puts the site's address back wherever WIDOCO wrote the local one, and
fails if any is left. An `owl:priorVersion` on this site that the build does not hold is shown as
text under "Previous version:", with no change log, and so are the other three properties.

`--versions` names the previous versions the assembly keeps (`.versions/versions.json` in the
assembled tree). The generator writes a page for each one into `--versions-output`
(`.onto-docs-versions/` for `generate-docs.sh`), at the version's address, apart from the other
pages. Each page is the one its kind gets, with these differences:

- a note naming the version and linking the current one;
- the kept file as its `ontology.ttl`;
- no change log of its own, as the version before it is not kept: its previous version is shown
  as text.

A kept version is not on the index page or in the catalogue. `build-site.sh` adds the kept
versions last, so neither `sitemap.xml`, `llms.txt` nor the WebMCP index lists them.

## Index Page Configuration

The index page layout is controlled by `docgen-index.yaml` in this directory. It defines sections (Core, Modeling Languages, Frameworks, Extensions), subsections per language, and which asset is the "featured" card.

See [INDEX-CONFIG.md](INDEX-CONFIG.md) for the full configuration guide.

## CLI Reference

`generate-docs.sh` runs `archi.docgen.DocGenerator` with these arguments:

| Argument | Description |
|----------|-------------|
| `--input <path>` | TTL file or directory (recursive) |
| `--output <path>` | Output directory for HTML |
| `--index <path>` | Index page structure config (YAML) |
| `--versions <path>` | The kept previous versions, `.versions/versions.json` of the assembled tree |
| `--versions-output <path>` | Output directory for the pages of the kept versions; with `--versions` |
| `--no-filename-fallback` | Disable filename-based detection |
| `-Dwidoco.jar=<path>` | Path to WIDOCO JAR (Java system property) |

## What is scanned

For the whole repository, `generate-docs.sh` copies the asset directories (`core`, `extensions`,
`modelingLanguages`, `frameworks`, `examples`, `standards`) without their `.reference/` folders to
a temporary directory and runs the generator on that, so nothing else reaches it or WIDOCO. A
path given as an argument is scanned as it is.

Each file's kind is read from its content: a metamodel, a question set, a model or deliverable
templates by the class of its individuals; then an OWL ontology — `owl:Ontology` with classes or
properties, and no SHACL shapes — documented by WIDOCO even when it also holds viewpoints or a
concept scheme, as the core ontology and some extension ontologies do; then viewpoints, notation
sets, shapes and taxonomies.
