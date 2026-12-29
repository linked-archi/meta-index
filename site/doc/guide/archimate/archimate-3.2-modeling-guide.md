---
title: "ArchiMate 3.2 Primer & Modelling Guide — Enterprise Architecture with Linked.Archi"
description: "Practitioner guide to ArchiMate 3.2 formalized in Linked.Archi as OWL, SHACL, SKOS, and SPARQL — element hierarchy, relationship modelling, SHACL validation, SPARQL derivation rules and impact analysis, viewpoints, and cross-notation linking to C4, BPMN, and TOGAF."
date: 2025-05-07
date_modified: 2026-12-09
tags: [archimate, ontology, OWL, enterprise-architecture, semantic-web, modeling-guide]
mainEntity: "https://meta.linked.archi/archimate3/onto#"
about:
  - "https://meta.linked.archi/archimate3/onto#"
  - "https://meta.linked.archi/core#"
  - "https://publications.opengroup.org/standards/archimate"
---

# ArchiMate 3.2 Primer & Modelling Guide — Enterprise Architecture with Linked.Archi

ArchiMate models often end up as static diagrams you cannot query, validate against governance rules, or trace for cross-layer impact without manual effort. Linked.Archi treats ArchiMate 3.2 as a queryable knowledge graph, so "what breaks if we retire this node?" or "which capability has no realizing element?" become mechanical questions with concrete answers.

This guide walks through ArchiMate 3.2 as formalized in Linked.Archi: **read** the language, **author** a model, **validate** it, **derive** new facts from it, **present** it to different audiences, **tailor** it to your organization, and **link** it to other notations.

It is both *breadth-complete* and self-contained: every capability is demonstrated here with enough depth to be actionable, using a single worked example (NordFreight Logistics) and a single mental map (the metamodel manifest).

---

## Orientation

### What ArchiMate 3.2 is

ArchiMate is an open enterprise architecture modelling language published by [The Open Group](https://www.opengroup.org/archimate-forum). Version 3.2 organizes the language along two orthogonal dimensions — **aspect** (what kind of thing it is) and **layer** (where it belongs):

- **Five layers.** Strategy, Business, Application, Technology, and Implementation & Migration — plus the Motivation aspect, which cuts across them (specification §3.5).
- **Per-layer behaviour.** Each layer has its own element types: `BusinessProcess`, `ApplicationProcess`, `TechnologyProcess`; likewise for Function, Service, Event, Interaction.
- **Physical elements.** Equipment, Facility, Distribution Network, and Material extend the Technology Layer to the physical estate; they are part of it, not a layer of their own (§10.5).
- **Implementation & Migration elements.** Work Package, Deliverable, Implementation Event, Plateau, and Gap track architecture change.
- **Junctions.** `Junction_And` and `Junction_Or` connectors combine relationships into logical groups.

> Official specification: <https://pubs.opengroup.org/architecture/archimate3-doc/>

### What Linked.Archi adds

In Linked.Archi, ArchiMate 3.2 is not a diagramming convention — it is a **formally defined modelling language whose definition is a queryable knowledge graph**. The language is published as a set of W3C-standard semantic assets, tied together by a single *manifest*. Each W3C standard plays one role, with no overlap:

- **OWL** defines what the concepts *mean* — the element and relationship vocabulary and its hierarchy.
- **SHACL** defines what a conforming model *must satisfy* — closed-world validation rules.
- **SKOS** defines how concepts are *classified and navigated* — the taxonomies behind palettes, filters, and views.
- **SPARQL** is how you *query and traverse* the model.

This is what turns "boxes and arrows" into something a machine can validate, reason over, and generate documents from.

**Namespace:** `https://meta.linked.archi/archimate3/onto#` (prefix: `am`)
**Current version:** 3.2
**Status:** Draft
**Licence:** CC BY 4.0

### The manifest is your map

A Linked.Archi metamodel (`arch:Metamodel`) is a **manifest** — a single resource that aggregates all the assets making up the language. The ArchiMate 3.2 manifest lives at `https://meta.linked.archi/archimate3/metamodel#ArchiMate3.2` and ties together the resources below. Keep this picture in mind; every section of this guide "lights up" one node of it.

![ArchiMate 3.2 Metamodel Manifest Map](../../assets/diagrams/guide/archimate/archimate-3.2-modeling-guide/manifest-map.svg)
*The manifest aggregates all semantic assets making up the language definition.*
<small>[Browse the live manifest ▶](https://meta.linked.archi/archimate3/metamodel/){:target="_blank"}</small>

```turtle
am3mm:ArchiMate3.2
    a                              arch:Metamodel ;
    arch:modelConcepts             <https://meta.linked.archi/archimate3/onto#> ;
    arch:crossLanguageMappings     <https://meta.linked.archi/crossmappings/archimate3-archimate4#> , … ;
    arch:formalRules               amsh:, amelsh:, ampsh: ;
    arch:derivationRules           amderiv: ;
    arch:architectureViewpoints    amvp: ;
    arch:conceptClassification     <https://meta.linked.archi/archimate3/tax#> ;
    arch:paletteGrouping           amtax:PaletteGrouping ;
    arch:diagramGroupOrder         amtax:DiagramGroupOrder ;
    arch:hasDeliverableTemplate    amdt:ArchitectureDefinitionDocument , … ;
    arch:referenceData             am3mm:ArchiMateReferenceData ;
    arch:referenceModels           am3mm:ArchiMateReferenceModels ;
    arch:presentationContextScheme am3mm:ArchiMatePresentationContexts .
```

You can browse the live manifest at [https://meta.linked.archi/archimate3/metamodel/](https://meta.linked.archi/archimate3/metamodel/){:target="_blank"}.

### File structure

The ArchiMate module is versioned by directory. The current version is **3.2**.

| File | Purpose |
|---|---|
| [`archimate3.2-onto.ttl`](https://meta.linked.archi/archimate3/onto){:target="_blank"} | Element classes, abstract hierarchy, and 11 relationship types (three-declaration pattern) |
| [`archimate3.2-tax.ttl`](https://meta.linked.archi/archimate3/tax){:target="_blank"} | SKOS taxonomy classifying elements by layer and aspect |
| [`archimate3.2-metamodel.ttl`](https://meta.linked.archi/archimate3/metamodel){:target="_blank"} | Metamodel manifest aggregating all constituent resources |
| [`archimate3.2-relationship-shapes.ttl`](https://meta.linked.archi/archimate3/shapes){:target="_blank"} | Generated SHACL shapes for valid source/target pairs (from relationship matrix) |
| [`archimate3.2-relationship-tables.ttl`](https://meta.linked.archi/archimate3/relationship-tables){:target="_blank"} | The same tables as lookups: which relationships may go from which type to which, and which a modeller may draw directly; the potential derivation rules read them |
| [`archimate3.2-element-shapes.ttl`](https://meta.linked.archi/archimate3/element-shapes){:target="_blank"} | SHACL shapes for structural integrity: names, self-loops and cycles, junctions, attributes |
| [`archimate3.2-principle-shapes.ttl`](https://meta.linked.archi/archimate3/principle-shapes){:target="_blank"} | SHACL shapes for architecture governance principles |
| [`archimate3.2-derivation-rules.ttl`](https://meta.linked.archi/archimate3/derivation){:target="_blank"} | DR1–DR8 (valid) + PDR1–PDR12 (potential) derivation rules as SHACL Rules |
| [`archimate3.2-viewpoints.ttl`](https://meta.linked.archi/archimate3/viewpoints){:target="_blank"} | ArchiMate example viewpoints with allowed concepts and stakeholder targeting |
| [`archimate3.2-viewpoint-shapes.ttl`](https://meta.linked.archi/archimate3/viewpoint-shapes){:target="_blank"} | Viewpoint conformance: imports the rules from `core-shapes`, which states them once for every language |
| [`archimate3.2-reference-data.ttl`](https://meta.linked.archi/archimate3/reference-data){:target="_blank"} | Reference data (access types, influence strengths, etc.) |
| [`archimate3.2-reference-models.ttl`](https://meta.linked.archi/archimate3/reference-models){:target="_blank"} | Reference model definitions |
| [`archimate3.2-presentation-contexts.ttl`](https://meta.linked.archi/archimate3/presentation-contexts){:target="_blank"} | Presentation context schemes for stakeholder-specific views |
| [`archimate3.2-deliverable-templates.ttl`](https://meta.linked.archi/archimate3/deliverable-templates){:target="_blank"} | Deliverable template definitions |

The type-level mappings onto ArchiMate — from TOGAF, UAF, BPMN, LeanIX, Backstage and TIME, and from 3.2 to
4.0 — are in the repository's `crossmappings/` folder, one document per pair of languages. The manifest's
`arch:crossLanguageMappings` lists all seven; see
[Authoring Cross-Language Mappings](../authoring-crossmappings.md).

### Prerequisites

To author and validate a model, load the assets in this order (foundation first):

```
core/core-onto.ttl                                       # shared foundation (arch:*)
modelingLanguages/archimate/3.2/archimate3.2-onto.ttl    # elements + relationships
modelingLanguages/archimate/3.2/archimate3.2-tax.ttl     # SKOS taxonomy
modelingLanguages/archimate/3.2/archimate3.2-element-shapes.ttl
modelingLanguages/archimate/3.2/archimate3.2-relationship-shapes.ttl
modelingLanguages/archimate/3.2/archimate3.2-viewpoints.ttl
modelingLanguages/archimate/3.2/archimate3.2-metamodel.ttl  # the manifest (entry point)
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
@prefix am:      <https://meta.linked.archi/archimate3/onto#> .
@prefix amtax:   <https://meta.linked.archi/archimate3/tax#> .
@prefix amvp:    <https://meta.linked.archi/archimate3/viewpoints#> .
@prefix amrd:    <https://meta.linked.archi/archimate3/reference-data#> .
```

---

## Part 1 — The Language

ArchiMate 3.2 classifies every element along **two orthogonal dimensions**: by *aspect* (what kind of thing it is) and by *layer* (where it belongs). In Linked.Archi both dimensions are real, queryable structures — they are the `tax` SKOS concept scheme.

### By aspect — what kind of thing

ArchiMate 3.2 has four aspects, in this order ([`amtax:AspectOrder`](https://meta.linked.archi/archimate3/tax#AspectOrder){:target="_blank"}): structure, behaviour, motivation and composite. Structure and behaviour each hold narrower aspects, and a few element types belong to the aspect itself rather than to one of them: Resource, a structure that is neither active nor passive (§7.2); Capability, Value Stream and Course of Action, strategic behaviour; and Path, Communication Network and Distribution Network, active structure that is neither internal nor external.

![ArchiMate 3.2 Aspects](../../assets/diagrams/guide/archimate/archimate-3.2-modeling-guide/aspect-dimensions.svg)
*The four aspects of ArchiMate 3.2, in order, and the aspects within them.*

| Aspect | Within it | What it represents | Element types |
| --- | --- | --- | --- |
| [**Structure**](https://meta.linked.archi/archimate3/tax#StructureAspect){:target="_blank"} | [Internal active structure](https://meta.linked.archi/archimate3/tax#InternalActiveStructure){:target="_blank"} | What performs behaviour | [Business Actor](https://meta.linked.archi/archimate3/onto#BusinessActor){:target="_blank"}, [Business Role](https://meta.linked.archi/archimate3/onto#BusinessRole){:target="_blank"}, [Business Collaboration](https://meta.linked.archi/archimate3/onto#BusinessCollaboration){:target="_blank"}, [Application Component](https://meta.linked.archi/archimate3/onto#ApplicationComponent){:target="_blank"}, [Application Collaboration](https://meta.linked.archi/archimate3/onto#ApplicationCollaboration){:target="_blank"}, [Node](https://meta.linked.archi/archimate3/onto#Node){:target="_blank"}, [Device](https://meta.linked.archi/archimate3/onto#Device){:target="_blank"}, [System Software](https://meta.linked.archi/archimate3/onto#SystemSoftware){:target="_blank"}, [Technology Collaboration](https://meta.linked.archi/archimate3/onto#TechnologyCollaboration){:target="_blank"}, [Equipment](https://meta.linked.archi/archimate3/onto#Equipment){:target="_blank"}, [Facility](https://meta.linked.archi/archimate3/onto#Facility){:target="_blank"} |
| | [External active structure](https://meta.linked.archi/archimate3/tax#ExternalActiveStructure){:target="_blank"} | Where services are exposed | [Business Interface](https://meta.linked.archi/archimate3/onto#BusinessInterface){:target="_blank"}, [Application Interface](https://meta.linked.archi/archimate3/onto#ApplicationInterface){:target="_blank"}, [Technology Interface](https://meta.linked.archi/archimate3/onto#TechnologyInterface){:target="_blank"} |
| | [Active structure](https://meta.linked.archi/archimate3/tax#ActiveStructureAspect){:target="_blank"}, itself | What connects active structure | [Path](https://meta.linked.archi/archimate3/onto#Path){:target="_blank"}, [Communication Network](https://meta.linked.archi/archimate3/onto#CommunicationNetwork){:target="_blank"}, [Distribution Network](https://meta.linked.archi/archimate3/onto#DistributionNetwork){:target="_blank"} |
| | [Passive structure](https://meta.linked.archi/archimate3/tax#PassiveStructureAspect){:target="_blank"} | What behaviour acts on | [Business Object](https://meta.linked.archi/archimate3/onto#BusinessObject){:target="_blank"}, [Contract](https://meta.linked.archi/archimate3/onto#Contract){:target="_blank"}, [Representation](https://meta.linked.archi/archimate3/onto#Representation){:target="_blank"}, [Data Object](https://meta.linked.archi/archimate3/onto#DataObject){:target="_blank"}, [Artifact](https://meta.linked.archi/archimate3/onto#Artifact){:target="_blank"}, [Material](https://meta.linked.archi/archimate3/onto#Material){:target="_blank"}, [Deliverable](https://meta.linked.archi/archimate3/onto#Deliverable){:target="_blank"}, [Gap](https://meta.linked.archi/archimate3/onto#Gap){:target="_blank"} |
| | [Structure](https://meta.linked.archi/archimate3/tax#StructureAspect){:target="_blank"}, itself | Neither active nor passive | [Resource](https://meta.linked.archi/archimate3/onto#Resource){:target="_blank"} |
| [**Behaviour**](https://meta.linked.archi/archimate3/tax#BehaviorAspect){:target="_blank"} | [Internal behaviour](https://meta.linked.archi/archimate3/tax#InternalBehavior){:target="_blank"} | Units of activity | Business, Application and Technology [Process](https://meta.linked.archi/archimate3/onto#Process){:target="_blank"}, [Function](https://meta.linked.archi/archimate3/onto#Function){:target="_blank"} and [Interaction](https://meta.linked.archi/archimate3/onto#Interaction){:target="_blank"}; [Work Package](https://meta.linked.archi/archimate3/onto#WorkPackage){:target="_blank"} |
| | [External behaviour](https://meta.linked.archi/archimate3/tax#ExternalBehavior){:target="_blank"} | Behaviour exposed through interfaces | [Business Service](https://meta.linked.archi/archimate3/onto#BusinessService){:target="_blank"}, [Application Service](https://meta.linked.archi/archimate3/onto#ApplicationService){:target="_blank"}, [Technology Service](https://meta.linked.archi/archimate3/onto#TechnologyService){:target="_blank"} |
| | [Event](https://meta.linked.archi/archimate3/tax#EventAspect){:target="_blank"} | Instantaneous changes of state | [Business Event](https://meta.linked.archi/archimate3/onto#BusinessEvent){:target="_blank"}, [Application Event](https://meta.linked.archi/archimate3/onto#ApplicationEvent){:target="_blank"}, [Technology Event](https://meta.linked.archi/archimate3/onto#TechnologyEvent){:target="_blank"}, [Implementation Event](https://meta.linked.archi/archimate3/onto#ImplementationEvent){:target="_blank"} |
| | [Behaviour](https://meta.linked.archi/archimate3/tax#BehaviorAspect){:target="_blank"}, itself | Strategic behaviour | [Capability](https://meta.linked.archi/archimate3/onto#Capability){:target="_blank"}, [Value Stream](https://meta.linked.archi/archimate3/onto#ValueStream){:target="_blank"}, [Course of Action](https://meta.linked.archi/archimate3/onto#CourseOfAction){:target="_blank"} |
| [**Motivation**](https://meta.linked.archi/archimate3/tax#MotivationAspect){:target="_blank"} | | Why the architecture is as it is | [Stakeholder](https://meta.linked.archi/archimate3/onto#Stakeholder){:target="_blank"}, [Driver](https://meta.linked.archi/archimate3/onto#Driver){:target="_blank"}, [Assessment](https://meta.linked.archi/archimate3/onto#Assessment){:target="_blank"}, [Goal](https://meta.linked.archi/archimate3/onto#Goal){:target="_blank"}, [Outcome](https://meta.linked.archi/archimate3/onto#Outcome){:target="_blank"}, [Principle](https://meta.linked.archi/archimate3/onto#Principle){:target="_blank"}, [Requirement](https://meta.linked.archi/archimate3/onto#Requirement){:target="_blank"}, [Constraint](https://meta.linked.archi/archimate3/onto#Constraint){:target="_blank"}, [Meaning](https://meta.linked.archi/archimate3/onto#Meaning){:target="_blank"}, [Value](https://meta.linked.archi/archimate3/onto#Value){:target="_blank"} |
| [**Composite**](https://meta.linked.archi/archimate3/tax#CompositeAspect){:target="_blank"} | | Elements that combine aspects or layers | [Product](https://meta.linked.archi/archimate3/onto#Product){:target="_blank"}, [Grouping](https://meta.linked.archi/archimate3/onto#Grouping){:target="_blank"}, [Location](https://meta.linked.archi/archimate3/onto#Location){:target="_blank"}, [Plateau](https://meta.linked.archi/archimate3/onto#Plateau){:target="_blank"} |

### By layer — where it belongs

| Layer | Scope | Key elements |
| --- | --- | --- |
| [**Strategy**](https://meta.linked.archi/archimate3/tax#StrategyLayer){:target="_blank"} | Strategic planning | [Resource](https://meta.linked.archi/archimate3/onto#Resource){:target="_blank"}, [Capability](https://meta.linked.archi/archimate3/onto#Capability){:target="_blank"}, [Value Stream](https://meta.linked.archi/archimate3/onto#ValueStream){:target="_blank"}, [Course of Action](https://meta.linked.archi/archimate3/onto#CourseOfAction){:target="_blank"} |
| [**Business**](https://meta.linked.archi/archimate3/tax#BusinessLayer){:target="_blank"} | Business-specific | [Business Actor](https://meta.linked.archi/archimate3/onto#BusinessActor){:target="_blank"}, [Role](https://meta.linked.archi/archimate3/onto#BusinessRole){:target="_blank"}, [Process](https://meta.linked.archi/archimate3/onto#BusinessProcess){:target="_blank"}, [Function](https://meta.linked.archi/archimate3/onto#BusinessFunction){:target="_blank"}, [Service](https://meta.linked.archi/archimate3/onto#BusinessService){:target="_blank"}, [Event](https://meta.linked.archi/archimate3/onto#BusinessEvent){:target="_blank"}, [Object](https://meta.linked.archi/archimate3/onto#BusinessObject){:target="_blank"}, [Contract](https://meta.linked.archi/archimate3/onto#Contract){:target="_blank"}, [Representation](https://meta.linked.archi/archimate3/onto#Representation){:target="_blank"}, [Product](https://meta.linked.archi/archimate3/onto#Product){:target="_blank"} |
| [**Application**](https://meta.linked.archi/archimate3/tax#ApplicationLayer){:target="_blank"} | Software systems | [Application Component](https://meta.linked.archi/archimate3/onto#ApplicationComponent){:target="_blank"}, [Function](https://meta.linked.archi/archimate3/onto#ApplicationFunction){:target="_blank"}, [Service](https://meta.linked.archi/archimate3/onto#ApplicationService){:target="_blank"}, [Interaction](https://meta.linked.archi/archimate3/onto#ApplicationInteraction){:target="_blank"}, [Event](https://meta.linked.archi/archimate3/onto#ApplicationEvent){:target="_blank"}, [Data Object](https://meta.linked.archi/archimate3/onto#DataObject){:target="_blank"} |
| [**Technology**](https://meta.linked.archi/archimate3/tax#TechnologyLayer){:target="_blank"} | Infrastructure, physical estate included | [Node](https://meta.linked.archi/archimate3/onto#Node){:target="_blank"}, [Device](https://meta.linked.archi/archimate3/onto#Device){:target="_blank"}, [System Software](https://meta.linked.archi/archimate3/onto#SystemSoftware){:target="_blank"}, [Communication Network](https://meta.linked.archi/archimate3/onto#CommunicationNetwork){:target="_blank"}, [Path](https://meta.linked.archi/archimate3/onto#Path){:target="_blank"}, [Function](https://meta.linked.archi/archimate3/onto#TechnologyFunction){:target="_blank"}, [Process](https://meta.linked.archi/archimate3/onto#TechnologyProcess){:target="_blank"}, [Service](https://meta.linked.archi/archimate3/onto#TechnologyService){:target="_blank"}, [Artifact](https://meta.linked.archi/archimate3/onto#Artifact){:target="_blank"}; the physical elements [Equipment](https://meta.linked.archi/archimate3/onto#Equipment){:target="_blank"}, [Facility](https://meta.linked.archi/archimate3/onto#Facility){:target="_blank"}, [Distribution Network](https://meta.linked.archi/archimate3/onto#DistributionNetwork){:target="_blank"}, [Material](https://meta.linked.archi/archimate3/onto#Material){:target="_blank"} |
| [**Implementation & Migration**](https://meta.linked.archi/archimate3/tax#ImplementationAndMigrationLayer){:target="_blank"} | Change management | [Work Package](https://meta.linked.archi/archimate3/onto#WorkPackage){:target="_blank"}, [Deliverable](https://meta.linked.archi/archimate3/onto#Deliverable){:target="_blank"}, [Implementation Event](https://meta.linked.archi/archimate3/onto#ImplementationEvent){:target="_blank"}, [Plateau](https://meta.linked.archi/archimate3/onto#Plateau){:target="_blank"}, [Gap](https://meta.linked.archi/archimate3/onto#Gap){:target="_blank"} |

Motivation is no layer in ArchiMate 3.2 but an aspect: its elements — Stakeholder, Driver, Assessment, Goal, Outcome, Principle, Requirement, Constraint, Meaning, Value — are classified by aspect alone. Strategy is a layer only: its elements are structure (Resource, neither active nor passive) or behaviour (Capability, Value Stream, Course of Action), as §7 classifies them.

**The bridge — these dimensions are an asset.** Both dimensions are published as one SKOS concept scheme (`tax`). Each element is classified twice — once under a layer, once under an aspect — so a single SPARQL query can ask "every Behaviour element" *or* "every Technology-layer element" without enumerating types by hand. Each dimension is a concept — Layer and Aspect — its groups narrower than it; the order of the groups is kept apart, in an ISO 25964 thesaurus array that `iso-thes:superOrdinate` attaches to the dimension:

```turtle
@prefix amtax:    <https://meta.linked.archi/archimate3/tax#> .
@prefix iso-thes: <http://purl.org/iso25964/skos-thes#> .

# Two dimensions, top concepts of the scheme:
amtax:Layer  a skos:Concept ; skos:topConceptOf <https://meta.linked.archi/archimate3/tax#> .
amtax:Aspect a skos:Concept ; skos:topConceptOf <https://meta.linked.archi/archimate3/tax#> .

# The layers, in order:
amtax:LayerOrder a skos:OrderedCollection , iso-thes:ThesaurusArray ;
    iso-thes:superOrdinate amtax:Layer ;
    skos:memberList ( amtax:BusinessLayer amtax:ApplicationLayer amtax:TechnologyLayer
                      amtax:StrategyLayer amtax:ImplementationAndMigrationLayer ) .

# A layer lists the element types that are part of it (and names their abstract class):
amtax:BusinessLayer a skos:Concept ;
    skos:broader  amtax:Layer ;
    iso-thes:broaderGeneric amtax:Layer ;
    rdfs:seeAlso  am:BusinessLayerElement ;
    skos:narrower am:BusinessActor , am:BusinessRole , am:BusinessProcess , … ;
    iso-thes:narrowerPartitive am:BusinessActor , am:BusinessRole , am:BusinessProcess , … .

# … and so does an aspect — so "Business Process" is classified on BOTH dimensions:
amtax:InternalBehavior a skos:Concept ;
    skos:broader  amtax:BehaviorAspect ;
    iso-thes:broaderGeneric amtax:BehaviorAspect ;
    skos:narrower am:BusinessProcess , am:BusinessFunction , … ;
    iso-thes:narrowerPartitive am:BusinessProcess , am:BusinessFunction , … .
```

Each link also carries its ISO 25964 type next to the SKOS one ([DD-37](../design-decisions.md#dd-37-each-hierarchical-link-carries-its-iso-25964-type-an-element-type-is-part-of-its-domain-and-its-aspect)): a layer is a kind of Layer and an aspect a kind of Aspect (`iso-thes:broaderGeneric`), and an element type is part of its layer and of its aspect (`iso-thes:narrowerPartitive`). What kind of element it is, the OWL class says.


Note the `rdfs:seeAlso` bridge: the SKOS concept and the OWL class are kept as separate resources (Linked.Archi never *puns* an IRI as both). The class carries logical semantics for reasoners and shapes; the concept carries navigation for palettes and filters.

**The palette and the diagram — two orders.** The taxonomy also says how a tool presents the dimensions, and the manifest points to both lists. A palette groups element types by the dimensions of [`amtax:PaletteGrouping`](https://meta.linked.archi/archimate3/tax#PaletteGrouping){:target="_blank"} (`arch:paletteGrouping`): a section for each layer, in the order of `amtax:LayerOrder`, its element types in the order of their aspects, `amtax:AspectOrder`. Motivation elements, grouping and location belong to no layer, so each goes in the section of its aspect. Junctions belong to no layer or aspect: the taxonomy classifies them under [`amtax:Junction`](https://meta.linked.archi/archimate3/tax#Junction){:target="_blank"}, a top concept of their own, and a palette gives them a section after the others. A diagram laid out in bands follows [`amtax:DiagramGroupOrder`](https://meta.linked.archi/archimate3/tax#DiagramGroupOrder){:target="_blank"} (`arch:diagramGroupOrder`), which may mix the dimensions: the Motivation aspect at the top, then the strategy, business, application, technology, physical, and implementation and migration layers:

```turtle
amtax:PaletteGrouping a skos:OrderedCollection ;
    skos:memberList ( amtax:Layer amtax:Aspect ) .

amtax:DiagramGroupOrder a skos:OrderedCollection ;
    skos:memberList ( amtax:MotivationAspect amtax:StrategyLayer amtax:BusinessLayer
                      amtax:ApplicationLayer amtax:TechnologyLayer
                      amtax:ImplementationAndMigrationLayer ) .
```

### Element coverage (~62 types)

| Category | Count | Examples |
|---|---|---|
| [Motivation](https://meta.linked.archi/archimate3/tax#MotivationAspect){:target="_blank"} | 10 | [Stakeholder](https://meta.linked.archi/archimate3/onto#Stakeholder){:target="_blank"}, [Driver](https://meta.linked.archi/archimate3/onto#Driver){:target="_blank"}, [Assessment](https://meta.linked.archi/archimate3/onto#Assessment){:target="_blank"}, [Goal](https://meta.linked.archi/archimate3/onto#Goal){:target="_blank"}, [Outcome](https://meta.linked.archi/archimate3/onto#Outcome){:target="_blank"}, [Principle](https://meta.linked.archi/archimate3/onto#Principle){:target="_blank"}, [Requirement](https://meta.linked.archi/archimate3/onto#Requirement){:target="_blank"}, [Constraint](https://meta.linked.archi/archimate3/onto#Constraint){:target="_blank"}, [Meaning](https://meta.linked.archi/archimate3/onto#Meaning){:target="_blank"}, [Value](https://meta.linked.archi/archimate3/onto#Value){:target="_blank"} |
| [Strategy](https://meta.linked.archi/archimate3/tax#StrategyLayer){:target="_blank"} | 4 | [Resource](https://meta.linked.archi/archimate3/onto#Resource){:target="_blank"}, [Capability](https://meta.linked.archi/archimate3/onto#Capability){:target="_blank"}, [ValueStream](https://meta.linked.archi/archimate3/onto#ValueStream){:target="_blank"}, [CourseOfAction](https://meta.linked.archi/archimate3/onto#CourseOfAction){:target="_blank"} |
| [Business](https://meta.linked.archi/archimate3/tax#BusinessLayer){:target="_blank"} | 13 | [BusinessActor](https://meta.linked.archi/archimate3/onto#BusinessActor){:target="_blank"}, [BusinessRole](https://meta.linked.archi/archimate3/onto#BusinessRole){:target="_blank"}, [BusinessProcess](https://meta.linked.archi/archimate3/onto#BusinessProcess){:target="_blank"}, [BusinessService](https://meta.linked.archi/archimate3/onto#BusinessService){:target="_blank"}, [Product](https://meta.linked.archi/archimate3/onto#Product){:target="_blank"}, ... |
| [Application](https://meta.linked.archi/archimate3/tax#ApplicationLayer){:target="_blank"} | 9 | [ApplicationComponent](https://meta.linked.archi/archimate3/onto#ApplicationComponent){:target="_blank"}, [ApplicationFunction](https://meta.linked.archi/archimate3/onto#ApplicationFunction){:target="_blank"}, [ApplicationService](https://meta.linked.archi/archimate3/onto#ApplicationService){:target="_blank"}, [DataObject](https://meta.linked.archi/archimate3/onto#DataObject){:target="_blank"}, ... |
| [Technology](https://meta.linked.archi/archimate3/tax#TechnologyLayer){:target="_blank"} | 13 | [Node](https://meta.linked.archi/archimate3/onto#Node){:target="_blank"}, [Device](https://meta.linked.archi/archimate3/onto#Device){:target="_blank"}, [SystemSoftware](https://meta.linked.archi/archimate3/onto#SystemSoftware){:target="_blank"}, [TechnologyService](https://meta.linked.archi/archimate3/onto#TechnologyService){:target="_blank"}, [Artifact](https://meta.linked.archi/archimate3/onto#Artifact){:target="_blank"}, ... |
| [Technology](https://meta.linked.archi/archimate3/tax#TechnologyLayer){:target="_blank"} — physical elements | 4 | [Equipment](https://meta.linked.archi/archimate3/onto#Equipment){:target="_blank"}, [Facility](https://meta.linked.archi/archimate3/onto#Facility){:target="_blank"}, [DistributionNetwork](https://meta.linked.archi/archimate3/onto#DistributionNetwork){:target="_blank"}, [Material](https://meta.linked.archi/archimate3/onto#Material){:target="_blank"} |
| [Implementation & Migration](https://meta.linked.archi/archimate3/tax#ImplementationAndMigrationLayer){:target="_blank"} | 5 | [WorkPackage](https://meta.linked.archi/archimate3/onto#WorkPackage){:target="_blank"}, [Deliverable](https://meta.linked.archi/archimate3/onto#Deliverable){:target="_blank"}, [ImplementationEvent](https://meta.linked.archi/archimate3/onto#ImplementationEvent){:target="_blank"}, [Plateau](https://meta.linked.archi/archimate3/onto#Plateau){:target="_blank"}, [Gap](https://meta.linked.archi/archimate3/onto#Gap){:target="_blank"} |
| [Composite](https://meta.linked.archi/archimate3/tax#CompositeAspect){:target="_blank"} | 2 | [Grouping](https://meta.linked.archi/archimate3/onto#Grouping){:target="_blank"}, [Location](https://meta.linked.archi/archimate3/onto#Location){:target="_blank"} |
| Connectors | 2 | [Junction_And](https://meta.linked.archi/archimate3/onto#Junction_And){:target="_blank"}, [Junction_Or](https://meta.linked.archi/archimate3/onto#Junction_Or){:target="_blank"} |


### Elements by layer — OWL declarations

Each concrete element has dual parentage: abstract classes from the aspect and layer classification, plus `arch:Element` from the core ontology. Below, one representative OWL declaration per layer shows the pattern.

#### Motivation

| Element | Notation |
| --- | --- |
| [Stakeholder](https://meta.linked.archi/archimate3/onto#Stakeholder){:target="_blank"} | ![Stakeholder](https://meta.linked.archi/archimate3/icons/stakeholder.svg) |
| [Driver](https://meta.linked.archi/archimate3/onto#Driver){:target="_blank"} | ![Driver](https://meta.linked.archi/archimate3/icons/driver.svg) |
| [Assessment](https://meta.linked.archi/archimate3/onto#Assessment){:target="_blank"} | ![Assessment](https://meta.linked.archi/archimate3/icons/assessment.svg) |
| [Goal](https://meta.linked.archi/archimate3/onto#Goal){:target="_blank"} | ![Goal](https://meta.linked.archi/archimate3/icons/goal.svg) |
| [Outcome](https://meta.linked.archi/archimate3/onto#Outcome){:target="_blank"} | ![Outcome](https://meta.linked.archi/archimate3/icons/outcome.svg) |
| [Principle](https://meta.linked.archi/archimate3/onto#Principle){:target="_blank"} | ![Principle](https://meta.linked.archi/archimate3/icons/principle.svg) |
| [Requirement](https://meta.linked.archi/archimate3/onto#Requirement){:target="_blank"} | ![Requirement](https://meta.linked.archi/archimate3/icons/requirement.svg) |
| [Constraint](https://meta.linked.archi/archimate3/onto#Constraint){:target="_blank"} | ![Constraint](https://meta.linked.archi/archimate3/icons/constraint.svg) |
| [Meaning](https://meta.linked.archi/archimate3/onto#Meaning){:target="_blank"} | ![Meaning](https://meta.linked.archi/archimate3/icons/meaning.svg) |
| [Value](https://meta.linked.archi/archimate3/onto#Value){:target="_blank"} | ![Value](https://meta.linked.archi/archimate3/icons/value.svg) |

```turtle
am:Requirement a owl:Class ;
    rdfs:subClassOf am:MotivationElement , arch:Element ;
    skos:prefLabel "Requirement"@en ;
    skos:definition "A statement of need that must be realized by a system."@en ;
    dcterms:source <https://pubs.opengroup.org/architecture/archimate3-doc/ch-Motivation-Elements.html#sec-Requirement> ;
    arch:prefVisNotation "https://meta.linked.archi/archimate3/icons/requirement.svg" .
```

#### Strategy

| Element | Notation | Aspect |
| --- | --- | --- |
| [Resource](https://meta.linked.archi/archimate3/onto#Resource){:target="_blank"} | ![Resource](https://meta.linked.archi/archimate3/icons/resource.svg) | [Structure](https://meta.linked.archi/archimate3/tax#StructureAspect){:target="_blank"} — neither active nor passive |
| [Capability](https://meta.linked.archi/archimate3/onto#Capability){:target="_blank"} | ![Capability](https://meta.linked.archi/archimate3/icons/capability.svg) | [Behaviour](https://meta.linked.archi/archimate3/tax#BehaviorAspect){:target="_blank"} |
| [Value Stream](https://meta.linked.archi/archimate3/onto#ValueStream){:target="_blank"} | ![Value Stream](https://meta.linked.archi/archimate3/icons/value-stream.svg) | [Behaviour](https://meta.linked.archi/archimate3/tax#BehaviorAspect){:target="_blank"} |
| [Course of Action](https://meta.linked.archi/archimate3/onto#CourseOfAction){:target="_blank"} | ![Course of Action](https://meta.linked.archi/archimate3/icons/course-of-action.svg) | [Behaviour](https://meta.linked.archi/archimate3/tax#BehaviorAspect){:target="_blank"} |

```turtle
am:Capability a owl:Class ;
    rdfs:subClassOf am:StrategyLayerElement , am:InternalBehaviorElement , arch:Element ;
    skos:prefLabel "Capability"@en ;
    dcterms:source <https://pubs.opengroup.org/architecture/archimate3-doc/ch-Strategy-Layer.html#sec-Capability> ;
    arch:prefVisNotation "https://meta.linked.archi/archimate3/icons/capability.svg" .
```

#### Business

| Element | Notation | Aspect |
| --- | --- | --- |
| [Business Actor](https://meta.linked.archi/archimate3/onto#BusinessActor){:target="_blank"} | ![Business Actor](https://meta.linked.archi/archimate3/icons/business-actor.svg) | [Active Structure](https://meta.linked.archi/archimate3/tax#ActiveStructureAspect){:target="_blank"} |
| [Business Role](https://meta.linked.archi/archimate3/onto#BusinessRole){:target="_blank"} | ![Business Role](https://meta.linked.archi/archimate3/icons/business-role.svg) | [Active Structure](https://meta.linked.archi/archimate3/tax#ActiveStructureAspect){:target="_blank"} |
| [Business Process](https://meta.linked.archi/archimate3/onto#BusinessProcess){:target="_blank"} | ![Business Process](https://meta.linked.archi/archimate3/icons/business-process.svg) | [Behaviour](https://meta.linked.archi/archimate3/tax#BehaviorAspect){:target="_blank"} |
| [Business Function](https://meta.linked.archi/archimate3/onto#BusinessFunction){:target="_blank"} | ![Business Function](https://meta.linked.archi/archimate3/icons/business-function.svg) | [Behaviour](https://meta.linked.archi/archimate3/tax#BehaviorAspect){:target="_blank"} |
| [Business Service](https://meta.linked.archi/archimate3/onto#BusinessService){:target="_blank"} | ![Business Service](https://meta.linked.archi/archimate3/icons/business-service.svg) | [Behaviour](https://meta.linked.archi/archimate3/tax#BehaviorAspect){:target="_blank"} |
| [Business Object](https://meta.linked.archi/archimate3/onto#BusinessObject){:target="_blank"} | ![Business Object](https://meta.linked.archi/archimate3/icons/business-object.svg) | [Passive Structure](https://meta.linked.archi/archimate3/tax#PassiveStructureAspect){:target="_blank"} |
| [Product](https://meta.linked.archi/archimate3/onto#Product){:target="_blank"} | ![Product](https://meta.linked.archi/archimate3/icons/product.svg) | [Composite](https://meta.linked.archi/archimate3/tax#CompositeAspect){:target="_blank"} |

```turtle
am:BusinessProcess a owl:Class ;
    rdfs:subClassOf am:BusinessLayerElement , am:Process , arch:Element ;
    skos:prefLabel "BusinessProcess"@en ;
    dcterms:source <https://pubs.opengroup.org/architecture/archimate3-doc/ch-Business-Layer.html#sec-Business-Process> ;
    arch:prefVisNotation "https://meta.linked.archi/archimate3/icons/business-process.svg" .
```

#### Application

| Element | Notation | Aspect |
| --- | --- | --- |
| [Application Component](https://meta.linked.archi/archimate3/onto#ApplicationComponent){:target="_blank"} | ![Application Component](https://meta.linked.archi/archimate3/icons/application-component.svg) | [Active Structure](https://meta.linked.archi/archimate3/tax#ActiveStructureAspect){:target="_blank"} |
| [Application Function](https://meta.linked.archi/archimate3/onto#ApplicationFunction){:target="_blank"} | ![Application Function](https://meta.linked.archi/archimate3/icons/application-function.svg) | [Behaviour](https://meta.linked.archi/archimate3/tax#BehaviorAspect){:target="_blank"} |
| [Application Service](https://meta.linked.archi/archimate3/onto#ApplicationService){:target="_blank"} | ![Application Service](https://meta.linked.archi/archimate3/icons/application-service.svg) | [Behaviour](https://meta.linked.archi/archimate3/tax#BehaviorAspect){:target="_blank"} |
| [Data Object](https://meta.linked.archi/archimate3/onto#DataObject){:target="_blank"} | ![Data Object](https://meta.linked.archi/archimate3/icons/data-object.svg) | [Passive Structure](https://meta.linked.archi/archimate3/tax#PassiveStructureAspect){:target="_blank"} |

```turtle
am:ApplicationComponent a owl:Class ;
    rdfs:subClassOf am:ApplicationLayerElement , am:InternalActiveStructureElement , arch:Element ;
    skos:prefLabel "ApplicationComponent"@en ;
    dcterms:source <https://pubs.opengroup.org/architecture/archimate3-doc/ch-Application-Layer.html#sec-Application-Component> ;
    arch:prefVisNotation "https://meta.linked.archi/archimate3/icons/application-component.svg" .
```

#### Technology

| Element | Notation | Aspect |
| --- | --- | --- |
| [Node](https://meta.linked.archi/archimate3/onto#Node){:target="_blank"} | ![Node](https://meta.linked.archi/archimate3/icons/node.svg) | [Active Structure](https://meta.linked.archi/archimate3/tax#ActiveStructureAspect){:target="_blank"} |
| [Device](https://meta.linked.archi/archimate3/onto#Device){:target="_blank"} | ![Device](https://meta.linked.archi/archimate3/icons/device.svg) | [Active Structure](https://meta.linked.archi/archimate3/tax#ActiveStructureAspect){:target="_blank"} |
| [System Software](https://meta.linked.archi/archimate3/onto#SystemSoftware){:target="_blank"} | ![System Software](https://meta.linked.archi/archimate3/icons/system-software.svg) | [Active Structure](https://meta.linked.archi/archimate3/tax#ActiveStructureAspect){:target="_blank"} |
| [Artifact](https://meta.linked.archi/archimate3/onto#Artifact){:target="_blank"} | ![Artifact](https://meta.linked.archi/archimate3/icons/artifact.svg) | [Passive Structure](https://meta.linked.archi/archimate3/tax#PassiveStructureAspect){:target="_blank"} |

```turtle
am:Node a owl:Class ;
    rdfs:subClassOf am:TechnologyLayerElement , am:InternalActiveStructureElement , arch:Element ;
    skos:prefLabel "Node"@en ;
    dcterms:source <https://pubs.opengroup.org/architecture/archimate3-doc/ch-Technology-Layer.html#sec-Node> ;
    arch:prefVisNotation "https://meta.linked.archi/archimate3/icons/node.svg" .
```

#### Technology — physical elements

| Element | Notation | Aspect |
| --- | --- | --- |
| [Equipment](https://meta.linked.archi/archimate3/onto#Equipment){:target="_blank"} | ![Equipment](https://meta.linked.archi/archimate3/icons/equipment.svg) | [Active Structure](https://meta.linked.archi/archimate3/tax#ActiveStructureAspect){:target="_blank"} |
| [Facility](https://meta.linked.archi/archimate3/onto#Facility){:target="_blank"} | ![Facility](https://meta.linked.archi/archimate3/icons/facility.svg) | [Active Structure](https://meta.linked.archi/archimate3/tax#ActiveStructureAspect){:target="_blank"} |
| [Distribution Network](https://meta.linked.archi/archimate3/onto#DistributionNetwork){:target="_blank"} | ![Distribution Network](https://meta.linked.archi/archimate3/icons/distribution-network.svg) | [Active Structure](https://meta.linked.archi/archimate3/tax#ActiveStructureAspect){:target="_blank"} |
| [Material](https://meta.linked.archi/archimate3/onto#Material){:target="_blank"} | ![Material](https://meta.linked.archi/archimate3/icons/material.svg) | [Passive Structure](https://meta.linked.archi/archimate3/tax#PassiveStructureAspect){:target="_blank"} |

```turtle
am:Facility a owl:Class ;
    rdfs:subClassOf am:PhysicalLayerElement , am:InternalActiveStructureElement , arch:Element ;
    skos:prefLabel "Facility"@en ;
    dcterms:source <https://pubs.opengroup.org/architecture/archimate3-doc/ch-Technology-Layer.html#sec-Facility> ;
    arch:prefVisNotation "https://meta.linked.archi/archimate3/icons/facility.svg" .
```

#### Implementation & Migration

| Element | Notation | Aspect |
| --- | --- | --- |
| [Work Package](https://meta.linked.archi/archimate3/onto#WorkPackage){:target="_blank"} | ![Work Package](https://meta.linked.archi/archimate3/icons/work-package.svg) | [Behaviour](https://meta.linked.archi/archimate3/tax#BehaviorAspect){:target="_blank"} |
| [Deliverable](https://meta.linked.archi/archimate3/onto#Deliverable){:target="_blank"} | ![Deliverable](https://meta.linked.archi/archimate3/icons/deliverable.svg) | [Passive Structure](https://meta.linked.archi/archimate3/tax#PassiveStructureAspect){:target="_blank"} |
| [Implementation Event](https://meta.linked.archi/archimate3/onto#ImplementationEvent){:target="_blank"} | ![Implementation Event](https://meta.linked.archi/archimate3/icons/implementation-event.svg) | [Event](https://meta.linked.archi/archimate3/tax#EventAspect){:target="_blank"} |
| [Plateau](https://meta.linked.archi/archimate3/onto#Plateau){:target="_blank"} | ![Plateau](https://meta.linked.archi/archimate3/icons/plateau.svg) | [Composite](https://meta.linked.archi/archimate3/tax#CompositeAspect){:target="_blank"} |
| [Gap](https://meta.linked.archi/archimate3/onto#Gap){:target="_blank"} | ![Gap](https://meta.linked.archi/archimate3/icons/gap.svg) | [Composite](https://meta.linked.archi/archimate3/tax#CompositeAspect){:target="_blank"} |

```turtle
am:WorkPackage a owl:Class ;
    rdfs:subClassOf am:ImplementationAndMigrationLayerElement , am:InternalBehaviorElement , arch:Element ;
    skos:prefLabel "WorkPackage"@en ;
    dcterms:source <https://pubs.opengroup.org/architecture/archimate3-doc/ch-Implementation-and-Migration-Layer.html#sec-Work-Package> ;
    arch:prefVisNotation "https://meta.linked.archi/archimate3/icons/work-package.svg" .
```

### Abstract vs concrete classes

The two hierarchies are anchored by **abstract** classes — never instantiated directly. They exist so that queries, shapes, and tool palettes can generalize. Because `rdfs:subClassOf` carries monotonic inference, *anything* typed as `am:BusinessProcess` is automatically an `am:Process`, an `am:InternalBehaviorElement`, an `am:BusinessLayerElement`, and an `arch:Element` — without you asserting it.

| Abstract (by aspect) | Abstract (by layer) | Concrete examples |
| --- | --- | --- |
| [`BehaviorElement`](https://meta.linked.archi/archimate3/onto#BehaviorElement){:target="_blank"} | [`StrategyLayerElement`](https://meta.linked.archi/archimate3/onto#StrategyLayerElement){:target="_blank"} | [Capability](https://meta.linked.archi/archimate3/onto#Capability){:target="_blank"}, [Value Stream](https://meta.linked.archi/archimate3/onto#ValueStream){:target="_blank"}, [Course of Action](https://meta.linked.archi/archimate3/onto#CourseOfAction){:target="_blank"} |
| [`InternalBehaviorElement`](https://meta.linked.archi/archimate3/onto#InternalBehaviorElement){:target="_blank"} | [`BusinessLayerElement`](https://meta.linked.archi/archimate3/onto#BusinessLayerElement){:target="_blank"} | [Business Process](https://meta.linked.archi/archimate3/onto#BusinessProcess){:target="_blank"}, [Business Function](https://meta.linked.archi/archimate3/onto#BusinessFunction){:target="_blank"} |
| [`ActiveStructureElement`](https://meta.linked.archi/archimate3/onto#ActiveStructureElement){:target="_blank"} | [`ApplicationLayerElement`](https://meta.linked.archi/archimate3/onto#ApplicationLayerElement){:target="_blank"} | [Application Component](https://meta.linked.archi/archimate3/onto#ApplicationComponent){:target="_blank"}, [Application Interface](https://meta.linked.archi/archimate3/onto#ApplicationInterface){:target="_blank"} |
| [`InternalActiveStructureElement`](https://meta.linked.archi/archimate3/onto#InternalActiveStructureElement){:target="_blank"} | [`TechnologyLayerElement`](https://meta.linked.archi/archimate3/onto#TechnologyLayerElement){:target="_blank"} | [Node](https://meta.linked.archi/archimate3/onto#Node){:target="_blank"}, [Device](https://meta.linked.archi/archimate3/onto#Device){:target="_blank"}, [System Software](https://meta.linked.archi/archimate3/onto#SystemSoftware){:target="_blank"} — none of them a kind of another (§10.2) |
| [`InternalActiveStructureElement`](https://meta.linked.archi/archimate3/onto#InternalActiveStructureElement){:target="_blank"} | [`PhysicalLayerElement`](https://meta.linked.archi/archimate3/onto#PhysicalLayerElement){:target="_blank"}, a kind of [`TechnologyLayerElement`](https://meta.linked.archi/archimate3/onto#TechnologyLayerElement){:target="_blank"}: the physical elements, part of the Technology Layer | [Equipment](https://meta.linked.archi/archimate3/onto#Equipment){:target="_blank"}, [Facility](https://meta.linked.archi/archimate3/onto#Facility){:target="_blank"} |
| [`PassiveStructureElement`](https://meta.linked.archi/archimate3/onto#PassiveStructureElement){:target="_blank"} | [`ImplementationAndMigrationLayerElement`](https://meta.linked.archi/archimate3/onto#ImplementationAndMigrationLayerElement){:target="_blank"} | [Work Package](https://meta.linked.archi/archimate3/onto#WorkPackage){:target="_blank"}, [Deliverable](https://meta.linked.archi/archimate3/onto#Deliverable){:target="_blank"} |
| [`MotivationElement`](https://meta.linked.archi/archimate3/onto#MotivationElement){:target="_blank"} | | [Stakeholder](https://meta.linked.archi/archimate3/onto#Stakeholder){:target="_blank"}, [Driver](https://meta.linked.archi/archimate3/onto#Driver){:target="_blank"}, [Goal](https://meta.linked.archi/archimate3/onto#Goal){:target="_blank"}, [Constraint](https://meta.linked.archi/archimate3/onto#Constraint){:target="_blank"} |
| [`CompositeElement`](https://meta.linked.archi/archimate3/onto#CompositeElement){:target="_blank"} | | [Grouping](https://meta.linked.archi/archimate3/onto#Grouping){:target="_blank"}, [Location](https://meta.linked.archi/archimate3/onto#Location){:target="_blank"}, [Product](https://meta.linked.archi/archimate3/onto#Product){:target="_blank"} |
| [`Event`](https://meta.linked.archi/archimate3/onto#Event){:target="_blank"} | | [Business](https://meta.linked.archi/archimate3/onto#BusinessEvent){:target="_blank"}/[Application](https://meta.linked.archi/archimate3/onto#ApplicationEvent){:target="_blank"}/[Technology](https://meta.linked.archi/archimate3/onto#TechnologyEvent){:target="_blank"}/[Implementation Event](https://meta.linked.archi/archimate3/onto#ImplementationEvent){:target="_blank"} |
| [`Process`](https://meta.linked.archi/archimate3/onto#Process){:target="_blank"}, a kind of [`InternalBehaviorElement`](https://meta.linked.archi/archimate3/onto#InternalBehaviorElement){:target="_blank"} | | [Business](https://meta.linked.archi/archimate3/onto#BusinessProcess){:target="_blank"}/[Application](https://meta.linked.archi/archimate3/onto#ApplicationProcess){:target="_blank"}/[Technology Process](https://meta.linked.archi/archimate3/onto#TechnologyProcess){:target="_blank"} |
| [`Function`](https://meta.linked.archi/archimate3/onto#Function){:target="_blank"}, a kind of [`InternalBehaviorElement`](https://meta.linked.archi/archimate3/onto#InternalBehaviorElement){:target="_blank"} | | [Business](https://meta.linked.archi/archimate3/onto#BusinessFunction){:target="_blank"}/[Application](https://meta.linked.archi/archimate3/onto#ApplicationFunction){:target="_blank"}/[Technology Function](https://meta.linked.archi/archimate3/onto#TechnologyFunction){:target="_blank"} |

### Relationships (11 types)

![ArchiMate 3.2 Relationship Categories](../../assets/diagrams/guide/archimate/archimate-3.2-modeling-guide/relationship-categories.svg)
*Eleven relationship types organized by category.*

| Category | Relationship | Meaning |
|----------|-------------|---------|
| Structural | [**Composition**](https://meta.linked.archi/archimate3/onto#Composition){:target="_blank"} | Element consists of other elements |
| Structural | [**Aggregation**](https://meta.linked.archi/archimate3/onto#Aggregation){:target="_blank"} | Element combines other elements |
| Structural | [**Assignment**](https://meta.linked.archi/archimate3/onto#Assignment){:target="_blank"} | Active structure performs behaviour |
| Structural | [**Realization**](https://meta.linked.archi/archimate3/onto#Realization){:target="_blank"} | Element realizes another |
| Dependency | [**Serving**](https://meta.linked.archi/archimate3/onto#Serving){:target="_blank"} | Element provides functionality to another |
| Dependency | [**Access**](https://meta.linked.archi/archimate3/onto#Access){:target="_blank"} | Behaviour accesses passive structure |
| Dependency | [**Influence**](https://meta.linked.archi/archimate3/onto#Influence){:target="_blank"} | Element influences another (motivation) |
| Dependency | [**Association**](https://meta.linked.archi/archimate3/onto#Association){:target="_blank"} | Unspecified relationship |
| Dynamic | [**Triggering**](https://meta.linked.archi/archimate3/onto#Triggering){:target="_blank"} | Element triggers another |
| Dynamic | [**Flow**](https://meta.linked.archi/archimate3/onto#Flow){:target="_blank"} | Transfer of content between elements |
| Other | [**Specialization**](https://meta.linked.archi/archimate3/onto#Specialization){:target="_blank"} | Element is a specialization of another |

The categories are those of the specification's Chapter 5; Association is the weakest dependency relationship
(§5.2.4), not an "other" one. The taxonomy publishes them as the categories
of [Relationship](https://meta.linked.archi/archimate3/tax#Relationship){:target="_blank"}, each a
kind of relationship, in the specification's order,
[`amtax:RelationshipOrder`](https://meta.linked.archi/archimate3/tax#RelationshipOrder){:target="_blank"} — the order a
palette groups the relationship types in — and with the order of strength the derivation rules apply — weakest first, realization, assignment, aggregation,
composition for structural relationships, and association, influence, access, serving for dependency ones — as
[`amtax:StructuralStrength`](https://meta.linked.archi/archimate3/tax#StructuralStrength){:target="_blank"} and
[`amtax:DependencyStrength`](https://meta.linked.archi/archimate3/tax#DependencyStrength){:target="_blank"}. A palette lists each category's relationships strongest first, the specification's order, from the arrays under the categories — [`amtax:StructuralRelationshipOrder`](https://meta.linked.archi/archimate3/tax#StructuralRelationshipOrder){:target="_blank"}, `amtax:DependencyRelationshipOrder` and `amtax:DynamicRelationshipOrder`.

The taxonomy also gives the orders in which a modelling tool proposes relationships when you connect two elements,
the same as ArchiMate 4.0's, and the manifest names them (`arch:relationshipProposalOrder`). A tool proposes first
what the tables let you draw directly, then what they permit only as the conclusion of a derivation, then
association, the one to use where no other fits; within each, a relationship takes the place the most specific order
that lists it gives it.
[`amtax:ProposalOrder`](https://meta.linked.archi/archimate3/tax#ProposalOrder){:target="_blank"} applies to every
pair, the strongest first: composition, aggregation, assignment, realization, serving, access, influence, triggering,
flow, specialization, and association last. The others apply to kinds of element, named by the ontology's abstract
classes: between two behaviour elements triggering and flow come first, then composition and aggregation; from a
process, function or interaction to a service, realization; from internal active structure — an application
component to an application service, a node to a technology service — realization, then serving and assignment, all
of them derived there, while from an interface, which the tables let you assign to its service directly, assignment
stays first; between capabilities, value streams and courses of
action, realization and then serving; between two motivation elements, realization and then influence; to a meaning
or a value, association; and from a grouping, a location, a product or a plateau, aggregation. Two name element
types: composition between two capabilities, and aggregation from a collaboration to the elements that work
together in it. Across layers the tables give triggering, flow and serving between behaviour elements only as
derived, so what they permit directly comes first there: a technology process realizes a business process, a
technology event an application event.
This is Linked.Archi's modelling guidance, not the
specification's. What the metamodel draws is published with the relationship tables: the specification's metamodel
figures, edge by edge, as
[`amrt:drawsAssignment`](https://meta.linked.archi/archimate3/relationship-tables#drawsAssignment){:target="_blank"}
and its siblings beside the `permits…` lookups, each relationship citing the figures that draw it. The generic
figures hold within a layer: across layers the tables give a business process accessing a data object, or an
application process triggering a business process, only as derived, and the figures of the cross-layer chapter draw
what holds between layers. Figure 113 draws a work package realizing and influencing a requirement, which the
tables give only as derived; it is kept as drawn. What the figures draw is what the specification illustrates; a tool may say so,
and the order of proposal does not depend on it. For an application component and a data object, see *A component
and its data* below.

### The three-declaration relationship pattern

Every relationship type has **three** representations, because enterprise architecture needs both cheap graph traversal *and* rich relationship management. Using Serving as the example:

```turtle
## 1. Direct predicate — for fast SPARQL traversal and analytics
am:serves a owl:ObjectProperty ;
    skos:prefLabel "Serves"@en ;
    arch:domainIncludes am:ActiveStructureElement, am:BehaviorElement ;   # tooling hint, not a constraint
    arch:rangeIncludes  am:ActiveStructureElement, am:BehaviorElement .

## 2. Qualified relationship class — a reified resource carrying metadata, lifecycle, provenance
am:Serving a owl:Class ;
    rdfs:subClassOf arch:QualifiedRelationship ;
    arch:unqualifiedForm am:serves ;
    skos:prefLabel "Serving"@en .

## 3. Qualified property — navigates from a source to its qualified resource
am:qualifiedServing a owl:ObjectProperty ;
    rdfs:range am:Serving ;
    arch:unqualifiedForm am:serves .
```

**Why three?** The direct predicate (`am:serves`) answers "what serves what?" in one cheap triple pattern. But suppose the *same* component serves the *same* process in two different ways, each with its own lifecycle state and owner — a bare predicate cannot tell those edges apart. The qualified `am:Serving` resource can, because it is a thing in its own right with `arch:source`, `arch:target`, and any metadata you attach.

Relationship properties use `arch:domainIncludes`/`arch:rangeIncludes` (annotation properties) rather than `rdfs:domain`/`rdfs:range` (inference axioms). This provides tooling guidance without triggering unintended type inference. See the [Domain & Range Guide](../domain-range-guide.md) for the rationale.

Two relationships say more than their type on the **qualified** form:

- **Access** — the kind of access is the resource's class: `am:ReadAccess`, `am:WriteAccess` or
  `am:ReadWriteAccess`, subclasses of `am:Access`; an `am:Access` that is none of them is unspecified. Each kind is
  drawn with its own arrowheads. (`am:accessType` is deprecated in favour of these classes —
  [DD-31](../design-decisions.md#dd-31-a-look-per-kind-is-a-class-a-look-per-audience-is-a-notation-set).)
- `am:influenceStrength` on `am:Influence` — values `++`, `+`, `0`, `-`, `--`

A directed association is likewise an `am:DirectedAssociation`, a subclass of `am:Association`, drawn with a half
arrowhead at the target. The kinds share their class's predicate (`am:accesses`, `am:associatedWith`), so the
direct triple stays the same.

> **Rule of thumb:** write every relationship both ways — the **direct predicate** for traversal, and the **qualified resource**, the relationship itself, which carries anything said *about* it (provenance, lifecycle, multiple distinct edges, the kind of access, influence strength). Converters and modelling tools write both; a graph trimmed to the direct predicates is a projection for traversal. The full rationale is in the [Relationship Modelling Guide](../relationship-modeling-guide.md).

### The 11 relationship types — full summary

| Unqualified predicate | Qualified class | Qualified predicate | Category |
|---|---|---|---|
| [`am:composedOf`](https://meta.linked.archi/archimate3/onto#composedOf){:target="_blank"} | [`am:Composition`](https://meta.linked.archi/archimate3/onto#Composition){:target="_blank"} | [`am:qualifiedComposition`](https://meta.linked.archi/archimate3/onto#qualifiedComposition){:target="_blank"} | Structural |
| [`am:aggregates`](https://meta.linked.archi/archimate3/onto#aggregates){:target="_blank"} | [`am:Aggregation`](https://meta.linked.archi/archimate3/onto#Aggregation){:target="_blank"} | [`am:qualifiedAggregation`](https://meta.linked.archi/archimate3/onto#qualifiedAggregation){:target="_blank"} | Structural |
| [`am:assignedTo`](https://meta.linked.archi/archimate3/onto#assignedTo){:target="_blank"} | [`am:Assignment`](https://meta.linked.archi/archimate3/onto#Assignment){:target="_blank"} | [`am:qualifiedAssignment`](https://meta.linked.archi/archimate3/onto#qualifiedAssignment){:target="_blank"} | Structural |
| [`am:realizes`](https://meta.linked.archi/archimate3/onto#realizes){:target="_blank"} | [`am:Realization`](https://meta.linked.archi/archimate3/onto#Realization){:target="_blank"} | [`am:qualifiedRealization`](https://meta.linked.archi/archimate3/onto#qualifiedRealization){:target="_blank"} | Structural |
| [`am:serves`](https://meta.linked.archi/archimate3/onto#serves){:target="_blank"} | [`am:Serving`](https://meta.linked.archi/archimate3/onto#Serving){:target="_blank"} | [`am:qualifiedServing`](https://meta.linked.archi/archimate3/onto#qualifiedServing){:target="_blank"} | Dependency |
| [`am:accesses`](https://meta.linked.archi/archimate3/onto#accesses){:target="_blank"} | [`am:Access`](https://meta.linked.archi/archimate3/onto#Access){:target="_blank"} | [`am:qualifiedAccess`](https://meta.linked.archi/archimate3/onto#qualifiedAccess){:target="_blank"} | Dependency |
| [`am:influences`](https://meta.linked.archi/archimate3/onto#influences){:target="_blank"} | [`am:Influence`](https://meta.linked.archi/archimate3/onto#Influence){:target="_blank"} | [`am:qualifiedInfluence`](https://meta.linked.archi/archimate3/onto#qualifiedInfluence){:target="_blank"} | Dependency |
| [`am:associatedWith`](https://meta.linked.archi/archimate3/onto#associatedWith){:target="_blank"} | [`am:Association`](https://meta.linked.archi/archimate3/onto#Association){:target="_blank"} | [`am:qualifiedAssociation`](https://meta.linked.archi/archimate3/onto#qualifiedAssociation){:target="_blank"} | Dependency |
| [`am:triggers`](https://meta.linked.archi/archimate3/onto#triggers){:target="_blank"} | [`am:Triggering`](https://meta.linked.archi/archimate3/onto#Triggering){:target="_blank"} | [`am:qualifiedTriggering`](https://meta.linked.archi/archimate3/onto#qualifiedTriggering){:target="_blank"} | Dynamic |
| [`am:flowsTo`](https://meta.linked.archi/archimate3/onto#flowsTo){:target="_blank"} | [`am:Flow`](https://meta.linked.archi/archimate3/onto#Flow){:target="_blank"} | [`am:qualifiedFlow`](https://meta.linked.archi/archimate3/onto#qualifiedFlow){:target="_blank"} | Dynamic |
| [`am:specializes`](https://meta.linked.archi/archimate3/onto#specializes){:target="_blank"} | [`am:Specialization`](https://meta.linked.archi/archimate3/onto#Specialization){:target="_blank"} | [`am:qualifiedSpecialization`](https://meta.linked.archi/archimate3/onto#qualifiedSpecialization){:target="_blank"} | Other |

`am:ReadAccess`, `am:WriteAccess` and `am:ReadWriteAccess` are kinds of `am:Access`, and `am:DirectedAssociation` is a
kind of `am:Association`. Each shares its class's predicates.

---

## Part 2 — Authoring a Model

Everything from here on uses one running example, **NordFreight Logistics** — a Scandinavian freight company modernising its shipment-tracking platform and integrating with EU customs systems for post-Brexit trade compliance.

### Model header

A model is an `arch:Model` that declares which metamodel it conforms to:

```turtle
@prefix : <https://model.nordfreight.example/> .

:NordFreightModel
    a                             arch:Model ;
    skos:prefLabel                "NordFreight Logistics — Architecture Model (3.2)"@en ;
    arch:modelConformsToMetamodel <https://meta.linked.archi/archimate3/metamodel#ArchiMate3.2> ;
    dcterms:created               "2025-06-27"^^xsd:date .
```

### Element patterns

Each element needs only `rdf:type` and a language-tagged `skos:prefLabel` to be valid. In the model each also names the model it belongs to (`arch:inModel :NordFreightModel`), which the questions about a model read; it is left out below for brevity. Grouped by layer:

```turtle
## Motivation
:EUCustomsCompliance a am:Requirement ; skos:prefLabel "EU Customs Compliance"@en .
:NoDataOutsideEU a am:Constraint ; skos:prefLabel "No personal data outside EU"@en .
:OperationalEfficiency a am:Goal ; skos:prefLabel "Operational Efficiency"@en .
:ShipperStakeholder a am:Stakeholder ; skos:prefLabel "Shipper"@en .

## Strategy
:ShipmentTracking a am:Capability ; skos:prefLabel "Shipment Tracking"@en .
:FreightBooking a am:Capability ; skos:prefLabel "Freight Booking"@en .
:CustomsClearance a am:Capability ; skos:prefLabel "Customs Clearance"@en .

## Business
:BookingProcess a am:BusinessProcess ; skos:prefLabel "Booking Process"@en .
:TrackingService a am:BusinessService ; skos:prefLabel "Shipment Tracking Service"@en .
:FreightOperations a am:BusinessRole ; skos:prefLabel "Freight Operations"@en .
:Shipment a am:BusinessObject ; skos:prefLabel "Shipment"@en .

## Application — Functions (behaviour performed by components)
:BookingFunction a am:ApplicationFunction ; skos:prefLabel "Booking Function"@en .
:TrackingFunction a am:ApplicationFunction ; skos:prefLabel "Tracking Function"@en .
:CustomsFunction a am:ApplicationFunction ; skos:prefLabel "Customs Processing"@en .

## Application — Services (exposed to consumers)
:BookingAppService a am:ApplicationService ; skos:prefLabel "Booking Service"@en .

## Application — Components (active structure)
:TMS a am:ApplicationComponent ; skos:prefLabel "Transport Management System"@en .
:TrackingPortal a am:ApplicationComponent ; skos:prefLabel "Tracking Portal"@en .
:CustomsGateway a am:ApplicationComponent ; skos:prefLabel "Customs Gateway"@en .
:ShipmentData a am:DataObject ; skos:prefLabel "Shipment Data"@en .

## Technology
:AzureCloud a am:Node ; skos:prefLabel "Azure North Europe"@en .
:K8sCluster a am:SystemSoftware ; skos:prefLabel "AKS Kubernetes Cluster"@en .
:IoTGateway a am:Device ; skos:prefLabel "IoT Tracking Gateway"@en .

## Physical
:NordicHub a am:Facility ; skos:prefLabel "Oslo Logistics Hub"@en .
:TruckFleet a am:Equipment ; skos:prefLabel "Truck Fleet"@en .
:RoadNetwork a am:DistributionNetwork ; skos:prefLabel "Nordic Road Network"@en .

## Implementation & Migration
:PlatformModernisation a am:WorkPackage ; skos:prefLabel "Platform Modernisation"@en .
:TargetState a am:Plateau ; skos:prefLabel "Target Architecture 2027"@en .
:GoLive a am:ImplementationEvent ; skos:prefLabel "Platform Go-Live"@en .
:TrackingGap a am:Gap ; skos:prefLabel "Real-time Tracking Gap"@en .
```

### Relationship patterns

The relationships, written here as their direct predicates — in the model each also has its qualified resource, as converters and modelling tools write it:

```turtle
## Assignment — active structure performs behaviour
:FreightOperations am:assignedTo :BookingProcess .

## Application layer — the proper Component → Function → Service → Consumer pattern
:TMS               am:assignedTo :BookingFunction .      # component performs function
:BookingFunction   am:realizes   :BookingAppService .    # function provides service
:BookingAppService am:serves     :FreightOperations .    # service serves the role

:TrackingPortal    am:assignedTo :TrackingFunction .
:TrackingFunction  am:realizes   :TrackingService .
:TrackingService   am:serves     :FreightOperations .

:CustomsGateway    am:assignedTo :CustomsFunction .      # component performs function
:CustomsFunction   am:realizes   :CustomsClearance .     # function realizes capability directly

## Realization — process/service realizes capability
:BookingProcess    am:realizes :FreightBooking .
:TrackingService   am:realizes :ShipmentTracking .

## Serving — technology layer (valid: infra serves component)
:K8sCluster       am:serves :TMS .
:AzureCloud       am:serves :K8sCluster .

## Access
:BookingProcess am:accesses :Shipment .
:TMS            am:accesses :ShipmentData .   # the component uses the data (derived: component → function → data)

## Structural + dynamic
:AzureCloud           am:composedOf :K8sCluster .
:NordicHub            am:composedOf :TruckFleet .
:TMS                  am:flowsTo    :CustomsGateway .
:BookingProcess       am:triggers   :TrackingService .
:GoLive               am:triggers   :TargetState .
:CustomsGateway  am:realizes :EUCustomsCompliance .
:TMS      am:realizes :NoDataOutsideEU .
:PlatformModernisation am:aggregates :TargetState .
:TrackingGap          am:associatedWith :PlatformModernisation .
```

**A component and its data.** In 3.2 an application component relates to a data object by Access, which the
relationship tables permit only as the conclusion of a derivation: the component is assigned to a function that
accesses the data. There is no assignment from a component to a data object; 3.2 assigns passive structure only to
deploy an artifact on a device or system software, or to store material with equipment. ArchiMate 4.0 adds one — the
component as the system of record for the data — and draws it in its metamodel, so a tool following the 4.0 tables
proposes Assignment there and Access only second. See
[Assignment to passive structure](archimate-3.2-vs-4.0.md#10-relationship-changes) in the comparison.

### Read one fragment three ways

Here is the *Customs Gateway* corner of the model — as a diagram, as direct predicates, and as a qualified resource:

![NordFreight Customs Gateway Fragment](../../assets/diagrams/guide/archimate/archimate-3.2-modeling-guide/customs-gateway-fragment.svg)
*The Customs Gateway corner — component realizes requirement, component assigned to function, function realizes capability, flow from TMS.*
<small>[View source model](../../assets/diagrams/guide/archimate/archimate-3.2-modeling-guide/customs-gateway-fragment.ttl) · [Try it out ▶](../../demos/playground-ttl.html?ttl=https://meta.linked.archi/docs/assets/diagrams/guide/archimate/archimate-3.2-modeling-guide/customs-gateway-fragment.ttl){:target="_blank"}</small>

```turtle
# Direct predicates (the diagram, literally)
:CustomsGateway am:realizes :EUCustomsCompliance .
:CustomsGateway      am:assignedTo :CustomsFunction .
:CustomsFunction     am:realizes   :CustomsClearance .
:TMS                 am:flowsTo    :CustomsGateway .

# The assignment's resource, carrying why and since when
:cg-assigned-customs-fn a am:Assignment ;
    arch:source :CustomsGateway ;
    arch:target :CustomsFunction ;
    arch:lifecycleState "planned" ;
    dcterms:created "2025-06-27"^^xsd:date ;
    rdf:reifies <<( :CustomsGateway am:assignedTo :CustomsFunction )>> .
```

### A cross-layer view

![NordFreight Cross-Layer View](../../assets/diagrams/guide/archimate/archimate-3.2-modeling-guide/nordfreight-cross-layer-view.svg)
*A cross-layer architecture view spanning motivation, strategy, business, application, and technology.*
<small>[View source model](../../assets/diagrams/guide/archimate/archimate-3.2-modeling-guide/nordfreight-cross-layer-view.ttl) · [Try it out ▶](../../demos/playground-ttl.html?ttl=https://meta.linked.archi/docs/assets/diagrams/guide/archimate/archimate-3.2-modeling-guide/nordfreight-cross-layer-view.ttl){:target="_blank"}</small>

This view conforms to the **Layered Viewpoint** — we will make that conformance checkable in Part 5.


---

## Part 3 — Validating the Model with SHACL

ArchiMate semantics that *constrain* a model live in SHACL, not OWL. This is deliberate: OWL works under the open-world assumption (a missing fact is merely unknown), whereas governance needs the closed-world opposite — "every Application Component **must** have an owner" should be a checkable rule whose violation is an *error*, not an invitation to infer a missing owner. The manifest publishes four shape families, each answering a different question.

### 3.1 Element validation (`element-shapes`)

*Are the elements well-formed?* 14 shapes, most of them SPARQL-based, for what the relationship tables cannot express: every element has a label; no element composes, aggregates or specializes itself, or forms a cycle; a part belongs to one whole; the relationships at a junction are of one type; attribute values; and, as warnings, serving that runs down the layers, a gap with no plateau, a deep specialization chain. Which element types a relationship may connect is the relationship shapes' alone (3.2 below). The simplest shape:

```turtle
am:ElementShape a sh:NodeShape ;
    sh:targetClass arch:Element ;
    sh:property [
        sh:path skos:prefLabel ;
        sh:minCount 1 ;
        sh:datatype rdf:langString ;
        sh:message "Every element must have at least one language-tagged skos:prefLabel."@en ;
    ] .
```

Passing: `:TMS a am:ApplicationComponent ; skos:prefLabel "Transport Management System"@en .`

Failing, and the report it produces:

```turtle
# Offending data
:Orphan a am:ApplicationComponent .     # no prefLabel

# sh:ValidationReport
[ a sh:ValidationResult ;
  sh:focusNode      :Orphan ;
  sh:resultPath     skos:prefLabel ;
  sh:sourceShape    am:ElementShape ;
  sh:resultSeverity sh:Violation ;
  sh:resultMessage  "Every element must have at least one language-tagged skos:prefLabel."@en ] .
```

### 3.2 Relationship-validity validation (`relationship-shapes`)

*Is this edge legal?* ArchiMate's relationship rules state which element types may connect via which relationship — the validity matrix in Appendix B of the specification. Linked.Archi **generates SHACL** from that matrix (via the Archi tool's relationship matrix), covering 10,484 valid pairs across the 11 relationship types. For example, Assignment runs from an active-structure element to a behaviour element:

```turtle
am:AssignmentValidityShape a sh:NodeShape ;
    sh:targetSubjectsOf am:assignedTo ;
    sh:class am:ActiveStructureElement ;
    sh:property [
        sh:path am:assignedTo ;
        sh:class am:BehaviorElement ;
        sh:message "Assignment must run from an Active Structure element to a Behavior element."@en ;
    ] .
```

`:FreightOperations am:assignedTo :BookingProcess` passes (BusinessRole → BusinessProcess). The following fails, because a Data Object is passive structure, not behaviour:

```turtle
:ShipmentData am:assignedTo :BookingProcess .   # ✗ source is passive structure
# → sh:ValidationResult: "Assignment must run from an Active Structure element to a Behavior element."
```

> The same tables are published a second time, as lookups, in `archimate3.2-relationship-tables.ttl` — `am:Artifact amrt:permitsRealization am:DataObject , …` — generated from the same matrix for another use: the shapes validate, and the tables answer *may this relationship go from this type to that one?* with one triple pattern. The tables also keep the specification's case: upper case permitted directly — a relationship a modeller may draw, `amrt:permitsDirectRealization` (an artifact may realize a data object) — lower case only as the conclusion of a derivation (a node may realize a business process, but only by derivation: `amrt:permitsRealization`, not `amrt:permitsDirectRealization`).

### 3.3 Principle validation (`principle-shapes`)

*Does the model satisfy our governance rules?* This is where SHACL becomes **architecture compliance as code** — rules you run in CI/CD on every commit, not in a quarterly review. 20 shapes encoding governance principles: redundancy avoidance, single source of truth, stewardship, separation of concerns, service orientation, completeness, and motivation alignment.

A completeness principle — every Capability must be realized by at least one core element:

```turtle
am:CapabilityRealizationPrinciple a sh:NodeShape ;
    sh:targetClass am:Capability ;
    sh:sparql [
        sh:message "Every Capability must be realized by at least one Business Process or Application Service."@en ;
        sh:select """
            SELECT $this WHERE {
                FILTER NOT EXISTS { ?x am:realizes $this }
            }
        """ ;
    ] .
```

Against NordFreight as authored, `:FreightBooking` passes (`:BookingProcess am:realizes :FreightBooking`); a capability with no realizing element is flagged.

### 3.4 Viewpoint conformance (`viewpoint-shapes`)

*Does this view show only what its viewpoint allows?* A `arch:View` that declares conformance to a viewpoint can be checked against the element types that viewpoint permits — data-driven, reading the viewpoint definition from the graph. (See Part 5 for the viewpoint definitions this checks against.) The rules use no ArchiMate term, so they are in `core-shapes` — `archsh:ViewElementConformanceShape` and four others — and judge custom viewpoints and other frameworks' alike; the ArchiMate `viewpoint-shapes` document imports them.

### Running it

Validate NordFreight against all shape families in one pass, these as the shapes graph:

```text
data:   nordfreight-3.2-model.ttl
shapes: core/core-shapes.ttl
        modelingLanguages/archimate/3.2/archimate3.2-element-shapes.ttl
        modelingLanguages/archimate/3.2/archimate3.2-relationship-shapes.ttl
        modelingLanguages/archimate/3.2/archimate3.2-principle-shapes.ttl
```

You now understand every file in it: element well-formedness, relationship legality, and governance principles, in one pass — and, since `core-shapes` carries them, viewpoint conformance too.

---

## Part 4 — Deriving and Inferring New Facts with SPARQL Rules

A model states some relationships explicitly; many more are *implied*. ArchiMate's derivation rules say that a valid chain of relationships permits a derived relationship between its endpoints. In Linked.Archi these are `sh:SPARQLRule`s, and every derived fact is annotated with provenance (PROV-O) and a **certainty** — *valid* (DR1–DR8: derived relationship is always valid) or *potential* (PDR1–PDR12: may be valid depending on context) — so inferred knowledge never silently masquerades as asserted knowledge.

### Derivation rule inventory

| ID | Type | Chain pattern | Derived relationship |
|---|---|---|---|
| DR1–DR8 | Valid | Asserted chains guaranteed to produce valid edges | [Realization](https://meta.linked.archi/archimate3/onto#Realization){:target="_blank"}, [Serving](https://meta.linked.archi/archimate3/onto#Serving){:target="_blank"}, [Assignment](https://meta.linked.archi/archimate3/onto#Assignment){:target="_blank"}, etc. |
| PDR1–PDR12 | Potential | Chains that *may* produce valid edges depending on context | Various — require human review |

### One derivation rule

If an Application Component is *assigned to* an Application Function, and that function *realizes* a service, then the component *realizes* the service. That is the specification's DR2: two structural relationships in line give the weaker of the two (realization is weaker than assignment). The published rule, with the restrictions of Appendix B.4 abridged:

```turtle
@prefix amderiv: <https://meta.linked.archi/archimate3/derivation#> .

amderiv:DR2-DerivationBetweenStructuralRelationships a sh:NodeShape ;
    sh:targetClass arch:ModelConcept ;
    sh:rule amderiv:DR2 .

amderiv:DR2 a sh:SPARQLRule , prov:Plan ;
    skos:prefLabel "DR2: Derivation between structural relationships"@en ;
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
            VALUES (?s ?sStrength) { (am:realizes 1) (am:assignedTo 2) (am:aggregates 3) (am:composedOf 4) }
            VALUES (?t ?tStrength) { (am:realizes 1) (am:assignedTo 2) (am:aggregates 3) (am:composedOf 4) }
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
            …
        }
    """ .
```

The file implements all twenty rules of Appendix B — DR1–DR8, valid in any model, and PDR1–PDR12, potential, for the modeller to confirm — generated from the same definitions as the [ArchiMate 4.0 rules](archimate-4.0-modeling-guide.md#part-4-deriving-and-inferring-new-facts-with-sparql-rules), which explains them in detail: a valid rule derives a statement — the triple, its qualified predicate and its resource — and a potential rule a proposition — the resource alone, reifying the triple without asserting it, which a modeller confirms by asserting the triple — and the resource carries its certainty and provenance: its premises, and the derivation activity that generated it, whose plan is the rule and which is part of the run that produced it — recorded by what ran the rules, la-gram, a pipeline or any other application, with its agent and when it ran; derivations are kept in a graph of their own in a store, or beside the model in a file; a rule derives only from relationships whose triple is asserted, in the model or by a valid derivation; a potential rule derives only what the relationship tables permit (`archimate3.2-relationship-tables.ttl`, loaded with the model); and the file also carries a validation shape, `amderiv:DerivationRestrictions`, for derivations from elsewhere.

3.2's Appendix B differs from 4.0's in two places, and the rules follow it: PDR12 also takes a grouping's *composition* ("with S being Aggregation or Composition"), and a grouping, location or plateau may have a derived composition to a relationship as well as an aggregation.

### Before and after

![NordFreight — Derivation Example](../../assets/diagrams/guide/archimate/archimate-3.2-modeling-guide/derivation.svg)
*The red edge (TMS realizes Tracking Service) is derived from the chain: TMS assigned to Tracking Function, Tracking Function realizes Tracking Service.*
<small>[View source model](../../assets/diagrams/guide/archimate/archimate-3.2-modeling-guide/derivation.ttl) · [Try it out ▶](../../demos/playground-ttl.html?ttl=https://meta.linked.archi/docs/assets/diagrams/guide/archimate/archimate-3.2-modeling-guide/derivation.ttl){:target="_blank"}</small>

The rule derives the edge as a statement — its triple, its qualified predicate and its resource — and the derivation activity that generated it, with DR2 as its plan:

```turtle
@base <https://meta.linked.archi/examples/nordfreight/> .    # NordFreight's namespace

:TMS am:realizes :TrackingService .
:TMS am:qualifiedRealization <relationship/9cef196a5c4ddc684061> .
<relationship/9cef196a5c4ddc684061> a am:Realization ;
    arch:source :TMS ;
    arch:target :TrackingService ;
    rdf:reifies <<( :TMS am:realizes :TrackingService )>> ;
    amderiv:derivationCertainty amderiv:Valid ;
    prov:wasDerivedFrom :qr-TMS-assignedTo-TrackingFunction ,
                        :qr-TrackingFunction-realizes-TrackingService ;
    prov:wasGeneratedBy <relationship/9cef196a5c4ddc684061/activity> .

<relationship/9cef196a5c4ddc684061/activity> a prov:Activity ;
    prov:qualifiedAssociation <relationship/9cef196a5c4ddc684061/activity/association> .
<relationship/9cef196a5c4ddc684061/activity/association> a prov:Association ;
    prov:hadPlan amderiv:DR2 .

# The premises, asserted: each its triple, qualified predicate and resource.
:TMS am:assignedTo :TrackingFunction .
:TMS am:qualifiedAssignment :qr-TMS-assignedTo-TrackingFunction .
:qr-TMS-assignedTo-TrackingFunction a am:Assignment ;
    arch:source :TMS ; arch:target :TrackingFunction ;
    rdf:reifies <<( :TMS am:assignedTo :TrackingFunction )>> .

:TrackingFunction am:realizes :TrackingService .
:TrackingFunction am:qualifiedRealization :qr-TrackingFunction-realizes-TrackingService .
:qr-TrackingFunction-realizes-TrackingService a am:Realization ;
    arch:source :TrackingFunction ; arch:target :TrackingService ;
    rdf:reifies <<( :TrackingFunction am:realizes :TrackingService )>> .
```

Here, as in a file, the derivation sits beside the model, told apart by its resource; in a store it is kept in a graph of its own, which tells what was stated from what holds. Either way, what ran the rules records its run. The 4.0 guide shows both, with examples: [Which Rule, and What Ran It](archimate-4.0-modeling-guide.md#which-rule-and-what-ran-it) and [Where Derivations Are Kept](archimate-4.0-modeling-guide.md#where-derivations-are-kept).

### SPARQL Queries for Impact Analysis

Run any of these queries against the loaded model — each is standalone and answers a common architecture question:

```sparql
# 1. List every Application Component
PREFIX am:   <https://meta.linked.archi/archimate3/onto#>
PREFIX skos: <http://www.w3.org/2004/02/skos/core#>
SELECT ?c ?label WHERE {
    ?c a am:ApplicationComponent ; skos:prefLabel ?label .
}
```

```sparql
# 2. Capabilities with no realizing element (a gap-finder)
SELECT ?cap WHERE {
    ?cap a am:Capability .
    FILTER NOT EXISTS { ?x am:realizes ?cap }
}
```

```sparql
# 3. All Realization edges, labelled by how we know them (stated vs derived)
SELECT ?source ?target ?holds ?certainty WHERE {
    ?r a am:Realization ; arch:source ?source ; arch:target ?target .
    BIND(EXISTS { ?source am:realizes ?target } AS ?holds)      # its triple asserted: stated, derived as valid, or confirmed
    OPTIONAL { ?r amderiv:derivationCertainty ?certainty }      # bound ⇒ derived; unbound ⇒ stated
}
```

```sparql
# 4. Impact analysis — which capabilities ride on a given technology node?
SELECT DISTINCT ?capability WHERE {
    :AzureCloud (am:serves|am:composedOf|am:realizes|am:assignedTo)+ ?capability .
    ?capability a am:Capability .
}
```

Query 4 makes *"what breaks if we retire this node?"* a property-path question rather than a week of manual tracing.

The published ArchiMate questions take the lazy way where they ask what serves, realizes, is assigned to or triggers what. Each follows the chains the valid rules follow — structural relationships in line (DR 2); a dependency or a flow after them, and opposing structural relationships after it (DR 3 to DR 6); triggering through structural relationships and further triggering (DR 5, DR 7, DR 8) — anchored on the relationship it asks about:

```sparql
# What realizes each capability: directly, or as DR 2 derives it
?from am:realizes ?to .
?realizer (am:composedOf|am:aggregates|am:assignedTo|am:realizes)* ?from .
?to (am:composedOf|am:aggregates|am:assignedTo|am:realizes)* ?capability .
```

A question then answers the same with the derivations loaded, each one hop, as without them, and never with a potential derivation, which asserts no triple. A path does not apply the restrictions between domains of Appendix B.4, which the rules do: a question whose ends could cross one restricts them itself, as *Who is responsible for what?* asks only of active structure.

Four questions do not walk, as on a large model the walk is too slow to answer in a modelling tool: *Which applications depend on which?*, *Which application components run on no technology?*, *How does each requirement trace to goals and to the elements that realize it?* and *Which capabilities does nothing realize?* follow a few fixed steps, and a longer chain only once the derivations are loaded, each derivation then one hop.

What the potential rules propose has questions of its own, which answer when the derivations are loaded: *Where could the model be more concrete?* lists the potential derivations no modeller has confirmed, with the rule that proposed each, and *Which relationships give rise to the most potential derivations?* ranks the stated relationships they rest on — often one drawn to a whole where a part is meant, the place to model more precisely.


---

## Part 5 — Viewpoints and Generating Presentations

A model is one source of truth; stakeholders need many tailored views of it. Linked.Archi separates **viewpoints** (the specification of a kind of view), **presentation contexts** (how a view is styled and filtered for an audience), and **deliverable templates** (SPARQL-driven documents) — all generated from the single model.

### Viewpoints as first-class resources

A viewpoint is an `arch:Viewpoint` individual that names the element types it admits, the stakeholders it targets, the concerns it frames and its purposes, as the specification's table for it states (Appendix C). The 25 viewpoints are grouped twice, as SKOS — by the specification's categories and by the scope their tables state:

```turtle
amvp:LayeredViewpoint a arch:Viewpoint ;
    skos:prefLabel "Layered Viewpoint"@en ;
    arch:includesConcept am:BusinessActor , am:BusinessRole , am:ApplicationComponent , am:Node , … ;
                         # every core element, and Grouping and the two junctions
    arch:targetsStakeholder amvp:EnterpriseArchitect , amvp:ProcessArchitect , amvp:ApplicationArchitect ,
                            amvp:InfrastructureArchitect , amvp:DomainArchitect ;
    arch:viewpointFramesConcern amvp:Consistency , amvp:ReductionOfComplexity , amvp:ImpactOfChange ,
                                amvp:Flexibility ;
    arch:viewpointHasPurpose amvp:Designing , amvp:Deciding , amvp:Informing ;
    skos:broader amvp:CompositionViewpoints , amvp:MultipleLayersMultipleAspects .
```

A `arch:View` declares conformance to one viewpoint — and that conformance is exactly what the `viewpoint-shapes` from Part 3.4 check:

```turtle
:NordFreightLayeredView a arch:View ;
    skos:prefLabel "NordFreight Layered View"@en ;
    arch:viewConformsToViewpoint amvp:LayeredViewpoint .
```

Selected viewpoints (the full catalogue is the SKOS `ViewpointCatalog`):

| Viewpoint | Focus |
|-----------|-------|
| [Organization](https://meta.linked.archi/archimate3/viewpoints#OrganizationViewpoint){:target="_blank"} | Business actors, roles, collaborations |
| [Application Cooperation](https://meta.linked.archi/archimate3/viewpoints#ApplicationCooperationViewpoint){:target="_blank"} | Application components and their interactions |
| [Application Usage](https://meta.linked.archi/archimate3/viewpoints#ApplicationUsageViewpoint){:target="_blank"} | How applications support business processes |
| [Technology](https://meta.linked.archi/archimate3/viewpoints#TechnologyViewpoint){:target="_blank"} | Nodes, devices, system software, networks |
| [Implementation & Deployment](https://meta.linked.archi/archimate3/viewpoints#ImplementationAndDeploymentViewpoint){:target="_blank"} | Artifacts deployed on technology infrastructure |
| [Information Structure](https://meta.linked.archi/archimate3/viewpoints#InformationStructureViewpoint){:target="_blank"} | Business and data objects |
| [Service Realization](https://meta.linked.archi/archimate3/viewpoints#ServiceRealizationViewpoint){:target="_blank"} | How services are realized by processes and active structure |
| [Goal Realization](https://meta.linked.archi/archimate3/viewpoints#GoalRealizationViewpoint){:target="_blank"} | How goals are realized through requirements and outcomes |
| [Capability Map](https://meta.linked.archi/archimate3/viewpoints#CapabilityMapViewpoint){:target="_blank"} | Capabilities, the resources they need and the outcomes they produce |
| [Migration](https://meta.linked.archi/archimate3/viewpoints#MigrationViewpoint){:target="_blank"} | Baseline-to-target transition through plateaus and the gaps between them |
| [Layered](https://meta.linked.archi/archimate3/viewpoints#LayeredViewpoint){:target="_blank"} | Cross-layer traceability — the canonical end-to-end view |

### Presentation contexts — one model, many renderings

A presentation context filters and styles a subgraph for a specific audience. The *same* NordFreight fragment renders very differently for an executive (capabilities and outcomes, no infrastructure) versus technology operations (nodes and deployment, no strategy).

Presentation contexts are modelled as SKOS concepts with a `skos:definition` that describes what the audience needs, plus an `arch:usesNotationSet` link to a visual notation set. Tooling reads the definition text to decide which viewpoints to apply and what level of abstraction is appropriate:

```turtle
am3pc:ExecutiveContext
    a skos:Concept ; skos:topConceptOf am3pc:ArchiMatePresentationContexts ;
    skos:prefLabel "Executive / C-Level"@en ;
    skos:definition "High-level overview with minimal technical detail. Focus on business capabilities, strategic alignment, cost, and risk."@en ;
    arch:usesNotationSet am3not:ArchiMate32StandardNotation ;
    skos:inScheme am3pc:ArchiMatePresentationContexts .

am3pc:OperationsContext
    a skos:Concept ; skos:topConceptOf am3pc:ArchiMatePresentationContexts ;
    skos:prefLabel "Operations / Infrastructure"@en ;
    skos:definition "Focus on technology layer and deployment. Nodes, devices, networks, environments."@en ;
    arch:usesNotationSet am3not:ArchiMate32StandardNotation ;
    skos:inScheme am3pc:ArchiMatePresentationContexts .
```

Both use the standard notation set by default. Organizations that want a simplified visual treatment for executives can define their own notation set (e.g. flat boxes without ArchiMate icons) and reference it via `arch:usesNotationSet`. The `skos:definition` text on each context drives tooling decisions about which viewpoints to apply and what level of detail to include.

![Presentation Contexts](../../assets/diagrams/guide/archimate/archimate-3.2-modeling-guide/presentation-contexts.svg)
*Same NordFreight model, two audiences — executives see capabilities and goals, tech-ops sees nodes and deployment.*

### Deliverable templates — model to document

A deliverable template is a document whose sections answer stakeholder concerns by asking model questions. The manifest ships four: the Architecture Definition Document, the Architecture Requirements Specification, the Architecture Principles Document, and a Change Impact Assessment produced for one element under change:

```turtle
amdt:ArchitectureDefinitionDocument a arch:DeliverableTemplate ;
    skos:prefLabel "Architecture Definition Document"@en ;
    arch:templateParameter amdt:ModelParameter ;
    arch:templateHasSection amdt:ADD-S1 , amdt:ADD-S2 , … .

amdt:ADD-S4 a arch:TemplateSection ;
    arch:sectionOrder 4 ;
    skos:prefLabel "4. Technology Infrastructure"@en ;
    arch:sectionViewpoint amvp:TechnologyViewpoint ;
    arch:sectionAddressesConcern amvp:InfrastructureQuality , amvp:ApplicationPlatforms ;
    arch:sectionAsks ( archq:viewpoint-scope amq:applications-without-technology ) ;
    arch:sectionResultKey "technologyInfrastructure" .
```

The section asks what belongs in a view of its viewpoint and which applications run on no technology. Generated from the ArchiMate 3.2 questions example model, the second answer reads:

```markdown
### Which application components run on no technology?

**3 found** (Warning) — Stability, security, dependencies and costs of the infrastructure, Structure of application platforms and how they relate to supporting technology.

| Application |
| --- |
| Claims Portal |
| Policy Administration |
| crm |
```

A finding with no answers reads "None found" for its concerns, and a question the generator cannot ask — a parameter not given, a metamodel not loaded — is reported with the reason. See [Deliverable Templates](../deliverable-templates.md) and the [Deliverable Generator Spec](../deliverable-generator-spec.md).

---

## Part 6 — Tailoring and Extending the Language

The semantic assets are raw material, not a sealed package. Tailoring means *adding resources the manifest already knows how to aggregate* — never forking the language.

### Add a custom element type

Suppose NordFreight wants to single out regulatory integration points. Define `:RegulatoryGateway` as a subclass of `am:ApplicationComponent`, register it for navigation, and constrain it — touching several assets coherently:

```turtle
# onto — the class
:RegulatoryGateway a owl:Class ;
    rdfs:subClassOf am:ApplicationComponent ;
    skos:prefLabel "Regulatory Gateway"@en ;
    skos:definition "An application component that integrates with an external regulatory authority."@en .

# tax — so palettes and filters pick it up
:RegulatoryGatewayConcept a skos:Concept ;
    skos:prefLabel "Regulatory Gateway"@en ;
    skos:broader amtax:ApplicationLayer , amtax:InternalActiveStructureElement ;
    rdfs:seeAlso :RegulatoryGateway .

# shapes — a tailored governance rule
:RegulatoryGatewayShape a sh:NodeShape ;
    sh:targetClass :RegulatoryGateway ;
    sh:property [
        sh:path am:influences ;
        sh:minCount 1 ;
        sh:message "A Regulatory Gateway must be influenced by at least one Requirement."@en ;
    ] .
```

Now reclassify the Customs Gateway:

```turtle
:CustomsGateway a :RegulatoryGateway ; skos:prefLabel "Customs Gateway"@en .
```

Because of `rdfs:subClassOf`, **everything already written for `am:ApplicationComponent` still applies** — the relationship-validity shapes from the matrix (Part 3.2), the derivation rules (Part 4), the queries (Part 4), and the viewpoints (Part 5) all continue to see `:CustomsGateway`, with no changes. That is the payoff of monotonic subsumption.

### Specialization / profiles

ArchiMate supports user-defined specializations of element types. In Linked.Archi, this is handled directly via `rdfs:subClassOf` — the standard OWL/RDFS mechanism:

```turtle
myorg:CloudApplicationComponent rdfs:subClassOf am:ApplicationComponent .
```

The subclass inherits all SHACL shapes, relationship validity rules, taxonomy membership, and visual notation from the parent. A subclass with a look of its own has a descriptor based on its parent type's (`arch-vis:basedOn`) that says only what differs, such as a stereotype in its label ([DD-49](../design-decisions.md#dd-49-a-notation-may-be-based-on-another-a-specializations-says-only-what-differs)). A profile that is not a specialization, a set of attributes that concepts of several types can carry, is a mixin class the concept is typed with as well. Organizations bundle their specializations into a custom metamodel that imports the ArchiMate one. See [AM-DD-2](design-decisions.md#am-dd-2-specialization-via-rdfssubclassof-no-dedicated-profile-mechanism) for the full rationale.

### Compose with extensions

Cross-cutting extensions import `arch:core`, so they attach to ArchiMate elements with no integration code. Record *why* the Customs Gateway pattern was chosen, and *how* the legacy TMS scores in portfolio terms:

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

---

## Part 7 — Linking with Other Notations and Frameworks

Because every Linked.Archi language imports `arch:core`, an ArchiMate `ApplicationComponent`, a C4 `Container`, and a Backstage `Component` are all `arch:Element` instances. They coexist in one graph, share SHACL shapes, and answer the same SPARQL queries.

![Cross-Notation Linking via arch:core](../../assets/diagrams/guide/archimate/archimate-3.2-modeling-guide/cross-notation-linking.svg)
*All languages import arch:core, enabling cross-notation linking in one graph.*

### A concrete link: ArchiMate ↔ Backstage

NordFreight's running estate is catalogued in Backstage, which knows ownership and lifecycle that the ArchiMate model does not. Link the two representations of the *same* system:

```turtle
@prefix bs: <https://meta.linked.archi/backstage/onto#> .

# The Backstage catalog entry, with the owner ArchiMate lacked
bs:tracking-portal a bs:Component ;
    bs:name "tracking-portal" ;
    skos:prefLabel "tracking-portal"@en ;
    bs:lifecycleState bs:Production ;
    arch:owner "team-shipment-tracking" .

# Establish that these two nodes describe the same real-world system.
# skos:exactMatch, not owl:sameAs — the two models describe this system at
# different granularities, so the substitutability test fails. See DD-11.
:TrackingPortal skos:exactMatch bs:tracking-portal .
```

Now ask a question no single tool could answer:

```sparql
# Which ArchiMate Application Components lack an owner, even after consulting Backstage?
PREFIX am:   <https://meta.linked.archi/archimate3/onto#>
PREFIX arch: <https://meta.linked.archi/core#>
PREFIX skos: <http://www.w3.org/2004/02/skos/core#>
SELECT ?c WHERE {
    ?c a am:ApplicationComponent .
    FILTER NOT EXISTS { ?c arch:owner ?own }
    FILTER NOT EXISTS {
        ?c (skos:exactMatch|^skos:exactMatch) ?corresponding .
        ?corresponding arch:owner ?ownerViaCorrespondence .
    }
}
```

`:TrackingPortal` no longer appears: it carries no `arch:owner` of its own, but the
correspondence reaches one, so the governance gap was closed by linking rather than by
re-modelling.

That second `FILTER NOT EXISTS` is the cost of correspondence over merge. `skos:exactMatch`
carries no OWL entailment, so nothing is inherited — the query crosses the link itself, one hop,
with no reasoner in the everyday path. `owl:sameAs` would let a reasoner pool both nodes'
properties and the shorter query would pass unchanged; it also asserts the two IRIs *denote one
individual*, which silently corrupts every downstream query if that turns out to be wrong. The
deciding test is substitutability: if a reasoner could safely replace one IRI with the other
everywhere, forever, the nodes are one entity → `owl:sameAs`; otherwise → `skos:exactMatch`.
See [DD-11](../design-decisions.md#dd-11-identity-mechanism-correspondence-vs-merge).

`skos:exactMatch` is symmetric by definition, but symmetry is an entailment — without a reasoner
only the direction actually written is in the data, which is why the query matches either.

### The SKOS bridge for type-level alignment

The link above relates two *instances*. Types need relating too: when two notations describe the
same *kind* of thing at different granularities — an ArchiMate `ApplicationComponent` and a C4
`Container` — the correspondence is asserted between the classes with the SKOS mapping
properties: `skos:closeMatch`, `skos:relatedMatch`, `skos:broadMatch`, `skos:narrowMatch`, and
`skos:exactMatch` only where the two genuinely coincide in scope. `skos:closeMatch` is the usual
answer and `skos:relatedMatch` the common case across frameworks whose abstractions differ.

This lets tooling suggest alignments and generate cross-notation reports without asserting
`owl:equivalentClass` between element types that merely correspond. These assertions live in the
pair's document in `crossmappings/`, which both languages' manifests list with
`arch:crossLanguageMappings`, not in the ontology itself and never in converter output — see
[Authoring cross-language mappings](../authoring-crossmappings.md).

### Other pairings, in brief

- **ArchiMate ↔ C4** — map an `am:ApplicationComponent` to a C4 `Container` for developer-facing zoom-in. See [Application Layer vs C4 Containers](../../practice/archimate-application-layer-vs-c4-containers.md).
- **ArchiMate ↔ BPMN** — drill a single `am:BusinessProcess` down into an executable BPMN flow when order, gateways, and exceptions matter.
- **ArchiMate ↔ TOGAF** — cross-map elements to the TOGAF content metamodel so a NordFreight element participates in an ADM deliverable. See the [TOGAF Modelling Guide](../togaf/modeling-guide.md).

To summarise the mechanics of the two sections above: instance-level correspondence uses
`skos:exactMatch`, with `owl:sameAs` reserved for the documented subset where identity is
confirmed and a property merge is wanted ([DD-11](../design-decisions.md#dd-11-identity-mechanism-correspondence-vs-merge));
type-level correspondence uses the SKOS mapping properties in the pair's document in `crossmappings/`.
Neither is emitted by a converter — mappings are editorial judgements, not derivations.
Cross-boundary SPARQL queries traverse the link explicitly, regardless of which notation
originated each element.

---

## Strengths

1. **Rich element definitions** — Full ArchiMate specification text as `skos:definition` and `skos:scopeNote`
2. **Dual classification** — OWL class hierarchy (abstract classes) and SKOS taxonomy provide complementary classification
3. **Visual notation links** — Every element has `arch:prefVisNotation` pointing to SVG icons. The full notation set provides structured rendering data (shape, colour, icon, dimensions) via `arch-vis:VisualNotation` instances for palette generation.
4. **Spec traceability** — `dcterms:source` links to specific ArchiMate specification sections
5. **Core ontology integration** — All elements are `rdfs:subClassOf arch:Element`, enabling cross-metamodel queries
6. **Complete relationship modelling** — 11 relationship types with three-declaration qualified pattern
7. **Generated SHACL shapes** — Relationship shapes generated from the Archi matrix XML (10,484 valid pairs)
8. **Element/metamodel shapes** — 14 shapes covering structural integrity: names, self-loops and cycles, junctions, attributes
9. **Governance principle shapes** — 23 shapes for architecture governance validation
10. **Derivation rules** — DR1–DR8 + PDR1–PDR12 implemented as SHACL Rules with PROV-O provenance
11. **Viewpoints** — Example viewpoints with allowed concepts, stakeholder targeting, and SHACL validation
12. **Metamodel manifest** — Single entry point aggregating all resources

---

## Where to Go Next

You have now exercised every capability of ArchiMate 3.2 in Linked.Archi: you read the language, authored a model, validated it three ways, derived new facts with provenance, rendered it for two audiences and a document, tailored it with a custom type and two extensions, and linked it to another notation. Re-reading the [manifest map](#the-manifest-is-your-map), every node is now lit.

You never have to write SPARQL by hand: the Linked.Archi **MCP server** exposes this whole graph to AI agents, so a natural-language question ("what breaks if we retire Azure North Europe?") is translated to the query in Part 4 and answered against your real model.

### Further reading

- [ArchiMate 3.2 Metamodel Manifest](https://meta.linked.archi/archimate3/metamodel/) — the live index of every asset used here
- [Relationship Modelling Guide](../relationship-modeling-guide.md) — the three-declaration pattern in depth
- [Domain & Range Guide](../domain-range-guide.md) — why `domainIncludes`/`rangeIncludes`, not `rdfs:domain`/`rdfs:range`
- [Validation Guide](../validation.md) — the SHACL validation pipeline
- [ArchiMate Design Decisions](design-decisions.md) — AM-DD-1 (dual classification), AM-DD-2 (specialization)
- [ArchiMate 3.2 vs 4.0](archimate-3.2-vs-4.0.md) — what changed between versions
- [ArchiMate 3.2 Specification](https://pubs.opengroup.org/architecture/archimate3-doc/) — the official spec by The Open Group

---

> **Disclaimer:** This is a community semantic representation of ArchiMate for interoperability purposes. It is not produced by, endorsed by, or affiliated with The Open Group. "ArchiMate" is a registered trademark of The Open Group.
