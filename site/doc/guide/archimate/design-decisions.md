---
title: "ArchiMate Ontology Design Decisions — Modelling Rationale in OWL, SHACL, and SKOS"
description: "Architecture decision records (ADRs) for the ArchiMate ontology module in Linked.Archi — why concrete elements use rdfs:subClassOf for layer and aspect classification, how OWL classes and SKOS concepts divide responsibilities, and how user-defined specializations map to rdfs:subClassOf, and other profiles to mixin classes, without a separate profile mechanism."
date: 2025-05-07
date_modified: 2026-12-10
tags: [archimate, design-decisions, ontology-design, architecture-decisions]
mainEntity: "https://meta.linked.archi/archimate3/onto#"
about:
  - "https://meta.linked.archi/archimate3/onto#"
  - "https://meta.linked.archi/core#"
---
# ArchiMate Ontology — Design Decisions

Before you extend the ArchiMate ontology or trust its constraints, you need to know why it is built the way it is — why concrete elements inherit through `rdfs:subClassOf`, why validation rules live in SHACL rather than OWL, and why specializations reuse subclassing instead of a dedicated profile mechanism. This page records those decisions and the trade-offs behind them.

Design decisions specific to the ArchiMate modelling language ontology. For repo-wide decisions
that apply to all Linked.Archi ontologies, see [Design Decisions](../design-decisions.md).

---

## AM-DD-1: Abstract Classification via rdfs:subClassOf (Layer × Aspect)

**Decision:** Concrete ArchiMate elements use `rdfs:subClassOf` to inherit from both their aspect class (e.g., `am:InternalBehaviorElement`) and their layer class (e.g., `am:BusinessLayerElement`), alongside `arch:Element`. The abstract classes and concrete elements all live in the `am:` namespace within `archimate3.2-onto.ttl`. A separate SKOS taxonomy (`archimate3.2-tax.ttl`) provides navigation and UI classification.

```turtle
:BusinessProcess
    rdfs:subClassOf  :Process,               # abstract, a kind of :InternalBehaviorElement
                     :BusinessLayerElement,
                     arch:Element .
```

**Rationale:** The abstract categories (BehaviorElement, ActiveStructureElement, BusinessLayerElement, etc.) are genuine semantic types — they determine what relationships an element can participate in. This is exactly what `rdfs:subClassOf` is for. SHACL shapes use `rdf:type/rdfs:subClassOf*` property paths to query the hierarchy, which is the simplest and most standard pattern.

**Why both OWL classes and SKOS concepts?**

The OWL classes and the SKOS concepts in the taxonomy are NOT duplicates. They serve complementary purposes:

| | OWL classes (`am:` in onto) | SKOS concepts (`amtax:` in tax) |
|---|---|---|
| Example | [`am:ActiveStructureElement`](https://meta.linked.archi/archimate3/onto#ActiveStructureElement){:target="_blank"} | [`amtax:ActiveStructureAspect`](https://meta.linked.archi/archimate3/tax#ActiveStructureAspect){:target="_blank"} |
| Purpose | Formal semantics — determines what relationships an element can participate in | Navigation — organizes elements for UI palettes, filtering, and visualization tools |
| Used by | SHACL shapes via `rdf:type/rdfs:subClassOf*` | Modelling tools via `skos:broader`/`skos:narrower` |
| Use case | "In core layers, assignment can only originate from ActiveStructureElements" — SHACL walks the class hierarchy to enforce this | "Show all Business Layer elements in the palette" — tool queries `skos:narrower` of [`amtax:BusinessLayer`](https://meta.linked.archi/archimate3/tax#BusinessLayer){:target="_blank"} |
| Linked via | `rdfs:seeAlso` on each SKOS concept pointing to its OWL class | |

The OWL hierarchy defines what things ARE. The SKOS taxonomy defines how things are PRESENTED. A `BusinessActor` IS-A `ActiveStructureElement` (formal, used in constraints). A `BusinessActor` is FILED UNDER `ActiveStructureAspect` (navigational, used in UIs).

**Trade-off:** Multiple inheritance via `rdfs:subClassOf` means instances are inferred to be members of all ancestor classes. In practice this is acceptable because Linked.Archi uses minimal OWL (DD-2) and SHACL for validation — no DL reasoner materializes the full closure.

---

## AM-DD-2: Specialization via rdfs:subClassOf (No Dedicated Profile Mechanism)

**Decision:** ArchiMate user-defined specializations are modelled as `rdfs:subClassOf` the parent element type. No separate profile or specialization framework is introduced.

```turtle
myorg:CloudApplicationComponent
    a               owl:Class ;
    rdfs:subClassOf am:ApplicationComponent ;
    skos:prefLabel  "Cloud Application Component"@en ;
    skos:definition "An application component deployed as a cloud-native service."@en .
```

**Rationale:** `rdfs:subClassOf` is the standard OWL/RDFS mechanism for specialization and already provides everything a profile system would need:

- **SHACL shape inheritance** — Shapes targeting `am:ApplicationComponent` via `rdf:type/rdfs:subClassOf*` automatically apply to `myorg:CloudApplicationComponent` instances. No shape duplication or profile-aware validation logic required.
- **Relationship validity** — The generated relationship shapes (from the ArchiMate matrix) use class hierarchy paths. A subclass inherits all valid source/target pairs from its parent.
- **Taxonomy membership** — SKOS concepts linked to the parent class via `rdfs:seeAlso` remain navigable. Organizations can extend the taxonomy with their own SKOS concepts for the specialization.
- **Visual notation** — A subclass with nothing of its own, neither a `VisualNotation` nor a picture (`arch:prefVisNotation`), is drawn as its parent, the nearest class with a `VisualNotation`. One that names a picture and has no `VisualNotation` is drawn with its picture ([Fallback Logic](../visual-notation-guide.md#fallback-logic)). One with a look that differs gets a `VisualNotation` in the organization's notation set, `arch-vis:basedOn` its parent type's, and says only what differs: a stereotype in its label, a glyph, a colour. It takes the rest from the parent's, including the parent's look for each audience (core-vis 0.12, [DD-49](../design-decisions.md#dd-49-a-notation-may-be-based-on-another-a-specializations-says-only-what-differs)).

```turtle
myorg-not:CloudApplicationComponentNotation
    a                        arch-vis:VisualNotation ;
    arch-vis:notationFor     myorg:CloudApplicationComponent ;
    arch-vis:inNotationSet   myorg-not:Notation ;
    arch-vis:basedOn         <https://meta.linked.archi/archimate3/notation#ApplicationComponentNotation> ;
    arch-vis:labelExpression [
        a                   arch-vis:LabelExpression ;
        arch-vis:expression "«{type}»\n{name}"
    ] .
```

Organizations bundle their specializations into a custom metamodel that imports the ArchiMate ontology and declares itself as an `arch:Metamodel` (see [DD-13](../design-decisions.md#dd-13-metamodel-as-manifest-separate-from-ontology)):

```turtle
myorg-mm:MyOrgMetamodel
    a                    arch:Metamodel ;
    owl:imports          <https://meta.linked.archi/archimate3/onto#> ;
    arch:modelConcepts   <https://myorg.example/metamodel/onto#> ;
    arch:formalRules     <https://myorg.example/metamodel/shapes#> ;
    arch:notationSet     myorg-not:Notation .
```

The manifest names the notation set that the specializations' descriptors are in, as it names their ontology and their shapes. The [Cloud Platform example](../../practice/cloud-platform-walkthrough.md) is such a metamodel, on ArchiMate 4.0: specializations with their attributes and shapes, and a notation set whose descriptors are based on their parent types'.

**Why not a dedicated profile mechanism?** A profile system would add a layer of indirection (profile → specialization → element) that duplicates what `rdfs:subClassOf` already does. The ArchiMate specification's own Specialization relationship maps directly to `rdfs:subClassOf` — the semantic web already has the concept built in. Adding a parallel mechanism would create two ways to do the same thing, with the risk that tools and shapes need to understand both.

Activation is handled at the graph level — load the extension ontology or don't. This is strictly more powerful than UML-style profile application because it composes freely across modelling languages. An organization can create a single metamodel that combines ArchiMate, C4, and custom elements, importing what it needs:

```turtle
myorg-mm:MyOrgMetamodel
    a              arch:Metamodel ;
    owl:imports    <https://meta.linked.archi/archimate3/onto#> ,
                   <https://meta.linked.archi/c4/onto#> ;
    arch:modelConcepts <https://myorg.example/metamodel/onto#> .
```

**A profile that is not a specialization is a mixin class.** A set of attributes that concepts of several types can carry, and that is not a kind of its own, is a class outside the element hierarchy: not under `arch:Element`, so no palette offers it as a type. A concept that carries it is typed with it as well as with its element type. Its attributes are properties with a shape that targets the class, and the element types it may be given to are a constraint of the same shape:

```turtle
myorg:CostTracked
    a               owl:Class ;
    skos:prefLabel  "Cost tracked"@en ;
    skos:definition "A concept whose yearly running cost is recorded."@en .

myorg:annualCost
    a                   owl:DatatypeProperty ;
    skos:prefLabel      "Annual cost"@en ;
    arch:domainIncludes myorg:CostTracked .

myorg-shapes:CostTrackedShape
    a              sh:NodeShape ;
    sh:targetClass myorg:CostTracked ;
    sh:property    [ sh:path myorg:annualCost ; sh:datatype xsd:decimal ; sh:maxCount 1 ] ;
    sh:or          ( [ sh:class am:ApplicationComponent ] [ sh:class am:Node ] ) .

ex:billing
    a                am:ApplicationComponent, myorg:CostTracked ;
    skos:prefLabel   "Billing"@en ;
    myorg:annualCost 120000.0 .
```

A specialization is still a subclass: it is a kind of its parent, with a name, a palette entry and possibly a look of its own. A mixin adds attributes to concepts of the types they suit, whatever their kind. A specialization with attributes of its own is a subclass whose properties have a shape that targets it.

**Where a model's own specializations and profiles live.** A specialization or a profile that the organization shares is published in a custom metamodel, as above, and a model that uses it names that metamodel with `arch:modelConformsToMetamodel`. One that only a single model uses is kept in that model's own graph, with the model's concepts, and travels with it. A model that names a custom metamodel keeps its specializations and profiles there, so the model and its metamodel do not both declare them.

What a model keeps of its own is the class, its properties and their shape. A look of its own is a `VisualNotation` that the model keeps as well, `arch-vis:basedOn` its parent type's and `arch-vis:inNotationSet` the language's published notation set. A model declares no notation set and no presentation contexts: those are a metamodel's, named by its manifest (`arch:notationSet`, `arch:presentationContextScheme`), and an organization that wants its own publishes a custom metamodel.
