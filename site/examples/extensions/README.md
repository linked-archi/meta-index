# Extension Examples

Practical model data demonstrating the three core extensions. Each file is a self-contained
architecture model that imports the relevant extension ontology and creates instances of its
classes and properties.

These examples use the **current** Linked.Archi conventions (three-declaration qualified
relationships, `skos:prefLabel`, no punning). For legacy patterns, see `../basic/`.

| File | Extension | What it demonstrates |
|------|-----------|---------------------|
| `decisions-example.ttl` | Architecture Decisions (`ad:`) | Decision record with issue, forces, options, QAS, and element impact |
| `processes-example.ttl` | Architecture Processes (`ap:`) | Governance process with activities, tasks, roles, milestones, and deliverables |
| `ref-arch-example.ttl` | Reference Architecture (`refa:`) | Pattern with tactics, building blocks, and quality attribute links |
| `combined-example.ttl` | All three extensions | Cross-extension scenario: a governance process produces a decision that selects a pattern |

## Running SPARQL Queries

Load any example into a triplestore or use Apache Jena's `arq`:

```bash
# List all decisions and their selected options
arq --data=examples/extensions/decisions-example.ttl \
    --data=extensions/arch-decision/arch-decision-onto.ttl \
    --data=core/core-onto.ttl \
    --query=- <<'EOF'
PREFIX ad:   <https://meta.linked.archi/arch-decision#>
PREFIX skos: <http://www.w3.org/2004/02/skos/core#>

SELECT ?decision ?label ?option ?optionLabel WHERE {
    ?decision a ad:Decision ;
              skos:prefLabel ?label ;
              ad:hasSelectedOption ?option .
    ?option skos:prefLabel ?optionLabel .
}
EOF
```
