---
title: "Semantic Building Blocks — Vocabulary, Taxonomy, Ontology, Shapes, Knowledge Graph"
description: "What each semantic layer is, what problem it solves, and how Linked.Archi uses them together to build an architecture knowledge graph — from controlled vocabularies through SKOS taxonomies and OWL ontologies to SHACL validation and SPARQL-queryable graphs."
author: "Linked.Archi"
date: 2026-05-30
image:
  - assets/diagrams/guide/foundations/semantic-building-blocks/semantic-building-blocks-headline.png
  - assets/diagrams/guide/foundations/semantic-building-blocks/semantic-building-blocks-headline.svg
  - assets/diagrams/guide/foundations/semantic-building-blocks/semantic-pipeline.svg
tags: [semantic-web, ontology, taxonomy, SKOS, OWL, SHACL, knowledge-graph, controlled-vocabulary, RDF, SPARQL]
mainEntity: "https://meta.linked.archi/core#"
about:
  - "https://www.w3.org/OWL/"
  - "https://www.w3.org/ns/shacl#"
  - "https://www.w3.org/2004/02/skos/core#"
  - "https://www.w3.org/RDF/"
  - "https://meta.linked.archi/core#"
---

# Semantic Building Blocks

![Semantic Building Blocks — vocabulary, taxonomy, ontology, shapes, and knowledge graph working together](../../assets/diagrams/guide/foundations/semantic-building-blocks/semantic-building-blocks-headline.svg)

Building a knowledge graph is not a single step. It is a progression — each layer solves a specific problem and prepares the ground for the next. This article explains the five semantic layers that Linked.Archi uses, what each one does, and how they compose into a queryable architecture knowledge graph.

If you already know what SKOS and OWL are, you may prefer [Architectural Data vs Architectural Knowledge](architectural-data-vs-architectural-knowledge.md) which maps these layers to the DIKW progression with worked examples.

---

## The progression

The layers compose into a knowledge graph, but not all are strictly sequential. Vocabulary and taxonomy are prerequisites — you need agreed terms before you can formalize or validate them. But OWL and SHACL are **parallel concerns** that solve different problems independently:

![Semantic Building Blocks — From Vocabulary to Knowledge Graph](../../assets/diagrams/guide/foundations/semantic-building-blocks/semantic-pipeline.svg)
*The semantic layers that compose into an architecture knowledge graph. OWL and SHACL are independent — one defines meaning, the other enforces rules.*

1. **Controlled Vocabulary** — agree on terms
2. **Taxonomy** — organize terms into hierarchies
3. **Ontology (OWL)** — define meaning and relationships formally
4. **Validation Shapes (SHACL)** — enforce rules on data
5. **Knowledge Graph** — query and reason over connected data

OWL and SHACL do not depend on each other. You can validate data with SHACL without any OWL ontology, and you can reason over an OWL ontology without any SHACL shapes. Linked.Archi uses both because they address complementary needs: OWL for inference under the Open World Assumption, SHACL for governance under the Closed World Assumption (see [DD-2](../design-decisions.md#dd-2-minimal-owl-profile-with-shacl-constraints)).

Skipping the foundational layers creates problems. An ontology built on inconsistent terminology is brittle. A knowledge graph without validation fills with garbage. But OWL and SHACL can be adopted independently and in any order — they complement each other without requiring each other.

---

## Controlled Vocabulary

**What it is:** A curated list of terms with agreed definitions. No hierarchy, no relationships — just "these are the words we use, and this is what each one means."

**What problem it solves:** Ambiguity. Without a controlled vocabulary, the same concept gets different names across teams and tools. One group says "service," another says "application," a third says "component" — all meaning the same thing. Or worse, the same word means different things in different contexts.

**In Linked.Archi:** The controlled vocabulary is not a separate artefact. The same SKOS label properties -
`skos:prefLabel` for the canonical term, `skos:altLabel` for known synonyms, `skos:definition` for the agreed
meaning - are used in both kinds of file, for two different kinds of term:

| In | The term names | Example |
|---|---|---|
| `*-onto.ttl` (OWL) | a **modelling concept**: a class or property instances are typed with | [`am:ApplicationComponent`](https://meta.linked.archi/archimate3/onto#ApplicationComponent){:target="_blank"} - what an application component *is* |
| `*-tax.ttl` (SKOS) | a **category** of a classification: a concept in a scheme | `:BusinessLayer` - which group of element types belongs together |

```turtle
# archimate3.2-onto.ttl - a modelling concept
am:ApplicationComponent
    a               owl:Class ;
    skos:prefLabel  "Application Component"@en ;
    skos:altLabel   "Software Component"@en, "Application"@en ;
    skos:definition '''An application component represents an encapsulation of application functionality
                       aligned to implementation structure, which is modular and replaceable.'''@en .

# archimate3.2-tax.ttl - a category
:BusinessLayer
    a               skos:Concept ;
    skos:prefLabel  "Business Layer"@en ;
    skos:definition '''The business layer: actors, roles, processes, functions, services, objects
                       and products. It describes the organisation's operations and how it creates
                       value.'''@en .
```

The labels and definitions ensure that when someone encounters `am:ApplicationComponent` in a graph, there is
no ambiguity about what it means - regardless of what their source tool called it. Because the same properties
serve both, a term is resolved **against a scheme**: an agent or tool looking up "application" asks whether
it wants the modelling concept or a category, and queries the file that defines that kind of term.

---

## Taxonomy

**What it is:** A hierarchical classification of terms — broader/narrower relationships that organize concepts into navigable trees. Taxonomies answer "what kind of thing is this?" and "what category does it belong to?"

**What problem it solves:** Without classification, a flat list of 62 element types (as in ArchiMate 3.2) is overwhelming. Taxonomies group them into meaningful clusters — by layer (Business, Application, Technology), by aspect (Active Structure, Behaviour, Passive Structure), or by any other facet relevant to the domain.

**The standard:** [SKOS](https://www.w3.org/2004/02/skos/) (Simple Knowledge Organization System) — a W3C standard for representing classification schemes, thesauri, and controlled vocabularies in RDF.

**In Linked.Archi:** Every modelling language has a `*-tax.ttl` file that provides a SKOS ConceptScheme classifying its elements. These taxonomies serve two purposes:

1. **Tool navigation** — modelling tools read the taxonomy to populate palettes, tree views, and filter menus
2. **Faceted classification** — elements are classified along independent dimensions (ArchiMate elements are classified by both layer and aspect simultaneously)

```turtle
:BusinessLayer
    a              skos:Concept ;
    skos:prefLabel "Business Layer"@en ;
    skos:inScheme  <https://meta.linked.archi/archimate3/tax#> ;
    rdfs:seeAlso   am:BusinessLayerElement ;
    skos:narrower  am:BusinessActor, am:BusinessRole, am:BusinessProcess,
                   am:BusinessFunction, am:BusinessService .   # … and the layer's other element types
```

The taxonomy groups `am:BusinessActor`, `am:BusinessRole`, etc. under "Business Layer" — a navigational concept that helps humans and tools find what they need. The `rdfs:seeAlso` links the SKOS grouping concept to its corresponding OWL class without conflating the two (see [DD-6](../design-decisions.md#dd-6-no-punning-owl-classes-and-skos-taxonomies-stay-separate)).

**Key distinction:** A taxonomy classifies. It defines its own categories - the Business Layer has a label and a definition - but not the modelled concepts. It tells you that `am:BusinessProcess` belongs to the Business Layer, but it does not tell you what a Business Process *is*, what properties it has, or what relationships it can participate in. That is the ontology's job.

---

## Ontology

**What it is:** A formal, machine-readable model of a domain — classes, properties, relationships, and constraints that define what things exist, how they relate, and what rules govern their behaviour. An ontology makes meaning explicit enough for machines to reason over it.

**What problem it solves:** Taxonomies classify, but they cannot express "an Application Component *realizes* an Application Service" or "a Serving relationship connects an active structure element to a behaviour element." Ontologies define the vocabulary of relationships, their domains and ranges, and the logical rules that allow inference.

**The standard:** [OWL](https://www.w3.org/OWL/) (Web Ontology Language) — a W3C standard for defining ontologies in RDF. OWL adds formal semantics on top of RDF Schema, enabling reasoning and inference.

**In Linked.Archi:** The `*-onto.ttl` files define the formal semantics of each modelling language. They declare:

- **Classes** — the types of things that exist (`am:ApplicationComponent`, `am:Serving`, `am:BusinessProcess`)
- **Properties** — the relationships between things (`am:serves`, `am:realizes`, `am:composedOf`)
- **Class hierarchies** — inheritance (`am:BusinessProcess rdfs:subClassOf am:Process`)
- **Property characteristics** — domain/range hints, inverse properties, transitivity

```turtle
am:ApplicationComponent
    a               owl:Class ;
    rdfs:subClassOf am:InternalActiveStructureElement ;
    skos:prefLabel  "Application Component"@en ;
    skos:definition '''An application component represents an encapsulation of application
                       functionality aligned to implementation structure, which is modular
                       and replaceable.'''@en .

am:serves
    a               owl:ObjectProperty ;
    skos:prefLabel  "Serves"@en ;
    skos:definition "Indicates that an element provides its functionality to another element."@en .
```

**What reasoning enables:** With formal semantics, a machine can derive facts that were never explicitly stated. If `am:ApplicationComponent rdfs:subClassOf am:InternalActiveStructureElement`, and a SPARQL query asks for all internal active structure elements, it will find application components — without anyone having to list them explicitly.

**Key distinction from taxonomy:** The taxonomy says "Application Component is in the Application Layer." The ontology says "Application Component *is a kind of* Internal Active Structure Element, and it *can serve* Application Services." The taxonomy navigates; the ontology reasons.

---

## Validation Shapes and Derivation Rules

**What it is:** SHACL serves two roles in Linked.Archi. First, it defines executable constraints that check whether data in the graph conforms to the rules of the domain — required properties, allowed relationship types, cardinality constraints. Second, it defines **derivation rules** (`sh:rule`) that infer new facts from existing graph patterns.

**What problem it solves:** An ontology defines what *can* exist. Shapes define what *must* exist and what *must not* exist. And derivation rules produce facts that are logically implied but not explicitly stated — like derived relationships in ArchiMate.

**The standard:** [SHACL](https://www.w3.org/TR/shacl/) (Shapes Constraint Language) and [SHACL Advanced Features](https://www.w3.org/TR/shacl-af/) (for rules) — W3C standards for validating and enriching RDF graphs.

**In Linked.Archi:** The `*-shapes.ttl` files encode governance rules as executable constraints. The `*-derivation-rules.ttl` files use SHACL rules to infer new relationships. Both run in CI/CD — validation catches errors, derivation enriches the graph.

**Validation example:**

```turtle
# archimate3.2-relationship-shapes.ttl - the element types an application component's
# relationships may reach; here the property for serving
amsh:ApplicationComponentRelShape
    a              sh:NodeShape ;
    sh:targetClass am:ApplicationComponent ;
    sh:property [
        sh:path am:serves ;
        sh:or (
            [ sh:class am:ApplicationCollaboration ]
            [ sh:class am:ApplicationComponent ]
            # … the other element types the relationship tables permit, 35 in all,
            #   am:BusinessProcess and am:BusinessActor among them
            [ sh:class am:TechnologyService ]
            [ sh:class am:Junction_And ]
            [ sh:class am:Junction_Or ]
        ) ;
        sh:message "ApplicationComponent cannot use am:serves to connect to this target element type, which is not a junction either."@en ;
    ] .
```

The shape lists every element type the ArchiMate 3.2 relationship tables let an application component serve, so a
component that serves a data object is a violation. `amsh:ServingShape` checks the qualified `am:Serving` resources
against the same pairs. Naming has a shape of its own: `amelsh:ArchiMateElementShape` requires a language-tagged
`skos:prefLabel` on every element except junctions.

**Derivation example:**

```turtle
# archimate3.2-derivation-rules.ttl - rule DR2 of the specification's Appendix B
amderiv:DR2-DerivationBetweenStructuralRelationships
    a              sh:NodeShape ;
    sh:targetClass arch:ModelConcept ;
    sh:rule        amderiv:DR2 .

amderiv:DR2
    a              sh:SPARQLRule, prov:Plan ;
    skos:prefLabel "DR2: Derivation between structural relationships"@en ;
    sh:construct """
        CONSTRUCT {
            $this ?u ?c .
            # … and the derived relationship's resource: certainty :Valid, its premises, the rule as its plan
        }
        WHERE {
            VALUES (?s ?sStrength) { (am:realizes 1) (am:assignedTo 2) (am:aggregates 3) (am:composedOf 4) }
            VALUES (?t ?tStrength) { (am:realizes 1) (am:assignedTo 2) (am:aggregates 3) (am:composedOf 4) }
            $this ?s ?b .
            ?b ?t ?c .
            BIND(IF(?sStrength <= ?tStrength, ?s, ?t) AS ?u)    # the weaker of the two
            # … the restrictions of Appendix B.4
        }
    """ .
```

Two structural relationships in line, from A to B and from B to C, give the weaker of the two from A to C; from
weakest to strongest, they are realization, assignment, aggregation and composition. If A realizes B and B realizes
C, the rule derives that A realizes C: an `am:realizes` relationship like a modelled one, whose resource is marked
`amderiv:Valid` and names the relationships it was derived from. The rules are generated from Appendix B of the
specification, and their output lands in a graph of its own
([DD-28](../design-decisions.md#dd-28-rule-derived-triples-land-in-their-own-graph)), so what was modelled and what
was derived stay separate.

**Two roles of SHACL in Linked.Archi:**

1. **Validation** — enforce structural and governance rules (Closed World Assumption: missing data is a violation)
2. **Derivation** — infer new relationships from graph patterns (like OWL inference, but driven by explicit pattern matching rather than logical axioms)

**How this relates to OWL inference:** Both OWL and SHACL can derive new facts. OWL inference is declarative — a reasoner applies logical axioms (transitivity, class hierarchies, equivalent classes). SHACL rules are procedural — they match explicit graph patterns and produce new triples. Linked.Archi uses both: OWL for type-level inference (subclass reasoning, property inheritance), SHACL rules for instance-level derivation (relationship chains, conditional patterns).

**Key distinction from ontology:** OWL operates under the Open World Assumption — if something is not stated, it might still be true. SHACL validation operates under the Closed World Assumption — if something is not stated, it is a violation. SHACL derivation bridges the two: it produces new facts (like OWL) but based on closed-world pattern matching (like SHACL validation). This is why both are needed (see [DD-2](../design-decisions.md#dd-2-minimal-owl-profile-with-shacl-constraints)).

---

## Knowledge Graph

**What it is:** The result of combining all the previous layers — controlled vocabulary, taxonomy, ontology, and validation — with actual instance data. A knowledge graph is a validated, semantically typed, queryable graph of interconnected facts about a domain.

**What problem it solves:** Individual tools hold fragments of architecture knowledge. The knowledge graph connects them into a single queryable whole — traversable by SPARQL queries, accessible to AI agents, and governed by automated validation.

**The standard:** [RDF](https://www.w3.org/RDF/) (Resource Description Framework) as the data model, [SPARQL](https://www.w3.org/TR/sparql11-query/) as the query language.

**In Linked.Archi:** When you convert an ArchiMate model exported from Archi as exchange XML and a service catalogue from Backstage into RDF using the shared ontologies, add decision records authored in RDF against the [architecture decisions extension](https://meta.linked.archi/arch-decision#), and validate the result against SHACL shapes, you have an architecture knowledge graph. The elements from different sources share a common vocabulary (the [core ontology](https://meta.linked.archi/core)), are classified by shared taxonomies, and are connected by formally defined relationships.

```sparql
# "What capabilities are at risk if we decommission the CRM?"
SELECT ?capability ?service WHERE {
    ex:crm-system am:realizes ?service .
    ?service am:realizes ?capability .
    ?capability a am:Capability .
}
```

This query works because:
- The **controlled vocabulary** ensured "CRM" was consistently named
- The **taxonomy** classified it as an Application Component
- The **ontology** defined what `am:realizes` means; it is not transitive, so the query names each step of the chain
- The **shapes** validated that the realization chain is well-formed
- The **knowledge graph** holds the connected instance data

---

## How the layers relate

| Layer | Standard | Linked.Archi files | Role |
|-------|----------|-------------------|------|
| Controlled Vocabulary | — | `skos:prefLabel` / `skos:definition` in `*-onto.ttl` | Agree on terms |
| Taxonomy | SKOS | `*-tax.ttl` | Classify and navigate |
| Ontology | OWL | `*-onto.ttl` | Define meaning and enable reasoning |
| Validation & Derivation | SHACL | `*-shapes.ttl`, `*-derivation-rules.ttl` | Enforce rules and derive new facts |
| Knowledge Graph | RDF + SPARQL | Instance data (your models) | Query and reason |

Each layer is maintained as a separate file because they serve different consumers and change at different rates (see [DD-13](../design-decisions.md#dd-13-metamodel-as-manifest-separate-from-ontology)). The metamodel manifest ties them together into a discoverable whole.

---

## Common misconceptions

**"A taxonomy is just a simple ontology."** No. A taxonomy classifies; an ontology defines meaning. You can have a taxonomy without an ontology (a library classification scheme), and an ontology without a taxonomy (a formal domain model with no navigational structure). Linked.Archi uses both because they serve different purposes — the taxonomy populates tool palettes, the ontology enables reasoning.

**"OWL can do validation."** Technically, OWL restrictions can express some constraints. But OWL operates under the Open World Assumption — a missing property is not a violation, it is simply unknown. For architecture governance, you need the Closed World Assumption: "if there is no owner stated, that is a problem." SHACL provides this.

**"A knowledge graph is just a database with links."** A knowledge graph carries formal semantics. The links are not arbitrary — they are typed relationships with defined meaning. This is what enables inference (deriving facts not explicitly stated) and validation (checking that stated facts are consistent with the domain model).

**"You need all layers from day one."** You do not. Start with the ontology (the minimum for Linked.Archi is a `*-onto.ttl` file typed as `arch:Metamodel`). Add a taxonomy when you need tool navigation. Add shapes when you need governance. The layers accrue as the language matures — see [Quick Start](../quick-start.md) for the incremental path.

---

## Further reading

- [Architectural Data vs Architectural Knowledge](architectural-data-vs-architectural-knowledge.md) — maps these layers to the DIKW progression with worked examples
- [Architecture & Approach](../architecture-and-approach.md) — how the layers compose in the Linked.Archi module system
- [DD-2: SHACL for Closed-World Validation](../design-decisions.md#dd-2-minimal-owl-profile-with-shacl-constraints) — why both OWL and SHACL are needed
- [DD-6: No Punning](../design-decisions.md#dd-6-no-punning-owl-classes-and-skos-taxonomies-stay-separate) — why OWL classes and SKOS concepts stay separate
- [DD-7: SKOS for Taxonomies](../design-decisions.md#dd-7-skos-for-taxonomies-and-classification) — why SKOS over OWL class hierarchies for classification
- [Quick Start Guide](../quick-start.md) — build a metamodel from scratch, layer by layer
