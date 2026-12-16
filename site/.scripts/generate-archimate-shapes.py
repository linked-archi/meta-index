#!/usr/bin/env python3
"""
Generate ArchiMate SHACL shapes from the Archi tool relationship matrix XML, and the same tables as
lookups (archimate3.2-relationship-tables.ttl), which the potential derivation rules read, with the
relationships the specification's metamodel figures draw (archimate/metamodel-figures-3.2.xml), which a
modelling tool may show.

Produces two sets of shapes from the same matrix:
1. Qualified shapes — validate QualifiedRelationship instances (arch:source + arch:target)
2. Unqualified shapes — validate direct triples (am:serves, am:accesses, etc.)

Both use pure SHACL core (no SPARQL) for maximum engine compatibility.

Run it from the root of an assembled tree: it reads the ontology there and writes the shapes and the
tables there, from where they go into meta-archimate.
"""

import os
import re
import xml.etree.ElementTree as ET
from collections import defaultdict

AM = "https://meta.linked.archi/archimate3/onto#"
ARCH = "https://meta.linked.archi/core#"
SHAPES = "https://meta.linked.archi/archimate3/shapes#"

# The folder of the relationship matrices and the metamodel figures. They are not distributed with
# the repositories: ARCHIMATE_MATRICES names the folder, else it is .scripts/archimate in the tree.
MATRICES = os.environ.get('ARCHIMATE_MATRICES', '.scripts/archimate')

# The rights statement of every ArchiMate 3.x asset header: what the cc:license covers.
RIGHTS_LINE = ("    dcterms:rights                '''This document is not the official ArchiMate documentation and is"
               " not endorsed by The Open Group; the cc:license above covers the Linked.Archi modelling work"
               " only.'''@en ;")

REL_MAP = {
    'c': ('Composition', 'composedOf'),
    'g': ('Aggregation', 'aggregates'),
    'a': ('Access', 'accesses'),
    'i': ('Assignment', 'assignedTo'),
    'r': ('Realization', 'realizes'),
    'f': ('Flow', 'flowsTo'),          # (f)low and ser(v)ing, as the tables and Archi's key spell them
    'n': ('Influence', 'influences'),
    'o': ('Association', 'associatedWith'),
    't': ('Triggering', 'triggers'),
    'v': ('Serving', 'serves'),
    's': ('Specialization', 'specializes'),
}

SKIP_CONCEPTS = {'Junction'}

# Junctions can participate in any relationship type as source or target
# per ArchiMate spec Section 5.5. They are not in the matrix but must be
# added to every qualified shape.
JUNCTION_CLASSES = ['Junction_And', 'Junction_Or']

# The matrix lists "Relationship" as a concept: any element and any relationship
# may be associated in either direction, and grouping, location and plateau may
# also aggregate or compose a relationship (spec Appendix B, relationships between
# relationships). It stands for every ArchiMate relationship class, so each
# shape expands it into those classes.
RELATIONSHIP = 'Relationship'
RELATIONSHIP_CLASSES = sorted(qual_class for qual_class, _ in REL_MAP.values())


def classes_of(concept):
    """The am: classes a matrix concept stands for."""
    return RELATIONSHIP_CLASSES if concept == RELATIONSHIP else [concept]


def class_terms(concepts):
    """`[ sh:class am:X ]` for every class the given matrix concepts stand for."""
    return [f'[ sh:class am:{c} ]' for concept in concepts for c in classes_of(concept)]


def source_constraint(concept):
    """The arch:source constraint for a matrix source concept."""
    if concept == RELATIONSHIP:
        return f'sh:or ( {" ".join(class_terms([concept]))} )'
    return f'sh:class am:{concept}'


def parse_matrix(xml_path):
    """Parse XML → {rel_code: {source: [targets]}}"""
    tree = ET.parse(xml_path)
    root = tree.getroot()
    matrix = {}
    for code in REL_MAP:
        matrix[code] = defaultdict(list)

    for source_elem in root.findall('source'):
        source = source_elem.get('concept')
        if source in SKIP_CONCEPTS:
            continue
        for target_elem in source_elem.findall('target'):
            target = target_elem.get('concept')
            if target in SKIP_CONCEPTS:
                continue
            for code in target_elem.get('relations', ''):
                if code in REL_MAP:
                    matrix[code][source].append(target)

    return matrix


def header():
    return """@prefix owl:     <http://www.w3.org/2002/07/owl#> .
@prefix xsd:     <http://www.w3.org/2001/XMLSchema#> .
@prefix rdfs:    <http://www.w3.org/2000/01/rdf-schema#> .
@prefix rdf:     <http://www.w3.org/1999/02/22-rdf-syntax-ns#> .
@prefix skos:    <http://www.w3.org/2004/02/skos/core#> .
@prefix dcterms: <http://purl.org/dc/terms/> .
@prefix bibo:    <http://purl.org/ontology/bibo/> .
@prefix vann:    <http://purl.org/vocab/vann/> .
@prefix cc:      <http://creativecommons.org/ns#> .
@prefix sh:      <http://www.w3.org/ns/shacl#> .

@prefix arch:    <https://meta.linked.archi/core#> .
@prefix am:      <https://meta.linked.archi/archimate3/onto#> .
@prefix :        <https://meta.linked.archi/archimate3/shapes#> .

<https://meta.linked.archi/archimate3/shapes#>
    rdf:type                      owl:Ontology ;
    owl:imports                   <https://meta.linked.archi/core#>,
                                  <https://meta.linked.archi/core-shapes#> ;
    cc:license                    "http://creativecommons.org/licenses/by/4.0/" ;
""" + RIGHTS_LINE + """
    vann:preferredNamespaceUri    "https://meta.linked.archi/archimate3/shapes#" ;
    vann:preferredNamespacePrefix "amsh" ;
    dcterms:creator               "Kalin Maldzhanski"^^xsd:string ;
    dcterms:title                 "Linked.Archi ArchiMate 3.2 SHACL Shapes"@en ;
    dcterms:description           '''SHACL shapes for validating ArchiMate 3.2 model data. Generated from the
ArchiMate relationship validity matrix (Archi tool, MIT license). Validates both qualified
relationship instances and unqualified direct triples. Pure SHACL core — no SPARQL.'''@en ;
    dcterms:created               "2019-03-17"^^xsd:date ;
    dcterms:modified              "2026-10-11"^^xsd:date ;
    dcterms:publisher             "Linked.Archi"@en, <https://linked.archi> ;
    bibo:status                   "draft" ;
    owl:versionIRI                <https://meta.linked.archi/archimate3/shapes/3.2.0#> ;
    owl:versionInfo               "3.2.0"@en ;
.
"""


def or_block(classes, indent=12):
    """Generate sh:or ( [ sh:class am:X ] ... ) block."""
    pad = ' ' * indent
    lines = [f'{pad}[ sh:class am:{c} ]' for c in sorted(classes)]
    return '\n'.join(lines)


def gen_qualified_shapes(matrix):
    """Generate shapes for QualifiedRelationship instances."""
    lines = []
    for code in sorted(REL_MAP.keys()):
        qual_class, predicate = REL_MAP[code]
        source_map = matrix.get(code, {})
        if not source_map:
            continue

        sources = sorted(source_map.keys())
        # The matrix pairs PLUS the junction pairs appended below. Counting only the
        # matrix undercounted every shape by exactly len(JUNCTION_CLASSES) * 2, so all
        # eleven header comments disagreed with the shape they describe - Aggregation
        # said 361 where the shape permits 365. The SHACL was right and the comment was
        # not, which is worse than a wrong comment: it is a wrong comment that reads like
        # a verified figure, and it was quoted downstream as one.
        total = sum(len(v) for v in source_map.values()) + len(JUNCTION_CLASSES) * 2

        lines.append(f'')
        lines.append(f'# ── {qual_class} (qualified) — {total} valid pairs ──')
        lines.append(f'')
        lines.append(f':{qual_class}Shape')
        lines.append(f'    a              sh:NodeShape ;')
        lines.append(f'    sh:targetClass am:{qual_class} ;')
        lines.append(f'    sh:or (')

        for src in sources:
            targets = sorted(source_map[src])
            lines.append(f'        [ sh:and (')
            lines.append(f'            [ sh:property [ sh:path arch:source ; {source_constraint(src)} ] ]')
            lines.append(f'            [ sh:property [ sh:path arch:target ; sh:or (')
            for term in class_terms(targets):
                lines.append(f'                {term}')
            lines.append(f'            ) ] ]')
            lines.append(f'        ) ]')

        # Add junction entries — junctions can be source or target of any relationship type
        for jclass in JUNCTION_CLASSES:
            lines.append(f'        [ sh:and (')
            lines.append(f'            [ sh:property [ sh:path arch:source ; sh:class am:{jclass} ] ]')
            lines.append(f'            [ sh:property [ sh:path arch:target ; sh:class arch:ModelConcept ] ]')
            lines.append(f'        ) ]')
            lines.append(f'        [ sh:and (')
            lines.append(f'            [ sh:property [ sh:path arch:source ; sh:class arch:ModelConcept ] ]')
            lines.append(f'            [ sh:property [ sh:path arch:target ; sh:class am:{jclass} ] ]')
            lines.append(f'        ) ]')

        lines.append(f'    ) ;')
        lines.append(f'    sh:message "Invalid {qual_class}: this source-target pair is not permitted by the ArchiMate specification."@en ;')
        lines.append(f'.')

    return '\n'.join(lines)


def gen_unqualified_shapes(matrix):
    """Generate shapes for direct triples (unqualified predicates)."""
    lines = []

    # Collect per-source: which predicates and which targets
    # Structure: {source: {predicate: [targets]}}
    source_preds = defaultdict(lambda: defaultdict(list))
    for code in REL_MAP:
        qual_class, predicate = REL_MAP[code]
        for src, targets in matrix.get(code, {}).items():
            source_preds[src][predicate].extend(targets)

    for src in sorted(source_preds.keys()):
        preds = source_preds[src]
        lines.append(f'')
        lines.append(f'# ── {src} (unqualified predicates) ──')
        lines.append(f'')
        lines.append(f':{src}RelShape')
        lines.append(f'    a              sh:NodeShape ;')
        for cls in classes_of(src):
            lines.append(f'    sh:targetClass am:{cls} ;')

        for pred in sorted(preds.keys()):
            targets = sorted(set(preds[pred]))
            lines.append(f'    sh:property [')
            lines.append(f'        sh:path am:{pred} ;')
            lines.append(f'        sh:or (')
            # A junction may join relationships of any type, so the direct triple may end at one,
            # as the qualified shapes allow.
            for term in class_terms(targets) + [f'[ sh:class am:{j} ]' for j in JUNCTION_CLASSES]:
                lines.append(f'            {term}')
            lines.append(f'        ) ;')
            lines.append(f'        sh:message "{src} cannot use am:{pred} to connect to this target element type, which is not a junction either."@en ;')
            lines.append(f'    ] ;')
        # A predicate the matrix never permits from this source: none at all.
        for pred in sorted({p for _, p in REL_MAP.values()} - set(preds)):
            lines.append(f'    sh:property [')
            lines.append(f'        sh:path am:{pred} ;')
            lines.append(f'        sh:maxCount 0 ;')
            lines.append(f'        sh:message "{src} cannot use am:{pred} at all."@en ;')
            lines.append(f'    ] ;')

        lines.append(f'.')

    return '\n'.join(lines)


# ── The relationship tables, as lookups ────────────────────────────────────────────────────────
# The same matrix as plain triples, for answering "may this relationship go from this type to that
# one?" with one triple pattern: for each element type, the types each relationship may go to. The
# shapes validate; these are looked up — by the potential derivation rules, which query the data
# graph, where the shapes are not.

TABLES_PATH = 'modelingLanguages/archimate/3.2/archimate3.2-relationship-tables.ttl'
TABLES = 'https://meta.linked.archi/archimate3/relationship-tables#'
# The specification's tables with their case — upper case direct, lower case derived — which the
# Archi tool's matrix does not keep: the same letters, read from the specification.
CASE_MATRIX = os.path.join(MATRICES, 'relationships-3.2.xml')
# The elements that may aggregate, or be composed of, a relationship (Appendix B.6, Table 21).
AGGREGATES_RELATIONSHIPS = ['Grouping', 'Location', 'Plateau']
TABLES_DESCRIPTION = """The relationship tables of ArchiMate 3.2 (Appendix B.5) as lookups: for
each element type, the types each relationship may go to — directly, or as the result of a
derivation — as annotations on the element type (am:Artifact :permitsRealization am:BusinessObject),
and for each relationship the annotation that holds its permissions (am:realizes :permittedBy
:permitsRealization). A relationship permitted to every element type lists arch:Element, and to
every element and relationship arch:ModelConcept.

Each permission also says whether it is direct: :permitsDirectRealization, a subproperty of
:permitsRealization (am:realizes :permittedDirectlyBy :permitsDirectRealization), lists the types the
tables print in upper case — a relationship a modeller may draw. A type :permits… but not
:permitsDirect… is one the specification sanctions only as the conclusion of a derivation. The
relationships to and from relationships, which Table 21 lists without case, are direct, as
association is in the tables, and a grouping's aggregation and composition.

The same tables as the relationship shapes (archimate3.2-relationship-shapes.ttl), generated from the
same matrix, in a form for another use. The shapes validate: SHACL Core, which any SHACL engine runs
and which reports a relationship the tables forbid. These answer a lookup — may this relationship go
from this type to that one, and may a modeller draw it? — with one triple pattern. A tool may use
either: the shapes to validate, and to read the table back out of their sh:or lists; these to look a
relationship up, and to tell one a modeller may draw from one only a derivation gives.

The derivation rules (archimate3.2-derivation-rules.ttl) use these: a SHACL rule queries the data
graph, where the shapes are not, and reading the shapes' lists in SPARQL is slow. A potential rule
derives only what these permit from the one element type to the other, so load this file with the
model to run them: without it, the potential rules derive nothing.

Each relationship the specification's metamodel figures draw is given too: :drawsRealization, a
subproperty of :permitsRealization (am:realizes :drawnBy :drawsRealization), lists the types the figures
draw a realization to from this type — expanded from the abstract types a figure names to the concrete
pairs beneath them that the tables permit directly. They say what the specification illustrates, which a
modelling tool may show; the order in which it proposes relationships is the taxonomy's. Each such
triple's reifier cites, with dcterms:source, every figure that draws it. The generic figures hold within
a layer: across layers the tables give their triggering, flow, access and assignment only as derived (a
business process accessing a data object), and the figures of Chapter 12 draw what holds between layers.
They leave the implementation and migration elements out too, which 3.2 classifies as internal
behaviour, event and passive structure elements: their own figures draw their relationships. A pair a
figure names itself is given as the figure draws it: figure 113 draws a work package realizing and
influencing a requirement, which the tables give only as derived.

This is not an official Open Group document."""


# ── The relationships the metamodel figures draw ───────────────────────────────────────────────────
# Transcribed edge by edge from the specification's figures (metamodel-figures-3.2.xml). An edge between
# abstract types stands for every concrete pair beneath them the tables permit the relationship for
# directly, so it is expanded through the ontology's class hierarchy; a pair the edge names is drawn even
# where the tables give it only as derived. An edge that, so expanded, the tables permit for
# no pair is a misreading, and fails the run — but for types no table lists (junctions).

FIGURES_PATH = os.path.join(MATRICES, 'metamodel-figures-3.2.xml')
ONTO_PATH = 'modelingLanguages/archimate/3.2/archimate3.2-onto.ttl'
SPEC = 'https://pubs.opengroup.org/architecture/archimate3-doc/'
FIGURE_RELATIONS = {qual_class.lower(): qual_class for qual_class, _ in REL_MAP.values()}


def direct_superclasses():
    """Each class's direct superclasses in the ontology: `:Name … rdfs:subClassOf :A, :B ;`."""
    parents = {}
    for block in re.finditer(r'(?ms)^:(\w+)\s*\n(.*?)^\.', open(ONTO_PATH).read()):
        declared = re.findall(r'rdfs:subClassOf\s+([^;]+);', block.group(2))
        parents[block.group(1)] = [term.strip()[1:] for terms in declared for term in terms.split(',')
                                   if term.strip().startswith(':')]
    return parents


def ancestry(concept, superclasses):
    """The class and every class above it."""
    seen, stack = set(), [concept]
    while stack:
        current = stack.pop()
        if current not in seen:
            seen.add(current)
            stack += superclasses.get(current, [])
    return seen


def drawn_relationships(permits, elements):
    """source → draws… → target → the URLs of the figures that draw it."""
    superclasses = direct_superclasses()

    def expand(types, excepted):
        """The types the tables list that a figure's types stand for: "Concept" is any element,
        "Relationship" any relationship."""
        named = types.split()
        found = set(elements) if 'Concept' in named else \
            {c for c in elements if any(t in ancestry(c, superclasses) for t in named)}
        if RELATIONSHIP in named:
            found.add(RELATIONSHIP)
        return {c for c in found if not any(e in ancestry(c, superclasses) for e in (excepted or '').split())}

    drawn = defaultdict(lambda: defaultdict(lambda: defaultdict(set)))
    figures = ET.parse(FIGURES_PATH).getroot()
    for figure in figures:
        for edge in figure:
            qual_class = FIGURE_RELATIONS[edge.get('relation')]
            sources = expand(edge.get('source'), edge.get('sourceExcept'))
            targets = expand(edge.get('target'), edge.get('targetExcept'))
            pairs = {(s, t) for s in sources for t in targets}
            if edge.get('undirected') == 'true':
                pairs |= {(t, s) for s, t in pairs}
            permitted = {(s, t) for s, t in pairs if t in permits.get(s, {}).get(f'permits{qual_class}', set())}
            # A pair the edge names is drawn as the figure has it; one reached through an abstract type or a
            # subclass, only where the tables permit it directly — the tables say what is only derived.
            named = {(s, t) for s in edge.get('source').split() for t in edge.get('target').split()}
            if edge.get('undirected') == 'true':
                named |= {(t, s) for s, t in named}
            unlisted = [t for t in (edge.get('source') + ' ' + edge.get('target')).split()
                        if t != 'Concept' and not expand(t, None)]
            if unlisted and not all(t in JUNCTION_CLASSES for t in unlisted):
                raise SystemExit(f"Figure {figure.get('number')}: {' '.join(unlisted)} — no such type")
            if not permitted:
                if unlisted:
                    print(f"Figure {figure.get('number')}: {edge.get('source')} {edge.get('relation')} "
                          f"{edge.get('target')} names only types no table lists; not published")
                    continue
                raise SystemExit(f"Figure {figure.get('number')}: {edge.get('source')} {edge.get('relation')} "
                                 f"{edge.get('target')} — the tables permit it for no pair: a misreading?")
            for s, t in permitted:
                if (s, t) in named or t in permits[s].get(f'permitsDirect{qual_class}', set()):
                    drawn[s][f'draws{qual_class}'][t].add(figure.get('url'))
    print(f"Drawn in {len(figures)} figures: "
          f"{sum(len(ts) for props in drawn.values() for ts in props.values())} relationships "
          f"from {len(drawn)} element types")
    return drawn


def gen_tables(matrix):
    """The tables file: what each element type may have to which types, per relationship."""
    def term(concept):
        return 'arch:QualifiedRelationship' if concept == RELATIONSHIP else f'am:{concept}'

    elements = {c for code in matrix for s, ts in matrix[code].items() for c in [s, *ts]} - {RELATIONSHIP}

    def targets_of(targets):
        if elements <= targets:
            rest = targets - elements - {RELATIONSHIP}
            return ['arch:ModelConcept' if RELATIONSHIP in targets else 'arch:Element'] + sorted(term(t) for t in rest)
        return sorted(term(t) for t in targets)

    def object_list(terms, indent):
        rows = [' , '.join(terms[i:i + 6]) for i in range(0, len(terms), 6)]
        return (' ,\n' + ' ' * indent).join(rows)

    permits = defaultdict(lambda: defaultdict(set))
    for code, (qual_class, _) in REL_MAP.items():
        for source, targets in matrix[code].items():
            permits[source][f'permits{qual_class}'] |= set(targets)

    # Permitted directly — an upper-case letter in the specification's tables: a modeller may draw it;
    # a lower-case one is permitted only as the conclusion of a derivation. Every letter there is one
    # the matrix above has. The relationships to and from relationships are direct.
    cased = set()
    for source_elem in ET.parse(CASE_MATRIX).getroot().findall('source'):
        source = source_elem.get('concept')
        for target_elem in source_elem.findall('target'):
            target = target_elem.get('concept')
            for ch in target_elem.get('relations', ''):
                qual_class = REL_MAP[ch.lower()][0]
                assert target in permits[source][f'permits{qual_class}'], ('not in the matrix', source, ch, target)
                cased.add((source, qual_class, target))
                if ch.isupper():
                    permits[source][f'permitsDirect{qual_class}'].add(target)
    for source in elements:
        for qual_class, _ in REL_MAP.values():
            for target in permits[source].get(f'permits{qual_class}', set()) - {RELATIONSHIP}:
                assert (source, qual_class, target) in cased, ('no case for', source, qual_class, target)
    for element in elements:
        permits[element]['permitsDirectAssociation'].add(RELATIONSHIP)
        permits[RELATIONSHIP]['permitsDirectAssociation'].add(element)
    for element in AGGREGATES_RELATIONSHIPS:
        for qual_class in ('Aggregation', 'Composition'):
            assert RELATIONSHIP in permits[element][f'permits{qual_class}'], (element, qual_class)
            permits[element][f'permitsDirect{qual_class}'].add(RELATIONSHIP)

    drawn = drawn_relationships(permits, elements)

    lines = [header().split('\n\n<')[0].replace('@prefix :        <https://meta.linked.archi/archimate3/shapes#> .',
                                                   f'@prefix :        <{TABLES}> .')
             .replace('@prefix cc:', '@prefix prov:    <http://www.w3.org/ns/prov#> .\n@prefix cc:'),
             '',
             '#################################################################',
             '# Generated by .scripts/generate-archimate-shapes.py from the',
             '# relationship matrix, as archimate3.2-relationship-shapes.ttl is,',
             '# with the case of the specification\'s tables, and from the',
             '# metamodel figures (archimate/metamodel-figures-3.2.xml): do not',
             '# edit by hand.',
             '#################################################################',
             '',
             f'<{TABLES}>',
             '    rdf:type                      owl:Ontology ;',
             '    owl:imports                   <https://meta.linked.archi/core#>,',
             '                                  <https://meta.linked.archi/archimate3/onto/3.2#> ;',
             '    cc:license                    "http://creativecommons.org/licenses/by/4.0/" ;',
             RIGHTS_LINE,
             f'    vann:preferredNamespaceUri    "{TABLES}" ;',
             '    vann:preferredNamespacePrefix "amrt" ;',
             '    dcterms:creator               "Kalin Maldzhanski"^^xsd:string ;',
             '    dcterms:title                 "Linked.Archi ArchiMate 3.2 Relationship Tables"@en ;',
             "    dcterms:description           '''" + TABLES_DESCRIPTION + "'''@en ;",
             '    dcterms:created               "2026-10-16"^^xsd:date ;',
             '    dcterms:modified              "2026-10-16"^^xsd:date ;',
             '    dcterms:publisher             "Linked.Archi"@en, <https://linked.archi> ;',
             '    bibo:status                   "draft" ;',
             '    dcterms:source                <https://pubs.opengroup.org/architecture/archimate3-doc/ch-relationships-Normative.html> ;',
             '    prov:wasDerivedFrom           <https://pubs.opengroup.org/architecture/archimate3-doc/> ;',
             '    owl:versionIRI                <https://meta.linked.archi/archimate3/relationship-tables/3.2#> ;',
             '    owl:versionInfo               "3.2"@en ;',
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
             '.',
             '',
             ':permittedDirectlyBy',
             '    a               owl:AnnotationProperty ;',
             '    skos:prefLabel  "permitted directly by"@en ;',
             '    skos:definition "The annotation that gives, for each element type, the types this relationship may go to directly — that a modeller may draw — under the relationship tables of Appendix B.5."@en ;',
             '    rdfs:domain     owl:ObjectProperty ;',
             '.',
             '',
             ':drawnBy',
             '    a               owl:AnnotationProperty ;',
             '    skos:prefLabel  "drawn by"@en ;',
             '    skos:definition "The annotation that gives, for each element type, the types the specification\'s metamodel figures draw this relationship to."@en ;',
             '    rdfs:domain     owl:ObjectProperty ;',
             f'    dcterms:source  <{SPEC}> ;',
             '.',
             '']
    for qual_class, predicate in sorted(REL_MAP.values()):
        article = 'an' if qual_class[0] in 'AEIOU' else 'a'
        lines += [f':permits{qual_class}',
                  '    a               owl:AnnotationProperty ;',
                  f'    skos:prefLabel  "permits {qual_class.lower()}"@en ;',
                  f'    skos:definition "An element of this type may have {article} {qual_class.lower()} relationship to an element of the given type, under the relationship tables of Appendix B.5 — directly, or as the result of a derivation."@en ;',
                  '    rdfs:domain     owl:Class ;',
                  '.',
                  '',
                  f'am:{predicate} :permittedBy :permits{qual_class} .',
                  '',
                  f':permitsDirect{qual_class}',
                  '    a                  owl:AnnotationProperty ;',
                  f'    rdfs:subPropertyOf :permits{qual_class} ;',
                  f'    skos:prefLabel     "permits {qual_class.lower()} directly"@en ;',
                  f'    skos:definition    "An element of this type may have {article} {qual_class.lower()} relationship to an element of the given type directly — a modeller may draw it — under the relationship tables of Appendix B.5: an upper-case letter."@en ;',
                  '    rdfs:domain        owl:Class ;',
                  '.',
                  '',
                  f'am:{predicate} :permittedDirectlyBy :permitsDirect{qual_class} .',
                  '',
                  f':draws{qual_class}',
                  '    a                  owl:AnnotationProperty ;',
                  f'    rdfs:subPropertyOf :permits{qual_class} ;',
                  f'    skos:prefLabel     "draws {qual_class.lower()}"@en ;',
                  f'    skos:definition    "The specification\'s metamodel figures draw {article} {qual_class.lower()} relationship from an element of this type to an element of the given type."@en ;',
                  '    rdfs:domain        owl:Class ;',
                  f'    dcterms:source     <{SPEC}> ;',
                  '.',
                  '',
                  f'am:{predicate} :drawnBy :draws{qual_class} .',
                  '']
    lines += ['#################################################################',
              '# The tables: for each element type, the types each relationship may go to',
              '#################################################################',
              '']
    citations = []   # (subject term, property, object term, figure URLs), for the reifiers
    for source in sorted(permits, key=lambda c: (c == RELATIONSHIP, c)):
        lists = {prop: targets_of(targets) for prop, targets in permits[source].items()}
        for prop, targets in drawn.get(source, {}).items():
            lists[prop] = targets_of(set(targets))
            for t in lists[prop]:
                urls = set().union(*targets.values()) if t in ('arch:Element', 'arch:ModelConcept') else \
                    targets[RELATIONSHIP if t == 'arch:QualifiedRelationship' else t[len('am:'):]]
                citations.append((term(source), prop, t, sorted(urls)))
        # permits…, then permitsDirect…, then draws…
        props = sorted(lists, key=lambda prop: (prop.startswith('draws'), prop.startswith('permitsDirect'), prop))
        lines.append(term(source))
        for i, prop in enumerate(props):
            end = ' ;' if i < len(props) - 1 else ' .'
            lines.append(f'    :{prop:<28} {object_list(lists[prop], 33)}{end}')
        lines.append('')

    lines += ['#################################################################',
              '# Which figures draw them: a reifier for each relationship the',
              '# metamodel figures draw, citing every figure that draws it',
              '#################################################################',
              '']
    for subject, prop, obj, urls in citations:
        lines += [f'[] rdf:reifies <<( {subject} :{prop} {obj} )>> ;',
                  f'   dcterms:source {(" ," + chr(10) + "                  ").join(f"<{u}>" for u in urls)} .']
    lines.append('')
    return '\n'.join(lines).rstrip('\n') + '\n'


def gen_attribute_shapes():
    return """
# ── Attribute constraints ──

:AccessAttributeShape
    a              sh:NodeShape ;
    sh:targetClass am:Access ;
    sh:property [
        sh:path        am:accessType ;
        sh:maxCount    0 ;
        sh:severity    sh:Warning ;
        sh:message     "am:accessType is deprecated: type the access am:ReadAccess, am:WriteAccess or am:ReadWriteAccess, or leave it am:Access when the kind is unspecified."@en ;
    ] ;
.

:InfluenceAttributeShape
    a              sh:NodeShape ;
    sh:targetClass am:Influence ;
    sh:property [
        sh:path        am:influenceStrength ;
        sh:maxCount    1 ;
        sh:datatype    xsd:string ;
        sh:message     "influenceStrength must be a string (e.g., +, ++, -, --)."@en ;
    ] ;
.
"""


if __name__ == '__main__':
    import sys
    xml_path = sys.argv[1] if len(sys.argv) > 1 else os.path.join(MATRICES, 'relationships-3.2-archi.xml')
    output_path = sys.argv[2] if len(sys.argv) > 2 else 'modelingLanguages/archimate/3.2/archimate3.2-relationship-shapes.ttl'

    matrix = parse_matrix(xml_path)

    total = sum(sum(len(v) for v in m.values()) for m in matrix.values())
    print(f"Parsed {total} valid source-target-relationship combinations")
    for code in sorted(REL_MAP.keys()):
        qual_class, pred = REL_MAP[code]
        count = sum(len(v) for v in matrix[code].values())
        print(f"  {qual_class} ({pred}): {count} pairs")

    ttl = header()
    ttl += "\n#################################################################\n"
    ttl += "# Part 1: Qualified relationship shapes\n"
    ttl += "#################################################################\n"
    ttl += gen_qualified_shapes(matrix)
    ttl += "\n\n#################################################################\n"
    ttl += "# Part 2: Unqualified (direct triple) shapes\n"
    ttl += "#################################################################\n"
    ttl += gen_unqualified_shapes(matrix)
    ttl += gen_attribute_shapes()

    with open(output_path, 'w') as f:
        f.write(ttl + '\n')

    lines = ttl.count('\n')
    print(f"\nGenerated {output_path} ({lines} lines)")

    with open(TABLES_PATH, 'w') as f:
        f.write(gen_tables(matrix))
    print(f"Generated {TABLES_PATH}")
