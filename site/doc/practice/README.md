---
title: "Practice Articles"
description: "Index of enterprise architecture practice guidance — comparing ArchiMate, C4, UML, TOGAF, Zachman, and EA on a Page, plus domain extensions for AI governance, financial architecture (TCO/FinOps), and ML systems, and how to use Linked.Archi metamodels alongside other modelling approaches."
date: 2025-05-07
image:
  - assets/diagrams/practice/README/practice-index-headline.png
  - assets/diagrams/practice/README/practice-index-headline.svg
tags: [practice, enterprise-architecture, comparisons, strategy]
mainEntity: "https://meta.linked.archi/core#"
about:
  - "https://meta.linked.archi/core#"
  - "https://meta.linked.archi/archimate3/onto#"
---
# Practice

![Architecture practice guidance — choosing between and combining notations and frameworks, grouped into combining notations, methods and tooling, domain extensions, and industry alignment, across ArchiMate, C4, UML, BPMN, TOGAF, Zachman, EA on a Page, ATAM and ADD](../assets/diagrams/practice/README/practice-index-headline.svg)

Architecture practice guidance — how to use the Linked.Archi metamodels alongside other modelling approaches in real-world architecture practices.

If you are deciding which notation or framework to use, working out how to combine them without duplicating models, or aligning your practice with current analyst guidance, these articles work through the trade-offs with concrete, notation-independent examples.

## Combining Notations

How modelling notations relate, when to use each, and how to use them together without duplication.

| Guide | Topic |
|-------|-------|
| [**C4 and ArchiMate — Reading Guide**](c4-and-archimate-reading-guide.md) | Entry point for the trilogy below (recommended order: 1 → 2 → 3) |
| 1. [Diagramming Approach Meets Modelling Language](c4-vs-archimate-two-positions.md) | Steel-man debate: ArchiMate makes C4 unnecessary vs C4 is essential |
| 2. [C4/Structurizr and ArchiMate](c4-structurizr-and-archimate.md) | Decision frameworks, integration strategy, team scenarios |
| 3. [ArchiMate Application Layer vs C4 Containers](archimate-application-layer-vs-c4-containers.md) | Modelling patterns and decision matrix for the overlap zone |
| [C4/Structurizr vs UML](c4-structurizr-vs-uml.md) | Diagram-by-diagram mapping across all 14 UML and 7 C4 types |
| [Backstage as C4 Complement or Replacement](backstage-as-c4-complement-or-replacement.md) | Three-way comparison (C4, Backstage, ArchiMate) with the three-model architecture |
| [Deployment Modelling](deployment-modeling-archimate-technology-vs-c4-backstage.md) | ArchiMate Technology layer vs C4 deployment vs Backstage |
| [ArchiMate in Structurizr DSL and Beyond](archimate-in-structurizr-dsl-and-beyond.md) | Can Structurizr DSL express ArchiMate? Evaluation of DSL options (Turtle, YAML-LD, LinkML) |

## Methods & Tooling

How to apply architecture methods and build tooling with Linked.Archi.

| Guide | Topic |
|-------|-------|
| [EA Frameworks Compared](ea-frameworks-compared.md) | How Zachman, TOGAF, EA on a Page, ADMIT, BTABoK, and BizBOK relate and complement each other |
| [Zachman vs EA on a Page](zachman-vs-eaonapage.md) | Deep comparison of two artifact classification frameworks — theoretical completeness meets empirical validation |
| [Classifying Business and Application Architecture with CSVLOD](business-application-architecture-csvlod.md) | Where capability maps, decomposition, realization, and solution artifacts fit in the six CSVLOD types — notation-independent, with ArchiMate as the worked example |
| [ATAM Evaluation in Practice](atam-evaluation-in-practice.md) | Complete ATAM walkthrough using all Linked.Archi modules — governance, decisions, patterns, quality attributes, and risk analysis |
| [ADD Design in Practice](add-design-in-practice.md) | Three ADD iterations designing a payment platform — from reference architecture selection through data resilience to security |
| [Build Your Own Metamodel](build-your-own-metamodel.md) | Extend ArchiMate 4.0 to build a custom content framework — from elements through SHACL to document generation |
| [Build Your Own Modelling Tool](build-your-own-modeling-tool.md) | From finished metamodel to working tool — palette, canvas, SHACL validation, viewpoint filtering, document generation, and AI agent access |
| [Cloud Platform Walkthrough](cloud-platform-walkthrough.md) | Complete worked example — design rationale for every file in the Cloud Platform custom metamodel |
| [Knowledge on Another Level — OKF and Linked.Archi](okf-open-knowledge-format.md) | How Google's Open Knowledge Format compares to the Linked.Archi graph — worked example, DIKW placement, and how the two compose |
| [How Linked.Archi Bridges the Gap](../guide/how-linked-archi-bridges-the-gap.md) | How the knowledge graph solves the last-mile adoption problem — model once, view everywhere |

## Domain Extensions

Practice guides for specific architecture domains built as Linked.Archi extensions.

| Guide | Topic |
|-------|-------|
| [AI Ethics & Governance](ai-governance-practice-guide.md) | EU AI Act compliance — risk classification, conformity assessment, bias assessment, human oversight |
| [Financial Architecture](financial-architecture-practice-guide.md) | TCO, investment cases, cost-benefit analysis, FinOps — cost as a queryable dimension |
| [EA-as-a-Service](ea-service-practice-guide.md) | Service catalogue, engagements, satisfaction tracking, capability portfolios, maturity assessment |
| [ML-Enabled Systems](ml-enabled-systems-practice-guide.md) | ML model architecture — stakeholders, viewpoints, integration boundaries, quality attributes |
| [Gartner 2025 Extensions](gartner2025-extensions.md) | Cross-extension composition and queries across AI governance, financial architecture, and EA-as-a-Service |

## Industry Alignment

How Linked.Archi addresses current industry trends and analyst guidance.

| Guide | Topic |
|-------|-------|
| [**Architectural Data vs Architectural Knowledge**](../guide/foundations/architectural-data-vs-architectural-knowledge.md) | The fundamental distinction between recording what exists and understanding why — and what it takes to cross the gap |
| [**Architecture Knowledge Lifecycle**](../guide/foundations/architecture-knowledge-lifecycle.md) | How architectural knowledge is created, captured, validated, shared, applied, evolved, and retired |
| [Gartner 2025 — EA Diagnosis](gartner2025-ea-diagnosis.md) | How Linked.Archi addresses Gartner's five EA mistakes and three strategic trends |
| [Enterprise Ontologies Are Mandatory](enterprise-ontologies-mandatory.md) | Why Gartner, Forrester, and industry leaders now consider enterprise ontologies mandatory for AI transformation |
