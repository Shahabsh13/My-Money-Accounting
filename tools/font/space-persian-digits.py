#!/usr/bin/env python3
"""UI-M4 (N14/B194، تأیید مالک ۲۰۲۶-۱۲-۳۱ ۰۵:۵۶): فاصلهٔ کناری رقم‌های فارسی قلم برنامه.

«۲» و «۳» وزیرمتن متناسب دندانه‌دارند و فاصلهٔ میان دو رقم پشت‌سرهم از فاصلهٔ دندانه‌های درون رقم کمتر است، پس «۳۳» و «۲۳۳» در
۱۰–۱۲sp یکی خوانده می‌شوند. این ابزار به هر رقم فارسی U+06F0…U+06F9 در هر سو DELTA واحد (از ۲۰۴۸) فاصله می‌افزاید
(پهنا + ۲×DELTA، شکل رقم DELTA به راست)؛ شکل هیچ حرف و هیچ نویسهٔ دیگری عوض نمی‌شود. گلیف‌های دیگری که رقم ساده را جزء خود
دارند (مثل `.tnum`) جابه‌جایی را جبران می‌کنند. یک‌بار اجرا می‌شود و idempotent است (نشانه در جدول name، شناسهٔ ۲۵۶).

اجرا: python3 tools/font/space-persian-digits.py app/src/main/res/font/vazirmatn_*.ttf
"""
import sys
from fontTools.ttLib import TTFont

DELTA = 31  # ≈ 0.015em در هر سو ⇒ ≈ 0.03em میان دو رقم (DIGIT_SIDE_BEARING_UNITS در ui/components/WebText.kt)
MARK = "maymoney-ui-m4-digit-spacing-31"


def process(path):
    font = TTFont(path)
    name = font["name"]
    if any(n.nameID == 256 and n.toUnicode() == MARK for n in name.names):
        print(path, "already spaced")
        return
    cmap = font.getBestCmap()
    glyf = font["glyf"]
    hmtx = font["hmtx"]
    targets = [cmap[c] for c in range(0x06F0, 0x06FA)]
    shifted = set()
    for g in targets:
        glyph = glyf[g]
        if not glyph.isComposite():
            glyph.coordinates.translate((DELTA, 0))
            shifted.add(g)
    for g in targets:
        glyph = glyf[g]
        if glyph.isComposite():
            for comp in glyph.components:
                comp.x += DELTA - (DELTA if comp.glyphName in shifted else 0)
    # گلیف‌های دیگری که رقم جابه‌جاشده را جزء خود دارند ظاهرشان ثابت بماند.
    for g in font.getGlyphOrder():
        if g in targets:
            continue
        glyph = glyf[g]
        if glyph.isComposite():
            for comp in glyph.components:
                if comp.glyphName in shifted:
                    comp.x -= DELTA
    for g in font.getGlyphOrder():
        glyf[g].recalcBounds(glyf)
    for g in targets:
        adv, _ = hmtx[g]
        hmtx[g] = (adv + 2 * DELTA, getattr(glyf[g], "xMin", 0))
    name.setName(MARK, 256, 3, 1, 0x409)
    font.save(path)
    print(path, "spaced", len(targets), "digits by", DELTA)


if __name__ == "__main__":
    for p in sys.argv[1:]:
        process(p)
