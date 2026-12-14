#!/usr/bin/env bash
# ─────────────────────────────────────────────────────────────────
# Copy SVG icon assets into the public/ site tree so that icon URIs
# referenced in notation files are dereferenceable.
#
# Mapping:
#   core/icons/markers/                        → public/core-vis/markers/
#   modelingLanguages/archimate/4.0/icons/     → public/archimate4/icons/
#   modelingLanguages/archimate/3.2/icons/     → public/archimate3/icons/
#   modelingLanguages/c4/icons/                → public/c4/icons/
#   modelingLanguages/edgy/icons/              → public/edgy/icons/
#   modelingLanguages/edgy/notation-v1/icons/  → public/edgy/notation-v1/icons/
#   modelingLanguages/basic/icons/             → public/basic/icons/
#   modelingLanguages/basic/notation-bubble/icons/  → public/basic/notation-bubble/icons/
#   modelingLanguages/leanIX/icons/            → public/leanix/icons/
#   modelingLanguages/bpmn/icons/              → public/bpmn/icons/
#   modelingLanguages/bpmn-lite/icons/         → public/bpmn-lite/icons/
#   modelingLanguages/uml/icons/               → public/uml/icons/
#   modelingLanguages/backstage/icons/         → public/backstage/icons/
#
# Usage: .scripts/copy-icon-assets.sh <public-dir>
# ─────────────────────────────────────────────────────────────────
set -euo pipefail

SCRIPT_DIR="$(cd "$(dirname "$0")" && pwd)"
REPO_ROOT="$(cd "$SCRIPT_DIR/.." && pwd)"
PUBLIC="${1:-$REPO_ROOT/public}"

echo "Copying icon assets into $PUBLIC/ ..."

# Core markers (shared across all languages)
if [ -d "$REPO_ROOT/core/icons/markers" ]; then
    mkdir -p "$PUBLIC/core-vis/markers"
    cp -r "$REPO_ROOT/core/icons/markers/"*.svg "$PUBLIC/core-vis/markers/" 2>/dev/null || true
    echo "  ✓ core/icons/markers/ → public/core-vis/markers/"
fi

# ArchiMate 4.0
if [ -d "$REPO_ROOT/modelingLanguages/archimate/4.0/icons" ]; then
    mkdir -p "$PUBLIC/archimate4/icons"
    cp -r "$REPO_ROOT/modelingLanguages/archimate/4.0/icons/"*.svg "$PUBLIC/archimate4/icons/" 2>/dev/null || true
    if [ -d "$REPO_ROOT/modelingLanguages/archimate/4.0/icons/glyphs" ]; then
        mkdir -p "$PUBLIC/archimate4/icons/glyphs"
        cp -r "$REPO_ROOT/modelingLanguages/archimate/4.0/icons/glyphs/"*.svg "$PUBLIC/archimate4/icons/glyphs/" 2>/dev/null || true
    fi
    echo "  ✓ archimate/4.0/icons/ → public/archimate4/icons/"
fi

# ArchiMate 3.2
if [ -d "$REPO_ROOT/modelingLanguages/archimate/3.2/icons" ]; then
    mkdir -p "$PUBLIC/archimate3/icons"
    cp -r "$REPO_ROOT/modelingLanguages/archimate/3.2/icons/"*.svg "$PUBLIC/archimate3/icons/" 2>/dev/null || true
    if [ -d "$REPO_ROOT/modelingLanguages/archimate/3.2/icons/glyphs" ]; then
        mkdir -p "$PUBLIC/archimate3/icons/glyphs"
        cp -r "$REPO_ROOT/modelingLanguages/archimate/3.2/icons/glyphs/"*.svg "$PUBLIC/archimate3/icons/glyphs/" 2>/dev/null || true
    fi
    echo "  ✓ archimate/3.2/icons/ → public/archimate3/icons/"
fi

# C4
if [ -d "$REPO_ROOT/modelingLanguages/c4/icons" ]; then
    mkdir -p "$PUBLIC/c4/icons"
    cp -r "$REPO_ROOT/modelingLanguages/c4/icons/"*.svg "$PUBLIC/c4/icons/" 2>/dev/null || true
    if [ -d "$REPO_ROOT/modelingLanguages/c4/icons/glyphs" ]; then
        mkdir -p "$PUBLIC/c4/icons/glyphs"
        cp -r "$REPO_ROOT/modelingLanguages/c4/icons/glyphs/"*.svg "$PUBLIC/c4/icons/glyphs/" 2>/dev/null || true
    fi
    echo "  ✓ c4/icons/ → public/c4/icons/"
fi

# EDGY (current notation)
if [ -d "$REPO_ROOT/modelingLanguages/edgy/icons" ]; then
    mkdir -p "$PUBLIC/edgy/icons"
    cp -r "$REPO_ROOT/modelingLanguages/edgy/icons/"*.svg "$PUBLIC/edgy/icons/" 2>/dev/null || true
    if [ -d "$REPO_ROOT/modelingLanguages/edgy/icons/glyphs" ]; then
        mkdir -p "$PUBLIC/edgy/icons/glyphs"
        cp -r "$REPO_ROOT/modelingLanguages/edgy/icons/glyphs/"*.svg "$PUBLIC/edgy/icons/glyphs/" 2>/dev/null || true
    fi
    echo "  ✓ edgy/icons/ → public/edgy/icons/"
fi

# EDGY notation-v1
if [ -d "$REPO_ROOT/modelingLanguages/edgy/notation-v1/icons" ]; then
    mkdir -p "$PUBLIC/edgy/notation-v1/icons"
    cp -r "$REPO_ROOT/modelingLanguages/edgy/notation-v1/icons/"*.svg "$PUBLIC/edgy/notation-v1/icons/" 2>/dev/null || true
    if [ -d "$REPO_ROOT/modelingLanguages/edgy/notation-v1/icons/glyphs" ]; then
        mkdir -p "$PUBLIC/edgy/notation-v1/icons/glyphs"
        cp -r "$REPO_ROOT/modelingLanguages/edgy/notation-v1/icons/glyphs/"*.svg "$PUBLIC/edgy/notation-v1/icons/glyphs/" 2>/dev/null || true
    fi
    echo "  ✓ edgy/notation-v1/icons/ → public/edgy/notation-v1/icons/"
fi

# Basic (generic fallback notation — default rectangle set)
if [ -d "$REPO_ROOT/modelingLanguages/basic/icons" ]; then
    mkdir -p "$PUBLIC/basic/icons"
    cp -r "$REPO_ROOT/modelingLanguages/basic/icons/"*.svg "$PUBLIC/basic/icons/" 2>/dev/null || true
    if [ -d "$REPO_ROOT/modelingLanguages/basic/icons/glyphs" ]; then
        mkdir -p "$PUBLIC/basic/icons/glyphs"
        cp -r "$REPO_ROOT/modelingLanguages/basic/icons/glyphs/"*.svg "$PUBLIC/basic/icons/glyphs/" 2>/dev/null || true
    fi
    echo "  ✓ basic/icons/ → public/basic/icons/"
fi

# Basic notation-bubble
if [ -d "$REPO_ROOT/modelingLanguages/basic/notation-bubble/icons" ]; then
    mkdir -p "$PUBLIC/basic/notation-bubble/icons"
    cp -r "$REPO_ROOT/modelingLanguages/basic/notation-bubble/icons/"*.svg "$PUBLIC/basic/notation-bubble/icons/" 2>/dev/null || true
    if [ -d "$REPO_ROOT/modelingLanguages/basic/notation-bubble/icons/glyphs" ]; then
        mkdir -p "$PUBLIC/basic/notation-bubble/icons/glyphs"
        cp -r "$REPO_ROOT/modelingLanguages/basic/notation-bubble/icons/glyphs/"*.svg "$PUBLIC/basic/notation-bubble/icons/glyphs/" 2>/dev/null || true
    fi
    echo "  ✓ basic/notation-bubble/icons/ → public/basic/notation-bubble/icons/"
fi

# Badge glyphs of the notations that have no icon set of their own (icons/glyphs/ only)
copy_glyphs() {
    local src="$REPO_ROOT/$1/icons/glyphs" dest="$PUBLIC/$2/icons/glyphs"
    if [ -d "$src" ]; then
        mkdir -p "$dest"
        cp "$src/"*.svg "$dest/" 2>/dev/null || true
        echo "  ✓ $1/icons/glyphs/ → public/$2/icons/glyphs/"
    fi
}
copy_glyphs modelingLanguages/leanIX    leanix
copy_glyphs modelingLanguages/bpmn      bpmn
copy_glyphs modelingLanguages/bpmn-lite bpmn-lite
copy_glyphs modelingLanguages/uml       uml
copy_glyphs modelingLanguages/backstage backstage

echo "  ✓ Icon assets copied"
