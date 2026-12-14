#!/usr/bin/env python3
"""Generate the ArchiMate 4.0 and 3.2 derivation rules (SHACL SPARQL rules) from the specifications'
Appendix B. The rules are written once, in 4.0's vocabulary; 3.2's are the same rules in its names, with
the two places its Appendix B differs (SPECS).

DR1–DR8 (B.2) derive relationships that are valid in any model; PDR1–PDR12 (B.3) relationships that
may hold. Each rule is the join its definition states, plus two things every rule shares, written once
here: the restrictions of B.4 (by the domains of the derived relationship's ends, whether they are
passive structure, and the element the two relationships join at — `b4()`), and the order of strength
used to take the weaker of two relationships (`STRENGTH`).

Two styles:

  inline     (default) the shared parts are written into each rule. Any engine that runs SHACL-AF rules
             with SPARQL 1.2 runs them, and so does plain SPARQL 1.2: each rule's CONSTRUCT runs as it
             is (.scripts/DeriveRules.java, with RDF4J 6).
  functions  the shared parts are SHACL-AF SPARQL functions every rule calls (:derivationAllowed,
             :weaker): a shorter file, for engines that implement SHACL-AF functions with SPARQL 1.2.
             DeriveRules does, and derives the same as from the inline style.

Neither style runs on pyshacl: rdflib (7.6) does not parse SPARQL 1.2's triple terms.

What a rule derives follows its certainty, and the two forms RDF 1.2 has. A valid rule derives a
statement, as B.1 has it "certainly true in any model where these rules apply": the direct triple, the
qualified predicate and the resource, a relationship like any other. A potential rule derives a proposition,
which "may also be wrong ... it is up to the modeler to decide": the resource alone, reifying the triple
without asserting it, which a modeller confirms by asserting the triple, with its qualified predicate.
Either way the resource — typed with the relationship's class, with arch:source and arch:target, and
reifying the triple (rdf:reifies, RDF 1.2) — carries its certainty (:Valid or :Potential), the relationships
it was derived from (prov:wasDerivedFrom) and the activity that generated it (prov:wasGeneratedBy): the
derivation activity — the rule applied to those premises — whose plan is the rule
(prov:qualifiedAssociation, prov:hadPlan). A rule is a definition, applied again and again — a prov:Plan,
not an activity. What runs the rules — an application, a pipeline — records its run: an activity of its
own, with its agent and when it ran, of which each derivation activity it produced is part
(dcterms:isPartOf). What the modeller stated is told from what a rule derived by the graph, in a store (a
derivation is kept in .../graph/derived), and by the resource: a relationship may have several reifiers,
the modeller's and one per derivation. A derivation's IRI is in the model's namespace, in the layout every
Linked.Archi tool mints (DD-41): a relationship, {ns}relationship/{digest}, the digest of its rule and
premises, with its derivation activity and the association under it as parts, .../activity and
.../activity/association — so deriving again gives the same resources, and each way a relationship is
derived has its own. A digest is the first 20 hex characters of the SHA-256 of a key, as DD-41 has it; the
key is the rule and its premises' terms, joined by spaces, which no IRI holds, so every SPARQL engine builds
it alike. With no model loaded, or several — a run across models — they belong to no model's namespace, and
are in urn:linked-archi:. The rules are SPARQL 1.2.

Premises are qualified relationships, and the rules match them as such: a relationship of the premise's
kind (its class's arch:unqualifiedForm — its own class, as am4:Composition is a subclass of
am4:Aggregation and a composition is not an aggregation premise), from one element to the other. A
shape that runs before the rules (:QualifyRelationships, sh:order -1, which SHACL-AF orders across
shapes) gives each relationship the model states only as a direct triple a qualified relationship of
its class, which reifies it — as a modeller may — so every premise is a resource; RDF 1.2 expects
further statements about a reifier, not a triple term, and PROV derives from entities. Its IRI is
{ns}relationship/{digest} of the triple, "s p o": the one la-gram gives such a triple when it opens a model.

Certainty, and what a rule derives from:

  tables      a potential rule derives only what the relationship tables of B.5 permit between the two
              element types — PDR12's "only if the metamodel allows", and for every potential rule, as
              B.4 alone lets through what the tables forbid. The tables are a data file of their own,
              archimate4-relationship-tables.ttl (am4rt:permitsRealization, …; am4rt:permittedBy), written
              by .scripts/generate-archimate4-shapes.py from the same matrix as the relationship shapes:
              a rule queries the data graph, where the shapes are not. The rules file requires it
              (dcterms:requires); load it with the model.
  premises    a rule derives only from relationships that hold: their triple is asserted, in the model
              or by a valid derivation. A relationship that is only :Potential is for the modeller to
              confirm (B.3), not to derive from, and so is any other resource whose triple is not
              asserted; so is the potential derivation of a triple that something else asserts, unless
              the modeller confirmed it — their qualified predicate leads to it. So the rules give the
              closure of valid derivations (B.2's rules chain), and one layer of potential ones. The relationship
              tables of B.5 go further: they count as derived some relationships reached only through
              a potential one (examples/archimate<version>-derivation-tables.differences.tsv, checked
              by .scripts/check-archimate-derivation-tables.sh); the rules leave those to the modeller.
  upgrade     a valid rule also derives a relationship that so far is only :Potential: it gains a valid
              derivation beside the potential one, its triple is asserted, and :Valid wins.

The rules file is written by this script: change the rules here, not in the .ttl. Its header (the
ontology declaration) is kept from the file as it is.

Usage: python3 .scripts/generate-archimate-derivation-rules.py [--spec 4.0|3.2] [--style inline|functions] [output.ttl]
"""
import argparse
from pathlib import Path

ROOT = Path(__file__).resolve().parent.parent

# The specifications the rules are written for. The rules below are written once, in ArchiMate 4.0's
# vocabulary; 3.2's are the same rules, its names put in (`names`, in order), with the two places its
# Appendix B differs: PDR12 also takes a grouping's composition, and B.4 lets a grouping, location or
# plateau have a derived composition to a relationship too (`compositions`).
SPECS = {
    '4.0': {
        'rules': ROOT / 'modelingLanguages/archimate/4.0/archimate4-derivation-rules.ttl',
        'tables': 'https://meta.linked.archi/archimate4/relationship-tables#',
        'tables_prefix': 'am4rt',
        'appendix': 'https://pubs.opengroup.org/architecture/archimate4-doc/appendixb.html',
        'anchors': True,
        'compositions': False,
        'names': [],
    },
    '3.2': {
        'rules': ROOT / 'modelingLanguages/archimate/3.2/archimate3.2-derivation-rules.ttl',
        'tables': 'https://meta.linked.archi/archimate3/relationship-tables#',
        'tables_prefix': 'amrt',
        'appendix': 'https://pubs.opengroup.org/architecture/archimate3-doc/ch-relationships-Normative.html',
        'anchors': False,
        'compositions': True,
        'names': [
            ('am4:ImplementationAndMigrationDomainElement', 'am:ImplementationAndMigrationLayerElement'),
            ('am4:StrategyElement', 'am:StrategyLayerElement'),
            ('am4:AndJunction', 'am:Junction_And'),
            ('am4:OrJunction', 'am:Junction_Or'),
            ('https://meta.linked.archi/archimate4/derivation#', 'https://meta.linked.archi/archimate3/derivation#'),
            ('https://meta.linked.archi/archimate4/relationship-tables#', 'https://meta.linked.archi/archimate3/relationship-tables#'),
            ('archimate4-relationship-tables.ttl', 'archimate3.2-relationship-tables.ttl'),
            ('archimate4-relationship-shapes.ttl', 'archimate3.2-relationship-shapes.ttl'),
            ('archimate4-derivation-rules.ttl', 'archimate3.2-derivation-rules.ttl'),
            ('am4rt:', 'amrt:'),
            ('am4:', 'am:'),
            ('ArchiMate 4.0', 'ArchiMate 3.2'),
        ],
    },
}
SPEC = SPECS['4.0']                      # the one being written: set by generate()


def source(anchor):
    """The specification's Appendix B, at a section where its pages have anchors."""
    return f'<{SPEC["appendix"]}#sec-{anchor}>' if SPEC['anchors'] else f'<{SPEC["appendix"]}>'


def translate(text):
    """The text, in the vocabulary of the specification being written."""
    for old, new in SPEC['names']:
        text = text.replace(old, new)
    return text

STRUCTURAL = ['am4:realizes', 'am4:assignedTo', 'am4:aggregates', 'am4:composedOf']
DEPENDENCY = ['am4:associatedWith', 'am4:influences', 'am4:accesses', 'am4:serves']
DYNAMIC = ['am4:triggers', 'am4:flowsTo']
ANY = STRUCTURAL + DEPENDENCY + DYNAMIC

# Order of strength (B.2), weakest first: structural, and dependency.
STRENGTH = {p: i for order in (STRUCTURAL, DEPENDENCY) for i, p in enumerate(order, 1)}


# ── Appendix B.4, written once ─────────────────────────────────────────────────────────────────
# What each restriction reads about the derived relationship's ends and the element its premises join
# at, and the restrictions, each the case it rules out. The rules leave such a derivation out (b4());
# the validation shape reports one that something else derived (b4_validation()).

JUNCTIONS = ['am4:AndJunction', 'am4:OrJunction']


def domain_of(x):
    """The B.4 domain of `x`: R(elationships), M(otivation), S(trategy), I(mplementation and
    migration), C(ore: the Business, Application, Technology and Common domains) — or J for a junction,
    which is in no domain: a connector, not a concept."""
    def isa(cls):
        return f'EXISTS {{ {x} rdf:type/rdfs:subClassOf* {cls} }}'
    junction = f'EXISTS {{ {x} rdf:type/rdfs:subClassOf* ?_junction . FILTER(?_junction IN ({", ".join(JUNCTIONS)})) }}'
    return (f'IF({isa("arch:QualifiedRelationship")}, "R", IF({junction}, "J", IF({isa("am4:MotivationElement")}, "M", '
            f'IF({isa("am4:StrategyElement")}, "S", IF({isa("am4:ImplementationAndMigrationDomainElement")}, "I", "C")))))')


def is_kind(x, kinds, var):
    return f'EXISTS {{ {x} rdf:type/rdfs:subClassOf* {var} . FILTER({var} IN ({", ".join(kinds)})) }}'


def b4_binds(a, b, via, v, via_optional=False):
    """What the restrictions read: the domains of the ends and of the element the premises join at,
    whether the ends are passive structure, whether the source gathers (grouping, location, plateau)
    and whether the join is a grouping or location. With no join element bound, its facts are left
    unbound, and the restrictions that read them do not apply."""
    def at_via(expression):
        return f'IF(BOUND({via}), {expression}, ?_unbound)' if via_optional else expression
    return [
        f'BIND({domain_of(a)} AS {v}from)',
        f'BIND({domain_of(b)} AS {v}to)',
        f'BIND({at_via(domain_of(via))} AS {v}through)',
        f'BIND(EXISTS {{ {a} rdf:type/rdfs:subClassOf* am4:PassiveStructureElement }} AS {v}passiveFrom)',
        f'BIND(EXISTS {{ {b} rdf:type/rdfs:subClassOf* am4:PassiveStructureElement }} AS {v}passiveTo)',
        f'BIND({is_kind(a, ["am4:Grouping", "am4:Location", "am4:Plateau"], v + "fromKind")} AS {v}fromGathers)',
        f'BIND({at_via(is_kind(via, ["am4:Grouping", "am4:Location"], v + "viaKind"))} AS {v}viaGroups)',
    ]


# (group, what it rules out, the condition: {v} the variables' prefix, {r} the relationship). A junction
# (J) is in no domain, so the domain restrictions pass it by; those on the join element apply only
# when the ends and the join are all in a domain.
B4_WRITTEN = [
    ('between domains', 'from Core, Strategy or Implementation and Migration to Motivation, only assignment, realization, influence or association',
     '{v}from IN ("I", "C", "S") && {v}to = "M" && {r} NOT IN (am4:assignedTo, am4:realizes, am4:influences, am4:associatedWith)'),
    ('between domains', 'from Motivation to Core, Strategy or Implementation and Migration, only association',
     '{v}from = "M" && {v}to IN ("I", "C", "S") && {r} != am4:associatedWith'),
    ('between domains', 'from Core or Implementation and Migration to Strategy, only realization or association',
     '{v}from IN ("I", "C") && {v}to = "S" && {r} NOT IN (am4:realizes, am4:associatedWith)'),
    ('between domains', 'from Strategy to Core or Implementation and Migration, only association',
     '{v}from = "S" && {v}to IN ("I", "C") && {r} != am4:associatedWith'),
    ('between domains', 'from Implementation and Migration to Core, only realization or association',
     '{v}from = "I" && {v}to = "C" && {r} NOT IN (am4:realizes, am4:associatedWith)'),
    ('between domains', 'from Core to Implementation and Migration, only assignment or association',
     '{v}from = "C" && {v}to = "I" && {r} NOT IN (am4:assignedTo, am4:associatedWith)'),
    ('to and from relationships', 'from a grouping, location or plateau to a relationship, only {gathers}',
     '{v}to = "R" && {v}fromGathers && {r} NOT IN ({gathering}am4:aggregates, am4:associatedWith)'),
    ('to and from relationships', 'from any other element to a relationship, only association',
     '{v}to = "R" && !{v}fromGathers && {r} != am4:associatedWith'),
    ('to and from relationships', 'from a relationship, only association',
     '{v}from = "R" && {r} != am4:associatedWith'),
    ('by the kind of relationship and of element', 'influence only to Motivation',
     '{r} = am4:influences && {v}to != "M"'),
    ('by the kind of relationship and of element', 'access only to passive structure',
     '{r} = am4:accesses && !{v}passiveTo'),
    ('by the kind of relationship and of element', 'to passive structure from anything else, only access, assignment or association',
     '!{v}passiveFrom && {v}passiveTo && {r} NOT IN (am4:accesses, am4:assignedTo, am4:associatedWith)'),
    ('by the kind of relationship and of element', 'between passive structure, only realization or association',
     '{v}passiveFrom && {v}passiveTo && {r} NOT IN (am4:realizes, am4:associatedWith)'),
    ('by the kind of relationship and of element', 'from passive structure to anything else, only realization, influence or association',
     '{v}passiveFrom && !{v}passiveTo && {r} NOT IN (am4:realizes, am4:influences, am4:associatedWith)'),
    ('through an element of a third domain (but Core between I and M or S), or a grouping or location between I and M or S',
     'not through an element of a domain neither end is in (but Core between Implementation and Migration and Motivation or Strategy)',
     'BOUND({v}through) && {v}from != "J" && {v}through != "J" && {v}to != "J" && {v}through != {v}from && {v}through != {v}to '
     '&& !({v}from = "I" && {v}through = "C" && {v}to IN ("M", "S"))'),
    ('through an element of a third domain (but Core between I and M or S), or a grouping or location between I and M or S',
     'from Implementation and Migration to Motivation or Strategy, not through a grouping or location',
     'BOUND({v}viaGroups) && {v}from = "I" && {v}to IN ("M", "S") && {v}viaGroups'),
]


def restrictions():
    """B.4's restrictions, as the specification being written has them: 3.2 lets a grouping, location
    or plateau have a derived composition to a relationship, 4.0 only an aggregation."""
    compositions = SPEC['compositions']
    return [(g, text.replace('{gathers}', 'composition, aggregation or association' if compositions
                             else 'aggregation or association'),
             condition.replace('{gathering}', 'am4:composedOf, ' if compositions else ''))
            for g, text, condition in B4_WRITTEN]


def b4(a, rel, b, via, v):
    """The restrictions of B.4 on deriving `rel` from `a` to `b` through `via`, as SPARQL lines that
    leave a disallowed derivation out. `v` prefixes the variables they bind."""
    lines = ['# Appendix B.4. Domains: R relationships, M motivation, S strategy, I implementation and migration, '
             'C core; J a junction, in none.'] + b4_binds(a, b, via, v)
    group = None
    for g, _, condition in restrictions():
        if g != group:
            lines.append(f'# … {g}')
            group = g
        lines.append(f'FILTER(!({condition.format(v=v, r=rel)}))')
    return lines


def b4_validation():
    """The validation shape's query: a derivation — a resource with a :derivationCertainty — that a
    restriction of B.4 rules out, with what it rules out as ?value. Its relationship is its class's
    unqualified form, its ends arch:source and arch:target, and the element its premises join at
    the one two of them share that is neither end. Specialization is not checked."""
    reasons = ''.join(f'IF({condition.format(v="?_", r="?_relationship")}, "{text}", ' for _, text, condition in restrictions())
    return (['SELECT $this ?value WHERE {',
             '    $this arch:source ?_a ; arch:target ?_b ; rdf:type/arch:unqualifiedForm ?_relationship .',
             '    FILTER(?_relationship != am4:specializes)    # B.4 is not applied to specialization',
             '    OPTIONAL { $this prov:wasDerivedFrom ?_premise1 , ?_premise2 . FILTER(STR(?_premise1) < STR(?_premise2))',
             '               ?_premise1 arch:source|arch:target ?_via . ?_premise2 arch:source|arch:target ?_via .',
             '               FILTER(?_via != ?_a && ?_via != ?_b) }']
            + ['    ' + line for line in b4_binds('?_a', '?_b', '?_via', '?_', via_optional=True)]
            + [f'    BIND(COALESCE({reasons}""{")" * len(restrictions())}, "") AS ?value)',
               '    FILTER(?value != "")',
               '}'])


# ── The rules ──────────────────────────────────────────────────────────────────────────────────
# derived: (source, predicate, target); via: the element the two premises join at; sources: the two
# relationships it is derived from, its premises; ranges: the relationships a variable ranges over;
# weaker: (a, b, out) to bind `out` to the weaker of a and b.
# target: the elements $this ranges over — every element the first premise can start from. A premise's
# triple is asserted, by the modeller or a valid derivation, so sh:targetSubjectsOf finds them.

def rule(key, name, label, certainty, target, definition, derived, via, sources, ranges=None, weaker=None):
    return dict(key=key, name=name, label=label, certainty=certainty, target=target, definition=definition,
                derived=derived, via=via, sources=sources, ranges=ranges or {}, weaker=weaker)


RULES = [
    rule('DR1', 'TransitivityOfSpecialization', 'DR1: Transitivity of specialization', 'Valid',
         'sh:targetSubjectsOf am4:specializes',
         'If a is a specialization of b, and b of c, then a is a specialization of c.',
         ('$this', 'am4:specializes', '?c'), '?b', ('$this am4:specializes ?b', '?b am4:specializes ?c')),
    rule('DR2', 'DerivationBetweenStructuralRelationships', 'DR2: Derivation between structural relationships', 'Valid',
         'sh:targetClass arch:ModelConcept',
         'Two structural relationships in line — from a to b and from b to c — give the weaker of the two from a to '
         'c. Structural strength, weakest first: realization, assignment, aggregation, composition.',
         ('$this', '?u', '?c'), '?b', ('$this ?s ?b', '?b ?t ?c'),
         ranges={'?s': STRUCTURAL, '?t': STRUCTURAL}, weaker=('?s', '?t', '?u')),
    rule('DR3', 'DerivationBetweenStructuralAndDependencyRelationships',
         'DR3: Derivation between structural and dependency relationships', 'Valid',
         'sh:targetClass arch:ModelConcept',
         'A structural relationship from a to b and a dependency relationship from b to c give that dependency '
         'relationship from a to c.',
         ('$this', '?t', '?c'), '?b', ('$this ?s ?b', '?b ?t ?c'),
         ranges={'?s': STRUCTURAL, '?t': DEPENDENCY}),
    rule('DR4', 'DerivationBetweenOpposingStructuralAndDependencyRelationships',
         'DR4: Derivation between opposing structural and dependency relationships', 'Valid',
         'sh:targetClass arch:ModelConcept',
         'A structural relationship from a to b and a dependency relationship from c to b give that dependency '
         'relationship from c to a.',
         ('?c', '?t', '$this'), '?b', ('$this ?s ?b', '?c ?t ?b'),
         ranges={'?s': STRUCTURAL, '?t': DEPENDENCY}),
    rule('DR5', 'DerivationBetweenStructuralAndDynamicRelationships',
         'DR5: Derivation between structural and dynamic relationships', 'Valid',
         'sh:targetClass arch:ModelConcept',
         'A structural relationship from a to b and a dynamic relationship (triggering or flow) from b to c give '
         'that dynamic relationship from a to c.',
         ('$this', '?t', '?c'), '?b', ('$this ?s ?b', '?b ?t ?c'),
         ranges={'?s': STRUCTURAL, '?t': DYNAMIC}),
    rule('DR6', 'DerivationBetweenStructuralAndFlowRelationships',
         'DR6: Derivation between structural and flow relationships', 'Valid',
         'sh:targetClass arch:ModelConcept',
         'A structural relationship from a to b and a flow from c to b give a flow from c to a.',
         ('?c', 'am4:flowsTo', '$this'), '?b', ('$this ?s ?b', '?c am4:flowsTo ?b'),
         ranges={'?s': STRUCTURAL}),
    rule('DR7', 'DerivationBetweenStructuralAndTriggeringRelationships',
         'DR7: Derivation between structural and triggering relationships', 'Valid',
         'sh:targetSubjectsOf am4:triggers',
         'A triggering relationship from a to b and a structural relationship from b to c give a triggering '
         'relationship from a to c.',
         ('$this', 'am4:triggers', '?c'), '?b', ('$this am4:triggers ?b', '?b ?t ?c'),
         ranges={'?t': STRUCTURAL}),
    rule('DR8', 'DerivationBetweenTriggeringRelationships', 'DR8: Derivation between triggering relationships', 'Valid',
         'sh:targetSubjectsOf am4:triggers',
         'Triggering is transitive: a triggers b and b triggers c give a triggers c.',
         ('$this', 'am4:triggers', '?c'), '?b', ('$this am4:triggers ?b', '?b am4:triggers ?c')),
    rule('PDR1', 'SpecializationAndOtherRelationshipInLine', 'PDR1: Specialization and another relationship, in line',
         'Potential', 'sh:targetSubjectsOf am4:specializes',
         'a is a specialization of b and b has a structural, dependency or dynamic relationship to c: a may have '
         'it to c.',
         ('$this', '?t', '?c'), '?b', ('$this am4:specializes ?b', '?b ?t ?c'),
         ranges={'?t': ANY}),
    rule('PDR2', 'SpecializationAndOtherRelationshipOpposite',
         'PDR2: Specialization and another relationship, in the opposite direction', 'Potential',
         'sh:targetSubjectsOf am4:specializes',
         'a is a specialization of b and c has a structural, dependency or dynamic relationship to b: c may have '
         'it to a.',
         ('?c', '?t', '$this'), '?b', ('$this am4:specializes ?b', '?c ?t ?b'),
         ranges={'?t': ANY}),
    rule('PDR3', 'SpecializationSourceAndOtherRelationship',
         'PDR3: Another relationship from the specialized element', 'Potential',
         'sh:targetSubjectsOf am4:specializes',
         'a is a specialization of b and a has a structural, dependency or dynamic relationship to c: b may have '
         'it to c.',
         ('?b', '?t', '?c'), '$this', ('$this am4:specializes ?b', '$this ?t ?c'),
         ranges={'?t': ANY}),
    rule('PDR4', 'OtherRelationshipToSpecializedElement',
         'PDR4: Another relationship to the specialized element', 'Potential',
         'sh:targetSubjectsOf am4:specializes',
         'a is a specialization of b and c has a structural, dependency or dynamic relationship to a: c may have '
         'it to b.',
         ('?c', '?t', '?b'), '$this', ('$this am4:specializes ?b', '?c ?t $this'),
         ranges={'?t': ANY}),
    rule('PDR5', 'StructuralAndDependencyAtSource', 'PDR5: Dependency to the source of a structural relationship',
         'Potential', 'sh:targetClass arch:ModelConcept',
         'A structural relationship from a to b and a dependency relationship from c to a: c may have that '
         'dependency relationship to b.',
         ('?c', '?t', '?b'), '$this', ('$this ?s ?b', '?c ?t $this'),
         ranges={'?s': STRUCTURAL, '?t': DEPENDENCY}),
    rule('PDR6', 'StructuralAndDependencyFromSource', 'PDR6: Dependency from the source of a structural relationship',
         'Potential', 'sh:targetClass arch:ModelConcept',
         'A structural relationship from a to b and a dependency relationship from a to c: b may have that '
         'dependency relationship to c.',
         ('?b', '?t', '?c'), '$this', ('$this ?s ?b', '$this ?t ?c'),
         ranges={'?s': STRUCTURAL, '?t': DEPENDENCY}),
    rule('PDR7', 'DerivationBetweenDependencyRelationships', 'PDR7: Derivation between dependency relationships',
         'Potential', 'sh:targetClass arch:ModelConcept',
         'Two dependency relationships in line — from a to b and from b to c — may give the weaker of the two from '
         'a to c. Dependency strength, weakest first: association, influence, access, serving.',
         ('$this', '?u', '?c'), '?b', ('$this ?s ?b', '?b ?t ?c'),
         ranges={'?s': DEPENDENCY, '?t': DEPENDENCY}, weaker=('?s', '?t', '?u')),
    rule('PDR8', 'FlowAndStructuralInLine', 'PDR8: Flow and a structural relationship, in line', 'Potential',
         'sh:targetSubjectsOf am4:flowsTo',
         'A flow from a to b and a structural relationship from b to c: a may have a flow to c.',
         ('$this', 'am4:flowsTo', '?c'), '?b', ('$this am4:flowsTo ?b', '?b ?t ?c'),
         ranges={'?t': STRUCTURAL}),
    rule('PDR9', 'StructuralAndDynamicFromSource', 'PDR9: Dynamic relationship from the source of a structural relationship',
         'Potential', 'sh:targetClass arch:ModelConcept',
         'A structural relationship from a to b and a dynamic relationship (triggering or flow) from a to c: b may '
         'have that dynamic relationship to c.',
         ('?b', '?t', '?c'), '$this', ('$this ?s ?b', '$this ?t ?c'),
         ranges={'?s': STRUCTURAL, '?t': DYNAMIC}),
    rule('PDR10', 'DerivationBetweenFlowRelationships', 'PDR10: Derivation between flow relationships', 'Potential',
         'sh:targetSubjectsOf am4:flowsTo',
         'A flow from a to b and a flow from b to c: a may have a flow to c.',
         ('$this', 'am4:flowsTo', '?c'), '?b', ('$this am4:flowsTo ?b', '?b am4:flowsTo ?c')),
    rule('PDR11', 'TriggeringAndStructuralOpposite', 'PDR11: Triggering and a structural relationship to its target',
         'Potential', 'sh:targetSubjectsOf am4:triggers',
         'A triggering relationship from a to b and a structural relationship from c to b: a may trigger c.',
         ('$this', 'am4:triggers', '?c'), '?b', ('$this am4:triggers ?b', '?c ?t ?b'),
         ranges={'?t': STRUCTURAL}),
    rule('PDR12', 'GroupingMembers', 'PDR12: Elements aggregated in a grouping', 'Potential',
         'sh:targetClass am4:Grouping',
         'A grouping b aggregates a and has a realization or assignment relationship to c: a may have it to c, '
         'where the relationship tables allow it.',
         ('?a', '?t', '?c'), '$this', ('$this am4:aggregates ?a', '$this ?t ?c'),
         ranges={'?t': ['am4:realizes', 'am4:assignedTo']}),
]

# 3.2's PDR12: "with S being Aggregation or Composition".
PDR12_WITH_COMPOSITION = rule(
    'PDR12', 'GroupingMembers', 'PDR12: Elements aggregated or composed in a grouping', 'Potential',
    'sh:targetClass am4:Grouping',
    'A grouping b aggregates or is composed of a and has a realization or assignment relationship to c: a may '
    'have it to c, where the relationship tables allow it.',
    ('?a', '?t', '?c'), '$this', ('$this ?g ?a', '$this ?t ?c'),
    ranges={'?g': ['am4:aggregates', 'am4:composedOf'], '?t': ['am4:realizes', 'am4:assignedTo']})


def rules():
    """The rules, as the specification being written has them."""
    if not SPEC['compositions']:
        return RULES
    return [PDR12_WITH_COMPOSITION if r['key'] == 'PDR12' else r for r in RULES]


# ── Rendering ──────────────────────────────────────────────────────────────────────────────────

def relationship(var, triple):
    """`var`, a qualified relationship — the modeller's, or a derivation — from the triple's subject
    to its object, of a class whose unqualified form is its predicate. Its own
    class: every qualified class names its unqualified form, and a composition is not an aggregation
    because am4:Composition is a subclass of am4:Aggregation."""
    s, p, o = triple.split()
    return f'{var} arch:source {s} ; arch:target {o} ; rdf:type/arch:unqualifiedForm {p}'


def digest(key):
    """DD-41's digest of a key: the first 20 hex characters of its SHA-256, as the converters' IriSegment.digest
    gives it. The key's parts are IRIs and a rule's key, joined by spaces, which none of them holds."""
    return f'SUBSTR(SHA256({key}), 1, 20)'


# What identifies the qualified relationship of a direct triple: the triple, "s p o". la-gram digests the same
# key when it gives a triple a resource on opening a model, so the two name it alike.
TRIPLE_KEY = 'CONCAT(STR($this), " ", STR(?p), " ", STR(?o))'


def namespace_lines():
    """?_base: the model's namespace (vann:preferredNamespaceUri on its arch:Model); with no model, or
    several — a run across models, whose derivations belong to no one of them — urn:linked-archi:."""
    return [
        'OPTIONAL { SELECT (IF(COUNT(DISTINCT ?_namespace) = 1, SAMPLE(?_namespace), "urn:linked-archi:") AS ?_modelNamespace) '
        'WHERE { ?_model a arch:Model ; vann:preferredNamespaceUri ?_namespace } }',
        'BIND(COALESCE(STR(?_modelNamespace), "urn:linked-archi:") AS ?_base)',
    ]


def class_line(pred):
    """?_class: the most general relationship class whose unqualified form is `pred` (am4:accesses: am4:Access)."""
    return (f'OPTIONAL {{ ?_class arch:unqualifiedForm {pred} ; rdfs:subClassOf+ arch:QualifiedRelationship . '
            f'FILTER NOT EXISTS {{ ?_class rdfs:subClassOf+ ?_general . ?_general arch:unqualifiedForm {pred} }} }}')


def qualified_line(pred):
    """?_qualified: the qualified property leading to ?_class (am4:accesses: am4:qualifiedAccess)."""
    return f'OPTIONAL {{ ?_qualified arch:unqualifiedForm {pred} ; rdfs:range ?_class }}'


def unconfirmed(var, src):
    """Not the potential derivation of a relationship, unless the modeller confirmed it: their qualified
    predicate leads to it. A premise, or a relationship's existing resource, is anything else."""
    return f'FILTER NOT EXISTS {{ {var} :derivationCertainty :Potential . FILTER NOT EXISTS {{ {src} ?_leads {var} }} }}'


def tables_lines(src, pred, tgt):
    """Appendix B.5, for a potential rule: the relationship tables permit the relationship from the
    source's type to the target's — as archimate4-relationship-tables.ttl gives them (am4rt:permittedBy,
    am4rt:permits…), which is loaded with the model. B.4 is
    coarser: by domain and passive structure, not by type. PDR12 asks for this in so many words."""
    return ['# Appendix B.5: the relationship tables permit it from the one element type to the other.',
            f'FILTER EXISTS {{ {pred} am4rt:permittedBy ?_permits . {src} rdf:type/rdfs:subClassOf* ?_sourceType . '
            f'?_sourceType ?_permits ?_targetType . {tgt} rdf:type/rdfs:subClassOf* ?_targetType }}']


def resource_lines(r):
    """The derivation's resource: the relationship's class, and an IRI in the model's namespace, in the
    layout of DD-41 — a relationship, relationship/{digest} of the rule and its premises — so deriving again
    from the same model gives the same resources, and each way of deriving a relationship has its own; under
    it, its parts: its derivation activity, and the association that names the rule as its plan."""
    src, pred, tgt = r['derived']
    terms = [term for premise in r['sources'] for term in premise.split()]
    key = 'CONCAT(' + ', " ", '.join([f'"{r["key"]}"'] + [f'STR({term})' for term in terms]) + ')'
    return (["# The derivation's resource: the relationship's class, and an IRI in the model's namespace;",
             "# its derivation activity, and the association naming the rule as its plan, are parts of it.",
             class_line(pred)] + ([qualified_line(pred)] if r['certainty'] == 'Valid' else []) + namespace_lines() +
            [f'BIND(IRI(CONCAT(?_base, "relationship/", {digest(key)})) AS ?_resource)',
             'BIND(IRI(CONCAT(STR(?_resource), "/activity")) AS ?_activity)',
             'BIND(IRI(CONCAT(STR(?_activity), "/association")) AS ?_association)'])


def where_lines(r, style):
    """A rule's WHERE: what its variables range over, its premises, the weaker of two, then B.4.

    The ranges come first, as VALUES, so that nothing after them — the weaker of two in particular —
    is evaluated for a relationship the rule is not about."""
    src, pred, tgt = r['derived']
    weak = r['weaker'] or ()
    lines = []
    for var, preds in r['ranges'].items():
        if style == 'inline' and var in weak[:2]:
            # With their strength, to take the weaker of the two.
            pairs = ' '.join(f'({p} {STRENGTH[p]})' for p in preds)
            lines.append(f'VALUES ({var} {var}Strength) {{ {pairs} }}')
        else:
            lines.append(f'VALUES {var} {{ {" ".join(preds)} }}')
    lines.append('# The premises: relationships that hold — their triple is asserted, by the modeller or a valid '
                 'derivation — not the potential derivation of one, unless the modeller confirmed it.')
    for i, premise in enumerate(r['sources'], 1):
        lines.append(f'{premise} .')
        lines.append(f'{relationship(f"?_premise{i}", premise)} .')
        lines.append(unconfirmed(f'?_premise{i}', premise.split()[0]))
    if weak:
        a, b, out = weak
        lines.append(f'BIND(IF({a}Strength <= {b}Strength, {a}, {b}) AS {out})    # the weaker of the two'
                     if style == 'inline' else f'BIND(:weaker({a}, {b}) AS {out})')
    lines.append(f'FILTER({src} != {tgt})')
    if r['certainty'] == 'Valid':
        lines.append('# Not there yet: its triple is not asserted. There only as potential, a valid derivation makes it valid.')
        lines.append(f'FILTER NOT EXISTS {{ {src} {pred} {tgt} }}')
    else:
        lines.append('# Not there yet: neither asserted nor derived.')
        lines.append(f'FILTER NOT EXISTS {{ {src} {pred} {tgt} }}')
        lines.append(f'FILTER NOT EXISTS {{ {relationship("?_existing", f"{src} {pred} {tgt}")} ; '
                     ':derivationCertainty ?_certainty }')
        lines += tables_lines(src, pred, tgt)
    if pred == 'am4:specializes':
        lines.append('# Appendix B.4 is not applied to specialization: its restrictions, read literally, would stop '
                     'one passive structure element specializing another, which the relationship tables permit.')
    elif style == 'inline':
        lines += b4(src, pred, tgt, r['via'], '?_')
    else:
        lines.append(f'FILTER(:derivationAllowed({src}, {pred}, {tgt}, {r["via"]}))    # Appendix B.4')
    lines += resource_lines(r)
    return lines


def indent(lines, n):
    return '\n'.join((' ' * n + line) if line else line for line in lines)


def rule_shape(r, style):
    """A rule's shape — where it applies, its targets — and the rule itself, by its own IRI: the plan
    of the derivation activity that generated a derivation (prov:hadPlan), so a derivation leads to the rule's
    definition, source and query."""
    src, pred, tgt = r['derived']
    # A valid rule states the relationship: its triple and qualified predicate, beside the resource.
    statement = [f'{src} {pred} {tgt} .', f'{src} ?_qualified ?_resource .'] if r['certainty'] == 'Valid' else []
    construct = statement + ['?_resource a ?_class ;',
                 f'    arch:source {src} ;',
                 f'    arch:target {tgt} ;',
                 f'    rdf:reifies <<( {src} {pred} {tgt} )>> ;',
                 f'    :derivationCertainty :{r["certainty"]} ;',
                 '    prov:wasDerivedFrom ?_premise1 , ?_premise2 ;',
                 '    prov:wasGeneratedBy ?_activity .',
                 '?_activity a prov:Activity ;',
                 '    prov:qualifiedAssociation ?_association .',
                 '?_association a prov:Association ;',
                 f'    prov:hadPlan :{r["key"]} .']
    anchor = ('Derivation-Rules-for-Valid-Relationships' if r['certainty'] == 'Valid'
              else 'Derivation-Rules-for-Potential-Relationships')
    return '\n'.join([
        f':{r["key"]}-{r["name"]}',
        '    a sh:NodeShape ;',
        f'    {r["target"]} ;',
        f'    sh:rule :{r["key"]} ;',
        '.',
        '',
        f':{r["key"]}',
        '    a sh:SPARQLRule , prov:Plan ;',
        f'    skos:prefLabel "{r["label"]}"@en ;',
        f'    skos:definition "{r["definition"]}"@en ;',
        f'    dcterms:source {source(anchor)} ;',
        '    sh:prefixes <https://meta.linked.archi/archimate4/derivation#> ;',
        '    sh:construct """',
        '        CONSTRUCT {',
        indent(construct, 12),
        '        }',
        '        WHERE {',
        indent(where_lines(r, style), 12),
        '        }',
        '    """ ;',
        '.',
    ])


def qualification():
    """The shape that runs before the rules: a qualified relationship for each relationship the model
    states only as a direct triple, so that the rules find every premise as a resource."""
    preds = ['am4:specializes'] + ANY
    construct = ['?_resource a ?_class ;', '    arch:source $this ;', '    arch:target ?o ;',
                 '    rdf:reifies <<( $this ?p ?o )>> .']
    where = ([f'VALUES ?p {{ {" ".join(preds)} }}', '$this ?p ?o .',
              "# None yet: no qualified relationship for it, the modeller's or a derivation's, but a potential one not confirmed.",
              f'FILTER NOT EXISTS {{ {relationship("?_existing", "$this ?p ?o")} . {unconfirmed("?_existing", "$this")} }}',
              '# Its class, and an IRI in the model\'s namespace: relationship/{digest} of the triple (DD-41).',
              '?_class arch:unqualifiedForm ?p ; rdfs:subClassOf+ arch:QualifiedRelationship .',
              'FILTER NOT EXISTS { ?_class rdfs:subClassOf+ ?_general . ?_general arch:unqualifiedForm ?p }']
             + namespace_lines()
             + [f'BIND(IRI(CONCAT(?_base, "relationship/", {digest(TRIPLE_KEY)})) AS ?_resource)'])
    return '\n'.join([
        ':QualifyRelationships',
        '    a sh:NodeShape ;',
        f'    sh:targetSubjectsOf {" , ".join(preds)} ;',
        '    sh:order -1 ;',
        '    sh:rule :Qualification ;',
        '.',
        '',
        ':Qualification',
        '    a sh:SPARQLRule ;',
        '    skos:prefLabel "Qualify the model\'s relationships"@en ;',
        '    skos:definition "A relationship the model states only as a direct triple gets a qualified relationship of its class, which reifies it — as a modeller may give it one — so that the rules find each premise as a resource, and a derivation names its premises by them. Its shape runs before the rules\' (sh:order -1)."@en ;',
        '    sh:prefixes <https://meta.linked.archi/archimate4/derivation#> ;',
        '    sh:construct """',
        '        CONSTRUCT {',
        indent(construct, 12),
        '        }',
        '        WHERE {',
        indent(where, 12),
        '        }',
        '    """ ;',
        '.',
    ])


def functions():
    """The functions style's two functions. A parameter's variable is its sh:path's local name."""
    ask = indent(['ASK {'] + ['    ' + line for line in b4('$a', '$relationship', '$b', '$via', '?')] + ['}'], 8)
    pairs = ' '.join(f'({p} {STRENGTH[p]})' for p in STRENGTH)
    parameters = '\n'.join(f':{p} a rdf:Property ; skos:prefLabel "{p}"@en ; '
                           f'skos:definition "A parameter of the derivation functions."@en .'
                           for p in ('a', 'relationship', 'b', 'via', 'first', 'second'))
    return f'''
:derivationAllowed
    a                sh:SPARQLFunction ;
    skos:prefLabel   "derivation allowed"@en ;
    skos:definition  """Whether a relationship may be derived from a to b through the element via, under the
restrictions of Appendix B.4: false for one that the domains of its ends, their being passive
structure, or the element the two relationships join at do not allow."""@en ;
    dcterms:source   {source('Restrictions-on-Applying-Derivation-Rules')} ;
    sh:parameter [ sh:path :a ; sh:order 0 ; sh:description "The source of the derived relationship." ] ,
                 [ sh:path :relationship ; sh:order 1 ; sh:description "The derived relationship (its predicate)." ] ,
                 [ sh:path :b ; sh:order 2 ; sh:description "The target of the derived relationship." ] ,
                 [ sh:path :via ; sh:order 3 ; sh:description "The element the two relationships join at." ] ;
    sh:returnType    xsd:boolean ;
    sh:prefixes      <https://meta.linked.archi/archimate4/derivation#> ;
    sh:ask """
{ask}
    """ ;
.

:weaker
    a                sh:SPARQLFunction ;
    skos:prefLabel   "weaker"@en ;
    skos:definition  """The weaker of two structural, or of two dependency, relationships. Structural strength,
weakest first: realization, assignment, aggregation, composition; dependency strength: association,
influence, access, serving."""@en ;
    dcterms:source   {source('Derivation-Rules-for-Valid-Relationships')} ;
    sh:parameter [ sh:path :first ; sh:order 0 ; sh:description "A relationship (its predicate)." ] ,
                 [ sh:path :second ; sh:order 1 ; sh:description "Another, of the same kind." ] ;
    sh:prefixes      <https://meta.linked.archi/archimate4/derivation#> ;
    sh:select """
        SELECT ?relationship
        WHERE {{
            VALUES (?relationship ?strength) {{ {pairs} }}
            FILTER(?relationship IN ($first, $second))
        }}
        ORDER BY ?strength
        LIMIT 1
    """ ;
.

## Their parameters, named by sh:path.
{parameters}'''


def description(style):
    shared = ('the restrictions of\nB.4 and the order of strength are written into each rule' if style == 'inline' else
              'the restrictions of\nB.4 and the order of strength are SHACL-AF SPARQL functions every rule calls\n'
              '(:derivationAllowed, :weaker)')
    return f"""    dcterms:description                '''SHACL rules (sh:SPARQLRule) implementing the ArchiMate 4.0 derivation
rules of Appendix B: DR1–DR8, whose derived relationships are valid in any model, and PDR1–PDR12,
whose derived relationships may hold. Each rule is the join its definition states; {shared}. A
valid rule derives a statement: the direct triple, the qualified predicate and the resource, a
relationship like any other. A potential rule derives a proposition: the resource alone, which reifies
the triple (rdf:reifies) without asserting it, for the modeller to confirm by asserting the triple, with
its qualified predicate. Either way the resource carries its certainty (:Valid or :Potential),
the relationships it was derived from (prov:wasDerivedFrom) — the qualified relationships the rule
matched, the modeller's or derived — and the activity that generated it (prov:wasGeneratedBy): the
derivation activity, the rule applied to them, whose plan is the rule (prov:qualifiedAssociation,
prov:hadPlan). Each rule is a prov:Plan. What runs the rules — an application, a pipeline — records
its run: an activity of its own, with its agent and when it ran, of which each derivation activity it
produced is part (dcterms:isPartOf). What the modeller stated is told from what a rule derived by the
graph, in a store (a derivation is kept in .../graph/derived), and by the resource. Before the rules run,
:QualifyRelationships gives each relationship the model states only as a direct triple a resource of
its own. The IRIs are in the model's namespace, in the Linked.Archi IRI layout (DD-41): a derivation is a
relationship, relationship/{{digest}} of its rule and premises, with its derivation activity and the
association as its parts, .../activity and .../activity/association; a qualified direct triple is
relationship/{{digest}} of the triple. A digest is the first 20 hex characters of the SHA-256 of what it is
of, joined by spaces. With no model loaded, or several, in urn:linked-archi:. The rules are SPARQL 1.2. A rule
derives only from relationships whose triple is asserted, in the model or by a valid derivation
— one that is only :Potential is for the modeller to confirm, as is any other proposition — so the rules give the closure of valid
derivations and one layer of potential ones; a valid derivation of a relationship that so far is only
:Potential makes it :Valid. A potential rule derives only what the relationship tables of Appendix B.5
permit between the two element types, as archimate4-relationship-tables.ttl gives them: load it with
the model.
Generated from Appendix B ({style} style).'''@en ;"""


def generate(style, spec='4.0'):
    global SPEC
    SPEC = SPECS[spec]
    TABLES, tables_prefix = SPEC['tables'], SPEC['tables_prefix']
    existing = SPEC['rules'].read_text(encoding='utf-8')
    header = existing[:existing.index('\n.\n') + 3]
    start = header.index('    dcterms:description')
    end = header.index("'''@en ;", start) + len("'''@en ;")
    header = header[:start] + description(style) + header[end:]
    # The rules read the model's namespace (vann:preferredNamespaceUri) to name what they derive, and
    # the potential rules the relationship tables (am4rt:).
    for prefix, namespace in (('vann', 'http://purl.org/vocab/vann/'), (tables_prefix, TABLES)):
        if f'sh:prefix "{prefix}"' not in header:
            anchor = '    ] , [\n        sh:prefix "" ;'
            assert anchor in header, 'sh:declare'
            header = header.replace(anchor, f'    ] , [\n        sh:prefix "{prefix}" ;\n'
                                    f'        sh:namespace "{namespace}"^^xsd:anyURI ;\n' + anchor, 1)
    # Where the file comes from, for whoever edits it: a comment, not the published description.
    note = f'# Generated by .scripts/generate-archimate-derivation-rules.py --spec {spec}: do not edit by hand.\n'
    header = ''.join(line for line in header.splitlines(keepends=True) if not line.startswith('# Generated by .scripts/'))
    ontology = translate('<https://meta.linked.archi/archimate4/derivation#>\n')
    assert ontology in header, 'the ontology header'
    header = header.replace(ontology, note + ontology, 1)
    # What the rules need loaded with the model, besides the ontology: the relationship tables.
    if 'dcterms:requires' not in header:
        anchor = '    owl:versionIRI'
        assert anchor in header, 'owl:versionIRI'
        header = header.replace(anchor, f'    dcterms:requires              <{TABLES}> ;\n' + anchor, 1)

    out = [header.rstrip('\n'), '', '',
           '#################################################################',
           '# Derivation certainty',
           '#################################################################', '',
           ':derivationCertainty',
           '    a                owl:ObjectProperty ;',
           '    skos:prefLabel   "derivation certainty"@en ;',
           '    skos:definition  "The certainty of a derivation, as the specification distinguishes it: on the resource of a derivation, which reifies the derived triple."@en ;',
           '    skos:scopeNote   "A valid derivation asserts its triple, with its qualified predicate; a potential one reifies its triple without asserting it. A relationship derived both ways has a resource for each derivation, and :Valid wins."@en ;',
           '    rdfs:range       :DerivationCertaintyLevel ;',
           '.', '',
           ':DerivationCertaintyLevel',
           '    a                owl:Class ;',
           '    skos:prefLabel   "Derivation Certainty Level"@en ;',
           '    skos:definition  "The certainty levels of derived relationships."@en ;',
           '.', '',
           ':Valid',
           '    a                :DerivationCertaintyLevel ;',
           '    skos:prefLabel   "valid"@en ;',
           '    skos:definition  "Derived by DR1–DR8 from asserted or valid relationships: valid in any model where the rules apply."@en ;',
           '    skos:scopeNote   "A statement: its triple is asserted, with its qualified predicate, and it is a premise for further derivation. Told from what the modeller stated by the graph, in a store (a derivation is kept in .../graph/derived), and by this certainty on its resource."@en ;',
           '.', '',
           ':Potential',
           '    a                :DerivationCertaintyLevel ;',
           '    skos:prefLabel   "potential"@en ;',
           '    skos:definition  "Derived by PDR1–PDR12 from asserted or valid relationships, where the relationship tables permit it: may hold, depending on the model; for the modeller to confirm."@en ;',
           '    skos:scopeNote   "A proposition: its triple is not asserted, and it is not a premise for further derivation. Confirming one means asserting its triple in the model, with its qualified predicate, and deriving again from what is asserted. The relationship tables of Appendix B.5 count as derived some relationships reached only through a potential one; these rules do not derive them."@en ;',
           '.']
    if style == 'functions':
        out += ['', '', '#################################################################',
                '# Functions every rule calls (SHACL-AF SPARQL functions)',
                '#################################################################', functions().rstrip('\n')]
    out += ['', '', '#################################################################',
            "# The model's relationships, qualified: before the rules",
            '#################################################################', '', qualification()]
    for certainty, title in (('Valid', 'Derivation rules for valid relationships (B.2)'),
                             ('Potential', 'Derivation rules for potential relationships (B.3)')):
        out += ['', '', '#################################################################', f'# {title}',
                '#################################################################']
        out += [line for r in rules() if r['certainty'] == certainty for line in ('', rule_shape(r, style))]
    out += ['', '', '#################################################################',
            '# Checking derivations: Appendix B.4 on what something else derived',
            '#################################################################', '', restrictions_shape()]
    return translate('\n'.join(out) + '\n')


def restrictions_shape():
    """A validation shape for derivations whatever derived them: B.4, as the rules apply it."""
    return '\n'.join([
        ':DerivationRestrictions',
        '    a sh:NodeShape ;',
        '    sh:targetSubjectsOf :derivationCertainty ;',
        '    sh:sparql [',
        '        a sh:SPARQLConstraint ;',
        '        sh:message "Appendix B.4 does not allow this derivation: {?value}."@en ;',
        '        sh:prefixes <https://meta.linked.archi/archimate4/derivation#> ;',
        '        sh:select """',
        indent(b4_validation(), 12),
        '        """ ;',
        '    ] ;',
        '    skos:prefLabel "Appendix B.4, on derivations"@en ;',
        '    skos:definition "A derivation — a qualified relationship with a :derivationCertainty, whatever derived it — that a restriction of Appendix B.4 rules out, by the domains of its ends, whether they are passive structure, and the element its premises join at. The rules leave such a derivation out; this reports one that something else derived. Specialization is not checked, as the rules do not apply B.4 to it; a junction is in no domain."@en ;',
        f'    dcterms:source {source("Restrictions-on-Applying-Derivation-Rules")} ;',
        '.',
    ])


if __name__ == '__main__':
    parser = argparse.ArgumentParser(description=__doc__.split('\n\n')[0])
    parser.add_argument('--spec', choices=sorted(SPECS), default='4.0')
    parser.add_argument('--style', choices=('inline', 'functions'), default='inline')
    parser.add_argument('output', nargs='?', type=Path)
    args = parser.parse_args()
    output = args.output or SPECS[args.spec]['rules']
    output.write_text(generate(args.style, args.spec), encoding='utf-8')
    print(f'{len(rules())} rules (ArchiMate {args.spec}, {args.style}) written to {output}')
