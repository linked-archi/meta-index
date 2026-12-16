# D2 Diagram Conventions for Linked.Archi

When creating or editing D2 diagrams (`*.d2`), follow these conventions for consistent, readable output.

## Rendering

- Theme: `0` (Neutral Default — light background)
- Layout: `elk` (hierarchical/nested)
- Padding: `20px`
- Render with: `site/.scripts/render-diagrams.sh --force`, in this repository's checkout — it writes each
  SVG beside its source under `site/doc/assets/diagrams/`

## Metadata (required)

Every `.d2` file must start with two comment lines:

```d2
# title: Human-readable title for SEO and accessibility
# desc: One-sentence description for screen readers and search engine indexing.
```

These are injected into the SVG as `<title>`, `<desc>`, `role="img"`, and `aria-label`.

## Color Palette

Use these semantic colors consistently. They derive from the site brand (extra.css).

| Role | Fill | Stroke | When to use |
|------|------|--------|-------------|
| Data / Input | `#e3f2fd` | `#1565c0` | Raw data, source systems, inputs |
| Information / Processing | `#fff8e1` | `#f9a825` | Structured info, intermediate state, taxonomies |
| Knowledge / Output | `#e0f2f1` | `#00897b` | Knowledge, results, outputs |
| Wisdom / Governance | `#ede7f6` | `#5e35b1` | Principles, governance, wisdom |
| Neutral / Container | `#fafafa` | `#bdbdbd` | Grouping containers, backgrounds |
| Highlight / Question | `#fff3e0` | `#e65100` | Callouts, questions, emphasis |
| Negative / Problem | `#fce4ec` | `#c62828` | Problems, gaps, issues |
| Positive / Solution | `#e8f5e9` | `#2e7d32` | Solutions, benefits, success |
| Inner nodes | `#ffffff` | (inherit from container) | Individual items inside containers |

## Layout Patterns

### Grid layout (preferred for containers with 3+ items)

Use `grid-rows` and `grid-columns` to arrange items in a compact matrix instead of a long vertical list. This keeps diagrams readable at normal zoom.

```d2
container: "Title" {
  grid-rows: 2
  grid-columns: 2
  grid-gap: 12

  A: "Item A" {style.fill: "#ffffff"; style.border-radius: 5; style.font-size: 14}
  B: "Item B" {style.fill: "#ffffff"; style.border-radius: 5; style.font-size: 14}
  C: "Item C" {style.fill: "#ffffff"; style.border-radius: 5; style.font-size: 14}
  D: "Item D" {style.fill: "#ffffff"; style.border-radius: 5; style.font-size: 14}
}
```

### Flow layout (for sequential pipelines)

Use `direction: right` or `direction: down` with explicit connections for step-by-step flows.

### When to use which

- **Grid**: containers with 3+ peer items (e.g., list of languages, list of capabilities)
- **Flow (right)**: pipelines, before→after, input→process→output
- **Flow (down)**: hierarchies, layered architectures, DIKW progressions

## Typography

| Element | Font size | Bold |
|---------|-----------|------|
| Container title | 16px | yes |
| Inner node text | 14px | no |
| Edge labels | 11–12px | no |

## Style Rules

- All containers: `border-radius: 8`
- All inner nodes: `style.fill: "#ffffff"; style.border-radius: 5`
- Connections between containers: `style.stroke-width: 2`
- Dashed lines for "insufficient" or "optional" relationships: `style.stroke-dash: 3`
- Keep text concise — max 3 lines per node, use `·` as separator for lists

## File Organization

```
doc/assets/diagrams/
├── <section>/              # matches doc/ section (guide, practice, etc.)
│   └── <article-slug>/    # matches the markdown filename without .md
│       ├── diagram-name.d2
│       └── diagram-name.svg   ← committed alongside source
```

## Markdown Integration

```markdown
![Alt text](../assets/diagrams/<section>/<article-slug>/diagram-name.svg)
*Caption in italics below the image.*
```

Always include a caption line. Keep alt text short (diagram title). The caption provides context.
