---
title: "Bridging Architecture Silos — From Scattered Models to a Queryable Knowledge Graph"
description: "How a knowledge graph federates heterogeneous architecture sources — ArchiMate, Backstage, BPMN — into a single queryable graph using a canonical integration layer, without flattening native semantics."
author: "Linked.Archi"
date: 2024-03-05
date_modified: 2026-12-03
image:
  - assets/diagrams/guide/how-linked-archi-bridges-the-gap/bridges-the-gap-headline.png
  - assets/diagrams/guide/how-linked-archi-bridges-the-gap/bridges-the-gap-headline.svg
  - assets/diagrams/guide/how-linked-archi-bridges-the-gap/pipeline.svg
  - assets/diagrams/guide/how-linked-archi-bridges-the-gap/federation-approach.svg
  - assets/diagrams/guide/how-linked-archi-bridges-the-gap/classification-layers.svg
  - assets/diagrams/guide/how-linked-archi-bridges-the-gap/identity-levels.svg
tags: [linked-archi, knowledge-graph, federation, canonical-layer, cross-source, rdf, sparql, shacl]
mainEntity: "https://meta.linked.archi/core#"
about:

- "https://meta.linked.archi/core#"
- "https://meta.linked.archi/archimate4/onto#"
- "https://www.w3.org/ns/sparql-service-description#"
- "https://www.w3.org/ns/shacl#"

---

# Bridging Architecture Silos — From Scattered Models to a Queryable Knowledge Graph

![Heterogeneous architecture sources converging into a unified knowledge graph — from siloed tools to cross-source querying](../assets/diagrams/guide/how-linked-archi-bridges-the-gap/bridges-the-gap-headline.svg)

## The gap

Enterprise architecture modelling languages are expressive enough to capture an organization's architecture in formal
detail. ArchiMate spans strategy to infrastructure; BPMN captures processes; UML captures software design; Backstage
captures the service catalogue. Between them, the whole range is covered. Expressiveness isn't the problem — and the fact
that it takes several notations to cover the range is exactly why a shared graph matters later.

The problem is that capturing the architecture isn't the same as making it usable. The models hold data — what exists —
while the knowledge that makes it actionable stays tacit, unwritten, and reachable only by asking the architect — or
someone who can read not just the model but the modelling choices behind it. Even in ArchiMate, every model embeds
tailoring decisions: which element type stands for what in this organization, which relationships were deliberate and
which were convenience, what convention a given layer follows. Those choices are the interpretive key to the model, and
they are rarely written down — and almost never in a form a machine can read.
The data that is captured tends to stay locked inside tools only architects open. The people who actually make decisions
rarely do. A developer choosing how to integrate, a compliance officer checking a control, an on-call engineer tracing
what breaks if a service goes down: none of them live in the modelling tool, and none of them would read an ArchiMate
diagram if they did. So the architecture exists, but only as data behind a specialist tool — and the knowledge that
would make it useful (why this platform is the strategic one, what breaks if it goes, which integration pattern the
principles demand) was rarely made explicit at all. It lives in a few architects' heads, and it leaves with them.

This isn't a training problem, and the answer isn't to teach everyone ArchiMate. Developers shouldn't be working in it —
they think in API contracts, deployment dependencies, and service catalogues, and they have notations that fit: C4 and
PlantUML for structure, Backstage for the catalogue. Architects work in ArchiMate; analysts in BPMN. The mistake is
assuming one notation should serve everyone. Each audience models in the language native to its concerns — and the graph
is what lets those notations coexist instead of fragmenting into disconnected tools.

The Linked.Archi approach is: model in whatever notation fits the author, then let a shared knowledge graph do two
things the tool can't — **turn that captured data into queryable knowledge by applying the ontology**, and deliver it in
whatever form fits the consumer. The graph isn't a delivery channel for knowledge that already exists; it's the engine
that produces knowledge from information.

---

## Two ways to unify {#two-ways-to-unify-and-the-one-we-use}

![Federation vs Collapse](../assets/diagrams/guide/how-linked-archi-bridges-the-gap/federation-approach.svg)
*Two approaches to unifying heterogeneous vocabularies — collapsing into one (lossy) versus federating via a canonical superclass layer (lossless).*

When ArchiMate, Backstage, BPMN, and others all land in one graph, their vocabularies
do not automatically align: an ArchiMate `am4:ApplicationComponent`, a Backstage
`bs:Component`, and a C4 `c4:Container` are *related* concepts but not identical ones,
and each notation draws the distinctions it draws on purpose. There are two ways to
reconcile them.

**Collapse** — convert every source into one vocabulary, discarding the native types.
Simple to query, but it throws away the very distinctions the notations were chosen to
capture, and it forces the converter to make lossy decisions it then hides.

**Federate** — keep each native type, and add a thin **canonical layer** of shared
superclasses above them. Linked.Archi federates. Every notation ontology imports the
core ontology, and converted data carries the core types too: each element is also an
`arch:Element`, and each relationship an `arch:QualifiedRelationship` with `arch:source`
and `arch:target`. Finer shared types come from a canonical module an organization
writes for itself; in the one this article uses, both `am4:ApplicationComponent` and
`bs:Component` are declared `rdfs:subClassOf` a canonical `ex-org:Application`.
Nothing is discarded: the native types remain queryable in full fidelity, and the
canonical superclass gives a single handle for cross-source questions. The one OWL
inference the profile retains — subsumption — does the unification automatically.

This canonical vocabulary is itself a **module** (an integration module), not part of
the core ontology. `ex-org:` stands for the organization's own namespace, and no
published ontology declares subclass axioms to it. Core stays domain-neutral: it defines
`arch:Element`, `arch:QualifiedRelationship` and the framework scaffolding, with no
opinion about what an "application" is. An organization that federates across notations
writes a canonical module; one that uses a single notation never needs it. The canonical
layer is a deliberate, opt-in choice, not a built-in assumption.

#### The canonical module

The integration module is small and self-contained. It declares a handful of
canonical superclasses, a few canonical properties, and the axioms that bind the
notation vocabularies to them. The notation ontologies are *not* edited — the
subclass and subproperty axioms live here, in the integration module, so adopting or
dropping federation is a single-file decision.

```turtle

@prefix ex-org: <https://example.org/arch/onto#> .
@prefix arch:   <https://meta.linked.archi/core#> .
@prefix am4:    <https://meta.linked.archi/archimate4/onto#> .
@prefix bs:     <https://meta.linked.archi/backstage/onto#> .
@prefix owl:    <http://www.w3.org/2002/07/owl#> .
@prefix rdfs:   <http://www.w3.org/2000/01/rdf-schema#> .
@prefix skos:   <http://www.w3.org/2004/02/skos/core#> .

<https://example.org/arch>
    a           owl:Ontology, arch:Metamodel ;
    rdfs:label  "Canonical Integration Layer"@en ;
    rdfs:comment
                "Source-neutral superclasses and properties that federate notation vocabularies for cross-source querying. Imports core; imported by no notation."@en ;
    owl:imports <https://meta.linked.archi/core#> .

# --- Canonical classes (subclasses of arch:Element, parents of native types) ---

ex-org:Application
    a               owl:Class ;
    rdfs:subClassOf arch:Element ;
    skos:prefLabel  "Application"@en ;
    skos:definition "A deployable software unit, however a source notation names it."@en .

ex-org:Service
    a               owl:Class ;
    rdfs:subClassOf arch:Element ;
    skos:prefLabel  "Service"@en ;
    skos:definition "An exposed unit of functionality."@en .

ex-org:Capability
    a               owl:Class ;
    rdfs:subClassOf arch:Element ;
    skos:prefLabel  "Capability"@en ;
    skos:definition "A business ability that services and applications support."@en .

ex-org:Team
    a               owl:Class ;
    rdfs:subClassOf arch:Element ;
    skos:prefLabel  "Team"@en ;
    skos:definition "An organizational group that can own elements."@en .

# --- Bind native notation classes to the canonical parents ---
#     (these axioms are the federation; they live ONLY here)
#     ArchiMate 4.0: Service and Role are merged Common-Domain elements;
#     there is no separate Business/ApplicationService or BusinessRole.

am4:ApplicationComponent
    rdfs:subClassOf ex-org:Application .

bs:Component
    rdfs:subClassOf ex-org:Application .

am4:Service
    rdfs:subClassOf ex-org:Service .

am4:Capability
    rdfs:subClassOf ex-org:Capability .

am4:Role
    rdfs:subClassOf ex-org:Team .

bs:Group
    rdfs:subClassOf ex-org:Team .

# --- Canonical properties, with native predicates mapped up via subPropertyOf ---
#     so a query or shape can use ex-org:ownedBy regardless of source.

ex-org:ownedBy
    a                   owl:ObjectProperty ;
    rdfs:label          "owned by"@en ;
    arch:domainIncludes ex-org:Application ;
    arch:rangeIncludes  ex-org:Team .

bs:ownedBy
    rdfs:subPropertyOf ex-org:ownedBy .
# ArchiMate has no ownership relationship. Its published principle shapes read an
# association between a component and a business actor or role as ownership. If your
# models record ownership with a property of their own, map that property here:
#   <thatPredicate> rdfs:subPropertyOf ex-org:ownedBy .
```



#### Tailored ontology classes

![Classification layers: notation types and tailored refinements both subclass the broad canonical superclasses, while a tailored class reaches a notation type through a projection rule, not a subclass axiom](../assets/diagrams/guide/how-linked-archi-bridges-the-gap/classification-layers.svg)
*The canonical integration module holds both broad superclasses and org-specific tailored refinements. Notation ontologies remain separate modules; a tailored type relates to a notation type through a projection rule, not a subclass axiom.*

The canonical module should be used for broad, source-neutral concepts that sit above modelling-language vocabularies:
for example, am4:ApplicationComponent, c4:Container, and bs:Component can all be declared subclasses of a canonical
ex-org:Application so cross-source queries have one stable handle without losing the native types. A tailored ontology
may also define organization-specific concepts that are more precise than the modelling-language classes themselves, but
these should be handled differently. Such tailored classes should normally subclass the canonical concept — for example,
ex-org:PublicFacingWebApp rdfs:subClassOf ex-org:Application — while their relationship to ArchiMate, C4, Backstage,
or other notation classes is expressed as a projection or mapping rule rather than an automatic logical
superclass/subclass claim. Only where the semantics and granularity are strictly safe should a tailored class also be
declared rdfs:subClassOf a notation class. In conversion, this means the converter should not merely flatten a tailored
ArchiMate model into generic am4: types; it should classify each instance into the most specific tailored class it can
justify, and preserve provenance for that classification. This keeps three things separate: broad federation for
querying, tailored classification for organizational meaning, and the mapping from each tailored class to the notation
types.

#### A note on the canonical mappings under 4.0

ArchiMate 4.0's restructuring actually *helps* the canonical layer. Because 4.0 merged
the per-layer behaviour duplicates into single cross-domain elements (one `am4:Service`,
one `am4:Process`, one `am4:Role`), there are fewer native types to map upward than in
3.2 — the canonical `ex-org:Service` has a single ArchiMate type to adopt rather than
both an application- and a business-service variant. The federation is leaner as a
direct result of 4.0's consolidation.

### Type-level vs instance-level — the distinction that matters

![Type-Level vs Instance-Level Unification](../assets/diagrams/guide/how-linked-archi-bridges-the-gap/identity-levels.svg)
*Type-level unification is automatic via subsumption — instance-level identity requires explicit, reviewed assertions.*

The canonical layer unifies at the **type** level. "Show me every application
component across all sources, and who owns it" works for free: subsumption gathers
`am4:` and `bs:` instances under `ex-org:Application` with no further work.

It does **not**, by itself, tell you that two *specific* nodes — the Backstage
`payment-processor` and the ArchiMate `PaymentProcessor` — are the *same real-world
system*. That is an **instance**-level fact about your organization, and no converter
can infer it reliably (names differ, identifiers differ, granularity differs). When a
question needs that, identity is asserted explicitly and reviewably — never guessed.
The sections below mark which kind of question each query is.

---

## How it works

![The pipeline in three stages: source artifacts are converted into semantic, views and provenance graphs, validated against metamodel and governance rules, then queried and derived, with Markdown, model questions, SPARQL and the agent skills on the output side](../assets/diagrams/guide/how-linked-archi-bridges-the-gap/pipeline.svg)
*The three-stage pipeline that turns heterogeneous architecture artifacts into a unified knowledge graph and answers questions from it. The box below says which stages run today.*

> **What exists today.** Convert, validate and query run end to end, as
> [the flow end to end](../tools/index.md#the-flow-end-to-end) describes. Six converters
> lift the sources into RDF, and `backstage-pull` and `leanix-pull` collect the Backstage
> and LeanIX inputs. The published SHACL shapes run on any converted graph through the
> [agent skills](../tools/apm.md), which also answer questions from tested SPARQL
> templates. The derivation rules are published for a SHACL-AF engine to run. Generating
> the stakeholder outputs of stage 3 is not part of the toolchain. Cross-source *instance*
> reconciliation is authored by hand: a query proposes candidate pairs, and a person
> confirms each link.

The pipeline has three stages.

**1. Convert** — Artifacts from each tool (ArchiMate Exchange XML, BPMN 2.0.2 XML,
PlantUML, Structurizr workspace JSON, Backstage catalogues, and LeanIX fact sheet exports) are converted
to RDF, typed against each notation's Linked.Archi ontology — so a Backstage component becomes a
`bs:Component`, an ArchiMate component an `am4:ApplicationComponent`. Native semantics are preserved,
not flattened. The converters share a named-graph contract: lifted facts in `graph/semantic`, curated
model structure in `graph/model`, available diagram geometry in `graph/views`, and lineage in
`graph/provenance`. The exact inventory follows the input: Backstage emits no views, LeanIX needs a
separate diagram export for views, and Structurizr and LeanIX views have no authored geometry. Backstage
is currently the converter that partitions semantic content by input file, making each lifted fact
attributable to the descriptor that asserted it. See
[DD-15](design-decisions.md#dd-15-source-scoped-graphs-for-converted-models) and
[Converters](../tools/converters.md).

**2. Validate** — SHACL shapes check the unified graph against metamodel rules
(relationship validity, required properties) and organizational governance rules
(every component must have an owner, every decision a rationale).

**3. Query, Derive & Generate** — The graph is queried (SPARQL), derived facts are
inferred (derivation rules), and stakeholder-specific outputs are built from it:
Markdown for developers, capability maps for executives, SPARQL workbenches for
architects. For AI agents, the [agent skills](../tools/apm.md) let a coding agent query
the graph from tested SPARQL templates, with the evidence attached.

The canonical module is what lets a query span sources without caring which tool a
fact came from — while the named-graph provenance lets it still recover that origin
when needed.

---

## What this looks like in practice

### Cross-source, type-level: capabilities by team

*"For each team, what business capabilities do their application components support?"*
This is a **type-level** question — it ranges over all application components, whatever
their source. The canonical superclass answers it directly:

```sparql
PREFIX ex-org: <https://example.org/arch/onto#>
PREFIX am4: <https://meta.linked.archi/archimate4/onto#>
PREFIX bs: <https://meta.linked.archi/backstage/onto#>
PREFIX skos: <http://www.w3.org/2004/02/skos/core#>

SELECT ?team ?component ?capability
WHERE {
    ?app a ex-org:Application ;          # subsumes am4: AND bs: components
        skos:prefLabel ?component .

    OPTIONAL {
        ?app bs:ownedBy ?t .
        ?t skos:prefLabel ?team .
    }
    OPTIONAL {
        # ArchiMate 4.0 path: a component serves a behavior element
        # (Process or Service) that realizes a capability.
        ?app am4:serves ?behavior .
        ?behavior am4:realizes ?cap .
        ?cap a am4:Capability ;
            skos:prefLabel ?capability .
    }
}
ORDER BY ?team
```

Every application component surfaces under one query regardless of whether it was
authored in Backstage or ArchiMate. Where a given node carries ownership (Backstage)
or a capability path (ArchiMate), those bind; the `OPTIONAL`s reflect that not every
node has both — which is exactly the real situation before any instance reconciliation.

### Cross-source, instance-level: when one node has data from both tools

To get ownership **and** the capability chain for the *same* component in one row, the
graph must know the Backstage node and the ArchiMate node denote the same system. That
is the instance-level fact — asserted once, by hand or by a reconciliation step you
review, never fabricated by the converter:

```turtle
# Identity assertion: the Backstage component and the ArchiMate component
# are the same real-world application. Authored, reviewed, provenance-tracked.
bs-ex:PaymentProcessor
    skos:exactMatch am-ex:PaymentProcessor .
```

With that asserted, the join traverses the link explicitly — runs on any SPARQL
engine, no reasoner required:

```sparql
SELECT ?team ?capability WHERE {
    ?bsApp a ex-org:Application ;
        bs:ownedBy ?t .
    ?t skos:prefLabel ?team .

    ?bsApp skos:exactMatch ?amApp .      # the reviewed identity bridge

    ?amApp am4:serves / am4:realizes ?cap .
    ?cap a am4:Capability ;
        skos:prefLabel ?capability .
}
```

The bridge is one reviewed triple, and making it **visible** — rather than burying it
inside a shared variable name — shows what cross-tool identity costs.

#### Identity: correspondence vs. merge

There are two ways to assert that two nodes relate to the same system, and they make
*different* claims — not strong-vs-weak versions of one claim. Choosing between them is
a modelling decision, and Linked.Archi supports both.

**`skos:exactMatch` — correspondence (the default).** Asserts the two nodes denote the
same real-world system and should be treated as interchangeable for cross-source
querying, *without* claiming they are logically the same individual. It carries no OWL
entailment: a plain SPARQL engine simply traverses the link, and the two nodes keep
their native types. The link lives in the reconciliation graph, can be revised or
revoked without touching source data, and never pulls a reasoner into the everyday
query path.

```turtle

bs-ex:PaymentProcessor
    skos:exactMatch am-ex:PaymentProcessor .
# Same system, two representations. Query crosses the link explicitly.
```

**`owl:sameAs` — merge (the deliberate exception).** Asserts the two IRIs *are the same
individual*. A reasoner merges them completely: every property of one applies to the
other, both directions, for all purposes. You get the union of both sources' facts on
one logical node with no explicit hop — but you need a reasoner (or sameAs-aware store),
the merge is unforgiving (a wrong `sameAs` silently corrupts every downstream query),
and it brings OWL entailment into the common path.

```turtle

bs-ex:PaymentProcessor
    owl:sameAs am-ex:PaymentProcessor .
# One individual. A reasoner pools all properties; no explicit hop needed.
```

**The decision rule is substitutability.** Ask: *would you be comfortable with a
reasoner replacing one IRI with the other everywhere, in any inference, forever?* If
yes — the nodes are genuinely one entity and you want the pooled view — use
`owl:sameAs`. If you only mean "these denote the same system and queries should be able
to cross between them" — use `skos:exactMatch`. Most EA cross-source links are the
latter, because notations describe the same system at different granularities and from
different concerns (a C4 Container is not an ArchiMate Application Component even when
they are "the same" service), so full logical identity is usually too strong a claim.
That is why correspondence is the **default** and merge the documented **exception** —
and why the choice is consistent with the minimal-OWL profile, which keeps inference
out of the everyday path and admits it only as a deliberate, recorded exception.

**One constraint when using both.** Do not mix the two silently on different links in
the same deployment: a cross-source query written for one mechanism will miss links
made with the other (`exactMatch` links are not merged by a reasoner; `sameAs` links do
not need the explicit hop). Pick `skos:exactMatch` as the deployment default, reserve
`owl:sameAs` for a documented subset of confirmed-identity cases, and record which was
used — and why — in the reconciliation provenance (below). The queries in this article
use the `skos:exactMatch` default.

#### How reconciliation actually works

Asserting that triple is the *last* step of a three-step method. None of it is magic,
and today the middle step is human:

1. **Candidate generation (mechanical).** A reconciliation query proposes pairs that
   *might* be the same system, using whatever weak signals exist — normalized labels
   (`payment-processor` ≈ `Payment Processor`), shared external identifiers (a repo
   URL, a CMDB id, a `dcterms:identifier` both sources carry), or matching
   provides/consumes API endpoints. This narrows thousands of node pairs to a short
   candidate list; it does not decide anything.

   ```sparql
   # Candidate pairs: a Backstage and an ArchiMate application whose labels
   # match after normalization. Output is REVIEWED, not asserted.
   SELECT ?bsApp ?amApp ?label WHERE {
       ?bsApp a bs:Component        ; skos:prefLabel ?bl .
       ?amApp a am4:ApplicationComponent ; skos:prefLabel ?al .
       BIND(LCASE(REPLACE(?bl, "[ _-]", "")) AS ?label)
       FILTER(?label = LCASE(REPLACE(?al, "[ _-]", "")))
   }
   ```

2. **Human review (the deliberate bottleneck).** A person confirms or rejects each
   candidate. This is the step that cannot be safely automated: a wrong merge fuses
   two distinct systems and silently corrupts every downstream query, which is worse
   than leaving them unlinked. The cost scales with the number of shared systems.

3. **Assertion with provenance (mechanical).** Confirmed pairs are written as
   `skos:exactMatch` triples into a **dedicated reconciliation named graph**, separate
   from the per-source semantic graphs, with provenance (who, when, on what evidence):

   ```turtle
   # graph: <https://example.org/la/graph/reconciliation>
   bs-ex:PaymentProcessor skos:exactMatch am-ex:PaymentProcessor .

   # Provenance for the match, via RDF 1.2 reification — same rdf:reifies
   # pattern used for qualified relationships throughout Linked.Archi:
   recon:match-001 rdf:reifies
       <<( bs-ex:PaymentProcessor skos:exactMatch am-ex:PaymentProcessor )>> ;
       dcterms:creator     "a.architect" ;
       dcterms:date        "2025-06-27"^^xsd:date ;
       rdfs:comment        "label-match; confirmed in review"@en .
   ```

Keeping the links in their own graph matters: it means an identity decision can be
revised or revoked without touching source data, and a query can choose to trust
reconciliation or not. The graph sits at `{base}graph/reconciliation`, which is a
reserved segment of the dataset namespace — see
[DD-27](design-decisions.md#dd-27-three-provenance-layers-distinguished-by-graph-and-by-activity)
for how it relates to the other provenance layers, and
[DD-29](design-decisions.md#dd-29-reserved-top-level-segments-under-the-base-iri)
for the reservation. The reifier records *why* the link was asserted, so a wrong
merge can be audited and undone — the named-graph provenance from the convert stage
extends naturally to the reconciliation stage.

> **On RDF 1.2.** Linked.Archi standardizes on RDF 1.2 throughout — the same
> `rdf:reifies` triple-term pattern carries qualified-relationship metadata and, here,
> reconciliation provenance. This is a deliberate choice to build on where the standard
> is going rather than encode a legacy workaround. Tooling is mid-adoption: RDF4J
> supports triple terms in its Model API and in-memory store today, with persistent
> storage partial as of v6. A deployment confirms its own loaders parse triple terms as
> part of stack setup — this is treated as a known integration requirement, not an open
> question.

### Automated governance

SHACL turns governance rules into executable checks. A rule that targets the canonical
class covers components from every source at once, but it can require only what every
source records. Ownership is notation-specific: `bs:ownedBy` is a Backstage property, and
ArchiMate has no ownership relationship. So the ownership rule targets the Backstage class
that carries the property:

```turtle
# Every Backstage component must have an owner.
:OwnershipShape
    a              sh:NodeShape ;
    sh:targetClass bs:Component ;
    sh:property    [ sh:path     bs:ownedBy ;
                     sh:minCount 1 ;
                     sh:severity sh:Violation ;            # mandatory => Violation, not Warning
                     sh:message  "Component has no owner."@en ; ] .
```

For ArchiMate components, the published ArchiMate 4.0 principle shapes read an association
with a business actor or role as ownership: `am4psh:ApplicationComponentOwnershipShape`
reports an application component without one as a warning.

### Impact analysis

*"What is affected if we decommission the Orders data object?"* A type-level traversal
over the canonical graph:

```sparql
PREFIX ex-org: <https://example.org/arch/onto#>
PREFIX am4: <https://meta.linked.archi/archimate4/onto#>
PREFIX ex: <https://meta.linked.archi/examples/orders/>
PREFIX skos:   <http://www.w3.org/2004/02/skos/core#>

SELECT ?level ?label WHERE {
    # 1 — components that directly access the data object
    {
        ?a am4:accesses ex:OrdersData ;
            skos:prefLabel ?label .
        BIND ("1-component" AS ?level)
    }
    UNION
    # 2 — services those components serve (4.0 merged App/Business Service into one)
    {
        ?c am4:accesses ex:OrdersData ;
            am4:serves ?a .
        ?a a am4:Service ;
            skos:prefLabel ?label .
        BIND ("2-service" AS ?level)
    }
    UNION
    # 3 — capabilities those services realize
    {
        ?c am4:accesses ex:OrdersData ;
            am4:serves ?s .
        ?s a am4:Service ;
            am4:realizes ?a .
        ?a a am4:Capability ;
            skos:prefLabel ?label .
        BIND ("3-capability" AS ?level)
    }
}
ORDER BY ?level
```

### AI agent access

The [agent skills](../tools/apm.md) let a coding agent query the graph from tested SPARQL
templates, with the evidence attached. An architect asks: *"What capabilities are at risk
if we decommission the legacy CRM?"* The agent resolves "legacy CRM" to an IRI by querying
for it, runs the templates the question needs against a verified profile of the dataset,
and returns the rows with the template, query hash, dataset and profile they came from.
The skills need no MCP server, triplestore or JVM.

How that grounding is actually enforced — the graph profile, the tested template catalogue, and the refusal
that stops an empty result from reading as a finding — is the subject of
[Ontology-Guided Conversational Analysis](ontology-guided-conversational-analysis.md).

> These queries use the **direct-predicate** representation of relationships — the form
> maintained for traversal and analytics. The qualified relationship resources (with
> provenance and lifecycle) remain available for management queries; the queries here
> take the fast graph path.

---

## Current Scope and Practical Notes

**Canonicalization is a modelling judgment, not a free lunch.** Declaring
`bs:Component` and `am4:ApplicationComponent` subclasses of `ex-org:Application` asserts
they are *kinds of* the same canonical concept. Where notations disagree on granularity
(a C4 Container is often coarser than an ArchiMate Application Component), the canonical
mapping has to take a defensible position, and some nuance lives only in the native type
beneath it. The federation preserves that nuance; it does not erase the need to decide
the mapping.

**Instance reconciliation is manual.** Type-level unification is automatic; declaring
that two specific nodes are the same system is not, and currently must be authored. This
is a deliberate safety property — an automatic merge that guesses wrong is worse than no
merge — but it is real work, and at scale it is the main cost of cross-source instance
questions.

**The conversion step is lossy.** ArchiMate Exchange XML preserves everything; PlantUML
is best-effort; Backstage `catalog-info.yaml` is straightforward but shallow.

**Keeping the graph current needs an effort.** If a model changes and
nobody re-runs the converter, the graph is stale. Continuous sync needs tool plugins
(absent for most EA tools) or CI/CD triggered on model-file changes.

**SPARQL is not a mass-market query language.** The cross-source queries are powerful but
require someone who can write SPARQL. The [agent skills](../tools/apm.md) help, as
[Ontology-Guided Conversational Analysis](ontology-guided-conversational-analysis.md)
describes; they are not full self-service.

**"Model once" assumes someone models.** This approach amplifies existing models; it does
not create them from nothing.

---

## Where this approach fits

Works best when:

- The organization already maintains architecture models (ArchiMate, BPMN).
- Multiple tools hold overlapping information (ArchiMate tool + Backstage + LeanIX). An ADR
  repository or a CMDB needs a converter of its own.
- Cross-cutting questions ("which capabilities are at risk?", "which components have no
  owner?") are asked regularly and currently require manual research.
- Governance rules exist but are enforced manually.

Overkill when:

- The architecture fits in one person's head.
- A single tool already serves all stakeholders.
- The team lacks the semantic-web skills to maintain ontologies and SPARQL.

---

## Getting started

1. **Convert one model.** Export ArchiMate as Open Exchange XML, run the
   [ArchiMate converter](../tools/converters.md), and query the result with SPARQL.
2. **Add SHACL validation.** Pick one rule you enforce manually; write a shape; see what
   it catches.
3. **Add the canonical module and a second source.** Convert your Backstage catalogue;
   write the canonical module for your organization; run the type-level capability query
   across both. This is where federation starts paying off.
4. **Reconcile a few instances.** Assert `skos:exactMatch` for a handful of systems that
   appear in both tools; run the instance-level join. See the cost and the value
   concretely.
5. **Add the agent skills.** Install the [agent skills](../tools/apm.md) in a coding agent,
   attach the graph, verify a profile, and ask questions; each answer comes from tested
   SPARQL templates, with the evidence attached.

Each step delivers standalone value; the full pipeline isn't required to benefit from any
stage.

---

## References

- [Ontology-Guided Conversational Analysis](ontology-guided-conversational-analysis.md) — Asking the graph in plain language, with the evidence attached
- [Enterprise Architecture Knowledge Pipeline](enterprise-architecture-knowledge-pipeline.md) — The same pipeline as a cycle, with findings authored back into the graph
- [Architecture & Approach](architecture-and-approach.md) — The overall vision
- [Quick Start Guide](quick-start.md) — Create a metamodel from scratch
- [Semantic Architecture as Code](semantic-architecture-as-code.md) — Turtle files in Git with CI/CD validation
- [C4/Structurizr and ArchiMate](../practice/c4-structurizr-and-archimate.md) — When to use which
