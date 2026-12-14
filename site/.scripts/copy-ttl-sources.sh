#!/usr/bin/env bash
# ─────────────────────────────────────────────────────────────────
# Copy .ttl source files into the public/ site tree for RDF
# content negotiation. nginx serves these when a client sends
# Accept: text/turtle (or similar RDF media types).
#
# Output path is derived from vann:preferredNamespaceUri in each file:
#   https://meta.linked.archi/archimate3/onto# → public/archimate3/onto/ontology.ttl
#   https://meta.linked.archi/core#            → public/core/ontology.ttl
#
# Files without a preferredNamespaceUri are skipped.
# Files in a hidden top-level directory (.reference/, .generated/, .onto-docs/ …) are excluded, every one:
# a checkout's ignored build output there (.out/, .pub/) declares the same namespaces as the sources and,
# copied after them, replaced them: the kernel's `npm run sync-assets -- --meta` took core 0.3.2's ontology.
#
# Usage: .scripts/copy-ttl-sources.sh <public-dir>
# ─────────────────────────────────────────────────────────────────
set -euo pipefail

SCRIPT_DIR="$(cd "$(dirname "$0")" && pwd)"
REPO_ROOT="$(cd "$SCRIPT_DIR/.." && pwd)"
PUBLIC="${1:-$REPO_ROOT/public}"
SITE_BASE="https://meta.linked.archi/"
COUNT=0
SKIPPED=0

echo "Copying .ttl sources into $PUBLIC/ ..."
echo "  (deriving output paths from vann:preferredNamespaceUri)"
echo ""

# Scan all .ttl files in the repo (excluding non-asset directories)
find "$REPO_ROOT" \
    -path "$REPO_ROOT/.*" -prune -o \
    -path "$REPO_ROOT/site" -prune -o \
    -path "$REPO_ROOT/public" -prune -o \
    -path "$REPO_ROOT/node_modules" -prune -o \
    -path "$REPO_ROOT/ext" -prune -o \
    -name '*.ttl' -print \
| sort | while IFS= read -r ttl_file; do

    # Extract preferredNamespaceUri (primary method)
    ns_uri=$(grep -m1 "preferredNamespaceUri" "$ttl_file" 2>/dev/null \
        | sed -E 's/.*"([^"]+)".*/\1/' \
        | sed 's/^[[:space:]]*//' \
        | sed 's/[[:space:]]*$//') || true

    # Fallback: try @prefix : <...> or @base <...>
    if [ -z "$ns_uri" ]; then
        ns_uri=$(grep -m1 '^@prefix :' "$ttl_file" 2>/dev/null \
            | sed -E 's/.*<([^>]+)>.*/\1/' \
            | sed 's/^[[:space:]]*//' \
            | sed 's/[[:space:]]*$//') || true
    fi
    if [ -z "$ns_uri" ]; then
        ns_uri=$(grep -m1 '^@base' "$ttl_file" 2>/dev/null \
            | sed -E 's/.*<([^>]+)>.*/\1/' \
            | sed 's/^[[:space:]]*//' \
            | sed 's/[[:space:]]*$//') || true
    fi

    # Skip files without any namespace declaration
    if [ -z "$ns_uri" ]; then
        continue
    fi

    # Skip if namespace doesn't start with our site base
    if [[ "$ns_uri" != ${SITE_BASE}* ]]; then
        SKIPPED=$((SKIPPED + 1))
        continue
    fi

    # Derive output path: strip site base and trailing #
    out_path="${ns_uri#$SITE_BASE}"
    out_path="${out_path%#}"
    out_path="${out_path%/}"

    # Skip empty paths
    [ -z "$out_path" ] && continue

    # Copy to output
    mkdir -p "$PUBLIC/$out_path"
    cp "$ttl_file" "$PUBLIC/$out_path/ontology.ttl"
    echo "  $out_path/ontology.ttl ← $(echo "$ttl_file" | sed "s|$REPO_ROOT/||")"
    COUNT=$((COUNT + 1))

done

echo ""
# Count from actual output (subshell variables don't propagate)
copied=$(find "$PUBLIC" -name 'ontology.ttl' | wc -l | tr -d ' ')
echo "Done: $copied ontology.ttl files deployed."

# ─────────────────────────────────────────────────────────────────
# Copy example models as downloadable .ttl files
# These are instance data (not ontologies) — deployed as raw files
# at public/examples/{name}/{filename}.ttl
# ─────────────────────────────────────────────────────────────────
echo ""
echo "Copying example models..."
EXAMPLES_DIR="$REPO_ROOT/examples"
EXAMPLES_COUNT=0

if [ -d "$EXAMPLES_DIR" ]; then
    find "$EXAMPLES_DIR" -name '*.ttl' -not -path '*/.reference/*' | sort | while IFS= read -r model_file; do
        # Derive relative path from examples/
        rel_path="${model_file#$EXAMPLES_DIR/}"
        out_dir="$PUBLIC/examples/$(dirname "$rel_path")"
        mkdir -p "$out_dir"
        cp "$model_file" "$out_dir/$(basename "$model_file")"
        echo "  examples/$rel_path"
    done
    model_count=$(find "$PUBLIC/examples" -name '*.ttl' 2>/dev/null | wc -l | tr -d ' ')
    echo ""
    echo "Done: $model_count example model files deployed to public/examples/."
fi
