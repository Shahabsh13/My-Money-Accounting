#!/usr/bin/env python3
"""Text-centre deltas between a reference dump (<name>.txt from capture.cjs) and a Native bounds file
(<name>.bounds.txt written by SemanticsBoundsDump in the screenshot tests). All values are dp (= CSS px).

usage: text-delta.py REF_DIR NATIVE_DIR name [name ...] [--limit=2] [--miny=Y] [--maxy=Y] [--quiet]
For every Native text node whose exact text also occurs in the reference, the nearest reference element with that text is
paired; dCy = vertical centre delta, dR/dL = right/left edge deltas. With --loose, a Native text with no exact match is
also paired by its text without digits, separators, spaces and bidi marks (the reference dump keeps only an element's own
text, so «سقف ماهانه: ۳۰،۰۰۰،۰۰۰ ریال» pairs with the line box «سقف ماهانه:  ریال» whose digits sit in a font-mono child). Lines with |dCy| > limit, or both edges > limit, are
listed. The summary line per name: matched, max |dCy|, mean |dCy|, count over the limit, Native-only texts.
"""
import os
import re
import sys

args = [a for a in sys.argv[1:] if not a.startswith('--')]
opts = dict(a[2:].split('=', 1) if '=' in a else (a[2:], '1') for a in sys.argv[1:] if a.startswith('--'))
limit = float(opts.get('limit', 2))
miny = float(opts.get('miny', '-1e9'))
maxy = float(opts.get('maxy', '1e9'))  # only Native texts whose top lies in [miny, maxy] (e.g. above the bottom bar)
ref_dir, nat_dir, names = args[0], args[1], args[2:]
R = re.compile(r'<(\w+)> "(.+?)" \[([\d.\-]+),([\d.\-]+) ([\d.]+)x([\d.]+)\]')
N = re.compile(r'\[([\d.\-]+),([\d.\-]+) ([\d.]+)x([\d.]+)\] text="(.*?)"')


def norm(t):
    return t.replace('\u2060', '').replace('\u200b', '').replace('\u00a0', ' ').strip()


LOOSE = re.compile(r'[\s\-0-9\u06F0-\u06F9\u0660-\u0669\u060C,/٪%\u2066-\u2069\u200e\u200f\u200c()]')


def loose(t):
    return LOOSE.sub('', t)


for n in names:
    ref, nat = {}, {}
    rpath = os.path.join(ref_dir, n + '.txt')
    if not os.path.exists(rpath):
        print(f'{n}: no reference dump')
        continue
    for line in open(rpath, encoding='utf8'):
        m = R.search(line)
        if m and m.group(2).strip():
            ref.setdefault(norm(m.group(2)), []).append(tuple(map(float, m.group(3, 4, 5, 6))))
    bpath = os.path.join(nat_dir, n + '.bounds.txt')
    if not os.path.exists(bpath):
        print(f'{n}: no native bounds')
        continue
    for line in open(bpath, encoding='utf8'):
        m = N.search(line)
        if m:
            box = tuple(map(float, m.group(1, 2, 3, 4)))
            if (box[2] == 0 and box[3] == 0) or not (miny <= box[1] <= maxy):
                continue  # not placed (e.g. a LazyColumn item outside the viewport)
            nat.setdefault(norm(m.group(5)), []).append(box)
    if 'loose' in opts:
        lref = {}
        for t, boxes in ref.items():
            if loose(t):
                lref.setdefault(loose(t), []).extend(boxes)
        for t in list(nat):
            if t not in ref and loose(t) in lref:
                ref[t] = lref[loose(t)]
    bad, cys = [], []
    for t, boxes in nat.items():
        if t not in ref:
            continue
        for b in boxes:
            a = min(ref[t], key=lambda a: abs(a[1] - b[1]) + abs(a[0] + a[2] - b[0] - b[2]))
            dr = (b[0] + b[2]) - (a[0] + a[2])
            dl = b[0] - a[0]
            cy = (b[1] + b[3] / 2) - (a[1] + a[3] / 2)
            cys.append(abs(cy))
            if abs(cy) > limit or (abs(dr) > limit and abs(dl) > limit):
                bad.append(f'  {t[:40]!r}: ref={a} nat={b} dCy={cy:.1f} dR={dr:.1f} dL={dl:.1f}')
    only = [t[:30] for t in nat if t not in ref]
    mx = max(cys) if cys else 0
    mean = sum(cys) / len(cys) if cys else 0
    over = sum(1 for c in cys if c > limit)
    print(f'{n}: matched {len(cys)}, max|dCy| {mx:.1f}, mean|dCy| {mean:.2f}, |dCy|>{limit:g}: {over}; off {len(bad)}; native-only {len(only)} {only[:6]}')
    if 'quiet' not in opts:
        print('\n'.join(bad))
