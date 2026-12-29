---
title: "Practice Guide: AI Ethics & Governance for Enterprise Architecture"
description: "Shows how to use the Linked.Archi AI Ethics & Governance extension to manage AI system risk classification, conformity assessment, bias assessment, explainability, and human oversight — aligned with the EU AI Act and OECD AI Principles."
author: "Linked.Archi"
date: 2024-08-12
tags: [linked-archi, ai-governance, eu-ai-act, ethics, risk-classification, shacl, sparql]
mainEntity: "https://meta.linked.archi/ai-governance/onto#"
about:
  - "https://meta.linked.archi/ai-governance/onto#"
  - "https://meta.linked.archi/core#"
  - "https://www.w3.org/ns/shacl#"
---

# Practice Guide: AI Ethics & Governance for Enterprise Architecture

Enterprise architecture teams increasingly own AI system risk, yet rarely have a formal
way to record risk classifications, conformity and bias assessments, or human oversight
plans that an auditor can trace back to the systems they govern.

This guide shows how to use the Linked.Archi AI Ethics & Governance extension to
manage AI system governance within your architecture knowledge graph. It addresses
the gap identified by Gartner's 2025 Leadership Vision — that EA teams lack AI ethics
and governance frameworks — and provides a practical approach aligned with the EU AI Act
and OECD AI Principles.

**Extension artifacts:**

- `extensions/ai-governance/ai-governance-onto.ttl` — Classes, properties, viewpoints, concerns
- `extensions/ai-governance/ai-governance-tax.ttl` — SKOS taxonomy (by risk level, principle, lifecycle, assessment type)
- `extensions/ai-governance/ai-governance-shapes.ttl` — SHACL governance rules
- `extensions/ai-governance/ai-governance-metamodel.ttl` — Metamodel manifest (entry point)
- `extensions/ai-governance/ai-governance-reference-data.ttl` — EU AI Act risk levels, OECD principles, oversight modes

---

## The Problem

Organizations deploying AI systems face a governance gap:

1. **Regulatory pressure** — The EU AI Act (Regulation 2024/1689) requires formal risk
   classification, conformity assessment, and human oversight for high-risk AI systems.
   Compliance deadlines are phased through 2027.
2. **Missing governance layer** — The ML-Enabled Systems extension provides the technical
   layer (models, pipelines, serving infrastructure) but not the governance layer that
   connects these components to regulatory and ethical frameworks.
3. **EA sidelined from AI** — Gartner reports that executives perceive EA teams as lacking
   AI expertise. Without a formal governance vocabulary, EA cannot contribute to AI
   strategy discussions.
4. **No traceability** — When an auditor asks "which AI systems are high-risk and what
   assessments have been performed?", the answer requires manual compilation from
   scattered documents.

The AI Ethics & Governance extension solves this by making risk classifications,
conformity assessments, bias assessments, explainability reports, and human oversight
plans into first-class elements in the knowledge graph — queryable, validatable, and
traceable to the ML components they govern.

---

## Quick Start

### Step 1: Import the Extension

Your ontology imports the AI governance extension alongside the ML Systems extension:

```turtle
@prefix aigov: <https://meta.linked.archi/ai-governance/onto#> .
@prefix mlsys: <https://meta.linked.archi/ml-systems/onto#> .
@prefix arch:  <https://meta.linked.archi/core#> .

<https://model.example.com/my-system#>
    a           owl:Ontology ;
    owl:imports <https://meta.linked.archi/ai-governance/onto#> ;
    owl:imports <https://meta.linked.archi/ml-systems/onto#> ;  ## technical layer
    owl:imports <https://meta.linked.archi/archimate3/onto#> ;  ## optional
.
```

### Step 2: Wrap Your ML Models in Governance

The `aigov:AISystem` is the governance wrapper — it connects the technical ML components
to the governance artifacts:

```turtle
@prefix aigov:  <https://meta.linked.archi/ai-governance/onto#> .
@prefix aigovrd: <https://meta.linked.archi/ai-governance/reference-data#> .
@prefix mlsys:  <https://meta.linked.archi/ml-systems/onto#> .
@prefix :       <https://model.example.com/my-system#> .

## The ML components (from the ML Systems extension)
:FraudDetectionModel a mlsys:MLModel ;
    skos:prefLabel "Fraud Detection Model v3.1"@en ;
    mlsys:hasModelVersion "3.1.0" ;
    mlsys:trainedOn :TransactionDataset ;
    mlsys:hasMonitoringPlan :FraudMonitor .

:FraudModelServer a mlsys:ServingInfrastructure ;
    skos:prefLabel "Fraud Model Serving Service"@en ;
    mlsys:serves :FraudDetectionModel .

## The governance wrapper
:FraudDetectionAISystem a aigov:AISystem ;
    skos:prefLabel "Fraud Detection AI System"@en ;
    skos:definition '''AI system that scores payment transactions for fraud risk
in real-time. Used in credit card authorization flow.'''@en ;
    aigov:wrapsMLModel :FraudDetectionModel ;
    aigov:wrapsServingInfra :FraudModelServer ;
    aigov:governedBy :CorporateAIPolicy .
```

### Step 3: Classify the Risk Level

Every AI system must have a risk classification under the EU AI Act:

```turtle
:FraudRiskClassification a aigov:RiskClassification ;
    aigov:classifiedAs aigovrd:HighRisk ;
    aigov:classificationRationale '''Credit scoring falls under Annex III, Section 5(b)
of the EU AI Act — AI systems used to evaluate creditworthiness or
establish credit scores of natural persons.'''@en ;
    aigov:classificationDate "2026-03-01"^^xsd:date ;
    aigov:classifiedBy :ChiefDataOfficer .

:FraudDetectionAISystem aigov:hasRiskClassification :FraudRiskClassification .
```

### Step 4: Document Assessments

High-risk AI systems require conformity assessments, bias assessments, and
explainability documentation:

```turtle
## Conformity assessment
:FraudConformityAssessment a aigov:ConformityAssessment ;
    skos:prefLabel "Fraud Detection Conformity Assessment Q1 2026"@en ;
    aigov:assessedAgainstPrinciple aigovrd:FairnessPrinciple,
                                   aigovrd:TransparencyPrinciple,
                                   aigovrd:AccountabilityPrinciple ;
    aigov:assessmentResult "Conditional — fairness remediation required"@en ;
    aigov:assessmentDate "2026-03-15"^^xsd:date ;
    aigov:assessedBy :AIEthicsBoard ;
    aigov:assessmentFindings '''Demographic parity gap of 3.2% exceeds the 2%
organizational threshold. Model shows higher false positive rates for
transactions from certain geographic regions.'''@en ;
    aigov:remediationAction '''Retrain model with geographically balanced dataset.
Implement post-processing calibration. Reassess within 60 days.'''@en .

:FraudDetectionAISystem aigov:hasConformityAssessment :FraudConformityAssessment .

## Bias assessment
:FraudBiasAssessment a aigov:BiasAssessment ;
    skos:prefLabel "Fraud Detection Bias Assessment — Geographic Fairness"@en ;
    aigov:assessedAgainstPrinciple aigovrd:FairnessPrinciple ;
    aigov:assessmentResult "Conditional — geographic bias detected"@en ;
    aigov:assessmentDate "2026-03-10"^^xsd:date ;
    aigov:assessedBy :FraudDataScientist ;
    aigov:assessmentFindings '''False positive rate for transactions originating
from Eastern European countries is 4.1% vs 1.8% global average.
Root cause: training data overrepresents Western European transaction
patterns.'''@en ;
    aigov:remediationAction '''Augment training data with balanced geographic
representation. Apply fairness-aware regularization during training.'''@en .

:FraudDetectionAISystem aigov:hasBiasAssessment :FraudBiasAssessment .

## Explainability report
:FraudExplainabilityReport a aigov:ExplainabilityReport ;
    skos:prefLabel "Fraud Detection Explainability Report"@en ;
    skos:definition '''SHAP-based feature importance analysis for the fraud detection
model. Provides both global explanations (which features matter most across
all predictions) and local explanations (why a specific transaction was
flagged).'''@en .

:FraudDetectionAISystem aigov:hasExplainabilityReport :FraudExplainabilityReport .
```

### Step 5: Define Human Oversight

Attach a human oversight plan to record who intervenes, under what conditions, and how escalation works:

```turtle
:FraudOversightPlan a aigov:HumanOversightPlan ;
    skos:prefLabel "Fraud Detection Human Oversight Plan"@en ;
    aigov:oversightMode aigovrd:HumanOnTheLoop ;
    aigov:oversightResponsible :FraudAnalystTeam ;
    aigov:escalationProcedure '''Transactions flagged with confidence > 0.95 are
automatically blocked. Transactions with confidence 0.7-0.95 are queued
for human review. Fraud analysts review queued transactions within 30
minutes during business hours.'''@en ;
    aigov:interventionConditions '''Human intervention required when: (1) false positive
rate exceeds 3% for any geographic region, (2) model drift alert triggers,
(3) customer complaint about wrongful blocking.'''@en .

:FraudDetectionAISystem aigov:hasHumanOversightPlan :FraudOversightPlan .
```

### Step 6: Validate with SHACL

Validate the model against the AI governance shapes, `extensions/ai-governance/ai-governance-shapes.ttl`, with the
core shapes (`core/core-shapes.ttl`), to check governance compliance.

The shapes enforce rules like:

- Every AI system must have a risk classification
- Every risk classification must have a rationale and a risk level
- High-risk AI systems must have conformity assessments, bias assessments, and human oversight plans
- Every conformity assessment must reference at least one principle and have a result
- Every human oversight plan must specify an oversight mode and a responsible stakeholder

---

## The Extension in Detail

### Element Types

| Element | Description |
|---------|-------------|
| [`aigov:AISystem`](https://meta.linked.archi/ai-governance/onto#AISystem){:target="_blank"} | Governance wrapper around ML components — the unit of governance |
| [`aigov:RiskClassification`](https://meta.linked.archi/ai-governance/onto#RiskClassification){:target="_blank"} | Risk level assignment with rationale and date |
| [`aigov:ConformityAssessment`](https://meta.linked.archi/ai-governance/onto#ConformityAssessment){:target="_blank"} | Formal assessment against regulatory requirements |
| [`aigov:BiasAssessment`](https://meta.linked.archi/ai-governance/onto#BiasAssessment){:target="_blank"} | Assessment of bias in data, model, or deployment |
| [`aigov:ExplainabilityReport`](https://meta.linked.archi/ai-governance/onto#ExplainabilityReport){:target="_blank"} | Documentation of how AI decisions can be explained |
| [`aigov:HumanOversightPlan`](https://meta.linked.archi/ai-governance/onto#HumanOversightPlan){:target="_blank"} | Plan for human oversight with mode, roles, and escalation |
| [`aigov:AIGovernancePolicy`](https://meta.linked.archi/ai-governance/onto#AIGovernancePolicy){:target="_blank"} | Organizational policy governing AI development |
| [`aigov:AIIncident`](https://meta.linked.archi/ai-governance/onto#AIIncident){:target="_blank"} | Record of an AI system incident |
| [`aigov:TransparencyRecord`](https://meta.linked.archi/ai-governance/onto#TransparencyRecord){:target="_blank"} | Disclosure documentation for users and affected persons |
| [`aigov:DataGovernanceRecord`](https://meta.linked.archi/ai-governance/onto#DataGovernanceRecord){:target="_blank"} | Data governance measures for training/evaluation data |

### Reference Data

**EU AI Act Risk Levels:** `UnacceptableRisk`, `HighRisk`, `LimitedRisk`, `MinimalRisk`

**AI Principles (OECD + EU):** `FairnessPrinciple`, `TransparencyPrinciple`,
`AccountabilityPrinciple`, `SafetyPrinciple`, `PrivacyPrinciple`,
`HumanAgencyPrinciple`, `SocialWellbeingPrinciple`

**Human Oversight Modes:** `HumanInTheLoop`, `HumanOnTheLoop`, `HumanInCommand`

### Concerns

| Concern | Description |
|---------|-------------|
| [`aigov:RegulatoryComplianceConcern`](https://meta.linked.archi/ai-governance/onto#RegulatoryComplianceConcern){:target="_blank"} | Compliance with EU AI Act, GDPR, sector regulations |
| [`aigov:AIAccountabilityConcern`](https://meta.linked.archi/ai-governance/onto#AIAccountabilityConcern){:target="_blank"} | Clear assignment of responsibility for AI behaviour |
| [`aigov:AITransparencyConcern`](https://meta.linked.archi/ai-governance/onto#AITransparencyConcern){:target="_blank"} | Disclosure of AI capabilities and limitations |
| [`aigov:HumanOversightConcern`](https://meta.linked.archi/ai-governance/onto#HumanOversightConcern){:target="_blank"} | Appropriate human control over AI decisions |

### Viewpoints

| Viewpoint | Targets | Concerns | View Type |
|-----------|---------|----------|-----------|
| [**AI Governance Overview**](https://meta.linked.archi/ai-governance/onto#AIGovernanceOverviewViewpoint){:target="_blank"} | Ethics Officer | Regulatory compliance, accountability | [Catalog](https://meta.linked.archi/core#Catalog){:target="_blank"}, [Matrix](https://meta.linked.archi/core#Matrix){:target="_blank"} |
| [**AI Risk Assessment**](https://meta.linked.archi/ai-governance/onto#AIRiskAssessmentViewpoint){:target="_blank"} | Ethics Officer, [Data Scientist](https://meta.linked.archi/ml-systems/onto#DataScientist){:target="_blank"} | Regulatory compliance, human oversight | [Matrix](https://meta.linked.archi/core#Matrix){:target="_blank"}, [Catalog](https://meta.linked.archi/core#Catalog){:target="_blank"} |
| [**AI Transparency & Disclosure**](https://meta.linked.archi/ai-governance/onto#AITransparencyViewpoint){:target="_blank"} | Ethics Officer | Transparency | [Catalog](https://meta.linked.archi/core#Catalog){:target="_blank"} |
| [**AI Incident Tracking**](https://meta.linked.archi/ai-governance/onto#AIIncidentViewpoint){:target="_blank"} | Ethics Officer, [ML Engineer](https://meta.linked.archi/ml-systems/onto#MLEngineer){:target="_blank"} | Accountability, compliance | [Catalog](https://meta.linked.archi/core#Catalog){:target="_blank"} |

---

## Composing with Other Extensions

### AI Governance + ML Systems

This is the primary composition. The AI governance extension adds the governance layer
on top of the ML Systems technical layer:

```mermaid
flowchart TD
    subgraph aigov["AI Ethics & Governance (aigov:)"]
        AG["Risk classification, conformity assessment,<br/>bias assessment, human oversight, incidents"]
    end
    subgraph mlsys["ML-Enabled Systems (mlsys:)"]
        ML["Models, datasets, pipelines, serving, monitoring"]
    end
    subgraph core["arch:core"]
        C["Elements, relationships, viewpoints, governance"]
    end

    aigov --> mlsys --> core
```

### AI Governance + Architecture Decisions

Governance choices become traceable decisions:

```turtle
:ADR-AIGovernanceFramework a ad:Decision ;
    skos:prefLabel "ADR-051: Adopt EU AI Act compliance framework"@en ;
    ad:justification '''The EU AI Act requires formal risk classification and
conformity assessment for high-risk AI systems. Our fraud detection and
credit scoring systems fall under Annex III. We adopt the Linked.Archi
AI Governance extension as the formal framework.'''@en ;
    ad:influencedByForce :Force-RegulatoryCompliance, :Force-ReputationRisk ;
    arch:refines :FraudDetectionAISystem, :CreditScoringAISystem .
```

### AI Governance + ArchiMate

AI systems can be linked to ArchiMate application components:

```turtle
:FraudScoringService a am:ApplicationService ;
    skos:prefLabel "Fraud Scoring Service"@en ;
    am:serves :PaymentAuthorizationProcess .

:FraudModelServer mlsys:integratesWith :FraudScoringService .
## The governance wrapper covers the full chain
:FraudDetectionAISystem aigov:wrapsServingInfra :FraudModelServer .
```

---

## SPARQL Queries

### Which AI systems are high-risk and lack conformity assessments?

```sparql
PREFIX aigov:   <https://meta.linked.archi/ai-governance/onto#>
PREFIX aigovrd: <https://meta.linked.archi/ai-governance/reference-data#>

SELECT ?system ?label WHERE {
    ?system a aigov:AISystem ;
            skos:prefLabel ?label ;
            aigov:hasRiskClassification ?rc .
    ?rc aigov:classifiedAs aigovrd:HighRisk .
    FILTER NOT EXISTS { ?system aigov:hasConformityAssessment ?ca }
}
```

### What is the governance status of all AI systems?

```sparql
PREFIX aigov:   <https://meta.linked.archi/ai-governance/onto#>

SELECT ?system ?label ?riskLevel
       (COUNT(DISTINCT ?ca) AS ?conformityAssessments)
       (COUNT(DISTINCT ?ba) AS ?biasAssessments)
       (BOUND(?hop) AS ?hasOversightPlan)
WHERE {
    ?system a aigov:AISystem ;
            skos:prefLabel ?label ;
            aigov:hasRiskClassification ?rc .
    ?rc aigov:classifiedAs ?riskLevel .
    OPTIONAL { ?system aigov:hasConformityAssessment ?ca }
    OPTIONAL { ?system aigov:hasBiasAssessment ?ba }
    OPTIONAL { ?system aigov:hasHumanOversightPlan ?hop }
}
GROUP BY ?system ?label ?riskLevel ?hop
```

### Which ML models have bias assessments that need remediation?

```sparql
PREFIX aigov: <https://meta.linked.archi/ai-governance/onto#>
PREFIX mlsys: <https://meta.linked.archi/ml-systems/onto#>

SELECT ?model ?modelLabel ?result ?remediation WHERE {
    ?system aigov:wrapsMLModel ?model ;
            aigov:hasBiasAssessment ?ba .
    ?model skos:prefLabel ?modelLabel .
    ?ba aigov:assessmentResult ?result ;
        aigov:remediationAction ?remediation .
    FILTER(CONTAINS(?result, "Conditional") || CONTAINS(?result, "Fail"))
}
```

### Which AI systems have had incidents?

```sparql
PREFIX aigov: <https://meta.linked.archi/ai-governance/onto#>

SELECT ?system ?label ?incidentDate ?severity ?description WHERE {
    ?system a aigov:AISystem ;
            skos:prefLabel ?label ;
            aigov:hasIncident ?incident .
    ?incident aigov:incidentDate ?incidentDate ;
              aigov:incidentSeverity ?severity ;
              aigov:incidentDescription ?description .
}
ORDER BY DESC(?incidentDate)
```

---

## Validation

### Syntax Validation

The extension's files in `extensions/ai-governance/` — the ontology, taxonomy, shapes, metamodel and
reference data — are syntax-checked with every other file in the repository on each push.

### SHACL Validation

Validate a model against `extensions/ai-governance/ai-governance-shapes.ttl`, with the core shapes.
This validates that:

- Every AI system has a risk classification with rationale
- High-risk systems have conformity assessments, bias assessments, and human oversight plans
- Every conformity assessment references principles and has a result
- Every human oversight plan specifies a mode and responsible stakeholder
- Every AI incident has a date, description, and severity

---

## References

- [EU AI Act — Regulation 2024/1689](https://eur-lex.europa.eu/eli/reg/2024/1689/oj)
- [OECD AI Principles](https://oecd.ai/en/ai-principles)
- [EU Ethics Guidelines for Trustworthy AI](https://digital-strategy.ec.europa.eu/en/library/ethics-guidelines-trustworthy-ai)
- [ISO/IEC 42001:2023 — AI Management System](https://www.iso.org/standard/81230.html)
- [NIST AI Risk Management Framework](https://www.nist.gov/itl/ai-risk-management-framework)
- [Gartner 2025 Leadership Vision for EA](https://timoelliott.com/blog/2025/02/5-things-enterprise-architects-are-doing-wrong-and-what-they-should-do-about-it.html)
- [ML-Enabled Systems Practice Guide](ml-enabled-systems-practice-guide.md) — Companion guide for the technical ML layer
- [Gartner 2025 Extensions](gartner2025-extensions.md) — Cross-extension composition and queries
