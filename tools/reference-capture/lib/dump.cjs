/*
 * Computed-style dump of the visible DOM under one element: one line per element with its own text, box (CSS px = dp),
 * colours, font size/weight/line-height, family, font-feature-settings, padding, margin, gap, radius, opacity, transform,
 * SVG stroke and shadow. compare/text-delta.py reads the `<tag> "text" [x,y wxh]` part of each line.
 */
async function dump(page, findExpression) {
  return page.evaluate((find) => {
    // eslint-disable-next-line no-eval
    const main = eval(find);
    const out = [];
    if (!main) return out;
    const walk = (el, d) => {
      const cs = getComputedStyle(el);
      const r = el.getBoundingClientRect();
      if (cs.display === 'none' || (r.width === 0 && r.height === 0 && el.tagName !== 'svg')) return;
      const own = [...el.childNodes].filter((n) => n.nodeType === 3).map((n) => n.textContent).join('').trim();
      out.push({
        d,
        tag: el.tagName.toLowerCase(),
        cls: (el.getAttribute('class') || '').slice(0, 220),
        text: own,
        x: +r.x.toFixed(1), y: +r.y.toFixed(1), w: +r.width.toFixed(1), h: +r.height.toFixed(1),
        color: cs.color,
        bg: cs.backgroundColor,
        bgi: cs.backgroundImage !== 'none' ? cs.backgroundImage : undefined,
        bc: cs.borderTopWidth !== '0px' ? `${cs.borderTopColor} ${cs.borderTopWidth} ${cs.borderTopStyle}` : undefined,
        bb: cs.borderBottomWidth !== '0px' ? `${cs.borderBottomColor} ${cs.borderBottomWidth}` : undefined,
        fs: cs.fontSize, fw: cs.fontWeight, lh: cs.lineHeight,
        ff: cs.fontFamily.slice(0, 40),
        ffs: cs.fontFeatureSettings !== 'normal' ? cs.fontFeatureSettings : undefined,
        pad: cs.padding,
        mar: cs.margin !== '0px' ? cs.margin : undefined,
        rad: cs.borderRadius !== '0px' ? cs.borderRadius : undefined,
        op: cs.opacity !== '1' ? cs.opacity : undefined,
        shadow: cs.boxShadow !== 'none' ? cs.boxShadow : undefined,
        gap: cs.gap !== 'normal' ? cs.gap : undefined,
        tf: cs.transform !== 'none' ? cs.transform : undefined,
        sw: el.tagName === 'svg' ? `${el.getAttribute('stroke-width')} ${cs.color}` : undefined,
      });
      if (el.tagName.toLowerCase() === 'svg') return;
      [...el.children].forEach((c) => walk(c, d + 1));
    };
    walk(main, 0);
    return out;
  }, findExpression);
}

function format(nodes) {
  return nodes.map((e) => `${'  '.repeat(e.d)}<${e.tag}> "${e.text}" [${e.x},${e.y} ${e.w}x${e.h}] c=${e.color} bg=${e.bg}`
    + `${e.bgi ? ` bgi=${e.bgi}` : ''}${e.bc ? ` b=${e.bc}` : ''}${e.bb ? ` bb=${e.bb}` : ''} fs=${e.fs}/${e.fw}/${e.lh} ff=${e.ff}`
    + `${e.ffs ? ` ffs=${e.ffs}` : ''} p=${e.pad}${e.mar ? ` m=${e.mar}` : ''}${e.gap ? ` gap=${e.gap}` : ''}${e.rad ? ` r=${e.rad}` : ''}`
    + `${e.op ? ` op=${e.op}` : ''}${e.tf ? ` tf=${e.tf}` : ''}${e.sw ? ` sw=${e.sw}` : ''}${e.shadow ? ` sh=${e.shadow}` : ''} .${e.cls}`).join('\n');
}

module.exports = { dump, format };
