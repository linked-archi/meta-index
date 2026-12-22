# Linked.Archi Meta Index

Build [meta.linked.archi](https://meta.linked.archi/) from checksum-locked modules. The repository owns the MkDocs guide, validation, cross-family mappings and generated site configuration. The module repositories own their RDF, templates and notation assets.

## Build the complete site

Check out the repositories in [`module-layout.json`](module-layout.json) alongside `meta-index`. The build needs Python 3, Java 25, `curl` and `unzip`.

```bash
python3 -m venv .venv
.venv/bin/python -m pip install -r requirements.txt -r site/requirements.txt
mkdir -p build
.venv/bin/python build.py lock build/site.lock.json
.venv/bin/python build.py build build/site.lock.json build/review
```

The build stages the locked module files and site sources in `build/review/tree`, runs the combined validation, then writes the site to `build/review/public`. The output contains the MkDocs guide, asset documentation, DCAT catalogue, RDF downloads, static files and discovery indexes. Use `build.py prepare` for a scratch tree without running the build. Both commands take a new output directory. Set `--modules-root` before the command to use another directory of module checkouts.

For deployment, the server installs the approved GitHub Release and serves its `public/`; `/release.json` names the release it serves.

## Build a GitHub Actions artifact

Run the **Build site artifact** workflow with a JSON object mapping every module ID in `module-layout.json` to its full commit SHA. The workflow verifies the checkouts, runs the same build and uploads the site, the module commit list and the checksum lock. Production promotion is a separate operation: the **Publish Meta site release** workflow, run from a `meta-vX.Y.Z` tag with the run ID and attempt of an approved build, publishes that build as a GitHub Release with the site's archive, its checksum and its signed provenance.

In a private staging repository, `MODULE_READ_TOKEN` can grant read access to private module repositories. A public workflow only accepts public module repositories and fetches them anonymously.

## Assemble Core and Basic

Run the following from the `meta-index` checkout, with `meta-core` and `meta-basic` alongside it. This assembles only those source and static inputs.

```bash
python3 -m venv .venv
.venv/bin/python -m pip install -r requirements.txt
mkdir -p build

.venv/bin/python assemble.py \
  --module ../meta-core core \
  --module ../meta-basic modelingLanguages/basic \
  lock build/pilot.lock.json

.venv/bin/python assemble.py \
  --module ../meta-core core \
  --module ../meta-basic modelingLanguages/basic \
  assemble build/pilot.lock.json build/pilot
```

| Path | Contents |
| --- | --- |
| `tree/` | Turtle and SVG sources under `core/` and `modelingLanguages/basic/` for the site generator |
| `static/` | SVGs under their published paths, including `/core-vis/markers/` and both Basic icon sets |
| `inventory.json` | Module IDs, declarations, canonical route mappings and SHA-256 checksums for both trees |

Assembly verifies the lock, checks that the Turtle assets declare their namespaces, resolves Meta imports against the selected modules, and checks canonical route uniqueness and referenced icons. The lock contains only relative paths and checksums, so the same inputs can be assembled from another checkout. When reviewing an input change, create a new lock and compare inventories. Use a new target directory for each assembly so previous builds remain available for comparison.

## Declare a module

Each input checkout supplies `module.json`. Set `id` to the module ID and `requires` to the IDs of modules whose graphs are required. List Turtle assets under `assets` using `file` and `namespace` fields. List SVG directories under `staticAssets` using `directory` and `mount` fields. List supplemental inputs such as Handlebars templates under `files`. File and directory paths are relative to the checkout. Use the existing canonical Meta namespace IRIs and slash-delimited public SVG mount paths. SVG directories include nested glyphs.

An asset keeps the versions before its current one under `previousVersions`. Each entry has a `version` and a `file`, by convention `versions/<version>/<file name>` beside the current file. It adds a `namespace` only if that version declared another namespace. The file states the version in `owl:versionInfo`. Assembly publishes it at the asset's namespace followed by the version, `https://meta.linked.archi/core/0.7.0` for core 0.7.0, and keeps it out of the sources the site scripts scan, under `tree/.versions/`. The documentation compares an ontology with the version that its `owl:priorVersion` names, from the assembly, so that version must be a namespace, a version IRI or a kept version of the assembled modules: assembly fails otherwise. So a commit that raises a version keeps the file of the version before it, as published, and adds it to `previousVersions`. If `site/.site-root/_redirects` has a rule for that version's address, the rule goes: the address now serves the kept version, and `check-site.py` holds nginx to every rule in the file.

A module may state its own `version`, a string of letters, digits, `.`, `_` and `-`. Under `review` it may approve what [la-generate](https://github.com/linked-archi/la-generate) asks in a project review: `questions` lists the IRIs of the module's own questions, and `selects` lists the SHA-256 of the text of section queries (`arch:sectionQuery`) in the module's own deliverable templates. The site build reads neither field, and ignores any field it does not read. la-generate reads both in a module of an organization's own: see [*Release your own module*](https://linked-archi.github.io/la-generate/authoring/modules/) in its documentation. Meta's modules state neither.

An `id` starting with `meta-` and a namespace under `https://meta.linked.archi/` are Meta's. A module of an organization's own takes another id and namespaces of its own.

## Contributing

[AGENTS.md](AGENTS.md) holds the rules for working on the semantic assets and the site, for people and for coding agents: which repository holds what, the modelling and Turtle conventions, the steps to add an asset set, and validation. The files in [`contributing/`](contributing/) give the long form: the [data rule](contributing/sensitive-data.md), the [ontology](contributing/ontology-conventions.md) and [documentation](contributing/documentation-conventions.md) conventions, the [writing style](contributing/writing-style.md) and the [D2 diagram conventions](contributing/d2-diagram-conventions.md).

## Licence

The build, validation and deployment code in this repository is licensed under the [Apache License 2.0](LICENSE). An RDF file under `site/` that declares its own licence keeps it. An example under `site/examples/` that declares none is licensed under [CC BY 4.0](https://creativecommons.org/licenses/by/4.0/).
