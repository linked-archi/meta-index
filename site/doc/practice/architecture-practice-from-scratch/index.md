---
title: "Architecture Practice from Scratch"
description: "A 7-part series guiding organizations from stakeholder discovery through metamodel definition, governance design, and tool integration — building a semantically rich, AI-ready architecture practice on open foundations."
date: 2026-06-12
tags: [architecture-practice, metamodel, governance, lifecycle, stakeholders, viewpoints, EA-on-a-Page, ArchiMate, enterprise-architecture, series, linked-archi]
mainEntity: "https://meta.linked.archi/core#Metamodel"
about:
  - "https://meta.linked.archi/core#Metamodel"
  - "https://meta.linked.archi/core#Stakeholder"
  - "https://meta.linked.archi/core#Viewpoint"
  - "https://meta.linked.archi/eaonapage/onto#"
  - "https://meta.linked.archi/archimate4/onto#"
  - "https://publications.opengroup.org/standards/archimate"
---

# Architecture Practice from Scratch

How do you go from nothing — no metamodel, no governance, no repository — to a fully governed, tool-integrated architecture practice that is open, interoperable, and AI-ready?

This series answers that question in seven parts. It starts with business-level conversations and ends with formal semantic assets that a tool can consume. Each part produces a concrete deliverable that feeds the next, and each can stand alone at its level of formality.

---

## Who This Is For

Organizations facing one or more of these situations:

- **Starting from zero** — no formal architecture practice exists, and leadership has decided to introduce one
- **Increasing maturity** — ad-hoc architecture work exists but lacks governance, consistency, or tool support
- **Replacing tooling** — migrating from proprietary, siloed tools to an open, connected approach
- **Going semantic** — making architectural knowledge machine-readable, queryable, and AI-ready

If you already have a working metamodel and want to extend or customize it, [Build Your Own Metamodel](../build-your-own-metamodel.md) is the shorter path. This series covers the thinking that comes *before* that — and the governance and tooling that comes *after*.

---

## The Approach

The series uses two reference frames:

**EA on a Page** provides the governance and artifact structure. Its CSVLOD taxonomy classifies architecture artifacts along two dimensions — nature (rules/structures/changes) and focus (business/IT) — with lifecycle and scope as additional properties. Its three core processes (Strategic Planning, Technology Optimization, Initiative Delivery) define who produces and consumes each artifact type. See the [EA on a Page Primer](../../guide/eaonapage/modeling-guide.md).

**ArchiMate 4.0** provides the modelling vocabulary. Its domain-based structure and typed relationships give a classification backbone for expressing architecture concepts formally. See the [ArchiMate 4.0 Primer](../../guide/archimate/archimate-4.0-modeling-guide.md).

Together they answer the complete set of questions: EA on a Page tells you *which artifacts your practice needs and who uses them*; ArchiMate tells you *what concepts and relationships those artifacts contain*.

The [Architecture Knowledge Lifecycle](../../guide/foundations/architecture-knowledge-lifecycle.md) provides the theoretical backing for how architectural knowledge is conceived, captured, validated, shared, applied, evolved, and retired — the operational reality that the governance design in Part 4 must support.

---

## The Series

| Part | Title | What It Produces |
|------|-------|-----------------|
| 1 | [Stakeholder Discovery & Viewpoint Elicitation](part1-stakeholder-discovery.md) | Requirements summary: stakeholder register, viewpoint candidates, lifecycle rules, governance requirements |
| 2 | [Structuring Requirements into Viewpoints & Artifact Types](part2-viewpoint-structuring.md) | Structured viewpoint catalogue, artifact type specifications, cross-viewpoint dependencies |
| 3 | [Metamodel Conceptualized](part3-metamodel-conceptualized.md) | Concept maps, element/relationship catalogue, domain boundaries, design decisions |
| 4 | [Governance & Lifecycle Management](part4-governance-and-lifecycle.md) | Governance handbook: roles, cadences, quality gates, evolution rules, retirement processes |
| 5 | [Formal Metamodel Definition](part5-formal-metamodel-definition.md) | OWL ontology, SKOS taxonomy, metamodel manifest, viewpoint definitions in RDF |
| 6 | [Formal Governance & Validation](part6-formal-governance-and-validation.md) | SHACL shapes, CI/CD pipeline configuration, SPARQL governance queries |
| 7 | [Tool Integration](part7-tool-integration.md) | Build-or-buy decision framework, generation pipeline, AI accessibility |

---

## Progression

The series follows a deliberate arc from business to technical:

![Series progression — from business-level discovery through conceptual design, formal definition, to implementation](../../assets/diagrams/practice/architecture-practice-from-scratch/series-progression.svg)

You can stop at any boundary:

- After **Part 2** you have a structured requirements document — enough to brief a vendor or internal team
- After **Part 4** you have a complete conceptual architecture practice design — reviewable by governance boards and architecture managers without any technical background
- After **Part 6** you have a tool-ready set of semantic assets — consumable by any RDF-aware repository
- After **Part 7** you have a running practice with tooling in place

---

## Worked Example

A fictional mid-size enterprise (2,000 staff, 150 applications, 3 business units) threads through the entire series, growing in detail with each part:

- Part 1 introduces the stakeholders and their concerns
- Part 2 structures those into five viewpoints
- Part 3 maps the concepts and relationships
- Part 4 defines who governs what and when
- Parts 5–6 produce the formal Turtle and SHACL files
- Part 7 connects those assets to tooling

The example is also published as a **[browsable artifact catalogue](../../demos/acme-corp/index.html)** — a navigable set of pages organized by CSVLOD type, showing viewpoints, artifacts, governance metadata, and (later) the underlying RDF. It starts minimal and gains substance with each part.

---

## Related Reading

- [Build Your Own Metamodel](../build-your-own-metamodel.md) — the implementation recipe (assumes you already know what to build)
- [Build Your Own Modeling Tool](../build-your-own-modeling-tool.md) — the "build" path for Part 7's build-or-buy decision
- [Architecture Knowledge Lifecycle](../../guide/foundations/architecture-knowledge-lifecycle.md) — theoretical backing for lifecycle and governance design
- [EA on a Page Primer & Modelling Guide](../../guide/eaonapage/modeling-guide.md) — the governance and artifact classification framework
- [Processes Modelling Guide](../../guide/processes/modeling-guide.md) — ISO 42020 architecture processes, referenced from Part 4's process framework alignment
- [ArchiMate 4.0 Primer & Modelling Guide](../../guide/archimate/archimate-4.0-modeling-guide.md) — the modelling vocabulary
- [Architecture Decision Ontology](https://meta.linked.archi/arch-decision#) — reused in Parts 5–7 for decision/option modelling
- [Technology Radar Ontology](https://meta.linked.archi/tech-radar/onto#) — reused in Parts 5–7 for technology governance rings
- [EA Frameworks Compared](../ea-frameworks-compared.md) — broader context on framework selection
