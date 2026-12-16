# Linked.Archi Ontology Conventions

Rules for creating, placing, and integrating OWL/SHACL/SKOS semantic asset sets (`.ttl`) — including
build registration, redirect rules, and documentation updates. Paths are those of the assembled tree;
[AGENTS.md](../AGENTS.md) says which repository holds each directory.

## Layout — Where Semantic Assets Live

Semantic asset sets are organized by type into top-level directories:

| Directory | Purpose | Examples |
|-----------|---------|----------|
| `core/` | Foundation ontology and shared infrastructure | `core-onto.ttl`, `core-shapes.ttl` |
| `extensions/` | Composable extension modules for any metamodel | `arch-decision/`, `ref-arch/`, `tactics/` |
| `modelingLanguages/` | Notation-specific metamodels | `archimate/`, `bpmn/`, `c4/`, `uml/`, `backstage/`, `edgy/` |
| `frameworks/` | EA framework integrations | `togaf/`, `eaonapage/`, `zachman/`, `admit/` |
| `standards/` | ISO/IEC/IEEE standard alignments | `iso42010/`, `iso25010/` |
| `examples/` | Example models and data | `acme-corp/` |

### File naming within a semantic asset folder

Files are flat within each folder (no sub-directories), named with the asset prefix:

```
modelingLanguages/edgy/
├── edgy-metamodel.ttl
├── edgy-onto.ttl
├── edgy-tax.ttl
├── edgy-shapes.ttl         (optional)
├── edgy-notation.ttl       (optional — visual notation set)
├── edgy-viewpoints.ttl     (optional)
├── edgy-deliverable-templates.ttl  (optional)
└── icons/                  (optional — SVG icons for notation)
    ├── *.svg               (composite element icons)
    └── glyphs/*.svg        (small badge glyphs, 16×16)
```

Exception: `modelingLanguages/archimate/` uses version sub-directories (`3.2/`, `4.0/`).

## Integration Checklist — Adding or Updating a Semantic Asset Set

**CRITICAL: When creating a new semantic asset set or adding files to an existing one, complete ALL of these steps:**

### 1. Create the TTL files

Place them in the module repository of the correct directory (`frameworks/`, `modelingLanguages/`, etc.)
with proper naming, and list each in that module's `module.json`: the build takes only the files listed
(see the [README](../README.md), *Declare a module*).

### 2. Register in `docgen-index.yaml`

Add the asset to `.scripts/docgen/docgen-index.yaml` under the appropriate section so the documentation generator picks it up. Use `vann:preferredNamespaceUri` from each file as the `namespace` value.
The section is also the asset's theme in the DCAT catalogue, which tools select assets by, so a new section needs a stable `id` (`.scripts/docgen/INDEX-CONFIG.md`).

```yaml
- title: "My Framework"
  suite: myframework/metamodel/index.html
  assets:
    - namespace: https://meta.linked.archi/myframework/onto#
      featured: true
    - namespace: https://meta.linked.archi/myframework/metamodel#
    - namespace: https://meta.linked.archi/myframework/tax#
```

### 3. Update the documentation guide

Add a section to the relevant guide in `doc/guide/`:
- Frameworks → `doc/guide/frameworks-guide.md`
- Modeling languages → `doc/guide/modeling-languages-guide.md`
- Extensions → `doc/guide/extensions-guide.md`

Include: status, source links, namespace, asset table, relevance, usage examples with Turtle and SPARQL. Also update the overview table at the top of the guide.

### 4. Validate syntax

In the assembled tree:

```bash
.scripts/validate.sh --syntax frameworks/myframework/myframework-onto.ttl
```

### 5. Add SHACL validation profile (if shapes exist)

Add a new profile in `.scripts/validate.sh` → `run_profile()` function and add the profile name to the `PROFILES` variable.

### 6. Verify pipeline compatibility

The build auto-discovers `.ttl` files for:
- **Syntax validation** — scans all `*.ttl` of the tree, excluding the generated trees (`.onto-docs/`,
  `.generated/`, `site/`, `public/`, `doc/demos/`)
- **Doc generation** — scans `core/`, `extensions/`, `modelingLanguages/`, `frameworks/`, `crossmappings/`,
  `examples/`, `standards/`
- **TTL source copy** — extracts `vann:preferredNamespaceUri` from all `.ttl` files

No explicit registration needed for these — but the files MUST have `vann:preferredNamespaceUri` declared,
and a module's file reaches the tree only when its `module.json` lists it.

### 6b. Namespace metadata goes on the root resource — NOT in an added `owl:Ontology` header

**Every asset needs `vann:preferredNamespaceUri`, `vann:preferredNamespacePrefix` and `dcterms:title`.
Put them on the resource the file already has. Do NOT add an `owl:Ontology` declaration to a file that is
not an ontology.**

Only `*-onto.ttl`, `*-shapes.ttl` and `*-metamodel.ttl` are ontology documents. Reference data,
presentation contexts, taxonomies and deliverable templates are not, and typing them `owl:Ontology` to
give the metadata somewhere to live misstates what they are — it is the same mistake as declaring a
taxonomy an ontology, which this document already forbids.

| File | Root resource | Where the metadata goes |
|------|---------------|-------------------------|
| `*-onto.ttl`, `*-shapes.ttl`, `*-metamodel.ttl` | `owl:Ontology` | the ontology header, with `owl:imports` and `owl:versionIRI` |
| `*-tax.ttl`, `*-reference-data.ttl`, `*-reference-models.ttl`, `*-presentation-contexts.ttl` | `skos:ConceptScheme` | on the ConceptScheme itself |
| `*-deliverable-templates.ttl` | `arch:DeliverableTemplate` individuals | on the **first** template instance, which by convention carries the file-level metadata (see `.scripts/docgen/MODEL-ASSET-SUPPORT.md`) |
| example models | `arch:Model` | on the `arch:Model` individual. Model namespaces end in `/`, not `#` |

`owl:imports` and `owl:versionIRI` are OWL ontology properties — do not put them on a ConceptScheme, a
template or a model. `owl:versionInfo` is an annotation property and is valid on any resource, so use it
to carry the version.

`arch:Model` and `arch:DeliverableTemplate` files additionally **must not** be typed `owl:Ontology`
because `MODEL-ASSET-SUPPORT.md` classifies those two asset types by the *absence* of that triple —
adding it silently reclassifies the asset.

**Why this is easy to get wrong in both directions.** Omitting the metadata does not look like a failure:
both the docgen index matcher and `copy-ttl-sources.sh` fall back to `@prefix :`, so the HTML page renders
and `ontology.ttl` resolves. What breaks is quieter — `generate-llms-txt.sh` discards any asset with no
`dcterms:title`, so it vanishes from `llms.txt` and `llms-full.txt` and contributes no row to the
canonical namespace table. It drifted across 22 assets before anyone noticed. The tempting fix — bolt on an ontology header — trades a
missing declaration for a wrong one. `.scripts/validate.sh --registration` checks that the declaration
exists; it cannot tell you that you put it on an invented resource.

### 7. Add redirect rules to `.site-root/_redirects`

meta.linked.archi needs no rule per asset: its nginx negotiates every namespace path, sends a
version IRI to its namespace and a language's root to its metamodel's page. `.site-root/_redirects`
lists each namespace path with the page the generator writes for it — `index-en.html` for an ontology
(`*-onto.ttl`, documented by WIDOCO), `index.html` for every other asset (metamodel, taxonomy, shapes,
viewpoints, …) — and `.scripts/check-site.py` holds nginx to every rule in the file. A rule whose
target does not exist fails the check.

```
/myframework/onto               /myframework/onto/index-en.html            200
/myframework/metamodel          /myframework/metamodel/index.html          200
/myframework/tax                /myframework/tax/index.html                200
```

Also add version IRI redirects (301) for `owl:versionIRI` paths. The address of a version kept under
`previousVersions` gets no rule: it serves that version.

### 8. Check `llms.txt` and `llms-full.txt`

The build writes both LLM discovery files (`.scripts/generate-llms-txt.sh`), from
`.site-root/llms.txt.tmpl`, `.site-root/llms-full.txt.tmpl` and the metadata of the published assets:
nothing is added by hand. After `build.py build`, find the new asset in the output's `public/llms.txt`
and `public/llms-full.txt`. An asset that is missing lacks `vann:preferredNamespaceUri`,
`vann:preferredNamespacePrefix` or `dcterms:title` on its root resource. Edit a template only to
change the text around the generated lists.

## Namespace and Versioning

- All Linked.Archi ontologies use the `https://meta.linked.archi/` base namespace
- Ontology IRIs include version: `https://meta.linked.archi/{name}/{version}#`
- Use `owl:versionIRI`, `owl:versionInfo`, `owl:priorVersion` for version tracking
- Declare `vann:preferredNamespaceUri` and `vann:preferredNamespacePrefix`

## Class Hierarchy

- `arch:ModelConcept` is the base for all palette concepts
  - `arch:Element` — subclass for element types (nodes in models)
  - `arch:QualifiedRelationship` — subclass for relationship types (edges in models)
  - `arch:View` — subclass for view types
- Element types in metamodels: `rdfs:subClassOf arch:Element`
- Relationship types in metamodels: `rdfs:subClassOf arch:QualifiedRelationship`
- There is NO `arch:Relationship` class — it was removed

## Abstract vs Concrete Classes

Metamodel ontologies often contain abstract classes used for classification, validation, and
inference (e.g., `BehaviorElement`, `ActiveStructureElement`, `BusinessLayerElement`) alongside
concrete classes intended for instantiation in models (e.g., `BusinessActor`, `Node`, `Process`).

Mark abstract classes with the annotation property `arch:isAbstractClass true`:

```turtle
:BehaviorElement
    a              owl:Class ;
    rdfs:subClassOf arch:Element ;
    arch:isAbstractClass true ;
    skos:prefLabel "BehaviorElement"@en ;
.
```

Concrete (palette-ready) classes do NOT carry this annotation. To query only instantiable classes:

```sparql
SELECT ?c WHERE {
    ?c a owl:Class ;
       rdfs:subClassOf+ arch:Element .
    FILTER NOT EXISTS { ?c arch:isAbstractClass true }
}
```

**Key points:**
- `arch:isAbstractClass` is an `owl:AnnotationProperty` — it does not participate in reasoning
- It does NOT propagate through `rdfs:subClassOf` — only explicitly annotated classes are abstract
- Distinct from `arch:isAbstract` (a `DatatypeProperty` on instances for ABB/SBB distinction)

## Metamodel Pattern

- Ontology files (`*-onto.ttl`) are typed `owl:Ontology` — they define model concepts
- Shapes files (`*-shapes.ttl`) are typed `owl:Ontology` — they are SHACL documents
- Taxonomy files (`*-tax.ttl`) are typed `skos:ConceptScheme` — they define classification vocabularies. **NEVER** declare `a owl:Ontology` in a taxonomy file. All metadata (license, version, namespace, provenance) belongs on the `skos:ConceptScheme` resource itself.
- Reference data (`*-reference-data.ttl`), reference models (`*-reference-models.ttl`) and presentation contexts (`*-presentation-contexts.ttl`) are also typed `skos:ConceptScheme` — the same rule applies. **NEVER** declare `a owl:Ontology` in them. They are controlled vocabularies, not ontologies.
- Deliverable templates (`*-deliverable-templates.ttl`) hold `arch:DeliverableTemplate` individuals. **NEVER** declare `a owl:Ontology` — the file is instance data, and `MODEL-ASSET-SUPPORT.md` classifies the asset type by the absence of that triple. File-level metadata goes on the first template instance.
- Example models (`*-model.ttl`) hold `arch:Model` individuals. **NEVER** declare `a owl:Ontology`, same reason. Metadata goes on the `arch:Model` individual.
- Metamodel manifests (`*-metamodel.ttl`) are typed `arch:Metamodel` — they aggregate all resources
- The metamodel manifest links to: ontology, shapes, taxonomy, viewpoints, deliverable templates, reference data, presentation contexts, notation set

**Do not add an `owl:Ontology` header to a non-ontology file just to have somewhere to put
`vann:preferredNamespaceUri` and `dcterms:title`.** Those go on whatever root resource the file already
has. See [step 6b](#6b-namespace-metadata-goes-on-the-root-resource--not-in-an-added-owlontology-header).

### Taxonomy File Structure

Taxonomy files (`*-tax.ttl`) MUST follow this pattern:

```turtle
@prefix skos:    <http://www.w3.org/2004/02/skos/core#> .
@prefix dcterms: <http://purl.org/dc/terms/> .
@prefix xsd:     <http://www.w3.org/2001/XMLSchema#> .
@prefix prov:    <http://www.w3.org/ns/prov#> .
@prefix owl:     <http://www.w3.org/2002/07/owl#> .
@prefix cc:      <http://creativecommons.org/ns#> .
@prefix vann:    <http://purl.org/vocab/vann/> .
@prefix :        <https://meta.linked.archi/example/tax#> .

<https://meta.linked.archi/example/tax#>
    a                             skos:ConceptScheme ;
    cc:license                    "http://creativecommons.org/licenses/by/4.0/" ;
    vann:preferredNamespaceUri    "https://meta.linked.archi/example/tax#" ;
    vann:preferredNamespacePrefix "extax" ;
    skos:prefLabel                "Example Concept Scheme"@en ;
    dcterms:title                 "Linked.Archi Example Taxonomy"@en ;
    dcterms:description           "..."@en ;
    dcterms:created               "2026-01-01"^^xsd:date ;
    dcterms:creator               "Author Name" ;
    dcterms:publisher             "Linked.Archi"@en ;
    dcterms:source                <https://source-url> ;
    prov:wasDerivedFrom           <https://source-url> ;
    owl:versionInfo               "0.1.0"@en ;
    skos:hasTopConcept            :TopConcept ;
.
```

**Key rules:**
- NO `owl:Ontology` declaration — the ConceptScheme IS the root resource
- The ConceptScheme subject MUST be the bare namespace IRI (e.g., `<https://meta.linked.archi/example/tax#>`) — NOT a local name like `:ExampleConceptScheme`
- `vann:preferredNamespaceUri` and `vann:preferredNamespacePrefix` go on the ConceptScheme
- `owl:versionInfo` is allowed on any resource (it's an annotation property)
- `owl:imports` is NOT valid on a ConceptScheme — if you need to reference another namespace, just use its prefix
- Concepts reference the scheme via `skos:inScheme <https://meta.linked.archi/example/tax#>`

## Relationship Modeling — Three Declarations Per Type

Every relationship type needs three declarations:

1. **Unqualified Predicate** — `owl:ObjectProperty` with `arch:domainIncludes`/`arch:rangeIncludes`
2. **Qualified Relationship Class** — `owl:Class rdfs:subClassOf arch:QualifiedRelationship` with `arch:unqualifiedForm`
3. **Qualified Property** — `owl:ObjectProperty` with `rdfs:range` pointing to the qualified class and `arch:unqualifiedForm`, named `qualified` + the class's local name, as PROV-O does (`am:Serving` → `am:qualifiedServing`)

## Hard Rules

- NEVER declare relationship types as `a arch:Relationship` — that class does not exist
- NEVER use `rdfs:subClassOf rdf:Property` on any class
- NEVER use `rdf:Statement` as a superclass
- NEVER use punning (same IRI as both class and property)
- ALWAYS provide `arch:unqualifiedForm` on both the qualified class and the qualified property
- ALWAYS use `arch:source` and `arch:target` (not `relSource`/`relTarget`)
- ALWAYS emit the direct triple alongside the qualified resource
- ALWAYS declare `vann:preferredNamespaceUri` and `vann:preferredNamespacePrefix` in every ontology

## Property Guidance

- Use `arch:domainIncludes` / `arch:rangeIncludes` for modeling tool guidance (not validation)
- On a language's relationship predicates, name the language's own classes. `arch:Element` or `arch:ModelConcept` at
  one end, with a class of your own at the other, means any concept of any language: use it only for a type meant to
  relate concepts across languages, such as the decision extension's links. A type that names no class of its own is
  offered only within its metamodel, and between concepts of two languages a tool offers the core's relationship
  types (DD-40)
- Use `rdfs:domain` / `rdfs:range` only when inference is genuinely desired
- Actual constraints belong in SHACL shapes, not OWL axioms
- Write a language's relationship shapes in the form ArchiMate's take: per relationship class, an `sh:or` of
  `sh:and` pairs (a source class, its target classes); per source class, the targets each predicate's direct
  triples may reach, or `sh:maxCount 0`. Name only the language's classes, never `arch:Element` for "any of
  mine". A tool reads that form as the language's relationship table (DD-40)

## Labeling and Documentation

- `skos:prefLabel` — primary human-readable name (with `@en`)
- `skos:definition` — formal short definition (with `@en`). The concise normative definition from the source spec. **Use ONLY on `skos:Concept` instances and OWL classes/properties (terms and concepts).**
- `dcterms:description` — descriptive text for documents and container resources. **Use on `owl:Ontology`, `skos:ConceptScheme`, `arch:Metamodel`, `arch:MetamodelSource`, and similar non-concept resources.**
- `skos:scopeNote` — extended description and usage guidance (with `@en`). The longer explanatory prose, where available. Not all concepts have one.
- `skos:editorialNote` — maintenance notes
- `dcterms:source` — spec section URL on classes; spec/book URLs on ontology header
- `prov:wasQuotedFrom` — same URL as dcterms:source on classes (definition was quoted from there)
- `prov:wasDerivedFrom` — same sources as dcterms:source on ontology header (PROV traceability)
- `rdfs:seeAlso` — multipage + singlepage URLs on classes; non-derivation links on ontology header

### Description vs Definition — When to Use Which

| Property | Use on | Purpose |
|----------|--------|---------|
| `skos:definition` | `skos:Concept`, `owl:Class`, `owl:ObjectProperty` | Normative definition of a term/concept |
| `dcterms:description` | `owl:Ontology`, `skos:ConceptScheme`, `arch:Metamodel` | Descriptive text for a document/resource |

**Rule:** NEVER use `skos:definition` on `owl:Ontology`, `skos:ConceptScheme`, or `arch:Metamodel` resources. These are containers/documents, not concepts — use `dcterms:description` instead.

### Dublin Core — Use `dcterms:` Only

- ALWAYS use `dcterms:` (from `<http://purl.org/dc/terms/>`) — NEVER `dc:` (from `<http://purl.org/dc/elements/1.1/>`)
- Do NOT declare `@prefix dc: <http://purl.org/dc/elements/1.1/> .` in any file
- The `dc:` namespace is legacy; `dcterms:` is the modern, recommended vocabulary with proper range/domain declarations

## Source Attribution (DD-20) — MANDATORY

Attribution is also a licensing obligation, not only a provenance one. Where the quoted definition text is
not openly licensed — the ISO alignments, and the vendor alignments derived from SAP LeanIX, Backstage or
Structurizr documentation — add `dcterms:rightsHolder` and a `dcterms:rights` note saying that `cc:license`
covers the modelling work and not the quoted text. See [sensitive-data](sensitive-data.md), Rule 3, which
also covers what must never be committed at all.

Every ontology header (`owl:Ontology`) MUST declare its derivation sources using BOTH:

1. **`dcterms:source`** — canonical URLs and/or book entities. Consumed by WIDOCO, LOV, Protégé.
2. **`prov:wasDerivedFrom`** — same values. Anchors the PROV derivation chain.

### On individual OWL classes/properties

When the source spec has section-level anchors, each element class MUST carry:

1. **`dcterms:source`** — the specific section URL (with fragment identifier) where this concept is defined. This is the canonical derivation link.
2. **`prov:wasQuotedFrom`** — same URL with fragment. Indicates the `skos:definition` text was quoted from that section.
3. **`rdfs:seeAlso`** — alternative format URLs for the same section (e.g., singlepage version with fragment, PDF page). Multiple values allowed.

Do NOT repeat the generic ontology-level URL on classes — only use more specific section URLs.

```turtle
:MyElement
    a               owl:Class ;
    rdfs:subClassOf arch:Element ;
    skos:prefLabel  "My Element"@en ;
    dcterms:source  <https://spec-publisher.org/spec-name/chap09.html#sec-My-Element> ;
    prov:wasQuotedFrom <https://spec-publisher.org/spec-name/chap09.html#sec-My-Element> ;
    rdfs:seeAlso    <https://spec-publisher.org/spec-name/chap09.html#sec-My-Element>,
                    <https://spec-publisher.org/spec-name.singlepage/#sec-My-Element> ;
    skos:definition '''...exact text from the spec definition box...'''@en ;
    skos:scopeNote  '''...descriptive paragraphs following the definition...'''@en ;
.
```

**Rules:**
- `skos:definition` MUST contain the exact formal definition from the spec (the definition box / normative text)
- `skos:scopeNote` contains the explanatory prose that follows the definition
- Remove figure/example references from scope notes (e.g., "Figure 4-3 shows...")
- Convert section cross-references to local class links (e.g., "(see :Plateau)" instead of "see Section 12.2.3")
- Remove spec-internal reference markers (e.g., `[G211]`, `[REF-42]`)
- `arch:domainIncludes` / `arch:rangeIncludes` go on **properties only**, NEVER on classes

### On the ontology header

Use `rdfs:seeAlso` ONLY for non-derivation references (community pages, older spec versions, author websites).

### Book sources — mint as entities

For books/papers without stable URLs, declare them as `bibo:Book, prov:Entity` individuals at the end of the ontology file:

```turtle
:AuthorYear
    a               bibo:Book, prov:Entity ;
    dcterms:title   "Book Title"@en ;
    dcterms:creator "Author Name" ;
    bibo:isbn13     "9780000000000" ;
    bibo:edition    "2nd" ;
    dcterms:date    "2021" ;
    dcterms:publisher "Publisher Name" ;
.
```

Then reference from the ontology header:

```turtle
<my-ontology> a owl:Ontology ;
    dcterms:source      :AuthorYear, <https://spec-url> ;
    prov:wasDerivedFrom :AuthorYear, <https://spec-url> ;
.
```

### Required prefixes for source attribution

Every ontology file MUST declare these prefixes:

```turtle
@prefix dcterms: <http://purl.org/dc/terms/> .
@prefix prov:    <http://www.w3.org/ns/prov#> .
@prefix bibo:    <http://purl.org/ontology/bibo/> .  ## only if book entities are present
```

## OWL Profile

- Keep OWL minimal: classes, properties, simple hierarchies, imports, documentation
- Delegate all closed-world constraints to SHACL
- No complex OWL constructs (restrictions, unions, intersections) unless strictly needed

## Turtle Style

- Align prefixes vertically
- One blank line between resources
- `;` between properties, `,` between values, `.` to end
- `@en` on all human-readable strings
- Multi-line strings: `'''...'''@en`
- Use `@prefix : <namespace#> .` for the ontology's own namespace
