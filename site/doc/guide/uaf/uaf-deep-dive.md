---
title: "UAF Deep Dive — Unified Architecture Framework in Linked.Archi"
description: "Overview of the UAF 1.2 ontology in Linked.Archi — the viewpoint-and-aspect grid, DoDAF/MODAF/NAF lineage, OWL classes and SHACL shapes, cross-language mappings to ArchiMate 4.0, and practical usage for defence and enterprise architecture conforming to ISO/IEC/IEEE 42010."
author: "Linked.Archi"
date: 2026-05-06
tags: [linked-archi, uaf, dodaf, modaf, ontology, guide, enterprise-architecture]
mainEntity: "https://meta.linked.archi/uaf/onto#"
about:
  - "https://meta.linked.archi/uaf/onto#"
  - "https://meta.linked.archi/core#"
  - "https://www.omg.org/spec/UAF/"
---

# UAF Deep Dive

> **Disclaimer:** This is not an official OMG document. The ontology files are an
> independent RDF/OWL representation of UAF concepts for use within the Linked.Archi
> architecture knowledge graph.

Defence and government programs must produce architecture descriptions that conform to UAF while still integrating with commercial EA notations like ArchiMate. This deep dive covers how the UAF 1.2 grid of viewpoints and aspects is represented in Linked.Archi, and how UAF concepts map to ArchiMate and its DoDAF/MODAF predecessors so a single knowledge graph can serve both worlds.

## 1. What is UAF

The Unified Architecture Framework (UAF) is an OMG standard that provides a unified
architecture framework superseding DoDAF, MODAF, and NAF. UAF organizes architectural
data across **10 viewpoints** and **11 aspects**, defining approximately 288 metaclasses
across multiple domains.

UAF supports capability-based planning, service-oriented architecture, and enterprise-wide
architecture governance. It is designed for defence, government, and complex enterprise
environments requiring rigorous architecture descriptions conforming to ISO/IEC/IEEE 42010.

**Source:** [OMG UAF 1.2 Specification](https://www.omg.org/spec/UAF/1.2/)

**Predecessor frameworks:** DoDAF 2.02, MODAF 1.2, NAF 4.0

---

## 2. UAF Grid Structure

UAF uses a grid of **Viewpoints × Aspects**:

### Viewpoints (10)

1. **Architecture Management (Am)** — governance, stakeholders, architectural descriptions
2. **Strategic (St)** — vision, goals, capabilities, drivers
3. **Operational (Op)** — activities, performers, exchanges (implementation-independent)
4. **Services (Sv)** — service-oriented architecture
5. **Personnel (Pr)** — organizations, persons, posts
6. **Resources (Rs)** — systems, platforms, functions (implementation-specific)
7. **Security (Sc)** — assets, controls, enclaves
8. **Projects (Pj)** — delivery projects, milestones, phases
9. **Standards (Sd)** — applicable standards and protocols
10. **Actual Resources (Ar)** — deployed instances

### Aspects (11)

1. **Motivation** — why (vision, goals, drivers)
2. **Taxonomy** — hierarchical classification
3. **Structure** — internal composition
4. **Connectivity** — connections and interfaces
5. **Processes** — behavioural flows
6. **States** — state machines
7. **Sequences** — ordered interactions
8. **Information** — data models
9. **Constraints** — rules and policies
10. **Roadmap** — temporal evolution
11. **Traceability** — cross-viewpoint mappings

---

## 3. File Inventory (`frameworks/uaf/`)

| File | Description |
|------|-------------|
| [`uaf-onto.ttl`](https://meta.linked.archi/uaf/onto){:target="_blank"} | Main ontology — UAF metaclasses and relationships |
| [`uaf-metamodel.ttl`](https://meta.linked.archi/uaf/metamodel){:target="_blank"} | Metamodel manifest — aggregates all resources |
| [`uaf-tax.ttl`](https://meta.linked.archi/uaf/tax){:target="_blank"} | SKOS taxonomy — classification by viewpoint and aspect |
| [`uaf-viewpoints.ttl`](https://meta.linked.archi/uaf/viewpoints){:target="_blank"} | Viewpoint definitions — [`arch:Viewpoint`](https://meta.linked.archi/core#Viewpoint){:target="_blank"} instances |
| [`uaf-shapes.ttl`](https://meta.linked.archi/uaf/shapes){:target="_blank"} | SHACL shapes — domain/range constraints |
| [`crossmappings/uaf-archimate.ttl`](https://meta.linked.archi/crossmappings/uaf-archimate){:target="_blank"}, [`uaf-dodaf.ttl`](https://meta.linked.archi/crossmappings/uaf-dodaf){:target="_blank"}, [`togaf-uaf.ttl`](https://meta.linked.archi/crossmappings/togaf-uaf){:target="_blank"} | Cross-language SKOS mappings — UAF ↔ ArchiMate 3.2 / 4.0, UAF ↔ DoDAF, TOGAF ↔ UAF |

---

## 4. Namespaces

| Prefix | Namespace |
|--------|-----------|
| `uaf` | [`https://meta.linked.archi/uaf/onto#`](https://meta.linked.archi/uaf/onto#){:target="_blank"} |
| `uafmm` | [`https://meta.linked.archi/uaf/metamodel#`](https://meta.linked.archi/uaf/metamodel#){:target="_blank"} |
| `uaftax` | [`https://meta.linked.archi/uaf/tax#`](https://meta.linked.archi/uaf/tax#){:target="_blank"} |
| `uafvp` | [`https://meta.linked.archi/uaf/viewpoints#`](https://meta.linked.archi/uaf/viewpoints#){:target="_blank"} |
| `uafsh` | [`https://meta.linked.archi/uaf/shapes#`](https://meta.linked.archi/uaf/shapes#){:target="_blank"} |

---

## 5. Cross-Language Integration

UAF concepts integrate with other Linked.Archi modelling languages:

- **ArchiMate 4.0** — `uaf:Capability` ↔ `am:Capability` (closeMatch), service and
  organizational concepts mapped via relatedMatch
- **DoDAF 2.02** — Direct lineage mappings (closeMatch) for most operational and
  capability concepts
- **Core ontology** — All UAF elements extend `arch:Element`; all qualified relationships
  extend `arch:QualifiedRelationship`

---

## 6. References

- [OMG UAF 1.2 Specification](https://www.omg.org/spec/UAF/1.2/)
- [UAF Profile (UML)](https://www.omg.org/spec/UAF/1.2/) — formal/2025-10-01
- [UAF Domain Metamodel](https://www.omg.org/spec/UAF/1.2/) — formal/2025-10-02
- [ISO/IEC/IEEE 42010:2022](https://www.iso.org/standard/74393.html) — Architecture description standard
