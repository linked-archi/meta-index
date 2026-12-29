---
title: "EA Frameworks Compared: Zachman, TOGAF, EA on a Page, and ADMIT"
description: "Mapping relationships between Zachman, TOGAF, EA on a Page, and ADMIT — how they complement each other and fit together in Linked.Archi."
date: 2025-05-07
tags: [TOGAF, zachman, EA-on-a-Page, ADMIT, frameworks, enterprise-architecture, comparison]
mainEntity: "https://meta.linked.archi/core#Framework"
about:
  - "https://meta.linked.archi/togaf/metamodel#"
  - "https://meta.linked.archi/zachman/onto#"
  - "https://meta.linked.archi/eaonapage/onto#"
  - "https://meta.linked.archi/admit/onto#"
---
# EA Frameworks Compared — Zachman, TOGAF, EA on a Page, and How They Fit Together

Enterprise architecture has no shortage of frameworks. But most practitioners use bits and pieces from several rather than adopting one wholesale. This article maps the relationships between the frameworks in Linked.Archi and shows how they complement each other in practice.

---

## The Landscape

Each framework addresses a different question:

| Framework | Core Question | What It Provides |
|-----------|--------------|-----------------|
| **Zachman** (1987) | "What artifacts exist?" | A 6×6 classification matrix — *what* to describe, from *whose* perspective |
| **TOGAF** (1995→2022) | "How do we govern architecture?" | A process (ADM), a content metamodel, viewpoints, and deliverable templates |
| **EA on a Page** (2017) | "What actually works?" | An empirically validated artifact taxonomy (CSVLOD) and three core processes |
| **ADMIT** (2013) | "What forces drive decisions?" | 20 design forces, architecture levels, domains, and a development lifecycle |
| **BTABoK** (2014→) | "What should architects know?" | A competency model, engagement model, and practice guidance |
| **BizBOK** (2014→) | "How do we model the business?" | Capability maps, value streams, organization maps, information maps |

None of these is complete on its own. Together, they cover the full spectrum of EA practice.

---

## Zachman × EA on a Page — Classification Meets Evidence

Zachman and EA on a Page are the most complementary pair. Zachman classifies artifacts by *perspective and interrogative* (a 6×6 grid). EA on a Page classifies artifacts by *usage and purpose* (the CSVLOD taxonomy). These are orthogonal dimensions — you can apply both to the same artifact.

### The Mapping

| EA on a Page (CSVLOD) | Zachman Perspective | Zachman Interrogative | Example Artifact |
|---|---|---|---|
| [**Considerations**](https://meta.linked.archi/eaonapage/tax#Considerations){:target="_blank"} ([Principles](https://meta.linked.archi/eaonapage/tax#Principle){:target="_blank"}) | [Executive](https://meta.linked.archi/zachman/tax#Executive){:target="_blank"} ([Planner](https://meta.linked.archi/zachman/tax#Executive){:target="_blank"}) | [Why](https://meta.linked.archi/zachman/tax#Motivation){:target="_blank"} ([Motivation](https://meta.linked.archi/zachman/tax#Motivation){:target="_blank"}) | Architecture Principles |
| [**Standards**](https://meta.linked.archi/eaonapage/tax#Standards){:target="_blank"} ([Tech Ref Models](https://meta.linked.archi/eaonapage/tax#TechnologyReferenceModel){:target="_blank"}) | [Architect](https://meta.linked.archi/zachman/tax#Architect){:target="_blank"} ([Designer](https://meta.linked.archi/zachman/tax#Architect){:target="_blank"}) | [How](https://meta.linked.archi/zachman/tax#Process){:target="_blank"} ([Function](https://meta.linked.archi/zachman/tax#Process){:target="_blank"}) + [What](https://meta.linked.archi/zachman/tax#Inventory){:target="_blank"} ([Data](https://meta.linked.archi/zachman/tax#Inventory){:target="_blank"}) | Technology Reference Model |
| [**Visions**](https://meta.linked.archi/eaonapage/tax#Visions){:target="_blank"} (Capability Models) | [Business Mgmt](https://meta.linked.archi/zachman/tax#BusinessManagement){:target="_blank"} ([Owner](https://meta.linked.archi/zachman/tax#BusinessManagement){:target="_blank"}) | [What](https://meta.linked.archi/zachman/tax#Inventory){:target="_blank"} ([Data](https://meta.linked.archi/zachman/tax#Inventory){:target="_blank"}) + [Why](https://meta.linked.archi/zachman/tax#Motivation){:target="_blank"} ([Motivation](https://meta.linked.archi/zachman/tax#Motivation){:target="_blank"}) | Business Capability Map |
| [**Visions**](https://meta.linked.archi/eaonapage/tax#Visions){:target="_blank"} (Target Architecture) | [Architect](https://meta.linked.archi/zachman/tax#Architect){:target="_blank"} ([Designer](https://meta.linked.archi/zachman/tax#Architect){:target="_blank"}) | [How](https://meta.linked.archi/zachman/tax#Process){:target="_blank"} ([Function](https://meta.linked.archi/zachman/tax#Process){:target="_blank"}) + [Where](https://meta.linked.archi/zachman/tax#Distribution){:target="_blank"} ([Network](https://meta.linked.archi/zachman/tax#Distribution){:target="_blank"}) | Target State Architecture |
| [**Visions**](https://meta.linked.archi/eaonapage/tax#Visions){:target="_blank"} ([Roadmaps](https://meta.linked.archi/eaonapage/tax#Roadmap){:target="_blank"}) | [Executive](https://meta.linked.archi/zachman/tax#Executive){:target="_blank"} ([Planner](https://meta.linked.archi/zachman/tax#Executive){:target="_blank"}) | [When](https://meta.linked.archi/zachman/tax#Timing){:target="_blank"} ([Time](https://meta.linked.archi/zachman/tax#Timing){:target="_blank"}) | IT Roadmap |
| [**Landscapes**](https://meta.linked.archi/eaonapage/tax#Landscapes){:target="_blank"} ([Inventories](https://meta.linked.archi/eaonapage/tax#Inventory){:target="_blank"}) | [Engineer](https://meta.linked.archi/zachman/tax#Engineer){:target="_blank"} ([Builder](https://meta.linked.archi/zachman/tax#Engineer){:target="_blank"}) | [What](https://meta.linked.archi/zachman/tax#Inventory){:target="_blank"} ([Data](https://meta.linked.archi/zachman/tax#Inventory){:target="_blank"}) + [How](https://meta.linked.archi/zachman/tax#Process){:target="_blank"} ([Function](https://meta.linked.archi/zachman/tax#Process){:target="_blank"}) | Application Portfolio |
| [**Landscapes**](https://meta.linked.archi/eaonapage/tax#Landscapes){:target="_blank"} (Integration Maps) | [Architect](https://meta.linked.archi/zachman/tax#Architect){:target="_blank"} ([Designer](https://meta.linked.archi/zachman/tax#Architect){:target="_blank"}) | [Where](https://meta.linked.archi/zachman/tax#Distribution){:target="_blank"} ([Network](https://meta.linked.archi/zachman/tax#Distribution){:target="_blank"}) + [How](https://meta.linked.archi/zachman/tax#Process){:target="_blank"} ([Function](https://meta.linked.archi/zachman/tax#Process){:target="_blank"}) | Integration Landscape |
| [**Outlines**](https://meta.linked.archi/eaonapage/tax#Outlines){:target="_blank"} ([Solution Overviews](https://meta.linked.archi/eaonapage/tax#SolutionOverview){:target="_blank"}) | [Architect](https://meta.linked.archi/zachman/tax#Architect){:target="_blank"} ([Designer](https://meta.linked.archi/zachman/tax#Architect){:target="_blank"}) | [How](https://meta.linked.archi/zachman/tax#Process){:target="_blank"} + [What](https://meta.linked.archi/zachman/tax#Inventory){:target="_blank"} + [Where](https://meta.linked.archi/zachman/tax#Distribution){:target="_blank"} | Solution Overview |
| [**Designs**](https://meta.linked.archi/eaonapage/tax#Designs){:target="_blank"} ([Solution Designs](https://meta.linked.archi/eaonapage/tax#SolutionDesign){:target="_blank"}) | [Engineer](https://meta.linked.archi/zachman/tax#Engineer){:target="_blank"} ([Builder](https://meta.linked.archi/zachman/tax#Engineer){:target="_blank"}) | [How](https://meta.linked.archi/zachman/tax#Process){:target="_blank"} + [What](https://meta.linked.archi/zachman/tax#Inventory){:target="_blank"} + [Where](https://meta.linked.archi/zachman/tax#Distribution){:target="_blank"} + [Who](https://meta.linked.archi/zachman/tax#Responsibility){:target="_blank"} | Detailed Design |

### Using Both in Linked.Archi

Paste this into your model to classify a single artifact under both EA on a Page (CSVLOD) and Zachman at the same time:

```turtle
@prefix eaop:    <https://meta.linked.archi/eaonapage/onto#> .
@prefix eaoptax: <https://meta.linked.archi/eaonapage/tax#> .
@prefix zach:    <https://meta.linked.archi/zachman/onto#> .
@prefix zachtax: <https://meta.linked.archi/zachman/tax#> .
@prefix skos:    <http://www.w3.org/2004/02/skos/core#> .
@prefix ex:      <https://model.example.com/myea#> .

# A business capability model classified by both frameworks
ex:CapabilityModel a eaop:Vision ;
    skos:prefLabel "Enterprise Capability Model"@en ;
    eaop:classifiedByType eaoptax:BusinessCapabilityModel ;
    eaop:usedInProcess eaop:StrategicPlanning ;
    zach:classifiedByCell zachtax:R2C1_InventoryDefinition .

# A landscape diagram
ex:IntegrationMap a eaop:Landscape ;
    skos:prefLabel "System Integration Map"@en ;
    eaop:classifiedByType eaoptax:LandscapeDiagram ;
    eaop:usedInProcess eaop:TechnologyOptimization ;
    zach:classifiedByCell zachtax:R3C3_DistributionRepresentation .
```

### Completeness Analysis

Zachman's value is as a completeness check. By cross-referencing your EA on a Page artifacts against the Zachman grid, you can spot gaps:

```sparql
PREFIX zach:    <https://meta.linked.archi/zachman/onto#>
PREFIX zachtax: <https://meta.linked.archi/zachman/tax#>
PREFIX skos:    <http://www.w3.org/2004/02/skos/core#>

# Which Zachman cells have no artifacts?
SELECT ?cell ?cellLabel WHERE {
    ?cell skos:broader zachtax:Cell ;
          skos:prefLabel ?cellLabel .
    FILTER NOT EXISTS {
        ?artifact zach:classifiedByCell ?cell .
    }
}
```

---

## TOGAF × EA on a Page — Process Meets Evidence

TOGAF provides a detailed process (ADM) and content metamodel. EA on a Page provides an empirically validated view of what artifacts and processes actually work. The relationship is clarifying — EA on a Page shows which parts of TOGAF organizations actually use.

### Process Mapping

| EA on a Page Process | TOGAF ADM Phases | What Happens |
|---|---|---|
| [**Strategic Planning**](https://meta.linked.archi/eaonapage/onto#StrategicPlanning){:target="_blank"} | Preliminary, Phase A (Vision), Phase B-D (Architecture) | Business strategy → IT investment portfolio |
| [**Initiative Delivery**](https://meta.linked.archi/eaonapage/onto#InitiativeDelivery){:target="_blank"} | Phase E (Opportunities), Phase F (Migration), Phase G (Implementation) | Investment → working solution |
| [**Technology Optimization**](https://meta.linked.archi/eaonapage/onto#TechnologyOptimization){:target="_blank"} | Phase H (Change Management), continuous | Rationalize the IT landscape |

### Artifact Mapping

| EA on a Page Artifact | TOGAF Deliverable | TOGAF ADM Phase |
|---|---|---|
| [Principles](https://meta.linked.archi/eaonapage/tax#Principle){:target="_blank"} | Architecture Principles | Preliminary |
| [Business Capability Models](https://meta.linked.archi/eaonapage/tax#BusinessCapabilityModel){:target="_blank"} | [Business Architecture](https://meta.linked.archi/togaf/tax#BusinessDomain){:target="_blank"} (Phase B) | Phase B |
| Target State Architectures | Target Architecture | Phases B-D |
| [Roadmaps](https://meta.linked.archi/eaonapage/tax#Roadmap){:target="_blank"} | [Architecture Roadmap](https://meta.linked.archi/togaf/deliverable-templates#ArchitectureRoadmap){:target="_blank"} | Phase E-F |
| [Landscape Diagrams](https://meta.linked.archi/eaonapage/tax#LandscapeDiagram){:target="_blank"} | Baseline Architecture | Phases B-D |
| [Solution Overviews](https://meta.linked.archi/eaonapage/tax#SolutionOverview){:target="_blank"} | [Architecture Definition Document](https://meta.linked.archi/togaf/deliverable-templates#ArchitectureDefinitionDocument){:target="_blank"} | Phase E |
| [Solution Designs](https://meta.linked.archi/eaonapage/tax#SolutionDesign){:target="_blank"} | Transition Architecture | Phase F |
| [Technology Reference Models](https://meta.linked.archi/eaonapage/tax#TechnologyReferenceModel){:target="_blank"} | Standards Information Base | Preliminary |

### Practical Assessment

Kotusev's research found that organizations rarely follow the full TOGAF ADM. Instead, they converge on three processes (Strategic Planning, Initiative Delivery, Technology Optimization) regardless of which framework they claim to use. EA on a Page captures this reality.

In Linked.Archi, both are available. Use TOGAF's content metamodel for the entity types (Capability, Organization, DataEntity, etc.) and EA on a Page's CSVLOD for classifying the artifacts you produce.

---

## ADMIT × EA on a Page — Forces Meet Artifacts

ADMIT's design forces describe *what influences* architecture decisions. EA on a Page's artifacts describe *what you produce*. Together, they answer: "what forces drove the creation of this artifact?"

### The Connection

ADMIT's 20 design forces map to the forces that shape each CSVLOD artifact type:

| CSVLOD Type | Primary ADMIT Forces |
|---|---|
| [Considerations](https://meta.linked.archi/eaonapage/tax#Considerations){:target="_blank"} ([Principles](https://meta.linked.archi/eaonapage/tax#Principle){:target="_blank"}) | [Business](https://meta.linked.archi/admit/onto#BusinessForce){:target="_blank"}, [Enterprise](https://meta.linked.archi/admit/onto#EnterpriseForce){:target="_blank"}, [Security](https://meta.linked.archi/admit/onto#SecurityForce){:target="_blank"}, [Cost](https://meta.linked.archi/admit/onto#CostForce){:target="_blank"} |
| [Standards](https://meta.linked.archi/eaonapage/tax#Standards){:target="_blank"} ([Tech Ref Models](https://meta.linked.archi/eaonapage/tax#TechnologyReferenceModel){:target="_blank"}) | [Platform](https://meta.linked.archi/admit/onto#PlatformForce){:target="_blank"}, [Infrastructure](https://meta.linked.archi/admit/onto#InfrastructureForce){:target="_blank"}, [Integration](https://meta.linked.archi/admit/onto#IntegrationForce){:target="_blank"}, [Implementation/Pattern](https://meta.linked.archi/admit/onto#ImplementationPatternForce){:target="_blank"} |
| [Visions](https://meta.linked.archi/eaonapage/tax#Visions){:target="_blank"} (Capability Models) | [Business](https://meta.linked.archi/admit/onto#BusinessForce){:target="_blank"}, [Future](https://meta.linked.archi/admit/onto#FutureForce){:target="_blank"}, [Enterprise](https://meta.linked.archi/admit/onto#EnterpriseForce){:target="_blank"} |
| [Landscapes](https://meta.linked.archi/eaonapage/tax#Landscapes){:target="_blank"} ([Inventories](https://meta.linked.archi/eaonapage/tax#Inventory){:target="_blank"}) | [Enterprise](https://meta.linked.archi/admit/onto#EnterpriseForce){:target="_blank"}, [Infrastructure](https://meta.linked.archi/admit/onto#InfrastructureForce){:target="_blank"}, [Network](https://meta.linked.archi/admit/onto#NetworkForce){:target="_blank"}, [Storage](https://meta.linked.archi/admit/onto#StorageForce){:target="_blank"} |
| [Outlines](https://meta.linked.archi/eaonapage/tax#Outlines){:target="_blank"} ([Solution Overviews](https://meta.linked.archi/eaonapage/tax#SolutionOverview){:target="_blank"}) | [Business](https://meta.linked.archi/admit/onto#BusinessForce){:target="_blank"}, [Operation](https://meta.linked.archi/admit/onto#OperationForce){:target="_blank"}, [Change](https://meta.linked.archi/admit/onto#ChangeForce){:target="_blank"}, [Simplicity](https://meta.linked.archi/admit/onto#SimplicityForce){:target="_blank"} |
| [Designs](https://meta.linked.archi/eaonapage/tax#Designs){:target="_blank"} ([Solution Designs](https://meta.linked.archi/eaonapage/tax#SolutionDesign){:target="_blank"}) | [Implementation/Pattern](https://meta.linked.archi/admit/onto#ImplementationPatternForce){:target="_blank"}, [Integration](https://meta.linked.archi/admit/onto#IntegrationForce){:target="_blank"}, [Platform](https://meta.linked.archi/admit/onto#PlatformForce){:target="_blank"}, [Security](https://meta.linked.archi/admit/onto#SecurityForce){:target="_blank"} |

In Linked.Archi, you can link ADMIT forces to EA on a Page artifacts through the decisions extension:

```turtle
@prefix ad:    <https://meta.linked.archi/arch-decision#> .
@prefix admit: <https://meta.linked.archi/admit/onto#> .
@prefix eaop:  <https://meta.linked.archi/eaonapage/onto#> .
@prefix ex:    <https://model.example.com/myea#> .

# A decision to create a technology reference model
ex:ADR-TRM a ad:Decision ;
    skos:prefLabel "Establish Technology Reference Model"@en ;
    ad:influencedByForce ex:PlatformStandardization, ex:IntegrationSimplification ;
    ad:relatedConcept ex:TechRefModel .

ex:PlatformStandardization a admit:PlatformForce ;
    skos:prefLabel "Reduce platform sprawl"@en .

ex:IntegrationSimplification a admit:IntegrationForce ;
    skos:prefLabel "Standardize integration patterns"@en .

ex:TechRefModel a eaop:Standard ;
    skos:prefLabel "Enterprise Technology Reference Model"@en .
```

---

## Zachman × TOGAF — Classification Meets Content

Zachman's interrogatives map to TOGAF's architecture domains:

| Zachman Interrogative | TOGAF Domain |
|---|---|
| [What](https://meta.linked.archi/zachman/tax#Inventory){:target="_blank"} ([Data](https://meta.linked.archi/zachman/tax#Inventory){:target="_blank"}) | [Data Architecture](https://meta.linked.archi/togaf/tax#DataDomain){:target="_blank"} (Phase C) |
| [How](https://meta.linked.archi/zachman/tax#Process){:target="_blank"} ([Function](https://meta.linked.archi/zachman/tax#Process){:target="_blank"}) | [Application Architecture](https://meta.linked.archi/togaf/tax#ApplicationDomain){:target="_blank"} (Phase C) |
| [Where](https://meta.linked.archi/zachman/tax#Distribution){:target="_blank"} ([Network](https://meta.linked.archi/zachman/tax#Distribution){:target="_blank"}) | [Technology Architecture](https://meta.linked.archi/togaf/tax#TechnologyDomain){:target="_blank"} (Phase D) |
| [Who](https://meta.linked.archi/zachman/tax#Responsibility){:target="_blank"} ([People](https://meta.linked.archi/zachman/tax#Responsibility){:target="_blank"}) | [Business Architecture](https://meta.linked.archi/togaf/tax#BusinessDomain){:target="_blank"} (Phase B) — Organization |
| [When](https://meta.linked.archi/zachman/tax#Timing){:target="_blank"} ([Time](https://meta.linked.archi/zachman/tax#Timing){:target="_blank"}) | Migration Planning (Phase E-F) |
| [Why](https://meta.linked.archi/zachman/tax#Motivation){:target="_blank"} ([Motivation](https://meta.linked.archi/zachman/tax#Motivation){:target="_blank"}) | [Business Architecture](https://meta.linked.archi/togaf/tax#BusinessDomain){:target="_blank"} (Phase B) — Strategy |

Zachman's perspectives map to TOGAF's stakeholders and abstraction levels:

| Zachman Perspective | TOGAF Equivalent |
|---|---|
| [Executive](https://meta.linked.archi/zachman/tax#Executive){:target="_blank"} ([Planner](https://meta.linked.archi/zachman/tax#Executive){:target="_blank"}) | CIO, Business Owner |
| [Business Management](https://meta.linked.archi/zachman/tax#BusinessManagement){:target="_blank"} ([Owner](https://meta.linked.archi/zachman/tax#BusinessManagement){:target="_blank"}) | Business Architect |
| [Architect](https://meta.linked.archi/zachman/tax#Architect){:target="_blank"} ([Designer](https://meta.linked.archi/zachman/tax#Architect){:target="_blank"}) | Enterprise/Solution Architect |
| [Engineer](https://meta.linked.archi/zachman/tax#Engineer){:target="_blank"} ([Builder](https://meta.linked.archi/zachman/tax#Engineer){:target="_blank"}) | Application/Technology Architect |
| [Technician](https://meta.linked.archi/zachman/tax#Technician){:target="_blank"} ([Implementer](https://meta.linked.archi/zachman/tax#Technician){:target="_blank"}) | Developer, DBA |
| User ([Worker](https://meta.linked.archi/zachman/tax#Enterprise){:target="_blank"}) | End User |

---

## How they coexist in the knowledge graph

In Linked.Archi, all these frameworks coexist in the same graph. An architecture artifact can be simultaneously:

- A **TOGAF deliverable** (typed with `togaf:` classes)
- Classified by **EA on a Page** CSVLOD type (typed with `eaop:` classes, classified with `eaop:classifiedByType`)
- Tagged with **Zachman** cell (via `zach:classifiedByCell`)
- Driven by **ADMIT** forces (via `ad:influencedByForce`)
- Aligned with **BTABoK** practices (via `rdfs:seeAlso`)
- Covering **BizBOK** domains (via TOGAF/ArchiMate capability and value stream classes)

Frameworks are not competing alternatives — they're complementary classification lenses over the same architectural knowledge. You don't pick one; you use whichever combination answers your questions.

Run this query to list every artifact alongside its combined CSVLOD and Zachman classification:

```sparql
PREFIX eaop:    <https://meta.linked.archi/eaonapage/onto#>
PREFIX eaoptax: <https://meta.linked.archi/eaonapage/tax#>
PREFIX zach:    <https://meta.linked.archi/zachman/onto#>
PREFIX zachtax: <https://meta.linked.archi/zachman/tax#>
PREFIX skos:    <http://www.w3.org/2004/02/skos/core#>

# Show all artifacts with their multi-framework classification
SELECT ?artifact ?label ?csvlodType ?zachmanCell WHERE {
    ?artifact skos:prefLabel ?label ;
              a ?csvlodType .
    VALUES ?csvlodType {
        eaop:Consideration eaop:Standard eaop:Vision
        eaop:Landscape eaop:Outline eaop:Design
    }
    OPTIONAL {
        ?artifact zach:classifiedByCell ?zachmanCell .
    }
}
```

---

## Recommendations

| If you need... | Use |
|---|---|
| A content metamodel with entity types | TOGAF ontology + ArchiMate |
| An artifact classification system | EA on a Page (CSVLOD) |
| A completeness check for your artifacts | Zachman (6×6 grid) |
| A design forces checklist for decisions | ADMIT |
| Practitioner guidance and competencies | BTABoK |
| Business architecture mapping | BizBOK concepts via TOGAF/ArchiMate |
| Application portfolio rationalization | [TIME framework](../guide/time/modeling-guide.md) |

All of these share `arch:core` — use any combination without integration overhead.

---

## References

- [EA on a Page](https://eaonapage.com/) — Svyatoslav Kotusev
- [Zachman International](https://www.zachman.com/about-the-zachman-framework) — John Zachman
- [TOGAF Standard](https://pubs.opengroup.org/togaf-standard/) — The Open Group
- [ADMIT Framework](https://www.infoq.com/articles/admit-architecture-framework/) — Prasad Rao
- [BTABoK](https://iasa-global.github.io/btabok/) — IASA
- [BizBOK / Business Architecture Guild](https://www.businessarchitectureguild.org/page/002)
- [Frameworks Guide](../guide/frameworks-guide.md) — Linked.Archi documentation

---

*TOGAF is a registered trademark of The Open Group.*
