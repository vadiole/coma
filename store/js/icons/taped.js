;(() => {
const { f, seeded, grain, poly } = ICONS.helpers
const paper = '#f1e8d0', paperLo = '#ddd0ae', blue = '#7d97ad', blueDeep = '#566f87', ink = '#1f2b44'
const silver = '#959ca6', silverHi = '#d9dde2', silverLo = '#646d79'
const C = 54, PW = 46, PH = 56, PR = 9
const px = C - PW / 2, py = C - PH / 2
const reg = { x: 0.8, y: -0.6 }
const RW = 19, RH = 31, rx = C - RW / 2, ry = C - RH / 2 + 0.5
const TA = -24, TW = 13.5, TL = 46

function torn(len, w, seed) {
    const r = seeded(seed), n = 8, right = [], left = []
    for (let i = 0; i <= n; i++) {
        const y = -w / 2 + (w * i) / n
        const jag = () => (i % 2 ? 1.2 + r() * 1.3 : r() * 0.5)
        right.push([f(len / 2 - jag()), f(y + (i > 0 && i < n ? (r() - 0.5) * 0.6 : 0))])
        left.push([f(-len / 2 + jag()), f(y + (i > 0 && i < n ? (r() - 0.5) * 0.6 : 0))])
    }
    return [...right, ...left.reverse()]
}
const tape = poly(torn(TL, TW, 7))
const tf = (dx = 0, dy = 0) => `translate(${f(C + dx)} ${f(C + dy)}) rotate(${TA})`
const band = (y0, y1) => poly([[-TL / 2, y0], [TL / 2, y0], [TL / 2, y1], [-TL / 2, y1]])

const halftone = (id, color, r, s = 1.3, rot = 22) => `<pattern id="${id}" patternUnits="userSpaceOnUse" width="${s}" height="${s}" patternTransform="rotate(${rot})"><circle cx="${s / 2}" cy="${s / 2}" r="${r}" fill="${color}"/></pattern>`
const weave = `<pattern id="taped-weave" patternUnits="userSpaceOnUse" width="1.2" height="1.2"><path d="M0 .3H1.2" stroke="${silverLo}" stroke-width=".32" opacity=".7"/><path d="M.3 0V1.2" stroke="${silverHi}" stroke-width=".22" opacity=".45"/></pattern>`

const plateD = (x, y, w, h, r) => `M${x + r} ${y}H${x + w - r}Q${x + w} ${y} ${x + w} ${y + r}V${y + h - r}Q${x + w} ${y + h} ${x + w - r} ${y + h}H${x + r}Q${x} ${y + h} ${x} ${y + h - r}V${y + r}Q${x} ${y} ${x + r} ${y}Z`
const plate = plateD(px, py, PW, PH, PR)
const rk = (dx = 0, dy = 0, grow = 0) => plateD(f(rx + dx - grow), f(ry + dy - grow), RW + grow * 2, RH + grow * 2, 2.4 + grow)
const mid = ry + RH * 0.5
const sy = [py + 5, py + PH - 5]
const screw = (cy, a) => `<circle cx="${C}" cy="${cy}" r="2.3" fill="${silver}"/><circle cx="${C - 0.5}" cy="${cy - 0.5}" r="1.2" fill="${silverHi}" opacity=".8"/>
<circle cx="${C + reg.x}" cy="${f(cy + reg.y)}" r="2.3" fill="none" stroke="${ink}" stroke-width=".7"/>
<path d="M${f(C + reg.x - 1.5 * Math.cos(a))} ${f(cy + reg.y - 1.5 * Math.sin(a))}L${f(C + reg.x + 1.5 * Math.cos(a))} ${f(cy + reg.y + 1.5 * Math.sin(a))}" stroke="${ink}" stroke-width=".75" stroke-linecap="round"/>`

const fg = `<defs>${weave}${halftone('taped-dots', ink, 0.44)}${halftone('taped-pdots', blueDeep, 0.42)}${halftone('taped-rdots', ink, 0.38, 1.2, 67)}
<clipPath id="taped-tclip"><path d="${tape}"/></clipPath></defs>
<path d="${plate}" transform="translate(2.4 3)" fill="url(#taped-pdots)"/>
<path d="${plate}" fill="${paper}"/>
<path d="${plateD(px + 2.4, py + 2.4, PW - 4.8, PH - 4.8, PR - 2.2)}" fill="none" stroke="${paperLo}" stroke-width="1.1"/>
<path d="${plate}" transform="translate(${reg.x} ${reg.y})" fill="none" stroke="${ink}" stroke-width="1.3"/>
<path d="${rk(0, 0, 2.2)}" fill="${blueDeep}" opacity=".55"/>
<path d="${rk(0, 0, 2.2)}" transform="translate(${reg.x} ${reg.y})" fill="none" stroke="${ink}" stroke-width=".6"/>
<path d="${rk()}" fill="${paper}"/>
<rect x="${rx}" y="${f(mid)}" width="${RW}" height="${f(RH / 2)}" rx="2.4" fill="${blueDeep}"/>
<rect x="${rx}" y="${f(mid)}" width="${RW}" height="${f(RH / 2)}" rx="2.4" fill="url(#taped-rdots)"/>
<rect x="${rx}" y="${f(mid)}" width="${RW}" height="3.2" fill="url(#taped-dots)"/>
<rect x="${rx}" y="${f(mid - 2.4)}" width="${RW}" height="2.4" fill="${paperLo}"/>
<rect x="${rx + 1.6}" y="${f(ry + 1.4)}" width="${RW - 3.2}" height="2" rx="1" fill="#fffaf0"/>
<path d="${rk(reg.x, reg.y)}" fill="none" stroke="${ink}" stroke-width="1.1"/>
<path d="M${f(rx + reg.x)} ${f(mid + reg.y)}H${f(rx + RW + reg.x)}" stroke="${ink}" stroke-width="1.1"/>
<circle cx="${f(C + reg.x)}" cy="${f(ry + RH - 4.6 + reg.y)}" r="1.9" fill="none" stroke="${paper}" stroke-width="1"/>
<path d="M${f(C + reg.x)} ${f(ry + 3.6 + reg.y)}V${f(ry + 8 + reg.y)}" stroke="${ink}" stroke-width=".9" stroke-linecap="round"/>
${screw(sy[0], -0.5)}${screw(sy[1], 0.9)}
<g transform="${tf(1.5, 2.1)}"><path d="${tape}" fill="url(#taped-dots)"/></g>
<g transform="${tf()}">
<path d="${tape}" fill="${silver}"/>
<g clip-path="url(#taped-tclip)">
<path d="${band(-TW / 2 + 1.4, -TW / 2 + 3.8)}" fill="${silverHi}"/>
<path d="${band(-TW / 2 + 4.8, -TW / 2 + 5.4)}" fill="${silverHi}" opacity=".75"/>
<path d="${band(TW / 2 - 3, TW / 2)}" fill="${silverLo}"/>
<rect x="${-TL / 2}" y="${-TW / 2}" width="${TL}" height="${TW}" fill="url(#taped-weave)"/>
<path d="M-6 ${-TW / 2}L-3 ${TW / 2}M9 ${-TW / 2}L11.5 ${TW / 2}" stroke="${silverLo}" stroke-width=".5" opacity=".6"/>
</g>
</g>
<g transform="${tf(reg.x, reg.y)}"><path d="${tape}" fill="none" stroke="${ink}" stroke-width="1.3" stroke-linejoin="round"/></g>`

const mono = `<defs><mask id="taped-m" maskUnits="userSpaceOnUse" x="0" y="0" width="108" height="108">
<rect width="108" height="108" fill="#000"/>
<path d="${plate}" fill="#fff"/>
<path d="${rk(0, 0, 2.2)}" fill="#000"/>
<path d="${rk()}" fill="#fff"/>
<rect x="${rx}" y="${f(ry)}" width="${RW}" height="${f(RH / 2)}" rx="2.4" fill="#000" opacity=".6"/>
<rect x="${rx}" y="${f(mid - 0.6)}" width="${RW}" height="1.2" fill="#000"/>
${sy.map(cy => `<circle cx="${C}" cy="${cy}" r="2.3" fill="#000"/>`).join('')}
<g transform="${tf()}"><path d="${tape}" fill="#000" stroke="#000" stroke-width="3.4" stroke-linejoin="round"/>
<path d="${tape}" fill="#fff"/></g>
</mask></defs>
<rect width="108" height="108" mask="url(#taped-m)"/>`

ICONS.add({
    slug: 'taped',
    name: 'Taped',
    note: 'A light switch taped in the off position: the house rule that nobody flicks it, you included, until the job is done.',
    style: 'Two-ink screen print with metallic silver · ivory, silver, dusty blue · switch plate with one strip of tape across the off rocker',
    bg: `<defs>${halftone('taped-wall', blueDeep, 0.3)}</defs>
<rect width="108" height="108" fill="${blue}"/>
<rect width="108" height="108" fill="url(#taped-wall)" opacity=".45"/>
${grain('taped-grain', { freq: 1.1, dark: 0.14, light: 0.1, seed: 4 })}`,
    fg,
    mono,
})
})()
