#!/usr/bin/env python3
"""
Cross-language mappings: register each document in crossmappings/ on the metamodel
manifests it relates, and check the documents against the governance rules in
doc/guide/authoring-crossmappings.md.

A mapping is written once, in one document per pair of languages. Both languages'
manifests list it with arch:crossLanguageMappings, and that listing is generated: this
script works out the two sides from the namespaces a document maps (each manifest names
its concept namespace with arch:modelConcepts) and writes a marked block into each
manifest. Nothing outside that block may register a mapping document.

Usage:
  python3 .scripts/crossmappings.py                    rewrite the generated block in every manifest
  python3 .scripts/crossmappings.py --check            fail on a stale block or a document breaking a rule
  python3 .scripts/crossmappings.py --existence-query  print the SPARQL query validate.sh runs over the
                                                       sources to check every mapped IRI is declared

Standard library only, so CI can run it without installing anything. The documents are
read line by line rather than as RDF, which is what makes the authoring format a rule:
bare one-line triples, one SKOS mapping property each, prefixed names declared with
@prefix. A line that is none of these is reported, not skipped.

Exit codes: 0 = clean, 1 = problems found (or, without --check, a manifest could not be
written), 2 = usage error.
"""
import os
import re
import sys
from pathlib import Path

REPO = Path(__file__).resolve().parent.parent
MAPPINGS_DIR = REPO / "crossmappings"
ASSET_DIRS = ["core", "extensions", "modelingLanguages", "frameworks", "standards", "examples"]
BASE = "https://meta.linked.archi/"

# ArchiMate is the target side of every pair, except the one between its two releases,
# where the older release is the subject.
AM3 = BASE + "archimate3/onto#"
AM4 = BASE + "archimate4/onto#"
ARCHIMATE = {AM3, AM4}

START = "## Cross-language mappings — generated from crossmappings/, do not edit by hand"
END = "## End of the generated cross-language mappings"

PREFIX = re.compile(r"^@prefix\s+([A-Za-z][\w.-]*)?:\s*<([^>]+)>\s*\.\s*$")
ROW = re.compile(r"^(\S+)\s+skos:(exactMatch|closeMatch|broadMatch|narrowMatch|relatedMatch)"
                 r"\s+(\S+)\s*\.\s*(#.*)?$")
MODEL_CONCEPTS = re.compile(r"arch:modelConcepts\s+((?:<[^>]+>\s*,\s*)*<[^>]+>)")


class Document:
    def __init__(self, path):
        self.path = path
        self.name = path.stem
        self.ns = None
        self.status = None
        self.rows = []          # (subject IRI, predicate, object IRI, line number)
        self.problems = []


def namespace(iri):
    return iri[: iri.index("#") + 1] if "#" in iri else iri[: iri.rindex("/") + 1]


def rel(path):
    return path.relative_to(REPO).as_posix()


def read_document(path):
    doc = Document(path)
    prefixes = {}
    lines = path.read_text(encoding="utf-8").splitlines()
    header_start = next((i for i, l in enumerate(lines) if l.startswith("<")), None)
    if header_start is None or "." not in lines[header_start:]:
        doc.problems.append("no ontology header (a resource starting '<', ended by a lone '.')")
        return doc
    header_end = lines.index(".", header_start)
    header = "\n".join(lines[header_start:header_end])

    expected = f"{BASE}crossmappings/{doc.name}#"
    if lines[header_start].strip() != f"<{expected}>":
        doc.problems.append(f"the document IRI must be <{expected}>, after the file name")
    m = re.search(r'vann:preferredNamespaceUri\s+"([^"]+)"', header)
    doc.ns = m.group(1) if m else None
    if doc.ns != expected:
        doc.problems.append(f'vann:preferredNamespaceUri must be "{expected}"')
    m = re.search(r'vann:preferredNamespacePrefix\s+"([^"]+)"', header)
    if not m or m.group(1) != doc.name:
        doc.problems.append(f'vann:preferredNamespacePrefix must be "{doc.name}", the file name')
    m = re.search(r'bibo:status\s+"([^"]+)"', header)
    doc.status = m.group(1) if m else None
    if doc.status is None:
        doc.problems.append('no bibo:status ("draft", or "deprecated" to withdraw it)')
    if "owl:imports" in header:
        doc.problems.append("owl:imports: a mapping document imports nothing")
    if "dcterms:title" not in header:
        doc.problems.append("no dcterms:title")

    def expand(term, lineno):
        if term.startswith("<") and term.endswith(">"):
            return term[1:-1]
        p, sep, local = term.partition(":")
        if not sep or p not in prefixes:
            doc.problems.append(f"line {lineno}: '{term}' uses an undeclared prefix")
            return None
        return prefixes[p] + local

    for i, line in enumerate(lines, 1):
        s = line.strip()
        if header_start < i <= header_end + 1:
            continue
        if not s or s.startswith("#"):
            continue
        m = PREFIX.match(s)
        if m and i <= header_start:
            if m.group(1) is None:
                doc.problems.append(f"line {i}: no default prefix — the document declares no terms")
            else:
                prefixes[m.group(1)] = m.group(2)
            continue
        m = ROW.match(s)
        if not m or i <= header_start:
            doc.problems.append(f"line {i}: not a bare mapping triple: {s[:80]}")
            continue
        subj, obj = expand(m.group(1), i), expand(m.group(3), i)
        if subj and obj:
            doc.rows.append((subj, m.group(2), obj, i))
    return doc


def read_manifests():
    """Every *-metamodel.ttl in the asset trees, and the concept namespaces each declares."""
    manifests, owners = [], {}
    for d in ASSET_DIRS:
        for path in sorted((REPO / d).rglob("*-metamodel.ttl")):
            if ".reference" in path.parts:
                continue
            text = path.read_text(encoding="utf-8")
            manifests.append(path)
            for m in MODEL_CONCEPTS.finditer(text):
                for iri in re.findall(r"<([^>]+)>", m.group(1)):
                    owners.setdefault(iri, []).append(path)
    return manifests, owners


def check_rows(docs, owners):
    """The rules that span documents: one document per pair, ArchiMate on the target side,
    every mapped namespace owned by a manifest, and no correspondence stated twice."""
    pair_owner, stated = {}, {}
    for doc in docs:
        for subj, pred, obj, line in doc.rows:
            s_ns, o_ns = namespace(subj), namespace(obj)
            where = f"line {line}"
            for ns in (s_ns, o_ns):
                if ns not in owners:
                    doc.problems.append(f"{where}: no manifest declares arch:modelConcepts <{ns}>")
            if s_ns == o_ns:
                doc.problems.append(f"{where}: both ends are in <{s_ns}> — not a cross-language mapping")
                continue
            if s_ns in ARCHIMATE and not (s_ns == AM3 and o_ns == AM4):
                doc.problems.append(f"{where}: ArchiMate is the target side — write it as "
                                    f"<{obj}> skos:… <{subj}>")
            pair = tuple(sorted((s_ns, o_ns)))
            other = pair_owner.setdefault(pair, doc.name)
            if other != doc.name:
                doc.problems.append(f"{where}: {pair[0]} ↔ {pair[1]} already has its document, "
                                    f"crossmappings/{other}.ttl")
            key = tuple(sorted((subj, obj)))
            if key in stated:
                doc.problems.append(f"{where}: {subj} ↔ {obj} is already stated at {stated[key]}")
            else:
                stated[key] = f"crossmappings/{doc.name}.ttl line {line}"


def registrations(docs, owners):
    """manifest path -> the documents it lists, in namespace order."""
    out = {}
    for doc in docs:
        if doc.status == "deprecated" or not doc.ns:
            continue
        sides = {m for _, _, o, _ in doc.rows for m in owners.get(namespace(o), [])}
        sides |= {m for s, _, _, _ in doc.rows for m in owners.get(namespace(s), [])}
        for m in sides:
            out.setdefault(m, []).append(doc)
    return {m: sorted(ds, key=lambda d: d.ns) for m, ds in out.items()}


def render_block(manifest, docs):
    files = [os.path.relpath(d.path, manifest.parent) for d in docs]
    lines = [f"    {START}",
             f"    ## File{'s' if len(files) > 1 else ''}: {files[0]}"]
    lines += [f"    ##        {f}" for f in files[1:]]
    values = (",\n" + " " * 34).join(f"<{d.ns}>" for d in docs)
    lines += [f"    {'arch:crossLanguageMappings':<30}{values} ;", f"    {END}"]
    return lines


def rewrite(manifest, docs):
    """The manifest's text with its generated block up to date, or (None, problem)."""
    text = manifest.read_text(encoding="utf-8")
    lines = text.split("\n")
    starts = [i for i, l in enumerate(lines) if l.strip() == START]
    ends = [i for i, l in enumerate(lines) if l.strip() == END]
    if len(starts) > 1 or len(ends) > 1 or len(starts) != len(ends) or (starts and ends[0] < starts[0]):
        return None, "the generated block's markers are unbalanced"
    inside = range(starts[0], ends[0] + 1) if starts else range(0)
    stray = [i + 1 for i, l in enumerate(lines)
             if "arch:crossLanguageMappings" in l and i not in inside]
    if stray:
        return None, (f"line {', '.join(map(str, stray))}: arch:crossLanguageMappings outside the "
                      f"generated block — remove it, the block is written from crossmappings/")
    if starts:
        s, e = starts[0], ends[0]
        if docs:
            lines[s:e + 1] = render_block(manifest, docs)
        else:
            del lines[s:e + 1]
            if s > 0 and not lines[s - 1].strip():
                del lines[s - 1]
    elif docs:
        at = next((i for i, l in enumerate(lines) if "arch:modelConcepts" in l), None)
        if at is None:
            return None, "no arch:modelConcepts to place the generated block after"
        end = next((j for j in range(at, len(lines)) if lines[j].rstrip().endswith((";", "."))), None)
        if end is None or lines[end].rstrip().endswith("."):
            return None, ("arch:modelConcepts ends the statement — add the two marker comments by "
                          "hand where the block should go")
        lines[end + 1:end + 1] = [""] + render_block(manifest, docs)
    return "\n".join(lines), None


def existence_query(docs):
    values = sorted({(iri, d.ns) for d in docs for s, _, o, _ in d.rows for iri in (s, o)})
    rows = "\n".join(f"        (<{iri}> <{ns}>)" for iri, ns in values)
    return f"""# Every IRI a crossmappings/ document maps that no asset source describes.
# Run over the asset sources without crossmappings/, which would otherwise declare its own
# subjects. "Declared" means the IRI is the subject of some triple, as in
# dangling-references.rq.
SELECT ?iri ?document WHERE {{
    VALUES (?iri ?document) {{
{rows}
    }}
    FILTER NOT EXISTS {{ ?iri ?anyPredicate ?anyObject }}
}}
ORDER BY ?document ?iri
"""


def main(argv):
    mode = argv[1] if len(argv) > 1 else "--write"
    if mode not in ("--write", "--check", "--existence-query") or len(argv) > 2:
        print(__doc__.strip().split("\n\n")[1], file=sys.stderr)
        return 2

    docs = [read_document(p) for p in sorted(MAPPINGS_DIR.glob("*.ttl"))]
    manifests, owners = read_manifests()
    check_rows(docs, owners)

    if mode == "--existence-query":
        print(existence_query(docs), end="")
        return 0

    problems = 0
    for doc in docs:
        for p in doc.problems:
            print(f"  ✗ {rel(doc.path)}: {p}")
            problems += 1

    wanted = registrations(docs, owners)
    changed = 0
    for manifest in manifests:
        new, problem = rewrite(manifest, wanted.get(manifest, []))
        if problem:
            print(f"  ✗ {rel(manifest)}: {problem}")
            problems += 1
            continue
        if new != manifest.read_text(encoding="utf-8"):
            changed += 1
            if mode == "--check":
                print(f"  ✗ {rel(manifest)}: generated block out of date — run .scripts/crossmappings.py")
                problems += 1
            else:
                manifest.write_text(new, encoding="utf-8")
                print(f"  ✎ {rel(manifest)}")

    registered = sum(len(ds) for ds in wanted.values())
    rows = sum(len(d.rows) for d in docs)
    verb = "out of date" if mode == "--check" else "rewritten"
    print(f"\nCross-language mappings: {len(docs)} documents, {rows} mappings, "
          f"{registered} registrations on {len(wanted)} manifests; {changed} {verb}, "
          f"{problems} problems.")
    return 1 if problems else 0


if __name__ == "__main__":
    sys.exit(main(sys.argv))
