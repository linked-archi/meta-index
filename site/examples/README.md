# Examples

Sample metamodels and models demonstrating Linked.Archi patterns.

## Files

| Directory | Description | Status |
|---|---|---|
| `acme-corp/` | Browsable architecture artifact catalog for a fictional mid-size enterprise — worked example for the [Architecture Practice from Scratch](../doc/practice/architecture-practice-from-scratch/index.md) series | **Current** |
| `custom-metamodel/` | Complete custom metamodel extending ArchiMate 4.0 with cloud platform concepts — all 8 steps | **Current** |
| `meridian/` | EDGY 23 enterprise design model for Meridian Insurance Group — multinational P&C insurer across 12 European markets | **Current** |
| `nordfreight/` | ArchiMate 4.0 architecture model for NordFreight Logistics — Scandinavian freight company modernising its tracking platform | **Current** |
| `atlas-bank/` | TOGAF 10 enterprise architecture model for Atlas Global Bank — multinational financial services group with cloud-first transformation | **Current** |
| `togaf-ferries/` | TOGAF 10 model for NordFreight Ferries, an invented coastal ferry operator: 86 elements, 106 relationships, and 20 views as catalogs, matrices and diagrams. It leaves deliberate gaps, so that a question that looks for one has something to report. TOGAF is a registered trademark of The Open Group | **Current** |
| `holiday-quote/` | ArchiMate 4.0 model for lessons: how the fictional tour operator VIO Group quotes a holiday, in eight views. Adapted from the VIO model of [linked-archi/sample-models](https://github.com/linked-archi/sample-models/tree/main/integrated/vio) and licensed as it is, CC BY-SA 4.0. ArchiMate is a registered trademark of The Open Group | **Current** |
| `holiday-quote-start/` | The starting point of an exercise on the same subject: one view, with two relationships left out for the reader to draw. Same source, licence and trademark as `holiday-quote/` | **Current** |
| `payflow/` | Backstage catalog model for PayFlow — fintech platform with payment processing, merchant onboarding, and API dependencies | **Current** |
| `leanix-docs-example/` | SAP LeanIX Meta Model v4 landscape assembled from the examples SAP's own documentation gives for each fact sheet type — the fixture that exercises `leanIX-shapes.ttl` | **Current** |
| `extensions/` | Extension examples — decisions, processes, ref-arch, and combined | **Current** |
| `simple-onto.ttl` | Simplest possible metamodel — one element, one relationship | Current |
| `basic/` | Minimal metamodel with nodes, qualified associations, and aggregation | Legacy — uses `arch:Relationship` punning (intentional for demonstration) |
| `CnC/` | Component-and-Connector vocabulary with rich connector hierarchy — published at `/CnC` | Legacy — uses `arch:Relationship` type on properties |
| `CnC_o/` | Earlier revision of the CnC vocabulary — published at `/CnC-variant` | Legacy — same patterns as CnC |

Both CnC files originally declared the same namespace (`https://meta.linked.archi/CnC#`), so only
one of them could be published and the earlier revision silently overwrote the later one. `CnC_o/`
now uses `https://meta.linked.archi/CnC-variant#` (prefix `cncv:`) so both are dereferenceable.

## Note on Legacy Patterns

The `basic/`, `CnC/`, and `CnC_o/` examples predate the current Linked.Archi
conventions. They use patterns that have since been replaced:

- `a arch:Relationship` — the `arch:Relationship` class has been removed. Relationship types
  are now `owl:ObjectProperty` with the three-declaration qualified pattern.
- `rdfs:label` — replaced by `skos:prefLabel` with `@en` language tags.
- OWL 2 punning on relationships — replaced by clean separation of predicates and
  `QualifiedRelationship` subclasses.

These examples are preserved as historical references. For current patterns, see
`custom-metamodel/` and `simple-onto.ttl`.
