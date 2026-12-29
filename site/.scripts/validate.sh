#!/usr/bin/env bash
# ─────────────────────────────────────────────────────────────────
# Linked.Archi Ontology Validation Script
#
# Uses Eclipse RDF4J (version in rdf4j-env.sh) for Turtle syntax, SHACL validation and running
# the derivation rules.
# Designed for both local development and CI/CD pipelines.
#
# Prerequisites: Java 25+; Python 3 for --strength, --crossmappings and --ci (standard library only);
# for --crossmapping-queries and --ci also pyoxigraph (requirements.txt), in the Python that PYTHON
# names, else python3.
# RDF4J SDK auto-downloaded on first run.
#
# Usage:
#   ./validate.sh                              # syntax-check all .ttl
#   ./validate.sh --syntax <file.ttl>          # syntax-check one file
#   ./validate.sh --shacl archimate            # SHACL validate preset
#   ./validate.sh --shacl all                  # SHACL validate all presets
#   ./validate.sh --shacl <data> <shapes...>   # SHACL validate custom
#   ./validate.sh --registration               # docgen-index.yaml vs. the sources
#   ./validate.sh --references                 # every referenced IRI is declared
#   ./validate.sh --crossmappings              # mapping documents follow the rules, manifests list them
#   ./validate.sh --crossmapping-queries       # the queries beside the mappings give what their tests expect
#   ./validate.sh --questions                 # model questions answer their example model as expected
#   ./validate.sh --ci                         # full CI run (syntax + registration + references + SHACL)
#
# Exit codes:
#   0 = all validations passed
#   1 = one or more validations failed
#   2 = usage error
# ─────────────────────────────────────────────────────────────────

set -euo pipefail

SCRIPT_DIR="$(cd "$(dirname "$0")" && pwd)"
REPO_ROOT="$(cd "$SCRIPT_DIR/.." && pwd)"
# RDF4J version, Java, SDK download and classpath: shared with sparql-query.sh.
source "$SCRIPT_DIR/rdf4j-env.sh"

# The Java tools are compiled from this checkout (compile_tools): what CI runs is the code in the
# commit.

compile_tools() {
    local builddir="$BUILD_DIR"
    mkdir -p "$builddir"
    local cp
    cp=$(classpath)
    for src in "$SCRIPT_DIR"/TurtleSyntaxCheck.java "$SCRIPT_DIR"/ShapesDocumentCheck.java "$SCRIPT_DIR"/ShaclValidator.java "$SCRIPT_DIR"/DeriveRules.java "$SCRIPT_DIR"/SparqlQuery.java "$SCRIPT_DIR"/QuestionRunner.java; do
        local cls
        cls=$(basename "$src" .java)
        if [ ! -f "$builddir/$cls.class" ] || [ "$src" -nt "$builddir/$cls.class" ]; then
            echo "Compiling $cls.java ..."
            javac -cp "$cp" -d "$builddir" "$src"
        fi
    done
}

# ── Syntax validation ────────────────────────────────────────────
#
# Only source Turtle is checked. The excluded trees below are either
# generated (.onto-docs, .generated, site, public, doc/demos), vendored
# (ext, .reference) or scratch (tmp) — all gitignored. They were being
# scanned, and WIDOCO's provenance-en.ttl output is not valid Turtle: it
# writes a Windows-style relative path as an IRI, <..\index-en.html>. That
# made --ci report 20 failures and exit non-zero for anyone who had
# generated docs locally, on files no one authored and no consumer loads.
validate_syntax_file() {
    local builddir="$BUILD_DIR"
    java -cp "$(classpath):$builddir" \
        "$RDF4J_LOGGING" \
        TurtleSyntaxCheck "$1" 2>/dev/null
}

validate_syntax_all() {
    echo "═══ Turtle Syntax Validation ═══"
    echo ""
    find "$REPO_ROOT" -name '*.ttl' \
        -not -path '*/.git/*' \
        -not -path '*/.lib/*' \
        -not -path '*/.build/*' \
        -not -path '*/.reference/*' \
        -not -path '*/.onto-docs/*' \
        -not -path '*/.generated/*' \
        -not -path "$REPO_ROOT/site/*" \
        -not -path "$REPO_ROOT/public/*" \
        -not -path "$REPO_ROOT/doc/demos/*" \
        -not -path '*/.venv/*' \
        -not -path "$REPO_ROOT/ext/*" \
        -not -path "$REPO_ROOT/tmp/*" \
        -print0 | sort -z | java -cp "$(classpath):$BUILD_DIR" \
            "$RDF4J_LOGGING" TurtleSyntaxCheck --files0 "$REPO_ROOT" || return 1
}

# ── Shapes documents name their graph ────────────────────────────
#
# A document that declares SHACL shapes types an owl:Ontology in itself (or a
# skos:ConceptScheme). Tools load a shapes document into the graph its header
# names — la-gram, and la-gram-git's --shapes, refuse one without — and the
# documentation and the catalogue read its metadata there.
#
# The syntax check cannot see this: the create-metamodel skill's shapes template
# was valid Turtle with no header, so every metamodel started from it began
# without one. The asset trees are checked. Not .scripts/:
# docgen/catalog-shapes.ttl describes the generator's output, is loaded by
# generate-docs.sh alone, and is no asset.

validate_shapes_documents() {
    local dirs=(core extensions modelingLanguages frameworks standards examples crossmappings)
    local files=()
    local dir
    echo "═══ Shapes Documents ═══"
    echo ""
    for dir in "${dirs[@]}"; do
        [ -d "$REPO_ROOT/$dir" ] || continue
        while IFS= read -r f; do files+=("$f"); done \
            < <(find "$REPO_ROOT/$dir" -name '*.ttl' -not -path '*/.venv/*' | sort)
    done
    local output status=0
    output=$(java -cp "$(classpath):$BUILD_DIR" "$RDF4J_LOGGING" ShapesDocumentCheck "${files[@]}" 2>/dev/null) || status=$?
    printf '%s\n' "$output" | grep -E '^(  ✗ |Shapes documents:)' | sed "s|$REPO_ROOT/||"
    [ "$status" -eq 0 ] && return 0
    return 1
}

# ── Registration validation ──────────────────────────────────────
#
# Every namespace listed in docgen-index.yaml must be declared as
# vann:preferredNamespaceUri by some source .ttl, and every asset the
# generators describe needs a dcterms:title.
#
# This is checked because it drifted silently across 22 assets — all the
# */deliverable-templates#, */reference-data#, */presentation-contexts#
# documents plus the example models. They declared their namespace only
# through `@prefix :`, which the docgen index matcher and
# copy-ttl-sources.sh both accept as a fallback, so the pages and the
# ontology.ttl downloads worked and nothing looked wrong. What broke was
# quieter: generate-llms-txt.sh skips an asset with no dcterms:title, so
# none of the 22 appeared in llms.txt or llms-full.txt, none contributed a
# row to the canonical namespace table, and inject-jsonld.sh emitted a
# schema.org Dataset with no identifier.
#
# Prefix collisions are reported but do not fail the run: two worked
# examples legitimately both use `acme` for different fictional namespaces.

validate_registration() {
    local index="$SCRIPT_DIR/docgen/docgen-index.yaml"
    local dirs=(core extensions modelingLanguages frameworks standards examples crossmappings)
    local errors=0

    echo "═══ Asset Registration ═══"
    echo ""

    if [ ! -f "$index" ]; then
        echo "  ✗ docgen-index.yaml not found at $index"
        return 1
    fi

    local declared
    declared=$(cd "$REPO_ROOT" && grep -rho 'vann:preferredNamespaceUri[[:space:]]*"[^"]*"' \
        "${dirs[@]}" 2>/dev/null | sed 's/.*"\(.*\)"/\1/' | sort -u)

    local total=0
    while read -r ns; do
        if [ -z "$ns" ]; then continue; fi
        total=$((total + 1))
        if ! grep -qxF "$ns" <<< "$declared"; then
            echo "  ✗ no source .ttl declares vann:preferredNamespaceUri \"$ns\""
            errors=$((errors + 1))
        fi
    done < <(grep -oE 'namespace: \S+' "$index" | sed 's/namespace: //')

    # Where a file declares both, the namespace must match its own default
    # prefix, or the generated docs and the deployed ontology.ttl land at
    # different paths. Not every asset has a ':' prefix — some reference their
    # scheme by full IRI — so an absent one is not an error.
    local mismatches=0
    local f ns def
    while IFS= read -r f; do
        ns=$(grep -m1 -o 'vann:preferredNamespaceUri[[:space:]]*"[^"]*"' "$f" 2>/dev/null |
            sed 's/.*"\(.*\)"/\1/') || true
        def=$(grep -m1 -oE '^@prefix :[[:space:]]*<[^>]*>' "$f" 2>/dev/null |
            sed 's/.*<\(.*\)>/\1/') || true
        if [ -z "$ns" ] || [ -z "$def" ]; then continue; fi
        if [ "$ns" != "$def" ]; then
            echo "  ✗ ${f#$REPO_ROOT/}: vann says $ns but @prefix : says $def"
            mismatches=$((mismatches + 1))
        fi
    done < <(cd "$REPO_ROOT" && grep -rl 'vann:preferredNamespaceUri' "${dirs[@]}" 2>/dev/null |
        sed "s|^|$REPO_ROOT/|")
    errors=$((errors + mismatches))

    local dupes
    dupes=$(cd "$REPO_ROOT" && grep -rho 'vann:preferredNamespacePrefix[[:space:]]*"[^"]*"' \
        "${dirs[@]}" 2>/dev/null | sed 's/.*"\(.*\)"/\1/' | sort | uniq -d)
    if [ -n "$dupes" ]; then
        echo "$dupes" | while read -r p; do
            echo "  ! prefix \"$p\" is claimed by more than one namespace (not an error)"
        done
    fi

    echo ""
    echo "Registration: $total namespaces checked, $errors errors."
    return $errors
}

# ── Reference validation ─────────────────────────────────────────
#
# A skos:narrower, skos:broader, arch:includesConcept or arch:formalRules pointing at a
# meta.linked.archi IRI that nothing declares. Syntax checking cannot see this - the file
# parses - and SHACL does not either, because a shape constrains what is present, not what
# is referenced and missing.
#
# It stayed invisible because the failure mode is an empty result. c4-tax.ttl named
# c4:DeploymentNode and c4:InfrastructureNode; deployment nodes are Structurizr's, declared
# in structurizr-onto.ttl under structurizr:, so both resolved to nothing and the C4
# taxonomy simply had no infrastructure classes. The palette query returned rows for the
# other levels, so the taxonomy looked fine.
#
# Ten such references were found across five files when this was first run by hand:
#
#   c4-tax.ttl              c4:DeploymentNode, c4:InfrastructureNode -> structurizr:
#   c4-viewpoints.ttl       the same two in arch:includesConcept
#   archimate3-tax.ttl      Infrastructure{Function,Interface,Service} - renamed
#   archimate3.1-tax.ttl      to Technology* in ArchiMate 3.0, but only the layer
#                             grouping was updated; the aspect grouping kept 2.x names
#   core/common-tax.ttl     arch:TechComponent, the parent of 20 concepts, undeclared
#   acme-viewpoints.ttl     am4:ApplicationService - ArchiMate 4.0 merges the three
#                             service elements into am4:Service
#
# Targets need only be described, not be classes: skos:narrower legitimately points at
# other concepts, and eaonapage groups arch:Viewpoint instances that way.

validate_references() {
    local query="$SCRIPT_DIR/queries/dangling-references.rq"
    # crossmappings/ is left out: each mapping row's subject would count as declared, and so
    # hide a reference to a class nobody declares. validate_crossmappings checks those IRIs.
    local dirs=(core extensions modelingLanguages frameworks standards examples)

    echo "═══ Reference Resolution ═══"
    echo ""

    if [ ! -f "$query" ]; then
        echo "  ✗ dangling-references.rq not found at $query"
        return 1
    fi

    local files=()
    local dir
    for dir in "${dirs[@]}"; do
        [ -d "$REPO_ROOT/$dir" ] || continue
        while IFS= read -r f; do files+=("$f"); done \
            < <(find "$REPO_ROOT/$dir" -name '*.ttl' -not -path '*/.venv/*' | sort)
    done

    if [ ${#files[@]} -eq 0 ]; then
        echo "  ✗ no source .ttl files found"
        return 1
    fi

    # Every source at once: a reference crossing directories is normal, so checking a file
    # in isolation would report its neighbours' classes as missing.
    local output
    if ! output=$("$SCRIPT_DIR/sparql-query.sh" "$query" "${files[@]}" 2>&1); then
        echo "  ✗ query failed:"
        printf '%s\n' "$output" | sed 's/^/      /'
        return 1
    fi

    # Select result rows by shape rather than by position. The RDF4J SDK logs at DEBUG on
    # stdout whatever level sparql-query.sh asks for, so "everything after the header" would
    # count log lines as findings - it read 169 when there were two.
    local rows
    rows=$(printf '%s\n' "$output" |
        awk -F'\t' 'NF >= 3 && $2 ~ /^https:\/\/meta\.linked\.archi\//')

    # A versioned taxonomy pointing into the unversioned current ontology is a cross-version
    # reference, and an unresolved one is expected rather than broken: the element was
    # renamed or dropped in a later release. archimate3/tax/3.0# groups
    # archimate3/onto#InfrastructureService, which was the right name in ArchiMate 3.0 and
    # became TechnologyService; the 3.2 ontology owns the unversioned namespace and carries
    # only the current name. Deleting the reference would falsify the historical grouping, so
    # it is reported and does not fail the run - the same treatment validate_registration
    # gives prefix collisions between two legitimate worked examples.
    #
    # The versioned ontologies cannot absorb these: archimate3/onto/3.0# declares elements
    # only, no relationships, so repointing the whole taxonomy there breaks 13 references
    # that do resolve today.
    local cross='$3 ~ /\/tax\/[0-9]+(\.[0-9]+)?#/ && $2 !~ /\/onto\/[0-9]+(\.[0-9]+)?#/'
    local warnings errors
    warnings=$(printf '%s\n' "$rows" | awk -F'\t' "$cross")
    errors=$(printf '%s\n' "$rows" | awk -F'\t' "!($cross)" | grep . || true)

    local warned failed
    warned=$(printf '%s\n' "$warnings" | grep -c . || true)
    failed=$(printf '%s\n' "$errors" | grep -c . || true)

    if [ "$failed" -gt 0 ]; then
        printf '%s\n' "$errors" | while IFS=$'\t' read -r pred target src; do
            echo "  ✗ ${target} is referenced but never declared"
            echo "      via ${pred##*[#/]} from ${src}"
        done
    fi
    if [ "$warned" -gt 0 ]; then
        printf '%s\n' "$warnings" | while IFS=$'\t' read -r pred target src; do
            [ -z "$target" ] && continue
            echo "  ! ${target##*#} is named by ${src##*/} but not by the current ontology"
            echo "      cross-version reference, not an error"
        done
    fi

    echo ""
    echo "References: ${#files[@]} files checked, $failed unresolved, $warned cross-version."
    [ "$failed" -eq 0 ] && return 0
    return 1
}

# ── Cross-language mappings ──────────────────────────────────────
#
# Each pair of languages has one mapping document in crossmappings/, and both languages'
# manifests list it in a block crossmappings.py writes. The script checks the documents
# against the rules in doc/guide/authoring-crossmappings.md - one document per pair,
# ArchiMate on the target side, bare triples, no correspondence stated twice - and that
# every manifest's block is up to date.
#
# This adds the check the script cannot make alone: that every IRI a document maps is
# declared in the sources. A typo in a mapping parses, loads and matches nothing, so it
# looks like a correspondence nobody happens to use. crossmappings/ is left out of the
# sources here, as each document is the subject of its own rows.

validate_crossmappings() {
    local dirs=(core extensions modelingLanguages frameworks standards examples)
    local failed=0

    echo "═══ Cross-Language Mappings ═══"
    echo ""

    python3 "$SCRIPT_DIR/crossmappings.py" --check || failed=$((failed + 1))

    local query files=() dir output rows undeclared
    query=$(mktemp)
    python3 "$SCRIPT_DIR/crossmappings.py" --existence-query > "$query"
    for dir in "${dirs[@]}"; do
        [ -d "$REPO_ROOT/$dir" ] || continue
        while IFS= read -r f; do files+=("$f"); done \
            < <(find "$REPO_ROOT/$dir" -name '*.ttl' -not -path '*/.venv/*' -not -path '*/.reference/*' | sort)
    done
    if ! output=$("$SCRIPT_DIR/sparql-query.sh" "$query" "${files[@]}" 2>&1); then
        rm -f "$query"
        echo "  ✗ the mapped-IRI query failed:"
        printf '%s\n' "$output" | sed 's/^/      /'
        return 1
    fi
    rm -f "$query"

    # By shape, as in validate_references: the SDK logs on stdout.
    rows=$(printf '%s\n' "$output" | awk -F'\t' 'NF >= 2 && $1 ~ /^https:\/\/meta\.linked\.archi\//')
    undeclared=$(printf '%s\n' "$rows" | grep -c . || true)
    if [ "$undeclared" -gt 0 ]; then
        printf '%s\n' "$rows" | while IFS=$'\t' read -r iri doc; do
            doc="${doc#https://meta.linked.archi/crossmappings/}"
            echo "  ✗ ${iri} is mapped in crossmappings/${doc%#}.ttl but declared nowhere"
        done
        failed=$((failed + 1))
    fi
    echo "Mapped IRIs: $undeclared undeclared."
    [ "$failed" -eq 0 ] && return 0
    return 1
}

# ── Queries beside the mappings ──────────────────────────────────
#
# doc/assets/queries/<mapping>/ publishes SPARQL queries that work with a mapping document, such
# as one that converts an ArchiMate 3.2 model to ArchiMate 4. crossmapping-queries.py runs each
# over the test models in fixtures/<mapping>/ and compares what it gives with the tests listed in
# tests.tsv there. It runs them with pyoxigraph, the engine they are written for: they use
# SPARQL 1.2 triple terms, and RDF4J 6.1 does not run them as they are written.

validate_crossmapping_queries() {
    local python="${PYTHON:-python3}"
    echo "═══ Cross-Language Mapping Queries ═══"
    echo ""
    if ! "$python" -c 'import pyoxigraph' >/dev/null 2>&1; then
        echo "  ✗ The queries beside the mappings need pyoxigraph in $python: install requirements.txt, or set PYTHON to a Python that has it." >&2
        return 1
    fi
    "$python" "$SCRIPT_DIR/crossmapping-queries.py"
}

# ── SHACL validation ─────────────────────────────────────────────

validate_shacl() {
    local builddir="$BUILD_DIR"
    local data_file="$1"
    shift
    local shapes_files=("$@")
    local result
    # Two reasons a failing validation used to print nothing at all, leaving CI
    # with an exit code and no diagnostics:
    #
    #   * ShaclValidator writes the violation report to stderr, which 2>/dev/null
    #     discarded along with the SLF4J noise it was there to suppress. Merge
    #     the streams instead and let the pattern below do the filtering — log
    #     lines start with a timestamp, so they cannot match it.
    #   * ShaclValidator exits non-zero on violations and grep exits non-zero on
    #     no match, so under `set -euo pipefail` the assignment itself aborted the
    #     function before the report was echoed. Hence `|| true`.
    #
    # The verdict is still decided by looking for the ✓ line, exactly as before.
    result=$(java -cp "$(classpath):$builddir" \
        "$RDF4J_LOGGING" \
        ShaclValidator "$data_file" "${shapes_files[@]}" 2>&1 \
        | grep -E '^(Loading |✓|✗|[[:space:]]+sh:(focusNode|resultPath|resultMessage|sourceConstraintComponent|value))' || true)
    echo "$result"
    echo "$result" | grep -q '✓'
}

# ── Derivation rules ─────────────────────────────────────────────

derive_rules() {
    local builddir="$BUILD_DIR"
    local expected="$1" rules="$2" data="$3" output="${4:-}"
    local result
    result=$(java -cp "$(classpath):$builddir" \
        "$RDF4J_LOGGING" \
        DeriveRules "--expect=$expected" ${output:+"--output=$output"} "$rules" "$data" 2>&1 \
        | grep -E '^(Loading |Derived|✓|✗|⚠)' || true)
    echo "$result"
    echo "$result" | grep -q '✓'
}

# ── Presets ──────────────────────────────────────────────────────

PROFILES="questions core-vis core-vis-styles core-vis-nesting core-vis-notation core-vis-overlays archimate archimate-derivation archimate-principles archimate-viewpoints archimate4 archimate4-derivation archimate4-derivation-check archimate4-principles archimate4-multiplicity archimate4-viewpoints c4 structurizr backstage leanix bpmn bpmn-lite bpmn-di uml uml-instances uml-publication arch-decision arch-processes togaf"

run_profile() {
    local profile="$1"
    local core_shapes="$REPO_ROOT/core/core-shapes.ttl"
    local am_onto="$REPO_ROOT/modelingLanguages/archimate/3.2/archimate3.2-onto.ttl"
    local am_data="$am_onto"
    case "$profile" in
        questions)
            # The question sets against the core shapes: each question has its label, one query, a
            # stage and well-formed parameters, and each finding its severity and focus.
            validate_shacl \
                "$REPO_ROOT/core/core-questions.ttl,$REPO_ROOT/modelingLanguages/archimate/4.0/archimate4-questions.ttl,$REPO_ROOT/modelingLanguages/archimate/3.2/archimate3.2-questions.ttl" \
                "$core_shapes"
            ;;
        core-vis)
            # Data: the diagram reference example. core-vis-onto on its own carries only
            # the ShapeType/IconPlacement/RenderingMode/LineStyle/Decoration individuals,
            # so the example is what exercises ArchNode, LabelNode, Link, Point and Style.
            # The ontology is also passed as a shapes document because RDF4J resolves the
            # rdfs:subClassOf closure for sh:targetClass and sh:class from the shapes graph
            # — without core-vis-onto, shapes targeting arch-vis:Node never fire on an
            # arch-vis:ArchNode; without the ArchiMate ontology, sh:class arch:ModelConcept
            # and arch:QualifiedRelationship never resolve for am: instances.
            #
            # The 3.2 viewpoint catalogue is data because the example's view declares one of its
            # viewpoints, and core's ViewDeclaresViewpointShape asks for the viewpoint's rdf:type
            # in the data graph. It comes before the example, for the reason given under backstage.
            # The core notation is data too: core-vis-shapes checks its descriptor as any notation's.
            # So is the TOGAF plain notation, which no other profile loads.
            # So are the two notation sets and the presentation contexts of the Cloud Platform example
            # metamodel, whose descriptors are based on the ArchiMate 4.0 standard notation's (core-vis
            # 0.12) — and that notation with them: a notation's base is checked to be a VisualNotation.
            # The overlay example (core-vis 0.13) is the valid cases of the core-vis-overlays preset.
            validate_shacl \
                "$REPO_ROOT/core/core-vis-onto.ttl,$REPO_ROOT/modelingLanguages/archimate/3.2/archimate3.2-viewpoints.ttl,$REPO_ROOT/core/core-notation.ttl,$REPO_ROOT/frameworks/togaf/togaf-notation.ttl,$REPO_ROOT/modelingLanguages/archimate/4.0/archimate4-notation.ttl,$REPO_ROOT/examples/custom-metamodel/cloudplatform-notation.ttl,$REPO_ROOT/examples/custom-metamodel/notation-board/cloudplatform-notation-board.ttl,$REPO_ROOT/examples/custom-metamodel/cloudplatform-presentation-contexts.ttl,$REPO_ROOT/examples/diagram-example.ttl,$REPO_ROOT/examples/labels-per-presentation.ttl,$REPO_ROOT/examples/styles-example.ttl,$REPO_ROOT/examples/overlay-example.ttl" \
                "$core_shapes" \
                "$REPO_ROOT/core/core-vis-shapes.ttl" \
                "$REPO_ROOT/core/core-vis-onto.ttl" \
                "$REPO_ROOT/core/core-onto.ttl" \
                "$am_onto"
            ;;
        core-vis-styles)
            # The shared styles and a concept's own look (core-vis 0.11): each resource of
            # examples/styles-invalid-example.ttl breaks one rule, and the run passes when the
            # report is exactly styles-invalid-example.expected.tsv. The valid cases are
            # styles-example.ttl, in the core-vis preset's data. Data and shapes as core-vis's.
            validate_shacl \
                "--expect=$REPO_ROOT/examples/styles-invalid-example.expected.tsv" \
                "$REPO_ROOT/core/core-vis-onto.ttl,$REPO_ROOT/modelingLanguages/archimate/3.2/archimate3.2-viewpoints.ttl,$REPO_ROOT/examples/styles-invalid-example.ttl" \
                "$core_shapes" \
                "$REPO_ROOT/core/core-vis-shapes.ttl" \
                "$REPO_ROOT/core/core-vis-onto.ttl" \
                "$REPO_ROOT/core/core-onto.ttl" \
                "$am_onto"
            ;;
        core-vis-notation)
            # A notation based on another (core-vis 0.12): each resource of
            # fixtures/core-vis/notation-based-on-invalid.ttl breaks one rule, but for two valid ones at
            # its end, and the run passes when the report is exactly notation-based-on-invalid.expected.tsv.
            # The valid cases are the Cloud Platform example's notation, in the core-vis preset's data.
            # The ArchiMate 3.2 notation is data, for the descriptors the cases are based on. Shapes as
            # core-vis's.
            validate_shacl \
                "--expect=$SCRIPT_DIR/fixtures/core-vis/notation-based-on-invalid.expected.tsv" \
                "$REPO_ROOT/core/core-vis-onto.ttl,$REPO_ROOT/modelingLanguages/archimate/3.2/archimate3.2-notation.ttl,$SCRIPT_DIR/fixtures/core-vis/notation-based-on-invalid.ttl" \
                "$core_shapes" \
                "$REPO_ROOT/core/core-vis-shapes.ttl" \
                "$REPO_ROOT/core/core-vis-onto.ttl" \
                "$REPO_ROOT/core/core-onto.ttl" \
                "$am_onto"
            ;;
        core-vis-overlays)
            # What is in an overlay (core-vis 0.13): each resource of fixtures/core-vis/overlay-invalid.ttl
            # that a comment names a shape for breaks one rule, the ones of its last section are valid,
            # and the run passes when the report is exactly overlay-invalid.expected.tsv. More valid
            # cases are examples/overlay-example.ttl, in the core-vis preset's data. The 3.2 viewpoint
            # catalogue is data for the viewpoint the fixture's views declare. Shapes as core-vis's.
            validate_shacl \
                "--expect=$SCRIPT_DIR/fixtures/core-vis/overlay-invalid.expected.tsv" \
                "$REPO_ROOT/core/core-vis-onto.ttl,$REPO_ROOT/modelingLanguages/archimate/3.2/archimate3.2-viewpoints.ttl,$SCRIPT_DIR/fixtures/core-vis/overlay-invalid.ttl" \
                "$core_shapes" \
                "$REPO_ROOT/core/core-vis-shapes.ttl" \
                "$REPO_ROOT/core/core-vis-onto.ttl" \
                "$REPO_ROOT/core/core-onto.ttl" \
                "$am_onto"
            ;;
        core-vis-nesting)
            # NestedNodeShape over nodes drawn inside others: in a node of their own view, one and
            # two levels deep, which must not be reported; in a node of the other view, inside
            # itself, and two each inside the other, each reported. It passes when the report is
            # exactly examples/diagram-nesting-example.expected.tsv. Data and shapes as core-vis's.
            validate_shacl \
                "--expect=$REPO_ROOT/examples/diagram-nesting-example.expected.tsv" \
                "$REPO_ROOT/core/core-vis-onto.ttl,$REPO_ROOT/modelingLanguages/archimate/3.2/archimate3.2-viewpoints.ttl,$REPO_ROOT/examples/diagram-nesting-example.ttl" \
                "$core_shapes" \
                "$REPO_ROOT/core/core-vis-shapes.ttl" \
                "$REPO_ROOT/core/core-vis-onto.ttl" \
                "$REPO_ROOT/core/core-onto.ttl" \
                "$am_onto"
            ;;
        archimate)
            validate_shacl \
                "$am_data" \
                "$core_shapes" \
                "$REPO_ROOT/modelingLanguages/archimate/3.2/archimate3.2-relationship-shapes.ttl" \
                "$REPO_ROOT/modelingLanguages/archimate/3.2/archimate3.2-element-shapes.ttl"
            ;;
        archimate-derivation)
            # The 3.2 derivation rules, run over examples/archimate3.2-derivation-example.ttl — the 4.0
            # example's cases in 3.2's element types — and passing when what they derive is exactly
            # its expected list; then what they derive is validated, with the example, against the
            # validation shape for derivations (Appendix B.4) and the relationship shapes.
            local am3="$REPO_ROOT/modelingLanguages/archimate/3.2"
            local derived3
            derived3="$(mktemp -d)/derived.ttl"
            derive_rules \
                "$REPO_ROOT/examples/archimate3.2-derivation-example.expected.tsv" \
                "$am3/archimate3.2-derivation-rules.ttl" \
                "$REPO_ROOT/core/core-onto.ttl,$am3/archimate3.2-onto.ttl,$am3/archimate3.2-relationship-tables.ttl,$REPO_ROOT/examples/archimate3.2-derivation-example.ttl" \
                "$derived3" \
            && validate_shacl \
                "$REPO_ROOT/core/core-onto.ttl,$am3/archimate3.2-onto.ttl,$am3/archimate3.2-relationship-tables.ttl,$REPO_ROOT/examples/archimate3.2-derivation-example.ttl,$derived3" \
                "$core_shapes" \
                "$am3/archimate3.2-derivation-rules.ttl" \
                "$am3/archimate3.2-relationship-shapes.ttl" \
                "$am3/archimate3.2-onto.ttl" \
                "$REPO_ROOT/core/core-onto.ttl"
            ;;
        archimate-principles)
            # The 3.2 principle shapes over a model that breaks each principle once, with near
            # misses that must not be reported — as archimate4-principles below. It passes when
            # the report is exactly examples/archimate3.2-principles-example.expected.tsv. The
            # relationship shapes are loaded too: the example's relationships are ones the 3.2
            # tables permit, and a result of theirs would be unexpected.
            validate_shacl \
                "--expect=$REPO_ROOT/examples/archimate3.2-principles-example.expected.tsv" \
                "$REPO_ROOT/core/core-onto.ttl,$REPO_ROOT/modelingLanguages/archimate/3.2/archimate3.2-onto.ttl,$REPO_ROOT/examples/archimate3.2-principles-example.ttl" \
                "$core_shapes" \
                "$REPO_ROOT/modelingLanguages/archimate/3.2/archimate3.2-principle-shapes.ttl" \
                "$REPO_ROOT/modelingLanguages/archimate/3.2/archimate3.2-relationship-shapes.ttl" \
                "$REPO_ROOT/modelingLanguages/archimate/3.2/archimate3.2-onto.ttl" \
                "$REPO_ROOT/core/core-onto.ttl"
            ;;
        archimate-viewpoints)
            # Loads the ONTOLOGY as data, so there are no views here and the element and
            # relationship conformance constraints match nothing. This is a shape-loading check, not
            # a conformance one — see `archimate4-viewpoints` below for the shape of a preset that
            # actually exercises them, and give 3.2 the same treatment when there is a 3.2 instance
            # model to point at.
            validate_shacl \
                "$am_data" \
                "$core_shapes" \
                "$REPO_ROOT/modelingLanguages/archimate/3.2/archimate3.2-viewpoint-shapes.ttl" \
                "$REPO_ROOT/modelingLanguages/archimate/3.2/archimate3.2-viewpoints.ttl"
            ;;
        archimate4)
            # The 4.0 relationship shapes — the specification's relationship tables — over the
            # 4.0 example models, which MUST report clean. The ontologies are in both lists for
            # the reasons given under archimate4-viewpoints: RDF4J resolves sh:targetClass and
            # sh:class through the rdfs:subClassOf closure in the shapes graph. The 4.0 viewpoint
            # catalogue is data, before the models, because their views declare its viewpoints
            # and core's ViewDeclaresViewpointShape asks for a viewpoint's rdf:type in the data.
            validate_shacl \
                "$REPO_ROOT/core/core-onto.ttl,$REPO_ROOT/modelingLanguages/archimate/4.0/archimate4-onto.ttl,$REPO_ROOT/modelingLanguages/archimate/4.0/archimate4-viewpoints.ttl,$REPO_ROOT/examples/archimate4-viewpoint-example.ttl,$REPO_ROOT/examples/archimate4-principles-example.ttl,$REPO_ROOT/examples/archimate4-derivation-example.ttl,$REPO_ROOT/examples/nordfreight/nordfreight-model.ttl,$REPO_ROOT/examples/acme-corp/acme-model.ttl" \
                "$core_shapes" \
                "$REPO_ROOT/modelingLanguages/archimate/4.0/archimate4-relationship-shapes.ttl" \
                "$REPO_ROOT/modelingLanguages/archimate/4.0/archimate4-onto.ttl" \
                "$REPO_ROOT/core/core-onto.ttl"
            ;;
        archimate4-derivation)
            # The 4.0 derivation rules, run: RDF4J's SHACL engine validates but does not run
            # rules, so DeriveRules runs each rule's CONSTRUCT as SPARQL until nothing new is
            # derived. Passes when what the example derives is exactly
            # examples/archimate4-derivation-example.expected.tsv. The relationship tables are data
            # the potential rules look up (the rules file requires them).
            derive_rules \
                "$REPO_ROOT/examples/archimate4-derivation-example.expected.tsv" \
                "$REPO_ROOT/modelingLanguages/archimate/4.0/archimate4-derivation-rules.ttl" \
                "$REPO_ROOT/core/core-onto.ttl,$REPO_ROOT/modelingLanguages/archimate/4.0/archimate4-onto.ttl,$REPO_ROOT/modelingLanguages/archimate/4.0/archimate4-relationship-tables.ttl,$REPO_ROOT/examples/archimate4-derivation-example.ttl"
            ;;
        archimate4-derivation-check)
            # The validation shape for derivations whatever derived them
            # (am4deriv:DerivationRestrictions, in the rules file: Appendix B.4). What the rules
            # derive from the derivation example passes it, and the relationship shapes, which
            # check a derived relationship against the tables; and of the check example's
            # derivations, the shape reports exactly the three B.4 rules out.
            local am4="$REPO_ROOT/modelingLanguages/archimate/4.0"
            local derived
            derived="$(mktemp -d)/derived.ttl"
            derive_rules \
                "$REPO_ROOT/examples/archimate4-derivation-example.expected.tsv" \
                "$am4/archimate4-derivation-rules.ttl" \
                "$REPO_ROOT/core/core-onto.ttl,$am4/archimate4-onto.ttl,$am4/archimate4-relationship-tables.ttl,$REPO_ROOT/examples/archimate4-derivation-example.ttl" \
                "$derived" \
            && validate_shacl \
                "$REPO_ROOT/core/core-onto.ttl,$am4/archimate4-onto.ttl,$am4/archimate4-relationship-tables.ttl,$REPO_ROOT/examples/archimate4-derivation-example.ttl,$derived" \
                "$am4/archimate4-derivation-rules.ttl" \
                "$am4/archimate4-relationship-shapes.ttl" \
                "$am4/archimate4-onto.ttl" \
                "$REPO_ROOT/core/core-onto.ttl" \
            && validate_shacl \
                "--expect=$REPO_ROOT/examples/archimate4-derivation-check-example.expected.tsv" \
                "$REPO_ROOT/core/core-onto.ttl,$am4/archimate4-onto.ttl,$REPO_ROOT/examples/archimate4-derivation-check-example.ttl" \
                "$am4/archimate4-derivation-rules.ttl"
            ;;
        archimate4-principles)
            # The 4.0 principle shapes over a model that breaks each principle once, with a
            # near miss or two that must not be reported. The principles only warn or inform,
            # and ShaclSail fails a commit on any result, so this preset passes when the
            # report is exactly examples/archimate4-principles-example.expected.tsv — a
            # principle that stops firing, or fires on something new, turns it red.
            #
            # The ontologies are data as well as shapes: the principles walk
            # rdfs:subClassOf* in SPARQL, which reads the data graph (see
            # archimate4-viewpoints below).
            validate_shacl \
                "--expect=$REPO_ROOT/examples/archimate4-principles-example.expected.tsv" \
                "$REPO_ROOT/core/core-onto.ttl,$REPO_ROOT/modelingLanguages/archimate/4.0/archimate4-onto.ttl,$REPO_ROOT/examples/archimate4-principles-example.ttl" \
                "$core_shapes" \
                "$REPO_ROOT/modelingLanguages/archimate/4.0/archimate4-principle-shapes.ttl" \
                "$REPO_ROOT/modelingLanguages/archimate/4.0/archimate4-onto.ttl" \
                "$REPO_ROOT/core/core-onto.ttl"
            ;;
        archimate4-multiplicity)
            # The core's multiplicity shape and ArchiMate 4.0's, which narrows it, over relationships
            # that are well formed, which must not be reported, and relationships that each break one
            # rule. Passes when the report is exactly examples/archimate4-multiplicity-example.expected.tsv.
            # The element shapes are loaded for their multiplicity shape; the example gives the others
            # nothing to report. The ontologies are data too: both shapes read a language's
            # multiplicity properties as rdfs:subPropertyOf* the core's, in SPARQL, over the data graph.
            validate_shacl \
                "--expect=$REPO_ROOT/examples/archimate4-multiplicity-example.expected.tsv" \
                "$REPO_ROOT/core/core-onto.ttl,$REPO_ROOT/modelingLanguages/archimate/4.0/archimate4-onto.ttl,$REPO_ROOT/examples/archimate4-multiplicity-example.ttl" \
                "$core_shapes" \
                "$REPO_ROOT/modelingLanguages/archimate/4.0/archimate4-element-shapes.ttl" \
                "$REPO_ROOT/modelingLanguages/archimate/4.0/archimate4-onto.ttl" \
                "$REPO_ROOT/core/core-onto.ttl"
            ;;
        archimate4-viewpoints)
            # The 4.0 shapes were published but loaded by nothing, so their one working constraint
            # had never run and the four added alongside it would not have either. The five are
            # core's now (core-shapes.ttl), which every profile loads; archimate4-viewpoint-shapes.ttl
            # imports them and adds none, and is loaded here as the language's manifest names it.
            #
            # Data is an instance model, not a vocabulary: examples/archimate4-viewpoint-example.ttl
            # has views, declared viewpoints, elements placed on them and a relationship between two
            # of them, so every shape has something to judge. It is deliberately conformant and MUST
            # report clean — that is the regression this guards. A shape that quietly stops matching
            # is invisible against data that could never match it.
            #
            # The viewpoint catalogue is loaded as data too, which is what
            # ViewpointCompletenessShape reads.
            #
            # core-onto.ttl appears in BOTH lists, and for two different reasons.
            #
            # In the SHAPES list because RDF4J resolves the rdfs:subClassOf closure for
            # sh:targetClass and sh:class from the shapes graph — without it nothing fires on an
            # arch:Diagram, since the shapes target the arch:View superclass.
            #
            # In the DATA list because a sh:sparql constraint is evaluated against the DATA graph, so
            # a `rdfs:subClassOf*` step inside one resolves nothing unless the hierarchy it walks is
            # loaded as data too. ViewTypeConformanceShape walks arch:Catalog up to arch:View and was
            # silent on a genuinely non-conformant catalogue until core-onto was added here. The 4.0
            # ontology is in both lists for the same pair of reasons.
            validate_shacl \
                "$REPO_ROOT/core/core-onto.ttl,$REPO_ROOT/modelingLanguages/archimate/4.0/archimate4-onto.ttl,$REPO_ROOT/modelingLanguages/archimate/4.0/archimate4-viewpoints.ttl,$REPO_ROOT/examples/archimate4-viewpoint-example.ttl" \
                "$core_shapes" \
                "$REPO_ROOT/modelingLanguages/archimate/4.0/archimate4-viewpoint-shapes.ttl" \
                "$REPO_ROOT/modelingLanguages/archimate/4.0/archimate4-viewpoints.ttl" \
                "$REPO_ROOT/modelingLanguages/archimate/4.0/archimate4-onto.ttl" \
                "$REPO_ROOT/core/core-onto.ttl"
            ;;
        c4)
            validate_shacl \
                "$REPO_ROOT/modelingLanguages/c4/c4-onto.ttl" \
                "$core_shapes" \
                "$REPO_ROOT/modelingLanguages/c4/c4-shapes.ttl"
            ;;
        structurizr)
            validate_shacl \
                "$REPO_ROOT/modelingLanguages/c4/structurizr-onto.ttl" \
                "$core_shapes" \
                "$REPO_ROOT/modelingLanguages/c4/c4-shapes.ttl" \
                "$REPO_ROOT/modelingLanguages/c4/structurizr-shapes.ttl"
            ;;
        backstage)
            # Data is the worked example, not the ontology, for the same reason the
            # leanix profile below made the switch: almost every Backstage shape
            # targets instances — entity identity, naming, relationship endpoints,
            # value sets, status items, kind-specific property placement — so an
            # ontology-as-data run matched next to no targets and passed vacuously.
            # It reported success while a lift that put a Provision between two
            # Applications, or flattened status fields onto the entity, would have
            # gone unnoticed.
            #
            # backstage-onto appears in BOTH positions, which looks redundant and
            # is not. RDF4J does not follow owl:imports, so it has to be passed
            # explicitly, and the two positions do different jobs:
            #
            #   as shapes  — ShaclSail reads rdfs:subClassOf from the shapes graph
            #                for its subclass reasoning, so this is what lets
            #                sh:class arch:Element resolve for a bs:Component.
            #                core-onto is here for the same reason, to close the
            #                chain up to arch:ModelConcept.
            #   as data    — the DD-23 value vocabularies are named individuals
            #                declared in the ontology, and sh:class bs:ResourceType
            #                asks for an rdf:type triple in the DATA graph. Without
            #                it every correct bs:DatabaseResourceType reference is
            #                reported, and KindTypeAlignmentShape cannot see the
            #                skos:notation it compares bs:kind against.
            #
            # The ontology must come FIRST in the data list. ShaclValidator commits
            # each data file in its own transaction and ShaclSail validates per
            # commit, so a vocabulary loaded after the model that references it is
            # not yet visible when the model is checked.
            #
            # backstage-viewpoints is data, after the ontology and before the model, for the
            # same reason: the model's views declare its viewpoints, and core's
            # ViewDeclaresViewpointShape asks for a viewpoint's rdf:type in the data graph.
            validate_shacl \
                "$REPO_ROOT/modelingLanguages/backstage/backstage-onto.ttl,$REPO_ROOT/modelingLanguages/backstage/backstage-viewpoints.ttl,$REPO_ROOT/examples/payflow/payflow-model.ttl" \
                "$core_shapes" \
                "$REPO_ROOT/core/core-onto.ttl" \
                "$REPO_ROOT/modelingLanguages/backstage/backstage-onto.ttl" \
                "$REPO_ROOT/modelingLanguages/backstage/backstage-shapes.ttl"
            ;;
        leanix)
            # Data is the worked example, not the ontology: every LeanIX shape
            # targets instances — fact sheet naming, attribute value sets,
            # relationship endpoints — so an ontology-as-data run would match no
            # targets and pass vacuously. The v3 ontology is loaded because the
            # naming shape targets its FactSheet root too. arch-processes is not
            # needed for the lifecycle sh:in sets, which compare IRIs; it is
            # loaded so that this profile keeps working if a shape ever tightens
            # to sh:class ap:LifecycleStage.
            # The independent diagram fixture exercises every SAP diagram pair, every
            # current subtype and all same-type hierarchies, including optional types.
            validate_shacl \
                "$REPO_ROOT/examples/leanix-docs-example/leanix-docs-example-model.ttl,$SCRIPT_DIR/fixtures/leanix/diagram-pairs.ttl" \
                "$core_shapes" \
                "$REPO_ROOT/core/core-onto.ttl" \
                "$REPO_ROOT/extensions/processes/archProcesses.ttl" \
                "$REPO_ROOT/modelingLanguages/leanIX/leanIX-v4-onto.ttl" \
                "$REPO_ROOT/modelingLanguages/leanIX/leanIX-v3-onto.ttl" \
                "$REPO_ROOT/modelingLanguages/leanIX/leanIX-shapes.ttl" || return 1
            validate_shacl \
                "--expect=$SCRIPT_DIR/fixtures/leanix/invalid-pairs.expected.tsv" \
                "$SCRIPT_DIR/fixtures/leanix/invalid-pairs.ttl" \
                "$core_shapes" \
                "$REPO_ROOT/core/core-onto.ttl" \
                "$REPO_ROOT/extensions/processes/archProcesses.ttl" \
                "$REPO_ROOT/modelingLanguages/leanIX/leanIX-v4-onto.ttl" \
                "$REPO_ROOT/modelingLanguages/leanIX/leanIX-shapes.ttl" || return 1
            local catalog
            catalog=$(java -cp "$(classpath):$BUILD_DIR" "$RDF4J_LOGGING" SparqlQuery \
                "$SCRIPT_DIR/queries/leanix-conformance.rq" \
                "$REPO_ROOT/modelingLanguages/leanIX/leanIX-v4-onto.ttl" \
                "$REPO_ROOT/modelingLanguages/leanIX/leanIX-tax.ttl" \
                "$REPO_ROOT/modelingLanguages/leanIX/leanIX-notation.ttl") || return 1
            if [ "$catalog" != $'problem\tterm' ]; then
                echo "✗ LeanIX catalog differs from SAP's documented inventory:"
                printf '%s\n' "$catalog"
                return 1
            fi
            echo "✓ LeanIX catalog: 43 current element classes and 21 relationship types checked."
            ;;
        bpmn)
            validate_shacl \
                "$REPO_ROOT/modelingLanguages/bpmn/linkedarchi-bpmn-onto.ttl" \
                "$core_shapes" \
                "$REPO_ROOT/modelingLanguages/bpmn/linkedarchi-bpmn-shacl.ttl" \
                "$REPO_ROOT/modelingLanguages/bpmn/linkedarchi-bpmn-infra-shacl.ttl"
            ;;
        bpmn-lite)
            validate_shacl \
                "$REPO_ROOT/modelingLanguages/bpmn-lite/linkedarchi-bpmn-lite-onto.ttl" \
                "$core_shapes" \
                "$REPO_ROOT/modelingLanguages/bpmn-lite/linkedarchi-bpmn-lite-shacl.ttl"
            ;;
        bpmn-di)
            # Raw diagram-interchange geometry: BPMNDI + DI + DC shape documents.
            validate_shacl \
                "$REPO_ROOT/modelingLanguages/bpmn/linkedarchi-bpmndi-onto.ttl" \
                "$core_shapes" \
                "$REPO_ROOT/modelingLanguages/bpmn/linkedarchi-bpmndi-shacl.ttl" \
                "$REPO_ROOT/modelingLanguages/bpmn/linkedarchi-di-shacl.ttl" \
                "$REPO_ROOT/modelingLanguages/bpmn/linkedarchi-dc-shacl.ttl"
            ;;
        uml)
            # Data: the ontology carries the enumeration individuals
            # (uml:SynchCall a uml:MessageSort, ...) that the sh:class constraints on
            # messageSort, visibility and the other enumeration-valued attributes check
            # against; the taxonomy carries the skos:narrower navigation (UML-DD-12).
            # The ontology is also passed as a shapes document because RDF4J resolves
            # the rdfs:subClassOf closure for sh:targetClass from the shapes graph —
            # without it, shapes targeting uml:NamedElement never fire on a uml:Class.
            validate_shacl \
                "$REPO_ROOT/modelingLanguages/uml/uml-onto.ttl,$REPO_ROOT/modelingLanguages/uml/uml-tax.ttl" \
                "$core_shapes" \
                "$REPO_ROOT/modelingLanguages/uml/uml-shapes.ttl" \
                "$REPO_ROOT/modelingLanguages/uml/uml-onto.ttl"
            ;;
        uml-instances)
            # The uml profile above validates the ontology against itself, which exercises
            # the enumeration constraints but reaches no NamedElement — the ontology holds
            # class declarations, and shapes fire on instances. This profile adds the
            # reference example so the element and relationship shapes are actually
            # exercised. Its unlabelled transitions, association and generalization are
            # correct UML and MUST report clean: that is the regression this profile guards
            # (UML-DD-14).
            validate_shacl \
                "$REPO_ROOT/modelingLanguages/uml/uml-onto.ttl,$REPO_ROOT/examples/uml-example.ttl" \
                "$core_shapes" \
                "$REPO_ROOT/modelingLanguages/uml/uml-shapes.ttl" \
                "$REPO_ROOT/modelingLanguages/uml/uml-onto.ttl" \
                "$REPO_ROOT/core/core-onto.ttl"
            ;;
        uml-publication)
            # Same data against the opt-in publication shapes, which DO require a
            # language-tagged label — but only on the classes a reader navigates by name.
            # The transitions and the reply message stay unlabelled and must still pass.
            validate_shacl \
                "$REPO_ROOT/modelingLanguages/uml/uml-onto.ttl,$REPO_ROOT/examples/uml-example.ttl" \
                "$core_shapes" \
                "$REPO_ROOT/modelingLanguages/uml/uml-shapes.ttl" \
                "$REPO_ROOT/modelingLanguages/uml/uml-publication-shapes.ttl" \
                "$REPO_ROOT/modelingLanguages/uml/uml-onto.ttl" \
                "$REPO_ROOT/core/core-onto.ttl"
            ;;
        arch-decision)
            # Ontology plus the reference example: the ontology on its own carries
            # only the DecisionState individuals, so the example is what exercises
            # the Decision, Issue, Option and QAS shapes.
            validate_shacl \
                "$REPO_ROOT/extensions/arch-decision/arch-decision-onto.ttl,$REPO_ROOT/examples/extensions/decisions-example.ttl" \
                "$core_shapes" \
                "$REPO_ROOT/extensions/arch-decision/arch-decision-shapes.ttl"
            ;;
        arch-processes)
            # Ontology plus two examples: the ontology carries the canonical stage
            # individuals; ACME exercises ap:atLifecycleStage assignment with an
            # organisation-specific stage set, and the review board process the
            # process types themselves, elements since 0.2.0.
            validate_shacl \
                "$REPO_ROOT/extensions/processes/archProcesses.ttl,$REPO_ROOT/examples/acme-corp/acme-tax.ttl,$REPO_ROOT/examples/acme-corp/acme-model.ttl,$REPO_ROOT/examples/extensions/processes-example.ttl" \
                "$core_shapes" \
                "$REPO_ROOT/extensions/processes/archProcesses-shapes.ttl"
            ;;
        togaf)
            # The TOGAF 10 ontology, then the Atlas Bank example. The shapes target instances:
            # every element has a name, and a relationship runs between two entity types that
            # the Enterprise Metamodel's table of relationships relates. The example is what
            # exercises them.
            #
            # togaf10-onto and core-onto are shapes documents as well, because RDF4J reads the
            # rdfs:subClassOf closure for sh:targetClass and sh:class from the shapes graph.
            #
            # core-shapes is not loaded, so the example's views are not checked. Its view rules
            # need the viewpoints as data, and its ViewpointCompletenessShape then reports every
            # viewpoint of togaf-vp.ttl, because none of them names a concern
            # (arch:viewpointFramesConcern). ShaclSail fails on a result of any severity, so the
            # profile cannot pass with them. Once the TOGAF viewpoints name their concerns, the
            # profile can load core-shapes, with togaf-vp.ttl as data before the example.
            validate_shacl \
                "$REPO_ROOT/frameworks/togaf/10/togaf10-onto.ttl,$REPO_ROOT/examples/atlas-bank/atlas-model.ttl" \
                "$REPO_ROOT/frameworks/togaf/togaf-shapes.ttl" \
                "$REPO_ROOT/frameworks/togaf/10/togaf10-onto.ttl" \
                "$REPO_ROOT/core/core-onto.ttl"
            ;;
        *)
            echo "Unknown profile: $profile (available: $PROFILES)"
            return 2
            ;;
    esac
}

run_all_profiles() {
    echo ""
    echo "═══ SHACL Validation (all profiles) ═══"
    echo ""
    local errors=0
    for p in $PROFILES; do
        echo "── $p ──"
        if ! run_profile "$p"; then
            errors=$((errors + 1))
        fi
        echo ""
    done
    echo "SHACL: $(echo $PROFILES | wc -w | tr -d ' ') profiles checked, $errors errors."
    return $errors
}

# ── Model questions ──────────────────────────────────────────────
#
# Every model question of the core question set and a language's, asked of that
# language's example model (examples/<language>-questions-example.ttl): in named
# graphs and merged, on the model as written and with its inferable core and
# abstract types added. The four must agree, and each case of the expected file
# must hold (QuestionRunner). Once for ArchiMate 4.0, once for ArchiMate 3.2.

# ask_questions <example name> <language documents…>
ask_questions() {
    local example="$1"; shift
    local documents=()
    for document in "$@"; do documents+=("$REPO_ROOT/$document"); done
    java -cp "$(classpath):$BUILD_DIR" \
        "$RDF4J_LOGGING" \
        QuestionRunner \
        "--expect=$REPO_ROOT/examples/$example.expected.tsv" \
        "--model=$REPO_ROOT/examples/$example.ttl" \
        "$REPO_ROOT/core/core-onto.ttl" \
        "$REPO_ROOT/core/core-questions.ttl" \
        "${documents[@]}" 2>&1 \
        | grep -vE '^[0-9]{2}:[0-9]{2}:[0-9]{2}'
    return "${PIPESTATUS[0]}"
}

validate_questions() {
    echo "═══ Model Questions ═══"
    local failed=0
    echo ""
    echo "── ArchiMate 4.0 ──"
    ask_questions archimate4-questions-example \
        modelingLanguages/archimate/4.0/archimate4-onto.ttl \
        modelingLanguages/archimate/4.0/archimate4-viewpoints.ttl \
        modelingLanguages/archimate/4.0/archimate4-questions.ttl || failed=$((failed + 1))
    echo ""
    echo "── ArchiMate 3.2 ──"
    ask_questions archimate3.2-questions-example \
        modelingLanguages/archimate/3.2/archimate3.2-onto.ttl \
        modelingLanguages/archimate/3.2/archimate3.2-viewpoints.ttl \
        modelingLanguages/archimate/3.2/archimate3.2-questions.ttl || failed=$((failed + 1))
    return $failed
}

# ── CI mode ──────────────────────────────────────────────────────

# ── Order of relationship strength ───────────────────────────────
#
# Each ArchiMate taxonomy publishes the order as skos:OrderedCollection lists
# (:StructuralStrength, :DependencyStrength, weakest first), and the derivation
# rules have it written into every rule that takes the weaker of two
# relationships, from the generator's STRUCTURAL and DEPENDENCY lists. This
# checks that the two say the same, by the relationships' predicates.

validate_strength() {
    echo "═══ Relationship Strength ═══"
    echo ""
    local builddir="$BUILD_DIR" errors=0 expected actual version tax onto
    if ! command -v python3 >/dev/null 2>&1; then
        echo "  ✗ Relationship strength validation requires python3; install Python 3 and rerun." >&2
        return 1
    fi
    # run_ci collects failures with ||, which disables errexit inside this function.
    # A failed generator load is an execution error, not an empty order to compare.
    if ! expected=$(python3 -I -B - "$SCRIPT_DIR/generate-archimate-derivation-rules.py" <<'EOF'
import importlib.util, sys
spec = importlib.util.spec_from_file_location('generator', sys.argv[1])
generator = importlib.util.module_from_spec(spec)
spec.loader.exec_module(generator)
local = lambda predicate: predicate.split(':', 1)[1]
print('StructuralStrength', *map(local, generator.STRUCTURAL))
print('DependencyStrength', *map(local, generator.DEPENDENCY))
EOF
); then
        echo "  ✗ Could not read relationship strength from generate-archimate-derivation-rules.py." >&2
        return 1
    fi
    expected=$(echo "$expected" | sort)
    local query='PREFIX skos: <http://www.w3.org/2004/02/skos/core#>
PREFIX rdf:  <http://www.w3.org/1999/02/22-rdf-syntax-ns#>
PREFIX arch: <https://meta.linked.archi/core#>
SELECT ?collection ?predicate (COUNT(?earlier) AS ?position) WHERE {
  VALUES ?name { "StructuralStrength" "DependencyStrength" }
  ?collection a skos:OrderedCollection ; skos:memberList/rdf:rest* ?node .
  FILTER(STRENDS(STR(?collection), CONCAT("#", ?name)))
  ?node rdf:first ?class .
  ?class arch:unqualifiedForm ?predicate .
  ?collection skos:memberList/rdf:rest* ?earlier .
  ?earlier rdf:rest* ?node .
} GROUP BY ?collection ?predicate ORDER BY ?collection ?position'
    for version in 4.0 3.2; do
        if [ "$version" = 4.0 ]; then
            tax="$REPO_ROOT/modelingLanguages/archimate/4.0/archimate4-tax.ttl"
            onto="$REPO_ROOT/modelingLanguages/archimate/4.0/archimate4-onto.ttl"
        else
            tax="$REPO_ROOT/modelingLanguages/archimate/3.2/archimate3.2-tax.ttl"
            onto="$REPO_ROOT/modelingLanguages/archimate/3.2/archimate3.2-onto.ttl"
        fi
        actual=$(java -cp "$(classpath):$builddir" "$RDF4J_LOGGING" SparqlQuery --inline "$query" "$tax" "$onto" 2>/dev/null \
            | awk -F '\t' 'NR > 1 {
                  n = split($1, c, /[#\/]/); m = split($2, p, /[#\/]/)
                  if (c[n] != current) { if (line != "") print line; current = c[n]; line = c[n] }
                  line = line " " p[m]
              } END { if (line != "") print line }' | sort)
        if [ "$actual" = "$expected" ]; then
            echo "  ✓ ArchiMate $version: the taxonomy's order of strength is the derivation rules'"
        else
            echo "  ✗ ArchiMate $version: the taxonomy and the derivation rules order strength differently"
            echo "      taxonomy:         $(echo "$actual" | tr '\n' ';')"
            echo "      derivation rules: $(echo "$expected" | tr '\n' ';')"
            errors=$((errors + 1))
        fi
    done
    return $errors
}

# ── Order of proposal ────────────────────────────────────────────
#
# A language's manifest names the orders a modelling tool proposes its
# relationships in (arch:relationshipProposalOrder); they are in its taxonomy.
# One with no arch:domainIncludes or arch:rangeIncludes is the general order;
# the others apply to the elements of the classes they name, or of their
# subclasses (core's rule). For each ArchiMate version this checks that:
#   1. every collection the manifest names lists relationship types only;
#   2. each scoped one lists only relationships the relationship tables permit
#      between some elements of the classes it names;
#   3. the manifest names one general order;
#   4. every scoped collection in the taxonomy is one the manifest names;
#   5. the general order is the specification's — the category array
#      (:RelationshipOrder), each category in its own array's order — with
#      association, the one to use where no other fits, last.

validate_proposal_order() {
    echo "═══ Relationship Proposal Order ═══"
    echo ""
    local builddir="$BUILD_DIR" errors=0 problems version dir prefix general expected
    local query='PREFIX skos: <http://www.w3.org/2004/02/skos/core#>
PREFIX rdf:  <http://www.w3.org/1999/02/22-rdf-syntax-ns#>
PREFIX rdfs: <http://www.w3.org/2000/01/rdf-schema#>
PREFIX arch: <https://meta.linked.archi/core#>
SELECT DISTINCT ?subject ?member ?problem WHERE {
  {
    ?metamodel arch:relationshipProposalOrder ?subject .
    ?subject skos:memberList/rdf:rest*/rdf:first ?member .
    FILTER NOT EXISTS { ?member arch:unqualifiedForm ?any }
    BIND("is not a relationship type" AS ?problem)
  } UNION {
    ?metamodel arch:relationshipProposalOrder ?subject .
    ?subject skos:memberList/rdf:rest*/rdf:first ?member .
    ?member arch:unqualifiedForm ?predicate .
    FILTER EXISTS { ?subject arch:domainIncludes|arch:rangeIncludes ?named }
    FILTER NOT EXISTS {
      ?predicate ?permittedBy ?annotation .
      FILTER(STRENDS(STR(?permittedBy), "#permittedBy"))
      ?source ?annotation ?target .
      FILTER(NOT EXISTS { ?subject arch:domainIncludes ?someSource }
             || EXISTS { ?subject arch:domainIncludes ?sourceClass . ?source rdfs:subClassOf* ?sourceClass })
      FILTER(NOT EXISTS { ?subject arch:rangeIncludes ?someTarget }
             || ?target IN (arch:Element, arch:ModelConcept)
             || EXISTS { ?subject arch:rangeIncludes ?targetClass . ?target rdfs:subClassOf* ?targetClass })
    }
    BIND("is permitted between no elements the collection names" AS ?problem)
  } UNION {
    ?subject a arch:Metamodel .
    FILTER NOT EXISTS {
      ?subject arch:relationshipProposalOrder ?general .
      FILTER NOT EXISTS { ?general arch:domainIncludes|arch:rangeIncludes ?scope }
    }
    BIND("names no general order" AS ?problem)
  } UNION {
    ?subject arch:relationshipProposalOrder ?one, ?member .
    FILTER(STR(?one) < STR(?member))
    FILTER NOT EXISTS { ?one arch:domainIncludes|arch:rangeIncludes ?oneScope }
    FILTER NOT EXISTS { ?member arch:domainIncludes|arch:rangeIncludes ?otherScope }
    BIND("names a second general order" AS ?problem)
  } UNION {
    ?subject a skos:OrderedCollection ; arch:domainIncludes|arch:rangeIncludes ?scoped .
    FILTER NOT EXISTS { ?someMetamodel arch:relationshipProposalOrder ?subject }
    BIND("is scoped, and no manifest names it" AS ?problem)
  }
}'
    local general_query='PREFIX skos: <http://www.w3.org/2004/02/skos/core#>
PREFIX rdf:  <http://www.w3.org/1999/02/22-rdf-syntax-ns#>
PREFIX arch: <https://meta.linked.archi/core#>
SELECT ?member (COUNT(?earlier) AS ?position) WHERE {
  ?metamodel arch:relationshipProposalOrder ?general .
  FILTER NOT EXISTS { ?general arch:domainIncludes|arch:rangeIncludes ?scope }
  ?general skos:memberList/rdf:rest* ?node .
  ?node rdf:first ?member .
  ?general skos:memberList/rdf:rest* ?earlier .
  ?earlier rdf:rest* ?node .
} GROUP BY ?member ORDER BY ?position'
    # The categories in the order of the array that lists them, each category's relationship types in the
    # order of its own array — or, for a category with one type and no array, that one.
    local categories_query='PREFIX skos:     <http://www.w3.org/2004/02/skos/core#>
PREFIX rdf:      <http://www.w3.org/1999/02/22-rdf-syntax-ns#>
PREFIX iso-thes: <http://purl.org/iso25964/skos-thes#>
PREFIX arch:     <https://meta.linked.archi/core#>
SELECT ?categoryPosition ?position ?member WHERE {
  {
    SELECT ?category (COUNT(?earlierCategory) AS ?categoryPosition) WHERE {
      ?categories a iso-thes:ThesaurusArray ; skos:memberList/rdf:rest* ?categoryNode .
      ?categoryNode rdf:first ?category .
      FILTER EXISTS { ?category skos:narrower ?type . ?type arch:unqualifiedForm ?typePredicate }
      ?categories skos:memberList/rdf:rest* ?earlierCategory .
      ?earlierCategory rdf:rest* ?categoryNode .
    } GROUP BY ?category
  }
  {
    SELECT ?category ?member (COUNT(?earlier) AS ?position) WHERE {
      ?array iso-thes:superOrdinate ?category ; skos:memberList/rdf:rest* ?node .
      ?node rdf:first ?member .
      ?array skos:memberList/rdf:rest* ?earlier .
      ?earlier rdf:rest* ?node .
    } GROUP BY ?category ?member
  } UNION {
    ?category skos:narrower ?member .
    ?member arch:unqualifiedForm ?memberPredicate .
    FILTER NOT EXISTS { ?anyArray iso-thes:superOrdinate ?category }
    BIND(1 AS ?position)
  }
}'
    local local_name='{ n = split($0, part, /[#\/]/); print part[n] }'
    for version in 4.0 3.2; do
        dir="$REPO_ROOT/modelingLanguages/archimate/$version"
        prefix=$([ "$version" = 4.0 ] && echo archimate4 || echo archimate3.2)
        local files=("$dir/$prefix-metamodel.ttl" "$dir/$prefix-tax.ttl" "$dir/$prefix-onto.ttl" "$dir/$prefix-relationship-tables.ttl")
        problems=$(java -cp "$(classpath):$builddir" "$RDF4J_LOGGING" SparqlQuery --inline "$query" "${files[@]}" 2>/dev/null \
            | awk -F '\t' 'NR > 1 { n = split($1, c, /[#\/]/); m = split($2, r, /[#\/]/)
                                    print c[n] (m > 0 && r[m] != "" ? ": " r[m] : "") " " $3 }')
        general=$(java -cp "$(classpath):$builddir" "$RDF4J_LOGGING" SparqlQuery --inline "$general_query" "${files[@]}" 2>/dev/null \
            | awk -F '\t' 'NR > 1 { print $1 }' | awk "$local_name" | tr '\n' ' ')
        expected=$(java -cp "$(classpath):$builddir" "$RDF4J_LOGGING" SparqlQuery --inline "$categories_query" "${files[@]}" 2>/dev/null \
            | awk -F '\t' 'NR > 1 { print $1 "\t" $2 "\t" $3 }' | sort -t "$(printf '\t')" -k1,1n -k2,2n | cut -f3 \
            | awk "$local_name" | awk '$0 == "Association" { last = $0; next } { print } END { if (last != "") print last }' \
            | tr '\n' ' ')
        if [ -z "$general" ] || [ "$general" != "$expected" ]; then
            problems=$(printf '%s\n%s' "$problems" "the general order is not the specification's, association last
          general:  $general
          expected: $expected" | sed '/^$/d')
        fi
        if [ -z "$problems" ]; then
            echo "  ✓ ArchiMate $version: the manifest names one general order, the specification's with association last, and scoped ones the tables permit"
        else
            echo "  ✗ ArchiMate $version:"
            echo "$problems" | sed 's/^/      /'
            errors=1
        fi
    done
    return $errors
}

# ── Thesaurus arrays ─────────────────────────────────────────────
#
# An iso-thes:ThesaurusArray with an iso-thes:superOrdinate puts the concepts
# narrower than that concept in order (the ArchiMate taxonomies' :DomainOrder,
# :LayerOrder, :AspectOrder). The classification stays in skos:broader, so the
# two can drift apart: this checks that each array lists every concept narrower
# than its superordinate, once, and nothing else. Every source is loaded at once,
# as a concept may be placed under the superordinate from another document.
# Each branch of the query repeats the array's pattern: a FILTER is scoped to its
# own group, so one written against variables bound outside it would not see them.

validate_arrays() {
    echo "═══ Thesaurus Arrays ═══"
    echo ""
    local builddir="$BUILD_DIR" files=() dir rows arrays problems
    for dir in core extensions modelingLanguages frameworks standards examples crossmappings; do
        [ -d "$REPO_ROOT/$dir" ] || continue
        while IFS= read -r f; do files+=("$f"); done \
            < <(find "$REPO_ROOT/$dir" -name '*.ttl' -not -path '*/.venv/*' | sort)
    done
    local query='PREFIX skos:     <http://www.w3.org/2004/02/skos/core#>
PREFIX rdf:      <http://www.w3.org/1999/02/22-rdf-syntax-ns#>
PREFIX iso-thes: <http://purl.org/iso25964/skos-thes#>
SELECT DISTINCT ?array ?concept ?problem WHERE {
  {
    ?array a iso-thes:ThesaurusArray ; iso-thes:superOrdinate ?parent .
    BIND("" AS ?problem)
  } UNION {
    ?array a iso-thes:ThesaurusArray ; iso-thes:superOrdinate ?parent .
    { ?concept skos:broader ?parent } UNION { ?parent skos:narrower ?concept }
    FILTER NOT EXISTS { ?array skos:member ?concept }
    FILTER NOT EXISTS { ?array skos:memberList/rdf:rest*/rdf:first ?concept }
    BIND("is narrower than the array'"'"'s superordinate concept but not listed" AS ?problem)
  } UNION {
    ?array a iso-thes:ThesaurusArray ; iso-thes:superOrdinate ?parent .
    { ?array skos:member ?concept } UNION { ?array skos:memberList/rdf:rest*/rdf:first ?concept }
    FILTER NOT EXISTS { ?concept skos:broader ?parent }
    FILTER NOT EXISTS { ?parent skos:narrower ?concept }
    BIND("is listed but not narrower than the array'"'"'s superordinate concept" AS ?problem)
  } UNION {
    ?array a iso-thes:ThesaurusArray ; iso-thes:superOrdinate ?parent ; skos:memberList/rdf:rest* ?cell .
    ?cell rdf:first ?concept ; rdf:rest+ ?later .
    ?later rdf:first ?concept .
    BIND("is listed more than once" AS ?problem)
  }
} ORDER BY ?array ?concept'
    # run_ci collects failures with ||, which disables errexit inside this function.
    if ! rows=$(java -cp "$(classpath):$builddir" "$RDF4J_LOGGING" SparqlQuery --inline "$query" "${files[@]}" 2>/dev/null); then
        echo "  ✗ The thesaurus array query failed." >&2
        return 1
    fi
    rows=$(printf '%s\n' "$rows" | awk -F '\t' '$1 ~ /^https?:\/\//')
    arrays=$(printf '%s\n' "$rows" | awk -F '\t' '$3 == "" || $3 == "\"\"" { print $1 }' | sort -u | grep -c . || true)
    problems=$(printf '%s\n' "$rows" | awk -F '\t' '$3 != "" && $3 != "\"\"" {
        n = split($1, a, /[#\/]/); m = split($2, c, /[#\/]/); gsub(/"/, "", $3)
        print a[n] " (" $1 "): " c[m] " " $3 }')
    if [ -z "$problems" ]; then
        echo "  ✓ $arrays arrays each list exactly the concepts narrower than their superordinate concept"
        return 0
    fi
    echo "  ✗ Thesaurus arrays out of step with their superordinate concept:"
    printf '%s\n' "$problems" | sed 's/^/      /'
    return 1
}

# ── Typed hierarchy ──────────────────────────────────────────────
#
# A taxonomy may type its hierarchical links with ISO 25964's relations
# (iso-thes:broaderGeneric, narrowerPartitive, …), each written next to the
# skos:broader or skos:narrower it refines, so that a tool reading SKOS alone
# still sees the hierarchy. The ArchiMate 4.0 and 3.2 taxonomies do. This checks
# the two stay in step: once any concept of a scheme carries a typed link, each
# skos:broader and skos:narrower of its concepts has one ISO 25964 type next to
# it, and each typed link has its SKOS link. Schemes that type nothing are left
# alone. As in validate_arrays, each branch repeats its own pattern.

validate_hierarchy() {
    echo "═══ Typed Hierarchy ═══"
    echo ""
    local builddir="$BUILD_DIR" files=() dir rows links problems
    for dir in core extensions modelingLanguages frameworks standards examples crossmappings; do
        [ -d "$REPO_ROOT/$dir" ] || continue
        while IFS= read -r f; do files+=("$f"); done \
            < <(find "$REPO_ROOT/$dir" -name '*.ttl' -not -path '*/.venv/*' | sort)
    done
    local query='PREFIX skos:     <http://www.w3.org/2004/02/skos/core#>
PREFIX iso-thes: <http://purl.org/iso25964/skos-thes#>
SELECT DISTINCT ?concept ?other ?problem WHERE {
  {
    VALUES ?typed { iso-thes:broaderGeneric iso-thes:broaderPartitive iso-thes:broaderInstantial
                    iso-thes:narrowerGeneric iso-thes:narrowerPartitive iso-thes:narrowerInstantial }
    ?concept ?typed ?other .
    BIND("" AS ?problem)
  } UNION {
    ?concept skos:inScheme ?scheme ; skos:broader ?other .
    FILTER EXISTS {
      VALUES ?typed { iso-thes:broaderGeneric iso-thes:broaderPartitive iso-thes:broaderInstantial
                      iso-thes:narrowerGeneric iso-thes:narrowerPartitive iso-thes:narrowerInstantial }
      ?sibling skos:inScheme ?scheme ; ?typed ?any .
    }
    FILTER NOT EXISTS {
      VALUES ?type { iso-thes:broaderGeneric iso-thes:broaderPartitive iso-thes:broaderInstantial }
      ?concept ?type ?other .
    }
    BIND("skos:broader with no ISO 25964 type next to it" AS ?problem)
  } UNION {
    ?concept skos:inScheme ?scheme ; skos:narrower ?other .
    FILTER EXISTS {
      VALUES ?typed { iso-thes:broaderGeneric iso-thes:broaderPartitive iso-thes:broaderInstantial
                      iso-thes:narrowerGeneric iso-thes:narrowerPartitive iso-thes:narrowerInstantial }
      ?sibling skos:inScheme ?scheme ; ?typed ?any .
    }
    FILTER NOT EXISTS {
      VALUES ?type { iso-thes:narrowerGeneric iso-thes:narrowerPartitive iso-thes:narrowerInstantial }
      ?concept ?type ?other .
    }
    BIND("skos:narrower with no ISO 25964 type next to it" AS ?problem)
  } UNION {
    VALUES ?type { iso-thes:broaderGeneric iso-thes:broaderPartitive iso-thes:broaderInstantial }
    ?concept ?type ?other .
    FILTER NOT EXISTS { ?concept skos:broader ?other }
    BIND("a typed broader link with no skos:broader next to it" AS ?problem)
  } UNION {
    VALUES ?type { iso-thes:narrowerGeneric iso-thes:narrowerPartitive iso-thes:narrowerInstantial }
    ?concept ?type ?other .
    FILTER NOT EXISTS { ?concept skos:narrower ?other }
    BIND("a typed narrower link with no skos:narrower next to it" AS ?problem)
  } UNION {
    VALUES (?first ?second) {
      (iso-thes:broaderGeneric iso-thes:broaderPartitive) (iso-thes:broaderGeneric iso-thes:broaderInstantial)
      (iso-thes:broaderPartitive iso-thes:broaderInstantial)
      (iso-thes:narrowerGeneric iso-thes:narrowerPartitive) (iso-thes:narrowerGeneric iso-thes:narrowerInstantial)
      (iso-thes:narrowerPartitive iso-thes:narrowerInstantial)
    }
    ?concept ?first ?other ; ?second ?other .
    BIND("two ISO 25964 types for one link" AS ?problem)
  }
} ORDER BY ?concept ?other'
    # run_ci collects failures with ||, which disables errexit inside this function.
    if ! rows=$(java -cp "$(classpath):$builddir" "$RDF4J_LOGGING" SparqlQuery --inline "$query" "${files[@]}" 2>/dev/null); then
        echo "  ✗ The typed hierarchy query failed." >&2
        return 1
    fi
    rows=$(printf '%s\n' "$rows" | awk -F '\t' '$1 ~ /^https?:\/\//')
    links=$(printf '%s\n' "$rows" | awk -F '\t' '$3 == "" || $3 == "\"\"" { print $1 " " $2 }' | sort -u | grep -c . || true)
    problems=$(printf '%s\n' "$rows" | awk -F '\t' '$3 != "" && $3 != "\"\"" {
        n = split($1, a, /[#\/]/); m = split($2, o, /[#\/]/); gsub(/"/, "", $3)
        print a[n] " → " o[m] " (" $1 "): " $3 }')
    if [ -z "$problems" ]; then
        echo "  ✓ $links typed hierarchical links, each next to its SKOS link, and no SKOS link of a typed taxonomy left untyped"
        return 0
    fi
    echo "  ✗ Typed hierarchy out of step with SKOS:"
    printf '%s\n' "$problems" | sed 's/^/      /'
    return 1
}

run_ci() {
    local total_errors=0

    validate_syntax_all || total_errors=$((total_errors + $?))
    echo ""
    validate_shapes_documents || total_errors=$((total_errors + $?))
    echo ""
    validate_registration || total_errors=$((total_errors + $?))
    echo ""
    validate_references || total_errors=$((total_errors + $?))
    echo ""
    validate_crossmappings || total_errors=$((total_errors + $?))
    echo ""
    validate_crossmapping_queries || total_errors=$((total_errors + $?))
    echo ""
    validate_strength || total_errors=$((total_errors + $?))
    echo ""
    validate_proposal_order || total_errors=$((total_errors + $?))
    echo ""
    validate_arrays || total_errors=$((total_errors + $?))
    echo ""
    validate_hierarchy || total_errors=$((total_errors + $?))
    echo ""
    validate_questions || total_errors=$((total_errors + $?))
    run_all_profiles || total_errors=$((total_errors + $?))

    echo ""
    echo "═══════════════════════════════════════"
    if [ $total_errors -eq 0 ]; then
        echo "  ✓ All validations passed."
    else
        echo "  ✗ $total_errors validation(s) failed."
    fi
    echo "═══════════════════════════════════════"
    return $total_errors
}

# ── Main ─────────────────────────────────────────────────────────

main() {
    download_sdk
    compile_tools

    if [ $# -eq 0 ]; then
        validate_syntax_all
        exit $?
    fi

    case "$1" in
        --syntax)
            shift
            [ $# -eq 0 ] && { echo "Usage: validate.sh --syntax <file.ttl>"; exit 2; }
            if validate_syntax_file "$1"; then
                echo "  ✓ $1"
            else
                echo "  ✗ $1"
                exit 1
            fi
            ;;
        --shacl)
            shift
            [ $# -eq 0 ] && { echo "Usage: validate.sh --shacl <profile|all|data.ttl> [shapes...]"; exit 2; }
            if [ "$1" = "all" ]; then
                run_all_profiles
                exit $?
            elif [ $# -eq 1 ] && [[ ! "$1" == *.ttl ]]; then
                run_profile "$1"
                exit $?
            else
                validate_shacl "$@"
                exit $?
            fi
            ;;
        --shapes-documents)
            validate_shapes_documents
            exit $?
            ;;
        --registration)
            validate_registration
            exit $?
            ;;
        --references)
            validate_references
            exit $?
            ;;
        --crossmappings)
            validate_crossmappings
            exit $?
            ;;
        --crossmapping-queries)
            validate_crossmapping_queries
            exit $?
            ;;
        --strength)
            validate_strength
            exit $?
            ;;
        --proposal-order)
            validate_proposal_order
            exit $?
            ;;
        --arrays)
            validate_arrays
            exit $?
            ;;
        --hierarchy)
            validate_hierarchy
            exit $?
            ;;
        --questions)
            validate_questions
            exit $?
            ;;
        --ci)
            run_ci
            exit $?
            ;;
        --help|-h)
            cat <<EOF
Linked.Archi Ontology Validation (RDF4J ${RDF4J_VERSION})

Usage:
  validate.sh                              Syntax-check all .ttl files
  validate.sh --syntax <file.ttl>          Syntax-check one file
  validate.sh --shacl <profile>            SHACL validate a preset profile
  validate.sh --shacl all                  SHACL validate all presets
  validate.sh --shacl <data> <shapes...>   SHACL validate custom files
  validate.sh --shapes-documents           Check every document with SHACL shapes names its graph (owl:Ontology)
  validate.sh --registration               Check docgen-index.yaml against the sources
  validate.sh --references                 Check every referenced IRI is declared somewhere
  validate.sh --crossmappings              Check the mapping documents and the manifests' generated registrations
  validate.sh --crossmapping-queries       Run the queries beside the mappings over their test models and check what they give
  validate.sh --strength                   Check ArchiMate's order of strength: taxonomy vs derivation rules
  validate.sh --proposal-order             Check ArchiMate's order of proposal against the relationship tables
  validate.sh --arrays                     Check each thesaurus array lists exactly the concepts under its superordinate
  validate.sh --hierarchy                  Check each typed (ISO 25964) hierarchical link sits next to its SKOS link
  validate.sh --questions                  Ask every model question of its example model and check the answers
  validate.sh --ci                         Full CI run (syntax + shapes documents + registration + references + crossmappings + crossmapping queries + strength + proposal order + arrays + hierarchy + questions + SHACL)

Profiles: $PROFILES

Exit codes: 0 = pass, 1 = fail, 2 = usage error
EOF
            ;;
        *)
            echo "Unknown option: $1 (try --help)"
            exit 2
            ;;
    esac
}

main "$@"
