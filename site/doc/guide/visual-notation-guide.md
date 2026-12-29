---
title: "Visual Notation Guide — Shapes, Colours, Icons, and Palette Generation in RDF"
description: "How visual notation is modelled in Linked.Archi — element shapes, colours, icons, notation sets, and stakeholder-aware palette generation for architecture modelling tools, all defined as linked data."
date: 2025-05-07
date_modified: 2026-12-19
tags: [visual-notation, modeling-tools, palette, icons, shapes]
mainEntity: "https://meta.linked.archi/core-vis#"
about:
  - "https://meta.linked.archi/core-vis#"
  - "https://meta.linked.archi/core-vis#NotationSet"
  - "https://meta.linked.archi/core-vis#VisualNotation"
  - "https://meta.linked.archi/core-vis#StyleSet"
  - "https://meta.linked.archi/core-vis#Overlay"
  - "https://meta.linked.archi/core-notation#"
  - "https://meta.linked.archi/core#"
---
# Visual Notation and Palette Generation Guide

A modelling tool needs to know how to draw each element — what shape, what colour, what icon, and which palette group it belongs to. Hardcoding that per tool doesn't scale across notations. Linked.Archi instead defines visual notation as data in the graph, so any tool can generate a palette by querying it.

This guide explains how that works — from type-level shape/colour/icon defaults to context-aware palettes that render differently for executives, developers, and auditors from the same model.

---

## Overview

Linked.Archi separates visual notation into three layers:

| Layer | Purpose | Where it lives |
|-------|---------|----------------|
| **VisualNotation + defaultStyle** | Type-level construction recipe | `*-notation.ttl` (per modelling language) |
| **prefVisNotation / altVisNotation** | Type-level rendered images | On element classes or VisualNotation instances |
| **Style** (instance-level) | Per-diagram-element overrides | Model data (user's architecture model) |

This separation means:
- A palette generator reads the **VisualNotation** layer to know how to render each concept
- A documentation tool reads **prefVisNotation** to get a quick icon without rendering
- A user can override any default via the instance-level **Style** on their diagram

---

## The Full Flow: PresentationContext → Palette

```mermaid
flowchart TD
    User["User selects audience<br/>(role/preference)"]
    PC["<b>PresentationContext</b><br/>e.g., Executive, Architect, Developer<br/><i>SKOS concept in scheme</i>"]
    NS["<b>NotationSet</b><br/>e.g., ArchiMate 4.0 Standard Notation<br/><i>arch-vis:NotationSet</i>"]
    VN["<b>VisualNotation</b> (per concept)<br/>e.g., :BusinessActorNotation<br/><i>arch-vis:VisualNotation</i>"]
    VNdetail["notationFor → am4:BusinessActor<br/>defaultStyle → Style<br/>prefVisNotation → .../business-actor.svg"]
    Style["<b>Style</b> (construction recipe)<br/>shapeType: RoundedRectangle<br/>fillColor: #FFFFB5<br/>lineColor: #000000<br/>iconSymbol: .../person.svg<br/>iconPlacement: TopRight<br/>defaultWidth: 120 · defaultHeight: 55"]

    User --> PC
    PC -->|"arch:usesNotationSet"| NS
    NS -->|"?vn arch-vis:inNotationSet this-set"| VN
    VN --- VNdetail
    VN -->|"arch-vis:defaultStyle"| Style
```

### Default and Alternative Notation Sets

A metamodel manifest names exactly one notation set with `arch:notationSet`: the default. RDF
statements have no order, so a manifest with two `arch:notationSet` values gives a tool no way to
tell which one is the default. Alternative sets are wired through presentation contexts instead.
The manifest names a presentation-context scheme with `arch:presentationContextScheme`, and each
context in that scheme picks a set with `arch:usesNotationSet`.

The Basic asset set shows the pattern. Its manifest,
[`https://meta.linked.archi/basic/metamodel#Basic`](https://meta.linked.archi/basic/metamodel),
names the rectangle set,
[`https://meta.linked.archi/basic/notation#BasicRectangleNotation`](https://meta.linked.archi/basic/notation),
as the default. Its two presentation contexts each pick one set: the Modeller context
(`https://meta.linked.archi/basic/presentation-contexts#ModellerContext`) the rectangle set, and the
Workshop participant context (`https://meta.linked.archi/basic/presentation-contexts#WorkshopContext`)
the bubble set,
[`https://meta.linked.archi/basic/notation-bubble#BasicBubbleNotation`](https://meta.linked.archi/basic/notation-bubble).

```turtle
@prefix arch:           <https://meta.linked.archi/core#> .
@prefix basicmm:        <https://meta.linked.archi/basic/metamodel#> .
@prefix basicpc:        <https://meta.linked.archi/basic/presentation-contexts#> .
@prefix basicnot:       <https://meta.linked.archi/basic/notation#> .
@prefix basicnotbubble: <https://meta.linked.archi/basic/notation-bubble#> .

## In basic-metamodel.ttl — one arch:notationSet, the default
basicmm:Basic
    a                              arch:Metamodel ;
    arch:modelConcepts             <https://meta.linked.archi/basic> ;
    arch:notationSet               basicnot:BasicRectangleNotation ;
    arch:presentationContextScheme <https://meta.linked.archi/basic/presentation-contexts#> ;
.

## In basic-presentation-contexts.ttl — each audience picks a set
basicpc:ModellerContext
    arch:usesNotationSet basicnot:BasicRectangleNotation .

basicpc:WorkshopContext
    arch:usesNotationSet basicnotbubble:BasicBubbleNotation .
```

A tool that loads the manifest follows `arch:notationSet` to the default set and
`arch:presentationContextScheme` to the contexts. It also has to load every set that a context
names with `arch:usesNotationSet`, because the manifest does not name the alternatives.

### Fallback Logic

For a class C, the active set A is the set that the active presentation context names with
`arch:usesNotationSet`, or else the metamodel's `arch:notationSet`. The fallback layers F are the
default sets (`arch:notationSet`) of all loaded metamodels except A itself, in load order. F
includes the default set of A's own metamodel when a presentation context picked an alternative
set. That is why EDGY's Overview map reader context still shows Metrics and Tagging in the default
set's look: the context picks the v1 set
(`https://meta.linked.archi/edgy/notation-v1#EDGYStandardNotation`), which has no descriptor for
them, and step 2 finds them in the EDGY default set
(`https://meta.linked.archi/edgy/notation#EDGYStandardNotation`).

A renderer resolves C's notation in this order:

1. A descriptor in A for C.
2. A descriptor for C in F, the first match in load order.
3. C's own `arch:prefVisNotation`.
4. A descriptor for the nearest superclass of C that has one in A or F. The walk goes breadth-first
   over `rdfs:subClassOf`: by distance first, and superclasses at the same distance in IRI order. It
   stops at `arch:Element` and `arch:QualifiedRelationship`. For each superclass, A is checked
   first, then F in load order.
5. Built-in defaults. Elements: a rectangle with a white fill and a black line. Relationships: a
   solid black line.

Anything published for the class itself beats anything inherited; among inherited descriptors the
nearest ancestor wins; the active set only breaks ties.

The last layer of F is the core notation,
[`https://meta.linked.archi/core-notation#CoreNotation`](https://meta.linked.archi/core-notation), which
no manifest names: a tool loads it with the core and consults it after every loaded metamodel's default
set. It describes the core's own relationship types, which relate concepts that no loaded language
relates ([DD-40](design-decisions.md#dd-40-the-core-has-four-relationship-types-for-elements-no-language-relates)).
`arch:Association` is a solid line with nothing at either end. `arch:HasPart` and `arch:Refines` are
solid lines with an open arrowhead at the target, and nesting may draw either instead: the part inside
the whole, and the refining concept inside the refined one — a view nested in the box of the element it
details. `arch:DependsOn` is a dashed line with an open arrowhead at the concept depended on, and nesting
does not draw it. A language that publishes a descriptor for a core class is found first
([DD-42](design-decisions.md#dd-42-the-cores-relationship-types-have-a-notation-consulted-after-every-languages)).

With the Basic Workshop participant context active, Basic's own element classes, and any element
class that nothing nearer describes, are drawn as bubbles. An ArchiMate relationship keeps its own
line and end decorations (step 2). An extension subclass of
`https://meta.linked.archi/archimate4/onto#BusinessActor` with nothing of its own is drawn as a
Business Actor, because that descriptor is one step up (step 4), while Basic's `arch:Element`
descriptor is at least two. Subclasses therefore inherit their parent's appearance, as
[AM-DD-2](archimate/design-decisions.md#am-dd-2-specialization-via-rdfssubclassof-no-dedicated-profile-mechanism)
expects.

### A notation based on another

A descriptor of its own replaces its parent's. To change one thing — show a specialization's
stereotype, give it a glyph of its own — a descriptor says only that, and names the descriptor it
takes the rest from with `arch-vis:basedOn` (core-vis 0.12,
[DD-49](design-decisions.md#dd-49-a-notation-may-be-based-on-another-a-specializations-says-only-what-differs)).
A microservice, a kind of ArchiMate 4 application component, drawn as one with «Microservice» above
its name:

```turtle
@prefix arch-vis:      <https://meta.linked.archi/core-vis#> .
@prefix archimate4not: <https://meta.linked.archi/archimate4/notation#> .
@prefix ex:            <https://example.org/notation/> .

ex:MicroserviceNotation
    a                        arch-vis:VisualNotation ;
    arch-vis:notationFor     ex:Microservice ;      # rdfs:subClassOf am4:ApplicationComponent
    arch-vis:inNotationSet   ex:Notation ;
    arch-vis:basedOn         archimate4not:ApplicationComponentNotation ;
    arch-vis:labelExpression [
        a                   arch-vis:LabelExpression ;
        arch-vis:expression "«{type}»\n{name}"
    ] .
```

Whichever step above finds a descriptor, a renderer then walks what it is based on: from each
descriptor to the one it names, or, where the notation set the context is drawn with has another
descriptor of that one's concept, to that one instead — never to the descriptor it walks from, and
never to one it has walked already. The first descriptor on the walk that says a value gives it:

- **The default style**, value by value: shape, colours, glyph, size and the rest, each from the first
  default style on the walk that sets it.
- **Label expressions**: each descriptor's for the context shown, then for every context, before the
  next descriptor's.
- **Everything else** — alternative styles, pictures (`arch:prefVisNotation`, `arch:altVisNotation`), a
  relationship's line style, decorations and label anchor, nested ends: each property from the first
  descriptor that has any value for it.

A descriptor's concept, its notation sets, and its own names and notes are its own. A picture comes
from the descriptor based on like the rest, so a descriptor whose look differs gives a picture of its
own.

The walk goes through the context's set because a set gives a type one look per audience. A
specialization based on the standard set's application component, drawn where a context picks a set
whose application component is grey, is grey there too, with its stereotype. Such a set's descriptor
may itself be based on the standard one and say only what differs; the walk then reaches the standard
one through it. A descriptor based on another may be based on in turn, as a specialization may be of
a specialization. `core-vis-shapes` refuses a descriptor based on itself, directly or through others
(`:NotationBasedOnShape`).

The Cloud Platform example metamodel's notation is written this way. In its default set,
[`https://meta.linked.archi/examples/cloudplatform/notation#`](https://meta.linked.archi/examples/cloudplatform/notation),
each element type's descriptor is based on its ArchiMate 4.0 parent type's; its set for the board,
[`https://meta.linked.archi/examples/cloudplatform/notation-board#`](https://meta.linked.archi/examples/cloudplatform/notation-board),
greys application components, and the Cloud Platform kinds of them with them.

---

## Key Vocabulary

### In `core-onto.ttl` (arch: namespace)

| Property | Domain | Range | Purpose |
|----------|--------|-------|---------|
| [`arch:notationSet`](https://meta.linked.archi/core#notationSet){:target="_blank"} | [`arch:Metamodel`](https://meta.linked.archi/core#Metamodel){:target="_blank"} | [`arch-vis:NotationSet`](https://meta.linked.archi/core-vis#NotationSet){:target="_blank"} | Default notation set for the metamodel |
| [`arch:usesNotationSet`](https://meta.linked.archi/core#usesNotationSet){:target="_blank"} | `skos:Concept` | [`arch-vis:NotationSet`](https://meta.linked.archi/core-vis#NotationSet){:target="_blank"} | Context-specific notation set selection |
| [`arch:prefVisNotation`](https://meta.linked.archi/core#prefVisNotation){:target="_blank"} | `skos:Concept` | `schema:ImageObject` | Rendered composite image (for docs) |
| [`arch:altVisNotation`](https://meta.linked.archi/core#altVisNotation){:target="_blank"} | `skos:Concept` | `schema:ImageObject` | Alternative rendered images |
| [`arch:presentationContextScheme`](https://meta.linked.archi/core#presentationContextScheme){:target="_blank"} | [`arch:Metamodel`](https://meta.linked.archi/core#Metamodel){:target="_blank"} | `skos:ConceptScheme` | Links to the context scheme |

### In `core-vis-onto.ttl` (arch-vis: namespace)

| Class/Property | Type | Purpose |
|----------------|------|---------|
| [`arch-vis:NotationSet`](https://meta.linked.archi/core-vis#NotationSet){:target="_blank"} | Class | Named collection of visual notation descriptors |
| [`arch-vis:VisualNotation`](https://meta.linked.archi/core-vis#VisualNotation){:target="_blank"} | Class | Descriptor for one ModelConcept's appearance |
| [`arch-vis:Style`](https://meta.linked.archi/core-vis#Style){:target="_blank"} | Class | Visual style (extended with shape/icon/mode properties) |
| [`arch-vis:RenderingMode`](https://meta.linked.archi/core-vis#RenderingMode){:target="_blank"} | Class | How shape and icon are composed (ShapeWithBadge, IconCentric, ShapeOnly) |
| [`arch-vis:notationFor`](https://meta.linked.archi/core-vis#notationFor){:target="_blank"} | Property | Links VisualNotation → ModelConcept |
| [`arch-vis:inNotationSet`](https://meta.linked.archi/core-vis#inNotationSet){:target="_blank"} | Property | Links VisualNotation → NotationSet |
| [`arch-vis:defaultStyle`](https://meta.linked.archi/core-vis#defaultStyle){:target="_blank"} | Property | Links VisualNotation → Style (the recipe) |
| [`arch-vis:shapeType`](https://meta.linked.archi/core-vis#shapeType){:target="_blank"} | Property | Geometric shape (on Style) |
| [`arch-vis:iconSymbol`](https://meta.linked.archi/core-vis#iconSymbol){:target="_blank"} | Property | Icon URI (on Style) |
| [`arch-vis:iconPlacement`](https://meta.linked.archi/core-vis#iconPlacement){:target="_blank"} | Property | Icon position (on Style) |
| [`arch-vis:renderingMode`](https://meta.linked.archi/core-vis#renderingMode){:target="_blank"} | Property | How to compose shape + icon (on Style) |
| [`arch-vis:borderStyle`](https://meta.linked.archi/core-vis#borderStyle){:target="_blank"} | Property | Line style of the shape's outline (on Style); solid when absent |
| [`arch-vis:fontColor`](https://meta.linked.archi/core-vis#fontColor){:target="_blank"} | Property | Colour of the label (on Style); the line colour when absent |
| [`arch-vis:lineStyle`](https://meta.linked.archi/core-vis#lineStyle){:target="_blank"} | Property | Line rendering for relationships |
| [`arch-vis:sourceDecor`](https://meta.linked.archi/core-vis#sourceDecor){:target="_blank"} | Property | Source endpoint decoration |
| [`arch-vis:targetDecor`](https://meta.linked.archi/core-vis#targetDecor){:target="_blank"} | Property | Target endpoint decoration |
| [`arch-vis:labelAnchor`](https://meta.linked.archi/core-vis#labelAnchor){:target="_blank"} | Property | Where along a line its text sits: `AnchorSource`, `AnchorMiddle` (when absent), `AnchorTarget` |
| [`arch-vis:image`](https://meta.linked.archi/core-vis#image){:target="_blank"} | Property | A picture drawn inside a node (on Style): an http(s) URL or a `data:` URI. A picture drawn *as* the figure is the node's own [`arch-vis:iconSymbol`](https://meta.linked.archi/core-vis#iconSymbol){:target="_blank"} with `arch-vis:renderingMode arch-vis:IconCentric` — or, with no `iconSymbol` of its own, its element's picture for the context (core's [`arch:prefVisNotation`](https://meta.linked.archi/core#prefVisNotation){:target="_blank"}, [`arch:altVisNotation`](https://meta.linked.archi/core#altVisNotation){:target="_blank"}); drawn as a box with no picture or icon of its own, the node shows its element's picture inside. A style may be for one presentation context (core's [`arch:inPresentationContext`](https://meta.linked.archi/core#inPresentationContext){:target="_blank"}) |
| [`arch-vis:useElementPicture`](https://meta.linked.archi/core-vis#useElementPicture){:target="_blank"} | Property | On a node's own style, `true`: its icon is its element's picture for the context — its badge in `ShapeWithBadge`, its figure in `IconCentric` — in place of the notation's glyph, followed as the picture changes (core-vis 0.8) |
| [`arch-vis:labelExpression`](https://meta.linked.archi/core-vis#labelExpression){:target="_blank"} | Property | What a label says (an [`arch-vis:LabelExpression`](https://meta.linked.archi/core-vis#LabelExpression){:target="_blank"}, its text in [`arch-vis:expression`](https://meta.linked.archi/core-vis#expression){:target="_blank"}): on a diagram element's style, a concept's notation or a presentation context, for one context ([`arch:inPresentationContext`](https://meta.linked.archi/core#inPresentationContext){:target="_blank"}) or all — see [Names, Labels and Pictures per Presentation Context](names-and-labels-per-audience.md) |
| [`arch-vis:imagePosition`](https://meta.linked.archi/core-vis#imagePosition){:target="_blank"} | Property | Where the picture is drawn: an `IconPlacement` — a corner, the middle of a side, `Center`, or `Fill`; top left when absent |
| [`arch-vis:StyleSet`](https://meta.linked.archi/core-vis#StyleSet){:target="_blank"} | Class | A named set of styles to share, such as a team's standard looks (core-vis 0.11) |
| [`arch-vis:inStyleSet`](https://meta.linked.archi/core-vis#inStyleSet){:target="_blank"} | Property | Links a named Style → the StyleSet it is in; the style is named (`skos:prefLabel`), for every context, and based on nothing |
| [`arch-vis:usesStyleSet`](https://meta.linked.archi/core-vis#usesStyleSet){:target="_blank"} | Property | Links a Model → the StyleSets its diagrams take styles from, kept in it or published apart |
| [`arch-vis:basedOn`](https://meta.linked.archi/core-vis#basedOn){:target="_blank"} | Property | Links a diagram element's Style → the Style it takes its values from where it sets none: a set's style, or its element's look for every context. Links a VisualNotation → the VisualNotation it takes what it does not say from, such as its parent type's (core-vis 0.12) |
| [`arch-vis:conceptStyle`](https://meta.linked.archi/core-vis#conceptStyle){:target="_blank"} | Property | Links a model concept → its own look: one for every context, kept for its diagram elements to take, and one per context ([`arch:inPresentationContext`](https://meta.linked.archi/core#inPresentationContext){:target="_blank"}), drawn wherever it is shown in that context |
| [`arch-vis:Overlay`](https://meta.linked.archi/core-vis#Overlay){:target="_blank"} | Class | A named set of what is drawn over a model's diagrams to present them, and may be left out: notes, shapes, groups, lines and highlights (core-vis 0.13) |
| [`arch-vis:inOverlay`](https://meta.linked.archi/core-vis#inOverlay){:target="_blank"} | Property | Links a note, a shape, a group, a line that draws no relationship, or a highlight's Style → the Overlay it is in; what says it is drawn only where the overlay is |
| [`arch-vis:styleFor`](https://meta.linked.archi/core-vis#styleFor){:target="_blank"} | Property | Links an overlay's Style → the diagram element it is laid over: a highlight. The diagram element says nothing |

### Enumerations

**ShapeType:** RoundedRectangle, Rectangle, Octagon, Ellipse, Circle, Hexagon, Diamond, Parallelogram —
the shapes every renderer draws. A notation declares any other shape it needs in its own namespace
(see *A notation's own shapes* below).

An `arch-vis:iconSymbol` glyph is drawn over the shape as it is. Its lines are opaque and the parts
that show the element's fill are transparent, so one glyph serves every fill colour and every notation
set. The ArchiMate glyphs (`…/icons/glyphs/`) follow the badges in the published pictures, where those
parts are painted in the element colour; where such a part covers a line drawn before it, the glyph
masks that line instead.

### A notation's own shapes

A shape that only one notation draws — ArchiMate's wavy gap, EDGY's arrow, C4's person — is declared
in that notation's file, not in core-vis, as an `arch-vis:ShapeType` individual with:

- `arch-vis:fallbackShape` — the core shape a renderer draws when it cannot draw this one;
- its geometry as **path templates**, so any renderer can draw it from the data:
  `arch-vis:outlinePath` (filled, stroked, and what connectors meet), `arch-vis:detailPath` (inner
  lines: stroked, not filled, not outline), `arch-vis:contentBox` (where the badge and label go) and
  `arch-vis:labelBox` (where the label goes when that is elsewhere, such as a folder's tab), with
  `arch-vis:shapeVariables` naming values they share.

A template is SVG path data in absolute commands, in the shape's own coordinates — (0,0) at the top
left, (w,h) at the bottom right — where any number may be an `{expression}` over `w`, `h` and the
variables, with `+ - * /`, parentheses, `min()` and `max()`. A box is `"x y width height"`, each a
number or an expression.

```turtle
:Box3D
    a                       arch-vis:ShapeType ;
    skos:prefLabel          "3D Box"@en ;
    arch-vis:fallbackShape  arch-vis:Rectangle ;
    arch-vis:shapeVariables "d = min(h * 0.2, w * 0.2, 12)" ;
    arch-vis:outlinePath    "M0,{d} L{d},0 L{w},0 L{w},{h - d} L{w - d},{h} L0,{h} Z" ;
    arch-vis:detailPath     "M0,{d} L{w - d},{d} L{w - d},{h} M{w - d},{d} L{w},0" ;
    arch-vis:contentBox     "0 {d} {w - d} {h - d}" .
```

Expressions keep fixed details fixed where a picture has them (a band at most 14 deep, a 3D depth at
most 12) and proportional elsewhere, which a stretched picture cannot. The notations that declare
shapes this way:

| Notation | Shapes |
|---|---|
| ArchiMate 4.0 and 3.2 | BandedRectangle, TabbedRectangle, Box3D, WavyRectangle, Cloud, Folder; 3.2 also DoubleBandedRectangle, WavyBandedRectangle |
| EDGY | RightArrow, Pill |
| C4 | Person, MobileDevice, WebBrowser, Cylinder |

A shape another notation also needs can move to core-vis then; until a second notation needs it, it
belongs to the one that does
([DD-32](design-decisions.md#dd-32-a-notation-declares-its-own-shapes-a-fallback-and-path-templates)).

### Names, labels, pictures and looks per audience

A presentation context changes more than the notation set. What an element is called for an audience is a SKOS-XL
name (`skosxl:altLabel` with core's `arch:inPresentationContext`), and its picture for an audience a
`schema:ImageObject` given as `arch:altVisNotation`; what its label says on a diagram is an
`arch-vis:LabelExpression` — text with `{…}` placeholders for its name, its type and its properties — given on a
diagram element's own style, a concept's notation, or the presentation context itself, for one context or for all;
and a diagram element may look its own way for an audience, with a style for that context drawn over its style for
every context (`arch-vis:style` is no longer single-valued). A diagram element shows its element's picture for the
context: as the figure where it is drawn as its icon (`IconCentric`), inside the box where it is drawn as one, and in
the badge where its style says `arch-vis:useElementPicture`. All of it follows the context the reader picks, whether or not it picks
another notation set.
[Names, Labels and Pictures per Presentation Context](names-and-labels-per-audience.md) covers every case: the
placeholders, where an expression is said, pictures, styles per context, which one applies, and how they are
validated.

### Shared looks, and an element's own look

A notation gives every element of a class one look. Two more are kept in the model (core-vis 0.11):

- **Shared styles.** An `arch-vis:StyleSet` is a named set of styles, such as a team's standard looks ("To retire",
  "Strategic"). Each is an `arch-vis:Style` that is `arch-vis:inStyleSet` it and has a `skos:prefLabel`. A model
  names the sets its diagrams use with `arch-vis:usesStyleSet`; a set is kept in the model, or in a document of its
  own that several models read. A style may look otherwise to one audience: its look for that presentation context is
  another style of the set, for the context and `arch-vis:basedOn` it. A diagram element's style takes a named style
  with `arch-vis:basedOn`: it is drawn with the named style's values — its look for the context shown, then for every
  context — wherever it sets none of its own, and follows it as it changes.
- **An element's own look.** `arch-vis:conceptStyle` gives one element, relationship or view a look of its own, one
  for every context and one for each, as its names and pictures are given. It is kept for its diagram elements to
  take, as a shared style is (`arch-vis:basedOn` its look for every context), so a system keeps a look of its own and
  is still drawn as its type until a diagram element is given it.

Value by value, a diagram element drawn for a context takes its own style for the context, then the style that one
is based on (its look for the context, then for every context); its own style for every context, then the style that
one is based on, the same way; then the notation. A kind of element with a look of its own is still a subclass
(below); one element with a look of its own is its `arch-vis:conceptStyle`
([DD-47](design-decisions.md#dd-47-shared-looks-are-named-styles-a-diagram-elements-style-is-based-on-a-concept-keeps-a-look-of-its-own)).

### Overlays: what is drawn over a diagram to present it

A diagram is presented with remarks on it: a post-it by a system, a note that points at a relationship, a
highlighter over what the meeting is about, one line drawn heavier. They are for the occasion, and the diagram is
wanted without them afterwards. An `arch-vis:Overlay` (core-vis 0.13) is a named set of such remarks, kept in the
model:

- **Notes, shapes, groups and lines.** A note (`arch-vis:LabelNode`), a plain shape or a group
  (`arch-vis:ContainerNode`) and a line that draws no relationship (`arch-vis:Link`) are written as they are in a
  diagram, placed on their view, and say `arch-vis:inOverlay`. Nothing that draws an element or a relationship, or
  opens a view, may say it.
- **Highlights.** An `arch-vis:Style` that says `arch-vis:inOverlay` and names the diagram element it is laid over
  with `arch-vis:styleFor`. It is not one of that diagram element's `arch-vis:style` values, so the diagram's own
  statements are the same with the overlay and without it. It may be based on one of the team's shared styles
  (`arch-vis:basedOn`).

```turtle
ex:board a arch-vis:Overlay ; skos:prefLabel "Board, January"@en .

ex:post-it a arch-vis:LabelNode ;                 # a post-it on the Landscape view
    arch-vis:view      ex:landscape ;
    arch-vis:inOverlay ex:board ;
    skos:prefLabel     "Decision needed by March"@en ;
    arch-vis:style     ex:post-it-style .         # its own colour, as any note's
ex:post-it-style a arch-vis:Style ; arch-vis:fillColor "#fff59d" .

ex:post-it-line a arch-vis:Link ;                 # its line to Billing's box
    arch-vis:view      ex:landscape ;
    arch-vis:inOverlay ex:board ;
    arch-vis:source    ex:post-it ;
    arch-vis:target    ex:billing-node .

ex:serving-line-highlight a arch-vis:Style ;      # a relationship's line, heavier and red
    arch-vis:inOverlay ex:board ;
    arch-vis:styleFor  ex:serving-line ;
    arch-vis:lineColor "#d0021b" ;
    arch-vis:lineWidth 3 .
```

**Overlays are optional.** A model need have none, and no shape asks for one. A note, a group or a line that is part
of a diagram, such as its legend or its title, is written as before and names no overlay: an overlay is for what
should be possible to leave out. A tool need not offer overlays either. One that knows none reads a model that has
them, as the next paragraph says.

**What a reader does.** Whether an overlay is drawn is the reader's choice, and is not in the data: a modelling tool
offers a switch, an export or a page that shows the diagram says which overlays it wants. Where an overlay is drawn:

- its nodes and lines are above all that is in no overlay, lines included, and its nodes are ordered among
  themselves by `arch-vis:zOrder`;
- each of its styles comes first for its diagram element, value by value, before the looks listed under
  [Shared looks](#shared-looks-and-an-elements-own-look); what the style does not say stays as the diagram element
  is otherwise drawn.

Where it is left out, the diagram is as if the overlay were not in the model. A reader that knows no overlays draws
an overlay's notes and lines as the diagram's own, and no highlight.

**What keeps the diagram whole either way.** A line with an end in an overlay is in that overlay. A node and the
node it is drawn inside are in the same overlay, or in none. An overlay's style is laid over one node or line, is
for every presentation context and is in no style set, and a diagram element has at most one in each overlay.
`core-vis-shapes` checks each; `examples/overlay-example.ttl` has the cases.

An overlay is not an audience. A presentation context changes how what is in the diagram is named and drawn, and an
overlay adds to it, so a view is shown to executives with a meeting's remarks and without them. A line that draws no
relationship may end on a relationship's line, in an overlay or not: a remark about a relationship points at its
line ([DD-52](design-decisions.md#dd-52-an-overlay-is-a-set-of-its-own-beside-the-presentation-context-a-highlight-is-a-style-that-names-what-it-is-laid-over)).

### One look per class; another look for another audience

A notation set gives a class one look. A kind of element that needs a look of its own is a
subclass with a descriptor of its own: C4 draws a database as a cylinder because `c4:Database`
is a subclass of `c4:Container` with its own descriptor, not because of a property value. That
descriptor may be based on its parent's and say only what differs (*A notation based on another*,
above). A different look for a different audience is a different notation set, which a presentation
context picks with `arch:usesNotationSet` (see *Default and Alternative Notation Sets*). Classes
for kinds, sets for perspectives: there is one way to say each
([DD-31](design-decisions.md#dd-31-a-look-per-kind-is-a-class-a-look-per-audience-is-a-notation-set)).

**IconPlacement:** TopRight, TopLeft, TopCenter, Center, BottomCenter

**RenderingMode:** ShapeWithBadge, IconCentric, ShapeOnly

**LineStyle:** SolidLine, DashedLine, DottedLine

**Decoration:**

| Decoration | Drawn as | ArchiMate uses it for |
|------------|----------|-----------------------|
| [`NoDecoration`](https://meta.linked.archi/core-vis#NoDecoration){:target="_blank"} | nothing | association; access with no access type |
| [`OpenArrowhead`](https://meta.linked.archi/core-vis#OpenArrowhead){:target="_blank"} | two strokes, open | serving, influence; access — at the source for read access, the target for write access, both for read-write access |
| [`ClosedArrowhead`](https://meta.linked.archi/core-vis#ClosedArrowhead){:target="_blank"} | a filled triangle | triggering, flow; assignment at the target |
| [`HollowArrowhead`](https://meta.linked.archi/core-vis#HollowArrowhead){:target="_blank"} | a white triangle, outlined | realization, specialization |
| [`HollowDiamond`](https://meta.linked.archi/core-vis#HollowDiamond){:target="_blank"} | a white diamond, outlined | aggregation, at the source (the whole) |
| [`FilledDiamond`](https://meta.linked.archi/core-vis#FilledDiamond){:target="_blank"} | a filled diamond | composition, at the source (the whole) |
| [`HalfArrowhead`](https://meta.linked.archi/core-vis#HalfArrowhead){:target="_blank"} | one stroke, on one side | directed association, at the target |
| [`CircleDot`](https://meta.linked.archi/core-vis#CircleDot){:target="_blank"} | a filled dot | assignment, at the source |

Each decoration except `NoDecoration` names its marker symbol with `arch-vis:decorSymbol`
(`https://meta.linked.archi/core-vis/markers/…svg`). A renderer draws the decoration from that
symbol: it points in the +x direction, towards the endpoint it decorates; the connector meets it
at the middle of the right edge of its viewBox, so a renderer anchors that point on the endpoint
and orients the symbol along the connector, mirroring it at a source end; strokes and fills that
take the connector's colour are `currentColor`, and a hollow symbol's interior is white. The
published symbols use a 12 × 12 viewBox, drawn at that size.

---

## Rendering Modes

The `arch-vis:renderingMode` property tells a tool *how* to compose the shape and icon:

| Mode | Visual | Use Case |
|------|--------|----------|
| [`ShapeWithBadge`](https://meta.linked.archi/core-vis#ShapeWithBadge){:target="_blank"} | Coloured shape + small icon in corner + centred label | ArchiMate standard notation |
| [`IconCentric`](https://meta.linked.archi/core-vis#IconCentric){:target="_blank"} | Large icon centred + label below | AWS/Azure/GCP/K8s vendor icons |
| [`ShapeOnly`](https://meta.linked.archi/core-vis#ShapeOnly){:target="_blank"} | Coloured shape + centred label, no icon | Simplified/executive views |

### ShapeWithBadge (ArchiMate default)

```mermaid
block-beta
    columns 1
    block:shape1["ShapeWithBadge — ArchiMate default"]
        columns 1
        A["⚙ (top-right badge)&emsp;&emsp;&emsp;&emsp;&emsp;"]
        B["Business Actor (label centered)"]
        C["filled #FFFFB5"]
    end
```

> Coloured shape + small icon badge in corner + centred label.

### IconCentric (AWS/Azure/GCP)

```mermaid
block-beta
    columns 1
    block:shape2["IconCentric — AWS/Azure/GCP"]
        columns 1
        D["☁️ (large icon IS the element)"]
        E["Amazon EC2 (label below)"]
    end
```

> Large icon centred, label below. The icon IS the element.

### ShapeOnly (simplified)

```mermaid
block-beta
    columns 1
    block:shape3["ShapeOnly — simplified/executive"]
        columns 1
        F["Business Actor (label only)"]
        G["filled #FFFFB5, no icon"]
    end
```

> Coloured shape + centred label, no icon.

### Rendering Algorithm

A tool implementing element rendering MUST select the algorithm based on the `arch-vis:renderingMode` value on the Style. Here is the pseudocode for each mode:

Every mode draws the shape the same way:

```
function drawShape(shapeType, width, height, style):
    if shapeType is a core shape:                       // RoundedRectangle … Parallelogram
        outline = coreOutline(shapeType, width, height); details = none
        contentBox = labelBox = whole shape
    else:                                               // a shape the notation declares
        names = { w: width, h: height } + evaluate(shapeType.shapeVariables)
        outline = fill(shapeType.outlinePath, names)    // {expressions} parsed, never eval'd
        details = fill(shapeType.detailPath, names)
        contentBox = box(shapeType.contentBox, names) or whole shape
        labelBox = box(shapeType.labelBox, names) or contentBox
        on any template error: return drawShape(shapeType.fallbackShape, width, height, style)
    fill(outline, style.fillColor); stroke(outline, style.lineColor, dash(style.borderStyle))
    stroke(details, style.lineColor, dash(style.borderStyle))   // not filled, not docked against
    return { outline, contentBox, labelBox }            // connectors dock against the outline
```

**ShapeWithBadge** (default if `renderingMode` is absent):

```
function renderShapeWithBadge(element, style):
    shape = drawShape(style.shapeType, style.defaultWidth, style.defaultHeight, style)
    labelColour = style.fontColor or style.lineColor
    centerText(shape.labelBox, element.prefLabel, labelColour)

    if style.iconSymbol exists:
        icon = loadSVG(style.iconSymbol)        // drawn as published: transparent where the fill shows
        resizeIcon(icon, 16px or 24px)          // small badge size
        placeIcon(icon, shape.contentBox, style.iconPlacement)  // e.g., TopRight of the content box
```

**IconCentric:**

```
function renderIconCentric(element, style):
    if style.iconSymbol is missing:
        LOG WARNING "IconCentric requires iconSymbol"
        return renderShapeOnly(element, style)   // fallback

    icon = loadSVG(style.iconSymbol)
    resizeIcon(icon, style.defaultWidth, style.defaultHeight)  // full size
    drawCentered(icon)

    // optional: minimal container for selection/hover
    border = drawShape(Rectangle, style.defaultWidth + padding, style.defaultHeight + padding)
    stroke(border, style.lineColor)
    fill(border, style.fillColor or transparent)

    drawTextBelow(icon, element.prefLabel, style.fontColor or black)   // label BELOW, not inside
```

**ShapeOnly:**

```
function renderShapeOnly(element, style):
    shape = drawShape(style.shapeType, style.defaultWidth, style.defaultHeight, style)
    centerText(shape.labelBox, element.prefLabel, style.fontColor or style.lineColor)
    // NO icon rendering — ignore iconSymbol and iconPlacement entirely
```

### Fallback Rules

| Condition | Behaviour |
|-----------|----------|
| [`renderingMode`](https://meta.linked.archi/core-vis#renderingMode){:target="_blank"} absent on Style | Default to [`ShapeWithBadge`](https://meta.linked.archi/core-vis#ShapeWithBadge){:target="_blank"} |
| [`renderingMode`](https://meta.linked.archi/core-vis#renderingMode){:target="_blank"} is [`ShapeWithBadge`](https://meta.linked.archi/core-vis#ShapeWithBadge){:target="_blank"} but [`iconSymbol`](https://meta.linked.archi/core-vis#iconSymbol){:target="_blank"} absent | Render as [`ShapeOnly`](https://meta.linked.archi/core-vis#ShapeOnly){:target="_blank"} (graceful degradation) |
| [`renderingMode`](https://meta.linked.archi/core-vis#renderingMode){:target="_blank"} is [`IconCentric`](https://meta.linked.archi/core-vis#IconCentric){:target="_blank"} but [`iconSymbol`](https://meta.linked.archi/core-vis#iconSymbol){:target="_blank"} absent | Log warning, fall back to [`ShapeOnly`](https://meta.linked.archi/core-vis#ShapeOnly){:target="_blank"} |
| [`iconPlacement`](https://meta.linked.archi/core-vis#iconPlacement){:target="_blank"} absent but [`iconSymbol`](https://meta.linked.archi/core-vis#iconSymbol){:target="_blank"} present | Default to [`TopRight`](https://meta.linked.archi/core-vis#TopRight){:target="_blank"} |
| [`shapeType`](https://meta.linked.archi/core-vis#shapeType){:target="_blank"} is a notation's own shape whose templates cannot be read | Draw its [`arch-vis:fallbackShape`](https://meta.linked.archi/core-vis#fallbackShape){:target="_blank"} |
| [`shapeType`](https://meta.linked.archi/core-vis#shapeType){:target="_blank"} absent, or unknown with no fallback | Draw a [`Rectangle`](https://meta.linked.archi/core-vis#Rectangle){:target="_blank"} |
| [`fontColor`](https://meta.linked.archi/core-vis#fontColor){:target="_blank"} absent | Draw the label in the line colour (below an IconCentric icon, in black) |
| [`borderStyle`](https://meta.linked.archi/core-vis#borderStyle){:target="_blank"} absent | Solid outline |

### When to Use Each Mode

| Mode | Use When | Examples |
|------|----------|----------|
| [`ShapeWithBadge`](https://meta.linked.archi/core-vis#ShapeWithBadge){:target="_blank"} | The modelling language has a formal notation with coloured shapes and small classifier icons | ArchiMate, BPMN, UML |
| [`IconCentric`](https://meta.linked.archi/core-vis#IconCentric){:target="_blank"} | The visual identity comes from vendor/product icons that users recognize instantly | AWS Architecture Icons, Azure service icons, GCP icons, Kubernetes |
| [`ShapeOnly`](https://meta.linked.archi/core-vis#ShapeOnly){:target="_blank"} | Simplicity is preferred — executive presentations, monochrome printing, high-level overviews | Executive dashboards, printed reports, accessibility-focused views |

---

## Vendor Icon Sets (AWS, Azure, GCP)

To use vendor icons (AWS Architecture Icons, Azure service icons, etc.), create a notation set with `IconCentric` rendering mode:

```turtle
@prefix arch:     <https://meta.linked.archi/core#> .
@prefix arch-vis: <https://meta.linked.archi/core-vis#> .
@prefix am4:      <https://meta.linked.archi/archimate4/onto#> .
@prefix myonto:   <https://meta.linked.archi/mymodel/onto#> .
@prefix :         <https://meta.linked.archi/mymodel/notation-aws#> .

:AWSIconNotation
    a               arch-vis:NotationSet ;
    skos:prefLabel  "AWS Architecture Icons"@en ;
    skos:definition "Renders elements using official AWS Architecture Icon set."@en .

## EC2 Instance (extends am4:Node or a custom class)
:EC2Notation
    a                    arch-vis:VisualNotation ;
    arch-vis:notationFor myonto:EC2Instance ;
    arch-vis:inNotationSet :AWSIconNotation ;
    arch:prefVisNotation  <https://meta.linked.archi/aws/icons/ec2-composed.svg> ;
    arch-vis:defaultStyle [
        a                      arch-vis:Style ;
        arch-vis:renderingMode arch-vis:IconCentric ;
        arch-vis:iconSymbol    "https://d1.awsstatic.com/icons/Arch_Amazon-EC2_64.svg"^^xsd:anyURI ;
        arch-vis:iconPlacement arch-vis:Center ;
        arch-vis:fillColor     "#FFFFFF" ;
        arch-vis:lineColor     "#232F3E" ;
        arch-vis:defaultWidth  "64.0"^^xsd:double ;
        arch-vis:defaultHeight "64.0"^^xsd:double ;
    ] .

## S3 Bucket
:S3Notation
    a                    arch-vis:VisualNotation ;
    arch-vis:notationFor myonto:S3Bucket ;
    arch-vis:inNotationSet :AWSIconNotation ;
    arch-vis:defaultStyle [
        a                      arch-vis:Style ;
        arch-vis:renderingMode arch-vis:IconCentric ;
        arch-vis:iconSymbol    "https://d1.awsstatic.com/icons/Arch_Amazon-S3_64.svg"^^xsd:anyURI ;
        arch-vis:iconPlacement arch-vis:Center ;
        arch-vis:fillColor     "#FFFFFF" ;
        arch-vis:lineColor     "#3F8624" ;
        arch-vis:defaultWidth  "64.0"^^xsd:double ;
        arch-vis:defaultHeight "64.0"^^xsd:double ;
    ] .

## Lambda Function
:LambdaNotation
    a                    arch-vis:VisualNotation ;
    arch-vis:notationFor myonto:LambdaFunction ;
    arch-vis:inNotationSet :AWSIconNotation ;
    arch-vis:defaultStyle [
        a                      arch-vis:Style ;
        arch-vis:renderingMode arch-vis:IconCentric ;
        arch-vis:iconSymbol    "https://d1.awsstatic.com/icons/Arch_AWS-Lambda_64.svg"^^xsd:anyURI ;
        arch-vis:iconPlacement arch-vis:Center ;
        arch-vis:fillColor     "#FFFFFF" ;
        arch-vis:lineColor     "#D86613" ;
        arch-vis:defaultWidth  "64.0"^^xsd:double ;
        arch-vis:defaultHeight "64.0"^^xsd:double ;
    ] .
```

Then link it to a PresentationContext:

```turtle
## Developers see AWS icons, architects see ArchiMate notation
mypc:DeveloperContext
    arch:usesNotationSet <https://meta.linked.archi/mymodel/notation-aws#AWSIconNotation> .

mypc:ArchitectContext
    arch:usesNotationSet am4not:ArchiMate40StandardNotation .
```

**The same model, two views:** An architect sees rounded rectangles with ArchiMate icons. A developer sees AWS service icons. The underlying RDF data is identical — only the visual rendering changes based on the active PresentationContext.

---

## Example: ArchiMate 4.0

### Metamodel manifest links to the notation set

```turtle
## In archimate4-metamodel.ttl
:ArchiMate4
    arch:notationSet              am4not:ArchiMate40StandardNotation ;
    arch:presentationContextScheme am4pc:ArchiMatePresentationContexts ;
.
```

### PresentationContext links to the notation set

```turtle
## In archimate4-presentation-contexts.ttl
am4pc:ArchitectContext
    arch:usesNotationSet am4not:ArchiMate40StandardNotation .

am4pc:ExecutiveContext
    arch:usesNotationSet am4not:ArchiMate40StandardNotation .   # an organisation may link a simplified set here
```

### VisualNotation defines the appearance

```turtle
## In archimate4-notation.ttl
:BusinessActorNotation
    a                    arch-vis:VisualNotation ;
    arch-vis:notationFor am4:BusinessActor ;
    arch-vis:inNotationSet :ArchiMate40StandardNotation ;
    arch:prefVisNotation  <https://meta.linked.archi/archimate4/icons/business-actor.svg> ;
    arch-vis:defaultStyle [
        a                      arch-vis:Style ;
        arch-vis:shapeType     arch-vis:Rectangle ;
        arch-vis:fillColor     "#FFFFB5" ;
        arch-vis:lineColor     "#000000" ;
        arch-vis:renderingMode arch-vis:ShapeWithBadge ;
        arch-vis:iconSymbol    "https://meta.linked.archi/archimate4/icons/glyphs/actor.svg"^^xsd:anyURI ;
        arch-vis:iconPlacement arch-vis:TopRight ;
        arch-vis:defaultWidth  "120.0"^^xsd:double ;
        arch-vis:defaultHeight "55.0"^^xsd:double ;
    ] ;
.

## In archimate3.2-notation.ttl: a gap is drawn as a wavy box, a shape the ArchiMate
## notation declares itself (see "A notation's own shapes"), its glyph as its badge.
:GapNotation
    a                    arch-vis:VisualNotation ;
    arch-vis:notationFor am:Gap ;
    arch-vis:inNotationSet :ArchiMate32StandardNotation ;
    arch-vis:defaultStyle [
        a                      arch-vis:Style ;
        arch-vis:shapeType     :WavyRectangle ;
        arch-vis:fillColor     "#E0FFE0" ;
        arch-vis:renderingMode arch-vis:ShapeWithBadge ;
        arch-vis:iconSymbol    "https://meta.linked.archi/archimate3/icons/glyphs/gap.svg"^^xsd:anyURI ;
    ] ;
.
```

By default every ArchiMate element is drawn as a box with its glyph as its badge — square
for a structure element, rounded for behaviour and a work package, its corners cut for a motivation element
(meaning and value included) — and only the junctions, too small for a badge, without one. A business or data
object, a product, a contract, a representation and a deliverable are square boxes; a device, equipment, a
facility and a plateau flat ones; a gap (3.2) keeps its wavy box, with its glyph. A grouping is a dashed box with its folder glyph, its name at its top left
(`arch-vis:textAlignment arch-vis:AlignLeft`, `arch-vis:textPosition arch-vis:PositionTop`). The banded,
tabbed, wavy and 3D boxes, the cloud and the folder are declared as the `arch-vis:alternativeStyle` of the
types that may also be drawn so. An alternative says only what differs: its
shape type and rendering mode (an outline's style). A diagram element drawn as one says so on its own style,
with the alternative's `arch-vis:shapeType` and `arch-vis:renderingMode`:

```turtle
:BusinessObjectNotation
    arch-vis:alternativeStyle [
        a                      arch-vis:Style ;
        arch-vis:shapeType     :BandedRectangle ;
        arch-vis:renderingMode arch-vis:ShapeOnly ;
    ] .

## One business object, drawn as its banded box in a view:
ex:OrderNode arch-vis:style [
    a                      arch-vis:Style ;
    arch-vis:shapeType     <https://meta.linked.archi/archimate4/notation#BandedRectangle> ;
    arch-vis:renderingMode arch-vis:ShapeOnly ;
] .
```

### Relationship notation (on the relationship class)

```turtle
## In archimate4-notation.ttl
:ServingNotation
    a                    arch-vis:VisualNotation ;
    arch-vis:notationFor am4:Serving ;
    arch-vis:inNotationSet :ArchiMate40StandardNotation ;
    arch-vis:lineStyle    arch-vis:SolidLine ;
    arch-vis:sourceDecor  arch-vis:NoDecoration ;
    arch-vis:targetDecor  arch-vis:OpenArrowhead ;
.
```

Relationship notations carry no colour. Renderers draw relationships black, and relationship types
differ by line style and end decorations only. A notation may say where the name sits along the line
(`arch-vis:labelAnchor`: `AnchorSource`, `AnchorMiddle`, `AnchorTarget`); absent, at its middle.

---

## SPARQL: Palette Generation Query

```sparql
PREFIX arch:     <https://meta.linked.archi/core#>
PREFIX arch-vis: <https://meta.linked.archi/core-vis#>
PREFIX skos:     <http://www.w3.org/2004/02/skos/core#>
PREFIX am4not:   <https://meta.linked.archi/archimate4/notation#>

# Get all element notations for the standard notation set
SELECT ?concept ?label ?shape ?fill ?icon ?iconPos ?renderMode ?width ?height ?image
WHERE {
    ?vn a arch-vis:VisualNotation ;
        arch-vis:inNotationSet am4not:ArchiMate40StandardNotation ;
        arch-vis:notationFor ?concept ;
        arch-vis:defaultStyle ?style .

    ?concept skos:prefLabel ?label .
    FILTER(lang(?label) = "en")

    ?style arch-vis:shapeType ?shape ;
           arch-vis:fillColor ?fill ;
           arch-vis:defaultWidth ?width ;
           arch-vis:defaultHeight ?height .

    OPTIONAL { ?style arch-vis:renderingMode ?renderMode }
    OPTIONAL { ?style arch-vis:iconSymbol ?icon }
    OPTIONAL { ?style arch-vis:iconPlacement ?iconPos }
    OPTIONAL { ?vn arch:prefVisNotation ?image }
}
ORDER BY ?label
```

---

## Creating Alternative Notation Sets

To create a simplified notation for executives:

1. Create a new file (e.g., `archimate4-notation-simplified.ttl`)
2. Define a new NotationSet individual
3. Create VisualNotation instances with simpler styles (no icons, flat colours)
4. Link the PresentationContext to the new set. A shape the new set needs beyond the core ones is
   declared in its file too, with a fallback and its templates (see *A notation's own shapes*)
5. Leave the manifest's `arch:notationSet` alone. Do not add the new set as a second
   `arch:notationSet`: the manifest keeps exactly one, the default, and the new set is reached only
   through the presentation context

```turtle
:ArchiMate40SimplifiedNotation
    a               arch-vis:NotationSet ;
    skos:prefLabel  "ArchiMate 4.0 Simplified Notation"@en ;
    skos:definition "Simplified notation for executive presentations — flat shapes, no icons."@en ;
.

:BusinessActorSimplifiedNotation
    a                    arch-vis:VisualNotation ;
    arch-vis:notationFor am4:BusinessActor ;
    arch-vis:inNotationSet :ArchiMate40SimplifiedNotation ;
    arch-vis:defaultStyle [
        a                      arch-vis:Style ;
        arch-vis:shapeType     arch-vis:RoundedRectangle ;
        arch-vis:fillColor     "#FFFFB5" ;
        arch-vis:lineColor     "#666666" ;
        ## No icon — simplified
        arch-vis:defaultWidth  "100.0"^^xsd:double ;
        arch-vis:defaultHeight "40.0"^^xsd:double ;
    ] ;
.
```

Then update the PresentationContext:

```turtle
am4pc:ExecutiveContext
    arch:usesNotationSet am4not:ArchiMate40SimplifiedNotation .
```

---

## Regenerating Notation Files

The notation TTL files and SVG icons are static authored assets maintained alongside the ontology files. They are not generated from an external source — edit them directly when adding elements or changing visual properties. A notation file also declares the shapes its notation draws beyond the core ones (ArchiMate's,
EDGY's and C4's do).

C4, EDGY and Basic notation files and icons are maintained in their respective directories:
- `modelingLanguages/c4/c4-notation.ttl` + `modelingLanguages/c4/icons/`
- `modelingLanguages/edgy/edgy-notation.ttl` + `modelingLanguages/edgy/icons/`
- `modelingLanguages/basic/basic-notation.ttl` + `modelingLanguages/basic/icons/`
- `modelingLanguages/basic/notation-bubble/basic-notation-bubble.ttl` + `modelingLanguages/basic/notation-bubble/icons/`

SVG icons live alongside the notation TTL files in the modelling language directory so they are committed to the repository and deployed by the CI pipeline.

### Deployment and URI Resolution

Icon URIs in the notation files reference the published site (e.g., `https://meta.linked.archi/archimate4/icons/business-actor.svg`). The CI pipeline copies icons from their source locations into the deployed site:

| Source path | Deployed to | URI prefix |
|-------------|-------------|------------|
| `core/icons/markers/` | `public/core-vis/markers/` | `https://meta.linked.archi/core-vis/markers/` |
| `modelingLanguages/archimate/4.0/icons/` | `public/archimate4/icons/` | `https://meta.linked.archi/archimate4/icons/` |
| `modelingLanguages/archimate/3.2/icons/` | `public/archimate3/icons/` | `https://meta.linked.archi/archimate3/icons/` |
| `modelingLanguages/c4/icons/` | `public/c4/icons/` | `https://meta.linked.archi/c4/icons/` |
| `modelingLanguages/edgy/icons/` | `public/edgy/icons/` | `https://meta.linked.archi/edgy/icons/` |
| `modelingLanguages/edgy/notation-v1/icons/` | `public/edgy/notation-v1/icons/` | `https://meta.linked.archi/edgy/notation-v1/icons/` |
| `modelingLanguages/basic/icons/` | `public/basic/icons/` | `https://meta.linked.archi/basic/icons/` |
| `modelingLanguages/basic/notation-bubble/icons/` | `public/basic/notation-bubble/icons/` | `https://meta.linked.archi/basic/notation-bubble/icons/` |

For local/offline use, resolve `https://meta.linked.archi/` to the repo root — e.g., `https://meta.linked.archi/archimate4/icons/business-actor.svg` maps to `modelingLanguages/archimate/4.0/icons/business-actor.svg`.

---

## References

- [Core Ontology Reference](ontology-reference.md) — Full property and class documentation
- [ArchiMate Ontology Suite](https://meta.linked.archi/archimate4/metamodel) — ArchiMate-specific files and namespaces
- [Design Decisions](design-decisions.md) — Modelling decisions and rationale
