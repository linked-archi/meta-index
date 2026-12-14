# Feature: Instance Data Documentation Generation

## Problem

The generator currently only discovers and generates documentation for `.ttl` files that declare a recognizable root resource:

- `owl:Ontology` → WIDOCO HTML documentation
- `skos:ConceptScheme` → D3.js taxonomy tree
- `arch:Metamodel` → Metamodel dashboard
- `sh:NodeShape` / SHACL → Constraint tables

Two categories of files are not recognized as documentable assets:

### 1. Instance Model Files (`arch:Model`)

Files containing `arch:Model` declarations appear as greyed-out placeholders on the index page because the generator has no rendering strategy for them.

### 2. Deliverable Template Files (`arch:DeliverableTemplate`)

Files containing `arch:DeliverableTemplate` instances are discovered but metadata extraction fails — the generator falls back to using the filename as the title and omits creator/description from the catalog.

## Affected Files

### Example Models (no documentation generated)

| File | Namespace | Metamodel |
|------|-----------|-----------|
| `examples/meridian/meridian-model.ttl` | `https://meta.linked.archi/examples/meridian/` | EDGY 23 |
| `examples/nordfreight/nordfreight-model.ttl` | `https://meta.linked.archi/examples/nordfreight/` | ArchiMate 4.0 |
| `examples/atlas-bank/atlas-model.ttl` | `https://meta.linked.archi/examples/atlas-bank/` | TOGAF 10 |
| `examples/payflow/payflow-model.ttl` | `https://meta.linked.archi/examples/payflow/` | Backstage |
| `examples/custom-metamodel/example-model.ttl` | `https://meta.linked.archi/examples/cloudplatform/model/` | Cloud Platform (custom) |

### Deliverable Templates (missing metadata in catalog)

| File | Namespace |
|------|-----------|
| `frameworks/togaf/togaf-deliverable-templates.ttl` | `https://meta.linked.archi/togaf/deliverable-templates#` |
| `modelingLanguages/leanIX/leanIX-deliverable-templates.ttl` | `https://meta.linked.archi/leanix/deliverable-templates#` |
| `modelingLanguages/bpmn/bpmn-deliverable-templates.ttl` | `https://meta.linked.archi/bpmn/deliverable-templates#` |
| `modelingLanguages/archimate/3.2/archimate3.2-deliverable-templates.ttl` | `https://meta.linked.archi/archimate3/deliverable-templates#` |
| `modelingLanguages/archimate/4.0/archimate4-deliverable-templates.ttl` | `https://meta.linked.archi/archimate4/deliverable-templates#` |
| `modelingLanguages/c4/c4-deliverable-templates.ttl` | `https://meta.linked.archi/c4/deliverable-templates#` |
| `modelingLanguages/backstage/backstage-deliverable-templates.ttl` | `https://meta.linked.archi/backstage/deliverable-templates#` |

## Detection Logic

Add two new recognized asset types. Detection rules:

### arch:Model

```
IF file contains a triple matching:
    ?model a arch:Model .
    (where arch: = <https://meta.linked.archi/core#>)
THEN classify as asset type "Model"
```

### arch:DeliverableTemplate

```
IF file contains a triple matching:
    ?template a arch:DeliverableTemplate .
    (where arch: = <https://meta.linked.archi/core#>)
AND file does NOT contain:
    ?x a owl:Ontology .
THEN classify as asset type "DeliverableTemplate"
```

### Namespace Resolution (both types)

The namespace for index matching should be derived from:
1. `vann:preferredNamespaceUri` (if present on any subject), OR
2. The `@prefix :` (base prefix) declaration in the file, OR
3. The subject URI of the first `arch:Model` or `arch:DeliverableTemplate` individual (strip local name)

## Metadata Extraction

### For Model assets

Extract from the `arch:Model` individual:

| Card field | RDF source | Fallback |
|------------|------------|----------|
| Title | `skos:prefLabel` on the Model | `dcterms:title` on the Model |
| Description | `dcterms:description` on the Model | `skos:definition` |
| Creator | `dcterms:creator` | — |
| Created | `dcterms:created` | — |
| Conforms to | `arch:modelConformsToMetamodel` | — |
| Type badge | Static: **"Model"** | — |

### For DeliverableTemplate assets

Extract from the first `arch:DeliverableTemplate` individual in the file:

| Card field | RDF source | Fallback |
|------------|------------|----------|
| Title | `dcterms:description` on first template (contains the file-level description) | `skos:prefLabel` of first template |
| Description | `skos:definition` on first template | — |
| Creator | `dcterms:creator` on first template | — |
| Type badge | Static: **"Deliverable Templates"** | — |

Note: In the current deliverable template files, the first `arch:DeliverableTemplate` instance carries file-level metadata (`dcterms:description` = "Deliverable template definitions for generating...") alongside its own template-specific metadata (`skos:definition`). The generator should use `dcterms:description` from the first instance as the dataset-level description for the catalog.

## HTML Output — Model Documentation Page

Generate a single-page HTML document for each model asset. Structure:

### Header
- Title (from `skos:prefLabel`)
- Description
- Metadata table: creator, date, conformsTo metamodel (linked)

### Section 1: Element Inventory

Group all individuals by their `rdf:type`, showing:

```
┌─────────────────────────────────────────────────┐
│ ApplicationComponent (4)                         │
├─────────────────────────────────────────────────┤
│ • Transport Management System                    │
│   "Core system managing freight orders..."       │
│ • Tracking Portal                                │
│   "Web application providing real-time..."       │
│ • Customs Gateway                                │
│   "Integration platform connecting to EU..."     │
│ • Route Optimisation Engine                      │
│   "AI-powered system calculating optimal..."     │
└─────────────────────────────────────────────────┘
```

For each individual show:
- `skos:prefLabel` (linked to its anchor)
- `skos:definition` or `dcterms:description` (truncated to ~200 chars)

Group headings should use the local name of the type (e.g., `am4:ApplicationComponent` → "ApplicationComponent") and show the count.

### Section 2: Relationship Summary

A table of all object property assertions between model individuals:

| Source | Relationship | Target |
|--------|-------------|--------|
| Freight Operations | assignedTo | Booking Process |
| TMS | serves | Booking Process |
| Azure Cloud | composedOf | AKS Kubernetes Cluster |

Use `skos:prefLabel` for display. Group by relationship type.

### Section 3: Views

If the model contains `arch:View` instances, list them with their conforming viewpoint:

| View | Viewpoint |
|------|-----------|
| NordFreight Layered View | Layered Viewpoint |
| NordFreight Capability Map | Capability Map Viewpoint |

### Section 4: Statistics

- Total elements by type (bar or table)
- Total relationships by type
- Conforming metamodel (linked)

### Section 5: Source

Collapsible `<details>` block with syntax-highlighted Turtle source (same as existing ontology pages).

## DCAT Catalogue Entry

Model and deliverable template assets are datasets like any other — see
[DCAT-GENERATION.md](DCAT-GENERATION.md) for the rules. Their `dcterms:conformsTo` is
`arch:Model` or `arch:DeliverableTemplate`; a model's dataset IRI is its `/` namespace
(`https://meta.linked.archi/examples/nordfreight/`), a template set's is its namespace without the
`#` (`https://meta.linked.archi/bpmn/deliverable-templates`).

## Index Page Card

### Model assets
- Type badge: **Model** (distinct color, e.g., teal/green to differentiate from OWL/SHACL/SKOS)
- Subtitle showing the conforming metamodel name
- Standard card layout (title, namespace, description)

### DeliverableTemplate assets
- Type badge: **Deliverable Templates** (use existing badge style for this type)
- Standard card layout (title, namespace, description)
- The title should be derived from the namespace path (e.g., "BPMN Deliverable Templates") or from `dcterms:description` on the first instance

## docgen-index.yaml

No changes needed to the YAML schema. Model assets are already listed by namespace in the "Example Models" section. Once the generator recognizes them, they will render correctly.

## Output Directory Structure

```
.onto-docs/
├── examples/
│   ├── meridian/
│   │   └── index.html          ← Model documentation page
│   ├── nordfreight/
│   │   └── index.html
│   ├── atlas-bank/
│   │   └── index.html
│   ├── payflow/
│   │   └── index.html
│   └── cloudplatform/
│       ├── model/
│       │   └── index.html      ← Model documentation page
│       ├── onto/               ← (existing) OWL ontology docs
│       ├── shapes/             ← (existing) SHACL docs
│       └── ...
```

## Priority

Medium — the models are already listed in the index and linked from documentation. Users clicking through see a placeholder instead of useful content.
