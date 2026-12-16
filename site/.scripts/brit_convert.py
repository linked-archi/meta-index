#!/usr/bin/env python3
"""Convert American -> Oxford British spelling in Markdown PROSE only.
Protects: fenced code blocks, inline code, markdown link targets, URLs,
IRIs/prefixed names, file paths, and the frontmatter `tags:` line.
Does NOT touch 'catalog' (handled manually) or capitalized identifiers.
"""
import re, sys

REPLACEMENTS = [
    (r'\bmodeling\b', 'modelling'),
    (r'\bModeling\b', 'Modelling'),
    (r'\bmodeled\b', 'modelled'),
    (r'\bModeled\b', 'Modelled'),
    (r'\bmodeler\b', 'modeller'),
    (r'\bmodelers\b', 'modellers'),
    (r'\bbehavior\b', 'behaviour'),
    (r'\bbehaviors\b', 'behaviours'),
    (r'\bbehavioral\b', 'behavioural'),
    (r'\bcolor\b', 'colour'),
    (r'\bcolors\b', 'colours'),
    (r'\bcolored\b', 'coloured'),
    (r'\bfavor\b', 'favour'),
    (r'\bfavors\b', 'favours'),
    (r'\bFavors\b', 'Favours'),
    (r'\bfavored\b', 'favoured'),
    (r'\bhonor\b', 'honour'),
    (r'\bhonors\b', 'honours'),
    (r'\bneighbor\b', 'neighbour'),
    (r'\bneighbors\b', 'neighbours'),
    (r'\bneighboring\b', 'neighbouring'),
    (r'\bflavor\b', 'flavour'),
    (r'\bflavors\b', 'flavours'),
    (r'\blabeling\b', 'labelling'),
    (r'\blabeled\b', 'labelled'),
    (r'\bLabeled\b', 'Labelled'),
    (r'\bcanceled\b', 'cancelled'),
    (r'\btraveled\b', 'travelled'),
    (r'\bsignaling\b', 'signalling'),
    (r'\bfueled\b', 'fuelled'),
    (r'\bcenter\b', 'centre'),
    (r'\bCenter\b', 'Centre'),
    (r'\bcenters\b', 'centres'),
    (r'\bcentered\b', 'centred'),
    (r'\bcentering\b', 'centring'),
    (r'\bfiber\b', 'fibre'),
    (r'\bfibers\b', 'fibres'),
    (r'\bdialog\b', 'dialogue'),
    (r'\bdialogs\b', 'dialogues'),
    (r'\banalog\b', 'analogue'),
    (r'\bdefense\b', 'defence'),
    (r'\boffense\b', 'offence'),
]

MASK_PATTERNS = [
    re.compile(r'```.*?```', re.DOTALL),
    re.compile(r'(?m)^tags:.*$'),
    re.compile(r'`[^`]*`'),
    re.compile(r'\]\([^)]*\)'),
    re.compile(r'<https?://[^>]+>'),
    re.compile(r'https?://\S+'),
    re.compile(r'\b[\w-]+:[/\w.#\-]+'),
    re.compile(r'\b[\w./#\-]*\.(?:md|ttl|owl|jsonld|nt|dsl|ya?ml|yml|html|sh|csv|png|svg|json)\b'),
]

def convert(text):
    masks = []
    def mask(m):
        masks.append(m.group(0))
        return f"\x00{len(masks)-1}\x00"
    for pat in MASK_PATTERNS:
        text = pat.sub(mask, text)
    for rx, rep in REPLACEMENTS:
        text = re.sub(rx, rep, text)
    def unmask(m):
        return masks[int(m.group(1))]
    return re.sub(r'\x00(\d+)\x00', unmask, text)

if __name__ == '__main__':
    for path in sys.argv[1:]:
        with open(path, encoding='utf-8') as f:
            src = f.read()
        out = convert(src)
        if out != src:
            with open(path, 'w', encoding='utf-8') as f:
                f.write(out)
            print(f"updated {path}")
        else:
            print(f"unchanged {path}")
