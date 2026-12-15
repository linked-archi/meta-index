#!/bin/bash
# ──────────────────────────────────────────────────────────────
# generate-docs.sh — the semantic asset documentation of meta.linked.archi
#
# Generates a page for every semantic asset, the index page with its SEO
# metadata, and the DCAT catalogue (catalog.ttl, catalog.jsonld), into
# .onto-docs/ at the repository root, then checks the catalogue against
# catalog-shapes.ttl.
#
# The generator is the Java source in src/ next to this script, compiled from
# this checkout whenever it changed — what CI publishes is the code in the
# commit, as for the validation tools. Java 25 and RDF4J come from
# rdf4j-env.sh; the generator's two other dependencies and WIDOCO (which it
# runs for OWL ontologies) are pinned below, downloaded once into
# .scripts/.lib/docgen/ (CI caches it) and checked on every run.
#
# Usage:
#   .scripts/docgen/generate-docs.sh                              # every asset
#   .scripts/docgen/generate-docs.sh modelingLanguages/archimate  # one suite
#   .scripts/docgen/generate-docs.sh core/core-onto.ttl           # one file
# ──────────────────────────────────────────────────────────────
set -euo pipefail

DOCGEN_DIR="$(cd "$(dirname "$0")" && pwd)"
SCRIPT_DIR="$(cd "$DOCGEN_DIR/.." && pwd)"
REPO_DIR="$(cd "$SCRIPT_DIR/.." && pwd)"
source "$SCRIPT_DIR/rdf4j-env.sh"

# name, URL, SHA-256.
DOCGEN_JARS=(
    "handlebars-4.4.0.jar https://repo1.maven.org/maven2/com/github/jknack/handlebars/4.4.0/handlebars-4.4.0.jar 1d4056a82677c75a2d65a33ceea8d99d9e95b2e93f30bcca4ef901c7e3831ee1"
    "snakeyaml-2.2.jar https://repo1.maven.org/maven2/org/yaml/snakeyaml/2.2/snakeyaml-2.2.jar 1467931448a0817696ae2805b7b8b20bfb082652bf9c4efaed528930dc49389b"
    "widoco-1.4.25.jar https://github.com/dgarijo/Widoco/releases/download/v1.4.25/widoco-1.4.25-jar-with-dependencies_JDK-17.jar be57a270fffb91e55810fa308717e704a44e2e7c027a3d68125a49da6c8b4e2b"
)
JAR_DIR="$SCRIPT_DIR/.lib/docgen"
CLASSES="$BUILD_DIR/docgen"
OUTPUT_DIR="$REPO_DIR/.onto-docs"
INDEX_CONFIG="$DOCGEN_DIR/docgen-index.yaml"
# The previous versions the assembly keeps (assemble.py) and where their pages go:
# apart from the others, so that the site's indexes leave them out.
VERSIONS="$REPO_DIR/.versions/versions.json"
VERSIONS_OUTPUT_DIR="$REPO_DIR/.onto-docs-versions"

# The path of a pinned jar, downloaded unless a copy with its SHA-256 is there.
docgen_jar() {
    local name="$1" url="$2" sum="$3"
    if [ ! -f "$JAR_DIR/$name" ] || [ "$(sha256 "$JAR_DIR/$name")" != "$sum" ]; then
        mkdir -p "$JAR_DIR"
        echo "Downloading $name ..." >&2
        curl -fsSL "$url" -o "$JAR_DIR/$name.part"
        if [ "$(sha256 "$JAR_DIR/$name.part")" != "$sum" ]; then
            rm -f "$JAR_DIR/$name.part"
            echo "ERROR: $name does not have the expected SHA-256." >&2
            exit 1
        fi
        mv "$JAR_DIR/$name.part" "$JAR_DIR/$name"
    fi
    echo "$JAR_DIR/$name"
}

# ── Dependencies ──────────────────────────────────────────────
download_sdk
CP="$(classpath)"
WIDOCO_JAR=""
PINNED=" "
for entry in "${DOCGEN_JARS[@]}"; do
    read -r name url sum <<< "$entry"
    jar="$(docgen_jar "$name" "$url" "$sum")"
    PINNED="$PINNED$name "
    case "$name" in
        widoco-*) WIDOCO_JAR="$jar" ;;
        *) CP="$CP:$jar" ;;
    esac
done
# Versions no longer pinned go, so the CI cache does not keep them.
for jar in "$JAR_DIR"/*.jar; do
    [[ "$PINNED" == *" $(basename "$jar") "* ]] || rm -f "$jar"
done

# ── Compile when the source changed ───────────────────────────
SOURCES=$(find "$DOCGEN_DIR/src/main/java" -name '*.java' | sort)
SOURCE_SUM=$(cat $SOURCES | cksum)
if [ ! -f "$CLASSES/.source-sum" ] || [ "$(cat "$CLASSES/.source-sum")" != "$SOURCE_SUM" ]; then
    echo "Compiling the documentation generator ..."
    rm -rf "$CLASSES"
    mkdir -p "$CLASSES"
    javac -cp "$CP" -d "$CLASSES" $SOURCES
    echo "$SOURCE_SUM" > "$CLASSES/.source-sum"
fi

# ── Input ─────────────────────────────────────────────────────
# An argument is a path relative to the repository root (or absolute).
if [ -n "${1:-}" ]; then
    if [[ "$1" = /* ]]; then INPUT="$1"; else INPUT="$REPO_DIR/$1"; fi
else
    INPUT="$REPO_DIR"
fi

echo "Input:  $INPUT"
echo "Output: $OUTPUT_DIR"
echo ""

rm -rf "$OUTPUT_DIR" "$VERSIONS_OUTPUT_DIR"
VERSION_ARGS=()
if [ -f "$VERSIONS" ]; then
    VERSION_ARGS=(--versions "$VERSIONS" --versions-output "$VERSIONS_OUTPUT_DIR")
fi

# For the whole repository, stage the asset directories only, without their
# .reference/ folders, so nothing else reaches the generator or WIDOCO.
if [ "$INPUT" = "$REPO_DIR" ]; then
    STAGING=$(mktemp -d)
    trap 'rm -rf "$STAGING"' EXIT
    for dir in core extensions modelingLanguages frameworks examples standards crossmappings; do
        if [ -d "$REPO_DIR/$dir" ]; then
            if command -v rsync >/dev/null 2>&1; then
                rsync -a --exclude='.reference' "$REPO_DIR/$dir" "$STAGING/"
            else
                cp -a "$REPO_DIR/$dir" "$STAGING/"
                find "$STAGING/$dir" -name '.reference' -type d -exec rm -rf {} + 2>/dev/null || true
            fi
        fi
    done
    INPUT="$STAGING"
    echo "(Staged the asset directories, without .reference/)"
    echo ""
fi

# ── Generate ──────────────────────────────────────────────────
# The templates are read from src/main/resources on the class path, so a
# template change needs no compile.
java $RDF4J_LOGGING \
    -Dwidoco.jar="$WIDOCO_JAR" \
    -cp "$CLASSES:$DOCGEN_DIR/src/main/resources:$CP" \
    archi.docgen.DocGenerator \
    --input "$INPUT" \
    --output "$OUTPUT_DIR" \
    --index "$INDEX_CONFIG" \
    ${VERSION_ARGS[@]+"${VERSION_ARGS[@]}"}

# ── Check the catalogue ───────────────────────────────────────
# catalog-shapes.ttl states what catalog.ttl must hold, so a generator change
# that breaks the catalogue fails here, and the pages job with it.
echo ""
"$SCRIPT_DIR/validate.sh" --shacl "$OUTPUT_DIR/catalog.ttl" "$DOCGEN_DIR/catalog-shapes.ttl"

echo ""
echo "Done. Open .onto-docs/index.html to browse."
