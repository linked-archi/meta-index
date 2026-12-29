---
title: "Architecture Processes Modelling Guide — Governance Workflows and Lifecycle Stages (ISO 42020/12207/15288)"
description: "How to use the architecture processes extension (ap:) and related ISO standards to describe governance workflows, lifecycle stages, and their relationship to architecture elements. Covers process/activity/task decomposition, ISO/IEC/IEEE 42020, 12207, and 15288 alignment, architecture state (baseline/target/transitional), approval state (proposed/approved), and SPARQL queries for governance gaps."
author: "Linked.Archi"
date: 2026-06-27
date_modified: 2026-12-14
tags: [arch-processes, governance, lifecycle, ISO-42020, ISO-12207, ISO-15288, process-modeling]
mainEntity: "https://meta.linked.archi/arch-processes#"
about:
  - "https://meta.linked.archi/arch-processes#"
  - "https://meta.linked.archi/iso42020#"
  - "https://meta.linked.archi/iso12207#"
  - "https://meta.linked.archi/iso15288#"
  - "https://meta.linked.archi/core#ArchitectureState"
  - "https://meta.linked.archi/core#ApprovalState"
---

# Architecture Processes — Modelling Guide

Architecture models describe what a system is, but not how it is governed or where it sits in its lifecycle — leaving reviews, approvals, and lifecycle state as tribal knowledge outside the model. This guide shows how to make that governance and lifecycle infrastructure explicit and queryable.

## What this extension is for

The architecture processes extension (`ap:`) describes the governance and lifecycle infrastructure that acts upon architecture elements. It answers questions like:

- What governance process does this system go through before changes are approved?
- Who is responsible for architecture reviews?
- What deliverables does the elaboration process produce?
- What lifecycle stage is this application at?

Process concepts are **not** constituents of the architecture — they govern it from the outside. An architecture review board process governs a system; it is not itself a system component. This separation is reflected in the design: process classes do not subclass `arch:Element`. They relate to architecture elements via linking properties.

---

## Core concepts

### Process decomposition

The fundamental structure is **Process → Activity → Task**:

```turtle
@prefix ap:   <https://meta.linked.archi/arch-processes#> .
@prefix arch: <https://meta.linked.archi/core#> .

ex:ArchReviewProcess a ap:ArchitectureProcess ;
    skos:prefLabel "Architecture Review Board Process"@en ;
    ap:governs ex:PaymentPlatform, ex:OrderService ;
    ap:hasActivity ex:ReviewPreparation, ex:ReviewExecution, ex:ReviewFollowUp .

ex:ReviewPreparation a ap:ProcessActivity ;
    skos:prefLabel "Review Preparation"@en ;
    ap:activityOfProcess ex:ArchReviewProcess ;
    ap:hasTask ex:TriageRequest, ex:AssignReviewers ;
    ap:precedes ex:ReviewExecution .

ex:TriageRequest a ap:ProcessTask ;
    skos:prefLabel "Triage review request"@en ;
    ap:taskOfActivity ex:ReviewPreparation ;
    ap:performedBy ex:ChiefArchitect .
```

### Linking processes to architecture elements

Processes relate to the architecture they govern via explicit properties:

| Property | Direction | Purpose |
|----------|-----------|---------|
| [`ap:governs`](https://meta.linked.archi/arch-processes#governs){:target="_blank"} | Process → Element | Which elements this process governs |
| [`ap:governedBy`](https://meta.linked.archi/arch-processes#governedBy){:target="_blank"} | Element → Process | Which process governs this element |
| [`ap:input`](https://meta.linked.archi/arch-processes#input){:target="_blank"} | Process → resource | What the process consumes (models, forces, info items) |
| [`ap:output`](https://meta.linked.archi/arch-processes#output){:target="_blank"} | Process → resource | What the process produces (decisions, deliverables, models) |
| [`ap:consumedBy`](https://meta.linked.archi/arch-processes#consumedBy){:target="_blank"} | resource → Process | Inverse of input |
| [`ap:producedBy`](https://meta.linked.archi/arch-processes#producedBy){:target="_blank"} | Deliverable → Process | Which process produced this deliverable |

Example — linking a governance process to decisions and elements:

```turtle
ex:ArchReviewProcess a ap:ArchitectureProcess ;
    ap:governs ex:PaymentPlatform ;
    ap:input ex:ArchitectureProposal ;
    ap:output ex:ReviewDecision .

ex:ReviewDecision a ad:Decision ;
    ad:status ad:Accepted ;
    ad:relatedConcept ex:PaymentPlatform .
```

### Roles and responsibilities

```turtle
ex:ChiefArchitect a ap:ProcessRole ;
    skos:prefLabel "Chief Architect"@en ;
    ap:responsibleFor ex:ArchReviewProcess .

ex:ReviewExecution a ap:ProcessActivity ;
    ap:performedBy ex:ChiefArchitect, ex:SecurityArchitect ;
    ap:approvedBy ex:ChiefArchitect .
```

### Milestones and sequencing

```turtle
ex:ReviewGate a ap:ProcessMilestone ;
    skos:prefLabel "Architecture Review Gate"@en ;
    ap:milestoneOfProcess ex:ArchReviewProcess .

ex:ReviewPreparation ap:precedes ex:ReviewExecution .
ex:ReviewExecution ap:precedes ex:ReviewFollowUp .
```

---

## Lifecycle stages

Lifecycle stages represent the phases an entity passes through over time. They are complementary to processes — a process describes *what happens*; a stage describes *where something is*.

```turtle
ex:PaymentPlatform a am:ApplicationComponent ;
    ap:atLifecycleStage timefw:Run ;
    ap:followsLifecycle ex:AppPortfolioLifecycle .
```

`ap:LifecycleStage` is a subclass of `skos:Concept` — stages are classification terms, not architectural elements.

A `ap:LifecycleModel` groups stages into a named progression:

```turtle
ex:AppPortfolioLifecycle a ap:LifecycleModel ;
    skos:prefLabel "Application Portfolio Lifecycle"@en ;
    ap:hasStage timefw:Plan, timefw:Build, timefw:Run, timefw:Retire .
```

---

## Architecture state (baseline / target / transitional)

Orthogonal to lifecycle, the `arch:architectureState` property (defined in core) classifies whether a model or element represents the current reality or a planned future:

```turtle
ex:CurrentPaymentArch a arch:Model ;
    arch:architectureState arch:Baseline ;
    arch:modelRepresentsSystem ex:PaymentPlatform .

ex:TargetPaymentArch a arch:Model ;
    arch:architectureState arch:Target ;
    arch:modelRepresentsSystem ex:PaymentPlatform .
```

Architecture state and lifecycle are independent dimensions:

| Dimension | Question | Examples |
|-----------|----------|----------|
| [`arch:architectureState`](https://meta.linked.archi/core#architectureState){:target="_blank"} | Which temporal reality does this model describe? | [Baseline](https://meta.linked.archi/core#Baseline){:target="_blank"}, [Target](https://meta.linked.archi/core#Target){:target="_blank"}, [Transitional](https://meta.linked.archi/core#Transitional){:target="_blank"} |
| [`ap:atLifecycleStage`](https://meta.linked.archi/arch-processes#atLifecycleStage){:target="_blank"} | Where is this entity in its lifecycle? | [Plan](https://meta.linked.archi/time-framework/onto#Plan){:target="_blank"}, [Build](https://meta.linked.archi/time-framework/onto#Build){:target="_blank"}, [Run](https://meta.linked.archi/time-framework/onto#Run){:target="_blank"}, [Retire](https://meta.linked.archi/time-framework/onto#Retire){:target="_blank"} |

An application can be `ap:atLifecycleStage timefw:Run` in the baseline model and `ap:atLifecycleStage timefw:Retire` in the target model.

---

## Approval state (proposed / approved)

A third question is independent of both: has anyone with the authority to do so agreed to what the model says? `arch:approvalState` (defined in core) answers it for a whole model or for one concept in it. It describes the description, never the thing described.

```turtle
ex:CurrentPaymentArch a arch:Model ;
    arch:architectureState arch:Baseline ;
    arch:approvalState     arch:Approved .        # the accepted record

ex:PaymentGateway a am:ApplicationComponent ;
    arch:inModel        ex:CurrentPaymentArch ;   # Approved, as its model is
    ap:atLifecycleStage ap:Active .

ex:TargetPaymentArch a arch:Model ;
    arch:architectureState arch:Target ;
    arch:approvalState     arch:Proposed .        # put forward, not yet endorsed
```

A state on a model applies to every concept in it that carries none of its own, and a concept's own state takes precedence. Where neither is stated, the standing is unknown, not proposed.

| Question | Property | Values |
|---|---|---|
| Where is the thing in its own life? | [`ap:atLifecycleStage`](https://meta.linked.archi/arch-processes#atLifecycleStage){:target="_blank"} | [Plan](https://meta.linked.archi/arch-processes#Plan){:target="_blank"}, [Phase In](https://meta.linked.archi/arch-processes#PhaseIn){:target="_blank"}, [Active](https://meta.linked.archi/arch-processes#Active){:target="_blank"}, [Phase Out](https://meta.linked.archi/arch-processes#PhaseOut){:target="_blank"}, [Retired](https://meta.linked.archi/arch-processes#Retired){:target="_blank"} |
| Which temporal reality does the model describe? | [`arch:architectureState`](https://meta.linked.archi/core#architectureState){:target="_blank"} | [Baseline](https://meta.linked.archi/core#Baseline){:target="_blank"}, [Target](https://meta.linked.archi/core#Target){:target="_blank"}, [Transitional](https://meta.linked.archi/core#Transitional){:target="_blank"} |
| Has the accountable authority endorsed what the model states? | [`arch:approvalState`](https://meta.linked.archi/core#approvalState){:target="_blank"} | [Proposed](https://meta.linked.archi/core#Proposed){:target="_blank"}, [Approved](https://meta.linked.archi/core#Approved){:target="_blank"} |
| Is a decision settled? | [`ad:decisionState`](https://meta.linked.archi/arch-decision#decisionState){:target="_blank"} | [Proposed](https://meta.linked.archi/arch-decision#Proposed){:target="_blank"}, [Accepted](https://meta.linked.archi/arch-decision#Accepted){:target="_blank"}, [Rejected](https://meta.linked.archi/arch-decision#Rejected){:target="_blank"}, [Deprecated](https://meta.linked.archi/arch-decision#Deprecated){:target="_blank"}, [Superseded](https://meta.linked.archi/arch-decision#Superseded){:target="_blank"} |

Approval and lifecycle stage combine freely:

| Approval | Stage | Reads as |
|---|---|---|
| [Proposed](https://meta.linked.archi/core#Proposed){:target="_blank"} | [Plan](https://meta.linked.archi/arch-processes#Plan){:target="_blank"} | Put forward; nobody has agreed to it yet |
| [Approved](https://meta.linked.archi/core#Approved){:target="_blank"} | [Plan](https://meta.linked.archi/arch-processes#Plan){:target="_blank"} | Agreed, not built yet |
| [Approved](https://meta.linked.archi/core#Approved){:target="_blank"} | [Active](https://meta.linked.archi/arch-processes#Active){:target="_blank"} | Running, and accepted as recorded |
| [Proposed](https://meta.linked.archi/core#Proposed){:target="_blank"} | [Active](https://meta.linked.archi/arch-processes#Active){:target="_blank"} | Running, but its entry has not been reviewed: found by discovery, or imported |
| [Approved](https://meta.linked.archi/core#Approved){:target="_blank"} | [Retired](https://meta.linked.archi/arch-processes#Retired){:target="_blank"} | Gone; the record of it still stands |

A proposal to retire an application does not make the application proposed. Its record in the baseline stays `arch:Approved` and `ap:Active`; the target model that shows it retired carries `arch:Proposed` until it is endorsed. The evidence for an approval is an accepted decision that names the concept with `ad:relatedConcept`. Being approved for use — a sanctioned technology, a mandated standard — is a classification of the thing itself, not an approval state. [DD-50](../design-decisions.md#dd-50-approval-state-describes-the-description-lifecycle-stage-describes-the-subject) gives the reasons.

---

## ISO/IEC/IEEE 42020 — Architecture Governance

[`https://meta.linked.archi/iso42020#`](https://meta.linked.archi/iso42020#){:target="_blank"}

ISO 42020 defines the processes for governing and managing architecture. Its classes subclass the arch-processes extension (`iso42020:Process rdfs:subClassOf ap:ArchitectureProcess`), so all AP properties are inherited.

### Process areas

| Individual | Description |
|-----------|-------------|
| `iso42020:ArchitectureGovernance` | Overarching framework that directs and controls architecture activities |
| `iso42020:ArchitectureManagement` | Planning, organizing, and controlling the architecture effort and its resources |
| `iso42020:ArchitectureConceptualization` | Developing initial architecture concepts from stakeholder concerns |
| `iso42020:ArchitectureEvaluation` | Assessing architecture against requirements and quality attributes |
| `iso42020:ArchitectureElaboration` | Refining architecture to implementation-ready detail |
| `iso42020:ArchitectureEnablement` | Establishing and maintaining the resources, methods, tools, and architecture repository that enable the practice |

The enablement process maintains the **architecture repository** (`iso42020:ArchitectureRepository`) — the managed store of models, methods, guidance, and reusable assets that supports the other processes. The link is asserted with `iso42020:maintains`.

### Usage

These are concurrent, repeating processes — not sequential stages. Use them via `ap:governs` or as types for your own process instances:

```turtle
# Direct use of the ISO 42020 individual
iso42020:ArchitectureElaboration
    ap:governs ex:PaymentPlatform ;
    ap:output ex:DetailedPaymentArch .

# Or type your own instance
ex:PaymentElaboration a iso42020:Process ;
    skos:prefLabel "Payment Platform Elaboration"@en ;
    ap:governs ex:PaymentPlatform ;
    ap:hasActivity ex:ElaborateContracts, ex:ElaborateDeployment ;
    ap:output ex:PaymentArchDefinitionDoc .
```

---

## ISO/IEC/IEEE 12207 — Software Lifecycle Processes

[`https://meta.linked.archi/iso12207#`](https://meta.linked.archi/iso12207#){:target="_blank"}

ISO 12207 defines processes for the software life cycle. Classes subclass arch-processes (`iso12207:Process rdfs:subClassOf ap:ArchitectureProcess`).

### Process groups

| Individual | Description |
|-----------|-------------|
| [`iso12207:AgreementProcesses`](https://meta.linked.archi/iso12207#AgreementProcesses){:target="_blank"} | Acquisition and supply agreements |
| [`iso12207:OrganizationalProjectEnablingProcesses`](https://meta.linked.archi/iso12207#OrganizationalProjectEnablingProcesses){:target="_blank"} | Portfolio, infrastructure, HR, quality, knowledge management |
| [`iso12207:TechnicalManagementProcesses`](https://meta.linked.archi/iso12207#TechnicalManagementProcesses){:target="_blank"} | Planning, risk, configuration, decision management |
| [`iso12207:TechnicalProcesses`](https://meta.linked.archi/iso12207#TechnicalProcesses){:target="_blank"} | Requirements, design, implementation, integration, verification, validation |

### Lifecycle stages

ISO 12207 also defines a generic software lifecycle model with six stages (as `ap:LifecycleStage` instances):

| Stage | Order | Description |
|-------|-------|-------------|
| [`iso12207:ConceptStage`](https://meta.linked.archi/iso12207#ConceptStage){:target="_blank"} | 1 | Need identified, feasibility assessed |
| [`iso12207:DevelopmentStage`](https://meta.linked.archi/iso12207#DevelopmentStage){:target="_blank"} | 2 | Design, implementation, testing |
| [`iso12207:ProductionStage`](https://meta.linked.archi/iso12207#ProductionStage){:target="_blank"} | 3 | Manufacturing, packaging, deployment |
| [`iso12207:UtilizationStage`](https://meta.linked.archi/iso12207#UtilizationStage){:target="_blank"} | 4 | Active operational use |
| [`iso12207:SupportStage`](https://meta.linked.archi/iso12207#SupportStage){:target="_blank"} | 5 | Maintenance and support |
| [`iso12207:RetirementStage`](https://meta.linked.archi/iso12207#RetirementStage){:target="_blank"} | 6 | Withdrawal from service |

Usage:

```turtle
ex:LegacyCRM a am:ApplicationComponent ;
    ap:atLifecycleStage iso12207:SupportStage ;
    ap:followsLifecycle iso12207:SoftwareLifecycleModel .
```

The TIME framework's lifecycle states (Plan, Build, Run, Retire) map to ISO 12207 stages via `skos:closeMatch`:

| TIME | ISO 12207 |
|------|-----------|
| [`timefw:Plan`](https://meta.linked.archi/time-framework/onto#Plan){:target="_blank"} | [`iso12207:ConceptStage`](https://meta.linked.archi/iso12207#ConceptStage){:target="_blank"} |
| [`timefw:Build`](https://meta.linked.archi/time-framework/onto#Build){:target="_blank"} | [`iso12207:DevelopmentStage`](https://meta.linked.archi/iso12207#DevelopmentStage){:target="_blank"} |
| [`timefw:Run`](https://meta.linked.archi/time-framework/onto#Run){:target="_blank"} | [`iso12207:UtilizationStage`](https://meta.linked.archi/iso12207#UtilizationStage){:target="_blank"} |
| [`timefw:Retire`](https://meta.linked.archi/time-framework/onto#Retire){:target="_blank"} | [`iso12207:RetirementStage`](https://meta.linked.archi/iso12207#RetirementStage){:target="_blank"} |

---

## ISO/IEC/IEEE 15288 — System Lifecycle Processes

[`https://meta.linked.archi/iso15288#`](https://meta.linked.archi/iso15288#){:target="_blank"}

ISO 15288 has the same structure as 12207 but applies to systems engineering (hardware + software + people + processes). Classes subclass arch-processes (`iso15288:Process rdfs:subClassOf ap:ArchitectureProcess`).

### Process groups

| Individual | Description |
|-----------|-------------|
| `iso15288:AgreementProcesses` | Acquisition and supply for systems |
| `iso15288:OrganizationalProjectEnablingProcesses` | Organizational capability for systems engineering |
| `iso15288:TechnicalManagementProcesses` | Technical project management for systems |
| `iso15288:TechnicalProcesses` | Full systems engineering lifecycle (concept through disposal) |

### When to use 15288 vs 12207

- Use **12207** when the subject is a software system or software product
- Use **15288** when the subject is a system that includes hardware, firmware, people, or physical infrastructure alongside software

Both share the same generic process structure; the difference is scope and applicable domain.

---

## SPARQL Queries for Governance and Lifecycle

### What processes govern a given element?

Run this to list the processes governing an element:

```sparql
PREFIX ap: <https://meta.linked.archi/arch-processes#>

SELECT ?process ?label WHERE {
    ?process ap:governs ex:PaymentPlatform ;
             skos:prefLabel ?label .
}
```

### What deliverables does each process produce?

Run this to map each process to the deliverables it produces:

```sparql
PREFIX ap: <https://meta.linked.archi/arch-processes#>

SELECT ?process ?processLabel ?deliverable ?deliverableLabel WHERE {
    ?deliverable ap:producedBy ?process .
    ?process skos:prefLabel ?processLabel .
    ?deliverable skos:prefLabel ?deliverableLabel .
}
```

### Which activities have no assigned performer? (governance gap)

Run this to surface activities that are missing a performer:

```sparql
PREFIX ap: <https://meta.linked.archi/arch-processes#>

SELECT ?activity ?label WHERE {
    ?activity a ap:ProcessActivity ;
              skos:prefLabel ?label .
    FILTER NOT EXISTS { ?activity ap:performedBy ?_ }
}
```

### What lifecycle stage are applications at?

Run this to report the current lifecycle stage of each application:

```sparql
PREFIX ap:   <https://meta.linked.archi/arch-processes#>
PREFIX arch: <https://meta.linked.archi/core#>

SELECT ?app ?appLabel ?stage ?stageLabel WHERE {
    ?app a/rdfs:subClassOf* arch:Element ;
         skos:prefLabel ?appLabel ;
         ap:atLifecycleStage ?stage .
    ?stage skos:prefLabel ?stageLabel .
}
```

---

## Design rationale

Architecture processes are not subclasses of `arch:Element` because they are categorically different from the things they govern. A system, a service, or an application is a constituent of the architecture. A review process, an elaboration activity, or a governance gate is infrastructure that *acts upon* the architecture from outside.

This distinction avoids the category error of treating governance processes as architectural constituents — which would conflate "what the system is" with "how we manage it." The linking properties (`ap:governs`, `ap:input`, `ap:output`) make the relationship between the two layers explicit and queryable without flattening them into one.

The ISO standards (42020, 12207, 15288) subclass the arch-processes extension rather than existing independently because they define the same concepts at a more specific level. `iso42020:Process` *is* an `ap:ArchitectureProcess` — it refines the generic concept with ISO-specific terminology and process areas. This means a single SPARQL query for `?p a ap:ArchitectureProcess` returns processes from all three standards via subsumption.

---

## References

- [Extensions Guide — §2 Architecture Processes](../extensions-guide.md#2-architecture-processes-aparch-processes)
- [Ontology Reference — §7](../ontology-reference.md#7-architecture-processes-extension-extensionsprocessesarchprocessesttl)
- [Standards Alignment](../standards-alignment.md#architecture-systems-engineering-standards-iso-42010-42020-12207-15288-in-owl)
- [Design Decisions — DD-2](../design-decisions.md#dd-2-minimal-owl-profile-with-shacl-constraints)
- [ISO/IEC/IEEE 42020:2019](https://www.iso.org/standard/68982.html)
- [ISO/IEC/IEEE 12207:2017](https://www.iso.org/standard/63712.html)
- [ISO/IEC/IEEE 15288:2023](https://www.iso.org/standard/81702.html)
