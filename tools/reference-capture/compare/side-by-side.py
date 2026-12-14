#!/usr/bin/env python3
"""Reference (left) and Native (right, scaled to 393 wide) side by side, one cmp-<name>.png per pair.

usage: side-by-side.py REF_DIR NATIVE_DIR OUT_DIR [name-prefix ...]
Pairs every <name>.png present in both folders (Native files come from the CI artifact `native-screenshots`).
Needs Pillow.
"""
import os
import sys
from PIL import Image

ref_dir, nat_dir, out = sys.argv[1:4]
prefixes = sys.argv[4:]
os.makedirs(out, exist_ok=True)
for f in sorted(os.listdir(ref_dir)):
    if not f.endswith('.png') or (prefixes and not any(f.startswith(p) for p in prefixes)):
        continue
    nat = os.path.join(nat_dir, f)
    if not os.path.exists(nat):
        print('no native', f)
        continue
    a = Image.open(os.path.join(ref_dir, f)).convert('RGB')
    b = Image.open(nat).convert('RGB')
    b = b.resize((393, round(b.height * 393 / b.width)), Image.LANCZOS)
    c = Image.new('RGB', (393 * 2 + 10, max(a.height, b.height)), 'red')
    c.paste(a, (0, 0))
    c.paste(b, (403, 0))
    c.save(os.path.join(out, 'cmp-' + f))
print('ok')
