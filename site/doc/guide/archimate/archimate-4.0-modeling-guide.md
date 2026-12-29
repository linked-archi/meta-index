---
title: "ArchiMate 4.0 Primer & Modelling Guide — Enterprise Architecture with Linked.Archi"
description: "Practitioner guide to authoring ArchiMate 4.0 (Hexagonion) models with the Linked.Archi semantic assets — OWL element hierarchy, the domain-based structure, SHACL validation, SPARQL derivation rules and impact analysis, viewpoints, and cross-notation linking, demonstrated with a worked logistics example."
author: "Linked.Archi"
date: 2025-06-27
date_modified: 2026-12-10
image:
  - assets/diagrams/guide/archimate/archimate-4.0-modeling-guide/archimate-4-hexagonion-graph-notations.svg
  - assets/diagrams/guide/archimate/archimate-4.0-modeling-guide/domains.svg
  - assets/diagrams/guide/archimate/archimate-4.0-modeling-guide/aspects.svg
  - assets/diagrams/guide/archimate/archimate-4.0-modeling-guide/relationships.svg
  - assets/diagrams/guide/archimate/archimate-4.0-modeling-guide/nordfreight-layered-view.svg
tags: [linked-archi, archimate, archimate-4, archimate4, archimate4-metamodel, hexagonion, enterprise-architecture, modeling-guide, tutorial]
mainEntity: "https://meta.linked.archi/archimate4/onto#"
about:
  - "https://meta.linked.archi/archimate4/onto#"
  - "https://meta.linked.archi/core#"
  - "https://publications.opengroup.org/standards/archimate"
  - "https://pubs.opengroup.org/architecture/archimate4-doc/"
  - "ArchiMate 4"
---

# ArchiMate 4.0 Primer & Modelling Guide — Enterprise Architecture with Linked.Archi

<p style="text-align:center; font-size:1.3em; font-weight:600; letter-spacing:0.05em;"><span style="color:#5f6368;">Tailor</span> · <span style="color:#4a7c6f;">Model</span> · <span style="color:#3a8a7a;">Validate</span> · <span style="color:#2a9885;">Derive</span> · <span style="color:#1a9e8b;">Present</span> · <span style="color:#00897b;">Link</span></p>

![ArchiMate 4 Hexagonion — as a linked-data ontology for enterprise architecture modelling](../../assets/diagrams/guide/archimate/archimate-4.0-modeling-guide/archimate-4-hexagonion-graph-notations.svg)

Moving to ArchiMate 4.0 means rethinking layer-based models as domain-based ones, and diagram-only tools give you no way to query that structure, validate it against governance rules, or trace impact across domains. Linked.Archi treats ArchiMate 4.0 as a queryable knowledge graph, so the merged Common-Domain elements and the new domain organization become something you can validate, derive facts from, and query directly.

This guide introduces ArchiMate 4.0 (the "Hexagonion") as formalized in Linked.Archi, and walks through everything the language and its semantic assets let you do: **read** a model, **author** one, **validate** it, **derive** new facts from it, **present** it to different audiences, **tailor** it to your organization, and **link** it to other notations.

It is both *breadth-complete* and self-contained: every capability is demonstrated here with enough depth to be actionable, including the full reference patterns, the derivation mechanics, and the validation pipeline.

---

## Orientation

### What ArchiMate 4.0 is

ArchiMate is an open and independent enterprise architecture modelling language published by [The Open Group](https://www.opengroup.org/archimate-forum). Version 4.0 — nicknamed the "Hexagonion" — introduces a fundamental restructuring from the layer-based model of 3.x to a **domain-based** organization.

Key changes from 3.x:

- **Layers → Domains** — Business, Application, Technology layers replaced by Common, Business, Application, Technology, Strategy, Motivation, and Implementation & Migration domains
- **Merged behaviour elements** — per-layer duplicates (BusinessProcess, ApplicationProcess, TechnologyProcess) merged into single cross-domain elements (Process, Function, Event, Service)
- **Common Domain** — new domain for generic, domain-independent concepts (Role, Collaboration, Path, Grouping, Location)
- **Physical elements in the Technology Domain** — the physical elements, an extension of the 3.x Technology Layer, are part of the Technology Domain (Equipment, Facility, Distribution Network, Material)
- **Removed elements** — Interaction, Contract, Representation, Gap, ImplementationEvent, Constraint removed

> ArchiMate 4.0 specification: [https://pubs.opengroup.org/architecture/archimate4-doc/](https://pubs.opengroup.org/architecture/archimate4-doc/)

### What Linked.Archi adds

In Linked.Archi, ArchiMate 4.0 is not a diagramming convention — it is a **formally defined modelling language whose definition is a queryable knowledge graph**. The language is published as a set of W3C-standard semantic assets, tied together by a single *manifest*. Each W3C standard plays one role, with no overlap:

- **OWL** defines what the concepts *mean* — the element and relationship vocabulary and its hierarchy.
- **SHACL** defines what a conforming model *must satisfy* — closed-world validation rules.
- **SKOS** defines how concepts are *classified and navigated* — the taxonomies behind palettes, filters, and views.
- **SPARQL** is how you *query and traverse* the model.

This is what turns "boxes and arrows" into something a machine can validate, reason over, and generate documents from.

### The manifest is your map

A Linked.Archi metamodel (`arch:Metamodel`) is a **manifest** — a single resource that aggregates all the assets making up the language. The ArchiMate 4.0 manifest lives at `https://meta.linked.archi/archimate4/metamodel#` and ties together the resources below. Keep this picture in mind; every section of this guide "lights up" one node of it.

![ArchiMate 4 Metamodel Manifest Map](../../assets/diagrams/guide/archimate/archimate-4.0-modeling-guide/manifest-map.svg)
*The manifest aggregates all semantic assets making up the language definition.*
<small>[Browse the live manifest ▶](https://meta.linked.archi/archimate4/metamodel/){:target="_blank"}</small>

```turtle
am4mm:ArchiMate4
    a                              arch:Metamodel ;
    arch:modelConcepts             <https://meta.linked.archi/archimate4/onto#> ;
    arch:crossLanguageMappings     <https://meta.linked.archi/crossmappings/archimate3-archimate4#> , … ;
    arch:conceptClassification     <https://meta.linked.archi/archimate4/tax#> ;
    arch:paletteGrouping           am4tax:PaletteGrouping ;
    arch:diagramGroupOrder         am4tax:DiagramGroupOrder ;
    arch:formalRules               <https://meta.linked.archi/archimate4/shapes#> ,
                                   <https://meta.linked.archi/archimate4/element-shapes#> ,
                                   <https://meta.linked.archi/archimate4/principle-shapes#> ;
    arch:derivationRules           <https://meta.linked.archi/archimate4/derivation#> ;
    arch:architectureViewpoints    <https://meta.linked.archi/archimate4/viewpoints#> ;
    arch:viewpointLibrary          am4vp:ViewpointCatalog ;
    arch:hasDeliverableTemplate    am4dt:ArchitectureDefinitionDocument ,
                                   am4dt:ArchitectureRequirementsSpec ,
                                   am4dt:ArchitecturePrinciplesDocument ;
    arch:referenceData             am4rd:ArchiMateReferenceData ;
    arch:referenceModels           am4rm:ArchiMateReferenceModels ;
    arch:presentationContextScheme am4pc:ArchiMatePresentationContexts ;
    arch:notationSet               am4not:ArchiMate40StandardNotation .
```

### File structure

| File | Purpose |
|---|---|
| [`archimate4-metamodel.ttl`](https://meta.linked.archi/archimate4/metamodel){:target="_blank"} | Metamodel manifest aggregating all constituent resources |
| [`archimate4-onto.ttl`](https://meta.linked.archi/archimate4/onto){:target="_blank"} | Element classes, abstract hierarchy, and 11 relationship types (three-declaration pattern) |
| [`archimate4-tax.ttl`](https://meta.linked.archi/archimate4/tax){:target="_blank"} | SKOS taxonomy classifying elements by domain and aspect |
| [`archimate4-element-shapes.ttl`](https://meta.linked.archi/archimate4/element-shapes){:target="_blank"} | SHACL shapes for structural integrity: names, self-loops and cycles, junctions, attributes |
| [`archimate4-relationship-shapes.ttl`](https://meta.linked.archi/archimate4/shapes){:target="_blank"} | SHACL shapes for valid source/target pairs (relationship validity matrix) |
| [`archimate4-relationship-tables.ttl`](https://meta.linked.archi/archimate4/relationship-tables){:target="_blank"} | The same relationship tables as lookups; the derivation rules read them |
| [`archimate4-principle-shapes.ttl`](https://meta.linked.archi/archimate4/principle-shapes){:target="_blank"} | SHACL shapes for architecture governance principles |
| [`archimate4-viewpoint-shapes.ttl`](https://meta.linked.archi/archimate4/viewpoint-shapes){:target="_blank"} | Viewpoint conformance: imports the rules from `core-shapes`, which states them once for every language |
| [`archimate4-viewpoints.ttl`](https://meta.linked.archi/archimate4/viewpoints){:target="_blank"} | The 25 example viewpoints of Appendix C — elements, stakeholders, concerns, purposes and scope |
| [`archimate4-derivation-rules.ttl`](https://meta.linked.archi/archimate4/derivation){:target="_blank"} | The derivation rules of Appendix B (DR1–DR8, PDR1–PDR12) as SHACL SPARQL rules, with PROV-O provenance |
| [`archimate4-deliverable-templates.ttl`](https://meta.linked.archi/archimate4/deliverable-templates){:target="_blank"} | Document templates (ADD, ARS, APD) |
| [`archimate4-reference-data.ttl`](https://meta.linked.archi/archimate4/reference-data){:target="_blank"} | Reference data (access types, etc.) |
| [`archimate4-reference-models.ttl`](https://meta.linked.archi/archimate4/reference-models){:target="_blank"} | Architecture patterns |
| [`archimate4-presentation-contexts.ttl`](https://meta.linked.archi/archimate4/presentation-contexts){:target="_blank"} | Stakeholder-specific rendering themes |
| [`archimate4-notation.ttl`](https://meta.linked.archi/archimate4/notation){:target="_blank"} | Visual notation set |
| `icons/` | SVG icons for all element types |

The type-level mappings onto ArchiMate — from TOGAF, UAF, BPMN, LeanIX, Backstage and TIME, and from 3.2 to
4.0 — are in the repository's `crossmappings/` folder, one document per pair of languages. The manifest's
`arch:crossLanguageMappings` lists all seven; see
[Authoring Cross-Language Mappings](../authoring-crossmappings.md).

### Prerequisites

To author and validate a model, load the assets in this order (foundation first):

```
core/core-onto.ttl                                       # shared foundation (arch:*)
modelingLanguages/archimate/4.0/archimate4-onto.ttl      # elements + relationships
modelingLanguages/archimate/4.0/archimate4-tax.ttl       # SKOS taxonomy
modelingLanguages/archimate/4.0/archimate4-element-shapes.ttl
modelingLanguages/archimate/4.0/archimate4-relationship-shapes.ttl
modelingLanguages/archimate/4.0/archimate4-viewpoints.ttl
modelingLanguages/archimate/4.0/archimate4-notation.ttl
modelingLanguages/archimate/4.0/archimate4-metamodel.ttl # the manifest (entry point)
```

Throughout, these prefixes are assumed:

```turtle
@prefix owl:     <http://www.w3.org/2002/07/owl#> .
@prefix rdf:     <http://www.w3.org/1999/02/22-rdf-syntax-ns#> .
@prefix rdfs:    <http://www.w3.org/2000/01/rdf-schema#> .
@prefix xsd:     <http://www.w3.org/2001/XMLSchema#> .
@prefix skos:    <http://www.w3.org/2004/02/skos/core#> .
@prefix sh:      <http://www.w3.org/ns/shacl#> .
@prefix prov:    <http://www.w3.org/ns/prov#> .
@prefix dcterms: <http://purl.org/dc/terms/> .
@prefix arch:    <https://meta.linked.archi/core#> .
@prefix am4:     <https://meta.linked.archi/archimate4/onto#> .
@prefix am4vp:   <https://meta.linked.archi/archimate4/viewpoints#> .
@prefix am4rd:   <https://meta.linked.archi/archimate4/reference-data#> .
```

---

## Part 1 — The Language

ArchiMate 4.0 classifies every element along **two orthogonal dimensions**: by *aspect* (what kind of thing it is) and by *domain* (where it belongs). In Linked.Archi both dimensions are real, queryable structures, not just prose — they are the `tax` SKOS concept scheme.

### By Aspect (what kind of thing)

![ArchiMate 4 Elements by Aspect](../../assets/diagrams/guide/archimate/archimate-4.0-modeling-guide/aspects.svg)
*The aspect hierarchy — see the full [ArchiMate 4 Taxonomy](https://meta.linked.archi/archimate4/tax){:target="_blank"} for all elements under each aspect.*


![ArchiMate 4 Aspect Dimensions](../../assets/diagrams/guide/archimate/archimate-4.0-modeling-guide/aspect-dimensions.svg)
*The six aspect dimensions of ArchiMate 4.*

- **Behaviour** — dynamic aspects (what happens)
    - Internal Behaviour
        - *[Process](https://meta.linked.archi/archimate4/onto#Process){:target="_blank"}*, *[Function](https://meta.linked.archi/archimate4/onto#Function){:target="_blank"}*
    - *[Service](https://meta.linked.archi/archimate4/onto#Service){:target="_blank"}*
    - *[Event](https://meta.linked.archi/archimate4/onto#Event){:target="_blank"}*
    - Strategy Behaviour
        - *[Capability](https://meta.linked.archi/archimate4/onto#Capability){:target="_blank"}*, *[Value Stream](https://meta.linked.archi/archimate4/onto#ValueStream){:target="_blank"}*, *[Course of Action](https://meta.linked.archi/archimate4/onto#CourseOfAction){:target="_blank"}*
    - *[Work Package](https://meta.linked.archi/archimate4/onto#WorkPackage){:target="_blank"}*
- **Structure** — entities that exist
    - *[Resource](https://meta.linked.archi/archimate4/onto#Resource){:target="_blank"}*
    - Active Structure
        - Internal Active Structure
            - *[Role](https://meta.linked.archi/archimate4/onto#Role){:target="_blank"}*, *[Collaboration](https://meta.linked.archi/archimate4/onto#Collaboration){:target="_blank"}*, *[Business Actor](https://meta.linked.archi/archimate4/onto#BusinessActor){:target="_blank"}*, *[Application Component](https://meta.linked.archi/archimate4/onto#ApplicationComponent){:target="_blank"}*, *[Node](https://meta.linked.archi/archimate4/onto#Node){:target="_blank"}*, *[Device](https://meta.linked.archi/archimate4/onto#Device){:target="_blank"}*, *[System Software](https://meta.linked.archi/archimate4/onto#SystemSoftware){:target="_blank"}*, *[Equipment](https://meta.linked.archi/archimate4/onto#Equipment){:target="_blank"}*, *[Facility](https://meta.linked.archi/archimate4/onto#Facility){:target="_blank"}*
        - External Active Structure
            - *[Business Interface](https://meta.linked.archi/archimate4/onto#BusinessInterface){:target="_blank"}*, *[Application Interface](https://meta.linked.archi/archimate4/onto#ApplicationInterface){:target="_blank"}*, *[Technology Interface](https://meta.linked.archi/archimate4/onto#TechnologyInterface){:target="_blank"}*
        - *[Path](https://meta.linked.archi/archimate4/onto#Path){:target="_blank"}*, *[Communication Network](https://meta.linked.archi/archimate4/onto#CommunicationNetwork){:target="_blank"}*, *[Distribution Network](https://meta.linked.archi/archimate4/onto#DistributionNetwork){:target="_blank"}*
    - Passive Structure
        - *[Business Object](https://meta.linked.archi/archimate4/onto#BusinessObject){:target="_blank"}*, *[Data Object](https://meta.linked.archi/archimate4/onto#DataObject){:target="_blank"}*, *[Artifact](https://meta.linked.archi/archimate4/onto#Artifact){:target="_blank"}*, *[Material](https://meta.linked.archi/archimate4/onto#Material){:target="_blank"}*, *[Deliverable](https://meta.linked.archi/archimate4/onto#Deliverable){:target="_blank"}*
- **Motivation** — context and reasons behind the architecture
    - *[Stakeholder](https://meta.linked.archi/archimate4/onto#Stakeholder){:target="_blank"}*, *[Driver](https://meta.linked.archi/archimate4/onto#Driver){:target="_blank"}*, *[Assessment](https://meta.linked.archi/archimate4/onto#Assessment){:target="_blank"}*, *[Goal](https://meta.linked.archi/archimate4/onto#Goal){:target="_blank"}*, *[Outcome](https://meta.linked.archi/archimate4/onto#Outcome){:target="_blank"}*, *[Principle](https://meta.linked.archi/archimate4/onto#Principle){:target="_blank"}*, *[Requirement](https://meta.linked.archi/archimate4/onto#Requirement){:target="_blank"}*, *[Meaning](https://meta.linked.archi/archimate4/onto#Meaning){:target="_blank"}*, *[Value](https://meta.linked.archi/archimate4/onto#Value){:target="_blank"}*
- **Composite** — elements combining multiple aspects or domains
    - *[Product](https://meta.linked.archi/archimate4/onto#Product){:target="_blank"}*, *[Grouping](https://meta.linked.archi/archimate4/onto#Grouping){:target="_blank"}*, *[Location](https://meta.linked.archi/archimate4/onto#Location){:target="_blank"}*, *[Plateau](https://meta.linked.archi/archimate4/onto#Plateau){:target="_blank"}*

### By Domain (where it belongs)

![ArchiMate 4 Elements by Domain](../../assets/diagrams/guide/archimate/archimate-4.0-modeling-guide/domains.svg)
*Seven architecture domains replace the traditional layer model — see the full [ArchiMate 4 Taxonomy](https://meta.linked.archi/archimate4/tax){:target="_blank"} for all elements under each domain.*

| Domain | Scope | Key elements |
| --- | --- | --- |
| [**Common**](https://meta.linked.archi/archimate4/tax#CommonDomain){:target="_blank"} | Domain-independent | [Process](https://meta.linked.archi/archimate4/onto#Process){:target="_blank"}, [Function](https://meta.linked.archi/archimate4/onto#Function){:target="_blank"}, [Event](https://meta.linked.archi/archimate4/onto#Event){:target="_blank"}, [Service](https://meta.linked.archi/archimate4/onto#Service){:target="_blank"}, [Role](https://meta.linked.archi/archimate4/onto#Role){:target="_blank"}, [Collaboration](https://meta.linked.archi/archimate4/onto#Collaboration){:target="_blank"}, [Path](https://meta.linked.archi/archimate4/onto#Path){:target="_blank"}, [Grouping](https://meta.linked.archi/archimate4/onto#Grouping){:target="_blank"}, [Location](https://meta.linked.archi/archimate4/onto#Location){:target="_blank"} |
| [**Business**](https://meta.linked.archi/archimate4/tax#BusinessDomain){:target="_blank"} | Business-specific | [Business Actor](https://meta.linked.archi/archimate4/onto#BusinessActor){:target="_blank"}, [Business Interface](https://meta.linked.archi/archimate4/onto#BusinessInterface){:target="_blank"}, [Business Object](https://meta.linked.archi/archimate4/onto#BusinessObject){:target="_blank"}, [Product](https://meta.linked.archi/archimate4/onto#Product){:target="_blank"} |
| [**Application**](https://meta.linked.archi/archimate4/tax#ApplicationDomain){:target="_blank"} | Software systems | [Application Component](https://meta.linked.archi/archimate4/onto#ApplicationComponent){:target="_blank"}, [Application Interface](https://meta.linked.archi/archimate4/onto#ApplicationInterface){:target="_blank"}, [Data Object](https://meta.linked.archi/archimate4/onto#DataObject){:target="_blank"} |
| [**Technology**](https://meta.linked.archi/archimate4/tax#TechnologyDomain){:target="_blank"} | Infrastructure & physical | [Node](https://meta.linked.archi/archimate4/onto#Node){:target="_blank"}, [Device](https://meta.linked.archi/archimate4/onto#Device){:target="_blank"}, [System Software](https://meta.linked.archi/archimate4/onto#SystemSoftware){:target="_blank"}, [Technology Interface](https://meta.linked.archi/archimate4/onto#TechnologyInterface){:target="_blank"}, [Communication Network](https://meta.linked.archi/archimate4/onto#CommunicationNetwork){:target="_blank"}, [Distribution Network](https://meta.linked.archi/archimate4/onto#DistributionNetwork){:target="_blank"}, [Equipment](https://meta.linked.archi/archimate4/onto#Equipment){:target="_blank"}, [Facility](https://meta.linked.archi/archimate4/onto#Facility){:target="_blank"}, [Artifact](https://meta.linked.archi/archimate4/onto#Artifact){:target="_blank"}, [Material](https://meta.linked.archi/archimate4/onto#Material){:target="_blank"} |
| [**Strategy**](https://meta.linked.archi/archimate4/tax#StrategyDomain){:target="_blank"} | Strategic planning | [Resource](https://meta.linked.archi/archimate4/onto#Resource){:target="_blank"}, [Capability](https://meta.linked.archi/archimate4/onto#Capability){:target="_blank"}, [Value Stream](https://meta.linked.archi/archimate4/onto#ValueStream){:target="_blank"}, [Course of Action](https://meta.linked.archi/archimate4/onto#CourseOfAction){:target="_blank"} |
| [**Motivation**](https://meta.linked.archi/archimate4/tax#MotivationDomain){:target="_blank"} | Why architecture exists | [Stakeholder](https://meta.linked.archi/archimate4/onto#Stakeholder){:target="_blank"}, [Driver](https://meta.linked.archi/archimate4/onto#Driver){:target="_blank"}, [Assessment](https://meta.linked.archi/archimate4/onto#Assessment){:target="_blank"}, [Goal](https://meta.linked.archi/archimate4/onto#Goal){:target="_blank"}, [Outcome](https://meta.linked.archi/archimate4/onto#Outcome){:target="_blank"}, [Principle](https://meta.linked.archi/archimate4/onto#Principle){:target="_blank"}, [Requirement](https://meta.linked.archi/archimate4/onto#Requirement){:target="_blank"}, [Meaning](https://meta.linked.archi/archimate4/onto#Meaning){:target="_blank"}, [Value](https://meta.linked.archi/archimate4/onto#Value){:target="_blank"} |
| [**Implementation & Migration**](https://meta.linked.archi/archimate4/tax#ImplementationAndMigrationDomain){:target="_blank"} | Change management | [Work Package](https://meta.linked.archi/archimate4/onto#WorkPackage){:target="_blank"}, [Deliverable](https://meta.linked.archi/archimate4/onto#Deliverable){:target="_blank"}, [Plateau](https://meta.linked.archi/archimate4/onto#Plateau){:target="_blank"} |

**The bridge — these dimensions are an asset.** Both dimensions are published as one SKOS concept scheme (`tax`). Each element is classified twice — once under a domain, once under an aspect — so a single SPARQL query can ask "every Behaviour element" *or* "every Common-Domain element" without enumerating types by hand. Each dimension is a concept — Domain and Aspect — its groups narrower than it; the order of the groups is kept apart, in an ISO 25964 thesaurus array that `iso-thes:superOrdinate` attaches to the dimension:

```turtle
@prefix am4tax:   <https://meta.linked.archi/archimate4/tax#> .
@prefix iso-thes: <http://purl.org/iso25964/skos-thes#> .

<https://meta.linked.archi/archimate4/tax#> a skos:ConceptScheme ;
    skos:hasTopConcept am4tax:Domain , am4tax:Aspect , am4tax:Relationship , am4tax:Junction .

# The domains, in order:
am4tax:DomainOrder a skos:OrderedCollection , iso-thes:ThesaurusArray ;
    iso-thes:superOrdinate am4tax:Domain ;
    skos:memberList ( am4tax:CommonDomain am4tax:BusinessDomain am4tax:ApplicationDomain
                      am4tax:TechnologyDomain am4tax:StrategyDomain am4tax:MotivationDomain
                      am4tax:ImplementationAndMigrationDomain ) .

# A domain lists the element types that are part of it (and names their abstract class):
am4tax:CommonDomain a skos:Concept ;
    skos:broader  am4tax:Domain ;
    iso-thes:broaderGeneric am4tax:Domain ;
    rdfs:seeAlso  am4:CommonDomainElement ;
    skos:narrower am4:Role , am4:Collaboration , am4:Path ,
                  am4:Service , am4:Process , am4:Function , am4:Event ,
                  am4:Grouping , am4:Location ;
    iso-thes:narrowerPartitive am4:Role , am4:Collaboration , … .

# … and so does an aspect — so "Process" is classified on BOTH axes:
am4tax:InternalBehavior a skos:Concept ;
    skos:broader  am4tax:BehaviorAspect ;
    iso-thes:broaderGeneric am4tax:BehaviorAspect ;
    skos:narrower am4:Process , am4:Function ;
    iso-thes:narrowerPartitive am4:Process , am4:Function .
```

Each link also carries its ISO 25964 type next to the SKOS one ([DD-37](../design-decisions.md#dd-37-each-hierarchical-link-carries-its-iso-25964-type-an-element-type-is-part-of-its-domain-and-its-aspect)): a domain is a kind of Domain and an aspect a kind of Aspect (`iso-thes:broaderGeneric`), and an element type is part of its domain and of its aspect (`iso-thes:narrowerPartitive`). What kind of element it is, the OWL class says.


Note the `rdfs:seeAlso` bridge: the SKOS concept and the OWL class are kept as separate resources (Linked.Archi never *puns* an IRI as both). The class carries logical semantics for reasoners and shapes; the concept carries navigation for palettes and filters.

**The palette and the diagram — two orders.** The taxonomy also says how a tool presents the dimensions, and the manifest points to both lists. A palette groups element types by the dimensions of [`am4tax:PaletteGrouping`](https://meta.linked.archi/archimate4/tax#PaletteGrouping){:target="_blank"} (`arch:paletteGrouping`): a section for each domain, in the order of `am4tax:DomainOrder`, its element types in the order of their aspects, `am4tax:AspectOrder` — but for the Common Domain, which gives its own order, [`am4tax:CommonDomainOrder`](https://meta.linked.archi/archimate4/tax#CommonDomainOrder){:target="_blank"}: process, function, service, event, role, collaboration, path, grouping, location. Junctions belong to no domain or aspect: the taxonomy classifies them under [`am4tax:Junction`](https://meta.linked.archi/archimate4/tax#Junction){:target="_blank"}, a top concept of their own, and a palette gives them a section after the domains. A diagram laid out in bands follows [`am4tax:DiagramGroupOrder`](https://meta.linked.archi/archimate4/tax#DiagramGroupOrder){:target="_blank"} (`arch:diagramGroupOrder`): motivation and strategy at the top, then business, application, technology, and implementation and migration. The Common Domain is not listed there — its elements are used in every domain, so each is placed with the elements it is related to:

```turtle
am4tax:PaletteGrouping a skos:OrderedCollection ;
    skos:memberList ( am4tax:Domain am4tax:Aspect ) .

am4tax:DiagramGroupOrder a skos:OrderedCollection ;
    skos:memberList ( am4tax:MotivationDomain am4tax:StrategyDomain am4tax:BusinessDomain
                      am4tax:ApplicationDomain am4tax:TechnologyDomain
                      am4tax:ImplementationAndMigrationDomain ) .
```

### Elements by Domain — Visual Notation

Below, each domain's concrete elements are shown with their notation. Under each table is one representative OWL declaration so you can see the shape of an element class.

#### Common Domain

| Element | Notation | Aspect | IRI |
|---------|:-:|--------|-----|
| Process | ![Process](https://meta.linked.archi/archimate4/icons/process.svg) | [Internal Behaviour](https://meta.linked.archi/archimate4/tax#InternalBehavior){:target="_blank"} | [`am4:Process`](https://meta.linked.archi/archimate4/onto#Process){:target="_blank"} |
| Function | ![Function](https://meta.linked.archi/archimate4/icons/function.svg) | [Internal Behaviour](https://meta.linked.archi/archimate4/tax#InternalBehavior){:target="_blank"} | [`am4:Function`](https://meta.linked.archi/archimate4/onto#Function){:target="_blank"} |
| Event | ![Event](https://meta.linked.archi/archimate4/icons/event.svg) | [Event](https://meta.linked.archi/archimate4/tax#EventAspect){:target="_blank"} | [`am4:Event`](https://meta.linked.archi/archimate4/onto#Event){:target="_blank"} |
| Service | ![Service](https://meta.linked.archi/archimate4/icons/service.svg) | [External Behaviour](https://meta.linked.archi/archimate4/tax#ExternalBehavior){:target="_blank"} | [`am4:Service`](https://meta.linked.archi/archimate4/onto#Service){:target="_blank"} |
| Role | ![Role](https://meta.linked.archi/archimate4/icons/role.svg) | [Internal Active Structure](https://meta.linked.archi/archimate4/tax#InternalActiveStructure){:target="_blank"} | [`am4:Role`](https://meta.linked.archi/archimate4/onto#Role){:target="_blank"} |
| Collaboration | ![Collaboration](https://meta.linked.archi/archimate4/icons/collaboration.svg) | [Internal Active Structure](https://meta.linked.archi/archimate4/tax#InternalActiveStructure){:target="_blank"} | [`am4:Collaboration`](https://meta.linked.archi/archimate4/onto#Collaboration){:target="_blank"} |
| Path | ![Path](https://meta.linked.archi/archimate4/icons/path.svg) | [Active Structure](https://meta.linked.archi/archimate4/tax#ActiveStructureAspect){:target="_blank"} | [`am4:Path`](https://meta.linked.archi/archimate4/onto#Path){:target="_blank"} |
| Grouping | ![Grouping](https://meta.linked.archi/archimate4/icons/grouping.svg) | [Composite](https://meta.linked.archi/archimate4/tax#CompositeAspect){:target="_blank"} | [`am4:Grouping`](https://meta.linked.archi/archimate4/onto#Grouping){:target="_blank"} |
| Location | ![Location](https://meta.linked.archi/archimate4/icons/location.svg) | [Composite](https://meta.linked.archi/archimate4/tax#CompositeAspect){:target="_blank"} | [`am4:Location`](https://meta.linked.archi/archimate4/onto#Location){:target="_blank"} |

```turtle
am4:Process a owl:Class ;
    rdfs:subClassOf am4:InternalBehaviorElement , am4:CommonDomainElement ;
    skos:prefLabel  "Process"@en ;
    skos:altLabel   "Business Process"@en , "Application Process"@en , "Workflow"@en ;
    skos:definition "A process represents a sequence of behaviors that achieves a specific result."@en .
```

> **The 4.0 headline.** `am4:Process`, `am4:Function`, `am4:Event`, and `am4:Service` are single Common-Domain classes — the merge of the per-layer duplicates from 3.x. A process in the business and a process in the application use the *same* class, distinguished (if you wish) by what they are assigned to and what they serve, not by their type.

#### Business Domain

| Element | Notation | Aspect | IRI |
|---------|:-:|--------|-----|
| Business Actor | ![Business Actor](https://meta.linked.archi/archimate4/icons/business-actor.svg) | [Internal Active Structure](https://meta.linked.archi/archimate4/tax#InternalActiveStructure){:target="_blank"} | [`am4:BusinessActor`](https://meta.linked.archi/archimate4/onto#BusinessActor){:target="_blank"} |
| Business Interface | ![Business Interface](https://meta.linked.archi/archimate4/icons/business-interface.svg) | [External Active Structure](https://meta.linked.archi/archimate4/tax#ExternalActiveStructure){:target="_blank"} | [`am4:BusinessInterface`](https://meta.linked.archi/archimate4/onto#BusinessInterface){:target="_blank"} |
| Business Object | ![Business Object](https://meta.linked.archi/archimate4/icons/business-object.svg) | [Passive Structure](https://meta.linked.archi/archimate4/tax#PassiveStructureAspect){:target="_blank"} | [`am4:BusinessObject`](https://meta.linked.archi/archimate4/onto#BusinessObject){:target="_blank"} |
| Product | ![Product](https://meta.linked.archi/archimate4/icons/product.svg) | [Composite](https://meta.linked.archi/archimate4/tax#CompositeAspect){:target="_blank"} | [`am4:Product`](https://meta.linked.archi/archimate4/onto#Product){:target="_blank"} |

```turtle
am4:BusinessObject a owl:Class ;
    rdfs:subClassOf am4:BusinessDomainElement , am4:PassiveStructureElement ;
    arch:isAbstractClass false ;
    skos:prefLabel "Business Object"@en .
```

#### Application Domain

| Element | Notation | Aspect | IRI |
|---------|:-:|--------|-----|
| Application Component | ![Application Component](https://meta.linked.archi/archimate4/icons/application-component.svg) | [Internal Active Structure](https://meta.linked.archi/archimate4/tax#InternalActiveStructure){:target="_blank"} | [`am4:ApplicationComponent`](https://meta.linked.archi/archimate4/onto#ApplicationComponent){:target="_blank"} |
| Application Interface | ![Application Interface](https://meta.linked.archi/archimate4/icons/application-interface.svg) | [External Active Structure](https://meta.linked.archi/archimate4/tax#ExternalActiveStructure){:target="_blank"} | [`am4:ApplicationInterface`](https://meta.linked.archi/archimate4/onto#ApplicationInterface){:target="_blank"} |
| Data Object | ![Data Object](https://meta.linked.archi/archimate4/icons/data-object.svg) | [Passive Structure](https://meta.linked.archi/archimate4/tax#PassiveStructureAspect){:target="_blank"} | [`am4:DataObject`](https://meta.linked.archi/archimate4/onto#DataObject){:target="_blank"} |

```turtle
am4:ApplicationComponent a owl:Class ;
    rdfs:subClassOf am4:ApplicationDomainElement , am4:InternalActiveStructureElement ;
    arch:isAbstractClass false ;
    skos:prefLabel "Application Component"@en .
```

#### Technology Domain

| Element | Notation | Aspect | IRI |
|---------|:-:|--------|-----|
| Node | ![Node](https://meta.linked.archi/archimate4/icons/node.svg) | [Internal Active Structure](https://meta.linked.archi/archimate4/tax#InternalActiveStructure){:target="_blank"} | [`am4:Node`](https://meta.linked.archi/archimate4/onto#Node){:target="_blank"} |
| Device | ![Device](https://meta.linked.archi/archimate4/icons/device.svg) | [Internal Active Structure](https://meta.linked.archi/archimate4/tax#InternalActiveStructure){:target="_blank"} | [`am4:Device`](https://meta.linked.archi/archimate4/onto#Device){:target="_blank"} |
| System Software | ![System Software](https://meta.linked.archi/archimate4/icons/system-software.svg) | [Internal Active Structure](https://meta.linked.archi/archimate4/tax#InternalActiveStructure){:target="_blank"} | [`am4:SystemSoftware`](https://meta.linked.archi/archimate4/onto#SystemSoftware){:target="_blank"} |
| Technology Interface | ![Technology Interface](https://meta.linked.archi/archimate4/icons/technology-interface.svg) | [External Active Structure](https://meta.linked.archi/archimate4/tax#ExternalActiveStructure){:target="_blank"} | [`am4:TechnologyInterface`](https://meta.linked.archi/archimate4/onto#TechnologyInterface){:target="_blank"} |
| Communication Network | ![Communication Network](https://meta.linked.archi/archimate4/icons/communication-network.svg) | [Active Structure](https://meta.linked.archi/archimate4/tax#ActiveStructureAspect){:target="_blank"} | [`am4:CommunicationNetwork`](https://meta.linked.archi/archimate4/onto#CommunicationNetwork){:target="_blank"} |
| Distribution Network | ![Distribution Network](https://meta.linked.archi/archimate4/icons/distribution-network.svg) | [Active Structure](https://meta.linked.archi/archimate4/tax#ActiveStructureAspect){:target="_blank"} | [`am4:DistributionNetwork`](https://meta.linked.archi/archimate4/onto#DistributionNetwork){:target="_blank"} |
| Equipment | ![Equipment](https://meta.linked.archi/archimate4/icons/equipment.svg) | [Internal Active Structure](https://meta.linked.archi/archimate4/tax#InternalActiveStructure){:target="_blank"} | [`am4:Equipment`](https://meta.linked.archi/archimate4/onto#Equipment){:target="_blank"} |
| Facility | ![Facility](https://meta.linked.archi/archimate4/icons/facility.svg) | [Internal Active Structure](https://meta.linked.archi/archimate4/tax#InternalActiveStructure){:target="_blank"} | [`am4:Facility`](https://meta.linked.archi/archimate4/onto#Facility){:target="_blank"} |
| Artifact | ![Artifact](https://meta.linked.archi/archimate4/icons/artifact.svg) | [Passive Structure](https://meta.linked.archi/archimate4/tax#PassiveStructureAspect){:target="_blank"} | [`am4:Artifact`](https://meta.linked.archi/archimate4/onto#Artifact){:target="_blank"} |
| Material | ![Material](https://meta.linked.archi/archimate4/icons/material.svg) | [Passive Structure](https://meta.linked.archi/archimate4/tax#PassiveStructureAspect){:target="_blank"} | [`am4:Material`](https://meta.linked.archi/archimate4/onto#Material){:target="_blank"} |

```turtle
am4:Node a owl:Class ;
    rdfs:subClassOf am4:TechnologyDomainElement , am4:InternalActiveStructureElement ;
    arch:isAbstractClass false ;
    skos:prefLabel "Node"@en .
```

#### Strategy Domain

| Element | Notation | Aspect | IRI |
|---------|:-:|--------|-----|
| Capability | ![Capability](https://meta.linked.archi/archimate4/icons/capability.svg) | Strategy Behaviour | [`am4:Capability`](https://meta.linked.archi/archimate4/onto#Capability){:target="_blank"} |
| Resource | ![Resource](https://meta.linked.archi/archimate4/icons/resource.svg) | [Structure](https://meta.linked.archi/archimate4/tax#StructureAspect){:target="_blank"} | [`am4:Resource`](https://meta.linked.archi/archimate4/onto#Resource){:target="_blank"} |
| Value Stream | ![Value Stream](https://meta.linked.archi/archimate4/icons/value-stream.svg) | Strategy Behaviour | [`am4:ValueStream`](https://meta.linked.archi/archimate4/onto#ValueStream){:target="_blank"} |
| Course of Action | ![Course of Action](https://meta.linked.archi/archimate4/icons/course-of-action.svg) | Strategy Behaviour | [`am4:CourseOfAction`](https://meta.linked.archi/archimate4/onto#CourseOfAction){:target="_blank"} |

```turtle
am4:Capability a owl:Class ;
    rdfs:subClassOf am4:StrategyBehaviorElement ;   # itself a BehaviorElement and a StrategyElement
    skos:prefLabel  "Capability"@en .
```

#### Motivation Domain

| Element | Notation | Aspect | IRI |
|---------|:-:|--------|-----|
| Stakeholder | ![Stakeholder](https://meta.linked.archi/archimate4/icons/stakeholder.svg) | [Motivation](https://meta.linked.archi/archimate4/tax#MotivationAspect){:target="_blank"} | [`am4:Stakeholder`](https://meta.linked.archi/archimate4/onto#Stakeholder){:target="_blank"} |
| Driver | ![Driver](https://meta.linked.archi/archimate4/icons/driver.svg) | [Motivation](https://meta.linked.archi/archimate4/tax#MotivationAspect){:target="_blank"} | [`am4:Driver`](https://meta.linked.archi/archimate4/onto#Driver){:target="_blank"} |
| Assessment | ![Assessment](https://meta.linked.archi/archimate4/icons/assessment.svg) | [Motivation](https://meta.linked.archi/archimate4/tax#MotivationAspect){:target="_blank"} | [`am4:Assessment`](https://meta.linked.archi/archimate4/onto#Assessment){:target="_blank"} |
| Goal | ![Goal](https://meta.linked.archi/archimate4/icons/goal.svg) | [Motivation](https://meta.linked.archi/archimate4/tax#MotivationAspect){:target="_blank"} | [`am4:Goal`](https://meta.linked.archi/archimate4/onto#Goal){:target="_blank"} |
| Outcome | ![Outcome](https://meta.linked.archi/archimate4/icons/outcome.svg) | [Motivation](https://meta.linked.archi/archimate4/tax#MotivationAspect){:target="_blank"} | [`am4:Outcome`](https://meta.linked.archi/archimate4/onto#Outcome){:target="_blank"} |
| Principle | ![Principle](https://meta.linked.archi/archimate4/icons/principle.svg) | [Motivation](https://meta.linked.archi/archimate4/tax#MotivationAspect){:target="_blank"} | [`am4:Principle`](https://meta.linked.archi/archimate4/onto#Principle){:target="_blank"} |
| Requirement | ![Requirement](https://meta.linked.archi/archimate4/icons/requirement.svg) | [Motivation](https://meta.linked.archi/archimate4/tax#MotivationAspect){:target="_blank"} | [`am4:Requirement`](https://meta.linked.archi/archimate4/onto#Requirement){:target="_blank"} |
| Meaning | ![Meaning](https://meta.linked.archi/archimate4/icons/meaning.svg) | [Motivation](https://meta.linked.archi/archimate4/tax#MotivationAspect){:target="_blank"} | [`am4:Meaning`](https://meta.linked.archi/archimate4/onto#Meaning){:target="_blank"} |
| Value | ![Value](https://meta.linked.archi/archimate4/icons/value.svg) | [Motivation](https://meta.linked.archi/archimate4/tax#MotivationAspect){:target="_blank"} | [`am4:Value`](https://meta.linked.archi/archimate4/onto#Value){:target="_blank"} |

```turtle
am4:Requirement a owl:Class ;
    rdfs:subClassOf am4:MotivationElement ;
    skos:prefLabel  "Requirement"@en .
```

#### Implementation & Migration Domain

| Element | Notation | Aspect | IRI |
|---------|:-:|--------|-----|
| Work Package | ![Work Package](https://meta.linked.archi/archimate4/icons/work-package.svg) | [Behaviour](https://meta.linked.archi/archimate4/tax#BehaviorAspect){:target="_blank"} | [`am4:WorkPackage`](https://meta.linked.archi/archimate4/onto#WorkPackage){:target="_blank"} |
| Deliverable | ![Deliverable](https://meta.linked.archi/archimate4/icons/deliverable.svg) | [Passive Structure](https://meta.linked.archi/archimate4/tax#PassiveStructureAspect){:target="_blank"} | [`am4:Deliverable`](https://meta.linked.archi/archimate4/onto#Deliverable){:target="_blank"} |
| Plateau | ![Plateau](https://meta.linked.archi/archimate4/icons/plateau.svg) | [Composite](https://meta.linked.archi/archimate4/tax#CompositeAspect){:target="_blank"} | [`am4:Plateau`](https://meta.linked.archi/archimate4/onto#Plateau){:target="_blank"} |

```turtle
am4:WorkPackage a owl:Class ;
    rdfs:subClassOf am4:BehaviorElement , am4:ImplementationAndMigrationDomainElement ;
    skos:prefLabel  "Work Package"@en .
```

### Abstract vs Concrete Classes

The two hierarchies above are anchored by **abstract** classes — marked `arch:isAbstractClass true`. They are not instantiable (you never type an element as `am4:BehaviorElement`); they exist so that queries, shapes, and tool palettes can generalize. Because `rdfs:subClassOf` carries monotonic inference, *anything* typed as `am4:Process` is automatically an `am4:InternalBehaviorElement`, an `am4:BehaviorElement`, an `am4:CommonDomainElement`, and an `arch:Element` — without you asserting it.

| Abstract (by aspect) | Abstract (by domain) | Concrete examples |
|---|---|---|
| [`BehaviorElement`](https://meta.linked.archi/archimate4/onto#BehaviorElement){:target="_blank"} | [`CommonDomainElement`](https://meta.linked.archi/archimate4/onto#CommonDomainElement){:target="_blank"} | [Process](https://meta.linked.archi/archimate4/onto#Process){:target="_blank"}, [Function](https://meta.linked.archi/archimate4/onto#Function){:target="_blank"}, [Event](https://meta.linked.archi/archimate4/onto#Event){:target="_blank"}, [Service](https://meta.linked.archi/archimate4/onto#Service){:target="_blank"} |
| [`ActiveStructureElement`](https://meta.linked.archi/archimate4/onto#ActiveStructureElement){:target="_blank"} | [`BusinessDomainElement`](https://meta.linked.archi/archimate4/onto#BusinessDomainElement){:target="_blank"} | [Business Actor](https://meta.linked.archi/archimate4/onto#BusinessActor){:target="_blank"}, [Business Interface](https://meta.linked.archi/archimate4/onto#BusinessInterface){:target="_blank"} |
| [`InternalActiveStructureElement`](https://meta.linked.archi/archimate4/onto#InternalActiveStructureElement){:target="_blank"} | [`ApplicationDomainElement`](https://meta.linked.archi/archimate4/onto#ApplicationDomainElement){:target="_blank"} | [Application Component](https://meta.linked.archi/archimate4/onto#ApplicationComponent){:target="_blank"} |
| [`ExternalActiveStructureElement`](https://meta.linked.archi/archimate4/onto#ExternalActiveStructureElement){:target="_blank"} | [`TechnologyDomainElement`](https://meta.linked.archi/archimate4/onto#TechnologyDomainElement){:target="_blank"} | [Node](https://meta.linked.archi/archimate4/onto#Node){:target="_blank"}, [Device](https://meta.linked.archi/archimate4/onto#Device){:target="_blank"}, [System Software](https://meta.linked.archi/archimate4/onto#SystemSoftware){:target="_blank"} |
| [`PassiveStructureElement`](https://meta.linked.archi/archimate4/onto#PassiveStructureElement){:target="_blank"} | [`StrategyElement`](https://meta.linked.archi/archimate4/onto#StrategyElement){:target="_blank"} | [Resource](https://meta.linked.archi/archimate4/onto#Resource){:target="_blank"}, [Capability](https://meta.linked.archi/archimate4/onto#Capability){:target="_blank"}, [Value Stream](https://meta.linked.archi/archimate4/onto#ValueStream){:target="_blank"} |
| [`StrategyBehaviorElement`](https://meta.linked.archi/archimate4/onto#StrategyBehaviorElement){:target="_blank"} | | [Capability](https://meta.linked.archi/archimate4/onto#Capability){:target="_blank"}, [Value Stream](https://meta.linked.archi/archimate4/onto#ValueStream){:target="_blank"}, [Course of Action](https://meta.linked.archi/archimate4/onto#CourseOfAction){:target="_blank"} |
| [`MotivationElement`](https://meta.linked.archi/archimate4/onto#MotivationElement){:target="_blank"} | [`ImplementationAndMigrationDomainElement`](https://meta.linked.archi/archimate4/onto#ImplementationAndMigrationDomainElement){:target="_blank"} | [Work Package](https://meta.linked.archi/archimate4/onto#WorkPackage){:target="_blank"}, [Plateau](https://meta.linked.archi/archimate4/onto#Plateau){:target="_blank"} |
| [`CompositeElement`](https://meta.linked.archi/archimate4/onto#CompositeElement){:target="_blank"} | | [Grouping](https://meta.linked.archi/archimate4/onto#Grouping){:target="_blank"}, [Location](https://meta.linked.archi/archimate4/onto#Location){:target="_blank"} |

### Relationships (11 types)

![ArchiMate 4 Relationship Types](../../assets/diagrams/guide/archimate/archimate-4.0-modeling-guide/relationships.svg)
*Eleven relationship types organized by category.*

The categories are those of the specification's Chapter 5; Association is the weakest dependency relationship
(§5.2.4), not an "other" one. The taxonomy publishes them as the categories
of [Relationship](https://meta.linked.archi/archimate4/tax#Relationship){:target="_blank"}, each a kind of relationship,
in the specification's order,
[`am4tax:RelationshipOrder`](https://meta.linked.archi/archimate4/tax#RelationshipOrder){:target="_blank"} — the order a
palette groups the relationship types in — and with the order of strength the derivation rules apply — weakest first, realization, assignment, aggregation,
composition for structural relationships, and association, influence, access, serving for dependency ones — as
[`am4tax:StructuralStrength`](https://meta.linked.archi/archimate4/tax#StructuralStrength){:target="_blank"} and
[`am4tax:DependencyStrength`](https://meta.linked.archi/archimate4/tax#DependencyStrength){:target="_blank"}. A palette lists each category's relationships strongest first, the specification's order, from the arrays under the categories — [`am4tax:StructuralRelationshipOrder`](https://meta.linked.archi/archimate4/tax#StructuralRelationshipOrder){:target="_blank"}, `am4tax:DependencyRelationshipOrder` and `am4tax:DynamicRelationshipOrder`.

The taxonomy also gives the orders in which a modelling tool proposes relationships when you connect two elements,
and the manifest names them (`arch:relationshipProposalOrder`). A tool proposes first what the tables let you draw
directly, then what they permit only as the conclusion of a derivation, then association, the one to use where no
other fits; within each, a relationship takes the place the most specific order that lists it gives it.
[`am4tax:ProposalOrder`](https://meta.linked.archi/archimate4/tax#ProposalOrder){:target="_blank"} applies to every
pair, the strongest first: composition, aggregation, assignment, realization, serving, access, influence, triggering,
flow, specialization, and association last — the specification's order of the categories and of the relationships in
each. The others apply to kinds of element, named by the ontology's abstract classes: between two behaviour elements
triggering and flow come first, then composition and aggregation — one process triggers the next before it is made
of it; from a process or function to a service, realization; from internal active structure — an actor, a role, a
collaboration, an application component, a node, equipment, a facility — to a service, realization and then serving
and assignment, all of them derived there — the component realizes the service it provides through the behaviour
assigned to it, while an interface, which the tables let you assign to the service it exposes directly, keeps
assignment first; between strategy behaviour elements, realization and then serving — a capability realizes a course of action and serves a value stream; between two motivation elements,
realization and then influence; to a meaning or a value, association; and from a grouping, a location, a product or a
plateau, aggregation. Two name element types: composition between two capabilities, and aggregation from a
collaboration to the elements that work together in it. This is Linked.Archi's modelling guidance, not the
specification's.
What the metamodel draws is published with the relationship tables: the specification's metamodel figures, edge by
edge, as [`am4rt:drawsAssignment`](https://meta.linked.archi/archimate4/relationship-tables#drawsAssignment){:target="_blank"}
and its siblings beside the `permits…` lookups, each relationship citing the figures that draw it. Where a figure
relates abstract types, only the pairs beneath them that the tables permit directly count as drawn; a pair a figure
names itself counts as the figure has it — an interface serving an actor, which the tables give only as derived. What
the figures draw is what the specification illustrates; a tool may say so, and the order of proposal does not depend
on it.

| Category | Relationship | Meaning | IRI |
|----------|-------------|---------|-----|
| Structural | [**Composition**](https://meta.linked.archi/archimate4/onto#Composition){:target="_blank"} | Element consists of other elements (existence dependency) | [`am4:composedOf`](https://meta.linked.archi/archimate4/onto#composedOf){:target="_blank"} |
| Structural | [**Aggregation**](https://meta.linked.archi/archimate4/onto#Aggregation){:target="_blank"} | Element combines other elements | [`am4:aggregates`](https://meta.linked.archi/archimate4/onto#aggregates){:target="_blank"} |
| Structural | [**Assignment**](https://meta.linked.archi/archimate4/onto#Assignment){:target="_blank"} | Active structure performs behaviour — or is responsible for, stores or deploys passive structure ([below](#assignment-or-access)) | [`am4:assignedTo`](https://meta.linked.archi/archimate4/onto#assignedTo){:target="_blank"} |
| Structural | [**Realization**](https://meta.linked.archi/archimate4/onto#Realization){:target="_blank"} | Element plays a critical role in creation or operation of another | [`am4:realizes`](https://meta.linked.archi/archimate4/onto#realizes){:target="_blank"} |
| Dependency | [**Serving**](https://meta.linked.archi/archimate4/onto#Serving){:target="_blank"} | Element provides its functionality to another | [`am4:serves`](https://meta.linked.archi/archimate4/onto#serves){:target="_blank"} |
| Dependency | [**Access**](https://meta.linked.archi/archimate4/onto#Access){:target="_blank"} | Behaviour or active structure observes or acts upon passive structure | [`am4:accesses`](https://meta.linked.archi/archimate4/onto#accesses){:target="_blank"} |
| Dependency | [**Influence**](https://meta.linked.archi/archimate4/onto#Influence){:target="_blank"} | Element affects the implementation or achievement of a motivation element | [`am4:influences`](https://meta.linked.archi/archimate4/onto#influences){:target="_blank"} |
| Dependency | [**Association**](https://meta.linked.archi/archimate4/onto#Association){:target="_blank"} | Unspecified relationship, or one not represented by another type | [`am4:associatedWith`](https://meta.linked.archi/archimate4/onto#associatedWith){:target="_blank"} |
| Dynamic | [**Triggering**](https://meta.linked.archi/archimate4/onto#Triggering){:target="_blank"} | Temporal or causal relationship between elements | [`am4:triggers`](https://meta.linked.archi/archimate4/onto#triggers){:target="_blank"} |
| Dynamic | [**Flow**](https://meta.linked.archi/archimate4/onto#Flow){:target="_blank"} | Transfer from one element to another | [`am4:flowsTo`](https://meta.linked.archi/archimate4/onto#flowsTo){:target="_blank"} |
| Other | [**Specialization**](https://meta.linked.archi/archimate4/onto#Specialization){:target="_blank"} | Element is a particular kind of another element | [`am4:specializes`](https://meta.linked.archi/archimate4/onto#specializes){:target="_blank"} |

**Kinds of access and of association.** The kind of access is a subclass of `am4:Access`:
[`am4:ReadAccess`](https://meta.linked.archi/archimate4/onto#ReadAccess){:target="_blank"},
[`am4:WriteAccess`](https://meta.linked.archi/archimate4/onto#WriteAccess){:target="_blank"} and
[`am4:ReadWriteAccess`](https://meta.linked.archi/archimate4/onto#ReadWriteAccess){:target="_blank"}. A plain
`am4:Access` is unspecified. A directed association is an
[`am4:DirectedAssociation`](https://meta.linked.archi/archimate4/onto#DirectedAssociation){:target="_blank"}. Each
kind shares its class's predicate and is drawn as the specification draws it: an open arrowhead at the source for
read access, at the target for write access, at both ends for read-write access, and a half arrowhead at the target
for a directed association. `am4:accessType` is deprecated in favour of these classes
([DD-31](../design-decisions.md#dd-31-a-look-per-kind-is-a-class-a-look-per-audience-is-a-notation-set)).

```turtle
:qr-booking-shipment a am4:WriteAccess ;
    arch:source :BookingProcess ;
    arch:target :Shipment .
:BookingProcess am4:accesses :Shipment .   # the direct triple is the same for every kind
```

**Multiplicity.** Each end of a relationship may say how many instances are allowed there
([§5.6](https://pubs.opengroup.org/architecture/archimate4-doc/chap05.html#sec-Cardinalities){:target="_blank"}):
[`am4:sourceMultiplicity`](https://meta.linked.archi/archimate4/onto#sourceMultiplicity){:target="_blank"} and
[`am4:targetMultiplicity`](https://meta.linked.archi/archimate4/onto#targetMultiplicity){:target="_blank"}, written as
the specification writes them: `n` (exactly n, a positive integer), `*` (any number), `n..m` or `n..*`. An end whose
multiplicity is `*` or `0..m` is optional; `n` or `n..m`, n positive, mandatory. An end connected to a junction has
none. Multiplicity is an attribute of the relationship, so it is on the relationship resource. The two properties
are subproperties of the core's
[`arch:sourceMultiplicity`](https://meta.linked.archi/core#sourceMultiplicity){:target="_blank"} and
[`arch:targetMultiplicity`](https://meta.linked.archi/core#targetMultiplicity){:target="_blank"}, narrowed to the
specification's notation, so a tool that reads the core's reads them too. A multiplicity is a constraint on what the
elements stand for, which the model holds none of: the shapes check that it is well written, never what it says, and
a schema that enforces it is generated from the model
([DD-46](../design-decisions.md#dd-46-multiplicity-is-data-on-the-relationship-constraints-on-conforming-data-are-generated-from-it)).
A claim is related to exactly one insurance policy, and a policy to any number of claims:

```turtle
:qr-claim-policy a am4:Association ;
    arch:source :Claim ;
    arch:target :InsurancePolicy ;
    am4:sourceMultiplicity "*" ;     # any number of claims per policy
    am4:targetMultiplicity "1" .     # exactly one policy per claim
```

### The Three-Declaration Relationship Pattern

This is the single most distinctive Linked.Archi pattern. Every relationship type has **three** representations, because enterprise architecture needs both cheap graph traversal *and* rich relationship management. Using Serving as the example:

```turtle
## 1. Direct predicate — for fast SPARQL traversal and analytics
am4:serves a owl:ObjectProperty ;
    skos:prefLabel "Serves"@en ;
    arch:domainIncludes am4:ActiveStructureElement, am4:BehaviorElement ;   # tooling hint, not a constraint
    arch:rangeIncludes  am4:ActiveStructureElement, am4:BehaviorElement .

## 2. Qualified relationship class — a reified resource carrying metadata, lifecycle, provenance
am4:Serving a owl:Class ;
    rdfs:subClassOf arch:QualifiedRelationship ;
    arch:unqualifiedForm am4:serves ;
    skos:prefLabel "Serving"@en .

## 3. Qualified property — navigates from a source to its qualified resource
am4:qualifiedServing a owl:ObjectProperty ;
    rdfs:range am4:Serving ;
    arch:unqualifiedForm am4:serves .
```

**Why three?** The direct predicate (`am4:serves`) answers "what serves what?" in one cheap triple pattern. But suppose the *same* component serves the *same* process in two different ways, each with its own lifecycle state and owner — a bare predicate cannot tell those edges apart. The qualified `am4:Serving` resource can, because it is a thing in its own right with `arch:source`, `arch:target`, and any metadata you attach. The RDF 1.2 reification bridge ties the two together:

```turtle
# The cheap edge — always present
ex:BookingService am4:serves ex:FreightOperations .

# The same fact as its resource — every relationship has one — here with metadata
ex:serving-001 a am4:Serving ;
    arch:source  ex:BookingService ;
    arch:target  ex:FreightOperations ;
    ap:atLifecycleStage ap:Active ;          # the architecture-processes extension
    dcterms:created "2025-06-27"^^xsd:date ;
    rdf:reifies <<( ex:BookingService am4:serves ex:FreightOperations )>> .   # RDF 1.2 bridge
```

> **Rule of thumb:** write every relationship both ways — the **direct predicate** for traversal, and the **qualified resource**, the relationship itself, which carries anything said *about* it (provenance, lifecycle, multiple distinct edges, confidence). Converters and modelling tools write both; a graph trimmed to the direct predicates is a projection for traversal. The full rationale is in the [Relationship Modelling Guide](../relationship-modeling-guide.md).


---

## Part 2 — Authoring a Model

Everything from here on uses one running example, **NordFreight Logistics** — a Scandinavian freight company modernising its shipment-tracking platform and integrating with EU customs systems for post-Brexit trade compliance. The complete, validatable model is at [`examples/nordfreight/nordfreight-model.ttl`](https://meta.linked.archi/examples/nordfreight/nordfreight-model.ttl).

### Model Header

A model is an `arch:Model` that declares which metamodel it conforms to:

```turtle
@prefix : <https://model.nordfreight.example/> .

:NordFreightModel
    a                             arch:Model ;
    skos:prefLabel                "NordFreight Logistics — Architecture Model"@en ;
    arch:modelConformsToMetamodel <https://meta.linked.archi/archimate4/metamodel#ArchiMate4> ;
    dcterms:created               "2025-06-27"^^xsd:date .
```

### Element Patterns

Each element needs only `rdf:type` and a language-tagged `skos:prefLabel` to be valid. In the model each also names the model it belongs to (`arch:inModel :NordFreightModel`), which the questions about a model read; it is left out below for brevity. Grouped by domain:

```turtle
## Motivation
:EUCustomsCompliance a am4:Requirement ; skos:prefLabel "EU Customs Compliance"@en .
:OperationalEfficiency a am4:Goal ; skos:prefLabel "Operational Efficiency"@en .
:ShipperStakeholder a am4:Stakeholder ; skos:prefLabel "Shipper"@en .

## Strategy
:ShipmentTracking a am4:Capability ; skos:prefLabel "Shipment Tracking"@en .
:FreightBooking a am4:Capability ; skos:prefLabel "Freight Booking"@en .
:CustomsClearance a am4:Capability ; skos:prefLabel "Customs Clearance"@en .

## Business + Common-Domain behaviour
:BookingProcess a am4:Process ; skos:prefLabel "Booking Process"@en .
:TrackingService a am4:Service ; skos:prefLabel "Shipment Tracking Service"@en .
:FreightOperations a am4:Role ; skos:prefLabel "Freight Operations"@en .
:Shipment a am4:BusinessObject ; skos:prefLabel "Shipment"@en .

## Application — Functions (behaviour performed by components)
:BookingFunction a am4:Function ; skos:prefLabel "Booking Function"@en .
:TrackingFunction a am4:Function ; skos:prefLabel "Tracking Function"@en .
:CustomsFunction a am4:Function ; skos:prefLabel "Customs Processing"@en .

## Application — Services (exposed to consumers)
:BookingService a am4:Service ; skos:prefLabel "Booking Service"@en .

## Application — Components (active structure)
:TMS a am4:ApplicationComponent ; skos:prefLabel "Transport Management System"@en .
:TrackingPortal a am4:ApplicationComponent ; skos:prefLabel "Tracking Portal"@en .
:CustomsGateway a am4:ApplicationComponent ; skos:prefLabel "Customs Gateway"@en .
:ShipmentData a am4:DataObject ; skos:prefLabel "Shipment Data"@en .

## Technology
:AzureCloud a am4:Node ; skos:prefLabel "Azure North Europe"@en .
:K8sCluster a am4:SystemSoftware ; skos:prefLabel "AKS Kubernetes Cluster"@en .
:IoTGateway a am4:Device ; skos:prefLabel "IoT Tracking Gateway"@en .

## Implementation & Migration
:PlatformModernisation a am4:WorkPackage ; skos:prefLabel "Platform Modernisation"@en .
:TargetState a am4:Plateau ; skos:prefLabel "Target Architecture 2027"@en .
```

### Relationship Patterns

The relationships, written here as their direct predicates — in the model each also has its qualified resource, as converters and modelling tools write it:

```turtle
## Assignment — active structure performs behaviour
:FreightOperations am4:assignedTo :BookingProcess .

## Application layer — the proper Component → Function → Service → Consumer pattern
:TMS           am4:assignedTo :BookingFunction .     # component performs function
:BookingFunction am4:realizes :BookingService .      # function provides service
:BookingService  am4:serves   :FreightOperations .   # service serves the role

:TrackingPortal  am4:assignedTo :TrackingFunction .
:TrackingFunction am4:realizes :TrackingService .
:TrackingService  am4:serves   :FreightOperations .

:CustomsGateway  am4:assignedTo :CustomsFunction .   # component performs function
:CustomsFunction am4:realizes :CustomsClearance .    # function realizes capability directly

## Realization — process/service realizes a capability
:BookingProcess am4:realizes :FreightBooking .
:TrackingService am4:realizes :ShipmentTracking .

## Serving — technology layer (valid: infra serves component)
:K8sCluster am4:serves :TMS .          # system software serves the application
:AzureCloud am4:serves :K8sCluster .   # node serves the system software

## Access — behaviour accesses passive structure
:BookingProcess am4:accesses :Shipment .
:TMS am4:accesses :ShipmentData .         # the component uses the data (derived: component → function → data)

## Assignment to passive structure — new in 4.0
:TMS am4:assignedTo :ShipmentData .       # TMS is the system of record for shipment data

## Structural + dynamic
:AzureCloud am4:composedOf :K8sCluster .
:TMS am4:flowsTo :CustomsGateway .
:BookingProcess am4:triggers :TrackingService .
:CustomsGateway am4:realizes :EUCustomsCompliance .
:PlatformModernisation am4:realizes :TargetState .    # a work package realizes a plateau
```

#### Assignment or access?

ArchiMate 4.0 lets an active structure element be *assigned* to a passive one in two new cases, both printed in upper
case — drawn directly — in the relationship tables:

- an **application component to a data object**, "to express that the application is the repository, golden source, or
  single source of truth of that data" ([§9.2.1](https://pubs.opengroup.org/architecture/archimate4-doc.singlepage/#sec-Application-Component){:target="_blank"}).
  The Application Structure metamodel ([§9.1](https://pubs.opengroup.org/architecture/archimate4-doc.singlepage/#sec-Application-Layer-Metamodel){:target="_blank"})
  draws exactly this edge;
- a **business actor to a business object**, "to express that someone is responsible for some specific information or
  another kind of business object" ([§8.2.1](https://pubs.opengroup.org/architecture/archimate4-doc.singlepage/#sec-Business-Actor){:target="_blank"}).

ArchiMate 3.2 has neither: its only assignments to passive structure deploy an artifact on a device or system software,
and store material with equipment, and 4.0 keeps those. Between an application component and a data object 3.2 offers
Access, as the conclusion of a derivation (the component is assigned to a function that accesses the data), and 4.0 still
does — but in lower case, so it is no longer the relationship the metamodel draws.

The two say different things, so choose by what you mean:

| You mean | Relationship | |
|---|---|---|
| this application is where the data lives — its system of record | [Assignment](https://meta.linked.archi/archimate4/onto#Assignment){:target="_blank"} | direct; what the metamodel draws |
| this application reads or writes the data | [Access](https://meta.linked.archi/archimate4/onto#Access){:target="_blank"} (or Read / Write / [Read-Write Access](https://meta.linked.archi/archimate4/onto#ReadWriteAccess){:target="_blank"}) | derived: the component's function accesses it |

A modelling tool that follows the tables proposes Assignment first for this pair, and la-gram does. Modellers used to 3.2
expect Access there; pick it from the list when the component only uses the data.

### Read One Fragment Three Ways

To make the pairing concrete, here is the *Customs Gateway* corner of the model — as a diagram, as direct predicates, and as a qualified resource:

![NordFreight Customs Gateway Fragment](../../assets/diagrams/guide/archimate/archimate-4.0-modeling-guide/customs-gateway-fragment.svg)
*The Customs Gateway corner — component realizes requirement, component assigned to function, function realizes capability, flow from TMS.*
<small>[View source model](../../assets/diagrams/guide/archimate/archimate-4.0-modeling-guide/customs-gateway-fragment.ttl) · [Try it out ▶](../../demos/playground-ttl.html?ttl=https://meta.linked.archi/docs/assets/diagrams/guide/archimate/archimate-4.0-modeling-guide/customs-gateway-fragment.ttl){:target="_blank"}</small>

```turtle
# Direct predicates (the diagram, literally)
:CustomsGateway am4:realizes :EUCustomsCompliance .
:CustomsGateway      am4:assignedTo :CustomsFunction .
:CustomsFunction     am4:realizes   :CustomsClearance .
:TMS                 am4:flowsTo    :CustomsGateway .

# The assignment's resource, carrying why and since when
:cg-assigned-customs-fn a am4:Assignment ;
    arch:source :CustomsGateway ;
    arch:target :CustomsFunction ;
    ap:atLifecycleStage ap:Plan ;
    dcterms:created "2025-06-27"^^xsd:date ;
    rdf:reifies <<( :CustomsGateway am4:assignedTo :CustomsFunction )>> .
```

### A Cross-Domain View

![NordFreight Layered View](../../assets/diagrams/guide/archimate/archimate-4.0-modeling-guide/nordfreight-layered-view.svg)
*A cross-domain layered view spanning motivation, strategy, business, application, and technology.*
<small>[View source model](../../assets/diagrams/guide/archimate/archimate-4.0-modeling-guide/nordfreight-layered-view.ttl) · [Try it out ▶](../../demos/playground-ttl.html?ttl=https://meta.linked.archi/docs/assets/diagrams/guide/archimate/archimate-4.0-modeling-guide/nordfreight-layered-view.ttl){:target="_blank"}</small>

This view conforms to the **Layered** viewpoint — we will make that conformance checkable in Part 5.

### Layered View

![NordFreight Layered View](../../assets/diagrams/guide/archimate/archimate-4.0-modeling-guide/nordfreight-layered-view.svg)
*A complete layered architecture view spanning motivation, strategy, business, application, and technology.*
<small>[View source model](../../assets/diagrams/guide/archimate/archimate-4.0-modeling-guide/nordfreight-layered-view.ttl) · [Try it out ▶](../../demos/playground-ttl.html?ttl=https://meta.linked.archi/docs/assets/diagrams/guide/archimate/archimate-4.0-modeling-guide/nordfreight-layered-view.ttl){:target="_blank"}</small>

---

## Part 3 — Validating the Model with SHACL

ArchiMate semantics that *constrain* a model live in SHACL, not OWL. This is deliberate: OWL works under the open-world assumption (a missing fact is merely unknown), whereas governance needs the closed-world opposite — "every application **must** have an owner" should be a checkable rule whose violation is an *error*, not an invitation to infer a missing owner. The manifest publishes three shape families, each answering a different question.

### 3.1 Element & Metamodel Validation (`element-shapes`)

*Are the elements well-formed?* 13 shapes for what the relationship tables cannot express: names, self-loops and cycles of composition and aggregation, a part in one whole, junctions joining relationships of one type, attribute values, multiplicity on relationship ends, deep specialization chains. Which element types a relationship may connect is the relationship shapes' alone. The simplest shape requires every element to carry exactly one language-tagged label:

```turtle
am4elsh:ArchiMateElementShape a sh:NodeShape ;
    # Every 4.0 element except junctions — through the domain and aspect roots.
    sh:targetClass am4:BusinessDomainElement , am4:ApplicationDomainElement , am4:TechnologyDomainElement ,
                   am4:ImplementationAndMigrationDomainElement , am4:CommonDomainElement ,
                   am4:StrategyElement , am4:MotivationElement , am4:BehaviorElement ,
                   am4:StructureElement , am4:CompositeElement ;
    sh:property [
        sh:path skos:prefLabel ;
        sh:minCount 1 ;
        sh:datatype rdf:langString ;
        sh:message "Every ArchiMate element instance must have at least one skos:prefLabel, and it must be language-tagged (rdf:langString), e.g. \"Billing\"@en. Junctions are exempt — they are connectors and are conventionally unnamed."@en ;
    ] .
```

Passing: `:TMS a am4:ApplicationComponent ; skos:prefLabel "Transport Management System"@en .`

Failing, and the report it produces:

```turtle
# Offending data
:Orphan a am4:ApplicationComponent .     # no prefLabel

# Validation result
[ a sh:ValidationResult ;
  sh:focusNode            :Orphan ;
  sh:resultPath           skos:prefLabel ;
  sh:sourceShape          am4elsh:ArchiMateElementShape ;
  sh:resultSeverity       sh:Violation ;
  sh:resultMessage        "Every ArchiMate element instance must have at least one skos:prefLabel, …"@en ] .
```

### 3.2 Relationship-Validity Validation (`shapes`)

*Is this edge legal?* ArchiMate's relationship rules state which element types may connect via which relationship — the validity matrix in Appendix B of the specification. Linked.Archi generates SHACL from that matrix. For example, Assignment runs from an active-structure element to a behaviour element:

```turtle
# Qualified relationships: the pairs each source may reach (excerpt).
am4sh:AssignmentShape a sh:NodeShape ;
    sh:targetClass am4:Assignment ;
    sh:or (
        [ sh:and (
            [ sh:property [ sh:path arch:source ; sh:class am4:Role ] ]
            [ sh:property [ sh:path arch:target ; sh:or (
                [ sh:class am4:Event ] [ sh:class am4:Function ] [ sh:class am4:Process ] [ sh:class am4:Service ] …
            ) ] ]
        ) ]
        …
    ) .

# Direct triples: what each source type may connect to — and the predicates it may not use at all.
am4sh:DataObjectUnqualifiedShape a sh:NodeShape ;
    sh:targetClass am4:DataObject ;
    sh:property [
        sh:path am4:assignedTo ;
        sh:maxCount 0 ;
        sh:message "DataObject cannot have assignment to anything — the ArchiMate 4.0 relationship tables permit none."@en ;
    ] .
```

`:FreightOperations am4:assignedTo :BookingProcess` passes (Role → Process). The following fails, because a Data Object is passive structure, not behaviour:

```turtle
:ShipmentData am4:assignedTo :BookingProcess .   # ✗ source is passive structure
# → sh:ValidationResult: "DataObject cannot have assignment to anything — the ArchiMate 4.0 relationship tables permit none."
```

> The complete Appendix B matrix — all 11 relationships against all element pairs — is published as SHACL in `archimate4-relationship-shapes.ttl`. The shapes are generated directly from the specification's validity tables.
>
> The same tables are published a second time, as lookups, in `archimate4-relationship-tables.ttl` — `am4:Artifact am4rt:permitsRealization am4:BusinessObject , …`. Both are generated from one matrix, so they say the same; they serve different uses. The shapes validate: SHACL Core, which any SHACL engine runs, reporting a relationship the tables forbid. The tables answer *may this relationship go from this type to that one?* with one triple pattern. A tool may use either — validate with the shapes, and look relationships up in the tables or read the table back out of the shapes' `sh:or` lists. The tables also keep the specification's case: upper case permitted directly — a relationship a modeller may draw, `am4rt:permitsDirectRealization` — lower case only as the conclusion of a derivation (an artifact may realize a business object, but only by derivation: `am4rt:permitsRealization`, not `am4rt:permitsDirectRealization`).

### 3.3 Principle Validation (`principle-shapes`)

*Does the model satisfy our governance rules?* This is where SHACL becomes **architecture compliance as code** — rules you run in CI/CD on every commit, not in a quarterly review. A common principle: every Application Component must have an owner.

```turtle
@prefix bs: <https://meta.linked.archi/backstage/onto#> .

# Your own principle: an owner, recorded with Backstage's bs:ownedBy.
:AppComponentOwnerPrinciple a sh:NodeShape ;
    sh:targetClass am4:ApplicationComponent ;
    sh:property [
        sh:path bs:ownedBy ;
        sh:minCount 1 ;
        sh:severity sh:Violation ;
        sh:message "Every Application Component must declare an owner."@en ;
    ] .
```

The published `principle-shapes` carry the same intent as `am4psh:ApplicationComponentOwnershipShape`, through a business actor or role associated with the component — ArchiMate has no ownership relationship, and its tables do not let an actor or role be assigned to an application component. Run against NordFreight as authored so far, `:TMS`, `:TrackingPortal`, and `:CustomsGateway` all fail — none has an owner. We will *fix* this in Part 7 without editing the ArchiMate model at all, by linking to the Backstage catalogue that already knows the owners.

### 3.4 Viewpoint Conformance (`viewpoint-shapes`)

*Does this view show only what its viewpoint allows?* A `arch:View` that declares conformance to a viewpoint can be checked against the element types that viewpoint permits — data-driven, reading the viewpoint definition from the graph. (See Part 5 for the viewpoint definitions this checks against.) The rules use no ArchiMate term, so they are in `core-shapes` — `archsh:ViewElementConformanceShape` and four others — and judge custom viewpoints and other frameworks' alike; the ArchiMate `viewpoint-shapes` document imports them.

### Running It

Validate NordFreight against all shape families in one pass, these as the shapes graph:

```text
data:   nordfreight-model.ttl
shapes: core/core-shapes.ttl
        modelingLanguages/archimate/4.0/archimate4-element-shapes.ttl
        modelingLanguages/archimate/4.0/archimate4-relationship-shapes.ttl
        modelingLanguages/archimate/4.0/archimate4-principle-shapes.ttl
```

You now understand every file in it: element well-formedness, relationship legality, and governance principles, in one pass — and, since `core-shapes` carries them, viewpoint conformance too.

---

## Part 4 — Deriving and Inferring New Facts with SPARQL Rules

A model states some relationships explicitly; many more are *implied*. ArchiMate's derivation rules say that a valid chain of relationships permits a derived relationship between its endpoints. In Linked.Archi these are `sh:SPARQLRule`s, and every derived fact is annotated with provenance (PROV-O) and a confidence level — so inferred knowledge never silently masquerades as asserted knowledge.

### One Derivation Rule

If an application component is *assigned to* a function, and that function *realizes* a capability, then the component *realizes* the capability. That is the specification's DR2: two structural relationships in line give the weaker of the two (realization is weaker than assignment). The published rule, with the restrictions of Appendix B.4 abridged:

```turtle
@prefix am4deriv: <https://meta.linked.archi/archimate4/derivation#> .

am4deriv:DR2-DerivationBetweenStructuralRelationships a sh:NodeShape ;
    sh:targetClass arch:ModelConcept ;
    sh:rule am4deriv:DR2 .

am4deriv:DR2 a sh:SPARQLRule , prov:Plan ;
    skos:prefLabel "DR2: Derivation between structural relationships"@en ;
    dcterms:source <https://pubs.opengroup.org/architecture/archimate4-doc/appendixb.html#sec-Derivation-Rules-for-Valid-Relationships> ;
    sh:construct """
        CONSTRUCT {
            $this ?u ?c .
            $this ?_qualified ?_resource .
            ?_resource a ?_class ;
                arch:source $this ;
                arch:target ?c ;
                rdf:reifies <<( $this ?u ?c )>> ;
                :derivationCertainty :Valid ;
                prov:wasDerivedFrom ?_premise1 , ?_premise2 ;
                prov:wasGeneratedBy ?_activity .
            ?_activity a prov:Activity ;
                prov:qualifiedAssociation ?_association .
            ?_association a prov:Association ;
                prov:hadPlan :DR2 .
        }
        WHERE {
            VALUES (?s ?sStrength) { (am4:realizes 1) (am4:assignedTo 2) (am4:aggregates 3) (am4:composedOf 4) }
            VALUES (?t ?tStrength) { (am4:realizes 1) (am4:assignedTo 2) (am4:aggregates 3) (am4:composedOf 4) }
            # The premises: relationships that hold — their triple is asserted, by the modeller or a valid derivation — not the potential derivation of one, unless the modeller confirmed it.
            $this ?s ?b .
            ?_premise1 arch:source $this ; arch:target ?b ; rdf:type/arch:unqualifiedForm ?s .
            FILTER NOT EXISTS { ?_premise1 :derivationCertainty :Potential . FILTER NOT EXISTS { $this ?_leads ?_premise1 } }
            ?b ?t ?c .
            ?_premise2 arch:source ?b ; arch:target ?c ; rdf:type/arch:unqualifiedForm ?t .
            FILTER NOT EXISTS { ?_premise2 :derivationCertainty :Potential . FILTER NOT EXISTS { ?b ?_leads ?_premise2 } }
            BIND(IF(?sStrength <= ?tStrength, ?s, ?t) AS ?u)    # the weaker of the two
            FILTER($this != ?c)
            # Not there yet: its triple is not asserted. There only as potential, a valid derivation makes it valid.
            FILTER NOT EXISTS { $this ?u ?c }
            # Appendix B.4: the domains of the derived relationship's ends, whether they are
            # passive structure, and the element the two relationships join at
            …
            # The derivation's resource: the relationship's class, and an IRI in the model's namespace;
            # its derivation activity, and the association naming the rule as its plan, are parts of it.
            OPTIONAL { ?_class arch:unqualifiedForm ?u ; rdfs:subClassOf+ arch:QualifiedRelationship . FILTER NOT EXISTS { ?_class rdfs:subClassOf+ ?_general . ?_general arch:unqualifiedForm ?u } }
            OPTIONAL { ?_qualified arch:unqualifiedForm ?u ; rdfs:range ?_class }
            OPTIONAL { SELECT (IF(COUNT(DISTINCT ?_namespace) = 1, SAMPLE(?_namespace), "urn:linked-archi:") AS ?_modelNamespace) WHERE { ?_model a arch:Model ; vann:preferredNamespaceUri ?_namespace } }
            BIND(COALESCE(STR(?_modelNamespace), "urn:linked-archi:") AS ?_base)
            BIND(IRI(CONCAT(?_base, "relationship/", SUBSTR(SHA256(CONCAT("DR2", " ", STR($this), " ", STR(?s), " ", STR(?b), " ", STR(?b), " ", STR(?t), " ", STR(?c))), 1, 20))) AS ?_resource)
            BIND(IRI(CONCAT(STR(?_resource), "/activity")) AS ?_activity)
            BIND(IRI(CONCAT(STR(?_activity), "/association")) AS ?_association)
        }
    """ .
```

The shape says where the rule applies — its focus nodes, `$this` — and the rule is a resource of its own, `am4deriv:DR2`: the plan of the activity that generated a derivation, so a derivation leads to the rule's definition, source and query. The file implements all twenty rules of Appendix B: DR1–DR8, whose results are valid in any model, and PDR1–PDR12, whose results may hold and are marked `am4deriv:Potential` for the modeller to confirm. A rule is plain SPARQL 1.2 over the focus node `$this`, so any SPARQL 1.2 engine runs it; each derivation — its rule, certainty and premises — is tested on an example with a case of every rule.

What a rule derives follows its certainty. Appendix B separates derivations "certainly true in any model where these rules apply" from those "potentially true but uncertain", and RDF 1.2 has a form for each. A **valid** derivation is a statement: the direct triple, the qualified predicate and the resource, a relationship like any other, so a query for `?a am4:realizes ?b` finds it. A **potential** derivation is a proposition: the resource alone, which reifies the triple with RDF 1.2's `rdf:reifies` without asserting it, so a query by triple does not find it until the modeller confirms it. Either way the resource is a qualified relationship of the relationship's class — `am4:Realization` for `am4:realizes` — and carries what only a derived relationship has: its certainty, its premises (`prov:wasDerivedFrom`) and the activity that generated it (`prov:wasGeneratedBy`) — the derivation activity, the rule applied to those premises.

The rules match their premises as qualified relationships too: a relationship of the premise's kind — its class's `arch:unqualifiedForm` — from one element to the other, the modeller's or derived. A premise holds: its triple is asserted, by the modeller or a valid derivation. A potential derivation is not taken unless the modeller confirmed it — their qualified predicate leads to it — nor any other resource whose triple is not asserted. The class is the relationship's own, not a superclass: `am4:Composition` is a subclass of `am4:Aggregation`, and a composition is not an aggregation premise. So that every premise is a resource, a shape that runs before the rules (`am4deriv:QualifyRelationships`, `sh:order -1`, which SHACL-AF orders across shapes) gives each relationship the model states only as a triple a qualified relationship of its class that reifies it, as a modeller may. That also suits RDF 1.2, which expects further statements to be made about a reifier rather than a triple term, and PROV, which derives from entities. A premise derived in more than one way gives each of its derivations.

The IRIs are in the model's namespace (the `vann:preferredNamespaceUri` of its `arch:Model`; with no model loaded, or several, `urn:linked-archi:`), in the layout every Linked.Archi tool mints ([IRI Minting](../iri-minting.md#derived-relationships)): a derivation is a relationship, `relationship/{digest}`, named from its rule and premises, and its derivation activity and the association are parts of it, `relationship/{digest}/activity` and `relationship/{digest}/activity/association`; a qualified asserted relationship is `relationship/{digest}` as well, named from its triple, the IRI la-gram gives it too. Deriving again gives the same resources, and each way a relationship is derived has its own: a rule derives a relationship that is not there yet, or there only as potential, along every chain at once.

### Valid and Potential

Every derived relationship records how sure it is. DR1–DR8 derive **valid** relationships, and the specification lets them chain ("these rules can be applied repeatedly"), so a valid relationship is itself a premise. PDR1–PDR12 derive **potential** ones, which "might be relevant but may also be wrong … it is up to the modeler to decide on this" — so a potential relationship is never a premise. Every rule derives only from relationships that are asserted, or derived as valid: the result is the full closure of valid derivations and one layer of potential ones, and nothing is called valid that rests on a guess. When a valid rule later derives a relationship that so far is only potential, it becomes valid, and its triple is asserted.

A potential rule also asks the relationship tables. B.4 restricts derivations by domain and by passive structure, which lets through relationships the tables of Appendix B.5 forbid between the two element types: an artifact may specialize a material, which realizes equipment, but an artifact may not realize equipment. PDR12 asks for the check in so many words ("only if the metamodel allows"), and every potential rule makes it, against `archimate4-relationship-tables.ttl`: the relationship's `am4rt:permittedBy` gives the annotation to look up, such as `am4rt:permitsRealization`, on the source's type. The rules look the tables up rather than read the shapes because a SHACL rule queries the data graph, where the shapes are not, and reading the shapes' lists in SPARQL is slow. So the tables are loaded with the model when the rules run — the rules file says so (`dcterms:requires`); without them, the potential rules derive nothing. The valid rules need no such check: on every relationship the tables permit, B.4 keeps all eight within them.

The tables go one step further than the rules. Run over every relationship the tables print as direct — one element of each type, all but grouping and location, whose relationships the tables mostly take from Appendix B.6 (a grouping may be the source or target of any relationship) rather than from derivation — the rules derive nothing the tables forbid, and 1,850 of the 1,888 relationships the tables print as derived: 1,457 as valid, 393 as potential, which shows that the tables count potential derivations as derived. The other 38 the rules do not derive, and leave out on purpose: 37 are reached only through a potential relationship. PDR11 proposes that a process may trigger an application interface; the tables then take that, with the interface's realization of a path, through DR7, and have the process trigger the path. The rules do not take a potential relationship as a premise — it is for the modeller to confirm, and once it is asserted, they derive the rest. (The 38th needs two nodes, which a model of one element per type cannot have.)

The certainty sits on the derivation's resource, beside its provenance. In NordFreight, the Azure cloud serves the tracking service — valid, derived through the Kubernetes cluster that realizes the tracking portal — and the event bus is part of the Azure cloud. PDR6 proposes that the event bus may serve the tracking service too; whether it does is for the modeller to say:

```turtle
@base <https://meta.linked.archi/examples/nordfreight/> .    # NordFreight's namespace

# Potential: the resource alone — it names the triple, and does not assert it
<relationship/3647ac8a4fa4024e6092> a am4:Serving ;
    arch:source :EventBus ;
    arch:target :TrackingService ;
    rdf:reifies <<( :EventBus am4:serves :TrackingService )>> ;
    am4deriv:derivationCertainty am4deriv:Potential ;
    prov:wasDerivedFrom :qr-AzureCloud-composedOf-EventBus ,    # asserted
                        <relationship/d163205cd09e3dbf9875> ;   # itself valid, derived
    prov:wasGeneratedBy <relationship/3647ac8a4fa4024e6092/activity> .

# What generated it: PDR6, applied to those premises
<relationship/3647ac8a4fa4024e6092/activity> a prov:Activity ;
    prov:qualifiedAssociation <relationship/3647ac8a4fa4024e6092/activity/association> .
<relationship/3647ac8a4fa4024e6092/activity/association> a prov:Association ;
    prov:hadPlan am4deriv:PDR6 .

# Asserted: the triple, its qualified predicate and its resource
:AzureCloud am4:composedOf :EventBus .
:AzureCloud am4:qualifiedComposition :qr-AzureCloud-composedOf-EventBus .
:qr-AzureCloud-composedOf-EventBus a am4:Composition ; arch:inModel :NordFreightModel ;
    arch:source :AzureCloud ; arch:target :EventBus ;
    rdf:reifies <<( :AzureCloud am4:composedOf :EventBus )>> .

# Valid: a statement — the triple, its qualified predicate and its resource
:AzureCloud am4:serves :TrackingService .
:AzureCloud am4:qualifiedServing <relationship/d163205cd09e3dbf9875> .
<relationship/d163205cd09e3dbf9875> a am4:Serving ;
    arch:source :AzureCloud ;
    arch:target :TrackingService ;
    rdf:reifies <<( :AzureCloud am4:serves :TrackingService )>> ;
    am4deriv:derivationCertainty am4deriv:Valid ;
    prov:wasDerivedFrom <relationship/ac99a3ea485e029ca1a2> ,           # the cloud realizes the portal
                        :qr-TrackingPortal-serves-TrackingService ;   # the portal serves the service
    prov:wasGeneratedBy <relationship/d163205cd09e3dbf9875/activity> .   # DR3, applied to them
```

What is left for the modeller to decide is a query away:

```sparql
SELECT ?source ?relationship ?target ?rule WHERE {
    ?derivation rdf:reifies <<( ?source ?relationship ?target )>> ;
                am4deriv:derivationCertainty am4deriv:Potential ;
                prov:wasGeneratedBy/prov:qualifiedAssociation/prov:hadPlan ?rule .
    FILTER NOT EXISTS { ?source ?relationship ?target }    # not confirmed, nor derived as valid: its triple is not asserted
}
```

Confirming one means asserting its triple in the model, with its qualified predicate leading to the derivation's resource, which then records that the relationship was derived; derivation then runs again from what is asserted, and the confirmed relationship is a premise like any other. A valid derivation needs no confirming. A relationship derived more than once has a derivation for each way it was derived, and valid wins.

### Which Rule, and What Ran It

A rule is a definition, applied again and again: in PROV's terms a plan (`prov:Plan`), not an activity, which happens once and takes time. What generates a derivation is a derivation activity — the rule applied to its premises, a part of the derivation, named under it — whose association (`prov:qualifiedAssociation`), a part of the activity, gives the rule as its plan (`prov:hadPlan`). The rule behind a derivation is one path away, `prov:wasGeneratedBy/prov:qualifiedAssociation/prov:hadPlan`, as the query above follows it.

The rules record what they know: the rule, the premises, the certainty. Running them is an activity of its own, a run, and what ran them — la-gram, a GitLab or GitHub pipeline, the platform, any other application or process — records it once the rules have finished: a `prov:Activity` with its agent (`prov:agent` on its association, a `prov:SoftwareAgent`), when it ran (`prov:startedAtTime`, `prov:endedAtTime`) and the rules it ran (`prov:used`, their version IRI). Each derivation activity it produced is part of it (`dcterms:isPartOf`). A run that makes 133 derivations is 133 derivation activities, which the rules generate, and one run, which what ran them records — [DD-27](../design-decisions.md#dd-27-three-provenance-layers-distinguished-by-graph-and-by-activity) records the decision.

The rules cannot record the run: a SHACL rule reads only the data graph, and a run in a derivation's key would give the same derivation a new IRI on every run. So the rules run as published wherever they run, and give a derivation the same IRI in la-gram, in a pipeline and on the platform.

A rule run is not a converter run: a converter lifts what its source says and derives nothing. In a pipeline the rules run as a job of their own — after a conversion, over the model it produced, or apart from any conversion, over any model, on a schedule or when it changes. The job:

1. loads the model with what the rules need — `core-onto.ttl`, `archimate4-onto.ttl` and `archimate4-relationship-tables.ttl`, which the rules file names (`dcterms:requires`) — and the derivations already there, if it keeps them;
2. runs the rules as published, with an engine that runs `sh:SPARQLRule` with SPARQL 1.2 and repeats until nothing new is derived, since rules derive from each other's derivations;
3. records its run, with one update, filling in what it knows: its job URL, when it started and ended. The run's IRI is minted as a converter mints its run's, from the job URL — the derivation job's own, so a pipeline that converts and then derives has two runs ([DD-29](../design-decisions.md#dd-29-reserved-top-level-segments-under-the-base-iri)).

```sparql
INSERT DATA {
    <https://model.example.com/provenance/run/5b1d7a30> a prov:Activity ;
        dcterms:identifier "https://gitlab.example.com/nordfreight/architecture/-/jobs/4711" ;
        prov:startedAtTime "2026-11-01T09:29:12Z"^^xsd:dateTime ;
        prov:endedAtTime   "2026-11-01T09:30:00Z"^^xsd:dateTime ;
        prov:used <https://meta.linked.archi/archimate4/derivation/4.0#> ;
        prov:qualifiedAssociation [ a prov:Association ; prov:agent :shaclRuleEngine ] .
    :shaclRuleEngine a prov:SoftwareAgent ;
        skos:prefLabel "derivation job, architecture pipeline"@en .
} ;
INSERT { ?activity dcterms:isPartOf <https://model.example.com/provenance/run/5b1d7a30> }
WHERE {
    ?derivation am4deriv:derivationCertainty ?certainty ;
                prov:wasGeneratedBy ?activity .
    FILTER NOT EXISTS { ?activity dcterms:isPartOf ?run }    # not claimed by an earlier run
}
```

PDR6's derivation above is then part of the run:

```turtle
<relationship/3647ac8a4fa4024e6092/activity> dcterms:isPartOf <https://model.example.com/provenance/run/5b1d7a30> .
```

and everything the run derived, by which rule, is one query:

```sparql
SELECT ?derivation ?rule WHERE {
    ?derivation prov:wasGeneratedBy ?activity .
    ?activity dcterms:isPartOf <https://model.example.com/provenance/run/5b1d7a30> ;
              prov:qualifiedAssociation/prov:hadPlan ?rule .
}
```

An editor that derives records a run the same way, each time it derives, naming itself as the agent.

What a run claims depends on where it starts. A run that starts with no derivations — the derived graph cleared ([Where Derivations Are Kept](#where-derivations-are-kept)) — produces every derivation there is, and claims them all. A run that keeps the derivations already there produces only those not there yet, since a rule derives only what is not there yet, and claims only those; the rest stay part of the runs that produced them.

The agent and the times are said once, on the run. PROV does not carry them over `dcterms:isPartOf`; where a consumer needs the agent on a derivation activity itself, what ran the rules may add it to that activity's association as well (`prov:agent`).

### Checking a Derivation

The rules apply Appendix B.4 as they derive. A derivation another tool recorded may not have, so the rules file also carries a validation shape, `am4deriv:DerivationRestrictions`, for any derivation in the same form — a qualified relationship with an `am4deriv:derivationCertainty` and its premises — whatever derived it. It reports one that a restriction of B.4 rules out, and which:

```turtle
# A composition between two business objects, derived by some other tool.
:passiveComposition a am4:Composition ; arch:source :contract ; arch:target :term ;
    am4deriv:derivationCertainty am4deriv:Valid ;
    prov:wasGeneratedBy [ a prov:Activity ; prov:qualifiedAssociation [ a prov:Association ; prov:hadPlan am4deriv:DR2 ] ] ;
    prov:wasDerivedFrom :contractClause , :clauseTerm .
```

> Appendix B.4 does not allow this derivation: between passive structure, only realization or association.

A derived relationship is a qualified relationship like an asserted one, so the relationship shapes check it against the relationship tables as they check any other.

The rules and the shape read B.4 the same way in two places where it is silent or, read literally, too strict:

- **A junction is in no domain.** B.4 sorts elements into Motivation, Strategy, Core and Implementation and Migration; a junction is a connector, in none of them. A derivation through one is judged by its two ends: a requirement that realizes an And junction that realizes a goal realizes the goal.
- **B.4 is not applied to specialization.** Its restriction between passive structure elements — only realization or association — would otherwise stop DR1: an invoice that specializes a bill that specializes a document would not specialize the document. The relationship tables permit specialization between passive structure elements, and DR1 derives it.

### Before and After

![NordFreight — Derivation Example](../../assets/diagrams/guide/archimate/archimate-4.0-modeling-guide/derivation.svg)
*The red edge (Portal realizes Capability) is derived from the chain: Portal assigned to Function, Function realizes Capability.*
<small>[View source model](../../assets/diagrams/guide/archimate/archimate-4.0-modeling-guide/derivation.ttl) · [Try it out ▶](../../demos/playground-ttl.html?ttl=https://meta.linked.archi/docs/assets/diagrams/guide/archimate/archimate-4.0-modeling-guide/derivation.ttl){:target="_blank"}</small>

The rule derives the red edge as a statement — its triple, its qualified predicate and its resource — and the derivation activity that generated it, with DR2 as its plan:

```turtle
@base <https://meta.linked.archi/examples/derivation/> .    # the example model's namespace

:portal am4:realizes :cap-tracking .
:portal am4:qualifiedRealization <relationship/2cb4da94006ecf266ef9> .
<relationship/2cb4da94006ecf266ef9> a am4:Realization ;
    arch:source :portal ; arch:target :cap-tracking ;
    rdf:reifies <<( :portal am4:realizes :cap-tracking )>> ;
    am4deriv:derivationCertainty am4deriv:Valid ;
    prov:wasDerivedFrom :qr-portal-assignedTo-fn-tracking , :qr-fn-tracking-realizes-cap-tracking ;
    prov:wasGeneratedBy <relationship/2cb4da94006ecf266ef9/activity> .

<relationship/2cb4da94006ecf266ef9/activity> a prov:Activity ;
    prov:qualifiedAssociation <relationship/2cb4da94006ecf266ef9/activity/association> .
<relationship/2cb4da94006ecf266ef9/activity/association> a prov:Association ;
    prov:hadPlan am4deriv:DR2 .

# The premises, asserted: each its triple, qualified predicate and resource.
:portal am4:assignedTo :fn-tracking .
:portal am4:qualifiedAssignment :qr-portal-assignedTo-fn-tracking .
:qr-portal-assignedTo-fn-tracking a am4:Assignment ;
    arch:source :portal ; arch:target :fn-tracking ;
    rdf:reifies <<( :portal am4:assignedTo :fn-tracking )>> .

:fn-tracking am4:realizes :cap-tracking .
:fn-tracking am4:qualifiedRealization :qr-fn-tracking-realizes-cap-tracking .
:qr-fn-tracking-realizes-cap-tracking a am4:Realization ;
    arch:source :fn-tracking ; arch:target :cap-tracking ;
    rdf:reifies <<( :fn-tracking am4:realizes :cap-tracking )>> .
```

### SPARQL Queries for Impact Analysis

A short SPARQL warm-up on the model:

```sparql
# 1. List every Application Component
PREFIX am4: <https://meta.linked.archi/archimate4/onto#>
PREFIX skos: <http://www.w3.org/2004/02/skos/core#>
SELECT ?c ?label WHERE {
    ?c a am4:ApplicationComponent ; skos:prefLabel ?label .
}
```

```sparql
# 2. Capabilities with no realizing behaviour (a gap-finder)
SELECT ?cap WHERE {
    ?cap a am4:Capability .
    FILTER NOT EXISTS { ?x am4:realizes ?cap }
}
```

```sparql
# 3. Impact analysis — which capabilities ride on a given technology node?
#    Needs no derivations: the property path follows the asserted chain — AzureCloud serves K8s
#    serves TMS assignedTo BookingFunction realizes BookingService ... traversed transitively.
PREFIX am4: <https://meta.linked.archi/archimate4/onto#>
SELECT DISTINCT ?capability WHERE {
    :AzureCloud (am4:serves|am4:assignedTo|am4:composedOf|am4:realizes|am4:triggers)+ ?capability .
    ?capability a am4:Capability .
}
```

Query 3 is the home-page promise made literal: *"what breaks if we retire this node?"* becomes a property-path query rather than a week of manual tracing.

The derivation rules support two materialization strategies: **eager** (run all rules at load time) or **lazy** (derive on query, using SPARQL property paths). Eager gives fast reads but requires re-materialization on every model change; lazy has zero maintenance cost but slower queries on large graphs. Each derivation's `am4deriv:derivationCertainty` (`Valid` for a certain derivation, `Potential` for a possible one) ensures consumers can always distinguish inferred from authored facts regardless of strategy.

The published ArchiMate questions take the lazy way where they ask what serves, realizes, is assigned to or triggers what. Each follows the chains the valid rules follow — structural relationships in line (DR 2); a dependency or a flow after them, and opposing structural relationships after it (DR 3 to DR 6); triggering through structural relationships and further triggering (DR 5, DR 7, DR 8) — anchored on the relationship it asks about:

```sparql
# What realizes each capability: directly, or as DR 2 derives it
?from am4:realizes ?to .
?realizer (am4:composedOf|am4:aggregates|am4:assignedTo|am4:realizes)* ?from .
?to (am4:composedOf|am4:aggregates|am4:assignedTo|am4:realizes)* ?capability .
```

A question then answers the same with the derivations loaded, each one hop, as without them, and never with a potential derivation, which asserts no triple. A path does not apply the restrictions between domains of Appendix B.4, which the rules do: a question whose ends could cross one restricts them itself, as *Who is responsible for what?* asks only of active structure.

Four questions do not walk, as on a large model the walk is too slow to answer in a modelling tool: *Which applications depend on which?*, *Which application components run on no technology?*, *How does each requirement trace to goals and to the elements that realize it?* and *Which capabilities does nothing realize?* follow a few fixed steps, and a longer chain only once the derivations are loaded, each derivation then one hop.

What the potential rules propose has questions of its own, which answer when the derivations are loaded: *Where could the model be more concrete?* lists the potential derivations no modeller has confirmed, with the rule that proposed each, and *Which relationships give rise to the most potential derivations?* ranks the stated relationships they rest on — often one drawn to a whole where a part is meant, the place to model more precisely.

### Where Derivations Are Kept

What a rule derives stays apart from what the modeller stated. A triple cannot say who stated it, so something else has to: where there are named graphs, the graph; in a file, the derivation's resource. [DD-28](../design-decisions.md#dd-28-rule-derived-triples-land-in-their-own-graph) records the decision.

- **In a store** — the platform, a pipeline that publishes to a triple store: in a graph of their own, `{base}{notation}/{modelId}/graph/derived`, beside the model's graphs. Recommended wherever there are named graphs. The model graphs are what was stated, to export, commit or open in an editor as they are; the union is what holds; a count or a diff chooses with `FROM`; deriving again starts with `DROP GRAPH`; and the model graphs stay the size of the model, which derivations outnumber — NordFreight's 35 relationships give 133 derivations, 88 of them potential.
- **In a file or an editor** — a model's Turtle, an editor's model, a flattened export: beside the model, as in [Before and After](#before-and-after). A query by triple finds what holds, and telling what was stated takes a filter on the resource.

Before and After's derivation, in a store:

```trig
<https://model.example.com/archimate/derivation-example/graph/model> {
    # the elements, and the premises: each its triple, qualified predicate and resource
    :portal am4:assignedTo :fn-tracking .
    :fn-tracking am4:realizes :cap-tracking .
}

<https://model.example.com/archimate/derivation-example/graph/derived> {
    # the derivation, its derivation activity and that activity's association, as above
    :portal am4:realizes :cap-tracking .
    :portal am4:qualifiedRealization <relationship/2cb4da94006ecf266ef9> .
    <relationship/2cb4da94006ecf266ef9> a am4:Realization ;
        rdf:reifies <<( :portal am4:realizes :cap-tracking )>> ;
        prov:wasGeneratedBy <relationship/2cb4da94006ecf266ef9/activity> .
}
```

| | In a store | In a file |
|---|---|---|
| What holds: `:portal am4:realizes ?x` | `:cap-tracking`, over the union | `:cap-tracking` |
| What was stated | the two premises: `FROM <…/graph/model>` | the two premises: the query below |
| Removing the derivations, to derive again | `DROP GRAPH <…/graph/derived>` | the two updates below |

In a file, what was stated is a relationship whose triple is asserted that is not a valid derivation, nor a potential one the modeller has not confirmed:

```sparql
SELECT ?relationship WHERE {
    ?relationship rdf:reifies <<( ?source ?predicate ?target )>> .
    FILTER EXISTS { ?source ?predicate ?target }
    FILTER NOT EXISTS {
        ?relationship am4deriv:derivationCertainty ?certainty .
        FILTER(?certainty = am4deriv:Valid || NOT EXISTS { ?source ?leads ?relationship })
    }
}
```

and removing the derivations takes two updates: a valid derivation's triple stays if the modeller also stated it, and a confirmed derivation stays altogether.

```sparql
DELETE { ?source ?predicate ?target }
WHERE {
    ?derivation am4deriv:derivationCertainty am4deriv:Valid ;
                rdf:reifies <<( ?source ?predicate ?target )>> .
    FILTER NOT EXISTS {
        ?stated rdf:reifies <<( ?source ?predicate ?target )>> .
        FILTER NOT EXISTS { ?stated am4deriv:derivationCertainty ?certainty }
    }
} ;
DELETE { ?source ?qualified ?derivation . ?derivation ?p1 ?o1 . ?activity ?p2 ?o2 . ?association ?p3 ?o3 }
WHERE {
    ?derivation am4deriv:derivationCertainty ?certainty ;
                arch:source ?source ;
                prov:wasGeneratedBy ?activity .
    ?activity prov:qualifiedAssociation ?association .
    FILTER(?certainty = am4deriv:Valid || NOT EXISTS { ?source ?leads ?derivation })
    OPTIONAL { ?source ?qualified ?derivation }
    ?derivation ?p1 ?o1 . ?activity ?p2 ?o2 . ?association ?p3 ?o3 .
}
```

Confirming a potential derivation in a store moves its resource, with its derivation activity and that activity's association, into the model graph, beside the triple and qualified predicate the confirmation asserts; dropping the derived graph then leaves it. Deriving again after a relationship was removed starts from no derivations, as what rested on it stays until then.

A practice may also derive across models: a run of its own, over the models it chooses. What it derives belongs to none of them, so it is kept in the dataset's `{base}graph/derived`, its resources in `urn:linked-archi:`. The rules join on one element's IRI: they derive across models that share it, and nothing across a `skos:exactMatch`, for which a practice writes rules of its own — [DD-28](../design-decisions.md#dd-28-rule-derived-triples-land-in-their-own-graph) sets out the cases.

---

## Part 5 — Viewpoints and Generating Presentations

A model is one source of truth; stakeholders need many tailored views of it. Linked.Archi separates **viewpoints** (the specification of a kind of view), **presentation contexts** (how a view is styled and filtered for an audience), and **deliverable templates** (SPARQL-driven documents) — all generated from the single model.

### Viewpoints as First-Class Resources

A viewpoint is an `arch:Viewpoint` individual that names the element types it admits, the stakeholders it targets, and the concerns it frames:

```turtle
am4vp:OrganizationViewpoint a arch:Viewpoint ;
    skos:prefLabel "Organization Viewpoint"@en ;
    arch:includesConcept am4:BusinessActor , am4:Role , am4:Collaboration , am4:Location ,
                         am4:BusinessInterface ,
                         am4:Grouping , am4:AndJunction , am4:OrJunction ;   # usable in every viewpoint
    arch:targetsStakeholder am4vp:EnterpriseArchitect , am4vp:ProcessArchitect , am4vp:DomainArchitect ,
                            am4vp:Manager , am4vp:Employee , am4vp:Shareholder ;
    arch:viewpointFramesConcern am4vp:CompetenciesAuthorityResponsibilities ;
    arch:viewpointHasPurpose am4vp:Designing , am4vp:Deciding , am4vp:Informing ;
    skos:broader am4vp:CompositionViewpoints , am4vp:SingleDomainSingleAspect .   # category and scope
```

The catalogue holds all 25 example viewpoints of the specification's Appendix C, grouped twice with SKOS, as the ArchiMate taxonomy groups elements by domain and by aspect: by the specification's categories — the basic viewpoints by *Composition*, *Support*, *Cooperation* and *Realization*, then the *Motivation*, *Strategy* and *Implementation and Migration* viewpoints — and by the scope its tables state, such as *Single domain, single aspect*. Grouping and the two junctions are admitted in every viewpoint, as the specification allows; "core element", which some tables list, stands for every element of the Common, Business, Application and Technology domains.

A `arch:View` declares conformance to one viewpoint — and that conformance is exactly what the `viewpoint-shapes` from Part 3.4 check:

```turtle
:NordFreightLayeredView a arch:View ;
    skos:prefLabel "NordFreight Cross-Domain View"@en ;
    arch:viewConformsToViewpoint am4vp:LayeredViewpoint .
```

Selected viewpoints (the full catalogue is the SKOS `ViewpointCatalog`):

| Viewpoint | Focus |
|-----------|-------|
| [Organization](https://meta.linked.archi/archimate4/viewpoints#OrganizationViewpoint){:target="_blank"} | Business actors, roles, collaborations |
| [Application Structure](https://meta.linked.archi/archimate4/viewpoints#ApplicationStructureViewpoint){:target="_blank"} | Application components, interfaces, data objects |
| [Technology](https://meta.linked.archi/archimate4/viewpoints#TechnologyViewpoint){:target="_blank"} | Nodes, devices, system software, networks, equipment, facilities |
| [Information Structure](https://meta.linked.archi/archimate4/viewpoints#InformationStructureViewpoint){:target="_blank"} | Business objects, data objects, and their relationships |
| [Process Cooperation](https://meta.linked.archi/archimate4/viewpoints#ProcessCooperationViewpoint){:target="_blank"} | Processes, triggering, information exchange, supporting services |
| [Service Realization](https://meta.linked.archi/archimate4/viewpoints#ServiceRealizationViewpoint){:target="_blank"} | How services are realized by processes and active structure |
| [Stakeholder](https://meta.linked.archi/archimate4/viewpoints#StakeholderViewpoint){:target="_blank"} | Stakeholders, drivers, assessments, goals, principles |
| [Goal Realization](https://meta.linked.archi/archimate4/viewpoints#GoalRealizationViewpoint){:target="_blank"} | Goals refined into sub-goals and realized by requirements |
| [Requirements Realization](https://meta.linked.archi/archimate4/viewpoints#RequirementsRealizationViewpoint){:target="_blank"} | Requirements realized by processes, components, services |
| [Motivation](https://meta.linked.archi/archimate4/viewpoints#MotivationViewpoint){:target="_blank"} | Full motivation structure (stakeholders through values) |
| [Strategy](https://meta.linked.archi/archimate4/viewpoints#StrategyViewpoint){:target="_blank"} | Resources, capabilities, value streams, courses of action |
| [Capability Map](https://meta.linked.archi/archimate4/viewpoints#CapabilityMapViewpoint){:target="_blank"} | Capability hierarchy and composition |
| [Outcome Realization](https://meta.linked.archi/archimate4/viewpoints#OutcomeRealizationViewpoint){:target="_blank"} | Outcomes realized by capabilities and core elements |
| [Resource Map](https://meta.linked.archi/archimate4/viewpoints#ResourceMapViewpoint){:target="_blank"} | Resources assigned to capabilities |
| [Implementation and Deployment](https://meta.linked.archi/archimate4/viewpoints#ImplementationAndDeploymentViewpoint){:target="_blank"} | Artifacts deployed on technology infrastructure |
| [Migration](https://meta.linked.archi/archimate4/viewpoints#MigrationViewpoint){:target="_blank"} | Baseline-to-target transition via plateaus and work packages |
| Cross-Domain ([Layered](https://meta.linked.archi/archimate4/viewpoints#LayeredViewpoint){:target="_blank"}) | Cross-domain traceability across all domains |

### Presentation Contexts — One Model, Many Renderings

A presentation context is a "theme" — it selects appropriate visual notations, templates, and abstraction levels for a given stakeholder audience. Rather than creating separate models, you query the same knowledge graph through different lenses. Presentation contexts are a SKOS concept scheme; each concept names the audience and describes what they need:

```turtle
am4pc:ExecutiveContext
    a skos:Concept ; skos:topConceptOf am4pc:ArchiMatePresentationContexts ;
    skos:prefLabel "Executive / C-Level"@en ;
    skos:definition "High-level overview with minimal technical detail. Focus on business capabilities, strategic alignment, cost, and risk."@en ;
    arch:usesNotationSet am4not:ArchiMate40StandardNotation ;
    skos:inScheme am4pc:ArchiMatePresentationContexts .

am4pc:OperationsContext
    a skos:Concept ; skos:topConceptOf am4pc:ArchiMatePresentationContexts ;
    skos:prefLabel "Operations / Infrastructure"@en ;
    skos:definition "Focus on technology domain and deployment. Nodes, devices, networks, environments."@en ;
    arch:usesNotationSet am4not:ArchiMate40StandardNotation ;
    skos:inScheme am4pc:ArchiMatePresentationContexts .
```

Both use the standard notation set out of the box. Organizations that want a simplified visual treatment for executives can define their own notation set (e.g. flat boxes without ArchiMate icons) and reference it via `arch:usesNotationSet`. The `skos:definition` text on each context drives tooling decisions about which viewpoints to apply and what level of detail to include.

![Presentation Contexts](../../assets/diagrams/guide/archimate/archimate-4.0-modeling-guide/presentation-contexts.svg)
*Same NordFreight model, two audiences — executives see capabilities and goals, tech-ops sees nodes and deployment.*

### Deliverable Templates — Model to Document

A deliverable template is a document whose sections answer stakeholder concerns by asking model questions. The manifest ships four: the Architecture Definition Document, the Architecture Requirements Specification, the Architecture Principles Document, and a Change Impact Assessment produced for one element under change:

```turtle
am4dt:ArchitectureDefinitionDocument a arch:DeliverableTemplate ;
    skos:prefLabel "Architecture Definition Document"@en ;
    arch:templateParameter am4dt:ModelParameter ;
    arch:templateHasSection am4dt:ADD-S1 , am4dt:ADD-S2 , … .

am4dt:ADD-S4 a arch:TemplateSection ;
    arch:sectionOrder 4 ;
    skos:prefLabel "4. Technology Domain"@en ;
    arch:sectionViewpoint am4vp:TechnologyViewpoint ;
    arch:sectionAddressesConcern am4vp:InfrastructureQuality , am4vp:ApplicationPlatforms ;
    arch:sectionAsks ( am4q:viewpoint-scope am4q:applications-without-technology ) ;
    arch:sectionResultKey "technologyDomain" .
```

The section asks what belongs in a view of its viewpoint and which applications run on no technology. Generated from the ArchiMate 4.0 questions example model, the second answer reads:

```markdown
### Which application components run on no technology?

**3 found** (Warning) — Stability, security, dependencies and costs of infrastructure, Structure of application platforms and the technology supporting them.

| Application |
| --- |
| Claims Portal |
| Policy Administration |
| crm |
```

A finding with no answers reads "None found" for its concerns, and a question the generator cannot ask — a parameter not given, a metamodel not loaded — is reported with the reason. See [Deliverable Templates](../deliverable-templates.md).

The generator itself lives in the toolbox repository; see the [Deliverable Generator Spec](https://meta.linked.archi/docs/guide/deliverable-generator-spec/).

---

## Part 6 — Tailoring and Extending the Language

The semantic assets are raw material, not a sealed package. Tailoring means *adding resources the manifest already knows how to aggregate* — never forking the language.

### Add a Custom Element Type

Suppose NordFreight wants to single out regulatory integration points. Define `:RegulatoryGateway` as a subclass of `am4:ApplicationComponent`, register it for navigation, and constrain it — touching several assets coherently:

```turtle
# onto — the class
:RegulatoryGateway a owl:Class ;
    rdfs:subClassOf am4:ApplicationComponent ;
    skos:prefLabel "Regulatory Gateway"@en ;
    skos:definition "An application component that integrates with an external regulatory authority."@en .

# tax — so palettes and filters pick it up, on both axes, as the published concepts list their classes
am4tax:ApplicationDomain        skos:narrower :RegulatoryGateway .
am4tax:InternalActiveStructure  skos:narrower :RegulatoryGateway .

# shapes — a tailored governance rule
:RegulatoryGatewayShape a sh:NodeShape ;
    sh:targetClass :RegulatoryGateway ;
    sh:property [
        sh:path am4:realizes ;
        sh:qualifiedValueShape [ sh:class am4:Requirement ] ;
        sh:qualifiedMinCount 1 ;
        sh:message "A Regulatory Gateway must realize at least one Requirement."@en ;
    ] .
```

Now reclassify the Customs Gateway:

```turtle
:CustomsGateway a :RegulatoryGateway ; skos:prefLabel "Customs Gateway"@en .
```

Because of `rdfs:subClassOf`, **everything already written for `am4:ApplicationComponent` still applies** — the owner principle (Part 3.3), the serving derivation (Part 4), the queries (Part 4), and the Application Structure viewpoint all continue to see `:CustomsGateway`, with no changes. That is the payoff of monotonic subsumption.

### Specialization / Profiles

ArchiMate supports user-defined specializations of element types. In Linked.Archi, this is handled directly via `rdfs:subClassOf` — the standard OWL/RDFS mechanism: `:RegulatoryGateway` above is one.

The subclass inherits all SHACL shapes, relationship validity rules, taxonomy membership, and visual notation from the parent. A subclass with a look of its own has a descriptor based on its parent type's (`arch-vis:basedOn`) that says only what differs, such as a stereotype in its label ([DD-49](../design-decisions.md#dd-49-a-notation-may-be-based-on-another-a-specializations-says-only-what-differs)). A specialization with attributes of its own is a subclass whose properties have a shape that targets it. A profile that is not a specialization, a set of attributes that concepts of several types can carry, is a mixin class the concept is typed with as well. Organizations bundle their specializations into a custom metamodel that imports the ArchiMate one; the [Cloud Platform walkthrough](../../practice/cloud-platform-walkthrough.md) builds one on ArchiMate 4.0, with its notation. See [AM-DD-2](design-decisions.md#am-dd-2-specialization-via-rdfssubclassof-no-dedicated-profile-mechanism) for the full rationale.

### Compose with Extensions

Cross-cutting extensions import the core ontology (`arch:`), so they attach to ArchiMate elements with no integration code. Record *why* the Customs Gateway pattern was chosen, and *how* the legacy TMS scores in portfolio terms:

```turtle
@prefix ad:     <https://meta.linked.archi/arch-decision#> .
@prefix timefw: <https://meta.linked.archi/time-framework/onto#> .

:UseDedicatedCustomsGateway a ad:Decision ;
    skos:prefLabel "Use a dedicated Customs Gateway"@en ;
    ad:addresses :EUCustomsCompliance ;
    ad:affects   :CustomsGateway ;
    ad:status    "accepted" .

:TMSFitAssessment a timefw:FitAssessment ;
    timefw:assesses :TMS ;
    timefw:functionalFit "low" ;
    timefw:technicalFit  "low" ;
    timefw:classifiedAs  timefw:Migrate .   # → flagged for migration
```

Custom viewpoints, custom relationships (full three-declaration), and organization-specific notation follow the same patterns shown above — subclass existing types, register in the taxonomy, and constrain with SHACL. See [Build Your Own Metamodel](../../practice/build-your-own-metamodel.md) for the full workflow.

---

## Part 7 — Linking with Other Notations and Frameworks

Because every Linked.Archi language imports the core ontology (`arch:`), an ArchiMate `ApplicationComponent`, a C4 `Container`, and a Backstage `Component` are all `arch:Element` instances. They coexist in one graph, share SHACL shapes, and answer the same SPARQL queries.

![Cross-Notation Linking via the core ontology](../../assets/diagrams/guide/archimate/archimate-4.0-modeling-guide/cross-notation-linking.svg)
*All languages import the core ontology (`arch:`), enabling cross-notation linking in one graph.*

### A Concrete Link: ArchiMate ↔ Backstage

NordFreight's running estate is catalogued in Backstage, which knows ownership and lifecycle that the ArchiMate model does not. Link the two representations of the *same* system:

```turtle
@prefix bs:  <https://meta.linked.archi/backstage/onto#> .
@prefix cat: <https://backstage.example.com/catalog/> .

# The Backstage catalog entry, with the owner ArchiMate lacked
cat:tracking-portal a bs:Component ;
    bs:name "tracking-portal" ;
    skos:prefLabel "tracking-portal"@en ;
    bs:lifecycleState bs:Production ;
    bs:ownedBy cat:team-shipment-tracking .

cat:team-shipment-tracking a bs:Group ;
    skos:prefLabel "Shipment Tracking"@en .

# Establish that these two nodes describe the same real-world system.
# skos:exactMatch, not owl:sameAs — the two models describe this system at
# different granularities, so the substitutability test fails. See DD-11.
:TrackingPortal skos:exactMatch cat:tracking-portal .
```

Now ask a question no single tool could answer — and re-run the owner principle from Part 3.3:

```sparql
# Which ArchiMate Application Components lack an owner, even after consulting Backstage?
PREFIX am4: <https://meta.linked.archi/archimate4/onto#>
PREFIX arch: <https://meta.linked.archi/core#>
PREFIX skos: <http://www.w3.org/2004/02/skos/core#>
PREFIX bs:   <https://meta.linked.archi/backstage/onto#>
SELECT ?c WHERE {
    ?c a am4:ApplicationComponent .
    FILTER NOT EXISTS { ?c bs:ownedBy ?own }
    FILTER NOT EXISTS {
        ?c (skos:exactMatch|^skos:exactMatch) ?corresponding .
        ?corresponding bs:ownedBy ?ownerViaCorrespondence .
    }
}
```

`:TrackingPortal` no longer appears: it carries no `bs:ownedBy` of its own, but the
correspondence reaches one. The governance gap was closed by linking, not by re-modelling.
(`:TMS` and `:CustomsGateway` remain flagged until they too are catalogued.)

That second `FILTER NOT EXISTS` is the cost of correspondence over merge, and it is worth
understanding rather than working around. `skos:exactMatch` carries no OWL entailment, so
nothing is inherited — the query crosses the link itself, one hop, written explicitly, with no
reasoner in the everyday path. `owl:sameAs` would let a reasoner pool both nodes' properties
and the shorter two-line query would pass unchanged; it also asserts the two IRIs *denote one
individual*, which silently corrupts every downstream query if that turns out to be wrong.

Choose with the substitutability test: if a reasoner could safely replace one IRI with the
other everywhere, forever, the nodes are one entity → `owl:sameAs`. Otherwise →
`skos:exactMatch`. A Backstage component and an ArchiMate component describe the same system
at different granularities and for different concerns, so this pairing is a correspondence,
not an identity. See [DD-11](../design-decisions.md#dd-11-identity-mechanism-correspondence-vs-merge)
for the full rationale and for where reviewed identity links are recorded.

!!! note "Why the property path runs both ways"
    `skos:exactMatch` is symmetric by definition, but symmetry is an *entailment* — without a
    reasoner, only the direction actually written is present in the data. `(skos:exactMatch|^skos:exactMatch)`
    is how a reasoner-free query stays correct whichever way the link was authored.

### Other Pairings, in Brief

- **ArchiMate ↔ C4** — map an `am4:ApplicationComponent` to a C4 `Container` for developer-facing zoom-in. See [Application Layer vs C4 Containers](../../practice/archimate-application-layer-vs-c4-containers.md).
- **ArchiMate ↔ BPMN** — drill a single `am4:Process` down into an executable BPMN flow when order, gateways, and exceptions matter.
- **ArchiMate ↔ TOGAF** — cross-map elements to the TOGAF content metamodel so a NordFreight element participates in an ADM deliverable. See the [TOGAF Modelling Guide](../togaf/modeling-guide.md).

Cross-mapping happens at two levels, and they use different mechanisms:

| Level | What it relates | Mechanism | Where it is authored |
|---|---|---|---|
| **Instance** | this ArchiMate component ↔ that Backstage component | `skos:exactMatch` by default; `owl:sameAs` for the documented subset where identity is confirmed and a property merge is wanted | reviewed by hand, recorded in the reconciliation graph |
| **Type** | [`am4:ApplicationComponent`](https://meta.linked.archi/archimate4/onto#ApplicationComponent){:target="_blank"} ↔ [`togaf:LogicalApplicationComponent`](https://meta.linked.archi/togaf/onto#LogicalApplicationComponent){:target="_blank"} | `skos:closeMatch`, `skos:relatedMatch`, `skos:broadMatch`, `skos:narrowMatch` — `skos:exactMatch` only where the two genuinely coincide in scope | a metamodel's cross-language mapping document |

Neither is produced by a converter: mappings are editorial judgements, not derivations. Instance
links are authored and reviewed per
[DD-11](../design-decisions.md#dd-11-identity-mechanism-correspondence-vs-merge); type-level
mappings live in the pair's document in `crossmappings/`, which both languages' manifests list with
`arch:crossLanguageMappings` — see [Authoring cross-language mappings](../authoring-crossmappings.md). Cross-boundary SPARQL
queries traverse the link explicitly, regardless of which notation originated each element.

---

## Where to Go Next

You have now exercised every capability of ArchiMate 4.0 in Linked.Archi, each once: you read the language, authored a model, validated it three ways, derived new facts with provenance, rendered it for two audiences and a document, tailored it with a custom type and two extensions, and linked it to another notation. Re-reading the [manifest map](#the-manifest-is-your-map), every node is now lit.

Two things worth remembering. First, you never have to write SPARQL by hand: the Linked.Archi **MCP server** exposes this whole graph to AI agents, so a natural-language question ("what breaks if we retire Azure North Europe?") is translated to the query in Part 4 and answered against your real model. Second, every topic introduced here has a dedicated deep-dive article — the [Relationship Modelling Guide](../relationship-modeling-guide.md), the [Validation Guide](../validation.md), and the [Design Decisions](design-decisions.md) expand on the patterns shown above.

## Further Reading

- [ArchiMate 3.2 Modelling Guide](archimate-3.2-modeling-guide.md) — detailed analysis of the 3.2 ontology
- [ArchiMate 3.2 vs 4.0](archimate-3.2-vs-4.0.md) — migration guide between versions
- [ArchiMate Design Decisions](design-decisions.md) — rationale for ontology design choices
- [Modelling Languages Guide](../modeling-languages-guide.md) — how ArchiMate relates to other languages
- [Relationship Modelling Guide](../relationship-modeling-guide.md) — the three-declaration pattern in depth
- [Build Your Own Modelling Tool](../../practice/build-your-own-modeling-tool.md) — how tools consume these assets
- [Validation Guide](../validation.md) — SHACL validation pipeline
- [Deliverable Generator Spec](https://meta.linked.archi/docs/guide/deliverable-generator-spec/) — how templates become documents
- [ArchiMate 4.0 Metamodel Manifest](https://meta.linked.archi/archimate4/metamodel/){:target="_blank"} — the live index of every asset used here
- [Architecture & Approach](https://meta.linked.archi/docs/guide/architecture-and-approach/){:target="_blank"} — the core thesis and the OWL / SHACL / SKOS division of labour
- [Domain & Range Guide](https://meta.linked.archi/docs/guide/domain-range-guide/){:target="_blank"} — why `domainIncludes`/`rangeIncludes`, not `rdfs:domain`/`rdfs:range`
- [ArchiMate 4.0 Specification](https://pubs.opengroup.org/architecture/archimate4-doc/){:target="_blank"} — the official spec by The Open Group
- [The Open Group ArchiMate Forum](https://www.opengroup.org/archimate-forum){:target="_blank"} — community and certification

---

> **Disclaimer:** This is a community semantic representation of ArchiMate for interoperability purposes. It is not produced by, endorsed by, or affiliated with The Open Group. ArchiMate is a registered trademark of The Open Group in the United States and other countries.
