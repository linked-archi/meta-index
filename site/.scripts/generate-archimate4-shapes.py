#!/usr/bin/env python3
"""Generate ArchiMate 4.0 SHACL shapes from the relationship matrix XML, and the same tables as
lookups (archimate4-relationship-tables.ttl), which the potential derivation rules read — with the
relationships the specification's metamodel figures draw (archimate/metamodel-figures-4.0.xml), which
a modelling tool may show.

Run it from the root of an assembled tree: it reads the ontology there and writes the shapes and the
tables there, from where they go into meta-archimate."""

import os
import re

import xml.etree.ElementTree as ET
from collections import defaultdict

AM = "https://meta.linked.archi/archimate4/onto#"
ARCH = "https://meta.linked.archi/core#"
SHAPES = "https://meta.linked.archi/archimate4/shapes#"

REL_MAP = {
    'a': ('Access', 'accesses'),
    'f': ('Flow', 'flowsTo'),
    'g': ('Aggregation', 'aggregates'),
    'i': ('Assignment', 'assignedTo'),
    'n': ('Influence', 'influences'),
    'o': ('Association', 'associatedWith'),
    'r': ('Realization', 'realizes'),
    's': ('Specialization', 'specializes'),
    't': ('Triggering', 'triggers'),
    'v': ('Serving', 'serves'),
}

# The folder of the relationship matrices and the metamodel figures. They are not distributed with
# the repositories: ARCHIMATE_MATRICES names the folder, else it is .scripts/archimate in the tree.
MATRICES = os.environ.get("ARCHIMATE_MATRICES", ".scripts/archimate")

# The specification's relationship tables: sources are its columns ("From"), targets its rows ("To").
XML_PATH = os.path.join(MATRICES, "relationships-4.0.xml")
OUT_PATH = "modelingLanguages/archimate/4.0/archimate4-relationship-shapes.ttl"

# The rights statement of every ArchiMate 4.0 asset header: the trademark attribution The Open Group asks
# for, its copyright in the specification, and what the cc:license covers.
RIGHTS_LINES = [
    "    dcterms:rights                '''ArchiMate is a registered trademark of The Open Group in the United States and",
    "other countries. The ArchiMate® 4 Specification is Copyright © 2012-2026, The Open Group, all rights reserved.",
    "This document is not the official ArchiMate documentation and is not endorsed by The Open Group; the cc:license",
    "above covers the Linked.Archi modelling work only.'''@en ;",
]

# Junctions can participate in any relationship type as source or target
# per ArchiMate spec Section 5.5. They are not in the matrix but must be
# added to every qualified shape.
JUNCTION_CLASSES = ['AndJunction', 'OrJunction']

# Relationships between relationships (spec Appendix B.6, Table B-1), which the
# matrix leaves out: any element and any relationship may be associated in either
# direction, and grouping, plateau and location may also aggregate a relationship.
# A relationship may not connect to another relationship. "Relationship" stands for
# every ArchiMate relationship class; Composition is reached through Aggregation,
# its superclass.
RELATIONSHIP = 'Relationship'
RELATIONSHIP_CLASSES = sorted(rel_class for rel_class, _ in REL_MAP.values())
AGGREGATES_RELATIONSHIPS = ['Grouping', 'Location', 'Plateau']


def classes_of(concept):
    """The am4: classes a matrix concept stands for."""
    return RELATIONSHIP_CLASSES if concept == RELATIONSHIP else [concept]


def class_terms(concepts):
    """`[ sh:class am4:X ]` for every class the given matrix concepts stand for."""
    return [f'[ sh:class am4:{c} ]' for concept in concepts for c in classes_of(concept)]


def source_constraint(concept):
    """The arch:source constraint for a matrix source concept."""
    if concept == RELATIONSHIP:
        return f'sh:or ( {" ".join(class_terms([concept]))} )'
    return f'sh:class am4:{concept}'


tree = ET.parse(XML_PATH)
root = tree.getroot()

matrix = defaultdict(lambda: defaultdict(list))
for source_elem in root.findall('source'):
    source = source_elem.get('concept')
    for target_elem in source_elem.findall('target'):
        target = target_elem.get('concept')
        rels = target_elem.get('relations', '')
        for ch in rels:
            code = ch.lower()
            if code in REL_MAP:
                matrix[code][source].append(target)

elements = sorted({c for pairs in matrix.values() for s, ts in pairs.items() for c in [s, *ts]})
for element in elements:
    matrix['o'][element].append(RELATIONSHIP)
    matrix['o'][RELATIONSHIP].append(element)
for element in AGGREGATES_RELATIONSHIPS:
    matrix['g'][element].append(RELATIONSHIP)

lines = []
lines.append('@prefix owl:     <http://www.w3.org/2002/07/owl#> .')
lines.append('@prefix xsd:     <http://www.w3.org/2001/XMLSchema#> .')
lines.append('@prefix rdfs:    <http://www.w3.org/2000/01/rdf-schema#> .')
lines.append('@prefix rdf:     <http://www.w3.org/1999/02/22-rdf-syntax-ns#> .')
lines.append('@prefix skos:    <http://www.w3.org/2004/02/skos/core#> .')
lines.append('@prefix dcterms: <http://purl.org/dc/terms/> .')
lines.append('@prefix bibo:    <http://purl.org/ontology/bibo/> .')
lines.append('@prefix vann:    <http://purl.org/vocab/vann/> .')
lines.append('@prefix cc:      <http://creativecommons.org/ns#> .')
lines.append('@prefix sh:      <http://www.w3.org/ns/shacl#> .')
lines.append('')
lines.append(f'@prefix arch:    <{ARCH}> .')
lines.append(f'@prefix am4:     <{AM}> .')
lines.append(f'@prefix :        <{SHAPES}> .')
lines.append('')
lines.append(f'<{SHAPES}>')
lines.append('    rdf:type                      owl:Ontology ;')
lines.append(f'    owl:imports                   <{ARCH}>,')
lines.append('                                  <https://meta.linked.archi/core-shapes#> ;')
lines.append('    cc:license                    "http://creativecommons.org/licenses/by/4.0/" ;')
lines.extend(RIGHTS_LINES)
lines.append(f'    vann:preferredNamespaceUri    "{SHAPES}" ;')
lines.append('    vann:preferredNamespacePrefix "am4sh" ;')
lines.append('    dcterms:creator               "Kalin Maldzhanski"^^xsd:string ;')
lines.append('    dcterms:title                 "Linked.Archi ArchiMate 4.0 SHACL Shapes"@en ;')
lines.append('    dcterms:description           \'\'\'SHACL shapes for validating ArchiMate 4.0 model data. Generated from the')
lines.append('ArchiMate 4.0 relationship validity matrix (Appendix B), including the relationships')
lines.append('between relationships of Table B-1. Validates qualified relationship instances and')
lines.append('unqualified direct triples. Pure SHACL core.\'\'\'@en ;')
lines.append('    dcterms:created               "2026-04-28"^^xsd:date ;')
lines.append('    dcterms:modified              "2026-12-09"^^xsd:date ;')
lines.append('    dcterms:publisher             "Linked.Archi"@en, <https://linked.archi> ;')
lines.append('    bibo:status                   "draft" ;')
lines.append(f'    owl:versionIRI                <https://meta.linked.archi/archimate4/shapes/4.0#> ;')
lines.append('    owl:versionInfo               "4.0"@en ;')
lines.append('.')
lines.append('')

total = 0
for code in sorted(REL_MAP.keys()):
    rel_class, rel_prop = REL_MAP[code]
    sources = matrix[code]
    if not sources:
        continue
    # Matrix pairs plus the junction pairs appended below, which were left out - so every
    # header comment undercounted its own shape by len(JUNCTION_CLASSES) * 2.
    pair_count = sum(len(v) for v in sources.values()) + len(JUNCTION_CLASSES) * 2
    lines.append(f'# ── {rel_class} (qualified) — {pair_count} valid pairs ──')
    lines.append('')
    lines.append(f':{rel_class}Shape')
    lines.append(f'    a              sh:NodeShape ;')
    lines.append(f'    sh:targetClass am4:{rel_class} ;')
    lines.append(f'    sh:or (')
    for source in sorted(sources.keys()):
        targets = sorted(set(sources[source]))
        target_or = '\n                '.join(class_terms(targets))
        lines.append(f'        [ sh:and (')
        lines.append(f'            [ sh:property [ sh:path arch:source ; {source_constraint(source)} ] ]')
        lines.append(f'            [ sh:property [ sh:path arch:target ; sh:or (')
        lines.append(f'                {target_or}')
        lines.append(f'            ) ] ]')
        lines.append(f'        ) ]')
        total += 1
    # Add junction entries — junctions can be source or target of any relationship type
    for jclass in JUNCTION_CLASSES:
        lines.append(f'        [ sh:and (')
        lines.append(f'            [ sh:property [ sh:path arch:source ; sh:class am4:{jclass} ] ]')
        lines.append(f'            [ sh:property [ sh:path arch:target ; sh:class arch:ModelConcept ] ]')
        lines.append(f'        ) ]')
        lines.append(f'        [ sh:and (')
        lines.append(f'            [ sh:property [ sh:path arch:source ; sh:class arch:ModelConcept ] ]')
        lines.append(f'            [ sh:property [ sh:path arch:target ; sh:class am4:{jclass} ] ]')
        lines.append(f'        ) ]')
    lines.append(f'    ) ;')
    valid_sources = ', '.join(sorted(sources.keys()))
    lines.append(f'    sh:message "{rel_class} relationship has an invalid source/target combination per the ArchiMate 4.0 specification. Valid sources: {valid_sources}."@en ;')
    lines.append(f'.')
    lines.append('')

# ── Unqualified shapes (one per source element class) ──
lines.append('')
lines.append('# ════════════════════════════════════════════════════════════════════')
lines.append('# Unqualified shapes — one per source element class')
lines.append('# Validates direct triples (e.g., ex:A am4:serves ex:B)')
lines.append('# ════════════════════════════════════════════════════════════════════')
lines.append('')

# Build per-source-element map: source → { predicate → [targets] }
unqual_map = defaultdict(lambda: defaultdict(set))
for code in sorted(REL_MAP.keys()):
    rel_class, rel_prop = REL_MAP[code]
    for source, targets in matrix[code].items():
        for target in targets:
            unqual_map[source][rel_prop].add(target)
            # (g) is aggregation *and* composition; am4:composedOf goes where am4:aggregates
            # does, except to relationships (Table B-1 lets a grouping aggregate them only).
            if rel_prop == 'aggregates' and target != RELATIONSHIP:
                unqual_map[source]['composedOf'].add(target)

PREDICATES = sorted({p for _, p in REL_MAP.values()} | {'composedOf'})

unqual_total = 0
for source in sorted(unqual_map.keys()):
    preds = unqual_map[source]
    lines.append(f':{source}UnqualifiedShape')
    lines.append(f'    a              sh:NodeShape ;')
    for cls in classes_of(source):
        lines.append(f'    sh:targetClass am4:{cls} ;')
    for pred in sorted(preds.keys()):
        targets = sorted(preds[pred])
        # A junction may join relationships of any type (Section 5.5), so the direct triple may end
        # at one, as the qualified shapes allow.
        target_or = '\n                '.join(class_terms(targets) + [f'[ sh:class am4:{j} ]' for j in JUNCTION_CLASSES])
        # Find the human-readable relationship name from REL_MAP
        rel_label = 'composition' if pred == 'composedOf' else pred  # fallback to the property name
        for _, (rc, rp) in REL_MAP.items():
            if rp == pred:
                rel_label = rc.lower()
                break
        valid_list = ', '.join(targets)
        lines.append(f'    sh:property [')
        lines.append(f'        sh:path am4:{pred} ;')
        lines.append(f'        sh:message "{source} cannot have {rel_label} to {{$value}} — permitted targets: {valid_list}, or a junction."@en ;')
        lines.append(f'        sh:or (')
        lines.append(f'                {target_or}')
        lines.append(f'        ) ;')
        lines.append(f'    ] ;')
    # A predicate the tables never permit from this source: none at all (a data object
    # assigned to a process is refused, not left unconstrained).
    for pred in [p for p in PREDICATES if p not in preds]:
        rel_label = 'composition' if pred == 'composedOf' else next(rc.lower() for rc, rp in REL_MAP.values() if rp == pred)
        lines.append(f'    sh:property [')
        lines.append(f'        sh:path am4:{pred} ;')
        lines.append(f'        sh:maxCount 0 ;')
        lines.append(f'        sh:message "{source} cannot have {rel_label} to anything — the ArchiMate 4.0 relationship tables permit none."@en ;')
        lines.append(f'    ] ;')
    lines.append(f'.')
    lines.append('')
    unqual_total += 1

with open(OUT_PATH, 'w') as f:
    f.write('\n'.join(lines))

print(f"Generated {total} qualified source-shapes across {len([c for c in REL_MAP if matrix[c]])} relationship types")
print(f"Generated {unqual_total} unqualified element shapes")
print(f"Written to {OUT_PATH}")


# ── The relationship tables, as lookups ────────────────────────────────────────────────────────
# The same matrix as plain triples, for answering "may this relationship go from this type to that
# one?" with one triple pattern: for each element type, the types each relationship may go to.
# The shapes above validate; these are looked up — by the potential derivation rules, which query
# the data graph, where the shapes are not.

TABLES_PATH = "modelingLanguages/archimate/4.0/archimate4-relationship-tables.ttl"
TABLES = "https://meta.linked.archi/archimate4/relationship-tables#"
SPEC_TABLES = 'https://pubs.opengroup.org/architecture/archimate4-doc/appendixb.html#sec-Relationship-Tables'
# Each matrix letter's relationships: 'g' stands for aggregation and composition; to a relationship,
# B.6 permits aggregation only.
TABLE_RELATIONSHIPS = {code: [rel] for code, rel in REL_MAP.items()}
TABLE_RELATIONSHIPS['g'] = [('Aggregation', 'aggregates'), ('Composition', 'composedOf')]

TABLES_DESCRIPTION = """The relationship tables of ArchiMate 4.0 (Appendix B.5) as lookups: for
each element type, the types each relationship may go to — directly, or as the result of a
derivation — as annotations on the element type (am4:Artifact :permitsRealization am4:BusinessObject),
and for each relationship the annotation that holds its permissions (am4:realizes :permittedBy
:permitsRealization). A relationship permitted to every element type lists arch:Element, and to
every element and relationship arch:ModelConcept: association, which the tables permit between any
two.

Each permission also says whether it is direct: :permitsDirectRealization, a subproperty of
:permitsRealization (am4:realizes :permittedDirectlyBy :permitsDirectRealization), lists the types the
tables print in upper case — a relationship a modeller may draw. A type :permits… but not
:permitsDirect… is one the specification sanctions only as the conclusion of a derivation. The
relationships between relationships of Table B-1 are direct.

The same tables as the relationship shapes (archimate4-relationship-shapes.ttl), generated from the
same matrix, in a form for another use. The shapes validate: SHACL Core, which any SHACL engine runs
and which reports a relationship the tables forbid. These answer a lookup — may this relationship go
from this type to that one, and may a modeller draw it? — with one triple pattern. A tool may use
either: the shapes to validate, and to read the table back out of their sh:or lists; these to look a
relationship up, and to tell one a modeller may draw from one only a derivation gives.

The derivation rules (archimate4-derivation-rules.ttl) use these: a SHACL rule queries the data graph,
where the shapes are not, and reading the shapes' lists in SPARQL is slow. A potential rule derives only
what these permit from the one element type to the other, so load this file with the model to run
them: without it, the potential rules derive nothing.

Each relationship the specification's metamodel figures draw is given too: :drawsRealization, a
subproperty of :permitsRealization (am4:realizes :drawnBy :drawsRealization), lists the types the
figures draw a realization to from this type — expanded from the abstract types a figure names to the
concrete pairs beneath them that the tables permit directly. They say what the specification
illustrates, which a modelling tool may show; the order in which it proposes relationships is the
taxonomy's. Each such triple's reifier cites, with dcterms:source, every figure that draws it. A pair a
figure names itself is given as the figure draws it: figures 8-1, 9-1 and 11-1 draw an interface serving
a business actor, an application component and a facility, which the tables give only as derived.

This is not an official Open Group document."""


def table_term(concept):
    """The class a matrix concept stands for: every relationship, for "Relationship"."""
    return 'arch:QualifiedRelationship' if concept == RELATIONSHIP else f'am4:{concept}'


def object_list(terms, indent):
    """Terms as a Turtle object list, six to a line."""
    rows = [' , '.join(terms[i:i + 6]) for i in range(0, len(terms), 6)]
    return (' ,\n' + ' ' * indent).join(rows)


ELEMENT_CONCEPTS = {c for c in elements if c != RELATIONSHIP}


def target_terms(targets):
    """The classes for a set of matrix concepts: every element type as arch:Element, and with every
    relationship too as arch:ModelConcept — association, which the tables permit between any two."""
    if ELEMENT_CONCEPTS <= targets:
        rest = targets - ELEMENT_CONCEPTS - {RELATIONSHIP}
        return ['arch:ModelConcept' if RELATIONSHIP in targets else 'arch:Element'] + sorted(table_term(t) for t in rest)
    return sorted(table_term(t) for t in targets)


permits = defaultdict(lambda: defaultdict(set))      # source concept → permission property → targets
for code, rels in TABLE_RELATIONSHIPS.items():
    for source, targets in matrix[code].items():
        for target in targets:
            for rel_class, _ in rels:
                if rel_class == 'Composition' and target == RELATIONSHIP:
                    continue
                permits[source][f'permits{rel_class}'].add(target)

# Permitted directly — an upper-case letter in the tables: a modeller may draw it; a lower-case one is
# permitted only as the conclusion of a derivation. The relationships between relationships of Table
# B-1 are direct.
for source_elem in root.findall('source'):
    for target_elem in source_elem.findall('target'):
        for ch in target_elem.get('relations', ''):
            if ch.isupper():
                for rel_class, _ in TABLE_RELATIONSHIPS[ch.lower()]:
                    permits[source_elem.get('concept')][f'permitsDirect{rel_class}'].add(target_elem.get('concept'))
for element in ELEMENT_CONCEPTS:
    permits[element]['permitsDirectAssociation'].add(RELATIONSHIP)
    permits[RELATIONSHIP]['permitsDirectAssociation'].add(element)
for element in AGGREGATES_RELATIONSHIPS:
    permits[element]['permitsDirectAggregation'].add(RELATIONSHIP)

# ── The relationships the metamodel figures draw ───────────────────────────────────────────────────
# Transcribed edge by edge from the specification's figures (metamodel-figures-4.0.xml). An edge between
# abstract types stands for every concrete pair beneath them the tables permit the relationship for
# directly, so it is expanded through the ontology's class hierarchy; a pair the edge names is drawn even
# where the tables give it only as derived. An edge that, so expanded, the tables permit for
# no pair is a misreading, and fails the run — but for types no table lists (junctions).

FIGURES_PATH = os.path.join(MATRICES, "metamodel-figures-4.0.xml")
ONTO_PATH = "modelingLanguages/archimate/4.0/archimate4-onto.ttl"
FIGURE_RELATIONS = {name.lower(): name for name in ['Access', 'Aggregation', 'Assignment', 'Association',
    'Composition', 'Flow', 'Influence', 'Realization', 'Serving', 'Specialization', 'Triggering']}


def direct_superclasses():
    """Each class's direct superclasses in the ontology: `:Name … rdfs:subClassOf :A, :B ;`."""
    parents = {}
    for block in re.finditer(r'(?ms)^:(\w+)\s*\n(.*?)^\.', open(ONTO_PATH).read()):
        declared = re.findall(r'rdfs:subClassOf\s+([^;]+);', block.group(2))
        parents[block.group(1)] = [term.strip()[1:] for terms in declared for term in terms.split(',')
                                   if term.strip().startswith(':')]
    return parents


SUPERCLASSES = direct_superclasses()


def ancestry(concept):
    """The class and every class above it."""
    seen, stack = set(), [concept]
    while stack:
        current = stack.pop()
        if current not in seen:
            seen.add(current)
            stack += SUPERCLASSES.get(current, [])
    return seen


def expand(types, excepted):
    """The element types the tables list that a figure's types stand for: "Concept" is any."""
    named = types.split()
    found = set(ELEMENT_CONCEPTS) if 'Concept' in named else \
        {c for c in ELEMENT_CONCEPTS if any(t in ancestry(c) for t in named)}
    return {c for c in found if not any(e in ancestry(c) for e in (excepted or '').split())}


drawn = defaultdict(lambda: defaultdict(lambda: defaultdict(set)))   # source → draws… → target → figure URLs
figures_root = ET.parse(FIGURES_PATH).getroot()
for figure in figures_root:
    for edge in figure:
        rel_class = FIGURE_RELATIONS[edge.get('relation')]
        sources = expand(edge.get('source'), edge.get('sourceExcept'))
        targets = expand(edge.get('target'), edge.get('targetExcept'))
        pairs = {(s, t) for s in sources for t in targets}
        if edge.get('undirected') == 'true':
            pairs |= {(t, s) for s, t in pairs}
        permitted = {(s, t) for s, t in pairs if t in permits.get(s, {}).get(f'permits{rel_class}', set())}
        # A pair the edge names is drawn as the figure has it; one reached through an abstract type or a
        # subclass, only where the tables permit it directly — the tables say what is only derived.
        named = {(s, t) for s in edge.get('source').split() for t in edge.get('target').split()}
        if edge.get('undirected') == 'true':
            named |= {(t, s) for s, t in named}
        unlisted = [t for t in (edge.get('source') + ' ' + edge.get('target')).split()
                    if t != 'Concept' and not expand(t, None)]
        if not permitted:
            if unlisted and all(t in JUNCTION_CLASSES for t in unlisted):
                print(f"Figure {figure.get('number')}: {edge.get('source')} {edge.get('relation')} "
                      f"{edge.get('target')} names only types no table lists; not published")
                continue
            raise SystemExit(f"Figure {figure.get('number')}: {edge.get('source')} {edge.get('relation')} "
                             f"{edge.get('target')} — the tables permit it for no pair: a misreading?")
        for s, t in permitted:
            if (s, t) in named or t in permits[s].get(f'permitsDirect{rel_class}', set()):
                drawn[s][f'draws{rel_class}'][t].add(figure.get('url'))
print(f"Drawn in {len(figures_root)} figures: "
      f"{sum(len(ts) for props in drawn.values() for ts in props.values())} relationships "
      f"from {len(drawn)} element types")

tables = [
    '@prefix owl:     <http://www.w3.org/2002/07/owl#> .',
    '@prefix xsd:     <http://www.w3.org/2001/XMLSchema#> .',
    '@prefix rdfs:    <http://www.w3.org/2000/01/rdf-schema#> .',
    '@prefix rdf:     <http://www.w3.org/1999/02/22-rdf-syntax-ns#> .',
    '@prefix skos:    <http://www.w3.org/2004/02/skos/core#> .',
    '@prefix dcterms: <http://purl.org/dc/terms/> .',
    '@prefix bibo:    <http://purl.org/ontology/bibo/> .',
    '@prefix vann:    <http://purl.org/vocab/vann/> .',
    '@prefix prov:    <http://www.w3.org/ns/prov#> .',
    '@prefix cc:      <http://creativecommons.org/ns#> .',
    '',
    f'@prefix arch:    <{ARCH}> .',
    f'@prefix am4:     <{AM}> .',
    f'@prefix :        <{TABLES}> .',
    '',
    '#################################################################',
    '# Generated by .scripts/generate-archimate4-shapes.py from the',
    '# relationship matrix (with the relationships between relationships',
    '# of Table B-1), as archimate4-relationship-shapes.ttl is, and from',
    '# the metamodel figures (archimate/metamodel-figures-4.0.xml): do not',
    '# edit by hand.',
    '#################################################################',
    '',
    f'<{TABLES}>',
    '    rdf:type                      owl:Ontology ;',
    f'    owl:imports                   <{ARCH}>,',
    '                                  <https://meta.linked.archi/archimate4/onto/4.0#> ;',
    '    cc:license                    "http://creativecommons.org/licenses/by/4.0/" ;',
    *RIGHTS_LINES,
    f'    vann:preferredNamespaceUri    "{TABLES}" ;',
    '    vann:preferredNamespacePrefix "am4rt" ;',
    '    dcterms:creator               "Kalin Maldzhanski"^^xsd:string ;',
    '    dcterms:title                 "Linked.Archi ArchiMate 4.0 Relationship Tables"@en ;',
    "    dcterms:description           '''" + TABLES_DESCRIPTION + "'''@en ;",
    '    dcterms:created               "2026-10-15"^^xsd:date ;',
    '    dcterms:modified              "2026-12-09"^^xsd:date ;',
    '    dcterms:publisher             "Linked.Archi"@en, <https://linked.archi> ;',
    '    bibo:status                   "draft" ;',
    f'    dcterms:source                <{SPEC_TABLES}> ;',
    '    prov:wasDerivedFrom           <https://pubs.opengroup.org/architecture/archimate4-doc/> ;',
    '    owl:versionIRI                <https://meta.linked.archi/archimate4/relationship-tables/4.0#> ;',
    '    owl:versionInfo               "4.0"@en ;',
    '.',
    '',
    '#################################################################',
    '# The annotations',
    '#################################################################',
    '',
    ':permittedBy',
    '    a               owl:AnnotationProperty ;',
    '    skos:prefLabel  "permitted by"@en ;',
    '    skos:definition "The annotation that gives, for each element type, the types this relationship may go to under the relationship tables of Appendix B.5."@en ;',
    '    rdfs:domain     owl:ObjectProperty ;',
    f'    dcterms:source  <{SPEC_TABLES}> ;',
    '.',
    '',
    ':permittedDirectlyBy',
    '    a               owl:AnnotationProperty ;',
    '    skos:prefLabel  "permitted directly by"@en ;',
    '    skos:definition "The annotation that gives, for each element type, the types this relationship may go to directly — that a modeller may draw — under the relationship tables of Appendix B.5."@en ;',
    '    rdfs:domain     owl:ObjectProperty ;',
    f'    dcterms:source  <{SPEC_TABLES}> ;',
    '.',
    '',
    ':drawnBy',
    '    a               owl:AnnotationProperty ;',
    '    skos:prefLabel  "drawn by"@en ;',
    '    skos:definition "The annotation that gives, for each element type, the types the specification\'s metamodel figures draw this relationship to."@en ;',
    '    rdfs:domain     owl:ObjectProperty ;',
    '    dcterms:source  <https://pubs.opengroup.org/architecture/archimate4-doc/> ;',
    '.',
    '']
for rel_class, rel_prop in sorted({r for rels in TABLE_RELATIONSHIPS.values() for r in rels}):
    article = 'an' if rel_class[0] in 'AEIOU' else 'a'
    tables += [f':permits{rel_class}',
               '    a               owl:AnnotationProperty ;',
               f'    skos:prefLabel  "permits {rel_class.lower()}"@en ;',
               f'    skos:definition "An element of this type may have {article} {rel_class.lower()} relationship to an element of the given type, under the relationship tables of Appendix B.5 — directly, or as the result of a derivation."@en ;',
               '    rdfs:domain     owl:Class ;',
               f'    dcterms:source  <{SPEC_TABLES}> ;',
               '.',
               '',
               f'am4:{rel_prop} :permittedBy :permits{rel_class} .',
               '',
               f':permitsDirect{rel_class}',
               '    a                  owl:AnnotationProperty ;',
               f'    rdfs:subPropertyOf :permits{rel_class} ;',
               f'    skos:prefLabel     "permits {rel_class.lower()} directly"@en ;',
               f'    skos:definition    "An element of this type may have {article} {rel_class.lower()} relationship to an element of the given type directly — a modeller may draw it — under the relationship tables of Appendix B.5: an upper-case letter."@en ;',
               '    rdfs:domain        owl:Class ;',
               f'    dcterms:source     <{SPEC_TABLES}> ;',
               '.',
               '',
               f'am4:{rel_prop} :permittedDirectlyBy :permitsDirect{rel_class} .',
               '',
               f':draws{rel_class}',
               '    a                  owl:AnnotationProperty ;',
               f'    rdfs:subPropertyOf :permits{rel_class} ;',
               f'    skos:prefLabel     "draws {rel_class.lower()}"@en ;',
               f'    skos:definition    "The specification\'s metamodel figures draw {article} {rel_class.lower()} relationship from an element of this type to an element of the given type."@en ;',
               '    rdfs:domain        owl:Class ;',
               '    dcterms:source     <https://pubs.opengroup.org/architecture/archimate4-doc/> ;',
               '.',
               '',
               f'am4:{rel_prop} :drawnBy :draws{rel_class} .',
               '']
tables += ['#################################################################',
           '# The tables: for each element type, the types each relationship may go to',
           '#################################################################',
           '']
def property_order(prop):
    """permits…, then permitsDirect…, then draws…."""
    return (prop.startswith('draws'), prop.startswith('permitsDirect'), prop)


citations = []   # (subject term, property, object term, figure URLs), for the reifiers
for source in sorted(permits, key=lambda c: (c == RELATIONSHIP, c)):
    lists = {prop: target_terms(targets) for prop, targets in permits[source].items()}
    for prop, targets in drawn.get(source, {}).items():
        lists[prop] = target_terms(set(targets))
        for term in lists[prop]:
            urls = set().union(*targets.values()) if term in ('arch:Element', 'arch:ModelConcept') else \
                targets[term[len('am4:'):]]
            citations.append((table_term(source), prop, term, sorted(urls)))
    properties = sorted(lists, key=property_order)
    tables.append(table_term(source))
    for i, prop in enumerate(properties):
        end = ' ;' if i < len(properties) - 1 else ' .'
        tables.append(f'    :{prop:<28} {object_list(lists[prop], 33)}{end}')
    tables.append('')

tables += ['#################################################################',
           '# Which figures draw them: a reifier for each relationship the',
           '# metamodel figures draw, citing every figure that draws it',
           '#################################################################',
           '']
for subject, prop, obj, urls in citations:
    tables += [f'[] rdf:reifies <<( {subject} :{prop} {obj} )>> ;',
               f'   dcterms:source {(" ," + chr(10) + "                  ").join(f"<{u}>" for u in urls)} .']
tables.append('')

with open(TABLES_PATH, 'w') as f:
    f.write('\n'.join(tables).rstrip('\n') + '\n')
print(f"Relationship tables for {len(permits)} element types written to {TABLES_PATH}")
