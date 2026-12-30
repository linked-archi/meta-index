---
title: "IRI Minting — How Linked.Archi Tools Name Model Resources"
description: "The IRI layout every Linked.Archi tool mints for model data: the model namespace, {ns}{kind}/{id} for resources with an identity of their own, {view}#{node|link}-{id} for the shapes drawn in a view, parts under their owner, how an identifier is chosen, derived relationships, the provenance of a modeller's edits, how Turtle writes them, static publishing, namespace changes, legacy names and the conformance check."
date: 2026-11-18
date_modified: 2026-12-30
tags: [iri, identity, converters, la-gram, modeling-tools, git, static-site]
mainEntity: "https://meta.linked.archi/core#Model"
about:
  - "https://meta.linked.archi/core#Model"
  - "https://meta.linked.archi/core-vis#ArchNode"
  - "https://meta.linked.archi/core-vis#Link"
  - "http://purl.org/vocab/vann/preferredNamespaceUri"
---

# IRI Minting — How Linked.Archi Tools Name Model Resources

A model resource keeps its IRI for life. Other models, commits, reviews and links point at it, and a three-way
merge matches it by name. This page is the layout every tool mints: la-gram, la-gram-git, every converter and the
ArchiMate derivation rules.
Why the layout is what it is, and what was rejected, is
[DD-41](design-decisions.md#dd-41-one-iri-layout-for-every-tool-resources-by-kind-shapes-in-their-view).

```
{base}{notation}/{modelId}/                    the model namespace ({ns})
{ns}model                                      the arch:Model
{ns}{kind}/{id}                                a resource with an identity of its own
{view}#{node|link}-{id}                        a shape drawn in a view
{shape}-{part}[-{key}]                         a part of a shape
{owner}/{part}[/{key}]                         a part of any other resource
{ns}graph/model|semantic|views|provenance      the DD-15 graphs
```

## The model namespace

`{ns}` is `{base}{notation}/{modelId}/`, where:

- `base` is the publisher's base IRI. It is `https://example.org/` unless one is configured.
- `notation` is the notation's slug; [DD-29](design-decisions.md#dd-29-reserved-top-level-segments-under-the-base-iri)
  lists the reserved segments. Two tools write `model` there instead: the ArchiMate converter, whose `--path-model`
  defaults to it, and la-gram, for a model with no notation. The converter keeps its default so that the IRIs it
  has written keep their form; `--path-model archimate` gives the slug.
- `modelId` is a UUID for a model made in a modeller, or the converter's stable model identifier.

No tool reads the segment. The model states its namespace on itself, every tool writes both statements, and a
resource's model is found by this namespace or by `arch:inModel`:

```turtle
@prefix arch: <https://meta.linked.archi/core#> .
@prefix vann: <http://purl.org/vocab/vann/> .
@prefix m:    <https://example.org/archimate/2d441909-2be6-4dfe-aaa5-c7ee59edbc4c/> .

m:model a arch:Model ;
    vann:preferredNamespacePrefix "m" ;
    vann:preferredNamespaceUri "https://example.org/archimate/2d441909-2be6-4dfe-aaa5-c7ee59edbc4c/" .
```

The namespace is an `https:` or `http:` IRI that ends in `/` and holds no `#` or `?`:

- a shape adds the one `#` an IRI may hold, so a namespace with a `#` would give it two;
- a URN has no path for a name relative to `@base` to resolve against, or for a page to be served from.

la-gram refuses any other namespace for a new model, and the converters a base IRI that would give one. The
[conformance check](#conformance-check) reports a model saved with one. In a model saved with a `#` in its
namespace, la-gram mints a new shape flat, `{ns}node-{uuid}`, as it did before this layout.

## Resources with an identity of their own: `{ns}{kind}/{id}`

The kind is one path segment, and the id follows it. The id is one segment too, unless the source identifies the
resource by several parts: a Backstage entity is `{kind}/{namespace}/{name}`, three segments that parse back
because no part of an entity reference can hold a `/`.

| `kind` | Names |
|---|---|
| `element` | an element ([`arch:Element`](https://meta.linked.archi/core#Element){:target="_blank"} and its subclasses) |
| `relationship` | a qualified relationship, asserted or [derived](#derived-relationships) |
| `view` | a view or diagram |
| `folder` | a folder; a model's root folder, which no source identifies, is `{ns}folder/am-root` |
| `styleset` | a style set kept in the model ([`arch-vis:StyleSet`](https://meta.linked.archi/core-vis#StyleSet){:target="_blank"}): named styles its diagrams share |
| `overlay` | an overlay kept in the model ([`arch-vis:Overlay`](https://meta.linked.archi/core-vis#Overlay){:target="_blank"}): what is drawn over its diagrams to present them, and may be left out |
| `decision` | an architecture decision record |
| `documentation` | a documentation section |
| `stakeholder` | a stakeholder the source identifies by an email address, such as a LeanIX subscriber |
| `provenance` | what a modeller records of its own edits: an editing activity, a user ([Provenance of edits](#provenance-of-edits)) |

A new kind is added to this table before any tool mints it. The kind is generic: it is `element/…`, never
`ApplicationComponent/…`, so a retype keeps the IRI. A decision and a stakeholder are elements
(`arch:Element`) with kinds of their own because their ids are not element ids: an ADR's number or a
person's address would otherwise share `element/` with ids from another id space, and could collide.

## Shapes in a view: `{view}#{kind}-{id}`

A node or a link is drawn in one view and never moves to another: *Duplicate view* and paste make new shapes. It is
named in that view: the view's IRI as it was minted, `#`, the kind, `-` and an identifier unique within the view.

| `kind` | Names |
|---|---|
| `node` | a diagram node: [`arch-vis:ArchNode`](https://meta.linked.archi/core-vis#ArchNode){:target="_blank"}, [`ContainerNode`](https://meta.linked.archi/core-vis#ContainerNode){:target="_blank"}, [`ViewReferenceNode`](https://meta.linked.archi/core-vis#ViewReferenceNode){:target="_blank"}, and a [`LabelNode`](https://meta.linked.archi/core-vis#LabelNode){:target="_blank"} that stands on its own, such as a note |
| `link` | a diagram link: [`arch-vis:Link`](https://meta.linked.archi/core-vis#Link){:target="_blank"} |

- `{view}` is the IRI of the view the shape's `arch-vis:view` names, whatever its form: `{ns}view/{id}`, or, for
  a BPMN collaboration diagram whose view no index names, the process that is its view, `{ns}element/{processId}`.
- A shape inside a container is named in the view too, `{view}#node-{id}`. Containment is said by
  `arch-vis:inNode`, not by the name.
- A shape in an overlay is named in the view as any other. Its overlay is said by `arch-vis:inOverlay`, not by the
  name, so a note keeps its IRI when it is moved into an overlay or out of one.
- A shape's parts stay in its fragment, joined with `-`: `{view}#link-{id}-point-0`. An IRI holds at most one `#`,
  and after it every name is joined with `-`, which a Turtle local name holds unescaped ([Turtle](#turtle)).
- Two shapes of one view never share an IRI, and a shape never takes the IRI of another's part, as a node `n1-style`
  beside a node `n1` would. A converter fails a conversion in which either would happen; la-gram's Exchange import
  gives such a shape a UUID.

A shape's IRI pasted in a browser opens its view's page and scrolls to the shape: the browser fetches `{view}` and
keeps the fragment ([Static publishing](#static-publishing)).

## Choosing the identifier

Take the first of these that applies:

1. **Made in a modeller**: a random UUIDv4, chosen when the resource is created and never changed.
2. **The source's own identifier**, where the source format keeps it unique within the model, or for a shape within
   its view.
3. **A digest** of the key that identifies the resource: the first 20 hex characters of its SHA-256. The
   converters build the key with `PartIri.encode(…)` and digest it with `IriSegment.digest`; the derivation rules
   and la-gram join IRIs with spaces ([Derived relationships](#derived-relationships)). The same key always gives
   the same digest, in every run.

A shape that the source gives no identifier of its own takes the identifier of what it shows, its element or its
relationship, since a view draws each once.

| Source | Element, relationship, view | Node, in its view | Link, in its view |
|---|---|---|---|
| la-gram | UUID | UUID | UUID |
| la-gram, importing an Exchange file | source id | source id (`n.id`) | source id (`c.id`) |
| ArchiMate Exchange, Archi | source id | source id (`n.id`) | source id (`c.id`) |
| BPMN | source id; a view is the index's view id, else a collaboration diagram's process, else the diagram's id | `BPMNShape` id | `BPMNEdge` id |
| Structurizr, PlantUML | source id | the element's id | the relationship's id |
| LeanIX | fact sheet id | the fact sheet's id | — |
| Backstage | entity reference, lowercased; no views | — | — |

The form is fixed per source format, and does not change with the other files of a run. Where a format keeps its
identifiers unique only within a file, as BPMN does, a view's shapes all come from one file: several BPMN files form
one model only through a diagram index, which gives each file's view an id and refuses one id twice, and a model
without an index is one file. Their shape ids are therefore unique in the view. An element or relationship keeps
its id: the same id in two files of one model names one resource, and a conversion whose files describe it
differently fails.

A relationship that the source gives no identifier is named after what identifies it, and bounded: PlantUML
composes its ends and its label, Backstage its type and its two entity references. A Structurizr documentation
section is named by its owner and its file, `{ns}documentation/{ownerId}/{file}`, and only one without a file by
its position under its owner. A BPMN element with no `id` is
a part of the element it sits in (below); one with nothing to sit in gets a digest of the file and its place in
it. A BPMN view is the one the index names, `{ns}view/{viewId}`. Where no index names one, a collaboration
diagram's view is the first process of its participants that the file defines, so its IRI is the process's,
`{ns}element/{processId}`: the one view that is not `{ns}view/{id}`. Any other diagram's view, a process diagram's
included, is `{ns}view/{diagramId}`. Two collaboration diagrams of one file whose first process is the same are
then one view; their shapes stay apart, since one file's shape ids are unique. la-gram names an imported Exchange
file as the ArchiMate converter does, so an import and a conversion of the same file give the same local names.

Rules for the identifier:

- An id holds no `/`, except between the parts of a compound source identity, and no `#`. A source identifier
  that is not a plain path segment, such as a Structurizr view key with a space, is percent-encoded.
- An identifier longer than the segment budget is bounded with `IriSegment.bounded`.
- The identifier that a source gives an element, a relationship or a view is written beside its IRI, so a digest
  can be traced back to the source. It is a `dcterms:identifier`, or a `bpmn:id` for BPMN. A name that a converter
  composes, because the source gives no identifier, is a `skos:notation`
  ([Output Conventions](../tools/converters.md#output-conventions)).

## Parts: `{shape}-{part}` and `{owner}/{part}`

A part has no life outside its owner, so it is named under it (`PartIri` in the converters). A shape's parts stay
in its fragment and are joined to it with `-`; the parts of any other resource are joined to it with `/`.

| Part | IRI | Keyed by |
|---|---|---|
| route cell, the `rdf:List` of [`arch-vis:points`](https://meta.linked.archi/core-vis#points){:target="_blank"} | `{link}-points-{i}` | its position, from 0 |
| route point, [`arch-vis:Point`](https://meta.linked.archi/core-vis#Point){:target="_blank"} | `{link}-point-{i}` | its position, from 0 |
| style, [`arch-vis:Style`](https://meta.linked.archi/core-vis#Style){:target="_blank"} | `{node or link}-style` | nothing: the placement's style for every presentation context |
| style for one presentation context | `{node or link}-style-{context}` | the presentation context |
| an overlay's style laid over a node or a line, a highlight: the [`arch-vis:Style`](https://meta.linked.archi/core-vis#Style){:target="_blank"} that names it with [`arch-vis:styleFor`](https://meta.linked.archi/core-vis#styleFor){:target="_blank"} | `{node or link}-highlight-{overlay}` | the overlay |
| the label of a node or a line, the [`arch-vis:LabelNode`](https://meta.linked.archi/core-vis#LabelNode){:target="_blank"} its [`arch-vis:label`](https://meta.linked.archi/core-vis#label){:target="_blank"} names: a BPMN `BPMNLabel`, a line's text moved in la-gram | `{node}-label`, `{link}-label` | nothing: one per node or line |
| label expression, [`arch-vis:LabelExpression`](https://meta.linked.archi/core-vis#LabelExpression){:target="_blank"} | `{node}-label-expression`, `{node}-label-expression-{context}` | the presentation context, where it is for one |
| an anonymous composite, a source element with no `id` of its own, such as a BPMN `messageEventDefinition` | `{owner}/{localName}`, then `{owner}/{localName}_2` and so on | nothing for the first of its kind under its owner; after it, the order the source lists them |
| a concept's name for a presentation context | `{concept}/name/{context}`, then `/{language}` when it is not in English | the presentation context and the language |
| a concept's picture | `{concept}/picture`, `{concept}/picture/{context}` | the presentation context, where it is for one |
| a concept's own look, the [`arch-vis:Style`](https://meta.linked.archi/core-vis#Style){:target="_blank"} its [`arch-vis:conceptStyle`](https://meta.linked.archi/core-vis#conceptStyle){:target="_blank"} names | `{concept}/style`, `{concept}/style/{context}` | the presentation context, where it is for one |
| a style set's style, the [`arch-vis:Style`](https://meta.linked.archi/core-vis#Style){:target="_blank"} that names the set with [`arch-vis:inStyleSet`](https://meta.linked.archi/core-vis#inStyleSet){:target="_blank"} | `{styleset}/style/{id}` | a random UUIDv4, chosen when it is made: a style is renamed and its look changed, and it keeps its IRI |
| a style set's style's look for one presentation context, the [`arch-vis:Style`](https://meta.linked.archi/core-vis#Style){:target="_blank"} of the set based on it ([`arch-vis:basedOn`](https://meta.linked.archi/core-vis#basedOn){:target="_blank"}) | `{styleset}/style/{id}/{context}` | the presentation context |
| folder entry, `schema:ListItem` | `{folder}/item/{digest}` | the member it lists |
| property pair, `schema:PropertyValue` | `{owner}/property/{digest}` | what it says |
| derivation activity, the `prov:Activity` that generated a [derived relationship](#derived-relationships) | `{relationship}/activity` | nothing: one per derivation |
| the activity's association, the `prov:Association` that names the rule as its plan | `{relationship}/activity/association` | nothing: one per activity |
| any other part | `{owner}/{kind}/{digest}`, or `{shape}-{kind}-{digest}` of a shape | its key in the source, else what it says |

So a route point of link `l1` in view `v1` is `{ns}view/v1#link-l1-point-0`, and its node's style
`{ns}view/v1#node-n1-style`.

Positions are used only where the position *is* the identity: a list's cells and points, and anonymous composites
of one kind, which nothing else tells apart. Everything else is keyed by content, so inserting one value does not
renumber the others. A `{context}` key is la-gram's `shortHash` of the presentation context's IRI, 8 hex characters
of FNV-1a, not the 20-character SHA-256 digest above; only la-gram mints those parts, so the two never have to
match. An `{overlay}` key is the same hash of the overlay's IRI. What a part belongs to is read from the triples
([Reading IRIs](#reading-iris)), so a `-` that also appears in an id is never read as a joiner.

## Derived relationships

The ArchiMate derivation rules mint relationships no modeller drew, and la-gram mints one for each relationship
a file states only as a triple. None of them has an identifier from a source or a modeller, so each is named
after what identifies it, with the digest above, of a key that joins a rule's name and IRIs with single spaces:

| Resource | IRI | Key |
|---|---|---|
| a qualified relationship for a triple the model states without one: the rules' `QualifyRelationships`, and la-gram when it opens a model | `{ns}relationship/{digest}` | the triple's subject, predicate and object |
| a derivation: the qualified relationship, of the relationship's class, that a rule derives | `{ns}relationship/{digest}` | the rule's name, then the subject, predicate and object of each of its two premises |
| its derivation activity, the rule applied to the premises | `{relationship}/activity` | nothing: one per derivation |
| the activity's association, which names the rule as its plan | `{relationship}/activity/association` | nothing: one per activity |

The rules and la-gram build the key alike, so a triple in a file opened in la-gram and run through the rules gets
one resource. It is not `PartIri.encode`'s key, which prefixes each part with its length: SPARQL's `STRLEN`
counts characters, where Kotlin and JavaScript count UTF-16 code units, so the two would differ for an IRI
outside the Basic Multilingual Plane. No IRI holds a space, so IRIs joined by spaces are unambiguous. With no
model loaded, or several, the rules mint in `urn:linked-archi:` instead of a model's namespace.

In the NordFreight example, whose namespace is `https://meta.linked.archi/examples/nordfreight/`, DR3 derives
that the Azure cloud serves the tracking service: the cloud realizes the tracking portal, which DR2 derived, and
the portal serves the service. The key is

```text
DR3 https://meta.linked.archi/examples/nordfreight/AzureCloud https://meta.linked.archi/archimate4/onto#realizes https://meta.linked.archi/examples/nordfreight/TrackingPortal https://meta.linked.archi/examples/nordfreight/TrackingPortal https://meta.linked.archi/archimate4/onto#serves https://meta.linked.archi/examples/nordfreight/TrackingService
```

and the derivation, its activity and the association are

```text
https://meta.linked.archi/examples/nordfreight/relationship/d163205cd09e3dbf9875
https://meta.linked.archi/examples/nordfreight/relationship/d163205cd09e3dbf9875/activity
https://meta.linked.archi/examples/nordfreight/relationship/d163205cd09e3dbf9875/activity/association
```

*[Valid and Potential](archimate/archimate-4.0-modeling-guide.md#valid-and-potential)* in the ArchiMate 4.0
modelling guide shows them in Turtle, with their premises.

## Provenance of edits {#provenance-of-edits}

A modeller records who changed a concept, when, and with which tool, in the model's provenance graph,
`{ns}graph/provenance`
([DD-27](design-decisions.md#dd-27-three-provenance-layers-distinguished-by-graph-and-by-activity)). It knows
the model's namespace and no dataset base, so it names what it records in the namespace, under one kind:

| Resource | IRI | Id |
|---|---|---|
| an editing activity: one user's edits in one modeller, from the first change after opening or saving the model to the next save | `{ns}provenance/edit-{id}` | a random UUIDv4 |
| a user the edits are made by | `{ns}provenance/user-{id}` | the digest of the user's Git account — its page, such as `https://gitlab.com/ada` — where the modeller knows it, else of their email address, lower-cased, else of their name: one user is one resource across activities and machines |
| the modeller itself, at a version | an IRI of its own, the same in every model: la-gram's is `https://app.linked.archi/la-gram/v{version}` | — |

The word before the id, `edit-` or `user-`, is for a person reading the Turtle; the ids are opaque all the same:
what a resource is, a consumer reads from its `rdf:type` (`prov:Activity`, `prov:Person`, `prov:SoftwareAgent`),
never from its IRI. A user's IRI is a digest, not their address or account name, so that it carries nothing
personal wherever it is copied and stays the same when an account is renamed; who the user is, the user's
resource says, with what the modeller knows of them: `schema:name`, `schema:email`, the account's page as
`schema:sameAs` and its username as `schema:alternateName`. A version's IRI is the page of that version, so it
says what the tool was.

```turtle
me:3f2a… dcterms:created  "2026-11-20T09:12:04Z"^^xsd:dateTime ;     # in the semantic graph
         dcterms:modified "2026-11-20T16:40:31Z"^^xsd:dateTime .

me:3f2a… prov:wasGeneratedBy mp:edit-5c0e…                          # in the provenance graph
         prov:generatedAtTime "2026-11-20T16:40:31Z"^^xsd:dateTime .

mp:edit-5c0e… a prov:Activity ;
    prov:startedAtTime "2026-11-20T16:02:10Z"^^xsd:dateTime ;
    prov:endedAtTime   "2026-11-20T16:40:31Z"^^xsd:dateTime ;
    prov:wasAssociatedWith <https://app.linked.archi/la-gram/v0.3.0>, mp:user-9d41… .

<https://app.linked.archi/la-gram/v0.3.0> a prov:SoftwareAgent, schema:SoftwareApplication ;
    schema:name "la-gram" ;
    schema:softwareVersion "0.3.0" .

mp:user-9d41… a prov:Person ;
    schema:name "Ada Lovelace" ;
    schema:email "ada@example.org" ;
    schema:sameAs <https://gitlab.com/ada> ;
    schema:alternateName "ada" .
```

## Reading IRIs

- **Read meaning from the triples:** the type from `rdf:type`, the view from `arch-vis:view`, the element from
  `arch-vis:archElement`, the model from `arch:inModel`. Elements, relationships and views state `arch:inModel`;
  shapes and parts do not, and their model is the one whose namespace they are in.
- An IRI is read for two things only:
    - **the model namespace a resource is in**, by matching the model's `vann:preferredNamespaceUri`;
    - **the resource a shape or a part belongs to**. A shape, and every part of one, is in the view before the
      `#`: `{view}#link-{id}-points-0` is in `{view}`. Which of the view's shapes a part belongs to is read from
      the triples that reach it from the shape: `arch-vis:style`, `arch-vis:points` and the list's `rdf:first`
      and `rdf:rest`, `arch-vis:label`, and `arch-vis:labelExpression` on the shape's style. An overlay's style
      names its shape itself, with `arch-vis:styleFor`. Any other part
      belongs to the nearest enclosing resource, the longest prefix of the IRI, cut at a `/`, that is itself a
      resource of the model: for `{element}/name/{context}` that is the element; for a part of a Backstage
      entity, it is the entity, all three segments.
- **Names minted before DD-41 are read as they were.**
    - la-gram's: `{ns}{kind}-{id}` is a resource or a shape, and `{owner}-style`, `{owner}-style-{context}`,
      `{link}-points-{i}`, `{link}-p{i}`, `{link}-label`, `{node}-label-expression`, `{concept}-name-{context}` and
      `{concept}-picture` are parts of their owner.
    - The converters': `{ns}view/{v}/node/{id}`, `{ns}view/{v}/link/{id}` and `{ns}view/{v}/connection/{id}` are
      shapes, and their parts are under them with `/`.
    - The derivation rules': `{ns}derivation-{sha1}` is a derivation, `{ns}derivation-activity-{sha1}` its
      activity and `{ns}derivation-activity-{sha1}-association` the activity's association; `{ns}relationship-{sha1}`
      is a relationship the rules or la-gram qualified. The rules derive and qualify nothing that is there under
      such a name.
- A display label falls back to the last segment of the path or the fragment only when there is no
  `skos:prefLabel` or `rdfs:label`.
- **A tool never rewrites the local part of an IRI**, whichever tool minted it, so names minted before DD-41 keep
  their names. A namespace change swaps only the namespace ([below](#changing-a-models-namespace)).

## Turtle

A prefixed name cannot hold a `/` or a `#` unescaped, so a tool that writes Turtle binds a prefix per kind and a
prefix per view, and encodes each IRI in the model namespace in this order:

1. a prefix per kind, where the rest is a plain local name: `me:{id}`;
2. a prefix per view, for a shape and its parts: `mv3ef7da72:node-{id}`, `mv3ef7da72:link-{id}-point-0`. Joined
   with `-`, they need no escape; a fragment another tool wrote with a `/` in it is written with the `/` escaped,
   `\/`;
3. an IRI relative to `@base`: `<element/component/default/payments-service>`;
4. the full IRI.

| Prefix | Namespace |
|---|---|
| `m:` | `{ns}` |
| `me:` | `{ns}element/` |
| `mr:` | `{ns}relationship/` |
| `mv:` | `{ns}view/` |
| `mf:` | `{ns}folder/` |
| `mss:` | `{ns}styleset/` |
| `mo:` | `{ns}overlay/` |
| `md:` | `{ns}decision/` |
| `mdoc:` | `{ns}documentation/` |
| `ms:` | `{ns}stakeholder/` |
| `mp:` | `{ns}provenance/` |
| `mg:` | `{ns}graph/` |
| `mv{hash}:` | `{view}#`, one for every view the file draws shapes in |
| `@base` | `{ns}` |

`m` is the model's `vann:preferredNamespacePrefix`: a model whose prefix is `shop` gets `shope:`, `shopr:`,
`shopv{hash}:` and so on. `{hash}` is the first 8 hex characters of the SHA-256 of the view's IRI, so a view's
prefix does not change when other views are added or removed. Where two views of one file give one prefix, the
view whose IRI sorts first keeps it and the other's shapes are written relative to `@base`. A derived prefix that
a vocabulary in the file already binds to another namespace is not bound: the vocabulary keeps it, and those IRIs
are written relative to `@base`. The prefixes are bound for the model a file is about, and the IRIs of any other
model in the file are written in full.

N3.js cannot write this as it is. Given a `baseIRI`, it makes an IRI relative before it looks for a prefix, so an
element comes out as `<element/…>`, never `me:…`, and it leaves an IRI in full when a later segment is shorter
than three characters, as in `documentation/5/README.md`. A writer that encodes in the order above does it.

What the view prefixes save depends on how long the ids are. Measured on la-gram's import of the ArchiSurance 3.1
Exchange file (27,401 triples, 1,324 shapes), as la-gram writes it:

| Ids | Written as above | la-gram's flat names | Shapes relative to `@base` |
|---|---:|---:|---:|
| the source's, such as `id-54880` | 1,006 KB | 1,172 KB | 1,030 KB |
| the same, gzipped | 61 KB | 113 KB | 60 KB |
| every id a UUID, as la-gram names what it makes | 1,411 KB | 1,401 KB | 1,606 KB |
| the same, gzipped | 172 KB | 201 KB | 172 KB |

la-gram's flat names are those it gave an import before DD-41: `{ns}element-{id}`, and a UUID for every shape.
Gzipped, the layout is smaller than the flat names, since a view's shapes sort together. Its 3,202 shapes and
parts of shapes are written 6,194 times with their view's prefix; joined with `/` after the `#`, they would take
11,058 escapes.

## Static publishing

A generator that writes one page per resource writes it at the resource's IRI, relative to the base:
`element/{id}/index.html`, `relationship/{id}/index.html`, `view/{id}/index.html`. A Backstage element's three
segments are three directories. Served at the base IRI, the site opens any of these IRIs pasted in a browser.
rdf2docs publishes this way.

- **Elements, relationships and views get pages, and so do the model and its documentation sections.** Shapes
  and parts do not. Which a resource is comes from its types and statements, not from the shape of its IRI.
- **Provenance records get pages too**: the conversion run, the converter, the source file and the named graphs
  a converter describes with PROV. The page of an element, relationship, view or model says where it came
  from, read from its own PROV statements, else from those of the named graph that holds it, else from its
  model's.
- **A model's IRI from before DD-41 gets a page** that says what replaced it, so that a link made before the
  change still opens something. It is a prefix of every IRI in its model, and owns none of them.
- **A shape is a fragment of its view's page.** The page gives every shape its fragment as `id`:
  `id="node-{id}"`, `id="link-{id}"`, `id="link-{id}-point-0"`. A browser given `{view}#node-{id}` loads the view's
  page and scrolls to the node, and a `:target` style can highlight it. The diagram has to be in the page, as inline
  SVG or as a list with anchors: the inside of an SVG loaded with `<img>` cannot be a target. rdf2docs draws a view
  that has a layout as inline SVG, and lists the shapes of one that has none, such as a PlantUML or Structurizr
  view.
- **A link to a shape is its view's page and the fragment**: `view/{v}/index.html#node-{id}`, never a page of its
  own. A server that redirects `view/{v}` to `view/{v}/` keeps the fragment, since a browser carries it across a
  redirect that sets none.
- **A part of an element, relationship or view**, such as a name for a presentation context or a property pair,
  is shown on its owner's page: the closest page whose IRI the part's extends.

## Changing a model's namespace

Changing the namespace renames every resource in the model. Merged with a parallel change, that reads as
"everything was deleted on one side".

- Change it on the main branch, in a commit of its own.
- The change swaps the namespace and keeps every local part as it is, names minted before DD-41 included, and the
  shapes move with their views.
- la-gram asks before it changes the namespace of a model that is linked to Git, and keeps the model linked to
  its file, so that the next commit is the move.
- A merge recognizes a namespace change between base and one side by the model's new IRI, `{ns}model` in the
  namespace its `vann:preferredNamespaceUri` states, and applies the old-to-new mapping to base and the other
  side before merging. `la-gram-git merge` does so whichever side moved, and so does la-gram. When the other
  side moved the model, la-gram's *Pull from Git* and its other merges move the open model into the new
  namespace, still bound to its file; its automatic checks and commits stop and leave that to a pull.
  A namespace stated without moving the IRIs changes only where new IRIs are minted, and merges as a value.
- A converted model gets a new namespace by being converted again with a new base. A namespace changed in la-gram
  would differ from the next conversion's.

## Examples

Made in la-gram: two elements in a view, a style on one node, and a line with one bend:

```turtle
@prefix arch:     <https://meta.linked.archi/core#> .
@prefix arch-vis: <https://meta.linked.archi/core-vis#> .
@prefix am4:      <https://meta.linked.archi/archimate4/onto#> .
@prefix rdf:      <http://www.w3.org/1999/02/22-rdf-syntax-ns#> .
@prefix skos:     <http://www.w3.org/2004/02/skos/core#> .
@prefix xsd:      <http://www.w3.org/2001/XMLSchema#> .
@prefix m:  <https://example.org/archimate/2d441909-2be6-4dfe-aaa5-c7ee59edbc4c/> .
@prefix me: <https://example.org/archimate/2d441909-2be6-4dfe-aaa5-c7ee59edbc4c/element/> .
@prefix mv: <https://example.org/archimate/2d441909-2be6-4dfe-aaa5-c7ee59edbc4c/view/> .
@prefix mv3ef7da72: <https://example.org/archimate/2d441909-2be6-4dfe-aaa5-c7ee59edbc4c/view/4b7e0c12-9d3a-4f61-8e2b-1c5d7a9e3f40#> .
@base <https://example.org/archimate/2d441909-2be6-4dfe-aaa5-c7ee59edbc4c/> .

m:model a arch:Model .

me:6ad3ed74-f0b2-41aa-9e0c-adafbf5320d4 a am4:ApplicationComponent ;
    skos:prefLabel "Billing"@en ;
    arch:inModel m:model .

me:0d8f2c64-7b1e-4a93-b5d0-3e9c1a7f6b28 a am4:ApplicationComponent ;
    skos:prefLabel "Payments"@en ;
    arch:inModel m:model .

mv:4b7e0c12-9d3a-4f61-8e2b-1c5d7a9e3f40 a arch:View , arch:Diagram ;
    skos:prefLabel "Billing overview"@en ;
    arch:inModel m:model .

mv3ef7da72:node-e1f2a3b4-5c6d-4e7f-8a9b-0c1d2e3f4a5b a arch-vis:ArchNode ;
    arch-vis:view mv:4b7e0c12-9d3a-4f61-8e2b-1c5d7a9e3f40 ;
    arch-vis:archElement me:6ad3ed74-f0b2-41aa-9e0c-adafbf5320d4 ;
    arch-vis:style mv3ef7da72:node-e1f2a3b4-5c6d-4e7f-8a9b-0c1d2e3f4a5b-style .

mv3ef7da72:node-e1f2a3b4-5c6d-4e7f-8a9b-0c1d2e3f4a5b-style a arch-vis:Style ;
    arch-vis:fillColor "#ffe8cc" .

mv3ef7da72:node-5a7c9e1b-3d2f-4b8a-a6c4-8e0f2b4d6a19 a arch-vis:ArchNode ;
    arch-vis:view mv:4b7e0c12-9d3a-4f61-8e2b-1c5d7a9e3f40 ;
    arch-vis:archElement me:0d8f2c64-7b1e-4a93-b5d0-3e9c1a7f6b28 .

mv3ef7da72:link-9c3e5a71-2b4d-4f60-9a8b-7c6d5e4f3a21 a arch-vis:Link ;
    arch-vis:view mv:4b7e0c12-9d3a-4f61-8e2b-1c5d7a9e3f40 ;
    arch-vis:source mv3ef7da72:node-5a7c9e1b-3d2f-4b8a-a6c4-8e0f2b4d6a19 ;
    arch-vis:target mv3ef7da72:node-e1f2a3b4-5c6d-4e7f-8a9b-0c1d2e3f4a5b ;
    arch-vis:points mv3ef7da72:link-9c3e5a71-2b4d-4f60-9a8b-7c6d5e4f3a21-points-0 .

mv3ef7da72:link-9c3e5a71-2b4d-4f60-9a8b-7c6d5e4f3a21-points-0
    rdf:first mv3ef7da72:link-9c3e5a71-2b4d-4f60-9a8b-7c6d5e4f3a21-point-0 ;
    rdf:rest rdf:nil .

mv3ef7da72:link-9c3e5a71-2b4d-4f60-9a8b-7c6d5e4f3a21-point-0 a arch-vis:Point ;
    arch-vis:point-x "230"^^xsd:double ;
    arch-vis:point-y "227"^^xsd:double .
```

The node's full IRI is
`https://example.org/archimate/2d441909-2be6-4dfe-aaa5-c7ee59edbc4c/view/4b7e0c12-9d3a-4f61-8e2b-1c5d7a9e3f40#node-e1f2a3b4-5c6d-4e7f-8a9b-0c1d2e3f4a5b`.
The prefixed names are what a writer that encodes as [Turtle](#turtle) describes produces. N3.js on its own writes
the elements as `<element/…>` and every shape in full.

A model la-gram made before DD-41 keeps its names, such as `m:element-6ad3ed74-…`, `m:node-e1f2a3b4-…` and
`m:link-9c3e5a71-…-points-0`. A resource or shape added to it later gets the layout above.

From an ArchiMate Exchange file, converted or imported into la-gram, the source's own ids are used: element
`me:id-1a2b3c`, and in view `id-v77` the node `{ns}view/id-v77#node-id-n42` and the link `{ns}view/id-v77#link-id-c9`.

From a BPMN collaboration diagram whose view no index names, a shape is named in the process that is its view, as
ArchiSurance's message flow `{ns}element/Process_issue-new-policy#link-Message_Policy_di`. A process diagram's
shapes are named in `{ns}view/{diagramId}`.

From Structurizr, element `1` drawn in two views gets one node in each, named after the element. Converted with
`--model-id bigbank` and saved from la-gram, in part:

```turtle
@prefix arch: <https://meta.linked.archi/core#>.
@prefix arch-vis: <https://meta.linked.archi/core-vis#>.
@prefix me: <https://example.org/c4/bigbank/element/>.
@prefix mv: <https://example.org/c4/bigbank/view/>.
@prefix mve7282c35: <https://example.org/c4/bigbank/view/Containers#>.
@prefix mv00494f1d: <https://example.org/c4/bigbank/view/SystemContext#>.

mv00494f1d:node-1 a arch-vis:ArchNode;
    arch-vis:archElement me:1;
    arch-vis:view mv:SystemContext.
mve7282c35:node-1 a arch-vis:ArchNode;
    arch-vis:archElement me:1;
    arch-vis:view mv:Containers.
```

That is `https://example.org/c4/bigbank/view/SystemContext#node-1` and
`https://example.org/c4/bigbank/view/Containers#node-1`.

## Conformance check

`la-gram-git check`, or a SHACL shape, reports:

- a resource in `{ns}` whose local part is not `model`, `graph/…`, `{kind}/{id}` with a kind from the table, or a
  shape or part under one of these;
- a shape whose IRI is not `{view}#node-{id}` or `{view}#link-{id}` for the view its `arch-vis:view` names;
- an IRI with more than one `#`;
- a part whose IRI is not under its owner: `{shape}-…` for a shape's, `{owner}/…` for any other;
- a name minted before
  [DD-41](design-decisions.md#dd-41-one-iri-layout-for-every-tool-resources-by-kind-shapes-in-their-view),
  `{ns}{kind}-{id}`, a part joined to its owner the other way, such as la-gram's `{ns}node-{uuid}-style`, a
  converter's `{ns}view/{v}/node/{id}`, or the derivation rules' `{ns}derivation-{sha1}`, reported as **legacy**,
  not as an error;
- an identifier holding a character a path segment cannot, such as a space;
- a model without `vann:preferredNamespaceUri`;
- a model namespace that is not an `https:` or `http:` IRI ending in `/`, or that holds a `#` or a `?`.
