#!/usr/bin/env bash
# ─────────────────────────────────────────────────────────────────
# Build a self-contained Comunica SPARQL browser bundle.
#
# Produces .site-assets/comunica-bundle.js — a single ESM file that
# exposes window.ComunicaQueryEngine after import.
#
# Prerequisites: Node.js 18+, npm
# ─────────────────────────────────────────────────────────────────
set -euo pipefail

SCRIPT_DIR="$(cd "$(dirname "$0")" && pwd)"
ROOT_DIR="$(cd "$SCRIPT_DIR/.." && pwd)"
ASSETS_DIR="$ROOT_DIR/.site-assets"

cd "$ASSETS_DIR"

# Install dependencies if needed
if [ ! -d "node_modules/@comunica" ]; then
    echo "Installing @comunica/query-sparql…"
    npm install --no-save @comunica/query-sparql
fi

# Bundle
echo "Bundling Comunica for browser…"
npx --yes esbuild comunica-entry.js \
    --bundle \
    --format=esm \
    --platform=browser \
    --target=es2020 \
    --outfile=comunica-bundle.js \
    --minify

echo "✓ Built: .site-assets/comunica-bundle.js ($(du -h comunica-bundle.js | cut -f1))"
