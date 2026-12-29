---
title: "C4/Structurizr vs UML — A Practitioner's Comparison"
description: "Diagram-by-diagram mapping of C4/Structurizr to UML 2.5, covering all 14 UML diagram types and all 7 C4 diagram types. Identifies UML's behavioural modelling gap in C4, C4's communication advantages over UML, and how to use both together with Structurizr exporting to PlantUML."
author: "Linked.Archi"
date: 2022-09-10
tags: [c4, structurizr, uml, plantuml, comparison, behavioral-modeling]
mainEntity: "https://meta.linked.archi/c4/onto#"
about:
  - "https://meta.linked.archi/c4/onto#"
  - "https://meta.linked.archi/uml/onto#"
  - "https://structurizr.com/"
---

# C4/Structurizr vs UML — A Practitioner's Comparison

## How C4 Grew Out of UML

C4 was born from UML. Simon Brown created the C4 model between 2006 and 2011, explicitly inspired by UML and Kruchten's 4+1 View Model, as a pragmatic alternative for teams that found UML too complex for day-to-day architecture communication. Understanding the relationship between the two — what C4 took from UML, what it deliberately left behind, and where UML still has no substitute — is essential for any architecture practice deciding how to document software systems.

This document is not a "which is better" argument. It's a precise mapping of what each can express, where they overlap, where they diverge, and how they can work together.

---

## 1. What Each Is

### 1.1 UML (Unified Modelling Language)

UML is a standardized, general-purpose modelling language maintained by the Object Management Group (OMG). Version 2.5.1 (current) defines 14 diagram types organized into two categories:

**Structural diagrams (7):**

| Diagram | Purpose |
|---------|---------|
| [Class Diagram](https://meta.linked.archi/uml/viewpoints#ClassDiagram){:target="_blank"} | Classes, attributes, operations, and relationships (inheritance, association, composition) |
| [Object Diagram](https://meta.linked.archi/uml/viewpoints#ObjectDiagram){:target="_blank"} | Instances of classes at a specific point in time |
| [Component Diagram](https://meta.linked.archi/uml/viewpoints#ComponentDiagram){:target="_blank"} | Components, their interfaces, and dependencies |
| [Deployment Diagram](https://meta.linked.archi/uml/viewpoints#DeploymentDiagram){:target="_blank"} | Mapping of software artifacts to infrastructure nodes |
| [Package Diagram](https://meta.linked.archi/uml/viewpoints#PackageDiagram){:target="_blank"} | Organization of model elements into packages and their dependencies |
| [Composite Structure Diagram](https://meta.linked.archi/uml/viewpoints#CompositeStructureDiagram){:target="_blank"} | Internal structure of a class or component, including ports and connectors |
| [Profile Diagram](https://meta.linked.archi/uml/viewpoints#ProfileDiagram){:target="_blank"} | Extensions to the UML metamodel for domain-specific customization |

**Behavioural diagrams (7):**

| Diagram | Purpose |
|---------|---------|
| [Use Case Diagram](https://meta.linked.archi/uml/viewpoints#UseCaseDiagram){:target="_blank"} | Actors and their interactions with system use cases |
| [Activity Diagram](https://meta.linked.archi/uml/viewpoints#ActivityDiagram){:target="_blank"} | Workflows and business processes (similar to flowcharts, with concurrency) |
| [State Machine Diagram](https://meta.linked.archi/uml/viewpoints#StateMachineDiagram){:target="_blank"} | States, transitions, and events for a single object's lifecycle |
| [Sequence Diagram](https://meta.linked.archi/uml/viewpoints#SequenceDiagram){:target="_blank"} | Time-ordered message exchanges between objects/components |
| [Communication Diagram](https://meta.linked.archi/uml/viewpoints#CommunicationDiagram){:target="_blank"} | Message exchanges organized by object relationships (same info as sequence, different layout) |
| [Timing Diagram](https://meta.linked.archi/uml/viewpoints#TimingDiagram){:target="_blank"} | State changes over time with precise timing constraints |
| [Interaction Overview Diagram](https://meta.linked.archi/uml/viewpoints#InteractionOverviewDiagram){:target="_blank"} | High-level flow of control between interaction fragments |

UML was designed in the 1990s to be comprehensive — a single language for modelling everything from business requirements to code structure. The specification is ~796 pages.

### 1.2 C4 Model / Structurizr

C4 defines 4 core diagram types plus 3 supplementary types, all focused on the static structure of software systems at different zoom levels:

**Core diagrams (4):**

| Diagram | Purpose |
|---------|---------|
| [System Context](https://meta.linked.archi/c4/viewpoints#SystemContext){:target="_blank"} | The system in scope, its users, and external systems |
| [Container](https://meta.linked.archi/c4/viewpoints#ContainerDiagram){:target="_blank"} | Deployable units inside the system (APIs, apps, databases, queues) |
| [Component](https://meta.linked.archi/c4/viewpoints#ComponentDiagram){:target="_blank"} | Logical modules inside a single container |
| [Code](https://meta.linked.archi/c4/viewpoints#CodeDiagram){:target="_blank"} | Classes and interfaces (optional — rarely used) |

**Supplementary diagrams (3):**

| Diagram | Purpose |
|---------|---------|
| [System Landscape](https://meta.linked.archi/c4/viewpoints#SystemLandscape){:target="_blank"} | All systems in the enterprise and their relationships |
| [Dynamic](https://meta.linked.archi/c4/viewpoints#DynamicDiagram){:target="_blank"} | Runtime interactions for a specific scenario (numbered sequence) |
| [Deployment](https://meta.linked.archi/c4/viewpoints#C4Deployment){:target="_blank"} | Mapping of containers to infrastructure nodes per environment |

C4 uses ~5 element types (Person, Software System, Container, Component, Code element) and 1 relationship type (labelled arrow). It is notation-independent — you can render C4 diagrams with any tool.

**Structurizr** is the primary tooling for C4, providing a text-based DSL for defining a single model from which all diagram views are generated. It exports to PlantUML, Mermaid, DOT, SVG, and PNG.

---

## 2. Diagram-by-Diagram Mapping

### 2.1 Where C4 diagrams map to UML diagrams

| C4 Diagram | Closest UML Equivalent | Key Differences |
|------------|----------------------|-----------------|
| [**System Context**](https://meta.linked.archi/c4/viewpoints#SystemContext){:target="_blank"} | No direct equivalent (closest: Use Case Diagram at system level, or a high-level Component Diagram) | C4 shows systems and users with labelled relationships. UML Use Case Diagrams show actors and use cases, not system-to-system dependencies. UML Component Diagrams can approximate this but are typically more detailed. |
| [**Container**](https://meta.linked.archi/c4/viewpoints#ContainerDiagram){:target="_blank"} | [Component Diagram](https://meta.linked.archi/uml/viewpoints#ComponentDiagram){:target="_blank"} (UML 2.0) | C4 Containers are deployable units with technology annotations. UML Components are logical units with provided/required interfaces and ports. UML is more precise about interfaces; C4 is more explicit about technology choices. |
| [**Component**](https://meta.linked.archi/c4/viewpoints#ComponentDiagram){:target="_blank"} | [Component Diagram](https://meta.linked.archi/uml/viewpoints#ComponentDiagram){:target="_blank"} (nested) or [Package Diagram](https://meta.linked.archi/uml/viewpoints#PackageDiagram){:target="_blank"} | C4 Components are logical modules inside a container. UML Components can be nested and have formal interface specifications. UML Package Diagrams show module organization with dependencies. |
| [**Code**](https://meta.linked.archi/c4/viewpoints#CodeDiagram){:target="_blank"} | [Class Diagram](https://meta.linked.archi/uml/viewpoints#ClassDiagram){:target="_blank"} | Nearly identical purpose. C4 explicitly says "use a UML Class Diagram or equivalent" for this level. Simon Brown recommends generating these from code rather than maintaining them manually. |
| [**Dynamic**](https://meta.linked.archi/c4/viewpoints#DynamicDiagram){:target="_blank"} | [Sequence Diagram](https://meta.linked.archi/uml/viewpoints#SequenceDiagram){:target="_blank"} or [Communication Diagram](https://meta.linked.archi/uml/viewpoints#CommunicationDiagram){:target="_blank"} | C4 Dynamic diagrams show numbered interactions between C4 elements (containers, components). UML Sequence Diagrams are far richer: lifelines, activation bars, combined fragments (alt, loop, opt, par), return messages, creation/destruction. |
| [**Deployment**](https://meta.linked.archi/c4/viewpoints#C4Deployment){:target="_blank"} | [Deployment Diagram](https://meta.linked.archi/uml/viewpoints#DeploymentDiagram){:target="_blank"} | C4 uses DeploymentNodes (nestable) with ContainerInstances. UML uses Nodes, Execution Environments, Artifacts, and Deployment Specifications. UML has richer semantics; C4 has deployment environments as a first-class concept. |
| [**System Landscape**](https://meta.linked.archi/c4/viewpoints#SystemLandscape){:target="_blank"} | No direct equivalent (closest: high-level Component Diagram or custom diagram) | C4 System Landscape shows all systems in the enterprise. UML has no standard diagram type for this — it's typically done as a custom Component Diagram or a non-standard "system context" diagram. |

### 2.2 UML diagrams with no C4 equivalent

| UML Diagram | What it models | C4 Gap |
|-------------|---------------|--------|
| [**Class Diagram**](https://meta.linked.archi/uml/viewpoints#ClassDiagram){:target="_blank"} (detailed) | Attributes, operations, visibility, inheritance hierarchies, abstract classes, interfaces, generics | C4's Code level is optional and rarely used. Most teams use their IDE or auto-generated class diagrams instead. |
| [**Sequence Diagram**](https://meta.linked.archi/uml/viewpoints#SequenceDiagram){:target="_blank"} (full) | Lifelines, activation bars, combined fragments (alt/loop/opt/par/break), synchronous vs asynchronous messages, return values, creation/destruction of objects | C4 Dynamic diagrams are simplified numbered sequences. No combined fragments, no activation bars, no formal message typing. |
| [**Activity Diagram**](https://meta.linked.archi/uml/viewpoints#ActivityDiagram){:target="_blank"} | Workflows with decision nodes, fork/join (concurrency), swim lanes, object flows, signals | C4 has no behavioural/process modelling. This is a fundamental gap — C4 models structure, not behaviour. |
| [**State Machine Diagram**](https://meta.linked.archi/uml/viewpoints#StateMachineDiagram){:target="_blank"} | States, transitions, guards, actions, composite states, history states | C4 has no state modelling. |
| [**Use Case Diagram**](https://meta.linked.archi/uml/viewpoints#UseCaseDiagram){:target="_blank"} | Actors, use cases, include/extend relationships, system boundaries | C4's System Context diagram shows users and systems but not use cases. |
| [**Object Diagram**](https://meta.linked.archi/uml/viewpoints#ObjectDiagram){:target="_blank"} | Instances and their relationships at a specific point in time | C4 has no instance-level modelling (except ContainerInstance in deployment). |
| [**Composite Structure Diagram**](https://meta.linked.archi/uml/viewpoints#CompositeStructureDiagram){:target="_blank"} | Internal structure with ports, connectors, and collaboration roles | C4 Component diagrams are simpler — no ports, no formal connectors. |
| [**Timing Diagram**](https://meta.linked.archi/uml/viewpoints#TimingDiagram){:target="_blank"} | State changes with precise timing constraints | No C4 equivalent. |
| [**Interaction Overview Diagram**](https://meta.linked.archi/uml/viewpoints#InteractionOverviewDiagram){:target="_blank"} | High-level flow of control between interaction fragments | No C4 equivalent. |
| [**Profile Diagram**](https://meta.linked.archi/uml/viewpoints#ProfileDiagram){:target="_blank"} | UML metamodel extensions | Not applicable — C4 has no formal metamodel to extend. |
| [**Package Diagram**](https://meta.linked.archi/uml/viewpoints#PackageDiagram){:target="_blank"} | Module organization and dependencies | C4 Component diagrams partially cover this, but without UML's package semantics (visibility, imports, merges). |

### 2.3 C4 concepts with no UML equivalent

| C4 Concept | Gap in UML |
|------------|-----------|
| **Hierarchical zoom** (Context → [Container](https://meta.linked.archi/c4/onto#Container){:target="_blank"} → [Component](https://meta.linked.archi/c4/onto#Component){:target="_blank"} → Code) | UML has no prescribed zoom hierarchy. You choose diagram types independently. The 4+1 View Model provides a framework, but it's not built into UML itself. |
| **Deployment Environment** | UML Deployment Diagrams don't have a first-class "environment" concept. You model separate diagrams or use stereotypes. |
| [**Container**](https://meta.linked.archi/c4/onto#Container){:target="_blank"} (as a deployable unit with technology annotation) | UML's Component is a logical unit. UML's Artifact is a deployable unit. Neither combines the two the way C4's Container does — a single concept that is both a logical grouping of functionality AND a deployable unit with a named technology. |
| [**System Landscape**](https://meta.linked.archi/c4/viewpoints#SystemLandscape){:target="_blank"} | UML has no standard enterprise-level system overview diagram. |
| **"Models as code" workflow** | UML was designed for GUI-based modelling tools. Structurizr DSL is designed for text editors and Git. PlantUML bridges this gap for UML, but it's a third-party tool, not part of the UML standard. |

---

## 3. Expressiveness Comparison

### 3.1 Structural modelling

| Concern | UML | C4 / Structurizr |
|---------|-----|-------------------|
| System-level overview | ⚠️ Custom Component Diagram | ✅ System Context diagram (purpose-built) |
| Deployable units and their technology | ⚠️ Component + Artifact + stereotypes | ✅ Container (single concept, technology annotation) |
| Internal modules of a service | ✅ Component Diagram (nested, with interfaces) | ✅ Component diagram (simpler, no formal interfaces) |
| Class/interface structure | ✅ Class Diagram (rich: attributes, operations, visibility, generics, inheritance) | ⚠️ Code diagram (optional, usually auto-generated) |
| Object instances at runtime | ✅ Object Diagram | ❌ |
| Internal structure with ports | ✅ Composite Structure Diagram | ❌ |
| Package/module organization | ✅ Package Diagram | ⚠️ Component diagram (partial) |
| Deployment to infrastructure | ✅ Deployment Diagram (Nodes, Execution Environments, Artifacts) | ✅ Deployment diagram (DeploymentNodes, ContainerInstances, Environments) |
| Enterprise system landscape | ❌ No standard diagram | ✅ System Landscape diagram |

### 3.2 Behavioural modelling

| Concern | UML | C4 / Structurizr |
|---------|-----|-------------------|
| Runtime message sequences | ✅ Sequence Diagram (lifelines, activation, combined fragments, return messages) | ⚠️ Dynamic diagram (numbered arrows, no combined fragments) |
| Workflows and processes | ✅ Activity Diagram (decision, fork/join, swim lanes) | ❌ |
| Object lifecycle states | ✅ State Machine Diagram | ❌ |
| Actor-system interactions | ✅ Use Case Diagram | ⚠️ System Context (shows users but not use cases) |
| Timing constraints | ✅ Timing Diagram | ❌ |
| Interaction flow overview | ✅ Interaction Overview Diagram | ❌ |

### 3.3 Summary

UML covers both structural and behavioural modelling across 14 diagram types. C4 covers structural modelling at 4 zoom levels plus simplified behavioural (Dynamic) and deployment views. The gap is entirely on the behavioural side — C4 has no equivalent for Activity, State Machine, Use Case, Timing, or Interaction Overview diagrams.

---

## 4. The Relationship: C4 Was Designed to Complement UML, Not Replace It

Simon Brown has been explicit about this. From the [C4 model FAQ](https://c4model.com/faq):

> "The C4 model was created during a time where teams, influenced by the agile movement, were less than enthusiastic about using the Unified Modelling Language (UML) to document software architecture. Despite this, the C4 model was inspired by UML and the 4+1 model for software architecture."

And from his [GOTO 2024 talk on misconceptions](https://www.workingsoftware.dev/misuses-and-mistakes-of-the-c4-model/):

> "C4 replaces UML" is listed as a misconception. "C4 was never designed to replace UML but rather to offer a more structured approach to boxes-and-arrows diagrams. UML and C4 can complement each other."

The design intent is clear: C4 replaces the ad-hoc "boxes and arrows" diagrams that teams draw on whiteboards and in draw.io. It does not replace UML's detailed behavioural and structural modelling capabilities.

---

## 5. Where UML Is Still Necessary (Even If You Use C4)

### 5.1 Detailed behavioural modelling

When you need to show:
- The exact sequence of messages in a complex interaction (authentication flow, payment processing, saga orchestration) → **UML Sequence Diagram**
- A business process or workflow with decision points and parallel paths → **UML Activity Diagram** (or BPMN, which is purpose-built for this)
- The lifecycle states of an entity (Order: Created → Confirmed → Shipped → Delivered → Cancelled) → **UML State Machine Diagram**

C4's Dynamic diagram is too simple for these. It shows numbered arrows between C4 elements but has no combined fragments (alt/loop/opt), no activation bars, no formal message typing, and no concurrency notation.

### 5.2 Detailed class/interface design

When you need to show:
- Inheritance hierarchies, abstract classes, interfaces
- Attributes with types and visibility
- Operations with signatures
- Design patterns (Strategy, Observer, Factory) at the code level

C4's Code level is explicitly optional and Simon Brown recommends auto-generating it from code rather than maintaining it manually. UML Class Diagrams remain the standard for this level of detail.

### 5.3 Formal interface specifications

UML Components have provided and required interfaces (the "lollipop and socket" notation), ports, and connectors. These formally specify what a component offers and what it needs. C4 Components have a name, a description, and labelled relationships — no formal interface specification.

When you need to define API contracts at the architectural level (not just label them on arrows), UML's interface notation is more precise.

---

## 6. Where C4 Is Better Than UML

### 6.1 The "what is this system?" question

UML has no standard diagram for answering "what is this system, who uses it, and what does it depend on?" You can approximate it with a Use Case Diagram (but that shows use cases, not system dependencies) or a high-level Component Diagram (but that's not its intended purpose).

C4's System Context diagram is purpose-built for this. It's the single most useful architecture diagram for onboarding, stakeholder alignment, and design reviews.

### 6.2 The "what runs where?" question with technology context

UML's Component Diagram models logical components. UML's Deployment Diagram models physical deployment. The two are separate — you need to cross-reference them to understand "this Spring Boot API runs on this Kubernetes pod."

C4's Container concept combines both: it's a deployable unit with a named technology ("Orders API — Spring Boot, REST"). The Container diagram shows both the logical structure and the technology choices in a single view. The Deployment diagram then maps these containers to infrastructure.

### 6.3 Progressive zoom as a communication framework

UML's 14 diagram types are independent — there's no prescribed order or hierarchy. A team can create a Sequence Diagram without a Component Diagram, or a Deployment Diagram without a Class Diagram. This flexibility is powerful but provides no guidance on "where to start" or "what level of detail is appropriate for this audience."

C4's four levels are a communication framework: start with Context (for everyone), zoom to Container (for technical staff), zoom to Component (for developers), zoom to Code (only if needed). Each level has a defined audience and a defined level of detail. This progressive disclosure is C4's core innovation — it's not a notation, it's a communication strategy.

### 6.4 "Models as code" with Structurizr

UML was designed for GUI-based modelling tools (Rational Rose, Enterprise Architect, MagicDraw). While PlantUML and Mermaid provide text-based UML rendering, they are third-party tools that support a subset of UML.

Structurizr DSL is purpose-built for text-based architecture modelling:
- A single model generates multiple views (you don't duplicate elements across diagrams)
- The DSL is version-controlled in Git
- Changes are reviewed in pull requests
- CI/CD pipelines can validate models and generate diagrams
- Exports to PlantUML, Mermaid, DOT, SVG, PNG

This "model once, view many" approach is architecturally sound and practically superior to maintaining separate UML diagrams that can drift out of sync.

### 6.5 Learning curve and adoption

UML: 14 diagram types, hundreds of notation elements, stereotypes, tagged values, OCL constraints. The specification is ~796 pages. Effective use requires training (days to weeks).

C4: 4 diagram types, ~5 element types, labelled arrows. The entire model can be explained in 30 minutes. A developer can create useful C4 diagrams after a 2-hour workshop.

---

## 7. Using C4 and UML Together — The Practical Approach

### 7.1 C4 for architecture, UML for design

| Level | Tool | Diagram |
|-------|------|---------|
| Enterprise landscape | C4 | [System Landscape](https://meta.linked.archi/c4/viewpoints#SystemLandscape){:target="_blank"} |
| System scope and context | C4 | [System Context](https://meta.linked.archi/c4/viewpoints#SystemContext){:target="_blank"} |
| System internals (deployable units) | C4 | [Container](https://meta.linked.archi/c4/viewpoints#ContainerDiagram){:target="_blank"} |
| Container internals (modules) | C4 | [Component](https://meta.linked.archi/c4/viewpoints#ComponentDiagram){:target="_blank"} |
| Runtime scenarios | UML | [Sequence Diagram](https://meta.linked.archi/uml/viewpoints#SequenceDiagram){:target="_blank"} (for complex flows) or C4 Dynamic (for simple flows) |
| Workflows and processes | UML | [Activity Diagram](https://meta.linked.archi/uml/viewpoints#ActivityDiagram){:target="_blank"} (or BPMN) |
| Entity lifecycles | UML | [State Machine Diagram](https://meta.linked.archi/uml/viewpoints#StateMachineDiagram){:target="_blank"} |
| Class/interface design | UML | [Class Diagram](https://meta.linked.archi/uml/viewpoints#ClassDiagram){:target="_blank"} (or auto-generated) |
| Deployment topology | C4 | [Deployment diagram](https://meta.linked.archi/c4/viewpoints#C4Deployment){:target="_blank"} (per environment) |

### 7.2 Structurizr exports to PlantUML

Structurizr can export all C4 views to PlantUML format, including [C4-PlantUML](https://github.com/plantuml-stdlib/C4-PlantUML) notation. This means you can:

1. Define your architecture model in Structurizr DSL
2. Export C4 diagrams as PlantUML
3. Add UML Sequence Diagrams, Class Diagrams, and Activity Diagrams as separate PlantUML files in the same repository
4. Render everything with the same PlantUML toolchain

This gives you a unified "diagrams as code" workflow where C4 and UML coexist in the same Git repository, rendered by the same tool.

### 7.3 Naming convention as the bridge

The key integration point is consistent naming. A C4 Container named "Orders API" should appear as the same named participant in UML Sequence Diagrams and as the same named component in UML Component Diagrams. No formal linking mechanism is needed — just discipline.

---

## 8. Decision Framework

```mermaid
flowchart TD
    Q["What are you modeling?"]

    Q --> SS["System scope and dependencies"] --> C4SC["C4 System Context"]
    Q --> DU["Deployable units and technology"] --> C4Con["C4 Container"]
    Q --> IM["Internal modules of a service"] --> C4Comp["C4 Component"]
    Q --> DI["Deployment to infrastructure"] --> C4Dep["C4 Deployment"]
    Q --> ESL["Enterprise system landscape"] --> C4SL["C4 System Landscape"]

    Q --> CRI["Complex runtime interaction<br/>(auth flow, saga, payment)"] --> UMLSD["UML Sequence Diagram"]
    Q --> SRI["Simple runtime interaction"] --> C4Dyn["C4 Dynamic Diagram"]
    Q --> WF["Workflow or business process"] --> UMLAD["UML Activity Diagram / BPMN"]
    Q --> ELS["Entity lifecycle states"] --> UMLSM["UML State Machine Diagram"]
    Q --> CID["Class/interface design"] --> UMLCD["UML Class Diagram"]
    Q --> AUC["Actor-system use cases"] --> UMLUCD["UML Use Case Diagram"]
    Q --> FIC["Formal interface contracts"] --> UMLComp["UML Component Diagram (with ports)"]
```

---

## 9. Summary

| Dimension | UML | C4 / Structurizr |
|-----------|-----|-------------------|
| **Diagram types** | 14 (7 structural + 7 behavioural) | 7 (4 core + 3 supplementary) |
| **Element vocabulary** | Hundreds (classes, interfaces, actors, nodes, artifacts, states, activities, ...) | ~5 (Person, Software System, Container, Component, DeploymentNode) |
| **Relationship vocabulary** | Dozens (association, dependency, generalization, realization, composition, aggregation, include, extend, message, transition, ...) | 1 (labelled arrow) |
| **Structural modelling** | Comprehensive | Focused on 4 zoom levels |
| **Behavioural modelling** | Comprehensive (sequence, activity, state, use case, timing) | Minimal (Dynamic diagram only) |
| **Deployment modelling** | Rich (Nodes, Execution Environments, Artifacts) | Practical (DeploymentNodes, ContainerInstances, Environments) |
| **Specification size** | ~796 pages | ~10 pages |
| **Learning curve** | Days to weeks | Hours |
| **Standardization** | OMG standard (ISO/IEC 19505) | Community practice |
| **Primary tooling** | GUI-based (Enterprise Architect, MagicDraw, StarUML) + PlantUML | Text-based (Structurizr DSL) + exports to PlantUML/Mermaid |
| **"As code" support** | Via PlantUML/Mermaid (third-party, subset) | Native (Structurizr DSL) |
| **Model-to-view** | Typically 1:1 (one diagram = one model fragment) | 1:many (one model → multiple views) |
| **Audience** | Architects, developers, analysts | Architects, developers, non-technical stakeholders |
| **Designed for** | Comprehensive software modelling (design through implementation) | Architecture communication (structure at multiple zoom levels) |

C4 is not a replacement for UML. It's a replacement for the ad-hoc boxes-and-arrows diagrams that most teams actually draw. For structural architecture communication, C4 is simpler, more consistent, and more adoptable. For detailed behavioural modelling, class design, and formal interface specification, UML remains the standard. The best practice is to use both: C4 for the architecture views that everyone needs to understand, and UML for the detailed design views that developers need to implement.

---

## References

### Official Sources
- [C4 Model](https://c4model.com) — Simon Brown
- [C4 Model — FAQ](https://c4model.com/faq) — Including the relationship to UML
- [C4 Model — History](https://c4model.com/history) — Why C4 was created
- [Structurizr](https://structurizr.com) — Models as code
- [Structurizr — PlantUML Export](https://docs.structurizr.com/export/plantuml) — Exporting to PlantUML
- [Structurizr — C4-PlantUML Export](https://docs.structurizr.com/export/c4plantuml) — Exporting to C4-PlantUML notation
- [C4-PlantUML on GitHub](https://github.com/plantuml-stdlib/C4-PlantUML) — PlantUML library for C4 diagrams (6.9k stars)
- [UML 2.5.1 Specification](https://www.omg.org/spec/UML/2.5.1/) — OMG

### Comparison Articles
- [C4 Model vs UML — IcePanel](https://icepanel.io/blog/2024-07-29-comparison-c4-model-vs-uml) — Side-by-side comparison
- [C4 Model vs UML: Which Should Your Team Actually Use?](https://revision.app/blog/c4-model-vs-uml) — Practical decision guide
- [C4 vs UML: Which Architecture Diagram Is Best?](https://cloudairy.com/blog/c4-vs-uml) — Detailed comparison with examples
- [Diagramming Software Architecture: C4 vs UML](https://coding-cloud.com/software-engineering-resources/diagrams-c4-uml) — Coding Cloud
- [Integrating C4 and UML Diagrams](https://www.archimetric.com/integrating-c4-and-uml-diagrams-a-synergistic-approach-to-software-architecture-with-visual-paradigm/) — Archimetric on using both together
- [UML vs Other Standards: C4, ArchiMate, and BPMN](https://www.cybermedian.com/uml-vs-other-standards-c4-archimate-and-bpmn/) — Broader comparison
- [Visualizing IT Architecture in Three Languages: UML, C4 and ArchiMate](https://jaccomeijer.nl/blog/uml-c4-archimate/) — Jacco Meijer
- [Why Choose C4 Over Traditional Diagrams](https://skills.visual-paradigm.com/docs/from-zero-to-c4-beginner-modeling-blueprint/foundations-of-c4-modeling/c4-model-advantages/) — Visual Paradigm
- [Misuses and Mistakes of the C4 Model](https://www.workingsoftware.dev/misuses-and-mistakes-of-the-c4-model/) — Including "C4 replaces UML" as a misconception

### History and Context
- [The 4+1 View Model of Software Architecture — Philippe Kruchten (1995)](https://www.researchgate.net/publication/220018231_The_41_View_Model_of_Architecture) — The model that inspired C4
- [A Brief C4 Model History](https://www.cybermedian.com/docs/mastering-c4-model/module-1-foundations-of-the-c4-model/a-brief-c4-model-history/) — Cybermedian
- [Documenting Software Architecture — Herbert Graca](https://herbertograca.com/2019/08/12/documenting-software-architecture/) — UML, 4+1, C4, and alternatives

### Linked.Archi — This Repository
- [C4 Ontology](https://meta.linked.archi/c4/onto) — Linked.Archi C4 metamodel definition
- [BPMN Ontology](https://meta.linked.archi/bpmn/onto) — Linked.Archi BPMN metamodel (for behavioural modelling)
- [C4/Structurizr and ArchiMate](c4-structurizr-and-archimate.md) — The broader comparison
- [Diagramming Approach Meets Modelling Language](c4-vs-archimate-two-positions.md) — Steel-man arguments including UML's role

