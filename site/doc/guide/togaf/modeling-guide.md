---
title: "TOGAF Primer & Modelling Guide — Enterprise Architecture with Linked.Archi"
description: "Practical guide to using the TOGAF Enterprise Metamodel with Linked.Archi semantic assets. Introduces TOGAF concepts (ADM, Content Framework, Enterprise Metamodel), maps them to formal semantic assets, and demonstrates with a worked example for a multinational bank undergoing digital transformation."
author: "Linked.Archi"
date: 2025-06-27
date_modified: 2026-12-29
tags: [linked-archi, togaf, enterprise-architecture, adm, content-metamodel, modeling-guide, banking, tutorial]
mainEntity: "https://meta.linked.archi/togaf/metamodel#"
about:
  - "https://meta.linked.archi/togaf/metamodel#"
  - "https://meta.linked.archi/core#"
  - "https://publications.opengroup.org/standards/togaf"
---

# TOGAF Primer & Modelling Guide — Enterprise Architecture with Linked.Archi

TOGAF gives enterprise architects a common metamodel and method, but its content usually lives in documents and diagrams that cannot be queried or checked for consistency. Formalizing the TOGAF Enterprise Metamodel as semantic assets makes entities, relationships, and ADM phases machine-readable — so you can trace goals to work packages and applications to technology across the whole estate.

This guide introduces the TOGAF framework as formalized in Linked.Archi, explains how its concepts map to semantic assets, and demonstrates practical modelling through a worked example.

## TOGAF Concepts

### What is TOGAF?

TOGAF (The Open Group Architecture Framework) is the most widely adopted enterprise architecture framework globally. Published by [The Open Group](https://www.opengroup.org/togaf), it provides a comprehensive approach for designing, planning, implementing, and governing enterprise IT architecture.

TOGAF consists of:
- **Architecture Development Method (ADM)** — the iterative process for developing architecture
- **Enterprise Metamodel** — the entity types and relationships that constitute architecture content
- **Architecture Content Framework** — how content is structured, classified, and delivered
- **Architecture Capability Framework** — how to establish and operate an EA practice

> "TOGAF is a framework — a detailed method and a set of supporting tools — for developing an enterprise architecture."
> — The Open Group

**References:**
- [TOGAF Standard](https://pubs.opengroup.org/togaf-standard/) — the official specification
- [The Open Group Architecture Forum](https://www.opengroup.org/togaf)

### The Architecture Development Method (ADM)

The ADM is TOGAF's core: an iterative cycle of phases for developing and managing architecture. The Preliminary Phase prepares the organization for it. Phases A to H then follow each other, and Phase H leads back to Phase A. Requirements Management runs the whole time: it gives each phase the requirements that it needs, and takes in the ones that the phase adds or changes.

Solid arrows lead from one phase to the next. Dashed arrows are requirements, which go both ways. The tabs show the same cycle in different colours.

=== "One colour"

    ![TOGAF 10 Architecture Development Cycle: the Preliminary Phase, Phases A to H in a cycle, and Requirements Management in the middle, all in one colour](../../assets/diagrams/guide/togaf/modeling-guide/architecture-development-cycle-one-colour.svg)

=== "TOGAF metamodel colours"

    ![TOGAF 10 Architecture Development Cycle: the Preliminary Phase, Phases A to H in a cycle, and Requirements Management in the middle, in the colours of the TOGAF metamodel](../../assets/diagrams/guide/togaf/modeling-guide/architecture-development-cycle-metamodel-colours.svg)
    *Each phase has the colour of the part of the [Enterprise Metamodel](#the-enterprise-metamodel) with its name.*

=== "ArchiMate colours"

    ![TOGAF 10 Architecture Development Cycle: the Preliminary Phase, Phases A to H in a cycle, and Requirements Management in the middle, in the colours of the ArchiMate layers](../../assets/diagrams/guide/togaf/modeling-guide/architecture-development-cycle-archimate-colours.svg)
    *Each phase has the colour of the ArchiMate elements that describe it. The Preliminary Phase, Phase A and Phase H have two colours, for Motivation and Strategy elements. Requirements are Motivation elements.*

| Phase | Focus | Key Outputs |
|-------|-------|-------------|
| [Preliminary Phase](https://meta.linked.archi/togaf/viewpoints#PreliminaryPhaseVPs){:target="_blank"} | Framework setup, [principles](https://meta.linked.archi/togaf/onto#Principle){:target="_blank"} | [Architecture principles](https://meta.linked.archi/togaf/onto#Principle){:target="_blank"}, governance framework |
| [A — Architecture Vision](https://meta.linked.archi/togaf/viewpoints#PhaseAVPs){:target="_blank"} | Scope, [stakeholders](https://meta.linked.archi/togaf/tax#Stakeholders){:target="_blank"}, vision | [Architecture Vision](https://meta.linked.archi/togaf/deliverable-templates#ArchitectureVisionDocument){:target="_blank"}, Statement of Architecture Work |
| [B — Business Architecture](https://meta.linked.archi/togaf/viewpoints#PhaseBVPs){:target="_blank"} | [Business architecture](https://meta.linked.archi/togaf/tax#BusinessDomain){:target="_blank"} | [Business capability map](https://meta.linked.archi/togaf/viewpoints#BusinessCapabilityMap){:target="_blank"}, process models |
| [C — Information Systems Architectures](https://meta.linked.archi/togaf/viewpoints#PhaseCDataVPs){:target="_blank"} | [Data](https://meta.linked.archi/togaf/tax#DataDomain){:target="_blank"} and [application architecture](https://meta.linked.archi/togaf/tax#ApplicationDomain){:target="_blank"} | Data models, [application portfolio](https://meta.linked.archi/togaf/viewpoints#ApplicationPortfolioCatalog){:target="_blank"} |
| [D — Technology Architecture](https://meta.linked.archi/togaf/viewpoints#PhaseDVPs){:target="_blank"} | [Technology architecture](https://meta.linked.archi/togaf/tax#TechnologyDomain){:target="_blank"} | [Technology standards](https://meta.linked.archi/togaf/viewpoints#TechnologyStandardsCatalog){:target="_blank"}, deployment models |
| [E — Opportunities & Solutions](https://meta.linked.archi/togaf/viewpoints#PhaseEVPs){:target="_blank"} | Solution alternatives | Transition architectures, [work packages](https://meta.linked.archi/togaf/onto#WorkPackage){:target="_blank"} |
| [F — Migration Planning](https://meta.linked.archi/togaf/viewpoints#PhaseFVPs){:target="_blank"} | Implementation roadmap | Implementation and Migration Plan, [Architecture Roadmap](https://meta.linked.archi/togaf/deliverable-templates#ArchitectureRoadmap){:target="_blank"} |
| G — Implementation Governance | Implementation oversight | Compliance assessments, change requests |
| H — Architecture Change Management | Architecture evolution | Architecture updates, new Request for Architecture Work |
| [Requirements Management](https://meta.linked.archi/togaf/viewpoints#RequirementsManagementVPs){:target="_blank"} | [Requirements](https://meta.linked.archi/togaf/onto#Requirement){:target="_blank"} throughout the cycle | Requirements impact assessments, updated [Architecture Requirements Specification](https://meta.linked.archi/togaf/deliverable-templates#ArchitectureRequirementsSpecification){:target="_blank"} |

TOGAF lists the catalogs, matrices and diagrams of an architecture by phase, and calls them artifacts. The [viewpoint catalogue](https://meta.linked.archi/togaf/viewpoints){:target="_blank"} follows that list: under each phase, one viewpoint for each artifact, with the entity types that the artifact shows. [Views and Viewpoints](#views-and-viewpoints) says what the difference is.

### The Enterprise Metamodel

The TOGAF Enterprise Metamodel defines the entity types that constitute architecture content. The ontology arranges them in seven groups, after Figure 2-1 of Architecture Content. The diagram shows the whole of that figure, in its order and colours. The tab with the TOGAF metamodel colours in the diagram above gives each phase the colour of the part with its name.

![TOGAF 10 Enterprise Metamodel: the entity types and the other items of Figure 2-1](../../assets/diagrams/guide/togaf/modeling-guide/enterprise-metamodel.svg)
*White boxes are the 36 entity types of TOGAF 10, each a class of the [ontology](https://meta.linked.archi/togaf/onto){:target="_blank"}. Dashed boxes are the nine other items of the figure.*

TOGAF's table of entity types (Table 2-1) does not list the nine items in dashed boxes, so the ontology has no class for them. The [taxonomy](https://meta.linked.archi/togaf/tax){:target="_blank"} lists them, each in the group that the figure shows it in. Two of them have a class elsewhere in Linked.Archi: `arch:Stakeholder` in the core, and `refa:Standard` in the Reference Architecture extension.

The ontology's seven groups are the panels Architecture Principles, Vision, and Requirements; Motivation; Business Architecture; Data; Application; Technology Architecture; and Architecture Realization. The other panels belong to the figure alone.

### Key Relationships

The ontology takes its relationships from the table of relationships of the Enterprise Metamodel (Architecture Content, Section 2.6): each under the table's name, in the direction the table gives it, between the entity types the table relates. The worked example below uses these:

| Relationship | Property | From | To |
|--------------|----------|------|----|
| Creates | [`togaf:creates`](https://meta.linked.archi/togaf/onto#creates){:target="_blank"} | [Driver](https://meta.linked.archi/togaf/onto#Driver){:target="_blank"} | [Goal](https://meta.linked.archi/togaf/onto#Goal){:target="_blank"} |
| Delivers | [`togaf:delivers`](https://meta.linked.archi/togaf/onto#delivers){:target="_blank"} | [Organization Unit](https://meta.linked.archi/togaf/onto#OrganizationUnit){:target="_blank"} | [Business Capability](https://meta.linked.archi/togaf/onto#BusinessCapability){:target="_blank"} |
| Is owned and governed by | [`togaf:isOwnedAndGovernedBy`](https://meta.linked.archi/togaf/onto#isOwnedAndGovernedBy){:target="_blank"} | [Business Service](https://meta.linked.archi/togaf/onto#BusinessService){:target="_blank"} | [Organization Unit](https://meta.linked.archi/togaf/onto#OrganizationUnit){:target="_blank"} |
| Is realized by | [`togaf:isRealizedBy`](https://meta.linked.archi/togaf/onto#isRealizedBy){:target="_blank"} | [Business Service](https://meta.linked.archi/togaf/onto#BusinessService){:target="_blank"} | [Process](https://meta.linked.archi/togaf/onto#Process){:target="_blank"} |
| Operationalizes | [`togaf:operationalizes`](https://meta.linked.archi/togaf/onto#operationalizes){:target="_blank"} | [Process](https://meta.linked.archi/togaf/onto#Process){:target="_blank"} | [Business Capability](https://meta.linked.archi/togaf/onto#BusinessCapability){:target="_blank"} |
| Enables | [`togaf:enables`](https://meta.linked.archi/togaf/onto#enables){:target="_blank"} | [Business Capability](https://meta.linked.archi/togaf/onto#BusinessCapability){:target="_blank"} | [Value Stream](https://meta.linked.archi/togaf/onto#ValueStream){:target="_blank"} |
| Is accessed and updated through | [`togaf:isAccessedAndUpdatedThrough`](https://meta.linked.archi/togaf/onto#isAccessedAndUpdatedThrough){:target="_blank"} | [Data Entity](https://meta.linked.archi/togaf/onto#DataEntity){:target="_blank"} | [Business Service](https://meta.linked.archi/togaf/onto#BusinessService){:target="_blank"} |
| Realizes | [`togaf:realizes`](https://meta.linked.archi/togaf/onto#realizes){:target="_blank"} | [Data Entity](https://meta.linked.archi/togaf/onto#DataEntity){:target="_blank"} | [Business Information](https://meta.linked.archi/togaf/onto#BusinessInformation){:target="_blank"} |
| Automates some or all of | [`togaf:automatesSomeOrAllOf`](https://meta.linked.archi/togaf/onto#automatesSomeOrAllOf){:target="_blank"} | [Application Service](https://meta.linked.archi/togaf/onto#ApplicationService){:target="_blank"} | [Business Service](https://meta.linked.archi/togaf/onto#BusinessService){:target="_blank"} |
| Implements | [`togaf:implements`](https://meta.linked.archi/togaf/onto#implements){:target="_blank"} | [Logical Application Component](https://meta.linked.archi/togaf/onto#LogicalApplicationComponent){:target="_blank"} | [Application Service](https://meta.linked.archi/togaf/onto#ApplicationService){:target="_blank"} |
| Realizes | [`togaf:realizes`](https://meta.linked.archi/togaf/onto#realizes){:target="_blank"} | [Physical Application Component](https://meta.linked.archi/togaf/onto#PhysicalApplicationComponent){:target="_blank"} | [Logical Application Component](https://meta.linked.archi/togaf/onto#LogicalApplicationComponent){:target="_blank"} |
| Realizes | [`togaf:realizes`](https://meta.linked.archi/togaf/onto#realizes){:target="_blank"} | [Physical Technology Component](https://meta.linked.archi/togaf/onto#PhysicalTechnologyComponent){:target="_blank"} | [Logical Technology Component](https://meta.linked.archi/togaf/onto#LogicalTechnologyComponent){:target="_blank"} |
| Communicates with | [`togaf:communicatesWith`](https://meta.linked.archi/togaf/onto#communicatesWith){:target="_blank"} | [Physical Application Component](https://meta.linked.archi/togaf/onto#PhysicalApplicationComponent){:target="_blank"} | [Physical Application Component](https://meta.linked.archi/togaf/onto#PhysicalApplicationComponent){:target="_blank"} |
| Supplies | [`togaf:supplies`](https://meta.linked.archi/togaf/onto#supplies){:target="_blank"} | [Logical Technology Component](https://meta.linked.archi/togaf/onto#LogicalTechnologyComponent){:target="_blank"} | [Technology Service](https://meta.linked.archi/togaf/onto#TechnologyService){:target="_blank"} |
| Serves | [`togaf:serves`](https://meta.linked.archi/togaf/onto#serves){:target="_blank"} | [Technology Service](https://meta.linked.archi/togaf/onto#TechnologyService){:target="_blank"} | [Application Service](https://meta.linked.archi/togaf/onto#ApplicationService){:target="_blank"} |

A relationship may relate more than one pair of entity types, and most pairs are related in both directions, as by Realizes and Is realized by. The ontology declares every relationship with the entity types it relates, and `togaf-shapes.ttl` holds the exact pairs.

The table does not relate every two entity types. The ontology therefore has no relationship for an assumption, a constraint, a gap, a location, a principle or a requirement, none between two business capabilities, and for a work package only the one with the capability it delivers. State a link of that kind with a relationship of the Linked.Archi core ontology — `arch:associatedWith`, `arch:dependsOn`, `arch:hasPart` or `arch:refines` ([DD-40](../design-decisions.md#dd-40-the-core-has-four-relationship-types-for-elements-no-language-relates)) — and not with a TOGAF name.

## Semantic Assets

### Asset Set

```
frameworks/togaf/
├── togaf-metamodel.ttl             ← Entry point: arch:Metamodel
├── togaf-notation.ttl              ← Plain visual notation for TOGAF 10, Linked.Archi's own
├── togaf-vp.ttl                    ← Viewpoints for catalogs, matrices and diagrams, by ADM phase
├── togaf-deliverable-templates.ttl ← 5 deliverable templates
├── togaf-shapes.ttl                ← SHACL shapes: element names, the entity types each relationship relates
├── 10/
│   ├── togaf10-onto.ttl            ← TOGAF 10 Enterprise Metamodel (OWL)
│   └── togaf10-tax.ttl             ← SKOS taxonomy
└── 9.2/
    ├── togaf9.2-onto.ttl           ← TOGAF 9.2 Content Metamodel (OWL)
    └── togaf9.2-tax.ttl            ← SKOS taxonomy

crossmappings/
├── togaf-archimate.ttl             ← TOGAF ↔ ArchiMate mappings
└── togaf-uaf.ttl                   ← TOGAF ↔ UAF mappings
```

### Concept-to-Asset Mapping

| TOGAF Concept | Semantic Representation | File |
|--------------|------------------------|------|
| Entity types ([Organization Unit](https://meta.linked.archi/togaf/onto#OrganizationUnit){:target="_blank"}, [Process](https://meta.linked.archi/togaf/onto#Process){:target="_blank"}, etc.) | `owl:Class` `rdfs:subClassOf` [`arch:Element`](https://meta.linked.archi/core#Element){:target="_blank"} | [`togaf10-onto.ttl`](https://meta.linked.archi/togaf/onto){:target="_blank"} |
| Domain groupings ([BusinessArchitectureElement](https://meta.linked.archi/togaf/onto#BusinessArchitectureElement){:target="_blank"}, etc.) | `owl:Class` with [`arch:isAbstractClass`](https://meta.linked.archi/core#isAbstractClass){:target="_blank"} `true` | [`togaf10-onto.ttl`](https://meta.linked.archi/togaf/onto){:target="_blank"} |
| Relationships ([supports](https://meta.linked.archi/togaf/onto#supports){:target="_blank"}, [realizes](https://meta.linked.archi/togaf/onto#realizes){:target="_blank"}, [serves](https://meta.linked.archi/togaf/onto#serves){:target="_blank"}) | `owl:ObjectProperty` with [`arch:domainIncludes`](https://meta.linked.archi/core#domainIncludes){:target="_blank"}/[`arch:rangeIncludes`](https://meta.linked.archi/core#rangeIncludes){:target="_blank"}, each with a qualified relationship class ([`togaf:Supports`](https://meta.linked.archi/togaf/onto#Supports){:target="_blank"}) and a qualified property ([`togaf:qualifiedSupports`](https://meta.linked.archi/togaf/onto#qualifiedSupports){:target="_blank"}) | [`togaf10-onto.ttl`](https://meta.linked.archi/togaf/onto){:target="_blank"} |
| Entity types each relationship relates | `sh:NodeShape` for each relationship class and each entity class | [`togaf-shapes.ttl`](https://meta.linked.archi/togaf/shapes){:target="_blank"} |
| How each entity type and relationship is drawn | [`arch-vis:VisualNotation`](https://meta.linked.archi/core-vis#VisualNotation){:target="_blank"} for each, in one [`arch-vis:NotationSet`](https://meta.linked.archi/core-vis#NotationSet){:target="_blank"} | [`togaf-notation.ttl`](https://meta.linked.archi/togaf/notation){:target="_blank"} |
| Groups of the entity types, with the other items of Figure 2-1 | `skos:Concept` in a `skos:ConceptScheme` | [`togaf10-tax.ttl`](https://meta.linked.archi/togaf/tax){:target="_blank"} |
| ADM phases, as the classification of the viewpoints | `skos:Concept` in a `skos:ConceptScheme` | [`togaf-vp.ttl`](https://meta.linked.archi/togaf/viewpoints){:target="_blank"} |
| Artifacts (catalogs, matrices, diagrams) | [`arch:Catalog`](https://meta.linked.archi/core#Catalog){:target="_blank"}, [`arch:Matrix`](https://meta.linked.archi/core#Matrix){:target="_blank"} or [`arch:Diagram`](https://meta.linked.archi/core#Diagram){:target="_blank"}, each a kind of [`arch:View`](https://meta.linked.archi/core#View){:target="_blank"} | your model |
| Viewpoints, one for each artifact in the standard's list | [`arch:Viewpoint`](https://meta.linked.archi/core#Viewpoint){:target="_blank"} with [`arch:includesConcept`](https://meta.linked.archi/core#includesConcept){:target="_blank"} | [`togaf-vp.ttl`](https://meta.linked.archi/togaf/viewpoints){:target="_blank"} |
| Deliverable templates | [`arch:DeliverableTemplate`](https://meta.linked.archi/core#DeliverableTemplate){:target="_blank"} | [`togaf-deliverable-templates.ttl`](https://meta.linked.archi/togaf/deliverable-templates){:target="_blank"} |
| ArchiMate alignment | `skos:exactMatch` / `skos:closeMatch` | [`crossmappings/togaf-archimate.ttl`](https://meta.linked.archi/crossmappings/togaf-archimate){:target="_blank"} |
| Entry point | [`arch:Metamodel`](https://meta.linked.archi/core#Metamodel){:target="_blank"} instance | [`togaf-metamodel.ttl`](https://meta.linked.archi/togaf/metamodel){:target="_blank"} |

### Abstract vs Concrete Classes

| Abstract (not instantiable) | Concrete (palette items) |
|----------------------------|------------------------|
| [`togaf:PrinciplesVisionRequirementsElement`](https://meta.linked.archi/togaf/onto#PrinciplesVisionRequirementsElement){:target="_blank"} | [Principle](https://meta.linked.archi/togaf/onto#Principle){:target="_blank"}, [Requirement](https://meta.linked.archi/togaf/onto#Requirement){:target="_blank"}, [Constraint](https://meta.linked.archi/togaf/onto#Constraint){:target="_blank"}, [Assumption](https://meta.linked.archi/togaf/onto#Assumption){:target="_blank"}, [Gap](https://meta.linked.archi/togaf/onto#Gap){:target="_blank"}, [Location](https://meta.linked.archi/togaf/onto#Location){:target="_blank"} |
| [`togaf:MotivationElement`](https://meta.linked.archi/togaf/onto#MotivationElement){:target="_blank"} | [Driver](https://meta.linked.archi/togaf/onto#Driver){:target="_blank"}, [Goal](https://meta.linked.archi/togaf/onto#Goal){:target="_blank"}, [Objective](https://meta.linked.archi/togaf/onto#Objective){:target="_blank"}, [Measure](https://meta.linked.archi/togaf/onto#Measure){:target="_blank"} |
| [`togaf:BusinessArchitectureElement`](https://meta.linked.archi/togaf/onto#BusinessArchitectureElement){:target="_blank"} | [Organization Unit](https://meta.linked.archi/togaf/onto#OrganizationUnit){:target="_blank"}, [Actor](https://meta.linked.archi/togaf/onto#Actor){:target="_blank"}, [Role](https://meta.linked.archi/togaf/onto#Role){:target="_blank"}, [Function](https://meta.linked.archi/togaf/onto#Function){:target="_blank"}, [Process](https://meta.linked.archi/togaf/onto#Process){:target="_blank"}, [Event](https://meta.linked.archi/togaf/onto#Event){:target="_blank"}, [Business Service](https://meta.linked.archi/togaf/onto#BusinessService){:target="_blank"}, [Business Capability](https://meta.linked.archi/togaf/onto#BusinessCapability){:target="_blank"}, [Business Information](https://meta.linked.archi/togaf/onto#BusinessInformation){:target="_blank"}, [Product](https://meta.linked.archi/togaf/onto#Product){:target="_blank"}, [Contract](https://meta.linked.archi/togaf/onto#Contract){:target="_blank"}, [Service Quality](https://meta.linked.archi/togaf/onto#ServiceQuality){:target="_blank"}, [Control](https://meta.linked.archi/togaf/onto#Control){:target="_blank"}, [Course of Action](https://meta.linked.archi/togaf/onto#CourseOfAction){:target="_blank"}, [Value Stream](https://meta.linked.archi/togaf/onto#ValueStream){:target="_blank"} |
| [`togaf:DataArchitectureElement`](https://meta.linked.archi/togaf/onto#DataArchitectureElement){:target="_blank"} | [Data Entity](https://meta.linked.archi/togaf/onto#DataEntity){:target="_blank"}, [Logical Data Component](https://meta.linked.archi/togaf/onto#LogicalDataComponent){:target="_blank"}, [Physical Data Component](https://meta.linked.archi/togaf/onto#PhysicalDataComponent){:target="_blank"} |
| [`togaf:ApplicationArchitectureElement`](https://meta.linked.archi/togaf/onto#ApplicationArchitectureElement){:target="_blank"} | [Logical Application Component](https://meta.linked.archi/togaf/onto#LogicalApplicationComponent){:target="_blank"}, [Physical Application Component](https://meta.linked.archi/togaf/onto#PhysicalApplicationComponent){:target="_blank"}, [Application Service](https://meta.linked.archi/togaf/onto#ApplicationService){:target="_blank"} |
| [`togaf:TechnologyArchitectureElement`](https://meta.linked.archi/togaf/onto#TechnologyArchitectureElement){:target="_blank"} | [Logical Technology Component](https://meta.linked.archi/togaf/onto#LogicalTechnologyComponent){:target="_blank"}, [Physical Technology Component](https://meta.linked.archi/togaf/onto#PhysicalTechnologyComponent){:target="_blank"}, [Technology Service](https://meta.linked.archi/togaf/onto#TechnologyService){:target="_blank"} |
| [`togaf:ArchitectureRealizationElement`](https://meta.linked.archi/togaf/onto#ArchitectureRealizationElement){:target="_blank"} | [Work Package](https://meta.linked.archi/togaf/onto#WorkPackage){:target="_blank"}, [Capability](https://meta.linked.archi/togaf/onto#Capability){:target="_blank"} |

### Cross-Language Mapping (TOGAF ↔ ArchiMate)

`crossmappings/togaf-archimate.ttl` provides the alignments between TOGAF and ArchiMate concepts. The TOGAF
manifest and both ArchiMate manifests list it:

```turtle
togaf:Capability                    skos:closeMatch  am4:Capability .
togaf:Process                       skos:closeMatch  am4:Process .     # 4.0 has one Process for every domain
togaf:BusinessService               skos:closeMatch  am4:Service .
togaf:LogicalApplicationComponent   skos:closeMatch  am4:ApplicationComponent .
togaf:PhysicalApplicationComponent  skos:closeMatch  am4:ApplicationComponent .
togaf:Product                       skos:closeMatch  am4:Product .
```

This enables SPARQL queries that traverse both frameworks seamlessly.

## Worked Example: Atlas Global Bank

### Prerequisites

Load the TOGAF semantic assets:

```
core/core-onto.ttl                              # Foundation
frameworks/togaf/10/togaf10-onto.ttl            # Enterprise Metamodel entities
frameworks/togaf/10/togaf10-tax.ttl             # SKOS taxonomy
frameworks/togaf/togaf-notation.ttl             # Visual notation
frameworks/togaf/togaf-vp.ttl                   # Viewpoints
frameworks/togaf/togaf-shapes.ttl               # SHACL shapes
frameworks/togaf/togaf-deliverable-templates.ttl # Deliverable templates
crossmappings/togaf-archimate.ttl               # ArchiMate alignment
frameworks/togaf/togaf-metamodel.ttl            # Metamodel manifest
```

### About Atlas Global Bank

**Atlas Global Bank** is a multinational financial services group headquartered in Frankfurt, operating retail banking, corporate banking, and wealth management across 20 countries. Atlas is executing a cloud-first digital transformation programme to modernise its core banking platform while maintaining regulatory compliance across multiple jurisdictions.

The complete, validatable example model is available at [`examples/atlas-bank/atlas-model.ttl`](https://meta.linked.archi/examples/atlas-bank/atlas-model.ttl).

### Model File Header

Start the model with this header, which binds it to the TOGAF 10 metamodel:

```turtle
@prefix owl:     <http://www.w3.org/2002/07/owl#> .
@prefix rdfs:    <http://www.w3.org/2000/01/rdf-schema#> .
@prefix xsd:     <http://www.w3.org/2001/XMLSchema#> .
@prefix skos:    <http://www.w3.org/2004/02/skos/core#> .
@prefix dcterms: <http://purl.org/dc/terms/> .
@prefix arch:    <https://meta.linked.archi/core#> .
@prefix togaf:   <https://meta.linked.archi/togaf/onto#> .
@prefix togafvp: <https://meta.linked.archi/togaf/viewpoints#> .
@prefix :        <https://model.atlas-bank.example/> .

:AtlasModel
    a                          arch:Model ;
    skos:prefLabel             "Atlas Global Bank — Enterprise Architecture Model"@en ;
    arch:modelConformsToMetamodel <https://meta.linked.archi/togaf/metamodel#TOGAF10> ;
    dcterms:created            "2025-06-27"^^xsd:date ;
.
```

### Element Patterns

Declare each architecture element with its TOGAF type, label, and definition. The patterns below cover all seven groups — paste and rename to match your own estate.

#### Principles and Requirements

```turtle
:CloudFirstPrinciple
    a              togaf:Principle ;
    skos:prefLabel "Cloud-First Principle"@en ;
    skos:definition "All new systems must be deployed on cloud infrastructure unless regulatory constraints prevent it."@en ;
.

:PSD2Compliance
    a              togaf:Requirement ;
    skos:prefLabel "PSD2 Open Banking Compliance"@en ;
    skos:definition "All payment services must expose APIs compliant with PSD2 directive by Q4 2026."@en ;
.
```

#### Motivation Elements

```turtle
:DigitalDisruption
    a              togaf:Driver ;
    skos:prefLabel "Digital Disruption from Neobanks"@en ;
    skos:definition "Challenger banks capturing 15% of retail deposits in key markets."@en ;
.

:ReduceTimeToMarket
    a              togaf:Goal ;
    skos:prefLabel "Reduce Time-to-Market"@en ;
    skos:definition "Reduce product launch cycle from 18 months to 3 months by 2027."@en ;
.
```

#### Business Architecture Elements

```turtle
:RetailBanking
    a              togaf:OrganizationUnit ;
    skos:prefLabel "Retail Banking Division"@en ;
    skos:definition "Division serving 12 million individual customers across 20 markets."@en ;
.

:PaymentProcessing
    a              togaf:BusinessCapability ;
    skos:prefLabel "Payment Processing"@en ;
    skos:definition "The ability to execute, clear, and settle payment transactions across all channels and payment schemes."@en ;
.

:LoanOrigination
    a              togaf:Process ;
    skos:prefLabel "Loan Origination Process"@en ;
    skos:definition "End-to-end process from application through credit assessment, approval, to disbursement."@en ;
.

:AccountManagementService
    a              togaf:BusinessService ;
    skos:prefLabel "Account Management Service"@en ;
    skos:definition "Service enabling customers to open, manage, and close accounts across all channels."@en ;
.

:LendingService
    a              togaf:BusinessService ;
    skos:prefLabel "Lending Service"@en ;
    skos:definition "Service enabling customers to apply for, draw down, and repay loans across all channels."@en ;
.

:CustomerData
    a              togaf:BusinessInformation ;
    skos:prefLabel "Customer Master Data"@en ;
    skos:definition "Core customer identity, KYC, and relationship data across all products."@en ;
.

:PaymentsValueStream
    a              togaf:ValueStream ;
    skos:prefLabel "Payments Value Stream"@en ;
    skos:definition "End-to-end value delivery from payment initiation through clearing to settlement."@en ;
.
```

#### Data and Application Architecture Elements

```turtle
:CustomerEntity
    a              togaf:DataEntity ;
    skos:prefLabel "Customer"@en ;
    skos:definition "A person or organisation that holds or applies for banking products."@en ;
.

:TransactionEntity
    a              togaf:DataEntity ;
    skos:prefLabel "Transaction"@en ;
    skos:definition "A financial operation that changes the balance of one or more accounts."@en ;
.

:CoreBankingLogical
    a              togaf:LogicalApplicationComponent ;
    skos:prefLabel "Core Banking System (Logical)"@en ;
    skos:definition "Logical application managing accounts, transactions, and product lifecycle."@en ;
.

:CoreBankingPhysical
    a              togaf:PhysicalApplicationComponent ;
    skos:prefLabel "Temenos Transact"@en ;
    skos:definition "Physical realization of core banking on Temenos Transact platform deployed on AWS."@en ;
.

:OpenBankingAPI
    a              togaf:ApplicationService ;
    skos:prefLabel "Open Banking API Gateway"@en ;
    skos:definition "PSD2-compliant API gateway exposing account and payment services to third parties."@en ;
.
```

#### Technology Architecture Elements

```turtle
:CloudPlatformLogical
    a              togaf:LogicalTechnologyComponent ;
    skos:prefLabel "Cloud Platform (Logical)"@en ;
    skos:definition "Logical cloud infrastructure providing compute, storage, and networking."@en ;
.

:AWSPlatform
    a              togaf:PhysicalTechnologyComponent ;
    skos:prefLabel "AWS EU (Frankfurt)"@en ;
    skos:definition "Amazon Web Services EU-Central-1 region hosting Atlas production workloads."@en ;
.

:ContainerOrchestration
    a              togaf:TechnologyService ;
    skos:prefLabel "Container Orchestration Service"@en ;
    skos:definition "EKS-based Kubernetes orchestration for microservices deployment and scaling."@en ;
.
```

#### Architecture Realization Elements

```turtle
:CoreBankingMigration
    a              togaf:WorkPackage ;
    skos:prefLabel "Core Banking Migration Programme"@en ;
    skos:definition "3-year programme to migrate from legacy mainframe to cloud-native core banking."@en ;
.
```

### Relationship Patterns

Wire the elements together with TOGAF relationships, each between two entity types that the table relates. Where the table relates two types only through others, state every step: a process reaches a data entity through the business service that is realized by the process. Where the table has no relationship for a link, use one of the core ontology:

```turtle
## Drivers create goals
:DigitalDisruption togaf:creates :ReduceTimeToMarket .

## An organization unit delivers a business capability, and a business service
## is owned and governed by an organization unit
:RetailBanking togaf:delivers :PaymentProcessing .
:AccountManagementService togaf:isOwnedAndGovernedBy :RetailBanking .

## A business capability enables a value stream
:PaymentProcessing togaf:enables :PaymentsValueStream .

## From a process to its data: through the business service that is realized
## by the process
:LendingService togaf:isRealizedBy :LoanOrigination .
:CustomerEntity togaf:isAccessedAndUpdatedThrough :LendingService .

## A data entity is accessed and updated through a business service
:AccountEntity togaf:isAccessedAndUpdatedThrough :AccountManagementService .

## A data entity realizes business information
:CustomerEntity togaf:realizes :CustomerData .

## An application service automates some or all of a business service, and a
## logical application component implements the application service
:OpenBankingAPI togaf:automatesSomeOrAllOf :AccountManagementService .
:CoreBankingLogical togaf:implements :OpenBankingAPI .

## Physical realizes logical
:CoreBankingPhysical togaf:realizes :CoreBankingLogical .
:AWSPlatform togaf:realizes :CloudPlatformLogical .

## A logical technology component supplies a technology service, which serves
## an application service
:CloudPlatformLogical togaf:supplies :ContainerOrchestration .
:ContainerOrchestration togaf:serves :OpenBankingAPI .

## Links the table has no relationship for take one of the core ontology
:CloudFirstPrinciple arch:associatedWith :CoreBankingPhysical .
:PSD2Compliance arch:associatedWith :OpenBankingAPI .
:ReduceTimeToMarket arch:dependsOn :CoreBankingMigration .
:PaymentProcessing arch:hasPart :DomesticPayments .
:PaymentProcessing arch:hasPart :CrossBorderPayments .
```

### Architecture Landscape

The diagram draws most of the statements above: elements from each of the seven groups of the metamodel, and the relationships between them. The panels have the colours of the groups.

![Atlas Global Bank: elements of the example in the groups of the metamodel, with their relationships](../../assets/diagrams/guide/togaf/modeling-guide/architecture-landscape.svg)
*A white box is an element with its entity type. A solid arrow is a TOGAF relationship, a dashed one a relationship of the core ontology.*

### Views and Viewpoints

TOGAF has three things that are easily taken for one another, because they often share a name:

| TOGAF | What it is | In Linked.Archi | Atlas Global Bank |
|-------|------------|-----------------|-------------------|
| Artifact | A catalog, matrix or diagram of your architecture | A view in your model: [`arch:Catalog`](https://meta.linked.archi/core#Catalog){:target="_blank"}, [`arch:Matrix`](https://meta.linked.archi/core#Matrix){:target="_blank"} or [`arch:Diagram`](https://meta.linked.archi/core#Diagram){:target="_blank"} | [Atlas Application Portfolio](https://meta.linked.archi/examples/atlas-bank/){:target="_blank"} |
| Viewpoint | How artifacts of one kind are made: their form, the entity types that they show, and whom and what they are for | An [`arch:Viewpoint`](https://meta.linked.archi/core#Viewpoint){:target="_blank"} of the [catalogue](https://meta.linked.archi/togaf/viewpoints){:target="_blank"}, the same for every model | [Application Portfolio Catalog Viewpoint](https://meta.linked.archi/togaf/viewpoints#ApplicationPortfolioCatalog){:target="_blank"} |
| Deliverable | A document that is handed over, with artifacts in it | An [`arch:DeliverableTemplate`](https://meta.linked.archi/core#DeliverableTemplate){:target="_blank"}, whose sections name the viewpoints that they need | [Architecture Definition Document](https://meta.linked.archi/togaf/deliverable-templates#ArchitectureDefinitionDocument){:target="_blank"} |

A view states its kind and the viewpoint that it follows:

```turtle
:AtlasBusinessCapabilityView
    a arch:Diagram, arch:View ;
    skos:prefLabel "Atlas Business Capability Map"@en ;
    arch:viewConformsToViewpoint togafvp:BusinessCapabilityMap ;
.

:AtlasApplicationPortfolioView
    a arch:Catalog, arch:View ;
    skos:prefLabel "Atlas Application Portfolio"@en ;
    arch:viewConformsToViewpoint togafvp:ApplicationPortfolioCatalog ;
.

:AtlasMigrationRoadmapView
    a arch:Matrix, arch:View ;
    skos:prefLabel "Atlas Migration Roadmap"@en ;
    arch:viewConformsToViewpoint togafvp:ArchitectureDefinitionIncrementsTable ;
.
```

## Further Reading

- [Modelling Languages Guide](../modeling-languages-guide.md) — how TOGAF relates to other languages in Linked.Archi
- [Frameworks Guide](../frameworks-guide.md) — all EA frameworks in the repository
- [ArchiMate Deep Dive](../archimate/archimate-3.2-modeling-guide.md) — ArchiMate ontology (TOGAF's companion notation)
- [Relationship Modelling Guide](../relationship-modeling-guide.md) — the three-declaration pattern
- [Validation Guide](../validation.md) — SHACL validation pipeline
- [TOGAF Standard](https://pubs.opengroup.org/togaf-standard/) — the official specification by The Open Group
- [TOGAF Architecture Content](https://pubs.opengroup.org/togaf-standard/architecture-content/chap02.html) — Enterprise Metamodel chapter
- [The Open Group Architecture Forum](https://www.opengroup.org/togaf) — community and certification

## Comparison Articles

For detailed comparisons of TOGAF with other frameworks in Linked.Archi:

- [EA Frameworks Compared](../../practice/ea-frameworks-compared.md) — Broader comparison across TOGAF, Zachman, EA on a Page, and others
- [Zachman Framework vs EA on a Page](../../practice/zachman-vs-eaonapage.md) — Two classification lenses on the same artifacts

---

> **Disclaimer:** This is a community semantic representation of the TOGAF framework for interoperability purposes. It is not produced by, endorsed by, or affiliated with The Open Group. "TOGAF" is a registered trademark of The Open Group.
