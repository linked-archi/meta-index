#!/usr/bin/env bash
# render-diagrams.sh — Renders all .d2 diagram sources to SVG
# Uses D2 (https://d2lang.com/) with the ELK layout engine for clean hierarchical diagrams.
#
# Usage, in the repository, where the SVGs are committed:
#   site/.scripts/render-diagrams.sh          # render all .d2 files
#   site/.scripts/render-diagrams.sh --watch  # watch for changes and re-render
#
# Prerequisites:
#   brew install d2
#
# The script finds all .d2 files under doc/assets/diagrams/ and renders them
# to .svg in the same directory. The SVGs are committed to the repo so that
# mkdocs can serve them without a build step.

set -euo pipefail

SCRIPT_DIR="$(cd "$(dirname "${BASH_SOURCE[0]}")" && pwd)"
ROOT_DIR="$(cd "$SCRIPT_DIR/.." && pwd)"
DIAGRAMS_DIR="$ROOT_DIR/doc/assets/diagrams"

# D2 rendering options
LAYOUT="elk"
THEME="0"   # Neutral Default (light background, clean typography)
PAD="20"

# Colors for output
GREEN='\033[0;32m'
YELLOW='\033[0;33m'
RED='\033[0;31m'
NC='\033[0m' # No Color

sed_replacement() {
    # Text for the replacement half of a sed "s|…|…|": there "&" is the text matched, so a title with
    # "&" (written "&amp;" by then) would come out mangled. Escapes it, the backslash and the delimiter.
    printf '%s' "$1" | sed -e 's/[\\&|]/\\&/g'
}

inject_svg_metadata() {
    # Injects <title>, <desc>, role="img", and aria-label into the SVG for SEO and accessibility.
    # Reads metadata from the first two comment lines in the .d2 source:
    #   # title: Diagram Title
    #   # desc: A longer description for screen readers and search engines.
    # Falls back to a humanized filename if no metadata comments are present.
    local svg_file="$1"
    local d2_file="$2"

    # Extract title from "# title: ..." comment
    local title
    title=$(grep -m1 '^# title:' "$d2_file" 2>/dev/null | sed 's/^# title: *//' || true)

    # Extract description from "# desc: ..." comment
    local desc
    desc=$(grep -m1 '^# desc:' "$d2_file" 2>/dev/null | sed 's/^# desc: *//' || true)

    # Fallback: humanize filename
    if [[ -z "$title" ]]; then
        local basename
        basename=$(basename "$d2_file" .d2)
        title=$(echo "$basename" | sed 's/-/ /g' | awk '{for(i=1;i<=NF;i++) $i=toupper(substr($i,1,1)) substr($i,2)}1')
    fi

    # Escape XML special characters
    title="${title//&/&amp;}"
    title="${title//</&lt;}"
    title="${title//>/&gt;}"
    desc="${desc//&/&amp;}"
    desc="${desc//</&lt;}"
    desc="${desc//>/&gt;}"

    # Inject role="img" and aria-label on the root <svg> element
    sed -i '' "s|<svg xmlns|<svg role=\"img\" aria-label=\"$(sed_replacement "$title")\" xmlns|" "$svg_file"

    # Inject <title> and <desc> after the first <svg ...> opening tag
    # We target the inner nested <svg that D2 generates (the second one)
    local title_block="<title>${title}</title>"
    if [[ -n "$desc" ]]; then
        title_block="${title_block}<desc>${desc}</desc>"
    fi

    # Insert after the first <rect> (background) element — inside the inner SVG
    sed -i '' "s|stroke-width=\"0\" />|stroke-width=\"0\" />$(sed_replacement "$title_block")|" "$svg_file"
}

render_file() {
    local d2_file="$1"
    local svg_file="${d2_file%.d2}.svg"
    local rel_path="${d2_file#$ROOT_DIR/}"

    # Skip if SVG is newer than source
    if [[ -f "$svg_file" && "$svg_file" -nt "$d2_file" ]]; then
        echo -e "  ${YELLOW}skip${NC}  $rel_path (up to date)"
        return 0
    fi

    if d2 --layout "$LAYOUT" --theme "$THEME" --pad "$PAD" "$d2_file" "$svg_file" 2>/dev/null; then
        inject_svg_metadata "$svg_file" "$d2_file"
        echo -e "  ${GREEN}done${NC}  $rel_path → $(basename "$svg_file")"
    else
        echo -e "  ${RED}FAIL${NC}  $rel_path"
        return 1
    fi
}

render_all() {
    local count=0
    local failed=0

    echo "Rendering D2 diagrams → SVG"
    echo "  layout: $LAYOUT | theme: $THEME | pad: ${PAD}px"
    echo ""

    while IFS= read -r -d '' d2_file; do
        render_file "$d2_file" || ((failed++))
        ((count++))
    done < <(find "$DIAGRAMS_DIR" -name "*.d2" -print0 | sort -z)

    echo ""
    if [[ $failed -eq 0 ]]; then
        echo -e "${GREEN}✓${NC} Rendered $count diagram(s), 0 failures"
    else
        echo -e "${RED}✗${NC} Rendered $count diagram(s), $failed failure(s)"
        exit 1
    fi
}

# Watch mode: re-render on file changes
watch_mode() {
    echo "Watching $DIAGRAMS_DIR for .d2 changes (Ctrl+C to stop)..."
    echo ""
    render_all

    if command -v fswatch &>/dev/null; then
        fswatch -e ".*" -i "\\.d2$" "$DIAGRAMS_DIR" | while read -r changed; do
            echo ""
            echo "Changed: ${changed#$ROOT_DIR/}"
            render_file "$changed"
        done
    else
        echo ""
        echo -e "${YELLOW}Note:${NC} Install fswatch for file watching: brew install fswatch"
        echo "  Falling back to polling (every 2s)..."
        while true; do
            sleep 2
            render_all
        done
    fi
}

# Force mode: re-render everything regardless of timestamps
force_mode() {
    echo "Force-rendering all D2 diagrams → SVG"
    echo "  layout: $LAYOUT | theme: $THEME | pad: ${PAD}px"
    echo ""

    local count=0
    local failed=0

    while IFS= read -r -d '' d2_file; do
        local svg_file="${d2_file%.d2}.svg"
        local rel_path="${d2_file#$ROOT_DIR/}"

        if d2 --layout "$LAYOUT" --theme "$THEME" --pad "$PAD" "$d2_file" "$svg_file" 2>/dev/null; then
            inject_svg_metadata "$svg_file" "$d2_file"
            echo -e "  ${GREEN}done${NC}  $rel_path → $(basename "$svg_file")"
        else
            echo -e "  ${RED}FAIL${NC}  $rel_path"
            ((failed++))
        fi
        ((count++))
    done < <(find "$DIAGRAMS_DIR" -name "*.d2" -print0 | sort -z)

    echo ""
    if [[ $failed -eq 0 ]]; then
        echo -e "${GREEN}✓${NC} Rendered $count diagram(s), 0 failures"
    else
        echo -e "${RED}✗${NC} Rendered $count diagram(s), $failed failure(s)"
        exit 1
    fi
}

case "${1:-}" in
    --watch|-w)
        watch_mode
        ;;
    --force|-f)
        force_mode
        ;;
    --help|-h)
        echo "Usage: $0 [--watch|--force|--help]"
        echo ""
        echo "  (no args)   Render all .d2 files (skip if SVG is up to date)"
        echo "  --watch     Watch for changes and re-render"
        echo "  --force     Re-render all, ignoring timestamps"
        echo "  --help      Show this help"
        ;;
    *)
        render_all
        ;;
esac
