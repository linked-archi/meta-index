---
title: "C4 and ArchiMate — Reading Guide"
description: "A reading guide for the trilogy of articles comparing C4/Structurizr and ArchiMate — when to use each, when to use both, and how to model with them together."
author: "Linked.Archi"
date: 2023-02-14
tags: [c4, archimate, c4-vs-archimate, reading-guide, trilogy]
mainEntity: "https://meta.linked.archi/c4/onto#"
about:
  - "https://meta.linked.archi/c4/onto#"
  - "https://meta.linked.archi/archimate3/onto#"
---

# C4 and ArchiMate — Reading Guide

## What C4 and ArchiMate Actually Are

The first thing to know is that C4 and ArchiMate aren't really the same kind of thing.

C4 isn't a modelling language in any technical sense. It has no metamodel of the kind ArchiMate has, no formal relationship semantics, no derivation rules. Simon Brown himself describes C4 as "an abstraction-first approach to diagramming software architecture" — abstractions and diagrams, not a language. Comparing it to ArchiMate is roughly like comparing a sketching convention to a formal grammar. They aren't peers in any technical sense.

ArchiMate, by contrast, is a full enterprise architecture modelling language. It has a formal metamodel with typed elements, typed relationships, derivation rules, and a viewpoint mechanism. Its core framework covers three layers (Business, Application, Technology including Physical) × three aspects (active structure, behaviour, passive structure), extended by Strategy, Motivation, and Implementation & Migration. Together these cover the full range of stakeholders an EA practice engages, from board-level strategy through business process owners to infrastructure teams. Its scope is the entire enterprise; C4's scope is one or a small number of software systems.

Teams compare them anyway, because they face a real choice — where to put their architecture-documentation effort, and what notation to use. That choice is legitimate. But the comparison only makes sense once you understand what each one is, and the three articles below work through that, from the underlying tension to the practical consequences.

These three articles form a trilogy. Each tackles the C4-vs-ArchiMate question from a different angle, and each presupposes you've accepted the previous one's conclusion.

!!! note "ArchiMate version"
    These articles were written against ArchiMate 3.2. The concepts, patterns, and guidance remain relevant for ArchiMate 4 — the core structure (called "domains" in version 4, "layers" in 3.2), relationship types, and cross-layer traceability are unchanged. Where ArchiMate 4 differences matter (element consolidation, Common domain), they are noted inline.

## The Three Articles - Suggested Reading Order

| # | Article | Question it answers | Angle |
|---|---------|--------------------:|-------|
| 1 | [Diagramming Approach Meets Modelling Language](c4-vs-archimate-two-positions.md) | **Why is this debate so heated?** | Surfaces the underlying tension by arguing both extremes — "ArchiMate makes C4 unnecessary" vs "C4 is essential." - Philosophical. |
| 2 | [A Practitioner's Guide](c4-structurizr-and-archimate.md) | **How do we organize a practice that uses both?** | Decision framework, ownership model, integration strategies, and team scenarios. - Strategic. |
| 3 | [ArchiMate Application Layer vs C4 Containers](archimate-application-layer-vs-c4-containers.md) | **What goes in ArchiMate vs C4 when I'm modelling?** | Patterns, anti-patterns, decision matrix - Tactical. |


## How They Fit Together

```mermaid
flowchart TD
    A["1. Diagramming Approach Meets Modelling Language. Should we even use both?"]
    B["2. Practitioner's Guide. How do we organize the practice?"]
    C["3. Application Layer vs Containers. What goes where when I model?"]
    A -->|builds toward| B
    B -->|builds toward| C
```


## Pick Your Entry Point

- **"I'm not sure we need both"** → Start with [Diagramming Approach Meets Modelling Language](c4-vs-archimate-two-positions.md)
- **"We've decided to use both — now what?"** → Start with [Practitioner's Guide](c4-structurizr-and-archimate.md)
- **"I'm modelling right now and confused about what goes where"** → Start with [Application Layer vs C4 Containers](archimate-application-layer-vs-c4-containers.md)

## You Probably Don't Need This Trilogy If...

You're using only one of the two notations and have no plans to introduce the other. The trilogy is for organizations weighing both, using both, or transitioning between them.