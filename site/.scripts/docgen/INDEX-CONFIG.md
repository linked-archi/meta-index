# Customizing the Index Page

The documentation generator produces an index page listing all discovered semantic assets. By default, assets are listed in discovery order. You can control the grouping, ordering, and presentation with `docgen-index.yaml`, next to this guide, which `generate-docs.sh` passes to the generator (`--index`).

## Quick Start

Its shape:

```yaml
title: "My Ontology Suite"
description: "Ontologies for my domain"

sections:
  - title: Core
    assets:
      - namespace: https://example.org/core#

  - title: Extensions
    assets:
      - namespace: https://example.org/decisions#
      - namespace: https://example.org/processes#
```

Run the generator as usual — it picks up the config automatically:

```bash
.scripts/docgen/generate-docs.sh
```

The index page will show two sections ("Core" and "Extensions") with the listed assets in order.

## Configuration Reference

### Root Properties

```yaml
title: "Linked.Archi — Semantic Assets"       # Page title
description: "Ontologies and metamodels..."     # Subtitle
logo: "https://linked.archi/img/logo.png"       # Header logo (optional)

links:                                          # Navigation links (optional)
  📖 Documentation: /docs/
  🌐 Platform: https://linked.archi
```

### Sections

Sections are the top-level groups on the index page. Each section has a title and either a flat list of assets or nested subsections.

A section is also a theme of the DCAT catalogue (`dcat:theme`, `<https://meta.linked.archi/catalog#{id}>`), and its subsection's title the keyword of the assets in it. Give each section a short `id`: tools select assets by it, so it must not change when the title does. Without one, the id is a slug of the title.

```yaml
sections:
  - id: core                                    # Stable id of the catalogue theme
    title: Core
    description: Foundation ontology            # Optional
    assets:                                     # Flat list of assets
      - namespace: https://example.org/core#
      - namespace: https://example.org/shapes#
```

### Subsections

Use subsections to group related assets within a section — for example, grouping all ArchiMate assets under "Modeling Languages":

```yaml
sections:
  - title: Modeling Languages
    description: Architecture modeling notations
    subsections:
      - title: ArchiMate 3.2
        suite: archimate3/metamodel/index.html  # Link to suite landing page (optional)
        assets:
          - namespace: https://meta.linked.archi/archimate3/onto#
            featured: true                      # Larger card for the primary ontology
          - namespace: https://meta.linked.archi/archimate3/metamodel#
          - namespace: https://meta.linked.archi/archimate3/tax#

      - title: BPMN 2.0.2
        suite: bpmn/metamodel/index.html
        assets:
          - namespace: https://meta.linked.archi/bpmn/onto#
            featured: true
          - namespace: https://meta.linked.archi/bpmn/metamodel#
```

A section has either `assets` or `subsections`, not both.

### Asset References

Each asset is referenced by its namespace URI. The generator matches this against the `@prefix :` or `vann:preferredNamespaceUri` found in the discovered `.ttl` files.

```yaml
assets:
  - namespace: https://meta.linked.archi/archimate3/onto#   # Required
    featured: true                                          # Optional, default false
```

| Field | Required | Description |
|-------|----------|-------------|
| `namespace` | yes | Namespace URI matching a discovered `.ttl` file |
| `featured` | no | If `true`, renders as a larger highlighted card |

### What the Generator Shows per Card

Each card is populated from the `.ttl` file's metadata:

| Card field | RDF source |
|------------|------------|
| Title | `dc:title` |
| Namespace | `vann:preferredNamespaceUri` + `vann:preferredNamespacePrefix` |
| Description | `dc:description` (truncated) |
| Type badge | Auto-detected: OWL, SHACL, SKOS, Metamodel, Viewpoints, etc. |
| Version | `owl:versionInfo` |
| Status | `bibo:status` |

## Behavior

1. The generator scans the input path for `.ttl` files and extracts metadata (unchanged).
2. If `docgen-index.yaml` exists, it structures the index page according to the config.
3. For each asset reference, the generator looks up the discovered asset by namespace.
4. Assets listed in the config but not found are shown as greyed-out placeholders.
5. Discovered assets not listed in the config are collected into an "Other" section at the bottom.
6. If no config file exists, the generator falls back to the default flat layout.

## Full Example

The Linked.Archi repository uses this structure:

```yaml
title: "Linked.Archi — Semantic Assets"
description: "Ontologies, metamodels, and vocabularies for architectural knowledge graphs"
logo: "https://meta.linked.archi/favicon.svg"

links:
  📖 Documentation: /docs/
  🌐 Platform: https://linked.archi
  📦 Source: https://github.com/linked-archi/meta-index

sections:
  - title: Core
    description: Foundation ontology and shared infrastructure
    assets:
      - namespace: https://meta.linked.archi/core#
      - namespace: https://meta.linked.archi/core-vis#
      - namespace: https://meta.linked.archi/core-shapes#
      - namespace: https://meta.linked.archi/core-viewpoints#
      - namespace: https://meta.linked.archi/core-deliverable-templates#

  - title: Modeling Languages
    description: Ontologies for specific architecture modeling notations
    subsections:
      - title: ArchiMate 3.2
        suite: archimate3/metamodel/index.html
        assets:
          - namespace: https://meta.linked.archi/archimate3/onto#
            featured: true
          - namespace: https://meta.linked.archi/archimate3/metamodel#
          - namespace: https://meta.linked.archi/archimate3/tax#
          - namespace: https://meta.linked.archi/archimate3/viewpoints#
          - namespace: https://meta.linked.archi/archimate3/shapes#
          # ... (element-shapes, principle-shapes, viewpoint-shapes,
          #      derivation, deliverable-templates, reference-data,
          #      reference-models, presentation-contexts)

      - title: BPMN 2.0.2
        suite: bpmn/metamodel/index.html
        assets:
          - namespace: https://meta.linked.archi/bpmn/onto#
            featured: true
          - namespace: https://meta.linked.archi/bpmn/metamodel#
          # ...

      - title: C4 Model + Structurizr
        suite: c4/metamodel/index.html
        assets:
          - namespace: https://meta.linked.archi/c4/onto#
            featured: true
          # ...

      # Backstage, LeanIX, BMC ...

  - title: Frameworks
    description: Enterprise architecture framework integrations
    subsections:
      - title: TOGAF
        assets:
          - namespace: https://meta.linked.archi/togaf/onto#
            featured: true
          - namespace: https://meta.linked.archi/togaf/metamodel#
          # ...

  - title: Extensions
    description: Composable extension modules for any metamodel
    assets:
      - namespace: https://meta.linked.archi/arch-decision#
      - namespace: https://meta.linked.archi/arch-processes#
      - namespace: https://meta.linked.archi/ref-arch#
      - namespace: https://meta.linked.archi/tactics#
      - namespace: https://meta.linked.archi/quality-attributes#
```

The complete config is [`docgen-index.yaml`](docgen-index.yaml), next to this guide.

## CLI Usage

```bash
# Passes .scripts/docgen/docgen-index.yaml
.scripts/docgen/generate-docs.sh
```

Called without `--index`, the generator looks for `docgen-index.yaml` at the root of its input;
without one there either, the index page is a flat list in discovery order.

## Tips

- Put the most important assets first in each section — the order in the YAML is the order on the page.
- Use `featured: true` on the primary ontology of each modeling language to make it visually prominent.
- Use `suite` links on subsections to connect to hand-crafted suite landing pages.
- Assets in `.reference/` directories are excluded from discovery automatically.
- If you add a new ontology, add its namespace to the YAML — otherwise it appears in the "Other" section at the bottom.
