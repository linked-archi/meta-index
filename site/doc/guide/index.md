---
title: "Linked.Archi Documentation — Enterprise Architecture Knowledge Graph Ontologies"
description: "Complete documentation for building enterprise architecture knowledge graphs with OWL ontologies, SHACL validation, and SPARQL queries — covering ArchiMate, TOGAF, C4, BPMN, and ISO standards as linked data."
date: 2025-05-07
image:
  - assets/diagrams/guide/guide-index-headline.png
  - assets/diagrams/guide/guide-index-headline.svg
tags: [linked-archi, documentation, ontology, knowledge-graph, enterprise-architecture]
mainEntity: "https://meta.linked.archi/core#"
about:
  - "https://meta.linked.archi/core#"
  - "https://meta.linked.archi/archimate3/onto#"
  - "https://meta.linked.archi/arch-decision#"
  - "https://www.w3.org/OWL/"
  - "https://www.w3.org/ns/shacl#"
---
# Linked.Archi — Enterprise Architecture as a Queryable Knowledge Graph

![Tools and systems of record alongside modeling languages and frameworks converging on a shared architecture knowledge graph built from OWL ontologies, SHACL shapes, and SKOS taxonomies](../assets/diagrams/guide/guide-index-headline.svg)

Architecture knowledge is scattered across tools that don't talk to each other. ArchiMate models sit in Archi, service catalogues in Backstage, decisions in Confluence, and nobody can answer cross-cutting questions without days of manual research.

Linked.Archi solves this with a shared semantic layer — OWL ontologies, SHACL validation shapes, and SKOS taxonomies that turn disconnected architecture data into a single queryable graph. This documentation covers every module in the ecosystem: how to use them, how to compose them, and how to build your own.

## Getting Started — Find What You Need

| If you want to... | Read |
|---|---|
| Understand what Linked.Archi is | [What is Linked.Archi?](what-is-linked-archi.md) |
| Get started quickly | [Quick Start Guide](quick-start.md) |
| Understand the philosophy | [Architecture & Approach](architecture-and-approach.md) |
| See how the pipeline works end-to-end | [How Linked.Archi Bridges the Gap](how-linked-archi-bridges-the-gap.md) |
| Ask the graph in plain language | [Ontology-Guided Conversational Analysis](ontology-guided-conversational-analysis.md) |
| Feed what you learn back into the graph | [Enterprise Architecture Knowledge Pipeline](enterprise-architecture-knowledge-pipeline.md) |
| Choose and combine modelling languages | [Modelling Languages Guide](modeling-languages-guide.md) |
| Understand the extensions | [Extensions Guide](extensions-guide.md) |
| Model governance processes | [Processes Modelling Guide](processes/modeling-guide.md) |
| Understand the frameworks | [Frameworks Guide](frameworks-guide.md) |
| Design a metamodel | [Relationship Modelling Guide](relationship-modeling-guide.md) |
| Explore the ontology catalogue | [Ontology Reference](ontology-reference.md) |
| Visual notation and palettes | [Visual Notation Guide](visual-notation-guide.md) |
| Names, labels and pictures per audience | [Names, Labels and Pictures per Presentation Context](names-and-labels-per-audience.md) |
| Understand modelling choices | [Design Decisions](design-decisions.md) |
| Validate ontologies and models | [Validation Guide](validation.md) |
| Author models as code | [Semantic Architecture as Code](semantic-architecture-as-code.md) |
| Convert models to RDF (JAR / Docker) | [Converters & Downloads](../tools/converters.md) |
| Evaluate DSL options | [ArchiMate in Structurizr DSL and Beyond](../practice/archimate-in-structurizr-dsl-and-beyond.md) |
| See real-world scenarios | [Use Cases](use-cases.md) |

## Key Concepts — The Core Ontology Building Blocks

| Concept | What it is |
|---|---|
| [`arch:ModelConcept`](https://meta.linked.archi/core#ModelConcept){:target="_blank"} | Base class for everything in a model: elements, relationships, views |
| [`arch:Element`](https://meta.linked.archi/core#Element){:target="_blank"} | Nodes in the architecture (subclassed per metamodel) |
| [`arch:QualifiedRelationship`](https://meta.linked.archi/core#QualifiedRelationship){:target="_blank"} | First-class relationship resources (subclassed per metamodel) |
| [`arch:View`](https://meta.linked.archi/core#View){:target="_blank"} / [`arch:Viewpoint`](https://meta.linked.archi/core#Viewpoint){:target="_blank"} | Stakeholder-specific representations |
| [`arch:Metamodel`](https://meta.linked.archi/core#Metamodel){:target="_blank"} | Manifest aggregating all resources for a modelling language (see DD-13) |
| [`arch:DeliverableTemplate`](https://meta.linked.archi/core#DeliverableTemplate){:target="_blank"} | Template defining document structure via viewpoint placeholders |
| [`arch:PresentationFormat`](https://meta.linked.archi/core#PresentationFormat){:target="_blank"} | Output format for rendering deliverables (Markdown, HTML, PDF) |
| [`arch:unqualifiedForm`](https://meta.linked.archi/core#unqualifiedForm){:target="_blank"} | Schema-level mapping from qualified form to direct predicate |

## Namespace Reference — OWL Ontology IRIs and Prefixes

| Prefix | Namespace |
|---|---|
| `arch:` | [`https://meta.linked.archi/core#`](https://meta.linked.archi/core#){:target="_blank"} |
| `am:` | [`https://meta.linked.archi/archimate3/onto#`](https://meta.linked.archi/archimate3/onto#){:target="_blank"} |
| `ad:` | [`https://meta.linked.archi/arch-decision#`](https://meta.linked.archi/arch-decision#){:target="_blank"} |
| `ap:` | [`https://meta.linked.archi/arch-processes#`](https://meta.linked.archi/arch-processes#){:target="_blank"} |
| `refa:` | [`https://meta.linked.archi/ref-arch#`](https://meta.linked.archi/ref-arch#){:target="_blank"} |
| `togaf:` | [`https://meta.linked.archi/togaf/metamodel#`](https://meta.linked.archi/togaf/metamodel#){:target="_blank"} |
| `timefw:` | [`https://meta.linked.archi/time-framework/onto#`](https://meta.linked.archi/time-framework/onto#){:target="_blank"} |

## Building the Documentation Locally

The documentation is built with [MkDocs Material](https://squidfunk.github.io/mkdocs-material/) from the `site` folder of the [Meta site repository](https://github.com/linked-archi/meta-index). Run these commands in a checkout of that repository to serve it on your machine:

```bash
python3 -m venv .venv
.venv/bin/python -m pip install -r site/requirements.txt
.venv/bin/mkdocs serve -f site/mkdocs.yml
```

Then open `http://127.0.0.1:8000/docs/`. The pages reload when you change a file under `site/doc`. `site/requirements.txt` pins the versions that build the published site. MkDocs warns about the links to the demos, which this preview leaves out.

To write the pages to `build/docs` instead of serving them:

```bash
.venv/bin/mkdocs build -f site/mkdocs.yml -d "$PWD/build/docs"
```

For a preview that includes the metamodel pages and demos, follow the build instructions in the [Meta site repository](https://github.com/linked-archi/meta-index).

## Additional Resources

See the [practice guide](../practice/README.md) for comparisons, positioning, and strategies for using the metamodels alongside other modelling approaches.
