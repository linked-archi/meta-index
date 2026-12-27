# Sensitive Data — What Must Never Enter These Repositories

Rules for keeping personal, employer-confidential and third-party proprietary content out of the
semantic assets, examples and documentation — with the sweep commands to verify it. Paths are those of
the assembled tree (see [AGENTS.md](../AGENTS.md)).

Everything here is public: `https://meta.linked.archi/` serves the assets, `llms.txt` advertises them to
AI crawlers, every `.ttl` is dereferenceable, and the repositories themselves are open. Treat every
tracked file as published, including the ones the site build ignores. Git history counts too — deleting
a file in a later commit does not unpublish it.

Three separate concerns, with different remedies. Do not collapse them.

| Concern | Example | Remedy |
| --- | --- | --- |
| Personal data | a real name, e-mail, phone number, photo, WebID of someone who did not consent | never commit; use a persona |
| Employer or client confidential material | internal hostnames, tenant IDs, an org chart, a real application landscape, an unredacted case study | never commit; abstract to a fictional organization |
| Third-party proprietary content | a paywalled standard, a member-only publication, someone's thesis PDF, vendor documentation text | cite it, do not vendor it; attribute quoted text and do not re-license it |

## Rule 1 — Reserved domains and fictional organizations only

Example models, `skos:example` snippets, documentation and diagrams use reserved or clearly fictional
identifiers, never a real organization's:

- `example.com`, `example.org`, `example.net`, `model.example.com`, `git.example.com` — reserved by
  [RFC 2606](https://www.rfc-editor.org/rfc/rfc2606) and safe by construction
- `https://meta.linked.archi/examples/{name}/` for example model namespaces
- invented brands for the modelled organization — `acme`, `payflow`, `nordfreight`, `meridian`,
  `atlas-bank`, `cloudplatform` are the ones already in use; reuse them rather than inventing more
- invented people — `jane.doe@example.org`, `marcus.reid@example.org` and the other personas in
  `examples/leanix-docs-example/` and `frameworks/TIME/examples/`

Naming a real vendor product in an example is fine — `Salesforce`, `S/4HANA`, `Kafka` are public products,
not confidential facts. Naming a real *customer* of one, or a real internal system, is not.

**Never commit:** `*.corp`, `*.internal`, `*.intranet`, `*.local` hostnames; SaaS tenant subdomains
(`<tenant>.atlassian.net`, `<tenant>.okta.com`, `<workspace>.leanix.net`); workspace UUIDs, fact sheet IDs,
Structurizr workspace numbers; anything that identifies a specific installation.

## Rule 2 — No credentials, ever, not even expired ones

No API keys, tokens, passwords, connection strings, PEM blocks or `.env` files. Where documentation must
mention one, instruct the reader to supply their own and show a placeholder:

```bash
# correct — the reader supplies the value
docker login registry.example.com -u <username> -p <your-token>
```

An expired or revoked credential is still a credential. Rotate it rather than committing it as an example.

## Rule 3 — Cite third-party sources, do not vendor them

The assets quote specifications heavily, and
[ontology-conventions](ontology-conventions.md) requires `skos:definition` to carry the exact formal
definition from the source. That obligation stops at short definitions, properly attributed. It is not a
licence to copy the document.

Attribution on the quoting resource, per DD-16 and DD-20:

```turtle
:MyElement
    skos:definition    "…the exact definition sentence from the specification…"@en ;
    dcterms:source     <https://publisher.example/spec#sec-my-element> ;
    prov:wasQuotedFrom <https://publisher.example/spec#sec-my-element> ;
.
```

And on the ontology header, where quoted text belongs to someone else, say so — `cc:license` describes the
modelling work, not the quoted definitions:

```turtle
<https://meta.linked.archi/mystandard#>
    cc:license          "http://creativecommons.org/licenses/by/4.0/" ;   # the modelling work
    dcterms:rightsHolder "International Organization for Standardization"@en ;
    dcterms:rights      '''Terms and definitions quoted from ISO/IEC NNNNN:YYYY remain the copyright of
ISO. They are quoted here for identification and alignment. The CC BY 4.0 licence covers the ontology
structure, IRIs and editorial notes, not the quoted definition text.'''@en ;
.
```

`frameworks/uaf/README.md` carries the trademark-notice form of the same idea. Follow it for any asset
aligned to a standard whose text is not openly licensed — the ISO alignments in `standards/`, and the
vendor alignments derived from SAP LeanIX, Backstage and Structurizr documentation.

**Say that the file is not the owner's.** Every Turtle file of a family that represents a named standard,
framework or product of somebody else carries a statement of non-endorsement: a `dcterms:rights` literal
with `@en`, on the subject that carries `cc:license`, on the line after the licence. The file's page on the
site shows it.

```turtle
    dcterms:rights                '''This document is not the official X documentation and is not endorsed by OWNER; the cc:license above covers the Linked.Archi modelling work only.'''@en ;
```

X is the standard's name as the file's title gives it, OWNER the organization or person the family's
sources name, or "its authors or rights holders" where they name no single owner. A file that has a
rights statement already takes the first half as the last sentence of that statement, not as a second
`dcterms:rights`. The EDGY files carry the first half only: their source is under the same ShareAlike
licence. Own work — Core, Basic, the extensions — carries none.

**Name the owner of the TOGAF trademark.** Every Turtle file about TOGAF, a mapping or an example
included, opens its `dcterms:rights` with "TOGAF is a registered trademark of The Open Group.", the form
that [The Open Group asks for](https://www.opengroup.org/trademarks). The mapping to ArchiMate names both
trademarks. A page with TOGAF in its title has the sentence in its text.

**No copies of third-party documents.** A specification, a vendor PDF or a tool's export of one is never
committed to any of the repositories, whatever the directory and whether or not the build reads it.
Published documents and asset literals cite the source — its document number and retrieval URL — never
a copy's path.

## Rule 4 — Anonymize case material properly

A case study drawn from real experience is fine once it names nothing: no organization, no system names, no
team names, no head counts or figures that identify the org. If removing the identifiers would leave the
case pointless, the case does not belong here.

## Rule 5 — Attribute yourself, not others

`dcterms:creator` carries the repository author, and the bibliographic authors of published works cited as
sources. It does not carry colleagues, reviewers or interviewees who have not agreed to be named in a public
dataset.

## The Sweep — run before publishing, and after any bulk import

Written for zsh and bash. Directory lists are spelled out because zsh does not word-split an unquoted
variable, so `$SCOPE` would be read as one path and the sweep would silently find nothing.

Run 1 to 6 in a tree that `build.py prepare` assembled: the sources of every published asset at their
paths, before the site build adds its copies and generated pages. Run 7 and 8 in each repository
changed: its README, its `module.json` and whatever else the build leaves out are public too, and the
`git ls-files … | xargs` form of 7 sweeps them with any of the patterns above it.

```bash
# 1. e-mail addresses
#    expected: only *@example.org personas. Among this repository's own files, also three upstream
#    authors' addresses inside site/.site-assets/comunica-bundle.js — their own MIT licence headers
#    in a vendored third-party bundle
grep -rIohE '[A-Za-z0-9._%+-]+@[A-Za-z0-9.-]+\.[A-Za-z]{2,}' \
  core extensions modelingLanguages frameworks standards crossmappings examples doc .site-root \
  | sort | uniq -c | sort -rn

# 2. credentials and provider token shapes — expect nothing
grep -rIniE '\b(api[_-]?key|apikey|secret|password|passwd|access[_-]?token|client[_-]?secret|private[_-]?key)s?\b' \
  core extensions modelingLanguages frameworks standards crossmappings examples doc .site-root
grep -rIonE 'AKIA[0-9A-Z]{16}|ghp_[A-Za-z0-9]{36}|glpat-[A-Za-z0-9_-]{20}|xox[baprs]-[A-Za-z0-9-]{10,}|eyJ[A-Za-z0-9_-]{20,}\.[A-Za-z0-9_-]{10,}' \
  core extensions modelingLanguages frameworks standards crossmappings examples doc .site-root

# 3. internal hostnames and SaaS tenants
#    expected: nothing from the first; only vendor *documentation* hosts from the second
#    (docs-eam.leanix.net, www.leanix.net, docs.structurizr.com) — a tenant subdomain is the finding
grep -rIohE '[a-z0-9.-]+\.(corp|internal|intranet|local|lan|priv)\b' \
  core extensions modelingLanguages frameworks standards crossmappings examples doc .site-root
grep -rIohE '[a-z0-9-]+\.(atlassian\.net|okta\.com|sharepoint\.com|leanix\.net|onelogin\.com|servicenow\.com)' \
  core extensions modelingLanguages frameworks standards crossmappings examples doc .site-root

# 4. workspace / tenant identifiers — expect nothing
grep -rIohE '[0-9a-f]{8}-[0-9a-f]{4}-[0-9a-f]{4}-[0-9a-f]{4}-[0-9a-f]{12}' \
  core extensions modelingLanguages frameworks standards crossmappings examples doc

# 5. every host appearing in an IRI — read the list, every entry must be a public source or a reserved domain
grep -rIohE '<https?://[^/>]+' core extensions modelingLanguages frameworks standards crossmappings examples \
  | sed -E 's|<https?://||' | sort | uniq -c | sort -rn

# 6. attribution — expect only the repository author and cited bibliographic authors
grep -rIohE 'dcterms:(creator|contributor)[[:space:]]+[^;.]*' \
  core extensions modelingLanguages frameworks standards crossmappings examples | sort | uniq -c | sort -rn

# 7. employer leakage — substitute the domains in your own commit history
git log --format='%ae' | sort -u          # find the identities that have committed here
git ls-files -z | xargs -0 grep -IlniE 'your-employer\.com|\byour-employer\b'

# 8. vendored binaries — every hit is a licence question, not a size question
git ls-files | grep -iE '\.(pdf|docx|xlsx|pptx|vsd|vdx)$'
```

Non-text files need eyes, not grep. Before committing a screenshot, diagram export or spreadsheet, open it
and read it: a browser tab title, a sidebar, a tenant name in a URL bar or a stray cell of real data is the
usual way something identifiable escapes.

## When something has already been committed

State it plainly instead of quietly deleting the file. A tracked file that reached `origin` is public, and
the remedies differ — a fresh commit removes it from `HEAD` but not from history; credentials must be
rotated regardless; history rewriting affects everyone who cloned the repository and is the owner's
decision, not one to take unprompted.
