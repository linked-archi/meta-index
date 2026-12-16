#!/usr/bin/env bash
# ─────────────────────────────────────────────────────────────────
# Generate sitemap.xml for the Linked.Archi site.
#
# Scans public/ for indexable pages and produces a sitemap with
# canonical URLs at meta.linked.archi. Three passes:
#
#   1. Directory index pages   — index.html / index-en.html
#                                (MkDocs doc articles, WIDOCO ontology docs)
#   2. Standalone HTML pages    — e.g. docs/demos/playground.html
#   3. Semantic resources       — ontology.ttl directories with no HTML page
#
# Pages are skipped when they carry <meta name="robots" content="noindex">,
# when any path component starts with "_" (internal/authoring pages), and for
# known non-content files (404.html, 50x.html, WIDOCO provenance pages, theme partials).
#
# Usage: .scripts/generate-sitemap.sh <public-dir>
# ─────────────────────────────────────────────────────────────────
set -euo pipefail

PUBLIC="${1:-.}"
PUBLIC="${PUBLIC%/}"
SITE="https://meta.linked.archi"
TODAY=$(date +%Y-%m-%d)
OUT="$PUBLIC/sitemap.xml"

SEEN_FILE=$(mktemp)
trap 'rm -f "$SEEN_FILE"' EXIT

cat > "$OUT" <<HEADER
<?xml version="1.0" encoding="UTF-8"?>
<urlset xmlns="http://www.sitemaps.org/schemas/sitemap/0.9">
  <url>
    <loc>${SITE}/</loc>
    <lastmod>${TODAY}</lastmod>
    <priority>1.0</priority>
  </url>
  <url>
    <loc>${SITE}/llms.txt</loc>
    <lastmod>${TODAY}</lastmod>
    <priority>0.4</priority>
  </url>
  <url>
    <loc>${SITE}/llms-full.txt</loc>
    <lastmod>${TODAY}</lastmod>
    <priority>0.3</priority>
  </url>
HEADER

# ── helpers ──────────────────────────────────────────────────────

# Pages that ask not to be indexed must stay out of the sitemap. WebVOWL
# visualisation pages ship <meta name="robots" content="noindex,nofollow">, and
# submitting those makes Search Console report "Submitted URL marked noindex".
is_noindex() {
    grep -qiE '<meta[^>]+name=["'\'']robots["'\''][^>]+noindex' "$1" 2>/dev/null
}

# Internal/authoring pages live under an underscore-prefixed component
# (e.g. docs/assets/diagrams/_palette/) and are not part of the public docs.
is_internal() {
    case "$1" in
        */_*) return 0 ;;
        _*)   return 0 ;;
        *)    return 1 ;;
    esac
}

# Priority by path depth: top-level 0.8, second level 0.6, deeper 0.5.
priority_for() {
    local path="$1" segments
    segments=$(printf '%s' "$path" | tr '/' '\n' | grep -c . || true)
    case "$segments" in
        1) echo "0.8" ;;
        2) echo "0.6" ;;
        *) echo "0.5" ;;
    esac
}

emit_url() {
    local path="$1" prio="$2"
    grep -qxF "$path" "$SEEN_FILE" 2>/dev/null && return 0
    echo "$path" >> "$SEEN_FILE"
    cat >> "$OUT" <<ENTRY
  <url>
    <loc>${SITE}${path}</loc>
    <lastmod>${TODAY}</lastmod>
    <priority>${prio}</priority>
  </url>
ENTRY
}

# ── pass 1: directory index pages ────────────────────────────────
# MkDocs writes one directory per article (use_directory_urls), WIDOCO writes
# index-en.html per ontology. Both become canonical directory URIs.
while read -r f; do
    path="${f#$PUBLIC}"
    path="${path%/index-en.html}"
    path="${path%/index.html}"
    [[ "$path" != /* ]] && path="/$path"

    # Root is already in the header
    [ "$path" = "/" ] && continue
    [ -z "$path" ] && continue

    [[ "$path" != */ ]] && path="$path/"

    is_internal "$path" && continue
    is_noindex "$f" && continue

    emit_url "$path" "$(priority_for "$path")"
done < <(find "$PUBLIC" \( -name 'index-en.html' -o -name 'index.html' \) -print | grep -v 'https:' | sort)

# ── pass 2: standalone HTML pages ────────────────────────────────
# Nav-linked pages that are not directory indexes — the interactive demos
# (playground.html, time-framework-demo.html, …). Without this pass they never
# reach the sitemap even though they are linked from the docs navigation.
while read -r f; do
    base=$(basename "$f")
    case "$base" in
        index.html|index-en.html) continue ;;   # pass 1
        404.html|50x.html)        continue ;;   # error pages
        provenance-en.html)       continue ;;   # WIDOCO provenance stub
    esac

    path="${f#$PUBLIC}"
    [[ "$path" != /* ]] && path="/$path"

    # MkDocs theme partials get copied into the build output; not pages.
    case "$path" in
        */overrides/*) continue ;;
    esac

    is_internal "$path" && continue
    is_noindex "$f" && continue

    emit_url "$path" "$(priority_for "$path")"
done < <(find "$PUBLIC" -name '*.html' -print | grep -v 'https:' | sort)

# ── pass 3: semantic resources without an HTML page ──────────────
while read -r f; do
    path="${f#$PUBLIC}"
    path="${path%/ontology.ttl}"
    [[ "$path" != /* ]] && path="/$path"
    [[ "$path" != */ ]] && path="$path/"

    is_internal "$path" && continue

    emit_url "$path" "0.5"
done < <(find "$PUBLIC" -name 'ontology.ttl' -print | grep -v 'https:' | sort)

echo "</urlset>" >> "$OUT"

# ── report ───────────────────────────────────────────────────────
total=$(grep -c '<url>' "$OUT")
docs=$(grep -c "<loc>${SITE}/docs/" "$OUT" || true)
echo "Sitemap: $OUT ($total URLs, $docs under /docs/)"

if [ ! -d "$PUBLIC/docs" ]; then
    echo "  ! WARNING: $PUBLIC/docs does not exist — no doc articles in sitemap."
    echo "    Run 'mkdocs build -f mkdocs.yml -d $PUBLIC/docs' before this script."
elif [ "$docs" -eq 0 ]; then
    echo "  ✗ ERROR: $PUBLIC/docs exists but produced 0 sitemap URLs." >&2
    exit 1
fi
