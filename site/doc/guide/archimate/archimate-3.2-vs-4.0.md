---
title: "ArchiMate 3.2 vs 4 — What Changed and Why It Matters"
description: "Comparison of ArchiMate 3.2 and 4, covering the motivation for changes, the real-world impact on architecture practices, element consolidation, the shift from layers to domains, removed elements, migration paths, and implications for Linked.Archi ontologies."
author: "Linked.Archi"
date: 2026-05-07
image:
  - assets/diagrams/guide/archimate/archimate-3.2-vs-4.0/archimate3.2-4.svg
  - assets/diagrams/guide/archimate/archimate-3.2-vs-4.0/archimate-3.2-vs-4.0-model-view-v4-solution.svg
  - assets/diagrams/guide/archimate/archimate-3.2-vs-4.0/archimate-3.2-vs-4.0-model-view-v32-duplication.svg
  - assets/diagrams/guide/archimate/archimate-3.2-vs-4.0/archimate-3.2-vs-4.0-model-view-generic-assignment.svg
  - assets/diagrams/guide/archimate/archimate-3.2-vs-4.0/archimate-3.2-vs-4.0-model-view-migration-direct.svg
  - assets/diagrams/guide/archimate/archimate-3.2-vs-4.0/archimate-3.2-vs-4.0-model-view-migration-profiles.svg
tags: [linked-archi, archimate, archimate4, comparison, migration, enterprise-architecture]
mainEntity: "https://meta.linked.archi/archimate4/onto#"
about:
  - "https://meta.linked.archi/archimate4/onto#"
  - "https://meta.linked.archi/archimate3/onto#"
  - "https://publications.opengroup.org/standards/archimate"
  - "https://pubs.opengroup.org/architecture/archimate3-doc/"
  - "https://pubs.opengroup.org/architecture/archimate4-doc/"
  - "ArchiMate 3.2"
  - "ArchiMate 4"
---

# ArchiMate 3.2 vs 4 — What Changed and Why It Matters

![ArchiMate 3.2 vs 4 — comparison as linked-data ontology for enterprise architecture modelling](../../assets/diagrams/guide/archimate/archimate-3.2-vs-4.0/archimate3.2-4.svg)

ArchiMate 4 was released by The Open Group in April 2026 (document C260). It is the most significant *structural* revision of the language's metamodel since its creation — consolidating elements, removing redundancy, and shifting from layers to domains. Notably, The Open Group emphasizes that these changes were made with user-level compatibility in mind: most existing models migrate with little rework, even though the underlying metamodel is substantially streamlined.

In three words:

- **Simpler.** Behaviour elements are consolidated and the count drops from 60 to 42 — fewer concepts, no "which layer does this go in?" decisions. This is the "simplicity over comprehensiveness" principle the spec leads with.
- **Smarter.** Peer domains replace the rigid layer hierarchy, and the generic Role + Assignment model lets one process have multiple performers — so the model reflects reality (human + AI, shifting automation) instead of forcing artificial structure.
- **Smoother.** Specialization-first design plus UML-style multiplicity means it scales gracefully (start small, add precision later) and integrates with BPMN/UML with far less translation friction.

This article covers the motivation, the concrete changes, the real-world impact, migration guidance, and implications for the Linked.Archi ontologies.

---

## 1. The Real Problem ArchiMate 4 Solves

ArchiMate has always been the most complete enterprise architecture language available. That was never the issue. The issue was that completeness came at a cost — a cost paid in adoption, in modelling overhead, and in the growing gap between what architects modelled and what delivery teams actually used.

### ArchiMate 4 reclaims the language's accessibility

The uncomfortable truth about ArchiMate 3.x: even within its intended audience — enterprise architects, solution architects, architecture stakeholders — the language's complexity created friction. Junior architects struggled with the learning curve. Senior architects spent time on modelling decisions that added no analytical value. Stakeholders who needed to consume architecture views found the notation dense and the element distinctions unclear. The models were precise, semantically rich, and harder to work with than they needed to be.

This wasn't a tooling problem. It was a language design problem:

- **60 element types** overwhelmed newcomers. Most organizations used 15–20 and felt guilty about the rest.
- **Layer-specific duplication** forced artificial modelling decisions. "Is this a Business Process or an Application Process?" is a question that shouldn't need answering at the modelling stage.
- **Steep learning curve** meant ArchiMate certification took days, while C4 could be taught in hours. Teams chose the simpler option.
- **Conceptual overhead** made models harder to read for non-specialists. Stakeholders saw complexity, not clarity.

The result: architecture models that were technically excellent but harder to leverage than they should have been.

### ArchiMate 4 addresses this head-on

The redesign targets the root causes directly:

- **Simplicity over comprehensiveness** — practical modelling for the "80% use case," not exhaustive coverage of edge cases
- **Human communication over tool optimization** — models should be readable by stakeholders, not just parseable by engines
- **Collaboration with external standards** — better alignment with BPMN and UML rather than duplicating their capabilities
- **Delayed implementation decisions** — whether a process is manual or automated should not force structural modelling choices at design time

These are not abstract design principles. They directly address the reasons teams abandoned ArchiMate for C4, for ad-hoc diagrams, or for nothing at all. ArchiMate 4 is the language finally acknowledging that a modelling standard nobody uses provides zero value, regardless of its theoretical completeness.

### Usage data guided the redesign

Usage analysis presented with the specification indicates that across over **600,000 elements** and approximately **1,000,000 relationships** from 17 organizations in multiple industries:

- Business Actors and Application Components dominate usage — the simple, intuitive elements
- Deprecated concepts (Interaction, Representation, Contract, Constraint, Gap) are rarely used in practice
- Interactions rank near the bottom of element usage across all surveyed organizations
- The layer-specific behaviour duplication (Business Process vs Application Process vs Technology Process) created confusion without adding value

The data told a clear story: practitioners were already gravitating toward the simpler, more intuitive elements. ArchiMate 4 aligns the specification with observed modelling practice.

---

## 2. The Impact: What ArchiMate 4 Actually Enables

Before diving into structural details, it's worth understanding what the changes unlock in practice.

### 2.1 Teams can start small and grow without hitting a complexity wall

ArchiMate 3.x had an all-or-nothing quality. The learning curve was front-loaded — you needed to understand layers, aspects, the full element taxonomy, and the relationship validity matrix before you could model confidently. This made it hostile to incremental adoption.

ArchiMate 4's specialization-first design inverts this. A team can start with a handful of generic elements — Process, Service, Function, Event, Role — and specialize them as their practice matures. You don't need to understand the full language to use it correctly. You grow into it.

This is the same pattern that made C4 successful: start simple, add detail when you need it. ArchiMate 4 brings this philosophy to a language that also offers typed relationships, cross-domain traceability, and formal governance — things C4 cannot provide at any level of maturity.

### 2.2 Human + AI collaboration becomes a first-class modelling concern

ArchiMate 3.x was designed in an era where "who performs a process" meant either a human or a system. The layer structure encoded this assumption: Business layer for humans, Application layer for software.

In 2026, this binary is obsolete. Processes are performed by humans, by AI agents, by combinations of both, and the split shifts over time. ArchiMate 4's generic Role and Assignment model handles this natively:

![ArchiMate 4 Generic Assignment](../../assets/diagrams/guide/archimate/archimate-3.2-vs-4.0/archimate-3.2-vs-4.0-model-view-generic-assignment.svg)
*Multiple performers, one behaviour. No layer choice, no artificial duplication.*
<small>[View source model](../../assets/diagrams/guide/archimate/archimate-3.2-vs-4.0/archimate-3.2-vs-4.0-model.ttl) · [Try it out ▶](../../demos/playground-ttl.html?ttl=https://meta.linked.archi/docs/assets/diagrams/guide/archimate/archimate-3.2-vs-4.0/archimate-3.2-vs-4.0-model.ttl){:target="_blank"}</small>

No layer choice. No artificial duplication. No realization relationships connecting what is conceptually one process. The model reflects reality: multiple performers, one behaviour, evolving automation boundaries.

This isn't a niche concern. Every organization is navigating AI integration. ArchiMate 4 gives them a modelling language that doesn't fight the transition.

### 2.3 Cross-standard integration becomes natural

ArchiMate 3.x had an awkward relationship with BPMN and UML. Importing a BPMN process forced a layer choice: Business Process or Application Process? If the process involved both human tasks and automated steps (which most do), you either picked one layer and lost precision, or split it into two elements connected by a realization — adding modelling overhead that didn't exist in the source model.

ArchiMate 4 eliminates this friction entirely. A BPMN Process maps directly to an ArchiMate Process. A UML Activity maps to a Function. The performers are attached via assignment, mirroring how BPMN uses Pools and Lanes. The structural mismatch between the languages is largely gone.

For organizations using multiple modelling standards — which is most organizations — this means less translation overhead, fewer mapping errors, and models that compose rather than conflict.

### 2.4 ArchiMate 4 makes the complexity argument obsolete

The single most common objection to ArchiMate adoption was complexity. ArchiMate 4 doesn't just reduce element count (60 → 42). It removes the conceptual complexity that made the language feel heavy:

- No more "which layer does this belong to?" decisions for behaviour
- No more duplicate elements that differ only in their layer assignment
- No more rarely-used concepts cluttering the metamodel
- No more forced early decisions about manual vs. automated execution

The result: a language that retains ArchiMate's unique strengths (typed relationships, cross-domain traceability, formal governance) while shedding the accidental complexity that drove teams away.

---

## 3. The Core Design Change: Eliminating Layer-Specific Behaviour Duplication

In ArchiMate 3.x, behaviour concepts were duplicated across layers:

| Business | Application | Technology |
|----------|-------------|------------|
| [Business Process](https://meta.linked.archi/archimate3/onto#BusinessProcess){:target="_blank"} | [Application Process](https://meta.linked.archi/archimate3/onto#ApplicationProcess){:target="_blank"} | [Technology Process](https://meta.linked.archi/archimate3/onto#TechnologyProcess){:target="_blank"} |
| [Business Function](https://meta.linked.archi/archimate3/onto#BusinessFunction){:target="_blank"} | [Application Function](https://meta.linked.archi/archimate3/onto#ApplicationFunction){:target="_blank"} | [Technology Function](https://meta.linked.archi/archimate3/onto#TechnologyFunction){:target="_blank"} |
| [Business Event](https://meta.linked.archi/archimate3/onto#BusinessEvent){:target="_blank"} | [Application Event](https://meta.linked.archi/archimate3/onto#ApplicationEvent){:target="_blank"} | [Technology Event](https://meta.linked.archi/archimate3/onto#TechnologyEvent){:target="_blank"} |
| [Business Service](https://meta.linked.archi/archimate3/onto#BusinessService){:target="_blank"} | [Application Service](https://meta.linked.archi/archimate3/onto#ApplicationService){:target="_blank"} | [Technology Service](https://meta.linked.archi/archimate3/onto#TechnologyService){:target="_blank"} |
| [Business Collaboration](https://meta.linked.archi/archimate3/onto#BusinessCollaboration){:target="_blank"} | [Application Collaboration](https://meta.linked.archi/archimate3/onto#ApplicationCollaboration){:target="_blank"} | [Technology Collaboration](https://meta.linked.archi/archimate3/onto#TechnologyCollaboration){:target="_blank"} |

These concepts are **semantically identical**. The only distinction is **who performs the behaviour** — determined by the assignment relationship to an active structure element, not by the behaviour element's type.

### The problem in practice: partially automated processes

In ArchiMate 3.2, modelling a process that is partly manual and partly automated requires duplication:

![ArchiMate 3.2 Layer Duplication](../../assets/diagrams/guide/archimate/archimate-3.2-vs-4.0/archimate-3.2-vs-4.0-model-view-v32-duplication.svg)
*Duplicate behaviour elements and artificial realization — the cost of layer-specific typing.*
<small>[View source model](../../assets/diagrams/guide/archimate/archimate-3.2-vs-4.0/archimate-3.2-vs-4.0-model.ttl) · [Try it out ▶](../../demos/playground-ttl.html?ttl=https://meta.linked.archi/docs/assets/diagrams/guide/archimate/archimate-3.2-vs-4.0/archimate-3.2-vs-4.0-model.ttl){:target="_blank"}</small>

Issues:
- Duplicate behaviour elements for what is conceptually one process
- Artificial realization relationships that add noise without insight
- Implementation decisions (manual vs. automated) forced too early
- Harder to understand for non-specialist stakeholders
- Models become brittle as automation boundaries shift

### The ArchiMate 4 solution

![ArchiMate 4 Solution](../../assets/diagrams/guide/archimate/archimate-3.2-vs-4.0/archimate-3.2-vs-4.0-model-view-v4-solution.svg)
*One process, multiple performers. Change assignments as automation evolves, not structure.*
<small>[View source model](../../assets/diagrams/guide/archimate/archimate-3.2-vs-4.0/archimate-3.2-vs-4.0-model.ttl) · [Try it out ▶](../../demos/playground-ttl.html?ttl=https://meta.linked.archi/docs/assets/diagrams/guide/archimate/archimate-3.2-vs-4.0/archimate-3.2-vs-4.0-model.ttl){:target="_blank"}</small>

One process, multiple performers. Execution semantics are determined by the assigned active structure elements, not by the behaviour element's type. The model stays stable as automation evolves — you change assignments, not structure.

---

## 4. Structural Shift: Layers → Domains

ArchiMate 3.2 uses a matrix of **Layers × Aspects** with an implied hierarchy (Business above Application above Technology — "lower layers serve upper layers").

ArchiMate 4 replaces this with **peer architecture domains** — the "ArchiMate Hexagonion":

- **Common Domain** — generic elements shared across all contexts (Service, Process, Function, Event, Role, Collaboration, Interface)
- **Business Domain** — business-specific elements (Business Actor, Business Object, Product, Value Stream)
- **Digital Domain** — application/technology elements (Application Component, System Software, Node, Device)
- **Physical Domain** — physical world elements (Equipment, Facility, Material, Distribution Network)
- **Strategy Domain** — strategic elements (Capability, Resource, Course of Action, Value Stream)
- **Motivation Domain** — motivation elements (Stakeholder, Driver, Goal, Requirement, Principle)
- **Implementation & Migration Domain** — change elements (Work Package, Deliverable, Plateau)

### Why this matters beyond naming

The shift from layers to domains is not cosmetic. It changes how architects think about their models:

- **No implied hierarchy.** Domains collaborate as peers. Technology doesn't "serve" business — they interact. This reflects modern platform-driven organizations where technology enables and shapes business strategy, not just supports it.
- **Common Domain as shared vocabulary.** Generic behaviour elements live in a shared space, available to all domains. This eliminates the "which layer?" question entirely.
- **Better alignment with how organizations actually structure architecture work.** Teams organize around domains (business architecture, digital architecture, physical infrastructure), not around abstract layers.

---

## 5. Elements Removed

The following elements from ArchiMate 3.2 have been **removed** in 4.0:

| Removed Element | Rationale | Migration Path |
|-----------------|-----------|---------------|
| [Business Interaction](https://meta.linked.archi/archimate3/onto#BusinessInteraction){:target="_blank"} | Poorly understood, rarely used, semantically ambiguous | [Process](https://meta.linked.archi/archimate4/onto#Process){:target="_blank"} + multiplicity (multiple assigned actors) |
| [Application Interaction](https://meta.linked.archi/archimate3/onto#ApplicationInteraction){:target="_blank"} | Same as above | [Process](https://meta.linked.archi/archimate4/onto#Process){:target="_blank"} + multiplicity |
| [Technology Interaction](https://meta.linked.archi/archimate3/onto#TechnologyInteraction){:target="_blank"} | Same as above | [Process](https://meta.linked.archi/archimate4/onto#Process){:target="_blank"} + multiplicity |
| [Constraint](https://meta.linked.archi/archimate3/onto#Constraint){:target="_blank"} | Rarely used, overlaps with Requirement | Specialization of [Requirement](https://meta.linked.archi/archimate4/onto#Requirement){:target="_blank"} |
| [Contract](https://meta.linked.archi/archimate3/onto#Contract){:target="_blank"} | Rarely used, overlaps with Business Object | Specialization of [Business Object](https://meta.linked.archi/archimate4/onto#BusinessObject){:target="_blank"} |
| [Gap](https://meta.linked.archi/archimate3/onto#Gap){:target="_blank"} | Rarely used, overlaps with Assessment/Deliverable | Specialization of [Assessment](https://meta.linked.archi/archimate4/onto#Assessment){:target="_blank"} or [Deliverable](https://meta.linked.archi/archimate4/onto#Deliverable){:target="_blank"} |
| [Representation](https://meta.linked.archi/archimate3/onto#Representation){:target="_blank"} | Rarely used, overlaps with passive structure | Specialization of [Data Object](https://meta.linked.archi/archimate4/onto#DataObject){:target="_blank"}, [Artifact](https://meta.linked.archi/archimate4/onto#Artifact){:target="_blank"}, or [Material](https://meta.linked.archi/archimate4/onto#Material){:target="_blank"} |
| [Implementation Event](https://meta.linked.archi/archimate3/onto#ImplementationEvent){:target="_blank"} | Redundant given generic Event | Use the now-generic [Event](https://meta.linked.archi/archimate4/onto#Event){:target="_blank"} element |

### Why Interaction was removed specifically

Interactions were intended to model collective behaviour requiring multiple participants. In practice they were:
- Poorly understood by modellers
- Rarely used (near-bottom in usage statistics)
- Semantically ambiguous (is it a process? a function? a collaboration?)
- A source of confusion that added no analytical value

ArchiMate 4 solves the same problem more elegantly with **multiplicity on assignment relationships** — a process with a minimum of two assigned actors is inherently collaborative, without needing a separate element type. Simpler, clearer, and actually used.

---

## 6. Elements Merged / Generalized

The most impactful change is the **merger of behaviour elements across layers** into a single set in the Common Domain:

| ArchiMate 3.2 (per-layer) | ArchiMate 4 (generic) |
|---------------------------|------------------------|
| [Business Service](https://meta.linked.archi/archimate3/onto#BusinessService){:target="_blank"}, [Application Service](https://meta.linked.archi/archimate3/onto#ApplicationService){:target="_blank"}, [Technology Service](https://meta.linked.archi/archimate3/onto#TechnologyService){:target="_blank"} | [**Service**](https://meta.linked.archi/archimate4/onto#Service){:target="_blank"} |
| [Business Process](https://meta.linked.archi/archimate3/onto#BusinessProcess){:target="_blank"}, [Application Process](https://meta.linked.archi/archimate3/onto#ApplicationProcess){:target="_blank"}, [Technology Process](https://meta.linked.archi/archimate3/onto#TechnologyProcess){:target="_blank"} | [**Process**](https://meta.linked.archi/archimate4/onto#Process){:target="_blank"} |
| [Business Function](https://meta.linked.archi/archimate3/onto#BusinessFunction){:target="_blank"}, [Application Function](https://meta.linked.archi/archimate3/onto#ApplicationFunction){:target="_blank"}, [Technology Function](https://meta.linked.archi/archimate3/onto#TechnologyFunction){:target="_blank"} | [**Function**](https://meta.linked.archi/archimate4/onto#Function){:target="_blank"} |
| [Business Event](https://meta.linked.archi/archimate3/onto#BusinessEvent){:target="_blank"}, [Application Event](https://meta.linked.archi/archimate3/onto#ApplicationEvent){:target="_blank"}, [Technology Event](https://meta.linked.archi/archimate3/onto#TechnologyEvent){:target="_blank"}, [Implementation Event](https://meta.linked.archi/archimate3/onto#ImplementationEvent){:target="_blank"} | [**Event**](https://meta.linked.archi/archimate4/onto#Event){:target="_blank"} |
| [Business Collaboration](https://meta.linked.archi/archimate3/onto#BusinessCollaboration){:target="_blank"}, [Application Collaboration](https://meta.linked.archi/archimate3/onto#ApplicationCollaboration){:target="_blank"}, [Technology Collaboration](https://meta.linked.archi/archimate3/onto#TechnologyCollaboration){:target="_blank"} | [**Collaboration**](https://meta.linked.archi/archimate4/onto#Collaboration){:target="_blank"} |
| [Business Role](https://meta.linked.archi/archimate3/onto#BusinessRole){:target="_blank"} | [**Role**](https://meta.linked.archi/archimate4/onto#Role){:target="_blank"} (generic, assignable to any internal active structure element) |

Additionally:
- **Path** moves to the Common Domain
- **Role** becomes generic — any active structure element can be assigned to a role, not just business actors

This merger is the single change with the highest practical impact. It eliminates the most common source of modelling confusion in ArchiMate 3.x and makes the language immediately more approachable.

---

## 7. New Capabilities

| Feature | Description | Real-World Impact |
|---------|-------------|-------------------|
| **Relationship multiplicity** | UML-style cardinalities (1..*, 0..1, 2..5) on relationship ends | Richer data modelling, infrastructure constraints, cluster modelling, mandatory realizations — without leaving ArchiMate for UML |
| **Generic Role + Assignment** | Any active structure element (human, application, device) can be assigned to a role | Human + AI collaboration, cross-domain team modelling, evolving automation boundaries |
| **Specialization-first design** | Organizations specialize generic elements (e.g., `<<Business>> Process`, `<<Application>> Process`) | Incremental adoption — start simple, add precision as needed. No upfront complexity tax |
| **Hexagonion visualization** | New visual depiction of the language structure replacing the layer matrix | Better mental model for practitioners — domains as peers, not hierarchy |
| **Better BPMN/UML alignment** | Generic behaviour modelling matches how BPMN and UML model processes | Reduced translation overhead when integrating models across standards |

### BPMN and UML alignment in practice

ArchiMate 3.2 had an awkward relationship with BPMN. A BPMN Process is a behavioural container — it doesn't declare itself as "business" or "application" level. BPMN handles the human-vs-system distinction at the task level through typed tasks ([`bpmnl:UserTask`](https://meta.linked.archi/bpmn-lite/onto#UserTask), [`bpmnl:ServiceTask`](https://meta.linked.archi/bpmn-lite/onto#ServiceTask), [`bpmnl:ManualTask`](https://meta.linked.archi/bpmn-lite/onto#ManualTask), [`bpmnl:ScriptTask`](https://meta.linked.archi/bpmn-lite/onto#ScriptTask), etc.) and through participant assignment (Pools and Lanes), not by duplicating the Process concept per layer. But importing a BPMN model into ArchiMate 3.2 forced a layer choice: is this a Business Process or an Application Process? If the process involves both human tasks and automated steps (which most do), you either pick one layer and lose precision, or split it into two elements connected by a realization — adding modelling overhead that doesn't exist in the source BPMN model.

ArchiMate 4's generic Process eliminates this friction. A BPMN Process maps directly to an ArchiMate Process. The performers (Business Actor, Application Component) are attached via assignment, mirroring how BPMN attaches Participants to Pools and typed tasks to Lanes. The structural mismatch between the two languages is largely gone — both now express "who performs what" through assignment rather than through element type duplication.

The same applies to UML. A UML Activity or Operation maps to a generic Function or Service without forcing a layer decision. UML's Class maps to a generic passive structure element. The conceptual distance between ArchiMate and UML/BPMN shrinks because ArchiMate no longer insists on layer-specific variants of concepts that other standards treat as universal.

For more on BPMN modelling in Linked.Archi, see the [BPMN Deep Dive](../bpmn/bpmn-deep-dive.md) and the [BPMN Lite ontology](https://meta.linked.archi/bpmn-lite/onto#) which provides a simplified profile designed for exactly this kind of cross-model EA reasoning.

---

## 8. Technology Domain: Not Over-Simplified

An important point: the simplification does not extend to the technology domain. Reasons:

- Physical and digital technology coexist in modern enterprises
- Infrastructure architects need specificity (Node, Device, System Software remain distinct)
- Industry 4.0 and operational resilience require richer modelling (robots, data centres, power infrastructure, digital twins)
- NATO adoption required physical technology concepts
- Cloud platforms need distinct infrastructure modelling

The technology/physical domains retain their specificity — the simplification targets behaviour duplication, not infrastructure modelling. ArchiMate 4 is surgical: it removes complexity where it added no value, and preserves it where practitioners need it.

---

## 9. Element Count Comparison

| Metric | ArchiMate 3.2 | ArchiMate 4 | Impact |
|--------|---------------|---------------|--------|
| Element types | 60 | 42 | 30% reduction in cognitive load |
| Relationship types | 11 | 11 | Stability — no relearning needed |
| Layers/Domains | 6 layers + Motivation | 7 domains | Peer model replaces hierarchy |
| Behaviour elements | 16 (5 per layer × 3 layers + [Implementation Event](https://meta.linked.archi/archimate3/onto#ImplementationEvent){:target="_blank"}) | 4 ([Service](https://meta.linked.archi/archimate4/onto#Service){:target="_blank"}, [Process](https://meta.linked.archi/archimate4/onto#Process){:target="_blank"}, [Function](https://meta.linked.archi/archimate4/onto#Function){:target="_blank"}, [Event](https://meta.linked.archi/archimate4/onto#Event){:target="_blank"}) | 75% reduction in behaviour concepts |
| Active structure elements | 9 (3 per layer × 3 layers) | ~6 (generic + domain-specific) | Cleaner, less duplication |

The numbers tell the story: fewer concepts to learn, same expressive power, better alignment with how people actually model.

---

## 10. Relationship Changes

The 11 relationship types remain the same (Composition, Aggregation, Assignment, Realization, Serving, Access, Influence, Triggering, Flow, Specialization, Association). However, the specification now explicitly defines **Composition as a specialization of Aggregation** — it follows the same semantics and is allowed in exactly the same cases, but adds an existence dependency: if the composite is deleted, its parts are deleted as well (§5.1.2). Other changes:

- **Aggregation from Path to Technology Internal Active Structure** → replaced by **Realization from Active Structure Element to Path**
- **Realization between services of different layers** → replaced by **Specialization** (from realizing service to realized service) or **Aggregation** (from realized service to realizing service)
- Relationships that are no longer permitted between specific element pairs should be replaced by Association
- **Multiplicity** is now expressible on any relationship
- **Assignment to passive structure** is no longer only deployment. 3.2 assigns a passive element only to deploy an
  artifact on a device or system software, or to store material with equipment. 4.0 adds an **application component
  assigned to a data object** — the application is the system of record for that data
  ([§9.2.1](https://pubs.opengroup.org/architecture/archimate4-doc.singlepage/#sec-Application-Component)) — and a
  **business actor assigned to a business object**, responsible for it
  ([§8.2.1](https://pubs.opengroup.org/architecture/archimate4-doc.singlepage/#sec-Business-Actor)). Both are direct.
  Access from a component to a data object remains, as a derived relationship, in both versions — so a 3.2 model's
  "component accesses data" stays valid, and a tool following the 4.0 tables proposes Assignment first for the pair. See
  [Assignment or access?](archimate-4.0-modeling-guide.md#assignment-or-access) in the 4.0 guide.

---

## 11. Migration from 3.2 to 4.0

Two migration approaches are available:

### Option 1: Simple Conversion

Convert all layer-specific behaviour elements into their generic equivalents directly:

![Migration Direct Conversion](../../assets/diagrams/guide/archimate/archimate-3.2-vs-4.0/archimate-3.2-vs-4.0-model-view-migration-direct.svg)
*Direct conversion: layer-specific elements become generic, with specialization preserving the relationship.*
<small>[View source model](../../assets/diagrams/guide/archimate/archimate-3.2-vs-4.0/archimate-3.2-vs-4.0-model.ttl) · [Try it out ▶](../../demos/playground-ttl.html?ttl=https://meta.linked.archi/docs/assets/diagrams/guide/archimate/archimate-3.2-vs-4.0/archimate-3.2-vs-4.0-model.ttl){:target="_blank"}</small>

### Option 2: Conversion with Profiles (Specialization)

Use specialization to preserve origin semantics while adopting the new structure:

![Migration with Profiles](../../assets/diagrams/guide/archimate/archimate-3.2-vs-4.0/archimate-3.2-vs-4.0-model-view-migration-profiles.svg)
*Specialization stereotypes retain backward traceability without requiring separate element types.*
<small>[View source model](../../assets/diagrams/guide/archimate/archimate-3.2-vs-4.0/archimate-3.2-vs-4.0-model.ttl) · [Try it out ▶](../../demos/playground-ttl.html?ttl=https://meta.linked.archi/docs/assets/diagrams/guide/archimate/archimate-3.2-vs-4.0/archimate-3.2-vs-4.0-model.ttl){:target="_blank"}</small>

This retains backward traceability — you can still distinguish "business-level" from "application-level" processes through specialization stereotypes, without requiring separate element types.

### Element-level migration rules

1. **Constraint** → specialization of Requirement
2. **Contract** → specialization of Business Object
3. **Gap** → specialization of Assessment or Deliverable
4. **Representation** → specialization of Data Object, Artifact, or Material
5. **Interactions** → Process or Function with multiplicity ≥ 2 on assignment
6. **Layer-specific behaviour elements** → their generic counterpart
7. **Implementation Event** → Event
8. **Invalid relationships** → Association (or restructure per the new validity matrix)

### Converting a model with SPARQL

The [cross-version mapping](#cross-version-mapping) holds these rules as data, so a Linked.Archi model converts with SPARQL queries that read it. The queries below are published for that. Each reads a model as the default graph and the mapping as the named graph of its own IRI, `https://meta.linked.archi/crossmappings/archimate3-archimate4#`; the header of each query says what it reads. They use SPARQL 1.2 triple terms, for the relationships that reify their triple, and are tested with [Oxigraph](https://github.com/oxigraph/oxigraph).

| Query | Run on | Gives |
|-------|--------|-------|
| [`archimate3.2-to-4-preview.rq`](../../assets/queries/archimate3-archimate4/archimate3.2-to-4-preview.rq) | a 3.2 model | each 3.2 type the model uses, how many of its concepts have it, and what the mapping makes of it |
| [`relationships-no-longer-permitted.rq`](../../assets/queries/archimate3-archimate4/relationships-no-longer-permitted.rq) | no model: the relationship tables of both releases, and the mapping | each relationship 3.2 permits between two types that 4.0 does not permit between their 4.0 types |
| [`archimate3.2-to-4-merge-candidates.rq`](../../assets/queries/archimate3-archimate4/archimate3.2-to-4-merge-candidates.rq) | a 3.2 model | pairs of elements that may be one element in 4.0 ([below](#merging-elements-that-become-one)) |
| [`archimate3.2-to-4.rq`](../../assets/queries/archimate3-archimate4/archimate3.2-to-4.rq) | a 3.2 model | the model in 4.0 terms, as in Option 1; every resource keeps its IRI |
| [`archimate3.2-to-4-with-stereotypes.rq`](../../assets/queries/archimate3-archimate4/archimate3.2-to-4-with-stereotypes.rq) | a 3.2 model | the same as in Option 2: an element whose 3.2 type 4.0 folds into another gets a class the model declares under the 4.0 type |
| [`merge.rq`](../../assets/queries/archimate3-archimate4/merge.rq) | a converted model, with its reconciliation graph | the model with the elements decided to be one merged ([below](#merging-elements-that-become-one)) |
| [`archimate3.2-to-4-leftovers.rq`](../../assets/queries/archimate3-archimate4/archimate3.2-to-4-leftovers.rq) | a converted model | each triple that still names an ArchiMate 3.2 term: none, once the conversion is complete |

Where the mapping gives a related match only, as for rules 3 to 5, the conversion takes the choice written in the query's `VALUES` block: an Interaction becomes a Process, a Gap an Assessment, a Representation a Data Object. Change a row there to choose another. With pyoxigraph, for example, where `archimate3-archimate4.ttl` is the mapping as `https://meta.linked.archi/crossmappings/archimate3-archimate4` serves it for `Accept: text/turtle`:

```python
from pyoxigraph import NamedNode, RdfFormat, Store, serialize

store = Store()
store.load(path="model-3.2.ttl", format=RdfFormat.TURTLE)
store.load(path="archimate3-archimate4.ttl", format=RdfFormat.TURTLE,
           to_graph=NamedNode("https://meta.linked.archi/crossmappings/archimate3-archimate4#"))
with open("archimate3.2-to-4.rq", encoding="utf-8") as query:
    serialize(store.query(query.read()), output="model-4.ttl", format=RdfFormat.TURTLE)
```

#### Merging elements that become one

A 3.2 model often holds one behaviour twice: a business process, say, and the application process that realizes it. In 4.0 both are a Process, and the 4.0 relationship tables do not give a realization from one Process to another. There are two ways on. The two elements stay two, and the realization is replaced, as [§10](#10-relationship-changes) describes for services. Or a person decides that they are one Process, performed by the business role and by the application alike.

That decision is about identity, which Linked.Archi leaves to people and records ([DD-11](../design-decisions.md#dd-11-identity-mechanism-correspondence-vs-merge)). It is taken on the 3.2 model, where the two types still tell the elements apart, and carried out after the conversion:

1. **Propose.** `archimate3.2-to-4-merge-candidates.rq` lists the pairs of elements whose 3.2 types differ and become the same 4.0 type, where one realizes the other or the two have the same name.
2. **Record.** Each merge a person decides is an `owl:sameAs` from the element merged to the element kept, in the model's reconciliation graph, `{base}graph/reconciliation`, with who decided it, when and why ([DD-27](../design-decisions.md#dd-27-three-provenance-layers-distinguished-by-graph-and-by-activity); [how reconciliation works](../how-linked-archi-bridges-the-gap.md#how-reconciliation-actually-works)).
3. **Convert** with either conversion query. The stereotype variant reads the reconciliation graph too, and gives both elements of a merge their 4.0 type alone: a stereotype names one layer, and the merged element is performed in both.
4. **Merge** with `merge.rq`, on the converted model and the same reconciliation graph. Every statement about the element merged becomes a statement about the element kept: its relationships, its documentation, its place in the model and in views. The relationship between the two goes, with what draws it in a view. The merged element's name stays as an alternative label, and its IRI as a former name, with `owl:sameAs` and `dcterms:isReplacedBy` to the element kept.
5. **Check** the result against the ArchiMate 4 shapes. What still fails is a relationship that 4.0 does not permit between two elements that stay two, for a person to replace; `relationships-no-longer-permitted.rq` lists every pair of types where that can happen.

One decision, in the form [DD-27](../design-decisions.md#dd-27-three-provenance-layers-distinguished-by-graph-and-by-activity) gives every identity link:

```trig
@prefix rdf:  <http://www.w3.org/1999/02/22-rdf-syntax-ns#> .
@prefix owl:  <http://www.w3.org/2002/07/owl#> .
@prefix xsd:  <http://www.w3.org/2001/XMLSchema#> .
@prefix skos: <http://www.w3.org/2004/02/skos/core#> .
@prefix prov: <http://www.w3.org/ns/prov#> .
@prefix ex:   <https://example.org/acme/ordering/> .

<https://example.org/acme/graph/reconciliation> {
    ex:place-order-online owl:sameAs ex:place-order .

    <https://example.org/acme/reconciliation/link-0001> a prov:Entity ;
        rdf:reifies <<( ex:place-order-online owl:sameAs ex:place-order )>> ;
        prov:wasAttributedTo <https://example.org/acme/agent/lead-architect> ;
        prov:generatedAtTime "2026-12-15T10:00:00Z"^^xsd:dateTime ;
        skos:scopeNote "One process in ArchiMate 4, performed by the order clerk and by the web shop."@en .
}
```

Merging after the conversion keeps the conversion a mechanical step that anyone can repeat, and the decisions a record that can be reviewed, revised or revoked on its own.

---

## 12. Implications for Linked.Archi Ontologies

Linked.Archi maintains both versions:

| Version | Location | Status |
|---------|----------|--------|
| ArchiMate 3.2 | `modelingLanguages/archimate/3.2/` | Current (widely adopted) |
| ArchiMate 4 | `modelingLanguages/archimate/4.0/` | Current (aligned with C260) |

### Ontology differences

The 4.0 ontology (`archimate4-onto.ttl`) reflects the structural changes:

- Fewer concrete element classes (42 vs 60)
- Generic behaviour elements in a Common Domain taxonomy node
- Removed elements are absent (no Constraint, Contract, Gap, Representation, Interaction classes)
- Role is generic (not Business-specific)
- Relationship validity matrix updated (fewer valid combinations due to element removal, new combinations for generic elements)
- Multiplicity on each end of a relationship: `am4:sourceMultiplicity` and `am4:targetMultiplicity`, in the specification's notation (`1`, `*`, `0..1`, `1..*`), subproperties of the core's `arch:sourceMultiplicity` and `arch:targetMultiplicity`, checked by `core-shapes.ttl` and `archimate4-element-shapes.ttl`

### Cross-version mapping

The `archimate4-tax.ttl` taxonomy uses domain-based grouping instead of layer-based. The type-level mappings from 3.2 to 4.0 are in `crossmappings/archimate3-archimate4.ttl`, namespace [`https://meta.linked.archi/crossmappings/archimate3-archimate4#`](https://meta.linked.archi/crossmappings/archimate3-archimate4#). Both manifests register it with `arch:crossLanguageMappings`, so a tool that starts from either release finds it. Each 3.2 type carries one SKOS mapping to its 4.0 counterpart:

- `skos:exactMatch`: the concept is unchanged in name and scope.
- `skos:closeMatch`: the same idea with shifted edges, for example Path moved to the Common Domain.
- `skos:broadMatch`: a per-layer 3.2 concept folded into a generic 4.0 one, for example `am:BusinessProcess` to `am4:Process`. The layer is not recoverable from the mapping; a migration keeps it as a domain assignment or a specialization.
- `skos:relatedMatch`: a 3.2 concept removed in 4.0 whose migration target differs in kind (Interaction, Gap, Representation).

The mappings are editorial: The Open Group publishes no machine-readable mapping between the two versions.

### SHACL shapes

The 4.0 relationship shapes (`archimate4-relationship-shapes.ttl`) are generated from the specification's relationship tables (Appendix B.5). The tables read with the source along the top ("From →") and the target down the side ("To ↓"). Fewer element types means a smaller matrix but with broader applicability per cell.

---

## 13. Which Version to Use

The short answer: if you're starting fresh, use 4.0. If you have existing models and tooling invested in 3.x, stay on 3.2 until your tools support 4.0 — then migrate.

### Use ArchiMate 3.2 when

- Your organization has existing models in 3.x tools (Archi, Sparx, BiZZdesign) and the tooling doesn't yet support 4.0
- You're in the middle of a modelling initiative and switching mid-stream would disrupt delivery
- Your team is already trained and productive on 3.2

### Use ArchiMate 4 when

- You're setting up a new architecture practice with no legacy models to carry forward
- You need to model processes that span human and automated performers without artificial layer splits
- You're integrating ArchiMate with BPMN or UML models and want minimal translation overhead
- You're extending ArchiMate with custom elements — the specialization-first design makes this natural
- You need the current normative version for standards compliance or academic work

### Coexistence

Both versions share the same Linked.Archi core foundation (`arch:Element`, `arch:QualifiedRelationship`, SHACL, SKOS). Switching between them is a matter of which ontology you import, not a fundamental architecture change. Organizations can run both in parallel during a transition period — 3.2 for existing models, 4.0 for new work — and migrate incrementally.

---

## 14. The Bigger Picture: ArchiMate 4 and the Future of EA Modelling

ArchiMate 4 is not just a cleaner version of ArchiMate 3. It represents a philosophical shift in how The Open Group thinks about modelling language design:

- **From completeness to usability.** The language no longer tries to cover every conceivable modelling scenario with a dedicated element type. It provides a lean core and expects organizations to specialize.
- **From isolation to integration.** Generic behaviour concepts align with BPMN and UML, making ArchiMate a better citizen in multi-standard environments.
- **From specialist tool to shared language.** Fewer concepts, clearer semantics, and specialization-first design lower the barrier for non-EA practitioners to engage with architecture models.
- **From static to adaptive.** Generic assignments and multiplicity support models that evolve as automation boundaries shift — critical in an era of rapid AI adoption.

For organizations that dismissed ArchiMate as too heavy, too complex, or too disconnected from delivery — ArchiMate 4 is worth a second look. The language kept its strengths (typed relationships, cross-domain traceability, formal governance) and shed the accidental complexity that made it hard to adopt. That's a rare combination in standards evolution.

---

## 15. See Also

- [ArchiMate 4 Modelling Guide](archimate-4.0-modeling-guide.md) — detailed walkthrough of the Linked.Archi ArchiMate 4 ontology structure
- [ArchiMate 3.2 Reference](archimate-3.2-modeling-guide.md) — reference for legacy ArchiMate 3.2 implementations
- [Build Your Own Metamodel](../../practice/build-your-own-metamodel.md) — extends ArchiMate 4 with custom elements (uses 4.0 as reference implementation)
- [Cloud Platform Walkthrough](../../practice/cloud-platform-walkthrough.md) — worked example extending ArchiMate 4 for cloud-native architecture
- [C4 vs ArchiMate — Two Positions](../../practice/c4-vs-archimate-two-positions.md) — discusses ArchiMate 4 simplification in the context of C4 adoption
- [Extensions Guide](../extensions-guide.md) — adding cross-cutting capabilities (decisions, processes, reference architectures) to any metamodel

---

## 16. References

- [ArchiMate 4 Modelling Guide](archimate-4.0-modeling-guide.md) — practical guide to authoring ArchiMate 4 models with Linked.Archi
- [ArchiMate 3.2 Modelling Guide](archimate-3.2-modeling-guide.md) — detailed analysis of the 3.2 ontology
- [ArchiMate 4 Specification](https://pubs.opengroup.org/architecture/archimate4-doc/) — The Open Group (C260)
- [ArchiMate 3.2 Specification](https://pubs.opengroup.org/architecture/archimate3-doc/) — The Open Group (C226)
- [ArchiMate 4 SHACL Shapes](https://meta.linked.archi/archimate4/shapes) — relationship validity rules generated from the normative matrix
- [Linked.Archi ArchiMate 4 Ontology](https://meta.linked.archi/archimate4/onto#) — OWL implementation
- [Linked.Archi ArchiMate 3.2 Ontology](https://meta.linked.archi/archimate3/onto#) — OWL implementation
