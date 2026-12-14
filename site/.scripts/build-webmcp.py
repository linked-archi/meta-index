#!/usr/bin/env python3
# ─────────────────────────────────────────────────────────────────
# build-webmcp.py — WebMCP tools for meta.linked.archi
#
# WebMCP (https://webmachinelearning.github.io/webmcp/) lets a page
# register JavaScript functions as tools that an AI agent in the
# browser can call. This step gives every published page a small set
# of read-only tools for finding and reading the semantic assets and
# the documentation (.site-assets/webmcp/tools.js lists them).
#
# Runs last in the `pages` job, over the assembled public/ tree:
#
#   1. Index   Parses each public/**/ontology.ttl — the Turtle nginx
#              serves for a namespace, put there by copy-ttl-sources.sh
#              — into public/webmcp/index.json: one record per asset,
#              and one per term it defines under meta.linked.archi:
#              classes, properties, SKOS concepts, SHACL shapes and
#              named individuals such as viewpoints.
#   2. Script  Copies .site-assets/webmcp/tools.js to public/webmcp/.
#   3. Head    Inserts, before </head> of every HTML page (WIDOCO and
#              docgen pages, the MkDocs docs, the root index), a module
#              script tag for tools.js and, when WEBMCP_ORIGIN_TRIAL_TOKEN
#              is set, Chrome's origin trial meta tag. Without a token
#              ordinary visitors' browsers do not expose the API, so
#              clearing the variable and redeploying switches WebMCP off.
#
# The script URL carries a hash of tools.js, index.json and the MkDocs
# search index, because nginx serves .js with a seven-day immutable
# cache. tools.js passes the same value on when it fetches the data.
#
# Idempotent: a page that already loads tools.js is left alone.
# Requires rdflib (requirements.txt).
#
# Usage: .scripts/build-webmcp.py <public-dir>
# ─────────────────────────────────────────────────────────────────

import hashlib
import html
import json
import os
import re
import shutil
import sys
from pathlib import Path

try:
    from rdflib import BNode, Graph, Literal, Namespace, URIRef
    from rdflib.collection import Collection
    from rdflib.namespace import DC, DCTERMS, OWL, RDF, RDFS, SKOS
except ImportError:
    sys.exit("build-webmcp: rdflib is not installed (pip install -r requirements.txt)")

SITE = "https://meta.linked.archi/"
ARCH = Namespace("https://meta.linked.archi/core#")
SH = Namespace("http://www.w3.org/ns/shacl#")
VANN = Namespace("http://purl.org/vocab/vann/")
BIBO = Namespace("http://purl.org/ontology/bibo/")
PROV = Namespace("http://www.w3.org/ns/prov#")
FOAF = Namespace("http://xmlns.com/foaf/0.1/")

REPO = Path(__file__).resolve().parent.parent
TOOLS_JS = REPO / ".site-assets" / "webmcp" / "tools.js"

# Kept short because the index is fetched whole by the browser. The full
# text is one click away on the asset's page.
DEFINITION_MAX = 320
DESCRIPTION_MAX = 300

# A term's kind is the first of its types found here; anything else under
# the site namespace is an individual (a viewpoint, a template, a purpose).
TERM_KINDS = [
    (OWL.Class, "class"),
    (RDFS.Class, "class"),
    (OWL.ObjectProperty, "object-property"),
    (OWL.DatatypeProperty, "datatype-property"),
    (OWL.AnnotationProperty, "annotation-property"),
    (RDF.Property, "property"),
    (SH.NodeShape, "shape"),
    (SH.PropertyShape, "shape"),
    (SKOS.Concept, "concept"),
    (SKOS.Collection, "concept"),
]

# Root resources describe the asset itself, not a term in it.
ASSET_TYPES = {OWL.Ontology, SKOS.ConceptScheme, ARCH.Metamodel}

# Declared for provenance rather than modelling: the books, papers and
# people an ontology header cites as its sources, and PROV activities.
PROVENANCE_TYPES = {
    BIBO.Book, BIBO.Document, BIBO.AcademicArticle, BIBO.Article, BIBO.Report,
    BIBO.Standard, BIBO.Website, PROV.Entity, PROV.Activity, FOAF.Person,
    FOAF.Organization, FOAF.Document, DCTERMS.BibliographicResource,
}

# Cross-language correspondences, such as the documents in crossmappings/
# state between the languages' terms.
MAPPINGS = {
    SKOS.exactMatch: "exactMatch",
    SKOS.closeMatch: "closeMatch",
    SKOS.broadMatch: "broadMatch",
    SKOS.narrowMatch: "narrowMatch",
    SKOS.relatedMatch: "relatedMatch",
    OWL.equivalentClass: "equivalentClass",
    OWL.equivalentProperty: "equivalentProperty",
}

# Instance data rather than vocabulary: listed as assets, but their
# individuals would drown the terms in search.
INSTANCE_KINDS = {"model"}
INSTANCE_PATHS = ("examples/",)

GOOGLE_VERIFICATION = re.compile(r"^google[0-9a-f]+\.html$")
HEAD_END = re.compile(r"</head\s*>", re.IGNORECASE)
ID_ATTR = re.compile(r"""\bid\s*=\s*["']([^"']+)["']""")


def squash(value):
    return re.sub(r"\s+", " ", str(value)).strip()


def clip(value, limit):
    s = squash(value)
    if len(s) <= limit:
        return s
    cut = s[: limit - 1]
    space = cut.rfind(" ")
    if space > limit // 2:
        cut = cut[:space]
    return cut.rstrip(" ,;:") + "…"


def local_name(iri):
    return iri[max(iri.rfind("#"), iri.rfind("/")) + 1:]


def literals(g, subject, *predicates):
    """Literal values in predicate order, English and untagged first."""
    out = []
    for p in predicates:
        values = [o for o in g.objects(subject, p) if isinstance(o, Literal)]
        english = [v for v in values if (v.language or "").lower().startswith("en")]
        untagged = [v for v in values if not v.language]
        others = [v for v in values if v not in english and v not in untagged]
        out.extend(squash(v) for v in english + untagged + others if squash(v))
    return list(dict.fromkeys(out))


def first(g, subject, *predicates):
    values = literals(g, subject, *predicates)
    return values[0] if values else ""


def named(g, subject, *predicates):
    """Named resources, with owl:unionOf lists expanded to their members."""
    out = []
    for p in predicates:
        for o in g.objects(subject, p):
            if isinstance(o, URIRef):
                out.append(str(o))
            elif isinstance(o, BNode):
                for members in g.objects(o, OWL.unionOf):
                    out.extend(str(m) for m in Collection(g, members) if isinstance(m, URIRef))
    return list(dict.fromkeys(out))


def has_type(g, rdf_type):
    return next(g.subjects(RDF.type, rdf_type), None) is not None


# ── Assets ───────────────────────────────────────────────────────


def namespace_of(g, asset_id):
    declared = next((o for o in g.objects(None, VANN.preferredNamespaceUri)), None)
    if declared is not None:
        return str(declared).strip()
    for prefix, uri in g.namespaces():
        if prefix == "" and str(uri).startswith(SITE):
            return str(uri)
    return f"{SITE}{asset_id}#"


def prefix_of(g, namespace):
    declared = next((o for o in g.objects(None, VANN.preferredNamespacePrefix)), None)
    if declared is not None:
        return str(declared).strip()
    for prefix, uri in g.namespaces():
        if prefix and str(uri) == namespace:
            return prefix
    return ""


def root_of(g, namespace):
    for candidate in (namespace, namespace.rstrip("#/")):
        if (URIRef(candidate), None, None) in g:
            return URIRef(candidate)
    holder = next(g.subjects(VANN.preferredNamespaceUri, None), None)
    if holder is not None:
        return holder
    for rdf_type in ASSET_TYPES:
        found = next(g.subjects(RDF.type, rdf_type), None)
        if found is not None:
            return found
    return None


def kind_of(g, root):
    """The asset type, following the file types the ontology conventions define."""
    types = set(g.objects(root, RDF.type)) if root is not None else set()
    # A manifest carries an ontology header and a separate arch:Metamodel
    # instance, so the instance decides.
    if ARCH.Metamodel in types or has_type(g, ARCH.Metamodel):
        return "metamodel"
    if SKOS.ConceptScheme in types:
        return "concept-scheme"
    if OWL.Ontology in types:
        if any(has_type(g, t) for t in (OWL.Class, OWL.ObjectProperty, OWL.DatatypeProperty)):
            return "ontology"
        if has_type(g, SH.NodeShape) or has_type(g, SH.PropertyShape):
            return "shapes"
        if has_type(g, ARCH.Viewpoint):
            return "viewpoints"
        if any(next(g.subject_objects(p), None) for p in MAPPINGS):
            return "mappings"
        return "ontology"
    if has_type(g, ARCH.DeliverableTemplate):
        return "deliverable-templates"
    if has_type(g, ARCH.Model):
        return "model"
    if has_type(g, SKOS.ConceptScheme):
        return "concept-scheme"
    if has_type(g, SH.NodeShape):
        return "shapes"
    if has_type(g, ARCH.Viewpoint):
        return "viewpoints"
    return "other"


def parts_of(g):
    """What a metamodel manifest aggregates, by arch: property: the ontology,
    taxonomy, viewpoints, shapes, templates and reference data it names."""
    parts = {}
    for manifest in g.subjects(RDF.type, ARCH.Metamodel):
        for p, o in g.predicate_objects(manifest):
            if str(p).startswith(str(ARCH)) and isinstance(o, URIRef) and str(o).startswith(SITE):
                parts.setdefault(local_name(str(p)), []).append(str(o))
    return {k: list(dict.fromkeys(v)) for k, v in sorted(parts.items())}


def page_of(directory):
    """The page nginx serves for the directory (`index index.html index-en.html`)."""
    for name in ("index.html", "index-en.html"):
        if (directory / name).is_file():
            return directory / name
    return None


# ── Terms ────────────────────────────────────────────────────────


def terms_of(g, root):
    for subject in set(g.subjects(RDF.type, None)):
        if not isinstance(subject, URIRef) or subject == root:
            continue
        iri = str(subject)
        if not iri.startswith(SITE):
            continue
        types = {t for t in g.objects(subject, RDF.type) if isinstance(t, URIRef)}
        if types & ASSET_TYPES:
            continue
        if types and types <= PROVENANCE_TYPES:
            continue

        kind = next((k for t, k in TERM_KINDS if t in types), "individual")
        labels = literals(g, subject, SKOS.prefLabel, RDFS.label)
        label = labels[0] if labels else local_name(iri)
        record = {"iri": iri, "label": label, "kind": kind}

        if (subject, ARCH.isAbstractClass, None) in g and any(
            str(v).lower() == "true" for v in g.objects(subject, ARCH.isAbstractClass)
        ):
            record["abstract"] = True

        definition = first(g, subject, SKOS.definition, RDFS.comment, DCTERMS.description, SKOS.scopeNote)
        if definition:
            record["def"] = clip(definition, DEFINITION_MAX)

        alt = [a for a in labels[1:] + literals(g, subject, SKOS.altLabel) if a != label]
        if alt:
            record["alt"] = list(dict.fromkeys(alt))[:5]

        fields = {
            "sup": named(g, subject, RDFS.subClassOf, RDFS.subPropertyOf, SKOS.broader),
            "dom": named(g, subject, ARCH.domainIncludes, RDFS.domain),
            "rng": named(g, subject, ARCH.rangeIncludes, RDFS.range),
            "uq": named(g, subject, ARCH.unqualifiedForm),
            "targets": named(g, subject, SH.targetClass),
        }
        if kind == "individual":
            fields["types"] = sorted(str(t) for t in types if t != OWL.NamedIndividual)
        record.update({k: v for k, v in fields.items() if v})

        source = next((str(o) for o in g.objects(subject, DCTERMS.source) if isinstance(o, URIRef)), None)
        if source:
            record["source"] = source
        yield record


def choose(candidates):
    """One record per IRI. The asset owning the IRI's namespace wins; fields
    it lacks are filled from any other file that declares the same term."""
    def owns(c):
        namespace = c["iri"][: max(c["iri"].rfind("#"), c["iri"].rfind("/")) + 1]
        return c["_ns"] == namespace
    ordered = sorted(candidates, key=lambda c: (not owns(c), c["_asset"]))
    chosen = dict(ordered[0])
    for other in ordered[1:]:
        for key, value in other.items():
            if key not in chosen and not key.startswith("_"):
                chosen[key] = value
    return chosen


# ── Build ────────────────────────────────────────────────────────


def build_index(public):
    assets = []
    candidates = {}
    mappings = set()
    problems = []

    for ttl in sorted(public.rglob("ontology.ttl")):
        directory = ttl.parent
        asset_id = directory.relative_to(public).as_posix()
        g = Graph(bind_namespaces="none")
        try:
            g.parse(ttl, format="turtle")
        except Exception as exc:  # a bad file is reported, not fatal
            problems.append(f"{asset_id}/ontology.ttl: {str(exc).splitlines()[0][:160]}")
            continue

        namespace = namespace_of(g, asset_id)
        # WIDOCO output for a file in someone else's namespace lands under
        # a path such as https:/example.com/…; it is not a Linked.Archi asset.
        if not namespace.startswith(SITE):
            continue
        root = root_of(g, namespace)
        kind = kind_of(g, root)
        page = page_of(directory)
        asset = {
            "id": asset_id,
            "ns": namespace,
            "prefix": prefix_of(g, namespace),
            "title": (first(g, root, DCTERMS.title, DC.title, SKOS.prefLabel, RDFS.label) if root is not None else "")
            or asset_id,
            "kind": kind,
            "version": first(g, root, OWL.versionInfo) if root is not None else "",
            "modified": first(g, root, DCTERMS.modified) if root is not None else "",
            "description": clip(first(g, root, DCTERMS.description, DC.description, RDFS.comment), DESCRIPTION_MAX)
            if root is not None
            else "",
            "doc": f"/{asset_id}/" if page else "",
            "formats": [f for f in ("ttl", "jsonld", "owl", "nt") if (directory / f"ontology.{f}").is_file()],
        }
        if kind == "metamodel":
            asset["parts"] = parts_of(g)
        example = asset_id.startswith(INSTANCE_PATHS)
        if example:
            asset["example"] = True
        index = len(assets)
        assets.append(asset)
        asset["_ids"] = set(ID_ATTR.findall(page.read_text(encoding="utf-8", errors="replace"))) if page else set()

        if kind in INSTANCE_KINDS or example:
            continue
        for record in terms_of(g, root):
            record["_asset"] = index
            record["_ns"] = namespace
            candidates.setdefault(record["iri"], []).append(record)
        for predicate, relation in MAPPINGS.items():
            for s, o in g.subject_objects(predicate):
                if isinstance(s, URIRef) and isinstance(o, URIRef) and s != o:
                    mappings.add((str(s), relation, str(o)))

    terms = []
    for iri in sorted(candidates):
        record = choose(candidates[iri])
        asset = assets[record["_asset"]]
        record["asset"] = record.pop("_asset")
        record.pop("_ns")
        if local_name(iri) in asset["_ids"]:
            record["anchor"] = True
        terms.append(record)

    counts = {}
    for t in terms:
        counts[t["asset"]] = counts.get(t["asset"], 0) + 1
    for i, asset in enumerate(assets):
        asset.pop("_ids")
        asset["terms"] = counts.get(i, 0)
        for key in ("version", "modified", "description", "doc", "prefix"):
            if not asset[key]:
                del asset[key]

    # Only correspondences that touch a published term; the other side may be
    # anything, including another vocabulary altogether.
    known = set(candidates)
    mappings = sorted(m for m in mappings if m[0] in known or m[2] in known)

    return {
        "format": 1,
        "site": SITE.rstrip("/"),
        "assets": assets,
        "terms": terms,
        "mappings": [list(m) for m in mappings],
    }, problems


def inject(public, snippet):
    injected = already = 0
    for page in sorted(public.rglob("*.html")):
        if GOOGLE_VERIFICATION.match(page.name):
            continue
        text = page.read_bytes().decode("utf-8", errors="surrogateescape")
        if "/webmcp/tools.js" in text:
            already += 1
            continue
        end = HEAD_END.search(text)
        if not end:
            continue
        text = text[: end.start()] + snippet + text[end.start():]
        page.write_bytes(text.encode("utf-8", errors="surrogateescape"))
        injected += 1
    return injected, already


def main():
    if len(sys.argv) != 2:
        sys.exit("usage: build-webmcp.py <public-dir>")
    public = Path(sys.argv[1]).resolve()
    if not public.is_dir():
        sys.exit(f"build-webmcp: {public} is not a directory")
    if not TOOLS_JS.is_file():
        sys.exit(f"build-webmcp: {TOOLS_JS} is missing")

    index, problems = build_index(public)
    if not index["assets"]:
        sys.exit("build-webmcp: no public/**/ontology.ttl found; run copy-ttl-sources.sh first")

    out = public / "webmcp"
    out.mkdir(exist_ok=True)
    data = json.dumps(index, ensure_ascii=False, separators=(",", ":")).encode("utf-8")
    (out / "index.json").write_bytes(data)
    shutil.copyfile(TOOLS_JS, out / "tools.js")

    digest = hashlib.sha1()
    digest.update(TOOLS_JS.read_bytes())
    digest.update(data)
    search_index = public / "docs" / "search" / "search_index.json"
    if search_index.is_file():
        digest.update(search_index.read_bytes())
    version = digest.hexdigest()[:10]

    snippet = ""
    token = os.environ.get("WEBMCP_ORIGIN_TRIAL_TOKEN", "").strip()
    if token:
        snippet += f'<meta http-equiv="origin-trial" content="{html.escape(token, quote=True)}">'
    snippet += f'<script type="module" src="/webmcp/tools.js?v={version}"></script>'
    injected, already = inject(public, snippet)

    kinds = {}
    for t in index["terms"]:
        kinds[t["kind"]] = kinds.get(t["kind"], 0) + 1
    print(f"  ✓ webmcp/index.json: {len(index['assets'])} assets, {len(index['terms'])} terms "
          f"({', '.join(f'{n} {k}' for k, n in sorted(kinds.items(), key=lambda kv: -kv[1]))}), "
          f"{len(data) // 1024} KiB")
    print(f"  ✓ webmcp/tools.js?v={version} added to {injected} pages"
          + (f" ({already} already had it and were left alone)" if already else ""))
    if not token:
        print("  · no WEBMCP_ORIGIN_TRIAL_TOKEN: the API appears only where a browser flag enables it")
    elif injected:
        print("  ✓ origin trial token added to the same pages")
    if problems:
        print(f"  ! {len(problems)} ontology.ttl file(s) could not be parsed and were left out of the index:")
        for p in problems:
            print(f"    {p}")


if __name__ == "__main__":
    main()
