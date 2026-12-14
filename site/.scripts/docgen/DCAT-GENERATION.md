# DCAT Catalogue & SEO Head Generation

The generator produces two outputs alongside `index.html`:

1. **The DCAT catalogue** — `catalog.ttl` and `catalog.jsonld`, the data behind
   `https://meta.linked.archi/catalog` (served by content negotiation; the HTML page is
   `catalog/index.html`)
2. **SEO `<head>` content** — written into `index.html` before `</head>`

Both are populated from the asset metadata the generator discovers (titles, descriptions,
versions, dates, namespaces, available serializations) and from `docgen-index.yaml`.

---

## 1. The DCAT catalogue

`CatalogBuilder` builds the catalogue as an RDF graph and writes it with RDF4J — Turtle, and
compact JSON-LD — so every IRI and literal is a term, not a string put together by hand.
`catalog-shapes.ttl` states what the catalogue must hold, and `generate-docs.sh` checks it
after every run: a change that breaks the catalogue fails the run, and the pages job with it.

### Rules

- **The catalogue** (`<https://meta.linked.archi/catalog>`, a `dcat:Catalog`): title and
  description from `docgen-index.yaml`; `dcterms:issued` 2024-06-01; `dcterms:modified` the most
  recent `dcterms:modified` of its datasets; publisher, licence (CC BY 4.0), language, homepage;
  `dcat:themeTaxonomy` the scheme of its themes.
- **Themes** — one `skos:Concept` per section of `docgen-index.yaml`, `<…/catalog#{id}>` with the
  section's `id` (a slug of its title when it has none) as `skos:notation` and its title as
  `skos:prefLabel`, in the scheme `<…/catalog#themes>`. The ids are what tools rely on —
  `languages`, `frameworks`, `extensions`, `core`, … — so a section keeps its id when its title
  changes.
- **A dataset per asset** — one published document:
  - IRI = the document's URL: the asset's namespace without a trailing `#` (a `/` namespace as
    it is); `vann:preferredNamespaceUri` and `vann:preferredNamespacePrefix` carry the namespace.
  - `dcterms:title`, `dcterms:description` (`@en`), `owl:versionInfo`, `dcterms:modified`
    (`xsd:date`), `dcterms:creator` (a `foaf:Person`) and `dcterms:license` (the asset's
    `cc:license`, CC BY 4.0 when it names none), from the source.
  - `dcterms:conformsTo`: OWL ontologies → `owl:Ontology`; SHACL shapes and derivation rules →
    `http://www.w3.org/ns/shacl#`; SKOS taxonomies and reference data → `skos:ConceptScheme`;
    metamodel manifests → `arch:Metamodel`; viewpoints → `arch:Viewpoint`; deliverable templates →
    `arch:DeliverableTemplate`; presentation contexts → `arch:PresentationContext`; notation sets →
    `arch-vis:NotationSet`; example models → `arch:Model`.
  - `adms:status` from `bibo:status` (draft → `UnderDevelopment`; deprecated, withdrawn; anything
    else → `Completed`); none when the source does not say.
  - `dcat:theme` = its section; `dcat:keyword` = its subsection's title (`"ArchiMate 4.0"`).
  - `dcat:landingPage` = its HTML page (`{document}/`).
  - `dcat:distribution` — one per RDF file served beside the page (`.ttl`, `.jsonld`, `.owl`,
    `.nt`), with `dcat:downloadURL` and `dcat:accessURL` the file's URL and `dcat:mediaType` the
    IANA media type IRI.
  - **A metamodel manifest** also names each `arch:Metamodel` it declares with
    `foaf:primaryTopic`, and gives that metamodel's type and `skos:prefLabel` — so a tool can list
    the metamodels, with their labels and sections, from the catalogue alone.
- **Left out**: assets whose namespace is not on `https://meta.linked.archi/` (the example
  organisations' — nothing on this site serves them), and assets with no namespace of their own
  (one ending in neither `#` nor `/`). The run logs each.
- **Order**: datasets in IRI order, so the output does not depend on the order the files were
  found in.

### Example

```turtle
<https://meta.linked.archi/archimate4/metamodel> a dcat:Dataset;
  dcterms:title "Linked.Archi ArchiMate 4.0 Metamodel Definition"@en;
  dcterms:conformsTo arch:Metamodel;
  vann:preferredNamespaceUri "https://meta.linked.archi/archimate4/metamodel#";
  vann:preferredNamespacePrefix "am4mm";
  owl:versionInfo "4.0";
  dcterms:modified "2026-04-29"^^xsd:date;
  adms:status <http://purl.org/adms/status/UnderDevelopment>;
  dcat:theme <https://meta.linked.archi/catalog#languages>;
  dcat:keyword "ArchiMate 4.0"@en;
  dcat:landingPage <https://meta.linked.archi/archimate4/metamodel/>;
  dcat:distribution [ a dcat:Distribution;
      dcat:accessURL <https://meta.linked.archi/archimate4/metamodel/archimate4-metamodel.ttl>;
      dcat:downloadURL <https://meta.linked.archi/archimate4/metamodel/archimate4-metamodel.ttl>;
      dcat:mediaType <http://www.iana.org/assignments/media-types/text/turtle>
    ];
  foaf:primaryTopic <https://meta.linked.archi/archimate4/metamodel#ArchiMate4> .

<https://meta.linked.archi/archimate4/metamodel#ArchiMate4> a arch:Metamodel;
  skos:prefLabel "ArchiMate 4.0 Metamodel"@en .

<https://meta.linked.archi/catalog#languages> a skos:Concept;
  skos:prefLabel "Modeling Languages"@en;
  skos:notation "languages";
  skos:inScheme <https://meta.linked.archi/catalog#themes> .
```

### Serving

nginx answers `https://meta.linked.archi/catalog` with `catalog.ttl` for `Accept: text/turtle`,
`catalog.jsonld` for `Accept: application/ld+json`, and the HTML page otherwise; the files are
also served by name, with CORS open.

---

## 2. SEO Head Content

The generator writes the following inside `<head>` of `index.html`, before `</head>`:
SEO meta tags, and JSON-LD that `CatalogJsonLd` renders from the catalogue of section 1 —
not from the list of discovered files — so every block names the datasets `/catalog` has, by
the same IRIs.

### Rules

- The datasets of every block = the catalogue's, in its order; the assets it leaves out are
  left out here too
- `@id` per dataset = the catalogue's dataset IRI (the document's URL, no `#`)
- `url` per dataset = its `dcat:landingPage`, the asset's page
- `name`, `description`, `version`, `dateModified`, `license`, `creator` = the catalogue's
  `dcterms:title`, `dcterms:description`, `owl:versionInfo`, `dcterms:modified`,
  `dcterms:license`, `dcterms:creator`; a dataset with no description gets one made from its
  title (Google's Dataset results require one)
- `dateModified` of the `DataCatalog` = the catalogue's `dcterms:modified`

An asset's own page carries a schema.org `Dataset` for that asset with the same `@id`, its
namespace as `identifier`, the page as `url`, the source Turtle file served beside the page
as its download, and `isPartOf` the catalogue (`https://meta.linked.archi/catalog`).

### Full Example

```html
<!-- Canonical URL -->
<link rel="canonical" href="https://meta.linked.archi/" />

<!-- LLM discovery -->
<link rel="llms" href="/llms.txt" />

<!-- DCAT Catalog discovery — points agents to the standalone catalog.jsonld -->
<link rel="alternate" type="application/ld+json" href="/catalog.jsonld" title="DCAT Catalog" />

<!-- SEO Meta -->
<meta name="description" content="Linked.Archi semantic assets — OWL ontologies, SHACL shapes, SKOS taxonomies, and metamodels for enterprise architecture knowledge graphs. ArchiMate, BPMN, C4, Backstage, TOGAF, LeanIX." />
<meta name="keywords" content="ontology, enterprise architecture, ArchiMate, BPMN, C4, TOGAF, Backstage, LeanIX, OWL, SHACL, SKOS, RDF, knowledge graph, semantic web" />
<meta name="author" content="Kalin Maldzhanski" />
<meta name="robots" content="index, follow" />

<!-- Open Graph -->
<meta property="og:type" content="website" />
<meta property="og:site_name" content="Linked.Archi" />
<meta property="og:title" content="Linked.Archi — Semantic Assets for Enterprise Architecture" />
<meta property="og:description" content="OWL ontologies, SHACL shapes, SKOS taxonomies, and metamodels for building architectural knowledge graphs. Covers ArchiMate, BPMN, C4, Backstage, TOGAF, and LeanIX." />
<meta property="og:url" content="https://meta.linked.archi/" />

<!-- Twitter Card -->
<meta name="twitter:card" content="summary" />
<meta name="twitter:title" content="Linked.Archi — Semantic Assets" />
<meta name="twitter:description" content="OWL ontologies, SHACL shapes, and metamodels for enterprise architecture knowledge graphs." />

<!-- JSON-LD: W3C DCAT Catalog (compact inline — for semantic agents parsing HTML) -->
<script type="application/ld+json">
{
  "@context": {
    "dcat": "http://www.w3.org/ns/dcat#",
    "dct": "http://purl.org/dc/terms/",
    "foaf": "http://xmlns.com/foaf/0.1/"
  },
  "@id": "https://meta.linked.archi/catalog",
  "@type": "dcat:Catalog",
  "dct:title": "Linked.Archi — Semantic Assets for Enterprise Architecture",
  "dct:description": "OWL ontologies, SHACL shapes, SKOS taxonomies, and metamodels for building architectural knowledge graphs.",
  "dct:language": "en",
  "dct:license": { "@id": "https://creativecommons.org/licenses/by/4.0/" },
  "dct:modified": "2026-05-08",
  "dct:publisher": {
    "@type": "foaf:Organization",
    "foaf:name": "Linked.Archi",
    "foaf:homepage": { "@id": "https://linked.archi" }
  },
  "foaf:homepage": { "@id": "https://meta.linked.archi/" },
  "dcat:dataset": [
    { "@id": "https://meta.linked.archi/core", "@type": "dcat:Dataset", "dct:title": "Core Ontology" },
    { "@id": "https://meta.linked.archi/archimate3/onto", "@type": "dcat:Dataset", "dct:title": "ArchiMate 3.2 Ontology" },
    { "@id": "https://meta.linked.archi/archimate4/onto", "@type": "dcat:Dataset", "dct:title": "ArchiMate 4.0 Ontology" },
    { "@id": "https://meta.linked.archi/archimate4/shapes", "@type": "dcat:Dataset", "dct:title": "ArchiMate 4.0 SHACL Shapes" },
    { "@id": "https://meta.linked.archi/archimate4/tax", "@type": "dcat:Dataset", "dct:title": "ArchiMate 4.0 Taxonomy" },
    { "@id": "https://meta.linked.archi/bpmn/onto", "@type": "dcat:Dataset", "dct:title": "BPMN 2.0.2 Ontology" },
    { "@id": "https://meta.linked.archi/uml/onto", "@type": "dcat:Dataset", "dct:title": "UML 2.5.1 Ontology" },
    { "@id": "https://meta.linked.archi/c4/onto", "@type": "dcat:Dataset", "dct:title": "C4 Model Ontology" },
    { "@id": "https://meta.linked.archi/backstage/onto", "@type": "dcat:Dataset", "dct:title": "Backstage Catalog Ontology" },
    { "@id": "https://meta.linked.archi/togaf/onto", "@type": "dcat:Dataset", "dct:title": "TOGAF Content Metamodel" },
    { "@id": "https://meta.linked.archi/leanix/onto", "@type": "dcat:Dataset", "dct:title": "SAP LeanIX Meta Model" },
    { "@id": "https://meta.linked.archi/ai-governance/onto", "@type": "dcat:Dataset", "dct:title": "AI Governance Ontology" },
    { "@id": "https://meta.linked.archi/time-framework/onto", "@type": "dcat:Dataset", "dct:title": "TIME Framework Ontology" },
    { "@id": "https://meta.linked.archi/admit/onto", "@type": "dcat:Dataset", "dct:title": "ADMIT Ontology" },
    { "@id": "https://meta.linked.archi/4plus1", "@type": "dcat:Dataset", "dct:title": "4+1 Architectural Views" }
  ]
}
</script>

<!-- JSON-LD: Schema.org DataCatalog (for Google and search engines) -->
<script type="application/ld+json">
{
  "@context": "https://schema.org",
  "@graph": [
    {
      "@type": "Organization",
      "name": "Linked.Archi",
      "url": "https://linked.archi",
      "sameAs": [
        "https://gitlab.com/linked-archi",
        "https://meta.linked.archi"
      ]
    },
    {
      "@type": "DataCatalog",
      "name": "Linked.Archi Semantic Assets",
      "url": "https://meta.linked.archi/",
      "description": "Ontologies, metamodels, and vocabularies for architectural knowledge graphs",
      "license": "https://creativecommons.org/licenses/by/4.0/",
      "dateModified": "2026-05-08",
      "inLanguage": "en",
      "sameAs": "https://github.com/linked-archi/meta-index",
      "creator": {
        "@type": "Person",
        "name": "Kalin Maldzhanski",
        "url": "https://linked.zone#me"
      },
      "publisher": {
        "@type": "Organization",
        "name": "Linked.Archi",
        "url": "https://linked.archi"
      },
      "dataset": [
        {
          "@type": "Dataset",
          "name": "Core Ontology",
          "description": "Foundation — ModelConcept, Element, QualifiedRelationship, View, Viewpoint, Metamodel. ISO 42010 aligned.",
          "@id": "https://meta.linked.archi/core",
          "url": "https://meta.linked.archi/core/",
          "encodingFormat": "text/turtle",
          "license": "https://creativecommons.org/licenses/by/4.0/",
          "version": "0.3.2",
          "dateModified": "2026-04-12"
        },
        {
          "@type": "Dataset",
          "name": "ArchiMate 4.0 Ontology",
          "description": "Domain-based structure replacing 3.x layers. Cross-domain elements, Common Domain, updated relationship semantics.",
          "@id": "https://meta.linked.archi/archimate4/onto",
          "url": "https://meta.linked.archi/archimate4/onto/",
          "encodingFormat": "text/turtle",
          "license": "https://creativecommons.org/licenses/by/4.0/",
          "version": "4.0",
          "dateModified": "2026-04-29"
        }
      ]
    }
  ]
}
</script>
```

---

## Relationship to Existing Inline DCAT

What the index page and the catalogue say about the catalogue, and for whom — all of it
from the catalogue:

| Output | Purpose | Consumer |
|--------|---------|----------|
| Inline block (`dcat:Catalog`, `schema:DataCatalog`) | Each dataset typed for DCAT and schema.org, with name, description, version and page | Semantic agents parsing HTML |
| Compact DCAT block | `dcat:Dataset` list with `@id` + `dct:title` (lightweight index) | Agents that need a quick dataset inventory |
| `catalog.ttl`, `catalog.jsonld` | The full DCAT catalogue (section 1), negotiated at `/catalog` | Data portals, SPARQL harvesters, CKAN, modelling tools |
| Schema.org block | `DataCatalog` with `Dataset` entries (name, description, version, url, licence, creator) | Google, Bing, search engines |
| `catalog/index.html` | The catalogue as a table, each dataset linked to its page | People |
| SEO meta tags | Canonical, OG, Twitter Card, `<link rel="alternate">` to catalog | Social media, LLMs, crawlers |
