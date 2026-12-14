# Custom Metamodel Example — Cloud Platform Architecture

A complete, working example of a custom metamodel that extends ArchiMate 4.0 with
cloud platform concepts. Follows the 8 steps from the
[Build Your Own Metamodel](../../doc/practice/build-your-own-metamodel.md) guide.

## Files

| File | Step | What it demonstrates |
|------|------|---------------------|
| `cloudplatform-onto.ttl` | Step 1 | Custom elements (Microservice, API, MessageBroker, Container) extending ArchiMate 4.0, custom properties, three-declaration relationships |
| `cloudplatform-metamodel.ttl` | Step 2 | Metamodel manifest linking all resources |
| `cloudplatform-tax.ttl` | Step 3 | SKOS taxonomy for palette grouping (Runtime, Data, Integration, Observability) |
| `cloudplatform-shapes.ttl` | Step 4 | SHACL validation — required properties, relationship constraints, governance rules |
| `cloudplatform-viewpoints.ttl` | Step 5 | 4 viewpoints (Service Dependency, Deployment, Data Flow, Platform Overview) |
| `cloudplatform-deliverable-templates.ttl` | Step 6 | 2 deliverable templates with SPARQL queries |
| `cloudplatform-notation.ttl` | Step 7 | Default notation set — each custom element type drawn as its ArchiMate 4.0 parent type with what differs (`arch-vis:basedOn`), and the custom relationships' lines |
| `notation-board/cloudplatform-notation-board.ttl` | Step 7 | Alternative notation set for the board — application components, and the custom kinds of them, in grey |
| `cloudplatform-reference-data.ttl` | Step 8 | Controlled vocabularies (resilience levels, deployment strategies, service tiers) |
| `cloudplatform-presentation-contexts.ttl` | Step 8 | Presentation contexts (Engineering, Board), each picking its notation set |
| `templates/service-catalog.md.hbs` | Step 6 | Handlebars template for the Service Catalog document |
| `templates/deployment-guide.md.hbs` | Step 6 | Handlebars template for the Deployment Guide |
| `example-model.ttl` | — | A sample model using the custom metamodel (5 microservices, relationships, quality measures) |

## How to Use

1. Load all `.ttl` files into a triplestore (e.g., Oxigraph, Fuseki)
2. Validate with SHACL: `.scripts/validate.sh --shacl example-model.ttl cloudplatform-shapes.ttl`
3. Query with SPARQL (see examples below)
4. Generate documents using the deliverable templates

## Quick SPARQL Examples

```bash
# List all microservices with their resilience level
arq --data=example-model.ttl --data=cloudplatform-onto.ttl --query=- <<'EOF'
PREFIX cp: <https://meta.linked.archi/examples/cloudplatform/onto#>
PREFIX skos: <http://www.w3.org/2004/02/skos/core#>

SELECT ?service ?label ?resilience WHERE {
    ?service a cp:Microservice ;
             skos:prefLabel ?label ;
             cp:resilienceLevel ?resilience .
} ORDER BY ?label
EOF
```
