#!/usr/bin/env bash
set -euo pipefail

build_directory=$1
python=${2:-python3}
public="$build_directory/public"
cd "$build_directory/tree"

# MkDocs consumes these demos at paths relative to its documentation tree.
mkdir -p doc/demos
cp frameworks/TIME/examples/time-framework-d3-demo.html doc/demos/time-framework-demo.html
cp frameworks/TIME/examples/time-framework-example-data.jsonld doc/demos/
cp .playground/playground.html doc/demos/playground.html
cp .playground/index.html doc/demos/playground-ttl.html
cp .site-assets/sparql-playground.html .site-assets/comunica-bundle.js doc/demos/
cp -R examples/acme-corp doc/demos/

mkdir "$public"
"$python" -m mkdocs build -f mkdocs.yml -d "$public/docs"
bash .scripts/docgen/generate-docs.sh
cp -R .onto-docs/. "$public/"
# The generator writes the pages of an example whose namespace is not on this site
# (https://example.com/…) under a folder named "https:". Nothing links to it, and GitHub
# artifacts refuse a colon in a path.
rm -rf "$public/https:"
cp -R .site-root/. "$public/"
# The templates are what generate-llms-txt.sh reads, not pages of the site.
rm -f "$public"/*.tmpl
cp .site-assets/favicon.svg "$public/favicon.svg"

# Add index metadata and canonical URLs after the asset pages are in place.
"$python" - "$public" <<'PY'
from pathlib import Path
import sys

public = Path(sys.argv[1])
index = public / 'index.html'
seo = (public / '_seo-head.html').read_text(encoding='utf-8')
index.write_text(index.read_text(encoding='utf-8').replace('</head>', '</head>\n' + seo, 1), encoding='utf-8')
for page in public.rglob('index-en.html'):
    route = page.parent.relative_to(public).as_posix()
    canonical = f'<link rel="canonical" href="https://meta.linked.archi/{route}">'
    page.write_text(page.read_text(encoding='utf-8').replace('</head>', canonical + '</head>', 1), encoding='utf-8')
PY

bash .scripts/inject-jsonld.sh "$public/"
bash .scripts/generate-sitemap.sh "$public/"
bash .scripts/generate-llms-txt.sh "$public/"
bash .scripts/copy-ttl-sources.sh "$public/"
cp -R "$build_directory/static/." "$public/"
"$python" .scripts/build-webmcp.py "$public/"

# The kept previous versions come last, at their own addresses, so that the sitemap,
# llms.txt and the WebMCP index list only the current ones. None may replace a file.
if [ -d .onto-docs-versions ]; then
    (cd .onto-docs-versions && find . -type f) | while IFS= read -r file; do
        if [ -e "$public/$file" ]; then
            printf 'A kept version would replace %s\n' "${file#./}" >&2
            exit 1
        fi
    done
    cp -R .onto-docs-versions/. "$public/"
fi

for relative in index.html docs/index.html core/index-en.html core/0.7.0/index-en.html \
    core/0.7.0/ontology.ttl catalog.ttl catalog.jsonld \
    favicon.svg _redirects sitemap.xml llms.txt llms-full.txt docs/demos/time-framework-demo.html \
    webmcp/index.json webmcp/tools.js; do
    test -s "$public/$relative" || { printf 'Missing site output %s\n' "$relative" >&2; exit 1; }
done
grep -q '/webmcp/tools.js?v=' "$public/index.html"
grep -q '/webmcp/tools.js?v=' "$public/docs/index.html"
