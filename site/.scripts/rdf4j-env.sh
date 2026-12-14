# ─────────────────────────────────────────────────────────────────
# RDF4J and Java for the validation and query tools.
#
# Sourced by validate.sh, sparql-query.sh, check-archimate-derivation-tables.sh and
# docgen/generate-docs.sh, after they set SCRIPT_DIR. One place for the version, so they cannot
# drift apart.
#
#   RDF4J_VERSION   the SDK the tools compile and run against. 6.x reads and queries RDF 1.2
#                   (triple terms, rdf:reifies) and SPARQL 1.2, and needs Java 25. The SDK is
#                   downloaded once into .lib/ (CI caches it) and checked against RDF4J_SDK_SHA256.
#   RDF4J_LIB       an SDK's lib directory to use instead of downloading one, such as one already
#                   on this machine. Used only when it holds this version.
#   JAVA_HOME       a JDK to use. Without one of at least JAVA_MIN, macOS's java_home is asked
#                   for one; failing that, the run stops and says so.
# ─────────────────────────────────────────────────────────────────

RDF4J_VERSION="6.1.0"
RDF4J_SDK_SHA256="e3ce9f36e512b0935618281e7a9ae1ad927aa3c064e52a08ae15638c5f67a9db"
JAVA_MIN=25
LIB_DIR="$SCRIPT_DIR/.lib/$RDF4J_VERSION"
BUILD_DIR="$SCRIPT_DIR/.build/$RDF4J_VERSION"   # classes compiled against this version
RDF4J_LOGGING="-Dlogback.configurationFile=$SCRIPT_DIR/logback.xml"   # warnings and errors only
RDF4J_SDK_URLS=(
    "https://ftp.osuosl.org/pub/eclipse/rdf4j/eclipse-rdf4j-${RDF4J_VERSION}-sdk.zip"
    "https://www.eclipse.org/downloads/download.php?file=/rdf4j/eclipse-rdf4j-${RDF4J_VERSION}-sdk.zip&r=1"
)

# A file's SHA-256: sha256sum on Linux, shasum on macOS.
sha256() {
    if command -v sha256sum >/dev/null 2>&1; then sha256sum "$1"; else shasum -a 256 "$1"; fi | awk '{ print $1 }'
}

# The major version of a java executable, or 0.
java_major() {
    "$1" -XshowSettings:properties -version 2>&1 \
        | awk -F'= ' '/java.specification.version/ { split($2, v, "."); print v[1]; found = 1 } END { if (!found) print 0 }'
}

# Put a Java of at least JAVA_MIN first on PATH: the one on PATH, JAVA_HOME's, or macOS's java_home's.
ensure_java() {
    local current home
    current=$(command -v java >/dev/null 2>&1 && java_major java || echo 0)
    [ "$current" -ge "$JAVA_MIN" ] && return
    for home in "${JAVA_HOME:-}" "$( /usr/libexec/java_home -v "${JAVA_MIN}+" 2>/dev/null || true )"; do
        if [ -n "$home" ] && [ -x "$home/bin/java" ] && [ "$(java_major "$home/bin/java")" -ge "$JAVA_MIN" ]; then
            export JAVA_HOME="$home"
            export PATH="$home/bin:$PATH"
            return
        fi
    done
    echo "RDF4J ${RDF4J_VERSION} needs Java ${JAVA_MIN} or later; found Java ${current}. Set JAVA_HOME to a JDK ${JAVA_MIN}+." >&2
    exit 2
}

# The SDK's lib directory: RDF4J_LIB when it holds this version, else a download of it.
sdk_lib() {
    if [ -n "${RDF4J_LIB:-}" ] && compgen -G "$RDF4J_LIB/rdf4j-*-${RDF4J_VERSION}.jar" >/dev/null; then
        echo "$RDF4J_LIB"
    else
        echo "$LIB_DIR/lib"
    fi
}

download_sdk() {
    ensure_java
    [ -d "$(sdk_lib)" ] && return
    mkdir -p "$LIB_DIR"
    local zip="$LIB_DIR/rdf4j-sdk.zip" url
    echo "Downloading Eclipse RDF4J ${RDF4J_VERSION} SDK ..." >&2
    for url in "${RDF4J_SDK_URLS[@]}"; do
        curl -fsSL "$url" -o "$zip" && [ "$(sha256 "$zip")" = "$RDF4J_SDK_SHA256" ] && break
        rm -f "$zip"
    done
    if [ ! -f "$zip" ]; then
        echo "The RDF4J ${RDF4J_VERSION} SDK could not be downloaded with the expected SHA-256." >&2
        exit 2
    fi
    echo "Extracting ..." >&2
    unzip -qo "$zip" "eclipse-rdf4j-${RDF4J_VERSION}/lib/*" -d "$LIB_DIR"
    mv "$LIB_DIR/eclipse-rdf4j-${RDF4J_VERSION}/lib" "$LIB_DIR/lib"
    rm -rf "$LIB_DIR/eclipse-rdf4j-${RDF4J_VERSION}" "$zip"
    echo "RDF4J SDK ready." >&2
}

classpath() {
    local cp="" f
    for f in "$(sdk_lib)"/*.jar; do
        [ -z "$cp" ] && cp="$f" || cp="$cp:$f"
    done
    echo "$cp"
}
