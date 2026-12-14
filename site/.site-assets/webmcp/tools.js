// WebMCP tools for meta.linked.archi.
//
// WebMCP (https://webmachinelearning.github.io/webmcp/) lets a page register
// JavaScript functions as tools that an AI agent working in the browser can
// discover and call. .scripts/build-webmcp.py copies this file to
// /webmcp/tools.js and adds it to every page the site publishes: the WIDOCO and
// docgen asset pages, the MkDocs documentation and the root index.
//
//   search_terms  find classes, properties, concepts, shapes, individuals
//   get_term      one term in full: hierarchy, relationships, shapes, mappings
//   list_assets   the published ontologies, shapes, taxonomies, metamodels…
//   get_asset     one asset: namespace, downloads, contents, metamodel parts
//   search_docs   find sections of the guides under /docs/
//   read_doc      a documentation page's text, by section or in chunks
//   open_page     show a term, an asset or a page to the reader
//
// Terms and assets come from /webmcp/index.json, which build-webmcp.py derives
// from the Turtle the site serves; the documentation search reads the MkDocs
// search index. Both are fetched on first use, not on page load.
//
// Nothing happens where the browser does not expose the API. In 2026 that is
// Chrome with the origin trial token build-webmcp.py adds when
// WEBMCP_ORIGIN_TRIAL_TOKEN is set, or with chrome://flags/#enable-webmcp-testing.
//
// Only the imperative API is used, never the declarative form attributes.
// Chrome 150 and 151 crash when one page mixes the two under a DOM-swapping
// router; MkDocs here runs without instant navigation, but a single API rules
// the question out.
//
// Conventions the tools keep, because an agent depends on them:
//   - Bad input is answered, not thrown. A thrown error reaches the agent as a
//     bare UnknownError, so problems come back as { error, hint } to act on.
//   - Answers stay small. Chrome's guidance is about 1.5K characters per
//     result: terms are referred to by prefixed name, lists are capped with a
//     total, and long text is paged with offset and nextOffset.
//   - URLs in answers are absolute, on the host serving this page.

const modelContext = document.modelContext ?? navigator.modelContext;

// The site root, derived from this script's own URL (/webmcp/tools.js), so the
// tools work wherever the site is served, including a mirror under a sub-path.
const SITE_ROOT = new URL("../", import.meta.url);
// Where term and asset IRIs live. Inputs naming it are mapped onto SITE_ROOT.
const CANONICAL = "https://meta.linked.archi/";
// build-webmcp.py puts a hash of the data in this script's URL; passing it on
// keeps the data fetches in step with the deploy despite long cache lifetimes.
const VERSION = new URL(import.meta.url).searchParams.get("v") || "";

function dataUrl(path) {
  const url = new URL(path, SITE_ROOT);
  if (VERSION) url.searchParams.set("v", VERSION);
  return url.href;
}

const siteUrl = (path) => new URL(String(path).replace(/^\/+/, ""), SITE_ROOT).href;

// ── Data ────────────────────────────────────────────────────────────────────

const cache = new Map();

function once(key, load) {
  if (!cache.has(key)) {
    const promise = load();
    // A failed load is forgotten so the next call retries it.
    promise.catch(() => cache.delete(key));
    cache.set(key, promise);
  }
  return cache.get(key);
}

function fetchOk(url, accept) {
  return fetch(url, { headers: { Accept: accept } }).then((response) => {
    if (!response.ok) throw new Error(`${new URL(url).pathname} returned HTTP ${response.status}`);
    return response;
  });
}

const loadIndex = () =>
  once("index", () =>
    fetchOk(dataUrl("webmcp/index.json"), "application/json")
      .then((r) => r.json())
      .then(prepareIndex)
  );

const loadDocs = () =>
  once("docs", () =>
    fetchOk(dataUrl("docs/search/search_index.json"), "application/json")
      .then((r) => r.json())
      .then(prepareDocs)
  );

// Wraps a tool body so a data file that will not load becomes an answer the
// agent can act on rather than an opaque failure.
function guarded(body) {
  return async (input = {}, options) => {
    try {
      return await body(input || {}, options);
    } catch (err) {
      return { error: `The site data could not be loaded: ${err?.message || err}.`, hint: "Try again shortly." };
    }
  };
}

// ── Names ───────────────────────────────────────────────────────────────────

const WELL_KNOWN = {
  "http://www.w3.org/1999/02/22-rdf-syntax-ns#": "rdf",
  "http://www.w3.org/2000/01/rdf-schema#": "rdfs",
  "http://www.w3.org/2002/07/owl#": "owl",
  "http://www.w3.org/2001/XMLSchema#": "xsd",
  "http://www.w3.org/2004/02/skos/core#": "skos",
  "http://purl.org/dc/terms/": "dcterms",
  "http://www.w3.org/ns/shacl#": "sh",
  "http://www.w3.org/ns/prov#": "prov",
  "http://xmlns.com/foaf/0.1/": "foaf",
  "https://schema.org/": "schema",
  "http://schema.org/": "schema"
};

const localName = (iri) => iri.slice(Math.max(iri.lastIndexOf("#"), iri.lastIndexOf("/")) + 1);

// ── Text matching ───────────────────────────────────────────────────────────

const STOPWORDS = new Set(
  ("a an and are as at be but by can do does for from how i in into is it its of on or " +
    "that the their this to use using vs was what when where which who why will with")
    .split(" ")
);

// Deliberately small: enough that "capabilities" finds "capability" and
// "modelling" finds "modeling", without shipping a stemming library.
function stem(word) {
  let w = word.replace(/is(ation|ations|e|es|ed|ing)$/, "iz$1");
  if (w.length > 5 && w.endsWith("our")) w = w.slice(0, -3) + "or";
  if (w.length > 4) {
    const before = w;
    if (w.endsWith("ies")) w = w.slice(0, -3) + "y";
    else if (w.endsWith("ing") && w.length > 5) w = w.slice(0, -3);
    else if (w.endsWith("ed") && w.length > 5) w = w.slice(0, -2);
    else if (/(ches|shes|sses|xes)$/.test(w)) w = w.slice(0, -2);
    else if (w.endsWith("s") && !/(ss|us|is)$/.test(w)) w = w.slice(0, -1);
    // modell → model, mapp → map.
    if (w !== before && /([bdglmnprt])\1$/.test(w)) w = w.slice(0, -1);
  }
  return w;
}

// "ApplicationComponent" and "APIProvision" read as words.
const splitCamel = (s) =>
  String(s ?? "").replace(/([a-z0-9])([A-Z])/g, "$1 $2").replace(/([A-Z]+)([A-Z][a-z])/g, "$1 $2");

function tokens(text) {
  return splitCamel(text)
    .toLowerCase()
    .normalize("NFKD")
    .replace(/[\u0300-\u036f]/g, "")
    .split(/[^a-z0-9]+/)
    .filter((t) => t && !STOPWORDS.has(t))
    .map(stem);
}

const normalize = (s) => tokens(s).join(" ");

// Query words of four letters or more also match as a prefix ("archi" does
// not, "valid" does), which is what someone typing a search expects.
function hasToken(set, token) {
  if (set.has(token)) return true;
  if (token.length < 4) return false;
  for (const t of set) if (t.startsWith(token)) return true;
  return false;
}

function query(text) {
  const words = tokens(text);
  return { words, norm: words.join(" "), compact: words.join(""), phrase: String(text ?? "").trim().toLowerCase() };
}

// ── Index ───────────────────────────────────────────────────────────────────

const KIND_RANK = {
  class: 0,
  "object-property": 1,
  "datatype-property": 2,
  concept: 3,
  individual: 4,
  shape: 5,
  "annotation-property": 6,
  property: 7
};
const PROPERTY_KINDS = new Set(["object-property", "datatype-property", "annotation-property", "property"]);

function prepareIndex(raw) {
  const assets = raw.assets.map((a, i) => ({ ...a, i }));
  const namespaces = assets
    .filter((a) => a.prefix)
    .map((a) => [a.ns, a.prefix])
    .concat(Object.entries(WELL_KNOWN))
    .sort((x, y) => y[0].length - x[0].length);
  const byPrefix = new Map();
  for (const [ns, prefix] of namespaces) {
    if (!byPrefix.has(prefix)) byPrefix.set(prefix, []);
    if (!byPrefix.get(prefix).includes(ns)) byPrefix.get(prefix).push(ns);
  }

  const terms = raw.terms.map((t) => {
    const asset = assets[t.asset];
    const local = localName(t.iri);
    return {
      ...t,
      assetRef: asset,
      local,
      labelNorm: normalize(t.label),
      localNorm: normalize(local).replace(/ /g, ""),
      altNorms: (t.alt || []).map(normalize),
      labelWords: new Set([...tokens(t.label), ...tokens(local)]),
      altWords: new Set((t.alt || []).flatMap(tokens)),
      defWords: new Set(tokens(t.def)),
      assetWords: new Set([...tokens(asset?.title), ...tokens(asset?.prefix), ...tokens(asset?.id)])
    };
  });
  const byIri = new Map(terms.map((t) => [t.iri, t]));

  const push = (map, key, value) => {
    if (!map.has(key)) map.set(key, []);
    map.get(key).push(value);
  };
  const children = new Map();
  const domainOf = new Map();
  const rangeOf = new Map();
  const qualifiedBy = new Map();
  const targetedBy = new Map();
  const instancesOf = new Map();
  for (const t of terms) {
    for (const s of t.sup || []) push(children, s, t);
    for (const d of t.dom || []) push(domainOf, d, t);
    for (const r of t.rng || []) push(rangeOf, r, t);
    for (const u of t.uq || []) push(qualifiedBy, u, t);
    for (const c of t.targets || []) push(targetedBy, c, t);
    for (const ty of t.types || []) push(instancesOf, ty, t);
  }

  // Both directions of each correspondence, with the reverse relation named
  // as it reads from the other side.
  const INVERSE = { broadMatch: "narrowMatch", narrowMatch: "broadMatch" };
  const mappings = new Map();
  for (const [s, relation, o] of raw.mappings || []) {
    push(mappings, s, { relation, other: o });
    push(mappings, o, { relation: INVERSE[relation] || relation, other: s });
  }

  const partOf = new Map();
  for (const a of assets) {
    for (const iris of Object.values(a.parts || {})) {
      for (const iri of iris) push(partOf, iri.replace(/[#/]$/, ""), a);
    }
  }

  return { assets, namespaces, byPrefix, terms, byIri, children, domainOf, rangeOf, qualifiedBy, targetedBy, instancesOf, mappings, partOf };
}

function curie(index, iri) {
  for (const [ns, prefix] of index.namespaces) {
    if (iri.startsWith(ns) && iri.length > ns.length) {
      const rest = iri.slice(ns.length);
      if (/^[A-Za-z_][\w.-]*$/.test(rest)) return `${prefix}:${rest}`;
    }
  }
  return iri;
}

const curies = (index, iris, max = Infinity) => (iris || []).slice(0, max).map((iri) => curie(index, iri));

// Accepts a prefixed name, a full IRI, an IRI in angle brackets, or the same
// IRI on the host serving the page.
function findTerm(index, input) {
  let s = String(input ?? "").trim().replace(/^<|>$/g, "");
  if (!s) return null;
  if (s.startsWith(SITE_ROOT.href) && SITE_ROOT.href !== CANONICAL) s = CANONICAL + s.slice(SITE_ROOT.href.length);
  if (index.byIri.has(s)) return index.byIri.get(s);
  const m = s.match(/^([A-Za-z][\w.-]*):([A-Za-z_][\w.-]*)$/);
  if (m) {
    for (const ns of index.byPrefix.get(m[1]) || []) {
      const t = index.byIri.get(ns + m[2]);
      if (t) return t;
    }
  }
  return null;
}

function termUrl(t) {
  const a = t.assetRef;
  if (!a?.doc) return null;
  return siteUrl(a.doc) + (t.anchor ? `#${encodeURIComponent(t.local)}` : "");
}

const turtleUrl = (a) => (a?.formats?.includes("ttl") ? siteUrl(`${a.id}/ontology.ttl`) : null);

// Resolves an asset reference: id (archimate4/onto), prefix (am4), namespace
// IRI, page URL, or words from its title. Returns every candidate.
function findAssets(index, input) {
  const raw = String(input ?? "").trim();
  if (!raw) return [];
  const lower = raw.toLowerCase();
  const assets = index.assets;
  let path = lower;
  for (const base of [CANONICAL, SITE_ROOT.href]) {
    if (path.startsWith(base.toLowerCase())) path = path.slice(base.length);
  }
  path = path.replace(/^\/+/, "").replace(/(index(-en)?\.html)?$/, "").replace(/[#/]+$/, "");

  const exact = assets.filter((a) => a.id.toLowerCase() === path);
  if (exact.length) return exact;
  const byPrefix = assets.filter((a) => (a.prefix || "").toLowerCase() === lower.replace(/:$/, ""));
  if (byPrefix.length) return byPrefix;
  const byNs = assets.filter((a) => a.ns.toLowerCase().replace(/[#/]$/, "") === lower.replace(/[#/]$/, ""));
  if (byNs.length) return byNs;
  const under = assets.filter((a) => a.id.toLowerCase().startsWith(path + "/"));
  if (under.length) return under;
  const words = tokens(raw);
  if (!words.length) return [];
  return assets.filter((a) => {
    const set = new Set([...tokens(a.title), ...tokens(a.id), ...tokens(a.prefix)]);
    return words.every((w) => hasToken(set, w));
  });
}

function assetBrief(a) {
  return compact({ id: a.id, prefix: a.prefix, title: a.title, kind: a.kind, version: a.version, terms: a.terms });
}

// ── Helpers ─────────────────────────────────────────────────────────────────

function clip(text, max) {
  const s = String(text ?? "").replace(/\s+/g, " ").trim();
  if (s.length <= max) return s;
  return s.slice(0, max - 1).replace(/\s+\S*$/, "") + "…";
}

function clampInt(value, min, max, fallback) {
  const n = Number.parseInt(value, 10);
  if (!Number.isFinite(n)) return fallback;
  return Math.min(max, Math.max(min, n));
}

// Drops empty values so an answer carries only what the term actually has.
function compact(obj) {
  const out = {};
  for (const [k, v] of Object.entries(obj)) {
    if (v === undefined || v === null || v === "" || v === false) continue;
    if (Array.isArray(v) && !v.length) continue;
    if (typeof v === "object" && !Array.isArray(v) && !Object.keys(v).length) continue;
    out[k] = v;
  }
  return out;
}

// A list capped for size, with the full count when it was cut.
function capped(list, max, key) {
  return list.length > max ? { [key]: list.slice(0, max), [`${key}Total`]: list.length } : { [key]: list };
}

function ancestors(index, term) {
  const out = [];
  const seen = new Set([term.iri]);
  let frontier = [[term.iri, 0]];
  while (frontier.length) {
    const next = [];
    for (const [iri, depth] of frontier) {
      for (const parent of index.byIri.get(iri)?.sup || []) {
        if (seen.has(parent)) continue;
        seen.add(parent);
        out.push({ iri: parent, depth: depth + 1 });
        if (depth < 12) next.push([parent, depth + 1]);
      }
    }
    frontier = next;
  }
  return out;
}

// The language or module an asset belongs to: archimate4/onto → archimate4.
const family = (asset) => (asset ? asset.id.split("/")[0] : "");

// Properties whose domain (or range) names the class or one of its ancestors,
// grouped by the ancestor they are inherited through.
//
// Every language roots its elements in arch:Element, so everything declared
// on arch:Element in any language or extension is technically inherited by
// every element. Only the term's own language and the core are listed in
// full; the rest are named separately, so ArchiMate 4.0 guidance is not
// buried under Backstage and ArchiMate 3.2 properties.
function propertyGroups(index, term, map, kinds, max) {
  const own = family(term.assetRef);
  const groups = new Map();
  const elsewhere = [];
  const seen = new Set();
  for (const { iri, depth } of [{ iri: term.iri, depth: 0 }, ...ancestors(index, term)]) {
    for (const p of map.get(iri) || []) {
      if (seen.has(p.iri) || !kinds.has(p.kind) || p.uq) continue;
      seen.add(p.iri);
      const name = curie(index, p.iri);
      const fam = family(p.assetRef);
      if (fam !== own && fam !== "core") {
        elsewhere.push(name);
        continue;
      }
      const via = depth ? curie(index, iri) : "";
      if (!groups.has(via)) groups.set(via, []);
      groups.get(via).push(name);
    }
  }
  return {
    groups: [...groups].map(([via, properties]) =>
      compact({ via, ...capped(properties, max, "properties") })
    ),
    elsewhere
  };
}

// ── Documentation text ──────────────────────────────────────────────────────

function decodeEntities(s) {
  return String(s)
    .replace(/&#x([0-9a-f]+);/gi, (_, h) => String.fromCodePoint(parseInt(h, 16)))
    .replace(/&#(\d+);/g, (_, d) => String.fromCodePoint(Number(d)))
    .replace(/&(amp|lt|gt|quot|apos|nbsp);/g, (_, e) => ({ amp: "&", lt: "<", gt: ">", quot: '"', apos: "'", nbsp: " " })[e]);
}

const stripTags = (s) => decodeEntities(String(s ?? "").replace(/<[^>]*>/g, " ")).replace(/\s+/g, " ").trim();

function prepareDocs(raw) {
  const pages = new Map();
  for (const d of raw.docs || []) {
    if (!d.location.includes("#")) pages.set(d.location, stripTags(d.title));
  }
  return (raw.docs || [])
    .map((d) => {
      const page = d.location.split("#")[0];
      const title = stripTags(d.title);
      const text = stripTags(d.text);
      return {
        url: siteUrl(`docs/${d.location}`),
        page,
        title,
        pageTitle: pages.get(page) || title,
        text,
        lowerText: text.toLowerCase(),
        titleWords: new Set(tokens(title)),
        pageWords: new Set(tokens(pages.get(page))),
        textWords: new Set(tokens(text))
      };
    })
    .filter((d) => d.text);
}

function snippet(doc, words, phrase) {
  const lower = doc.lowerText;
  let at = phrase ? lower.indexOf(phrase) : -1;
  if (at < 0) {
    for (const w of words) {
      const i = lower.indexOf(w);
      if (i >= 0 && (at < 0 || i < at)) at = i;
    }
  }
  const start = Math.max(0, at - 60);
  return (start ? "…" : "") + clip(doc.text.slice(start), 180);
}

// Removed before reading: code for the browser, controls, and the
// permalinks Material adds to every heading.
const SKIP = [
  "script", "style", "noscript", "template", "svg", "canvas", "iframe", "button", "input",
  "nav", ".headerlink", ".md-source-file", ".md-content__button", ".md-clipboard"
].join(",");

const CONTAINERS = new Set(["DIV", "SECTION", "ARTICLE", "MAIN", "ASIDE", "HEADER", "FOOTER", "DETAILS"]);
const BLOCKS = new Set([
  "P", "UL", "OL", "PRE", "TABLE", "BLOCKQUOTE", "FIGURE", "DL", "DETAILS", "HR",
  "H1", "H2", "H3", "H4", "H5", "H6", "DIV", "SECTION", "ASIDE"
]);
const hasBlocks = (el) => [...el.children].some((c) => BLOCKS.has(c.tagName));

// A line break survives whitespace collapsing only as a placeholder.
const BR = "\uE000";
const squash = (s) => String(s).replace(/\s+/g, " ").trim().replaceAll(BR, "\n");

function inline(node) {
  if (node.nodeType === Node.TEXT_NODE) return node.nodeValue;
  if (node.nodeType !== Node.ELEMENT_NODE) return "";
  const inner = () => [...node.childNodes].map(inline).join("");
  switch (node.tagName) {
    case "BR":
      return BR;
    case "IMG": {
      const alt = node.getAttribute("alt");
      return alt ? ` [Image: ${alt}] ` : "";
    }
    case "CODE":
      return "`" + node.textContent + "`";
    default:
      return BLOCKS.has(node.tagName) ? ` ${inner()} ` : inner();
  }
}

function renderList(list, depth) {
  const ordered = list.tagName === "OL";
  let n = Number(list.getAttribute("start")) || 1;
  const lines = [];
  for (const li of list.children) {
    if (li.tagName !== "LI") continue;
    const own = [];
    const nested = [];
    for (const node of li.childNodes) {
      if (node.nodeType === Node.ELEMENT_NODE && (node.tagName === "UL" || node.tagName === "OL")) {
        nested.push(renderList(node, depth + 1));
      } else {
        own.push(inline(node));
      }
    }
    lines.push("  ".repeat(depth) + (ordered ? `${n++}. ` : "- ") + squash(own.join("")), ...nested);
  }
  return lines.join("\n");
}

function renderChildren(el) {
  const parts = [];
  for (const node of el.childNodes) {
    const text = node.nodeType === Node.ELEMENT_NODE ? renderBlock(node) : squash(node.nodeValue || "");
    if (text.trim()) parts.push(text.trim());
  }
  return parts.join("\n\n");
}

function renderBlock(el) {
  switch (el.tagName) {
    case "UL":
    case "OL":
      return renderList(el, 0);
    case "PRE":
      return "```\n" + el.textContent.replace(/\s+$/, "") + "\n```";
    case "TABLE":
      return [...el.querySelectorAll("tr")]
        .map((tr) => "| " + [...tr.children].map((cell) => squash(inline(cell))).join(" | ") + " |")
        .join("\n");
    case "BLOCKQUOTE":
      return renderChildren(el)
        .split("\n")
        .map((line) => "> " + line)
        .join("\n");
    case "HR":
      return "---";
    case "DL":
      return [...el.children]
        .map((c) => (c.tagName === "DT" ? squash(inline(c)) + ":" : "  " + squash(inline(c))))
        .join("\n");
    case "DIV":
    case "SECTION":
    case "ASIDE":
    case "DETAILS":
    case "FIGURE":
      return hasBlocks(el) ? renderChildren(el) : squash(inline(el));
    default:
      return squash(inline(el));
  }
}

function pageBlocks(doc) {
  const root = doc.querySelector("article.md-content__inner") || doc.querySelector(".md-content") || doc.querySelector("main") || doc.body;
  root.querySelectorAll(SKIP).forEach((el) => el.remove());
  const h1 = root.querySelector("h1");
  const title = squash(h1?.textContent || doc.title);
  h1?.remove();

  const blocks = [];
  const walk = (el) => {
    for (const child of el.children) {
      if (/^H[1-6]$/.test(child.tagName)) {
        blocks.push({ level: Number(child.tagName[1]), id: child.id, title: squash(child.textContent) });
      } else if (CONTAINERS.has(child.tagName) && hasBlocks(child)) {
        walk(child);
      } else {
        const text = renderBlock(child).trim();
        if (text) blocks.push({ text });
      }
    }
  };
  walk(root);
  return { title, blocks };
}

const loadPage = (url) =>
  once(`page ${url}`, () =>
    fetchOk(url, "text/html")
      .then((r) => r.text())
      .then((html) => pageBlocks(new DOMParser().parseFromString(html, "text/html")))
  );

function blocksToText(blocks, from = 0, to = blocks.length) {
  const out = [];
  for (let i = from; i < to; i++) {
    const b = blocks[i];
    out.push(b.text ?? `${"#".repeat(b.level)} ${b.title}`);
  }
  return out.join("\n\n");
}

// A section runs to the next heading at the same level or above.
function sectionEnd(blocks, start) {
  const level = blocks[start].level;
  let end = start + 1;
  while (end < blocks.length && !(blocks[end].level && blocks[end].level <= level)) end++;
  return end;
}

const headingSlug = (text) =>
  String(text).toLowerCase().replace(/[^a-z0-9]+/g, "-").replace(/^-|-$/g, "");

// Finds a heading by id, by its text, or by an outline line ("## Title").
function matchHeading(headings, key) {
  const k = String(key ?? "").trim().replace(/^#+\s*/, "");
  if (!k) return null;
  const lower = k.toLowerCase();
  const slug = headingSlug(k);
  return (
    headings.find((h) => h.id === k) ||
    headings.find((h) => h.title.toLowerCase() === lower) ||
    headings.find((h) => h.id === slug || headingSlug(h.title) === slug) ||
    headings.find((h) => h.title.toLowerCase().includes(lower)) ||
    null
  );
}

const outlineOf = (headings) =>
  headings.filter((h) => h.level <= 3).map((h) => `${"#".repeat(h.level)} ${h.title}`);

// Cuts at a paragraph break, or failing that a space, when one falls in the
// second half of the window, so a chunk rarely ends mid-word.
function sliceText(text, offset, size) {
  let end = Math.min(text.length, offset + size);
  if (end < text.length) {
    const para = text.lastIndexOf("\n\n", end);
    const space = text.lastIndexOf(" ", end);
    if (para > offset + size / 2) end = para + 2;
    else if (space > offset + size / 2) end = space + 1;
  }
  return { text: text.slice(offset, end).trim(), nextOffset: end < text.length ? end : null };
}

// Reads a site URL an agent passed in, mapping the canonical host onto the
// one serving this page. Returns a URL, "foreign", or null.
function siteLocation(raw) {
  let s = String(raw ?? "").trim();
  if (!s) return null;
  if (s.startsWith(CANONICAL)) s = SITE_ROOT.href + s.slice(CANONICAL.length);
  let url;
  try {
    url = new URL(s, SITE_ROOT);
  } catch {
    return null;
  }
  if (url.origin !== SITE_ROOT.origin || !url.pathname.startsWith(SITE_ROOT.pathname)) return "foreign";
  return url;
}

// ── Reader-facing UI ────────────────────────────────────────────────────────

function flash(el) {
  if (!document.getElementById("webmcp-flash-style")) {
    const style = document.createElement("style");
    style.id = "webmcp-flash-style";
    style.textContent =
      ".webmcp-flash{outline:3px solid #f0a020;outline-offset:4px;transition:outline-color 1.5s ease-out}";
    document.head.append(style);
  }
  el.scrollIntoView({ behavior: "smooth", block: "start" });
  el.classList.add("webmcp-flash");
  setTimeout(() => el.classList.remove("webmcp-flash"), 2500);
}

const samePage = (url) =>
  url.pathname.replace(/index(-en)?\.html$/, "") === location.pathname.replace(/index(-en)?\.html$/, "");

// ── Tools ───────────────────────────────────────────────────────────────────

const READ_ONLY = { readOnlyHint: true, untrustedContentHint: false, consequentialHint: false };
const TERM_KIND_FILTER = ["any", "class", "property", "concept", "shape", "individual"];
const ASSET_KINDS = [
  "any", "ontology", "shapes", "concept-scheme", "metamodel", "viewpoints",
  "deliverable-templates", "mappings", "model"
];

const tools = [
  {
    name: "search_terms",
    title: "Search ontology terms",
    description:
      "Search the terms the Linked.Archi semantic assets define: classes, properties, SKOS concepts, " +
      "SHACL shapes and named individuals such as viewpoints, across ArchiMate 3.2 and 4.0, BPMN, UML, " +
      "C4, Backstage, TOGAF, LeanIX, the core ontology and its extensions. Matches labels, local names, " +
      "synonyms and definitions. Returns prefixed names with short definitions; get_term gives the full " +
      "record. With an asset and no query, lists that asset's terms.",
    inputSchema: {
      type: "object",
      properties: {
        query: { type: "string", description: 'Words or a name, for example "application component" or "serving".' },
        kind: {
          type: "string",
          enum: TERM_KIND_FILTER,
          description: "Restrict by kind. property covers object, datatype and annotation properties. Default any."
        },
        asset: {
          type: "string",
          description: "Only terms of this asset or family: an id (archimate4/onto), a prefix (am4) or a family (archimate4)."
        },
        limit: { type: "integer", minimum: 1, maximum: 50, description: "Maximum number of results. Default 8." }
      }
    },
    annotations: READ_ONLY,
    execute: guarded(async ({ query: text = "", kind = "any", asset = "", limit }) => {
      const index = await loadIndex();
      let pool = index.terms;

      if (asset) {
        const matched = findAssets(index, asset);
        if (!matched.length) {
          return { error: `No asset matches "${asset}".`, hint: "list_assets shows ids and prefixes." };
        }
        const wanted = new Set(matched.map((a) => a.i));
        pool = pool.filter((t) => wanted.has(t.asset));
      }
      if (kind === "property") pool = pool.filter((t) => PROPERTY_KINDS.has(t.kind));
      else if (TERM_KIND_FILTER.includes(kind) && kind !== "any") pool = pool.filter((t) => t.kind === kind);

      const max = clampInt(limit, 1, 50, 8);
      const q = query(text);
      const byName = findTerm(index, text);
      let ranked;
      if (q.words.length || byName) {
        ranked = pool
          .map((t) => ({ t, score: t === byName ? 1000 : scoreTerm(t, q) }))
          .filter((r) => r.score > 0)
          .sort(
            (a, b) =>
              b.score - a.score ||
              (KIND_RANK[a.t.kind] ?? 9) - (KIND_RANK[b.t.kind] ?? 9) ||
              a.t.label.localeCompare(b.t.label)
          )
          .map((r) => r.t);
      } else if (asset) {
        ranked = [...pool].sort(
          (a, b) => (KIND_RANK[a.kind] ?? 9) - (KIND_RANK[b.kind] ?? 9) || a.label.localeCompare(b.label)
        );
      } else {
        return { error: "Give a query, an asset, or both.", hint: 'For example query "business actor", or asset "am4".' };
      }

      if (!ranked.length) {
        return { total: 0, results: [], hint: "Nothing matched. Try fewer words, another kind, or no asset filter." };
      }
      // A listing (asset, no query) leaves definitions out: it answers "what
      // is in here", and get_term answers the rest.
      const listing = !q.words.length && !byName;
      return {
        total: ranked.length,
        results: ranked.slice(0, max).map((t) =>
          compact({
            term: curie(index, t.iri),
            label: t.label,
            kind: t.kind,
            abstract: t.abstract,
            asset: listing ? "" : t.assetRef?.prefix || t.assetRef?.id,
            definition: listing ? "" : clip(t.def, 120)
          })
        )
      };
    })
  },

  {
    name: "get_term",
    title: "Term details",
    description:
      "Get the full record of one Linked.Archi term by prefixed name (am4:ApplicationComponent) or IRI: " +
      "label, kind, definition, specification source, superclasses and subclasses, domain and range, " +
      "qualified relationship forms, the relationships and attributes whose domain or range includes it, " +
      "grouped by the superclass they are inherited through, SHACL shapes targeting it, cross-language " +
      "mappings, and its documentation URL.",
    inputSchema: {
      type: "object",
      properties: {
        term: { type: "string", description: "Prefixed name such as arch:Element, or the full IRI." }
      },
      required: ["term"]
    },
    annotations: READ_ONLY,
    execute: guarded(async ({ term }) => {
      const index = await loadIndex();
      const t = findTerm(index, term);
      if (!t) {
        const guess = query(term);
        const near = index.terms
          .map((x) => ({ x, s: scoreTerm(x, guess) }))
          .filter((r) => r.s > 0)
          .sort((a, b) => b.s - a.s)
          .slice(0, 5)
          .map((r) => curie(index, r.x.iri));
        return {
          error: `No published term is "${term}".`,
          hint: near.length ? `Closest: ${near.join(", ")}.` : "Find names with search_terms."
        };
      }

      const c = (iris, max) => curies(index, iris, max);
      const a = t.assetRef;
      const isClass = t.kind === "class";
      const isProperty = PROPERTY_KINDS.has(t.kind);
      const parentKey = t.kind === "concept" ? "broader" : isProperty ? "subPropertyOf" : "subClassOf";
      const childKey = t.kind === "concept" ? "narrower" : isProperty ? "subProperties" : "subclasses";
      const kids = (index.children.get(t.iri) || []).map((x) => curie(index, x.iri));

      const out = {
        term: curie(index, t.iri),
        iri: t.iri,
        label: t.label,
        kind: t.kind,
        abstract: t.abstract,
        altLabels: t.alt,
        types: c(t.types),
        definition: t.def,
        source: t.source,
        asset: a ? compact({ id: a.id, prefix: a.prefix, title: a.title }) : null,
        documentation: termUrl(t),
        turtle: turtleUrl(a),
        [parentKey]: c(t.sup),
        ...capped(kids, 20, childKey),
        domain: c(t.dom, 20),
        range: c(t.rng, 20),
        unqualifiedForm: c(t.uq),
        qualifiedForms: (index.qualifiedBy.get(t.iri) || []).map((x) => curie(index, x.iri))
      };

      if (isClass) {
        const objectKinds = new Set(["object-property", "property"]);
        const from = propertyGroups(index, t, index.domainOf, objectKinds, 20);
        const to = propertyGroups(index, t, index.rangeOf, objectKinds, 20);
        const attributes = propertyGroups(index, t, index.domainOf, new Set(["datatype-property"]), 20);
        Object.assign(
          out,
          { relationshipsFrom: from.groups, relationshipsTo: to.groups, attributes: attributes.groups },
          capped(from.elsewhere, 8, "otherRelationshipsFrom"),
          capped(to.elsewhere, 8, "otherRelationshipsTo"),
          capped((index.targetedBy.get(t.iri) || []).map((x) => curie(index, x.iri)), 10, "shapes"),
          capped((index.instancesOf.get(t.iri) || []).map((x) => curie(index, x.iri)), 15, "instances")
        );
      }

      const mapped = (index.mappings.get(t.iri) || []).map((m) =>
        compact({ relation: m.relation, term: curie(index, m.other), label: index.byIri.get(m.other)?.label })
      );
      Object.assign(out, capped(mapped, 20, "mappings"));
      return compact(out);
    })
  },

  {
    name: "list_assets",
    title: "List semantic assets",
    description:
      "List the semantic assets published on meta.linked.archi: OWL ontologies, SHACL shape sets, SKOS " +
      "taxonomies and reference data, metamodel manifests, viewpoints, deliverable templates and " +
      "cross-language mappings. Filter by kind or by words such as archimate4 or backstage. Returns ids " +
      "and prefixes to pass to get_asset or search_terms.",
    inputSchema: {
      type: "object",
      properties: {
        kind: { type: "string", enum: ASSET_KINDS, description: "Restrict to one kind of asset. Default any." },
        query: { type: "string", description: 'Words from the id, prefix or title, for example "archimate4" or "bpmn shapes".' },
        includeExamples: { type: "boolean", description: "Also list the example models and metamodels. Default false." },
        limit: { type: "integer", minimum: 1, maximum: 100, description: "Maximum number of assets. Default 15." }
      }
    },
    annotations: READ_ONLY,
    execute: guarded(async ({ kind = "any", query: text = "", includeExamples = false, limit }) => {
      const index = await loadIndex();
      let pool = index.assets.filter((a) => includeExamples || !a.example);
      if (kind && kind !== "any") pool = pool.filter((a) => a.kind === kind);
      if (String(text).trim()) {
        const matched = new Set(findAssets(index, text).map((a) => a.i));
        pool = pool.filter((a) => matched.has(a.i));
      }
      if (!pool.length) {
        return { total: 0, assets: [], hint: "Nothing matched. Try another kind, fewer words, or includeExamples." };
      }
      const max = clampInt(limit, 1, 100, 15);
      return {
        total: pool.length,
        assets: pool.slice(0, max).map(assetBrief),
        ...(pool.length > max ? { hint: "Narrow with kind or query, or raise limit." } : {})
      };
    })
  },

  {
    name: "get_asset",
    title: "Asset details",
    description:
      "Get one semantic asset by id (archimate4/onto), prefix (am4) or namespace IRI: title, kind, " +
      "version, namespace, description, documentation page, download URLs per RDF format, term counts " +
      "by kind, and for a metamodel manifest the ontology, taxonomy, viewpoints, shapes and templates it " +
      "brings together. Also names the metamodels that include the asset.",
    inputSchema: {
      type: "object",
      properties: {
        asset: { type: "string", description: "Asset id such as archimate4/onto, a prefix such as am4, or a namespace IRI." }
      },
      required: ["asset"]
    },
    annotations: READ_ONLY,
    execute: guarded(async ({ asset }) => {
      const index = await loadIndex();
      const matched = findAssets(index, asset);
      if (!matched.length) {
        return { error: `No asset matches "${asset}".`, hint: "list_assets shows ids and prefixes." };
      }
      if (matched.length > 1) {
        return {
          error: `"${asset}" matches ${matched.length} assets.`,
          candidates: matched.slice(0, 12).map((a) => a.id),
          hint: "Pass one of these ids."
        };
      }
      const a = matched[0];
      const byKind = {};
      for (const t of index.terms) if (t.asset === a.i) byKind[t.kind] = (byKind[t.kind] || 0) + 1;

      // Metamodel parts are namespaces or individuals; name each by asset id or
      // prefixed name so the agent can follow it with get_asset or get_term.
      const refer = (iri) => {
        const ns = findAssets(index, iri);
        if (ns.length === 1) return ns[0].id;
        return index.byIri.has(iri) ? curie(index, iri) : iri;
      };
      const parts = {};
      for (const [role, iris] of Object.entries(a.parts || {})) parts[role] = iris.map(refer);
      const partOf = (index.partOf.get(a.ns.replace(/[#/]$/, "")) || []).map((m) => m.id);

      const downloads = {};
      for (const f of a.formats || []) downloads[f] = siteUrl(`${a.id}/ontology.${f}`);

      return compact({
        id: a.id,
        title: a.title,
        kind: a.kind,
        example: a.example,
        version: a.version,
        modified: a.modified,
        prefix: a.prefix,
        namespace: a.ns,
        description: a.description,
        documentation: a.doc ? siteUrl(a.doc) : null,
        downloads,
        terms: a.terms ? { total: a.terms, ...byKind } : null,
        parts,
        partOf
      });
    })
  },

  {
    name: "search_docs",
    title: "Search documentation",
    description:
      "Search the Linked.Archi documentation at meta.linked.archi/docs: modelling guides for ArchiMate, " +
      "BPMN, UML, C4, TOGAF and other languages, practice articles, design decisions, validation and " +
      "tooling. Returns section titles, URLs and a snippet; read_doc gives the text.",
    inputSchema: {
      type: "object",
      properties: {
        query: { type: "string", description: 'Words to look for, for example "qualified relationship" or "SHACL validation".' },
        limit: { type: "integer", minimum: 1, maximum: 15, description: "Maximum number of results. Default 5." }
      },
      required: ["query"]
    },
    annotations: READ_ONLY,
    execute: guarded(async ({ query: text = "", limit }) => {
      const q = query(text);
      if (!q.words.length) return { error: "Give some words to search for." };
      const docs = await loadDocs();
      const phrase = q.words.length > 1 ? q.phrase : "";
      const scored = [];
      for (const d of docs) {
        let sum = 0;
        let hits = 0;
        for (const w of q.words) {
          let s = 0;
          if (hasToken(d.titleWords, w)) s += 6;
          if (hasToken(d.pageWords, w)) s += 2;
          if (d.textWords.has(w)) s += 1;
          if (s) {
            hits += 1;
            sum += s;
          }
        }
        if (!hits) continue;
        let score = sum * (0.3 + (0.7 * hits) / q.words.length);
        if (phrase && d.title.toLowerCase().includes(phrase)) score += 8;
        if (phrase && d.lowerText.includes(phrase)) score += 3;
        scored.push({ d, score });
      }
      scored.sort((a, b) => b.score - a.score);

      // At most two sections per page, so one long guide does not fill the list.
      const perPage = new Map();
      const results = [];
      const max = clampInt(limit, 1, 15, 5);
      for (const { d } of scored) {
        const n = perPage.get(d.page) || 0;
        if (n >= 2) continue;
        perPage.set(d.page, n + 1);
        results.push(
          compact({
            title: d.title,
            page: d.pageTitle !== d.title ? d.pageTitle : "",
            url: d.url,
            snippet: snippet(d, q.words, phrase)
          })
        );
        if (results.length >= max) break;
      }
      if (!results.length) {
        return { total: 0, results: [], hint: "Nothing matched. Try fewer or broader words; search_terms covers ontology terms." };
      }
      return { total: scored.length, results };
    })
  },

  {
    name: "read_doc",
    title: "Read documentation",
    description:
      "Read a documentation page under meta.linked.archi/docs as plain text with Markdown-style headings, " +
      "one section or chunk at a time. Pass a URL from search_docs; its #fragment, or section, reads just " +
      "that section. When nextOffset is not null, call again with that offset to continue. Without a url, " +
      "reads the documentation page open in the tab.",
    inputSchema: {
      type: "object",
      properties: {
        url: { type: "string", description: "A URL under /docs/, as returned by search_docs. Defaults to the open page." },
        section: { type: "string", description: "Heading text or anchor id of the section to read." },
        offset: { type: "integer", minimum: 0, description: "Where to continue, from a previous nextOffset. Default 0." },
        maxChars: { type: "integer", minimum: 500, maximum: 6000, description: "Maximum characters to return. Default 1500." }
      }
    },
    annotations: READ_ONLY,
    execute: guarded(async ({ url, section, offset, maxChars }) => {
      const docsRoot = new URL("docs/", SITE_ROOT);
      const target = url ? siteLocation(url) : new URL(location.href);
      if (target === "foreign" || !target || !target.pathname.startsWith(docsRoot.pathname)) {
        return {
          error: url ? `${url} is not a documentation page on this site.` : "The page open in this tab is not a documentation page.",
          hint: "Pass a URL from search_docs. For ontology terms use get_term."
        };
      }
      const pageUrl = new URL(target.pathname, target);
      let page;
      try {
        page = await loadPage(pageUrl.href);
      } catch (err) {
        return { error: `Could not load ${pageUrl.pathname}: ${err.message}.`, hint: "Check the URL with search_docs." };
      }

      let key = String(section ?? "").trim();
      if (!key && target.hash) {
        try {
          key = decodeURIComponent(target.hash.slice(1));
        } catch {
          key = target.hash.slice(1);
        }
      }
      let text = blocksToText(page.blocks);
      let heading = null;
      if (key) {
        const headings = page.blocks.flatMap((b, i) => (b.level ? [{ ...b, i }] : []));
        heading = matchHeading(headings, key);
        if (!heading) {
          return {
            error: `No section "${key}" on "${page.title}".`,
            outline: outlineOf(headings),
            hint: "Pass one of these headings, or leave section out to read the whole page."
          };
        }
        text = blocksToText(page.blocks, heading.i, sectionEnd(page.blocks, heading.i));
      }

      const start = clampInt(offset, 0, Number.MAX_SAFE_INTEGER, 0);
      if (start > 0 && start >= text.length) {
        return { error: `offset ${start} is past the end of the text.`, totalChars: text.length };
      }
      const part = sliceText(text, start, clampInt(maxChars, 500, 6000, 1500));
      return {
        url: pageUrl.href + (heading?.id ? `#${heading.id}` : ""),
        title: page.title,
        ...(heading ? { section: heading.title } : {}),
        offset: start,
        nextOffset: part.nextOffset,
        totalChars: text.length,
        text: part.text
      };
    })
  },

  {
    name: "open_page",
    title: "Open page",
    description:
      "Show something on meta.linked.archi to the reader in this tab: a term by prefixed name or IRI opens " +
      "its definition in the ontology documentation, an asset by id or prefix opens its page, and a site " +
      "URL opens as given. On the page already open it scrolls to and highlights the target; otherwise it " +
      "navigates, which reloads the tab.",
    inputSchema: {
      type: "object",
      properties: {
        target: {
          type: "string",
          description: "A term (am4:BusinessActor), an asset (archimate4/onto or am4), or a URL on this site."
        }
      },
      required: ["target"]
    },
    annotations: { readOnlyHint: false, untrustedContentHint: false, consequentialHint: false },
    execute: guarded(async ({ target }) => {
      const raw = String(target ?? "").trim();
      if (!raw) return { error: "Give a term, an asset or a URL to open." };
      const index = await loadIndex();

      let url = null;
      let label;
      const term = findTerm(index, raw);
      if (term) {
        const doc = termUrl(term);
        if (!doc) {
          return { error: `${curie(index, term.iri)} has no documentation page.`, hint: "get_term returns its Turtle URL." };
        }
        url = new URL(doc);
        label = `${curie(index, term.iri)} (${term.label})`;
      } else {
        const assets = /^[a-z][\w.-]*$|^[\w-]+(\/[\w.-]+)+\/?$/i.test(raw) || raw.startsWith(CANONICAL) ? findAssets(index, raw) : [];
        if (assets.length === 1 && assets[0].doc) {
          url = new URL(siteUrl(assets[0].doc));
          label = assets[0].title;
        } else {
          const located = siteLocation(raw);
          if (located === "foreign") {
            return { error: `${raw} is not on this site.`, hint: `Only pages on ${CANONICAL} can be opened.` };
          }
          if (!located || (!raw.includes("/") && !raw.includes("."))) {
            return {
              error: `Nothing on this site matches "${raw}".`,
              hint: assets.length > 1 ? `Assets matching it: ${assets.slice(0, 8).map((a) => a.id).join(", ")}.` : "Use search_terms, list_assets or search_docs to find it."
            };
          }
          url = located;
        }
      }

      if (samePage(url)) {
        const id = decodeURIComponent(url.hash.slice(1));
        const el = id && document.getElementById(id);
        if (el) {
          flash(el);
          history.replaceState(null, "", url.hash);
        } else {
          window.scrollTo({ top: 0, behavior: "smooth" });
        }
        return compact({ shown: url.href, label });
      }
      // Answer before leaving: a call still pending when the page unloads
      // returns nothing to the agent.
      setTimeout(() => location.assign(url.href), 150);
      return compact({ opening: url.href, label });
    })
  }
];

function scoreTerm(t, q) {
  let score = 0;
  if (q.norm && (t.labelNorm === q.norm || t.localNorm === q.compact)) score += 100;
  else if (q.norm && t.altNorms.includes(q.norm)) score += 60;
  else if (q.norm && (t.labelNorm.startsWith(q.norm) || t.localNorm.startsWith(q.compact))) score += 40;
  let hits = 0;
  for (const w of q.words) {
    let s = 0;
    if (hasToken(t.labelWords, w)) s = 10;
    else if (hasToken(t.altWords, w)) s = 6;
    else if (hasToken(t.assetWords, w)) s = 3;
    else if (t.defWords.has(w)) s = 1.5;
    if (s) {
      hits += 1;
      score += s;
    }
  }
  if (!score) return 0;
  // Terms matching every word rank above terms matching one word well.
  return q.words.length ? score * (0.4 + (0.6 * hits) / q.words.length) : score;
}

// Top-level pages only. WIDOCO pages frame the WebVOWL view, which is a page
// of this site too, and a framed copy would offer every tool a second time.
if (window.top === window && modelContext && typeof modelContext.registerTool === "function") {
  for (const tool of tools) {
    // Early previews registered synchronously and could throw; current ones
    // return a promise. Either way a refusal (a frame without the "tools"
    // permission, say) is logged and the page carries on.
    Promise.resolve()
      .then(() => modelContext.registerTool(tool))
      .catch((err) => console.warn(`[webmcp] ${tool.name} not registered: ${err?.name || ""} ${err?.message || err}`));
  }
}
