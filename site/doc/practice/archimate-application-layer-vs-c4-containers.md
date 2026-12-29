---
title: "Modelling Application Internals — ArchiMate Application Layer vs C4 Containers"
description: "Detailed guideline on what to model in ArchiMate's Application layer (Services, Interfaces, Functions, Data Objects, Events) versus C4 Containers and Components. Explains why ArchiMate's cross-layer traceability to Business and Strategy layers is the real differentiator, with practical patterns and a decision matrix."
author: "Linked.Archi"
date: 2023-02-14
tags: [archimate, c4, application-layer, modeling-guideline, traceability]
mainEntity: "https://meta.linked.archi/archimate3/onto#"
about:
  - "https://meta.linked.archi/archimate3/onto#"
  - "https://meta.linked.archi/c4/onto#"
  - "https://c4model.com/"
---

> **Part of a trilogy.** This is article 3 of 3 — the tactical "how." Previous: [Diagramming Approach Meets Modelling Language](c4-vs-archimate-two-positions.md) (philosophical "why") → [Practitioner's Guide](c4-structurizr-and-archimate.md) (strategic "what/when"). See [reading guide](c4-and-archimate-reading-guide.md).

# Guideline: Modelling Application Internals — ArchiMate Application Layer vs C4 Containers

!!! info "Before you start"
    This is the tactical end of a three-article trilogy on combining C4 and ArchiMate. If the framing of "Application Layer vs Containers" feels like it presupposes context, see the reading guide for orientation.
    
    C4 and ArchiMate aren't really the same kind of thing — C4 is a diagramming approach with a small set of abstractions; ArchiMate is a formal modelling language spanning the full enterprise. The framing matters for what follows. See [C4 and ArchiMate — Reading Guide](c4-and-archimate-reading-guide.md) for the full context, or read on if you already know.



## Context

A common oversimplification when combining ArchiMate and C4 is to say "use ArchiMate only at the Application Component level and leave everything below that to C4." This misses the point. ArchiMate's Application layer provides nine distinct element types, each with precise semantics and — crucially — formal relationship types that connect them to the Business, Strategy, Motivation, and Technology layers. That cross-layer traceability is something C4 simply cannot provide.

This guideline clarifies what to model where, and why ArchiMate's Application layer elements are not "container internals" but first-class architectural concepts that serve a different purpose than C4's zoom levels.

---

## 1. What ArchiMate's Application Layer Actually Provides

The Application layer in ArchiMate 3.2 defines nine element types organized by aspect:

| Aspect | Element | Purpose |
|--------|---------|---------|
| [Active Structure](https://meta.linked.archi/archimate3/tax#ActiveStructureAspect){:target="_blank"} | [**Application Component**](https://meta.linked.archi/archimate3/onto#ApplicationComponent){:target="_blank"} | A modular, deployable, and replaceable part of a software system that encapsulates behaviour and data |
| [Active Structure](https://meta.linked.archi/archimate3/tax#ActiveStructureAspect){:target="_blank"} | [**Application Collaboration**](https://meta.linked.archi/archimate3/onto#ApplicationCollaboration){:target="_blank"} | A temporary configuration of two or more components working together |
| [Active Structure](https://meta.linked.archi/archimate3/tax#ActiveStructureAspect){:target="_blank"} | [**Application Interface**](https://meta.linked.archi/archimate3/onto#ApplicationInterface){:target="_blank"} | A point of access where an application service is made available to a user, another component, or another system |
| [Behavior](https://meta.linked.archi/archimate3/tax#BehaviorAspect){:target="_blank"} | [**Application Function**](https://meta.linked.archi/archimate3/onto#ApplicationFunction){:target="_blank"} | Automated behaviour performed by a component |
| [Behavior](https://meta.linked.archi/archimate3/tax#BehaviorAspect){:target="_blank"} | [**Application Process**](https://meta.linked.archi/archimate3/onto#ApplicationProcess){:target="_blank"} | A sequence of application behaviours that achieves a specific result |
| [Behavior](https://meta.linked.archi/archimate3/tax#BehaviorAspect){:target="_blank"} | [**Application Interaction**](https://meta.linked.archi/archimate3/onto#ApplicationInteraction){:target="_blank"} | A unit of behaviour jointly performed by two or more collaborating components |
| [Behavior](https://meta.linked.archi/archimate3/tax#BehaviorAspect){:target="_blank"} | [**Application Event**](https://meta.linked.archi/archimate3/onto#ApplicationEvent){:target="_blank"} | An application state change |
| [Behavior](https://meta.linked.archi/archimate3/tax#BehaviorAspect){:target="_blank"} | [**Application Service**](https://meta.linked.archi/archimate3/onto#ApplicationService){:target="_blank"} | An explicitly defined exposed behaviour — the externally visible unit of functionality |
| [Passive Structure](https://meta.linked.archi/archimate3/tax#PassiveStructureAspect){:target="_blank"} | [**Data Object**](https://meta.linked.archi/archimate3/onto#DataObject){:target="_blank"} | Data structured for automated processing |

These are not implementation details. They are **architectural concepts** that answer questions like:

- What services does this application expose? (Application Service)
- What data does it own or access? (Data Object)
- What behaviour does it perform internally? (Application Function, Application Process)
- How do consumers interact with it? (Application Interface)
- What events does it produce or consume? (Application Event)

### The cross-layer power

The real value is in the relationships these elements form with other layers:

```mermaid
flowchart LR
    subgraph Strategy
        Cap[Capability]
    end
    subgraph Business
        BS[Business Service]
        BP[Business Process]
        BO[Business Object]
        BA[Business Actor]
    end
    subgraph Application
        AS[Application Service]
        AF[Application Function]
        AI[Application Interface]
    end

    AS -->|realizes| BS
    BS -->|realizes| Cap
    AS -->|serves| BP
    AF -->|accesses| BO
    AI -->|serves| BA

    classDef strategy fill:#F5E6CE,stroke:#C69C6D,color:#000
    classDef business fill:#FFFFB5,stroke:#C6C600,color:#000
    classDef application fill:#B5D5FF,stroke:#4A90D9,color:#000

    class Cap strategy
    class BS,BP,BO,BA business
    class AS,AF,AI application
```

These links are what enable:
- **Business-IT alignment** — "Which application services realize which business services?"
- **Impact analysis** — "If we change this application function, which business processes are affected?"
- **Capability mapping** — "Which capabilities are supported by which application services?"
- **Data governance** — "Which application functions access which business objects?"
- **Motivation traceability** — "Which requirements are realized by which application services?"

C4 has no vocabulary for any of this. A C4 Container is a deployment unit. It doesn't distinguish between the service it exposes, the function it performs, the data it owns, and the interface through which consumers access it.

---

## 2. What C4 Containers and Components Actually Provide

C4 operates at a different level of concern:

| C4 Concept | What it answers |
|------------|----------------|
| [Container](https://meta.linked.archi/c4/onto#Container){:target="_blank"} | "What are the deployable/runnable units?" — APIs, web apps, databases, message brokers, workers |
| [Component](https://meta.linked.archi/c4/onto#Component){:target="_blank"} | "What are the major structural building blocks inside a container?" — modules, packages, logical groupings |
| Relationship labels | "How do they communicate?" — REST, gRPC, AMQP, SQL, with protocol and technology details |

C4's strength is in the **deployment and technology dimension**: what runs where, what talks to what, using which protocol. It's technology-specific, maps directly to code repositories and deployment pipelines, and speaks the language of technical teams.

C4 does NOT answer:
- What business services does this system realize?
- What capabilities does it support?
- What business processes depend on it?
- What requirements drove its design?
- What data objects does it govern?

---

## 3. The Guideline: Model by Concern, Not by Granularity

The distinction is not "coarse-grained = ArchiMate, fine-grained = C4." The distinction is **what question you're answering**.

### Model in ArchiMate when the concern is...

| Concern | ArchiMate Elements | Why |
|---------|-------------------|-----|
| What services does this application expose to the business? | [Application Service](https://meta.linked.archi/archimate3/onto#ApplicationService){:target="_blank"}, [Application Interface](https://meta.linked.archi/archimate3/onto#ApplicationInterface){:target="_blank"} | These link via `realizes` to Business Services and via `serves` to Business Processes |
| What data does this application own or process? | [Data Object](https://meta.linked.archi/archimate3/onto#DataObject){:target="_blank"} | Links via `accesses` to Application Functions and via `realizes` to Business Objects |
| What behaviour does this application perform? | [Application Function](https://meta.linked.archi/archimate3/onto#ApplicationFunction){:target="_blank"}, [Application Process](https://meta.linked.archi/archimate3/onto#ApplicationProcess){:target="_blank"} | Links via `realizes` to Application Services and via `serves` to Business Processes |
| How do applications collaborate? | [Application Collaboration](https://meta.linked.archi/archimate3/onto#ApplicationCollaboration){:target="_blank"}, [Application Interaction](https://meta.linked.archi/archimate3/onto#ApplicationInteraction){:target="_blank"} | Models joint behaviour across components |
| What events trigger or are produced by this application? | [Application Event](https://meta.linked.archi/archimate3/onto#ApplicationEvent){:target="_blank"} | Links to Application Processes via `triggers` |
| What capabilities does this application support? | [Application Service](https://meta.linked.archi/archimate3/onto#ApplicationService){:target="_blank"} → ([realizes](https://meta.linked.archi/archimate3/onto#realizes){:target="_blank"}) → [Business Service](https://meta.linked.archi/archimate3/onto#BusinessService){:target="_blank"} → ([realizes](https://meta.linked.archi/archimate3/onto#realizes){:target="_blank"}) → [Capability](https://meta.linked.archi/archimate3/onto#Capability){:target="_blank"} | Full traceability chain |
| What requirements does this application satisfy? | [Application Service](https://meta.linked.archi/archimate3/onto#ApplicationService){:target="_blank"} → ([realizes](https://meta.linked.archi/archimate3/onto#realizes){:target="_blank"}) → [Requirement](https://meta.linked.archi/archimate3/onto#Requirement){:target="_blank"} | Motivation layer traceability |

### Model in C4 when the concern is...

| Concern | C4 Elements | Why |
|---------|------------|-----|
| What are the deployable units inside this system? | [Containers](https://meta.linked.archi/c4/onto#Container){:target="_blank"} | Maps to repos, build pipelines, deployment targets |
| What technology does each unit use? | Container technology annotations | "Spring Boot API", "React SPA", "PostgreSQL" |
| How do units communicate at the protocol level? | Relationship labels | "REST/JSON over HTTPS", "gRPC", "AMQP events" |
| What are the major modules inside a container? | [Components](https://meta.linked.archi/c4/onto#Component){:target="_blank"} | Maps to packages, modules, bounded contexts in code |
| How is this deployed to infrastructure? | [Deployment diagrams](https://meta.linked.archi/c4/viewpoints#C4Deployment){:target="_blank"} | Maps containers to nodes, clusters, cloud services |

### The overlap zone — and how to handle it

The overlap is specifically at the level of **"what applications/services exist."** Both ArchiMate's Application Component and C4's Software System / Container answer this question, but from different angles:

| Dimension | ArchiMate Application Component | C4 Container |
|-----------|--------------------------------|--------------|
| Identity | Architectural identity — what it IS in the enterprise landscape | Deployment identity — what RUNS and where |
| Relationships | Formal typed relationships to business, strategy, technology | Labelled arrows with protocol details |
| Granularity | Can be coarse (a system) or fine (a module) via nesting | Always a deployable unit |
| Audience | Enterprise architects, business stakeholders, governance, audit/compliance, security reviewers | Software/solution architects, technical architects, development teams, team leads, ops, security reviewers |

**Rule: Model the same application in both, but model different things about it.**

```mermaid
flowchart TD
    OM[Order Management<br/><i>Application Component</i>]
    OPS[Order Placement Service<br/><i>Application Service</i>]
    OQI[Order Query Interface<br/><i>Application Interface</i>]
    OV[Order Validation<br/><i>Application Function</i>]
    OE[Order Confirmed<br/><i>Application Event</i>]
    OD[Order<br/><i>Data Object</i>]

    BServ[Order Placement<br/><i>Business Service</i>]
    BCap[Order Fulfillment<br/><i>Capability</i>]
    BRole[Customer Service Agent<br/><i>Business Role</i>]
    BObj[Order<br/><i>Business Object</i>]
    BProc[Fulfillment Process<br/><i>Business Process</i>]

    OM -->|exposes| OPS
    OM -->|exposes| OQI
    OM -->|performs| OV
    OM -->|produces| OE
    OPS -->|realizes| BServ
    BServ -->|realizes| BCap
    OQI -->|serves| BRole
    OV -->|accesses| OD
    OD -->|realizes| BObj
    OE -->|triggers| BProc

    classDef strategy fill:#F5E6CE,stroke:#C69C6D,color:#000
    classDef business fill:#FFFFB5,stroke:#C6C600,color:#000
    classDef application fill:#B5D5FF,stroke:#4A90D9,color:#000

    class BCap strategy
    class BServ,BRole,BObj,BProc business
    class OM,OPS,OQI,OV,OE,OD application
```

```mermaid
C4Container
    title Order Management — C4 Container Diagram (what it looks like to technical teams)

    Container(api, "Orders API", "Spring Boot, REST")
    Container(worker, "Orders Worker", "Spring Boot, AMQP consumer")
    Container(db, "Orders DB", "PostgreSQL")
    Container(bus, "Orders Event Bus", "RabbitMQ")

    Rel(api, db, "SQL")
    Rel(api, bus, "publishes events", "AMQP")
    Rel(bus, worker, "delivers to")
```

Both models describe the same system. Neither is redundant. They answer fundamentally different questions for different audiences.

---

## 4. Practical Patterns

### Pattern 1: ArchiMate Application Service ↔ C4 Container API

An ArchiMate `Application Service` represents the externally visible behaviour. A C4 `Container` tagged as an API represents the deployable unit that implements it.

```mermaid
flowchart LR
    OPS[Order Placement Service<br/><i>Application Service</i>]
    OM[Order Management<br/><i>Application Component</i>]
    OPS -->|realized by| OM

    classDef application fill:#B5D5FF,stroke:#4A90D9,color:#000
    class OPS,OM application
```

C4 equivalent:

```mermaid
C4Container
    Container(api, "Orders API", "Spring Boot REST API", "Exposes POST /orders, GET /orders/{id}")
```

**Naming convention:** Use the same base name. The ArchiMate service is "Order Placement Service." The C4 container is "Orders API." A naming mapping document or tag links them.

### Pattern 2: ArchiMate Data Object ↔ C4 Container (data store)

An ArchiMate `Data Object` represents the logical data concept. A C4 `Container` of type database represents where it's physically stored.

```mermaid
flowchart LR
    OD[Order<br/><i>Data Object</i>]
    OV[Order Validation<br/><i>Application Function</i>]
    BO[Order<br/><i>Business Object</i>]
    OV -->|accesses| OD
    OD -->|realizes| BO

    classDef business fill:#FFFFB5,stroke:#C6C600,color:#000
    classDef application fill:#B5D5FF,stroke:#4A90D9,color:#000

    class BO business
    class OD,OV application
```

C4 equivalent:

```mermaid
C4Container
    ContainerDb(db, "Orders DB", "PostgreSQL", "Stores order records, order line items, order status history")
```

**Don't duplicate:** ArchiMate models the logical data and its business meaning. C4 models the physical storage and its technology. Both are needed; neither replaces the other.

### Pattern 3: ArchiMate Application Event ↔ C4 relationship label

ArchiMate models events as first-class elements that trigger processes. C4 captures the same information as relationship labels on message broker containers.

```mermaid
flowchart LR
    OE[Order Confirmed<br/><i>Application Event</i>]
    FI[Fulfillment Initiation<br/><i>Application Process</i>]
    OE -->|triggers| FI

    classDef application fill:#B5D5FF,stroke:#4A90D9,color:#000
    class OE,FI application
```

C4 equivalent:

```mermaid
C4Container
    Container(api, "Orders API", "Spring Boot", "Publishes events")
    Container(bus, "Orders Event Bus", "RabbitMQ", "Message broker")
    Container(worker, "Fulfillment Worker", "Spring Boot", "Processes fulfillment")

    Rel(api, bus, "publishes OrderConfirmed", "AMQP")
    Rel(bus, worker, "delivers to")
```

### Pattern 4: ArchiMate for cross-application, C4 for intra-application

When modelling how multiple applications interact at the business level, use ArchiMate:

```mermaid
flowchart LR
    OM[Order Management<br/><i>Application Component</i>]
    FS[Fulfillment System<br/><i>Application Component</i>]
    BS[Billing System<br/><i>Application Component</i>]
    CM[Customer Master<br/><i>Data Object</i>]
    OPS[Order Placement Service<br/><i>Application Service</i>]
    BServ[Order Placement<br/><i>Business Service</i>]

    OM -->|serves| FS
    OM -->|serves| BS
    OM -->|accesses| CM
    OPS -->|realizes| BServ

    classDef business fill:#FFFFB5,stroke:#C6C600,color:#000
    classDef application fill:#B5D5FF,stroke:#4A90D9,color:#000

    class BServ business
    class OM,FS,BS,CM,OPS application
```

When modelling what's inside Order Management, use C4:

```mermaid
C4Container
    title Order Management — Container Diagram

    Container(api, "Orders API", "Spring Boot", "REST API")
    Container(worker, "Orders Worker", "Spring Boot", "AMQP consumer")
    Container(db, "Orders DB", "PostgreSQL", "Order storage")
    Container(bus, "Event Bus", "RabbitMQ", "Async messaging")
    System_Ext(fulfillment, "Fulfillment API", "External")
    System_Ext(billing, "Billing Service", "External")

    Rel(api, fulfillment, "REST")
    Rel(api, billing, "gRPC")
    Rel(api, db, "SQL")
    Rel(worker, bus, "AMQP")
```

---

## 5. What NOT to Do

### Don't model C4 containers as ArchiMate Application Components

If "Orders API", "Orders Worker", "Orders DB", and "Orders Event Bus" are all containers inside the Order Management system, don't create four ArchiMate Application Components for them. In ArchiMate, "Order Management" is the Application Component. The containers are deployment concerns, not architectural concepts at the enterprise level.

**Exception:** If a container has its own lifecycle, its own team, its own business service exposure, and its own governance — then it IS an Application Component in ArchiMate terms. A microservice that independently serves a business capability is both a C4 Container and an ArchiMate Application Component.

### Don't model ArchiMate Application Services as C4 Components

An Application Service is a business-facing concept — "the ability to place an order." A C4 Component is a code-level structural element — "the OrderController class." They operate at different levels of abstraction. Don't try to force one into the other's model.

### Don't skip ArchiMate's behavioural elements

The most common mistake is modelling only Application Components in ArchiMate and skipping Application Services, Application Functions, Application Processes, and Data Objects. This strips away the very elements that create cross-layer traceability. Without Application Services, you can't link to Business Services. Without Data Objects, you can't link to Business Objects. Without Application Functions, you can't show what accesses what.

### Don't duplicate technology details in ArchiMate

ArchiMate's Application layer is deliberately technology-neutral. "Order Placement Service" doesn't say REST or gRPC — that's a Technology layer concern (or a C4 relationship label concern). Don't annotate ArchiMate Application Services with protocol details. Keep the layers clean.

---

## 6. Decision Matrix: Where to Model What

| What you're modelling | ArchiMate | C4 | Notes |
|---------------------|-----------|-----|-------|
| Application exists in the landscape | ✅ [Application Component](https://meta.linked.archi/archimate3/onto#ApplicationComponent){:target="_blank"} | ✅ [Software System](https://meta.linked.archi/c4/onto#SoftwareSystem){:target="_blank"} | Same system, both models |
| Application exposes a service to the business | ✅ [Application Service](https://meta.linked.archi/archimate3/onto#ApplicationService){:target="_blank"} | ❌ | C4 has no equivalent concept |
| Application has an API consumers call | ✅ [Application Interface](https://meta.linked.archi/archimate3/onto#ApplicationInterface){:target="_blank"} | ⚠️ [Container](https://meta.linked.archi/c4/onto#Container){:target="_blank"} or relationship label | C4 can approximate but lacks formal semantics |
| Application performs internal behaviour | ✅ [Application Function](https://meta.linked.archi/archimate3/onto#ApplicationFunction){:target="_blank"} / [Process](https://meta.linked.archi/archimate3/onto#Process){:target="_blank"} | ⚠️ [Component](https://meta.linked.archi/c4/onto#Component){:target="_blank"} (loosely) | ArchiMate links to business; C4 links to code |
| Application owns/accesses data | ✅ [Data Object](https://meta.linked.archi/archimate3/onto#DataObject){:target="_blank"} | ✅ [Container](https://meta.linked.archi/c4/onto#Container){:target="_blank"} (database) | ArchiMate = logical; C4 = physical |
| Application produces/consumes events | ✅ [Application Event](https://meta.linked.archi/archimate3/onto#ApplicationEvent){:target="_blank"} | ⚠️ Relationship label | ArchiMate = first-class; C4 = annotation |
| Application is deployed as containers | ❌ | ✅ [Containers](https://meta.linked.archi/c4/onto#Container){:target="_blank"} | Deployment is C4's strength |
| Application uses specific technology | ⚠️ Technology layer | ✅ Container annotations | ArchiMate separates layers; C4 embeds tech |
| Application realizes a business service | ✅ Realization relationship | ❌ | C4 has no business layer |
| Application supports a capability | ✅ Via realization chain | ❌ | C4 has no strategy layer |
| Application satisfies a requirement | ✅ Realization to Requirement | ❌ | C4 has no motivation layer |
| Internal modules/packages of a container | ❌ | ✅ [Components](https://meta.linked.archi/c4/onto#Component){:target="_blank"} | Below ArchiMate's concern |
| Protocol and technology of communication | ❌ | ✅ Relationship labels | C4's strength |
| Deployment to infrastructure nodes | ⚠️ Technology layer | ✅ Deployment diagrams | Both can; C4 is more accessible for technical teams |

✅ = primary/authoritative, ⚠️ = possible but not primary, ❌ = not in scope

---

## 7. Summary

ArchiMate's Application layer is not just "Application Component." It's a rich vocabulary of nine element types that model what an application **means to the enterprise** — what services it exposes, what data it governs, what behaviour it performs, and how all of that connects to business processes, capabilities, goals, and requirements.

C4 models what an application **looks like to technical teams** — what runs where, using what technology, communicating how.

The two are complementary, not competing. The guideline is:

> **Model the architectural semantics (services, data, behaviour, events) in ArchiMate. Model the deployment structure (containers, components, protocols) in C4. Connect them through consistent naming of the application/system they both describe.**

---

## 8. How This Looks in Linked.Archi

The patterns above become concrete when both models live in the same knowledge graph. Here's the Order Management example expressed as Linked.Archi Turtle — ArchiMate semantics and C4 structure, side by side in RDF.

### ArchiMate model (what it means to the enterprise)

```turtle
PREFIX am:   <https://meta.linked.archi/archimate3/onto#>
PREFIX skos: <http://www.w3.org/2004/02/skos/core#>

:OrderManagement a am:ApplicationComponent ;
    skos:prefLabel "Order Management"@en .

:OrderPlacementService a am:ApplicationService ;
    skos:prefLabel "Order Placement Service"@en ;
    am:realizedBy :OrderManagement .

:OrderPlacement a am:BusinessService ;
    skos:prefLabel "Order Placement"@en ;
    am:realizedBy :OrderPlacementService .

:OrderFulfillment a am:Capability ;
    skos:prefLabel "Order Fulfillment"@en ;
    am:realizedBy :OrderPlacement .

:OrderValidation a am:ApplicationFunction ;
    skos:prefLabel "Order Validation"@en ;
    am:assignedTo :OrderManagement .

:OrderDataObject a am:DataObject ;
    skos:prefLabel "Order"@en ;
    am:accessedBy :OrderValidation .

:OrderConfirmed a am:ApplicationEvent ;
    skos:prefLabel "Order Confirmed"@en ;
    am:triggers :FulfillmentInitiation .

:FulfillmentInitiation a am:ApplicationProcess ;
    skos:prefLabel "Fulfillment Initiation"@en .
```

### C4 model (what it looks like to technical teams)

```turtle
PREFIX c4:   <https://meta.linked.archi/c4/onto#>
PREFIX arch: <https://meta.linked.archi/core#>
PREFIX skos: <http://www.w3.org/2004/02/skos/core#>

:OrderManagementSystem a c4:SoftwareSystem ;
    skos:prefLabel "Order Management"@en ;
    c4:hasContainer :OrdersAPI , :OrdersDB , :OrdersWorker , :OrdersEventBus .

:OrdersAPI a c4:Container ;
    skos:prefLabel "Orders API"@en ;
    c4:technology "Spring Boot" .

# A database is a kind of container with a class of its own (drawn as a cylinder).
:OrdersDB a c4:Database ;
    skos:prefLabel "Orders DB"@en ;
    c4:technology "PostgreSQL" .

:OrdersWorker a c4:Container ;
    skos:prefLabel "Orders Worker"@en ;
    c4:technology "Spring Boot" .

:OrdersEventBus a c4:Container ;
    skos:prefLabel "Orders Event Bus"@en ;
    c4:technology "RabbitMQ" .

# The direct triples, and qualified relationships to say how: c4model.com asks
# for the technology or protocol of a relationship between containers, which
# c4:technology carries on the c4:Using.
:OrdersAPI c4:uses :OrdersDB , :OrdersEventBus ;
    c4:qualifiedUsing :OrdersAPI-uses-OrdersDB , :OrdersAPI-uses-OrdersEventBus .
:OrdersAPI-uses-OrdersDB a c4:Using ;
    arch:source :OrdersAPI ; arch:target :OrdersDB ;
    c4:technology "SQL" .
:OrdersAPI-uses-OrdersEventBus a c4:Using ;
    arch:source :OrdersAPI ; arch:target :OrdersEventBus ;
    c4:technology "AMQP" .
```

### The connection: same name, queryable together

Both models use `skos:prefLabel "Order Management"@en`. That's the glue. A SPARQL query can now answer questions neither model can answer alone:

```sparql
# Which business capabilities depend on containers running on PostgreSQL?
PREFIX am:   <https://meta.linked.archi/archimate3/onto#>
PREFIX c4:   <https://meta.linked.archi/c4/onto#>
PREFIX rdfs: <http://www.w3.org/2000/01/rdf-schema#>
PREFIX skos: <http://www.w3.org/2004/02/skos/core#>

SELECT ?capability ?capLabel ?container ?tech
WHERE {
  # C4 side: find containers with a specific technology. A c4:Database is a
  # c4:Container too, so the type follows the subclasses.
  ?system c4:hasContainer ?container ;
          skos:prefLabel ?sysLabel .
  ?container a/rdfs:subClassOf* c4:Container ;
             c4:technology ?tech .
  FILTER (?tech = "PostgreSQL")

  # ArchiMate side: trace from Application Component to Capability
  ?amComp a am:ApplicationComponent ;
          skos:prefLabel ?sysLabel .
  ?service am:realizedBy ?amComp .
  ?bizService am:realizedBy ?service .
  ?capability am:realizedBy ?bizService ;
              skos:prefLabel ?capLabel .
}
```

### SHACL: validate that Application Services have business traceability

This shape ensures architects don't skip the cross-layer links that make ArchiMate valuable:

```turtle
PREFIX am:   <https://meta.linked.archi/archimate3/onto#>
PREFIX sh:   <http://www.w3.org/ns/shacl#>
PREFIX skos: <http://www.w3.org/2004/02/skos/core#>

:ApplicationServiceMustRealizeBusinessService
    a sh:NodeShape ;
    sh:targetClass am:ApplicationService ;
    sh:property [
        sh:path am:realizes ;
        sh:minCount 1 ;
        sh:class am:BusinessService ;
        sh:message "Application Service '{?this}' does not realize any Business Service — cross-layer traceability is missing." ;
    ] .
```

This is what "model the architectural semantics in ArchiMate" means in practice: not just drawing boxes, but creating typed, validated, queryable knowledge that connects business intent to technical implementation.

---

## References

### Linked.Archi — This Repository

- [Design API Interfaces in C4](https://meta.linked.archi/c4/onto) — Mapping API concepts across both notations
- [C4/Structurizr and ArchiMate — Practitioner's Guide](c4-structurizr-and-archimate.md) — The parent comparison document
- [ArchiMate Ontology — Application Layer Elements](https://meta.linked.archi/archimate4/onto)

### Original Sources

- [ArchiMate 3.2 Specification — Application Layer](https://pubs.opengroup.org/architecture/archimate3-doc/)
- [C4 Model — Container Diagram](https://c4model.com/diagrams/container)
- [C4 Model — Component Diagram](https://c4model.com/diagrams/component)

### Related Work

- [Application Architecture Modeling with ArchiMate](https://www.hosiaisluoma.fi/blog/application-architecture/) — Hosiaisluoma

