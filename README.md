# Linked.Archi Meta Index

Build [meta.linked.archi](https://meta.linked.archi/) from checksum-locked modules. The repository owns the MkDocs guide, validation, cross-family mappings, generated site configuration and nginx routes. The module repositories own their RDF, templates and notation assets.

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

For deployment, the server installs the approved GitHub Release and serves its `public/` with the [nginx resolver](site/.scripts/nginx-meta.conf); `/release.json` names the release it serves. See [pull deployment](ops/pull-deploy/README.md) for staging, release approval and rollback.

## Build a GitHub Actions artifact

Run the **Build site artifact** workflow with a JSON object mapping every module ID in `module-layout.json` to its full commit SHA. The workflow verifies the checkouts, runs the same build and uploads the site, the module commit list and the checksum lock. Production promotion is a separate operation.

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

## Licence

The build, validation and deployment code in this repository is licensed under the [Apache License 2.0](LICENSE). An RDF file under `site/` that declares its own licence keeps it.
