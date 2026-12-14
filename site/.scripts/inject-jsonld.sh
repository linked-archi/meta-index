#!/usr/bin/env bash
# ─────────────────────────────────────────────────────────────────
# Inject JSON-LD structured data into WIDOCO-generated HTML pages.
#
# For each index-en.html that has a sibling ontology.ttl, extracts
# metadata (title, description, version, modified, namespace, prefix)
# and injects a <script type="application/ld+json"> block before </head>.
#
# Usage: .scripts/inject-jsonld.sh <public-dir>
# ─────────────────────────────────────────────────────────────────
set -euo pipefail

PUBLIC="${1:-.}"
PUBLIC="${PUBLIC%/}"
SITE="https://meta.linked.archi"
COUNT=0

# Extract a single-line quoted value from a TTL file
# Handles both single-line "..." and multi-line '''...''' values
extract_value() {
    local file="$1" prop="$2"
    local val

    # First try single-line extraction
    val=$(grep -m1 "$prop" "$file" 2>/dev/null \
        | grep -v "rdf:type" \
        | sed -E 's/.*"([^"]+)".*/\1/' \
        | sed 's/@en$//' \
        | sed 's/ *;$//' \
        | sed 's/ *\.$//' \
        | sed 's/^[[:space:]]*//' \
        | sed 's/[[:space:]]*$//') || true

    # If single-line extraction failed or returned raw syntax, try prefixed form
    if [ -z "$val" ] || echo "$val" | grep -qE '^<http|"""'; then
        # Try prefixed form (e.g., dc:description, dce:description, dcterms:description)
        local short_prop
        short_prop=$(echo "$prop" | sed -E 's|.*/([^/]+)$|\1|')
        val=$(grep -m1 ":${short_prop}" "$file" 2>/dev/null \
            | grep -v "rdf:type" \
            | grep -v "@prefix" \
            | sed -E 's/.*"([^"]+)".*/\1/' \
            | sed 's/@en$//' \
            | sed 's/ *;$//' \
            | sed 's/ *\.$//' \
            | sed 's/^[[:space:]]*//' \
            | sed 's/[[:space:]]*$//') || true
    fi

    # Skip if extraction returned raw TTL syntax or triple-quotes
    if [ -z "$val" ] || echo "$val" | grep -qE '^<http|"""'; then
        val=""
    fi
    # Clean up triple-quote artifacts
    val=$(echo "$val" | sed "s/^'''//;s/'''$//")
    echo "$val"
}

find "$PUBLIC" -name 'index-en.html' | grep -v 'https:' | sort | while IFS= read -r html_file; do
    dir=$(dirname "$html_file")
    ttl_file="$dir/ontology.ttl"

    # Only process if there's a sibling ontology.ttl
    [ -f "$ttl_file" ] || continue

    # Skip if already injected (idempotency)
    grep -q '"Dataset"' "$html_file" 2>/dev/null && continue

    # Extract metadata
    title=$(extract_value "$ttl_file" "dc/elements/1.1/title")
    desc=$(extract_value "$ttl_file" "dc/elements/1.1/description")
    version=$(extract_value "$ttl_file" "owl:versionInfo")
    modified=$(extract_value "$ttl_file" "dc/terms/modified")
    ns_uri=$(extract_value "$ttl_file" "vann/preferredNamespaceUri")

    # Skip if no title
    [ -z "$title" ] && continue

    # Derive URL path
    path="${dir#$PUBLIC}"
    [[ "$path" != /* ]] && path="/$path"

    # Escape special characters for JSON
    json_title=$(echo "$title" | sed 's/"/\\"/g')
    json_desc=$(echo "$desc" | sed 's/"/\\"/g' | cut -c1-300)

    # Build JSON-LD block and write to temp file
    tmpfile=$(mktemp)
    {
        printf '<script type="application/ld+json">'
        printf '{"@context":"https://schema.org"'
        printf ',"@type":"Dataset"'
        printf ',"name":"%s"' "$json_title"
        [ -n "$json_desc" ] && printf ',"description":"%s"' "$json_desc"
        printf ',"url":"%s%s"' "$SITE" "$path"
        [ -n "$version" ] && printf ',"version":"%s"' "$version"
        [ -n "$modified" ] && printf ',"dateModified":"%s"' "$modified"
        [ -n "$ns_uri" ] && printf ',"identifier":"%s"' "$ns_uri"
        printf ',"encodingFormat":"text/turtle"'
        printf ',"license":"https://creativecommons.org/licenses/by/4.0/"'
        printf ',"publisher":{"@type":"Organization","name":"Linked.Archi","url":"https://linked.archi"}'
        printf ',"creator":{"@type":"Person","name":"Kalin Maldzhanski","url":"https://linked.zone#me"}'
        printf ',"inLanguage":"en"'
        printf '}'
        printf '</script>'
    } > "$tmpfile"

    # Inject before </head>
    perl -i -pe "
        BEGIN { open(F, '<', '$tmpfile') or die; \$block = do { local \$/; <F> }; close F; }
        s|</head>|\$block</head>|;
    " "$html_file"
    rm -f "$tmpfile"
    COUNT=$((COUNT + 1))
done

# Count how many were actually injected (subshell COUNT doesn't propagate)
injected=$(grep -rl "application/ld+json" "$PUBLIC" --include='index-en.html' 2>/dev/null | wc -l | tr -d ' ')
echo "JSON-LD injected into $injected ontology pages."
