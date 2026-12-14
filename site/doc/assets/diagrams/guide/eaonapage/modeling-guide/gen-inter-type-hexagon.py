#!/usr/bin/env python3
"""Generates inter-type-relationships.svg — a hexagon of the 6 CSVLOD types with
all 15 directed influence edges (the relationship graph is the complete graph K6).
D2/elk cannot lock positions into a circle, so this diagram is generated directly.
Edge labels are rotated along their edge with a white halo for legibility; the three
diagonals through the centre are pulled toward their source to avoid a pile-up.
Re-run: python3 gen-inter-type-hexagon.py"""
import math, os

cx, cy, R = 500, 460, 300
order = ['C', 'V', 'O', 'D', 'L', 'S']            # clockwise from top, fold order
ang = {n: math.radians(i * 60) for i, n in enumerate(order)}
P = {n: (cx + R * math.sin(ang[n]), cy - R * math.cos(ang[n])) for n in order}
meta = {'C': ('Considerations', '#FF0000'), 'V': ('Visions', '#FF5000'),
        'O': ('Outlines', '#FFAA00'), 'D': ('Designs', '#FFFF00'),
        'L': ('Landscapes', '#91FF00'), 'S': ('Standards', '#00FF00')}
edges = [
    ('C', 'V', 'influenceCreation'), ('C', 'S', 'influenceSelection'),
    ('C', 'L', 'influenceEvolution'), ('C', 'O', 'influenceStructure'),
    ('C', 'D', 'influenceStructure'), ('V', 'O', 'initiateNew'),
    ('V', 'D', 'guideStructure'), ('V', 'L', 'guideEvolution'),
    ('V', 'S', 'guideSelection'), ('O', 'D', 'provideBasis'),
    ('L', 'O', 'provideEnvironment'), ('L', 'D', 'provideEnvironment'),
    ('S', 'O', 'provideGuidelines'), ('S', 'D', 'provideGuidelines'),
    ('S', 'L', 'eventuallyShape'),
]
long_diag = {('C', 'D'), ('V', 'L'), ('S', 'O')}   # pass through the centre

NW, NH, rx, ry = 172, 64, 96, 46   # node box + trim ellipse
def trim(u):
    return 1.0 / math.hypot(u[0] / rx, u[1] / ry)

W, H = 1000, 940
out = [f'<?xml version="1.0" encoding="utf-8"?>',
       f'<svg role="img" aria-label="CSVLOD Inter-Type Relationships" '
       f'xmlns="http://www.w3.org/2000/svg" viewBox="0 0 {W} {H}" '
       f'font-family="Helvetica, Arial, sans-serif">',
       '<title>CSVLOD Inter-Type Relationships</title>'
       '<desc>The six CSVLOD artifact types arranged as a hexagon with all fifteen directed '
       'influence relationships (the complete graph K6). Each arrow is coloured by its source '
       'type and labelled with its property name.</desc>',
       f'<rect width="{W}" height="{H}" fill="#ffffff"/>']

# draw edges (lines + arrowheads) first, so nodes and labels sit on top
for s, t, prop in edges:
    ps, pt = P[s], P[t]
    dx, dy = pt[0] - ps[0], pt[1] - ps[1]
    d = math.hypot(dx, dy); u = (dx / d, dy / d)
    a = (ps[0] + u[0] * trim(u), ps[1] + u[1] * trim(u))
    b = (pt[0] - u[0] * trim((-u[0], -u[1])), pt[1] - u[1] * trim((-u[0], -u[1])))
    col = meta[s][1]
    out.append(f'<line x1="{a[0]:.1f}" y1="{a[1]:.1f}" x2="{b[0]:.1f}" y2="{b[1]:.1f}" '
               f'stroke="{col}" stroke-width="2.5" opacity="0.8"/>')
    L, Wd = 14, 6
    bx = (b[0] - u[0] * L, b[1] - u[1] * L)
    px, py = -u[1], u[0]
    p1 = (bx[0] + px * Wd, bx[1] + py * Wd); p2 = (bx[0] - px * Wd, bx[1] - py * Wd)
    out.append(f'<polygon points="{b[0]:.1f},{b[1]:.1f} {p1[0]:.1f},{p1[1]:.1f} '
               f'{p2[0]:.1f},{p2[1]:.1f}" fill="{col}"/>')

label_pts = []
placed = [P[n] for n in order]      # node centres act as obstacles
cands = [0.30, 0.38, 0.46, 0.54, 0.62, 0.70]
for s, t, prop in edges:
    ps, pt = P[s], P[t]
    dx, dy = pt[0] - ps[0], pt[1] - ps[1]
    # pick the fraction along the edge that sits farthest from everything placed so far
    best, best_t = -1, 0.5
    for f in cands:
        qx, qy = ps[0] + dx * f, ps[1] + dy * f
        near = min(math.hypot(qx - ox, qy - oy) for ox, oy in placed)
        if near > best:
            best, best_t = near, f
    lx, ly = ps[0] + dx * best_t, ps[1] + dy * best_t
    placed.append((lx, ly))
    deg = math.degrees(math.atan2(dy, dx))
    if deg > 90 or deg < -90:
        deg += 180
    label_pts.append((lx, ly, deg, prop))

for lx, ly, deg, prop in label_pts:
    out.append(f'<text x="{lx:.1f}" y="{ly:.1f}" transform="rotate({deg:.1f} {lx:.1f} {ly:.1f})" '
               f'font-size="11.5" text-anchor="middle" dominant-baseline="central" '
               f'paint-order="stroke" stroke="#ffffff" stroke-width="3.5" stroke-linejoin="round" '
               f'fill="#000000">{prop}</text>')

for n in order:
    x, y = P[n]; name, col = meta[n]
    out.append(f'<rect x="{x - NW / 2:.1f}" y="{y - NH / 2:.1f}" width="{NW}" height="{NH}" rx="10" '
               f'fill="{col}" stroke="#00000022" stroke-width="1"/>')
    out.append(f'<text x="{x:.1f}" y="{y:.1f}" fill="#000000" font-size="18" font-weight="600" '
               f'text-anchor="middle" dominant-baseline="central">{name}</text>')
out.append('</svg>')

path = os.path.join(os.path.dirname(__file__), 'inter-type-relationships.svg')
open(path, 'w').write('\n'.join(out))
# report closest label pair as a legibility check
mind = 1e9
for i in range(len(label_pts)):
    for j in range(i + 1, len(label_pts)):
        dd = math.hypot(label_pts[i][0] - label_pts[j][0], label_pts[i][1] - label_pts[j][1])
        mind = min(mind, dd)
print("wrote", path, "| min label-anchor distance:", round(mind, 1))
