---
title: "Gartner 2025 Extensions — Practice Guide"
description: "Practice guide for the three Linked.Archi extensions addressing Gartner 2025 EA trends: AI Ethics & Governance, Financial Architecture, and EA-as-a-Service. Covers what each extension provides, how they compose, and cross-extension queries."
author: "Linked.Archi"
date: 2024-06-18
tags: [linked-archi, extensions, ai-governance, financial-architecture, ea-service, gartner-2025]
mainEntity: "https://meta.linked.archi/core#"
about:
  - "https://meta.linked.archi/core#"
  - "https://meta.linked.archi/arch-decision#"
  - "https://meta.linked.archi/arch-processes#"
  - "https://www.w3.org/ns/shacl#"
---

# Gartner 2025 Extensions — Practice Guide

## Background

The [Gartner 2025 — EA Diagnosis](gartner2025-ea-diagnosis.md) identified three gaps where Linked.Archi had partial coverage of Gartner's EA themes. Three extensions were built to close those gaps:

| Extension | Prefix | Addresses Theme | Key Classes |
|-----------|--------|----------------|-------------|
| AI Ethics & Governance | `aigov:` | T4 — AI Strategy & Governance | [AISystem](https://meta.linked.archi/ai-governance/onto#AISystem){:target="_blank"}, [RiskClassification](https://meta.linked.archi/ai-governance/onto#RiskClassification){:target="_blank"}, [ConformityAssessment](https://meta.linked.archi/ai-governance/onto#ConformityAssessment){:target="_blank"}, [BiasAssessment](https://meta.linked.archi/ai-governance/onto#BiasAssessment){:target="_blank"}, [HumanOversightPlan](https://meta.linked.archi/ai-governance/onto#HumanOversightPlan){:target="_blank"} |
| Financial Architecture | `fina:` | T5 — Financial Acumen | [CostModel](https://meta.linked.archi/financial-architecture/onto#CostModel){:target="_blank"}, [CostItem](https://meta.linked.archi/financial-architecture/onto#CostItem){:target="_blank"}, [InvestmentCase](https://meta.linked.archi/financial-architecture/onto#InvestmentCase){:target="_blank"}, [CostBenefitAnalysis](https://meta.linked.archi/financial-architecture/onto#CostBenefitAnalysis){:target="_blank"}, [Budget](https://meta.linked.archi/financial-architecture/onto#Budget){:target="_blank"} |
| EA-as-a-Service | `easvc:` | T1 — EA as Internal Consultancy | [EAService](https://meta.linked.archi/ea-service/onto#EAService){:target="_blank"}, [ServiceCatalog](https://meta.linked.archi/ea-service/onto#ServiceCatalog){:target="_blank"}, [ServiceEngagement](https://meta.linked.archi/ea-service/onto#ServiceEngagement){:target="_blank"}, [SatisfactionAssessment](https://meta.linked.archi/ea-service/onto#SatisfactionAssessment){:target="_blank"}, [EAMaturityAssessment](https://meta.linked.archi/ea-service/onto#EAMaturityAssessment){:target="_blank"} |

Each extension follows the standard Linked.Archi pattern: ontology, taxonomy (SKOS), SHACL shapes, metamodel manifest, and reference data. Each has a dedicated practice guide for detailed usage:

- [AI Ethics & Governance Practice Guide](ai-governance-practice-guide.md)
- [Financial Architecture Practice Guide](financial-architecture-practice-guide.md)
- [EA-as-a-Service Practice Guide](ea-service-practice-guide.md)

This document provides the cross-extension view — how the three compose with each other and with existing Linked.Archi modules.

---

## 1. Extension Summaries

### 1.1 AI Ethics & Governance (`aigov:`)

**Namespace:** `https://meta.linked.archi/ai-governance/onto#`
**Imports:** `arch:core`
**Artifacts:** [`extensions/ai-governance/`](https://meta.linked.archi/ai-governance/) — [`onto`](https://meta.linked.archi/ai-governance/onto/ontology.ttl) · [`tax`](https://meta.linked.archi/ai-governance/tax/ontology.ttl) · [`shapes`](https://meta.linked.archi/ai-governance/shapes/ontology.ttl) · [`metamodel`](https://meta.linked.archi/ai-governance/metamodel/ontology.ttl) · [`reference-data`](https://meta.linked.archi/ai-governance/reference-data/ontology.ttl)

Provides vocabulary for managing AI system governance — risk classification (EU AI Act), conformity assessment, bias assessment, explainability documentation, human oversight plans, governance policies, incident tracking, and transparency records.

**Reference data:** 4 EU AI Act risk levels (Unacceptable, High, Limited, Minimal), 7 AI principles (OECD + EU), 3 human oversight modes (Human-in-the-Loop, Human-on-the-Loop, Human-in-Command).

**Viewpoints:** AI Governance Overview, AI Risk Assessment, AI Transparency & Disclosure, AI Incident Tracking.

**SHACL enforcement:** Every AI system must have a risk classification. High-risk systems must have conformity assessments, bias assessments, and human oversight plans. Every conformity assessment must reference principles and have a result.

### 1.2 Financial Architecture (`fina:`)

**Namespace:** `https://meta.linked.archi/financial-architecture/onto#`
**Imports:** `arch:core`
**Artifacts:** [`extensions/financial-architecture/`](https://meta.linked.archi/financial-architecture/) — [`onto`](https://meta.linked.archi/financial-architecture/onto/ontology.ttl) · [`tax`](https://meta.linked.archi/financial-architecture/tax/ontology.ttl) · [`shapes`](https://meta.linked.archi/financial-architecture/shapes/ontology.ttl) · [`metamodel`](https://meta.linked.archi/financial-architecture/metamodel/ontology.ttl) · [`reference-data`](https://meta.linked.archi/financial-architecture/reference-data/ontology.ttl)

Makes cost a queryable dimension of the architecture knowledge graph. Provides TCO models, cost allocation to capabilities and value streams, investment case tracking (Run/Grow/Transform), cost-benefit analysis for decision options, budgets, and FinOps cloud cost management.

**Reference data:** 10 cost categories (License, Infrastructure, Labor, Support, Integration, Compliance, Opportunity, Technical Debt Interest, Training, Decommissioning), 3 investment types (Run, Grow, Transform), 4 cost periods.

**Viewpoints:** Cost Overview, Investment Portfolio, Technical Debt Landscape, Cloud FinOps.

**SHACL enforcement:** Every cost model must have a currency and at least one cost item. Every investment case must have a type and amount. Every CBA must have estimated cost, benefit, and currency.

### 1.3 EA-as-a-Service (`easvc:`)

**Namespace:** `https://meta.linked.archi/ea-service/onto#`
**Imports:** `arch:core`
**Artifacts:** [`extensions/ea-service/`](https://meta.linked.archi/ea-service/) — [`onto`](https://meta.linked.archi/ea-service/onto/ontology.ttl) · [`tax`](https://meta.linked.archi/ea-service/tax/ontology.ttl) · [`shapes`](https://meta.linked.archi/ea-service/shapes/ontology.ttl) · [`metamodel`](https://meta.linked.archi/ea-service/metamodel/ontology.ttl) · [`reference-data`](https://meta.linked.archi/ea-service/reference-data/ontology.ttl)
**Worked example:** [`examples/ea-service/ea-service-example.ttl`](https://meta.linked.archi/examples/ea-service/ea-service-example.ttl)

Models the EA function as an internal management consultancy. Provides service catalogues, service requests, engagement tracking, outcome measurement, stakeholder satisfaction, EA capability portfolios, and maturity assessment.

**Reference data:** 10 EA service types (Architecture Review, Technology Radar, Portfolio Assessment, Target State Design, Standards Guidance, Impact Analysis, Modernization Planning, AI Readiness Assessment, Compliance Validation, Onboarding Consultation), 6 engagement statuses, 5 maturity levels (Gartner-aligned).

**Viewpoints:** EA Service Catalog, Engagement Tracking, EA Capability Portfolio, EA Maturity Assessment, Stakeholder Satisfaction.

**SHACL enforcement:** Every service must have a type and label. Every engagement must have an assigned architect and status. Every satisfaction score must be 1–5. Every maturity assessment must assign a level.

---

## 2. How the Extensions Compose

The three extensions are independent — each imports only `arch:core` and can be used standalone. But they are designed to compose with each other and with existing Linked.Archi modules.

### 2.1 Composition Diagram

```mermaid
flowchart TD
    easvc["<b>EA-as-a-Service (easvc:)</b><br/>Service catalog, engagements,<br/>satisfaction, maturity"]
    ad["<b>Architecture Decisions (ad:)</b><br/>Decisions, forces, options<br/><i>← existing extension</i>"]
    fina["<b>Financial Architecture (fina:)</b><br/>TCO, CBA, ROI"]
    aigov["<b>AI Ethics & Governance (aigov:)</b><br/>Risk, bias, oversight"]
    time["<b>TIME Framework</b><br/>Portfolio rationalization<br/><i>← existing</i>"]
    core["<b>arch:core</b><br/>+ ArchiMate + C4 + Backstage + BPMN + TOGAF"]

    easvc -->|"easvc:influencedDecision<br/>easvc:producedDeliverable"| ad
    ad -->|"fina:hasCostBenefitAnalysis<br/>ad:influencedByForce"| fina & aigov & time
    fina -->|"fina:hasCostModel"| core
    aigov -->|"aigov:*"| core
    time -->|"timefw:*"| core
```

### 2.2 Key Composition Points

**EA-as-a-Service → Architecture Decisions:**
Every EA engagement that influences a decision creates a traceable link via `easvc:influencedDecision`. This answers: "Which EA engagements led to the most impactful architecture decisions?"

**Financial Architecture → Architecture Decisions:**
Every decision option can have a cost-benefit analysis via `fina:hasCostBenefitAnalysis`. This answers: "Which option has the best NPV?" and enables cost-informed decision making.

**Financial Architecture → TIME Framework:**
Cost models can be attached to [TIME-assessed](../guide/time/modeling-guide.md) applications via `fina:hasCostModel`. This answers: "What is the total migration cost for all Migrate-classified applications?"

**Financial Architecture → ArchiMate Capabilities:**
Cost models can be allocated to business capabilities via `fina:allocatedToCapability`. This answers: "What is the annual run cost per business capability?"

**AI Ethics & Governance → Architecture Decisions:**
AI governance choices become traceable decisions via `arch:refines`. This answers: "Which decisions shaped our AI governance framework?"

**EA-as-a-Service → Financial Architecture:**
Cost models can be attached to EA services to track the cost of delivering EA itself. This answers: "What does it cost to run the architecture review service?"

---

## 3. Cross-Extension Examples

### 3.1 Cost-Informed Architecture Decision

An EA engagement produces a target-state design. The decision options have cost-benefit analyses. The chosen option has an investment case.

```turtle
@prefix easvc:   <https://meta.linked.archi/ea-service/onto#> .
@prefix easvcrd: <https://meta.linked.archi/ea-service/reference-data#> .
@prefix fina:    <https://meta.linked.archi/financial-architecture/onto#> .
@prefix finard:  <https://meta.linked.archi/financial-architecture/reference-data#> .
@prefix ad:      <https://meta.linked.archi/arch-decision#> .
@prefix am:      <https://meta.linked.archi/archimate3/onto#> .
@prefix skos:    <http://www.w3.org/2004/02/skos/core#> .
@prefix :        <https://model.example.com/cross-ext#> .

## The system under discussion
:PaymentPlatform a am:ApplicationComponent ;
    skos:prefLabel "Payment Platform"@en .

## EA engagement that produced the target-state design
:Eng-PaymentTargetState a easvc:ServiceEngagement ;
    skos:prefLabel "Payment Platform Target State Design"@en ;
    easvc:engagementStatus easvcrd:Closed ;
    easvc:assignedArchitect :SeniorArchitect ;
    easvc:engagementFor :PaymentPlatform ;
    easvc:hasOutcome :Outcome-PaymentTargetState .

:Outcome-PaymentTargetState a easvc:ServiceOutcome ;
    easvc:influencedDecision :ADR-PaymentMigration ;
    easvc:outcomeDescription "Produced target-state architecture and influenced migration decision."@en .

## The decision with cost-informed options
:ADR-PaymentMigration a ad:Decision ;
    skos:prefLabel "ADR-042: Migrate Payment Platform to AWS"@en ;
    ad:hasOption :Option-AWS, :Option-Replatform, :Option-Tolerate ;
    ad:hasSelectedOption :Option-AWS .

:Option-AWS a ad:Option ;
    skos:prefLabel "Migrate to AWS EKS"@en ;
    fina:hasCostBenefitAnalysis [
        a fina:CostBenefitAnalysis ;
        fina:estimatedCost 650000.00 ;
        fina:estimatedBenefit 1100000.00 ;
        fina:netPresentValue 320000.00 ;
        fina:discountRate 0.08 ;
        fina:analysisHorizonYears 3 ;
        fina:cbaCurrency "EUR" ;
    ] .

:Option-Replatform a ad:Option ;
    skos:prefLabel "Replatform on-premises"@en ;
    fina:hasCostBenefitAnalysis [
        a fina:CostBenefitAnalysis ;
        fina:estimatedCost 180000.00 ;
        fina:estimatedBenefit 340000.00 ;
        fina:netPresentValue 110000.00 ;
        fina:discountRate 0.08 ;
        fina:analysisHorizonYears 3 ;
        fina:cbaCurrency "EUR" ;
    ] .

## Investment case for the selected option
:PaymentPlatform fina:hasInvestmentCase [
    a fina:InvestmentCase ;
    skos:prefLabel "Payment Platform Cloud Migration"@en ;
    fina:investmentType finard:TransformInvestment ;
    fina:investmentAmount 650000.00 ;
    fina:investmentCurrency "EUR" ;
    fina:projectedROI 35.0 ;
    fina:paybackPeriodMonths 18 ;
    fina:investmentStatus "approved" ;
] .
```

### 3.2 AI Governance with Cost Tracking

An AI system has both governance artifacts and a cost model — enabling queries that combine compliance status with financial impact.

```turtle
@prefix aigov:   <https://meta.linked.archi/ai-governance/onto#> .
@prefix aigovrd: <https://meta.linked.archi/ai-governance/reference-data#> .
@prefix fina:    <https://meta.linked.archi/financial-architecture/onto#> .
@prefix finard:  <https://meta.linked.archi/financial-architecture/reference-data#> .
@prefix skos:    <http://www.w3.org/2004/02/skos/core#> .
@prefix :        <https://model.example.com/cross-ext#> .

:CreditScoringAISystem a aigov:AISystem ;
    skos:prefLabel "Credit Scoring AI System"@en ;
    aigov:hasRiskClassification [
        a aigov:RiskClassification ;
        aigov:classifiedAs aigovrd:HighRisk ;
        aigov:classificationRationale "Credit scoring — Annex III, Section 5(b)"@en ;
        aigov:classificationDate "2026-01-15"^^xsd:date ;
    ] ;
    aigov:hasConformityAssessment [
        a aigov:ConformityAssessment ;
        aigov:assessedAgainstPrinciple aigovrd:FairnessPrinciple ;
        aigov:assessmentResult "Pass"@en ;
        aigov:assessmentDate "2026-02-01"^^xsd:date ;
    ] ;
    aigov:hasHumanOversightPlan [
        a aigov:HumanOversightPlan ;
        aigov:oversightMode aigovrd:HumanOnTheLoop ;
        aigov:oversightResponsible :CreditRiskTeam ;
    ] ;
    fina:hasCostModel [
        a fina:CostModel ;
        fina:currency "EUR" ;
        fina:tcoHorizonYears 3 ;
        fina:totalTCO 480000.00 ;
        fina:hasCostItem [
            a fina:CostItem ;
            fina:costCategory finard:InfrastructureCost ;
            fina:annualAmount 72000.00 ;
        ] , [
            a fina:CostItem ;
            fina:costCategory finard:ComplianceCost ;
            fina:annualAmount 45000.00 ;
            skos:note "Annual conformity assessment and bias audit costs"@en ;
        ] ;
    ] .
```

### 3.3 EA Service Delivery with Satisfaction and Cost

An EA service has a cost model (what it costs to deliver) and engagement outcomes with satisfaction scores.

```turtle
@prefix easvc:   <https://meta.linked.archi/ea-service/onto#> .
@prefix easvcrd: <https://meta.linked.archi/ea-service/reference-data#> .
@prefix fina:    <https://meta.linked.archi/financial-architecture/onto#> .
@prefix finard:  <https://meta.linked.archi/financial-architecture/reference-data#> .
@prefix skos:    <http://www.w3.org/2004/02/skos/core#> .
@prefix :        <https://model.example.com/cross-ext#> .

:ArchReviewService a easvc:EAService ;
    skos:prefLabel "Architecture Review Service"@en ;
    easvc:serviceType easvcrd:ArchitectureReview ;
    easvc:requiredCapability :CapArchimateModeling, :CapStakeholderFacilitation ;
    fina:hasCostModel [
        a fina:CostModel ;
        fina:currency "EUR" ;
        fina:hasCostItem [
            a fina:CostItem ;
            fina:costCategory finard:LaborCost ;
            fina:annualAmount 45000.00 ;
            skos:note "Estimated 0.25 FTE for architecture reviews (12 reviews/year)"@en ;
        ] ;
    ] .
```

---

## 4. Cross-Extension SPARQL Queries

### For each AI system: risk level, annual cost, and compliance status

```sparql
PREFIX aigov:   <https://meta.linked.archi/ai-governance/onto#>
PREFIX fina:    <https://meta.linked.archi/financial-architecture/onto#>

SELECT ?system ?label ?riskLevel
       (SUM(?amount) AS ?annualCost)
       (COUNT(DISTINCT ?ca) AS ?assessments)
WHERE {
    ?system a aigov:AISystem ;
            skos:prefLabel ?label ;
            aigov:hasRiskClassification ?rc .
    ?rc aigov:classifiedAs ?riskLevel .
    OPTIONAL {
        ?system fina:hasCostModel ?cm .
        ?cm fina:hasCostItem ?ci .
        ?ci fina:annualAmount ?amount .
    }
    OPTIONAL { ?system aigov:hasConformityAssessment ?ca }
}
GROUP BY ?system ?label ?riskLevel
```

### EA service delivery cost vs satisfaction

```sparql
PREFIX easvc: <https://meta.linked.archi/ea-service/onto#>
PREFIX fina:  <https://meta.linked.archi/financial-architecture/onto#>

SELECT ?service ?serviceLabel
       (SUM(?cost) AS ?annualDeliveryCost)
       (AVG(?score) AS ?avgSatisfaction)
       (COUNT(?eng) AS ?engagementCount)
WHERE {
    ?service a easvc:EAService ;
             skos:prefLabel ?serviceLabel .
    OPTIONAL {
        ?service fina:hasCostModel ?cm .
        ?cm fina:hasCostItem ?ci .
        ?ci fina:annualAmount ?cost .
    }
    OPTIONAL {
        ?service easvc:hasEngagement ?eng .
        ?eng easvc:hasOutcome ?outcome .
        ?outcome easvc:hasSatisfactionAssessment ?sat .
        ?sat easvc:hasSatisfactionScore ?score .
    }
}
GROUP BY ?service ?serviceLabel
```

### Which EA engagements influenced decisions with the highest NPV?

```sparql
PREFIX easvc: <https://meta.linked.archi/ea-service/onto#>
PREFIX fina:  <https://meta.linked.archi/financial-architecture/onto#>
PREFIX ad:    <https://meta.linked.archi/arch-decision#>

SELECT ?engagement ?engLabel ?decision ?decLabel ?npv WHERE {
    ?engagement a easvc:ServiceEngagement ;
                skos:prefLabel ?engLabel ;
                easvc:hasOutcome ?outcome .
    ?outcome easvc:influencedDecision ?decision .
    ?decision skos:prefLabel ?decLabel ;
              ad:hasSelectedOption ?option .
    ?option fina:hasCostBenefitAnalysis ?cba .
    ?cba fina:netPresentValue ?npv .
}
ORDER BY DESC(?npv)
```

### Investment portfolio by Run/Grow/Transform with EA engagement traceability

```sparql
PREFIX fina:   <https://meta.linked.archi/financial-architecture/onto#>
PREFIX easvc:  <https://meta.linked.archi/ea-service/onto#>

SELECT ?type (SUM(?amount) AS ?totalInvestment) (COUNT(?ic) AS ?count)
       (COUNT(DISTINCT ?eng) AS ?eaEngagements)
WHERE {
    ?element fina:hasInvestmentCase ?ic .
    ?ic fina:investmentType ?type ;
        fina:investmentAmount ?amount .
    OPTIONAL {
        ?eng a easvc:ServiceEngagement ;
             easvc:engagementFor ?element .
    }
}
GROUP BY ?type
```

---

## 5. Validation

All three extensions can be validated independently. Their files are syntax-checked with every other
file in the repository on each push, and a model is validated against each extension's shapes, with
the core shapes (`core/core-shapes.ttl`):

| Extension | Shapes |
|---|---|
| AI Ethics & Governance | [`extensions/ai-governance/ai-governance-shapes.ttl`](https://meta.linked.archi/ai-governance/shapes){:target="_blank"} |
| Financial Architecture | [`extensions/financial-architecture/financial-architecture-shapes.ttl`](https://meta.linked.archi/financial-architecture/shapes){:target="_blank"} |
| EA-as-a-Service | [`extensions/ea-service/ea-service-shapes.ttl`](https://meta.linked.archi/ea-service/shapes){:target="_blank"} |

---

## References

### Gartner 2025 Sources
- [Gartner 2025 — EA Diagnosis](gartner2025-ea-diagnosis.md) — Gap analysis that motivated these extensions
- [Enterprise Ontologies — Mandatory](../practice/enterprise-ontologies-mandatory.md) — Practice guide on the ontology mandate

### Extension Practice Guides
- [AI Ethics & Governance Practice Guide](ai-governance-practice-guide.md) — Detailed usage with EU AI Act alignment
- [Financial Architecture Practice Guide](financial-architecture-practice-guide.md) — TCO, CBA, FinOps, TIME composition
- [EA-as-a-Service Practice Guide](ea-service-practice-guide.md) — Service catalogue, engagements, maturity

### Worked Examples
- [`examples/ea-service/ea-service-example.ttl`](https://meta.linked.archi/examples/ea-service/ea-service-example.ttl) — Acme Corp EA function (EA-as-a-Service)

### External References
- [EU AI Act — Regulation 2024/1689](https://eur-lex.europa.eu/eli/reg/2024/1689/oj)
- [OECD AI Principles](https://oecd.ai/en/ai-principles)
- [FinOps Foundation — Framework](https://www.finops.org/framework/)
- [Gartner EA Services Predictions for 2025 and Beyond](https://www.gartner.com/en/webinar/719451)
- [Gartner Leadership Vision for Enterprise Architecture 2025](https://www.gartner.com/en/documents/5933807)
