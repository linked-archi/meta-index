---
title: "Cloud Platform Metamodel Walkthrough — Extending ArchiMate 4.0 for Microservices and Kubernetes"
description: "Complete worked example of a custom metamodel that extends ArchiMate 4.0 with cloud-native concepts — microservices, containers, Kubernetes clusters, and event topics. Design rationale for every file, from OWL element types and custom relationships through SHACL validation, viewpoints and visual notation to SPARQL-driven deliverable templates."
date: 2025-05-07
date_modified: 2026-12-10
tags: [cloud-platform, metamodel, worked-example, microservices, kubernetes, ArchiMate]
mainEntity: "https://meta.linked.archi/core#Metamodel"
about:
  - "https://meta.linked.archi/core#Metamodel"
  - "https://meta.linked.archi/archimate4/onto#"
  - "https://meta.linked.archi/core-vis#"
  - "https://www.w3.org/ns/shacl#"
---
# Cloud Platform Metamodel — A Complete Walkthrough

Extending a modelling language is easy to get wrong — subclass the wrong base type, use inference where you meant guidance, or bolt on relationships that duplicate what already exists. This walkthrough explains the design decisions behind the Cloud Platform Architecture example in `examples/custom-metamodel/`, showing which choice was made at each fork and why. It follows the same 8 steps as the [Build Your Own Metamodel](build-your-own-metamodel.md) guide, but with full rationale for each choice and guidance on how to adapt the patterns for your own organization.

The example extends ArchiMate 4.0 with cloud-native concepts — microservices, containers, message brokers, and Kubernetes clusters. The result is a complete metamodel that a modelling tool can consume.

---

## The Scenario

A platform engineering team needs to model their cloud-native payment platform. ArchiMate 4.0 provides the foundation (ApplicationComponent, Node, DataObject, etc.) but lacks cloud-specific concepts. The team needs:

- **Microservice** as a distinct element type (not just a generic ApplicationComponent)
- **Container** and **KubernetesCluster** for deployment modelling
- **MessageBroker** and **EventTopic** for event-driven communication
- **Custom properties** like resilience level, deployment strategy, and service tier
- **Custom relationships** like publishesTo and subscribesTo
- **Validation rules** that enforce organizational standards (e.g., critical services must be tier-1)
- **Document generation** from the model (service catalogue, deployment guide)

---

## Step 1: Elements — What to Subclass and Why

**File:** [`cloudplatform-onto.ttl`](https://meta.linked.archi/examples/custom-metamodel/cloudplatform-onto.ttl)

### Design Decision: Extend ArchiMate, Don't Replace It

Every custom element subclasses an ArchiMate 4.0 type:

| Custom Element | Extends | Why |
|---|---|---|
| [`cp:Microservice`](https://meta.linked.archi/examples/cloudplatform/onto#Microservice){:target="_blank"} | [`am4:ApplicationComponent`](https://meta.linked.archi/archimate4/onto#ApplicationComponent){:target="_blank"} | A microservice *is* an application component with additional properties. ArchiMate relationships (serves, accesses, assignedTo) still apply. |
| [`cp:APIGateway`](https://meta.linked.archi/examples/cloudplatform/onto#APIGateway){:target="_blank"} | [`am4:ApplicationComponent`](https://meta.linked.archi/archimate4/onto#ApplicationComponent){:target="_blank"} | Same reasoning — it's a specialized component. |
| [`cp:Container`](https://meta.linked.archi/examples/cloudplatform/onto#Container){:target="_blank"} | [`am4:Node`](https://meta.linked.archi/archimate4/onto#Node){:target="_blank"} | A container is a deployment node. ArchiMate's deployment relationships work. |
| [`cp:KubernetesCluster`](https://meta.linked.archi/examples/cloudplatform/onto#KubernetesCluster){:target="_blank"} | [`am4:Node`](https://meta.linked.archi/archimate4/onto#Node){:target="_blank"} | A cluster is infrastructure. |
| [`cp:MessageBroker`](https://meta.linked.archi/examples/cloudplatform/onto#MessageBroker){:target="_blank"} | [`am4:ApplicationComponent`](https://meta.linked.archi/archimate4/onto#ApplicationComponent){:target="_blank"} | A broker is an application-level component, not infrastructure. |
| [`cp:EventTopic`](https://meta.linked.archi/examples/cloudplatform/onto#EventTopic){:target="_blank"} | [`am4:DataObject`](https://meta.linked.archi/archimate4/onto#DataObject){:target="_blank"} | A topic is a data channel — it carries information, like a DataObject. |
| [`cp:ManagedDatabase`](https://meta.linked.archi/examples/cloudplatform/onto#ManagedDatabase){:target="_blank"} | [`am4:ApplicationComponent`](https://meta.linked.archi/archimate4/onto#ApplicationComponent){:target="_blank"} | A managed DB is a cloud service (application-level), not raw infrastructure. |
| [`cp:CacheStore`](https://meta.linked.archi/examples/cloudplatform/onto#CacheStore){:target="_blank"} | [`am4:ApplicationComponent`](https://meta.linked.archi/archimate4/onto#ApplicationComponent){:target="_blank"} | Same — Redis is a service, not a node. |
| [`cp:ObservabilityStack`](https://meta.linked.archi/examples/cloudplatform/onto#ObservabilityStack){:target="_blank"} | [`am4:ApplicationComponent`](https://meta.linked.archi/archimate4/onto#ApplicationComponent){:target="_blank"} | Prometheus/Grafana is a service stack. |

In ArchiMate's terms each of these is a specialization, and the properties added below are the attributes of a profile. In Linked.Archi a specialization is a subclass, and its attributes are properties with a shape that targets it (Step 4); no dedicated profile mechanism is needed ([AM-DD-2](../guide/archimate/design-decisions.md#am-dd-2-specialization-via-rdfssubclassof-no-dedicated-profile-mechanism)). Specializations that many models share belong in a metamodel of their own, which is what this example builds.

**Why not `am4:SystemSoftware` for databases?** Because managed databases (RDS, Cloud SQL) are cloud services, not software you install on a node. If you're modelling self-hosted PostgreSQL on bare metal, `am4:SystemSoftware` would be correct. The choice depends on your deployment model.

**How to adapt:** Replace these elements with your organization's concepts. A retail company might add `PointOfSaleTerminal`, `InventorySystem`, `SupplyChainHub`. A healthcare company might add `ClinicalSystem`, `PatientPortal`, `HL7Interface`.

### Design Decision: Custom Properties Use `arch:domainIncludes`

Properties like `cp:resilienceLevel` use `arch:domainIncludes` (guidance) rather than `rdfs:domain` (inference). This follows [DD-8](../guide/design-decisions.md#dd-8-domainincludes-rangeincludes-instead-of-rdfsdomain-rdfsrange) — we want tools to suggest valid connections, not reasoners to infer types. See the [Domain & Range Guide](../guide/domain-range-guide.md) for the full rationale.

### Design Decision: Three-Declaration Relationships

Custom relationships (`publishesTo`, `subscribesTo`, `deployedIn`) follow the three-declaration pattern from [DD-10](../guide/design-decisions.md#dd-10-clean-separation-of-predicates-and-relationship-resources):

1. **Unqualified predicate** (`cp:publishesTo`) — for SPARQL traversal
2. **Qualified class** (`cp:Publishing`) — for metadata, lifecycle, provenance
3. **Qualified predicate** (`cp:qualifiedPublishing`) — for navigation from source to qualified node

**Why not just use `am4:flowsTo`?** Because `publishesTo` and `subscribesTo` carry specific semantics — they're directional, they imply asynchronous communication, and they connect to specific topics. `am4:flowsTo` is generic. Custom relationships make the model more precise and queryable.

---

## Step 2: Metamodel Manifest — The Entry Point

**File:** [`cloudplatform-metamodel.ttl`](https://meta.linked.archi/examples/custom-metamodel/cloudplatform-metamodel.ttl)

The manifest is small but critical — it's the single IRI a tool loads to discover everything. Use this pattern as the entry point for your own metamodel:

```turtle
:CloudPlatformMetamodel
    a                             arch:Metamodel ;
    arch:modelConcepts            <.../cloudplatform/onto#> ;
    arch:formalRules              <.../cloudplatform/shapes#> ;
    arch:architectureViewpoints   <.../cloudplatform/viewpoints#> ;
    arch:conceptClassification    <https://meta.linked.archi/examples/cloudplatform/tax#> ;
    arch:hasDeliverableTemplate   cpdt:ServiceCatalog, cpdt:DeploymentGuide ;
    arch:referenceData            cpref:CloudPlatformReferenceData ;
    arch:notationSet              cpnot:CloudPlatformStandardNotation ;
    arch:presentationContextScheme cppc:CloudPlatformPresentationContexts .
```

A tool that understands `arch:Metamodel` can bootstrap from this single resource — load the ontology for the palette, the shapes for validation, the viewpoints for filtering, the taxonomy for grouping, the notation set for drawing, and the templates for generation.

---

## Step 3: Taxonomy — Palette Organization

**File:** [`cloudplatform-tax.ttl`](https://meta.linked.archi/examples/custom-metamodel/cloudplatform-tax.ttl)

The taxonomy groups elements into 5 categories for the modelling palette:

- **Runtime Services** — Microservice, APIGateway
- **Data Services** — ManagedDatabase, CacheStore
- **Integration Services** — MessageBroker, EventTopic
- **Observability** — ObservabilityStack
- **Infrastructure** — Container, KubernetesCluster

The link between OWL classes and SKOS concepts uses `rdfs:seeAlso`:

```turtle
cp:Microservice rdfs:seeAlso cptax:RuntimeServices .
```

**How to adapt:** Organize by whatever dimension makes sense for your architects. Some organizations group by domain (Customer, Order, Payment). Others by team (Platform, Backend, Frontend). The taxonomy is independent of the ontology — you can have multiple taxonomies for different audiences.

---

## Step 4: SHACL Shapes — What Gets Validated

**File:** [`cloudplatform-shapes.ttl`](https://meta.linked.archi/examples/custom-metamodel/cloudplatform-shapes.ttl)

Three categories of shapes:

### Required Properties
Every Microservice must have a name and resilience level. Every Container must have an image and replica count. These catch incomplete model data.

### Relationship Constraints
Publishing source must be a Microservice, target must be an EventTopic. These prevent invalid connections.

### Governance Principles
Critical microservices should have tier-1 SLA (warning, not error). Every microservice should have a container deployment (warning). These encode organizational standards as executable rules.

**How to adapt:** Add your organization's governance rules. Examples:
- "Every application must have an owner" → `sh:property [ sh:path arch:conceptOwner ; sh:minCount 1 ]`
- "No direct database access from external services" → SPARQL-based shape
- "Every API must have documentation" → `sh:property [ sh:path schema:documentation ; sh:minCount 1 ]`

---

## Step 5: Viewpoints — What Goes in Which View

**File:** [`cloudplatform-viewpoints.ttl`](https://meta.linked.archi/examples/custom-metamodel/cloudplatform-viewpoints.ttl)

Four viewpoints, each for a different audience:

| Viewpoint | Audience | Elements Included | Purpose |
|---|---|---|---|
| [Service Dependency](https://meta.linked.archi/examples/cloudplatform/viewpoints#ServiceDependencyViewpoint){:target="_blank"} | Architect, Developer | [Microservice](https://meta.linked.archi/examples/cloudplatform/onto#Microservice){:target="_blank"}, [APIGateway](https://meta.linked.archi/examples/cloudplatform/onto#APIGateway){:target="_blank"}, [MessageBroker](https://meta.linked.archi/examples/cloudplatform/onto#MessageBroker){:target="_blank"}, [EventTopic](https://meta.linked.archi/examples/cloudplatform/onto#EventTopic){:target="_blank"} + relationships | Design service interactions |
| [Deployment](https://meta.linked.archi/examples/cloudplatform/viewpoints#DeploymentViewpoint){:target="_blank"} | Platform Engineer, SRE | [Microservice](https://meta.linked.archi/examples/cloudplatform/onto#Microservice){:target="_blank"}, [Container](https://meta.linked.archi/examples/cloudplatform/onto#Container){:target="_blank"}, [KubernetesCluster](https://meta.linked.archi/examples/cloudplatform/onto#KubernetesCluster){:target="_blank"} + deployment | Plan infrastructure |
| [Data Flow](https://meta.linked.archi/examples/cloudplatform/viewpoints#DataFlowViewpoint){:target="_blank"} | Architect, Developer | [Microservice](https://meta.linked.archi/examples/cloudplatform/onto#Microservice){:target="_blank"}, Database, Cache, [EventTopic](https://meta.linked.archi/examples/cloudplatform/onto#EventTopic){:target="_blank"} + access/flow | Understand data movement |
| [Platform Overview](https://meta.linked.archi/examples/cloudplatform/viewpoints#PlatformOverviewViewpoint){:target="_blank"} | Architect | All major components | Executive communication |

When a tool opens a "Service Dependency View", it queries `arch:includesConcept` and filters the palette to only show the allowed element types. This prevents architects from accidentally adding infrastructure elements to a service dependency diagram.

---

## Step 6: Deliverable Templates — Generate Documents from the Graph

**Files:** [`cloudplatform-deliverable-templates.ttl`](https://meta.linked.archi/examples/custom-metamodel/cloudplatform-deliverable-templates.ttl), [`templates/deployment-guide.md.hbs`](https://meta.linked.archi/examples/cloudplatform/deliverable-templates/templates/deployment-guide.md.hbs), [`templates/service-catalog.md.hbs`](https://meta.linked.archi/examples/cloudplatform/deliverable-templates/templates/service-catalog.md.hbs)

Two documents, each with SPARQL queries that extract data from the model:

### Service Catalog
- Section 1: Service inventory (name, resilience, tier, strategy)
- Section 2: Event-driven dependencies (publisher → topic → subscriber)
- Section 3: Deployment status (service → container → image → replicas → cluster)

### Deployment Guide
- Section 1: Kubernetes clusters with container counts
- Section 2: Container inventory with images and replicas

Each section has a `arch:sectionQuery` (SPARQL SELECT) and a `arch:sectionResultKey` (JSON key). The generator executes the queries, assembles a JSON context, and renders the Handlebars template.

**How to adapt:** Add templates for your organization's deliverables — architecture review documents, compliance reports, onboarding guides. The SPARQL queries can extract any data from the model.

---

## Step 7: Visual Notation — Say Only What Differs

**Files:** [`cloudplatform-notation.ttl`](https://meta.linked.archi/examples/custom-metamodel/cloudplatform-notation.ttl), [`notation-board/cloudplatform-notation-board.ttl`](https://meta.linked.archi/examples/custom-metamodel/notation-board/cloudplatform-notation-board.ttl)

### Design Decision: Base Each Descriptor on the Parent Type's

A microservice is an application component and should look like one. Copying the ArchiMate 4.0 descriptor into the Cloud Platform notation — shape, colours, glyph, size — would freeze that look: a later change to the standard notation reaches no copy. Each descriptor instead names its parent type's descriptor with `arch-vis:basedOn` and says only what differs:

```turtle
cpnot:MicroserviceNotation
    a                        arch-vis:VisualNotation ;
    arch-vis:notationFor     cp:Microservice ;
    arch-vis:inNotationSet   cpnot:CloudPlatformStandardNotation ;
    arch-vis:basedOn         archimate4not:ApplicationComponentNotation ;
    arch-vis:labelExpression [
        a                   arch-vis:LabelExpression ;
        arch-vis:expression "«{type}»\n{name}"
    ] .
```

A microservice is drawn as an application component with «Microservice» above its name. The API gateway also has a glyph of its own. Containers and Kubernetes clusters are based on the node's descriptor, event topics on the data object's.

The three custom relationships specialize no ArchiMate relationship, so there is no parent descriptor to be based on. Their descriptors say all of their look: a line style and the decoration at each end.

### Design Decision: One Default Set, Alternatives Through Presentation Contexts

The manifest names one notation set, the default. A second set, for the board, has a single descriptor: an application component in grey, itself based on the standard one. It needs none for microservices or API gateways. Their descriptors are based on the application component's, so for the board they are grey too, each with what it says itself. Step 8 shows how an audience picks a set.

**How to adapt:** Start from the descriptor of the type you extend and add what tells your type apart. Write a descriptor whole only when nothing of its look comes from a parent type, as for the custom relationships here.

---

## Step 8: Reference Data and Presentation Contexts

**Files:** [`cloudplatform-reference-data.ttl`](https://meta.linked.archi/examples/custom-metamodel/cloudplatform-reference-data.ttl), [`cloudplatform-presentation-contexts.ttl`](https://meta.linked.archi/examples/custom-metamodel/cloudplatform-presentation-contexts.ttl)

Four vocabularies:
- **Resilience Levels** — Critical, High, Medium, Low (with definitions)
- **Deployment Strategies** — Blue-Green, Canary, Rolling, Recreate
- **Service Tiers** — Tier 1 (99.99%), Tier 2 (99.9%), Tier 3 (99%)
- **Database Engines** — PostgreSQL, MySQL, MongoDB, Redis

These are SKOS ConceptSchemes that tools can use for dropdown menus and validation. The SHACL shapes reference the same values via `sh:in`.

The presentation contexts are a SKOS ConceptScheme too, with one concept per audience. Each picks the notation set its views are drawn with:

| Context | Audience | Notation set |
|---|---|---|
| [Engineering](https://meta.linked.archi/examples/cloudplatform/presentation-contexts#EngineeringContext){:target="_blank"} | Platform and product engineers | Cloud Platform Standard Notation, the manifest's default |
| [Board](https://meta.linked.archi/examples/cloudplatform/presentation-contexts#BoardContext){:target="_blank"} | The board | Cloud Platform Board Notation |

The manifest names the scheme with `arch:presentationContextScheme`. The board's set is reached through its context alone (`arch:usesNotationSet`), which keeps the standard set the default.

---

## The Example Model — Putting It All Together

**File:** [`example-model.ttl`](https://meta.linked.archi/examples/custom-metamodel/example-model.ttl)

A payment platform with:
- 5 microservices (Order, Payment, Notification, Fraud Detection, Reporting)
- 1 API gateway (Kong)
- 2 managed databases (Orders, Payments — both PostgreSQL)
- 1 cache (Redis)
- 1 message broker (Kafka) with 3 event topics
- 1 observability stack (Prometheus + Grafana + Jaeger)
- 1 Kubernetes cluster with 5 containers

The model uses both ArchiMate relationships (`am4:serves`, `am4:accesses`, `am4:assignedTo`) and custom relationships (`cp:publishesTo`, `cp:subscribesTo`, `cp:deployedIn`). This demonstrates that extending ArchiMate doesn't break existing relationships — it adds new ones alongside them.

### Querying the Model

Run this query to trace event-driven dependencies — which services publish to the topics a given service consumes:

```sparql
# Which services publish to topics that the Fraud Detection service subscribes to?
PREFIX cp: <https://meta.linked.archi/examples/cloudplatform/onto#>

SELECT ?publisher ?publisherLabel ?topic ?topicLabel WHERE {
    ?publisher cp:publishesTo ?topic .
    <https://model.example.com/payment-platform#FraudDetectionService> cp:subscribesTo ?topic .
    ?publisher skos:prefLabel ?publisherLabel .
    ?topic skos:prefLabel ?topicLabel .
}
```

Run this query as a governance check to flag critical services running below the required replica count:

```sparql
# Which critical services have fewer than 3 replicas?
PREFIX cp: <https://meta.linked.archi/examples/cloudplatform/onto#>
PREFIX am4: <https://meta.linked.archi/archimate4/onto#>

SELECT ?service ?label ?replicas WHERE {
    ?service a cp:Microservice ;
             skos:prefLabel ?label ;
             cp:resilienceLevel "critical" .
    ?container am4:assignedTo ?service ;
               cp:replicaCount ?replicas .
    FILTER(?replicas < 3)
}
```

---

## Adapting for Your Organization

| If your domain is... | Replace these elements | With these |
|---|---|---|
| **Retail** | [Microservice](https://meta.linked.archi/examples/cloudplatform/onto#Microservice){:target="_blank"}, [MessageBroker](https://meta.linked.archi/examples/cloudplatform/onto#MessageBroker){:target="_blank"} | PointOfSaleSystem, InventoryService, SupplyChainConnector |
| **Healthcare** | [Microservice](https://meta.linked.archi/examples/cloudplatform/onto#Microservice){:target="_blank"}, [EventTopic](https://meta.linked.archi/examples/cloudplatform/onto#EventTopic){:target="_blank"} | ClinicalSystem, PatientPortal, HL7Interface, FHIREndpoint |
| **Finance** | [Container](https://meta.linked.archi/examples/cloudplatform/onto#Container){:target="_blank"}, [KubernetesCluster](https://meta.linked.archi/examples/cloudplatform/onto#KubernetesCluster){:target="_blank"} | TradingEngine, RiskCalculator, MarketDataFeed |
| **Government** | [APIGateway](https://meta.linked.archi/examples/cloudplatform/onto#APIGateway){:target="_blank"}, [ObservabilityStack](https://meta.linked.archi/examples/cloudplatform/onto#ObservabilityStack){:target="_blank"} | CitizenPortal, InteragencyBus, AuditLogger |

The patterns are the same — subclass ArchiMate elements, add domain-specific properties, define SHACL validation, create viewpoints for your stakeholders, base each type's notation on its parent type's, and build deliverable templates for your documents.

---

## References

- [Build Your Own Metamodel](build-your-own-metamodel.md) — The generic pattern guide
- [Quick Start Guide](../guide/quick-start.md) — Minimal metamodel in 8 steps
- [Design Decisions](../guide/design-decisions.md) — DD-10 (relationships), DD-7 (SKOS), DD-8 (domainIncludes), DD-13 (metamodel manifest), DD-49 (a notation based on another)
- [Visual Notation Guide](../guide/visual-notation-guide.md#a-notation-based-on-another) — How a notation based on another is drawn
- [ArchiMate 4.0 files](https://meta.linked.archi/archimate4/metamodel) — The reference implementation
- [Example files](https://github.com/linked-archi/meta-index/tree/main/site/examples/custom-metamodel) — The complete Cloud Platform example
