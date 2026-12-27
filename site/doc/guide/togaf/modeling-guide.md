---
title: "TOGAF Primer & Modelling Guide — Enterprise Architecture with Linked.Archi"
description: "Practical guide to using the TOGAF Enterprise Metamodel with Linked.Archi semantic assets. Introduces TOGAF concepts (ADM, Content Framework, Enterprise Metamodel), maps them to formal semantic assets, and demonstrates with a worked example for a multinational bank undergoing digital transformation."
author: "Linked.Archi"
date: 2025-06-27
date_modified: 2026-12-27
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

The ADM is TOGAF's core — an iterative cycle of phases for developing and managing architecture:

```mermaid
graph TD
    P["Preliminary<br/>Framework & Principles"] --> A
    A["Phase A<br/>Architecture Vision"] --> B
    B["<span>Phase B<br/>Business Architecture</span>"] --> C
    C["<span>Phase C<br/>Information Systems<br/>(Data + Application)</span>"] --> D
    D["<span>Phase D<br/>Technology Architecture</span>"] --> E
    E["Phase E<br/>Opportunities & Solutions"] --> F
    F["Phase F<br/>Migration Planning"] --> G
    G["Phase G<br/>Implementation Governance"] --> H
    H["Phase H<br/>Architecture Change Management"] --> A
    RM["Requirements<br/>Management"] --- A
    RM --- B
    RM --- C
    RM --- D

    %% The span lets the text colour of the class win over that of the site's theme.
    classDef business fill:#003366,stroke:#003366,color:#FFFFFF
    classDef application fill:#00CC00,stroke:#006600,color:#101F2E
    classDef technology fill:#4D4D4D,stroke:#4D4D4D,color:#FFFFFF
    class B business
    class C application
    class D technology
```

| Phase | Focus | Key Outputs |
|-------|-------|-------------|
| Preliminary | Framework setup, principles | Architecture principles, governance framework |
| A — Vision | Scope, stakeholders, vision | Architecture Vision, Statement of Work |
| B — Business | Business architecture | Business capability map, process models |
| C — Information Systems | Data + Application architecture | Data models, application portfolio |
| D — Technology | Technology architecture | Technology standards, deployment models |
| E — Opportunities | Solution alternatives | Transition architectures, work packages |
| F — Migration | Implementation roadmap | Migration plan, architecture roadmap |
| G — Governance | Implementation oversight | Compliance assessments, change requests |
| H — Change Management | Architecture evolution | Change impact assessments |

### The Enterprise Metamodel

The TOGAF Enterprise Metamodel defines the entity types that constitute architecture content. The ontology arranges them in seven groups, after Figure 2-1 of Architecture Content. The diagram shows some of the types in each, in the figure's colours. Phases B, C and D above have the colours of the groups that they are named after:

```mermaid
graph TD
    subgraph Principles["Architecture Principles, Vision, and Requirements"]
        Principle(["<span>Principle</span>"])
        Requirement(["<span>Requirement</span>"])
        Constraint(["<span>Constraint</span>"])
    end

    subgraph Motivation["Motivation"]
        Driver(["<span>Driver</span>"])
        Goal(["<span>Goal</span>"])
        Objective(["<span>Objective</span>"])
    end

    subgraph Business["Business Architecture"]
        OrgUnit["<span>Organization Unit</span>"]
        Actor["<span>Actor</span>"]
        Role["<span>Role</span>"]
        BusCap(["<span>Business Capability</span>"])
        Process{{"<span>Process</span>"}}
        BusService{{"<span>Business Service</span>"}}
        Product["<span>Product</span>"]
        ValueStream{{"<span>Value Stream</span>"}}
    end

    subgraph Data["Data Architecture"]
        DataEntity["<span>Data Entity</span>"]
        LogicalData["<span>Logical Data Component</span>"]
        PhysicalData["<span>Physical Data Component</span>"]
    end

    subgraph Application["Application Architecture"]
        LogicalApp["<span>Logical App Component</span>"]
        PhysicalApp["<span>Physical App Component</span>"]
        AppService{{"<span>Application Service</span>"}}
    end

    subgraph Technology["Technology Architecture"]
        LogicalTech["<span>Logical Tech Component</span>"]
        PhysicalTech["<span>Physical Tech Component</span>"]
        TechService{{"<span>Technology Service</span>"}}
    end

    subgraph Realization["Architecture Realization"]
        WorkPackage{{"<span>Work Package</span>"}}
        Capability(["<span>Capability</span>"])
    end

    %% The span lets the text colour of the class win over that of the site's theme.
    classDef principles fill:#FF9900,stroke:#FF6600,color:#101F2E
    classDef motivation fill:#A5A5A5,stroke:#A5A5A5,color:#101F2E
    classDef business fill:#003366,stroke:#003366,color:#FFFFFF
    classDef data fill:#00CC00,stroke:#006600,color:#101F2E
    classDef application fill:#00CC00,stroke:#006600,color:#101F2E
    classDef technology fill:#4D4D4D,stroke:#4D4D4D,color:#FFFFFF
    classDef realization fill:#CC0000,stroke:#800000,color:#FFFFFF
    class Principle,Requirement,Constraint principles
    class Driver,Goal,Objective motivation
    class OrgUnit,Actor,Role,BusCap,Process,BusService,Product,ValueStream business
    class DataEntity,LogicalData,PhysicalData data
    class LogicalApp,PhysicalApp,AppService application
    class LogicalTech,PhysicalTech,TechService technology
    class WorkPackage,Capability realization
```

### Key Relationships

The ontology takes its relationships from the table of relationships of the Enterprise Metamodel (Architecture Content, Section 2.6): each under the table's name, in the direction the table gives it, between the entity types the table relates. The worked example below uses these:

| Relationship | Property | From | To |
|--------------|----------|------|----|
| Creates | `togaf:creates` | Driver | Goal |
| Delivers | `togaf:delivers` | Organization Unit | Business Capability |
| Is owned and governed by | `togaf:isOwnedAndGovernedBy` | Business Service | Organization Unit |
| Is realized by | `togaf:isRealizedBy` | Business Service | Process |
| Operationalizes | `togaf:operationalizes` | Process | Business Capability |
| Enables | `togaf:enables` | Business Capability | Value Stream |
| Is accessed and updated through | `togaf:isAccessedAndUpdatedThrough` | Data Entity | Business Service |
| Realizes | `togaf:realizes` | Data Entity | Business Information |
| Automates some or all of | `togaf:automatesSomeOrAllOf` | Application Service | Business Service |
| Implements | `togaf:implements` | Logical Application Component | Application Service |
| Realizes | `togaf:realizes` | Physical Application Component | Logical Application Component |
| Realizes | `togaf:realizes` | Physical Technology Component | Logical Technology Component |
| Communicates with | `togaf:communicatesWith` | Physical Application Component | Physical Application Component |
| Supplies | `togaf:supplies` | Logical Technology Component | Technology Service |
| Serves | `togaf:serves` | Technology Service | Application Service |

A relationship may relate more than one pair of entity types, and most pairs are related in both directions, as by Realizes and Is realized by. The ontology declares every relationship with the entity types it relates, and `togaf-shapes.ttl` holds the exact pairs.

The table does not relate every two entity types. The ontology therefore has no relationship for an assumption, a constraint, a gap, a location, a principle or a requirement, none between two business capabilities, and for a work package only the one with the capability it delivers. State a link of that kind with a relationship of the Linked.Archi core ontology — `arch:associatedWith`, `arch:dependsOn`, `arch:hasPart` or `arch:refines` ([DD-40](../design-decisions.md#dd-40-the-core-has-four-relationship-types-for-elements-no-language-relates)) — and not with a TOGAF name.

## Semantic Assets

### Asset Set

```
frameworks/togaf/
├── togaf-metamodel.ttl             ← Entry point: arch:Metamodel
├── togaf-notation.ttl              ← Plain visual notation for TOGAF 10, Linked.Archi's own
├── togaf-vp.ttl                    ← Viewpoints (catalogs, matrices, diagrams by ADM phase)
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
| Entity types (Organization Unit, Process, etc.) | `owl:Class rdfs:subClassOf arch:Element` | `togaf10-onto.ttl` |
| Domain groupings (BusinessArchitectureElement, etc.) | `owl:Class` with `arch:isAbstractClass true` | `togaf10-onto.ttl` |
| Relationships (supports, realizes, serves) | `owl:ObjectProperty` with `arch:domainIncludes`/`arch:rangeIncludes`, each with a qualified relationship class (`togaf:Supports`) and a qualified property (`togaf:qualifiedSupports`) | `togaf10-onto.ttl` |
| Entity types each relationship relates | `sh:NodeShape` for each relationship class and each entity class | `togaf-shapes.ttl` |
| How each entity type and relationship is drawn | `arch-vis:VisualNotation` for each, in one `arch-vis:NotationSet` | `togaf-notation.ttl` |
| ADM phase classification | `skos:ConceptScheme` | `togaf10-tax.ttl` |
| Viewpoints (catalogs, matrices, diagrams) | `arch:Viewpoint` with `arch:includesConcept` | `togaf-vp.ttl` |
| Deliverable templates | `arch:DeliverableTemplate` | `togaf-deliverable-templates.ttl` |
| ArchiMate alignment | `skos:exactMatch` / `skos:closeMatch` | `crossmappings/togaf-archimate.ttl` |
| Entry point | `arch:Metamodel` instance | `togaf-metamodel.ttl` |

### Abstract vs Concrete Classes

| Abstract (not instantiable) | Concrete (palette items) |
|----------------------------|------------------------|
| `togaf:PrinciplesVisionRequirementsElement` | Principle, Requirement, Constraint, Assumption, Gap, Location |
| `togaf:MotivationElement` | Driver, Goal, Objective, Measure |
| `togaf:BusinessArchitectureElement` | Organization Unit, Actor, Role, Function, Process, Event, Business Service, Business Capability, Business Information, Product, Contract, Service Quality, Control, Course of Action, Value Stream |
| `togaf:DataArchitectureElement` | Data Entity, Logical Data Component, Physical Data Component |
| `togaf:ApplicationArchitectureElement` | Logical Application Component, Physical Application Component, Application Service |
| `togaf:TechnologyArchitectureElement` | Logical Technology Component, Physical Technology Component, Technology Service |
| `togaf:ArchitectureRealizationElement` | Work Package, Capability |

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

```mermaid
graph TD
    subgraph Principles["Principles and Requirements"]
        P["<span>Cloud-First Principle</span>"]
        R["<span>PSD2 Compliance<br/>(Requirement)</span>"]
    end

    subgraph Motivation["Motivation"]
        D["<span>Digital Disruption<br/>(Driver)</span>"]
        G(["<span>Reduce Time-to-Market<br/>(Goal)</span>"])
    end

    subgraph Business["Business Architecture"]
        RB["<span>Retail Banking<br/>(Org Unit)</span>"]
        PP(["<span>Payment Processing<br/>(Capability)</span>"])
        AMS{{"<span>Account Mgmt Service</span>"}}
    end

    subgraph Application["Application Architecture"]
        CBL["<span>Core Banking<br/>(Logical)</span>"]
        CBP["<span>Temenos Transact<br/>(Physical)</span>"]
        API{{"<span>Open Banking API</span>"}}
    end

    subgraph Technology["Technology Architecture"]
        CLP["<span>Cloud Platform<br/>(Logical)</span>"]
        AWS["<span>AWS EU Frankfurt<br/>(Physical)</span>"]
        K8S{{"<span>Container Orchestration</span>"}}
    end

    subgraph Realization["Architecture Realization"]
        WP{{"<span>Core Banking Migration</span>"}}
    end

    D -->|"creates"| G
    RB -->|"delivers"| PP
    AMS -->|"is owned and governed by"| RB
    API -->|"automates some or all of"| AMS
    CBL -->|"implements"| API
    CBP -->|"realizes"| CBL
    AWS -->|"realizes"| CLP
    CLP -->|"supplies"| K8S
    K8S -->|"serves"| API
    P -.->|"associated with"| CBP
    R -.->|"associated with"| API
    G -.->|"depends on"| WP

    %% The span lets the text colour of the class win over that of the site's theme.
    classDef principles fill:#FF9900,stroke:#FF6600,color:#101F2E
    classDef motivation fill:#A5A5A5,stroke:#A5A5A5,color:#101F2E
    classDef business fill:#003366,stroke:#003366,color:#FFFFFF
    classDef application fill:#00CC00,stroke:#006600,color:#101F2E
    classDef technology fill:#4D4D4D,stroke:#4D4D4D,color:#FFFFFF
    classDef realization fill:#CC0000,stroke:#800000,color:#FFFFFF
    class P,R principles
    class D,G motivation
    class RB,PP,AMS business
    class CBL,CBP,API application
    class CLP,AWS,K8S technology
    class WP realization
```

A solid arrow is a TOGAF relationship, a dashed one a relationship of the core ontology.

### Views and Viewpoints

Declare views that conform to TOGAF viewpoints — catalogs, matrices, and roadmap diagrams:

```turtle
:AtlasBusinessCapabilityView
    a arch:View ;
    skos:prefLabel "Atlas Business Capability Map"@en ;
    arch:viewConformsToViewpoint togafvp:BusinessServiceFunctionCatalog ;
.

:AtlasApplicationPortfolioView
    a arch:View ;
    skos:prefLabel "Atlas Application Portfolio"@en ;
    arch:viewConformsToViewpoint togafvp:ApplicationPortfolioCatalog ;
.

:AtlasMigrationRoadmapView
    a arch:View ;
    skos:prefLabel "Atlas Migration Roadmap"@en ;
    arch:viewConformsToViewpoint togafvp:ArchitectureRoadmapDiagram ;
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
