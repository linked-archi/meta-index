---
title: "Relationship Modelling Guide — Qualified Relationships in OWL with RDF 1.2"
description: "How to model relationships in Linked.Archi — the qualified relationship pattern, direct predicates, RDF 1.2 rdf:reifies bridge, relationship hierarchies, PROV-O lineage, and SHACL validation patterns for enterprise architecture knowledge graphs."
date: 2025-05-07
date_modified: 2026-11-27
tags: [relationships, qualified-relationships, ontology-design, OWL, SHACL]
mainEntity: "https://meta.linked.archi/core#QualifiedRelationship"
about:
  - "https://meta.linked.archi/core#QualifiedRelationship"
  - "https://meta.linked.archi/core#"
  - "https://www.w3.org/OWL/"
  - "https://www.w3.org/ns/shacl#"
---
# Relationship Modelling Guide — Three Representations for Every Architecture Link

Enterprise architecture models need relationships that are both *traversable* (for SPARQL queries and impact analysis) and *manageable* (with provenance, lifecycle states, and governance metadata). Most RDF modelling approaches force you to choose one or the other.

Linked.Archi gives you both — a qualified relationship pattern that emits direct predicates for graph traversal alongside first-class relationship resources for architecture management, bridged with RDF 1.2 `rdf:reifies`.

---

## 1. The Problem

Architecture models need two views of every relationship:

1. A **direct triple** for graph traversal — `ex:AppSvc1 am:serves ex:BizProc1` — enabling SPARQL property paths, reasoning, impact analysis, and simple queries.

2. A **first-class resource** for architecture management — a managed object with identity, lifecycle, provenance, governance state, view context, and the ability to be the source or target of other relationships.

Neither view alone is sufficient. A pure triple is direct but cannot carry metadata or be referenced by other relationships. A pure resource preserves identity but leaves the binary fact implicit, forcing consumers to reconstruct it.

---

## 2. The Linked.Archi Solution — Four Representations

Linked.Archi emits both representations for every relationship and bridges them with RDF 1.2 `rdf:reifies`.

### 2.1 The Four Representations (Copy This Pattern)

For a "serves" relationship between an application service and a business process, emit all four representations:

```turtle
# 1. Direct triple — for traversal and analytics
ex:AppSvc1 am:serves ex:BizProc1 .

# 2. Qualified predicate — navigates from source to the relationship resource
ex:AppSvc1 am:qualifiedServing ex:qr-005 .

# 3. Qualified relationship resource — the first-class architectural object
ex:qr-005 a am:Serving ;
    arch:source ex:AppSvc1 ;
    arch:target ex:BizProc1 ;
    rdf:reifies <<( ex:AppSvc1 am:serves ex:BizProc1 )>> ;  # 4. RDF 1.2 bridge
    prov:wasDerivedFrom ex:diagramEdge-81 ;
    dcterms:description "Shown on Viewpoint A"@en ;
    arch:conceptOwner ex:teamAlpha .
```

| # | Representation | Purpose | Consumer |
|---|---|---|---|
| 1 | Direct triple | Graph traversal, SPARQL, reasoning | Analytics, impact analysis |
| 2 | Qualified predicate | Navigate from source to relationship resource | Modelling tools, UIs |
| 3 | Qualified relationship resource | Metadata, lifecycle, governance, higher-order links | Architecture management |
| 4 | `rdf:reifies` | Bridges the direct triple to the resource | RDF 1.2 consumers |

### 2.2 Why This Matters for Enterprise Architecture

The same logical relation often appears in different contexts:

- **Current-state vs target-state** — two relationship occurrences, same proposition, different lifecycle
- **Observed vs inferred** — CMDB-discovered flow vs design-documented flow
- **Different viewpoints** — the same "serves" relationship shown in an application landscape view and a business capability view, with different visual context

RDF 1.2 explicitly supports multiple distinct reifiers for the same proposition. Each reifier is a separate `QualifiedRelationship` instance with its own metadata.

Higher-order modelling is also supported — a risk assessment can target a specific relationship occurrence:

```turtle
ex:risk42 a am:RiskAssessment ;
    arch:source ex:securityReview2026Q1 ;
    arch:target ex:qr-005 ;
    ex:riskLevel ex:high .
```

This is only possible because `ex:qr-005` is a first-class resource, not just a triple.

---

## 3. Core Ontology Constructs

The core ontology (`arch:`) provides three constructs for relationship modelling:

### 3.1 `arch:QualifiedRelationship` (class)

The base class for all relationship occurrence types. Subclasses are defined in metamodels for each specific relationship type (e.g., `am:Serving`, `am:Accessing`).

`QualifiedRelationship` is a subclass of `arch:ModelConcept`, making relationship types symmetric with element types in the modelling palette:

- **Elements** → subclasses of `arch:Element` → palette shows element types
- **Relationships** → subclasses of `arch:QualifiedRelationship` → palette shows relationship types

Both carry visual notations (`arch:prefVisNotation`), taxonomy classifications, and domain/range guidance.

### 3.2 `arch:source` and `arch:target` (properties)

Properties on `QualifiedRelationship` instances pointing to the source and target elements:

```turtle
arch:source
    a           owl:ObjectProperty ;
    rdfs:domain arch:QualifiedRelationship ;
    rdfs:range  arch:ModelConcept .

arch:target
    a           owl:ObjectProperty ;
    rdfs:domain arch:QualifiedRelationship ;
    rdfs:range  arch:ModelConcept .
```

Note that `rdfs:range` is `arch:ModelConcept`, not just `arch:Element` — a relationship can target another relationship (higher-order modelling).

A relationship may also say how many concepts may be at each end, with `arch:sourceMultiplicity` and `arch:targetMultiplicity`: a plain string, `n`, `*`, `n..m` or `n..*`. The source multiplicity is the multiplicity at the source end: on a relationship from A to B, how many A one B may be related to. A language whose specification defines multiplicity declares its own as subproperties, and narrows the notation in its shapes where its rules are stricter: ArchiMate 4.0 has `am4:sourceMultiplicity` and `am4:targetMultiplicity`, UML `uml:sourceMultiplicity` and `uml:targetMultiplicity` for an association's ends:

```turtle
ex:ClaimPolicy a am4:Association ;
    arch:source ex:Claim ;
    arch:target ex:Policy ;
    am4:sourceMultiplicity "*" ;     # any number of claims per policy
    am4:targetMultiplicity "1" .     # exactly one policy per claim
```

A multiplicity is data in the model, a constraint on what the elements stand for. It is not written as an OWL restriction or a SHACL shape in the model; those are generated from it when a model is the source of a schema ([DD-46](design-decisions.md#dd-46-multiplicity-is-data-on-the-relationship-constraints-on-conforming-data-are-generated-from-it)).

### 3.3 `arch:unqualifiedForm` (annotation property)

Schema-level mapping declaring which unqualified predicate a qualified form corresponds to:

```turtle
arch:unqualifiedForm
    a               owl:AnnotationProperty ;
    skos:closeMatch prov:unqualifiedForm .
```

Used on QualifiedRelationship subclasses and qualified properties in the metamodel — never on instance data:

```turtle
am:Serving        arch:unqualifiedForm am:serves .
am:qualifiedServing arch:unqualifiedForm am:serves .
```

### 3.4 `arch:hasQualifiedRelationship` (property)

Generic fallback qualified predicate used when no type-specific qualified predicate is mapped:

```turtle
arch:hasQualifiedRelationship
    a           owl:ObjectProperty ;
    rdfs:domain arch:ModelConcept ;
    rdfs:range  arch:QualifiedRelationship .
```

In well-designed metamodels, type-specific qualified predicates (e.g., `am:qualifiedServing`) should be preferred.

---

## 4. Defining a Relationship Type in a Metamodel (Three Declarations)

A complete relationship type definition in a Linked.Archi metamodel consists of three declarations. Use this as your template when adding new relationship types:

### 4.1 The Unqualified Predicate

A standard `owl:ObjectProperty` used in direct triples:

```turtle
am:serves
    a                    owl:ObjectProperty ;
    skos:prefLabel       "Serves"@en ;
    skos:definition      "..."@en ;
    arch:domainIncludes  am:ApplicationService ;
    arch:rangeIncludes   am:BusinessProcess ;
.
```

`arch:domainIncludes` / `arch:rangeIncludes` provide guidance for modelling tools (relationship wizards) without triggering OWL inference. Actual constraints belong in SHACL. They name the language's own classes. `arch:Element` or `arch:ModelConcept` at one end, with a class of the language's own at the other, stands for any concept of any language, for a type meant to relate concepts across languages. Between concepts of two languages, a tool offers the core's relationship types ([DD-40](design-decisions.md#dd-40-the-core-has-four-relationship-types-for-elements-no-language-relates)).

### 4.2 The Qualified Relationship Class

A subclass of `arch:QualifiedRelationship` representing the relationship type in the palette:

```turtle
am:Serving
    a                    owl:Class ;
    rdfs:subClassOf      arch:QualifiedRelationship ;
    arch:unqualifiedForm am:serves ;
    skos:prefLabel       "Serving"@en ;
    skos:definition      "..."@en ;
.
```

Its typical ends are its predicate's — `arch:domainIncludes` and `arch:rangeIncludes` on `am:serves` — not
the class's: the two go on properties only.

### 4.3 The Qualified Property

An `owl:ObjectProperty` connecting the source element to the relationship resource:

```turtle
am:qualifiedServing
    a                    owl:ObjectProperty ;
    rdfs:domain          am:Element ;
    rdfs:range           am:Serving ;
    arch:unqualifiedForm am:serves ;
.
```

### 4.4 Summary: Three Declarations per Relationship Type

| Declaration | Type | Purpose |
|---|---|---|
| [`am:serves`](https://meta.linked.archi/archimate3/onto#serves){:target="_blank"} | `owl:ObjectProperty` | Direct triple predicate |
| [`am:Serving`](https://meta.linked.archi/archimate3/onto#Serving){:target="_blank"} | `owl:Class` (⊂ [`arch:QualifiedRelationship`](https://meta.linked.archi/core#QualifiedRelationship){:target="_blank"}) | Palette concept, visual notation, classification |
| [`am:qualifiedServing`](https://meta.linked.archi/archimate3/onto#qualifiedServing){:target="_blank"} | `owl:ObjectProperty` | Navigates source → relationship resource |

---

## 5. Emitting Relationship Data

When producing model data — from an ETL converter or a modelling tool — emit all representations, for every relationship:

```turtle
# The direct triple, for traversal
ex:AppSvc1 am:serves ex:BizProc1 .

# The qualified predicate and resource: the relationship itself, which carries any metadata
ex:AppSvc1 am:qualifiedServing ex:qr-005 .

ex:qr-005 a am:Serving ;
    arch:source ex:AppSvc1 ;
    arch:target ex:BizProc1 ;
    rdf:reifies <<( ex:AppSvc1 am:serves ex:BizProc1 )>> ;
    skos:prefLabel "AppSvc1 serves BizProc1" ;
    prov:wasDerivedFrom ex:diagramEdge-81 ;
    ex:status ex:approved ;
    ex:validFrom "2026-01-15"^^xsd:date .
```

### 5.1 Why Every Relationship Has Its Resource

A relationship with no metadata yet still gets its resource. Every relationship then has the same shape, so converters, modelling tools and the queries over them never have to tell two kinds apart, and a relationship keeps its identity when it gains:

- metadata (provenance, confidence, status, dates);
- a second, distinct edge of the same type between the same pair;
- lifecycle management (proposed → approved → deprecated);
- view-specific context in a viewpoint;
- other relationships that target it (higher-order modelling).

The model questions follow relationships along their direct triples — what an element is related to, what reaches it, what realises or serves what — telling a relationship's predicate by the `arch:unqualifiedForm` its type declares, so they are asked of the model with its metamodel. The questions about dependencies — what depends on an element, what it depends on — tell a dependency by its `rdfs:subPropertyOf` `arch:dependsOn` or `arch:dependencyOf`, which each language declares of its own ([DD-44](design-decisions.md#dd-44-languages-align-their-dependencies-with-the-cores-inferences-stay-out-of-models)). With a model's derivations loaded they follow the valid ones, which assert their triples, and never a potential one, which asserts none. The questions about the relationships themselves read the resources: which elements take part in none, whether a resource is in step with its direct triple, the kind of an access.

### 5.2 A Graph Trimmed to Direct Triples

For fast traversal or analytics, a consumer may trim a model to its direct triples, dropping the qualified predicates, the resources and their `rdf:reifies` bridges:

```turtle
ex:AppSvc1 am:serves ex:BizProc1 .
```

The trimmed graph is a projection of the model, not the model: it says which elements are connected and by which predicate, and nothing recorded about a connection. The questions that follow direct triples can be asked of it; those that read relationship resources cannot: ask them of the model.

---

## 6. PROV-O Lineage

The Linked.Archi qualified relationship pattern adopts and extends the PROV-O qualified relation pattern:

| PROV-O | Linked.Archi | Role |
|---|---|---|
| `prov:EntityInfluence` | [`arch:QualifiedRelationship`](https://meta.linked.archi/core#QualifiedRelationship){:target="_blank"} | Base class for qualified nodes |
| `prov:influencer` / `prov:entity` | [`arch:source`](https://meta.linked.archi/core#source){:target="_blank"} / [`arch:target`](https://meta.linked.archi/core#target){:target="_blank"} | Source and target elements |
| `prov:unqualifiedForm` | [`arch:unqualifiedForm`](https://meta.linked.archi/core#unqualifiedForm){:target="_blank"} | Schema-level mapping to unqualified predicate |
| `prov:qualifiedInfluence` | Type-specific qualified property (e.g., [`am:qualifiedServing`](https://meta.linked.archi/archimate3/onto#qualifiedServing){:target="_blank"}) | Navigates source → qualified node |
| (no equivalent) | `rdf:reifies` (RDF 1.2) | Bridges direct triple to resource |

The key extension beyond PROV-O is `rdf:reifies` — PROV-O predates RDF 1.2 and has no standardized bridge between the qualified node and the direct triple. Linked.Archi uses `rdf:reifies` for this, which also enables multiple distinct reifiers for the same proposition.

References:
- [PROV-O Qualified Forms](https://www.w3.org/TR/prov-o/#qualifiedForms)
- [Qualified Relation Pattern](https://patterns.dataincubator.org/book/qualified-relation.html)

---

## 7. RDF 1.2 Integration

RDF 1.2 introduces `rdf:reifies` and triple terms, replacing the legacy `rdf:Statement` / `rdf:subject` / `rdf:predicate` / `rdf:object` vocabulary.

### 7.1 How `rdf:reifies` Works

A triple term denotes a proposition. A resource linked to that proposition via `rdf:reifies` is the **reifier**:

```turtle
ex:qr-005 rdf:reifies <<( ex:AppSvc1 am:serves ex:BizProc1 )>> .
```

The reifier (`ex:qr-005`) is the thing we further describe — with metadata, provenance, lifecycle, etc.

The triple term names the proposition; it does not assert it. With its triple asserted — and its qualified predicate leading to it — the reifier describes a relationship of the model. Without them it describes a proposition: a potential derivation, which the modeller has not confirmed (the [ArchiMate derivation rules](archimate/archimate-4.0-modeling-guide.md#part-4-deriving-and-inferring-new-facts-with-sparql-rules) write theirs so). A query for the direct triple then finds what the modeller stated, never a derivation; asserting the triple, with its qualified predicate, confirms one.

### 7.2 Multiple Reifiers

RDF 1.2 explicitly allows multiple distinct reifiers for the same proposition:

```turtle
# Current-state observation (from CMDB)
ex:qr-005 a am:Serving ;
    arch:source ex:AppSvc1 ;
    arch:target ex:BizProc1 ;
    rdf:reifies <<( ex:AppSvc1 am:serves ex:BizProc1 )>> ;
    ex:status ex:current ;
    ex:sourceSystem ex:cmdb .

# Target-state design (from architecture review)
ex:qr-006 a am:Serving ;
    arch:source ex:AppSvc1 ;
    arch:target ex:BizProc1 ;
    rdf:reifies <<( ex:AppSvc1 am:serves ex:BizProc1 )>> ;
    ex:status ex:target ;
    ex:sourceSystem ex:archReview .
```

Same proposition, different reifiers, different metadata. This is exactly what enterprise architecture needs.

### 7.3 Turtle 1.2 Compact Syntax

Turtle 1.2 provides annotation syntax for concise serialization:

```turtle
ex:AppSvc1 am:serves ex:BizProc1 ~ ex:qr-005 {|
    a am:Serving ;
    arch:source ex:AppSvc1 ;
    arch:target ex:BizProc1 ;
    ex:status ex:approved
|} .
```

### 7.4 Relationship to RDF-Star

RDF-Star was a community extension (2019–2022) that introduced quoted triples (`<<s p o>>`) as a way to annotate triples with metadata without full reification. Several implementations adopted it (Jena, RDF4J, Stardog, GraphDB), and some ArchiMate-as-OWL projects (e.g., Mendoza's ontology) use it for relationship metadata:

```turtle
# RDF-Star approach (pre-RDF 1.2)
:Process1 archimate:access :CustomerData .
<<:Process1 archimate:access :CustomerData>>
    archimate:accessType "read" .
```

RDF 1.2 standardized and superseded RDF-Star. The key changes:

- **Quoted triples become triple terms** — the `<<( s p o )>>` syntax in RDF 1.2 denotes a proposition (a triple term), not a quoted triple. The semantics are cleaner: a triple term is a value, not a statement about the graph.
- **`rdf:reifies` replaces implicit annotation** — in RDF-Star, annotating `<<s p o>>` directly was ambiguous (does the annotation apply to the triple occurrence or the proposition?). RDF 1.2 makes this explicit: a reifier is a resource that `rdf:reifies` a triple term, and you annotate the reifier.
- **Typed reifiers** — RDF-Star annotations are untyped. With `rdf:reifies`, the reifier is a regular RDF resource that can have an `rdf:type` — in our case, a domain-specific class like `am:Serving`. This is what enables the qualified relationship pattern to work with RDF 1.2.
- **Multiple reifiers per proposition** — explicitly supported and well-defined in RDF 1.2. In RDF-Star, the semantics of multiple annotations on the same quoted triple were implementation-dependent.

For Linked.Archi, the practical consequence is: we get both the lightweight annotation capability (annotate any triple) and typed, first-class relationship resources — in a single W3C-standardized mechanism. Projects still using RDF-Star syntax will need to migrate as tooling converges on RDF 1.2.

### 7.5 Status

As of early 2026, the RDF 1.2 documents are W3C Working Drafts. Teams should validate syntax and tooling support before freezing serialization choices in production.

References:
- [RDF 1.2 Concepts](https://www.w3.org/TR/rdf12-concepts/)
- [RDF 1.2 Schema](https://www.w3.org/TR/rdf12-schema/)
- [RDF 1.2 Turtle](https://www.w3.org/TR/rdf12-turtle/)
- [RDF 1.2 Primer](https://www.w3.org/TR/rdf12-primer/)

---

## 8. Why Not Punning?

Earlier versions of the Linked.Archi core ontology used OWL 2 punning and metaclass patterns for relationships (`arch:Relationship rdfs:subClassOf rdf:Property`). This has been removed. The reasons:

- **Punning creates inference gaps.** Under OWL 2 Direct Semantics, the class view and property view of a punned IRI are interpreted independently. No logical bridge exists between them. This encodes implicit intent that reasoners will not honour.

- **Tooling inconsistencies.** Protégé, visualization tools, and SPARQL endpoints handle punning inconsistently — duplicate UI entries, broken annotation display, ambiguous query results.

- **Not needed.** The qualified relationship pattern achieves the same goals (palette generation, classification, direct graph traversal) without punning:
  - Palette → `QualifiedRelationship` subclasses (symmetric with `Element` subclasses)
  - Classification → SKOS taxonomy
  - Graph traversal → standard `owl:ObjectProperty`
  - Metadata → `QualifiedRelationship` instances

- **RDF 1.2 makes it unnecessary.** `rdf:reifies` provides the standardized bridge between the direct triple and the relationship resource, eliminating the need for any same-IRI tricks.

For a detailed analysis of punning risks in ArchiMate-aligned knowledge graphs, see DD-6 in [Design Decisions](design-decisions.md).

---

## 9. SHACL Validation for Qualified Relationships

Two key validation rules for the qualified relationship pattern. Paste these into your shapes file:

### 9.1 Every Qualified Relationship Must Have Source and Target

```turtle
arch:QualifiedRelationshipShape
    a sh:NodeShape ;
    sh:targetClass arch:QualifiedRelationship ;
    sh:property [
        sh:path arch:source ;
        sh:minCount 1 ;
        sh:maxCount 1 ;
        sh:class arch:ModelConcept ;
    ] ;
    sh:property [
        sh:path arch:target ;
        sh:minCount 1 ;
        sh:maxCount 1 ;
        sh:class arch:ModelConcept ;
    ] .
```

### 9.2 Materialize the Direct Triple (SHACL Rule)

If the direct triple is not already asserted, it can be materialized from the qualified predicate and the resource it leads to — never from a resource alone, which may be a proposition (§7.1):

```turtle
arch:MaterializeDirectTripleRule
    a sh:NodeShape ;
    sh:targetClass arch:QualifiedRelationship ;
    sh:rule [
        a sh:SPARQLRule ;
        sh:construct """
            PREFIX arch: <https://meta.linked.archi/core#>
            CONSTRUCT { ?s ?p ?o . }
            WHERE {
                $this arch:source ?s ;
                      arch:target ?o .
                $this a ?qrType .
                ?qrType arch:unqualifiedForm ?p .
                # Reached from its source by a qualified predicate: a relationship of the model.
                ?s ?qp $this .
                FILTER(?qp = arch:hasQualifiedRelationship || EXISTS { ?qp arch:unqualifiedForm ?p })
            }
        """ ;
    ] .
```

---

## 10. Anti-Patterns

### 10.1 Treating Relationship Occurrences as Predicates

Do not make `QualifiedRelationship` instances function as `rdf:Property`. The relationship **type** is a predicate (`am:serves`). The relationship **occurrence** is a resource (`ex:qr-005`).

### 10.2 Using `arch:unqualifiedForm` on Instance Data

`arch:unqualifiedForm` is a schema-level mapping — use it on class and property definitions in the metamodel. At the instance level, the unqualified predicate is available via `rdf:reifies` on the `QualifiedRelationship` occurrence.

### 10.3 Omitting the Direct Triple

Always emit the direct triple alongside the qualified resource of every relationship of the model. Consumers doing analytics, traversal, and impact analysis need the direct predicate. The qualified resource is for governance — the direct triple is for graph work. The one resource written without its triple is a proposition (§7.1), such as a potential derivation: leaving the triple out is what keeps it from being read as stated.

---

## 11. Checklist for Metamodel Designers

- [ ] For every relationship type, define three things: unqualified predicate (`owl:ObjectProperty`), qualified class (`rdfs:subClassOf arch:QualifiedRelationship`), qualified property (`owl:ObjectProperty` with range = qualified class)
- [ ] Annotate the qualified class and qualified property with `arch:unqualifiedForm` pointing to the unqualified predicate
- [ ] Add `arch:domainIncludes` / `arch:rangeIncludes` on the unqualified predicate for modelling tool guidance, naming the language's own classes (`arch:Element` only for a type meant to relate concepts of any language)
- [ ] Add `arch:prefVisNotation` on the qualified class for the palette icon
- [ ] Classify the qualified class in the SKOS taxonomy (by layer, aspect, relationship category)
- [ ] Define SHACL shapes for valid source/target combinations
- [ ] In model data, emit for every relationship the direct triple, the qualified predicate and the qualified resource; a graph trimmed to the direct triples is a projection for traversal
- [ ] Use `rdf:reifies` to bridge the direct triple to the qualified resource (RDF 1.2)


---

## 12. SPARQL Query Patterns for Qualified Relationships

The following examples demonstrate how the qualified relationship pattern supports real architecture knowledge management queries. Use these as starting points for your own queries.

All queries assume:
```sparql
PREFIX arch:     <https://meta.linked.archi/core#>
PREFIX vocab:    <https://custom.linked.archi/ont#>
PREFIX skos:     <http://www.w3.org/2004/02/skos/core#>
PREFIX prov:     <http://www.w3.org/ns/prov#>
PREFIX schema:   <https://schema.org/>
PREFIX dcterms:  <http://purl.org/dc/terms/>
PREFIX xsd:      <http://www.w3.org/2001/XMLSchema#>
```

### 12.1 Capability Realization Chain

Which application components realize which capabilities, and through which relationships?

```sparql
SELECT ?capability ?capLabel ?rel ?component ?compLabel WHERE {
    ?component vocab:qualifiedRealization ?rel .
    ?rel arch:target ?capability ;
         a vocab:Realization .
    ?capability a vocab:Capability .
    OPTIONAL { ?capability skos:prefLabel ?capLabel }
    OPTIONAL { ?component skos:prefLabel ?compLabel }
}
ORDER BY ?capLabel
```

The qualified form is essential here: the direct `vocab:realizes` triple tells you what is realized, but the relationship resource carries the provenance and source model reference needed for audit.

### 12.2 Unrealized Capabilities (Gap Analysis)

Which capabilities have no application component realizing them?

```sparql
SELECT ?capability ?capLabel WHERE {
    ?capability a vocab:Capability .
    OPTIONAL { ?capability skos:prefLabel ?capLabel }
    FILTER NOT EXISTS {
        ?rel a vocab:Realization ;
             arch:target ?capability .
    }
}
```

### 12.3 Impact Analysis — Transitive Trigger Chain

Starting from a given component, what sequence of components is triggered?

```sparql
SELECT ?step ?stepLabel WHERE {
    <https://data.linked.archi/.../id-SOURCE> vocab:triggers+ ?step .
    OPTIONAL { ?step skos:prefLabel ?stepLabel }
}
```

Uses the direct `vocab:triggers` predicate for SPARQL property paths (which require simple predicates). Switch to the qualified form when you need metadata on each hop.

### 12.4 Cross-Layer Influence with Weights

Which drivers influence which application services, and what is the influence weight?

```sparql
SELECT ?driver ?driverLabel ?service ?serviceLabel ?weight WHERE {
    ?driver vocab:qualifiedInfluence ?rel .
    ?rel a vocab:Influence ;
         arch:target ?service .
    ?service a vocab:ApplicationService .
    OPTIONAL { ?driver skos:prefLabel ?driverLabel }
    OPTIONAL { ?service skos:prefLabel ?serviceLabel }
    OPTIONAL { ?rel vocab:influenceWeight ?weight }
}
```

The weight property lives on the relationship resource — only accessible via the qualified form.

### 12.5 Orphaned Elements

Which elements have no incoming or outgoing relationships?

```sparql
SELECT ?element ?label WHERE {
    ?element a arch:Element .
    OPTIONAL { ?element skos:prefLabel ?label }
    FILTER NOT EXISTS { ?rel arch:source ?element }
    FILTER NOT EXISTS { ?rel arch:target ?element }
}
```

### 12.6 Provenance — Stale Conversions

Which emitted graphs were written before a given date?

```sparql
SELECT ?graph ?convertedAt WHERE {
    ?graph a prov:Bundle ;
           prov:generatedAtTime ?convertedAt .
    FILTER (?convertedAt < "2025-06-01T00:00:00Z"^^xsd:dateTime)
}
ORDER BY ?convertedAt
```

Each emitted graph is described as a `prov:Bundle` in the model's provenance graph, naming the activity that
produced it and the input it was derived from. `prov:generatedAtTime` is present on the bundle; run start and
end times are conditional on how the converter was invoked and must be `OPTIONAL`.

### 12.7 Provenance — Which Input Asserted a Fact

Which source file asserted a given statement? More than one row is returned where more than one input
asserts it.

```sparql
SELECT ?repo ?path WHERE {
    GRAPH ?g { ?relationship a vocab:Serving }
    ?g prov:wasDerivedFrom ?source .
    ?source schema:name ?path .
    OPTIONAL { ?source dcterms:isPartOf ?repo }
}
```

The source path or filename is `schema:name`; `dcterms:isPartOf` distinguishes identical paths from
different repositories when repository metadata is available. This query requires a quad store. Under
Turtle the graph boundaries are merged and per-fact attribution is not recoverable, although
`arch:inModel` still resolves model membership. See
[DD-15](design-decisions.md#dd-15-source-scoped-graphs-for-converted-models) and
[DD-27](design-decisions.md#dd-27-three-provenance-layers-distinguished-by-graph-and-by-activity).

---

## 13. OWL Property Chain Axiom

An OWL reasoner can infer the direct triple from the qualified form using a property chain:

```turtle
vocab:serves owl:propertyChainAxiom ( vocab:qualifiedServing arch:target ) .
```

This means: if `A vocab:qualifiedServing R` and `R arch:target B`, then infer `A vocab:serves B`. This makes the direct triple redundant for reasoners, but it can still be emitted explicitly for SPARQL engines that do not perform OWL inference. A derivation has no qualified predicate leading to it (§7.1), so the chain does not assert it.

---

## 14. ETL Converter Relationship Emission

Every Linked.Archi converter emits a qualified relationship **resource** carrying its notation class,
`arch:QualifiedRelationship`, `arch:source`, and `arch:target` — and, from the source element, the
**qualified predicate** that points into it. All six emit that predicate unconditionally: it is the only
way in, since `arch:source` and `arch:target` point outward. It resolves from `qualifiedPredicates:` in
the type-mapping YAML, else the notation's published qualified form (`am:qualifiedServing`,
`c4:qualifiedUsing`, `bs:qualifiedOwnership`), else `arch:hasQualifiedRelationship`.

Direct predicate shortcuts are written beside the resource by default, as the core requires:

```
--[no-]emit-direct-rel-triples  Also emit  source vocab:serves target      (default)
                                and        relationshipNode rdf:reifies
                                             <<( source vocab:serves target )>>
```

BPMN publishes an unqualified form for each connector a diagram draws between two elements
(`bpmn:sequenceFlow`, `bpmn:messageFlow`, `bpmn:association`, `bpmn:conversationLink`,
`bpmn:dataAssociation`). A type with none — the associations from a choreography to a collaboration,
a link event definition, a `Relationship` — gets a shortcut only where the type mapping gives it a
predicate.

The `rdf:reifies` bridge accompanies every direct triple, so the shortcut and the resource that
describes it are one statement rather than two unrelated ones. It is the **instance-level** answer to
"which predicate does this relationship stand for". The schema-level answer is `arch:unqualifiedForm`
on the class, which is never written onto instance data.

!!! note "`--emit-qualified-rel-triples` is deprecated"
    ArchiMate used to gate the qualified predicate behind `--emit-qualified-rel-triples`, which left it
    the one converter whose relationship resources were unreachable from their endpoints by default.
    The predicate is now always emitted and the flag is accepted and ignored. Earlier revisions of this
    guide said not to pass it to the other five converters; that advice is obsolete because none of them
    needs a flag for this any more.

### Type-Mapping YAML

Direct and qualified shortcut predicates are declared separately:

```yaml
predicates:
  Serving:       https://custom.linked.archi/ont#serves
  Composition:   https://custom.linked.archi/ont#composedOf
  Aggregation:   https://custom.linked.archi/ont#aggregates
  Triggering:    https://custom.linked.archi/ont#triggers
  Flow:          https://custom.linked.archi/ont#flowsTo
  Realization:   https://custom.linked.archi/ont#realizes
  Assignment:    https://custom.linked.archi/ont#assignedTo
  Influence:     https://custom.linked.archi/ont#influences
  Specialization: https://custom.linked.archi/ont#specializes
  Access:        https://custom.linked.archi/ont#accesses

qualifiedPredicates:
  Serving:       https://custom.linked.archi/ont#qualifiedServing
  Composition:   https://custom.linked.archi/ont#qualifiedComposition
  Aggregation:   https://custom.linked.archi/ont#qualifiedAggregation
  Triggering:    https://custom.linked.archi/ont#qualifiedTriggering
  Flow:          https://custom.linked.archi/ont#qualifiedFlow
  Realization:   https://custom.linked.archi/ont#qualifiedRealization
  Assignment:    https://custom.linked.archi/ont#qualifiedAssignment
  Influence:     https://custom.linked.archi/ont#qualifiedInfluence
  Specialization: https://custom.linked.archi/ont#qualifiedSpecialization
  Access:        https://custom.linked.archi/ont#qualifiedAccess
```

If an ArchiMate relationship type has no `qualifiedPredicates` entry, the qualified shortcut uses the
generic `arch:hasQualifiedRelationship` fallback.

### Named-Graph Layout

Converters use the same graph roles, but a run emits only the partitions supported by its inputs:

| Graph | Content |
|---|---|
| `graph/semantic` | Facts lifted from the model input. Backstage currently partitions this as `graph/semantic/{slug}` per input file; the other converters use one semantic graph per model |
| `graph/model` | Curated model structure — the [`arch:Model`](https://meta.linked.archi/core#Model){:target="_blank"} resource, metamodel conformance, folders and their ordering |
| `graph/views` | Diagram geometry when available. Backstage emits no views; LeanIX requires `--diagrams-export`; Structurizr and LeanIX views have no authored geometry |
| `graph/provenance` | PROV-O about emitted graphs, their inputs, and the conversion run |

The model-level semantic view is the union of semantic graphs and `graph/model`. Every
`arch:ModelConcept` — including every qualified relationship resource — carries `arch:inModel` to its
model, so membership survives flattening even when graph boundaries do not. View profiles filter content
that exists; they do not create views or geometry absent from the source.

This separation lets consumers load only what they need and, where semantic graphs are partitioned,
attributes lifted facts to the input that produced them. See
[DD-15](design-decisions.md#dd-15-source-scoped-graphs-for-converted-models).
