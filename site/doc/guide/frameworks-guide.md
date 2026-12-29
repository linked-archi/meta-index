---
title: "Frameworks Guide — TOGAF, Zachman, DoDAF, EA on a Page as OWL/SKOS"
description: "How enterprise architecture frameworks (TOGAF, Zachman, EA on a Page, DoDAF, ADMIT, TIME, ATAM) are modelled as OWL ontologies and SKOS taxonomies in Linked.Archi — with SPARQL queries, SHACL validation, and cross-framework comparisons."
date: 2025-05-07
tags: [TOGAF, zachman, EA-on-a-Page, ADMIT, enterprise-architecture, frameworks]
mainEntity: "https://meta.linked.archi/core#Framework"
about:
  - "https://meta.linked.archi/togaf/metamodel#"
  - "https://meta.linked.archi/zachman/onto#"
  - "https://meta.linked.archi/eaonapage/onto#"
  - "https://meta.linked.archi/admit/onto#"
  - "https://meta.linked.archi/core#Framework"
---
# Frameworks Guide — Enterprise Architecture Frameworks as Queryable Linked Data

Architecture frameworks like TOGAF, Zachman, and DoDAF tell you *how* to organize architecture work — what viewpoints to use, what artifacts to produce, what governance to apply. But most organizations adopt them as static documents: a PDF reference, a poster on the wall, a checklist nobody maintains.

Linked.Archi formalizes these frameworks as queryable semantic assets (OWL ontologies, SKOS taxonomies, SHACL shapes). This means you can run SPARQL queries like "which Zachman cells have no artifacts?" or "which TOGAF viewpoints does our model not cover?" — turning framework adoption from a compliance exercise into measurable, automated governance.

---

## Overview

| Framework | Type | Assets | Primary Value |
|-----------|------|--------|---------------|
| [TOGAF](#togaf) | Full metamodel | onto, metamodel, tax, viewpoints, deliverable-templates | Enterprise architecture governance and content metamodel |
| [DoDAF](#dodaf) | Full metamodel | onto, metamodel, tax, viewpoints | Defence architecture descriptions — 8 viewpoints, 52 models |
| [ADMIT](#admit) | Ontology + taxonomy | onto, tax, metamodel | Design forces checklist and architecture scoping |
| [TIME](#time-framework) | Assessment ontology | onto, tax, metamodel | Application portfolio rationalization |
| [Zachman](#zachman-framework) | Classification taxonomy + SHACL | taxonomy, shapes, metamodel, deliverable-templates | Artifact classification by 36 cells (interrogative × transformation) |
| [Platform Design](#platform-design) | Vocabulary taxonomy | taxonomy | Platform business design concepts |
| [EA on a Page](#ea-on-a-page-kotusev) | Full metamodel | onto, tax, metamodel, viewpoints, deliverable-templates, shapes | Evidence-based CSVLOD artifact taxonomy, EA processes, governance, maturity |
| [EDGY 23](#edgy-23) | Ontology + taxonomy | onto, tax, metamodel | Enterprise Design language — 16 elements across Identity, Architecture, Experience facets (see [Modelling Languages Guide](modeling-languages-guide.md#edgy-23)) |
| [ATAM](#atam-seicmu) | Evaluation ontology | onto, metamodel, tax | Architecture tradeoff analysis — utility trees, sensitivity/tradeoff points, risks |
| [ADD](#add-alignment-seicmu) | Method alignment | — (covered by `ad:arch-decision` + `refa:ref-arch`) | Attribute-driven design — iterative quality-driven architecture design |

---

## TOGAF

**Status:** Complete semantic asset set
**Source:** [The Open Group — TOGAF Standard](https://pubs.opengroup.org/togaf-standard/)
**Namespace:** [`https://meta.linked.archi/togaf/onto#`](https://meta.linked.archi/togaf/onto#){:target="_blank"} (TOGAF 10), [`https://meta.linked.archi/togaf9/onto#`](https://meta.linked.archi/togaf9/onto#){:target="_blank"} (TOGAF 9.2)

TOGAF is the most widely adopted enterprise architecture framework. Linked.Archi provides versioned representations for both TOGAF 10 and TOGAF 9.2. The TOGAF 10 Enterprise Metamodel (36 entity types) introduces Business Capability, Value Stream, Course of Action, and generic Function/Process/Event entities. The TOGAF 9.2 Content Metamodel (36 entity types) uses domain-prefixed entities (BusinessFunction, BusinessProcess, etc.). Each version has a taxonomy of its entity types. The 73 viewpoints, one for each artifact that TOGAF 10 lists by ADM phase, the 8 stakeholder roles, and the 5 deliverable templates with SPARQL queries are shared.

> **Disclaimer:** This is a community semantic representation. "TOGAF" is a registered trademark of The Open Group.

### Assets — TOGAF 10

| File | Namespace | Content |
|------|-----------|---------|
| [`10/togaf10-onto.ttl`](https://meta.linked.archi/togaf/onto){:target="_blank"} | [`https://meta.linked.archi/togaf/onto#`](https://meta.linked.archi/togaf/onto#){:target="_blank"} | 36 entity classes, 71 relationship types |
| [`10/togaf10-tax.ttl`](https://meta.linked.archi/togaf/tax){:target="_blank"} | [`https://meta.linked.archi/togaf/tax#`](https://meta.linked.archi/togaf/tax#){:target="_blank"} | The entity types and the other items of Figure 2-1 by group, and the relationship types |
| [`togaf-metamodel.ttl`](https://meta.linked.archi/togaf/metamodel){:target="_blank"} | [`https://meta.linked.archi/togaf/metamodel#`](https://meta.linked.archi/togaf/metamodel#){:target="_blank"} | Metamodel manifest |
| [`togaf-notation.ttl`](https://meta.linked.archi/togaf/notation){:target="_blank"} | [`https://meta.linked.archi/togaf/notation#`](https://meta.linked.archi/togaf/notation#){:target="_blank"} | Plain visual notation: a colour for each group of entities, one arrow for the relationships |
| [`togaf-vp.ttl`](https://meta.linked.archi/togaf/viewpoints){:target="_blank"} | [`https://meta.linked.archi/togaf/viewpoints#`](https://meta.linked.archi/togaf/viewpoints#){:target="_blank"} | 73 viewpoints by ADM phase, 8 stakeholders |
| [`togaf-shapes.ttl`](https://meta.linked.archi/togaf/shapes){:target="_blank"} | [`https://meta.linked.archi/togaf/shapes#`](https://meta.linked.archi/togaf/shapes#){:target="_blank"} | SHACL shapes: element names, and for TOGAF 10 the entity types each relationship relates |
| [`togaf-deliverable-templates.ttl`](https://meta.linked.archi/togaf/deliverable-templates){:target="_blank"} | [`https://meta.linked.archi/togaf/deliverable-templates#`](https://meta.linked.archi/togaf/deliverable-templates#){:target="_blank"} | 5 document templates with SPARQL |

### Assets — TOGAF 9.2

| File | Namespace | Content |
|------|-----------|---------|
| [`9.2/togaf9.2-onto.ttl`](https://meta.linked.archi/togaf9/onto){:target="_blank"} | [`https://meta.linked.archi/togaf9/onto#`](https://meta.linked.archi/togaf9/onto#){:target="_blank"} | 36 entity classes, 13 relationship types |
| [`9.2/togaf9.2-tax.ttl`](https://meta.linked.archi/togaf9/tax){:target="_blank"} | [`https://meta.linked.archi/togaf9/tax#`](https://meta.linked.archi/togaf9/tax#){:target="_blank"} | The entity types by domain |

### Relevance

TOGAF remains the dominant EA framework globally. The Open Group released TOGAF 10 in 2022, restructuring the Content Metamodel into the Enterprise Metamodel with new entities (Business Capability, Value Stream, Course of Action) and generalized concepts (Function, Process, Event replace the Business-prefixed variants). The 9.2 version is retained for backward compatibility with existing models.

---

## DoDAF

**Status:** Full semantic asset set (ontology, taxonomy, viewpoints, metamodel manifest)
**Source:** [DoDAF V2.02 — U.S. Department of Defense](https://dodcio.defense.gov/Library/DoD-Architecture-Framework/)
**Namespace:** `https://meta.linked.archi/dodaf/onto#`

The U.S. Department of Defense Architecture Framework (DoDAF) is the standard for defence architecture descriptions. DoDAF 2.0 (2010) shifted from rigid "products" to a data-centric approach with "Fit-for-Purpose" presentation — the framework defines the underlying data model, and architects create views tailored to each decision-maker's needs.

DoDAF organizes architectural data into 8 viewpoints containing 52 DoDAF-described Models. It has influenced NATO Architecture Framework (NAF) and the British Ministry of Defence Architecture Framework (MODAF).

### Assets

| File | Namespace | Content |
|------|-----------|---------|
| [`dodaf-onto.ttl`](https://meta.linked.archi/dodaf/onto){:target="_blank"} | [`https://meta.linked.archi/dodaf/onto#`](https://meta.linked.archi/dodaf/onto#){:target="_blank"} | 22 entity classes, 10 relationship types |
| [`dodaf-tax.ttl`](https://meta.linked.archi/dodaf/tax){:target="_blank"} | [`https://meta.linked.archi/dodaf/tax#`](https://meta.linked.archi/dodaf/tax#){:target="_blank"} | SKOS taxonomy classifying entities by the 8 viewpoints |
| [`dodaf-vp.ttl`](https://meta.linked.archi/dodaf/viewpoints){:target="_blank"} | [`https://meta.linked.archi/dodaf/viewpoints#`](https://meta.linked.archi/dodaf/viewpoints#){:target="_blank"} | 28 viewpoint individuals, 9 stakeholders |
| [`dodaf-metamodel.ttl`](https://meta.linked.archi/dodaf/metamodel){:target="_blank"} | [`https://meta.linked.archi/dodaf/metamodel#`](https://meta.linked.archi/dodaf/metamodel#){:target="_blank"} | Metamodel manifest |

### Viewpoints

| Viewpoint | Models | Focus |
|-----------|--------|-------|
| All (AV) | AV-1, AV-2 | Overarching context — overview, integrated dictionary |
| Capability (CV) | CV-1 through CV-7 | Capability requirements, phasing, dependencies, mappings |
| Data & Information (DIV) | DIV-1, DIV-2, DIV-3 | Conceptual, logical, and physical data models |
| Operational (OV) | OV-1 through OV-6c | Operational scenarios, activities, resource flows, rules, state transitions |
| Project (PV) | PV-1, PV-2, PV-3 | Portfolio relationships, timelines, capability mapping |
| Services (SvcV) | SvcV-1 through SvcV-10c | Service-oriented solution design |
| Standards (StdV) | StdV-1, StdV-2 | Standards profile and forecast |
| Systems (SV) | SV-1 through SV-10c | Legacy system descriptions |

### Relevance

DoDAF remains the mandated framework for U.S. Department of Defense architecture descriptions. Its influence extends to NATO (NAF v4) and allied defence organizations. The data-centric approach of DoDAF 2.0 aligns well with Linked.Archi's knowledge graph philosophy — both treat architectural data as the primary asset, with views as derived presentations.

The Data and Information Viewpoint (DIV-1/2/3) is particularly relevant to the ML-enabled systems discussion (Moin et al. 2023) — it provides the three-level data modelling pattern (conceptual → logical → physical) that the article contrasts with the missing ML data viewpoints.

### How to Use DoDAF in Linked.Archi — Capability-to-System Traceability

Paste this into a model file to define DoDAF capability-to-system traceability:

```turtle
@prefix dodaf: <https://meta.linked.archi/dodaf/onto#> .
@prefix ex:    <https://model.example.com/defense#> .

ex:ISRCapability a dodaf:Capability ;
    skos:prefLabel "Intelligence, Surveillance, and Reconnaissance"@en .

ex:TargetDetection a dodaf:OperationalActivity ;
    skos:prefLabel "Detect and Classify Targets"@en .

ex:ISRCapability dodaf:supports ex:TargetDetection .

ex:SensorFusionSystem a dodaf:System ;
    skos:prefLabel "Sensor Fusion System"@en ;
    dodaf:supports ex:TargetDetection .
```

Cross-framework query — map DoDAF capabilities to TOGAF business services:

```sparql
PREFIX arch:  <https://meta.linked.archi/core#>
PREFIX dodaf: <https://meta.linked.archi/dodaf/onto#>
PREFIX skos:  <http://www.w3.org/2004/02/skos/core#>
PREFIX togaf: <https://meta.linked.archi/togaf/onto#>

SELECT ?capability ?capLabel ?service ?svcLabel WHERE {
    ?capability a dodaf:Capability ; skos:prefLabel ?capLabel .
    ?service a togaf:BusinessService ; skos:prefLabel ?svcLabel .
    # Neither framework relates the two: a relationship of the core ontology.
    ?capability arch:dependsOn ?service .
}
```

---

## ADMIT

**Status:** Ontology + taxonomy with metamodel manifest
**Source:** [IT Architecture Design Framework: ADMIT — InfoQ (2013)](https://www.infoq.com/articles/admit-architecture-framework/)
**Author:** Prasad Rao
**Namespace:** `https://meta.linked.archi/admit/onto#`

ADMIT (Architecture-Driven Modernization of IT) is a practical architecture framework published as a single InfoQ article in 2013. It has not been updated since publication and has no active community, tooling, or certification program.

### Assets

| File | Namespace | Content |
|------|-----------|---------|
| [`admit-onto.ttl`](https://meta.linked.archi/admit/onto){:target="_blank"} | `admit/onto#` | 20 design force classes (`rdfs:subClassOf ad:Force`) |
| [`admit-tax.ttl`](https://meta.linked.archi/admit/tax){:target="_blank"} | `admit/tax#` | SKOS taxonomy (levels, domains, resources, lifecycle) |
| [`admit-metamodel.ttl`](https://meta.linked.archi/admit/metamodel){:target="_blank"} | `admit/metamodel#` | Metamodel manifest |

### What ADMIT Provides

ADMIT defines five concept groups:

1. **Architecture Levels** — Enterprise, Solution, System. The standard three-tier scoping model used across the industry. Maps to organizational hierarchy (company, department, team).

2. **Architecture Domains** — Business (Why), Information/Data (What), Application/Service (How), Technology (Where). The four standard EA domains, identical to TOGAF's four architecture domains.

3. **Architecture and Resource Dimensions** — Workload, Demand, Throughput, Latency, Capacity, Redundancy. The fundamental dimensions for infrastructure sizing and performance architecture.

4. **Architecture Design Forces (ADF)** — 20 forces organized into a checklist for systematic architecture decision-making. These are modelled as `owl:Class rdfs:subClassOf ad:Force`, making them usable with the architecture decisions extension.

5. **Architecture Development Lifecycle (ADLC)** — A 15-process lifecycle in five phases: Planning/Strategy, Design/Execution, Management/Governance, Optimization, Automation.

### Relevance Assessment

| Concept Group | Still Relevant? | Notes |
|---------------|----------------|-------|
| Architecture Levels | **Yes** | Universal scoping concept. TOGAF, SAFe, and most EA practices use the same three tiers. |
| Architecture Domains | **Yes** | The four standard EA domains. Unchanged since the 1990s. |
| Design Forces | **Yes** | The most valuable part of ADMIT. A practical 20-item checklist covering business, operations, aesthetics, future-proofing, simplicity, change, process, integration, patterns, enterprise concerns, constraints, failure, channels, content, platform, infrastructure, network, storage, security, and cost. These are timeless architecture concerns. |
| Resource Dimensions | **Yes** | Workload, Demand, Throughput, Latency, Capacity, Redundancy remain the fundamental dimensions. Cloud made them elastic, not obsolete. |
| Development Lifecycle | **Partially** | A simplified TOGAF ADM. Doesn't add much beyond what TOGAF provides. Predates continuous architecture, evolutionary architecture, and architecture-as-code approaches. |

### Scope Notes (Post-2013 Concerns)

ADMIT predates several major architectural paradigms:

- Cloud-native architecture and serverless
- DevOps and platform engineering
- API-first and event-driven design
- Data mesh and data products
- Site reliability engineering (SRE)
- Zero-trust security architecture
- AI/ML integration patterns

The design forces are generic enough to accommodate these (e.g., the Platform Force covers cloud platforms, the Security Force covers zero-trust), but the framework doesn't address them explicitly.

### How to Use ADMIT Design Forces in Architecture Decisions

The primary value of ADMIT in Linked.Archi is the **design forces**. They are modelled as OWL classes extending `ad:Force` from the architecture decisions extension, so they can be used directly in architecture decision records.

Paste this into a decision record to reference ADMIT forces systematically:

```turtle
@prefix ad:    <https://meta.linked.archi/arch-decision#> .
@prefix admit: <https://meta.linked.archi/admit/onto#> .
@prefix ex:    <https://model.example.com/myarch#> .

# Use ADMIT forces in a decision record
ex:PerformanceForce a admit:OperationForce ;
    skos:prefLabel "Payment latency SLA"@en ;
    ad:hasImportanceMeasure "critical" .

ex:BudgetForce a admit:CostForce ;
    skos:prefLabel "Infrastructure budget limit"@en .

ex:ADR-001 a ad:Decision ;
    ad:influencedByForce ex:PerformanceForce, ex:BudgetForce .
```

The **architecture levels** are useful for scoping architecture work:

```turtle
@prefix admit: <https://meta.linked.archi/admit/tax#> .

# Tag a model with its architecture level
ex:MyModel a arch:Model ;
    arch:modelScope admit:SolutionArchitecture .
```

---

## TIME Framework

**Status:** Full assessment ontology with metamodel manifest
**Source:** [Gartner TIME Model](https://www.gartner.com/en/information-technology/topics/enterprise-apps) | [SAP LeanIX TIME Documentation](https://help.sap.com/docs/leanix/ea/time) | [LeanIX Wiki](https://www.leanix.net/en/wiki/apm/gartner-time-model)
**Namespace:** `https://meta.linked.archi/time-framework/onto#`

The TIME (Tolerate, Invest, Migrate, Eliminate) framework is Gartner's model for application portfolio rationalization. It classifies applications into four quadrants based on functional fit (business value) and technical fit (technical health).

### Assets

| File | Namespace | Content |
|------|-----------|---------|
| [`time-onto.ttl`](https://meta.linked.archi/time-framework/onto){:target="_blank"} | `time-framework/onto#` | 10 classes, 25+ properties, 7 enumeration types, OWL quadrant classification |
| [`time-tax.ttl`](https://meta.linked.archi/time-framework/tax){:target="_blank"} | `time-framework/tax#` | 7 SKOS ConceptSchemes for controlled vocabularies |
| [`time-shapes.ttl`](https://meta.linked.archi/time-framework/shapes){:target="_blank"} | `time-framework/shapes#` | SHACL shapes for validation (required fields, value constraints, score ranges, disposition–rating consistency guard) |
| [`time-derivation.ttl`](https://meta.linked.archi/time-framework/derivation){:target="_blank"} | `time-framework/derivation#` | SHACL Rules for disposition movement derivation with PROV-O provenance |
| [`crossmappings/time-archimate.ttl`](https://meta.linked.archi/crossmappings/time-archimate){:target="_blank"}, [`time-togaf.ttl`](https://meta.linked.archi/crossmappings/time-togaf){:target="_blank"}, [`time-backstage.ttl`](https://meta.linked.archi/crossmappings/time-backstage){:target="_blank"} | `crossmappings/time-archimate#`, … | Cross-language SKOS mappings to ArchiMate, TOGAF, Backstage |
| [`time-metamodel.ttl`](https://meta.linked.archi/time-framework/metamodel){:target="_blank"} | `time-framework/metamodel#` | Metamodel manifest |
| `examples/time-framework-d3-demo.html` | — | [Interactive D3 visualization](../demos/time-framework-demo.html) |
| `examples/time-framework-example-data.jsonld` | — | Example assessment data |

### What TIME Provides

The TIME ontology is the most complete framework ontology after TOGAF. It defines:

**Core classes:**
- `timefw:Application` — an application in the portfolio
- `timefw:FitAssessment` — a point-in-time assessment with functional and technical fit scores
- `timefw:FitCriterion` — a criterion used to evaluate fit (e.g., capability coverage, maintainability)
- `timefw:FitCriterionScore` — a scored evaluation of one criterion
- `timefw:Evidence` — supporting evidence (security reports, vendor roadmaps, operations metrics)
- `timefw:TimeAssessmentModel` — the scoring model (scale, thresholds)
- `timefw:Person` — assessors and owners

**Controlled vocabularies:**
- TIME dispositions: Tolerate, Invest, Migrate, Eliminate
- Fit ratings: High, Low
- Fit dimensions: Functional, Technical, Cost
- Assessment statuses: Draft, Approved, Superseded, Rejected
- Evidence types: Architecture Review, Security Assessment, Operations Metrics, Cost Analysis, etc.
- Lifecycle states: Plan, Build, Run, Retire

**OWL classification:** The ontology includes OWL equivalent class definitions that automatically classify assessments into TIME quadrants based on their fit ratings:
- High functional + High technical = Invest
- High functional + Low technical = Migrate
- Low functional + High technical = Tolerate
- Low functional + Low technical = Eliminate

### Relevance

TIME is actively used across the industry. SAP LeanIX, Ardoq, and other EA tools implement it natively. The model is simple, actionable, and well-understood by business stakeholders. It's the standard approach for application portfolio rationalization.

### Why Both an Ontology and a Taxonomy?

The TIME framework is split into three layers — `time-onto.ttl` (OWL), `time-shapes.ttl` (SHACL), and `time-tax.ttl` (SKOS) — because they serve different consumers:

| Concern | Ontology ([`time-onto.ttl`](https://meta.linked.archi/time-framework/onto){:target="_blank"}) | Shapes ([`time-shapes.ttl`](https://meta.linked.archi/time-framework/shapes){:target="_blank"}) | Taxonomy ([`time-tax.ttl`](https://meta.linked.archi/time-framework/tax){:target="_blank"}) |
|---------|---------------------------|---------------------------|--------------------------|
| **Purpose** | Define structure, enable reasoning | Validate completeness and correctness | Organize concepts for navigation |
| **World assumption** | Open (infers new facts) | Closed (flags missing data) | N/A (classification) |
| **Contains** | Classes, properties, OWL restrictions, enumeration individuals | NodeShapes with cardinalities, value constraints, score ranges | SKOS ConceptSchemes grouping individuals |
| **Used by** | DL reasoners, SPARQL queries, model authoring | SHACL validators, CI/CD pipelines, data quality checks | Documentation generators, UI dropdowns, faceted search |
| **Example** | `owl:equivalentClass` auto-classifies High/High → InvestAssessment | `sh:in (Tolerate Invest Migrate Eliminate)` rejects invalid values | `skos:hasTopConcept` lists dispositions for a dropdown |

The individuals (`timefw:Tolerate`, `timefw:Invest`, etc.) are dual-typed as both `owl:NamedIndividual, timefw:TimeDisposition` and `skos:Concept`. This is not punning — it's multi-typing. The OWL type enables a reasoner to classify assessments automatically. The SKOS type enables docgen to render a navigable tree. The SHACL shapes use `sh:in` to enforce the same values as closed-world constraints.

**Concrete example** — the same four TIME dispositions are used by all three layers:

```turtle
# OWL (time-onto.ttl) — defines the enumeration and enables reasoning
timefw:TimeDisposition
    a owl:Class ;
    owl:oneOf ( timefw:Tolerate timefw:Invest timefw:Migrate timefw:Eliminate ) .

timefw:InvestAssessment
    owl:equivalentClass [
        owl:intersectionOf (
            timefw:FitAssessment
            [ owl:onProperty timefw:functionalFitRating ; owl:hasValue timefw:High ]
            [ owl:onProperty timefw:technicalFitRating ; owl:hasValue timefw:High ]
        )
    ] .
```

```turtle
# SHACL (time-shapes.ttl) — validates that every assessment has a valid disposition
:FitAssessmentShape a sh:NodeShape ;
    sh:targetClass timefw:FitAssessment ;
    sh:property [
        sh:path     timefw:timeDisposition ;
        sh:minCount 1 ;
        sh:maxCount 1 ;
        sh:in       ( timefw:Tolerate timefw:Invest timefw:Migrate timefw:Eliminate ) ;
        sh:message  "Every FitAssessment must have a valid timeDisposition."@en ;
    ] .
```

```sparql
# SKOS (time-tax.ttl) — UI dropdown query
PREFIX timetax: <https://meta.linked.archi/time-framework/tax#>

SELECT ?disposition ?label WHERE {
    timetax:TimeDispositionScheme skos:hasTopConcept ?disposition .
    ?disposition skos:prefLabel ?label .
}
```

This three-layer pattern (OWL for structure, SHACL for validation, SKOS for navigation) follows the Linked.Archi design principles — see [DD-2: Minimal OWL Profile with SHACL Constraints](design-decisions.md#dd-2-minimal-owl-profile-with-shacl-constraints) and [DD-7: SKOS for Taxonomies and Classification](design-decisions.md#dd-7-skos-for-taxonomies-and-classification). TIME is the only framework that uses OWL restrictions beyond the minimal profile, because automatic quadrant classification is the core value proposition of the TIME model.

### How to Use TIME for Application Portfolio Rationalization

For the full primer with worked examples, see the [TIME Primer & Modelling Guide](time/modeling-guide.md).

Paste this into a model file to classify an application with a TIME assessment:

```turtle
@prefix timefw: <https://meta.linked.archi/time-framework/onto#> .
@prefix ex:     <https://model.example.com/portfolio#> .

ex:LegacyCRM a timefw:Application ;
    skos:prefLabel "Legacy CRM System"@en ;
    timefw:businessOwner ex:SalesDirector ;
    timefw:lifecycleState timefw:Run ;
    timefw:hasFitAssessment ex:CRM-Assessment-2026 .

ex:CRM-Assessment-2026 a timefw:FitAssessment ;
    timefw:assessmentDate "2026-03-15"^^xsd:date ;
    timefw:functionalFitScore 4 ;
    timefw:technicalFitScore 2 ;
    timefw:functionalFitRating timefw:High ;
    timefw:technicalFitRating timefw:Low ;
    timefw:timeDisposition timefw:Migrate ;
    timefw:rationale "Strong business fit but aging technology stack (Java 8, on-prem only)."@en ;
    timefw:assessmentStatus timefw:Approved .
```

Query for migration candidates:

```sparql
PREFIX timefw: <https://meta.linked.archi/time-framework/onto#>

SELECT ?app ?label ?funcScore ?techScore WHERE {
    ?app a timefw:Application ;
         skos:prefLabel ?label ;
         timefw:hasFitAssessment ?assess .
    ?assess timefw:timeDisposition timefw:Migrate ;
            timefw:functionalFitScore ?funcScore ;
            timefw:technicalFitScore ?techScore ;
            timefw:assessmentStatus timefw:Approved .
}
ORDER BY ?techScore
```

---

## Zachman Framework

**Status:** Classification taxonomy with SHACL validation
**Source:** [Zachman International](https://www.zachman.com/about-the-zachman-framework) | [FEAC Institute](https://zachman-feac.com/zachman/about-the-zachman-framework/)
**Author:** John Zachman (1987)
**Namespace:** [`https://meta.linked.archi/zachman/onto#`](https://meta.linked.archi/zachman/onto#){:target="_blank"}

The Zachman Framework is a 6×6 classification schema formed by the intersection of six communication interrogatives and six reification transformations, producing 36 classification cells. It is not a methodology — it does not prescribe how to create artifacts, but rather classifies the complete logical space of descriptive representations of an enterprise.

> **Disclaimer:** This is a community semantic representation. "Zachman Framework" is a registered trademark of Zachman International, Inc.

### Assets

| File | Namespace | Content |
|------|-----------|---------|
| [`zachman-onto.ttl`](https://meta.linked.archi/zachman/onto){:target="_blank"} | [`https://meta.linked.archi/zachman/onto#`](https://meta.linked.archi/zachman/onto#){:target="_blank"} | OWL ontology: Framework individual, properties |
| [`zachman-tax.ttl`](https://meta.linked.archi/zachman/tax){:target="_blank"} | [`https://meta.linked.archi/zachman/tax#`](https://meta.linked.archi/zachman/tax#){:target="_blank"} | SKOS taxonomy: 6 Aspects, 6 Perspectives, 36 Cells |
| [`zachman-shapes.ttl`](https://meta.linked.archi/zachman/shapes){:target="_blank"} | [`https://meta.linked.archi/zachman/shapes#`](https://meta.linked.archi/zachman/shapes#){:target="_blank"} | SHACL validation: completeness and consistency checks |
| [`zachman-deliverable-templates.ttl`](https://meta.linked.archi/zachman/deliverable-templates){:target="_blank"} | [`https://meta.linked.archi/zachman/deliverable-templates#`](https://meta.linked.archi/zachman/deliverable-templates#){:target="_blank"} | EA Artifact Coverage Report (5 sections) |
| [`zachman-metamodel.ttl`](https://meta.linked.archi/zachman/metamodel){:target="_blank"} | [`https://meta.linked.archi/zachman/metamodel#`](https://meta.linked.archi/zachman/metamodel#){:target="_blank"} | Metamodel manifest (entry point) |

### What Zachman Provides

**Communication Interrogatives (columns)** — the six fundamental questions:
- What / Inventory, How / Process, Where / Distribution, Who / Responsibility, When / Timing, Why / Motivation

**Reification Transformations (rows)** — six levels of progressive concretization:
- Identification → Definition → Representation → Specification → Configuration → Instantiation

**Stakeholder Perspectives (row labels)** — six audience viewpoints:
- Executive/Planner → Business Management/Owner → Architect/Designer → Engineer/Builder → Technician/Implementer → Enterprise/Functioning Enterprise

**36 Cells** — the intersections (e.g., Inventory Identification, Process Representation, Distribution Specification)

### Relevance

The Zachman Framework is historically significant (1987) and still referenced in EA education and certification programs. However, it's rarely used as a primary framework in practice — most organizations use TOGAF, ArchiMate, or C4 for actual architecture work. Its value is as a classification lens: "have we covered all perspectives and all interrogatives?"

In Linked.Archi, the Zachman taxonomy enables tagging architecture artifacts with their perspective and focus, enabling completeness analysis across the full 36-cell matrix.

### How to Use Zachman for Architecture Completeness Checks

For the full primer with worked examples, see the [Zachman Primer & Modelling Guide](zachman/modeling-guide.md).

Paste this into a model file to classify an artifact by Zachman cell:

```turtle
@prefix zach: <https://meta.linked.archi/zachman/onto#> .
@prefix zachtax: <https://meta.linked.archi/zachman/tax#> .

# Axis-level classification (row + column)
ex:DataModelViewpoint a arch:Viewpoint ;
    skos:prefLabel "Logical Data Model"@en ;

# Cell-level classification (direct)
ex:LogicalDataModel a arch:Model ;
    skos:prefLabel "Customer Domain Logical Data Model"@en ;
    zach:classifiedByCell zachtax:R3C1_InventoryRepresentation .
```

---

## Platform Design

**Status:** Vocabulary taxonomy
**Source:** [Platform Design Toolkit](https://platformdesigntoolkit.com/)
**Author:** Simone Cicero
**Namespace:** [`https://meta.linked.archi/platform-design#`](https://meta.linked.archi/platform-design#){:target="_blank"}

A SKOS taxonomy capturing the key concepts of platform business design — stakeholders (consumer, producer, enabler, keystone), assets, capabilities, stories, needs, solutions, touchpoints, value exchange, compensation, and channels.

### Assets

| File | Namespace | Content |
|------|-----------|---------|
| [`pd-tax.ttl`](https://meta.linked.archi/platform-design){:target="_blank"} | [`https://meta.linked.archi/platform-design#`](https://meta.linked.archi/platform-design#){:target="_blank"} | SKOS concept scheme with 15 concepts |

### Relevance

Platform design is increasingly relevant as organizations build platform ecosystems (API platforms, marketplace platforms, developer platforms). The taxonomy provides the vocabulary for describing platform stakeholders and their interactions. It complements the Backstage modelling language (which focuses on the developer portal catalogue) with the broader platform business model perspective.

---

## EA on a Page (Kotusev)

**Status:** Full semantic asset set (ontology, taxonomy, metamodel, viewpoints, deliverable templates, SHACL shapes)
**Source:** [EA on a Page](https://eaonapage.com/) | [BCS Article — Artifacts](https://www.bcs.org/articles-opinion-and-research/enterprise-architecture-on-a-single-page) | [BCS Article — Practice](https://www.bcs.org/articles-opinion-and-research/enterprise-architecture-practice-on-a-single-page)
**Author:** Svyatoslav Kotusev
**Academic source:** Kotusev, S. (2019). Enterprise architecture and enterprise architecture artifacts. *Journal of Information Technology*, 34(2), 102-128.
**Namespace:** [`https://meta.linked.archi/eaonapage/onto#`](https://meta.linked.archi/eaonapage/onto#){:target="_blank"}

EA on a Page is an evidence-based EA framework rooted in empirical research across 27+ organizations. Unlike prescriptive frameworks (TOGAF, Zachman), it describes how EA practices actually work — what artifacts organizations produce, what processes they follow, and what benefits they realize.

### Assets

| File | Namespace | Content |
|------|-----------|---------|
| [`eaonapage-onto.ttl`](https://meta.linked.archi/eaonapage/onto){:target="_blank"} | [`https://meta.linked.archi/eaonapage/onto#`](https://meta.linked.archi/eaonapage/onto#){:target="_blank"} | 7 artifact type classes (CSVLOD), 3 process classes with I/O and phases, 4 participant roles, governance model (bodies, tiers, arrangements), maturity stages, governance activities, 24 properties |
| [`eaonapage-tax.ttl`](https://meta.linked.archi/eaonapage/tax){:target="_blank"} | [`https://meta.linked.archi/eaonapage/tax#`](https://meta.linked.archi/eaonapage/tax#){:target="_blank"} | SKOS taxonomy of 24 artifacts with process linkage, 5 classification dimension facets (nature, focus, scope, lifecycle, frequency), maturity model (Stage 0–3 with challenges/benefits), governance classification (tiers, bodies, activities) |
| [`eaonapage-metamodel.ttl`](https://meta.linked.archi/eaonapage/metamodel){:target="_blank"} | [`https://meta.linked.archi/eaonapage/metamodel#`](https://meta.linked.archi/eaonapage/metamodel#){:target="_blank"} | Metamodel manifest (v0.3.0) wiring all assets together |
| [`eaonapage-viewpoints.ttl`](https://meta.linked.archi/eaonapage/viewpoints){:target="_blank"} | [`https://meta.linked.archi/eaonapage/viewpoints#`](https://meta.linked.archi/eaonapage/viewpoints#){:target="_blank"} | 8 viewpoints in 4 categories (Strategic, Optimization, Delivery, Governance) with viewpoint catalogue |
| [`eaonapage-deliverable-templates.ttl`](https://meta.linked.archi/eaonapage/deliverable-templates){:target="_blank"} | [`https://meta.linked.archi/eaonapage/deliverable-templates#`](https://meta.linked.archi/eaonapage/deliverable-templates#){:target="_blank"} | 8 deliverable templates with 32 structured sections |
| [`eaonapage-shapes.ttl`](https://meta.linked.archi/eaonapage/shapes){:target="_blank"} | [`https://meta.linked.archi/eaonapage/shapes#`](https://meta.linked.archi/eaonapage/shapes#){:target="_blank"} | SHACL validation shapes for artifacts, processes, governance, and maturity |

### The CSVLOD Artifact Taxonomy

The core contribution of EA on a Page is the CSVLOD taxonomy — six general types of EA artifacts classified by their usage and purpose:

| Type | Purpose | Scope | Lifecycle | Nature | Focus | Examples |
|------|---------|-------|-----------|--------|-------|----------|
| **Considerations** | Governance rules for IT decisions | Organization-wide | Permanent | Rules | Business | Principles, Policies, Guidelines |
| **Standards** | Approved technologies and patterns | Organization-wide | Permanent | Rules | IT | Technology Reference Models, Patterns |
| **Visions** | Desired future state | Organization-wide | Long-lived | Structures | Business | Business Capability Models, Target Architectures, Roadmaps |
| **Landscapes** | Current state baseline | Organization-wide | Long-lived | Structures | IT | Landscape Diagrams, Inventories, System Portfolios |
| **Outlines** | Initiative-level architecture | Initiative-scoped | Short-lived | Solutions | Business | Solution Overviews, Options Assessments |
| **Designs** | Implementation specifications | Project-scoped | Short-lived | Solutions | IT | Solution Designs, Interface Contracts |

### The Three EA Processes

Each process uses two artifact types:

| Process | Artifacts Used | Goal | Participants |
|---------|---------------|------|-------------|
| **Strategic Planning** | Considerations + Visions | Convert business strategy into IT investment portfolio | Business leaders, IT leaders, Enterprise architects |
| **Initiative Delivery** | Outlines + Designs | Turn each investment into a working solution | Solution architects, Delivery teams |
| **Technology Optimization** | Standards + Landscapes | Rationalize the existing IT landscape | Enterprise architects, Technology specialists |

### Mapping to Linked.Archi

The CSVLOD types map to existing Linked.Archi concepts, but from a different angle — by *usage and purpose* rather than *content type*:

| CSVLOD Type | Linked.Archi Equivalent | Mapping Rationale |
|---|---|---|
| Considerations | [`ad:Principle`](https://meta.linked.archi/arch-decision#Principle){:target="_blank"}, [`ad:Policy`](https://meta.linked.archi/arch-decision#Policy){:target="_blank"}, [`ad:Constraint`](https://meta.linked.archi/arch-decision#Constraint){:target="_blank"} | Governance rules that constrain decisions |
| Standards | [`refa:ReferenceArchitecture`](https://meta.linked.archi/ref-arch#ReferenceArchitecture){:target="_blank"}, [`refa:Pattern`](https://meta.linked.archi/ref-arch#Pattern){:target="_blank"}, [`refa:Standard`](https://meta.linked.archi/ref-arch#Standard){:target="_blank"} | Reusable approved solutions |
| Visions | [`arch:Model`](https://meta.linked.archi/core#Model){:target="_blank"} (purpose: Designing) + [`togaf:Capability`](https://meta.linked.archi/togaf/onto#Capability){:target="_blank"} | Future-state models |
| Landscapes | [`arch:Model`](https://meta.linked.archi/core#Model){:target="_blank"} (purpose: Informing) + TIME assessments | Current-state inventories |
| Outlines | [`ad:Decision`](https://meta.linked.archi/arch-decision#Decision){:target="_blank"} + [`ad:Option`](https://meta.linked.archi/arch-decision#Option){:target="_blank"} | Initiative-level decision records |
| Designs | [`arch:Model`](https://meta.linked.archi/core#Model){:target="_blank"} (purpose: Designing) | Project-level specifications |

### How to Use EA on a Page in Linked.Archi

Classify your architecture artifacts using the CSVLOD types:

```turtle
@prefix eaop:    <https://meta.linked.archi/eaonapage/onto#> .
@prefix eaoptax: <https://meta.linked.archi/eaonapage/tax#> .
@prefix arch:    <https://meta.linked.archi/core#> .
@prefix skos:    <http://www.w3.org/2004/02/skos/core#> .
@prefix ex:      <https://model.example.com/myea#> .

# A Vision artifact — business capability model
ex:CapabilityModel a eaop:Vision ;
    skos:prefLabel "Enterprise Capability Model 2027"@en ;
    eaop:classifiedByType eaoptax:BusinessCapabilityModel ;
    eaop:usedInProcess eaop:StrategicPlanning .

# A Landscape artifact — application inventory
ex:AppInventory a eaop:Landscape ;
    skos:prefLabel "Application Portfolio Inventory"@en ;
    eaop:classifiedByType eaoptax:Inventory ;
    eaop:usedInProcess eaop:TechnologyOptimization .

# An Outline artifact — solution overview for an initiative
ex:PaymentModernization a eaop:Outline ;
    skos:prefLabel "Payment Platform Modernization — Solution Overview"@en ;
    eaop:classifiedByType eaoptax:SolutionOverview ;
    eaop:usedInProcess eaop:InitiativeDelivery .

# A Consideration — architecture principle
ex:CloudFirstPrinciple a eaop:Consideration ;
    skos:prefLabel "Cloud-First Principle"@en ;
    eaop:classifiedByType eaoptax:Principle ;
    eaop:usedInProcess eaop:StrategicPlanning .

# Inter-type relationship
ex:CloudFirstPrinciple eaop:influenceCreation ex:CapabilityModel .
ex:CapabilityModel eaop:initiateNew ex:PaymentModernization .
```

### SPARQL: Artifact Portfolio by CSVLOD Type

```sparql
PREFIX eaop:    <https://meta.linked.archi/eaonapage/onto#>
PREFIX eaoptax: <https://meta.linked.archi/eaonapage/tax#>
PREFIX skos:    <http://www.w3.org/2004/02/skos/core#>

SELECT ?group ?groupLabel (COUNT(?artifact) AS ?count) WHERE {
    ?group skos:broader eaoptax:ArtifactTypes ;
           skos:prefLabel ?groupLabel .
    OPTIONAL {
        ?type skos:broader ?group .
        ?artifact eaop:classifiedByType ?type .
    }
}
GROUP BY ?group ?groupLabel
ORDER BY DESC(?count)
```

### Why EA on a Page Matters

Most EA frameworks tell you what you *should* do. EA on a Page tells you what *actually works*. The CSVLOD taxonomy is particularly valuable because it provides a simple, empirically validated classification that helps organizations understand what artifacts they need and why — without the overhead of TOGAF's 1800 pages.

In Linked.Archi, the CSVLOD types serve as a cross-cutting classification layer. Any `arch:Model`, `ad:Decision`, or `ad:Principle` can be additionally typed with a CSVLOD class to indicate its role in the EA practice. This enables portfolio-level queries like "show me all our Visions" or "which Landscapes are outdated?"

---

## EDGY 23

> **Moved:** EDGY is a modelling language, not a framework. See the [Modelling Languages Guide](modeling-languages-guide.md#edgy-23) for the full EDGY documentation.

---

## ATAM (SEI/CMU)

**Status:** Evaluation ontology with metamodel manifest
**Source:** [SEI ATAM Collection](https://sei.cmu.edu/library/architecture-tradeoff-analysis-method-collection/) | [ATAM Technical Report (PDF)](https://resources.sei.cmu.edu/asset_files/TechnicalReport/2000_005_001_13706.pdf)
**Authors:** Rick Kazman, Mark Klein, Paul Clements (SEI/CMU, 2000)
**Namespace:** `https://meta.linked.archi/atam/onto#`

The Architecture Tradeoff Analysis Method (ATAM) is the industry standard for evaluating software architectures against quality attribute goals. Developed by the Software Engineering Institute at Carnegie Mellon University, ATAM systematically identifies risks, sensitivity points, and tradeoff points in an architecture.

### Assets

| File | Namespace | Content |
|------|-----------|---------|
| [`atam-onto.ttl`](https://meta.linked.archi/atam/onto){:target="_blank"} | `atam/onto#` | A relationship type for each link whose two ends can be placed on a view ([`atam:AffectsElement`](https://meta.linked.archi/atam/onto#AffectsElement){:target="_blank"} over [`atam:affectsElement`](https://meta.linked.archi/atam/onto#affectsElement){:target="_blank"}, so drawing one writes the same triple); 7 classes (UtilityTree, QABranch, SensitivityPoint, TradeoffPoint, ArchitecturalRisk, NonRisk, RiskTheme, ATAMEvaluation), 15+ properties |
| [`atam-metamodel.ttl`](https://meta.linked.archi/atam/metamodel){:target="_blank"} | `atam/metamodel#` | Metamodel manifest |
| [`atam-tax.ttl`](https://meta.linked.archi/atam/tax){:target="_blank"} | `atam/tax#` | The element types in three groups — the evaluation, the utility tree, the findings — and the relationship types in three |

### What ATAM Adds Beyond Existing Extensions

ATAM's QA scenarios are already modelled as `ad:QualityAttributeRequirement` with the full QAS structure (stimulus, response, measure). Architectural approaches are already `refa:Pattern` and `refa:Tactic`. What ATAM adds is the **evaluation layer** — concepts that emerge when you analyze scenarios against approaches:

| ATAM Concept | What it captures | Linked.Archi Class |
|---|---|---|
| **Utility Tree** | Hierarchical decomposition of quality attributes into prioritized scenarios | [`atam:UtilityTree`](https://meta.linked.archi/atam/onto#UtilityTree){:target="_blank"} + [`atam:QualityAttributeBranch`](https://meta.linked.archi/atam/onto#QualityAttributeBranch){:target="_blank"} |
| **Sensitivity Point** | An element where a small change has a large QA impact | [`atam:SensitivityPoint`](https://meta.linked.archi/atam/onto#SensitivityPoint){:target="_blank"} |
| **Tradeoff Point** | An element that's a sensitivity point for *multiple* competing QAs | [`atam:TradeoffPoint`](https://meta.linked.archi/atam/onto#TradeoffPoint){:target="_blank"} (subclass of SensitivityPoint) |
| **Architectural Risk** | A decision that may not achieve its QA response | [`atam:ArchitecturalRisk`](https://meta.linked.archi/atam/onto#ArchitecturalRisk){:target="_blank"} |
| **Non-Risk** | A decision confirmed safe upon analysis | [`atam:NonRisk`](https://meta.linked.archi/atam/onto#NonRisk){:target="_blank"} |
| **Risk Theme** | A systemic pattern of risks across the architecture | [`atam:RiskTheme`](https://meta.linked.archi/atam/onto#RiskTheme){:target="_blank"} |
| **ATAM Evaluation** | A complete evaluation session linking all findings | [`atam:ATAMEvaluation`](https://meta.linked.archi/atam/onto#ATAMEvaluation){:target="_blank"} |

### How ATAM Connects to Other Extensions

ATAM is designed to compose with the decisions and ref-arch extensions:

```
ad:arch-decision                    atam:atam/onto                    refa:ref-arch
────────────────                    ──────────────                    ─────────────
ad:QualityAttributeRequirement ←──→ atam:hasScenario                  refa:Pattern
  (QAS: stimulus/response/measure)  atam:identifiedInScenario         refa:Tactic
                                                                        ↓
ad:Decision ←───────────────────── atam:riskInDecision          atam:riskInApproach
                                    atam:ArchitecturalRisk
                                    atam:SensitivityPoint
                                    atam:TradeoffPoint
```

### Example: ATAM Evaluation of a Payment Platform

```turtle
@prefix atam:     <https://meta.linked.archi/atam/onto#> .
@prefix ad:       <https://meta.linked.archi/arch-decision#> .
@prefix iso25010: <https://meta.linked.archi/iso25010#> .
@prefix am:       <https://meta.linked.archi/archimate3/onto#> .
@prefix ex:       <https://model.example.com/atam#> .

# The evaluation
ex:PaymentATAM a atam:ATAMEvaluation ;
    skos:prefLabel "Payment Platform ATAM — Q1 2026"@en ;
    atam:evaluatesArchitecture ex:PaymentPlatformModel ;
    atam:hasUtilityTree ex:PaymentUtilityTree ;
    atam:identifiedRisk ex:Risk-SingleDB ;
    atam:identifiedTradeoffPoint ex:TP-Encryption ;
    atam:identifiedSensitivityPoint ex:SP-PoolSize ;
    atam:identifiedRiskTheme ex:RT-DataTierRedundancy .

# Utility tree
ex:PaymentUtilityTree a atam:UtilityTree ;
    skos:prefLabel "Payment Platform Utility Tree"@en ;
    atam:hasQABranch ex:AvailabilityBranch, ex:PerformanceBranch, ex:SecurityBranch .

ex:AvailabilityBranch a atam:QualityAttributeBranch ;
    skos:prefLabel "Availability"@en ;
    atam:branchQualityAttribute iso25010:Availability ;
    atam:hasScenario ex:FailoverScenario, ex:PeakLoadScenario .

# A QA scenario (reuses ad:QualityAttributeRequirement)
ex:FailoverScenario a ad:QualityAttributeRequirement ;
    skos:prefLabel "Payment gateway failover"@en ;
    ad:onQualityAttribute iso25010:Availability ;
    ad:qasStimulus "Primary payment gateway becomes unreachable"@en ;
    ad:qasResponse "System fails over to secondary within 5 seconds"@en ;
    ad:qasResponseMeasure "Zero lost transactions"@en ;
    atam:scenarioPriority "(H,M)" .

# A tradeoff point — encryption helps security but hurts performance
ex:TP-Encryption a atam:TradeoffPoint ;
    skos:prefLabel "Encryption at rest for payment data"@en ;
    atam:sensitiveToQA iso25010:Confidentiality, iso25010:TimeBehaviour ;
    atam:affectsElement ex:PaymentDB ;
    atam:identifiedInScenario ex:EncryptionScenario ;
    skos:scopeNote "Enabling encryption improves confidentiality but degrades query performance by ~15%."@en .

# A risk — single database has no failover
ex:Risk-SingleDB a atam:ArchitecturalRisk ;
    skos:prefLabel "Single database instance — no failover"@en ;
    atam:riskForQA iso25010:Availability ;
    atam:riskInDecision ex:ADR-042 ;
    atam:identifiedInScenario ex:FailoverScenario .

# A risk theme — pattern across multiple risks
ex:RT-DataTierRedundancy a atam:RiskTheme ;
    skos:prefLabel "Insufficient redundancy in data tier"@en ;
    atam:themeIncludesRisk ex:Risk-SingleDB, ex:Risk-NoBackup .
```

### SPARQL: Find All Tradeoff Points

```sparql
PREFIX atam:     <https://meta.linked.archi/atam/onto#>
PREFIX iso25010: <https://meta.linked.archi/iso25010#>

SELECT ?tp ?label ?qa1 ?qa2 WHERE {
    ?tp a atam:TradeoffPoint ;
        skos:prefLabel ?label ;
        atam:sensitiveToQA ?qa1, ?qa2 .
    ?qa1 skos:prefLabel ?qa1Label .
    ?qa2 skos:prefLabel ?qa2Label .
    FILTER(?qa1 != ?qa2)
}
```

### Relevance

ATAM remains the most widely referenced architecture evaluation method. It's taught in university courses, used in government and defence procurement, and referenced by BTABoK, SEI, and ISO 42030 (architecture evaluation). The concepts (utility trees, sensitivity/tradeoff points, risks) are used even by teams that don't formally run ATAM evaluations.

---

## ADD Alignment (SEI/CMU)

**Source:** [ADD Version 2.0 — SEI](https://resources.sei.cmu.edu/library/asset-view.cfm?assetID=8147) | [ADD 3.0 — Rethinking Drivers and Decisions](https://www.sei.cmu.edu/library/add-30-rethinking-drivers-and-decisions-in-the-design-process/) | [Designing Software Architectures (Cervantes & Kazman, 2016)](https://resources.sei.cmu.edu/library/asset-view.cfm?assetid=513813)
**Authors:** Len Bass, Paul Clements, Rick Kazman, Humberto Cervantes (SEI/CMU)

The Attribute-Driven Design (ADD) method is the SEI's systematic approach to designing software architectures based on quality attribute requirements. ADD is the *design* companion to ATAM (which *evaluates* architectures). Together they form a complete design-evaluate cycle.

### Why ADD Doesn't Need Separate Semantic Assets

The `ad:arch-decision` extension was explicitly designed around ADD concepts. Every ADD concept maps directly to an existing Linked.Archi class:

| ADD Concept | Linked.Archi Class | Notes |
|---|---|---|
| **Iteration** | [`ad:Iteration`](https://meta.linked.archi/arch-decision#Iteration){:target="_blank"} | Groups decisions and goals for one ADD cycle |
| **Design Goal** | [`ad:hasDecisionGoal`](https://meta.linked.archi/arch-decision#hasDecisionGoal){:target="_blank"} → `skos:Concept` | What the iteration aims to achieve (select ref-arch, choose tactic, etc.) |
| **ASR (Architecturally Significant Requirement)** | [`ad:QualityAttributeRequirement`](https://meta.linked.archi/arch-decision#QualityAttributeRequirement){:target="_blank"}, [`ad:FunctionalRequirement`](https://meta.linked.archi/arch-decision#FunctionalRequirement){:target="_blank"}, [`ad:Constraint`](https://meta.linked.archi/arch-decision#Constraint){:target="_blank"} | The forces driving the iteration |
| **Quality Attribute Scenario** | [`ad:QualityAttributeRequirement`](https://meta.linked.archi/arch-decision#QualityAttributeRequirement){:target="_blank"} with QAS properties | Full stimulus → response → measure structure |
| **Candidate Design Concept** | [`ad:Option`](https://meta.linked.archi/arch-decision#Option){:target="_blank"} | Each option addresses forces and impacts elements |
| **Selected Design Concept** | [`ad:hasSelectedOption`](https://meta.linked.archi/arch-decision#hasSelectedOption){:target="_blank"} | The chosen option |
| **Architectural Pattern** | [`refa:Pattern`](https://meta.linked.archi/ref-arch#Pattern){:target="_blank"}, [`refa:ArchitecturalPattern`](https://meta.linked.archi/ref-arch#ArchitecturalPattern){:target="_blank"} | Reusable solutions applied in options |
| **Tactic** | [`refa:Tactic`](https://meta.linked.archi/ref-arch#Tactic){:target="_blank"} with `addressedQA`/`impactedQA` | Primitive design techniques |
| **Design Decision** | [`ad:Decision`](https://meta.linked.archi/arch-decision#Decision){:target="_blank"} | Records the choice, rationale, and affected elements |
| **Element Decomposition** | [`arch:hasPart`](https://meta.linked.archi/core#hasPart){:target="_blank"} / [`arch:partOf`](https://meta.linked.archi/core#partOf){:target="_blank"} | Recursive decomposition of the system |
| **Design Concept Catalog** (ADD 3.0) | [`refa:ReferenceArchitecture`](https://meta.linked.archi/ref-arch#ReferenceArchitecture){:target="_blank"}, [`refa:ReferenceModel`](https://meta.linked.archi/ref-arch#ReferenceModel){:target="_blank"} | Catalogues of approved patterns and technologies |

### The ADD Process in Linked.Archi

ADD's 5 steps map to the existing extensions:

**Step 1 — Choose an element to design** → Select an `arch:Element` from the `arch:Model`

**Step 2 — Identify ASRs** → Gather `ad:QualityAttributeRequirement`, `ad:FunctionalRequirement`, and `ad:Constraint` instances. Prioritize using `ad:hasImportanceMeasure`.

**Step 3 — Generate a design solution** → Create `ad:Option` instances, each including `refa:Pattern` and `refa:Tactic` via `ad:includesConcept`. Record element impact via `ad:addsConcept`, `ad:modifiesConcept`, `ad:removesConcept`.

**Step 4 — Inventory remaining requirements** → Check which `ad:Force` instances are addressed by the selected option. Identify unsatisfied requirements for the next iteration.

**Step 5 — Repeat** → Create a new `ad:Iteration` with its own goals and decisions.

### Example: One ADD Iteration

```turtle
@prefix ad:       <https://meta.linked.archi/arch-decision#> .
@prefix refa:     <https://meta.linked.archi/ref-arch#> .
@prefix am:       <https://meta.linked.archi/archimate3/onto#> .
@prefix iso25010: <https://meta.linked.archi/iso25010#> .
@prefix ex:       <https://model.example.com/add#> .

# The iteration
ex:Iteration1 a ad:Iteration ;
    skos:prefLabel "ADD Iteration 1 — Establish Overall Structure"@en ;
    ad:hasDecisionGoal ex:GoalSelectRefArch .

ex:GoalSelectRefArch a skos:Concept ;
    skos:prefLabel "Select reference architecture for the payment platform"@en .

# The driving ASRs (forces)
ex:AvailabilityReq a ad:QualityAttributeRequirement ;
    skos:prefLabel "99.99% availability for payment processing"@en ;
    ad:onQualityAttribute iso25010:Availability ;
    ad:qasStimulus "Server failure during peak load"@en ;
    ad:qasResponseMeasure "Failover within 5 seconds"@en ;
    ad:hasImportanceMeasure "critical" .

ex:ModifiabilityReq a ad:QualityAttributeRequirement ;
    skos:prefLabel "Add new payment provider in < 2 weeks"@en ;
    ad:onQualityAttribute iso25010:Modifiability ;
    ad:hasImportanceMeasure "high" .

# The options — each includes patterns and tactics
ex:MicroservicesOption a ad:Option ;
    skos:prefLabel "Microservices with Event-Driven Processing"@en ;
    ad:addressesForce ex:AvailabilityReq, ex:ModifiabilityReq ;
    ad:includesConcept ex:MicroservicesPattern, ex:EventDrivenPattern ;
    ad:addsConcept ex:APIGateway, ex:EventBus, ex:PaymentAdapter .

ex:MonolithOption a ad:Option ;
    skos:prefLabel "Modular Monolith with Plugin Architecture"@en ;
    ad:addressesForce ex:ModifiabilityReq ;
    ad:includesConcept ex:ModularMonolithPattern ;
    ad:hasRisk [ skos:prefLabel "Scaling limited to vertical"@en ] .

# Patterns from the ref-arch extension
ex:MicroservicesPattern a refa:ArchitecturalPattern ;
    skos:prefLabel "Microservices"@en ;
    refa:appliedTactic ex:CircuitBreakerTactic, ex:ServiceDiscoveryTactic .

# The decision
ex:ADR-001 a ad:Decision ;
    skos:prefLabel "ADR-001: Use microservices for payment platform"@en ;
    ad:hasIssue ex:PlatformStructureIssue ;
    ad:hasSelectedOption ex:MicroservicesOption ;
    ad:hasAlternative ex:MonolithOption ;
    ad:influencedByForce ex:AvailabilityReq, ex:ModifiabilityReq ;
    ad:justification "Microservices address both availability (independent scaling) and modifiability (independent deployment)."@en .

# Link decision to iteration
ex:Iteration1 ad:hasDecision ex:ADR-001 .
```

### ADD + ATAM: The Design-Evaluate Cycle

ADD and ATAM form a natural cycle:

1. **ADD Iteration** → produces architecture decisions and a design
2. **ATAM Evaluation** → evaluates the design, identifies risks and tradeoffs
3. **ADD Iteration** → addresses the risks identified by ATAM
4. Repeat until risks are acceptable

In Linked.Archi, this cycle is traceable:

```sparql
PREFIX ad:   <https://meta.linked.archi/arch-decision#>
PREFIX atam: <https://meta.linked.archi/atam/onto#>

# Decisions that were revised after ATAM identified risks
SELECT ?originalDecision ?risk ?revisedDecision WHERE {
    ?risk a atam:ArchitecturalRisk ;
          atam:riskInDecision ?originalDecision .
    ?revisedDecision a ad:Decision ;
                     ad:hasIssue ?issue .
    ?issue ad:issueCausedBy ?risk .
}
```

---

## BTABoK Alignment (IASA)

**Source:** [BTABoK — Business Technology Architecture Body of Knowledge](https://iasa-global.github.io/btabok/) | [GitHub](https://github.com/Iasa-Global/btabok)
**Author:** IASA (International Association of Software Architects)
**License:** Open source

The BTABoK is the world's largest open-source body of knowledge for architecture professionals. Unlike the other frameworks in this section, BTABoK is not modelled as a separate semantic asset set — instead, Linked.Archi assets reference BTABoK pages via `rdfs:seeAlso` links, because BTABoK's core concepts are already covered by existing Linked.Archi ontologies.

BTABoK is a **people and practice framework** — it describes how architects work, what competencies they need, and how architecture teams engage with organizations. Its architectural concepts (decisions, quality attributes, viewpoints, stakeholders, requirements) align directly with Linked.Archi's existing vocabulary.

### Concept Mapping

| BTABoK Concept | Linked.Archi Asset | BTABoK Page |
|---|---|---|
| Decisions | [`ad:Decision`](https://meta.linked.archi/arch-decision#Decision){:target="_blank"} | [Decisions](https://iasa-global.github.io/btabok/decisions.html) |
| Options | [`ad:Option`](https://meta.linked.archi/arch-decision#Option){:target="_blank"} | [Decisions](https://iasa-global.github.io/btabok/decisions.html) |
| Quality Attributes | [`arch:QualityAttribute`](https://meta.linked.archi/core#QualityAttribute){:target="_blank"}, `iso25010:*` | [Quality Attributes](https://iasa-global.github.io/btabok/quality_attributes.html) |
| QA Scenarios (ATAM) | [`ad:QualityAttributeRequirement`](https://meta.linked.archi/arch-decision#QualityAttributeRequirement){:target="_blank"} (QAS properties) | [QA Card](https://iasa-global.github.io/btabok/qatt_card.html) |
| Balancing QAs | [`refa:Tactic`](https://meta.linked.archi/ref-arch#Tactic){:target="_blank"} (addressedQA / impactedQA) | [Balancing and Optimizing QAs](https://iasa-global.github.io/btabok/boqa.html) |
| Requirements (ASRs) | [`ad:Requirement`](https://meta.linked.archi/arch-decision#Requirement){:target="_blank"}, [`ad:Force`](https://meta.linked.archi/arch-decision#Force){:target="_blank"} | [Requirements](https://iasa-global.github.io/btabok/requirements.html) |
| Principles | [`ad:Principle`](https://meta.linked.archi/arch-decision#Principle){:target="_blank"} | [Principles](https://iasa-global.github.io/btabok/principles.html) |
| Views & Viewpoints | [`arch:View`](https://meta.linked.archi/core#View){:target="_blank"}, [`arch:Viewpoint`](https://meta.linked.archi/core#Viewpoint){:target="_blank"} | [Views](https://iasa-global.github.io/btabok/views.html) |
| Stakeholders | [`arch:Stakeholder`](https://meta.linked.archi/core#Stakeholder){:target="_blank"} | [Stakeholders](https://iasa-global.github.io/btabok/stakeholders.html) |
| Architecture Lifecycle (ADLC) | [`ap:ArchitectureProcess`](https://meta.linked.archi/arch-processes#ArchitectureProcess){:target="_blank"} | [Architecture Lifecycle](https://iasa-global.github.io/btabok/architecture_lifecycle.html) |
| Value Streams | [`togaf:ValueStream`](https://meta.linked.archi/togaf/onto#ValueStream){:target="_blank"} | [Value Streams](https://iasa-global.github.io/btabok/value_streams.html) |
| Business Model Canvas | `modelingLanguages/bmc/` | [Business Model Canvas](https://iasa-global.github.io/btabok/business_model_canvas.html) |
| Engagement Model | [`ap:ArchitectureProcess`](https://meta.linked.archi/arch-processes#ArchitectureProcess){:target="_blank"} (governance workflows) | [Engagement Models](https://iasa-global.github.io/btabok/engagement_models_m.html) |
| Competency Model (5 Pillars) | — (not modelled, practice/HR concern) | [Competency](https://iasa-global.github.io/btabok/competency.html) |

### How BTABoK References Are Used

Linked.Archi assets include `rdfs:seeAlso` links to BTABoK pages on the relevant classes. When docgen renders the ontology documentation, these links appear as "See Also" references, connecting the formal ontology definition to the practitioner-oriented BTABoK guidance.

For example, the `ad:Decision` class links to both the academic sources (Jansen & Bosch, Kruchten) and the BTABoK decisions page:

```turtle
ad:Decision
    rdfs:seeAlso <https://adr.github.io/> ;
    rdfs:seeAlso <https://iasa-global.github.io/btabok/decisions.html> ;
.
```

### BTABoK's "Red Thread" and Linked.Archi Extensions

BTABoK defines a "Red Thread" — the minimum architecture steps for any product or project:

1. **Usage and Value** — measure outcomes against OKRs
2. **Agile DevOps** — integrate with delivery
3. **Viewpoints** — look at the architecture from multiple perspectives
4. **Quality Attributes** — design for cross-cutting concerns
5. **Decisions** — trace decisions to outcomes
6. **Options** — evaluate alternatives
7. **Requirements** — capture architecturally significant requirements
8. **Business Case** — justify the investment
9. **OKRs** — define measurable success criteria

This maps almost exactly to the Linked.Archi extension composition:

```turtle
# BTABoK Red Thread → Linked.Archi extensions
# Viewpoints        → arch:Viewpoint (core)
# Quality Attributes → arch:QualityAttribute (core) + iso25010 (standards)
# Decisions          → ad:Decision, ad:Option (arch-decision extension)
# Requirements       → ad:Requirement, ad:QualityAttributeRequirement (arch-decision)
# Business Case      → ad:Force, ad:BusinessConstraint (arch-decision)
# Patterns/Tactics   → refa:Pattern, refa:Tactic (ref-arch extension)
# Process/Lifecycle  → ap:ArchitectureProcess (arch-processes extension)
```

A model that imports the three core extensions (`arch-decision`, `arch-processes`, `ref-arch`) plus the quality attributes and tactics extensions covers the full BTABoK Red Thread.

### BTABoK Canvases as Deliverable Templates

BTABoK defines several structured canvases (QA Card, Capability Card, NABC Business Case Card, Stakeholder Engagement Canvas). These are conceptually equivalent to `arch:DeliverableTemplate` instances — they define a structured format for capturing architecture information.

An organization could model BTABoK canvases as deliverable templates:

```turtle
@prefix arch:  <https://meta.linked.archi/core#> .
@prefix archdt: <https://meta.linked.archi/core-deliverable-templates#> .
@prefix ex:    <https://model.example.com/btabok#> .

ex:QualityAttributeCard a arch:DeliverableTemplate ;
    skos:prefLabel "Quality Attribute Card (BTABoK)"@en ;
    skos:definition "ATAM-style scenario card for testing architecture decisions against quality attributes."@en ;
    arch:templateTargetsPurpose archdt:Deciding ;
    rdfs:seeAlso <https://iasa-global.github.io/btabok/qatt_card.html> .

ex:NABCBusinessCase a arch:DeliverableTemplate ;
    skos:prefLabel "NABC Business Case Card (BTABoK)"@en ;
    skos:definition "Need, Approach, Benefit, Competition — structured business case for architecture investments."@en ;
    arch:templateTargetsPurpose archdt:Deciding ;
    rdfs:seeAlso <https://iasa-global.github.io/btabok/business_case_nabc_card.html> .
```

---

## BizBOK Alignment (Business Architecture Guild)

**Source:** [Business Architecture Guild — BIZBOK Guide](https://www.businessarchitectureguild.org/page/002) | [OMG BACM Specification](https://www.omg.org/spec/BACM/)
**Author:** Business Architecture Guild
**Standard:** OMG Business Architecture Core Metamodel (BACM) v1.1

The BIZBOK Guide (Guide to the Business Architecture Body of Knowledge) is the industry standard for business architecture practice, maintained by the Business Architecture Guild. The OMG has formalized its core concepts as the BACM (Business Architecture Core Metamodel) specification.

Like BTABoK, BizBOK is not modelled as a separate semantic asset set — its core concepts are already covered by the TOGAF ontology and ArchiMate modelling language. Linked.Archi assets include `rdfs:seeAlso` links to BizBOK-related resources on the relevant classes.

### BizBOK Core Domains

BizBOK defines four **core mapping domains** and five **extended mapping domains**:

**Core domains:**

| BizBOK Domain | What it maps | Linked.Archi Asset |
|---|---|---|
| **Capability Mapping** | What the organization does (abilities, not how) | [`togaf:Capability`](https://meta.linked.archi/togaf/onto#Capability){:target="_blank"}, [`am:Capability`](https://meta.linked.archi/archimate3/onto#Capability){:target="_blank"} |
| **Value Stream Mapping** | How value flows from trigger to outcome | [`am:ValueStream`](https://meta.linked.archi/archimate3/onto#ValueStream){:target="_blank"} |
| **Organization Mapping** | Who does the work (units, roles, partners) | [`togaf:OrganizationUnit`](https://meta.linked.archi/togaf/onto#OrganizationUnit){:target="_blank"}, [`togaf:Actor`](https://meta.linked.archi/togaf/onto#Actor){:target="_blank"}, [`togaf:Role`](https://meta.linked.archi/togaf/onto#Role){:target="_blank"} |
| **Information Mapping** | What information the business uses | [`togaf:DataEntity`](https://meta.linked.archi/togaf/onto#DataEntity){:target="_blank"}, [`togaf:LogicalDataComponent`](https://meta.linked.archi/togaf/onto#LogicalDataComponent){:target="_blank"} |

**Extended domains:**

| BizBOK Domain | What it maps | Linked.Archi Asset |
|---|---|---|
| **Strategy Mapping** | Goals, objectives, courses of action | [`togaf:Goal`](https://meta.linked.archi/togaf/onto#Goal){:target="_blank"}, [`togaf:Objective`](https://meta.linked.archi/togaf/onto#Objective){:target="_blank"}, [`am:Goal`](https://meta.linked.archi/archimate3/onto#Goal){:target="_blank"}, [`am:CourseOfAction`](https://meta.linked.archi/archimate3/onto#CourseOfAction){:target="_blank"} |
| **Stakeholder Mapping** | Who cares and what they care about | [`arch:Stakeholder`](https://meta.linked.archi/core#Stakeholder){:target="_blank"}, [`arch:Concern`](https://meta.linked.archi/core#Concern){:target="_blank"} |
| **Initiative Mapping** | Projects and programs that realize change | [`togaf:WorkPackage`](https://meta.linked.archi/togaf/onto#WorkPackage){:target="_blank"}, [`am:WorkPackage`](https://meta.linked.archi/archimate3/onto#WorkPackage){:target="_blank"} |
| **Product Mapping** | Products and services offered | [`togaf:Product`](https://meta.linked.archi/togaf/onto#Product){:target="_blank"}, [`am:Product`](https://meta.linked.archi/archimate3/onto#Product){:target="_blank"}, [`togaf:BusinessService`](https://meta.linked.archi/togaf/onto#BusinessService){:target="_blank"} |
| **Policy Mapping** | Rules and regulations that constrain | [`ad:Policy`](https://meta.linked.archi/arch-decision#Policy){:target="_blank"}, [`ad:Constraint`](https://meta.linked.archi/arch-decision#Constraint){:target="_blank"} |

### Concept Mapping

| BizBOK Concept | Linked.Archi Class | Source |
|---|---|---|
| Capability | [`togaf:Capability`](https://meta.linked.archi/togaf/onto#Capability){:target="_blank"}, [`am:Capability`](https://meta.linked.archi/archimate3/onto#Capability){:target="_blank"} | [TOGAF Business Capabilities Guide](https://pubs.opengroup.org/togaf-standard/business-architecture/business-capabilities.html) |
| Value Stream | [`am:ValueStream`](https://meta.linked.archi/archimate3/onto#ValueStream){:target="_blank"} | [TOGAF Value Streams Guide](https://pubs.opengroup.org/togaf-standard/business-architecture/value-streams.html) |
| Value Stream Stage | [`am:ValueStream`](https://meta.linked.archi/archimate3/onto#ValueStream){:target="_blank"} (composed via [`am:composedOf`](https://meta.linked.archi/archimate3/onto#composedOf){:target="_blank"}) | — |
| Organization Unit | [`togaf:OrganizationUnit`](https://meta.linked.archi/togaf/onto#OrganizationUnit){:target="_blank"} | — |
| Information Concept | [`togaf:DataEntity`](https://meta.linked.archi/togaf/onto#DataEntity){:target="_blank"} | — |
| Stakeholder | [`arch:Stakeholder`](https://meta.linked.archi/core#Stakeholder){:target="_blank"} | — |
| Strategy / Goal | [`togaf:Goal`](https://meta.linked.archi/togaf/onto#Goal){:target="_blank"}, [`am:Goal`](https://meta.linked.archi/archimate3/onto#Goal){:target="_blank"} | — |
| Initiative | [`togaf:WorkPackage`](https://meta.linked.archi/togaf/onto#WorkPackage){:target="_blank"}, [`am:WorkPackage`](https://meta.linked.archi/archimate3/onto#WorkPackage){:target="_blank"} | — |
| Product | [`togaf:Product`](https://meta.linked.archi/togaf/onto#Product){:target="_blank"}, [`am:Product`](https://meta.linked.archi/archimate3/onto#Product){:target="_blank"} | — |
| Policy | [`ad:Policy`](https://meta.linked.archi/arch-decision#Policy){:target="_blank"}, [`ad:Constraint`](https://meta.linked.archi/arch-decision#Constraint){:target="_blank"} | — |
| Business Process | [`togaf:Process`](https://meta.linked.archi/togaf/onto#Process){:target="_blank"}, [`am:BusinessProcess`](https://meta.linked.archi/archimate3/onto#BusinessProcess){:target="_blank"} | — |
| Business Service | [`togaf:BusinessService`](https://meta.linked.archi/togaf/onto#BusinessService){:target="_blank"}, [`am:BusinessService`](https://meta.linked.archi/archimate3/onto#BusinessService){:target="_blank"} | — |
| Metric / KPI | [`togaf:Measure`](https://meta.linked.archi/togaf/onto#Measure){:target="_blank"}, [`arch:QualityMeasure`](https://meta.linked.archi/core#QualityMeasure){:target="_blank"} | — |

### Why Not a Separate Semantic Asset Set?

BizBOK's core metamodel concepts (capabilities, value streams, organization, information) are already fully represented in the TOGAF ontology and ArchiMate modelling language. Creating a separate `bizbok-onto.ttl` would duplicate these classes without adding semantic value.

The TOGAF Content Metamodel was explicitly designed to align with BizBOK — The Open Group and the Business Architecture Guild collaborated on the TOGAF Business Architecture guides. The ArchiMate Strategy layer (Capability, ValueStream, Resource, CourseOfAction) was similarly influenced by BizBOK thinking.

What BizBOK adds beyond TOGAF/ArchiMate is **practice guidance** — how to create capability maps, how to run value stream workshops, how to do heat mapping. This is documentation, not ontology content.

### Using BizBOK Concepts in Linked.Archi

Since BizBOK concepts map directly to existing classes, you use them through the TOGAF or ArchiMate ontologies:

```turtle
@prefix togaf: <https://meta.linked.archi/togaf/onto#> .
@prefix am:    <https://meta.linked.archi/archimate3/onto#> .
@prefix arch:  <https://meta.linked.archi/core#> .
@prefix ex:    <https://model.example.com/bizarch#> .

# BizBOK Capability Map → TOGAF/ArchiMate capabilities
ex:CustomerManagement a togaf:Capability ;
    skos:prefLabel "Customer Management"@en ;
    skos:definition "Ability to acquire, retain, and grow customer relationships."@en .

ex:CustomerOnboarding a togaf:Capability ;
    skos:prefLabel "Customer Onboarding"@en ;
    arch:hasPart ex:CustomerManagement .

# BizBOK Value Stream → ArchiMate value stream
ex:OrderToFulfillment a am:ValueStream ;
    skos:prefLabel "Order to Fulfillment"@en ;
    skos:definition "End-to-end value delivery from order placement to delivery."@en .

# BizBOK Organization Map → TOGAF organization
ex:SalesDepartment a togaf:OrganizationUnit ;
    skos:prefLabel "Sales Department"@en .

# BizBOK cross-mapping: capability realized by value stream stage
ex:OrderToFulfillment am:realizes ex:CustomerManagement .
```

### SPARQL: BizBOK-Style Capability Heat Map

A common BizBOK technique is heat mapping — overlaying assessment data on a capability map. With Linked.Archi, this is a SPARQL query combining TOGAF capabilities with TIME assessments:

```sparql
PREFIX togaf:  <https://meta.linked.archi/togaf/onto#>
PREFIX timefw: <https://meta.linked.archi/time-framework/onto#>

# Capabilities supported by applications with Migrate disposition
SELECT ?capability ?capLabel ?app ?appLabel ?disposition WHERE {
    ?app a timefw:Application ;
         skos:prefLabel ?appLabel ;
         timefw:hasFitAssessment ?assess ;
         timefw:supportsCapability ?capability .
    ?capability skos:prefLabel ?capLabel .
    ?assess timefw:timeDisposition ?disposition ;
            timefw:assessmentStatus timefw:Approved .
    FILTER(?disposition = timefw:Migrate || ?disposition = timefw:Eliminate)
}
ORDER BY ?capLabel
```

---

## Further Reading

| Topic | Document |
|-------|----------|
| TOGAF ontology details | [Ontology Reference — TOGAF](ontology-reference.md) |
| TIME primer & modelling guide | [TIME Framework Primer & Modelling Guide](time/modeling-guide.md) |
| TIME use case | [Application Portfolio Rationalization with TIME](use-cases.md#application-portfolio-rationalization-with-time-tolerateinvestmigrateeliminate) |
| ADMIT use case | [Multi-framework and multi-tool governance](use-cases.md#other-scenarios-not-detailed-here) |
| TIME interactive demo | [TIME Framework Matrix Demo](../demos/time-framework-demo.html) |
| Design decisions | [Design Decisions](design-decisions.md) |
| Standards alignment | [Standards Alignment](standards-alignment.md) |
