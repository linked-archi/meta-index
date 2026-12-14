# EA-as-a-Service Worked Example — Acme Corp

A complete worked example demonstrating the EA-as-a-Service extension. Models a 4-person
EA team at a mid-size financial services company operating as an internal consultancy.

## What This Example Covers

| Aspect | Content |
|--------|---------|
| **Service catalog** | 6 services (Architecture Review, Portfolio Assessment, Impact Analysis, Target State Design, Technology Radar, Onboarding Consultation) with SLEs |
| **EA capabilities** | 8 team capabilities with proficiency levels |
| **Stakeholders** | 4 EA team members + 5 business/IT stakeholders |
| **Engagement 1** | Completed target-state design — satisfaction score 5/5 |
| **Engagement 2** | In-progress portfolio assessment |
| **Engagement 3** | Completed architecture review — satisfaction score 3/5 (mixed feedback) |
| **Engagement 4** | Declined request (capability gap) — with rationale |
| **Engagement 5** | Quick onboarding consultation — satisfaction score 4/5 |
| **Maturity assessment** | Level 3 (Defined) with gap analysis and improvement plan |
| **Decision tracing** | Engagement 1 outcome linked to ADR-042 |

## SPARQL Queries

Load the example and run queries:

```bash
# Average satisfaction per service type
arq --data=examples/ea-service/ea-service-example.ttl \
    --data=extensions/ea-service/ea-service-onto.ttl \
    --data=extensions/ea-service/ea-service-reference-data.ttl \
    --data=core/core-onto.ttl \
    --query=- <<'EOF'
PREFIX easvc: <https://meta.linked.archi/ea-service/onto#>
PREFIX skos:  <http://www.w3.org/2004/02/skos/core#>

SELECT ?serviceType (AVG(?score) AS ?avgSatisfaction) (COUNT(?eng) AS ?count) WHERE {
    ?service easvc:serviceType ?serviceType ;
             easvc:hasEngagement ?eng .
    ?eng easvc:hasOutcome ?outcome .
    ?outcome easvc:hasSatisfactionAssessment ?sat .
    ?sat easvc:hasSatisfactionScore ?score .
}
GROUP BY ?serviceType
ORDER BY DESC(?avgSatisfaction)
EOF
```

## Related Documentation

- [EA-as-a-Service Practice Guide](../../doc/practice/ea-service-practice-guide.md)
- [Gartner 2025 Extensions](../../doc/practice/gartner2025-extensions.md)
- [Extensions Guide](../../doc/guide/extensions-guide.md)
