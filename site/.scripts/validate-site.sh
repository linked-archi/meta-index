#!/usr/bin/env bash
set -u

SITEMAP_URL="${1:-https://meta.linked.archi/sitemap.xml}"
TMP_DIR="$(mktemp -d)"
URLS_FILE="$TMP_DIR/urls.txt"
REPORT_FILE="${2:-canonical-report.tsv}"

cleanup() {
  rm -rf "$TMP_DIR"
}
trap cleanup EXIT

echo "Fetching sitemap: $SITEMAP_URL" >&2

curl -fsSL "$SITEMAP_URL" \
  | grep -oE '<loc>[^<]+' \
  | sed 's#<loc>##' \
  | sort -u > "$URLS_FILE"

TOTAL="$(wc -l < "$URLS_FILE" | tr -d ' ')"

if [ "$TOTAL" = "0" ]; then
  echo "ERROR: No URLs found in sitemap." >&2
  exit 1
fi

echo "Found $TOTAL URLs" >&2

printf "url\tfinal_url\tstatus\tredirects\thtml_canonical_count\thtml_canonical\thttp_canonical_count\thttp_canonical\tresult\n" > "$REPORT_FILE"

i=0
failures=0

while IFS= read -r url; do
  i=$((i + 1))
  echo "[$i/$TOTAL] $url" >&2

  HEADERS_FILE="$TMP_DIR/headers.txt"
  BODY_FILE="$TMP_DIR/body.html"

  curl -k -sSL \
    -D "$HEADERS_FILE" \
    -o "$BODY_FILE" \
    -A "canonical-validator/1.0" \
    "$url"

  curl_exit=$?

  if [ "$curl_exit" -ne 0 ]; then
    printf "%s\t\tCURL_ERROR\t\t0\t\t0\t\tFAIL: curl error %s\n" "$url" "$curl_exit" >> "$REPORT_FILE"
    failures=$((failures + 1))
    continue
  fi

  final_url="$(curl -k -sSL -o /dev/null -w '%{url_effective}' -A "canonical-validator/1.0" "$url")"
  status="$(curl -k -sSL -o /dev/null -w '%{http_code}' -A "canonical-validator/1.0" "$url")"

  redirects="$(grep -i '^HTTP/' "$HEADERS_FILE" | wc -l | tr -d ' ')"
  redirects=$((redirects - 1))
  if [ "$redirects" -lt 0 ]; then
    redirects=0
  fi

  html_canonicals="$TMP_DIR/html-canonicals.txt"
  http_canonicals="$TMP_DIR/http-canonicals.txt"

  grep -oiE '<link[^>]+rel=["'\'']canonical["'\''][^>]*>' "$BODY_FILE" \
    | sed -nE 's#.*href=["'\'']([^"'\'']+)["'\''].*#\1#Ip' \
    > "$html_canonicals" || true

  grep -i '^link:' "$HEADERS_FILE" \
    | grep -i 'rel="?canonical"?' \
    | sed -nE 's#.*<([^>]+)>.*#\1#p' \
    > "$http_canonicals" || true

  html_count="$(wc -l < "$html_canonicals" | tr -d ' ')"
  http_count="$(wc -l < "$http_canonicals" | tr -d ' ')"

  html_canonical="$(paste -sd ',' "$html_canonicals")"
  http_canonical="$(paste -sd ',' "$http_canonicals")"

  result="OK"

  if [ "$status" -lt 200 ] || [ "$status" -ge 400 ]; then
    result="FAIL: bad status"
  elif [ "$html_count" -eq 0 ] && [ "$http_count" -eq 0 ]; then
    result="FAIL: no canonical"
  elif [ "$html_count" -gt 1 ]; then
    result="FAIL: multiple HTML canonicals"
  elif [ "$http_count" -gt 1 ]; then
    result="FAIL: multiple HTTP canonicals"
  elif [ "$html_count" -eq 1 ] && [ "$http_count" -eq 1 ] && [ "$html_canonical" != "$http_canonical" ]; then
    result="FAIL: HTML and HTTP canonical differ"
  elif [ "$html_count" -eq 1 ] && [ "$html_canonical" != "$final_url" ]; then
    result="WARN: HTML canonical differs from final URL"
  elif [ "$http_count" -eq 1 ] && [ "$http_canonical" != "$final_url" ]; then
    result="WARN: HTTP canonical differs from final URL"
  fi

  if echo "$result" | grep -q '^FAIL'; then
    failures=$((failures + 1))
  fi

  printf "%s\t%s\t%s\t%s\t%s\t%s\t%s\t%s\t%s\n" \
    "$url" \
    "$final_url" \
    "$status" \
    "$redirects" \
    "$html_count" \
    "$html_canonical" \
    "$http_count" \
    "$http_canonical" \
    "$result" >> "$REPORT_FILE"

done < "$URLS_FILE"

echo "" >&2
echo "Report written to: $REPORT_FILE" >&2

echo "" >&2
echo "Summary:" >&2
cut -f9 "$REPORT_FILE" | tail -n +2 | sort | uniq -c >&2

if [ "$failures" -gt 0 ]; then
  echo "" >&2
  echo "Validation completed with $failures failure(s)." >&2
  exit 1
fi

echo "" >&2
echo "Validation completed with no hard failures." >&2
exit 0