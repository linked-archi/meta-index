#!/usr/bin/env python3
"""
Run the queries published beside a mapping document over their test models, and compare what
they give with what the tests expect.

doc/assets/queries/<mapping>/ holds SPARQL queries that work with crossmappings/<mapping>.ttl,
such as one that converts a model through it. .scripts/fixtures/<mapping>/ holds their test
models and tests.tsv, one test per line, in four tab-separated columns:

  model      a Turtle file of the fixtures folder, read as the default graph; - for none
  decisions  a TriG file of the fixtures folder, whose named graphs are added as they are;
             - for none
  queries    a query of the folder, or several joined by " > ": the triples a CONSTRUCT gives
             are the next query's default graph, in place of the model
  expected   what the last query gives: "N triples" for a CONSTRUCT, "N rows" for a SELECT,
             or a .tsv file of the fixtures folder that holds a SELECT's rows

Every query also reads the documents DOCUMENTS lists for its folder, each as the named graph of
its own IRI, the subject of its owl:Ontology triple: the graphs the queries name.

An expected .tsv file holds the variables' names on its first line, then one row per line, each
value written as in Turtle: an IRI as a prefixed name where the model or PREFIXES declares its
namespace, a number bare, an unbound variable as nothing. Lines that start with # are comments.
The rows are compared in any order.

Every query of a folder must be run by a test.

Usage:
  python3 .scripts/crossmapping-queries.py

Needs pyoxigraph (requirements.txt), for the RDF 1.2 triple terms the queries read and write.

Exit codes: 0 = every test passed, 1 = a test failed, 2 = pyoxigraph is missing or an argument
was given.
"""
import re
import sys
from collections import Counter
from pathlib import Path

try:
    from pyoxigraph import (BlankNode, DefaultGraph, NamedNode, Quad, QuerySolutions, QueryTriples,
                            RdfFormat, Store, Triple, parse)
except ImportError:
    print("crossmapping-queries.py needs pyoxigraph: pip install -r requirements.txt", file=sys.stderr)
    sys.exit(2)

REPO = Path(__file__).resolve().parent.parent
QUERIES = REPO / "doc" / "assets" / "queries"
FIXTURES = REPO / ".scripts" / "fixtures"

# The published documents the queries of each folder read.
DOCUMENTS = {
    "archimate3-archimate4": [
        "crossmappings/archimate3-archimate4.ttl",
        "modelingLanguages/archimate/3.2/archimate3.2-relationship-tables.ttl",
        "modelingLanguages/archimate/4.0/archimate4-relationship-tables.ttl",
    ],
}

PREFIXES = {
    "rdf": "http://www.w3.org/1999/02/22-rdf-syntax-ns#",
    "rdfs": "http://www.w3.org/2000/01/rdf-schema#",
    "xsd": "http://www.w3.org/2001/XMLSchema#",
    "owl": "http://www.w3.org/2002/07/owl#",
    "skos": "http://www.w3.org/2004/02/skos/core#",
    "dcterms": "http://purl.org/dc/terms/",
    "arch": "https://meta.linked.archi/core#",
    "arch-vis": "https://meta.linked.archi/core-vis#",
    "am": "https://meta.linked.archi/archimate3/onto#",
    "ammm": "https://meta.linked.archi/archimate3/metamodel#",
    "amvp": "https://meta.linked.archi/archimate3/viewpoints#",
    "am4": "https://meta.linked.archi/archimate4/onto#",
    "am4mm": "https://meta.linked.archi/archimate4/metamodel#",
    "am4vp": "https://meta.linked.archi/archimate4/viewpoints#",
}
XSD = PREFIXES["xsd"]
BARE = {XSD + "integer", XSD + "decimal", XSD + "boolean"}
RDF_TYPE = NamedNode(PREFIXES["rdf"] + "type")
OWL_ONTOLOGY = NamedNode(PREFIXES["owl"] + "Ontology")
LOCAL_NAME = re.compile(r"^[A-Za-z0-9_](?:[\w.-]*[\w-])?$|^$")
EXPECTED = re.compile(r"^(\d+) (triple|row)s?$")


class Failure(Exception):
    pass


def read(path, graph=None):
    """The quads of a Turtle or TriG file and the prefixes it declares. Blank nodes are renamed,
    so that two files never share one."""
    parser = parse(path=str(path), format=RdfFormat.TRIG if path.suffix == ".trig" else RdfFormat.TURTLE,
                   rename_blank_nodes=True)
    quads = [quad if graph is None else Quad(quad.subject, quad.predicate, quad.object, graph)
             for quad in parser]
    return quads, parser.prefixes


def document(path):
    """A published document's quads, in the named graph of its own IRI."""
    triples, _ = read(path)
    ontologies = {quad.subject for quad in triples
                  if quad.predicate == RDF_TYPE and quad.object == OWL_ONTOLOGY}
    if len(ontologies) != 1:
        raise Failure(f"{path.relative_to(REPO)} has {len(ontologies)} owl:Ontology resources, not one")
    graph = ontologies.pop()
    return [Quad(quad.subject, quad.predicate, quad.object, graph) for quad in triples]


def show(term, namespaces):
    """A query result's value, as Turtle writes it."""
    if term is None:
        return ""
    if isinstance(term, NamedNode):
        return name(term.value, namespaces)
    if isinstance(term, BlankNode):
        return "_:" + term.value
    if isinstance(term, Triple):
        return "<<( " + " ".join(show(t, namespaces) for t in (term.subject, term.predicate, term.object)) + " )>>"
    text = '"' + (term.value.replace("\\", "\\\\").replace('"', '\\"')
                  .replace("\n", "\\n").replace("\r", "\\r").replace("\t", "\\t")) + '"'
    if term.language:
        return f"{text}@{term.language}"
    datatype = term.datatype.value
    if datatype in BARE:
        return term.value
    if datatype == XSD + "string":
        return text
    return f"{text}^^{name(datatype, namespaces)}"


def name(iri, namespaces):
    for namespace, prefix in namespaces:
        if iri.startswith(namespace) and LOCAL_NAME.match(iri[len(namespace):]):
            return f"{prefix}:{iri[len(namespace):]}"
    return f"<{iri}>"


def namespaces_of(prefixes):
    """Prefixes by namespace, the longest first; PREFIXES wins over the model's own."""
    table = {namespace: prefix for prefix, namespace in prefixes.items()}
    table.update({namespace: prefix for prefix, namespace in PREFIXES.items()})
    return sorted(table.items(), key=lambda item: -len(item[0]))


def run(folder, test, documents):
    """Runs one line of tests.tsv; returns what it reports, or raises Failure."""
    model, decisions, chain, expected = test
    fixtures = FIXTURES / folder
    data, prefixes = ([], {}) if model == "-" else read(fixtures / model, DefaultGraph())
    graphs = [] if decisions == "-" else read(fixtures / decisions)[0]
    names = [part.strip() for part in chain.split(" > ")]

    result = None
    for position, query in enumerate(names):
        store = Store()
        store.extend(documents)
        store.extend(graphs)
        store.extend(data)
        result = store.query((QUERIES / folder / query).read_text(encoding="utf-8"))
        if position < len(names) - 1:
            if not isinstance(result, QueryTriples):
                raise Failure(f"{query} gives no triples for {names[position + 1]}")
            data = [Quad(t.subject, t.predicate, t.object, DefaultGraph()) for t in set(result)]

    count = EXPECTED.match(expected)
    if count:
        number, kind = int(count.group(1)), count.group(2)
        if kind == "triple":
            if not isinstance(result, QueryTriples):
                raise Failure(f"{names[-1]} is not a CONSTRUCT")
            got = len(set(result))
        else:
            if not isinstance(result, QuerySolutions):
                raise Failure(f"{names[-1]} is not a SELECT")
            got = len(list(result))
        if got != number:
            raise Failure(f"{counted(got, kind)}, expected {number}")
        return counted(got, kind)

    if not expected.endswith(".tsv"):
        raise Failure(f'expected is "N triples", "N rows" or a .tsv file, not "{expected}"')
    if not isinstance(result, QuerySolutions):
        raise Failure(f"{names[-1]} is not a SELECT")
    variables = [variable.value for variable in result.variables]
    namespaces = namespaces_of(prefixes)
    given = [tuple(show(solution[v], namespaces) for v in variables) for solution in result]
    if not (fixtures / expected).is_file():
        raise Failure(f"{expected} is missing. The query gives:\n"
                      + "\n".join("\t".join(row) for row in [variables, *given]))
    lines = [line for line in (fixtures / expected).read_text(encoding="utf-8").splitlines()
             if line.strip() and not line.startswith("#")]
    if not lines:
        raise Failure(f"{expected} names no variables")
    if lines[0].split("\t") != variables:
        raise Failure(f"{expected} has the variables {lines[0].split(chr(9))}, the query {variables}")
    rows = Counter(given)
    # A row whose last values are unbound ends in tabs, which an editor may trim.
    wanted = Counter(tuple(line.split("\t") + [""] * (len(variables) - len(line.split("\t"))))
                     for line in lines[1:])
    if rows != wanted:
        report = [f"{counted(sum(rows.values()), 'row')}, {sum(wanted.values())} in {expected}"]
        report += ["missing:    " + "\t".join(row) for row in sorted((wanted - rows).elements())]
        report += ["unexpected: " + "\t".join(row) for row in sorted((rows - wanted).elements())]
        raise Failure("\n".join(report))
    return f"{counted(sum(rows.values()), 'row')}, as {expected}"


def counted(number, word):
    return f"{number} {word}" + ("" if number == 1 else "s")


def check(folder):
    """Runs a folder's tests; returns how many ran and how many failed."""
    tests = failed = 0
    print(f"── {folder} ──")
    tests_file = FIXTURES / folder / "tests.tsv"
    if folder not in DOCUMENTS:
        print(f"  ✗ DOCUMENTS in .scripts/crossmapping-queries.py lists no documents for {folder}")
        return 0, 1
    if not tests_file.is_file():
        print(f"  ✗ .scripts/fixtures/{folder}/tests.tsv is missing")
        return 0, 1
    documents = []
    for path in DOCUMENTS[folder]:
        try:
            documents += document(REPO / path)
        except (OSError, SyntaxError, Failure) as error:
            print(f"  ✗ {path}: {error}")
            return 0, 1

    run_queries = set()
    for number, line in enumerate(tests_file.read_text(encoding="utf-8").splitlines(), 1):
        if not line.strip() or line.startswith("#"):
            continue
        test = line.split("\t")
        label = f"tests.tsv:{number}"
        if len(test) != 4:
            print(f"  ✗ {label}: {len(test)} columns, not 4")
            failed += 1
            continue
        model, decisions, chain, _ = test
        run_queries.update(part.strip() for part in chain.split(" > "))
        label = " + ".join(part for part in (model, decisions) if part != "-") or "no model"
        label += f": {chain.replace(' > ', ' → ')}"
        tests += 1
        try:
            print(f"  ✓ {label}: {run(folder, test, documents)}")
        except Exception as error:  # a query that does not parse or run fails its test, as any other
            lines = (str(error) or type(error).__name__).splitlines()
            print(f"  ✗ {label}: {lines[0]}")
            for extra in lines[1:]:
                print(f"      {extra}")
            failed += 1

    for query in sorted(path.name for path in (QUERIES / folder).glob("*.rq")):
        if query not in run_queries:
            print(f"  ✗ doc/assets/queries/{folder}/{query} is run by no test")
            failed += 1
    return tests, failed


def main():
    if len(sys.argv) > 1:
        print(__doc__, file=sys.stderr)
        return 2
    folders = sorted(path.name for path in QUERIES.iterdir() if path.is_dir()) if QUERIES.is_dir() else []
    tests = failed = 0
    for folder in folders:
        ran, broke = check(folder)
        tests, failed = tests + ran, failed + broke
    print(f"Mapping queries: {counted(tests, 'test')} in {counted(len(folders), 'folder')}, {failed} failed.")
    return 1 if failed else 0


if __name__ == "__main__":
    sys.exit(main())
