#!/usr/bin/env bash
# ─────────────────────────────────────────────────────────────────
# The ArchiMate derivation rules against the specification's relationship tables (Appendix B.5)
#
# A model with one element of each type and every relationship the tables print in upper case —
# permitted directly — is derived from, and what the rules derive compared with what the tables print
# in lower case — permitted as a derivation — between different types.
#
# Left out: Grouping and Location — most of the tables' relationships to and from them are not derived
# but allowed by Appendix B.6 (a grouping may be the source or target of any relationship, grouping
# and location may aggregate any concept) and added to the tables in lower case; with them, the 4.0
# comparison lists 330 more such differences and the run takes over an hour; the derivation examples
# cover them.
#
# The tables' case comes from the relationship matrices, read from the specifications: 4.0's from its
# table images, 3.2's from its PDF's text. The matrices are not distributed with the repositories:
# ARCHIMATE_MATRICES names their folder, else it is archimate/ next to this script. (The matrix the
# 3.2 shapes are generated from, the Archi tool's, has the same letters but no case. Alberto D.
# Mendoza's transcription of the 3.2 tables, https://github.com/AlbertoDMendoza/archimate_ontology,
# has the case, but differs from the specification's in 184 letters between element types other than
# Grouping and Location — an artifact realizes a data object directly in the specification, by
# derivation in the transcription — which turned 221 relationships the rules derive from direct ones
# into differences.)
#
# Passes when nothing the rules derive is outside the tables, and what the tables print as derived
# that the rules do not derive is exactly examples/archimate<version>-derivation-tables.differences.tsv
# — relationships reached only through a potential one, which the rules do not take as a premise, and
# those that need two elements of a type.
#
# Too slow for the build (a quarter of an hour for 4.0, longer for 3.2): run it when the rules, their
# generator or the relationship matrix change.
#
# Usage:      .scripts/check-archimate-derivation-tables.sh [4.0|3.2]     (default 4.0)
#             in an assembled tree
# Requires:   Java 25+ (see rdf4j-env.sh), python3, the relationship matrices
# Exit code:  0 = passed, 1 = differs, 2 = usage, or no matrix
# ─────────────────────────────────────────────────────────────────
set -euo pipefail

SCRIPT_DIR="$(cd "$(dirname "$0")" && pwd)"
REPO_ROOT="$(cd "$SCRIPT_DIR/.." && pwd)"
source "$SCRIPT_DIR/rdf4j-env.sh"

SPEC="${1:-4.0}"
MATRICES="${ARCHIMATE_MATRICES:-$SCRIPT_DIR/archimate}"
WORK="$(mktemp -d)"
trap 'rm -rf "$WORK"' EXIT

case "$SPEC" in
    4.0)
        DIR="$REPO_ROOT/modelingLanguages/archimate/4.0"
        RULES="$DIR/archimate4-derivation-rules.ttl"
        DATA="$DIR/archimate4-onto.ttl,$DIR/archimate4-relationship-tables.ttl"
        NAMESPACE="https://meta.linked.archi/archimate4/onto#"
        MATRIX="$MATRICES/relationships-4.0.xml"
        DIFFERENCES="$REPO_ROOT/examples/archimate4-derivation-tables.differences.tsv"
        ;;
    3.2)
        DIR="$REPO_ROOT/modelingLanguages/archimate/3.2"
        RULES="$DIR/archimate3.2-derivation-rules.ttl"
        DATA="$DIR/archimate3.2-onto.ttl,$DIR/archimate3.2-relationship-tables.ttl"
        NAMESPACE="https://meta.linked.archi/archimate3/onto#"
        MATRIX="$MATRICES/relationships-3.2.xml"
        DIFFERENCES="$REPO_ROOT/examples/archimate3.2-derivation-tables.differences.tsv"
        ;;
    *)
        echo "Usage: $0 [4.0|3.2]" >&2
        exit 2
        ;;
esac

if [ ! -f "$MATRIX" ]; then
    echo "No relationship matrix at $MATRIX: set ARCHIMATE_MATRICES to the matrices' folder (see .scripts/README.md)." >&2
    exit 2
fi

download_sdk
mkdir -p "$BUILD_DIR"
javac -d "$BUILD_DIR" -cp "$(classpath)" "$SCRIPT_DIR/DeriveRules.java" 2>&1 | grep -v '^Note:' || true

# The model, and the tables' cells: one element per type, the direct relationships asserted.
python3 - "$MATRIX" "$WORK" "$NAMESPACE" <<'EOF'
import sys
import xml.etree.ElementTree as ET
LEFT_OUT = {'Grouping', 'Location'}
RELATIONSHIPS = {'a': ['accesses'], 'c': ['composedOf'], 'f': ['flowsTo'], 'i': ['assignedTo'],
                 'n': ['influences'], 'o': ['associatedWith'], 'r': ['realizes'], 's': ['specializes'],
                 't': ['triggers'], 'v': ['serves']}
matrix, work, namespace = sys.argv[1:]
root = ET.parse(matrix).getroot()
letters = {ch.lower() for t in root.iter('target') for ch in t.get('relations', '')}
# 4.0's tables have one letter, g, for aggregation and composition; 3.2's have c and g.
RELATIONSHIPS['g'] = ['aggregates'] if 'c' in letters else ['aggregates', 'composedOf']
types, cells = set(), []
for source in root.iter('source'):
    for target in source.findall('target'):
        a, b = source.get('concept'), target.get('concept')
        if a in LEFT_OUT or b in LEFT_OUT:
            continue
        types |= {a, b}
        for letter in target.get('relations'):
            for p in RELATIONSHIPS[letter.lower()]:
                cells.append((a, p, b, 'direct' if letter.isupper() else 'derived'))
with open(f'{work}/model.ttl', 'w') as out:
    out.write(f'@prefix am: <{namespace}> .\n@prefix : <https://model.example.com/archimate-tables/> .\n\n')
    out.writelines(f':{t} a am:{t} .\n' for t in sorted(types))
    out.writelines(f':{a} am:{p} :{b} .\n' for a, p, b, kind in cells if kind == 'direct')
with open(f'{work}/tables.tsv', 'w') as out:
    out.writelines(f'{a} {p} {b} {kind}\n' for a, p, b, kind in cells)
print(f'{len(types)} element types; {sum(k == "direct" for *_, k in cells)} direct relationships asserted')
EOF

echo "Deriving (a quarter of an hour or more) ..."
java -Xmx8g "$RDF4J_LOGGING" -cp "$BUILD_DIR:$(classpath)" DeriveRules \
    "$RULES" "$WORK/model.ttl,$DATA,$REPO_ROOT/core/core-onto.ttl" > "$WORK/derived.txt"
grep '^Derived' "$WORK/derived.txt"
if [ -n "${KEEP_DERIVED:-}" ]; then cp "$WORK/derived.txt" "$KEEP_DERIVED"; cp "$WORK/tables.tsv" "$KEEP_DERIVED.tables"; fi

# What the rules derived against what the tables print.
python3 - "$WORK/tables.tsv" "$WORK/derived.txt" "$DIFFERENCES" <<'EOF'
import os
import sys
tables_path, derived_path, differences_path = sys.argv[1:]
tables = {}
for line in open(tables_path):
    a, p, b, kind = line.split()
    if a != b:                        # one element per type: a relationship to its own type is a loop
        tables[(a, p, b)] = kind
derived = {}
for line in open(derived_path):
    x = line.split()
    if len(x) > 5 and x[5] == '<-' and derived.get((x[2], x[3], x[4])) != 'Valid':
        derived[(x[2], x[3], x[4])] = x[1]
expected = set()
if os.path.exists(differences_path):
    expected = {tuple(line.split()) for line in open(differences_path) if line.strip() and not line.startswith('#')}
table_derived = {r for r, kind in tables.items() if kind == 'derived'}
valid = {r for r, c in derived.items() if c == 'Valid'}
potential = set(derived) - valid
outside = set(derived) - set(tables)
missing = table_derived - set(derived)
print(f'The tables print {len(table_derived)} relationships between different types as derived: '
      f'{len(table_derived & valid)} derived as valid, {len(table_derived & potential)} as potential, '
      f'{len(missing)} not derived.')
failed = False
for r in sorted(outside):
    print('✗ derived, outside the tables:', ' '.join(r), f'({derived[r]})'); failed = True
for r in sorted(missing - expected):
    print('✗ derived in the tables, not by the rules:', ' '.join(r)); failed = True
for r in sorted(expected - missing):
    print('✗ listed as a difference, but derived now:', ' '.join(r)); failed = True
if failed:
    sys.exit(1)
print(f'✓ Nothing derived outside the tables; the {len(missing)} not derived are the listed differences.')
EOF

# Passed: recorded, so that the pre-commit hook (.githooks/) knows the check is not due.
"$SCRIPT_DIR/derivation-tables-due.sh" --passed "$SPEC"
