# .site-assets — Interactive Demo Source Files

Source files for interactive demos that get staged into `doc/demos/` during build and serve. The `doc/demos/` directory is gitignored — these files are the canonical sources.

## Files

| File | Staged as | Purpose |
|------|-----------|---------|
| `sparql-playground.html` | `doc/demos/sparql-playground.html` | Browser-based SPARQL playground for querying semantic assets |
| `comunica-bundle.js` | `doc/demos/comunica-bundle.js` | Pre-built Comunica SPARQL engine (ESM, ~2.3MB) |
| `comunica-entry.js` | — | Entry point for the esbuild bundling step |
| `build-comunica-bundle.sh` | — | Build script (lives in `.scripts/`) |
| `webmcp/tools.js` | `public/webmcp/tools.js` | WebMCP tools for AI agents in the browser, added to every page by `.scripts/build-webmcp.py` rather than staged into `doc/demos/` (see `.scripts/README.md`) |

## How staging works

The site build copies these files into `doc/demos/` in its scratch source tree before running MkDocs. The served URL is:

```
https://meta.linked.archi/docs/demos/sparql-playground.html
```

Locally:

```
http://127.0.0.1:8000/docs/demos/sparql-playground.html
```

## Building the Comunica bundle

`comunica-bundle.js` contains [Comunica](https://comunica.dev), Copyright © 2017–now Ruben Taelman, Joachim Van Herwegen, Comunica Association and Ghent University – imec, Belgium, under the [MIT License](https://github.com/comunica/comunica/blob/master/LICENSE.txt). The libraries it bundles keep their own licences.

The bundle is committed to the repo (~2.3MB). Rebuild only when upgrading Comunica:

```bash
# Prerequisites: Node.js 18+, npm
.scripts/build-comunica-bundle.sh
```

This:
1. Installs `@comunica/query-sparql` into `.site-assets/node_modules/` (gitignored)
2. Bundles it with esbuild into a single ESM file: `comunica-bundle.js` (committed)
3. The bundle exposes `window.ComunicaQueryEngine` after import

To upgrade Comunica:

```bash
cd .site-assets
rm -rf node_modules
npm install --no-save @comunica/query-sparql@latest
npx --yes esbuild comunica-entry.js --bundle --format=esm --platform=browser --target=es2020 --outfile=comunica-bundle.js --minify
# Then commit comunica-bundle.js
```

## How the SPARQL Playground works

The playground is fully dynamic — the only hardcoded data is the metamodel TTL URL per modeling language. Everything else is derived at runtime:

1. User selects a language → playground fetches the metamodel TTL
2. A bootstrap SPARQL query extracts `arch:modelConcepts`, `arch:conceptClassification`, `arch:notationSet` from the manifest
3. Those IRIs are converted to fetchable `/ontology.ttl` URLs
4. Core (`/core/ontology.ttl`) and core-vis (`/core-vis/ontology.ttl`) are always included
5. Comunica loads all sources and executes the user's query
6. The reference panel queries the loaded data for concrete elements and relationships

This means: when you add an element type to an ontology or update a metamodel, the playground reflects it automatically — no HTML changes needed.

URL parameters for deep-linking:
- `?q=<base64>` — pre-load a query (base64-encoded)
- `?lang=archimate3.2` — pre-select a modeling language
- `?autorun=true` — execute the query on page load

## Adding to CI

The staging step copies the pre-built files:

```yaml
- cp .site-assets/sparql-playground.html doc/demos/sparql-playground.html
- cp .site-assets/comunica-bundle.js doc/demos/comunica-bundle.js
```

The bundle is committed to the repo so CI doesn't need Node.js. Rebuild locally with `.scripts/build-comunica-bundle.sh` only when upgrading Comunica.
