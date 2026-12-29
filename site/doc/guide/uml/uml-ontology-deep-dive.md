---
title: "Linked.Archi UML Ontology — Deep Dive (UML 2.5.1 in OWL/RDF)"
description: "Detailed analysis of the UML 2.5.1 ontology in Linked.Archi — the MOF↔OWL foundation, ODM mapping rules, metaclass hierarchy, three-declaration relationships, SHACL shapes, SKOS taxonomy, diagram viewpoints, and SPARQL cross-language integration with ArchiMate, C4, and BPMN."
author: "Kalin Maldzhanski"
date: 2026-05-04
tags: [uml, ontology, odm, mof, linked-archi]
source_spec: "OMG UML 2.5.1 (formal/2017-12-05)"
mainEntity: "https://meta.linked.archi/uml/onto#"
about:
  - "https://meta.linked.archi/uml/onto#"
  - "https://meta.linked.archi/core#"
  - "https://www.omg.org/spec/UML/"
---
# Linked.Archi UML Ontology — Deep Dive

Teams that want UML models to live in the same knowledge graph as their architecture — queryable next to ArchiMate, C4, and BPMN — hit a foundational question: can RDF/OWL faithfully represent a MOF-based language like UML? This deep dive answers that, then shows how UML 2.5.1 metaclasses, relationships, and diagrams are formalized so UML model data becomes typed, queryable RDF.

Detailed analysis of the UML 2.5.1 ontology defined in `modelingLanguages/uml/`, covering the theoretical foundation (MOF↔OWL equivalence, ODM mapping rules), the ontology architecture, element coverage, relationship modelling, SHACL shapes, taxonomy, viewpoints, and cross-language integration.

---

## 1. Overview

The Linked.Archi UML ontology is an RDF/OWL formalization of the OMG Unified Modeling Language metamodel ([UML 2.5.1, OMG formal/2017-12-05](https://www.omg.org/spec/UML/2.5.1/){:target="_blank"}). It imports the core ontology (`arch:`) and positions UML as one modelling language within the Linked.Archi ecosystem — alongside ArchiMate, C4, BPMN, and Backstage.

The OMG Ontology Definition Metamodel (ODM, formal/2014-09-02) is acknowledged as related work — its Annex D mapping rules are used as an informative reference for how UML constructs surface in OWL. See [§2.3](#23-relationship-to-the-omg-ontology-definition-metamodel-odm) for the disambiguation.

---

## 2. Theoretical Foundation — Why RDF Can Represent UML

### 2.1 The Approach: Modelling UML WITH OWL

Linked.Archi uses RDFS/OWL as the foundational layer in which all modelling languages — including UML — are expressed. UML's metamodel becomes an OWL ontology; UML model instances become RDF individuals typed with that ontology's classes.

```
OMG Stack                              Linked.Archi (W3C-rooted)
─────────────────────                  ─────────────────────────────────
M3:  MOF                               M3:  RDFS/OWL (reflective)
     (defines metamodels)                   (defines ontologies)
M2:  UML, BPMN, SysML                  M2:  uml-onto.ttl
     (all defined using MOF)                (UML metamodel expressed IN OWL)
M1:  Model instances                   M1:  RDF individuals
     (conform to M2)                        (typed with M2 classes)
M0:  The real world                    M0:  The real world
```

RDFS/OWL is the spine — already reflective, already self-describing — and UML is just one M2 vocabulary expressed in it. The lingua franca is RDF/Turtle; UML (and architectural models) is the payload. This gets you SPARQL, OWL reasoners, SHACL validation, dereferenceable URIs, and the linked-data ecosystem "for free" because models are just RDF.

This is sometimes called the "Linked Metamodels" or "ontology-based metamodelling" pattern. Precedents include:
- **FIBO** (finance) — OWL ontologies consumed as plain RDF by people who never touch a UML tool
- **ArchiMate-as-RDF** efforts (various, including from The Open Group) — same move for the ArchiMate metamodel
- **OSLC** (Open Services for Lifecycle Collaboration) — chose RDF/OWL as the foundation for tool interchange in software/systems engineering
- **Atlas Group "UML2 in OWL"** and IBM's earlier work — academic/industrial OWL renderings of the UML metamodel since ~2010

### 2.2 Note on the M3 Framing

The W3C stack is much flatter than the four-layer MOF tower and doesn't really need an "M3" in the OMG sense. `owl:Class`, `rdfs:Class`, and `rdf:Property` are reflective resources (`rdfs:Class rdf:type rdfs:Class`), not a separate meta-meta tier.

We keep the four-layer framing for **didactic continuity** with OMG-trained colleagues — it helps them understand where UML-as-OWL fits relative to what they know. But structurally, everything is in one RDF graph; layers are a viewpoint, not a structural fact.

### 2.3 Relationship to the OMG Ontology Definition Metamodel (ODM)

The OMG Ontology Definition Metamodel (ODM, formal/2014-09-02) is "a family of MOF metamodels, mappings between those metamodels as well as mappings to and from UML, and a set of profiles that enable ontology modeling through the use of UML-based tools" (ODM §1). The metamodels that comprise ODM reflect the abstract syntax of knowledge representation languages — RDF and OWL (W3C), Common Logic and Topic Maps (ISO) — and enable their authoring in UML environments.

Note how ODM places **OWL at M2** — just another metamodel defined in MOF, alongside UML, BPMN, and SysML:

| Layer | OMG Stack (with ODM) | Linked.Archi (W3C-rooted) |
|-------|---------------------|---------------------------|
| M3 | MOF (defines metamodels) | RDFS/OWL (defines ontologies) |
| M2 | UML, BPMN, SysML, **OWL** (all defined using MOF) | uml-onto.ttl (UML metamodel expressed IN OWL) |
| M1 | Model instances (conform to M2) | RDF individuals (typed with M2 classes) |
| M0 | The real world | The real world |

In Linked.Archi, OWL is not at M2 — it is the M3 foundation itself. This is the fundamental architectural difference: ODM treats OWL as a payload to be modelled; we treat OWL as the substrate that models everything else.

ODM is relevant when building data models and vocabularies for datasets — for example, modelling a domain ontology for healthcare or finance in a UML tool using stereotypes like `<<owl:Class>>` and `<<owl:ObjectProperty>>`, then exporting the result as OWL/RDF.

**Example of what ODM enables:** A data modeller creates an OWL ontology for a university domain using ODM's OWL Profile. They draw a class `Course` with stereotype `<<owl:Class>>`, an association `enrolled` with stereotype `<<owl:ObjectProperty>>`, and export:

```xml
<owl:Class rdf:ID="Course"/>
<owl:ObjectProperty rdf:ID="enrolled">
  <rdfs:domain rdf:resource="Course"/>
  <rdfs:range rdf:resource="Student"/>
</owl:ObjectProperty>
```

**This is not what Linked.Archi does.** We don't use UML tools to author ontologies, and we don't transform UML models into equivalent OWL ontologies for datasets. We use OWL directly to describe the UML metamodel itself — so that UML model data can be typed in an architecture knowledge graph.

**Where ODM's mapping rules remain relevant:** ODM Annex D (informative, not normative — see ODM §8.4.4) contains rules for how UML constructs translate to OWL. These remain a useful peer-reviewed reference when deciding how to represent UML metaclass features in OWL — for example, how association ends, multiplicity, and generalization sets should surface.

| UML Construct | ODM Maps To | How We Use It |
|---|---|---|
| [`Package`](https://meta.linked.archi/uml/onto#Package){:target="_blank"} | `owl:Ontology` (D.3.2) | The metamodel is an `owl:Ontology` |
| [`Class`](https://meta.linked.archi/uml/onto#Class){:target="_blank"} | `owl:Class` (D.3.3) | Metaclasses become `owl:Class` + `rdfs:subClassOf arch:Element` |
| [`Generalization`](https://meta.linked.archi/uml/onto#Generalization){:target="_blank"} | `rdfs:subClassOf` (D.3.3) | Metaclass hierarchy: `uml:Component rdfs:subClassOf uml:Class` |
| [`Property`](https://meta.linked.archi/uml/onto#Property){:target="_blank"} (attribute) | `owl:DatatypeProperty` (D.3.4) | Metaclass features: `uml:isAbstract a owl:DatatypeProperty` |
| [`Association`](https://meta.linked.archi/uml/onto#Association){:target="_blank"} (binary) | `owl:ObjectProperty` pair (D.3.5) | Three-declaration pattern (extends this — see DD-10) |
| `AssociationClass` / N-ary | `owl:Class` + functional properties (D.3.6) | Closest ODM precedent for [`arch:QualifiedRelationship`](https://meta.linked.archi/core#QualifiedRelationship){:target="_blank"} |
| `Multiplicity` | OWL cardinality restrictions (D.3.7) | SHACL shapes instead (DD-2) |
| [`Enumeration`](https://meta.linked.archi/uml/onto#Enumeration){:target="_blank"} | `owl:oneOf` (D.3.9) | SKOS ConceptScheme, optionally combined with `owl:oneOf` |

**The key difference:** ODM maps UML model instances (M1) to OWL for dataset/vocabulary use. We represent the UML metamodel (M2) in OWL so that architecture model data can be typed in a knowledge graph. A UML model instance becomes `ex:OrderService a uml:Component` — not `ex:OrderService a owl:Class`.

### 2.4 Concrete Example — UML Class to RDF

Consider a UML model containing a class `OrderService` with an attribute `maxRetries: Integer` and a generalization to `BaseService`:

**In UML (M1 — model instance):**
```mermaid
classDiagram
    class OrderService {
        <<component>>
        -maxRetries: int
        +processOrder()
    }
    class BaseService

    BaseService <|-- OrderService : generalizes
```

**In RDF (M1 — same model as RDF individuals):**
```turtle
@prefix uml: <https://meta.linked.archi/uml/onto#> .
@prefix ex:  <https://model.example.com/orders#> .

# The class itself
ex:OrderService
    a               uml:Component ;
    skos:prefLabel  "OrderService"@en ;
    uml:isAbstract  false ;
.

# An attribute
ex:OrderService_maxRetries
    a               uml:Property ;
    skos:prefLabel  "maxRetries"@en ;
    uml:visibility  uml:Private ;
    uml:lower       0 ;
    uml:upper       1 ;
.

# The generalization: its direct triple, for SPARQL traversal …
ex:OrderService uml:generalizes ex:BaseService .

# … its qualified predicate and its resource — every relationship has one — here with its provenance
ex:OrderService uml:qualifiedGeneralization ex:gen-001 .
ex:gen-001
    a               uml:Generalization ;
    arch:source     ex:OrderService ;
    arch:target     ex:BaseService ;
    rdf:reifies     <<( ex:OrderService uml:generalizes ex:BaseService )>> ;
    prov:wasDerivedFrom ex:classdiagram-main ;
.

# The general class
ex:BaseService
    a               uml:Class ;
    skos:prefLabel  "BaseService"@en ;
    uml:isAbstract  true ;
.
```

This demonstrates how we model UML WITH OWL (not use UML AS OWL):
- UML `Class` metaclass → `uml:Class` which is `rdfs:subClassOf arch:Element` (a palette concept)
- UML `Component` metaclass → `uml:Component` which is `rdfs:subClassOf uml:Class` (metaclass hierarchy)
- A model instance `OrderService` → `ex:OrderService a uml:Component` (typed with the metaclass, NOT `a owl:Class`)
- UML `Property` metaclass → `uml:Property` instance for attributes
- UML `Generalization` → both `uml:generalizes` predicate AND `uml:Generalization` qualified resource (Linked.Archi DD-10)

### 2.5 Why This Works for a Common Architecture Knowledge Graph

Because UML models become RDF triples typed with `uml:` classes, they can coexist with ArchiMate, C4, BPMN, and Backstage models in the same graph:

```sparql
# Find all "components" across all modeling languages
SELECT ?component ?label ?language WHERE {
    ?component a/rdfs:subClassOf* arch:Element ;
               skos:prefLabel ?label .
    VALUES (?type ?language) {
        (uml:Component "UML")
        (am:ApplicationComponent "ArchiMate")
        (c4:Container "C4")
        (bs:Component "Backstage")
    }
    ?component a ?type .
}
```

The shared `arch:Element` superclass and the common `arch:source`/`arch:target` pattern on relationships make cross-language queries trivial.

---

## 3. File Structure

| File | Purpose |
|---|---|
| [`uml-onto.ttl`](https://meta.linked.archi/uml/onto){:target="_blank"} | Element classes (70+ metaclasses), relationship types (14, three-declaration pattern), attribute properties (20+) |
| [`uml-metamodel.ttl`](https://meta.linked.archi/uml/metamodel){:target="_blank"} | Metamodel manifest aggregating all constituent resources |
| `uml-alignment.ttl` | Alignment axioms mapping UML metaclasses to [`arch:Element`](https://meta.linked.archi/core#Element){:target="_blank"} / [`arch:QualifiedRelationship`](https://meta.linked.archi/core#QualifiedRelationship){:target="_blank"} |
| [`uml-shapes.ttl`](https://meta.linked.archi/uml/shapes){:target="_blank"} | SHACL shapes for relationship domain/range and element property constraints |
| [`uml-tax.ttl`](https://meta.linked.archi/uml/tax){:target="_blank"} | SKOS taxonomy classifying metaclasses by diagram type and by category |
| [`uml-viewpoints.ttl`](https://meta.linked.archi/uml/viewpoints){:target="_blank"} | All 14 UML diagram types as [`arch:Viewpoint`](https://meta.linked.archi/core#Viewpoint){:target="_blank"} instances |
| ~~`uml-reference-data.ttl`~~ | Retired in 0.2.0 — the nine UML enumerations are now named individuals in [`uml-onto.ttl`](https://meta.linked.archi/uml/onto){:target="_blank"}, grouped for navigation in [`uml-tax.ttl`](https://meta.linked.archi/uml/tax){:target="_blank"} |
| `README.md` | Module overview, ODM mapping table, cross-language integration |

---

## 4. Architecture and Class Hierarchy

### 4.1 Abstract Metaclass Hierarchy

The ontology mirrors the UML 2.5.1 metaclass hierarchy from Chapters 7-11:

```mermaid
flowchart TD
    archEl["arch:Element"]
    umlEl["uml:Element"]
    NE["uml:NamedElement"]
    NS["uml:Namespace"]
    TE["uml:TypedElement"]
    RE["uml:RedefinableElement"]
    PE["uml:PackageableElement"]
    Ty["uml:Type"]
    Cl["uml:Classifier"]
    SC["uml:StructuredClassifier"]
    EC["uml:EncapsulatedClassifier"]
    BC["uml:BehavioredClassifier"]
    CC["(concrete classifiers)"]

    archEl --> umlEl --> NE
    NE --> NS & TE & RE & PE
    PE --> Ty --> Cl
    Cl --> SC & BC & CC
    SC --> EC
```

### 4.2 Concrete Classifiers

| Category | Classes | UML Chapter |
|---|---|---|
| Simple Classifiers | [Class](https://meta.linked.archi/uml/onto#Class){:target="_blank"}, [Interface](https://meta.linked.archi/uml/onto#Interface){:target="_blank"}, [DataType](https://meta.linked.archi/uml/onto#DataType){:target="_blank"}, [PrimitiveType](https://meta.linked.archi/uml/onto#PrimitiveType){:target="_blank"}, [Enumeration](https://meta.linked.archi/uml/onto#Enumeration){:target="_blank"}, [Signal](https://meta.linked.archi/uml/onto#Signal){:target="_blank"} | Ch. 10 |
| Structured Classifiers | [Component](https://meta.linked.archi/uml/onto#Component){:target="_blank"}, [Port](https://meta.linked.archi/uml/onto#Port){:target="_blank"}, [Connector](https://meta.linked.archi/uml/onto#Connector){:target="_blank"}, [Collaboration](https://meta.linked.archi/uml/onto#Collaboration){:target="_blank"} | Ch. 11 |
| Packages | [Package](https://meta.linked.archi/uml/onto#Package){:target="_blank"}, [Model](https://meta.linked.archi/uml/onto#Model){:target="_blank"}, [Profile](https://meta.linked.archi/uml/onto#Profile){:target="_blank"}, [Stereotype](https://meta.linked.archi/uml/onto#Stereotype){:target="_blank"} | Ch. 12 |
| Use Cases | [Actor](https://meta.linked.archi/uml/onto#Actor){:target="_blank"}, [UseCase](https://meta.linked.archi/uml/onto#UseCase){:target="_blank"}, [ExtensionPoint](https://meta.linked.archi/uml/onto#ExtensionPoint){:target="_blank"} | Ch. 18 |
| Deployments | [Node](https://meta.linked.archi/uml/onto#Node){:target="_blank"}, [Device](https://meta.linked.archi/uml/onto#Device){:target="_blank"}, [ExecutionEnvironment](https://meta.linked.archi/uml/onto#ExecutionEnvironment){:target="_blank"}, [Artifact](https://meta.linked.archi/uml/onto#Artifact){:target="_blank"}, [DeploymentSpecification](https://meta.linked.archi/uml/onto#DeploymentSpecification){:target="_blank"} | Ch. 19 |
| Common Behavior | [Behavior](https://meta.linked.archi/uml/onto#Behavior){:target="_blank"}, [Event](https://meta.linked.archi/uml/onto#Event){:target="_blank"}, [Trigger](https://meta.linked.archi/uml/onto#Trigger){:target="_blank"}, [OpaqueBehavior](https://meta.linked.archi/uml/onto#OpaqueBehavior){:target="_blank"}, [FunctionBehavior](https://meta.linked.archi/uml/onto#FunctionBehavior){:target="_blank"} | Ch. 13 |
| Activities | [Activity](https://meta.linked.archi/uml/onto#Activity){:target="_blank"}, [Action](https://meta.linked.archi/uml/onto#Action){:target="_blank"}, [ControlNode](https://meta.linked.archi/uml/onto#ControlNode){:target="_blank"} ([Initial](https://meta.linked.archi/uml/onto#InitialNode){:target="_blank"}, [Final](https://meta.linked.archi/uml/onto#FinalNode){:target="_blank"}, [Decision](https://meta.linked.archi/uml/onto#DecisionNode){:target="_blank"}, [Merge](https://meta.linked.archi/uml/onto#MergeNode){:target="_blank"}, [Fork](https://meta.linked.archi/uml/onto#ForkNode){:target="_blank"}, [Join](https://meta.linked.archi/uml/onto#JoinNode){:target="_blank"}), [ObjectNode](https://meta.linked.archi/uml/onto#ObjectNode){:target="_blank"}, [ActivityPartition](https://meta.linked.archi/uml/onto#ActivityPartition){:target="_blank"} | Ch. 15-16 |
| State Machines | [StateMachine](https://meta.linked.archi/uml/onto#StateMachine){:target="_blank"}, [State](https://meta.linked.archi/uml/onto#State){:target="_blank"}, [FinalState](https://meta.linked.archi/uml/onto#FinalState){:target="_blank"}, [Pseudostate](https://meta.linked.archi/uml/onto#Pseudostate){:target="_blank"}, [Region](https://meta.linked.archi/uml/onto#Region){:target="_blank"}, [Transition](https://meta.linked.archi/uml/onto#Transition){:target="_blank"} | Ch. 14 |
| Interactions | [Interaction](https://meta.linked.archi/uml/onto#Interaction){:target="_blank"}, [Lifeline](https://meta.linked.archi/uml/onto#Lifeline){:target="_blank"}, [Message](https://meta.linked.archi/uml/onto#Message){:target="_blank"}, [MessageOccurrenceSpecification](https://meta.linked.archi/uml/onto#MessageOccurrenceSpecification){:target="_blank"}, [OccurrenceSpecification](https://meta.linked.archi/uml/onto#OccurrenceSpecification){:target="_blank"}, [InteractionFragment](https://meta.linked.archi/uml/onto#InteractionFragment){:target="_blank"}, [MessageEnd](https://meta.linked.archi/uml/onto#MessageEnd){:target="_blank"}, [CombinedFragment](https://meta.linked.archi/uml/onto#CombinedFragment){:target="_blank"}, [InteractionOperand](https://meta.linked.archi/uml/onto#InteractionOperand){:target="_blank"}, [InteractionUse](https://meta.linked.archi/uml/onto#InteractionUse){:target="_blank"}, [ExecutionSpecification](https://meta.linked.archi/uml/onto#ExecutionSpecification){:target="_blank"}, [BehaviorExecutionSpecification](https://meta.linked.archi/uml/onto#BehaviorExecutionSpecification){:target="_blank"}, [StateInvariant](https://meta.linked.archi/uml/onto#StateInvariant){:target="_blank"}, [GeneralOrdering](https://meta.linked.archi/uml/onto#GeneralOrdering){:target="_blank"}, [Gate](https://meta.linked.archi/uml/onto#Gate){:target="_blank"}, [InteractionConstraint](https://meta.linked.archi/uml/onto#InteractionConstraint){:target="_blank"}, [DestructionOccurrenceSpecification](https://meta.linked.archi/uml/onto#DestructionOccurrenceSpecification){:target="_blank"}, [Continuation](https://meta.linked.archi/uml/onto#Continuation){:target="_blank"} | Ch. 17 |
| Information Flows | [InformationItem](https://meta.linked.archi/uml/onto#InformationItem){:target="_blank"}, [InformationFlow](https://meta.linked.archi/uml/onto#InformationFlow){:target="_blank"} | Ch. 20 |

### 4.3 How UML Metaclass Categories Map to OWL

**Classifiers** — every UML metaclass becomes an `owl:Class` with `rdfs:subClassOf` reflecting the UML generalization hierarchy:

```turtle
uml:Component
    a               owl:Class ;
    rdfs:subClassOf uml:Class ;          # UML: Component specializes Class
    skos:prefLabel  "Component"@en ;
    skos:definition '''A Component represents a modular part of a system...'''@en ;
    dcterms:source       <https://www.omg.org/spec/UML/2.5.1/> ;
.
```

**Attributes** — UML metaclass attributes become `owl:DatatypeProperty` declarations:

```turtle
uml:isAbstract
    a               owl:DatatypeProperty ;
    skos:prefLabel  "Is Abstract"@en ;
    arch:domainIncludes uml:Classifier ;
    rdfs:range      xsd:boolean ;
.
```

Note: We use `arch:domainIncludes` rather than `rdfs:domain` ([DD-8](../design-decisions.md#dd-8-domainincludes-rangeincludes-instead-of-rdfsdomain-rdfsrange), [Domain & Range Guide](../domain-range-guide.md)) to avoid unintended inference.

**Packages** — in Linked.Archi, the entire UML metamodel is a single ontology file (`uml-onto.ttl`) because we are representing the metamodel itself, not individual UML models. When converting actual UML models to RDF, each UML Package in the model could become a named graph or a separate ontology file.

**Enumerations** — Linked.Archi uses SKOS concept schemes (DD-7) as the primary mechanism because they support:
- Hierarchical organization of values
- Multilingual labels
- Notation symbols (e.g., `+` for public, `-` for private)
- Independent versioning of the value sets

Each value is a named individual declared in `uml-onto.ttl` — the same file as the class that types it — following the repository's [closed enumeration pattern](../design-decisions.md#the-closed-enumeration-pattern). The class is closed with `owl:oneOf` over exactly those individuals, and the individual is simultaneously a `skos:Concept`, so one load of the ontology gives you the vocabulary, the values and their closure:

```turtle
## uml-onto.ttl
uml:VisibilityKind
    a               owl:Class ;
    skos:prefLabel  "Visibility Kind"@en ;
    owl:oneOf       ( uml:Public uml:Private uml:Protected uml:PackageVisibility ) ;
.

uml:Public a owl:NamedIndividual, uml:VisibilityKind, skos:Concept ;
    skos:prefLabel  "public"@en ;
    skos:notation   "+" ;
    skos:definition "The NamedElement is visible to all elements that can access the Namespace."@en ;
    skos:broader    umltax:VisibilityKinds ;
    skos:inScheme   <https://meta.linked.archi/uml/tax#> ;
.
```

Navigation lives in the taxonomy, which points at the individuals with `skos:narrower` exactly as its diagram-type dimension points at metaclasses:

```turtle
## uml-tax.ttl
:VisibilityKinds
    a skos:Concept ; skos:broader :ByEnumerationValue ;
    skos:prefLabel "Visibility Kinds"@en ;
    skos:inScheme <https://meta.linked.archi/uml/tax#> ;
    skos:narrower uml:Public, uml:Private, uml:Protected, uml:PackageVisibility ;
.
```

There is no `uml-reference-data.ttl`. It was retired in 0.2.0: a separate document would have held a second IRI for every value, and the enumerations are closed by the specification, so there is nothing for an adopter to extend there.

This is not punning ([DD-6](../design-decisions.md#dd-6-no-punning-owl-classes-and-skos-taxonomies-stay-separate)): the enumeration class (`uml:VisibilityKind`), its values (`uml:Public` …) and the taxonomy concept that groups them (`umltax:VisibilityKinds`) are three distinct IRIs in three distinct roles.

**Why `owl:oneOf` here:** UML Enumerations are closed by the specification — only the OMG can add a literal to `MessageSort`. That is the condition under which Linked.Archi adds closure on top of SKOS. Value sets an adopter is expected to extend (lifecycle states, environment types) stay pure SKOS in a reference-data document.

**What this buys:** `uml:messageSort` declares `arch:rangeIncludes uml:MessageSort` instead of the uninformative `skos:Concept`, so a modelling tool can generate a value picker from the ontology; and `uml-shapes.ttl` constrains each attribute with `sh:class`, so `uml:messageSort uml:Public` — a value from the wrong enumeration — is now a validation error rather than a silently accepted triple.

**One rename:** the VisibilityKind literal `package` is `uml:PackageVisibility`, because `uml:Package` is the metaclass. The specification's literal is carried by `skos:prefLabel`. The Pseudostate, Transition and Connector kinds keep suffixes (`uml:InitialPseudostate`, `uml:ExternalTransition`, `uml:AssemblyConnector`) for the same reason.

The enumeration classes are deliberately not `rdfs:subClassOf uml:EnumerationLiteral`. That class is a `uml:NamedElement`, hence an `arch:Element`, and typing enumeration values as architecture elements would drag them into element queries and modelling palettes. `uml:Enumeration` and `uml:EnumerationLiteral` stay reserved for user-defined enumerations appearing inside an M1 UML model.

---

## 5. Relationship Modelling

### 5.1 The 14 Relationship Types

All UML relationship types follow the Linked.Archi three-declaration pattern (DD-10):

| Unqualified Predicate | Qualified Class | Qualified Predicate | UML Source |
|---|---|---|---|
| [`uml:associatedWith`](https://meta.linked.archi/uml/onto#associatedWith){:target="_blank"} | [`uml:Association`](https://meta.linked.archi/uml/onto#Association){:target="_blank"} | [`uml:qualifiedAssociation`](https://meta.linked.archi/uml/onto#qualifiedAssociation){:target="_blank"} | §11.5 |
| [`uml:aggregates`](https://meta.linked.archi/uml/onto#aggregates){:target="_blank"} | [`uml:Aggregation`](https://meta.linked.archi/uml/onto#Aggregation){:target="_blank"} | [`uml:qualifiedAggregation`](https://meta.linked.archi/uml/onto#qualifiedAggregation){:target="_blank"} | §11.5 (shared) |
| [`uml:composedOf`](https://meta.linked.archi/uml/onto#composedOf){:target="_blank"} | [`uml:Composition`](https://meta.linked.archi/uml/onto#Composition){:target="_blank"} | [`uml:qualifiedComposition`](https://meta.linked.archi/uml/onto#qualifiedComposition){:target="_blank"} | §11.5 (composite) |
| [`uml:generalizes`](https://meta.linked.archi/uml/onto#generalizes){:target="_blank"} | [`uml:Generalization`](https://meta.linked.archi/uml/onto#Generalization){:target="_blank"} | [`uml:qualifiedGeneralization`](https://meta.linked.archi/uml/onto#qualifiedGeneralization){:target="_blank"} | §9.7 |
| [`uml:realizes`](https://meta.linked.archi/uml/onto#realizes){:target="_blank"} | [`uml:Realization`](https://meta.linked.archi/uml/onto#Realization){:target="_blank"} | [`uml:qualifiedRealization`](https://meta.linked.archi/uml/onto#qualifiedRealization){:target="_blank"} | §7.7 |
| [`uml:realizesInterface`](https://meta.linked.archi/uml/onto#realizesInterface){:target="_blank"} | [`uml:InterfaceRealization`](https://meta.linked.archi/uml/onto#InterfaceRealization){:target="_blank"} | [`uml:qualifiedInterfaceRealization`](https://meta.linked.archi/uml/onto#qualifiedInterfaceRealization){:target="_blank"} | §10.4 |
| [`uml:dependsOn`](https://meta.linked.archi/uml/onto#dependsOn){:target="_blank"} | [`uml:Dependency`](https://meta.linked.archi/uml/onto#Dependency){:target="_blank"} | [`uml:qualifiedDependency`](https://meta.linked.archi/uml/onto#qualifiedDependency){:target="_blank"} | §7.7 |
| [`uml:uses`](https://meta.linked.archi/uml/onto#uses){:target="_blank"} | [`uml:Usage`](https://meta.linked.archi/uml/onto#Usage){:target="_blank"} | [`uml:qualifiedUsage`](https://meta.linked.archi/uml/onto#qualifiedUsage){:target="_blank"} | §7.7 |
| [`uml:abstracts`](https://meta.linked.archi/uml/onto#abstracts){:target="_blank"} | [`uml:Abstraction`](https://meta.linked.archi/uml/onto#Abstraction){:target="_blank"} | [`uml:qualifiedAbstraction`](https://meta.linked.archi/uml/onto#qualifiedAbstraction){:target="_blank"} | §7.7 |
| [`uml:includes`](https://meta.linked.archi/uml/onto#includes){:target="_blank"} | [`uml:Include`](https://meta.linked.archi/uml/onto#Include){:target="_blank"} | [`uml:qualifiedInclude`](https://meta.linked.archi/uml/onto#qualifiedInclude){:target="_blank"} | §18.2 |
| [`uml:extends`](https://meta.linked.archi/uml/onto#extends){:target="_blank"} | [`uml:Extend`](https://meta.linked.archi/uml/onto#Extend){:target="_blank"} | [`uml:qualifiedExtend`](https://meta.linked.archi/uml/onto#qualifiedExtend){:target="_blank"} | §18.2 |
| [`uml:deployedOn`](https://meta.linked.archi/uml/onto#deployedOn){:target="_blank"} | [`uml:Deployment`](https://meta.linked.archi/uml/onto#Deployment){:target="_blank"} | [`uml:qualifiedDeployment`](https://meta.linked.archi/uml/onto#qualifiedDeployment){:target="_blank"} | §19.2 |
| [`uml:importsPackage`](https://meta.linked.archi/uml/onto#importsPackage){:target="_blank"} | [`uml:PackageImport`](https://meta.linked.archi/uml/onto#PackageImport){:target="_blank"} | [`uml:qualifiedPackageImport`](https://meta.linked.archi/uml/onto#qualifiedPackageImport){:target="_blank"} | §12.2 |
| [`uml:mergesPackage`](https://meta.linked.archi/uml/onto#mergesPackage){:target="_blank"} | [`uml:PackageMerge`](https://meta.linked.archi/uml/onto#PackageMerge){:target="_blank"} | [`uml:qualifiedPackageMerge`](https://meta.linked.archi/uml/onto#qualifiedPackageMerge){:target="_blank"} | §12.2 |

### 5.2 Association Mapping Pattern

ODM maps `MOF::Association` to `owl:ObjectProperty`. However, UML Associations are richer than OWL properties — they have:
- Named association ends (member ends)
- Navigability
- Multiplicity on each end
- Aggregation kind (none, shared, composite)
- Association classes

The Linked.Archi three-declaration pattern handles this by making the Association a first-class `arch:QualifiedRelationship` resource that can carry all this metadata:

```turtle
# Schema level (in uml-onto.ttl)
uml:associatedWith
    a                    owl:ObjectProperty ;       # Unqualified predicate
    arch:domainIncludes  uml:Classifier ;
    arch:rangeIncludes   uml:Classifier ;
.

uml:Association
    a                    owl:Class ;
    rdfs:subClassOf      arch:QualifiedRelationship ;
    arch:unqualifiedForm uml:associatedWith ;       # Schema-level bridge
.

# Instance level (in model data)
ex:Customer uml:associatedWith ex:Order .           # Direct triple (SPARQL traversal)

ex:assoc-001 a uml:Association ;                    # Qualified resource (metadata)
    arch:source     ex:Customer ;
    arch:target     ex:Order ;
    skos:prefLabel  "places"@en ;                   # Association name
    uml:sourceMultiplicity "1" ;                    # Source end: one customer per order
    uml:targetMultiplicity "*" ;                    # Target end: any number of orders
    rdf:reifies     <<( ex:Customer uml:associatedWith ex:Order )>> ;
.
```

### 5.3 Relationship Hierarchy

UML relationship types form a hierarchy that is preserved in the ontology:

```mermaid
flowchart TD
    QR["arch:QualifiedRelationship"]
    Assoc["uml:Association"]
    Agg["uml:Aggregation (shared)"]
    Comp["uml:Composition (composite)"]
    Gen["uml:Generalization"]
    Real["uml:Realization"]
    IR["uml:InterfaceRealization"]
    Dep["uml:Dependency"]
    Usage["uml:Usage"]
    Abs["uml:Abstraction"]
    Inc["uml:Include"]
    Ext["uml:Extend"]
    Deploy["uml:Deployment"]
    PI["uml:PackageImport"]
    PM["uml:PackageMerge"]

    QR --> Assoc & Gen & Real & Dep & Inc & Ext & Deploy & PI & PM
    Assoc --> Agg & Comp
    Real --> IR
    Dep --> Usage & Abs
```

This hierarchy means SHACL shapes targeting `uml:Dependency` automatically apply to `uml:Usage` and `uml:Abstraction` instances.

---

## 6. SHACL Shapes (`uml-shapes.ttl`)

### 6.1 Relationship Domain/Range Shapes

Every relationship type has a SHACL NodeShape validating source and target types:

```turtle
:InterfaceRealizationShape
    a              sh:NodeShape ;
    sh:targetClass uml:InterfaceRealization ;
    sh:property [
        sh:path     arch:source ;
        sh:class    uml:BehavioredClassifier ;
        sh:minCount 1 ; sh:maxCount 1 ;
        sh:message  "InterfaceRealization source must be a BehavioredClassifier."@en ;
    ] ;
    sh:property [
        sh:path     arch:target ;
        sh:class    uml:Interface ;
        sh:minCount 1 ; sh:maxCount 1 ;
        sh:message  "InterfaceRealization target must be an Interface."@en ;
    ] ;
.
```

### 6.2 Element Property Shapes

Structural constraints on element properties:

- `NamedElementShape` — requires `skos:prefLabel`
- `ClassifierShape` — `uml:isAbstract` must be single boolean
- `PropertyShape` — `uml:lower`/`uml:upper` must be single integers
- `PortShape` — boolean flags (`isBehavior`, `isService`, `isConjugated`)

---

## 7. Taxonomy (`uml-tax.ttl`)

The SKOS taxonomy classifies UML metaclasses along two independent dimensions:

### 7.1 By Diagram Type (UML 2.5.1 Annex A)

```mermaid
flowchart TD
    UCS["&lt;uml/tax#&gt;  (ConceptScheme)"]
    BDT["ByDiagramType"]
    SD["StructuralDiagrams"]
    CD["ClassDiagram → Class, Interface, DataType, Enumeration"]
    CompD["ComponentDiagram → Component, Port, Connector"]
    PD["PackageDiagram → Package"]
    DD["DeploymentDiagram → Node, Device, ExecutionEnvironment, Artifact"]
    CSD["CompositeStructureDiagram → Collaboration"]
    OD["ObjectDiagram"]
    PrD["ProfileDiagram → Profile, Stereotype"]
    BD["BehavioralDiagrams"]
    UCD["UseCaseDiagram → Actor, UseCase"]
    AD["ActivityDiagram → Activity, Action, DecisionNode, ForkNode, JoinNode"]
    SMD["StateMachineDiagram → StateMachine, State, Transition"]
    SeqD["SequenceDiagram → Interaction, Lifeline, Message, CombinedFragment"]
    CommD["CommunicationDiagram"]
    TD["TimingDiagram"]
    IOD["InteractionOverviewDiagram"]
    BMC["ByMetaclassCategory"]
    Cls["Classifiers"]
    Rels["Relationships"]
    Beh["Behaviors"]
    Pkg["Packaging"]
    Depl["Deployment"]

    UCS --> BDT & BMC
    BDT --> SD & BD
    SD --> CD & CompD & PD & DD & CSD & OD & PrD
    BD --> UCD & AD & SMD & SeqD & CommD & TD & IOD
    BMC --> Cls & Rels & Beh & Pkg & Depl
```

### 7.2 SKOS vs OWL (Same Pattern as ArchiMate)

Following the same rationale as ArchiMate (AM-DD-1):
- **OWL classes** (`uml:Class`, `uml:Classifier`) define what things ARE — used by SHACL shapes
- **SKOS concepts** (`umltax:ClassDiagramConcept`) define how things are PRESENTED — used by tools

Linked via `rdfs:seeAlso` on each SKOS concept.

---

## 8. Viewpoints (`uml-viewpoints.ttl`)

All 14 UML diagram types are formalized as `arch:Viewpoint` instances:

### 8.1 Structural Viewpoints (7)

| Viewpoint | Included Concepts | Purpose | Concern |
|---|---|---|---|
| [Class Diagram](https://meta.linked.archi/uml/viewpoints#ClassDiagram){:target="_blank"} | [Class](https://meta.linked.archi/uml/onto#Class){:target="_blank"}, [Interface](https://meta.linked.archi/uml/onto#Interface){:target="_blank"}, [DataType](https://meta.linked.archi/uml/onto#DataType){:target="_blank"}, [Enumeration](https://meta.linked.archi/uml/onto#Enumeration){:target="_blank"}, [Property](https://meta.linked.archi/uml/onto#Property){:target="_blank"}, [Operation](https://meta.linked.archi/uml/onto#Operation){:target="_blank"} | Designing | Structure |
| [Object Diagram](https://meta.linked.archi/uml/viewpoints#ObjectDiagram){:target="_blank"} | [Class](https://meta.linked.archi/uml/onto#Class){:target="_blank"} | Informing | Structure |
| [Component Diagram](https://meta.linked.archi/uml/viewpoints#ComponentDiagram){:target="_blank"} | [Component](https://meta.linked.archi/uml/onto#Component){:target="_blank"}, [Interface](https://meta.linked.archi/uml/onto#Interface){:target="_blank"}, [Port](https://meta.linked.archi/uml/onto#Port){:target="_blank"}, [Connector](https://meta.linked.archi/uml/onto#Connector){:target="_blank"} | Designing | Structure, Dependency |
| [Deployment Diagram](https://meta.linked.archi/uml/viewpoints#DeploymentDiagram){:target="_blank"} | [Node](https://meta.linked.archi/uml/onto#Node){:target="_blank"}, [Device](https://meta.linked.archi/uml/onto#Device){:target="_blank"}, [ExecutionEnvironment](https://meta.linked.archi/uml/onto#ExecutionEnvironment){:target="_blank"}, [Artifact](https://meta.linked.archi/uml/onto#Artifact){:target="_blank"} | Designing | Deployment |
| [Package Diagram](https://meta.linked.archi/uml/viewpoints#PackageDiagram){:target="_blank"} | [Package](https://meta.linked.archi/uml/onto#Package){:target="_blank"}, [Model](https://meta.linked.archi/uml/onto#Model){:target="_blank"} | Designing | Structure, Dependency |
| [Composite Structure Diagram](https://meta.linked.archi/uml/viewpoints#CompositeStructureDiagram){:target="_blank"} | [Class](https://meta.linked.archi/uml/onto#Class){:target="_blank"}, [Port](https://meta.linked.archi/uml/onto#Port){:target="_blank"}, [Connector](https://meta.linked.archi/uml/onto#Connector){:target="_blank"}, [Collaboration](https://meta.linked.archi/uml/onto#Collaboration){:target="_blank"} | Designing | Structure |
| [Profile Diagram](https://meta.linked.archi/uml/viewpoints#ProfileDiagram){:target="_blank"} | [Profile](https://meta.linked.archi/uml/onto#Profile){:target="_blank"}, [Stereotype](https://meta.linked.archi/uml/onto#Stereotype){:target="_blank"} | Designing | Structure |

### 8.2 Behavioural Viewpoints (7)

| Viewpoint | Included Concepts | Purpose | Concern |
|---|---|---|---|
| [Use Case Diagram](https://meta.linked.archi/uml/viewpoints#UseCaseDiagram){:target="_blank"} | [Actor](https://meta.linked.archi/uml/onto#Actor){:target="_blank"}, [UseCase](https://meta.linked.archi/uml/onto#UseCase){:target="_blank"} | Informing | Stakeholder, Behavior |
| [Activity Diagram](https://meta.linked.archi/uml/viewpoints#ActivityDiagram){:target="_blank"} | [Activity](https://meta.linked.archi/uml/onto#Activity){:target="_blank"}, [Action](https://meta.linked.archi/uml/onto#Action){:target="_blank"}, [ControlNode](https://meta.linked.archi/uml/onto#ControlNode){:target="_blank"}, [ObjectNode](https://meta.linked.archi/uml/onto#ObjectNode){:target="_blank"}, [ActivityPartition](https://meta.linked.archi/uml/onto#ActivityPartition){:target="_blank"} | Designing | Behavior |
| [State Machine Diagram](https://meta.linked.archi/uml/viewpoints#StateMachineDiagram){:target="_blank"} | [StateMachine](https://meta.linked.archi/uml/onto#StateMachine){:target="_blank"}, [State](https://meta.linked.archi/uml/onto#State){:target="_blank"}, [Pseudostate](https://meta.linked.archi/uml/onto#Pseudostate){:target="_blank"}, [Region](https://meta.linked.archi/uml/onto#Region){:target="_blank"}, [Transition](https://meta.linked.archi/uml/onto#Transition){:target="_blank"} | Designing | Behavior |
| [Sequence Diagram](https://meta.linked.archi/uml/viewpoints#SequenceDiagram){:target="_blank"} | [Interaction](https://meta.linked.archi/uml/onto#Interaction){:target="_blank"}, [Lifeline](https://meta.linked.archi/uml/onto#Lifeline){:target="_blank"}, [Message](https://meta.linked.archi/uml/onto#Message){:target="_blank"}, [CombinedFragment](https://meta.linked.archi/uml/onto#CombinedFragment){:target="_blank"}, [ExecutionSpecification](https://meta.linked.archi/uml/onto#ExecutionSpecification){:target="_blank"} | Designing | Behavior, Integration |
| [Communication Diagram](https://meta.linked.archi/uml/viewpoints#CommunicationDiagram){:target="_blank"} | [Interaction](https://meta.linked.archi/uml/onto#Interaction){:target="_blank"}, [Lifeline](https://meta.linked.archi/uml/onto#Lifeline){:target="_blank"}, [Message](https://meta.linked.archi/uml/onto#Message){:target="_blank"} | Designing | Behavior, Integration |
| [Timing Diagram](https://meta.linked.archi/uml/viewpoints#TimingDiagram){:target="_blank"} | [Interaction](https://meta.linked.archi/uml/onto#Interaction){:target="_blank"}, [Lifeline](https://meta.linked.archi/uml/onto#Lifeline){:target="_blank"}, [State](https://meta.linked.archi/uml/onto#State){:target="_blank"} | Designing | Behavior |
| [Interaction Overview Diagram](https://meta.linked.archi/uml/viewpoints#InteractionOverviewDiagram){:target="_blank"} | [Interaction](https://meta.linked.archi/uml/onto#Interaction){:target="_blank"}, [InteractionUse](https://meta.linked.archi/uml/onto#InteractionUse){:target="_blank"} | Designing | Behavior |

---

## 9. Enumeration Value Sets (`uml-onto.ttl` + `uml-tax.ttl`)

Nine UML enumerations (ODM Annex D.3.9). Each is an `owl:Class` closed with `owl:oneOf` in `uml-onto.ttl`; its values are named individuals in the same file, grouped under `umltax:ByEnumerationValue` in the taxonomy. The carrier property is the attribute that takes the value in a model.

| Enumeration | UML Source | Carrier property | Values |
|---|---|---|---|
| [VisibilityKind](https://meta.linked.archi/uml/onto#VisibilityKind){:target="_blank"} | §7.4 | [`uml:visibility`](https://meta.linked.archi/uml/onto#visibility){:target="_blank"} | [public](https://meta.linked.archi/uml/onto#Public){:target="_blank"} (+), [private](https://meta.linked.archi/uml/onto#Private){:target="_blank"} (-), [protected](https://meta.linked.archi/uml/onto#Protected){:target="_blank"} (#), [package](https://meta.linked.archi/uml/onto#PackageVisibility){:target="_blank"} (~) — the last is [`uml:PackageVisibility`](https://meta.linked.archi/uml/onto#PackageVisibility){:target="_blank"} |
| [AggregationKind](https://meta.linked.archi/uml/onto#AggregationKind){:target="_blank"} | §9.5 | [`uml:aggregationKind`](https://meta.linked.archi/uml/onto#aggregationKind){:target="_blank"} | [none](https://meta.linked.archi/uml/onto#None){:target="_blank"}, [shared](https://meta.linked.archi/uml/onto#Shared){:target="_blank"}, [composite](https://meta.linked.archi/uml/onto#Composite){:target="_blank"} |
| [ParameterDirectionKind](https://meta.linked.archi/uml/onto#ParameterDirectionKind){:target="_blank"} | §9.4 | [`uml:parameterDirection`](https://meta.linked.archi/uml/onto#parameterDirection){:target="_blank"} | [in](https://meta.linked.archi/uml/onto#In){:target="_blank"}, [out](https://meta.linked.archi/uml/onto#Out){:target="_blank"}, [inout](https://meta.linked.archi/uml/onto#InOut){:target="_blank"}, [return](https://meta.linked.archi/uml/onto#Return){:target="_blank"} |
| [MessageSort](https://meta.linked.archi/uml/onto#MessageSort){:target="_blank"} | §17.4 | [`uml:messageSort`](https://meta.linked.archi/uml/onto#messageSort){:target="_blank"} | [synchCall](https://meta.linked.archi/uml/onto#SynchCall){:target="_blank"}, [asynchCall](https://meta.linked.archi/uml/onto#AsynchCall){:target="_blank"}, [asynchSignal](https://meta.linked.archi/uml/onto#AsynchSignal){:target="_blank"}, [createMessage](https://meta.linked.archi/uml/onto#CreateMessage){:target="_blank"}, [deleteMessage](https://meta.linked.archi/uml/onto#DeleteMessage){:target="_blank"}, [reply](https://meta.linked.archi/uml/onto#Reply){:target="_blank"} |
| [MessageKind](https://meta.linked.archi/uml/onto#MessageKind){:target="_blank"} | §17.4 | [`uml:messageKind`](https://meta.linked.archi/uml/onto#messageKind){:target="_blank"} | [complete](https://meta.linked.archi/uml/onto#Complete){:target="_blank"}, [lost](https://meta.linked.archi/uml/onto#Lost){:target="_blank"}, [found](https://meta.linked.archi/uml/onto#Found){:target="_blank"}, [unknown](https://meta.linked.archi/uml/onto#Unknown){:target="_blank"} |
| [PseudostateKind](https://meta.linked.archi/uml/onto#PseudostateKind){:target="_blank"} | §14.3 | [`uml:pseudostateKind`](https://meta.linked.archi/uml/onto#pseudostateKind){:target="_blank"} | [initial](https://meta.linked.archi/uml/onto#InitialPseudostate){:target="_blank"}, [deepHistory](https://meta.linked.archi/uml/onto#DeepHistory){:target="_blank"}, [shallowHistory](https://meta.linked.archi/uml/onto#ShallowHistory){:target="_blank"}, [join](https://meta.linked.archi/uml/onto#JoinPseudostate){:target="_blank"}, [fork](https://meta.linked.archi/uml/onto#ForkPseudostate){:target="_blank"}, [junction](https://meta.linked.archi/uml/onto#JunctionPseudostate){:target="_blank"}, [choice](https://meta.linked.archi/uml/onto#ChoicePseudostate){:target="_blank"}, [entryPoint](https://meta.linked.archi/uml/onto#EntryPoint){:target="_blank"}, [exitPoint](https://meta.linked.archi/uml/onto#ExitPoint){:target="_blank"}, [terminate](https://meta.linked.archi/uml/onto#Terminate){:target="_blank"} |
| [TransitionKind](https://meta.linked.archi/uml/onto#TransitionKind){:target="_blank"} | §14.2 | [`uml:transitionKind`](https://meta.linked.archi/uml/onto#transitionKind){:target="_blank"} | [external](https://meta.linked.archi/uml/onto#ExternalTransition){:target="_blank"}, [internal](https://meta.linked.archi/uml/onto#InternalTransition){:target="_blank"}, [local](https://meta.linked.archi/uml/onto#LocalTransition){:target="_blank"} |
| [InteractionOperatorKind](https://meta.linked.archi/uml/onto#InteractionOperatorKind){:target="_blank"} | §17.6 | [`uml:interactionOperator`](https://meta.linked.archi/uml/onto#interactionOperator){:target="_blank"} | [alt](https://meta.linked.archi/uml/onto#Alt){:target="_blank"}, [opt](https://meta.linked.archi/uml/onto#Opt){:target="_blank"}, [loop](https://meta.linked.archi/uml/onto#Loop){:target="_blank"}, [break](https://meta.linked.archi/uml/onto#Break){:target="_blank"}, [par](https://meta.linked.archi/uml/onto#Par){:target="_blank"}, [seq](https://meta.linked.archi/uml/onto#Seq){:target="_blank"}, [strict](https://meta.linked.archi/uml/onto#Strict){:target="_blank"}, [critical](https://meta.linked.archi/uml/onto#Critical){:target="_blank"}, [neg](https://meta.linked.archi/uml/onto#Neg){:target="_blank"}, [assert](https://meta.linked.archi/uml/onto#Assert){:target="_blank"}, [ignore](https://meta.linked.archi/uml/onto#Ignore){:target="_blank"}, [consider](https://meta.linked.archi/uml/onto#Consider){:target="_blank"} |
| [ConnectorKind](https://meta.linked.archi/uml/onto#ConnectorKind){:target="_blank"} | §11.2 | [`uml:connectorKind`](https://meta.linked.archi/uml/onto#connectorKind){:target="_blank"} | [assembly](https://meta.linked.archi/uml/onto#AssemblyConnector){:target="_blank"}, [delegation](https://meta.linked.archi/uml/onto#DelegationConnector){:target="_blank"} |

Three of these attributes are called simply `kind` in the specification (Pseudostate, Transition, Connector). They are disambiguated in RDF because a single `uml:kind` predicate would carry three unrelated value sets, which no SHACL shape or tool palette could interpret without knowing the subject's type first.

Every value is reachable from `uml-onto.ttl` and constrained in `uml-shapes.ttl`. Before 0.2.0 the values lived in a separate `uml-reference-data.ttl` as bare `skos:Concept` instances, five of the nine enumerations had no carrier property at all, and `uml:visibility` was a plain string attribute — which left those value sets unusable in practice.

```sparql
# All values of a given enumeration, with labels
SELECT ?value ?label WHERE {
    ?value a uml:MessageSort ;
           skos:prefLabel ?label .
}

# Or via the taxonomy, for a palette or value picker
SELECT ?group ?value ?label WHERE {
    ?group skos:broader umltax:ByEnumerationValue ;
           skos:narrower ?value .
    ?value skos:prefLabel ?label .
}
```

---

## 10. Alignment (`uml-alignment.ttl`)

Explicit alignment axioms mapping UML metaclasses to Linked.Archi core types:

```turtle
# Structural elements → arch:Element
uml:Class                rdfs:subClassOf arch:Element .
uml:Interface            rdfs:subClassOf arch:Element .
uml:Component            rdfs:subClassOf arch:Element .
uml:Node                 rdfs:subClassOf arch:Element .
uml:Actor                rdfs:subClassOf arch:Element .
uml:Activity             rdfs:subClassOf arch:Element .
uml:StateMachine         rdfs:subClassOf arch:Element .
uml:Interaction          rdfs:subClassOf arch:Element .
...

# Relationship metaclasses → arch:QualifiedRelationship
uml:Association          rdfs:subClassOf arch:QualifiedRelationship .
uml:Generalization       rdfs:subClassOf arch:QualifiedRelationship .
uml:Dependency           rdfs:subClassOf arch:QualifiedRelationship .
uml:Transition           rdfs:subClassOf arch:QualifiedRelationship .
uml:ControlFlow          rdfs:subClassOf arch:QualifiedRelationship .
...
```

This enables queries like `?x a arch:Element` to find UML elements alongside ArchiMate, C4, and BPMN elements.

---

## 11. Cross-Language Integration

Integration happens at two levels that are easy to conflate. **Type-level** correspondence relates
one language's *classes* to another's, and is authored once per language pair. **Instance-level**
correspondence relates two *nodes* that describe the same real-world thing, and is authored per
pair of nodes. They use different predicates, and a mechanism from one level is wrong at the other.

### 11.1 Type-Level Mapping Points

The correspondence between classes is a SKOS mapping assertion, chosen by how far the two concepts'
scopes actually overlap. `skos:closeMatch` is the working default; `skos:relatedMatch` is the honest
answer wherever the abstractions differ in kind, which across UML and ArchiMate is often:

| UML Concept | ArchiMate | C4 | Backstage | Type-level correspondence |
|---|---|---|---|---|
| [`uml:Component`](https://meta.linked.archi/uml/onto#Component){:target="_blank"} | [`am:ApplicationComponent`](https://meta.linked.archi/archimate3/onto#ApplicationComponent){:target="_blank"} | [`c4:Container`](https://meta.linked.archi/c4/onto#Container){:target="_blank"} / [`c4:Component`](https://meta.linked.archi/c4/onto#Component){:target="_blank"} | [`bs:Component`](https://meta.linked.archi/backstage/onto#Component){:target="_blank"} | `skos:closeMatch` |
| [`uml:Interface`](https://meta.linked.archi/uml/onto#Interface){:target="_blank"} | [`am:ApplicationInterface`](https://meta.linked.archi/archimate3/onto#ApplicationInterface){:target="_blank"} | — | [`bs:API`](https://meta.linked.archi/backstage/onto#API){:target="_blank"} | `skos:closeMatch` — a UML interface is a set of operations; an ArchiMate interface is a point of access |
| [`uml:Node`](https://meta.linked.archi/uml/onto#Node){:target="_blank"} | [`am:Node`](https://meta.linked.archi/archimate3/onto#Node){:target="_blank"} | [`structurizr:DeploymentNode`](https://meta.linked.archi/c4/structurizr#DeploymentNode){:target="_blank"} | [`bs:Resource`](https://meta.linked.archi/backstage/onto#Resource){:target="_blank"} | `skos:closeMatch` |
| [`uml:Actor`](https://meta.linked.archi/uml/onto#Actor){:target="_blank"} | [`am:BusinessActor`](https://meta.linked.archi/archimate3/onto#BusinessActor){:target="_blank"} / [`am:BusinessRole`](https://meta.linked.archi/archimate3/onto#BusinessRole){:target="_blank"} | [`c4:Person`](https://meta.linked.archi/c4/onto#Person){:target="_blank"} | [`bs:User`](https://meta.linked.archi/backstage/onto#User){:target="_blank"} | `skos:relatedMatch` — a UML actor is a role external to the system, so [`am:BusinessRole`](https://meta.linked.archi/archimate3/onto#BusinessRole){:target="_blank"} is often the closer fit |
| [`uml:Package`](https://meta.linked.archi/uml/onto#Package){:target="_blank"} | — | [`c4:SoftwareSystem`](https://meta.linked.archi/c4/onto#SoftwareSystem){:target="_blank"} | [`bs:System`](https://meta.linked.archi/backstage/onto#System){:target="_blank"} | `skos:relatedMatch` — a package is a namespace; a system is an ownership and deployment boundary |
| [`uml:Artifact`](https://meta.linked.archi/uml/onto#Artifact){:target="_blank"} | [`am:Artifact`](https://meta.linked.archi/archimate3/onto#Artifact){:target="_blank"} | — | — | `skos:closeMatch` |
| [`uml:Activity`](https://meta.linked.archi/uml/onto#Activity){:target="_blank"} | [`am:BusinessProcess`](https://meta.linked.archi/archimate3/onto#BusinessProcess){:target="_blank"} | — | — | `skos:relatedMatch` — control-flow behaviour against business behaviour, at different granularities |

`skos:exactMatch` is deliberately absent from that column. It claims the two concepts coincide in
scope, and no pairing above survives that test — which is the normal state of affairs across
notations that model at different levels and for different concerns. Nor is `owl:equivalentClass`
used: it would make a reasoner treat the classes as interchangeable, pulling entailment into the
everyday query path for a correspondence that is an editorial judgement.

These assertions belong in a `crossmappings/uml-archimate.ttl` document, which both languages' manifests
would list with `arch:crossLanguageMappings` — not in the ontology itself, and never in converter output. See
[Authoring cross-language mappings](../authoring-crossmappings.md).

### 11.1.1 Instance-Level Integration

Relating two *nodes* is a separate decision with three strategies, in order of preference:

1. **One IRI.** Where the same team owns both representations, use one IRI in both and there is
   nothing to link. Cheapest and least error-prone; the earlier "Same IRI" advice was pointing at
   this, and it remains the best answer when it is available.
2. **`skos:exactMatch`.** The default when two sources independently describe the same system. It
   asserts interchangeability for querying without asserting logical identity, carries no OWL
   entailment, and each node keeps its own types and properties.
3. **`owl:sameAs`.** Reserved for the documented subset where the two IRIs are confirmed to denote
   one individual *and* a full property merge is wanted. A wrong `owl:sameAs` silently corrupts
   every downstream query.

Decide between 2 and 3 with the substitutability test: could a reasoner safely replace one IRI with
the other everywhere, forever? If yes, `owl:sameAs`; otherwise `skos:exactMatch`. Most UML pairings
fail it, because a UML model describes design-time structure while the other source describes a
running or architectural view of the same system. See
[DD-11](../design-decisions.md#dd-11-identity-mechanism-correspondence-vs-merge).

Note that `arch:refines` is not an identity mechanism at all. It says one concept adds detail to a
coarser one — the right term for a `uml:Activity` that elaborates an `am:BusinessProcess`, precisely
*because* they are not the same node.

### 11.2 Example — Multi-Language Query

Run this query to find deployment targets across UML, ArchiMate, and C4 in one pass:

```sparql
PREFIX uml:  <https://meta.linked.archi/uml/onto#>
PREFIX am:   <https://meta.linked.archi/archimate3/onto#>
PREFIX structurizr: <https://meta.linked.archi/c4/structurizr#>
PREFIX arch: <https://meta.linked.archi/core#>

# Find all deployment targets across UML, ArchiMate, and C4
SELECT ?target ?label ?language WHERE {
    {
        ?target a uml:Node ; skos:prefLabel ?label .
        BIND("UML" AS ?language)
    } UNION {
        ?target a am:Node ; skos:prefLabel ?label .
        BIND("ArchiMate" AS ?language)
    } UNION {
        ?target a structurizr:DeploymentNode ; skos:prefLabel ?label .
        BIND("C4" AS ?language)
    }
}
```

---

## 12. Metamodel Manifest (`uml-metamodel.ttl`)

The manifest aggregates all resources following DD-13:

```turtle
umlmm:UML2
    a                             arch:Metamodel ;
    arch:basedOnFramework         umlmm:UMLFramework ;
    arch:modelConcepts            <https://meta.linked.archi/uml/onto#> ;
    arch:formalRules              <https://meta.linked.archi/uml/shapes#> ;
    arch:formalRules              <https://meta.linked.archi/uml/suite#alignment> ;
    arch:architectureViewpoints   <https://meta.linked.archi/uml/viewpoints#> ;
    arch:conceptClassification    <https://meta.linked.archi/uml/tax#> ;
    arch:viewpointLibrary         umlvp:ViewpointCatalog ;
.
```

There is no `arch:referenceData` in the UML manifest. The enumeration value sets are closed by the specification, so they live in the ontology as named individuals and are classified by the taxonomy — see section 9.

The manifest also declares `arch:Framework` individuals for UML, MOF, and ODM — making the standards themselves discoverable in the knowledge graph.

---

## 13. Standards Traceability

Every class and property in the ontology carries `dcterms:source` pointing to the UML 2.5.1 specification. The ODM mapping rule applied is documented in `skos:definition` where relevant:

```turtle
uml:Class
    skos:definition '''A Class classifies a set of objects and specifies the features
that characterize the structure and behavior of those objects. ...
Maps to UML 2.5.1 §11.4 Class. ODM Annex D.3.3 maps UML Class to owl:Class.'''@en ;
    dcterms:source       <https://www.omg.org/spec/UML/2.5.1/> ;
    rdfs:seeAlso    <https://www.omg.org/spec/ODM/1.1/PDF> ;
.
```

---

## 14. Summary — The MOF↔OWL Equivalence in Practice

This ontology demonstrates that:

1. **RDF/OWL is not a peer of UML** — it is the layer below that enables UML models to participate in a knowledge graph
2. **The ODM mapping is well-defined** — every MOF construct has a prescribed OWL equivalent
3. **Linked.Archi conventions extend ODM** — the three-declaration pattern, SHACL shapes, and SKOS taxonomies add architecture-specific capabilities that ODM does not prescribe
4. **Cross-language integration works** — because all modelling languages share the same M3 substrate (OWL), their M1 instances (RDF triples) can coexist in one graph

The relationship between the layers:

```mermaid
flowchart TD
    M3["RDF/OWL (M3 — representation framework)"]
    M2["uml-onto.ttl (M2 — UML metamodel expressed in OWL)"]
    M1["Model data as RDF individuals (M1 — UML model instances)"]
    M0["The real world (M0)"]

    M3 --> M2 --> M1 --> M0
```

This is exactly what the `arch:Metamodel` definition in `core-onto.ttl` now states: RDF/OWL is the substrate, not a sibling of UML.

---

## 15. Sequence Diagram Modelling — From UML XMI to Linked.Archi RDF

This section provides a complete worked example of how a UML sequence diagram is represented in both the OMG XMI format and the Linked.Archi RDF format, with particular attention to how temporal ordering is captured.

### 15.1 The Example: Login Sequence

A simple authentication flow with three participants:

```mermaid
sequenceDiagram
    participant User
    participant AuthService
    participant Database

    User->>AuthService: authenticate(credentials)
    AuthService->>Database: validateCredentials(credentials)
    Database-->>AuthService: result
    AuthService-->>User: authToken
```

### 15.2 UML XMI Representation

In UML 2.5.1 XMI (`UML.xmi`, OMG ptc/18-01-01), the sequence diagram is serialised as an `Interaction` element. **Ordering is implicit in the XML document order** of `<fragment>` elements — the `fragment` property is `{ordered}` in the metamodel:

```xml
<packagedElement xmi:type="uml:Interaction" xmi:id="login-sd" name="Login">

  <!-- Lifelines (participants) -->
  <lifeline xmi:id="ll-user" name="user" represents="User"/>
  <lifeline xmi:id="ll-auth" name="authService" represents="AuthService"/>
  <lifeline xmi:id="ll-db"   name="database" represents="Database"/>

  <!-- Fragments — ORDER MATTERS (position = temporal sequence) -->
  <!-- Message 1: authenticate (User → AuthService) -->
  <fragment xmi:type="uml:MessageOccurrenceSpecification"
            xmi:id="mos1-send" covered="ll-user" message="msg1"/>
  <fragment xmi:type="uml:MessageOccurrenceSpecification"
            xmi:id="mos1-recv" covered="ll-auth" message="msg1"/>

  <!-- Message 2: validateCredentials (AuthService → Database) -->
  <fragment xmi:type="uml:MessageOccurrenceSpecification"
            xmi:id="mos2-send" covered="ll-auth" message="msg2"/>
  <fragment xmi:type="uml:MessageOccurrenceSpecification"
            xmi:id="mos2-recv" covered="ll-db"   message="msg2"/>

  <!-- Message 3: result (Database → AuthService, reply) -->
  <fragment xmi:type="uml:MessageOccurrenceSpecification"
            xmi:id="mos3-send" covered="ll-db"   message="msg3"/>
  <fragment xmi:type="uml:MessageOccurrenceSpecification"
            xmi:id="mos3-recv" covered="ll-auth" message="msg3"/>

  <!-- Message 4: authToken (AuthService → User, reply) -->
  <fragment xmi:type="uml:MessageOccurrenceSpecification"
            xmi:id="mos4-send" covered="ll-auth" message="msg4"/>
  <fragment xmi:type="uml:MessageOccurrenceSpecification"
            xmi:id="mos4-recv" covered="ll-user" message="msg4"/>

  <!-- Messages (the arrows) -->
  <message xmi:id="msg1" name="authenticate" messageSort="synchCall"
           sendEvent="mos1-send" receiveEvent="mos1-recv"/>
  <message xmi:id="msg2" name="validateCredentials" messageSort="synchCall"
           sendEvent="mos2-send" receiveEvent="mos2-recv"/>
  <message xmi:id="msg3" name="result" messageSort="reply"
           sendEvent="mos3-send" receiveEvent="mos3-recv"/>
  <message xmi:id="msg4" name="authToken" messageSort="reply"
           sendEvent="mos4-send" receiveEvent="mos4-recv"/>
</packagedElement>
```

**Key ordering mechanism in XMI:** The `<fragment>` elements appear in document order. `mos1-send` is first (position 1), `mos1-recv` is second (position 2), etc. This positional ordering IS the temporal ordering. The UML spec (§17.2, ptc-18-01-01.xmi line 10078) declares `Interaction::fragment` as `isOrdered="true"`.

### 15.3 Linked.Archi RDF Representation

In Linked.Archi, the same sequence diagram becomes RDF triples. Since RDF graphs have no inherent ordering, we use `uml:sequenceNumber` to capture the temporal position explicitly (see [UML-DD-9](design-decisions.md#uml-dd-9-sequence-ordering-via-integer-index-sequencenumber)):

```turtle
@prefix uml:  <https://meta.linked.archi/uml/onto#> .
@prefix arch: <https://meta.linked.archi/core#> .
@prefix skos: <http://www.w3.org/2004/02/skos/core#> .
@prefix ex:   <https://model.example.com/auth#> .

# ─── The Interaction (container) ───
ex:LoginInteraction
    a               uml:Interaction ;
    skos:prefLabel  "Login"@en ;
    uml:hasLifeline ex:ll-user, ex:ll-auth, ex:ll-db ;
    uml:hasMessage  ex:msg-authenticate, ex:msg-validate,
                    ex:msg-result, ex:msg-token ;
    uml:hasFragment ex:mos1-send, ex:mos1-recv, ex:mos2-send, ex:mos2-recv,
                    ex:mos3-send, ex:mos3-recv, ex:mos4-send, ex:mos4-recv ;
.

# ─── Lifelines (participants) ───
ex:ll-user
    a               uml:Lifeline ;
    skos:prefLabel  "user : User"@en ;
    uml:represents  ex:User ;
.

ex:ll-auth
    a               uml:Lifeline ;
    skos:prefLabel  "authService : AuthService"@en ;
    uml:represents  ex:AuthService ;
.

ex:ll-db
    a               uml:Lifeline ;
    skos:prefLabel  "database : Database"@en ;
    uml:represents  ex:Database ;
.

# ─── MessageOccurrenceSpecifications (ordered events) ───
# sequenceNumber defines the temporal ordering (equivalent to XMI document order)

ex:mos1-send a uml:MessageOccurrenceSpecification ;
    uml:covered        ex:ll-user ;
    uml:sequenceNumber 10 .

ex:mos1-recv a uml:MessageOccurrenceSpecification ;
    uml:covered        ex:ll-auth ;
    uml:sequenceNumber 20 .

ex:mos2-send a uml:MessageOccurrenceSpecification ;
    uml:covered        ex:ll-auth ;
    uml:sequenceNumber 30 .

ex:mos2-recv a uml:MessageOccurrenceSpecification ;
    uml:covered        ex:ll-db ;
    uml:sequenceNumber 40 .

ex:mos3-send a uml:MessageOccurrenceSpecification ;
    uml:covered        ex:ll-db ;
    uml:sequenceNumber 50 .

ex:mos3-recv a uml:MessageOccurrenceSpecification ;
    uml:covered        ex:ll-auth ;
    uml:sequenceNumber 60 .

ex:mos4-send a uml:MessageOccurrenceSpecification ;
    uml:covered        ex:ll-auth ;
    uml:sequenceNumber 70 .

ex:mos4-recv a uml:MessageOccurrenceSpecification ;
    uml:covered        ex:ll-user ;
    uml:sequenceNumber 80 .

# ─── Messages (the arrows) ───
ex:msg-authenticate
    a               uml:Message ;
    skos:prefLabel  "authenticate"@en ;
    uml:messageSort uml:SynchCall ;
    uml:sendEvent   ex:mos1-send ;
    uml:receiveEvent ex:mos1-recv ;
    uml:signature   ex:op-authenticate ;
.

ex:msg-validate
    a               uml:Message ;
    skos:prefLabel  "validateCredentials"@en ;
    uml:messageSort uml:SynchCall ;
    uml:sendEvent   ex:mos2-send ;
    uml:receiveEvent ex:mos2-recv ;
    uml:signature   ex:op-validateCredentials ;
.

ex:msg-result
    a               uml:Message ;
    skos:prefLabel  "result"@en ;
    uml:messageSort uml:Reply ;
    uml:sendEvent   ex:mos3-send ;
    uml:receiveEvent ex:mos3-recv ;
.

ex:msg-token
    a               uml:Message ;
    skos:prefLabel  "authToken"@en ;
    uml:messageSort uml:Reply ;
    uml:sendEvent   ex:mos4-send ;
    uml:receiveEvent ex:mos4-recv ;
.
```

### 15.4 How Ordering Works — Comparison

| Aspect | UML XMI | Linked.Archi RDF |
|--------|---------|-----------------|
| **Primary ordering** | Document order of `<fragment>` elements (implicit) | [`uml:sequenceNumber`](https://meta.linked.archi/uml/onto#sequenceNumber){:target="_blank"} integer on each fragment (explicit) |
| **Secondary ordering** | `GeneralOrdering` element with `before`/`after` attributes | [`uml:GeneralOrdering`](https://meta.linked.archi/uml/onto#GeneralOrdering){:target="_blank"} instance with [`uml:orderingBefore`](https://meta.linked.archi/uml/onto#orderingBefore){:target="_blank"}/[`uml:orderingAfter`](https://meta.linked.archi/uml/onto#orderingAfter){:target="_blank"} properties |
| **Message ordering** | Derived from fragment position of sendEvent | Derived: `ORDER BY` the `sequenceNumber` of the `sendEvent` |
| **Scope** | Per Interaction or InteractionOperand | Per Interaction or InteractionOperand (same) |
| **Insertion** | Requires rewriting XML (all subsequent elements shift) | Use gaps (10, 20, 30...) — insert at 15 without renumbering |

### 15.5 Querying Message Order in SPARQL

Run this query to retrieve the messages of an interaction in temporal order:

```sparql
PREFIX uml: <https://meta.linked.archi/uml/onto#>
PREFIX skos: <http://www.w3.org/2004/02/skos/core#>

# Get all messages in temporal order for a given Interaction
SELECT ?msg ?name ?sort ?fromLifeline ?toLifeline ?seq WHERE {
    <https://model.example.com/auth#LoginInteraction> uml:hasMessage ?msg .
    ?msg skos:prefLabel ?name ;
         uml:messageSort ?sortConcept ;
         uml:sendEvent ?se ;
         uml:receiveEvent ?re .
    ?sortConcept skos:prefLabel ?sort .
    ?se uml:covered ?fromLL ; uml:sequenceNumber ?seq .
    ?re uml:covered ?toLL .
    ?fromLL skos:prefLabel ?fromLifeline .
    ?toLL skos:prefLabel ?toLifeline .
}
ORDER BY ?seq
```

Result:

| msg | name | sort | fromLifeline | toLifeline | seq |
|-----|------|------|-------------|-----------|-----|
| ex:msg-authenticate | authenticate | synchCall | user : User | authService : AuthService | 10 |
| ex:msg-validate | validateCredentials | synchCall | authService : AuthService | database : Database | 30 |
| ex:msg-result | result | reply | database : Database | authService : AuthService | 50 |
| ex:msg-token | authToken | reply | authService : AuthService | user : User | 70 |

### 15.6 Extended Example: CombinedFragment (alt)

Adding an alternative fragment for authentication success/failure:

```turtle
# ─── CombinedFragment (alt) ───
ex:alt-auth-result
    a                    uml:CombinedFragment ;
    uml:interactionOperator uml:Alt ;
    uml:covered          ex:ll-user, ex:ll-auth, ex:ll-db ;
    uml:sequenceNumber   50 ;
    uml:hasOperand       ex:operand-success, ex:operand-failure ;
.

# ─── Operand 1: [credentials valid] ───
ex:operand-success
    a               uml:InteractionOperand ;
    uml:guard       "[credentials valid]" ;
    uml:hasFragment ex:mos-success-send, ex:mos-success-recv ;
.

ex:mos-success-send a uml:MessageOccurrenceSpecification ;
    uml:covered ex:ll-auth ; uml:sequenceNumber 10 .
ex:mos-success-recv a uml:MessageOccurrenceSpecification ;
    uml:covered ex:ll-user ; uml:sequenceNumber 20 .

ex:msg-success a uml:Message ;
    skos:prefLabel  "authToken"@en ;
    uml:messageSort uml:Reply ;
    uml:sendEvent   ex:mos-success-send ;
    uml:receiveEvent ex:mos-success-recv .

# ─── Operand 2: [credentials invalid] ───
ex:operand-failure
    a               uml:InteractionOperand ;
    uml:guard       "[credentials invalid]" ;
    uml:hasFragment ex:mos-failure-send, ex:mos-failure-recv ;
.

ex:mos-failure-send a uml:MessageOccurrenceSpecification ;
    uml:covered ex:ll-auth ; uml:sequenceNumber 10 .
ex:mos-failure-recv a uml:MessageOccurrenceSpecification ;
    uml:covered ex:ll-user ; uml:sequenceNumber 20 .

ex:msg-failure a uml:Message ;
    skos:prefLabel  "authError"@en ;
    uml:messageSort uml:Reply ;
    uml:sendEvent   ex:mos-failure-send ;
    uml:receiveEvent ex:mos-failure-recv .
```

Note how `sequenceNumber` is scoped to the container: the operands have their own numbering (10, 20) independent of the top-level Interaction's numbering.

### 15.7 GeneralOrdering Example

When explicit ordering between events on different lifelines is needed beyond what messages imply:

```turtle
# Explicit constraint: database commit must happen before auth token is sent
ex:ordering-commit-before-token
    a                  uml:GeneralOrdering ;
    skos:prefLabel     "commit before token"@en ;
    uml:orderingBefore ex:mos-db-commit ;
    uml:orderingAfter  ex:mos4-send ;
.
```

This is the RDF equivalent of the UML XMI `GeneralOrdering` element with `before` and `after` attributes pointing to OccurrenceSpecifications.

### 15.8 Visual Layer — RDF-First Canvas Modelling

The RDF examples above capture UML **abstract syntax** — the semantic model of what participants exist, what messages are exchanged, and in what order. This is intentionally separate from diagram layout.

If the sequence diagram is authored directly on an RDF-first canvas (rather than imported from XMI), the visual state is represented separately using the Linked.Archi core visualization vocabulary:

- `core-vis:ArchNode` instances for lifeline headers, activation bars, and fragment frames
- `core-vis:Link` instances for message arrows
- `core-vis:bounds` / `core-vis:points` for layout coordinates
- `arch:viewConformsToViewpoint umlvp:SequenceDiagram` to declare the diagram type

This separation follows the same principle as BPMN-DI vs BPMN abstract syntax: the semantic model (`uml-onto.ttl`) defines what the diagram *means*; the visual model (`core-vis`) defines how it *looks*. A future `uml-di` bridge module could map UMLDI concepts (such as `UMLInteractionDiagram` with `kind=sequence`) to the `core-vis` vocabulary, but this is not part of the current UML ontology scope.

See [UML-DD-2](design-decisions.md#uml-dd-2-selective-metaclass-coverage) for the rationale on excluding UML Diagram Interchange from the current ontology.

---

### OMG Standards
- [UML 2.5.1 Specification](https://www.omg.org/spec/UML/2.5.1/){:target="_blank"} — OMG formal/2017-12-05
- [MOF 2.5.1 Specification](https://www.omg.org/spec/MOF/2.5.1/){:target="_blank"} — OMG formal/2019-10-01
- [ODM 1.1 Specification](https://www.omg.org/spec/ODM/1.1/){:target="_blank"} — OMG formal/2014-09-02
- [XMI 2.5.1 Specification](https://www.omg.org/spec/XMI/2.5.1/){:target="_blank"} — OMG formal/2015-06-07

### ISO Standards
- [ISO/IEC 19505-1:2012](https://www.iso.org/standard/32624.html){:target="_blank"} — UML Infrastructure
- [ISO/IEC 19505-2:2012](https://www.iso.org/standard/52854.html){:target="_blank"} — UML Superstructure

### Linked.Archi
- [Design Decisions — DD-5: MOF↔OWL Equivalence](../design-decisions.md#dd-5-mofowl-equivalence-why-rdf-can-represent-any-mof-based-modelling-language)
- [Design Decisions — DD-1: Metamodel as Ontology](../design-decisions.md#dd-1-metamodel-as-ontology-architecture-languages-in-rdf)
- [Design Decisions — DD-2: Minimal OWL + SHACL](../design-decisions.md#dd-2-minimal-owl-profile-with-shacl-constraints)
- [Design Decisions — DD-10: Qualified Relationships](../design-decisions.md#dd-10-clean-separation-of-predicates-and-relationship-resources)
- [Relationship Modelling Guide](../relationship-modeling-guide.md)
- [UML Ontology](https://meta.linked.archi/uml/onto)
- [ArchiMate Deep Dive](../archimate/archimate-3.2-modeling-guide.md) — Parallel document for ArchiMate
---

*All trademarked names (UML, MOF, ODM, BPMN, ArchiMate, TOGAF, Backstage) are property of their respective owners. See [Trademark Acknowledgments](../../TRADEMARKS.md) for details.*
