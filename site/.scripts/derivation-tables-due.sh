#!/usr/bin/env bash
# ─────────────────────────────────────────────────────────────────
# Whether the ArchiMate derivation table check is due
#
# The check (check-archimate-derivation-tables.sh) is slow — a quarter of an hour for 4.0, three
# quarters for 3.2 — so the build does not run it: it is run by hand when one of its inputs changes.
# Its inputs: the relationship matrices, the shapes and derivation-rule generators, DeriveRules, the
# check itself, and the documented differences in examples/. This records the inputs the check last
# passed on, and says which version is due: one whose inputs have changed since the last commit and
# are not the ones it passed on.
#
# The check runs in an assembled tree and records there, in .scripts/.build/; when the tree is under
# the repository's build/ (build/<name>/tree, as the README assembles it), in build/ as well, where
# the record outlives the tree. Asked from the repository — there this script is
# site/.scripts/derivation-tables-due.sh — it reads the records in build/. A tree assembled
# elsewhere keeps its record to itself: copy it to build/.
#
# The matrices are not in the repository: ARCHIMATE_MATRICES names their folder, else it is
# archimate/ next to this script. When the folder can be read they are compared with the ones the
# check passed on; when it cannot, they are left out. A change to a matrix alone is not seen here,
# as git does not track it: run the check after one.
#
# Usage:
#   derivation-tables-due.sh [--staged]   name each version that is due — its inputs changed in the
#                                         working tree, or with --staged in the index; exit 1 when one
#                                         is, 0 otherwise. The pre-commit hook (.githooks/) runs it.
#   derivation-tables-due.sh --passed V   record that the check passed on version V's inputs as they
#                                         are; the check calls it when it passes.
# ─────────────────────────────────────────────────────────────────
set -uo pipefail

# site/ in the repository, the root of an assembled tree.
ROOT="$(cd "$(dirname "$0")/.." && pwd -P)" || exit 0
MATRICES="${ARCHIMATE_MATRICES:-$ROOT/.scripts/archimate}"
case "$MATRICES" in /*) ;; *) MATRICES="$PWD/$MATRICES" ;; esac

# git is asked from where the caller is: a hook's environment names the repository and the index
# from the top of the working tree, and moving away from it would lose them. A caller outside the
# repository is moved into it.
top="$(git rev-parse --show-toplevel 2>/dev/null)"
case "$ROOT/" in "${top:-/nowhere}"/*) ;; *) cd "$ROOT" || exit 0 ;; esac

COMMON=(.scripts/check-archimate-derivation-tables.sh
        .scripts/DeriveRules.java
        .scripts/generate-archimate-derivation-rules.py)

# The inputs in the repository, by their paths in the tree, which are those under site/.
tracked() {
    case "$1" in
        4.0) printf '%s\n' "${COMMON[@]}" \
                 .scripts/generate-archimate4-shapes.py \
                 examples/archimate4-derivation-tables.differences.tsv ;;
        3.2) printf '%s\n' "${COMMON[@]}" \
                 .scripts/generate-archimate-shapes.py \
                 examples/archimate3.2-derivation-tables.differences.tsv ;;
    esac
}

# The matrices a version's tables are generated and checked from.
matrices() {
    case "$1" in
        4.0) echo relationships-4.0.xml ;;
        3.2) printf '%s\n' relationships-3.2.xml relationships-3.2-archi.xml ;;
    esac
}

# Each input's content hash, as git computes it. A matrix is named by its file, wherever its folder is.
fingerprint() {
    tracked "$1" | while read -r f; do
        echo "$(git hash-object "$ROOT/$f" 2>/dev/null || echo missing) $f"
    done
}
matrix_fingerprint() {
    matrices "$1" | while read -r f; do
        echo "$(git hash-object "$MATRICES/$f" 2>/dev/null || echo missing) archimate/$f"
    done
}

if [ "${1:-}" = "--passed" ]; then
    record="$ROOT/.scripts/.build/derivation-tables-$2.passed"
    mkdir -p "$ROOT/.scripts/.build" && { fingerprint "$2"; matrix_fingerprint "$2"; } > "$record"
    # A tree under the repository's build/: there as well.
    build="$(cd "$ROOT/../.." 2>/dev/null && pwd -P)"
    if [ "$(basename "$build")" = build ] && [ -f "$build/../build.py" ]; then
        cp "$record" "$build/"
    fi
    exit 0
fi

# Whether the check passed on a version's inputs as they are: a record has them.
passed() {
    local now now_matrices record
    now="$(fingerprint "$1")"
    now_matrices=
    [ -d "$MATRICES" ] && now_matrices="$(matrix_fingerprint "$1")"
    for record in "$ROOT/.scripts/.build/derivation-tables-$1.passed" "$ROOT/../build/derivation-tables-$1.passed"; do
        [ -f "$record" ] || continue
        [ "$(grep -v ' archimate/' "$record")" = "$now" ] || continue
        [ -z "$now_matrices" ] || [ "$(grep ' archimate/' "$record")" = "$now_matrices" ] || continue
        return 0
    done
    return 1
}

due=0
for spec in 4.0 3.2; do
    paths=()
    while read -r f; do paths+=("$ROOT/$f"); done < <(tracked "$spec")
    if [ "${1:-}" = "--staged" ]; then
        changed=$(git diff --cached --name-only -- "${paths[@]}" 2>/dev/null)
    else
        changed=$(git status --porcelain -- "${paths[@]}" 2>/dev/null | cut -c4-)
    fi
    [ -z "$changed" ] && continue
    passed "$spec" && continue
    due=1
    minutes=$([ "$spec" = 4.0 ] && echo 15 || echo 45)
    echo "The ArchiMate $spec derivation table check is due — changed: $(echo $changed)."
    echo "  Run .scripts/check-archimate-derivation-tables.sh $spec in an assembled tree (about $minutes minutes); see site/.scripts/README.md."
done
exit $due
