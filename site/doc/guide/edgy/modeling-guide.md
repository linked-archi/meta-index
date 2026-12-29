---
title: "EDGY Primer & Modelling Guide — Enterprise Design with Linked.Archi"
description: "Practical guide to authoring EDGY 23 enterprise design models using the Linked.Archi semantic assets. Introduces EDGY concepts and visual notation, maps them to formal semantic assets, then demonstrates with a worked example for Meridian Insurance Group — a multinational insurer."
author: "Linked.Archi"
date: 2025-06-27
tags: [linked-archi, edgy, enterprise-design, modeling-guide, insurance, tutorial]
mainEntity: "https://meta.linked.archi/edgy/onto#"
about:
  - "https://meta.linked.archi/edgy/onto#"
  - "https://meta.linked.archi/core#"
  - "https://enterprise.design/wiki/EDGY"
---

# EDGY Primer & Modelling Guide — Enterprise Design with Linked.Archi

Business, design, and IT teams routinely describe the same enterprise in incompatible ways — brand decks, capability maps, and journey diagrams that never connect. EDGY offers one visual language spanning identity, experience, and architecture; formalizing it as semantic assets makes those maps machine-readable, queryable, and validatable while keeping the notation everyone already reads.

This guide introduces the EDGY 23 enterprise design language, explains how its concepts are formalized as Linked.Archi semantic assets, and demonstrates practical modelling through a worked example.

## EDGY Concepts and Visual Notation

### What is EDGY?

EDGY (Enterprise Design Graph InterplaY) is an open-source enterprise design language created by the [Intersection Group](https://intersection.group/). It provides a simple but expressive visual language for describing what an enterprise consists of and how its parts form a whole.

EDGY is:
- **Simple** — only four base elements, three relationship types, two label types
- **Holistic** — covers identity, experience, and architecture in one coherent model
- **Human-centric** — designed for cross-disciplinary collaboration, not just architects
- **Visual** — colourful, intuitive notation that everyone can read immediately

> "An enterprise is an endeavour of people with a shared ambition."
> — EDGY Language Foundations

### The Facet Model

Enterprise Design organizes the enterprise through three **facets** and three **intersections**. The classic EDGY representation is the Facet Circle — a Venn diagram where the three facets overlap at their intersections:

```mermaid
graph TD
    subgraph venn[" "]
        direction TB
        I(("IDENTITY<br/>Purpose · Story · Content"))
        A(("ARCHITECTURE<br/>Capability · Process · Asset"))
        E(("EXPERIENCE<br/>Task · Journey · Channel"))

        I --- O["Organisation"]
        I --- B["Brand"]
        A --- O
        A --- P["Product"]
        E --- P
        E --- B
    end

    style I fill:#75F0A5,stroke:#333,color:#000,font-size:12px
    style A fill:#9DB9F6,stroke:#333,color:#000,font-size:12px
    style E fill:#F985B4,stroke:#333,color:#000,font-size:12px
    style O fill:#76D9EA,stroke:#333,color:#000
    style P fill:#DA7AF4,stroke:#333,color:#000
    style B fill:#FFD47D,stroke:#333,color:#000
    style venn fill:none,stroke:none
```

The facets and their elements in detail:

```mermaid
graph TD
    subgraph Identity["🟢 IDENTITY — Why do we exist?"]
        Purpose["╭ Purpose ╮"]
        Story["► Story"]
        Content["[ Content ]"]
    end

    subgraph Architecture["🔵 ARCHITECTURE — How do we run?"]
        Capability["╭ Capability ╮"]
        Process["► Process"]
        Asset["[ Asset ]"]
    end

    subgraph Experience["🩷 EXPERIENCE — What role in lives?"]
        Task["╭ Task ╮"]
        Journey["► Journey"]
        Channel["[ Channel ]"]
    end

    Identity --- Organisation["Organisation<br/>(Identity ∩ Architecture)"]
    Architecture --- Organisation
    Architecture --- Product["Product<br/>(Architecture ∩ Experience)"]
    Experience --- Product
    Identity --- Brand["Brand<br/>(Identity ∩ Experience)"]
    Experience --- Brand

    style Identity fill:#75F0A5,stroke:#333,color:#000
    style Architecture fill:#9DB9F6,stroke:#333,color:#000
    style Experience fill:#F985B4,stroke:#333,color:#000
    style Organisation fill:#76D9EA,stroke:#333,color:#000
    style Product fill:#DA7AF4,stroke:#333,color:#000
    style Brand fill:#FFD47D,stroke:#333,color:#000
```

| Facet | Questions | Elements |
|-------|-----------|----------|
| [**Identity**](https://meta.linked.archi/edgy/tax#IdentityElements){:target="_blank"} | Why do we exist? Who are we? What matters to us? | [Purpose](https://meta.linked.archi/edgy/onto#Purpose){:target="_blank"}, [Story](https://meta.linked.archi/edgy/onto#Story){:target="_blank"}, [Content](https://meta.linked.archi/edgy/onto#Content){:target="_blank"} |
| [**Architecture**](https://meta.linked.archi/edgy/tax#ArchitectureElements){:target="_blank"} | How do we run? What are we capable of? | [Capability](https://meta.linked.archi/edgy/onto#Capability){:target="_blank"}, [Process](https://meta.linked.archi/edgy/onto#Process){:target="_blank"}, [Asset](https://meta.linked.archi/edgy/onto#Asset){:target="_blank"} |
| [**Experience**](https://meta.linked.archi/edgy/tax#ExperienceElements){:target="_blank"} | What role do we play in people's lives? | [Task](https://meta.linked.archi/edgy/onto#Task){:target="_blank"}, [Journey](https://meta.linked.archi/edgy/onto#Journey){:target="_blank"}, [Channel](https://meta.linked.archi/edgy/onto#Channel){:target="_blank"} |

| Intersection | Connects | Element |
|--------------|----------|---------|
| **Organisation** | [Identity](https://meta.linked.archi/edgy/tax#IdentityElements){:target="_blank"} ∩ [Architecture](https://meta.linked.archi/edgy/tax#ArchitectureElements){:target="_blank"} | [Organisation](https://meta.linked.archi/edgy/onto#Organisation){:target="_blank"} |
| **Product** | [Architecture](https://meta.linked.archi/edgy/tax#ArchitectureElements){:target="_blank"} ∩ [Experience](https://meta.linked.archi/edgy/tax#ExperienceElements){:target="_blank"} | [Product](https://meta.linked.archi/edgy/onto#Product){:target="_blank"} |
| **Brand** | [Identity](https://meta.linked.archi/edgy/tax#IdentityElements){:target="_blank"} ∩ [Experience](https://meta.linked.archi/edgy/tax#ExperienceElements){:target="_blank"} | [Brand](https://meta.linked.archi/edgy/onto#Brand){:target="_blank"} |

### Base Elements

EDGY is built on four generic base elements:

| Element | Visual Notation | Meaning |
|---------|:-:|---------|
| [**People**](https://meta.linked.archi/edgy/onto#People){:target="_blank"} | ![People](https://meta.linked.archi/edgy/icons/people.svg) | Individuals co-creating the enterprise or using products |
| [**Outcome**](https://meta.linked.archi/edgy/onto#Outcome){:target="_blank"} | ![Outcome](https://meta.linked.archi/edgy/icons/outcome.svg) | A result or change in the enterprise or ecosystem |
| [**Activity**](https://meta.linked.archi/edgy/onto#Activity){:target="_blank"} | ![Activity](https://meta.linked.archi/edgy/icons/activity.svg) | What is being done or going on |
| [**Object**](https://meta.linked.archi/edgy/onto#Object){:target="_blank"} | ![Object](https://meta.linked.archi/edgy/icons/object.svg) | A structure relevant to the enterprise |

> **People** perform **activities**, using and creating **objects**, to achieve **outcomes**.

### Facet Elements

Each facet specializes the base elements — outcomes are rounded, activities are arrows, objects are rectangles — coloured by facet.

#### Identity Facet (green `#75F0A5`)

| Element | Visual Notation | Base | Definition |
|---------|:-:|------|------------|
| [**Purpose**](https://meta.linked.archi/edgy/onto#Purpose){:target="_blank"} | ![Purpose](https://meta.linked.archi/edgy/icons/purpose.svg) | [Outcome](https://meta.linked.archi/edgy/onto#Outcome){:target="_blank"} | A reason why the enterprise exists and what people pursue |
| [**Story**](https://meta.linked.archi/edgy/onto#Story){:target="_blank"} | ![Story](https://meta.linked.archi/edgy/icons/story.svg) | [Activity](https://meta.linked.archi/edgy/onto#Activity){:target="_blank"} | How we make sense of our enterprise and communicate it |
| [**Content**](https://meta.linked.archi/edgy/onto#Content){:target="_blank"} | ![Content](https://meta.linked.archi/edgy/icons/content.svg) | [Object](https://meta.linked.archi/edgy/onto#Object){:target="_blank"} | What is being communicated to people |

#### Architecture Facet (blue `#9DB9F6`)

| Element | Visual Notation | Base | Definition |
|---------|:-:|------|------------|
| [**Capability**](https://meta.linked.archi/edgy/onto#Capability){:target="_blank"} | ![Capability](https://meta.linked.archi/edgy/icons/capability.svg) | [Outcome](https://meta.linked.archi/edgy/onto#Outcome){:target="_blank"} | What we are able to do by orchestrating people and assets |
| [**Process**](https://meta.linked.archi/edgy/onto#Process){:target="_blank"} | ![Process](https://meta.linked.archi/edgy/icons/process.svg) | [Activity](https://meta.linked.archi/edgy/onto#Activity){:target="_blank"} | A set of related activities our enterprise carries out |
| [**Asset**](https://meta.linked.archi/edgy/onto#Asset){:target="_blank"} | ![Asset](https://meta.linked.archi/edgy/icons/asset.svg) | [Object](https://meta.linked.archi/edgy/onto#Object){:target="_blank"} | An object we need and use to perform our capabilities |

#### Experience Facet (pink `#F985B4`)

| Element | Visual Notation | Base | Definition |
|---------|:-:|------|------------|
| [**Task**](https://meta.linked.archi/edgy/onto#Task){:target="_blank"} | ![Task](https://meta.linked.archi/edgy/icons/task.svg) | [Outcome](https://meta.linked.archi/edgy/onto#Outcome){:target="_blank"} | What people want to achieve and get done |
| [**Journey**](https://meta.linked.archi/edgy/onto#Journey){:target="_blank"} | ![Journey](https://meta.linked.archi/edgy/icons/journey.svg) | [Activity](https://meta.linked.archi/edgy/onto#Activity){:target="_blank"} | The events and activities people experience in their lives |
| [**Channel**](https://meta.linked.archi/edgy/onto#Channel){:target="_blank"} | ![Channel](https://meta.linked.archi/edgy/icons/channel.svg) | [Object](https://meta.linked.archi/edgy/onto#Object){:target="_blank"} | The means people use to engage and interact with us |

#### Intersection Elements

| Element | Visual Notation | Intersection | Definition |
|---------|:-:|-------------|------------|
| [**Organisation**](https://meta.linked.archi/edgy/onto#Organisation){:target="_blank"} | ![Organisation](https://meta.linked.archi/edgy/icons/organisation.svg) | Identity ∩ Architecture | A group of people working together |
| [**Product**](https://meta.linked.archi/edgy/onto#Product){:target="_blank"} | ![Product](https://meta.linked.archi/edgy/icons/product.svg) | Architecture ∩ Experience | What we make, offer and deliver for people's benefit |
| [**Brand**](https://meta.linked.archi/edgy/onto#Brand){:target="_blank"} | ![Brand](https://meta.linked.archi/edgy/icons/brand.svg) | Identity ∩ Experience | Our name and what it stands for |

### Relationships

EDGY has three relationship types:

| Relationship | Visual Notation | Meaning | Constraint |
|-------------|:-:|---------|------------|
| [**Link**](https://meta.linked.archi/edgy/onto#Link){:target="_blank"} | ![Link](https://meta.linked.archi/edgy/icons/link.svg) | A meaningful structural association | Between any two EDGY elements |
| [**Flow**](https://meta.linked.archi/edgy/onto#Flow){:target="_blank"} | ![Flow](https://meta.linked.archi/edgy/icons/flow.svg) | An element influences another by passing objects | Between any two EDGY elements |
| [**Tree**](https://meta.linked.archi/edgy/onto#Tree){:target="_blank"} | ![Tree](https://meta.linked.archi/edgy/icons/tree.svg) | An element is part of another of the same type | Same-type elements only |

### Core Links

EDGY defines 24 named link types that connect specific element pairs across facets:

**Identity facet links:**
- Story **contextualises** Purpose
- Content **expresses** Purpose
- Content **conveys** Story

**Experience facet links:**
- Task **is part of** Journey
- Task **uses** Channel
- Journey **traverses** Channel

**Architecture facet links:**
- Capability **requires** Asset
- Process **realises** Capability
- Process **requires** Asset

**Intersection links (Organisation):**
- Organisation **pursues** Purpose · **authors** Story · **has** Capability · **performs** Process · **builds** Brand · **makes** Product

**Intersection links (Product):**
- Product **serves** Task · **features in** Journey · **requires** Capability · Process **creates** Product

**Intersection links (Brand):**
- Brand **represents** Purpose · **evokes** Story · **supports** Task · **appears in** Journey · Product **embodies** Brand

### Labels

Labels add information to elements without changing their type:

| Label | Visual Notation | Purpose |
|-------|:-:|---------|
| [**Tagging**](https://meta.linked.archi/edgy/onto#Tagging){:target="_blank"} | ![Tagging](https://meta.linked.archi/edgy/icons/tagging.svg) | Differentiate elements by type, priority, category |
| [**Metrics**](https://meta.linked.archi/edgy/onto#Metrics){:target="_blank"} | ![Metrics](https://meta.linked.archi/edgy/icons/metrics.svg) | Add measurable quantity or quality (RAG status, KPIs) |

### The Enterprise Design Sentence

All EDGY maps can be read as sentences:

> **People** perform **activities**, using and creating **objects**, to achieve **outcomes**.

Specialized per facet:

> **Customers** experience **journeys**, using **channels**, to achieve **tasks**.
>
> **Organisations** perform **processes**, using **assets**, to enable **capabilities**.
>
> **Enterprises** communicate **stories**, producing **content**, to achieve **purposes**.

## Semantic Assets

### From Visual Notation to Formal Semantics

Linked.Archi formalizes EDGY concepts as RDF/OWL — machine-readable, queryable, and validatable while preserving the same semantics.

```mermaid
graph LR
    A["EDGY Visual Map<br/>(Draw.io, Miro)"] -->|"formalises"| B["Linked.Archi RDF/OWL<br/>(Turtle files in Git)"]
    A --- C["Shapes + Colours"]
    A --- D["Lines + Labels"]
    B --- E["Classes + Properties"]
    B --- F["Triples + SHACL"]
```

### Concept-to-Asset Mapping

| EDGY Concept | Semantic Representation | File |
|-------------|------------------------|------|
| Element types ([People](https://meta.linked.archi/edgy/onto#People){:target="_blank"}, [Capability](https://meta.linked.archi/edgy/onto#Capability){:target="_blank"}, etc.) | `owl:Class rdfs:subClassOf arch:Element` | [`edgy-onto.ttl`](https://meta.linked.archi/edgy/onto){:target="_blank"} |
| Abstract groupings ([BaseElement](https://meta.linked.archi/edgy/onto#BaseElement){:target="_blank"}, [FacetElement](https://meta.linked.archi/edgy/onto#FacetElement){:target="_blank"}) | `owl:Class` with `arch:isAbstractClass true` | [`edgy-onto.ttl`](https://meta.linked.archi/edgy/onto){:target="_blank"} |
| Relationship types ([Link](https://meta.linked.archi/edgy/onto#Link){:target="_blank"}, [Flow](https://meta.linked.archi/edgy/onto#Flow){:target="_blank"}, [Tree](https://meta.linked.archi/edgy/onto#Tree){:target="_blank"}) | Three-declaration pattern | [`edgy-onto.ttl`](https://meta.linked.archi/edgy/onto){:target="_blank"} |
| Core links (24 named associations) | `owl:ObjectProperty` with [`arch:domainIncludes`](https://meta.linked.archi/core#domainIncludes){:target="_blank"}/[`arch:rangeIncludes`](https://meta.linked.archi/core#rangeIncludes){:target="_blank"} | [`edgy-onto.ttl`](https://meta.linked.archi/edgy/onto){:target="_blank"} |
| Element classification | `skos:ConceptScheme` — 5 top concepts with `skos:narrower` | [`edgy-tax.ttl`](https://meta.linked.archi/edgy/tax){:target="_blank"} |
| Validation rules | `sh:NodeShape` with property constraints | [`edgy-shapes.ttl`](https://meta.linked.archi/edgy/shapes){:target="_blank"} |
| Viewpoints | [`arch:Viewpoint`](https://meta.linked.archi/core#Viewpoint){:target="_blank"} with [`arch:includesConcept`](https://meta.linked.archi/core#includesConcept){:target="_blank"} | [`edgy-viewpoints.ttl`](https://meta.linked.archi/edgy/viewpoints){:target="_blank"} |
| Visual appearance | [`arch-vis:VisualNotation`](https://meta.linked.archi/core-vis#VisualNotation){:target="_blank"} + [`arch-vis:Style`](https://meta.linked.archi/core-vis#Style){:target="_blank"} | [`edgy-notation.ttl`](https://meta.linked.archi/edgy/notation){:target="_blank"} |
| Asset types, metric categories | `skos:ConceptScheme` enumerations | [`edgy-reference-data.ttl`](https://meta.linked.archi/edgy/reference-data){:target="_blank"} |
| Document templates | [`arch:DeliverableTemplate`](https://meta.linked.archi/core#DeliverableTemplate){:target="_blank"} | [`edgy-deliverable-templates.ttl`](https://meta.linked.archi/edgy/deliverable-templates){:target="_blank"} |
| Entry point | [`arch:Metamodel`](https://meta.linked.archi/core#Metamodel){:target="_blank"} instance | [`edgy-metamodel.ttl`](https://meta.linked.archi/edgy/metamodel){:target="_blank"} |

### The Complete Asset Set

```
modelingLanguages/edgy/
├── edgy-metamodel.ttl              ← Entry point: arch:Metamodel
├── edgy-onto.ttl                   ← OWL classes + properties
├── edgy-tax.ttl                    ← SKOS taxonomy
├── edgy-shapes.ttl                 ← SHACL validation
├── edgy-viewpoints.ttl             ← 9 viewpoints + stakeholders + concerns
├── edgy-notation.ttl               ← Visual notation descriptors
├── edgy-reference-data.ttl         ← Enumerations (asset types, metrics, maturity)
├── edgy-deliverable-templates.ttl  ← 7 document templates
├── icons/                          ← SVG element icons
│   └── glyphs/                     ← Small badge glyphs
└── notation-v1/                    ← Alternative circle-based notation
```

### Abstract vs Concrete Classes

| Abstract (not instantiable) | Concrete (palette items) |
|----------------------------|------------------------|
| [`edgy:EnterpriseElement`](https://meta.linked.archi/edgy/onto#EnterpriseElement){:target="_blank"} | [`edgy:People`](https://meta.linked.archi/edgy/onto#People){:target="_blank"} |
| [`edgy:BaseElement`](https://meta.linked.archi/edgy/onto#BaseElement){:target="_blank"} | [`edgy:Outcome`](https://meta.linked.archi/edgy/onto#Outcome){:target="_blank"}, [`edgy:Activity`](https://meta.linked.archi/edgy/onto#Activity){:target="_blank"}, [`edgy:Object`](https://meta.linked.archi/edgy/onto#Object){:target="_blank"} |
| [`edgy:FacetElement`](https://meta.linked.archi/edgy/onto#FacetElement){:target="_blank"} | (parent of facet groups) |
| [`edgy:IdentityElement`](https://meta.linked.archi/edgy/onto#IdentityElement){:target="_blank"} | [`edgy:Purpose`](https://meta.linked.archi/edgy/onto#Purpose){:target="_blank"}, [`edgy:Story`](https://meta.linked.archi/edgy/onto#Story){:target="_blank"}, [`edgy:Content`](https://meta.linked.archi/edgy/onto#Content){:target="_blank"} |
| [`edgy:ArchitectureElement`](https://meta.linked.archi/edgy/onto#ArchitectureElement){:target="_blank"} | [`edgy:Capability`](https://meta.linked.archi/edgy/onto#Capability){:target="_blank"}, [`edgy:Process`](https://meta.linked.archi/edgy/onto#Process){:target="_blank"}, [`edgy:Asset`](https://meta.linked.archi/edgy/onto#Asset){:target="_blank"} |
| [`edgy:ExperienceElement`](https://meta.linked.archi/edgy/onto#ExperienceElement){:target="_blank"} | [`edgy:Task`](https://meta.linked.archi/edgy/onto#Task){:target="_blank"}, [`edgy:Journey`](https://meta.linked.archi/edgy/onto#Journey){:target="_blank"}, [`edgy:Channel`](https://meta.linked.archi/edgy/onto#Channel){:target="_blank"} |
| [`edgy:IntersectionElement`](https://meta.linked.archi/edgy/onto#IntersectionElement){:target="_blank"} | [`edgy:Organisation`](https://meta.linked.archi/edgy/onto#Organisation){:target="_blank"}, [`edgy:Product`](https://meta.linked.archi/edgy/onto#Product){:target="_blank"}, [`edgy:Brand`](https://meta.linked.archi/edgy/onto#Brand){:target="_blank"} |
| [`edgy:EnterpriseRelationship`](https://meta.linked.archi/edgy/onto#EnterpriseRelationship){:target="_blank"} | [`edgy:Link`](https://meta.linked.archi/edgy/onto#Link){:target="_blank"}, [`edgy:Flow`](https://meta.linked.archi/edgy/onto#Flow){:target="_blank"}, [`edgy:Tree`](https://meta.linked.archi/edgy/onto#Tree){:target="_blank"} |
| [`edgy:EnterpriseLabel`](https://meta.linked.archi/edgy/onto#EnterpriseLabel){:target="_blank"} | [`edgy:Tagging`](https://meta.linked.archi/edgy/onto#Tagging){:target="_blank"}, [`edgy:Metrics`](https://meta.linked.archi/edgy/onto#Metrics){:target="_blank"} |

### Three-Declaration Relationship Pattern

| Declaration | Example (Tree) | Purpose |
|------------|----------------|---------|
| Unqualified predicate | [`edgy:partOf`](https://meta.linked.archi/edgy/onto#partOf){:target="_blank"} | Direct triple for graph traversal |
| Qualified class | [`edgy:Tree`](https://meta.linked.archi/edgy/onto#Tree){:target="_blank"} (subClassOf [`arch:QualifiedRelationship`](https://meta.linked.archi/core#QualifiedRelationship){:target="_blank"}) | The relationship's resource, where its metadata goes |
| Qualified property | [`edgy:qualifiedTree`](https://meta.linked.archi/edgy/onto#qualifiedTree){:target="_blank"} (range [`edgy:Tree`](https://meta.linked.archi/edgy/onto#Tree){:target="_blank"}) | Navigation to qualified resource |

```turtle
# Every relationship: its direct triple …
ex:SubCapability edgy:partOf ex:ParentCapability .

# … its qualified predicate and its resource
ex:SubCapability edgy:qualifiedTree ex:tree-001 .
ex:tree-001 a edgy:Tree ;
    arch:source ex:SubCapability ;
    arch:target ex:ParentCapability ;
    rdf:reifies <<( ex:SubCapability edgy:partOf ex:ParentCapability )>> ;
    skos:prefLabel "Sub is part of Parent"@en .
```

### Viewpoints

| Viewpoint | Focus | Key Elements |
|-----------|-------|-------------|
| [Full Enterprise Map](https://meta.linked.archi/edgy/viewpoints#FullEnterpriseMap){:target="_blank"} | Everything | All 16 elements + all relationships |
| [Identity Map](https://meta.linked.archi/edgy/viewpoints#IdentityMap){:target="_blank"} | Why we exist | [Purpose](https://meta.linked.archi/edgy/onto#Purpose){:target="_blank"}, [Story](https://meta.linked.archi/edgy/onto#Story){:target="_blank"}, [Content](https://meta.linked.archi/edgy/onto#Content){:target="_blank"}, [Organisation](https://meta.linked.archi/edgy/onto#Organisation){:target="_blank"}, [Brand](https://meta.linked.archi/edgy/onto#Brand){:target="_blank"} |
| [Architecture Map](https://meta.linked.archi/edgy/viewpoints#ArchitectureMap){:target="_blank"} | How we run | [Capability](https://meta.linked.archi/edgy/onto#Capability){:target="_blank"}, [Process](https://meta.linked.archi/edgy/onto#Process){:target="_blank"}, [Asset](https://meta.linked.archi/edgy/onto#Asset){:target="_blank"}, [Organisation](https://meta.linked.archi/edgy/onto#Organisation){:target="_blank"}, [Product](https://meta.linked.archi/edgy/onto#Product){:target="_blank"} |
| [Experience Map](https://meta.linked.archi/edgy/viewpoints#ExperienceMap){:target="_blank"} | Role in lives | [Task](https://meta.linked.archi/edgy/onto#Task){:target="_blank"}, [Journey](https://meta.linked.archi/edgy/onto#Journey){:target="_blank"}, [Channel](https://meta.linked.archi/edgy/onto#Channel){:target="_blank"}, [Product](https://meta.linked.archi/edgy/onto#Product){:target="_blank"}, [Brand](https://meta.linked.archi/edgy/onto#Brand){:target="_blank"} |
| [Capability Map](https://meta.linked.archi/edgy/viewpoints#CapabilityMap){:target="_blank"} | What we can do | [Capability](https://meta.linked.archi/edgy/onto#Capability){:target="_blank"}, [Process](https://meta.linked.archi/edgy/onto#Process){:target="_blank"}, [Asset](https://meta.linked.archi/edgy/onto#Asset){:target="_blank"}, [Organisation](https://meta.linked.archi/edgy/onto#Organisation){:target="_blank"}, [Product](https://meta.linked.archi/edgy/onto#Product){:target="_blank"} |
| [Journey Map](https://meta.linked.archi/edgy/viewpoints#JourneyMap){:target="_blank"} | Customer experience | [Task](https://meta.linked.archi/edgy/onto#Task){:target="_blank"}, [Journey](https://meta.linked.archi/edgy/onto#Journey){:target="_blank"}, [Channel](https://meta.linked.archi/edgy/onto#Channel){:target="_blank"}, [Product](https://meta.linked.archi/edgy/onto#Product){:target="_blank"}, [Brand](https://meta.linked.archi/edgy/onto#Brand){:target="_blank"}, [People](https://meta.linked.archi/edgy/onto#People){:target="_blank"} |
| [Organisation Map](https://meta.linked.archi/edgy/viewpoints#OrganisationMap){:target="_blank"} | How we are structured | [Organisation](https://meta.linked.archi/edgy/onto#Organisation){:target="_blank"}, [Purpose](https://meta.linked.archi/edgy/onto#Purpose){:target="_blank"}, [Story](https://meta.linked.archi/edgy/onto#Story){:target="_blank"}, [Capability](https://meta.linked.archi/edgy/onto#Capability){:target="_blank"}, [Process](https://meta.linked.archi/edgy/onto#Process){:target="_blank"} |
| [Product Map](https://meta.linked.archi/edgy/viewpoints#ProductMap){:target="_blank"} | What we offer | [Product](https://meta.linked.archi/edgy/onto#Product){:target="_blank"}, [Capability](https://meta.linked.archi/edgy/onto#Capability){:target="_blank"}, [Task](https://meta.linked.archi/edgy/onto#Task){:target="_blank"}, [Journey](https://meta.linked.archi/edgy/onto#Journey){:target="_blank"}, [Organisation](https://meta.linked.archi/edgy/onto#Organisation){:target="_blank"} |
| [Brand Map](https://meta.linked.archi/edgy/viewpoints#BrandMap){:target="_blank"} | What we stand for | [Brand](https://meta.linked.archi/edgy/onto#Brand){:target="_blank"}, [Purpose](https://meta.linked.archi/edgy/onto#Purpose){:target="_blank"}, [Story](https://meta.linked.archi/edgy/onto#Story){:target="_blank"}, [Task](https://meta.linked.archi/edgy/onto#Task){:target="_blank"}, [Journey](https://meta.linked.archi/edgy/onto#Journey){:target="_blank"} |

## Worked Example: Meridian Insurance Group

### Prerequisites

Load the EDGY semantic assets in this order:

```
core/core-onto.ttl                              # Foundation
modelingLanguages/edgy/edgy-onto.ttl            # Elements, relationships, core links
modelingLanguages/edgy/edgy-tax.ttl             # SKOS taxonomy
modelingLanguages/edgy/edgy-shapes.ttl          # SHACL validation
modelingLanguages/edgy/edgy-viewpoints.ttl      # Viewpoints, stakeholders, concerns
modelingLanguages/edgy/edgy-reference-data.ttl  # Asset types, metrics, maturity
modelingLanguages/edgy/edgy-notation.ttl        # Visual notation
modelingLanguages/edgy/edgy-metamodel.ttl       # Metamodel manifest (entry point)
```

Validate a model against the core and EDGY shapes:

```text
data:   your-model.ttl
shapes: core/core-shapes.ttl
        modelingLanguages/edgy/edgy-shapes.ttl
```

### About Meridian

**Meridian Insurance Group** is a multinational property and casualty insurer headquartered in Zurich, operating across 12 European markets. Founded in 1903 as a mutual, it has grown through acquisitions into a group with multiple brands, 15,000 employees, and 8 million policyholders.

The complete, validatable example model is available at [`examples/meridian/meridian-model.ttl`](https://meta.linked.archi/examples/meridian/meridian-model.ttl).

### Model File Header

Start your EDGY model with this header, which binds it to the EDGY 23 metamodel:

```turtle
@prefix owl:     <http://www.w3.org/2002/07/owl#> .
@prefix rdfs:    <http://www.w3.org/2000/01/rdf-schema#> .
@prefix xsd:     <http://www.w3.org/2001/XMLSchema#> .
@prefix skos:    <http://www.w3.org/2004/02/skos/core#> .
@prefix dcterms: <http://purl.org/dc/terms/> .
@prefix arch:    <https://meta.linked.archi/core#> .
@prefix edgy:    <https://meta.linked.archi/edgy/onto#> .
@prefix edgyrd:  <https://meta.linked.archi/edgy/reference-data#> .
@prefix edgyvp:  <https://meta.linked.archi/edgy/viewpoints#> .
@prefix :        <https://meta.linked.archi/examples/meridian/> .

:MeridianModel
    a                          arch:Model ;
    skos:prefLabel             "Meridian Insurance Group — Enterprise Design Model"@en ;
    arch:modelConformsToMetamodel <https://meta.linked.archi/edgy/metamodel#EDGY23> ;
    dcterms:created            "2025-06-27"^^xsd:date ;
.
```

### Element Patterns

Each concrete EDGY element requires `rdf:type` + `skos:prefLabel` (minimum for SHACL validation):

```turtle
## People
:Policyholder a edgy:People ; skos:prefLabel "Policyholder"@en .
:ClaimsAdjuster a edgy:People ; skos:prefLabel "Claims Adjuster"@en .

## Identity facet
:ProtectWhatMatters a edgy:Purpose ; skos:prefLabel "Protect What Matters"@en .
:FromMutualToDigital a edgy:Story ; skos:prefLabel "From Mutual to Digital"@en .
:RiskPreventionAdvice a edgy:Content ; skos:prefLabel "Risk Prevention Advice"@en .

## Architecture facet
:ClaimsManagement a edgy:Capability ; skos:prefLabel "Claims Management"@en .
:ClaimsAssessmentProcess a edgy:Process ; skos:prefLabel "Claims Assessment Process"@en .
:FraudDetectionEngine a edgy:Asset ; skos:prefLabel "Fraud Detection Engine"@en .

## Experience facet
:FileAClaim a edgy:Task ; skos:prefLabel "File a Claim"@en .
:ClaimsJourney a edgy:Journey ; skos:prefLabel "Claims Journey"@en .
:MobileApp a edgy:Channel ; skos:prefLabel "Mobile App"@en .

## Intersections
:MeridianGroup a edgy:Organisation ; skos:prefLabel "Meridian Insurance Group"@en .
:HomeInsurance a edgy:Product ; skos:prefLabel "Home Insurance"@en .
:MeridianBrand a edgy:Brand ; skos:prefLabel "Meridian"@en .
```

### Relationship Patterns

#### Tree (child partOf parent)

```turtle
:FNOL edgy:partOf :ClaimsManagement .
:ClaimsAssessmentCap edgy:partOf :ClaimsManagement .
:Settlement edgy:partOf :ClaimsManagement .
:MeridianNordics edgy:partOf :MeridianGroup .
:HomeInsurance edgy:partOf :PersonalLinesPortfolio .
```

#### Flow (source influences target)

```turtle
:CustomerDataPlatform edgy:flowsTo :FraudDetectionEngine .
```

#### Link (structural association)

```turtle
:ClaimsOperations edgy:linksTo :ClaimsManagement .
```

#### Core Links (typed predicates with SHACL-enforced domain/range)

```turtle
## Identity
:FromMutualToDigital edgy:contextualisesPurpose :ProtectWhatMatters .
:RiskPreventionAdvice edgy:expressesPurpose :ProtectWhatMatters .
:RiskPreventionAdvice edgy:conveysStory :FromMutualToDigital .

## Experience
:FileAClaim edgy:isPartOfJourney :ClaimsJourney .
:FileAClaim edgy:usesChannel :MobileApp .
:ClaimsJourney edgy:traversesChannel :MobileApp .

## Architecture
:ClaimsManagement edgy:requiresAsset :FraudDetectionEngine .
:ClaimsAssessmentProcess edgy:realisesCapability :ClaimsManagement .

## Intersections
:MeridianGroup edgy:pursuesPurpose :ProtectWhatMatters .
:MeridianGroup edgy:hasCapability :ClaimsManagement .
:MeridianGroup edgy:makesProduct :HomeInsurance .
:HomeInsurance edgy:servesTask :FileAClaim .
:HomeInsurance edgy:requiresCapability :ClaimsManagement .
:HomeInsurance edgy:embodiesBrand :MeridianBrand .
:MeridianBrand edgy:supportsTask :FileAClaim .
```

### Identity Map

*Why does Meridian exist? What does it stand for?*

```mermaid
graph TD
    MG["Meridian Insurance Group"] -->|"pursues"| PWM(["Protect What Matters"])
    MG -->|"authors"| FMD{{"From Mutual to Digital"}}
    MG -->|"builds"| MB["Meridian Brand"]
    FMD -->|"contextualises"| PWM
    RPA["Risk Prevention Advice"] -->|"expresses"| PWM
    RPA -->|"conveys"| FMD
    MB -->|"represents"| PWM
    MB -->|"evokes"| FMD

    style MG fill:#76D9EA,stroke:#fff,color:#000
    style PWM fill:#75F0A5,stroke:#fff,color:#000
    style FMD fill:#75F0A5,stroke:#fff,color:#000
    style RPA fill:#75F0A5,stroke:#fff,color:#000
    style MB fill:#FFD47D,stroke:#fff,color:#000
```

### Capability Map

*What is Meridian able to do?*

```mermaid
graph TD
    subgraph MG["Meridian Insurance Group"]
        UW(["Underwriting"])
        CM(["Claims Management"])
        PA(["Policy Administration"])

        RA(["Risk Assessment"]) -.->|"partOf"| UW
        PR(["Pricing"]) -.->|"partOf"| UW

        FNOL(["FNOL"]) -.->|"partOf"| CM
        CA(["Claims Assessment"]) -.->|"partOf"| CM
        ST(["Settlement"]) -.->|"partOf"| CM

        QB(["Quote & Bind"]) -.->|"partOf"| PA
        RN(["Renewal"]) -.->|"partOf"| PA
    end

    style MG fill:#76D9EA,stroke:#333,color:#000
    style UW fill:#9DB9F6,stroke:#fff,color:#000
    style CM fill:#9DB9F6,stroke:#fff,color:#000
    style PA fill:#9DB9F6,stroke:#fff,color:#000
    style RA fill:#9DB9F6,stroke:#fff,color:#000
    style PR fill:#9DB9F6,stroke:#fff,color:#000
    style FNOL fill:#9DB9F6,stroke:#fff,color:#000
    style CA fill:#9DB9F6,stroke:#fff,color:#000
    style ST fill:#9DB9F6,stroke:#fff,color:#000
    style QB fill:#9DB9F6,stroke:#fff,color:#000
    style RN fill:#9DB9F6,stroke:#fff,color:#000
```

### Claims Journey Map

*What does a policyholder experience when filing a claim?*

```mermaid
graph TD
    PH["👤 Policyholder"] --> CJ

    subgraph CJ{{"Claims Journey"}}
        direction LR
        T1(["Report Incident"])
        T2(["Provide Evidence"])
        T3(["Track Progress"])
        T4(["Receive Payment"])
        T5(["Rate Service"])
    end

    T1 -->|"uses"| MA["Mobile App"]
    T1 -->|"uses"| CC["Call Centre"]
    T2 -->|"uses"| MA
    T3 -->|"uses"| CP["Customer Portal"]
    T3 -->|"uses"| MA
    T5 -->|"uses"| MA

    style PH fill:#FFFFFF,stroke:#000,color:#000
    style CJ fill:#F985B4,stroke:#fff,color:#000
    style T1 fill:#F985B4,stroke:#fff,color:#000
    style T2 fill:#F985B4,stroke:#fff,color:#000
    style T3 fill:#F985B4,stroke:#fff,color:#000
    style T4 fill:#F985B4,stroke:#fff,color:#000
    style T5 fill:#F985B4,stroke:#fff,color:#000
    style MA fill:#F985B4,stroke:#fff,color:#000
    style CC fill:#F985B4,stroke:#fff,color:#000
    style CP fill:#F985B4,stroke:#fff,color:#000
```

### Architecture Detail

*How does Claims Management work internally?*

```mermaid
graph TD
    CAP{{"Claims Assessment Process"}} -->|"realises"| CM(["Claims Management"])
    CM -->|"requires"| FDE["Fraud Detection Engine"]
    CM -->|"requires"| CDP["Customer Data Platform"]
    CM -->|"requires"| CWS["Claims Workflow System"]
    CDP -->|"flowsTo"| FDE
    CO["Claims Operations"] -->|"performs"| CAP

    style CAP fill:#9DB9F6,stroke:#fff,color:#000
    style CM fill:#9DB9F6,stroke:#fff,color:#000
    style FDE fill:#9DB9F6,stroke:#fff,color:#000
    style CDP fill:#9DB9F6,stroke:#fff,color:#000
    style CWS fill:#9DB9F6,stroke:#fff,color:#000
    style CO fill:#76D9EA,stroke:#fff,color:#000
```

### Product Map

*What does Meridian offer, and how does it connect to capabilities and tasks?*

```mermaid
graph TD
    HI["Home Insurance"] -->|"serves"| FC(["File a Claim"])
    HI -->|"serves"| GI(["Get Insured"])
    MI["Motor Insurance"] -->|"serves"| GI
    HI -->|"requires"| CM(["Claims Management"])
    MI -->|"requires"| CM
    HI -->|"embodies"| MB["Meridian Brand"]
    MI -->|"embodies"| MB
    MG["Meridian Group"] -->|"makes"| HI
    MG -->|"makes"| MI
    MB -->|"supports"| FC
    MB -->|"supports"| GI

    style HI fill:#DA7AF4,stroke:#fff,color:#000
    style MI fill:#DA7AF4,stroke:#fff,color:#000
    style FC fill:#F985B4,stroke:#fff,color:#000
    style GI fill:#F985B4,stroke:#fff,color:#000
    style CM fill:#9DB9F6,stroke:#fff,color:#000
    style MB fill:#FFD47D,stroke:#fff,color:#000
    style MG fill:#76D9EA,stroke:#fff,color:#000
```

### Tags and Metrics

Use these patterns to attach tags and metrics that enrich an element without changing its type:

```turtle
## Tagging — differentiates elements by type
:FraudDetectionEngine edgy:hasTag [
    a edgy:Tagging ; skos:prefLabel "Application"@en ;
    rdfs:seeAlso <https://meta.linked.archi/edgy/reference-data#Application> ;
] .

## Metrics — adds measurable value
:ClaimsManagement edgy:hasMetric [
    a edgy:Metrics ; skos:prefLabel "Maturity: Managed"@en ;
    rdfs:seeAlso <https://meta.linked.archi/edgy/reference-data#Managed> ;
] .

:FraudDetectionEngine edgy:hasMetric [
    a edgy:Metrics ; skos:prefLabel "Risk: Amber"@en ;
    rdfs:seeAlso <https://meta.linked.archi/edgy/reference-data#Amber> ;
] .
```

### Views and Viewpoints

Declare views that conform to EDGY viewpoints so tools know which slice of the map to render:

```turtle
:MeridianCapabilityMapView
    a arch:View ;
    skos:prefLabel "Meridian Capability Map"@en ;
    arch:viewConformsToViewpoint edgyvp:CapabilityMap ;
.

:MeridianClaimsJourneyView
    a arch:View ;
    skos:prefLabel "Meridian Claims Journey Map"@en ;
    arch:viewConformsToViewpoint edgyvp:JourneyMap ;
.

:MeridianIdentityView
    a arch:View ;
    skos:prefLabel "Meridian Identity Map"@en ;
    arch:viewConformsToViewpoint edgyvp:IdentityMap ;
.
```

| Viewpoint | Use when |
|-----------|----------|
| [`edgyvp:FullEnterpriseMap`](https://meta.linked.archi/edgy/viewpoints#FullEnterpriseMap){:target="_blank"} | Holistic workshop — all facets visible |
| [`edgyvp:IdentityMap`](https://meta.linked.archi/edgy/viewpoints#IdentityMap){:target="_blank"} | Purpose, brand strategy, storytelling |
| [`edgyvp:ArchitectureMap`](https://meta.linked.archi/edgy/viewpoints#ArchitectureMap){:target="_blank"} | Capability planning, operating model |
| [`edgyvp:ExperienceMap`](https://meta.linked.archi/edgy/viewpoints#ExperienceMap){:target="_blank"} | Customer experience, service design |
| [`edgyvp:CapabilityMap`](https://meta.linked.archi/edgy/viewpoints#CapabilityMap){:target="_blank"} | Capability decomposition, investment decisions |
| [`edgyvp:JourneyMap`](https://meta.linked.archi/edgy/viewpoints#JourneyMap){:target="_blank"} | Customer journey mapping, touchpoint analysis |
| [`edgyvp:OrganisationMap`](https://meta.linked.archi/edgy/viewpoints#OrganisationMap){:target="_blank"} | Org design, operating model, governance |
| [`edgyvp:ProductMap`](https://meta.linked.archi/edgy/viewpoints#ProductMap){:target="_blank"} | Product portfolio, product-capability alignment |
| [`edgyvp:BrandMap`](https://meta.linked.archi/edgy/viewpoints#BrandMap){:target="_blank"} | Brand architecture, brand-experience alignment |

### Validate the Model with SHACL

Check the model against the core and EDGY shapes:

```text
data:   meridian-model.ttl
shapes: core/core-shapes.ttl
        modelingLanguages/edgy/edgy-shapes.ttl
```

The shapes enforce:
- Every element has `skos:prefLabel` (language-tagged string)
- Every qualified relationship has exactly one `arch:source` and `arch:target`
- Core links respect domain/range (e.g. `contextualisesPurpose` only from Story → Purpose)

## Further Reading

- [Modelling Languages Guide](../modeling-languages-guide.md) — how EDGY relates to ArchiMate, C4, Backstage, BPMN
- [Build Your Own Modelling Tool](../../practice/build-your-own-modeling-tool.md) — how tools consume these semantic assets
- [Relationship Modelling Guide](../relationship-modeling-guide.md) — the three-declaration pattern in depth
- [Validation Guide](../validation.md) — SHACL validation pipeline
- [EDGY Official Wiki](https://enterprise.design/wiki/Enterprise_Elements) — element definitions and example maps
- [Enterprise Design Cookbook with EDGY](https://hosiaisluoma.fi/design/enterprise-design-with-edgy-cookbook/) — practical guide by Eero Hosiaisluoma ([PDF](https://hosiaisluoma.fi/Enterprise-Design-Cookbook.pdf))
- [Intersection Group](https://intersection.group/) — EDGY creators, community, and learning
- [EDGY 23 Language Foundations](https://intersection.group/learning/publications/) — the official book

## Comparison Articles

For detailed comparisons of EDGY with other frameworks and languages in Linked.Archi:

- [EA Frameworks Compared](../../practice/ea-frameworks-compared.md) — Broader comparison across TOGAF, Zachman, EA on a Page, and others
- [Zachman Framework vs EA on a Page](../../practice/zachman-vs-eaonapage.md) — Two classification lenses on the same artifacts

---

> **Disclaimer:** This is a community semantic representation of the EDGY language for interoperability purposes. It is not produced by, endorsed by, or affiliated with the Intersection Group. "EDGY" is a trademark of the Intersection Group.
