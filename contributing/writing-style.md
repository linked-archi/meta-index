# Writing Style Conventions

Language and writing style conventions for all documentation in these repositories.

## Language

- Use **British English with Oxford spelling** throughout all prose.
- **`-ize`/`-ization` (Oxford), not `-ise`/`-isation`** — but only for words where `-ize` is a genuine suffix: organize, realize, recognize, categorize, organization, realization. This is the Oxford/OED convention and is correct British English (not an Americanism).
  - **Exception — words that are always `-ise` everywhere:** a closed set of words end in `-ise` in every variety of English (including American), because there the `-ise` is part of the root, not a suffix. These never take `-ize`: advise, comprise, exercise, supervise, otherwise, enterprise, surprise, disguise, revise, devise, arise.
  - **Quick test:** if removing `-ise`/`-ize` leaves a meaningful root that means "to make/become" (organ → organize, real → realize), use `-ize`. If it leaves no standalone root (compr-, adv-, surpr-), keep `-ise`.
- **`-our`, not `-or`:** behaviour, colour, favour, honour, labour, neighbour.
- **Double `-ll-`, not single:** modelling, modelled, modeller, labelling, labelled, cancelled, travelled, signalling.
- **`-re`, not `-er`:** centre, centred, fibre, metre (the unit). Leave "parameter", "diameter", "perimeter" — already the same.
- **`-ogue`, not `-og`:** catalogue, dialogue, analogue.
- **`-ce` nouns:** licence (noun), defence, offence, practice (noun) / practise (verb).
- **Keep "program"** when it refers to computer software — British English uses "program" for software, "programme" only for schedules/broadcasts.

### Applies to prose only — never change

- Anything inside fenced code blocks (```) or `inline code`.
- IRIs, URLs, namespaces, and prefixed names (`am:`, `arch:`, `bs:`, etc.).
- File paths and filenames (e.g. `modelingLanguages/`, `modeling-guide.md`, `catalog-info.yaml`).
- OWL/RDF/SKOS/SHACL identifiers even when mentioned in prose (e.g. `am:BehaviorElement`, `arch:Catalog`, `am:BehaviorAspect`). ArchiMate 3.2's ontology uses `Behavior` in class names while 4.0 uses `Behaviour` — match the identifier exactly.
- Proper nouns and official product/standard names (e.g. "Google Cloud Knowledge Catalog", "NASA Software Catalog").

## Tone

- Direct, concise, professional.
- Practitioner-oriented — write for architects and engineers, not academics.
- Show, don't tell. Use concrete examples over abstract claims.
- Avoid superlatives and marketing language.

## Numbers

- Do not hardcode counts of modules, languages, or frameworks in prose (e.g., "nine modeling languages"). These change as the repositories grow. Use "multiple" or list them without counting.
- Exception: counts that are fixed properties of external standards (e.g., "62 element types" in ArchiMate 3.2, "6×6 matrix" in Zachman) are fine — they won't change.

## Links

- Link to other doc articles using relative paths.
- Link to semantic asset documentation using full `https://meta.linked.archi/` IRIs.
- Link to design decisions using anchors: `[DD-N](design-decisions.md#dd-n-slug)`.
