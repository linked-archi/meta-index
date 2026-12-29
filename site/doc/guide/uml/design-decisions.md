---
title: "UML Design Decisions"
description: "Architecture decision records for the UML ontology module — rationale for class diagram modelling, relationship patterns, and alignment with OMG specifications."
date: 2025-05-07
tags: [UML, design-decisions, ontology-design, OMG]
mainEntity: "https://meta.linked.archi/uml/onto#"
about:
  - "https://meta.linked.archi/uml/onto#"
  - "https://meta.linked.archi/core#"
---
# UML Ontology — Design Decisions

Design decisions specific to the UML modelling language ontology. For repo-wide decisions
that apply to all Linked.Archi ontologies, see [Design Decisions](../design-decisions.md).

---

## UML-DD-1: ODM as Informative Reference (Not Direct Application)

**Decision:** The OMG Ontology Definition Metamodel (ODM, formal/2014-09-02) is used as an *informative reference* for mapping principles, not as a directly applied specification. ODM Annex D maps UML model instances (M1) to OWL; Linked.Archi maps the UML metamodel itself (M2) to OWL — a different operation at a different meta-level.

**What we take from ODM (structural correspondence, not semantic equivalence):**

- UML metaclasses become owl:Class declarations — but as `arch:Element` subclasses (palette concepts), not as domain-modelling equivalents of owl:Class
- UML Generalization hierarchy → rdfs:subClassOf between metaclasses (Annex D.3.3)
- UML Package → owl:Ontology as namespace (Annex D.3.2)
- UML Attribute → owl:DatatypeProperty for metaclass features (Annex D.3.4)
- N-ary Association → owl:Class + properties (Annex D.3.6) — closest precedent for our qualified pattern

**The fundamental distinction from ODM:**

ODM says: "Your UML model class `Course` maps to `owl:Class rdf:ID="Course"`" — UML Class and owl:Class are equivalent constructs for domain modelling.

We say: "The UML metaclass `Class` is `uml:Class a owl:Class ; rdfs:subClassOf arch:Element`" — we model UML WITH OWL. Model instances become `ex:OrderService a uml:Class`, not `ex:OrderService a owl:Class`.

**Where we depart from ODM:**

| Concern | ODM Annex D | Linked.Archi | Rationale |
|---|---|---|---|
| Meta-level | Maps M1 (model instances) | Maps M2 (the metamodel) | We need metaclasses as types for knowledge graph data |
| Associations | `owl:ObjectProperty` pair (D.3.5) | Three-declaration pattern | Architecture needs first-class relationship objects (DD-10) |
| Enumerations | `owl:oneOf` (D.3.9) | SKOS ConceptScheme **and** `owl:oneOf` | Hierarchy and multilingual labels from SKOS (DD-7); closure from `owl:oneOf`, because UML Enumerations are closed by the specification — the [closed enumeration pattern](../design-decisions.md#the-closed-enumeration-pattern), see [UML-DD-12](#uml-dd-12-enumeration-values-as-named-individuals-in-the-ontology) |
| Multiplicity | OWL restrictions (D.3.7) | SHACL shapes | Closed-world validation (DD-2) |
| Domain/Range | `rdfs:domain`/`rdfs:range` (D.3.4) | [`arch:domainIncludes`](https://meta.linked.archi/core#domainIncludes){:target="_blank"}/[`arch:rangeIncludes`](https://meta.linked.archi/core#rangeIncludes){:target="_blank"} | Avoids unintended inference ([DD-8](../design-decisions.md#dd-8-domainincludes-rangeincludes-instead-of-rdfsdomain-rdfsrange), [guide](../domain-range-guide.md)) |
| Naming | className+propertyName fragments (D.3.1) | Standalone IRIs in `uml:` namespace | Simpler, consistent with other Linked.Archi ontologies |
| Scope | One-off transformation per application | Reusable shared metamodel | The ontology is infrastructure, not a project artifact |

**Rationale:** ODM §8.4.4 explicitly states that "Mappings Are Informative, Not Normative" and that "any particular mapping project will have additional constraints arising from the structure of the particular models to be mapped and the purposes of the project, so will very likely make different mapping choices." Our departures are justified by the architecture knowledge graph use case, which ODM does not address.

**Why we still reference ODM:** It provides the theoretical foundation — the OMG's own acknowledgment that MOF and OWL are parallel M3 layers and that MOF-based metamodels can be represented in OWL. This validates the entire Linked.Archi approach. The specific mapping rules are a useful starting point even when we depart from them.

---

## UML-DD-2: Selective Metaclass Coverage

**Decision:** Cover the UML metaclasses that are relevant for architecture modelling in a knowledge graph context. Do not attempt a 1:1 mapping of all ~250 UML metaclasses.

**Included (70+ metaclasses):**
- All concrete classifiers (Class, Interface, Component, DataType, etc.)
- All relationship metaclasses (Association, Generalization, Dependency, etc.)
- Behavioural elements (Activity, StateMachine, Interaction)
- Deployment concepts (Node, Artifact, Device)
- Use case concepts (Actor, UseCase)
- Key abstract metaclasses that form the hierarchy backbone

**Excluded (for now):**
- Template parameters and bindings (TemplateParameter, TemplateSignature)
- Detailed action semantics (ReadStructuralFeatureAction, CreateObjectAction, etc.)
- Value specifications (LiteralInteger, LiteralString, Expression, etc.)
- UML Diagram Interchange (UML DI) — can be added as a separate module

**Rationale:** The goal is to enable UML models to participate in the architecture knowledge graph, not to replicate the full UML XMI schema. The included metaclasses cover what architects and developers actually model. The excluded metaclasses are either:
- Tool-internal (template bindings, value specifications)
- Extremely detailed action semantics (better handled by code analysis tools)
- Diagram interchange (a separate concern, following the BPMN DI pattern)

The ontology can be extended incrementally as needs arise.

---

## UML-DD-10: Flat Namespace (Single Ontology File)

**Decision:** All UML metaclasses live in a single namespace (`https://meta.linked.archi/uml/onto#`) and a single ontology file (`uml-onto.ttl`), rather than splitting by UML package (one file per chapter).

**Rationale:**

- UML packages (Classes, CommonStructure, StructuredClassifiers, etc.) are organizational, not semantic boundaries — metaclasses freely reference each other across packages
- A single file is simpler to maintain, validate, and import
- The BPMN ontology uses a multi-file approach (core, infrastructure, DI) because those are genuinely separate specifications with independent versioning — UML 2.5.1 is a single specification
- If the ontology grows too large, it can be split later without breaking consumers (the namespace stays the same)

**Trade-off:** The file is large (~1100 lines). This is acceptable because:
- Turtle is human-readable and well-structured with section headers
- Tools (Protégé, validators) handle large files without issue
- The alternative (10+ small files with circular imports) is worse for maintenance

---

## UML-DD-6: Behavioural Elements as arch:Element (Not Separate Hierarchy)

**Decision:** Behavioural metaclasses (Activity, StateMachine, Interaction, State, Action, etc.) are aligned to `arch:Element` via the alignment file, making them first-class nodes in the knowledge graph.

**Rationale:** In UML, behavioural elements are instances that appear in diagrams and have identity. In the architecture knowledge graph, they need to be:
- Queryable (`?x a arch:Element` finds activities alongside components)
- Linkable (an ArchiMate BusinessProcess can be `owl:sameAs` a UML Activity)
- Validatable (SHACL shapes can target them)
- Navigable (they appear in viewpoints and taxonomies)

Making them `arch:Element` subclasses achieves all of this. The alternative — a separate `arch:Behavior` hierarchy — would fragment the graph and complicate cross-language queries.

---

## UML-DD-7: Activity Edges and Transitions as arch:QualifiedRelationship

**Decision:** `uml:ControlFlow`, `uml:ObjectFlow`, and `uml:Transition` are aligned to `arch:QualifiedRelationship` in the alignment file.

**Rationale:** These are edges in UML diagrams — they connect source and target nodes, carry metadata (guards, effects), and have identity. This maps directly to the `arch:QualifiedRelationship` pattern:

```turtle
ex:flow-001 a uml:ControlFlow ;
    arch:source ex:CheckInventory ;
    arch:target ex:ProcessPayment ;
    uml:guard   "[inventory > 0]" ;
.
```

This enables SPARQL path queries across activity flows and state transitions, and allows SHACL shapes to validate flow connectivity.

---

## UML-DD-8: Generalization Mapped as Both rdfs:subClassOf and Qualified Relationship

**Decision:** UML Generalization is mapped to both:
1. The `uml:generalizes` predicate (for direct triple traversal)
2. The `uml:Generalization` qualified class (for metadata)

It is NOT mapped to `rdfs:subClassOf` at the M1 (model instance) level.

**Rationale:** This is a subtle but important distinction:

- At M2 (the ontology itself), `uml:Component rdfs:subClassOf uml:Class` — this IS `rdfs:subClassOf` because it reflects the UML metaclass hierarchy (ODM Annex D.3.3)
- At M1 (model data), `ex:OrderService uml:generalizes ex:BaseService` — this is a UML model relationship, NOT an OWL class hierarchy assertion

If we used `rdfs:subClassOf` at M1, we would be asserting that `ex:OrderService` is a subclass of `ex:BaseService` in the OWL sense — which would trigger inference and break the open-world semantics. The UML generalization is a model-level relationship that should be queryable and validatable, not an OWL axiom.

The qualified form (`uml:Generalization`) allows attaching metadata like `isSubstitutable`, `generalizationSet`, and provenance.

---

## UML-DD-9: Sequence Ordering via Integer Index (sequenceNumber)

**Decision:** The temporal ordering of InteractionFragments in a sequence diagram is represented using an explicit `uml:sequenceNumber` integer property on each fragment instance, rather than RDF lists (`rdf:List`), RDF sequences (`rdf:Seq`), or blank node chains.

**Context:** In UML 2.5.1, the `Interaction::fragment` and `InteractionOperand::fragment` properties are both `{ordered}` — the position of each InteractionFragment in the collection defines its temporal position in the sequence diagram. In XMI serialisation, this ordering is implicit in the XML document order of `<fragment>` elements. RDF graphs have no inherent ordering of triples, so an explicit mechanism is needed.

UML also provides `GeneralOrdering` as a secondary mechanism for expressing partial orders between OccurrenceSpecifications that are not already ordered by the fragment list or by Message send/receive semantics.

**Approach:**

1. **Primary ordering:** `uml:sequenceNumber` (integer) on each `InteractionFragment` instance — defines the total order within a single container (Interaction or InteractionOperand)
2. **Secondary ordering:** `uml:GeneralOrdering` instances with `uml:orderingBefore` and `uml:orderingAfter` properties — for explicit partial order constraints between OccurrenceSpecifications

**Alternatives considered:**

| Approach | Pros | Cons |
|---|---|---|
| `rdf:List` | Standard RDF mechanism for ordered collections | Awkward SPARQL queries (recursive property paths), no random access, insertion requires rewriting the chain |
| `rdf:Seq` (`rdf:_1`, `rdf:_2`, ...) | Simple numbered predicates | Deprecated in modern RDF practice, non-standard predicate names |
| Blank node chains (linked list) | Pure RDF | Same SPARQL problems as `rdf:List`, plus blank node identity issues |
| **Integer index** | Simple `ORDER BY ?seq` in SPARQL, random access, easy insertion (use gaps like 10, 20, 30), consistent with BPMN pattern | Requires renumbering on reorder (mitigated by using gaps) |

**Rationale:**

- SPARQL ergonomics: `ORDER BY ?sequenceNumber` is trivial; traversing `rdf:List` requires recursive property paths (`rdf:rest*/rdf:first`)
- Consistency: the BPMN ontology in Linked.Archi uses the same integer-index pattern for SequenceFlow ordering
- Tooling: graph databases (GraphDB, Stardog, Neptune) optimize integer comparisons; list traversal is expensive
- Insertion: using gaps (10, 20, 30...) allows inserting new fragments without renumbering existing ones
- Message ordering is derived: Message M1 precedes M2 if `M1.sendEvent.sequenceNumber < M2.sendEvent.sequenceNumber`

**Example:**

```turtle
# Fragment ordering in a Login sequence diagram
ex:mos1-send a uml:MessageOccurrenceSpecification ;
    uml:covered ex:ll-user ; uml:sequenceNumber 10 .
ex:mos1-recv a uml:MessageOccurrenceSpecification ;
    uml:covered ex:ll-auth ; uml:sequenceNumber 20 .
ex:mos2-send a uml:MessageOccurrenceSpecification ;
    uml:covered ex:ll-auth ; uml:sequenceNumber 30 .
ex:mos2-recv a uml:MessageOccurrenceSpecification ;
    uml:covered ex:ll-db ;   uml:sequenceNumber 40 .

# SPARQL to get messages in order:
# SELECT ?msg ?name WHERE {
#   ?msg a uml:Message ; skos:prefLabel ?name ; uml:sendEvent ?se .
#   ?se uml:sequenceNumber ?seq .
# } ORDER BY ?seq
```

**Relationship to GeneralOrdering:**

`GeneralOrdering` is NOT a replacement for `sequenceNumber` — it is complementary:
- `sequenceNumber` defines the total order within a container (what XMI document order captures)
- `GeneralOrdering` adds explicit partial-order constraints between specific OccurrenceSpecifications (what the UML spec calls "the ability to define partial orders that may otherwise not have a specified order")

Both mechanisms are needed for full fidelity with the UML 2.5.1 Interactions metamodel.

---

## UML-DD-11: Interaction Metaclass Hierarchy (InteractionFragment as Abstract Base)

**Decision:** Model `InteractionFragment` as an abstract base class with `OccurrenceSpecification`, `CombinedFragment`, `InteractionOperand`, `InteractionUse`, `ExecutionSpecification`, `StateInvariant`, and `Continuation` as concrete subclasses. Model `MessageEnd` as a separate abstract base with `MessageOccurrenceSpecification` and `Gate` as subclasses. `MessageOccurrenceSpecification` has dual inheritance from both `OccurrenceSpecification` and `MessageEnd`.

**Rationale:** This mirrors the UML 2.5.1 metamodel hierarchy exactly (Chapter 17, ptc-18-01-01.xmi). The dual inheritance of `MessageOccurrenceSpecification` is the key structural element that connects Messages (via `sendEvent`/`receiveEvent` pointing to `MessageEnd`) to the temporal ordering (via `sequenceNumber` on `OccurrenceSpecification`/`InteractionFragment`).

```
InteractionFragment (abstract)
├── OccurrenceSpecification
│   └── MessageOccurrenceSpecification ←─── also subClassOf MessageEnd
│       └── DestructionOccurrenceSpecification
├── CombinedFragment
├── InteractionOperand
├── InteractionUse
├── ExecutionSpecification
│   └── BehaviorExecutionSpecification
├── StateInvariant
├── Continuation
└── Interaction (also subClassOf Behavior)

MessageEnd (abstract)
├── MessageOccurrenceSpecification (dual inheritance)
└── Gate
```

**Trade-off:** OWL supports multiple inheritance natively (`rdfs:subClassOf` is not exclusive), so `MessageOccurrenceSpecification rdfs:subClassOf :OccurrenceSpecification, :MessageEnd` is valid and well-supported by reasoners and SHACL validators.

---

## UML-DD-12: Enumeration Values as Named Individuals in the Ontology

**Decision:** Declare each UML Enumeration as an `owl:Class` closed with `owl:oneOf`, and declare its values as `owl:NamedIndividual` instances of that class **in the same file** — `uml-onto.ttl`. Each value is simultaneously a `skos:Concept`, and the taxonomy classifies it with `skos:narrower`. There is no `uml-reference-data.ttl`.

This is the repository's [closed enumeration pattern](../design-decisions.md#the-closed-enumeration-pattern), already used by `frameworks/TIME/` for dispositions and lifecycle states and by `frameworks/tech-radar/` for rings and quadrants, applied here to the nine UML Enumerations.

```turtle
## uml-onto.ttl — class, closure, values, and the carrier property's range
uml:MessageSort a owl:Class ;
    owl:oneOf ( uml:SynchCall uml:AsynchCall uml:AsynchSignal
                uml:CreateMessage uml:DeleteMessage uml:Reply ) .

uml:SynchCall a owl:NamedIndividual, uml:MessageSort, skos:Concept ;
    skos:prefLabel  "synchCall"@en ;
    skos:definition "A synchronous call — the sender waits for a reply."@en ;
    skos:broader    umltax:MessageSorts ;
    skos:inScheme   <https://meta.linked.archi/uml/tax#> .

uml:messageSort a owl:ObjectProperty ;
    arch:domainIncludes uml:Message ;
    arch:rangeIncludes  uml:MessageSort .

## uml-tax.ttl — navigation, reciprocal to skos:broader
umltax:MessageSorts a skos:Concept ;
    skos:broader  umltax:ByEnumerationValue ;
    skos:inScheme <https://meta.linked.archi/uml/tax#> ;
    skos:narrower uml:SynchCall, uml:AsynchCall, uml:AsynchSignal,
                  uml:CreateMessage, uml:DeleteMessage, uml:Reply .
```

**Problem it solves:** Until 0.2.0 the values lived in `uml-reference-data.ttl` as bare `skos:Concept` instances with no OWL identity at all — no `owl:NamedIndividual` declaration, no type linking them to the UML enumeration they claimed to represent. `uml:messageSort` declared `arch:rangeIncludes skos:Concept`, the shapes constrained only cardinality, and `uml:visibility` was an `owl:DatatypeProperty` with `rdfs:range xsd:string` despite documentation saying its values were SKOS concepts. Nothing at any layer distinguished a MessageSort value from a VisibilityKind value. The documented mapping to UML's `MessageSort` enumeration existed in prose only.

**Why the values live in the ontology, not a reference-data document:** a UML Enumeration and its literals are one indivisible piece of the specification. Splitting them across two documents put the class in one namespace and its only possible instances in another, so a consumer loading the ontology alone got nine classes closed over individuals it could not see, and the reference data had to `owl:imports` the ontology to make sense of itself. Reference data earns its own document when adopters are expected to extend or replace the value set — lifecycle states, environment types, domain tags. UML enumerations are the opposite case: only the OMG can add a literal, so there is nothing to extend and no reason to pay for the indirection.

**Rationale for the dual typing:** DD-7 makes SKOS the primary mechanism for enumerated value sets, and that stays — the labels, definitions, notation symbols and navigation are all SKOS. `owl:oneOf` is added because the value set is genuinely closed, which lets a property name the enumeration as its range and lets SHACL reject a member of the wrong set.

**Not punning ([DD-6](../design-decisions.md#dd-6-no-punning-owl-classes-and-skos-taxonomies-stay-separate)):** three roles, three IRIs — the class `uml:MessageSort`, the value `uml:SynchCall`, and the taxonomy concept `umltax:MessageSorts` that groups the values for browsing.

**Why the enumeration classes are not `rdfs:subClassOf uml:EnumerationLiteral`:** that class is a `uml:NamedElement`, hence an `arch:Element`. Typing enumeration values as architecture elements would place them in element queries and modelling palettes. `uml:Enumeration` and `uml:EnumerationLiteral` remain reserved for user-defined enumerations inside an M1 UML model.

**Naming:** values keep the specification's literal names except where one would collide with a metaclass in the same namespace. The VisibilityKind literal `package` is `uml:PackageVisibility` because `uml:Package` is the metaclass; the literal itself is carried by `skos:prefLabel`. Pseudostate, Transition and Connector kinds keep disambiguating suffixes for the same reason. This is the cost of the single namespace, and it is one rename against 48 values.

**Consequences:**
- Breaking change: the value IRIs moved from `https://meta.linked.archi/uml/reference-data#` to `https://meta.linked.archi/uml/onto#`. The retired namespace 301-redirects to the ontology docs.
- Breaking change: `uml:visibility` is now an `owl:ObjectProperty`. Data using the string form (`uml:visibility "private"`) must migrate to `uml:Private`, and `uml-shapes.ttl` reports the string form as a violation.
- Five enumerations (AggregationKind, ParameterDirectionKind, PseudostateKind, TransitionKind, ConnectorKind) had no carrier property at all; `uml:aggregationKind`, `uml:parameterDirection`, `uml:pseudostateKind`, `uml:transitionKind` and `uml:connectorKind` were added. The three UML attributes named simply `kind` are disambiguated, since one `uml:kind` predicate would carry three unrelated value sets.
- The UML metamodel manifest declares no `arch:referenceData`.
- Adding a value is now a metamodel change. That is the intended constraint, and it holds only as long as the source specification is the sole authority over the value set.

---

## UML-DD-13: Relationship Classes Carry Their UML Metaclass Superclasses

**Decision:** Every qualified relationship class declares the UML metaclasses it specializes *as well as*
`arch:QualifiedRelationship`. The abstract roots `uml:Relationship` and `uml:DirectedRelationship`
(UML 2.5.1 §7.8) exist for them to hang from.

```turtle
uml:Association
    rdfs:subClassOf :Classifier,               # → :Namespace → :NamedElement → :Element
                    :Relationship,
                    arch:QualifiedRelationship .
```

**Problem it solves.** Until 0.3.0 nine relationship classes were declared `rdfs:subClassOf
arch:QualifiedRelationship` and nothing else, so they reached neither `uml:NamedElement` nor
`uml:Element`. `uml:Association` was one of them. UML 2.5.1 §11.5 makes an Association a `Classifier`,
and therefore a `NamedElement` — that is exactly what lets an association be named, be typed, own
Properties, and be generalized.

The defect was invisible until two classes were compared. `uml:Transition` had been declared correctly,
with `:Namespace`; `uml:Association` had not. So an unlabelled transition failed
`umlsh:NamedElementShape` and an unlabelled association passed it — same modelling situation, opposite
validation outcome, for no reason in UML. One escaped a check the other failed because of an omission,
not a decision.

**Why `arch:domainIncludes` was not already doing this job.** It looks like it is. `uml:Association`
carried `arch:domainIncludes :Classifier`, which reads as though the class had been placed. It had not:
`arch:domainIncludes` states what a relationship *relates*, `rdfs:subClassOf` states what it *is*. The
two were conflated, and conflating them is easy precisely because for an Association both happen to
mention `Classifier`.

**Both superclasses, not a choice between them.** `uml:Relationship` says what the construct is in UML.
`arch:QualifiedRelationship` says how it behaves as an edge in the knowledge graph — it is what
`core-shapes` targets to require `arch:source` and `arch:target`, and what makes a UML edge traversable
by the same SPARQL as an ArchiMate or BPMN one. Neither implies the other, so neither can be dropped. A
UML `Relationship` is not automatically an `arch:QualifiedRelationship`: the abstract roots themselves
are not.

**Where each class landed, and why it matters.** The branch decides whether a name is even meaningful:

| Class | UML superclasses | Named? | Spec |
|---|---|---|---|
| [`uml:Association`](https://meta.linked.archi/uml/onto#Association){:target="_blank"} | [`Classifier`](https://meta.linked.archi/uml/onto#Classifier){:target="_blank"}, [`Relationship`](https://meta.linked.archi/uml/onto#Relationship){:target="_blank"} | yes | §11.5 |
| [`uml:Generalization`](https://meta.linked.archi/uml/onto#Generalization){:target="_blank"} | [`DirectedRelationship`](https://meta.linked.archi/uml/onto#DirectedRelationship){:target="_blank"} | **no** | §9.9 |
| [`uml:Dependency`](https://meta.linked.archi/uml/onto#Dependency){:target="_blank"} | [`PackageableElement`](https://meta.linked.archi/uml/onto#PackageableElement){:target="_blank"}, [`DirectedRelationship`](https://meta.linked.archi/uml/onto#DirectedRelationship){:target="_blank"} | yes | §7.8.3 |
| [`uml:Realization`](https://meta.linked.archi/uml/onto#Realization){:target="_blank"} | [`Abstraction`](https://meta.linked.archi/uml/onto#Abstraction){:target="_blank"} (→ [`Dependency`](https://meta.linked.archi/uml/onto#Dependency){:target="_blank"}) | yes | §7.8.5 |
| [`uml:Deployment`](https://meta.linked.archi/uml/onto#Deployment){:target="_blank"} | [`Dependency`](https://meta.linked.archi/uml/onto#Dependency){:target="_blank"} | yes | §19.2 |
| [`uml:Include`](https://meta.linked.archi/uml/onto#Include){:target="_blank"}, [`uml:Extend`](https://meta.linked.archi/uml/onto#Extend){:target="_blank"} | [`NamedElement`](https://meta.linked.archi/uml/onto#NamedElement){:target="_blank"}, [`DirectedRelationship`](https://meta.linked.archi/uml/onto#DirectedRelationship){:target="_blank"} | yes | §18.2 |
| [`uml:PackageImport`](https://meta.linked.archi/uml/onto#PackageImport){:target="_blank"}, [`uml:PackageMerge`](https://meta.linked.archi/uml/onto#PackageMerge){:target="_blank"} | [`DirectedRelationship`](https://meta.linked.archi/uml/onto#DirectedRelationship){:target="_blank"} | **no** | §12.2 |
| [`uml:InformationFlow`](https://meta.linked.archi/uml/onto#InformationFlow){:target="_blank"} | [`PackageableElement`](https://meta.linked.archi/uml/onto#PackageableElement){:target="_blank"}, [`DirectedRelationship`](https://meta.linked.archi/uml/onto#DirectedRelationship){:target="_blank"} | yes | §20.2 |
| [`uml:Transition`](https://meta.linked.archi/uml/onto#Transition){:target="_blank"} | [`Namespace`](https://meta.linked.archi/uml/onto#Namespace){:target="_blank"}, [`RedefinableElement`](https://meta.linked.archi/uml/onto#RedefinableElement){:target="_blank"} | yes | §14.2 |
| [`uml:ActivityEdge`](https://meta.linked.archi/uml/onto#ActivityEdge){:target="_blank"} | [`RedefinableElement`](https://meta.linked.archi/uml/onto#RedefinableElement){:target="_blank"} | yes | §15.2 |

A `Generalization` is a `DirectedRelationship` and nothing more — UML gives it no name, deliberately, and
no shape should ask for one. `uml:Realization` moved under `uml:Abstraction` rather than staying a
sibling, because §7.8.5 makes it a specialized Abstraction; that also means the whole Dependency family
now inherits `PackageableElement` from one place.

**Consequences:**

- A UML relationship can be selected as `uml:Relationship` or `uml:DirectedRelationship`, not only as
  `arch:QualifiedRelationship`. Queries that need "every UML edge regardless of kind" no longer have to
  enumerate the concrete classes.
- Shapes targeting `uml:NamedElement` now reach the relationship classes that UML says are named. That
  made the over-strict label rule visible and is what forced [UML-DD-14](#uml-dd-14-no-naming-requirement-in-the-conformance-shapes).
- `uml:Classifier` is no longer safe to target for a naming rule, since `uml:Association` is one. See
  UML-DD-14 for what to target instead.
- `uml:InformationFlow` changed from `uml:Element` to `uml:PackageableElement` — it reached `Element` by
  the shortest route before, skipping `NamedElement`, so it could not be named at all.

**Related:** [UML-DD-7](#uml-dd-7-activity-edges-and-transitions-as-archqualifiedrelationship) on why
edges are qualified relationships, [UML-DD-8](#uml-dd-8-generalization-mapped-as-both-rdfssubclassof-and-qualified-relationship)
on the M1/M2 distinction that keeps `uml:generalizes` out of `rdfs:subClassOf`, and
[DD-10](../design-decisions.md#dd-10-clean-separation-of-predicates-and-relationship-resources) on the
three-declaration pattern.

---

## UML-DD-14: No Naming Requirement in the Conformance Shapes

**Decision:** `uml/shapes#` requires no `skos:prefLabel` on anything. It constrains what a label must
*look like* — at most one, and language-tagged — not that one exists. The naming requirement lives in a
separate opt-in document, `uml/publication-shapes#`.

```turtle
## uml-shapes.ttl — no sh:minCount
umlsh:NamedElementShape
    sh:targetClass uml:NamedElement ;
    sh:property [ sh:path skos:prefLabel ; sh:maxCount 1 ; sh:datatype rdf:langString ] .

## uml-publication-shapes.ttl — opt-in, concrete classes only
umlpubsh:ClassifierLabelShape
    sh:targetClass uml:BehavioredClassifier, uml:Interface, uml:DataType,
                   uml:Signal, uml:Artifact, uml:InformationItem ;
    sh:property [ sh:path skos:prefLabel ; sh:minCount 1 ; sh:maxCount 1 ;
                  sh:datatype rdf:langString ] .
```

**Problem it solves.** UML 2.5.1 §7.4 declares `NamedElement::name` as `[0..1]`. Not one metaclass in
the specification requires a name. `umlsh:NamedElementShape` required one, so the shape rejected models
UML permits.

This was not a hypothetical margin. An unlabelled transition is the **normal** way to write a state
diagram — `[*] --> Idle` has no trigger and needs no name — and every one was reported. A converter
cannot fix it by inventing a label, because a fabricated `skos:prefLabel` is worse than an absent one: it
looks like something the author wrote, and it propagates into every document and palette downstream.

**Why this is not simply "delete the rule".** [DD-24](../design-decisions.md#dd-24-skospreflabel-is-the-canonical-label-notation-name-attributes-are-retained-source-data)
makes each metamodel own its naming rule, because `core-shapes` deliberately holds none. For ArchiMate,
BPMN and C4 that rule is grounded in specifications that do require names. UML is the case those
metamodels are not: there is no specification-grounded naming requirement to state.

But a naming requirement is still *useful* — for a document generator, a palette, a catalogue, unnamed
elements really are a defect. So the rule is kept and moved rather than deleted, and the split is the
point: `uml/shapes#` says what UML is, `uml/publication-shapes#` says what a publishable UML model is.
The first is a conformance claim, the second is a policy a consumer opts into.

**Why the publication shape targets `uml:BehavioredClassifier` and not `uml:Classifier`.** Since
[UML-DD-13](#uml-dd-13-relationship-classes-carry-their-uml-metaclass-superclasses) a `uml:Association`
is a `uml:Classifier`, as UML says it is, and an unnamed association is ordinary. Targeting `Classifier`
would reintroduce the same false positive one level down. `uml:BehavioredClassifier` reaches `uml:Class`
and its whole subtree — Component, Node, Device, ExecutionEnvironment, Stereotype, Behavior, Activity,
StateMachine, Interaction — plus Actor, UseCase and Collaboration, and no relationship class sits under
it.

**What the publication shapes deliberately leave alone:** transitions, pseudostates, states and final
states, regions, activity edges, control nodes, every relationship class, interaction fragments,
messages, parameters, comments, constraints, triggers and events. UML renders these with a glyph, an
arrow or a position rather than a name.

**Rationale by analogy.** This is the same objection that kept `ElementLabelShape` out of `core-shapes`,
and it reaches the same conclusion for the same reason: being an element and being required to carry a
name are separate questions. Two mechanisms were rejected there and are rejected here too —
`sh:severity sh:Warning` does not help, because under SHACL a report conforms only when it has no results
at all; and a `sh:sparql` exemption keyed off an annotation does not help, because SPARQL constraints see
only the data graph.

**Consequences:**

- A conformance run on a correctly converted state diagram is silent, where it previously reported every
  transition.
- Label validation now requires loading a second document. `llms.txt` and the metamodel manifest both
  flag it, and the manifest lists `uml/publication-shapes#` under `arch:formalRules` so it is
  discoverable rather than hidden.
- `sh:datatype rdf:langString` stays in the conformance shapes. A label without a language tag is a
  defect under DD-24 whether or not a label was required, and it is the most common way a converter's
  output fails validation while looking correct.
- Two validation profiles were added, `uml-instances` and `uml-publication`, both running against
  `examples/uml-example.ttl`. The `uml` profile validates the ontology against itself and so reaches no
  `uml:NamedElement` instance at all — which is why the original defect was never caught in CI.

## UML-DD-15: An Association End's Multiplicity Is a String on the Association

**Decision:** The multiplicity of each end of an Association — and so of an Aggregation and a Composition — is
`uml:sourceMultiplicity` and `uml:targetMultiplicity` on the association resource, in UML's notation (§7.5.4): `1`,
`*`, `0..1`, `1..*`. They are subproperties of the core's `arch:sourceMultiplicity` and `arch:targetMultiplicity`
(DD-46). `uml:lower` and `uml:upper` stay the bounds of a Property's multiplicity, an attribute's.

```turtle
ex:OrderLines a uml:Association ;
    arch:source            ex:Order ;
    arch:target            ex:LineItem ;
    uml:sourceMultiplicity "1" ;       # a line item belongs to exactly one order
    uml:targetMultiplicity "1..*" .    # an order has one or more line items
```

**Rationale:** In UML an association end is a Property, a member end of the Association, with its own multiplicity.
Here an Association is a qualified relationship with two ends, its `arch:source` and `arch:target`, and no Property
for either, so each end's multiplicity is on the relationship resource. Two `uml:lower`/`uml:upper` pairs could not
be told apart there, and the string is what the core gives every language, so a tool reads and draws a UML
association's multiplicity as it does an ArchiMate relationship's.

*Why UML's own properties.* UML's specification defines multiplicity, so UML says so with its own terms, citing
§11.5 and §7.5, as ArchiMate 4.0 does with its own. UML's rules for a multiplicity — the lower bound a non-negative
integer, the upper not less than it — are the core's, so `uml/shapes#` adds no shape: the core's checks them.

*Why `uml:lower` and `uml:upper` stay.* An attribute is not a relationship end: its multiplicity is on the Property,
and integers are what it has. The two forms correspond: lower `1` and upper `-1` is `1..*`.

*Not the multiplicity in UML-DD-1.* There, multiplicity is the UML metamodel's own — a Property has at most one
`lower` — and is a SHACL shape in `uml/shapes#`, which checks a model. An association end's multiplicity is part of a
model: data, which nothing in the model is checked against. A shape or a schema that enforces it on the instances of
the Classifiers is generated from the model (DD-46).

**Not covered:** an end's `isOrdered`, `isUnique` and navigability, and associations of more than two ends.

---

## References

- [Design Decisions (repo-wide)](../design-decisions.md) — DD-1 through DD-25
- [DD-24: `skos:prefLabel` is the Canonical Label](../design-decisions.md#dd-24-skospreflabel-is-the-canonical-label-notation-name-attributes-are-retained-source-data)
- [DD-25: One Framework IRI per Language Family](../design-decisions.md#dd-25-one-archframework-iri-per-language-family)
- [DD-5: MOF↔OWL Equivalence](../design-decisions.md#dd-5-mofowl-equivalence-why-rdf-can-represent-any-mof-based-modelling-language)
- [UML Ontology Deep Dive](uml-ontology-deep-dive.md)
- [ODM 1.1 Specification](https://www.omg.org/spec/ODM/1.1/)
- [UML 2.5.1 Specification](https://www.omg.org/spec/UML/2.5.1/)
- [ArchiMate Design Decisions](../archimate/design-decisions.md) — Parallel module-level decisions
