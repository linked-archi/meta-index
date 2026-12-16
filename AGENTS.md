# Working on Linked.Archi Meta

Rules for working with the Linked.Archi semantic assets: the ontology files (`.ttl`) in the module
repositories, and the guide, the examples, the checks and the site build in this one.

## Repositories — Where Things Live

Meta is split over repositories. A module repository holds the semantic assets of one family;
`meta-index` holds what they share: the guide, the examples, the mappings between languages, the
checks and the build of [meta.linked.archi](https://meta.linked.archi/).

| Repository | Folder in the assembled tree | Purpose | Examples |
| --- | --- | --- | --- |
| `meta-core` | `core/` | Foundation ontology and shared infrastructure | `core-onto.ttl`, `core-shapes.ttl`, `core-viewpoints.ttl` |
| `meta-extensions` | `extensions/` | Composable extension modules for any metamodel | `arch-decision/`, `ref-arch/`, `tactics/` |
| `meta-archimate`, `meta-backstage`, `meta-basic`, `meta-bmc`, `meta-bpmn`, `meta-c4`, `meta-edgy`, `meta-leanix`, `meta-uml` | `modelingLanguages/` | Notation-specific metamodels, a language or family per repository | `archimate/`, `bpmn/`, `c4/`, `uml/`, `backstage/`, `edgy/` |
| `meta-frameworks`, `meta-togaf` | `frameworks/` | EA framework integrations | `togaf/`, `eaonapage/`, `zachman/`, `admit/` |
| `meta-standards` | `standards/` | ISO/IEC/IEEE standard alignments | `iso42010/`, `iso25010/` |
| `meta-index`, under `site/` | `crossmappings/` | Type-level mappings between languages, one document per pair (DD-48) | `togaf-archimate.ttl`, `uaf-dodaf.ttl` |
| `meta-index`, under `site/` | `examples/` | Example models and data | `acme-corp/`, `leanix-docs-example/` |
| `meta-index`, under `site/` | `doc/`, `.scripts/`, `.site-root/` | The guide, the checks and generators, the site's static files | `doc/guide/`, `.scripts/validate.sh` |

[`module-layout.json`](module-layout.json) gives each module's folder, and a module's `module.json`
lists its files with their namespaces. `build.py` assembles the modules and `site/` into one scratch
tree, where every file is at the path this table gives it: `core-onto.ttl` of `meta-core` is
`core/core-onto.ttl` there, and `site/.scripts/validate.sh` of this repository is
`.scripts/validate.sh`. The checks, the generator and the guide name files by those paths, and so do
these rules. See the [README](README.md) for the build.

The semantic asset directories hold what is published. `.scripts/` holds what the build and the
generators need: the documentation generator that builds the site's asset pages and DCAT catalogue is
in `.scripts/docgen/`, as source. The ArchiMate relationship matrices that the shapes, the tables and
the derivation checks are generated from are not distributed with these repositories; the scripts
that read them take their folder (see *Validation*).

## Sensitive Data — Read `contributing/sensitive-data.md` First

Every tracked file is published, including anything the site build ignores. Three rules override
everything else in this document:

- **Reserved domains and fictional organizations only** in examples, `skos:example` snippets and
  documentation — `example.com`, `model.example.com`, `example.org`, `meta.linked.archi/examples/{name}/`,
  and the personas and invented brands already in use. Never a real internal hostname, SaaS tenant
  subdomain, workspace UUID or fact sheet ID.
- **No credentials**, including expired ones. Placeholders only.
- **Cite third-party sources, do not vendor them.** Quoting a short `skos:definition` with
  `dcterms:source` + `prov:wasQuotedFrom` is required; a copy of the source document is never committed,
  copied or cited by its path, and `cc:license` on the asset does not extend to quoted text — add
  `dcterms:rightsHolder` and a `dcterms:rights` note where the source is not openly licensed.

[`contributing/sensitive-data.md`](contributing/sensitive-data.md) carries the full rules, the grep
sweep that verifies them, and what to do when something has already been committed.

## Documentation — Read `contributing/documentation-conventions.md`

Anything written under `doc/` follows
[`contributing/documentation-conventions.md`](contributing/documentation-conventions.md): the front
matter and the JSON-LD it drives, where diagrams live, full IRIs for semantic assets, and recorded
decisions such as a headline's PNG leading `image:` while the page shows the SVG. Prose follows
[`contributing/writing-style.md`](contributing/writing-style.md), D2 diagrams
[`contributing/d2-diagram-conventions.md`](contributing/d2-diagram-conventions.md).
[`contributing/ontology-conventions.md`](contributing/ontology-conventions.md) gives the rules below
in more detail, with source attribution (DD-20) and the taxonomy file structure.

## Namespace and Versioning

- All Linked.Archi ontologies use the `https://meta.linked.archi/` base namespace
- Ontology IRIs include version: `https://meta.linked.archi/{name}/{version}#`
- Use `owl:versionIRI`, `owl:versionInfo`, `owl:priorVersion` for version tracking
- Declare `vann:preferredNamespaceUri` and `vann:preferredNamespacePrefix`
- A commit that raises a version keeps the file of the version before it, under `previousVersions` in
  the module's `module.json` (see the [README](README.md), *Declare a module*)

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

- Ontology files (`*-onto.ttl`) and shapes files (`*-shapes.ttl`) are typed `owl:Ontology`
- Metamodel manifests (`*-metamodel.ttl`) are typed `arch:Metamodel` — they aggregate all resources
- The metamodel manifest links to: ontology, shapes, taxonomy, viewpoints, deliverable templates, reference data, presentation contexts
- See DD-17 in `doc/guide/design-decisions.md` and `modelingLanguages/archimate/3.2/archimate3.2-metamodel.ttl` for the reference implementation

### Not every asset is an ontology — never add an `owl:Ontology` header to one that isn't

Only `*-onto.ttl`, `*-shapes.ttl` and `*-metamodel.ttl` are ontology documents. Taxonomies, reference data,
reference models and presentation contexts are `skos:ConceptScheme` documents; deliverable templates and
example models are instance data. **NEVER** declare `a owl:Ontology` in them.

Every asset still needs `vann:preferredNamespaceUri`, `vann:preferredNamespacePrefix` and `dcterms:title` —
without them it vanishes from `llms.txt`. Put them on the root resource the file already has:

| File | Root resource | Metadata goes on |
| --- | --- | --- |
| `*-onto.ttl`, `*-shapes.ttl`, `*-metamodel.ttl` | `owl:Ontology` | the ontology header (`owl:imports`, `owl:versionIRI` belong here) |
| `*-tax.ttl`, `*-reference-data.ttl`, `*-reference-models.ttl`, `*-presentation-contexts.ttl` | `skos:ConceptScheme` | the ConceptScheme |
| `*-deliverable-templates.ttl` | `arch:DeliverableTemplate` individuals | the first template instance |
| `*-model.ttl` example models | `arch:Model` | the `arch:Model` individual |

`owl:imports` and `owl:versionIRI` are OWL ontology properties — never on a ConceptScheme, template or
model. `owl:versionInfo` is an annotation property and is valid anywhere.

For `arch:Model` and `arch:DeliverableTemplate` this is not just modelling hygiene:
`.scripts/docgen/MODEL-ASSET-SUPPORT.md` classifies those asset types by the *absence* of `a owl:Ontology`,
so adding it silently reclassifies the asset.

Check with `.scripts/validate.sh --registration` (part of `--ci`). It verifies the declaration exists; it
cannot tell you whether you put it on the right resource.

## Relationship Modeling — Three Declarations Per Type

Every relationship type needs three declarations. Example for "Serves":

### 1. Unqualified Predicate

```turtle
am:serves
    a                    owl:ObjectProperty ;
    skos:prefLabel       "Serves"@en ;
    skos:definition      "..."@en ;
    arch:domainIncludes  am:ApplicationService ;
    arch:rangeIncludes   am:BusinessProcess ;
.
```

### 2. Qualified Relationship Class

```turtle
am:Serving
    a                    owl:Class ;
    rdfs:subClassOf      arch:QualifiedRelationship ;
    arch:unqualifiedForm am:serves ;
    skos:prefLabel       "Serving"@en ;
    skos:definition      "..."@en ;
    arch:prefVisNotation "https://meta.linked.archi/archimate3/v3/img/rel_serving.svg" ;
.
```

Its typical ends are its predicate's — `arch:domainIncludes` and `arch:rangeIncludes` on `am:serves` — not
the class's: the two go on properties only.

### 3. Qualified Property

```turtle
am:qualifiedServing
    a                    owl:ObjectProperty ;
    rdfs:domain          am:Element ;
    rdfs:range           am:Serving ;
    arch:unqualifiedForm am:serves ;
.
```

Name it `qualified` + the local name of the class it leads to — its `rdfs:range`: `am:Serving` →
`am:qualifiedServing`, `am:Composition` → `am:qualifiedComposition`. This is PROV-O's qualified relation
pattern, which core adopts: `prov:qualifiedUsage` leads to `prov:Usage`, `prov:qualifiedAssociation` to
`prov:Association`. Not after the unqualified predicate (`qualifiedServes`).

### Model Data Emission

```turtle
# Direct triple (always)
ex:AppSvc1 am:serves ex:BizProc1 .

# Qualified resource (when metadata needed)
ex:AppSvc1 am:qualifiedServing ex:qr-005 .
ex:qr-005 a am:Serving ;
    arch:source ex:AppSvc1 ;
    arch:target ex:BizProc1 ;
    rdf:reifies <<( ex:AppSvc1 am:serves ex:BizProc1 )>> .
```

## Hard Rules

- NEVER declare relationship types as `a arch:Relationship` — that class does not exist
- NEVER use `rdfs:subClassOf rdf:Property` on any class
- NEVER use `rdf:Statement` as a superclass
- NEVER use punning (same IRI as both class and property)
- ALWAYS provide `arch:unqualifiedForm` on both the qualified class and the qualified property
- ALWAYS use `arch:source` and `arch:target` (not `relSource`/`relTarget`)
- ALWAYS emit the direct triple alongside the qualified resource
- Use `arch:hasQualifiedRelationship` as fallback only when no type-specific qualified property exists

## Property Guidance

- Use `arch:domainIncludes` / `arch:rangeIncludes` for modeling tool guidance (not validation)
- Use `rdfs:domain` / `rdfs:range` only when inference is genuinely desired
- Actual constraints belong in SHACL shapes, not OWL axioms

## Labeling and Documentation

- `skos:prefLabel` — primary human-readable name
- `skos:definition` — formal definition (use ONLY on concepts/terms: `skos:Concept`, `owl:Class`, `owl:ObjectProperty`)
- `dcterms:description` — descriptive text (use on documents/containers: `owl:Ontology`, `skos:ConceptScheme`, `arch:Metamodel`)
- `skos:scopeNote` — extended usage guidance
- `skos:editorialNote` — maintenance notes
- `skos:historyNote` — change history
- `dcterms:source` — links to specification sections
- `arch:prefVisNotation` — SVG icon URLs
- `arch:rationale` — design justifications
- `arch:mentionedIn` — cross-references

### Dublin Core — Use `dcterms:` Only

- ALWAYS use `dcterms:` — NEVER `dc:` (legacy namespace)
- Do NOT declare `@prefix dc: <http://purl.org/dc/elements/1.1/> .`

## Taxonomy

- Use SKOS concept schemes for classification (not OWL class hierarchies)
- Link OWL classes to SKOS concepts via `owl:AnnotationProperty` (not punning)
- Multiple independent classification dimensions are fine (layer, aspect, domain)

## OWL Profile

- Keep OWL minimal: classes, properties, simple hierarchies, imports, documentation
- Delegate all closed-world constraints to SHACL
- No complex OWL constructs (restrictions, unions, intersections) unless strictly needed
- Use `owl:imports` for modular composition

## File Naming Within a Semantic Asset Folder

Files are flat within each folder (no sub-directories), named with the asset prefix:

```
modelingLanguages/edgy/         # the root of meta-edgy
├── edgy-metamodel.ttl      # Metamodel manifest (entry point)
├── edgy-onto.ttl           # OWL ontology (elements, relationships)
├── edgy-tax.ttl            # SKOS taxonomy (classification)
├── edgy-shapes.ttl         # SHACL shapes (optional)
├── edgy-viewpoints.ttl     # Viewpoints (optional)
└── edgy-deliverable-templates.ttl  # Templates (optional)
```

Exception: `modelingLanguages/archimate/` uses version sub-directories (`3.2/`, `4.0/`).

## Integration Checklist — Adding or Updating a Semantic Asset Set

When creating a new semantic asset set or adding files to an existing one, complete ALL of these steps:

### 1. Create the TTL files

Place them in the module repository whose folder they belong to (`frameworks/`, `modelingLanguages/`,
etc., by `module-layout.json`) with proper naming, and list each in that module's `module.json`: a
Turtle file under `assets` with its `file` and `namespace`, a folder of SVGs under `staticAssets`. A
family that belongs to no module needs a repository of its own and a line in `module-layout.json`.

### 2. Register in `docgen-index.yaml`

Add the asset to `.scripts/docgen/docgen-index.yaml` under the appropriate section so the documentation generator picks it up. Use `vann:preferredNamespaceUri` from each file as the `namespace` value.
The section is also the asset's theme in the DCAT catalogue, which tools select assets by, so a new section needs a stable `id` (`.scripts/docgen/INDEX-CONFIG.md`).

```yaml
- title: "My Framework"
  suite: myframework/metamodel/index.html   # optional, for suite landing page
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

Include: status, source links, namespace, asset table, relevance, usage examples with Turtle and SPARQL.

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
- **Shapes documents** — every `*.ttl` in the asset trees that declares SHACL shapes must type
  an `owl:Ontology` in itself (`.scripts/validate.sh --shapes-documents`, part of `--ci`): tools load a shapes
  document into the graph its header names
- **Doc generation** — scans `core/`, `extensions/`, `modelingLanguages/`, `frameworks/`, `crossmappings/`,
  `examples/`, `standards/`
- **TTL source copy** — extracts `vann:preferredNamespaceUri` from all `.ttl` files

No explicit registration needed for these — but the files MUST have `vann:preferredNamespaceUri` declared,
and a module's file reaches the tree only when its `module.json` lists it.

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

## Validation

The tools run in the assembled tree. From this repository, with the module checkouts beside it:

```bash
python3 build.py lock build/site.lock.json
python3 build.py prepare build/site.lock.json build/review   # a new output directory each time
cd build/review/tree
```

`build.py build` in place of `prepare` also runs `.scripts/validate.sh --ci` and builds the site; the
**Build site artifact** workflow runs the same for the module commits it is given. A file changed in
the tree is a scratch copy: make the change in its repository.

- After creating or modifying any `.ttl` file, run `.scripts/validate.sh --syntax <file>` to check Turtle syntax
- After modifying SHACL shapes or ontology data, run `.scripts/validate.sh --shacl <profile>` to check conformance
- Before a change is handed over, run `build.py build`: it runs `.scripts/validate.sh --ci` and the site build
- ArchiMate shapes and relationship tables are generated from the relationship matrices:
  `python3 .scripts/generate-archimate-shapes.py` (3.2), `python3 .scripts/generate-archimate4-shapes.py` (4.0).
  The matrices are not distributed with these repositories: set `ARCHIMATE_MATRICES` to their folder, or
  put it at `.scripts/archimate/` in the tree. The generated files go from the tree into `meta-archimate`.
  The tables also give the relationships the specification's metamodel figures draw (`draws…`), from
  `metamodel-figures-4.0.xml` and `metamodel-figures-3.2.xml` — transcribed edge by edge, one
  block per figure; a pair reached through an abstract type is drawn only where the tables permit it directly, a
  pair an edge names as the figure has it; the generator fails on an edge the tables permit for no pair
- Each ArchiMate taxonomy's order of proposal (`arch:RelationshipProposalOrder`) is hand-written guidance, the same
  for both versions; `.scripts/validate.sh --proposal-order` (part of `--ci`) checks each scoped exception against
  the relationship tables
- Do not hand-edit the generated `archimate*-relationship-shapes.ttl` and `archimate*-relationship-tables.ttl` —
  regenerate them from the matrices
- After changing a matrix, a generator, `DeriveRules.java` or the table check itself, run
  `.scripts/check-archimate-derivation-tables.sh 4.0|3.2` — slow (15 and 45 minutes), so not in the build; the
  pre-commit hook in `.githooks/` stops a commit until it has passed. See `.scripts/README.md`
- Derivation rules (`archimate4-derivation-rules.ttl`, `archimate3.2-derivation-rules.ttl`) implement DR1-DR8 and PDR1-PDR12 using `sh:SPARQLRule`; they are generated — `python3 .scripts/generate-archimate-derivation-rules.py --spec 4.0|3.2` — do not hand-edit them
- Run them: `.scripts/validate.sh --shacl archimate4-derivation` (and `archimate4-derivation-check`), `.scripts/validate.sh --shacl archimate-derivation` for 3.2
- ArchiMate's order of relationship strength is written twice — in each ArchiMate taxonomy (`:StructuralStrength`,
  `:DependencyStrength`, `skos:OrderedCollection` lists, weakest first) and in the derivation rule generator's
  `STRUCTURAL` and `DEPENDENCY` lists. Change both; `.scripts/validate.sh --strength` (part of `--ci`) checks they agree
- A mapping between two languages is written once, in its pair's document in `crossmappings/`; the manifests list
  it in a generated block (DD-48). After adding, renaming or withdrawing a document, run
  `python3 .scripts/crossmappings.py` — never edit the block by hand. `.scripts/validate.sh --crossmappings` (part
  of `--ci`) checks the documents, the blocks, and that every mapped IRI is declared
- After changing what the site serves — `.scripts/nginx-meta.conf`, `.site-root/_redirects`,
  `.scripts/copy-ttl-sources.sh` or the generator (`.scripts/docgen/`) — run
  `python3 .scripts/check-site.py --local` (Docker; a generated site, so after `build.py build`); after a
  release, `python3 .scripts/check-site.py` checks the live site. A change to `nginx-meta.conf` also goes into
  the host's site file. The `site-routing-changed` hook (`.ai/hooks/`) reminds agents; see `.scripts/README.md`
- See `doc/guide/validation.md` for full documentation

## Turtle Style

### Prefix Declarations

Align vertically. Standard prefixes:

```turtle
@prefix owl:     <http://www.w3.org/2002/07/owl#> .
@prefix xsd:     <http://www.w3.org/2001/XMLSchema#> .
@prefix rdfs:    <http://www.w3.org/2000/01/rdf-schema#> .
@prefix rdf:     <http://www.w3.org/1999/02/22-rdf-syntax-ns#> .
@prefix skos:    <http://www.w3.org/2004/02/skos/core#> .
@prefix dcterms: <http://purl.org/dc/terms/> .
@prefix prov:    <http://www.w3.org/ns/prov#> .
@prefix cc:      <http://creativecommons.org/ns#> .
@prefix vann:    <http://purl.org/vocab/vann/> .
@prefix bibo:    <http://purl.org/ontology/bibo/> .
@prefix schema:  <http://schema.org/> .
@prefix sh:      <http://www.w3.org/ns/shacl#> .
@prefix arch:    <https://meta.linked.archi/core#> .
```

Use `@prefix : <namespace#> .` for the ontology's own namespace.

### Resource Declarations

- One blank line between resources
- Consistent indentation (4 spaces or aligned to longest property)
- `;` between properties, `,` between values, `.` to end
- `@en` on all human-readable strings
- Multi-line strings: `'''...'''@en`

### Ontology Header (required)

```turtle
<namespace>
    rdf:type                      owl:Ontology ;
    cc:license                    "http://creativecommons.org/licenses/by/4.0/" ;
    vann:preferredNamespaceUri    "namespace" ;
    vann:preferredNamespacePrefix "prefix" ;
    dcterms:creator               "Author Name"^^xsd:string ;
    dcterms:title                 "Ontology Title"@en ;
    dcterms:description           "Description"@en ;
    dcterms:created               "YYYY-MM-DD"^^xsd:date ;
    dcterms:modified              "YYYY-MM-DD"^^xsd:date ;
    dcterms:publisher             "Linked.Archi"@en, <https://linked.archi> ;
    bibo:status                   "draft" ;
    owl:versionIRI                <versioned-namespace> ;
    owl:versionInfo               "X.Y.Z" ;
.
```

## Finishing a Change

- `build.py build` passes, with the checkouts of the modules the change touches (see *Validation*).
- After a change to what the site serves, run `check-site.py --local` as well.
- New examples, documentation and imports pass the sweep of `contributing/sensitive-data.md`.
- **No working notes.** Don't add `.agents/`, `todo/`, plan or proposal files to these repositories.
