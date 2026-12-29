# Authoring Cross-Language Mappings

A cross-language mapping document states that one modelling language's concepts correspond to
another's: that TOGAF's `Principle` is broadly the same idea as ArchiMate's `Principle`, that a BPMN
`UserTask` and an ArchiMate `BusinessProcess` are related but not equivalent. It is what lets a query
written against one notation reach models written in another.

Each pair of languages has exactly one such document, an `owl:Ontology` in the `crossmappings/` folder.
Both languages' metamodel manifests list it with `arch:crossLanguageMappings`, and that listing is
generated from the documents
([DD-48](design-decisions.md#dd-48-a-cross-language-mapping-is-written-once-per-pair-and-listed-on-both-languages-manifests)).
This page is how to write one, and the rules every document is held to.

| Document | Maps | Rows | Provenance |
|---|---|---|---|
| [`togaf-archimate.ttl`](https://meta.linked.archi/crossmappings/togaf-archimate){:target="_blank"} | TOGAF → ArchiMate 3.2, 4.0 | 64 | 3.2: the official mapping in the ArchiMate 3.x specification; 4.0 extends it |
| [`uaf-archimate.ttl`](https://meta.linked.archi/crossmappings/uaf-archimate){:target="_blank"} | UAF 1.2 → ArchiMate 3.2, 4.0 | 31 | editorial |
| [`bpmn-archimate.ttl`](https://meta.linked.archi/crossmappings/bpmn-archimate){:target="_blank"} | BPMN 2.0.2 → ArchiMate 3.2, 4.0 | 60 | editorial |
| [`leanix-archimate.ttl`](https://meta.linked.archi/crossmappings/leanix-archimate){:target="_blank"} | LeanIX Meta Model v4 → ArchiMate 3.2, 4.0 | 78 | editorial |
| [`backstage-archimate.ttl`](https://meta.linked.archi/crossmappings/backstage-archimate){:target="_blank"} | Backstage → ArchiMate 3.2, 4.0 | 54 | editorial |
| [`time-archimate.ttl`](https://meta.linked.archi/crossmappings/time-archimate){:target="_blank"} | TIME → ArchiMate 3.2, 4.0 | 8 | editorial |
| [`archimate3-archimate4.ttl`](https://meta.linked.archi/crossmappings/archimate3-archimate4){:target="_blank"} | ArchiMate 3.2 → 4.0 | 123 | editorial |
| [`togaf-uaf.ttl`](https://meta.linked.archi/crossmappings/togaf-uaf){:target="_blank"} | TOGAF → UAF 1.2 | 18 | editorial |
| [`uaf-dodaf.ttl`](https://meta.linked.archi/crossmappings/uaf-dodaf){:target="_blank"} | UAF 1.2 → DoDAF 2.02 | 10 | the traceability appendix of the OMG UAF 1.2 specification |
| [`time-togaf.ttl`](https://meta.linked.archi/crossmappings/time-togaf){:target="_blank"} | TIME → TOGAF | 3 | editorial |
| [`time-backstage.ttl`](https://meta.linked.archi/crossmappings/time-backstage){:target="_blank"} | TIME → Backstage | 2 | editorial |

## Two levels, two mechanisms

The word "mapping" covers two jobs that use different predicates and live in different places.
Getting them confused is the most common mistake here.

| | Type level | Instance level |
|---|---|---|
| Relates | [`bpmn:UserTask`](https://meta.linked.archi/bpmn/onto#UserTask){:target="_blank"} ↔ [`am:BusinessProcess`](https://meta.linked.archi/archimate3/onto#BusinessProcess){:target="_blank"} — two *classes* | `<…/element/Task_1>` ↔ `<…/CRM-42>` — two *nodes* |
| True of | every model written in those languages | exactly one pair of resources |
| Predicates | `skos:closeMatch`, `skos:relatedMatch`, `skos:broadMatch`, `skos:narrowMatch`, and `skos:exactMatch` where scopes genuinely coincide | `skos:exactMatch` by default; `owl:sameAs` for the documented exception |
| Authored in | a document in `crossmappings/`, once per language pair | the reconciliation graph, `{base}graph/reconciliation`, per link |
| Governed by | this page | [DD-11](design-decisions.md#dd-11-identity-mechanism-correspondence-vs-merge) |

**This page is about the type level.** For relating two specific nodes that describe the same
real-world system, see DD-11 and the reconciliation method in
[Bridging Architecture Silos](how-linked-archi-bridges-the-gap.md).

Neither level is ever produced by a converter. Mappings are editorial judgements about what two
vocabularies mean, and no tool reading a model file is in a position to make them.

Neither level derives anything either. A mapping states a correspondence; what a rule concludes across
it is a derivation, kept in a graph of its own
([DD-28](design-decisions.md#dd-28-rule-derived-triples-land-in-their-own-graph)).

## When you need one

Write a mapping document when a language or framework module is otherwise an island: its classes
share `arch:core` supertypes with everything else, so `?x a arch:Element` finds them, but nothing
says which *specific* concept in another language a given class corresponds to.

You do not need one when:

- **The two sides already share a class.** If your extension subclasses `am:ApplicationComponent`,
  subsumption already relates them. A mapping would add nothing.
- **You control both representations and can use one IRI.** Cheapest answer available.
- **The correspondence is between individuals, not classes.** That is instance reconciliation.
- **You want a reasoner to treat the classes as interchangeable.** That is `owl:equivalentClass`, and
  it is deliberately not what these documents use — see below.

If the pair already has a document, add your rows to it. A second document for the same pair is
rejected by the checks.

## Choosing the predicate

All five SKOS mapping properties are available. Pick by how far the two concepts' scopes actually
overlap, not by how convenient the mapping would be:

| Predicate | Use when | Frequency in practice |
|---|---|---|
| `skos:exactMatch` | the two concepts coincide in scope — interchangeable wherever either appears | rare across languages; common between a full ontology and its own lite subset |
| `skos:closeMatch` | the concepts are the same idea, with edges that do not quite line up | the working default |
| `skos:relatedMatch` | genuinely related, but different in kind or granularity | the common case across frameworks whose abstractions differ |
| `skos:broadMatch` | the subject is *narrower* than the object | where one language subdivides what another lumps together |
| `skos:narrowMatch` | the subject is *broader* than the object | the inverse of the above |

The guidance in [`arch:crossLanguageMappings`](ontology-reference.md) is to prefer `closeMatch` over
`exactMatch` unless the concepts genuinely coincide, and to expect `relatedMatch` to be the common
case. The existing documents bear this out: `time-archimate.ttl` uses only `closeMatch` and
`relatedMatch`, and `uaf-archimate.ttl` opens with `uaf:Capability skos:relatedMatch am:Capability` —
because a UAF capability carries operational and strategic baggage an ArchiMate capability does not.

!!! warning "Not `owl:equivalentClass`, and not `rdfs:subClassOf`"
    `owl:equivalentClass` tells a reasoner the two classes have identical extensions, so every
    instance of one is an instance of the other, forever. That pulls OWL entailment into the everyday
    query path for what is an editorial judgement, and it is wrong on the facts for nearly every
    cross-language pairing.

    `rdfs:subClassOf` is worse: it asserts a taxonomic relationship between two independently
    maintained vocabularies, so a change to either silently changes what the other entails. Use it
    within a language, never across one.

    Both are also irrevocable in practice — once downstream consumers rely on the entailment,
    withdrawing the axiom breaks their queries. A SKOS mapping can be revised.

    Consistent with the minimal-OWL profile in
    [Architecture & Approach](architecture-and-approach.md): OWL carries meaning, identity and
    classification; correspondence is description, and stays inference-free.

If you find yourself wanting `exactMatch` on most rows, that is usually a signal that the two
"languages" are one language at two levels of detail. That case is real — BPMN Lite maps to full BPMN
with `skos:exactMatch` throughout — but it belongs in the subset ontology itself, not in a mapping
document.

## The file

A new pair, MyLang and ArchiMate, is `crossmappings/mylang-archimate.ttl`:

```turtle
@prefix rdfs:    <http://www.w3.org/2000/01/rdf-schema#> .
@prefix owl:     <http://www.w3.org/2002/07/owl#> .
@prefix xsd:     <http://www.w3.org/2001/XMLSchema#> .
@prefix skos:    <http://www.w3.org/2004/02/skos/core#> .
@prefix dcterms: <http://purl.org/dc/terms/> .
@prefix cc:      <http://creativecommons.org/ns#> .
@prefix vann:    <http://purl.org/vocab/vann/> .
@prefix bibo:    <http://purl.org/ontology/bibo/> .

@prefix mylang:  <https://meta.linked.archi/mylang/onto#> .
@prefix am:      <https://meta.linked.archi/archimate3/onto#> .
@prefix am4:     <https://meta.linked.archi/archimate4/onto#> .

<https://meta.linked.archi/crossmappings/mylang-archimate#>
    a                             owl:Ontology ;
    cc:license                    "http://creativecommons.org/licenses/by/4.0/" ;
    vann:preferredNamespaceUri    "https://meta.linked.archi/crossmappings/mylang-archimate#" ;
    vann:preferredNamespacePrefix "mylang-archimate" ;
    dcterms:creator               "Author Name"^^xsd:string ;
    dcterms:title                 "Linked.Archi MyLang to ArchiMate Mappings"@en ;
    dcterms:description           '''Type-level SKOS mappings from MyLang concepts (mylang:) to
ArchiMate 3.2 (am:) and ArchiMate 4.0 (am4:) concepts.

State here whether the mappings are official or editorial, and say so per
target release if they differ.'''@en ;
    dcterms:created               "2026-12-03"^^xsd:date ;
    dcterms:modified              "2026-12-03"^^xsd:date ;
    dcterms:publisher             "Linked.Archi"@en, <https://linked.archi> ;
    bibo:status                   "draft" ;
    owl:versionInfo               "0.1.0"@en ;
    dcterms:source                <https://example.org/mylang-specification>,
                                  <https://pubs.opengroup.org/architecture/archimate4-doc/> ;
.


#################################################################
# MyLang ↔ ArchiMate 3.2
#################################################################
#
# Editorial mappings — no official cross-framework specification
# exists. These express semantic proximity based on concept
# definitions in the two specifications.

## Core entities
mylang:Thing        skos:closeMatch    am:ApplicationComponent .

## Supporting concepts
mylang:OtherThing   skos:relatedMatch  am:Capability .
```

What the checks hold every document to:

- **One document per pair of languages.** A pair stated in two documents, or a correspondence stated
  twice, is rejected — in either direction, since a SKOS mapping and its reverse say the same thing.
- **The direction is fixed by rule.** ArchiMate is always the object side. Between its two releases
  the older one is the subject (`archimate3-archimate4.ttl`). Between two other languages, the subject
  is the one whose specification publishes the mapping (UAF → DoDAF), and otherwise the one the
  mapping was first written from. The file name follows: subject first, `{a}-{b}.ttl`. SKOS symmetry is
  an entailment that no reasoner computes here, so a fixed direction is what lets a query know where to
  look.
- **Bare triples, one per line, grouped by `##` subsection.** Each is a subject, one of the five SKOS
  mapping properties and an object, in prefixed names declared with `@prefix`. No blank nodes, no
  reification, no lists of objects. A mapping document is meant to be readable end to end and
  diffable in review, and the checks read it line by line: anything else is reported.
- **No `owl:imports`.** The document defines no terms, only correspondences between others'. Whoever
  loads it starts from one side and has that vocabulary; importing both would load the other into every
  consumer of either.
- **No default `@prefix :`**, for the same reason: there are no terms of its own to abbreviate.
- **Every mapped IRI is declared** in the sources. A typo produces a triple about a class nothing
  defines, which loads and matches nothing.
- **Both languages have a manifest** that names their namespace with `arch:modelConcepts`. That is how
  the document's sides are found.

Conventions the checks do not see, but review does:

- **One banner comment block per target**, with a note on whether the mappings in it are official or
  editorial. Where the two ArchiMate releases differ in provenance, say so per block.
- **A `dcterms:description` that names the provenance**, as below.

## Registering it

Do not edit a manifest to register a mapping document: the listing is generated. Every manifest whose
concept namespace (`arch:modelConcepts`) appears in a document gets a marked block, written by
`crossmappings.py` in the repository's scripts:

```turtle
    ## Cross-language mappings — generated from crossmappings/, do not edit by hand
    ## Files: ../../crossmappings/time-togaf.ttl
    ##        ../../crossmappings/togaf-archimate.ttl
    ##        ../../crossmappings/togaf-uaf.ttl
    arch:crossLanguageMappings    <https://meta.linked.archi/crossmappings/time-togaf#>,
                                  <https://meta.linked.archi/crossmappings/togaf-archimate#>,
                                  <https://meta.linked.archi/crossmappings/togaf-uaf#> ;
    ## End of the generated cross-language mappings
```

That is TOGAF's: it lists the mappings from TOGAF to ArchiMate and to UAF, and the one from TIME to
TOGAF. Both ArchiMate manifests list all seven documents that map onto ArchiMate. A manifest that gets
its first document has the block placed after its `arch:modelConcepts`; to put it elsewhere, add the
two marker comments by hand where it should go.

`arch:crossLanguageMappings` has `rdfs:domain arch:Metamodel` and `rdfs:range owl:Ontology`, so the
subject is the manifest resource, not the ontology that defines the concepts. The `## Files:` lines
are the convention in every manifest — the manifest lists namespaces, and the comment tells a human
which file to open.

This listing is what makes a mapping discoverable from either side: a tool walking a manifest finds
every document that maps its concepts, without being told it exists.

## Naming and versioning

| | Convention | Example |
|---|---|---|
| File name | `crossmappings/{a}-{b}.ttl`, subject side first | [`crossmappings/togaf-archimate.ttl`](https://meta.linked.archi/crossmappings/togaf-archimate){:target="_blank"} |
| Namespace | `https://meta.linked.archi/crossmappings/{a}-{b}#` | `…/crossmappings/togaf-archimate#` |
| Prefix | `{a}-{b}`, the file name | `togaf-archimate` |
| Version | `owl:versionInfo`, semver, starting `0.1.0` | `"0.2.0"@en` |
| Status | `bibo:status`: `"draft"`, or `"deprecated"` to withdraw it | `"draft"` |

The language names are short and stable: `archimate`, `togaf`, `uaf`, `dodaf`, `bpmn`, `leanix`,
`backstage`, `time`. Where the pair is two releases of one language, the names carry the release, as in
`archimate3-archimate4`.

Version the mapping document independently of the ontologies it maps — they change for different
reasons. Adding rows is a minor bump. **Changing or removing an existing row is a breaking change**,
because a query filtering on `skos:closeMatch` silently stops matching a row that became
`relatedMatch`. Bump accordingly and say what moved.

Keep `dcterms:modified` current. It is the only signal a consumer has that a mapping was revisited.

## Recording where a mapping came from

This is the part most worth being careful about, because a reader cannot tell an official mapping
from a considered guess by looking at the triples.

Where an official mapping exists, cite it and say so. `togaf-archimate.ttl` does this: its
description names the ArchiMate specification chapter that defines the TOGAF ↔ ArchiMate mapping, and
it carries both `dcterms:source` and `prov:wasDerivedFrom` pointing at the published document.

```turtle
    dcterms:source      <https://pubs.opengroup.org/architecture/archimate3-doc/ch-Mapping-TOGAF-Content-Metamodel.html> ;
    prov:wasDerivedFrom <https://pubs.opengroup.org/architecture/archimate3-doc/ch-Mapping-TOGAF-Content-Metamodel.html> ;
```

Where none exists, say *that*, in the description and in the banner comment. `time-archimate.ttl` is
the model here: "These are editorial correspondences — no official mapping exists between the Gartner
TIME model and ArchiMate."

One document per pair keeps provenance per document. UAF's correspondences to DoDAF come from the UAF
specification's traceability appendix and its correspondences to ArchiMate are editorial; in two
documents, `uaf-dodaf.ttl` and `uaf-archimate.ttl`, each description can say which it is without a
caveat. Within one document, the ArchiMate 3.2 and 4.0 blocks may still differ — `togaf-archimate.ttl`
follows the official mapping for 3.2 and extends it for 4.0 — and the banner comments say so.

## Querying across a mapping

Nothing imports a mapping document, so loading it is a deliberate act. That is intentional: a
consumer who does not want editorial correspondences in their graph simply does not load the file,
and nothing they already have changes. A manifest lists the documents, which is how a tool finds them;
it does not load them.

Once loaded, a query crosses the mapping explicitly:

```sparql
PREFIX skos: <http://www.w3.org/2004/02/skos/core#>
PREFIX am:   <https://meta.linked.archi/archimate3/onto#>

# Elements typed am:BusinessProcess, plus elements whose notation type a mapping
# document says corresponds to it.
SELECT ?element ?type WHERE {
    ?element a ?type .
    {
        FILTER(?type = am:BusinessProcess)
    } UNION {
        VALUES ?mapping { skos:exactMatch skos:closeMatch skos:relatedMatch }
        { ?type ?mapping am:BusinessProcess } UNION { am:BusinessProcess ?mapping ?type }
    }
}
```

Two things that trip people up. The anchor type has to be unioned in — a mapping relates
`am:BusinessProcess` to *other* things and says nothing about itself. And the inner `UNION` covers
both directions, because SKOS symmetry is an entailment that no reasoner is running here. Starting
from ArchiMate, the mappings are always in the object position; starting from another language, a
mapping to ArchiMate is in the subject position, and one from a third language may be in either.

Narrow the `VALUES` list to the strength you actually accept, and remember that `skos:broadMatch`
reverses into `skos:narrowMatch`. A governance report that treats a `relatedMatch` as equivalent will
overstate its coverage.

## Governance

**One place per pair.** A correspondence between two languages is written once, in the pair's document,
and nowhere else — not in either language's folder, not in a manifest, not in a second document for the
other direction. Everything that shows it from another side is generated from that document.

**Who changes what.**

| Change | Where | What else |
|---|---|---|
| Add, change or remove a row | the pair's document | `owl:versionInfo` and `dcterms:modified`; a changed or removed row is breaking |
| Add a pair | a new document in `crossmappings/`, named by the direction rule | regenerate the manifests' blocks; add it to the documentation index |
| Withdraw a document | `bibo:status "deprecated"`, then regenerate | the manifests stop listing it |
| Replace a document | the new document names the old one with `dcterms:replaces` | the old namespace is retired, not redirected |
| Register a document on a manifest | never by hand | the block is generated |

**Review.** Every new document and every change to a row is reviewed against the checklist below
before it is merged. The checks catch what is mechanical; that a predicate is the right one for a pair
is a judgement, and the review is the only control there is.

**Retired namespaces.** These documents were replaced when the mappings moved to one document per pair.
They are no longer published, and each successor names its predecessor with `dcterms:replaces`:

| Retired namespace | Replaced by `crossmappings/…` |
|---|---|
| `https://meta.linked.archi/togaf/crossmappings#` | `togaf-archimate`, `togaf-uaf` |
| `https://meta.linked.archi/uaf/crossmappings#` | `uaf-archimate`, `uaf-dodaf`, `togaf-uaf` |
| `https://meta.linked.archi/time-framework/crossmappings#` | `time-archimate`, `time-togaf`, `time-backstage` |
| `https://meta.linked.archi/bpmn/crossmappings#` | `bpmn-archimate` |
| `https://meta.linked.archi/leanix/crossmappings#` | `leanix-archimate` |
| `https://meta.linked.archi/backstage/crossmappings#` | `backstage-archimate` |
| `https://meta.linked.archi/archimate/crossmappings-3.2-4.0#` | `archimate3-archimate4` |

## Review checklist

- [ ] Every row's predicate reflects real scope overlap, not convenience. Default to `closeMatch`;
      reach for `relatedMatch` where the abstractions differ in kind.
- [ ] `skos:exactMatch` used only where the two concepts genuinely coincide in scope.
- [ ] A `broadMatch` or `narrowMatch` reads the right way round: the subject is narrower, or broader,
      than the object.
- [ ] Official versus editorial stated, in the description and per banner block.
- [ ] `dcterms:source` and `prov:wasDerivedFrom` present where a published mapping was followed.
- [ ] `owl:versionInfo` and `dcterms:modified` updated. Changed or removed rows called out as
      breaking.
- [ ] The checks pass (below): one document per pair, direction, bare triples, no imports, every IRI
      declared, the manifests' blocks up to date.

## Validating

`validate.sh --crossmappings`, part of the full CI run, checks every document against the rules
above and that every manifest's generated block is up to date, and asks the sources whether each mapped
IRI is declared (see the [Validation Guide](validation.md#usage)). When it reports a block out of date,
regenerate the blocks with `crossmappings.py`; it never needs a manifest edited by hand.

Syntax-check a new document as any other file. No SHACL shape validates the *content* of a mapping —
that a predicate is the right one for a given pair is a judgement, and there is nothing to check it
against. Which is why the review checklist above is the actual control.

## Related

- [DD-48 — A Cross-Language Mapping Is Written Once per Pair](design-decisions.md#dd-48-a-cross-language-mapping-is-written-once-per-pair-and-listed-on-both-languages-manifests)
  — why one document per pair, and why the listing is generated
- [DD-11 — Identity Mechanism: Correspondence vs. Merge](design-decisions.md#dd-11-identity-mechanism-correspondence-vs-merge)
  — the instance-level counterpart, and the substitutability test
- [How Linked.Archi Bridges the Gap](how-linked-archi-bridges-the-gap.md) — the reconciliation method
  for instance-level links
- [Architecture & Approach](architecture-and-approach.md) — the minimal-OWL profile these documents
  stay inside
- [Frameworks Guide](frameworks-guide.md) — the framework assets the mappings relate
- [Ontology Reference](ontology-reference.md) — `arch:crossLanguageMappings` and the rest of the
  metamodel manifest vocabulary
