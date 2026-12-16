# Documentation Conventions

Rules for writing and structuring documentation articles in `doc/guide/` and `doc/practice/`:
front-matter, JSON-LD structured data, SEO, social preview images, and referencing semantic assets from
Markdown. Paths are those of the assembled tree (see [AGENTS.md](../AGENTS.md)): `doc/` is `site/doc/`
in this repository.

Everything in `doc/` is published. Worked examples, case studies and screenshots use reserved domains and
fictional organizations only — see [sensitive-data](sensitive-data.md) for the rules and the sweep to verify
them before publishing.

## File Organization for Diagrams and Images

Diagrams (D2 source + rendered SVG) and article images live in a mirrored directory structure under `doc/assets/`:

```
doc/assets/diagrams/
├── index/                          # the docs home, doc/index.md
│   ├── index-headline.png
│   └── index-headline.svg
├── guide/
│   ├── what-is-linked-archi/       # matches the .md filename (without extension)
│   │   ├── problem-silos.d2
│   │   ├── problem-silos.svg
│   │   ├── how-it-works.d2
│   │   └── how-it-works.svg
│   └── foundations/                # a nested section mirrors its path under doc/
│       └── architectural-data-vs-architectural-knowledge/
│           ├── data-spectrum.d2
│           ├── data-spectrum.svg
│           └── ...
└── tools/
    └── index/                      # a section index page, doc/tools/index.md
        ├── toolchain-flow.d2
        └── toolchain-flow.svg
```

### Rules

- Directory name matches the article's Markdown filename without `.md`, index pages included:
  `tools/index.md` → `tools/index/`, `practice/README.md` → `practice/README/`, the docs home → `index/`
- Section directory mirrors the article's directory under `doc/`, nested sections included (`guide/`,
  `guide/foundations/`, `practice/`)
- D2 source and rendered SVG are committed side by side
- Never place diagrams or images loose in the section root — always in an article-named subdirectory
- Reference from Markdown using relative paths: `![Alt](../assets/diagrams/practice/my-article/diagram.svg)`

### For `image` frontmatter (JSON-LD / OG)

The `image` field in frontmatter uses paths relative to `doc/`. Its first entry is the headline PNG while the
page shows the SVG — see *Decision: a PNG leads `image:`* under Article Front-Matter:

```yaml
image:
  - assets/diagrams/practice/my-article/my-article-headline.png
  - assets/diagrams/practice/my-article/overview.svg
```

## Referencing Semantic Assets in Documentation — Use Full IRIs

When documentation articles reference semantic assets such as icons, ontology files, templates, or other published resources, they MUST use the full canonical IRI/URL — never relative file paths.

### Why

- Relative paths break when articles are rendered on the published site (MkDocs)
- Full IRIs are dereferenceable — readers and tools can follow them directly
- They match the `arch:prefVisNotation` values declared in notation files
- They are stable identifiers that survive file reorganization

### URL Patterns

| Asset Type | URL Pattern | Example |
|-----------|-------------|---------|
| Icons (SVG) | `https://meta.linked.archi/{lang}/icons/{name}.svg` | `https://meta.linked.archi/archimate4/icons/process.svg` |
| Glyphs (badge icons) | `https://meta.linked.archi/{lang}/icons/glyphs/{name}.svg` | `https://meta.linked.archi/archimate4/icons/glyphs/process.svg` |
| Ontology docs | `https://meta.linked.archi/{lang}/onto` | `https://meta.linked.archi/archimate4/onto` |
| Taxonomy docs | `https://meta.linked.archi/{lang}/tax` | `https://meta.linked.archi/archimate4/tax` |
| Metamodel docs | `https://meta.linked.archi/{lang}/metamodel` | `https://meta.linked.archi/archimate4/metamodel` |
| Templates | `https://meta.linked.archi/{lang}/deliverable-templates` | `https://meta.linked.archi/archimate4/deliverable-templates` |

### Rules

- **Images in Markdown** — use `![Alt](https://meta.linked.archi/...)` with the full URL
- **Links to ontology documentation** — use `[label](https://meta.linked.archi/{ns}/onto)` 
- **Links to other doc articles** — relative paths are fine (they stay within the doc site)
- **Links to example files in the repo** — relative paths are acceptable for repo-internal cross-references
- The source SVG files live in `modelingLanguages/{lang}/{version}/icons/` but documentation references the published URL

### Example — Icon in a table

```markdown
| Element | Notation | Aspect |
|---------|:-:|--------|
| Process | ![Process](https://meta.linked.archi/archimate4/icons/process.svg) | Behavior |
```

## Article Front-Matter and JSON-LD (schema.org)

Every Markdown article in `doc/guide/` and `doc/practice/` MUST have YAML front-matter with metadata that drives the JSON-LD structured data in the rendered HTML. The template (`doc/overrides/main.html`) generates `schema:TechArticle` with `datePublished`, `dateModified`, `image`, `mainEntity`, and `about` from this front-matter.

### Required front-matter fields

```yaml
---
title: "Article Title"
description: "One-sentence description for SEO and JSON-LD."
date: 2025-05-07T10:00:00+00:00
date_modified: 2026-03-15T14:30:00+00:00
image:
  - assets/diagrams/guide/my-article/my-article-headline.png
  - assets/diagrams/guide/my-article/overview.svg
tags: [tag1, tag2, tag3]
mainEntity: "https://meta.linked.archi/{namespace}#"
about:
  - "https://meta.linked.archi/{namespace1}#"
  - "https://meta.linked.archi/{namespace2}#"
  - "https://www.w3.org/ns/shacl#"
---
```

### Field definitions

| Field | Required | Description |
|-------|----------|-------------|
| `title` | Yes | Article title (used in `schema:headline`) |
| `description` | Yes | Short description (used in `schema:description` and `<meta>` tags) |
| `date` | Yes | Original publication date. ISO 8601 datetime with timezone preferred (e.g., `2025-06-27T10:00:00+00:00`); plain date (`YYYY-MM-DD`) also accepted. Used as `schema:datePublished` in JSON-LD and `article:published_time` in Open Graph. |
| `date_modified` | No | Last significant update date. Same format as `date`. Used as `schema:dateModified` in JSON-LD and `article:modified_time` in Open Graph. Falls back to `date` if omitted. |
| `image` | No | Path (or list of paths) to social/SEO images (relative to `doc/`). Used as `schema:image` in JSON-LD and `og:image` in Open Graph. Supports PNG, JPG, and SVG; the first entry is the headline PNG (see *Decision: a PNG leads `image:`* below). Only emitted when present — no fallback. |
| `tags` | Yes | Topic keywords (used for MkDocs tags plugin) |
| `mainEntity` | Yes | **IRI** of the primary semantic asset the article discusses. MUST be a `https://meta.linked.archi/` namespace IRI. Rendered as `schema:mainEntity` with `@id` in JSON-LD. |
| `about` | Yes | **List of IRIs** of all significant concepts discussed. Can include both internal (`https://meta.linked.archi/...`) and external (`https://www.w3.org/...`, `https://publications.opengroup.org/...`) URIs. Rendered as `schema:about` array with `@id` references. |

### Rules for `date` and `date_modified`

- `date` is the original publication date — set once when the article is first created
- `date_modified` should be added when the article receives a significant content update (not typo fixes)
- Format: ISO 8601 datetime with timezone is preferred (e.g., `2025-06-27T10:00:00+00:00`)
- Short date format (`YYYY-MM-DD`) is also accepted — the template auto-appends `T00:00:00+00:00`
- Google recommends providing time and timezone for precision ([source](https://developers.google.com/search/docs/appearance/publication-dates))
- Never use future dates
- If `date_modified` is absent, the template uses `date` as the `dateModified` value

```yaml
# Preferred — full ISO 8601 with timezone
date: 2025-06-27T10:00:00+00:00
date_modified: 2026-05-24T14:30:00+00:00

# Also valid — date only (template appends T00:00:00+00:00)
date: 2025-06-27
date_modified: 2026-05-24
```

### Rules for `image`

- Can be a single path (string) or a list of paths (array)
- Paths are relative to the `doc/` directory (e.g., `assets/diagrams/guide/my-article/my-article-headline.png`)
- The template prepends `https://meta.linked.archi/docs/` to form the full URL(s)
- Supported formats: PNG, JPG, SVG
- The first entry is a PNG, never an SVG, because most link-preview crawlers cannot render SVG — see *Decision: a PNG leads `image:`* below
- A PNG card sits beside its SVG with the same basename: `my-article-headline.svg` → `my-article-headline.png`
- First image in the list is the primary (used by social platforms that only read one)
- Recommended dimensions for primary image: 1200×630px (Open Graph standard); the existing cards are rasterized at 2× (2400×1260) from a `0 0 1200 630` SVG
- If omitted, no `image` property is emitted in JSON-LD or OG tags (no broken fallback)
- Single image renders as a string in JSON-LD; multiple images render as an array

```yaml
# Single image
image: assets/diagrams/guide/my-article/my-article-headline.png

# Multiple images — the headline PNG first, then the SVGs
image:
  - assets/diagrams/guide/my-article/my-article-headline.png
  - assets/diagrams/guide/my-article/my-article-headline.svg
  - assets/diagrams/guide/my-article/overview.svg
```

### Decision: a PNG leads `image:`, the page shows the SVG

Decided 2026-10-11 for every page under `doc/` whose front matter carries `image:`.

**Decision:** An article headline or section title card is authored as an SVG, and a PNG rendered from it at 2×
is committed beside it with the same basename. The first entry in `image:` is that PNG and the SVGs follow it;
the page body shows the SVG. Figures that are neither a headline nor a title card get no PNG.

**Rationale:**

- `image:` is never shown on the page. `doc/overrides/main.html` turns each entry into an `og:image` tag and
  an entry in the JSON-LD `image` array.
- Link previews on LinkedIn, X, Facebook, Slack and messaging apps use the first `og:image`, and most of
  those crawlers cannot render SVG; X's card documentation rules it out explicitly. A page whose first image
  is an SVG is shared without a picture.
- Google takes any format Google Images supports for Article structured data, SVG included, so the SVG
  entries still serve the JSON-LD.
- Everywhere else SVG is the better format: sharp at any zoom, a fraction of the size, and the only file
  anyone edits. That is why the body keeps it.
- The Linked.Archi blog already works this way: it renders each `*-headline.svg` to a PNG at 2× for the
  same reason.

**Consequences:**

- Each headline is two files, and a PNG goes stale silently when its SVG changes. Re-render it in the same
  change as the SVG edit.
- A PNG shows the fonts installed on the machine that rendered it, and without Sora and IBM Plex it is set in
  a fallback face. Look at every PNG before committing it.
- Each PNG adds a few hundred kilobytes of binary to the repository.
- A page without a headline has no PNG to lead with, so until it gets one it is shared without a picture.

**Alternatives considered:**

- SVG only — nothing to keep in sync, but shared links show no image.
- A PNG generated in CI from the SVG — one source and no drift, but the CI job needs the brand fonts and
  the template has to derive the `og:image` URL. Worth revisiting if hand-maintained PNGs keep drifting.

**References:** [X card markup](https://developer.twitter.com/en/docs/tweets/optimize-with-cards/overview/markup.html)
(supported image formats), [Google Article structured data](https://developers.google.com/search/docs/appearance/structured-data/article)
(image guidelines), [Google image SEO](https://developers.google.com/search/docs/appearance/google-images)
(supported formats).

### Rules for `mainEntity`

- MUST be a `https://meta.linked.archi/` IRI — it identifies the primary semantic asset the article is about
- Use the namespace IRI of the ontology/module (e.g., `https://meta.linked.archi/core#`)
- For articles about a specific class, use the class IRI (e.g., `https://meta.linked.archi/core#Metamodel`)
- One IRI only — the single most important thing the article describes

### Rules for `about`

- List all significant ontology namespaces and external standards discussed in the article
- Internal IRIs: use `https://meta.linked.archi/{path}#` namespace URIs
- External IRIs: use canonical URIs for standards and specs (e.g., `https://www.w3.org/OWL/`, `https://www.w3.org/ns/shacl#`, `https://publications.opengroup.org/standards/archimate`)
- Only use a plain `name` string (without IRI) when no stable URI exists for the concept
- Order: primary topic first, then related internal assets, then external references

### Example

```yaml
---
title: "ArchiMate 4.0 Primer & Modeling Guide"
description: "Practical guide to authoring ArchiMate 4.0 models using Linked.Archi semantic assets."
date: 2025-06-27T10:00:00+00:00
date_modified: 2026-05-24T14:30:00+00:00
image:
  - assets/diagrams/guide/archimate/archimate-4.0-modeling-guide/archimate-4-hexagonion-graph-notations.png
  - assets/diagrams/guide/archimate/archimate-4.0-modeling-guide/domains.svg
tags: [archimate, archimate-4, modeling-guide, tutorial]
mainEntity: "https://meta.linked.archi/archimate4/onto#"
about:
  - "https://meta.linked.archi/archimate4/onto#"
  - "https://meta.linked.archi/core#"
  - "https://publications.opengroup.org/standards/archimate"
---
```

### How it renders in JSON-LD

The `doc/overrides/main.html` template produces:

```json
{
  "@type": "TechArticle",
  "headline": "ArchiMate 4.0 Primer & Modeling Guide",
  "image": [
    "https://meta.linked.archi/docs/assets/diagrams/guide/archimate/archimate-4.0-modeling-guide/archimate-4-hexagonion-graph-notations.png",
    "https://meta.linked.archi/docs/assets/diagrams/guide/archimate/archimate-4.0-modeling-guide/domains.svg"
  ],
  "datePublished": "2025-06-27T10:00:00+00:00",
  "dateModified": "2026-05-24T14:30:00+00:00",
  "mainEntity": {
    "@id": "https://meta.linked.archi/archimate4/onto#"
  },
  "about": [
    { "@id": "https://meta.linked.archi/archimate4/onto#" },
    { "@id": "https://meta.linked.archi/core#" },
    { "@id": "https://publications.opengroup.org/standards/archimate" }
  ]
}
```

This follows schema.org semantics: `mainEntity` and `about` both expect a `Thing`, referenced by `@id` (IRI). No invented types — just proper linked data references.
