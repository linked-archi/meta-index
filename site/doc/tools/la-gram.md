---
title: "la-gram — the Linked.Archi Modeller"
description: "la-gram, the open-source modeller that authors architecture models in RDF: it reads the published metamodels as data, validates with their shapes while you draw, saves to Git for la-gram-git to check in CI, and writes the same graphs and IRIs as the converters."
author: "Linked.Archi"
date: 2026-12-02
image:
  - assets/diagrams/tools/la-gram/la-gram-headline.png
  - assets/diagrams/tools/la-gram/la-gram-headline.svg
tags: [la-gram, modelling-tool, authoring, RDF, SHACL, SPARQL, git, ci, metamodel, archimate]
mainEntity: "https://meta.linked.archi/core#Metamodel"
about:
  - "https://meta.linked.archi/core#Metamodel"
  - "https://meta.linked.archi/core#"
  - "https://meta.linked.archi/core-vis#"
  - "https://meta.linked.archi/archimate4/metamodel#"
  - "https://www.w3.org/ns/shacl#"
  - "https://www.w3.org/TR/sparql11-query/"
  - "http://www.w3.org/ns/prov#"
---
# la-gram — the Linked.Archi Modeller

![la-gram between the semantic assets and the graph: it reads the published metamodels and existing models, and its RDF goes to Git, where la-gram-git checks each change in CI, and to the knowledge graph the agent skills query](../assets/diagrams/tools/la-gram/la-gram-headline.svg)

!!! info "Full documentation"
    This page is an overview. Every part of la-gram — the canvas, validation, Git storage, the command
    line — is documented in full at **[app.linked.archi/la-gram/docs](https://app.linked.archi/la-gram/docs/){:target="_blank"}**.
    Open the app at [app.linked.archi/la-gram](https://app.linked.archi/la-gram/){:target="_blank"}.
    Source: [`linked-archi/la-gram`](https://github.com/linked-archi/la-gram){:target="_blank"}.

[la-gram](https://app.linked.archi/la-gram/){:target="_blank"} is the Linked.Archi modeller. It authors
architecture models directly in RDF, against the metamodels published on this site. It runs in the browser
and as a desktop app for macOS, Windows and Linux. It is open source, under the Apache License 2.0.

The [converters](converters.md) lift models out of tools that already exist. la-gram is the other way into
the graph. The model is RDF from its first element, so the shapes published here run while it is drawn, not
after an export.

## The model is RDF

The model lives in an RDF store. The diagrams, the model tree, the saved file and a shared room are all views
of that store, and a diagram holds nothing the store does not.

A model saves as TriG by default, in the named graphs of
[DD-15](../guide/design-decisions.md#dd-15-source-scoped-graphs-for-converted-models): the model resource, its
semantics, its diagram geometry and its provenance. Every resource is named in the model's own namespace, in
the layout that [IRI Minting](../guide/iri-minting.md) sets for every tool. Each edit is recorded: the concept
gets its created and modified dates, and the edits up to each save form a PROV-O activity that names the
person and la-gram at its version.

Detail: [Models and views](https://app.linked.archi/la-gram/docs/guide/models-and-views/){:target="_blank"},
[File formats and vocabulary](https://app.linked.archi/la-gram/docs/reference/file-formats/){:target="_blank"},
[Last changed](https://app.linked.archi/la-gram/docs/guide/properties/#last-changed){:target="_blank"}.

## The metamodel is data

la-gram has no code for any one modelling language. It reads a metamodel's
[`arch:Metamodel`](https://meta.linked.archi/core#Metamodel) manifest and gives each part it names a job:

| Manifest property | What la-gram does with it |
|---|---|
| [`arch:modelConcepts`](https://meta.linked.archi/core#modelConcepts){:target="_blank"} | the element and relationship types, with their names, definitions and guidance |
| [`arch:conceptClassification`](https://meta.linked.archi/core#conceptClassification){:target="_blank"}, [`arch:paletteGrouping`](https://meta.linked.archi/core#paletteGrouping){:target="_blank"}, [`arch:relationshipProposalOrder`](https://meta.linked.archi/core#relationshipProposalOrder){:target="_blank"} | the palette's groups, the relationship categories, and the order relationships are proposed in |
| [`arch:notationSet`](https://meta.linked.archi/core#notationSet){:target="_blank"}, [`arch:usesNotationSet`](https://meta.linked.archi/core#usesNotationSet){:target="_blank"} | how each type is drawn: figure, colours and icon |
| [`arch:formalRules`](https://meta.linked.archi/core#formalRules){:target="_blank"}, [`arch:architectureViewpointsRestrictions`](https://meta.linked.archi/core#architectureViewpointsRestrictions){:target="_blank"} | the SHACL shapes and relationship tables: what may be drawn, and what validation reports |
| [`arch:architectureViewpoints`](https://meta.linked.archi/core#architectureViewpoints){:target="_blank"}, [`arch:viewpointLibrary`](https://meta.linked.archi/core#viewpointLibrary){:target="_blank"} | the viewpoints a view can conform to |
| [`arch:hasQuestionSet`](https://meta.linked.archi/core#hasQuestionSet){:target="_blank"} | the model questions of the SPARQL tab, and the model checks |
| [`arch:presentationContextScheme`](https://meta.linked.archi/core#presentationContextScheme){:target="_blank"} | the audiences a view can be drawn for, with a name and a picture for each |
| [`arch:referenceData`](https://meta.linked.archi/core#referenceData){:target="_blank"} | the values a property can point to |

It skips the derivation rules, which need a SHACL-AF engine, and the reference models and deliverable
templates, which feed document generation.

ArchiMate 4.0 and 3.2 are bundled, with Basic and the Architecture Decisions and Architecture Processes
extensions. Any other metamodel in the [catalogue](https://meta.linked.archi/catalog){:target="_blank"} loads
on demand, and one of your own loads from an address or from files, as
[Build Your Own Metamodel](../practice/build-your-own-metamodel.md) describes.
[Build Your Own Modelling Tool](../practice/build-your-own-modeling-tool.md) explains the same components: a
metamodel loader, a palette built from the taxonomy, and notation from a notation set. la-gram is one
implementation of them.

Detail: [Metamodels](https://app.linked.archi/la-gram/docs/guide/metamodels/#manifest){:target="_blank"},
[Palette](https://app.linked.archi/la-gram/docs/guide/palette/){:target="_blank"},
[Drawing on the canvas](https://app.linked.archi/la-gram/docs/guide/canvas/){:target="_blank"}.

## Validation while you draw

la-gram validates in a background worker, so editing never waits. It runs 300 ms after the last change and
checks only what that change can affect:

- the loaded metamodels' SHACL shapes and the core shapes: types, cardinalities, values;
- the relationship tables: which types may join which;
- the shapes' SPARQL-based rules, such as ArchiMate's principles and the viewpoint rules;
- references to anything the model does not contain.

A rule reports a violation and cannot be switched off. Advice reports a warning or an info, and can be
switched off one shape at a time. *Model checks* ask the metamodels' finding questions of the whole model on
request. The rules are the ones [Validation](../guide/validation.md) describes; nothing is coded again in the
tool.

Detail: [Validation](https://app.linked.archi/la-gram/docs/guide/validation/){:target="_blank"}.

## Git and CI

la-gram opens, pulls and saves models on GitHub and GitLab. It merges three ways, with a choice on each
conflict, and opens merge requests. For live work, a collaboration server shares a model in real-time rooms.

[la-gram-git](https://www.npmjs.com/package/@linked.archi/la-gram-git){:target="_blank"} is its command line,
built from la-gram's own engine, so it says of a model file what la-gram would. `check --base` fails a change
that breaks a model file or adds a SHACL violation. `diff --comment` lists the change by element on the pull
or merge request. A merge driver merges model files by element. CI templates run both commands on every
request, on GitHub Actions and GitLab CI.

```bash
npx @linked.archi/la-gram-git check --base origin/main    # every model file sound, no new violation
npx @linked.archi/la-gram-git diff origin/main --comment   # the change by element, on the request
```

Detail: [Git storage](https://app.linked.archi/la-gram/docs/guide/git/){:target="_blank"},
[la-gram-git](https://app.linked.archi/la-gram/docs/reference/la-gram-git/){:target="_blank"},
[la-gram-git in CI](https://app.linked.archi/la-gram/docs/reference/la-gram-git-ci/){:target="_blank"}.

## Existing models and the converters

An ArchiMate Model Exchange file imports as ArchiMate 3.2, with its diagrams, styles and folders, and an
ArchiMate 3.2 model exports to the format. The import names what it reads as the ArchiMate
[converter](converters.md) does, so one file, imported or converted, gives the same local names, folders and
custom properties. A model can therefore move from the converter pipeline to la-gram and keep its IRIs, as
long as it keeps its namespace. The RDF any converter writes opens in la-gram as a model.

Detail: [Files, import and export](https://app.linked.archi/la-gram/docs/guide/files/#import-archimate-exchange){:target="_blank"}.

## Questions and agents

The SPARQL tab's *Questions* menu lists the
[model questions](../guide/design-decisions.md#dd-33-model-questions-are-sparql-executables-bound-to-concerns)
the loaded metamodels publish, grouped by stage and filtered by concern. A question whose answers are
problems is a finding, and the model checks ask all of them. The [agent skills](apm.md) read the same
question sets, so an agent asks of the graph the questions la-gram asks of a model.

Detail: [SPARQL and model questions](https://app.linked.archi/la-gram/docs/guide/sparql/){:target="_blank"}.

## Where it sits in the toolchain

la-gram writes the RDF contract the [converters](converters.md) write: the
[DD-15](../guide/design-decisions.md#dd-15-source-scoped-graphs-for-converted-models) named graphs, the
[DD-41](../guide/design-decisions.md#dd-41-one-iri-layout-for-every-tool-resources-by-kind-shapes-in-their-view)
IRI layout, [`arch:inModel`](https://meta.linked.archi/core#inModel) on every concept, and conformance to its
metamodel through [`arch:modelConformsToMetamodel`](https://meta.linked.archi/core#modelConformsToMetamodel).
Its files combine with converted models in one RDF dataset, the same shapes judge both, and the
[agent skills](apm.md) query them alike. [The flow end to end](index.md#the-flow-end-to-end) shows where the
parts meet, and [Authoring at the Start of the Chain](https://pub.linked.archi/posts/rdf-first-authoring-with-la-gram/){:target="_blank"}
argues why checking at authoring time matters. Everything else is in the
[la-gram documentation](https://app.linked.archi/la-gram/docs/){:target="_blank"}.
