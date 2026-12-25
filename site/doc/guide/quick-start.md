---
title: "Quick Start — Build a New Modelling Language Metamodel in OWL"
description: "Step-by-step guide to creating a new modelling language metamodel using the Linked.Archi methodology — from OWL ontology definition through SHACL validation to SKOS taxonomy and tool integration."
date: 2025-05-07
image:
  - assets/diagrams/guide/quick-start/metamodel-pattern.svg
tags: [quick-start, tutorial, metamodel, linked-archi, SHACL, OWL]
mainEntity: "https://meta.linked.archi/core#Metamodel"
about:
  - "https://meta.linked.archi/core#"
  - "https://meta.linked.archi/core#Metamodel"
  - "https://www.w3.org/OWL/"
  - "https://www.w3.org/ns/shacl#"
  - "https://www.w3.org/2004/02/skos/core#"
---
# Quick Start — Build Your Own Architecture Metamodel

!!! info "Who this guide is for"
    Metamodel authors: people who define their own element types, relationships and validation rules, and who are comfortable with RDF and Turtle. If you want to model with ArchiMate, BPMN or another language that is already published, you do not need a metamodel of your own and this is not the place to start: [What is Linked.Archi?](what-is-linked-archi.md) opens with the idea in plain terms, and the [Modelling Languages Guide](modeling-languages-guide.md) covers the languages that exist.

Most architecture tools lock you into their fixed element palette. If your organization needs custom element types, domain-specific relationships, or validation rules that reflect your governance, you need your own metamodel.

This guide walks you through creating one using the Linked.Archi methodology. By the end, you'll have a working set of semantic artifacts (OWL ontology, SHACL shapes, SKOS taxonomy) that tools can discover, validate, and render — complete with a manifest that ties them together.

## Prerequisites

- Java 25+ (for Turtle syntax validation)
- Basic familiarity with RDF/Turtle syntax
- The Linked.Archi repository cloned locally

## The Metamodel Pattern

A Linked.Archi metamodel is not a single file — it's a collection of resources tied together
by a manifest. Each resource has a specific role:

![The Metamodel Pattern](../assets/diagrams/guide/quick-start/metamodel-pattern.svg)
*A metamodel is a collection of semantic assets tied together by a manifest. Start with just the ontology + manifest.*

You don't need all of these to start. The minimum is the ontology + manifest.

## Step 1: Create the OWL Ontology (Elements and Relationships)

Create `modelingLanguages/mymodel/mymodel-onto.ttl`. Paste this as your starting template — it defines two element types and one relationship following the three-declaration pattern:

> **Convention:** Every ontology must declare `@prefix :` pointing to its own namespace and include the standard header metadata. See [DD-14](design-decisions.md#dd-14-default-namespace-prefix-and-ontology-header-convention) for the full pattern and rationale.

```turtle
@prefix owl:     <http://www.w3.org/2002/07/owl#> .
@prefix rdfs:    <http://www.w3.org/2000/01/rdf-schema#> .
@prefix skos:    <http://www.w3.org/2004/02/skos/core#> .
@prefix dc:      <http://purl.org/dc/elements/1.1/> .
@prefix dcterms: <http://purl.org/dc/terms/> .
@prefix cc:      <http://creativecommons.org/ns#> .
@prefix vann:    <http://purl.org/vocab/vann/> .
@prefix arch:    <https://meta.linked.archi/core#> .
@prefix :        <https://meta.linked.archi/mymodel#> .

<https://meta.linked.archi/mymodel#>
    rdf:type                      owl:Ontology ;
    owl:imports                   <https://meta.linked.archi/core#> ;
    cc:license                    "http://creativecommons.org/licenses/by/4.0/" ;
    vann:preferredNamespaceUri    "https://meta.linked.archi/mymodel#" ;
    vann:preferredNamespacePrefix "mm" ;
    dc:title                      "My Model Ontology"@en ;
    dc:description                "Elements and relationships for My Model."@en ;
    dcterms:created               "2026-04-16"^^xsd:date ;
    dcterms:modified              "2026-04-16"^^xsd:date ;
    dc:publisher                  "Linked.Archi"@en ;
    owl:versionInfo               "0.1.0" ;
.

## Elements — subclass arch:Element

:Service
    a               owl:Class ;
    rdfs:subClassOf arch:Element ;
    skos:prefLabel  "Service"@en ;
    skos:definition "A service provided to consumers."@en ;
.

:Database
    a               owl:Class ;
    rdfs:subClassOf arch:Element ;
    skos:prefLabel  "Database"@en ;
    skos:definition "A persistent data store."@en ;
.

## Relationships — three declarations each

:dependsOn
    a                    owl:ObjectProperty ;
    skos:prefLabel       "Depends On"@en ;
    skos:definition      "Service depends on another service or a database."@en ;
    arch:domainIncludes  :Service ;
    arch:rangeIncludes   :Service, :Database ;
.

:Dependency
    a                    owl:Class ;
    rdfs:subClassOf      arch:QualifiedRelationship ;
    arch:unqualifiedForm :dependsOn ;
    skos:prefLabel       "Dependency"@en ;
    skos:definition      "A dependency relationship."@en ;
.

:qualifiedDependency
    a                    owl:ObjectProperty ;
    rdfs:range           :Dependency ;
    arch:unqualifiedForm :dependsOn ;
.
```

Check that the file parses: the repository's validation syntax-checks every `.ttl` file on each push, and the [Validation Guide](validation.md#usage) shows how to check one file before you push.

## Step 2: Create the Metamodel Manifest (Ties Everything Together)

Create `modelingLanguages/mymodel/mymodel-metamodel.ttl`. Paste this to register your metamodel so tools can discover it:

```turtle
@prefix owl:     <http://www.w3.org/2002/07/owl#> .
@prefix skos:    <http://www.w3.org/2004/02/skos/core#> .
@prefix dc:      <http://purl.org/dc/elements/1.1/> .
@prefix arch:    <https://meta.linked.archi/core#> .
@prefix :        <https://meta.linked.archi/mymodel-metamodel#> .

<https://meta.linked.archi/mymodel-metamodel#>
    a owl:Ontology ;
    owl:imports <https://meta.linked.archi/core#> ;
    dc:title "My Model Metamodel Definition"@en ;
.

:MyFramework
    a               arch:Framework ;
    skos:prefLabel  "My Model"@en ;
    skos:definition "Description of the framework."@en ;
.

:MyModelMetamodel
    a                        arch:Metamodel ;
    skos:prefLabel           "My Model Metamodel"@en ;
    arch:basedOnFramework    :MyFramework ;
    arch:modelConcepts       <https://meta.linked.archi/mymodel#> ;
.
```

That's a working metamodel. Now extend it incrementally.

## Step 3: Add a SKOS Taxonomy (For Tool Palettes and Navigation)

Create `modelingLanguages/mymodel/mymodel-tax.ttl` with a SKOS ConceptScheme.
Link concepts to OWL classes via `rdfs:seeAlso`. Then add to the manifest:

```turtle
arch:conceptClassification  <https://meta.linked.archi/mymodel/tax#> ;
```

## Step 4: Add SHACL Shapes (Validation Constraints)

Create `modelingLanguages/mymodel/mymodel-shapes.ttl` with NodeShapes for each
relationship type. Import `core-shapes.ttl`. Then add to the manifest to enable CI/CD validation:

```turtle
arch:formalRules  <https://meta.linked.archi/mymodel-shapes#> ;
```

## Step 5: Add Viewpoints (Stakeholder-Specific Views)

Create `modelingLanguages/mymodel/mymodel-viewpoints.ttl` with `arch:Viewpoint`
individuals. Each viewpoint specifies:
- `arch:includesConcept` — which element types are allowed
- `arch:targetsStakeholder` — who uses this viewpoint
- `arch:viewpointFramesConcern` — what concerns it addresses
- `arch:viewpointHasPurpose` — Deciding, Designing, Informing, or Governing
- `arch:viewType` — arch:Diagram, arch:Catalog, or arch:Matrix

Then add to the manifest:

```turtle
arch:architectureViewpoints  <https://meta.linked.archi/mymodel-viewpoints#> ;
arch:viewpointLibrary        mmvp:ViewpointCatalog ;
```

## Step 6: Add Deliverable Templates (Document Generation)

Create `modelingLanguages/mymodel/mymodel-deliverable-templates.ttl` with
`arch:DeliverableTemplate` individuals. Each template specifies which viewpoints
are required sections and which presentation formats it supports.

```turtle
:MyDocument
    a                       arch:DeliverableTemplate ;
    arch:templateRequiresViewpoint mmvp:VP1, mmvp:VP2 ;
    arch:templateHasSection :S1, :S2 ;
    arch:templateTargetsPurpose archvp:Designing ;
    arch:templateHasFormat archdt:MarkdownFormat ;
.

:S1 a arch:TemplateSection ; arch:sectionOrder 1 ;
    arch:sectionViewpoint mmvp:VP1 ;
    skos:prefLabel "1. Section Title"@en .
```

Then add to the manifest:

```turtle
arch:hasDeliverableTemplate  :MyDocument ;
```

## Step 7: Add Reference Data and Presentation Contexts

These are SKOS ConceptSchemes for controlled vocabularies and stakeholder rendering themes.
See the ArchiMate reference implementation for examples.

## Step 8: Validate the Complete Metamodel

Run the repository's full validation — the syntax of every file, the asset registration and every SHACL profile — with a profile added for your metamodel's shapes, so that it validates them too. The [Validation Guide](validation.md#adding-a-new-shacl-profile-custom-governance-rules) shows both.

## Using the Metamodel in a Model

Once the metamodel is defined, paste this into a model file to create an architecture description that conforms to your metamodel:

```turtle
ex:MyArchitecture a arch:Model ;
    arch:modelConformsToMetamodel mmmm:MyModelMetamodel ;
    arch:deliverableTemplateUsed mmmm:MyDocument .

# Membership is stated by the member — the view names its model, the concept
# names both the model it belongs to and the views that present it.
ex:View1 a arch:Diagram ;
    arch:inModel ex:MyArchitecture ;
    arch:viewConformsToViewpoint mmvp:VP1 .

ex:svc1 a mm:Service ;
    skos:prefLabel "Payment Service"@en ;
    arch:inModel ex:MyArchitecture ;
    arch:inView ex:View1 .
```

## Reference Implementations

| Complexity | Example | Files |
|---|---|---|
| Full | `modelingLanguages/archimate/3.2/` | 13 files — all metamodel properties used |
| Medium | `modelingLanguages/c4/` | 8 files — complete but lighter |
| Minimal | This guide | 2 files — onto + manifest |

## Next Steps

- Read [Design Decisions](design-decisions.md) for the rationale behind each pattern
- Read [Relationship Modelling Guide](relationship-modeling-guide.md) for the qualified relationship pattern
- Read [Ontology Reference](ontology-reference.md) for the complete class and property catalogue
