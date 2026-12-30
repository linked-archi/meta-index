---
title: "Linked.Archi Converters"
description: "Command-line converters that turn ArchiMate, BPMN, PlantUML, Structurizr/C4, Backstage, and LeanIX models into RDF aligned to the Linked.Archi foundational ontology. Includes JAR, distribution bundle, and Docker downloads."
date: 2025-05-07
date_modified: 2026-12-30
tags: [converters, RDF, knowledge-graph, archimate, bpmn, plantuml, structurizr, backstage, leanix, provenance, downloads, docker]
mainEntity: "https://meta.linked.archi/core#"
about:
  - "https://meta.linked.archi/core#"
  - "https://meta.linked.archi/archimate3/onto#"
  - "https://meta.linked.archi/bpmn/onto#"
  - "https://meta.linked.archi/c4/onto#"
  - "https://meta.linked.archi/backstage/onto#"
  - "https://meta.linked.archi/leanix/onto#"
  - "http://www.w3.org/ns/prov#"
---
# Linked.Archi Converters

The converters read a source modelling notation and produce an RDF dataset aligned to the `https://meta.linked.archi/` ontology namespaces. Dataset-aware formats preserve named graphs; triple-only formats flatten them. The output is consumable by SPARQL engines and RDF tooling without parsing the source notation.

Each converter is a self-contained command-line tool. They are the part of the toolchain available for download today.

## Available Converters

| Converter | Input | Ontology alignment |
|---|---|---|
| ArchiMate | ArchiMate Exchange XML | `am:` ([`https://meta.linked.archi/archimate3/onto#`](https://meta.linked.archi/archimate3/onto#){:target="_blank"}) |
| BPMN | BPMN 2.0 XML | `bpmn:` ([`https://meta.linked.archi/bpmn/onto#`](https://meta.linked.archi/bpmn/onto#){:target="_blank"}) |
| PlantUML | PlantUML diagrams | UML 2.5.1, `uml:` ([`https://meta.linked.archi/uml/onto#`](https://meta.linked.archi/uml/onto#){:target="_blank"}) |
| Structurizr / C4 | Structurizr workspace JSON | `c4:` ([`https://meta.linked.archi/c4/onto#`](https://meta.linked.archi/c4/onto#){:target="_blank"}) |
| Backstage | Backstage catalogue YAML (`catalog-info.yaml`) | `bs:` ([`https://meta.linked.archi/backstage/onto#`](https://meta.linked.archi/backstage/onto#){:target="_blank"}) |
| LeanIX | SAP LeanIX fact sheet export, with an optional diagram export | `lmm:` ([`https://meta.linked.archi/leanix/onto#`](https://meta.linked.archi/leanix/onto#){:target="_blank"}) |

A Backstage catalogue and a LeanIX workspace are collected rather than authored in one file. `backstage-pull` and `leanix-pull` fetch converter inputs but do not themselves produce RDF. Source identity is recorded per collected file or export. Backstage currently partitions its semantic output by input file; the other five converters write one semantic graph per model.

Full per-converter documentation — commands, CLI options, type mappings, input coverage, and worked examples — is on the converters site: [Linked.Archi Converters documentation](https://linked-archi.github.io/converters/){:target="_blank"}.

## Downloads

Prebuilt artifacts for the latest `main` build are published as static files — no login or token required. See the [downloads page](https://linked-archi.github.io/converters/downloads/){:target="_blank"} for the full list and instructions.

### Individual converter JARs

Self-contained fat JARs. Requires **JRE 25+** on the target machine.

| Converter | JAR |
|---|---|
| ArchiMate | [`archimate2linkedarchi.jar`](https://linked-archi.github.io/converters/downloads/archimate2linkedarchi.jar) |
| BPMN | [`bpmn2linkedarchi.jar`](https://linked-archi.github.io/converters/downloads/bpmn2linkedarchi.jar) |
| PlantUML | [`plantuml2linkedarchi.jar`](https://linked-archi.github.io/converters/downloads/plantuml2linkedarchi.jar) |
| Structurizr / C4 | [`structurizr2linkedarchi.jar`](https://linked-archi.github.io/converters/downloads/structurizr2linkedarchi.jar) |
| Backstage | [`backstage2linkedarchi.jar`](https://linked-archi.github.io/converters/downloads/backstage2linkedarchi.jar) |
| LeanIX | [`leanix2linkedarchi.jar`](https://linked-archi.github.io/converters/downloads/leanix2linkedarchi.jar) |

### Distribution bundle

The full distribution contains every converter (fat JAR plus wrapper script), the two input collectors, example configuration, and the user docs. The archive has a stable download name; its extracted directory carries the actual version.

```bash
curl -fLO https://linked-archi.github.io/converters/downloads/linked-archi-converters-latest.tar
bundle_dir="$(tar -tf linked-archi-converters-latest.tar | sed -n '1s#/.*##p')"
tar -xf linked-archi-converters-latest.tar
export PATH="$PWD/$bundle_dir/bin:$PATH"
bpmn2linkedarchi --version
```

### Docker

Every converter is bundled in a single container image, published to the GitHub Container Registry:

```bash
docker pull ghcr.io/linked-archi/converters:latest

docker run --rm -v "$PWD:/work" -w /work \
  ghcr.io/linked-archi/converters:latest \
  bpmn2linkedarchi convert process.bpmn --base-iri https://example.org/la/ -o out.trig
```

Tags: a release's version, such as `:1.4.0` or `:v1.4.0`; `:latest` (most recent default-branch build) and `:<commit-sha>`, the first eight characters of a default-branch commit.

For versioned, immutable artifacts suited to CI pipelines and reproducible builds, use a [release of the converters](https://github.com/linked-archi/converters/releases){:target="_blank"}: each holds both archives, every JAR, their checksums and the digest of its container image — see the [downloads page](https://linked-archi.github.io/converters/downloads/){:target="_blank"} and the [CI usage guide](https://linked-archi.github.io/converters/ci-usage/){:target="_blank"}.

## Quick Start from Source

Building requires **JDK 25**. Run Gradle in a clone of the [converters repository](https://github.com/linked-archi/converters){:target="_blank"}:

```bash
git clone https://github.com/linked-archi/converters.git
cd converters
./gradlew build

# Convert a BPMN process to TriG
java -jar converter-bpmn/build/libs/bpmn2linkedarchi.jar convert \
  process.bpmn --base-iri https://example.org/la/ \
  --model-id demo -o out.trig

# Convert ArchiMate Exchange XML to TriG
java -jar converter-archimate/build/libs/archimate2linkedarchi.jar convert \
  --input model.xml --output out.trig \
  --base https://example.org/la/ --model-id demo
```

The output extension selects the format when neither an inline format nor `--format` is supplied.

## Output Conventions

The converters share a common RDF contract, but they emit only the graphs and view detail supported by their inputs:

- **IRIs** — each model has a namespace, `{base}{notation}/{modelId}/`, in which the model is `model`, each element, relationship and view `{kind}/{id}`, each shape of a view `{view}#node-{id}` or `{view}#link-{id}`, each part of a shape `{shape}-{part}` (`{node}-style`, `{link}-point-0`), and each part of any other resource `{owner}/{part}`. The ArchiMate converter's notation segment is `model` unless `--path-model` names another. A converted model states its IRI from before this layout as an alias of the new one (`owl:sameAs`, `dcterms:isReplacedBy`). See [IRI Minting](../guide/iri-minting.md) and [DD-41](../guide/design-decisions.md#dd-41-one-iri-layout-for-every-tool-resources-by-kind-shapes-in-their-view).
- **Named graphs** — lifted facts go in `…/graph/semantic`; Backstage currently uses `…/graph/semantic/{slug}` per input. Curated model structure goes in `…/graph/model`, diagram geometry in `…/graph/views` when geometry exists, and lineage in `…/graph/provenance`. Backstage emits no views; a LeanIX inventory has views only when `--diagrams-export` is supplied; Structurizr and LeanIX views have no authored geometry. A profile can therefore be a no-op when its target content does not exist. See [DD-15](../guide/design-decisions.md#dd-15-source-scoped-graphs-for-converted-models) and the converters' [Output Serialization](https://linked-archi.github.io/converters/architecture/serialization/){:target="_blank"} page.
- **Model membership is asserted** — every `arch:ModelConcept` carries [`arch:inModel`](https://meta.linked.archi/core#inModel) to its model, in the same graph as the concept. A flattened artifact therefore remains reassemblable even though source graph boundaries are gone.
- **Core typing and endpoints** — notation elements also carry `arch:Element`; relationship resources carry `arch:QualifiedRelationship`, `arch:source`, and `arch:target`. Direct predicate shortcuts are written beside each relationship by default, bridged to it with `rdf:reifies`; `--no-emit-direct-rel-triples` leaves them out.
- **Names** — the name of a thing is its `skos:prefLabel`. The ArchiMate converter always writes it. In the other converters, `--no-emit-skos-labels` leaves it out.
- **Identifiers** — the identifier that a source gives a thing is its `dcterms:identifier`. Where a source gives none, as PlantUML does for an arrow, the converter composes a name and writes it as `skos:notation`. There are two exceptions. The BPMN converter writes an element's id as `bpmn:id`, unless `--emit-identifiers` asks for `dcterms:identifier`. The number that a Structurizr workspace gives an element or a relationship is a `skos:notation`, because every export assigns the numbers anew. In the PlantUML, Structurizr, Backstage, and LeanIX converters, `--no-emit-identifiers` leaves out both the identifier and the composed name. Releases up to 1.3.0 wrote source identifiers as `skos:notation` too, so a query over graphs from before and after that change has to read both properties. Those releases called the option `--emit-skos-notation`. That name still works, and a later release will remove it. See the converters' [ADR 0012](https://linked-archi.github.io/converters/architecture/decisions/0012-source-identifiers/){:target="_blank"}.
- **Output formats** — `TRIG`, `TURTLE`, `JSONLD`, `RDFXML`, `NTRIPLES`, or `NQUADS`. TriG, JSON-LD, and N-Quads preserve named graphs; Turtle, RDF/XML, and N-Triples merge them. `--output` is repeatable and takes `path[:FORMAT[:PROFILE]]`, so one conversion run can publish several artifacts with one provenance activity.
- **View profiles** — each output can select `full`, `no-geometry`, `no-views`, or `no-diagrams`. Profiles filter available content rather than causing a converter to invent views or geometry absent from its input.
- **Type-mapping overrides** — `--type-mapping` accepts a shared YAML superset schema. `elements:`, `relationships:`, `predicates:`, and `qualifiedPredicates:` provide common mappings; some sections are converter-specific. `object-properties:` and `views:` are ArchiMate-only, `vocab:` and `metadata-predicates:` are BPMN-only, and `spec-relations:`, `spec-literals:`, and `metadata-literals:` are Backstage-only. See the canonical [Type Mapping Configuration](https://linked-archi.github.io/converters/config/type-mapping/){:target="_blank"} page.

Because every notation is aligned to the Linked.Archi foundational ontology, the landscape can be queried through common core types while preserving each source language's own semantics.

### Provenance

The provenance graph records the conversion run as a `prov:Activity`, the software agent that performed it, source inputs as `prov:Entity` resources, and emitted graphs as `prov:Bundle` resources. A source entity always records its repository-relative path or filename with `schema:name`. Where known, `dcterms:isPartOf` identifies the repository, `dcterms:identifier` the revision, `schema:sha256` the content digest, and `prov:alternateOf` a browsable commit-pinned file URL. `dcterms:source` remains a property of output model or view resources; it is not the source entity's path predicate.

A source file, commit, run, agent, person, or derivation lives under `{base}provenance/{kind}/…`, outside any model, so one file at one revision is one node across every model and run. Statements about those nodes are still written into each model's provenance graph, keeping that graph a complete description of the model's lineage. `provenance` is a reserved top-level segment of the base IRI and cannot be used as a notation slug — see [DD-29](../guide/design-decisions.md#dd-29-reserved-top-level-segments-under-the-base-iri).

Two constraints when querying it:

- `?s a prov:Entity` also matches an upstream document that a source file identifies with `prov:alternateOf`. Add `; schema:name ?path` — and, when repository identity matters, `; dcterms:isPartOf ?repo` — to isolate source files.
- When provenance is enabled, bind only the conversion derivations, the source's `schema:name`, and the agent's `schema:name` unconditionally. Run times, image identity, repository, revision, digest, and blob URL depend on invocation and source metadata and should be `OPTIONAL`.
