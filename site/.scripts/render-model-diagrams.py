#!/usr/bin/env python3
"""Render Linked.Archi TTL model files to SVG diagrams.

Reads a TTL model file containing arch-vis:ArchNode and arch-vis:Link
definitions with explicit coordinates, and renders them as SVG using
the ArchiMate notation icons resolved from the notation file.

Usage:
    python3 .scripts/render-model-diagrams.py model.ttl [model2.ttl ...]
    python3 .scripts/render-model-diagrams.py --all

The output SVG is written alongside the TTL file (same name, .svg extension).

The notation files and the icons are read from the tree this script is in, so run the copy of an
assembled tree, and give it the model's path in the repository to have the SVG written there:
--all renders the tree's own copies of the models.

Model vocabulary (from core-vis):
    arch-vis:ArchNode    — diagram node with bounds (x, y, w, h) linked to an element
    arch-vis:Link        — connector between two nodes; relationship type resolved
                           from direct predicates between the linked elements
    arch-vis:bendPoint-x — optional: x-coordinate for orthogonal (90°) routing
    arch-vis:bendPoint-y — optional: y-coordinate (used with bendPoint-x)
    arch:Diagram         — the view; skos:prefLabel becomes the SVG title

Links without bend points render as straight lines.
Links with bend points render as orthogonal polylines (horizontal → vertical → horizontal).

Models are RDF 1.2 Turtle: a qualified relationship reifies its triple with a triple term
(rdf:reifies <<( s p o )>>), which rdflib cannot parse. pyoxigraph reads the file, and the
statements without a triple term go into the rdflib graph the renderer works on; it reads
nodes, links, bounds, types and the direct predicates, never a triple term. Without
pyoxigraph, rdflib parses the file, which works for RDF 1.1 Turtle only.

With --all, a model that cannot be rendered is reported and the others are rendered;
the exit code is 1 if any failed.
"""

import sys
import os
import math
import base64
from pathlib import Path
from rdflib import Graph, Namespace, URIRef, Literal, BNode, RDF, RDFS
from rdflib.namespace import SKOS, OWL, XSD

try:
    import pyoxigraph
except ImportError:  # RDF 1.1 Turtle still renders, through rdflib alone
    pyoxigraph = None

ARCH = Namespace("https://meta.linked.archi/core#")
ARCH_VIS = Namespace("https://meta.linked.archi/core-vis#")
AM4 = Namespace("https://meta.linked.archi/archimate4/onto#")
AM3 = Namespace("https://meta.linked.archi/archimate3/onto#")

SCRIPT_DIR = Path(__file__).parent
ROOT_DIR = SCRIPT_DIR.parent
ICONS_DIR_V4 = ROOT_DIR / "modelingLanguages" / "archimate" / "4.0" / "icons"
ICONS_DIR_V3 = ROOT_DIR / "modelingLanguages" / "archimate" / "3.2" / "icons"
MODELING_LANGS_DIR = ROOT_DIR / "modelingLanguages"


def _rdflib_term(term):
    """A pyoxigraph term as rdflib's: an IRI, a blank node or a literal; None for a triple term."""
    if isinstance(term, pyoxigraph.NamedNode):
        return URIRef(term.value)
    if isinstance(term, pyoxigraph.BlankNode):
        return BNode(term.value)
    if isinstance(term, pyoxigraph.Literal):
        if term.language:
            return Literal(term.value, lang=term.language)
        if term.datatype.value == str(XSD.string):
            return Literal(term.value)
        return Literal(term.value, datatype=URIRef(term.datatype.value))
    return None


def load_turtle(path, graph=None):
    """Parse a Turtle file, RDF 1.2 included, into an rdflib graph, leaving out the statements
    that hold a triple term."""
    graph = Graph() if graph is None else graph
    if pyoxigraph is None:
        try:
            graph.parse(str(path), format="turtle")
        except Exception as e:
            if "<<(" in Path(path).read_text(encoding="utf-8"):
                raise RuntimeError(f"{path} is RDF 1.2 Turtle, which rdflib cannot parse: install pyoxigraph "
                                   "(pip install pyoxigraph==0.5.13)") from e
            raise
        return graph
    base = Path(path).resolve().as_uri()
    for quad in pyoxigraph.parse(path=str(path), format=pyoxigraph.RdfFormat.TURTLE, base_iri=base):
        s, p, o = _rdflib_term(quad.subject), _rdflib_term(quad.predicate), _rdflib_term(quad.object)
        if s is not None and o is not None:
            graph.add((s, p, o))
    return graph


def load_notation_graph():
    """Load all notation files for icon/style resolution across all modelling languages."""
    g = Graph()
    for notation_path in MODELING_LANGS_DIR.rglob("*-notation.ttl"):
        try:
            load_turtle(notation_path, g)
        except Exception as e:
            print(f"  ⚠ notation {notation_path.relative_to(ROOT_DIR)} not loaded: {e}", file=sys.stderr)
    return g


def resolve_icon(class_uri, notation_graph):
    """Resolve the icon SVG for a class via the notation file."""
    # Find VisualNotation where arch-vis:notationFor == class_uri
    for notation in notation_graph.subjects(ARCH_VIS.notationFor, class_uri):
        icon_url = notation_graph.value(notation, ARCH.prefVisNotation)
        if icon_url:
            url_str = str(icon_url)
            # Resolve published URL to local path
            # Pattern: https://meta.linked.archi/{namespace}/icons/{name}.svg
            if "meta.linked.archi/" in url_str and "/icons/" in url_str:
                # Extract: archimate4/icons/process.svg, c4/icons/container.svg, etc.
                path_after_host = url_str.split("meta.linked.archi/")[1]
                # Map known namespace prefixes to local directories
                ns_to_dir = {
                    "archimate4/": "archimate/4.0/",
                    "archimate3/": "archimate/3.2/",
                    "archimate/v3/img/": "archimate/3.2/icons/",
                    "c4/": "c4/",
                    "edgy/": "edgy/",
                    "backstage/": "backstage/",
                    "bpmn/": "bpmn/",
                    "uml/": "uml/",
                }
                for ns_prefix, dir_prefix in ns_to_dir.items():
                    if path_after_host.startswith(ns_prefix):
                        relative = path_after_host[len(ns_prefix):]
                        local_path = MODELING_LANGS_DIR / dir_prefix / relative
                        if local_path.exists():
                            with open(local_path, "r") as f:
                                svg_content = f.read()
                            return base64.b64encode(svg_content.encode()).decode()
                        break

    # Fallback: class-name convention — search ArchiMate dirs first, then others
    local = str(class_uri).split("#")[-1]
    name = ""
    for i, c in enumerate(local):
        if c.isupper() and i > 0:
            name += "-"
        name += c.lower()
    # Priority order for fallback
    priority_dirs = [
        ICONS_DIR_V4,
        ICONS_DIR_V3,
    ]
    for icons_dir in priority_dirs:
        icon_path = icons_dir / f"{name}.svg"
        if icon_path.exists():
            with open(icon_path, "r") as f:
                svg_content = f.read()
            return base64.b64encode(svg_content.encode()).decode()
    return None


# Relationship line styles (from ArchiMate notation)
REL_STYLES = {
    "assignedTo": {"label": "assignment", "stroke": "#333", "dash": "", "source": "circle", "target": "closed"},
    "serves": {"label": "serving", "stroke": "#333", "dash": "", "target": "open"},
    "realizes": {"label": "realization", "stroke": "#333", "dash": "6,3", "target": "hollow"},
    "composedOf": {"label": "composition", "stroke": "#333", "dash": "", "source": "filled-diamond", "target": ""},
    "aggregates": {"label": "aggregation", "stroke": "#333", "dash": "", "source": "hollow-diamond", "target": ""},
    "flowsTo": {"label": "flow", "stroke": "#333", "dash": "6,3", "target": "half"},
    "triggers": {"label": "triggering", "stroke": "#333", "dash": "", "target": "closed"},
    "accesses": {"label": "access", "stroke": "#333", "dash": "2,2", "target": "open"},
    "influences": {"label": "influence", "stroke": "#333", "dash": "6,3", "target": "open"},
    "specializes": {"label": "specialization", "stroke": "#333", "dash": "", "target": "hollow"},
    "associatedWith": {"label": "association", "stroke": "#333", "dash": "", "target": ""},
}


# Types of what a model file states besides its elements: no notation is looked up for them.
NON_ELEMENT_TYPES = {ARCH.Diagram, ARCH.View, ARCH.Model, ARCH.Viewpoint, OWL.Ontology, OWL.NamedIndividual,
                     ARCH_VIS.ArchNode, ARCH_VIS.Link}


def validate_model(g, notation_graph):
    """Validate that the model uses existing classes, properties, and notation assets."""
    warnings = []

    # Collect all types used in the model
    for s in g.subjects(RDF.type, None):
        for t in g.objects(s, RDF.type):
            t_str = str(t)
            if "meta.linked.archi" in t_str and t not in NON_ELEMENT_TYPES:
                # Check if this class has a notation entry (i.e., it's a real element type)
                has_notation = any(notation_graph.subjects(ARCH_VIS.notationFor, t))
                if not has_notation:
                    # Fallback: check if icon file exists by convention
                    local = str(t).split("#")[-1]
                    name = ""
                    for i, c in enumerate(local):
                        if c.isupper() and i > 0:
                            name += "-"
                        name += c.lower()
                    icon_exists = (ICONS_DIR_V4 / f"{name}.svg").exists() or (ICONS_DIR_V3 / f"{name}.svg").exists()
                    if not icon_exists:
                        warnings.append(f"  ⚠ Class {t} has no notation entry and no icon file")

    # Check predicates between elements are known relationship types. A qualified relationship
    # (arch:source, arch:target) is not an element: the predicates to and from it are structure.
    element_uris = set()
    for s in g.subjects(RDF.type, None):
        if (s, ARCH.source, None) in g or (s, ARCH.target, None) in g:
            continue
        for t in g.objects(s, RDF.type):
            if "meta.linked.archi" in str(t) and t not in NON_ELEMENT_TYPES:
                element_uris.add(s)

    for s, p, o in g:
        if s in element_uris and o in element_uris and s != o:
            p_local = str(p).split("#")[-1]
            if p_local not in REL_STYLES and "meta.linked.archi" in str(p):
                warnings.append(f"  ⚠ Relationship predicate {p} not in known styles (will render without label/arrowhead)")

    return warnings


def render_model(ttl_path, hide_rel_labels=False):
    """Parse a TTL model and render SVG(s) — one per view found."""
    g = load_turtle(ttl_path)

    # Check model-level annotation for hiding relationship labels
    if not hide_rel_labels:
        for model in g.subjects(RDF.type, ARCH.Model):
            val = g.value(model, ARCH_VIS['hideRelLabels'])
            if val and str(val).lower() in ("true", "1"):
                hide_rel_labels = True
                break

    notation_graph = load_notation_graph()

    # Validate model against known ontology assets
    warnings = validate_model(g, notation_graph)
    for w in warnings:
        print(w, file=sys.stderr)

    # Find all views
    views = list(g.subjects(RDF.type, ARCH.Diagram))
    if not views:
        print(f"  ⚠ No arch:Diagram found in {ttl_path}", file=sys.stderr)
        return []

    rendered = []
    for view in views:
        title = str(g.value(view, SKOS.prefLabel) or g.value(view, RDFS.label) or "")

        # Collect ArchNodes for this view
        nodes = {}
        for node in g.subjects(RDF.type, ARCH_VIS.ArchNode):
            node_view = g.value(node, ARCH_VIS.view)
            if node_view != view:
                continue
            elem = g.value(node, ARCH_VIS.archElement)
            if not elem:
                continue
            x = float(g.value(node, ARCH_VIS['bounds-x']) or 0)
            y = float(g.value(node, ARCH_VIS['bounds-y']) or 0)
            w = float(g.value(node, ARCH_VIS['bounds-w']) or 120)
            h = float(g.value(node, ARCH_VIS['bounds-h']) or 55)

            elem_type = None
            for t in g.objects(elem, RDF.type):
                if "meta.linked.archi" in str(t) and t != OWL.NamedIndividual:
                    elem_type = t
                    break
            label = str(g.value(elem, SKOS.prefLabel) or g.value(elem, RDFS.label) or "")
            icon_b64 = resolve_icon(elem_type, notation_graph) if elem_type else None

            nodes[node] = {
                "elem": elem,
                "type": elem_type,
                "label": label,
                "x": x, "y": y, "w": w, "h": h,
                "icon_b64": icon_b64,
            }

        # Collect Links for this view
        links = []
        for link in g.subjects(RDF.type, ARCH_VIS.Link):
            link_view = g.value(link, ARCH_VIS.view)
            if link_view != view:
                continue
            source_node = g.value(link, ARCH_VIS.source)
            target_node = g.value(link, ARCH_VIS.target)
            if source_node in nodes and target_node in nodes:
                src_elem = nodes[source_node]["elem"]
                tgt_elem = nodes[target_node]["elem"]
                rel_type = None
                for p in g.predicates(src_elem, tgt_elem):
                    p_local = str(p).split("#")[-1]
                    if p_local in REL_STYLES:
                        rel_type = p_local
                        break
                bend_x = g.value(link, ARCH_VIS['bendPoint-x'])
                bend_y = g.value(link, ARCH_VIS['bendPoint-y'])
                stroke_color = g.value(link, ARCH_VIS['strokeColor'])
                links.append({
                    "source": source_node,
                    "target": target_node,
                    "rel_type": rel_type,
                    "bend_x": float(bend_x) if bend_x else None,
                    "bend_y": float(bend_y) if bend_y else None,
                    "stroke_color": str(stroke_color) if stroke_color else None,
                })

        if not nodes:
            continue

        # Calculate SVG dimensions
        padding = 20
        max_x = max((n["x"] + n["w"] for n in nodes.values()), default=400) + padding * 2
        max_y = max((n["y"] + n["h"] for n in nodes.values()), default=300) + padding * 2
        svg_w = int(max_x)
        svg_h = int(max_y)

        # Build SVG
        svg = render_svg(title, nodes, links, svg_w, svg_h, hide_rel_labels=hide_rel_labels)

        # Determine output filename from view local name
        view_local = str(view).split("#")[-1].split("/")[-1]
        rendered.append((view_local, title, svg))

    return rendered


def render_svg(title, nodes, links, svg_w, svg_h, hide_rel_labels=False):
    """Render nodes and links to an SVG string."""
    parts = []
    parts.append(f'''<?xml version="1.0" encoding="utf-8"?>
<svg xmlns="http://www.w3.org/2000/svg" xmlns:xlink="http://www.w3.org/1999/xlink"
     role="img" aria-label="{title}" viewBox="0 0 {svg_w} {svg_h}" width="{svg_w}" height="{svg_h}">
<title>{title}</title>
<style>
  .node-label {{ font-family: -apple-system, BlinkMacSystemFont, "Segoe UI", Roboto, sans-serif; font-size: 11px; text-anchor: middle; fill: #333; }}
  .rel-label {{ font-family: -apple-system, BlinkMacSystemFont, "Segoe UI", Roboto, sans-serif; font-size: 9px; text-anchor: middle; fill: #555; font-style: italic; }}
</style>
<defs>
  <marker id="arrow-closed" markerWidth="8" markerHeight="6" refX="8" refY="3" orient="auto">
    <polygon points="0 0, 8 3, 0 6" fill="#333"/>
  </marker>
  <marker id="arrow-open" markerWidth="8" markerHeight="6" refX="8" refY="3" orient="auto">
    <polyline points="0 0, 8 3, 0 6" fill="none" stroke="#333" stroke-width="1"/>
  </marker>
  <marker id="arrow-hollow" markerWidth="10" markerHeight="8" refX="10" refY="4" orient="auto">
    <polygon points="0 0, 10 4, 0 8" fill="#fff" stroke="#333" stroke-width="1"/>
  </marker>
  <marker id="circle-source" markerWidth="8" markerHeight="8" refX="4" refY="4" orient="auto">
    <circle cx="4" cy="4" r="3" fill="#333"/>
  </marker>
  <marker id="diamond-hollow" markerWidth="16" markerHeight="10" refX="1" refY="5" orient="auto">
    <polygon points="1 5, 8 1, 15 5, 8 9" fill="#fff" stroke="#333" stroke-width="1"/>
  </marker>
  <marker id="diamond-filled" markerWidth="16" markerHeight="10" refX="1" refY="5" orient="auto">
    <polygon points="1 5, 8 1, 15 5, 8 9" fill="#333" stroke="#333" stroke-width="1"/>
  </marker>
</defs>
<rect width="{svg_w}" height="{svg_h}" fill="#ffffff"/>
''')

    # Draw nodes (first, so links render on top)
    for node_data in nodes.values():
        x, y, w, h = node_data["x"], node_data["y"], node_data["w"], node_data["h"]

        if node_data["icon_b64"]:
            parts.append(f'<image x="{x}" y="{y}" width="{w}" height="{h}" href="data:image/svg+xml;base64,{node_data["icon_b64"]}" preserveAspectRatio="none"/>')
        else:
            parts.append(f'<rect x="{x}" y="{y}" width="{w}" height="{h}" rx="8" ry="8" fill="#f5f5f5" stroke="#333" stroke-width="1"/>')

        label_x = x + w / 2
        label_y = y + h / 2 + 4
        parts.append(f'<text x="{label_x:.1f}" y="{label_y:.1f}" class="node-label">{node_data["label"]}</text>')

    # Draw links (after nodes, so they render on top)
    for link in links:
        sn = nodes[link["source"]]
        tn = nodes[link["target"]]
        sx = sn["x"] + sn["w"] / 2
        sy = sn["y"] + sn["h"] / 2
        tx = tn["x"] + tn["w"] / 2
        ty = tn["y"] + tn["h"] / 2

        dx, dy = tx - sx, ty - sy
        dist = math.sqrt(dx*dx + dy*dy)
        if dist > 0:
            ux, uy = dx/dist, dy/dist
            sx_e = sx + ux * (sn["w"]/2 + 2)
            sy_e = sy + uy * (sn["h"]/2 + 2)
            tx_e = tx - ux * (tn["w"]/2 + 2)
            ty_e = ty - uy * (tn["h"]/2 + 2)
        else:
            sx_e, sy_e, tx_e, ty_e = sx, sy, tx, ty

        style = REL_STYLES.get(link["rel_type"], {"label": "", "stroke": "#333", "dash": ""})
        stroke_color = link.get("stroke_color") or style["stroke"]
        dash_attr = f' stroke-dasharray="{style["dash"]}"' if style.get("dash") else ""
        marker = ' marker-end="url(#arrow-closed)"'
        if style.get("target") == "open":
            marker = ' marker-end="url(#arrow-open)"'
        elif style.get("target") == "hollow":
            marker = ' marker-end="url(#arrow-hollow)"'
        elif style.get("target") == "":
            marker = ""

        marker_start = ""
        if style.get("source") == "filled-diamond":
            marker_start = ' marker-start="url(#diamond-filled)"'
        elif style.get("source") == "hollow-diamond":
            marker_start = ' marker-start="url(#diamond-hollow)"'
        elif style.get("source") == "circle":
            marker_start = ""  # drawn explicitly below

        bend_x = link.get("bend_x")
        bend_y = link.get("bend_y")

        if bend_x is not None and bend_y is not None:
            parts.append(f'<polyline points="{sx_e:.1f},{sy_e:.1f} {bend_x:.1f},{sy_e:.1f} {bend_x:.1f},{ty_e:.1f} {tx_e:.1f},{ty_e:.1f}" fill="none" stroke="{stroke_color}" stroke-width="1.2"{dash_attr}{marker_start}{marker}/>')
            label_x, label_y = bend_x, (sy_e + ty_e) / 2 - 8
        else:
            parts.append(f'<line x1="{sx_e:.1f}" y1="{sy_e:.1f}" x2="{tx_e:.1f}" y2="{ty_e:.1f}" stroke="{stroke_color}" stroke-width="1.2"{dash_attr}{marker_start}{marker}/>')
            label_x = (sx_e + tx_e) / 2
            label_y = (sy_e + ty_e) / 2 - 5

        # Draw explicit circle at source edge for assignment
        if style.get("source") == "circle":
            parts.append(f'<circle cx="{sx_e:.1f}" cy="{sy_e:.1f}" r="4" fill="#333"/>')

        if style.get("label") and not hide_rel_labels:
            parts.append(f'<text x="{label_x:.1f}" y="{label_y:.1f}" class="rel-label">{style["label"]}</text>')

    parts.append("</svg>")
    return "\n".join(parts)


def main():
    if len(sys.argv) < 2:
        print("Usage: render-model-diagrams.py [--no-rel-labels] <model.ttl> [model2.ttl ...]")
        print("       render-model-diagrams.py [--no-rel-labels] --all")
        sys.exit(1)

    # Parse flags
    args = sys.argv[1:]
    hide_rel_labels = False
    if "--no-rel-labels" in args:
        hide_rel_labels = True
        args.remove("--no-rel-labels")

    if args[0] == "--all":
        diagrams_dir = ROOT_DIR / "doc" / "assets" / "diagrams"
        ttl_files = list(diagrams_dir.rglob("*.ttl"))
        if not ttl_files:
            print("No .ttl model files found in doc/assets/diagrams/")
            sys.exit(0)
        total = 0
        failed = []
        for ttl_file in sorted(ttl_files):
            print(f"  rendering {ttl_file.relative_to(ROOT_DIR)}")
            try:
                rendered = render_model(str(ttl_file), hide_rel_labels=hide_rel_labels)
            except Exception as e:
                failed.append(ttl_file.relative_to(ROOT_DIR))
                print(f"  ✗ not rendered: {e}")
                continue
            if len(rendered) == 1:
                # Single view: output as same-name .svg
                svg_path = ttl_file.with_suffix(".svg")
                with open(svg_path, "w") as f:
                    f.write(rendered[0][2])
                total += 1
            else:
                # Multiple views: output as {model}-{view-local}.svg
                stem = ttl_file.stem
                for view_local, title, svg in rendered:
                    svg_path = ttl_file.parent / f"{stem}-{view_local}.svg"
                    with open(svg_path, "w") as f:
                        f.write(svg)
                    total += 1
        print(f"✓ Rendered {total} view(s) from {len(ttl_files) - len(failed)} model(s)")
        if failed:
            print(f"✗ {len(failed)} model(s) not rendered: " + ", ".join(str(f) for f in failed))
            sys.exit(1)
    else:
        for ttl_path in args:
            print(f"  rendering {ttl_path}")
            rendered = render_model(ttl_path, hide_rel_labels=hide_rel_labels)
            if len(rendered) == 1:
                svg_path = Path(ttl_path).with_suffix(".svg")
                with open(svg_path, "w") as f:
                    f.write(rendered[0][2])
                print(f"  → {svg_path}")
            else:
                stem = Path(ttl_path).stem
                for view_local, title, svg in rendered:
                    svg_path = Path(ttl_path).parent / f"{stem}-{view_local}.svg"
                    with open(svg_path, "w") as f:
                        f.write(svg)
                    print(f"  → {svg_path} ({title})")


if __name__ == "__main__":
    main()
