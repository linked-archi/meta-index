---
title: "BPMN Deep Dive — From Execution Notation to Architecture Knowledge"
description: "Introduction to BPMN in the context of enterprise architecture ontologies. Explains why BPMN is fundamentally different from ArchiMate, presents two ontology profiles (full and lite), and shows practical examples of modelling, validation, and cross-model querying."
author: "Linked.Archi"
date: 2026-05-06
date_modified: 2026-12-30
tags: [linked-archi, bpmn, ontology, guide, sparql, shacl, enterprise-architecture]
mainEntity: "https://meta.linked.archi/bpmn/onto#"
about:
  - "https://meta.linked.archi/bpmn/onto#"
  - "https://meta.linked.archi/bpmn/infra#"
  - "https://meta.linked.archi/core#"
  - "https://www.omg.org/spec/BPMN/2.0/"
---

# BPMN Deep Dive

Teams that lift BPMN process models into an architecture knowledge graph face a choice: reproduce every execution detail, or capture only what matters for cross-model reasoning. Get it wrong and you either drown in geometry triples or lose the process semantics you needed. This deep dive explains why BPMN differs from ArchiMate, then offers two ontology profiles — full spec fidelity and a thin EA-level lift — so you can query, validate, and reason across BPMN and other notations.

## 1. What is BPMN

Business Process Model and Notation (BPMN) is the OMG standard for graphical representation of business processes. Version 2.0.2 (formal/2013-12-09) defines a rich metamodel with 130+ classes covering:

- **Process orchestration** — activities, events, gateways, sequence flows
- **Collaboration** — participants (pools), message flows between organizations
- **Choreography** — expected message exchange sequences between parties
- **Conversation** — logical groupings of message exchanges
- **Data** — data objects, stores, inputs/outputs, associations
- **Diagram interchange** — geometry, shapes, edges, labels, styles

The specification is available at [omg.org/spec/BPMN/2.0.2](https://www.omg.org/spec/BPMN/2.0.2/).

---

## 2. BPMN vs ArchiMate — Different Density, Different Purpose

BPMN is **execution-oriented**. It was designed so that a process model can be directly executed by a BPMN engine (Camunda, jBPM, etc.). This means every detail matters: timer durations, conditional expressions, data mappings, correlation keys, multi-instance loop cardinalities.

ArchiMate is **governance-oriented**. A Business Process in ArchiMate is a single element with a name and maybe a description. It exists to show how processes relate to capabilities, applications, and technology — not to specify execution logic.

The density difference is dramatic. A single ArchiMate Business Process element might correspond to an entire BPMN model with 50+ elements (tasks, gateways, events, lanes, data objects, sequence flows, boundary events).

| Dimension | ArchiMate | BPMN |
|-----------|-----------|------|
| Purpose | Cross-layer governance | Process execution |
| Process granularity | 1 element per process | 10–100 elements per process |
| Relationships | Typed (Triggering, Flow, Access) | [Sequence Flow](https://meta.linked.archi/bpmn/onto#SequenceFlow){:target="_blank"}, [Message Flow](https://meta.linked.archi/bpmn/onto#MessageFlow){:target="_blank"}, [Data Association](https://meta.linked.archi/bpmn/onto#DataAssociation){:target="_blank"} |
| Events | Not modelled | 13 event types × 3 positions (start/intermediate/end) |
| Data | DataObject (passive structure) | [DataObject](https://meta.linked.archi/bpmn/onto#DataObject){:target="_blank"}, [DataInput](https://meta.linked.archi/bpmn/onto#DataInput){:target="_blank"}, [DataOutput](https://meta.linked.archi/bpmn/onto#DataOutput){:target="_blank"}, [DataStore](https://meta.linked.archi/bpmn/onto#DataStore){:target="_blank"}, [DataState](https://meta.linked.archi/bpmn/onto#DataState){:target="_blank"}, [ItemDefinition](https://meta.linked.archi/bpmn/onto#ItemDefinition){:target="_blank"}, I/O Specifications |
| Diagram interchange | Not in the standard | Full geometry model (BPMNDI/DI/DC) |

This density difference has direct implications for ontology design.

---

## 3. The Density Problem

A faithful 1:1 lift of every BPMN-XML element into RDF creates many triples whose semantic value at the enterprise architecture level is near zero:

- Pool/lane geometry (x, y, width, height)
- Sequence flow waypoints (arrays of coordinate pairs)
- Marker styles (isExpanded, isMarkerVisible, participantBandKind)
- I/O specifications (InputSet, OutputSet, DataInput, DataOutput bindings)
- Correlation keys and subscriptions
- Extension elements and attribute values

If the goal is rendering BPMN diagrams, RDF buys nothing over the native XML. The value of RDF materializes only when you intend to **query**, **validate**, or **reason** across BPMN and other models.

This is why Linked.Archi provides two BPMN profiles:

| Profile | Location | Classes | Properties | Use case |
|---------|----------|---------|------------|----------|
| **BPMN Full** | `modelingLanguages/bpmn/` | 144 | 199 | Spec fidelity, round-tripping, tooling, execution |
| **BPMN Lite** | `modelingLanguages/bpmn-lite/` | 29 | 10 | EA reasoning, cross-model queries, thin lift |

The choice is a designer decision. Both are available as building blocks.

---

## 4. BPMN Full — Spec-Faithful Ontology

The full suite (`modelingLanguages/bpmn/`) is a 1:1 OWL mapping of the BPMN 2.0.2 XMI/CMOF, validated against the normative XSD artifacts. It preserves the compositional structure of the spec.

### 4.1 Example: Timer Start Event (Nobel Prize Process)

The BPMN 2.0.2 spec examples include a Nobel Prize nomination process that starts on a timer:

```xml
<!-- Nobel Prize Process.bpmn, from OMG's BPMN 2.0 examples (dtc/10-06-03) -->
<startEvent name="September Year n-1" id="_6-84">
    <timerEventDefinition>
        <timeDate/>
    </timerEventDefinition>
</startEvent>
```

In the full ontology, this becomes:

```turtle
@prefix bpmn: <https://meta.linked.archi/bpmn/onto#> .
@prefix ex:   <https://example.org/nobel-prize/> .

ex:sept_start a bpmn:StartEvent ;
    bpmn:name "September Year n-1" ;
    bpmn:id "_6-84" ;
    bpmn:eventDefinitions ex:sept_start_timer .

ex:sept_start_timer a bpmn:TimerEventDefinition ;
    bpmn:timeDate [] .
```

The compositional pattern (event + event definition) supports events with multiple triggers without combinatorial subclass explosion.

`bpmn:name` alone is correct here. `bpmn:StartEvent` is an `arch:Element` — it is a node in the process graph — but BPMN
makes an event's name optional, so `bpmnsh:RequiredNameShape` does not target it and no label rule applies. Classes that
*are* required to be named need a `skos:prefLabel` as well — see
[§4.2b](#42b-labelling-emit-both-bpmnname-and-skospreflabel).

### 4.2 Example: Collaboration with Message Flow

Use this pattern to model two participants exchanging a message across pools:

```turtle
@prefix bpmn: <https://meta.linked.archi/bpmn/onto#> .
@prefix skos: <http://www.w3.org/2004/02/skos/core#> .
@prefix ex:   <https://example.org/order-process/> .

ex:customer_pool a bpmn:Participant ;
    bpmn:name      "Customer" ;
    skos:prefLabel "Customer"@en .

ex:supplier_pool a bpmn:Participant ;
    bpmn:name      "Supplier" ;
    skos:prefLabel "Supplier"@en .

ex:order_collab a bpmn:Collaboration ;
    bpmn:name      "Order Fulfillment" ;
    skos:prefLabel "Order Fulfillment"@en ;
    bpmn:participants ex:customer_pool, ex:supplier_pool ;
    bpmn:messageFlows ex:order_msg_flow .

ex:order_msg_flow a bpmn:MessageFlow ;
    bpmn:name "Purchase Order" ;          # a relationship, not an element — no prefLabel required
    bpmn:sourceRef ex:send_order_task ;
    bpmn:targetRef ex:receive_order_task ;
    bpmn:messageRef ex:purchase_order_msg .

ex:purchase_order_msg a bpmn:Message ;
    bpmn:name      "Purchase Order" ;
    skos:prefLabel "Purchase Order"@en .
```

### 4.2b Labelling — emit both `bpmn:name` and `skos:prefLabel`

Note the pattern in the two examples above. `bpmn:Participant`, `bpmn:Collaboration` and `bpmn:Message` are aligned to
`arch:Element` **and** required to be named, so each carries both properties. `bpmn:MessageFlow` is a relationship, not
an element. `bpmn:StartEvent` *is* an element — events are nodes in the process graph — but BPMN makes its name
optional, so it is not required to carry a `skos:prefLabel`. For both of those, `bpmn:name` alone is correct.

Note the distinction: **being an element and being required to have a name are separate questions.** BPMN has 49
`arch:Element` classes; `bpmnsh:RequiredNameShape` requires a label on 33 of them. The other 16 are the `Gateway` and
`Event` subtypes.

| | `skos:prefLabel` | [`bpmn:name`](https://meta.linked.archi/bpmn/onto#name){:target="_blank"} |
|---|---|---|
| Purpose | canonical Linked.Archi label | verbatim BPMN XML `name` attribute |
| Datatype | `rdf:langString` — **language tag mandatory** | plain `xsd:string` |
| Required on | the 33 classes `bpmnsh:RequiredNameShape` reaches | retained wherever BPMN defines it (33 classes) |
| Read by tooling | yes — docs, palettes, templates, SPARQL, SHACL | no |

Two traps for converter authors:

- **An untagged literal fails validation.** `skos:prefLabel "Customer"` is rejected; `"Customer"@en` passes.
  `bpmnsh:RequiredNameShape` asserts `sh:datatype rdf:langString`.
- **`bpmn:name` is not a substitute.** The shape does not accept it. Emitting only `bpmn:name` leaves every named
  element failing validation, even though the model looks correctly named.

The two properties are not redundant: of the 33 classes with a `bpmn:name` constraint, only 6 are `arch:Element`. For
the other 27 — `bpmn:Error`, `bpmn:Signal`, `bpmn:Interface`, `bpmn:Operation`, `bpmn:CorrelationKey` and the rest —
`bpmn:name` is the only name-bearing property, and no label shape reaches them because they are not architecture
elements. See
[DD-24](../design-decisions.md#dd-24-skospreflabel-is-the-canonical-label-notation-name-attributes-are-retained-source-data)
for the full contract, including why `rdfs:subPropertyOf` is deliberately not used to bridge them.

### 4.3 SPARQL: Find all tasks in a process

Run this query to list every task within a process:

```sparql
PREFIX bpmn: <https://meta.linked.archi/bpmn/onto#>
PREFIX skos: <http://www.w3.org/2004/02/skos/core#>

SELECT ?process ?task ?taskName WHERE {
    ?process a bpmn:Process ;
             bpmn:flowElements ?task .
    ?task a/rdfs:subClassOf* bpmn:Task ;
          skos:prefLabel ?taskName .
}
```

Query `skos:prefLabel`, not `bpmn:name`. Tasks are `arch:Element`, so the canonical label is what tooling and
cross-notation queries rely on — and it is the only one that joins cleanly against ArchiMate, C4 or Backstage elements
in the same graph.

### 4.4 Models that span several files

A process model often lives in more than one file: the collaboration in one, each participant's process in its own.
BPMN provides for this in [BPMN 2.0.2](https://www.omg.org/spec/BPMN/2.0.2/PDF) §15.3 "XSD" (pp. 475–477):

- **§15.3.1 Document Structure** — every file declares a `targetNamespace`, and imports with `<bpmn:import>` every
  file whose elements it uses. Files of one model may have different namespaces.
- **§15.3.2 References within the BPMN XSD** — a reference typed `xsd:IDREF` can only name an element of its own
  file. One typed `xsd:QName` can name an element of an imported file: its prefix is bound to that file's namespace,
  and its local part is the element's id.

The schema, [Semantic.xsd](https://www.omg.org/spec/BPMN/20100501/Semantic.xsd), fixes which references are which.
Sequence flow ends, data association ends and lane membership are IDREFs, so they stay inside the file. Message flow
and association ends, `processRef`, `messageRef`, `calledElement` and the diagram's `bpmnElement` are QNames, so they
can cross into another file.

Here a customer collaboration names the shop's process and receive task, which are defined in another file:

```xml
<!-- customer-order.bpmn -->
<bpmn:definitions xmlns:bpmn="http://www.omg.org/spec/BPMN/20100524/MODEL"
                  xmlns:fulfil="https://example.org/bpmn/order-fulfilment"
                  targetNamespace="https://example.org/bpmn/customer-order">
  <bpmn:import namespace="https://example.org/bpmn/order-fulfilment" location="order-fulfilment.bpmn"
               importType="http://www.omg.org/spec/BPMN/20100524/MODEL"/>
  <bpmn:collaboration id="Collaboration_Order" name="Order">
    <bpmn:participant id="Participant_Shop" name="Shop" processRef="fulfil:Process_Fulfilment"/>
    <bpmn:messageFlow id="Flow_Order" name="Order" sourceRef="Task_PlaceOrder"
                      targetRef="fulfil:Task_ReceiveOrder"/>
    …
  </bpmn:collaboration>
  …
</bpmn:definitions>
```

Lifted on its own, the file cannot know what IRI the other file's elements will be given, so each such reference
becomes a **link**: the imported namespace joined to the id. The import and the file's own namespace are recorded
with [`infra:Import`](https://meta.linked.archi/bpmn/infra#Import) and
[`infra:targetNamespace`](https://meta.linked.archi/bpmn/infra#targetNamespace), which is what a join matches on:

```turtle
@prefix arch:  <https://meta.linked.archi/core#> .
@prefix bpmn:  <https://meta.linked.archi/bpmn/onto#> .
@prefix infra: <https://meta.linked.archi/bpmn/infra#> .
@prefix ex:    <https://example.org/la/bpmn/customer-order/> .

ex:element/Participant_Shop a bpmn:Participant ;
    bpmn:processRef <https://example.org/bpmn/order-fulfilment#Process_Fulfilment> .

ex:relationship/Flow_Order a bpmn:MessageFlow , arch:QualifiedRelationship ;
    arch:source ex:element/Task_PlaceOrder ;
    arch:target <https://example.org/bpmn/order-fulfilment#Task_ReceiveOrder> .

ex:element/Definitions_Customer a infra:Definitions ;
    infra:targetNamespace "https://example.org/bpmn/customer-order" ;
    infra:imports ex:element/Definitions_Customer/import .

ex:element/Definitions_Customer/import a infra:Import ;
    infra:namespace "https://example.org/bpmn/order-fulfilment" ;
    infra:location  "order-fulfilment.bpmn" .
```

The lift says nothing else about the other file's elements; they are that file's to describe. That makes the link
like any reference into another graph: validated on its own, the shapes report it — `bpmn:processRef` must name a
`bpmn:Process`, `arch:target` a `arch:ModelConcept` — and once both lifts are joined, the same data conforms. Joining
replaces each link with the element whose file declares that namespace and whose id it carries:

```sparql
PREFIX arch:    <https://meta.linked.archi/core#>
PREFIX bpmn:    <https://meta.linked.archi/bpmn/onto#>
PREFIX infra:   <https://meta.linked.archi/bpmn/infra#>
PREFIX dcterms: <http://purl.org/dc/terms/>

DELETE { GRAPH ?g { ?s ?p ?link } }
INSERT { GRAPH ?g { ?s ?p ?element } }
WHERE {
  GRAPH ?file {
    ?definitions infra:targetNamespace ?ns .
    ?element a arch:ModelConcept ;
             bpmn:id|dcterms:identifier ?id .
  }
  BIND(IRI(CONCAT(STR(?ns), IF(REGEX(STR(?ns), "[#/]$"), "", "#"), STR(?id))) AS ?link)
  GRAPH ?g { ?s ?p ?link }
}
```

An IDREF, by contrast, is checked within its own file. A sequence flow whose `sourceRef` names nothing in the file is
a defect, not a link. So is a QName whose prefix no `<bpmn:import>` declares. The lifting contract is written down on
[`infra:Import`](https://meta.linked.archi/bpmn/infra#Import). The
[BPMN converter](https://linked-archi.github.io/converters/converters/bpmn/#references-into-other-bpmn-files)
implements it, and joins the files it converts together in one run itself.

---

## 5. BPMN Lite — EA-Level Thin Lift

The lite profile (`modelingLanguages/bpmn-lite/`) converts only the BPMN constructs that carry semantic value at the EA level. Layout and notation detail stays in the original `.bpmn` file, referenced by URI.

### 5.1 Same Example: Timer Start Event

Compare the same timer start event in the lite profile — three triples instead of five:

```turtle
@prefix bpmnl: <https://meta.linked.archi/bpmn-lite/onto#> .
@prefix arch:  <https://meta.linked.archi/core#> .
@prefix skos:  <http://www.w3.org/2004/02/skos/core#> .
@prefix ex:    <https://example.org/nobel-prize/> .

ex:sept_start a bpmnl:StartEvent ;
    skos:prefLabel "September Year n-1"@en ;
    bpmnl:eventType "timer" ;
    bpmnl:sourceRef <file:///models/nobel-prize.bpmn> .
```

Three triples instead of five. No separate EventDefinition instance. The `eventType` property captures the trigger type as a simple string. The `sourceRef` points back to the original BPMN file for full detail.

### 5.2 Same Example: Collaboration with Message Flow

Use this lite pattern when you want the collaboration flattened into directly joinable triples:

```turtle
@prefix bpmnl: <https://meta.linked.archi/bpmn-lite/onto#> .
@prefix arch:  <https://meta.linked.archi/core#> .
@prefix skos:  <http://www.w3.org/2004/02/skos/core#> .
@prefix ex:    <https://example.org/order-process/> .

ex:customer a bpmnl:Participant ;
    skos:prefLabel "Customer"@en .

ex:supplier a bpmnl:Participant ;
    skos:prefLabel "Supplier"@en .

ex:order_msg a bpmnl:MessageFlow ;
    arch:source ex:customer ;
    arch:target ex:supplier ;
    skos:prefLabel "Purchase Order"@en .
```

Flat, queryable, and directly joinable with ArchiMate or C4 elements in the same graph.

### 5.3 Validating BPMN Lite with SHACL

The lite profile includes SHACL shapes (`linkedarchi-bpmn-lite-shacl.ttl`) that enforce basic constraints:

```turtle
# From modelingLanguages/bpmn-lite/linkedarchi-bpmn-lite-shacl.ttl

:StartEventShape a sh:NodeShape ;
    sh:targetClass bpmnl:StartEvent ;
    sh:property [
        sh:path bpmnl:eventType ;
        sh:in ( "none" "timer" "message" "signal" "conditional" ) ;
        sh:message "A StartEvent eventType must be one of: none, timer, message, signal, conditional." ;
    ] ;
.

:SequenceFlowShape a sh:NodeShape ;
    sh:targetClass bpmnl:SequenceFlow ;
    sh:property [
        sh:path arch:source ;
        sh:minCount 1 ;
        sh:maxCount 1 ;
        sh:message "A SequenceFlow must have exactly one source." ;
    ] ;
    sh:property [
        sh:path arch:target ;
        sh:minCount 1 ;
        sh:maxCount 1 ;
        sh:message "A SequenceFlow must have exactly one target." ;
    ] ;
.
```

### 5.4 SPARQL: Cross-model query (BPMN Lite + ArchiMate)

The real value of the lite profile — querying across notations in a single graph:

```sparql
PREFIX bpmnl: <https://meta.linked.archi/bpmn-lite/onto#>
PREFIX archi:  <https://meta.linked.archi/archimate3/onto#>
PREFIX arch:   <https://meta.linked.archi/core#>
PREFIX skos:   <http://www.w3.org/2004/02/skos/core#>

# Find ArchiMate ApplicationServices that are realized by BPMN ServiceTasks
SELECT ?service ?serviceName ?task ?taskName WHERE {
    ?service a archi:ApplicationService ;
             skos:prefLabel ?serviceName .
    ?task a bpmnl:ServiceTask ;
          skos:prefLabel ?taskName .
    ?service arch:realizedBy ?task .
}
```

Run this to list every task grouped by its owning participant:

```sparql
PREFIX bpmnl: <https://meta.linked.archi/bpmn-lite/onto#>
PREFIX archi:  <https://meta.linked.archi/archimate3/onto#>
PREFIX arch:   <https://meta.linked.archi/core#>
PREFIX skos:   <http://www.w3.org/2004/02/skos/core#>

# Find all processes owned by a participant, with their tasks
SELECT ?participant ?participantName ?task ?taskName WHERE {
    ?participant a bpmnl:Participant ;
                 skos:prefLabel ?participantName .
    ?task a/rdfs:subClassOf* bpmnl:Task ;
          skos:prefLabel ?taskName ;
          arch:partOf ?participant .
}
```

---

## 6. When to Use Which

| Scenario | Recommended profile |
|----------|-------------------|
| Building a BPMN modeller or execution engine | Full |
| Round-tripping BPMN XML ↔ RDF ↔ BPMN XML | Full |
| Validating BPMN models against the spec | Full |
| Cross-model EA queries (BPMN + ArchiMate + C4) | Lite |
| Populating an architecture knowledge graph from Camunda/jBPM exports | Lite (thin lift) |
| Tracing business capabilities to process tasks | Lite |
| Governance: "which processes handle PII data?" | Lite |
| Academic research on BPMN semantics | Full |

Nothing prevents using both in the same graph — the lite classes carry `skos:exactMatch` links to the full ontology classes, so data can be promoted or demoted between profiles.

---

## 7. Linking BPMN to Other Notations

Linking happens at two levels, and they are not interchangeable.

### 7.1 Type level — shipped

`crossmappings/bpmn-archimate.ttl` maps the BPMN classes onto ArchiMate 3.2 and ArchiMate 4.0. The BPMN manifest and both ArchiMate manifests list it as `arch:crossLanguageMappings <https://meta.linked.archi/crossmappings/bpmn-archimate#>`. It is an editorial mapping: no official document maps BPMN to ArchiMate, so the assertions express semantic proximity read off the two specifications.

The predicates are mostly `skos:relatedMatch`, with `skos:closeMatch` where the concepts genuinely line up, and no `skos:exactMatch` at all — the two notations model behaviour at different granularities, and a mapping claiming they coincide would overstate what a cross-notation query can conclude:

```turtle
bpmn:Process                 skos:closeMatch    am:BusinessProcess .
bpmn:UserTask                skos:relatedMatch  am:BusinessProcess .
bpmn:ServiceTask             skos:relatedMatch  am:ApplicationService .
bpmn:SequenceFlow            skos:closeMatch    am:Triggering .
bpmn:ParallelGateway         skos:relatedMatch  am:Junction_And .
```

Nothing imports the file, so loading it is a deliberate choice — a consumer who does not want editorial correspondences in their graph simply omits it. BPMN Lite reaches the same mappings through its own `skos:exactMatch` links to the full ontology.

`bpmn:EventBasedGateway`, `bpmn:ComplexGateway` and the abstract `bpmn:Gateway` are deliberately unmapped: no ArchiMate construct expresses event- or condition-driven routing, and asserting a correspondence that does not hold is worse than asserting none.

See [Authoring Cross-Language Mappings](../authoring-crossmappings.md) for the conventions, and to map BPMN to another language.

### 7.2 Instance level — per model

Relating *this* task to *that* ArchiMate element is a separate, per-pair decision that no mapping document can make:

| Mechanism | Example | When to use |
|-----------|---------|-------------|
| `skos:exactMatch` | `ex:bpmn_task skos:exactMatch ex:archi_service` | The default: two nodes describing the same real-world thing |
| `owl:sameAs` | `ex:bpmn_task owl:sameAs ex:archi_service` | Only where identity is confirmed and a property merge is wanted — see [DD-11](../design-decisions.md#dd-11-identity-mechanism-correspondence-vs-merge) |
| [`arch:refines`](https://meta.linked.archi/core#refines){:target="_blank"} / [`arch:refinedInto`](https://meta.linked.archi/core#refinedInto){:target="_blank"} | `ex:bpmn_process arch:refines ex:archi_bp` | Refinement across abstraction levels, where the two are *not* the same node |
| [`arch:partOf`](https://meta.linked.archi/core#partOf){:target="_blank"} / [`arch:hasPart`](https://meta.linked.archi/core#hasPart){:target="_blank"} | `ex:task arch:partOf ex:capability` | Structural decomposition |
| Project-specific IDs | `ex:task ex:camundaId "proc-123"` | Tool integration |

These can be authored in the `.bpmn` file itself, under `bpmn:extensionElements`, and lifted by the converter's `--emit-extension-data` — the extension element's own qualified name becomes the predicate. Converters never invent such links; identity decisions are authored and reviewed.

A reference to an element of another *BPMN* file is a different thing: BPMN provides for it itself, by import, and a lift keeps it as a link for a join to resolve — see [4.4](#44-models-that-span-several-files).

---

## 8. File Inventory

### BPMN Full (`modelingLanguages/bpmn/`)

| File | Content |
|------|---------|
| [`bpmn-metamodel.ttl`](https://meta.linked.archi/bpmn/metamodel){:target="_blank"} | Metamodel manifest |
| [`../../crossmappings/bpmn-archimate.ttl`](https://meta.linked.archi/crossmappings/bpmn-archimate){:target="_blank"} | Cross-language mappings — BPMN ↔ ArchiMate 3.2 / 4.0 |
| [`bpmn-viewpoints.ttl`](https://meta.linked.archi/bpmn/viewpoints){:target="_blank"} | 4 viewpoints |
| [`bpmn-deliverable-templates.ttl`](https://meta.linked.archi/bpmn/deliverable-templates){:target="_blank"} | Deliverable templates |
| [`linkedarchi-bpmn-onto.ttl`](https://meta.linked.archi/bpmn/onto){:target="_blank"} | Core ontology (144 classes, 199 properties) |
| [`linkedarchi-bpmn-shacl.ttl`](https://meta.linked.archi/bpmn/onto-shapes){:target="_blank"} | SHACL shapes |
| [`linkedarchi-bpmn-infra-onto.ttl`](https://meta.linked.archi/bpmn/infra){:target="_blank"} | Infrastructure (Definitions, Import) |
| [`linkedarchi-bpmn-infra-shacl.ttl`](https://meta.linked.archi/bpmn/infra-shapes){:target="_blank"} | Infrastructure shapes |
| [`linkedarchi-bpmndi-onto.ttl`](https://meta.linked.archi/bpmn/di){:target="_blank"} | BPMN Diagram Interchange |
| [`linkedarchi-bpmndi-shacl.ttl`](https://meta.linked.archi/bpmn/di-shapes){:target="_blank"} | BPMNDI shapes |
| [`linkedarchi-di-onto.ttl`](https://meta.linked.archi/bpmn/di-core){:target="_blank"} | DI abstract classes |
| [`linkedarchi-di-shacl.ttl`](https://meta.linked.archi/bpmn/di-core-shapes){:target="_blank"} | DI shapes |
| [`linkedarchi-dc-onto.ttl`](https://meta.linked.archi/bpmn/dc){:target="_blank"} | DC datatypes (Bounds, Point, Font) |
| [`linkedarchi-dc-shacl.ttl`](https://meta.linked.archi/bpmn/dc-shapes){:target="_blank"} | DC shapes |
| [`linkedarchi-bpmn-suite-imports.ttl`](https://meta.linked.archi/bpmn/suite){:target="_blank"} | Import aggregator |
| [`linkedarchi-bpmn-suite-shapes.ttl`](https://meta.linked.archi/bpmn/suite-shapes){:target="_blank"} | Combined shapes |

### BPMN Lite (`modelingLanguages/bpmn-lite/`)

| File | Content |
|------|---------|
| [`bpmn-lite-metamodel.ttl`](https://meta.linked.archi/bpmn-lite/metamodel){:target="_blank"} | Metamodel manifest |
| [`linkedarchi-bpmn-lite-onto.ttl`](https://meta.linked.archi/bpmn-lite/onto){:target="_blank"} | Lite ontology (29 classes, 10 properties) |
| [`linkedarchi-bpmn-lite-shacl.ttl`](https://meta.linked.archi/bpmn-lite/shapes){:target="_blank"} | SHACL shapes |

---

## 9. References

- [OMG BPMN 2.0.2 Specification](https://www.omg.org/spec/BPMN/2.0.2/) — formal/2013-12-09
- [BPMN 2.0.2 Normative Artifacts](https://www.omg.org/spec/BPMN/2.0.2/About-BPMN/) — XSD, CMOF, XMI
- [BPMN 2.0 examples](https://www.omg.org/cgi-bin/doc?dtc/10-06-03.zip) — dtc/10-06-03, the example models (the Nobel Prize process among them)
- [ArchiMEO BPMN module](../../practice/related-work/archimeo-enterprise-ontology.md#bpmn-module) — BPMN formalization within the ArchiMEO enterprise ontology
