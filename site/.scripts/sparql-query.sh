#!/usr/bin/env bash
# ─────────────────────────────────────────────────────────────────
# Linked.Archi SPARQL Query Runner
#
# Executes a SPARQL SELECT query against one or more Turtle files
# using Eclipse RDF4J (in-memory). Reuses the same SDK as validate.sh.
#
# Prerequisites: Java 25+ | RDF4J SDK auto-downloaded on first run.
#
# Usage:
#   ./sparql-query.sh <query.rq> <data1.ttl> [data2.ttl ...]
#   ./sparql-query.sh --inline "<sparql>" <data1.ttl> [...]
#   ./sparql-query.sh --preset palette-groups archimate3.2
#   ./sparql-query.sh --preset elements archimate3.2
#   ./sparql-query.sh --preset relationships archimate3.2
#   ./sparql-query.sh --preset notation archimate3.2
#   ./sparql-query.sh --query .scripts/queries/palette-groups.rq archimate3.2
#
# Presets and --query load the correct files from the metamodel automatically.
#
# Output: TSV (tab-separated) to stdout. Pipe to column -t for display.
#
# Examples:
#   ./sparql-query.sh --preset palette-groups archimate3.2 | column -ts $'\t'
#   ./sparql-query.sh --query .scripts/queries/notation.rq edgy
#   ./sparql-query.sh --query .scripts/queries/bootstrap-metamodel.rq c4
#   ./sparql-query.sh my-query.rq core/core-onto.ttl modelingLanguages/archimate/3.2/*.ttl
#   ./sparql-query.sh --inline "SELECT * WHERE { ?s ?p ?o } LIMIT 10" core/core-onto.ttl
# ─────────────────────────────────────────────────────────────────

set -euo pipefail

SCRIPT_DIR="$(cd "$(dirname "$0")" && pwd)"
REPO_ROOT="$(cd "$SCRIPT_DIR/.." && pwd)"
# RDF4J version, Java, SDK download and classpath: shared with validate.sh.
source "$SCRIPT_DIR/rdf4j-env.sh"

compile_tool() {
    local builddir="$BUILD_DIR"
    mkdir -p "$builddir"
    local src="$SCRIPT_DIR/SparqlQuery.java"
    if [ ! -f "$builddir/SparqlQuery.class" ] || [ "$src" -nt "$builddir/SparqlQuery.class" ]; then
        echo "Compiling SparqlQuery.java ..." >&2
        javac -cp "$(classpath)" -d "$builddir" "$src"
    fi
}

# ── Presets ──────────────────────────────────────────────────────

resolve_preset_files() {
    local preset="$1"
    local lang="$2"
    local lang_dir=""

    case "$lang" in
        archimate3.2|archimate3|am3)
            lang_dir="$REPO_ROOT/modelingLanguages/archimate/3.2" ;;
        archimate4.0|archimate4|am4)
            lang_dir="$REPO_ROOT/modelingLanguages/archimate/4.0" ;;
        c4)
            lang_dir="$REPO_ROOT/modelingLanguages/c4" ;;
        edgy)
            lang_dir="$REPO_ROOT/modelingLanguages/edgy" ;;
        uml)
            lang_dir="$REPO_ROOT/modelingLanguages/uml" ;;
        backstage)
            lang_dir="$REPO_ROOT/modelingLanguages/backstage" ;;
        leanix)
            lang_dir="$REPO_ROOT/modelingLanguages/leanIX" ;;
        bpmn)
            lang_dir="$REPO_ROOT/modelingLanguages/bpmn" ;;
        bpmn-lite)
            lang_dir="$REPO_ROOT/modelingLanguages/bpmn-lite" ;;
        *)
            echo "Unknown language: $lang" >&2
            echo "Available: archimate3.2, archimate4.0, c4, edgy, uml, backstage, leanix, bpmn, bpmn-lite" >&2
            exit 2 ;;
    esac

    # Always include core
    local files=("$REPO_ROOT/core/core-onto.ttl" "$REPO_ROOT/core/core-vis-onto.ttl")

    case "$preset" in
        elements|palette-groups|notation)
            # Load all .ttl files from the language directory
            for f in "$lang_dir"/*.ttl; do
                [ -f "$f" ] && files+=("$f")
            done ;;
        relationships)
            for f in "$lang_dir"/*-onto.ttl; do
                [ -f "$f" ] && files+=("$f")
            done ;;
        *)
            echo "Unknown preset: $preset" >&2
            echo "Available: elements, relationships, palette-groups, notation" >&2
            exit 2 ;;
    esac

    printf '%s\n' "${files[@]}"
}

preset_query() {
    local preset="$1"
    case "$preset" in
        elements)
            cat <<'SPARQL'
PREFIX arch: <https://meta.linked.archi/core#>
PREFIX rdfs: <http://www.w3.org/2000/01/rdf-schema#>
PREFIX skos: <http://www.w3.org/2004/02/skos/core#>
SELECT ?class ?label ?definition WHERE {
    ?class rdfs:subClassOf+ arch:Element ;
           skos:prefLabel ?label .
    FILTER NOT EXISTS { ?class arch:isAbstractClass true }
    OPTIONAL { ?class skos:definition ?definition }
    FILTER(lang(?label) = "en" || lang(?label) = "")
}
ORDER BY ?label
SPARQL
            ;;
        relationships)
            cat <<'SPARQL'
PREFIX arch: <https://meta.linked.archi/core#>
PREFIX rdfs: <http://www.w3.org/2000/01/rdf-schema#>
PREFIX skos: <http://www.w3.org/2004/02/skos/core#>
SELECT ?class ?label ?predicate ?sourceDomain ?targetRange WHERE {
    ?class rdfs:subClassOf arch:QualifiedRelationship ;
           skos:prefLabel ?label ;
           arch:unqualifiedForm ?predicate .
    OPTIONAL { ?predicate arch:domainIncludes ?sourceDomain }
    OPTIONAL { ?predicate arch:rangeIncludes ?targetRange }
    FILTER(lang(?label) = "en" || lang(?label) = "")
}
ORDER BY ?label
SPARQL
            ;;
        palette-groups)
            cat <<'SPARQL'
PREFIX arch: <https://meta.linked.archi/core#>
PREFIX owl:  <http://www.w3.org/2002/07/owl#>
PREFIX skos: <http://www.w3.org/2004/02/skos/core#>
SELECT ?group ?groupLabel ?class ?classLabel WHERE {
    ?group a skos:Concept ;
           skos:narrower ?class ;
           skos:prefLabel ?groupLabel .
    ?class a owl:Class ;
           skos:prefLabel ?classLabel .
    FILTER NOT EXISTS { ?class arch:isAbstractClass true }
    FILTER(lang(?groupLabel) = "en" || lang(?groupLabel) = "")
    FILTER(lang(?classLabel) = "en" || lang(?classLabel) = "")
}
ORDER BY ?groupLabel ?classLabel
SPARQL
            ;;
        notation)
            cat <<'SPARQL'
PREFIX arch:     <https://meta.linked.archi/core#>
PREFIX arch-vis: <https://meta.linked.archi/core-vis#>
PREFIX skos:     <http://www.w3.org/2004/02/skos/core#>
SELECT ?class ?label ?shape ?fillColor ?lineColor ?iconSymbol ?renderingMode ?width ?height WHERE {
    ?vn a arch-vis:VisualNotation ;
        arch-vis:notationFor ?class ;
        arch-vis:defaultStyle ?style .
    ?class skos:prefLabel ?label .
    ?style arch-vis:shapeType ?shape ;
           arch-vis:fillColor ?fillColor .
    OPTIONAL { ?style arch-vis:lineColor ?lineColor }
    OPTIONAL { ?style arch-vis:iconSymbol ?iconSymbol }
    OPTIONAL { ?style arch-vis:renderingMode ?renderingMode }
    OPTIONAL { ?style arch-vis:defaultWidth ?width }
    OPTIONAL { ?style arch-vis:defaultHeight ?height }
    FILTER(lang(?label) = "en" || lang(?label) = "")
}
ORDER BY ?label
SPARQL
            ;;
    esac
}

# ── Main ─────────────────────────────────────────────────────────

if [ "${1:-}" = "--help" ] || [ "${1:-}" = "-h" ] || [ $# -eq 0 ]; then
    sed -n '2,/^[^#]/{ /^#/s/^# \?//p }' "$0"
    exit 0
fi

download_sdk
compile_tool

builddir="$BUILD_DIR"

if [ "$1" = "--preset" ]; then
    [ $# -lt 3 ] && { echo "Usage: $0 --preset <preset> <language>" >&2; exit 2; }
    preset="$2"
    lang="$3"
    query=$(preset_query "$preset")
    data_files=()
    while IFS= read -r f; do data_files+=("$f"); done < <(resolve_preset_files "$preset" "$lang")    # bash 3 (macOS) has no mapfile
    java -cp "$(classpath):$builddir" \
        "$RDF4J_LOGGING" \
        SparqlQuery --inline "$query" "${data_files[@]}"
elif [ "$1" = "--query" ]; then
    [ $# -lt 3 ] && { echo "Usage: $0 --query <file.rq> <language>" >&2; exit 2; }
    query_file="$2"
    lang="$3"
    [ ! -f "$query_file" ] && { echo "File not found: $query_file" >&2; exit 1; }
    data_files=()
    while IFS= read -r f; do data_files+=("$f"); done < <(resolve_preset_files "elements" "$lang")    # bash 3 (macOS) has no mapfile
    java -cp "$(classpath):$builddir" \
        "$RDF4J_LOGGING" \
        SparqlQuery "$query_file" "${data_files[@]}"
elif [ "$1" = "--inline" ]; then
    shift
    java -cp "$(classpath):$builddir" \
        "$RDF4J_LOGGING" \
        SparqlQuery --inline "$@"
else
    java -cp "$(classpath):$builddir" \
        "$RDF4J_LOGGING" \
        SparqlQuery "$@"
fi
