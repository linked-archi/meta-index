#!/usr/bin/env bash
# ─────────────────────────────────────────────────────────────────
# Generate llms.txt and llms-full.txt from templates + ontology metadata.
#
# Scans published ontology.ttl files for dc:title, dc:description,
# owl:versionInfo, dcterms:modified, vann:preferredNamespacePrefix,
# and vann:preferredNamespaceUri. Injects the extracted data into
# the .tmpl files to produce the final output.
#
# Usage: .scripts/generate-llms-txt.sh <public-dir>
#
# Templates:
#   .site-root/llms.txt.tmpl      → <public-dir>/llms.txt
#   .site-root/llms-full.txt.tmpl → <public-dir>/llms-full.txt
# ─────────────────────────────────────────────────────────────────
set -euo pipefail

PUBLIC="${1:-.}"
PUBLIC="${PUBLIC%/}"
SITE="https://meta.linked.archi"
SCRIPT_DIR="$(cd "$(dirname "$0")" && pwd)"
ROOT_DIR="$(cd "$SCRIPT_DIR/.." && pwd)"
TMPL_DIR="$ROOT_DIR/.site-root"

# ── Helper: extract a metadata value from a TTL file ──────────
extract_value() {
    local file="$1" prop="$2"
    local val
    val=$(grep -m1 -E "$prop" "$file" 2>/dev/null \
        | grep -v "rdf:type" \
        | sed -E 's/.*"([^"]+)".*/\1/' \
        | sed 's/@en$//' \
        | sed 's/ *;$//' \
        | sed 's/ *\.$//' \
        | sed 's/^[[:space:]]*//' \
        | sed 's/[[:space:]]*$//') || true
    # If extraction returned raw TTL syntax or an unterminated long string, treat as empty
    if [ -z "$val" ] || echo "$val" | grep -qE "^<http|\"\"\"|'''"; then
        val=""
    fi
    echo "$val"
}

# ── Helper: extract a possibly multi-line string literal ──────
# Most assets write dcterms:description as a Turtle long string ('''...'''),
# often spanning several lines. extract_value only sees one line and bails out on
# the quote delimiter, which left 141 of 184 catalogue entries with no
# description. This reads the whole literal and flattens it to a single line.
extract_long_value() {
    local file="$1" prop="$2"
    # Quote delimiters are passed in as variables so the awk program itself needs
    # no literal quote characters — that keeps it readable inside single quotes.
    awk -v prop="$prop" -v q3="'''" -v d3='"""' -v q1='"' '
        !collecting {
            if (match($0, prop) == 0) next
            rest = substr($0, RSTART + RLENGTH)
            sub(/^[ \t]*/, "", rest)
            if (substr(rest, 1, 3) == q3)      { delim = q3; rest = substr(rest, 4) }
            else if (substr(rest, 1, 3) == d3) { delim = d3; rest = substr(rest, 4) }
            else if (substr(rest, 1, 1) == q1) { delim = q1; rest = substr(rest, 2) }
            else next
            p = index(rest, delim)
            if (p > 0) { print substr(rest, 1, p - 1); exit }   # closes on this line
            out = rest; collecting = 1; next
        }
        collecting {
            p = index($0, delim)
            if (p > 0) { print out " " substr($0, 1, p - 1); exit }
            out = out " " $0
        }
    ' "$file" 2>/dev/null \
        | sed 's/[[:space:]][[:space:]]*/ /g' \
        | sed 's/\\"/"/g' \
        | sed 's/^ //; s/ *$//'
}

# ── Scan ontologies and build metadata ────────────────────────
NAMESPACE_TABLE_FILE=$(mktemp)
ONTOLOGY_LIST_FILE=$(mktemp)
FULL_CATALOG_FILE=$(mktemp)
DATASETS_FILE=$(mktemp)

# Write table header
printf '| Prefix | Namespace | Version | Modified |\n' > "$NAMESPACE_TABLE_FILE"
printf '|--------|-----------|---------|----------|\n' >> "$NAMESPACE_TABLE_FILE"

# ── Collect the TTL document for every generated asset page ───
#
# WIDOCO emits ontology.ttl for OWL ontologies, but SHACL shape documents are
# rendered by a different path that keeps the source filename (for example
# bpmn/onto-shapes/linkedarchi-bpmn-shacl.ttl). Looking only for ontology.ttl
# therefore skipped every shapes asset in the repository. copy-ttl-sources.sh
# adds ontology.ttl to those directories too, but it runs after this script.
#
# So: take ontology.ttl where it exists, otherwise the single .ttl sitting next
# to a generated index page.
CANDIDATES_FILE=$(mktemp)

find "$PUBLIC" -name 'ontology.ttl' | grep -v 'https:' | sort >> "$CANDIDATES_FILE"

find "$PUBLIC" \( -name 'index.html' -o -name 'index-en.html' \) | grep -v 'https:' \
    | sort | while IFS= read -r index_file; do
    asset_dir=$(dirname "$index_file")
    [ -f "$asset_dir/ontology.ttl" ] && continue
    # Exactly one .ttl in the directory — anything else is ambiguous, so skip it
    ttl_count=$(find "$asset_dir" -maxdepth 1 -name '*.ttl' | wc -l | tr -d ' ')
    [ "$ttl_count" = "1" ] || continue
    find "$asset_dir" -maxdepth 1 -name '*.ttl' >> "$CANDIDATES_FILE"
done

sort -u "$CANDIDATES_FILE" | while IFS= read -r ttl_file; do
    # Derive the URL path
    path="${ttl_file#$PUBLIC}"
    [[ "$path" != /* ]] && path="/$path"
    dir_path=$(dirname "$path")

    # Skip empty or root
    [ -z "$dir_path" ] || [ "$dir_path" = "/" ] && continue

    # Extract metadata
    # Assets declare dcterms: (http://purl.org/dc/terms/) per repository conventions.
    # The legacy dc/elements/1.1/ namespace is not used anywhere, so matching on it
    # left every title empty and the "skip if no title" guard below discarded every
    # asset — llms.txt and llms-full.txt shipped with empty placeholders.
    # Match both serialisation styles: WIDOCO writes full IRIs
    # (<http://purl.org/dc/terms/title>) while raw repository sources use the
    # dcterms: prefix. Shape documents are served from the raw source, so both
    # forms occur among the candidates above.
    title=$(extract_value "$ttl_file" "dc/terms/title|dcterms:title")
    desc=$(extract_long_value "$ttl_file" "(dc/terms/description>|dcterms:description)")
    [ -z "$desc" ] && desc=$(extract_value "$ttl_file" "dc/terms/description|dcterms:description")
    version=$(extract_value "$ttl_file" "owl:versionInfo")
    modified=$(extract_value "$ttl_file" "dc/terms/modified|dcterms:modified")
    prefix=$(extract_value "$ttl_file" "vann/preferredNamespacePrefix|vann:preferredNamespacePrefix")
    ns_uri=$(extract_value "$ttl_file" "vann/preferredNamespaceUri|vann:preferredNamespaceUri")

    # Skip if no title (probably not a real ontology)
    [ -z "$title" ] && continue

    # Truncate long descriptions to first sentence
    short_desc=$(echo "$desc" | sed 's/\. .*/\./' | cut -c1-200)

    # Build namespace table entry (only if prefix exists)
    if [ -n "$prefix" ] && [ -n "$ns_uri" ]; then
        printf '| %s: | %s | %s | %s |\n' "$prefix" "$ns_uri" "${version:-—}" "${modified:-—}" >> "$NAMESPACE_TABLE_FILE"
    fi

    # Build llms.txt ontology list (compact)
    printf -- '- [%s](%s%s): %s\n' "$title" "$SITE" "$dir_path" "$short_desc" >> "$ONTOLOGY_LIST_FILE"

    # Build llms-full.txt catalog entry (detailed)
    {
        printf '### %s\n' "$title"
        printf -- '- URL: %s%s\n' "$SITE" "$dir_path"
        printf -- '- HTML: %s%s\n' "$SITE" "$dir_path"
        printf -- '- TTL: %s%s\n' "$SITE" "$path"
        [ -n "$ns_uri" ] && printf -- '- Namespace: %s\n' "$ns_uri"
        [ -n "$prefix" ] && printf -- '- Prefix: %s:\n' "$prefix"
        [ -n "$version" ] && printf -- '- Version: %s\n' "$version"
        [ -n "$modified" ] && printf -- '- Modified: %s\n' "$modified"
        [ -n "$desc" ] && printf -- '- Description: %s\n' "$desc"
        printf '\n'
    } >> "$FULL_CATALOG_FILE"

    # Build JSON-LD dataset entry for _seo-head.html
    # Escape backslashes before quotes, or a value already containing an escaped
    # quote turns into \\" — a literal backslash plus an unescaped quote, which
    # makes the whole JSON-LD block unparseable.
    json_title=$(echo "$title" | sed 's/\\/\\\\/g; s/"/\\"/g')
    json_desc_escaped=$(echo "$short_desc" | sed 's/\\/\\\\/g; s/"/\\"/g')
    {
        printf '        {\n'
        printf '          "@type": "Dataset",\n'
        printf '          "name": "%s",\n' "$json_title"
        [ -n "$json_desc_escaped" ] && printf '          "description": "%s",\n' "$json_desc_escaped"
        printf '          "url": "%s%s",\n' "$SITE" "$dir_path"
        printf '          "encodingFormat": "text/turtle",\n'
        [ -n "$version" ] && printf '          "version": "%s",\n' "$version"
        [ -n "$modified" ] && printf '          "dateModified": "%s",\n' "$modified"
        printf '          "creator": {"@type": "Person", "name": "Kalin Maldzhanski", "url": "https://linked.zone#me"},\n'
        printf '          "license": "https://creativecommons.org/licenses/by/4.0/"\n'
        printf '        }\n'
    } >> "$DATASETS_FILE"

done

rm -f "$CANDIDATES_FILE"

# ── Generate llms.txt ─────────────────────────────────────────
if [ -f "$TMPL_DIR/llms.txt.tmpl" ]; then
    awk \
        -v ns_table_file="$NAMESPACE_TABLE_FILE" \
        -v list_file="$ONTOLOGY_LIST_FILE" \
    '
    /\{\{NAMESPACE_TABLE\}\}/ {
        while ((getline line < ns_table_file) > 0) print line
        close(ns_table_file)
        next
    }
    /\{\{ONTOLOGY_LIST\}\}/ {
        while ((getline line < list_file) > 0) print line
        close(list_file)
        next
    }
    { print }
    ' "$TMPL_DIR/llms.txt.tmpl" > "$PUBLIC/llms.txt"
    echo "Generated: $PUBLIC/llms.txt"
else
    echo "Warning: $TMPL_DIR/llms.txt.tmpl not found, skipping llms.txt"
fi

# ── Generate llms-full.txt ────────────────────────────────────
if [ -f "$TMPL_DIR/llms-full.txt.tmpl" ]; then
    # Generate docs list from MkDocs output
    DOCS_LIST_FILE=$(mktemp)
    if [ -d "$PUBLIC/docs" ]; then
        find "$PUBLIC/docs" -name 'index.html' | sort | while IFS= read -r doc_file; do
            doc_path="${doc_file#$PUBLIC}"
            doc_path="${doc_path%/index.html}"
            [[ "$doc_path" != /* ]] && doc_path="/$doc_path"
            # Skip the root docs index
            [ "$doc_path" = "/docs" ] && continue
            # Extract title from the HTML <title> tag
            doc_title=$(grep -m1 '<title>' "$doc_file" 2>/dev/null \
                | sed -E 's/.*<title>([^<]+)<\/title>.*/\1/' \
                | sed 's/ — Linked.Archi.*//' \
                | sed 's/ - Linked.Archi.*//' \
                | sed 's/^[[:space:]]*//' \
                | sed 's/[[:space:]]*$//') || true
            [ -z "$doc_title" ] && continue
            printf -- '- %s: %s%s/\n' "$doc_title" "$SITE" "$doc_path" >> "$DOCS_LIST_FILE"
        done
    else
        printf -- '- Main docs: %s/docs/\n' "$SITE" > "$DOCS_LIST_FILE"
    fi

    awk \
        -v catalog_file="$FULL_CATALOG_FILE" \
        -v docs_file="$DOCS_LIST_FILE" \
    '
    /\{\{FULL_CATALOG\}\}/ {
        while ((getline line < catalog_file) > 0) print line
        close(catalog_file)
        next
    }
    /\{\{DOCS_LIST\}\}/ {
        while ((getline line < docs_file) > 0) print line
        close(docs_file)
        next
    }
    { print }
    ' "$TMPL_DIR/llms-full.txt.tmpl" > "$PUBLIC/llms-full.txt"
    rm -f "$DOCS_LIST_FILE"
    echo "Generated: $PUBLIC/llms-full.txt"
else
    echo "Warning: $TMPL_DIR/llms-full.txt.tmpl not found, skipping llms-full.txt"
fi

# ── Generate _seo-head.html ────────────────────────────────────
if [ -f "$TMPL_DIR/_seo-head.html.tmpl" ]; then
    TODAY=$(date +%Y-%m-%d)
    # Add commas between dataset entries
    DATASETS_COMMA_FILE=$(mktemp)
    # Each entry ends with "        }\n". Add comma to all "}" lines except the last.
    # Count total "}" lines, add comma to all but the last one.
    total_entries=$(grep -c '^        }$' "$DATASETS_FILE" || echo 0)
    count=0
    while IFS= read -r line; do
        if [[ "$line" == "        }" ]]; then
            count=$((count + 1))
            if [ "$count" -lt "$total_entries" ]; then
                printf '%s,\n' "$line" >> "$DATASETS_COMMA_FILE"
            else
                printf '%s\n' "$line" >> "$DATASETS_COMMA_FILE"
            fi
        else
            printf '%s\n' "$line" >> "$DATASETS_COMMA_FILE"
        fi
    done < "$DATASETS_FILE"

    awk \
        -v datasets_file="$DATASETS_COMMA_FILE" \
        -v today="$TODAY" \
    '
    /\{\{TODAY\}\}/ {
        gsub(/\{\{TODAY\}\}/, today)
        print
        next
    }
    /\{\{DATASETS\}\}/ {
        while ((getline line < datasets_file) > 0) print line
        close(datasets_file)
        next
    }
    { print }
    ' "$TMPL_DIR/_seo-head.html.tmpl" > "$PUBLIC/_seo-head.html"
    rm -f "$DATASETS_COMMA_FILE"
    echo "Generated: $PUBLIC/_seo-head.html"
else
    echo "Warning: $TMPL_DIR/_seo-head.html.tmpl not found, skipping _seo-head.html"
fi

# ── Cleanup ───────────────────────────────────────────────────
rm -f "$NAMESPACE_TABLE_FILE" "$ONTOLOGY_LIST_FILE" "$FULL_CATALOG_FILE" "$DATASETS_FILE"

echo "Done."
