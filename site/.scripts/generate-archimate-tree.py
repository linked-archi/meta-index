#!/usr/bin/env python3
"""
Generate artifacts from the ArchiMate ontology classification:

1. Interactive D3.js tree visualization (HTML)
2. Full SKOS classification with concrete elements (Turtle)

Reads archimate3.2-tax.ttl (classification vocabulary) and
archimate3.2-onto.ttl (concrete elements with rdfs:subClassOf layer/aspect classes).

Usage:
    python3 .scripts/generate-archimate-tree.py

Output:
    .generated/archimate/archimate3.2-tree.html
    .generated/archimate/archimate3.2-full-taxonomy.ttl
"""

import re
import json
import os
from pathlib import Path
from collections import defaultdict
from datetime import date

REPO_ROOT = Path(__file__).resolve().parent.parent
ONTO_FILE = REPO_ROOT / "modelingLanguages/archimate/3.2/archimate3.2-onto.ttl"
TAX_FILE = REPO_ROOT / "modelingLanguages/archimate/3.2/archimate3.2-tax.ttl"
OUT_DIR = REPO_ROOT / ".generated/archimate"
OUT_HTML = OUT_DIR / "archimate3.2-tree.html"
OUT_SKOS = OUT_DIR / "archimate3.2-full-taxonomy.ttl"

# Namespace prefixes we care about
PREFIXES = {
    "am:": "https://meta.linked.archi/archimate3/onto#",
    "arch:": "https://meta.linked.archi/core#",
    ":": "",  # default, resolved per file
}

# ── Turtle mini-parser (just enough for our needs) ──────────────

def resolve_prefixes(text, prefixes):
    """Expand prefixed names to full IRIs."""
    for pfx, ns in sorted(prefixes.items(), key=lambda x: -len(x[0])):
        if pfx == ":":
            # Default prefix: only match at start or after whitespace
            text = re.sub(r'(?<![:\w]):(?=\w)', ns, text)
        else:
            text = text.replace(pfx, ns)
    return text

def parse_prefixes(content):
    """Extract @prefix declarations."""
    prefixes = {}
    for m in re.finditer(r'@prefix\s+(\S*)\s+<([^>]+)>\s*\.', content):
        prefixes[m.group(1)] = m.group(2)
    return prefixes

def parse_triples(content, prefixes):
    """Very simple triple extractor for Turtle — handles our specific patterns."""
    triples = []
    # Remove comments
    lines = []
    for line in content.split('\n'):
        stripped = line.lstrip()
        if stripped.startswith('#'):
            continue
        # Remove inline comments (but not inside strings)
        if '#' in line and '"""' not in line and "'''" not in line:
            idx = line.index('#')
            # Only strip if not inside a URI
            if '<' not in line[max(0,idx-50):idx] or '>' in line[max(0,idx-50):idx]:
                line = line[:idx]
        lines.append(line)
    content = '\n'.join(lines)

    # Find subject blocks (simplified: subject starts at column 0 or after a '.')
    # We'll use regex to find property-value pairs
    blocks = re.split(r'\.\s*\n', content)
    for block in blocks:
        block = block.strip()
        if not block:
            continue
        # Find subject (first non-whitespace token)
        parts = block.split(None, 1)
        if len(parts) < 2:
            continue
        subject = parts[0]
        if subject.startswith('@') or subject.startswith('<http'):
            continue
        rest = parts[1]
        # Parse predicate-object pairs (separated by ;)
        po_pairs = re.split(r'\s*;\s*\n?\s*', rest)
        for po in po_pairs:
            po = po.strip().rstrip('.')
            if not po:
                continue
            tokens = po.split(None, 1)
            if len(tokens) < 2:
                continue
            predicate = tokens[0]
            obj_str = tokens[1].strip()
            # Handle multiple objects (separated by ,)
            objects = [o.strip().rstrip('.') for o in re.split(r'\s*,\s*', obj_str)]
            for obj in objects:
                obj = obj.strip()
                if obj and not obj.startswith("'''") and not obj.startswith('"""') and not obj.startswith('"'):
                    s = resolve_prefixes(subject, prefixes)
                    p = resolve_prefixes(predicate, prefixes)
                    o = resolve_prefixes(obj, prefixes)
                    triples.append((s, p, o))
    return triples


# ── Build tree data ──────────────────────────────────────────────

def build_tree():
    """Parse tax + onto files and build a tree structure."""

    tax_content = TAX_FILE.read_text()
    onto_content = ONTO_FILE.read_text()

    tax_prefixes = parse_prefixes(tax_content)
    onto_prefixes = parse_prefixes(onto_content)

    amtax_ns = tax_prefixes.get(":", "")  # https://meta.linked.archi/archimate3/tax#
    am_ns = onto_prefixes.get(":", "")    # https://meta.linked.archi/archimate3/onto#

    # ── Extract abstract class hierarchy from tax ──
    subclass_of = {}
    labels = {}
    # Match: amtax:X rdfs:subClassOf amtax:Y  (within the tax file, these use : prefix)
    for m in re.finditer(r'((?:\w+:)?\w+)\s+.*?rdfs:subClassOf\s+((?:\w+:)?\w+)', tax_content):
        s = resolve_prefixes(m.group(1), tax_prefixes)
        o = resolve_prefixes(m.group(2), tax_prefixes)
        if amtax_ns in s and amtax_ns in o:
            subclass_of[s] = o

    for m in re.finditer(r'((?:\w+:)?\w+)\s+[^.]*?skos:prefLabel\s+"([^"]+)"', tax_content):
        s = resolve_prefixes(m.group(1), tax_prefixes)
        labels[s] = m.group(2).replace("@en", "").strip()

    def short_name(iri):
        """Extract local name from IRI."""
        if "#" in iri:
            return iri.split("#")[-1]
        if "/" in iri:
            return iri.rsplit("/", 1)[-1]
        return iri

    # ── Extract element classifications from onto ──
    element_layer = {}
    element_aspect = {}
    element_labels = {}
    element_parent = {}
    element_vis = {}

    # Direct regex for rdfs:subClassOf — match within owl:Class blocks
    # Elements have: rdfs:subClassOf :AspectClass, :LayerClass, arch:Element
    for m in re.finditer(r'(:\w+)\s*\n\s*a\s+owl:Class\s*;\s*\n\s*rdfs:subClassOf\s+([^;]+);', onto_content):
        s = resolve_prefixes(m.group(1), onto_prefixes)
        parents_str = m.group(2)
        parents = [p.strip().rstrip(',').strip() for p in re.split(r',\s*\n?\s*', parents_str)]
        for parent in parents:
            parent_resolved = resolve_prefixes(parent, onto_prefixes)
            if parent_resolved.endswith("#StrategyBehaviorElement"):
                # Capability and value stream: behaviour elements of the strategy layer
                element_layer[s] = parent_resolved.replace("StrategyBehaviorElement", "StrategyLayerElement")
                element_aspect[s] = parent_resolved.replace("StrategyBehaviorElement", "BehaviorElement")
            elif parent_resolved.endswith("LayerElement"):
                element_layer[s] = parent_resolved
            elif "core#Element" not in parent_resolved and "core#QualifiedRelationship" not in parent_resolved:
                # It's an aspect class or concrete parent
                local = short_name(parent_resolved)
                if local in ("BehaviorElement", "InternalBehaviorElement", "ExternalBehaviorElement",
                             "Event", "Process", "Function", "Interaction",
                             "StructureElement", "ActiveStructureElement",
                             "InternalActiveStructureElement", "ExternalActiveStructureElement",
                             "Collaboration", "PassiveStructureElement", "MotivationElement",
                             "CompositeElement"):
                    element_aspect[s] = parent_resolved
                else:
                    # Concrete parent like :Node, :Requirement, :BusinessObject
                    element_parent[s] = parent_resolved

    for m in re.finditer(r'(:\w+)\s+[^.]*?skos:prefLabel\s+"([^"]+)"', onto_content):
        s = resolve_prefixes(m.group(1), onto_prefixes)
        element_labels[s] = m.group(2).replace("@en", "").strip()

    def label_for(iri):
        return labels.get(iri) or element_labels.get(iri) or short_name(iri)

    # Layer display order and colors
    layer_order = [
        "StrategyLayerElement",
        "BusinessLayerElement",
        "ApplicationLayerElement",
        "TechnologyLayerElement",
        "PhysicalLayerElement",
        "ImplementationAndMigrationLayerElement",
    ]
    layer_colors = {
        "StrategyLayerElement": "#f59e0b",
        "BusinessLayerElement": "#fbbf24",
        "ApplicationLayerElement": "#60a5fa",
        "TechnologyLayerElement": "#34d399",
        "PhysicalLayerElement": "#a78bfa",
        "ImplementationAndMigrationLayerElement": "#f472b6",
    }
    aspect_colors = {
        "InternalActiveStructureElement": "#3b82f6",
        "ExternalActiveStructureElement": "#6366f1",
        "ActiveStructureElement": "#818cf8",
        "Collaboration": "#8b5cf6",
        "InternalBehaviorElement": "#10b981",
        "ExternalBehaviorElement": "#14b8a6",
        "Event": "#06b6d4",
        "Process": "#10b981",
        "Function": "#10b981",
        "Interaction": "#22d3ee",
        "PassiveStructureElement": "#f97316",
        "StructureElement": "#fb923c",
        "MotivationElement": "#ec4899",
        "CompositeElement": "#a855f7",
        "BehaviorElement": "#34d399",
    }

    # Collect concrete elements
    all_elements = set()
    for s in list(element_layer.keys()) + list(element_aspect.keys()):
        if s not in subclass_of:  # not an abstract class
            all_elements.add(s)
    # Also add elements that only have a concrete parent (Device, SystemSoftware, etc.)
    for s, parent in element_parent.items():
        if parent in all_elements or parent in element_layer or parent in element_aspect:
            all_elements.add(s)

    # ── Build "By Layer" tree ──
    layer_tree = {"name": "ArchiMate 3.2 Elements", "children": [], "_type": "root"}

    # Motivation (no layer annotation)
    motivation_elements = [e for e in all_elements if
                           element_aspect.get(e) and "MotivationElement" in element_aspect.get(e, "") and
                           not element_layer.get(e)]
    if motivation_elements:
        mot_children = []
        for e in sorted(motivation_elements, key=label_for):
            node = {"name": label_for(e), "iri": short_name(e), "_color": aspect_colors.get("MotivationElement", "#999")}
            # Check for sub-elements
            subs = [s for s, p in element_parent.items() if p == e]
            if subs:
                node["children"] = [{"name": label_for(s), "iri": short_name(s), "_color": node["_color"]} for s in sorted(subs, key=label_for)]
            mot_children.append(node)
        layer_tree["children"].append({
            "name": "Motivation",
            "children": mot_children,
            "_color": "#ec4899",
            "_type": "layer"
        })

    for layer_key in layer_order:
        layer_iri = am_ns + layer_key
        layer_elements = [e for e in all_elements if element_layer.get(e) == layer_iri]
        if not layer_elements:
            continue

        # Group by aspect within layer
        aspect_groups = defaultdict(list)
        for e in layer_elements:
            aspect = element_aspect.get(e, "Other")
            aspect_key = short_name(aspect) if aspect else "Other"
            aspect_groups[aspect_key].append(e)

        layer_children = []
        for aspect_key in sorted(aspect_groups.keys()):
            elements = aspect_groups[aspect_key]
            aspect_children = []
            for e in sorted(elements, key=label_for):
                node = {"name": label_for(e), "iri": short_name(e),
                        "_color": aspect_colors.get(aspect_key, "#999")}
                # Check for sub-elements (Device -> Node, etc.)
                subs = [s for s, p in element_parent.items() if p == e and s in all_elements]
                if subs:
                    node["children"] = [{"name": label_for(s), "iri": short_name(s), "_color": node["_color"]}
                                        for s in sorted(subs, key=label_for)]
                aspect_children.append(node)
            layer_children.append({
                "name": aspect_key.replace("Element", "").replace("Internal", "Internal ").replace("External", "External ").replace("Passive", "Passive ").replace("Active", "Active ").strip(),
                "children": aspect_children,
                "_color": aspect_colors.get(aspect_key, "#999"),
                "_type": "aspect"
            })

        display_name = layer_key.replace("LayerElement", "").replace("AndMigration", " & Migration")
        layer_tree["children"].append({
            "name": display_name,
            "children": layer_children,
            "_color": layer_colors.get(layer_key, "#999"),
            "_type": "layer"
        })

    # Composite (no layer)
    composite_elements = [e for e in all_elements if
                          element_aspect.get(e) and "CompositeElement" in element_aspect.get(e, "") and
                          not element_layer.get(e)]
    if composite_elements:
        comp_children = [{"name": label_for(e), "iri": short_name(e), "_color": aspect_colors.get("CompositeElement", "#999")}
                         for e in sorted(composite_elements, key=label_for)]
        layer_tree["children"].append({
            "name": "Composite",
            "children": comp_children,
            "_color": "#a855f7",
            "_type": "layer"
        })

    # ── Build "By Aspect" tree ──
    aspect_tree = {"name": "ArchiMate 3.2 by Aspect", "children": [], "_type": "root"}
    all_aspects = set()
    for e in all_elements:
        a = element_aspect.get(e)
        if a:
            all_aspects.add(a)

    for aspect_iri in sorted(all_aspects, key=short_name):
        aspect_key = short_name(aspect_iri)
        elements = [e for e in all_elements if element_aspect.get(e) == aspect_iri]
        if not elements:
            continue
        children = []
        for e in sorted(elements, key=label_for):
            layer = element_layer.get(e)
            layer_tag = short_name(layer).replace("LayerElement", "") if layer else ""
            node = {"name": label_for(e), "iri": short_name(e),
                    "_color": layer_colors.get(short_name(layer), "#999") if layer else aspect_colors.get(aspect_key, "#999"),
                    "_tag": layer_tag}
            subs = [s for s, p in element_parent.items() if p == e and s in all_elements]
            if subs:
                node["children"] = [{"name": label_for(s), "iri": short_name(s), "_color": node["_color"], "_tag": layer_tag}
                                    for s in sorted(subs, key=label_for)]
            children.append(node)
        display = aspect_key.replace("Element", "").replace("Internal", "Internal ").replace("External", "External ").replace("Passive", "Passive ").replace("Active", "Active ").strip()
        aspect_tree["children"].append({
            "name": display,
            "children": children,
            "_color": aspect_colors.get(aspect_key, "#999"),
            "_type": "aspect"
        })

    # ── Relationship types ──
    rel_tree = {"name": "ArchiMate 3.2 Relationships", "children": [], "_type": "root"}
    rel_categories = {
        "Structural": ["Composition", "Aggregation", "Assignment", "Realization"],
        "Dependency": ["Serving", "Access", "Influence"],
        "Dynamic": ["Triggering", "Flow"],
        "Other": ["Specialization", "Association"],
    }
    rel_colors = {"Structural": "#3b82f6", "Dependency": "#f59e0b", "Dynamic": "#10b981", "Other": "#a855f7"}
    for cat, rels in rel_categories.items():
        children = [{"name": r, "iri": r, "_color": rel_colors[cat]} for r in rels]
        rel_tree["children"].append({"name": cat, "children": children, "_color": rel_colors[cat], "_type": "category"})

    return {
        "byLayer": layer_tree,
        "byAspect": aspect_tree,
        "relationships": rel_tree,
        "_raw": {
            "element_layer": element_layer,
            "element_aspect": element_aspect,
            "element_labels": element_labels,
            "element_parent": element_parent,
            "all_elements": all_elements,
            "amtax_ns": amtax_ns,
            "am_ns": am_ns,
            "labels": labels,
            "short_name": short_name,
            "label_for": label_for,
        },
    }


# ── SKOS Turtle generation ──────────────────────────────────────

def generate_skos(raw):
    """Generate a full SKOS taxonomy Turtle file with concrete elements as skos:Concept."""

    element_layer = raw["element_layer"]
    element_aspect = raw["element_aspect"]
    element_labels = raw["element_labels"]
    element_parent = raw["element_parent"]
    all_elements = raw["all_elements"]
    amtax_ns = raw["amtax_ns"]
    am_ns = raw["am_ns"]
    short_name = raw["short_name"]
    label_for = raw["label_for"]

    today = date.today().isoformat()

    # Layer and aspect SKOS concept mappings (tax concept -> amtax abstract class local name)
    layer_concepts = {
        "StrategyLayerElement": ("StrategyLayer", "Strategy Layer"),
        "BusinessLayerElement": ("BusinessLayer", "Business Layer"),
        "ApplicationLayerElement": ("ApplicationLayer", "Application Layer"),
        "TechnologyLayerElement": ("TechnologyLayer", "Technology Layer"),
        # Physical elements extend the Technology Layer and are part of it (3.2, section 10.5).
        "PhysicalLayerElement": ("TechnologyLayer", "Technology Layer"),
        "ImplementationAndMigrationLayerElement": ("ImplementationAndMigrationLayer", "Implementation & Migration Layer"),
    }
    aspect_concepts = {
        "InternalActiveStructureElement": ("InternalActiveStructure", "Internal Active Structure"),
        "ExternalActiveStructureElement": ("ExternalActiveStructure", "External Active Structure"),
        "ActiveStructureElement": ("ActiveStructureAspect", "Active Structure"),
        "Collaboration": ("InternalActiveStructure", "Internal Active Structure"),
        "InternalBehaviorElement": ("InternalBehavior", "Internal Behavior"),
        "ExternalBehaviorElement": ("ExternalBehavior", "External Behavior"),
        "Event": ("EventAspect", "Event"),
        "Process": ("InternalBehavior", "Internal Behavior"),
        "Function": ("InternalBehavior", "Internal Behavior"),
        "Interaction": ("InternalBehavior", "Internal Behavior"),
        "PassiveStructureElement": ("PassiveStructureAspect", "Passive Structure"),
        "StructureElement": ("StructureAspect", "Structure"),
        "MotivationElement": ("MotivationAspect", "Motivation"),
        "CompositeElement": ("CompositeAspect", "Composite"),
        "BehaviorElement": ("BehaviorAspect", "Behavior"),
    }

    lines = []
    lines.append(f"""@prefix owl:      <http://www.w3.org/2002/07/owl#> .
@prefix rdfs:     <http://www.w3.org/2000/01/rdf-schema#> .
@prefix skos:     <http://www.w3.org/2004/02/skos/core#> .
@prefix dc:       <http://purl.org/dc/elements/1.1/> .
@prefix dcterms:  <http://purl.org/dc/terms/> .
@prefix cc:       <http://creativecommons.org/ns#> .

@prefix am:       <{am_ns}> .
@prefix amtax:    <{amtax_ns}> .

# ═══════════════════════════════════════════════════════════════
# GENERATED FILE — Do not edit manually.
# Produced by: .scripts/generate-archimate-tree.py
# Date: {today}
#
# Full SKOS taxonomy with concrete ArchiMate elements typed as
# skos:Concept and linked to their layer/aspect categories via
# skos:broader. Use with standard SKOS tools (SKOS Play,
# VocBench, Skosmos) for visualization and navigation.
# ═══════════════════════════════════════════════════════════════

<{amtax_ns.rstrip('#')}/generated-full-taxonomy>
    a                  owl:Ontology ;
    cc:license         "http://creativecommons.org/licenses/by/4.0/" ;
    dc:title           "Linked.Archi ArchiMate 3.2 Full SKOS Taxonomy (Generated)"@en ;
    dc:description     "Generated SKOS taxonomy with concrete ArchiMate elements classified by layer and aspect."@en ;
    dcterms:created    "{today}"^^<http://www.w3.org/2001/XMLSchema#date> ;
    owl:imports        <{amtax_ns.rstrip('#')}> ;
.""")

    # Emit each concrete element as a skos:Concept with broader links
    lines.append("\n\n# ── Concrete Elements as SKOS Concepts ──\n")

    for elem_iri in sorted(all_elements, key=label_for):
        local = short_name(elem_iri)
        label = label_for(elem_iri)

        # Determine broader concepts
        broaders = []

        # Layer broader
        layer_iri = element_layer.get(elem_iri)
        if layer_iri:
            layer_local = short_name(layer_iri)
            if layer_local in layer_concepts:
                broaders.append(f"amtax:{layer_concepts[layer_local][0]}")

        # Aspect broader
        aspect_iri = element_aspect.get(elem_iri)
        if aspect_iri:
            aspect_local = short_name(aspect_iri)
            if aspect_local in aspect_concepts:
                broaders.append(f"amtax:{aspect_concepts[aspect_local][0]}")

        # Concrete parent broader (e.g., Device -> Node)
        parent_iri = element_parent.get(elem_iri)
        if parent_iri and parent_iri in all_elements:
            parent_local = short_name(parent_iri)
            broaders.append(f"am:{parent_local}")

        broader_str = ""
        if broaders:
            broader_lines = " ,\n                   ".join(broaders)
            broader_str = f"\n    skos:broader   {broader_lines} ;"

        lines.append(f"""am:{local}
    a              skos:Concept ;
    skos:prefLabel "{label}"@en ;{broader_str}
    skos:inScheme  amtax:ArchiMateConceptScheme .
""")

    # Emit narrower links on the layer/aspect SKOS concepts
    lines.append("\n# ── Layer concept narrower links (generated) ──\n")

    layer_members = defaultdict(list)
    for elem_iri in all_elements:
        layer_iri = element_layer.get(elem_iri)
        if layer_iri:
            layer_local = short_name(layer_iri)
            if layer_local in layer_concepts:
                concept_local = layer_concepts[layer_local][0]
                layer_members[concept_local].append(f"am:{short_name(elem_iri)}")

    # Motivation (no layer)
    for elem_iri in all_elements:
        if not element_layer.get(elem_iri):
            aspect_iri = element_aspect.get(elem_iri)
            if aspect_iri and "MotivationElement" in short_name(aspect_iri):
                layer_members["MotivationAspect"].append(f"am:{short_name(elem_iri)}")

    for concept_local, members in sorted(layer_members.items()):
        members_str = " ,\n                   ".join(sorted(members))
        lines.append(f"""amtax:{concept_local}
    skos:narrower  {members_str} .
""")

    lines.append("\n# ── Aspect concept narrower links (generated) ──\n")

    aspect_members = defaultdict(list)
    for elem_iri in all_elements:
        aspect_iri = element_aspect.get(elem_iri)
        if aspect_iri:
            aspect_local = short_name(aspect_iri)
            if aspect_local in aspect_concepts:
                concept_local = aspect_concepts[aspect_local][0]
                aspect_members[concept_local].append(f"am:{short_name(elem_iri)}")

    for concept_local, members in sorted(aspect_members.items()):
        members_str = " ,\n                   ".join(sorted(members))
        lines.append(f"""amtax:{concept_local}
    skos:narrower  {members_str} .
""")

    return "\n".join(lines)


# ── HTML template ────────────────────────────────────────────────

HTML_TEMPLATE = r'''<!doctype html>
<html lang="en">
<head>
<meta charset="utf-8"/>
<meta name="viewport" content="width=device-width,initial-scale=1"/>
<title>Linked.Archi ArchiMate 3.2 — Ontology Tree</title>
<script src="https://cdn.jsdelivr.net/npm/d3@7"></script>
<style>
:root{--bg:#0b0f14;--panel:#121926;--text:#e6edf3;--muted:#9aa4b2;--border:#223041;--chip:#182234;--link:#7dd3fc}
*{box-sizing:border-box}
body{margin:0;font-family:system-ui,-apple-system,Segoe UI,Roboto,Helvetica,Arial,sans-serif;background:var(--bg);color:var(--text);line-height:1.45}
header{padding:18px 22px;border-bottom:1px solid var(--border);background:linear-gradient(180deg,rgba(18,25,38,.95),rgba(11,15,20,.95));position:sticky;top:0;z-index:20;backdrop-filter:blur(8px)}
header h1{margin:0;font-size:18px;font-weight:650}
header p{margin:6px 0 0;color:var(--muted);font-size:13px;max-width:1100px}
a{color:var(--link);text-decoration:none}
.tabs{display:flex;gap:4px;padding:12px 22px 0;background:var(--bg)}
.tab{padding:8px 16px;border:1px solid var(--border);border-bottom:none;border-radius:8px 8px 0 0;background:var(--bg);color:var(--muted);cursor:pointer;font-size:13px;font-weight:500}
.tab.active{background:var(--panel);color:var(--text);border-color:var(--border)}
.card{background:var(--panel);border:1px solid var(--border);border-radius:0 0 12px 12px;margin:0 22px 22px;overflow:hidden}
.tree-wrap{padding:16px;overflow:auto}
svg.tree{display:block}
.node circle{stroke-width:2;cursor:pointer}
.node text{font-size:12px;fill:var(--text)}
.node .tag{font-size:10px;fill:var(--muted)}
.link{fill:none;stroke:var(--border);stroke-width:1.5}
.stats{padding:12px 22px;color:var(--muted);font-size:12px;display:flex;gap:20px}
.stats span{color:var(--text);font-weight:600}
</style>
</head>
<body>
<header>
<h1>Linked.Archi ArchiMate 3.2 — Ontology Tree</h1>
<p>Interactive visualization of the ArchiMate metamodel classification. Generated from
<code>archimate3.2-tax.ttl</code> (classification vocabulary) and <code>archimate3.2-onto.ttl</code>
(concrete elements). Elements are classified via <code>rdfs:subClassOf</code> to abstract
layer and aspect classes per AM-DD-1.</p>
</header>
<div class="stats" id="stats"></div>
<div class="tabs" id="tabs"></div>
<div class="card"><div class="tree-wrap" id="treeWrap"></div></div>

<script>
const DATA = %%DATA%%;
const views = [
  {key:"byLayer", label:"By Layer"},
  {key:"byAspect", label:"By Aspect"},
  {key:"relationships", label:"Relationships"}
];
let currentView = "byLayer";

// Stats
const countLeaves = n => n.children ? n.children.reduce((s,c) => s + countLeaves(c), 0) : 1;
const totalElements = countLeaves(DATA.byLayer);
const totalRels = countLeaves(DATA.relationships);
const layers = DATA.byLayer.children.length;
d3.select("#stats").html(
  `<div>Elements: <span>${totalElements}</span></div>` +
  `<div>Layers: <span>${layers}</span></div>` +
  `<div>Relationship types: <span>${totalRels}</span></div>` +
  `<div>View: <span id="viewLabel">${views[0].label}</span></div>`
);

// Tabs
const tabsDiv = d3.select("#tabs");
views.forEach(v => {
  tabsDiv.append("div")
    .attr("class", "tab" + (v.key === currentView ? " active" : ""))
    .text(v.label)
    .on("click", () => { currentView = v.key; renderTabs(); renderTree(); });
});
function renderTabs() {
  tabsDiv.selectAll(".tab").attr("class", (d,i) => "tab" + (views[i].key === currentView ? " active" : ""));
  d3.select("#viewLabel").text(views.find(v => v.key === currentView).label);
}

// Tree rendering
const wrap = d3.select("#treeWrap");
const margin = {top: 20, right: 200, bottom: 20, left: 60};

function renderTree() {
  wrap.html("");
  const data = DATA[currentView];
  const root = d3.hierarchy(data);
  root.descendants().forEach(d => { d._children = d.children; });

  const dx = 28;
  const dy = 220;

  const tree = d3.tree().nodeSize([dx, dy]);
  tree(root);

  let x0 = Infinity, x1 = -Infinity;
  root.each(d => { if (d.x > x1) x1 = d.x; if (d.x < x0) x0 = d.x; });
  const width = (root.height + 1) * dy + margin.left + margin.right;
  const height = x1 - x0 + margin.top + margin.bottom + dx;

  const svg = wrap.append("svg")
    .attr("class", "tree")
    .attr("width", width)
    .attr("height", height)
    .attr("viewBox", [-margin.left, x0 - margin.top - dx/2, width, height]);

  const g = svg.append("g");

  // Links
  g.selectAll(".link")
    .data(root.links())
    .join("path")
    .attr("class", "link")
    .attr("d", d3.linkHorizontal().x(d => d.y).y(d => d.x));

  // Nodes
  const node = g.selectAll(".node")
    .data(root.descendants())
    .join("g")
    .attr("class", "node")
    .attr("transform", d => `translate(${d.y},${d.x})`);

  node.append("circle")
    .attr("r", d => d.children ? 6 : 4.5)
    .attr("fill", d => d.data._color || "#555")
    .attr("stroke", d => d.children ? d.data._color || "#555" : "none")
    .attr("fill-opacity", d => d.children ? 0.3 : 1)
    .on("click", (event, d) => {
      if (d.children) { d._children = d.children; d.children = null; }
      else if (d._children) { d.children = d._children; d._children = null; }
      renderTree();
    });

  node.append("text")
    .attr("dy", "0.32em")
    .attr("x", d => d.children ? -10 : 10)
    .attr("text-anchor", d => d.children ? "end" : "start")
    .text(d => d.data.name)
    .attr("fill", d => d.depth === 0 ? "var(--link)" : "var(--text)");

  // Layer/aspect tags on leaf nodes
  node.filter(d => d.data._tag)
    .append("text")
    .attr("class", "tag")
    .attr("dy", "0.32em")
    .attr("x", d => (d.children ? -10 : 10) + (d.data.name.length * 7 + 8))
    .attr("text-anchor", "start")
    .text(d => d.data._tag);
}

renderTree();
</script>
</body>
</html>'''


# ── Main ─────────────────────────────────────────────────────────

def main():
    print(f"Reading {TAX_FILE.name} ...")
    print(f"Reading {ONTO_FILE.name} ...")
    trees = build_tree()

    OUT_DIR.mkdir(parents=True, exist_ok=True)

    # 1. D3 tree HTML
    data_json = json.dumps({k: v for k, v in trees.items() if k != "_raw"}, indent=None)
    html = HTML_TEMPLATE.replace("%%DATA%%", data_json)
    OUT_HTML.write_text(html)
    print(f"Generated: {OUT_HTML.relative_to(REPO_ROOT)}")

    # 2. Full SKOS taxonomy
    skos_ttl = generate_skos(trees["_raw"])
    OUT_SKOS.write_text(skos_ttl)
    print(f"Generated: {OUT_SKOS.relative_to(REPO_ROOT)}")

    # Stats
    def count_leaves(node):
        if "children" not in node:
            return 1
        return sum(count_leaves(c) for c in node["children"])

    print(f"  Elements (by layer): {count_leaves(trees['byLayer'])}")
    print(f"  Relationship types:  {count_leaves(trees['relationships'])}")
    print(f"  SKOS concepts:       {len(trees['_raw']['all_elements'])}")


if __name__ == "__main__":
    main()
