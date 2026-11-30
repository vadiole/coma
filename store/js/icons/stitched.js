;(() => {
const { f, seeded, grain, poly } = ICONS.helpers
const S = 'stitched'
const ink = '#111a3c', inkLo = '#1d2b5e', weft = '#8da2cf', fadeC = '#b3c6e8'
const redLo = '#86190c', red = '#e2432b', redHi = '#ffa184'
const cu = '#c7773f', cuLo = '#6e3516', cuHi = '#ffc79a'
const L = 31, R = 77, TOP = 36, SY = 69, TIP = 83
const pocket = `M${L} ${TOP}H${R}L${R - 2} ${SY}L${f(56.4)} ${f(TIP - 1.4)}Q54 ${TIP} ${f(51.6)} ${f(TIP - 1.4)}L${L + 2} ${SY}Z`
const inset = (d) => [[L + d, TOP + d * 0.2], [R - d, TOP + d * 0.2], [R - 2 - d * 1.05, SY - d * 0.35], [54, TIP - d * 1.45], [L + 2 + d * 1.05, SY - d * 0.35]]
const HEM = 42

const twill = (id, base, line, op, rot, p = 0.8) => `<pattern id="${id}" patternUnits="userSpaceOnUse" width="${p}" height="${p}" patternTransform="rotate(${rot})"><rect width="${p}" height="${p}" fill="${base}"/><rect width="${f(p * 0.42)}" height="${p}" fill="${line}" opacity="${op}"/><rect x="${f(p * 0.42)}" width="${f(p * 0.12)}" height="${p}" fill="#070c1f" opacity=".35"/></pattern>`
const slub = (id, seed, a, k) => `<filter id="${id}" x="0" y="0" width="100%" height="100%"><feTurbulence type="fractalNoise" baseFrequency="1.1 .045" numOctaves="3" seed="${seed}"/><feColorMatrix values="0 0 0 0 .62 0 0 0 0 .7 0 0 0 0 .9 0 0 0 ${k} ${a}"/></filter>`
const blotch = (id, seed) => `<filter id="${id}" x="0" y="0" width="100%" height="100%"><feTurbulence type="fractalNoise" baseFrequency=".06" numOctaves="3" seed="${seed}"/><feColorMatrix values="0 0 0 0 .05 0 0 0 0 .07 0 0 0 0 .16 0 0 0 2.2 -1"/></filter>`

function strand(x1, y1, x2, y2, w, c, seed, sh = 1) {
    const r = seeded(seed)
    const dx = x2 - x1, dy = y2 - y1, len = Math.hypot(dx, dy), ux = dx / len, uy = dy / len, nx = -uy, ny = ux
    let ply = ''
    const step = w * 0.6
    for (let t = step * 0.5; t < len - step * 0.3; t += step) {
        const px = x1 + ux * t, py = y1 + uy * t, s = w * 0.42, k = w * 0.4 + (r() - 0.5) * 0.08
        ply += `M${f(px + nx * s - ux * k)} ${f(py + ny * s - uy * k)}L${f(px - nx * s + ux * k)} ${f(py - ny * s + uy * k)}`
    }
    const o = w * 0.16
    return `<path d="M${f(x1 + 0.3 * sh)} ${f(y1 + 0.5 * sh)}L${f(x2 + 0.3 * sh)} ${f(y2 + 0.5 * sh)}" stroke="#02040c" stroke-width="${f(w + 0.4 * sh)}" stroke-linecap="round" opacity=".6" filter="url(#${S}-sh)"/>
<path d="M${f(x1)} ${f(y1)}L${f(x2)} ${f(y2)}" stroke="${c.lo}" stroke-width="${f(w)}" stroke-linecap="round"/>
<path d="M${f(x1 + nx * o * 0.3)} ${f(y1 + ny * o * 0.3)}L${f(x2 + nx * o * 0.3)} ${f(y2 + ny * o * 0.3)}" stroke="${c.mid}" stroke-width="${f(w * 0.72)}" stroke-linecap="round"/>
<path d="${ply}" stroke="${c.lo}" stroke-width="${f(w * 0.16)}" stroke-linecap="round" opacity=".8"/>
<path d="M${f(x1 - nx * o + ux * w * 0.3)} ${f(y1 - ny * o + uy * w * 0.3)}L${f(x2 - nx * o - ux * w * 0.3)} ${f(y2 - ny * o - uy * w * 0.3)}" stroke="${c.hi}" stroke-width="${f(w * 0.17)}" stroke-linecap="round" stroke-dasharray="${f(w * 0.32)} ${f(w * 0.3)}" opacity=".8"/>`
}
const hole = (x, y, r) => `<ellipse cx="${f(x + 0.12)}" cy="${f(y + 0.18)}" rx="${f(r * 1.15)}" ry="${f(r)}" fill="#03060f" opacity=".85"/>`
const pucker = (x, y, dir, seed) => {
    const r = seeded(seed)
    let d = '', l = ''
    for (let k = -1; k <= 1; k++) {
        const ang = dir + k * 0.6 + (r() - 0.5) * 0.2, len = 1.3 + r() * 1.2, s0 = 1.2
        const x0 = x + Math.cos(ang) * s0, y0 = y + Math.sin(ang) * s0, x1 = x + Math.cos(ang) * (s0 + len), y1 = y + Math.sin(ang) * (s0 + len)
        d += `M${f(x0)} ${f(y0)}L${f(x1)} ${f(y1)}`
        l += `M${f(x0 - 0.3)} ${f(y0 - 0.35)}L${f(x1 - 0.3)} ${f(y1 - 0.35)}`
    }
    return `<path d="${l}" stroke="${weft}" stroke-width=".35" stroke-linecap="round" opacity=".4"/><path d="${d}" stroke="#03071a" stroke-width=".45" stroke-linecap="round" opacity=".65"/>`
}

const RC = { lo: redLo, mid: red, hi: redHi }
const CC = { lo: '#7a4a22', mid: '#c98d4c', hi: '#f4d29c' }

const WN = 9, WX0 = 39.5, WX1 = 68.5, WUP = TOP - 2.6, WDN = TOP + 4.4, WSL = 1.5, WW = 2.3
let whip = '', whipHoles = '', whipMono = ''
for (let i = 0; i < WN; i++) {
    const x = WX0 + ((WX1 - WX0) * i) / (WN - 1)
    const a = [x - WSL, WUP], b = [x + WSL, WDN]
    whipHoles += hole(a[0], a[1], 0.7) + hole(b[0], b[1], 0.7) + pucker(b[0], b[1], Math.PI / 2 - 0.4, 70 + i)
    whip += strand(a[0], a[1], b[0], b[1], WW, RC, 10 + i * 3)
    whipMono += `M${f(a[0])} ${f(a[1])}L${f(b[0])} ${f(b[1])}`
}
const tA = [WX1 + WSL, WDN]
const knot = [tA[0] + 1.2, tA[1] + 3.6]
const tail = strand(tA[0], tA[1], knot[0], knot[1], 1.9, RC, 91) +
    `<circle cx="${f(knot[0] + 0.3)}" cy="${f(knot[1] + 0.45)}" r="1.5" fill="#02040c" opacity=".6" filter="url(#${S}-sh)"/><circle cx="${f(knot[0])}" cy="${f(knot[1])}" r="1.35" fill="${redLo}"/><circle cx="${f(knot[0] - 0.2)}" cy="${f(knot[1] - 0.2)}" r=".95" fill="${red}"/><circle cx="${f(knot[0] - 0.45)}" cy="${f(knot[1] - 0.45)}" r=".35" fill="${redHi}" opacity=".8"/>`

const dashes = (pts, len, gap, w, c, seed) => {
    let s = ''
    const r = seeded(seed)
    for (let i = 0; i < pts.length - 1; i++) {
        const p = pts[i], q = pts[i + 1]
        const dx = q[0] - p[0], dy = q[1] - p[1], l = Math.hypot(dx, dy), ux = dx / l, uy = dy / l
        for (let t = gap * 0.6; t + len < l - gap * 0.3; t += len + gap) {
            const j = (r() - 0.5) * 0.12
            s += strand(p[0] + ux * t, p[1] + uy * t + j, p[0] + ux * (t + len), p[1] + uy * (t + len) + j, w, c, Math.floor(r() * 1000), 0.6)
        }
    }
    return s
}
const sideA = inset(2), sideB = inset(3.6)
const sideRun = (p) => [p[1], p[2], p[3], p[4], p[0]]
const topStitch = dashes(sideRun(sideA), 1.5, 0.75, 0.62, CC, 3) + dashes(sideRun(sideB), 1.5, 0.75, 0.62, CC, 4)
const hemStitch = dashes([[L + 5.5, HEM - 1.6], [R - 5.5, HEM - 1.6]], 1.5, 0.75, 0.62, CC, 5)

const rivet = (x, y) => `<g>
<circle cx="${f(x + 0.4)}" cy="${f(y + 0.6)}" r="2.75" fill="#02040a" opacity=".6" filter="url(#${S}-sh)"/>
<circle cx="${x}" cy="${y}" r="2.6" fill="url(#${S}-cu)"/>
<circle cx="${x}" cy="${y}" r="2.6" fill="none" stroke="${cuLo}" stroke-width=".35"/>
<circle cx="${x}" cy="${y}" r="1.85" fill="none" stroke="${cuLo}" stroke-width=".3" opacity=".8"/>
<circle cx="${x}" cy="${y}" r="1.5" fill="url(#${S}-cu2)"/>
<circle cx="${f(x - 0.15)}" cy="${f(y - 0.1)}" r=".55" fill="${cuLo}" opacity=".7"/>
<path d="M${f(x - 2)} ${f(y - 0.9)}A2.2 2.2 0 0 1 ${f(x - 0.4)} ${f(y - 2.15)}" stroke="${cuHi}" stroke-width=".45" fill="none" stroke-linecap="round" opacity=".85"/>
<circle cx="${x}" cy="${y}" r="2.6" filter="url(#${S}-pit)" fill="#000" opacity=".5"/>
</g>`

const ph = { x: 42.5, y: 45, w: 23, h: 29, r: 4.6 }
const rr = (x, y, w, h, r) => `M${f(x + r)} ${f(y)}H${f(x + w - r)}A${r} ${r} 0 0 1 ${f(x + w)} ${f(y + r)}V${f(y + h - r)}A${r} ${r} 0 0 1 ${f(x + w - r)} ${f(y + h)}H${f(x + r)}A${r} ${r} 0 0 1 ${f(x)} ${f(y + h - r)}V${f(y + r)}A${r} ${r} 0 0 1 ${f(x + r)} ${f(y)}Z`
const phone = rr(ph.x, ph.y, ph.w, ph.h, ph.r)
const PT = `rotate(-4 54 59)`

const rnd = seeded(41)
let fuzz = ''
for (let i = 0; i < 70; i++) {
    const x = 20 + rnd() * 68, y = 20 + rnd() * 68, a = rnd() * 6.28, l = 0.6 + rnd() * 1.6
    fuzz += `M${f(x)} ${f(y)}q${f(Math.cos(a) * l * 0.5 + 0.3)} ${f(Math.sin(a) * l * 0.5 - 0.3)} ${f(Math.cos(a) * l)} ${f(Math.sin(a) * l)}`
}
let fray = ''
for (let x = L + 0.6; x < R - 0.4; x += 0.55 + rnd() * 0.5) fray += `M${f(x)} ${f(TOP + 0.2)}l${f((rnd() - 0.5) * 0.4)} ${f(-(0.3 + rnd() * 0.8))}`

const bg = `<defs>
${twill(`${S}-tw`, ink, weft, 0.24, 27)}
${slub(`${S}-slub`, 6, -0.55, 1.6)}
${blotch(`${S}-blot`, 13)}
<radialGradient id="${S}-lamp" cx=".5" cy=".5" r=".75"><stop offset=".55" stop-color="#000" stop-opacity="0"/><stop offset="1" stop-color="#000" stop-opacity=".35"/></radialGradient>
</defs>
<rect width="108" height="108" fill="url(#${S}-tw)"/>
<rect width="108" height="108" filter="url(#${S}-slub)" opacity=".28"/>
<rect width="108" height="108" filter="url(#${S}-blot)" opacity=".7"/>
<path d="${fuzz}" stroke="${fadeC}" stroke-width=".12" fill="none" opacity=".4"/>
<rect width="108" height="108" fill="url(#${S}-lamp)"/>
${grain(`${S}-grain`, { freq: 1.6, dark: 0.12, light: 0.07, seed: 9 })}`

const fg = `<defs>
${twill(`${S}-ptw`, '#15204b', weft, 0.25, 21)}
${twill(`${S}-btw`, '#33498a', '#b7c8ec', 0.42, 21)}
${slub(`${S}-pslub`, 17, -0.5, 1.7)}
<filter id="${S}-sh" x="-50%" y="-50%" width="200%" height="200%"><feGaussianBlur stdDeviation=".3"/></filter>
<filter id="${S}-b1" x="-50%" y="-50%" width="200%" height="200%"><feGaussianBlur stdDeviation="1.6"/></filter>
<filter id="${S}-b2" x="-50%" y="-50%" width="200%" height="200%"><feGaussianBlur stdDeviation=".6"/></filter>
<filter id="${S}-b3" x="-50%" y="-50%" width="200%" height="200%"><feGaussianBlur stdDeviation="1"/></filter>
<filter id="${S}-fade" x="0" y="0" width="100%" height="100%"><feTurbulence type="fractalNoise" baseFrequency="1.4 .25" numOctaves="2" seed="3"/><feColorMatrix values="0 0 0 0 .74 0 0 0 0 .82 0 0 0 0 .96 0 0 0 2.4 -.75"/></filter>
<filter id="${S}-pit" x="-20%" y="-20%" width="140%" height="140%"><feTurbulence type="fractalNoise" baseFrequency="3" numOctaves="1" seed="2"/><feColorMatrix values="0 0 0 0 0 0 0 0 0 0 0 0 0 0 0 0 0 0 2 -1.1"/><feComposite in2="SourceAlpha" operator="in"/></filter>
<radialGradient id="${S}-cu" cx=".35" cy=".3" r=".8"><stop offset="0" stop-color="#f0a56b"/><stop offset=".5" stop-color="${cu}"/><stop offset="1" stop-color="#7b3a17"/></radialGradient>
<radialGradient id="${S}-cu2" cx=".4" cy=".35" r=".7"><stop offset="0" stop-color="#e09058"/><stop offset="1" stop-color="#a0542a"/></radialGradient>
<clipPath id="${S}-pc"><path d="${pocket}"/></clipPath>
<mask id="${S}-bm" maskUnits="userSpaceOnUse" x="0" y="0" width="108" height="108"><path d="${phone}" transform="${PT}" fill="#fff" filter="url(#${S}-b3)"/></mask>
<mask id="${S}-hm" maskUnits="userSpaceOnUse" x="0" y="0" width="108" height="108"><path d="${phone}" transform="${PT}" fill="#fff" filter="url(#${S}-b2)"/><path d="${phone}" transform="${PT} translate(1.5 1.7)" fill="#000" filter="url(#${S}-b3)"/></mask>
<mask id="${S}-dm" maskUnits="userSpaceOnUse" x="0" y="0" width="108" height="108"><path d="${phone}" transform="${PT}" fill="#fff" filter="url(#${S}-b2)"/><path d="${phone}" transform="${PT} translate(-1.4 -1.6)" fill="#000" filter="url(#${S}-b3)"/></mask>
<mask id="${S}-wear" maskUnits="userSpaceOnUse" x="0" y="0" width="108" height="108"><path d="${pocket}" fill="none" stroke="#fff" stroke-width="2.6" filter="url(#${S}-b2)"/><rect x="${L}" y="${TOP}" width="${R - L}" height="1.6" fill="#fff" filter="url(#${S}-b2)"/></mask>
</defs>
<path d="${pocket}" transform="translate(.5 .8)" fill="#02040c" opacity=".75" filter="url(#${S}-b2)"/>
<g clip-path="url(#${S}-pc)">
<path d="${pocket}" fill="url(#${S}-ptw)"/>
<rect width="108" height="108" filter="url(#${S}-pslub)" opacity=".2"/>
<rect x="20" y="20" width="68" height="68" fill="#0a1236" opacity=".32"/>
<path d="M${L} ${TOP}H${R}" stroke="#02040c" stroke-width="1.6" opacity=".6" filter="url(#${S}-b2)"/>
<path d="${phone}" transform="${PT} translate(1 1.4)" fill="#02040c" opacity=".55" filter="url(#${S}-b1)"/>
<rect x="20" y="20" width="68" height="68" fill="url(#${S}-btw)" mask="url(#${S}-bm)"/>
<rect x="20" y="20" width="68" height="68" fill="${fadeC}" opacity=".22" filter="url(#${S}-fade)" mask="url(#${S}-bm)"/>
<rect x="20" y="20" width="68" height="68" fill="#dfe8ff" opacity=".95" filter="url(#${S}-fade)" mask="url(#${S}-hm)"/>
<rect x="20" y="20" width="68" height="68" fill="#d6e2ff" opacity=".25" mask="url(#${S}-hm)"/>
<rect x="20" y="20" width="68" height="68" fill="#050a20" opacity=".55" mask="url(#${S}-dm)"/>
<rect x="20" y="20" width="68" height="68" fill="${fadeC}" opacity=".42" filter="url(#${S}-fade)" mask="url(#${S}-wear)"/>
<path d="M${L} ${HEM}H${R}" stroke="#04081a" stroke-width="1.1" opacity=".7" filter="url(#${S}-b2)"/>
<path d="M${L} ${f(HEM - 0.35)}H${R}" stroke="${fadeC}" stroke-width=".4" opacity=".55"/>
${grain(`${S}-pgrain`, { freq: 1.7, dark: 0.13, light: 0.08, seed: 4 })}
</g>
<path d="${pocket}" fill="none" stroke="${fadeC}" stroke-width=".35" opacity=".6"/>
<path d="${fray}" stroke="${weft}" stroke-width=".18" fill="none" opacity=".75"/>
${topStitch}
${hemStitch}
${rivet(L + 2.6, TOP + 2.6)}
${rivet(R - 2.6, TOP + 2.6)}
${whipHoles}
${tail}
${whip}`

const mono = `<defs>
<mask id="${S}-mm" maskUnits="userSpaceOnUse" x="0" y="0" width="108" height="108">
<path d="${pocket}" fill="#fff"/>
<path d="${poly(sideRun(sideB), false)}" fill="none" stroke="#000" stroke-width=".7" stroke-dasharray="1.5 .9"/>
<path d="${phone}" transform="${PT}" fill="#000" opacity=".5"/>
<circle cx="${L + 2.6}" cy="${TOP + 2.6}" r="1.4" fill="#000"/><circle cx="${R - 2.6}" cy="${TOP + 2.6}" r="1.4" fill="#000"/>
<path d="${whipMono}" stroke="#000" stroke-width="${f(WW + 2.2)}" stroke-linecap="round"/>
<path d="${whipMono}" stroke="#fff" stroke-width="${WW}" stroke-linecap="round"/>
</mask>
</defs>
<rect width="108" height="108" mask="url(#${S}-mm)"/>`

ICONS.add({
    slug: S,
    name: 'Stitched',
    note: 'The itch to pat your pocket and check, answered by a pocket sewn shut over the phone until the time is up.',
    style: 'flatbed scan of real fabric · deep indigo denim, tomato-red thread, copper rivets · one back pocket, its mouth whipstitched shut',
    bg,
    fg,
    mono,
})
})()
