---
title: "Linked.Archi — Enterprise Architecture Knowledge Graphs with OWL, SHACL, and SPARQL"
description: "Documentation for Linked.Archi — an open ecosystem of OWL ontologies, SHACL validation shapes, and SKOS taxonomies that turn scattered ArchiMate, C4, TOGAF, and Backstage sources into a single queryable enterprise architecture knowledge graph."
image:
  - assets/diagrams/index/index-headline.png
  - assets/diagrams/index/index-headline.svg
---

# Linked.Archi — Enterprise Architecture as a Queryable Knowledge Graph

![Linked.Archi — enterprise architecture as a queryable knowledge graph, built from OWL ontologies, SHACL shapes and SKOS taxonomies across ArchiMate, BPMN, UML, C4, Structurizr, Backstage, LeanIX and TOGAF](assets/diagrams/index/index-headline.svg)

Architecture knowledge is scattered across tools that don't talk to each other — ArchiMate models in one tool, service catalogues in another, decisions in a wiki — and answering a cross-cutting question means days of manual research.

Linked.Archi is an ecosystem for building **architectural knowledge graphs** that unify these sources using semantic web technologies. This documentation covers the ontologies, metamodels, and design patterns that form the semantic foundation — how to use them, compose them, and build your own.

!!! info "Who this site is for"
    This is the reference for people who work with the semantic assets directly: who build or extend a metamodel, write models as RDF, or validate and query them. It assumes some familiarity with RDF, OWL and SHACL. If you want to see what Linked.Archi does for an architecture practice before you look under the hood, start with [What is Linked.Archi?](guide/what-is-linked-archi.md), which opens with the idea in plain terms and has no code listings.

## Getting Started

| If you want to... | Read |
|---|---|
| Understand what Linked.Archi is | [What is Linked.Archi?](guide/what-is-linked-archi.md) |
| Build a metamodel of your own | [Quick Start Guide](guide/quick-start.md) |
| Understand the philosophy | [Architecture & Approach](guide/architecture-and-approach.md) |
| Choose and combine modelling languages | [Modelling Languages Guide](guide/modeling-languages-guide.md) |
| Understand the extensions | [Extensions Guide](guide/extensions-guide.md) |
| Understand the frameworks | [Frameworks Guide](guide/frameworks-guide.md) |
| Design a metamodel | [Relationship Modelling Guide](guide/relationship-modeling-guide.md) |
| Explore the ontology catalogue | [Ontology Reference](guide/ontology-reference.md) |
| Understand modelling choices | [Design Decisions](guide/design-decisions.md) |
| Validate ontologies and models | [Validation Guide](guide/validation.md) |
| Author models as code | [Semantic Architecture as Code](guide/semantic-architecture-as-code.md) |
| See real-world scenarios | [Use Cases](guide/use-cases.md) |

## Sections

- [Ontology Reference](https://meta.linked.archi/) — Auto-generated HTML documentation for each ontology (WIDOCO + WebVOWL)
- [Guide](guide/index.md) — Core documentation for using, extending, and validating the metamodels
- [Practice](practice/README.md) — Architecture practice guidance, comparisons, and strategy
- [Tools](tools/index.md) — Converters that produce the graph, and agent skills that query it
