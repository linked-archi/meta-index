---
title: "Architecture Practice from Scratch — Part 3: Metamodel Conceptualized"
description: "Translating structured viewpoint specifications into a conceptual metamodel — concept maps, element and relationship definitions, domain boundaries, and design decisions that everyone can review before formalization."
date: 2026-06-16
tags: [architecture-practice, metamodel, concept-map, elements, relationships, ArchiMate, enterprise-architecture, design-decisions, series]
mainEntity: "https://meta.linked.archi/core#Metamodel"
about:
  - "https://meta.linked.archi/core#Metamodel"
  - "https://meta.linked.archi/core#Element"
  - "https://meta.linked.archi/core#Viewpoint"
  - "https://meta.linked.archi/archimate4/onto#"
  - "https://meta.linked.archi/eaonapage/onto#"
---

# Architecture Practice from Scratch — Part 3: Metamodel Conceptualized

Part 2 produced a structured viewpoint catalogue with shared concepts identified. This part turns that into a **conceptual metamodel** — the visual and narrative design that architects, governance boards, and stakeholders can review and approve before any code is written.

No Turtle. No OWL. Just diagrams, tables, and plain-language definitions precise enough to translate directly into RDF in Part 5.

**The series:**

1. [Stakeholder Discovery & Viewpoint Elicitation](part1-stakeholder-discovery.md)
2. [Structuring Requirements into Viewpoints & Artifact Types](part2-viewpoint-structuring.md)
3. **Metamodel Conceptualized** ← you are here
4. [Governance & Lifecycle Management](part4-governance-and-lifecycle.md)
5. [Formal Metamodel Definition](part5-formal-metamodel-definition.md)
6. [Formal Governance & Validation](part6-formal-governance-and-validation.md)
7. [Tool Integration](part7-tool-integration.md)

---

## What We're Producing

By the end of this part, you'll have:

1. A **concept map** showing all element types, their groupings, and hierarchical relationships
2. An **element catalogue** with plain-language definitions for every type
3. A **relationship catalogue** defining what connects to what and what it means
4. **Domain boundaries** — which concepts belong to which domain
5. A **design decision log** — the key choices made and their rationale

---

## Step 1 — Identify the Element Types

Part 2's shared concepts analysis showed which concepts appear across viewpoints. Start there — they're the load-bearing structures. Then add the viewpoint-specific types.

### From Shared Concepts to Element Types

| Shared Concept (Part 2) | Element Type | Domain | Why It's Central |
|--------------------------|-------------|--------|-----------------|
| Application Component | `ApplicationComponent` | Application | Used by 4 of 5 viewpoints — the most connected type |
| Technology Component | `TechnologyComponent` | Technology | Technology lifecycle management, standards compliance |
| Business Capability | `BusinessCapability` | Strategy | Strategic planning anchor, investment justification |
| Data Object | `DataObject` | Common | Compliance driver, flows between applications |

### Viewpoint-Specific Types

Each viewpoint introduces types that don't cross viewpoint boundaries (or cross only one):

| Viewpoint | Additional Types | Domain |
|-----------|-----------------|--------|
| Technology Radar | [`radar:Ring`](https://meta.linked.archi/tech-radar/onto#Ring){:target="_blank"} (adopt/trial/assess/hold/retire) | Technology |
| Application Landscape | `IntegrationPoint`, `Team` (owning team) | Application |
| Capability Heat Map | `MaturityAssessment`, `StrategicInitiative`, `Gap` | Strategy |
| Solution Overview | `Option`, `CostEstimate`, `RiskAssessment` | Implementation |
| Data Flow Map | `DataClassification`, `ProcessingPurpose`, `LegalBasis` | Common |

### The Full Element Catalogue

| # | Element Type | Domain | Definition | Example |
|---|-------------|--------|------------|---------|
| 1 | `Service` | Common | An externally visible unit of functionality provided by any component — shared across Application, Technology, and Business | "Process Payment", "Object Storage" |
| 2 | `Process` | Common | A sequence of behaviours that achieves a specific result — shared across domains | "Order Fulfilment", "Incident Resolution" |
| 3 | `DataObject` | Common | A coherent, self-contained piece of information accessible by services | "Customer Record", "Payment Transaction" |
| 4 | `ApplicationComponent` | Application | A modular, deployable, and replaceable part of a software system that encapsulates behaviour and data | "Payment Gateway", "Customer Portal" |
| 5 | `IntegrationPoint` | Application | A defined interface through which two application components exchange data or invoke services | "REST API /payments/v2", "Event topic: order.placed" |
| 6 | `TechnologyComponent` | Technology | A physical or virtual technology resource — platform, runtime, database engine, framework | "PostgreSQL 15", "Kubernetes 1.28", "Java 21" |
| 7 | `AdoptionRecommendation` | Technology | A governance classification indicating the recommended usage status of a technology — reused from the [Technology Radar ontology](https://meta.linked.archi/tech-radar/onto#){:target="_blank"} ([`radar:Ring`](https://meta.linked.archi/tech-radar/onto#Ring){:target="_blank"}) | "Adopt", "Trial", "Assess", "Hold", "Retire" |
| 8 | `BusinessCapability` | Strategy | An ability the organization possesses or needs to achieve a business outcome | "Payment Processing", "Customer Onboarding" |
| 9 | `MaturityAssessment` | Strategy | A point-in-time evaluation of a capability's maturity relative to target state | "Payment Processing: Level 3 (Target: 4)" |
| 10 | `StrategicInitiative` | Strategy | A planned programme of work to close a capability gap or achieve a strategic goal | "Payment Modernization Programme" |
| 11 | `Team` | Motivation / Organization | An organizational unit responsible for one or more application components | "Payments Team", "Platform Engineering" |
| 12 | `Gap` | Implementation & Migration | An identified difference between current and target capability maturity | "No real-time payment capability" |
| 13 | `Option` | Implementation & Migration | An alternative approach for implementing an initiative, with trade-offs — reused from the [Architecture Decision ontology](https://meta.linked.archi/arch-decision#){:target="_blank"} ([`ad:Option`](https://meta.linked.archi/arch-decision#Option){:target="_blank"}) | "Option A: Buy SaaS vs Option B: Build in-house" |
| 14 | `DataClassification` | Compliance Extension | A sensitivity classification for a data object (personal, sensitive, public) | "Personal Data (GDPR Art. 4)", "Public" |
| 15 | `ProcessingPurpose` | Compliance Extension | The stated purpose for processing a data object, as required by data protection regulation | "Contract fulfilment", "Legitimate interest" |
| 16 | `LegalBasis` | Compliance Extension | The legal ground under which personal data is processed | "GDPR Art. 6(1)(b) — Contract" |

---

## Step 2 — Define Domain Boundaries

Group elements into domains. Each domain is a coherent area of concern that a specific group of stakeholders understands:

### Domain Map

| Domain | Elements | Primary Stakeholders | Description |
|--------|----------|---------------------|-------------|
| **Common** | DataObject, Service, Process | All architects | Cross-domain behavioural and structural elements shared across Application, Technology, and Business |
| **Application** | ApplicationComponent, IntegrationPoint | Enterprise Architect, Solution Architect, Portfolio Manager | The application landscape — what software exists and how it connects |
| **Technology** | TechnologyComponent, [`radar:Ring`](https://meta.linked.archi/tech-radar/onto#Ring){:target="_blank"} | Enterprise Architect, CTO | The technology stack — what platforms, runtimes, and tools are in use |
| **Strategy** | BusinessCapability, MaturityAssessment, StrategicInitiative | CTO, Enterprise Architect, Business Unit Heads | Strategic planning — capabilities, maturity, investments |
| **Motivation / Organization** | Team | Portfolio Manager, Enterprise Architect | Organizational structure relevant to architecture ownership |
| **Implementation & Migration** | Gap, Option | Solution Architect, Business Sponsor | Transition and decision concepts (short-lived) |
| **Compliance Extension** | DataClassification, ProcessingPurpose, LegalBasis | DPO, Compliance | GDPR-specific overlay — custom extension not in ArchiMate core |

### Design Decision: Reuse ArchiMate 4 Where Possible

ArchiMate 4 already defines many of these element types. Rather than inventing new types, we reuse ArchiMate concepts and extend only where the framework doesn't cover our needs:

| Our Element | ArchiMate 4 Equivalent | Action |
|------------|----------------------|--------|
| Service | [`am4:Service`](https://meta.linked.archi/archimate4/onto#Service){:target="_blank"} | **Reuse** directly (Common domain) |
| Process | [`am4:Process`](https://meta.linked.archi/archimate4/onto#Process){:target="_blank"} | **Reuse** directly (Common domain) |
| DataObject | [`am4:DataObject`](https://meta.linked.archi/archimate4/onto#DataObject){:target="_blank"} | **Reuse** directly (Application domain) |
| ApplicationComponent | [`am4:ApplicationComponent`](https://meta.linked.archi/archimate4/onto#ApplicationComponent){:target="_blank"} | **Reuse** directly |
| TechnologyComponent | [`am4:SystemSoftware`](https://meta.linked.archi/archimate4/onto#SystemSoftware){:target="_blank"} | **Reuse** — ArchiMate has no technology component; platforms, runtimes, middleware and database managers are system software |
| BusinessCapability | [`am4:Capability`](https://meta.linked.archi/archimate4/onto#Capability){:target="_blank"} | **Reuse** directly |
| StrategicInitiative | [`am4:WorkPackage`](https://meta.linked.archi/archimate4/onto#WorkPackage){:target="_blank"} | **Reuse** (initiative maps to work package) |
| Gap | [`am4:Assessment`](https://meta.linked.archi/archimate4/onto#Assessment){:target="_blank"} | **Reuse** — ArchiMate 4.0 removed Gap; a gap is the result of assessing the current state |
| Option | [`ad:Option`](https://meta.linked.archi/arch-decision#Option){:target="_blank"} | **Reuse** from [Architecture Decision ontology](https://meta.linked.archi/arch-decision#){:target="_blank"} |
| IntegrationPoint | — | **Extend** — not in ArchiMate core |
| Team | — | **Extend** — organizational assignment |
| AdoptionRecommendation | [`radar:Ring`](https://meta.linked.archi/tech-radar/onto#Ring){:target="_blank"} | **Reuse** from [Technology Radar ontology](https://meta.linked.archi/tech-radar/onto#){:target="_blank"} |
| MaturityAssessment | — | **Extend** — point-in-time evaluation |
| DataClassification | — | **Extend** — compliance overlay |
| ProcessingPurpose | — | **Extend** — GDPR-specific |
| LegalBasis | — | **Extend** — GDPR-specific |

**Result:** 8 types reused from ArchiMate 4, 2 types reused from other Linked.Archi ontologies (Architecture Decision, Technology Radar), 6 types extended. The compliance extensions are a separate layer — organizations without GDPR requirements can omit them entirely.

---

## Step 3 — Define the Relationships

Relationships connect element types. Define each with its meaning, source type, target type, and which viewpoints use it.

### Relationship Catalogue

| # | Relationship | Source → Target | Meaning | Used By |
|---|-------------|----------------|---------|---------|
| 1 | `realizes` | ApplicationComponent → Service | "This application provides this service" | Application Landscape, Solution Overview |
| 2 | `serves` | ApplicationComponent → BusinessCapability | "This application supports this capability" | Capability Heat Map, Application Landscape |
| 3 | `flowsTo` | ApplicationComponent → ApplicationComponent | "Data flows from source to target" | Data Flow Map, Application Landscape |
| 4 | `runsOn` | ApplicationComponent → TechnologyComponent | "This application is deployed on this technology" | Application Landscape, Technology Radar |
| 5 | `integratesWith` | ApplicationComponent → ApplicationComponent | "These applications exchange data via an integration point" | Application Landscape, Solution Overview |
| 6 | `ownedBy` | ApplicationComponent → Team | "This team is responsible for this application" | Application Landscape |
| 7 | `triggeredBy` | Service → Process | "This service triggers this process when invoked" | Solution Overview, Solution Design |
| 8 | `hasRecommendation` | TechnologyComponent → [`radar:Ring`](https://meta.linked.archi/tech-radar/onto#Ring){:target="_blank"} | "This technology has this governance recommendation" | Technology Radar |
| 9 | `hasMaturity` | BusinessCapability → MaturityAssessment | "This capability is at this maturity level" | Capability Heat Map |
| 10 | `closesGap` | StrategicInitiative → Gap | "This initiative addresses this gap" | Capability Heat Map |
| 11 | `addresses` | Option → StrategicInitiative | "This option is a candidate approach for this initiative" | Solution Overview |
| 12 | `carriesData` | IntegrationPoint → DataObject | "This integration carries this data" | Data Flow Map |
| 13 | `hasClassification` | DataObject → DataClassification | "This data has this sensitivity classification" | Data Flow Map |
| 14 | `processedFor` | DataObject → ProcessingPurpose | "This data is processed for this purpose" | Data Flow Map |
| 15 | `hasLegalBasis` | ProcessingPurpose → LegalBasis | "This processing purpose is justified by this legal basis" | Data Flow Map |
| 16 | `exposedBy` | IntegrationPoint → ApplicationComponent | "This integration point is provided by this application" | Application Landscape |

### Relationship Semantics: What ArchiMate 4 Gives Us

Several of our relationships map directly to ArchiMate 4 relationship types:

| Our Relationship | ArchiMate 4 Equivalent | Notes |
|-----------------|----------------------|-------|
| `realizes` | [`am4:realizes`](https://meta.linked.archi/archimate4/onto#realizes){:target="_blank"} | Direct reuse — Realization relationship |
| `serves` | [`am4:serves`](https://meta.linked.archi/archimate4/onto#serves){:target="_blank"} | Direct reuse — Serving relationship |
| `flowsTo` | [`am4:flowsTo`](https://meta.linked.archi/archimate4/onto#flowsTo){:target="_blank"} | Direct reuse — Flow relationship |
| `runsOn` | [`am4:serves`](https://meta.linked.archi/archimate4/onto#serves){:target="_blank"} (inverted) | The system software serves the application that runs on it (ArchiMate 4.0 does not let an application realize its platform) |
| `triggeredBy` | [`am4:triggers`](https://meta.linked.archi/archimate4/onto#triggers){:target="_blank"} (inverted) | Direct reuse — Triggering relationship |
| `integratesWith` | — | Extension — association with integration point detail |
| `ownedBy` | — | Extension — organizational assignment |
| Others | — | Domain extensions for governance, compliance, strategy |

---

## Step 4 — Concept Map

The concept map shows the full picture — all elements, their domains, and the relationships between them. This is what you present to stakeholders for review.

![Conceptual metamodel for ACME Corp](../../assets/diagrams/practice/architecture-practice-from-scratch/part3-concept-map.svg)

### Reading the Concept Map

- **Boxes** are element types, grouped by domain (colour-coded)
- **Arrows** are relationships, labelled with their meaning
- **Bold elements** (ApplicationComponent, TechnologyComponent, BusinessCapability, DataObject) are the shared backbone — they cross viewpoint boundaries
- **Dashed boundary** separates reused ArchiMate types from extensions

### Domain Colour Key

| Domain | Colour | ArchiMate 4 Hex | Character |
|--------|--------|----------------|-----------|
| Common | Warm grey | `#E5DFD3` | Cross-domain behavioural and structural elements (Service, Process, DataObject) |
| Application | Cyan | `#AFFFFF` | Software systems and their interfaces |
| Technology | Green | `#AFFFAF` | Infrastructure, platforms, runtimes |
| Strategy | Peach/Gold | `#F5DEAA` | Capabilities, resources, value streams |
| Motivation / Organization | Lavender | `#CBCBFF` | People, teams, stakeholders |
| Implementation & Migration | Pink | `#FFE0E0` | Transition concepts (Gap, WorkPackage, Option) |
| Compliance Extension | Dashed border | — | GDPR-specific overlay (not in ArchiMate core) |

---

## Step 5 — Design Decision Log

Record the key design choices and their rationale. These will be referenced in Part 5 when translating to RDF:

### DD-1: Reuse ArchiMate 4 Types as Base Language

**Decision:** Reuse ArchiMate 4 element and relationship types where they exist. Extend with custom types only for domain-specific concepts not covered by ArchiMate.

**Rationale:** ArchiMate 4 is a well-established, tool-supported modelling language. Reusing its types means:
- Existing ArchiMate models can be imported without transformation
- Tools that understand ArchiMate understand our base types
- Less vocabulary to learn for architects already familiar with ArchiMate

**Consequence:** The metamodel depends on the ArchiMate 4 ontology. Custom types subclass `arch:Element` directly, not ArchiMate types (to avoid coupling extension semantics to ArchiMate's internal class hierarchy).

---

### DD-2: Flat Extension Types (No Deep Inheritance)

**Decision:** Extension types (IntegrationPoint, Team, etc.) are direct subclasses of `arch:Element`. No multi-level inheritance hierarchies for custom types.

**Rationale:** Deep inheritance creates coupling — changing a mid-hierarchy class affects everything below it. For a practice-specific metamodel, flat is maintainable. If a concept doesn't clearly "inherit" behaviour from another, it shouldn't subclass it.

**Consequence:** Some types (e.g., IntegrationPoint) might share properties with ArchiMate types (e.g., `am4:ApplicationInterface`). We use `rdfs:seeAlso` to declare similarity without formal inheritance.

---

### DD-3: Data Compliance as First-Class Domain

**Decision:** Data classification, processing purpose, and legal basis are modelled as first-class element types — not as annotation properties on DataObject.

**Rationale:** GDPR compliance requires querying "all flows of personal data", "all processing without valid legal basis", etc. If these are just string annotations, those queries are impossible. As typed elements with relationships, they're fully queryable.

**Consequence:** The metamodel is richer than a pure infrastructure model. This adds maintenance cost (someone must keep legal basis current). Part 4 will define who owns this.

---

### DD-4: Governance Classifications as Controlled Vocabularies

**Decision:** AdoptionRecommendation and DataClassification are modelled as references to existing Linked.Archi ontologies or SKOS concept schemes — not as free-text fields or custom OWL classes.

**Rationale:** The [Technology Radar ontology](https://meta.linked.archi/tech-radar/onto#) already provides a formal vocabulary for technology governance rings (Adopt, Trial, Assess, Hold, Retire). DataClassification and MaturityAssessment levels are modelled as SKOS concept schemes (controlled vocabularies) that change slowly and require governance approval to modify. Reusing existing assets means:
- Interoperability with other practices using the same framework
- Standard SPARQL patterns for querying ring assignments
- No reinvention of well-established governance concepts

**Consequence:** Validating that a technology has a valid recommendation requires a SHACL constraint checking against the radar ring vocabulary (Part 6). Similarly, a `skos:broadMatch` links the practice vocabulary to the broader [TIME framework](https://meta.linked.archi/time-framework/onto#) for organizations using Gartner's disposition model.

---

### DD-5: Viewpoint Boundaries Are Not Model Partitions

**Decision:** The metamodel is one connected graph. Viewpoints are lenses (filters) on that graph — they don't partition it into separate models.

**Rationale:** An ApplicationComponent appears in the Landscape viewpoint, the Solution Overview, the Data Flow Map, and the Capability Heat Map. It's one element with one IRI, seen from different angles. Partitioning into separate models would create duplication and synchronization problems.

**Consequence:** Viewpoint conformance (what's allowed in a viewpoint) is enforced through SHACL viewpoint shapes (Part 6) — not through separate model boundaries.

---

## How This Connects to Part 5

Every element type becomes an OWL class. Every relationship becomes an OWL object property. Every domain becomes a namespace grouping. Every controlled vocabulary becomes a SKOS concept scheme. The design decisions become comments and `rdfs:seeAlso` links in the Turtle files.

| Part 3 Concept | Part 5 Formalization |
|---------------|---------------------|
| Element type | `owl:Class` subclassing [`arch:Element`](https://meta.linked.archi/core#Element){:target="_blank"} or ArchiMate type |
| Relationship | `owl:ObjectProperty` with domain/range constraints |
| Domain | Namespace grouping (same file or namespace prefix) |
| Controlled vocabulary | `skos:ConceptScheme` with `skos:Concept` members |
| Design decision | Comment block + `dcterms:description` on the ontology |

---

## Practical Tips

### Do

- **Present the concept map first.** Stakeholders grasp visual structures faster than tables. Use the map as the conversation anchor, then drill into the catalogue for details.
- **Name things in stakeholder language.** If the CTO calls it "Technology Radar", name the viewpoint and its artifacts that way — even if ArchiMate calls it something different internally.
- **Keep the design decision log.** Every choice you don't record will be re-debated in 6 months. Future architects need to know *why*, not just *what*.
- **Validate with data.** Take 3–5 real artifacts from the organization and try to classify them using your element and relationship types. If they don't fit cleanly, the model needs adjustment.

### Don't

- **Don't over-model.** 16 element types and 14 relationships is plenty for a mid-size enterprise. If you're above 30 element types, you're probably modelling too fine-grained for the practice to maintain.
- **Don't model what you won't maintain.** Every relationship type implies someone will create and update instances. If nobody will populate `hasLegalBasis`, remove it from the metamodel.
- **Don't confuse conceptual model with data model.** This is an ontology — it defines *types and relationships*, not database tables. Instances will be created by architects, not ETL processes.

---

## What Comes Next

Part 4 defines the **governance and lifecycle management** for this metamodel: who maintains each artifact type, review cadences, quality gates, evolution rules, and retirement processes. The conceptual metamodel tells you *what* can be modelled. Governance tells you *who keeps it alive*.

---

## References

- The Open Group. (2024). *ArchiMate 4.0 Specification*. [https://pubs.opengroup.org/architecture/archimate4-doc/](https://pubs.opengroup.org/architecture/archimate4-doc/)
- ISO/IEC/IEEE 42010:2022. *Software, systems and enterprise — Architecture description*.
- [ArchiMate 4.0 Primer & Modelling Guide](../../guide/archimate/archimate-4.0-modeling-guide.md)
- [Architecture Decision Ontology](https://meta.linked.archi/arch-decision#) — decision, option, force, and issue modelling
- [Technology Radar Ontology](https://meta.linked.archi/tech-radar/onto#) — technology governance rings (Adopt, Trial, Assess, Hold, Retire)
- [Build Your Own Metamodel](../build-your-own-metamodel.md)
- [Part 2 — Structuring Requirements into Viewpoints & Artifact Types](part2-viewpoint-structuring.md)

---

> **Worked Example:** Browse the [ACME Corp Artifact Catalog](../../demos/acme-corp/index.html) to see the concepts from this series applied to a fictional mid-size enterprise.

*This is Part 3 of the Architecture Practice from Scratch series. [Part 4: Governance & Lifecycle Management](part4-governance-and-lifecycle.md) continues from the conceptual metamodel produced here.*
