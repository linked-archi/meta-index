---
title: "Build Your Own ArchiMate Metamodel and Content Framework"
description: "How to extend ArchiMate 4.0 with organization-specific concepts and build a complete content framework — from custom element types through SHACL validation to document generation."
date: 2025-05-07
date_modified: 2026-12-10
tags: [metamodel, customization, ArchiMate, SHACL, ontology-design, modeling-tool]
mainEntity: "https://meta.linked.archi/core#Metamodel"
about:
  - "https://meta.linked.archi/core#Metamodel"
  - "https://meta.linked.archi/archimate4/onto#"
  - "https://www.w3.org/ns/shacl#"
  - "https://www.w3.org/2004/02/skos/core#"
---
# Build Your Own Content Framework and Modelling Tool with Linked.Archi

Standard ArchiMate gives you a fixed vocabulary, but most organizations need their own concepts — microservices, controls, capability tiers — with validation and documentation that stay in sync as the model evolves. This guide shows how to extend ArchiMate 4.0 with organization-specific concepts and build a complete content framework — from custom element types through SHACL validation to document generation. The result is a metamodel that a modelling tool can consume to provide a palette, validation, viewpoints, and deliverable generation.

ArchiMate 4.0 serves as the reference implementation. Every pattern shown here is taken from the actual ArchiMate 4.0 semantic assets in this repository.

---

## What a Complete Metamodel Looks Like

A Linked.Archi metamodel is not a single file — it's a collection of resources, each with a specific role:

```mermaid
flowchart LR
    subgraph metamodel["my-metamodel/"]
        direction TB
        onto["my-onto.ttl — Elements + relationships (OWL)"]
        manifest["my-metamodel.ttl — Manifest (entry point for tools)"]
        tax["my-tax.ttl — Classification (SKOS)"]
        shapes["my-shapes.ttl — Validation rules (SHACL)"]
        notation["my-notation.ttl — Visual notation set (shapes, colors, icons)"]
        viewpoints["my-viewpoints.ttl — Viewpoint definitions"]
        templates["my-deliverable-templates.ttl — Document templates with SPARQL"]
        refdata["my-reference-data.ttl — Controlled vocabularies"]
        contexts["my-presentation-contexts.ttl — Stakeholder rendering themes"]
        icons["icons/ — SVG icons (*.svg composites + glyphs/*.svg badges)"]
        tplfiles["templates/*.md.hbs — Handlebars templates for generation"]
    end
```

ArchiMate 4.0 has all 14 files. You don't need all of them to start — the minimum is the ontology + manifest. Add the others incrementally.

---

## Step 1: Define Your Elements (Ontology)

Every element type subclasses `arch:Element`. Every relationship follows the three-declaration pattern.

**Reference:** `modelingLanguages/archimate/4.0/archimate4-onto.ttl` (1,067 lines, 55 elements, 11 relationships)

Paste this into your ontology to extend ArchiMate 4.0 with a custom element, property, and relationship:

```turtle
@prefix owl:     <http://www.w3.org/2002/07/owl#> .
@prefix rdfs:    <http://www.w3.org/2000/01/rdf-schema#> .
@prefix skos:    <http://www.w3.org/2004/02/skos/core#> .
@prefix arch:    <https://meta.linked.archi/core#> .
@prefix am4:     <https://meta.linked.archi/archimate4/onto#> .
@prefix :        <https://meta.linked.archi/mymodel/onto#> .

# Extend ArchiMate 4.0 with organization-specific concepts
<https://meta.linked.archi/mymodel/onto#>
    a owl:Ontology ;
    owl:imports <https://meta.linked.archi/archimate4/onto#> ;
    dc:title "My Organization Metamodel"@en .

# Custom element extending ArchiMate
:Microservice
    a               owl:Class ;
    rdfs:subClassOf am4:ApplicationComponent ;
    skos:prefLabel  "Microservice"@en ;
    skos:definition "A fine-grained, independently deployable service."@en ;
    arch:prefVisNotation "https://example.com/icons/microservice.svg" .

# Custom property
:resilienceLevel
    a                   owl:DatatypeProperty ;
    skos:prefLabel      "Resilience Level"@en ;
    arch:domainIncludes :Microservice ;
    rdfs:range          xsd:string .

# Custom relationship — three declarations
:dependsOn
    a                    owl:ObjectProperty ;
    skos:prefLabel       "Depends On"@en ;
    arch:domainIncludes  :Microservice ;
    arch:rangeIncludes   am4:ApplicationComponent .

:Dependency
    a                    owl:Class ;
    rdfs:subClassOf      arch:QualifiedRelationship ;
    arch:unqualifiedForm :dependsOn ;
    skos:prefLabel       "Dependency"@en .

:qualifiedDependency
    a                    owl:ObjectProperty ;
    rdfs:range           :Dependency ;
    arch:unqualifiedForm :dependsOn .
```

In ArchiMate's terms `:Microservice` is a specialization and `:resilienceLevel` an attribute of a profile. In Linked.Archi a specialization is a subclass, and its attributes are properties with a shape that targets it (Step 4); no dedicated profile mechanism is needed ([AM-DD-2](../guide/archimate/design-decisions.md#am-dd-2-specialization-via-rdfssubclassof-no-dedicated-profile-mechanism)).

**What a tool gets from this:**
- Element palette: query `?class rdfs:subClassOf+ arch:Element . FILTER NOT EXISTS { ?class arch:isAbstractClass true }` → get only concrete (instantiable) element types with labels and icons
- Relationship palette: query `?class rdfs:subClassOf arch:QualifiedRelationship` → get all relationship types with `arch:unqualifiedForm` (the predicate) and `arch:domainIncludes`/`arch:rangeIncludes` (valid connections)
- Abstract classes (marked with `arch:isAbstractClass true`) are used for classification and validation but excluded from the palette

---

## Step 2: Create the Metamodel Manifest

The manifest is the entry point for tools. It declares what resources make up the metamodel.

**Reference:** `modelingLanguages/archimate/4.0/archimate4-metamodel.ttl`

Use this pattern to declare, from a single IRI, every resource that makes up your metamodel:

```turtle
:MyMetamodel
    a                        arch:Metamodel ;
    skos:prefLabel           "My Organization Metamodel"@en ;
    arch:basedOnFramework    :MyFramework ;
    arch:modelConcepts       <https://meta.linked.archi/mymodel/onto#> ;
    arch:formalRules         <https://meta.linked.archi/mymodel/shapes#> ;
    arch:architectureViewpoints <https://meta.linked.archi/mymodel/viewpoints#> ;
    arch:conceptClassification <https://meta.linked.archi/mymodel/tax#> ;
    arch:notationSet         mynot:MyStandardNotation ;
    arch:hasDeliverableTemplate :MyDocument ;
    arch:referenceData       myref:MyReferenceData ;
    arch:presentationContextScheme mypres:MyPresentationContexts .
```

**What a tool gets from this:** A single IRI to discover everything — load the metamodel, follow the properties, and you have the complete modelling language including visual notation.

---

## Step 3: Add Classification (Taxonomy)

SKOS concept schemes organize elements for palette grouping, filtering, and navigation.

**Reference:** `modelingLanguages/archimate/4.0/archimate4-tax.ttl` (234 lines)

Paste this to group your elements into SKOS concept schemes that drive palette grouping and filtering:

```turtle
<https://meta.linked.archi/mymodel/tax#>
    a                skos:ConceptScheme ;
    skos:prefLabel   "My Model Classification"@en ;
    skos:hasTopConcept :BusinessDomain, :TechnologyDomain .

:BusinessDomain
    a skos:Concept ; skos:topConceptOf <https://meta.linked.archi/mymodel/tax#> ;
    skos:prefLabel "Business Domain"@en .

:TechnologyDomain
    a skos:Concept ; skos:topConceptOf <https://meta.linked.archi/mymodel/tax#> ;
    skos:prefLabel "Technology Domain"@en .

# Link OWL classes to SKOS concepts for palette grouping
am4:BusinessActor rdfs:seeAlso :BusinessDomain .
:Microservice rdfs:seeAlso :TechnologyDomain .
```

**What a tool gets from this:** Palette groups — "Business Domain" contains BusinessActor, BusinessRole, etc. "Technology Domain" contains Microservice, Node, etc.

---

## Step 4: Add Validation (SHACL Shapes)

SHACL shapes validate model data — required properties, valid relationship source/target types, cardinalities.

**Reference:** `modelingLanguages/archimate/4.0/archimate4-relationship-shapes.ttl` (6,573 lines — generated from validity matrix)

Use these SHACL shapes to validate model data on save — required properties and valid relationship source/target types:

```turtle
# Every Microservice must have a label and resilience level
:MicroserviceShape
    a sh:NodeShape ;
    sh:targetClass :Microservice ;
    sh:property [
        sh:path skos:prefLabel ;
        sh:minCount 1 ;
        sh:message "Every Microservice must have a name."@en ;
    ] ;
    sh:property [
        sh:path :resilienceLevel ;
        sh:minCount 1 ;
        sh:in ( "critical" "high" "medium" "low" ) ;
        sh:message "Microservice must have a resilience level."@en ;
    ] .

# Dependency relationship: source must be Microservice, target must be ApplicationComponent
:DependencyShape
    a sh:NodeShape ;
    sh:targetClass :Dependency ;
    sh:property [
        sh:path arch:source ;
        sh:class :Microservice ;
    ] ;
    sh:property [
        sh:path arch:target ;
        sh:class am4:ApplicationComponent ;
    ] .
```

**What a tool gets from this:** Validation on save — red squiggles when a relationship has an invalid source/target, or when a required property is missing.

---

## Step 5: Define Viewpoints

Viewpoints specify which element types are allowed in which view, for which stakeholders, addressing which concerns.

**Reference:** `modelingLanguages/archimate/4.0/archimate4-viewpoints.ttl` (777 lines, 25 viewpoints)

Paste this to define a viewpoint that restricts the palette to a chosen set of element types for a given stakeholder:

```turtle
:MicroserviceDependencyViewpoint
    a               arch:Viewpoint ;
    skos:prefLabel  "Microservice Dependency View"@en ;
    skos:definition "Shows microservices and their dependencies."@en ;
    arch:includesConcept :Microservice, am4:ApplicationComponent, :Dependency ;
    arch:targetsStakeholder :Developer, :Architect ;
    arch:viewpointFramesConcern archvp:DependencyConcern ;
    arch:viewpointHasPurpose archvp:Designing ;
    arch:viewType arch:Diagram .
```

**What a tool gets from this:** Viewpoint-filtered palette — when the user opens a "Microservice Dependency View", only Microservice, ApplicationComponent, and Dependency are available in the palette.

---

## Step 6: Add Deliverable Templates with SPARQL

Deliverable templates define document structure with SPARQL queries that extract data from the knowledge graph.

**Reference:** `modelingLanguages/archimate/4.0/archimate4-deliverable-templates.ttl` + `templates/*.md.hbs`

Use this pattern to define a deliverable template whose sections carry SPARQL queries that pull data from the graph:

```turtle
:MicroserviceCatalog
    a                       arch:DeliverableTemplate ;
    skos:prefLabel          "Microservice Catalog"@en ;
    arch:templateHasSection :MC-S1, :MC-S2 ;
    arch:templateResource   "templates/microservice-catalog.md.hbs"^^xsd:anyURI ;
    arch:templateHasFormat  archdt:MarkdownFormat ;
    arch:templateTargetsPurpose archvp:Informing .

:MC-S1 a arch:TemplateSection ;
    arch:sectionOrder 1 ;
    skos:prefLabel "Microservice Inventory"@en ;
    arch:sectionResultKey "microservices" ;
    arch:sectionQuery """
        PREFIX : <https://meta.linked.archi/mymodel/onto#>
        SELECT ?ms ?label ?resilience WHERE {
            ?ms a :Microservice ;
                skos:prefLabel ?label ;
                :resilienceLevel ?resilience .
        } ORDER BY ?label
    """^^xsd:string .
```

The Handlebars template renders the query results:

```handlebars
## Microservice Inventory

| Service | Resilience Level |
|---------|-----------------|
{{#each microservices}}
| {{this.label}} | {{this.resilience}} |
{{/each}}
```

**What a tool gets from this:** Document generation — execute the SPARQL queries against the model, assemble the JSON context, render the Handlebars template → produce a Markdown/HTML/PDF document.

---

## Step 7: Add Visual Notation (NotationSet)

A notation set defines the default visual appearance for each element and relationship — shape, colour, icon, line style. This is what palette generators and diagram editors use to render concepts.

**Reference:** `modelingLanguages/archimate/4.0/archimate4-notation.ttl` (written by hand, like every notation file)

Paste this into your notation set to define the shape, colour, icon, and line style each concept renders with:

```turtle
@prefix xsd:      <http://www.w3.org/2001/XMLSchema#> .
@prefix skos:     <http://www.w3.org/2004/02/skos/core#> .
@prefix arch:     <https://meta.linked.archi/core#> .
@prefix arch-vis: <https://meta.linked.archi/core-vis#> .
@prefix myonto:   <https://meta.linked.archi/mymodel/onto#> .
@prefix :         <https://meta.linked.archi/mymodel/notation#> .

:MyStandardNotation
    a               arch-vis:NotationSet ;
    skos:prefLabel  "My Model Standard Notation"@en .

:MicroserviceNotation
    a                    arch-vis:VisualNotation ;
    arch-vis:notationFor myonto:Microservice ;
    arch-vis:inNotationSet :MyStandardNotation ;
    arch:prefVisNotation  <https://example.com/icons/microservice.svg> ;
    arch-vis:defaultStyle [
        a                      arch-vis:Style ;
        arch-vis:shapeType     arch-vis:RoundedRectangle ;
        arch-vis:fillColor     "#C9E7CB" ;
        arch-vis:lineColor     "#000000" ;
        arch-vis:iconSymbol    "https://example.com/icons/glyphs/hexagon-nodes.svg"^^xsd:anyURI ;
        arch-vis:iconPlacement arch-vis:TopRight ;
        arch-vis:defaultWidth  "120.0"^^xsd:double ;
        arch-vis:defaultHeight "55.0"^^xsd:double ;
    ] .

:DependencyNotation
    a                    arch-vis:VisualNotation ;
    arch-vis:notationFor myonto:Dependency ;
    arch-vis:inNotationSet :MyStandardNotation ;
    arch-vis:lineStyle    arch-vis:DashedLine ;
    arch-vis:sourceDecor  arch-vis:NoDecoration ;
    arch-vis:targetDecor  arch-vis:OpenArrowhead .
```

The core shapes are `RoundedRectangle`, `Rectangle`, `Octagon`, `Ellipse`, `Circle`, `Hexagon`, `Diamond` and
`Parallelogram`. A shape of your own goes in your notation file, with a core fallback and its geometry as path
templates — SVG path data whose numbers may be `{expressions}` over the width `w`, the height `h` and named
variables — so a tool draws it from the data:

```turtle
:EventStore
    a                       arch-vis:ShapeType ;
    skos:prefLabel          "Event Store"@en ;
    arch-vis:fallbackShape  arch-vis:Rectangle ;
    arch-vis:shapeVariables "b = min(h * 0.17, 14)" ;
    arch-vis:outlinePath    "M0,0 L{w},0 L{w},{h} L0,{h} Z" ;
    arch-vis:detailPath     "M0,{b} L{w},{b} M0,{h - b} L{w},{h - b}" ;   # a band at the top and the bottom
    arch-vis:contentBox     "0 {b} {w} {h - 2 * b}" .                    # the label goes between them

# … and in a style:  arch-vis:shapeType :EventStore ;
```

A style can also give the label its own colour (`arch-vis:fontColor`, for white text on a dark fill) and dash the
outline (`arch-vis:borderStyle arch-vis:DashedLine`). Relationship ends need nothing of yours: each decoration in
core-vis names its published marker symbol.

Then link the notation set from the metamodel manifest and presentation contexts:

```turtle
# In my-metamodel.ttl
:MyMetamodel
    arch:notationSet :MyStandardNotation .

# In my-presentation-contexts.ttl
:ArchitectContext
    arch:usesNotationSet :MyStandardNotation .
```

**What a tool gets from this:**
- **Palette rendering** — shape, colour, icon, label colour and dimensions for each element type, including shapes your notation declares
- **Relationship rendering** — line style and endpoint decorations, drawn from the published marker symbols
- **Context-aware switching** — different audiences can get different notation sets
- **Rendered images** — `arch:prefVisNotation` SVG for docs and static catalogues

For the full visual notation architecture, see the [Visual Notation Guide](../guide/visual-notation-guide.md).

### A Type That Specializes Another — Say Only What Differs

Written whole as above, the microservice's descriptor replaces its parent type's look. To keep that look and change
one thing, base the descriptor on the parent type's with `arch-vis:basedOn` and say only what differs — here an
ArchiMate 4.0 application component with «Microservice» above its name:

```turtle
@prefix archimate4not: <https://meta.linked.archi/archimate4/notation#> .

:MicroserviceNotation
    a                        arch-vis:VisualNotation ;
    arch-vis:notationFor     myonto:Microservice ;      # rdfs:subClassOf am4:ApplicationComponent
    arch-vis:inNotationSet   :MyStandardNotation ;
    arch-vis:basedOn         archimate4not:ApplicationComponentNotation ;
    arch-vis:labelExpression [
        a                   arch-vis:LabelExpression ;
        arch-vis:expression "«{type}»\n{name}"
    ] .
```

A change to the parent type's descriptor reaches it, and in a context drawn with another notation set it looks as its
parent type does there. See [A notation based on another](../guide/visual-notation-guide.md#a-notation-based-on-another);
the [Cloud Platform Walkthrough](cloud-platform-walkthrough.md) writes a whole notation this way.

### Multiple Notation Sets — Same Model, Different Views

You can define multiple notation sets for the same metamodel. A notation set is a look for an audience; a kind of
element that needs a look of its own is a subclass with a descriptor of its own instead (C4 draws `c4:Database`, a
subclass of `c4:Container`, as a cylinder). The most common pattern: one set with standard ArchiMate notation (for
architects) and another with vendor icons (for developers/ops):

```turtle
## Standard ArchiMate notation — ShapeWithBadge mode
:MyStandardNotation
    a arch-vis:NotationSet ;
    skos:prefLabel "Standard Notation"@en .

:EC2StandardNotation
    a arch-vis:VisualNotation ;
    arch-vis:notationFor myonto:EC2Instance ;
    arch-vis:inNotationSet :MyStandardNotation ;
    arch-vis:defaultStyle [
        arch-vis:renderingMode arch-vis:ShapeWithBadge ;
        arch-vis:shapeType     arch-vis:RoundedRectangle ;
        arch-vis:fillColor     "#C9E7F5" ;
        arch-vis:iconSymbol    "https://d1.awsstatic.com/icons/Arch_Amazon-EC2_16.svg"^^xsd:anyURI ;
        arch-vis:iconPlacement arch-vis:TopRight ;
    ] .

## AWS icon notation — IconCentric mode
:AWSIconNotation
    a arch-vis:NotationSet ;
    skos:prefLabel "AWS Architecture Icons"@en .

:EC2IconNotation
    a arch-vis:VisualNotation ;
    arch-vis:notationFor myonto:EC2Instance ;
    arch-vis:inNotationSet :AWSIconNotation ;
    arch-vis:defaultStyle [
        arch-vis:renderingMode arch-vis:IconCentric ;
        arch-vis:iconSymbol    "https://d1.awsstatic.com/icons/Arch_Amazon-EC2_64.svg"^^xsd:anyURI ;
        arch-vis:iconPlacement arch-vis:Center ;
        arch-vis:defaultWidth  "64.0"^^xsd:double ;
        arch-vis:defaultHeight "64.0"^^xsd:double ;
    ] .
```

Then link each PresentationContext to the appropriate set:

```turtle
mypres:ArchitectContext  arch:usesNotationSet :MyStandardNotation .
mypres:DeveloperContext  arch:usesNotationSet :AWSIconNotation .
```

The underlying model data is identical — only the visual rendering changes based on who's looking. This works for AWS, Azure, GCP, Kubernetes, or any vendor icon set.

---

## Step 8: Add Reference Data and Presentation Contexts

Reference data provides controlled vocabularies (lifecycle states, environment types). Presentation contexts define stakeholder-specific rendering themes.

**Reference:** `modelingLanguages/archimate/4.0/archimate4-reference-data.ttl`, `archimate4-presentation-contexts.ttl`

These are SKOS ConceptSchemes — see the ArchiMate 4.0 files for the pattern.

---

## How a Modelling Tool Consumes This

A tool that understands the Linked.Archi metamodel pattern can:

1. **Discover** — load the `arch:Metamodel` IRI, follow `arch:modelConcepts`, `arch:formalRules`, `arch:architectureViewpoints`, `arch:notationSet`, etc.
2. **Build palette** — query element and relationship classes from the ontology, group by SKOS taxonomy
3. **Render palette** — read `arch:notationSet` → query `VisualNotation` instances → get shape, colour, icon per concept
4. **Filter by viewpoint** — query `arch:includesConcept` to restrict the palette per view
5. **Validate** — load SHACL shapes, validate on every edit
6. **Render elements** — use `arch-vis:defaultStyle` for shape/colour/icon, or `arch:prefVisNotation` for pre-rendered SVG
7. **Generate documents** — execute `arch:sectionQuery` SPARQL, render Handlebars templates
8. **Adapt to stakeholder** — switch PresentationContext → follow `arch:usesNotationSet` → get context-appropriate notation

Run this query to discover every linked resource from a single metamodel IRI:

```sparql
# Tool bootstrap query — discover everything from the metamodel IRI
PREFIX arch: <https://meta.linked.archi/core#>

SELECT ?property ?value WHERE {
    <https://meta.linked.archi/mymodel/metamodel#MyMetamodel> ?property ?value .
    VALUES ?property {
        arch:modelConcepts
        arch:formalRules
        arch:architectureViewpoints
        arch:conceptClassification
        arch:hasDeliverableTemplate
        arch:referenceData
        arch:presentationContextScheme
    }
}
```

---

## The ArchiMate 4.0 Reference

ArchiMate 4.0 is the most complete reference implementation in this repository:

| Resource | File | Lines | What it demonstrates |
|----------|------|-------|---------------------|
| Ontology | [`archimate4-onto.ttl`](https://meta.linked.archi/archimate4/onto){:target="_blank"} | 1,067 | 55 elements, 11 relationships, three-declaration pattern |
| Metamodel | [`archimate4-metamodel.ttl`](https://meta.linked.archi/archimate4/metamodel){:target="_blank"} | 130 | Manifest linking all resources |
| Taxonomy | [`archimate4-tax.ttl`](https://meta.linked.archi/archimate4/tax){:target="_blank"} | 234 | Domain-based classification |
| Notation | [`archimate4-notation.ttl`](https://meta.linked.archi/archimate4/notation){:target="_blank"} | ~700 | Visual notation set — shape, colour, icon per concept |
| Relationship shapes | [`archimate4-relationship-shapes.ttl`](https://meta.linked.archi/archimate4/shapes){:target="_blank"} | 16,920 | Generated: 329 qualified source shapes + 43 for direct triples |
| Element shapes | [`archimate4-element-shapes.ttl`](https://meta.linked.archi/archimate4/element-shapes){:target="_blank"} | 338 | 12 shapes: names, self-loops and cycles, junctions, attributes |
| Relationship tables | [`archimate4-relationship-tables.ttl`](https://meta.linked.archi/archimate4/relationship-tables){:target="_blank"} | 1,007 | Generated: the same tables as the relationship shapes, as lookups — what the derivation rules read |
| Derivation rules | [`archimate4-derivation-rules.ttl`](https://meta.linked.archi/archimate4/derivation){:target="_blank"} | 1,599 | Generated: DR1–DR8 (valid) + PDR1–PDR12 (potential), with the restrictions of Appendix B.4 and, for the potential rules, the relationship tables; potential relationships are never premises; each derivation a qualified relationship (RDF 1.2) with its certainty and provenance; a validation shape checks B.4 on derivations from elsewhere |
| Principle shapes | [`archimate4-principle-shapes.ttl`](https://meta.linked.archi/archimate4/principle-shapes){:target="_blank"} | 893 | 21 governance principle shapes |
| Viewpoint shapes | [`archimate4-viewpoint-shapes.ttl`](https://meta.linked.archi/archimate4/viewpoint-shapes){:target="_blank"} | 55 | Viewpoint conformance: imports core's rules, adds none |
| Viewpoints | [`archimate4-viewpoints.ttl`](https://meta.linked.archi/archimate4/viewpoints){:target="_blank"} | 777 | 25 viewpoints with stakeholders and concerns, grouped by category and scope |
| Deliverable templates | [`archimate4-deliverable-templates.ttl`](https://meta.linked.archi/archimate4/deliverable-templates){:target="_blank"} | 223 | 3 documents with SPARQL |
| Reference data | [`archimate4-reference-data.ttl`](https://meta.linked.archi/archimate4/reference-data){:target="_blank"} | 39 | Lifecycle, environment, criticality |
| Reference models | [`archimate4-reference-models.ttl`](https://meta.linked.archi/archimate4/reference-models){:target="_blank"} | 38 | Patterns and industry models |
| Presentation contexts | [`archimate4-presentation-contexts.ttl`](https://meta.linked.archi/archimate4/presentation-contexts){:target="_blank"} | 41 | 5 stakeholder themes with notation set links |
| Templates | `templates/*.md.hbs` | 3 files | Handlebars document templates |

Study these files to understand the patterns, then apply them to your own metamodel.

---

## ArchiMate 4.0 — Complete Reference Implementation

The ArchiMate 4.0 asset set is now a complete reference implementation with all semantic asset types:

For a complete worked example that applies these patterns to a real scenario, see the [Cloud Platform Walkthrough](cloud-platform-walkthrough.md) — it extends ArchiMate 4.0 with microservices, containers, and event-driven concepts, with full design rationale for each choice.

---

## References

- [Quick Start Guide](../guide/quick-start.md) — Step-by-step metamodel creation
- [Relationship Modelling Guide](../guide/relationship-modeling-guide.md) — The three-declaration pattern
- [Design Decisions](../guide/design-decisions.md) — DD-2 (OWL+SHACL), DD-10 (qualified relationships), DD-13 (metamodel as manifest)
- [Validation Guide](../guide/validation.md) — SHACL validation pipeline
- [Deliverable Templates Guide](../guide/deliverable-templates.md) — SPARQL + Handlebars generation
- [ArchiMate 4.0 files](https://meta.linked.archi/archimate4/metamodel) — Reference implementation
- [Build Your Own Modelling Tool](build-your-own-modeling-tool.md) — The sequel: from finished metamodel to working tool
