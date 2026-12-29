---
title: "Validation Guide — SHACL Constraints and CI/CD Pipeline for Architecture Models"
description: "How to validate OWL ontologies and architecture instance models using SHACL shapes — constraint types, severity levels, CI/CD integration, and how to add custom governance profiles."
date: 2025-05-07
date_modified: 2026-12-26
tags: [validation, SHACL, constraints, quality-assurance, CI-CD]
mainEntity: "https://meta.linked.archi/core-shapes#"
about:
  - "https://meta.linked.archi/core-shapes#"
  - "https://www.w3.org/ns/shacl#"
  - "https://meta.linked.archi/core#"
---
# Validate Architecture Models with SHACL — Ontology Syntax and Governance Checks

Architecture governance is only useful if it's enforced. Most organizations have rules like "every application must have an owner" or "cross-domain relationships must be typed" — but these live in documents nobody reads, and violations are only caught in quarterly reviews (if ever).

SHACL shapes turn those rules into executable constraints that run automatically. This guide covers how to validate Linked.Archi ontology files for syntax correctness and SHACL conformance — and how to add your own governance rules to the pipeline.

---

## Overview

The repository's validation script, `validate.sh`, provides two levels of validation:

1. **Turtle syntax** — parses every `.ttl` file using the RDF4J Rio Turtle parser. Catches
   malformed IRIs, missing prefixes, unclosed strings, and other syntax errors.

2. **SHACL conformance** — loads ontology data into an RDF4J ShaclSail and validates it
   against the SHACL shapes. Catches missing required properties, wrong types, cardinality
   violations, and domain/range constraint violations.

Both levels use Eclipse RDF4J 6.1.0, which reads RDF 1.2 (triple terms, `rdf:reifies`) and runs
SPARQL 1.2. The SDK is downloaded automatically on first run (~80MB) and cached; its version is set in one place,
which the validation and the repository's SPARQL query runner share.

## Prerequisites

- Java 25+, which RDF4J 6 needs. When the `java` on the `PATH` is older, the scripts use `JAVA_HOME`,
  or on macOS ask `/usr/libexec/java_home` for a JDK 25+, and stop with a message when there is none
- `curl` and `unzip` (for SDK download)
- Python 3 for `--strength`, `--crossmappings` and `--ci` (standard library only)

## Usage

Run these commands to validate your Turtle files:

```bash
# Syntax-check all .ttl files in the repo
./validate.sh

# Syntax-check a single file
./validate.sh --syntax path/to/file.ttl

# Ask every model question of its example model and check the answers
./validate.sh --questions

# SHACL validate a preset profile
./validate.sh --shacl questions
./validate.sh --shacl core-vis
./validate.sh --shacl core-vis-nesting
./validate.sh --shacl core-vis-overlays
./validate.sh --shacl archimate
./validate.sh --shacl archimate-derivation
./validate.sh --shacl archimate-principles
./validate.sh --shacl archimate-viewpoints
./validate.sh --shacl archimate4
./validate.sh --shacl archimate4-derivation
./validate.sh --shacl archimate4-principles
./validate.sh --shacl archimate4-multiplicity
./validate.sh --shacl archimate4-viewpoints
./validate.sh --shacl c4
./validate.sh --shacl backstage
./validate.sh --shacl bpmn
./validate.sh --shacl uml
./validate.sh --shacl uml-instances
./validate.sh --shacl uml-publication

# SHACL validate all presets
./validate.sh --shacl all
```

Two of those presets differ in kind, and the difference decides what a clean report means.

`archimate-viewpoints` validates `archimate3.2-onto.ttl` — a vocabulary. It contains no views, so the
element and relationship conformance constraints match nothing and a clean report confirms only that
the shapes parsed and loaded. `archimate4-viewpoints` validates an instance model,
`examples/archimate4-viewpoint-example.ttl`, which has views, declared viewpoints, elements placed on
them and a relationship between two of them. There a clean report means the shapes ran and found
nothing wrong, which is a different and stronger claim.

That example is deliberately conformant and is the regression the preset guards: a shape that quietly
stops matching is invisible against data that could never match it. This is not hypothetical — two of
the 3.2 conformance constraints were written over `arch:exposedInView`, which no converter emitted, so
they returned zero rows and reported every view as conformant regardless of its contents. Prefer an
instance-model preset when adding conformance shapes of your own.

`archimate4-principles` is a third kind, and `archimate-principles` is the same for 3.2. The principle
shapes are advice — they warn or inform — and a model is expected to break some of them, so a clean
report is not the aim. Its example, `examples/archimate4-principles-example.ttl`, breaks each principle once and holds a few near misses
that must not be reported, and the preset passes when the report is exactly the list in
`examples/archimate4-principles-example.expected.tsv`: the shape, then the element it reports, one per
line. A principle that stops firing, or fires on something new, turns it red. `archimate4-multiplicity` is tested
the same way, with `examples/archimate4-multiplicity-example.ttl`: well-formed multiplicities that must not be
reported, and one relationship for each rule the core's and ArchiMate's multiplicity shapes check. RDF4J's `ShaclSail`
fails on any result whatever its severity, which is why shapes that only warn are tested this way.
The same check works on your own data and shapes:

```bash
./validate.sh --shacl --expect=expected.tsv mydata.ttl core-shapes.ttl my-principles.ttl
```

`archimate4-derivation` runs the derivation rules rather than validating. RDF4J's SHACL engine supports
SHACL Core, SPARQL-based constraints and SPARQL targets, but none of SHACL-AF's rules or functions, so
the validation's rule runner, `DeriveRules`, runs each rule's CONSTRUCT as SPARQL — `$this` bound to the shape's targets,
as SPARQL 1.2, in SHACL-AF's order (`sh:order`) — until a round derives nothing new. The SHACL-AF
functions a rule calls (`sh:SPARQLFunction`) it registers with RDF4J, each evaluated as its query. Each
valid derivation comes as a statement — its triple, qualified predicate and resource — and each potential
one as a proposition, the resource alone, reifying its triple without asserting it; the resource carries
the derivation's certainty and provenance. `--output=<file>` writes them as Turtle.

`DeriveRules` checks each derivation: it was generated by one derivation activity, whose plan is one
rule; its source, target and class are those of the triple it reifies, and its premises are two relationships asserted in the model or derived, neither only potential; a valid one has its triple asserted and its qualified predicate leading to it. The preset passes when what
`examples/archimate4-derivation-example.ttl` derives is exactly
`examples/archimate4-derivation-example.expected.tsv`, one line per derivation — the rule (its derivation activity's plan), the
certainty, the relationship and its two premises:

```text
DR2 Valid portal realizes shipTracking <- portal assignedTo track ; track realizes shipTracking
```

The example has a case of each of the twenty rules; one that a restriction of Appendix B.4 stops; two
that the relationship tables stop (PDR1 and PDR12 — the potential rules look the relationship up in
`archimate4-relationship-tables.ttl`, which the preset loads with the model, as anyone running the
rules must); one where a potential relationship is not a premise; and one where a relationship first
derived as potential is made valid. `DeriveRules` warns about a file the rules declare they need
(`dcterms:requires`) that the data does not hold.

`archimate4-derivation-check` checks derivations rather than deriving. The rules file also carries a
validation shape, `am4deriv:DerivationRestrictions`, for a derivation whatever made it: one that a
restriction of Appendix B.4 rules out is reported, with the restriction. The preset derives from the
derivation example (`--output`), and validates what it derived with that shape and the relationship
shapes, which check a derived relationship against the relationship tables as they check an asserted
one: it passes when there is nothing to report. Then it validates
`examples/archimate4-derivation-check-example.ttl` — derivations as another tool might record them,
three that B.4 rules out and three it allows — and passes when the report is exactly
`examples/archimate4-derivation-check-example.expected.tsv`.

When loading these shapes by hand, `core/core-onto.ttl` belongs in **both** the shapes list and the
data list, for two separate reasons. RDF4J resolves the `rdfs:subClassOf` closure for `sh:targetClass`
and `sh:class` from the shapes graph, so without it nothing fires on an `arch:Diagram` when the shape
targets `arch:View`. And a `sh:sparql` constraint is evaluated against the *data* graph, so a
`rdfs:subClassOf*` step inside one resolves nothing unless the hierarchy it walks is loaded as data
too.

```bash

# SHACL validate custom data against custom shapes
./validate.sh --shacl mydata.ttl core-shapes.ttl my-shapes.ttl

# Every document that declares SHACL shapes names its graph with an owl:Ontology
./validate.sh --shapes-documents

# Check that every namespace in docgen-index.yaml is declared by a source file
./validate.sh --registration

# The cross-language mapping documents follow the rules, and every manifest lists them
./validate.sh --crossmappings

# ArchiMate's order of relationship strength: the taxonomies against the derivation rules
./validate.sh --strength

# ArchiMate's order of proposal (4.0 and 3.2): the orders the manifest names, against the tables and the category arrays
./validate.sh --proposal-order

# Every thesaurus array lists exactly the concepts narrower than its superordinate concept
./validate.sh --arrays

# Every typed (ISO 25964) hierarchical link sits next to its SKOS link, and the other way round
./validate.sh --hierarchy

# Full CI run (syntax + shapes documents + registration + references + crossmappings + strength + proposal order + arrays + hierarchy + all SHACL profiles)
./validate.sh --ci
```

## Exit Codes

| Code | Meaning |
|---|---|
| 0 | All validations passed |
| 1 | One or more validations failed |
| 2 | Usage error (wrong arguments) |

## Shapes Documents — `--shapes-documents`

A document that declares SHACL shapes types an `owl:Ontology` in itself, as an ontology does. Tools load
a shapes document into the graph its header names: la-gram, and `la-gram-git --shapes`, refuse a shapes
file without one, and the documentation and the catalogue read the document's metadata there. The check
reads the asset trees; a syntax check cannot see a missing header, since the file is valid Turtle without
it.

## Asset Registration — `--registration`

Syntax and SHACL check the *content* of an asset. This stage checks that the asset is wired into the
site: every namespace listed in the documentation generator's asset index must be declared as
`vann:preferredNamespaceUri` by some source `.ttl`, and where a file declares both, that namespace must
match its own `@prefix :`.

It exists because the declaration drifted silently across 22 assets — every
`*/deliverable-templates#`, `*/reference-data#` and `*/presentation-contexts#` document, plus the five
example models. They declared their namespace only through `@prefix :`, and both the docgen index matcher
and `copy-ttl-sources.sh` accept that as a fallback, so the documentation pages rendered and the
`ontology.ttl` downloads resolved. Nothing looked wrong.

What broke was quieter. `generate-llms-txt.sh` discards any asset with no `dcterms:title`, so none of the
22 reached `llms.txt` or `llms-full.txt`, none contributed a row to the canonical namespace table, and
`inject-jsonld.sh` emitted a schema.org `Dataset` with no `identifier`. A missing header is invisible in
the place you would look for it and only shows up in the generated artefacts.

Prefix collisions are reported but do not fail the run. Two worked examples legitimately both use `acme:`
for different fictional namespaces.

```
═══ Asset Registration ═══

  ! prefix "acme" is claimed by more than one namespace (not an error)

Registration: 160 namespaces checked, 0 errors.
```

**What an asset needs, and where to put it.** Every documented asset needs
`vann:preferredNamespaceUri`, `vann:preferredNamespacePrefix` and `dcterms:title`. They go on the root
resource the file already has — **not** in an `owl:Ontology` header bolted onto a file that is not an
ontology.

| File | Root resource | Where the metadata goes |
|---|---|---|
| `*-onto.ttl`, `*-shapes.ttl`, `*-metamodel.ttl` | `owl:Ontology` | the ontology header, with `owl:imports` and `owl:versionIRI` |
| `*-tax.ttl`, `*-reference-data.ttl`, `*-reference-models.ttl`, `*-presentation-contexts.ttl` | `skos:ConceptScheme` | on the ConceptScheme itself |
| `*-deliverable-templates.ttl` | [`arch:DeliverableTemplate`](https://meta.linked.archi/core#DeliverableTemplate){:target="_blank"} individuals | on the first template instance |
| example models | [`arch:Model`](https://meta.linked.archi/core#Model){:target="_blank"} | on the [`arch:Model`](https://meta.linked.archi/core#Model){:target="_blank"} individual |

Reference data, presentation contexts, taxonomies and deliverable templates are controlled vocabularies
and instance data, not ontologies. Typing them `owl:Ontology` to give the metadata a home misstates what
they are, and for `arch:Model` and `arch:DeliverableTemplate` it actively breaks them —
`MODEL-ASSET-SUPPORT.md` classifies those two asset types by the *absence* of that triple.

`owl:imports` and `owl:versionIRI` are OWL ontology properties and do not belong on a ConceptScheme, a
template or a model. `owl:versionInfo` is an annotation property, so use that to carry the version.

Note what `--registration` can and cannot tell you: it checks that the declaration *exists*. It cannot
tell you that you put it on an invented resource.

## Cross-Language Mappings — `--crossmappings`

The type-level mappings between languages are written once per pair, in `crossmappings/`, and every
manifest whose concepts a document maps lists it in a generated block
([Authoring Cross-Language Mappings](authoring-crossmappings.md)). This stage checks:

- **The documents.** One per pair of languages, and no correspondence stated twice, in either direction;
  ArchiMate on the object side; bare one-line triples with one SKOS mapping property each; no `owl:imports`;
  the namespace and prefix the file name gives.
- **The manifests.** Every generated block is up to date, and no manifest lists a mapping document
  outside it. A stale block is fixed by regenerating the blocks with `crossmappings.py`, never by hand.
- **The mapped IRIs.** Every IRI a document maps is declared in the sources. A typo in a mapping parses,
  loads and matches nothing, so it looks like a correspondence nobody happens to use.

What it cannot tell you is whether a predicate is the right one for a pair: that is a judgement, and the
review checklist in the authoring guide is the control for it.

## Thesaurus Arrays — `--arrays`

A taxonomy keeps the order of a dimension's groups apart from their classification
([DD-36](design-decisions.md#dd-36-a-classification-dimension-is-a-concept-its-order-a-thesaurus-array-the-palette-and-the-diagram-each-have-their-order)):
the groups are `skos:broader` the dimension concept, and an ISO 25964 thesaurus array — an
`iso-thes:ThesaurusArray`, also a `skos:OrderedCollection`, whose `iso-thes:superOrdinate` is the dimension — lists
them in order. The groups are then stated twice, and nothing in SKOS keeps the two in step. This check does: each
array must list every concept narrower than its superordinate, once, and nothing else. It reads every source at once,
as a concept may be placed under a superordinate from another document, and names the array and the concept for each
difference — a group added to the classification but not to the order, one listed twice, or one listed that belongs
under another dimension.

## Typed Hierarchy — `--hierarchy`

The ArchiMate 4.0 and 3.2 taxonomies type each hierarchical link with its ISO 25964 relation
([DD-37](design-decisions.md#dd-37-each-hierarchical-link-carries-its-iso-25964-type-an-element-type-is-part-of-its-domain-and-its-aspect)),
written next to the `skos:broader` or `skos:narrower` it refines: a domain, layer or aspect is a kind of its broader
concept (`iso-thes:broaderGeneric`), an element type part of its domain or layer and of its aspect
(`iso-thes:narrowerPartitive`), a relationship type a kind of its category (`iso-thes:narrowerGeneric`). Each link is
then stated twice. This check keeps the two in step: once any concept of a scheme carries a typed link, each
`skos:broader` and `skos:narrower` of its concepts must have one ISO 25964 type next to it, and each typed link its
SKOS link. It names the concept and the other end of each difference — a link added in SKOS but not typed, a typed link
with no SKOS link, or one link given two types. A scheme that types no link is not checked.

## Model Questions — `--questions`

The model questions of the core question set and of each ArchiMate version's
([DD-33](design-decisions.md#dd-33-model-questions-are-sparql-executables-bound-to-concerns)) are asked of that
version's example model — `examples/archimate4-questions-example.ttl` with the ArchiMate 4.0 questions,
`examples/archimate3.2-questions-example.ttl` with the 3.2 ones, the core questions with each — as a modelling tool
asks them: the prefixes their question set declares,
their declared parameters bound with `VALUES` at the start of the outermost `WHERE` group. Each is asked with all its
parameters and with its required ones only, and in four ways that must give the same rows:

- the metamodel documents in named graphs, as a modelling tool loads them, and merged into the default graph, as a
  single file or a triplestore with a union default graph has them;
- the model as written, and with the core classes (`arch:ModelConcept`, `arch:Element`,
  `arch:QualifiedRelationship`, `arch:View`) and abstract classes each concept is an instance of added beside its own
  type, as converters assert them and RDFS inference adds them.

Each example's `.expected.tsv` gives, per case, a question, its bindings, a result column and exactly the values it
must hold; every finding question has a case, with the culprits it is meant to catch and none of the near misses the
example plants beside them (two elements of different types that share a name, a specialisation of an admitted type, a
view whose viewpoint is defined nowhere). Each example also declares specialisations of the types the questions ask
about — in 3.2 of a type that is itself a subtype (a regulatory constraint, a constraint, a requirement) — which must
count where those types do.

## SHACL Validation Architecture — Two-Layer Shapes

Validation uses a two-layer shapes architecture:

```mermaid
flowchart TD
    core["core-shapes.ttl<br/>(base contract — applies to all metamodels)"]
    QRS["QualifiedRelationshipShape:<br/>exactly one arch:source + arch:target"]
    COS["ConceptOwnerShape:<br/>arch:conceptOwner must be a Stakeholder"]
    VPS["5 viewpoint conformance shapes:<br/>a View against the viewpoint it declares"]

    core --> QRS & COS & VPS

    amrel["archimate3.2-relationship-shapes.ttl<br/>11 qualified + 62 unqualified shapes"]
    amelem["archimate3.2-element-shapes.ttl<br/>14 shapes: names, self-loops and cycles, junctions, attributes"]
    amprin["archimate3.2-principle-shapes.ttl<br/>20 shapes: governance principles"]
    amderiv["archimate3.2-derivation-rules.ttl<br/>SHACL Rules: DR1-DR8 + PDR1-PDR12"]
    c4s["c4-shapes.ttl<br/>3 qualified + 4 unqualified relationship shapes + naming"]
    bss["backstage-shapes.ttl<br/>13 qualified + 8 unqualified relationship shapes + identity, naming, status, property-placement, and vocabulary-closure shapes"]

    core -->|"imports"| amrel & amelem & amprin & amderiv & c4s & bss
```

When you run `--shacl archimate`, the script loads:
1. `core-shapes.ttl` into the SHACL shapes graph
2. `archimate3.2-relationship-shapes.ttl` into the SHACL shapes graph
3. `archimate3.2-element-shapes.ttl` into the SHACL shapes graph
4. `archimate3.2-onto.ttl` as data

`--shacl archimate-derivation` runs the 3.2 derivation rules (DR1-DR8, PDR1-PDR12) over
`examples/archimate3.2-derivation-example.ttl` — the 4.0 derivation example's cases in 3.2's element
types — and passes when they derive exactly `examples/archimate3.2-derivation-example.expected.tsv`; then
it validates what they derived, with the example, against the validation shape for derivations and the
relationship shapes, as `archimate4-derivation-check` does for 4.0.

The ShaclSail validates the data against all loaded shapes on commit. Violations are reported
as a SHACL validation report in Turtle format.

### Label rules are notation-owned

`core-shapes.ttl` carries no label shape. `arch:Element` means "a node in a model", and several
notations have nodes that are legitimately unnamed — BPMN gateways and events, ArchiMate junctions
— so requiring a label on every element is not a sound cross-notation rule. Each metamodel states
its own naming rule in its own shapes: `bpmnsh:RequiredNameShape`,
`am4elsh:ArchiMateElementShape`, `c4sh:C4ElementLabelShape`, `bssh:BackstageElementLabelShape` and so on.

Backstage additionally requires `bs:name` on the same seven element classes, via
`bssh:BackstageEntityIdentityShape` — a separate rule from the label, because `bs:name` is the catalog
identity half of the entity reference (`kind:namespace/name`), not a human-readable label.

A metamodel shape must not target `arch:Element` for this. In a merged multi-notation graph that
would apply one notation's naming policy to all the others.

### Viewpoint conformance is core's

The rules that check a View against the viewpoint it declares are in `core-shapes.ttl`, stated once
for every language:

| Shape | Severity | Checks |
|---|---|---|
| `archsh:ViewDeclaresViewpointShape` | Warning | Every View declares exactly one [`arch:viewConformsToViewpoint`](https://meta.linked.archi/core#viewConformsToViewpoint){:target="_blank"}, an [`arch:Viewpoint`](https://meta.linked.archi/core#Viewpoint){:target="_blank"} |
| `archsh:ViewTypeConformanceShape` | Warning | The View's type is one of the viewpoint's [`arch:viewType`](https://meta.linked.archi/core#viewType){:target="_blank"} values |
| `archsh:ViewElementConformanceShape` | Warning | Each element in the View ([`arch:inView`](https://meta.linked.archi/core#inView){:target="_blank"}) is of a type the viewpoint's [`arch:includesConcept`](https://meta.linked.archi/core#includesConcept){:target="_blank"} admits |
| `archsh:RelationshipEndpointConformanceShape` | Info | Both ends of a relationship in the View are in the viewpoint's palette |
| `archsh:ViewpointCompletenessShape` | Info | A viewpoint declares what it admits, the concerns it frames and its view types |

They read each viewpoint's definition from the loaded graph and name no notation's terms, so they
judge a language's catalogue, a framework's viewpoints and your own alike. Until 2026-11-06 the
ArchiMate 3.2 and 4.0 viewpoint shapes each carried a copy, and a model loading both languages had
every finding twice. Those documents now import `core-shapes` and add nothing; a rule only one
language's viewpoints need would go there.

For the SPARQL ones to recognise an element's type, its language's ontology must be loaded as data
as well as shapes: they walk `rdfs:subClassOf*` in the data graph.

Every one of those shapes asserts `sh:datatype rdf:langString`, so a plain string is rejected:

```turtle
ex:t1 a bpmn:ServiceTask ; skos:prefLabel "Charge card" .      # FAILS — no language tag
ex:t2 a bpmn:ServiceTask ; skos:prefLabel "Charge card"@en .   # passes
```

A notation-native name attribute such as `bpmn:name` does not satisfy them either. Converters emit
both the source attribute and a language-tagged `skos:prefLabel`. See
[DD-24](design-decisions.md#dd-24-skospreflabel-is-the-canonical-label-notation-name-attributes-are-retained-source-data).

Note that `sh:severity` does not affect the outcome. Under SHACL a report conforms only when it
contains no results at all, so downgrading a shape to `sh:Warning` reclassifies its output without
making the graph conform — RDF4J's `ShaclSail` does not distinguish severities either. To stop a
rule from firing, change what it targets rather than its severity.

### sh:severity does not reach a property shape

A result takes the severity of the shape declaring the constraint it violated, and a `sh:property`
block is a shape in its own right. Declaring `sh:severity sh:Warning` on the node shape leaves the
property shapes nested under it at the `sh:Violation` default, so the constraint reports as an error
while the file says it is a warning. Declare the severity in both places when the two should agree:

```turtle
:ViewDeclaresViewpointShape
    a              sh:NodeShape ;
    sh:targetClass arch:View ;
    sh:severity    sh:Warning ;          # governs constraints on the node shape itself
    sh:property [
        sh:path     arch:viewConformsToViewpoint ;
        sh:minCount 1 ;
        sh:severity sh:Warning ;         # without this, the result is sh:Violation
    ] ;
.
```

`sh:sparql` behaves differently, because the constraint is stated on the node shape and therefore
takes that shape's severity. This is why core's viewpoint shapes repeat `sh:severity` inside every
`sh:property` while their SPARQL-based shapes declare it once, at node level.

### A SPARQL-based rule starts from `$this`

Not every engine reorders a query's patterns. Oxigraph, which the Linked.Archi modellers validate
with, evaluates a `UNION` and a `FILTER NOT EXISTS` largely as written. So a branch whose patterns
join `$this` only outside the union, or a `NOT EXISTS` that begins with `?x a ?type`, is evaluated
over the whole model before anything narrows it.

Three rules did this. On large models they took from 11 s to minutes in Oxigraph, while RDF4J and the
examples here showed nothing:

- `NestedNodeShape`: a node and its container compared by view in a branch of their own. It took 112 s
  on a model of 365 000 triples.
- `SinglePointOfFailureShape`: each provider found tested against every node, device and system
  software. It took up to 11 s on the same model.
- ArchiMate 4.0's `TechnologyServingBusinessDirectlyShape`: the served element joined with a union of
  the kinds of business element. It took 18 s on a generated model of 300 000 triples, though each
  branch alone took under 0.1 s.

They now start from `$this`:

- `NestedNodeShape` puts, in each branch of the union, the pattern that binds `$this` and what it joins
  with. Moving a join into each branch of a union gives the same results.
- `SinglePointOfFailureShape` counts a service's providers (`GROUP BY $this HAVING (COUNT(DISTINCT
  ?provider) = 1)`) instead of testing each against every other one in a `NOT EXISTS`. The same query
  with its patterns only reordered took Oxigraph 0.35 s on one run and 11 s on the next.
- `TechnologyServingBusinessDirectlyShape` tests the served element in a `FILTER EXISTS`, which is
  evaluated for each solution with `?biz` already bound, each branch's patterns starting from `?biz`:
  0.2 s. A union that only tests variables bound before it can move into a `FILTER EXISTS` with the
  same results, provided the query selects none of the union's own variables. Moving the join into
  each branch instead, as for `NestedNodeShape`, made this rule slower (44 s).

The Linked.Archi kernel times every bundled SPARQL-based rule on a generated model of 300 000 triples
with nested nodes, in ArchiMate 4.0 and 3.2. Its timing tests fail when a rule takes more than 10 s.

## SHACL Profiles

| Profile | Data File | Shapes |
|---|---|---|
| `questions` | [`core-questions.ttl`](https://meta.linked.archi/core-questions){:target="_blank"} + [`archimate4-questions.ttl`](https://meta.linked.archi/archimate4/questions){:target="_blank"} + [`archimate3.2-questions.ttl`](https://meta.linked.archi/archimate3/questions){:target="_blank"} | [`core-shapes.ttl`](https://meta.linked.archi/core-shapes){:target="_blank"}: each model question has the question as its label, one query, a stage and well-formed parameters, and each finding its severity and focus |
| `core-vis` | [`core-vis-onto.ttl`](https://meta.linked.archi/core-vis){:target="_blank"} + [`archimate3.2-viewpoints.ttl`](https://meta.linked.archi/archimate3/viewpoints){:target="_blank"} + `diagram-example.ttl` + `labels-per-presentation.ttl` + `overlay-example.ttl` | [`core-shapes.ttl`](https://meta.linked.archi/core-shapes){:target="_blank"} + [`core-vis-shapes.ttl`](https://meta.linked.archi/core-vis-shapes){:target="_blank"} + [`core-vis-onto.ttl`](https://meta.linked.archi/core-vis){:target="_blank"} + [`core-onto.ttl`](https://meta.linked.archi/core){:target="_blank"} + [`archimate3.2-onto.ttl`](https://meta.linked.archi/archimate3/onto){:target="_blank"} (the last three for the subclass closure) |
| `core-vis-nesting` | [`core-vis-onto.ttl`](https://meta.linked.archi/core-vis){:target="_blank"} + [`archimate3.2-viewpoints.ttl`](https://meta.linked.archi/archimate3/viewpoints){:target="_blank"} + `diagram-nesting-example.ttl` | as `core-vis`; passes on the expected results: a node in another view's node, in itself, and in a cycle of two |
| `core-vis-overlays` | [`core-vis-onto.ttl`](https://meta.linked.archi/core-vis){:target="_blank"} + [`archimate3.2-viewpoints.ttl`](https://meta.linked.archi/archimate3/viewpoints){:target="_blank"} + `.scripts/fixtures/core-vis/overlay-invalid.ttl` | as `core-vis`; passes on the expected results: what may not be in an overlay, a line or a nested node that leaving an overlay out would break, and an overlay's style that names two diagram elements, none, a context, a style set, or is its diagram element's own |
| `archimate` | [`archimate3.2-onto.ttl`](https://meta.linked.archi/archimate3/onto){:target="_blank"} | [`core-shapes.ttl`](https://meta.linked.archi/core-shapes){:target="_blank"} + [`archimate3.2-relationship-shapes.ttl`](https://meta.linked.archi/archimate3/shapes){:target="_blank"} (generated) + [`archimate3.2-element-shapes.ttl`](https://meta.linked.archi/archimate3/element-shapes){:target="_blank"} |
| `archimate-derivation` | [`core-onto.ttl`](https://meta.linked.archi/core){:target="_blank"} + [`archimate3.2-onto.ttl`](https://meta.linked.archi/archimate3/onto){:target="_blank"} + [`archimate3.2-relationship-tables.ttl`](https://meta.linked.archi/archimate3/relationship-tables){:target="_blank"} + `archimate3.2-derivation-example.ttl` | [`archimate3.2-derivation-rules.ttl`](https://meta.linked.archi/archimate3/derivation){:target="_blank"}, run by `DeriveRules`; passes on the expected derivations, then what they derive passes the validation shape for derivations and the relationship shapes |
| `archimate-principles` | [`core-onto.ttl`](https://meta.linked.archi/core){:target="_blank"} + [`archimate3.2-onto.ttl`](https://meta.linked.archi/archimate3/onto){:target="_blank"} + `archimate3.2-principles-example.ttl` | [`core-shapes.ttl`](https://meta.linked.archi/core-shapes){:target="_blank"} + [`archimate3.2-principle-shapes.ttl`](https://meta.linked.archi/archimate3/principle-shapes){:target="_blank"} (23 principle shapes) + [`archimate3.2-relationship-shapes.ttl`](https://meta.linked.archi/archimate3/shapes){:target="_blank"} + [`archimate3.2-onto.ttl`](https://meta.linked.archi/archimate3/onto){:target="_blank"} + [`core-onto.ttl`](https://meta.linked.archi/core){:target="_blank"}; passes on the expected results |
| `archimate-viewpoints` | [`archimate3.2-onto.ttl`](https://meta.linked.archi/archimate3/onto){:target="_blank"} | [`core-shapes.ttl`](https://meta.linked.archi/core-shapes){:target="_blank"} + [`archimate3.2-viewpoint-shapes.ttl`](https://meta.linked.archi/archimate3/viewpoint-shapes){:target="_blank"} + [`archimate3.2-viewpoints.ttl`](https://meta.linked.archi/archimate3/viewpoints){:target="_blank"} |
| `archimate4` | [`core-onto.ttl`](https://meta.linked.archi/core){:target="_blank"} + [`archimate4-onto.ttl`](https://meta.linked.archi/archimate4/onto){:target="_blank"} + [`archimate4-viewpoints.ttl`](https://meta.linked.archi/archimate4/viewpoints){:target="_blank"} + the 4.0 viewpoint, principles and derivation examples, NordFreight and ACME | [`core-shapes.ttl`](https://meta.linked.archi/core-shapes){:target="_blank"} + [`archimate4-relationship-shapes.ttl`](https://meta.linked.archi/archimate4/shapes){:target="_blank"} (generated) + [`archimate4-onto.ttl`](https://meta.linked.archi/archimate4/onto){:target="_blank"} + [`core-onto.ttl`](https://meta.linked.archi/core){:target="_blank"} |
| `archimate4-derivation` | [`core-onto.ttl`](https://meta.linked.archi/core){:target="_blank"} + [`archimate4-onto.ttl`](https://meta.linked.archi/archimate4/onto){:target="_blank"} + [`archimate4-relationship-tables.ttl`](https://meta.linked.archi/archimate4/relationship-tables){:target="_blank"} + `archimate4-derivation-example.ttl` | [`archimate4-derivation-rules.ttl`](https://meta.linked.archi/archimate4/derivation){:target="_blank"}, run by `DeriveRules`; passes on the expected derivations |
| `archimate4-derivation-check` | what the rules derive from `archimate4-derivation-example.ttl`, with its data; `archimate4-derivation-check-example.ttl` | [`am4deriv:DerivationRestrictions`](https://meta.linked.archi/archimate4/derivation#DerivationRestrictions){:target="_blank"} (in [`archimate4-derivation-rules.ttl`](https://meta.linked.archi/archimate4/derivation){:target="_blank"}) and the relationship shapes; passes when the derived relationships pass both and the check example gives the expected results |
| `archimate4-principles` | [`core-onto.ttl`](https://meta.linked.archi/core){:target="_blank"} + [`archimate4-onto.ttl`](https://meta.linked.archi/archimate4/onto){:target="_blank"} + `archimate4-principles-example.ttl` | [`core-shapes.ttl`](https://meta.linked.archi/core-shapes){:target="_blank"} + [`archimate4-principle-shapes.ttl`](https://meta.linked.archi/archimate4/principle-shapes){:target="_blank"} (21 principle shapes) + [`archimate4-onto.ttl`](https://meta.linked.archi/archimate4/onto){:target="_blank"} + [`core-onto.ttl`](https://meta.linked.archi/core){:target="_blank"}; passes on the expected results |
| `archimate4-multiplicity` | [`core-onto.ttl`](https://meta.linked.archi/core){:target="_blank"} + [`archimate4-onto.ttl`](https://meta.linked.archi/archimate4/onto){:target="_blank"} + `archimate4-multiplicity-example.ttl` | [`core-shapes.ttl`](https://meta.linked.archi/core-shapes){:target="_blank"} + [`archimate4-element-shapes.ttl`](https://meta.linked.archi/archimate4/element-shapes){:target="_blank"} + [`archimate4-onto.ttl`](https://meta.linked.archi/archimate4/onto){:target="_blank"} + [`core-onto.ttl`](https://meta.linked.archi/core){:target="_blank"}; passes on the expected results: the core's multiplicity shape and ArchiMate's, which narrows it |
| `archimate4-viewpoints` | [`core-onto.ttl`](https://meta.linked.archi/core){:target="_blank"} + [`archimate4-onto.ttl`](https://meta.linked.archi/archimate4/onto){:target="_blank"} + [`archimate4-viewpoints.ttl`](https://meta.linked.archi/archimate4/viewpoints){:target="_blank"} + `archimate4-viewpoint-example.ttl` | [`core-shapes.ttl`](https://meta.linked.archi/core-shapes){:target="_blank"} + [`archimate4-viewpoint-shapes.ttl`](https://meta.linked.archi/archimate4/viewpoint-shapes){:target="_blank"} + [`archimate4-viewpoints.ttl`](https://meta.linked.archi/archimate4/viewpoints){:target="_blank"} + [`archimate4-onto.ttl`](https://meta.linked.archi/archimate4/onto){:target="_blank"} + [`core-onto.ttl`](https://meta.linked.archi/core){:target="_blank"} |
| `c4` | [`c4-onto.ttl`](https://meta.linked.archi/c4/onto){:target="_blank"} | [`core-shapes.ttl`](https://meta.linked.archi/core-shapes){:target="_blank"} + [`c4-shapes.ttl`](https://meta.linked.archi/c4/shapes){:target="_blank"} |
| `structurizr` | [`structurizr-onto.ttl`](https://meta.linked.archi/c4/structurizr){:target="_blank"} | [`core-shapes.ttl`](https://meta.linked.archi/core-shapes){:target="_blank"} + [`c4-shapes.ttl`](https://meta.linked.archi/c4/shapes){:target="_blank"} + [`structurizr-shapes.ttl`](https://meta.linked.archi/c4/structurizr-shapes){:target="_blank"} |
| `backstage` | [`backstage-onto.ttl`](https://meta.linked.archi/backstage/onto){:target="_blank"} + [`backstage-viewpoints.ttl`](https://meta.linked.archi/backstage/viewpoints){:target="_blank"} + `payflow-model.ttl` | [`core-shapes.ttl`](https://meta.linked.archi/core-shapes){:target="_blank"} + [`core-onto.ttl`](https://meta.linked.archi/core){:target="_blank"} + [`backstage-onto.ttl`](https://meta.linked.archi/backstage/onto){:target="_blank"} + [`backstage-shapes.ttl`](https://meta.linked.archi/backstage/shapes){:target="_blank"} |
| `bpmn` | [`linkedarchi-bpmn-onto.ttl`](https://meta.linked.archi/bpmn/onto){:target="_blank"} | [`core-shapes.ttl`](https://meta.linked.archi/core-shapes){:target="_blank"} + [`linkedarchi-bpmn-shacl.ttl`](https://meta.linked.archi/bpmn/onto-shapes){:target="_blank"} + [`linkedarchi-bpmn-infra-shacl.ttl`](https://meta.linked.archi/bpmn/infra-shapes){:target="_blank"} |
| `bpmn-lite` | [`linkedarchi-bpmn-lite-onto.ttl`](https://meta.linked.archi/bpmn-lite/onto){:target="_blank"} | [`core-shapes.ttl`](https://meta.linked.archi/core-shapes){:target="_blank"} + [`linkedarchi-bpmn-lite-shacl.ttl`](https://meta.linked.archi/bpmn-lite/shapes){:target="_blank"} |
| `bpmn-di` | [`linkedarchi-bpmndi-onto.ttl`](https://meta.linked.archi/bpmn/di){:target="_blank"} | [`core-shapes.ttl`](https://meta.linked.archi/core-shapes){:target="_blank"} + BPMNDI + DI + DC shapes |
| `uml` | [`uml-onto.ttl`](https://meta.linked.archi/uml/onto){:target="_blank"} + [`uml-tax.ttl`](https://meta.linked.archi/uml/tax){:target="_blank"} | [`core-shapes.ttl`](https://meta.linked.archi/core-shapes){:target="_blank"} + [`uml-shapes.ttl`](https://meta.linked.archi/uml/shapes){:target="_blank"} + [`uml-onto.ttl`](https://meta.linked.archi/uml/onto){:target="_blank"} (for the subclass closure `sh:targetClass` needs) |
| `uml-instances` | [`uml-onto.ttl`](https://meta.linked.archi/uml/onto){:target="_blank"} + `uml-example.ttl` | [`core-shapes.ttl`](https://meta.linked.archi/core-shapes){:target="_blank"} + [`uml-shapes.ttl`](https://meta.linked.archi/uml/shapes){:target="_blank"} + [`uml-onto.ttl`](https://meta.linked.archi/uml/onto){:target="_blank"} + [`core-onto.ttl`](https://meta.linked.archi/core){:target="_blank"} |
| `uml-publication` | [`uml-onto.ttl`](https://meta.linked.archi/uml/onto){:target="_blank"} + `uml-example.ttl` | as `uml-instances` plus [`uml-publication-shapes.ttl`](https://meta.linked.archi/uml/publication-shapes){:target="_blank"} |
| `arch-decision` | [`arch-decision-onto.ttl`](https://meta.linked.archi/arch-decision){:target="_blank"} + `decisions-example.ttl` | [`core-shapes.ttl`](https://meta.linked.archi/core-shapes){:target="_blank"} + [`arch-decision-shapes.ttl`](https://meta.linked.archi/arch-decision-shapes){:target="_blank"} |
| `arch-processes` | [`archProcesses.ttl`](https://meta.linked.archi/arch-processes){:target="_blank"} + `acme-tax.ttl` + `acme-model.ttl` | [`core-shapes.ttl`](https://meta.linked.archi/core-shapes){:target="_blank"} + [`archProcesses-shapes.ttl`](https://meta.linked.archi/arch-processes-shapes){:target="_blank"} |
| `togaf` | [`togaf10-onto.ttl`](https://meta.linked.archi/togaf/onto){:target="_blank"} + `atlas-model.ttl` | [`togaf-shapes.ttl`](https://meta.linked.archi/togaf/shapes){:target="_blank"} + [`togaf10-onto.ttl`](https://meta.linked.archi/togaf/onto){:target="_blank"} + [`core-onto.ttl`](https://meta.linked.archi/core){:target="_blank"}. Without [`core-shapes.ttl`](https://meta.linked.archi/core-shapes){:target="_blank"}: its view rules need [`togaf-vp.ttl`](https://meta.linked.archi/togaf/viewpoints){:target="_blank"} as data, and `archsh:ViewpointCompletenessShape` then reports each TOGAF viewpoint, because none names a concern |
| `leanix` | Documentation example + all 51 diagram pairs and 15 hierarchies; ten expected invalid pairs; catalog coverage query | [`core-shapes.ttl`](https://meta.linked.archi/core-shapes){:target="_blank"} + [`core-onto.ttl`](https://meta.linked.archi/core){:target="_blank"} + [`archProcesses.ttl`](https://meta.linked.archi/arch-processes){:target="_blank"} + [`leanIX-v4-onto.ttl`](https://meta.linked.archi/leanix/onto){:target="_blank"} + [`leanIX-v3-onto.ttl`](https://meta.linked.archi/leanix/v3/onto){:target="_blank"} + [`leanIX-shapes.ttl`](https://meta.linked.archi/leanix/shapes){:target="_blank"}; taxonomy and notation for catalog checks |

Every profile but `togaf` loads `core-shapes.ttl`, so the labelling contract above applies in all of those, and
the viewpoint conformance shapes are loaded in all of those too. The `togaf` profile checks the names of the
example's elements with the label rule of the TOGAF shapes, and does not check its views. A
new metamodel with shapes should be registered here as a profile — `bpmn-lite` went unvalidated for
a while, and in that time its shapes came to require `arch:name`, a property declared nowhere in the
repository.

### Validate against instances, not only against the ontology

Most profiles above use a metamodel's own ontology as the data graph. That exercises the shapes
constraining enumerated values, because the ontology carries the value individuals — but it reaches no
model instance at all, since the rest of the file is class declarations and shapes fire on instances.

This is a real blind spot, not a technicality. `umlsh:NamedElementShape` required a `skos:prefLabel` on
every `uml:NamedElement` for two releases; the `uml` profile passed throughout, because the ontology
contains no `uml:NamedElement` instance for it to fire on. The defect surfaced only when a converted
state diagram reported a violation on every unlabelled transition, which is the ordinary way to write
one. See [UML-DD-14](uml/design-decisions.md#uml-dd-14-no-naming-requirement-in-the-conformance-shapes).

Profiles that pair an ontology with a reference example — `core-vis`, `core-vis-nesting`, `archimate-principles`, `archimate4`, `archimate4-principles`, `archimate4-multiplicity`, `archimate4-viewpoints`, `uml-instances`,
`uml-publication`, `arch-decision`, `arch-processes`, `leanix`, `backstage`, `togaf` — do not have that blind spot.
Prefer this shape for a new profile, and make the example include the cases that are correct but look wrong:
an unlabelled transition, a grouping box with no model element behind it, a reply message with no name. Those
are what an over-strict shape reports.

`backstage` was the most recent to switch, and the switch is instructive about what the blind spot hides.
Under the ontology-as-data profile it passed while nothing checked entity identity, naming, relationship
endpoints, value-set membership or property placement — every one of those shapes targets instances. Pointing
it at `payflow-model.ttl` immediately produced findings on data that had been considered good, including four
APIs with no `spec.definition`.

Two mechanics are worth copying when you do this:

- **The ontology goes in both positions.** As shapes, because RDF4J's `ShaclSail` reads `rdfs:subClassOf` from
  the shapes graph for its subclass reasoning, and without it `sh:class arch:Element` does not resolve for a
  `bs:Component`. As data, because DD-23 value vocabularies are named individuals declared in the ontology and
  `sh:class bs:ResourceType` wants an `rdf:type` triple in the *data* graph. `owl:imports` does not help —
  RDF4J does not follow it.
- **Order the data files with the vocabulary first.** `ShaclValidator` commits each data file in its own
  transaction and `ShaclSail` validates per commit, so a vocabulary loaded *after* the model that references it
  is not yet visible when the model is checked. The symptom is every correct value-individual reference being
  reported at once.

### The diagram layer needs `core-vis-shapes`

`core-shapes.ttl` targets no `core-vis` class, and neither does any notation's shapes document. Until
`core-vis-shapes.ttl` was published, nothing checked the diagram layer at all: a corpus of 447 malformed
diagram resources across 20 diagrams — label nodes typed `arch-vis:ArchNode`, carrying no
`arch-vis:archElement` and no `arch-vis:view`, with IRIs minted outside the model namespace — validated
clean.

Load `core-vis-shapes.ttl` whenever the data contains diagram interchange. The two rules that carry the
weight are `archvissh:ArchNodeShape` (a node claiming to stand for a model element must say which one)
and `archvissh:PlacedDiagElementShape` (a shape or edge belongs to exactly one view). It carries no label
rule, for the same reason `core-shapes` does not.

## Site validation in CI

The site build runs `validate.sh --ci` against the assembled asset modules and integration fixtures.
The validation tools are compiled from the checkout with Java 25. The build downloads the pinned
RDF4J SDK and checks its SHA-256. Locally, the script caches the SDK after the first run.

The CI job:
1. Compiles the Java tools (`TurtleSyntaxCheck`, `ShaclValidator`, `DeriveRules`) from the checkout
2. Runs syntax validation on every `.ttl` file in the repository
3. Runs SHACL validation on every profile listed above
4. Reports pass/fail with proper exit codes

## Adding a New SHACL Profile (Custom Governance Rules)

To add validation for a new metamodel:

1. Create a shapes file (e.g., `my-metamodel-shapes.ttl`) that imports `core-shapes`. Paste this as a starting point:
   ```turtle
   owl:imports <https://meta.linked.archi/core-shapes#> ;
   ```

2. Add per-relationship-type shapes with domain/range constraints

3. Add a new case to the `run_profile()` function in `validate.sh`:
   ```bash
   my-metamodel)
       validate_shacl \
           "$REPO_ROOT/path/to/my-metamodel-onto.ttl" \
           "$core_shapes" \
           "$REPO_ROOT/path/to/my-metamodel-shapes.ttl"
       ;;
   ```

4. Add the profile name to the `PROFILES` variable

## Files

The shapes and the reference examples the profiles use; the validation tools themselves are described
in the scripts README, in the repository.

| File | Purpose |
|---|---|
| [`core/core-shapes.ttl`](https://meta.linked.archi/core-shapes){:target="_blank"} | Base SHACL shapes for all metamodels |
| [`core/core-vis-shapes.ttl`](https://meta.linked.archi/core-vis-shapes){:target="_blank"} | SHACL shapes for the diagram interchange and visual notation layer |
| [`modelingLanguages/uml/uml-shapes.ttl`](https://meta.linked.archi/uml/shapes){:target="_blank"} | UML conformance shapes — no naming requirement, see UML-DD-14 |
| [`modelingLanguages/uml/uml-publication-shapes.ttl`](https://meta.linked.archi/uml/publication-shapes){:target="_blank"} | Opt-in UML naming rules for models that will be published |
| `examples/diagram-example.ttl` | Reference diagram instance, data graph of the `core-vis` profile |
| `examples/labels-per-presentation.ttl` | Names and labels per presentation context, every case, with the label each element shows in each context; data graph of the `core-vis` profile |
| `examples/diagram-nesting-example.ttl` | Nodes drawn inside other nodes, the cases NestedNodeShape reports and those it must not; data graph of the `core-vis-nesting` profile, with its expected results in `diagram-nesting-example.expected.tsv` |
| `examples/overlay-example.ttl` | An overlay over a diagram: a post-it and its line, a note whose line ends on a relationship's line, a highlighter, a group of notes and two highlights, with what each highlighted diagram element is drawn with; data graph of the `core-vis` profile. What is reported is in the `core-vis-overlays` profile's fixture |
| `examples/uml-example.ttl` | Reference UML instance, data graph of the `uml-instances` and `uml-publication` profiles |
| [`modelingLanguages/archimate/3.2/archimate3.2-relationship-shapes.ttl`](https://meta.linked.archi/archimate3/shapes){:target="_blank"} | SHACL shapes for relationship source-target pairs, generated automatically from the relationship matrix |
| [`modelingLanguages/archimate/3.2/archimate3.2-relationship-tables.ttl`](https://meta.linked.archi/archimate3/relationship-tables){:target="_blank"} | The same tables as lookups, for the potential derivation rules — generated with the shapes |
| [`modelingLanguages/archimate/3.2/archimate3.2-element-shapes.ttl`](https://meta.linked.archi/archimate3/element-shapes){:target="_blank"} | SHACL shapes for element/metamodel pattern constraints |
| [`modelingLanguages/archimate/3.2/archimate3.2-principle-shapes.ttl`](https://meta.linked.archi/archimate3/principle-shapes){:target="_blank"} | SHACL shapes for architecture governance principles |
| [`modelingLanguages/archimate/3.2/archimate3.2-derivation-rules.ttl`](https://meta.linked.archi/archimate3/derivation){:target="_blank"} | ArchiMate 3.2 derivation rules (DR1-DR8, PDR1-PDR12) |
| [`modelingLanguages/archimate/4.0/archimate4-relationship-shapes.ttl`](https://meta.linked.archi/archimate4/shapes){:target="_blank"} | ArchiMate 4.0 relationship shapes, generated automatically from the relationship matrix |
| [`modelingLanguages/archimate/4.0/archimate4-relationship-tables.ttl`](https://meta.linked.archi/archimate4/relationship-tables){:target="_blank"} | The 4.0 tables as lookups, generated with the shapes |
| [`modelingLanguages/archimate/4.0/archimate4-derivation-rules.ttl`](https://meta.linked.archi/archimate4/derivation){:target="_blank"} | ArchiMate 4.0 derivation rules (DR1-DR8, PDR1-PDR12) |
