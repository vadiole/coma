;(() => {
const f = (n) => +n.toFixed(2)
const seeded = (seed) => () => {
    seed = (seed + 0x6d2b79f5) | 0
    let t = Math.imul(seed ^ (seed >>> 15), 1 | seed)
    t = (t + Math.imul(t ^ (t >>> 7), 61 | t)) ^ t
    return ((t ^ (t >>> 14)) >>> 0) / 4294967296
}
const lerp = (a, b, t) => a + (b - a) * t
const mix = (p, q, t) => [lerp(p[0], q[0], t), lerp(p[1], q[1], t)]
const casteljau = (c, t) => {
    const a = mix(c[0], c[1], t), b = mix(c[1], c[2], t), d = mix(c[2], c[3], t), e = mix(a, b, t), g = mix(b, d, t)
    return { p: mix(e, g, t), left: [c[0], a, e, mix(e, g, t)], right: [mix(e, g, t), g, d, c[3]] }
}
const bez = (c, t) => casteljau(c, t).p
const sub = (c, t0, t1) => casteljau(casteljau(c, t0).right, (t1 - t0) / (1 - t0)).left

const SHAPES = {
    comet: { O: [[1, 0], [1, 1.32], [0.45, 2.4], [-0.82, 3]], I: [[0.14, 0.99], [0.26, 1.62], [-0.1, 2.24], [-0.97, 2.8]] },
    round: { O: [[1, 0], [1.02, 1.22], [0.58, 2.12], [-0.6, 2.66]], I: [[0.06, 1], [0.2, 1.52], [0.02, 2.04], [-0.76, 2.47]] },
    heavy: { O: [[1, 0], [1.08, 1.12], [0.66, 2.08], [-0.58, 2.72]], I: [[-0.1, 0.995], [0.24, 1.5], [0.1, 2.06], [-0.76, 2.54]] },
    heavier: { O: [[1, 0], [1.1, 1.12], [0.68, 2.08], [-0.58, 2.74]], I: [[-0.18, 0.984], [0.2, 1.52], [0.1, 2.08], [-0.78, 2.56]] },
    long: { O: [[1, 0], [1.08, 1.2], [0.6, 2.3], [-0.72, 3]], I: [[-0.06, 0.998], [0.24, 1.6], [0.02, 2.3], [-0.9, 2.8]] },
    final: { O: [[1, 0], [1.06, 1.05], [0.62, 1.95], [-0.6, 2.55]], I: [[0.05, 1], [0.3, 1.42], [0.05, 1.95], [-0.78, 2.36]] },
}

function geo(x, y, r, { rot = 0, shape = 'final' } = {}) {
    const { O, I } = SHAPES[shape]
    const c = Math.cos((rot * Math.PI) / 180), s = Math.sin((rot * Math.PI) / 180)
    const W = ([px, py]) => [x + r * (px * c - py * s), y + r * (px * s + py * c)]
    const S = (p) => `${f(p[0])} ${f(p[1])}`
    const P = (p) => S(W(p))
    const cap = (Math.hypot(O[3][0] - I[3][0], O[3][1] - I[3][1]) / 2) * r
    const d = `M${P([0, -1])}A${f(r)} ${f(r)} 0 0 1 ${P(O[0])}C${P(O[1])} ${P(O[2])} ${P(O[3])}A${f(cap)} ${f(cap)} 0 0 1 ${P(I[3])}C${P(I[2])} ${P(I[1])} ${P(I[0])}A${f(r)} ${f(r)} 0 1 1 ${P([0, -1])}Z`
    const curve = (k) => O.map((o, i) => W(mix(o, I[i], k)))
    const strand = (k, t0 = 0, t1 = 1) => {
        const q = sub(curve(k), t0, Math.min(t1, 0.9999))
        return `M${S(q[0])}C${S(q[1])} ${S(q[2])} ${S(q[3])}`
    }
    const band = (k0, k1, t0 = 0, t1 = 1) => {
        const a = sub(curve(k0), t0, t1), b = sub(curve(k1), t0, t1)
        return `M${S(a[0])}C${S(a[1])} ${S(a[2])} ${S(a[3])}L${S(b[3])}C${S(b[2])} ${S(b[1])} ${S(b[0])}Z`
    }
    const tip = W(mix(O[3], I[3], 0.5))
    return { d, x, y, r, W, P, S, curve, strand, band, tip, at: (k, t) => bez(curve(k), t) }
}

const grain = (id, { freq = 0.9, dark = 0.1, light = 0.06, seed = 2 } = {}) => `
<filter id="${id}d" x="0" y="0" width="100%" height="100%"><feTurbulence type="fractalNoise" baseFrequency="${freq}" numOctaves="2" seed="${seed}" stitchTiles="stitch"/><feColorMatrix values="0 0 0 0 0 0 0 0 0 0 0 0 0 0 0 ${2 * dark} 0 0 0 ${-dark}"/></filter>
<filter id="${id}l" x="0" y="0" width="100%" height="100%"><feTurbulence type="fractalNoise" baseFrequency="${freq}" numOctaves="2" seed="${seed + 5}" stitchTiles="stitch"/><feColorMatrix values="0 0 0 0 1 0 0 0 0 1 0 0 0 0 1 ${2 * light} 0 0 0 ${-light}"/></filter>
<rect width="108" height="108" filter="url(#${id}d)"/><rect width="108" height="108" filter="url(#${id}l)"/>`

const blur = (id, s, pad = 50) => `<filter id="${id}" x="-${pad}%" y="-${pad}%" width="${100 + 2 * pad}%" height="${100 + 2 * pad}%"><feGaussianBlur stdDeviation="${s}"/></filter>`

const bump = (id, { blur: b = 3, scale = 5, exp = 18, spec = 0.7, light = [24, 14, 60], color = '#fff' } = {}) => `
<filter id="${id}" x="-15%" y="-15%" width="130%" height="130%" color-interpolation-filters="sRGB">
<feGaussianBlur in="SourceAlpha" stdDeviation="${b}" result="b"/>
<feSpecularLighting in="b" surfaceScale="${scale}" specularConstant="${spec}" specularExponent="${exp}" lighting-color="${color}" result="s"><fePointLight x="${light[0]}" y="${light[1]}" z="${light[2]}"/></feSpecularLighting>
<feComposite in="s" in2="SourceAlpha" operator="in" result="s2"/>
<feComposite in="SourceGraphic" in2="s2" operator="arithmetic" k1="0" k2="1" k3="1" k4="0"/></filter>`

function starfield(seed, n, { avoid = () => false, rmin = 0.12, rmax = 0.42, omin = 0.35, omax = 0.95, box = [0, 0, 108, 108] } = {}) {
    const r = seeded(seed)
    let out = ''
    for (let i = 0; i < n; i++) {
        const x = box[0] + r() * (box[2] - box[0]), y = box[1] + r() * (box[3] - box[1])
        const k = Math.pow(r(), 3)
        const o = r()
        if (avoid(x, y)) continue
        out += `<circle cx="${f(x)}" cy="${f(y)}" r="${f(rmin + (rmax - rmin) * k)}" opacity="${f(omin + (omax - omin) * o)}"/>`
    }
    return out
}
const near = (g, pad) => (x, y) => {
    if (Math.hypot(x - g.x, y - g.y) < g.r + pad) return true
    for (let t = 0; t <= 1; t += 0.1) {
        const p = g.at(0.5, t)
        if (Math.hypot(x - p[0], y - p[1]) < g.r * 0.45 + pad) return true
    }
    return false
}

const glyph = (g) => `<path d="${g.d}" fill="currentColor"/>`
const MONO = geo(53.5, 44, 11.5)

const icons = []
const add = (icon) => icons.push(icon)

// Pass 1 · A Long exposure
{
    const g = geo(55, 39, 11.5)
    const strands = [0.04, 0.16, 0.3, 0.44, 0.58, 0.72, 0.86, 0.97].map((k, i) => `<path d="${g.strand(k, 0.12, 0.99)}" stroke-width="${[0.35, 0.25, 0.4, 0.22, 0.38, 0.25, 0.32, 0.2][i]}" opacity="${[0.6, 0.35, 0.55, 0.3, 0.5, 0.35, 0.45, 0.4][i]}"/>`).join('')
    const dark = [0.23, 0.51, 0.79].map((k) => `<path d="${g.strand(k, 0.25, 0.95)}"/>`).join('')
    add({
        id: 'exposure', pass: 1, name: 'Long exposure', note: 'A long-exposure astrophotograph: green-cyan coma, blue ion tail with striations, grain and a real star field.',
        bg: `<defs><radialGradient id="sky" cx=".52" cy=".42" r=".75"><stop offset="0" stop-color="#0f2a33"/><stop offset=".55" stop-color="#081419"/><stop offset="1" stop-color="#030608"/></radialGradient>
<filter id="haze" x="0" y="0" width="100%" height="100%"><feTurbulence type="fractalNoise" baseFrequency=".025" numOctaves="4" seed="3"/><feColorMatrix values="0 0 0 0 .35 0 0 0 0 .55 0 0 0 0 .7 0 0 0 .9 -.3"/></filter>${blur('sg', 0.45, 200)}</defs>
<rect width="108" height="108" fill="url(#sky)"/><rect width="108" height="108" filter="url(#haze)" opacity=".25"/>
<g fill="#dfeaff">${starfield(7, 260, { rmax: 0.32, omin: 0.2, omax: 0.8 })}</g>
<g fill="#eef6ff" filter="url(#sg)">${starfield(17, 14, { rmin: 0.4, rmax: 0.75, omin: 0.6, omax: 1, avoid: near(g, 4) })}</g>${grain('gr', { dark: 0.16, light: 0.07, freq: 1.1 })}`,
        fg: `<defs>${blur('g4', 4.5)}${blur('g1', 0.7)}${blur('g0', 0.22)}
<linearGradient id="tl" gradientUnits="userSpaceOnUse" x1="${g.x}" y1="${g.y}" x2="${f(g.tip[0])}" y2="${f(g.tip[1])}"><stop offset="0" stop-color="#c9fff0"/><stop offset=".45" stop-color="#8fd6ff" stop-opacity=".85"/><stop offset="1" stop-color="#4f8dff" stop-opacity=".5"/></linearGradient>
<radialGradient id="hd" gradientUnits="userSpaceOnUse" cx="${g.x}" cy="${g.y}" r="${f(g.r * 1.6)}"><stop offset="0" stop-color="#fff"/><stop offset=".12" stop-color="#f2fffb"/><stop offset=".36" stop-color="#9cf7d6" stop-opacity=".9"/><stop offset=".62" stop-color="#33d6a6" stop-opacity=".35"/><stop offset="1" stop-color="#1aa88a" stop-opacity="0"/></radialGradient></defs>
<path d="${g.d}" fill="#38e0b4" opacity=".35" filter="url(#g4)"/>
<path d="${g.d}" fill="url(#tl)" filter="url(#g1)"/>
<g fill="none" stroke="#062030" stroke-width=".5" opacity=".3" filter="url(#g0)">${dark}</g>
<g fill="none" stroke="#f0fdff" stroke-linecap="round" filter="url(#g0)">${strands}</g>
<circle cx="${g.x}" cy="${g.y}" r="${f(g.r * 1.6)}" fill="url(#hd)"/>
<circle cx="${g.x}" cy="${g.y}" r="${f(g.r * 0.28)}" fill="#fff" filter="url(#g1)"/>`,
        mono: glyph(MONO),
    })
}

// Pass 1 · B Nocturne
{
    const g = geo(55, 39, 11.5)
    const r = seeded(31)
    let dabs = ''
    const blues = ['#1d3e6e', '#24577f', '#2f6f86', '#173055', '#3a7f8f', '#122544']
    for (let i = 0; i < 70; i++) dabs += `<ellipse cx="${f(r() * 108)}" cy="${f(r() * 108)}" rx="${f(6 + r() * 14)}" ry="${f(2 + r() * 4)}" transform="rotate(${f(-35 + r() * 30)})" fill="${blues[Math.floor(r() * blues.length)]}" opacity="${f(0.4 + r() * 0.5)}"/>`
    let swirl = ''
    for (let i = 0; i < 6; i++) swirl += `<circle cx="${g.x}" cy="${g.y}" r="${f(g.r * (1.9 + i * 0.75))}" fill="none" stroke="${i % 2 ? '#e9d8a6' : '#8fc7d0'}" stroke-width="${f(1.2 - i * 0.12)}" opacity="${f(0.22 - i * 0.025)}" stroke-dasharray="${f(6 + i * 3)} ${f(3 + i)}"/>`
    const streaks = [0.15, 0.35, 0.55, 0.75, 0.9].map((k, i) => `<path d="${g.strand(k, 0.08, 0.96)}" stroke="${i % 2 ? '#fff6dc' : '#e7b877'}" stroke-width="${[1.1, 0.8, 1, 0.7, 0.6][i]}" opacity=".7"/>`).join('')
    add({
        id: 'nocturne', pass: 1, name: 'Nocturne', note: 'A soft painted night in deep blue and teal, the comet in warm cream like the pale dust tail of a real comet.',
        bg: `<defs><linearGradient id="sky" x1="0" y1="0" x2=".3" y2="1"><stop offset="0" stop-color="#11284a"/><stop offset=".6" stop-color="#1c4a68"/><stop offset="1" stop-color="#2a6a78"/></linearGradient>
<filter id="paint" x="-10%" y="-10%" width="120%" height="120%"><feGaussianBlur stdDeviation="1.6" result="b"/><feTurbulence type="fractalNoise" baseFrequency=".035 .13" numOctaves="3" seed="4" result="n"/><feDisplacementMap in="b" in2="n" scale="9" xChannelSelector="R" yChannelSelector="G"/></filter>
<filter id="canvas" x="0" y="0" width="100%" height="100%"><feTurbulence type="fractalNoise" baseFrequency=".9 .25" numOctaves="2" seed="11"/><feColorMatrix values="0 0 0 0 .9 0 0 0 0 .92 0 0 0 0 .85 .9 0 0 0 -.35"/></filter></defs>
<rect width="108" height="108" fill="url(#sky)"/><g filter="url(#paint)">${dabs}${swirl}</g>
<g fill="#f3e6bf" filter="url(#paint)">${starfield(41, 12, { rmin: 0.6, rmax: 1.1, avoid: near(g, 6) })}</g>
<rect width="108" height="108" filter="url(#canvas)" opacity=".18"/>`,
        fg: `<defs>${blur('g5', 5)}
<filter id="brush" x="-20%" y="-20%" width="140%" height="140%"><feTurbulence type="fractalNoise" baseFrequency=".18 .5" numOctaves="2" seed="6" result="n"/><feDisplacementMap in="SourceGraphic" in2="n" scale="2.2" xChannelSelector="R" yChannelSelector="G"/></filter>
<linearGradient id="tl" gradientUnits="userSpaceOnUse" x1="${g.x}" y1="${g.y}" x2="${f(g.tip[0])}" y2="${f(g.tip[1])}"><stop offset="0" stop-color="#fff6de"/><stop offset=".55" stop-color="#f0cf8e"/><stop offset="1" stop-color="#d99a62"/></linearGradient>
<radialGradient id="hd" gradientUnits="userSpaceOnUse" cx="${f(g.x - 1)}" cy="${f(g.y - 1.5)}" r="${f(g.r)}"><stop offset="0" stop-color="#fffdf5"/><stop offset=".6" stop-color="#fff1cf"/><stop offset="1" stop-color="#fff1cf" stop-opacity="0"/></radialGradient></defs>
<path d="${g.d}" fill="#ffe2a0" opacity=".38" filter="url(#g5)"/>
<g filter="url(#brush)"><path d="${g.d}" fill="url(#tl)"/><g fill="none" stroke-linecap="round">${streaks}</g><circle cx="${g.x}" cy="${g.y}" r="${f(g.r * 0.95)}" fill="url(#hd)"/></g>`,
        mono: glyph(MONO),
    })
}

// Pass 1 · C Enamel
{
    const g = geo(55, 38.5, 12)
    add({
        id: 'enamel', pass: 1, name: 'Enamel', note: 'A cloisonné pin: gold wire around mint-to-blue enamel, the tail streaks set as wires, a jewel to keep.',
        bg: `<defs><radialGradient id="e" cx=".45" cy=".35" r=".85"><stop offset="0" stop-color="#14505a"/><stop offset="1" stop-color="#062026"/></radialGradient>
<filter id="sp" x="0" y="0" width="100%" height="100%"><feTurbulence type="fractalNoise" baseFrequency="1.6" numOctaves="1" seed="5"/><feColorMatrix values="0 0 0 0 .7 0 0 0 0 .95 0 0 0 0 .9 3 0 0 0 -2.2"/></filter></defs>
<rect width="108" height="108" fill="url(#e)"/><rect width="108" height="108" filter="url(#sp)" opacity=".25"/>
<g fill="#e6c36a">${starfield(23, 18, { rmin: 0.5, rmax: 0.9, omin: 0.75, omax: 1, avoid: near(g, 6) })}</g>`,
        fg: `<defs><linearGradient id="gold" x1="0" y1="0" x2="1" y2="1"><stop offset="0" stop-color="#7a5a1c"/><stop offset=".3" stop-color="#f5d989"/><stop offset=".45" stop-color="#fff4cc"/><stop offset=".62" stop-color="#c99a3b"/><stop offset="1" stop-color="#6d4a12"/></linearGradient>
<linearGradient id="en" gradientUnits="userSpaceOnUse" x1="${g.x + 6}" y1="${g.y - 8}" x2="${f(g.tip[0])}" y2="${f(g.tip[1])}"><stop offset="0" stop-color="#b6fbe2"/><stop offset=".35" stop-color="#4fd3c2"/><stop offset=".75" stop-color="#2f86d6"/><stop offset="1" stop-color="#2a4fb8"/></linearGradient>
${bump('lit', { blur: 2.4, scale: 4, exp: 24, spec: 0.75, light: [34, 12, 40] })}
<filter id="ds" x="-30%" y="-30%" width="160%" height="160%"><feDropShadow dx="1" dy="2.2" stdDeviation="1.6" flood-color="#00080a" flood-opacity=".6"/></filter>
<clipPath id="c"><path d="${g.d}"/></clipPath></defs>
<g filter="url(#ds)"><path d="${g.d}" fill="url(#en)" stroke="url(#gold)" stroke-width="2.2" stroke-linejoin="round" filter="url(#lit)"/></g>
<g clip-path="url(#c)" fill="none" stroke="url(#gold)" stroke-linecap="round"><path d="${g.strand(0.36, 0.3, 0.92)}" stroke-width=".7"/><path d="${g.strand(0.7, 0.35, 0.9)}" stroke-width=".6"/>
<circle cx="${g.x}" cy="${g.y}" r="${f(g.r * 0.5)}" stroke-width=".7"/></g>
<circle cx="${g.x}" cy="${g.y}" r="${f(g.r * 0.47)}" fill="#eafff7" filter="url(#lit)"/>
<ellipse cx="${f(g.x - 4.5)}" cy="${f(g.y - 6.5)}" rx="4" ry="1.6" transform="rotate(-35 ${f(g.x - 4.5)} ${f(g.y - 6.5)})" fill="#fff" opacity=".55"/>`,
        mono: glyph(MONO),
    })
}

// Pass 1 · D Star atlas
{
    const g = geo(56, 38, 11.5)
    let lines = ''
    for (let i = 0; i <= 16; i++) lines += `<path d="${g.strand(i / 16, 0.02, 0.99)}" stroke-width="${i % 4 === 0 ? 0.42 : 0.28}"/>`
    let rays = ''
    for (let i = 0; i < 48; i++) {
        const a = (i / 48) * Math.PI * 2
        const r0 = g.r * 0.5, r1 = g.r * (0.85 + (i % 3) * 0.06)
        rays += `M${f(g.x + r0 * Math.cos(a))} ${f(g.y + r0 * Math.sin(a))}L${f(g.x + r1 * Math.cos(a))} ${f(g.y + r1 * Math.sin(a))}`
    }
    const star = (x, y, m) => `<circle cx="${x}" cy="${y}" r="${m + 0.5}" fill="#efe4cc"/><circle cx="${x}" cy="${y}" r="${m}" fill="#2a2638"/>`
    add({
        id: 'atlas', pass: 1, name: 'Star atlas', note: 'A plate from a 19th-century star atlas: an engraved comet among catalogued stars, ink on foxed paper.',
        bg: `<defs><radialGradient id="p" cx=".45" cy=".4" r=".85"><stop offset="0" stop-color="#f4ead2"/><stop offset="1" stop-color="#dcc79f"/></radialGradient>
<filter id="fox" x="0" y="0" width="100%" height="100%"><feTurbulence type="fractalNoise" baseFrequency=".05" numOctaves="4" seed="21"/><feColorMatrix values="0 0 0 0 .55 0 0 0 0 .38 0 0 0 0 .2 1.6 0 0 0 -.8"/></filter></defs>
<rect width="108" height="108" fill="url(#p)"/><rect width="108" height="108" filter="url(#fox)" opacity=".35"/>
<g fill="none" stroke="#6e5a44" stroke-width=".3" opacity=".6"><circle cx="-70" cy="150" r="130"/><circle cx="-70" cy="150" r="150"/><circle cx="-70" cy="150" r="170"/><path d="M-70 150L60 -20M-70 150L110 20M-70 150L120 80"/></g>
<path d="M22 78L30 70L27 60L36 56" fill="none" stroke="#2a2638" stroke-width=".35" stroke-dasharray=".8 .8" opacity=".7"/>
<path d="M78 70L86 76L84 86" fill="none" stroke="#2a2638" stroke-width=".35" stroke-dasharray=".8 .8" opacity=".7"/>
${star(22, 78, 1.2)}${star(30, 70, 0.7)}${star(27, 60, 0.9)}${star(36, 56, 0.5)}${star(78, 70, 1)}${star(86, 76, 0.6)}${star(84, 86, 0.8)}${star(80, 26, 0.7)}${star(30, 30, 0.5)}
<g fill="#2a2638" opacity=".7">${starfield(9, 40, { rmin: 0.15, rmax: 0.35, avoid: near(g, 3) })}</g>${grain('gr', { dark: 0.09, light: 0.05, freq: 1.2 })}`,
        fg: `<defs><clipPath id="c"><path d="${g.d}"/></clipPath></defs>
<path d="${g.d}" fill="#2a2638" opacity=".22"/>
<g clip-path="url(#c)" fill="none" stroke="#2a2638" stroke-linecap="round">${lines}</g>
<path d="${g.d}" fill="none" stroke="#2a2638" stroke-width=".4"/>
<circle cx="${g.x}" cy="${g.y}" r="${f(g.r)}" fill="#f2e7cf"/>
<path d="${rays}" stroke="#2a2638" stroke-width=".32"/>
<circle cx="${g.x}" cy="${g.y}" r="${f(g.r * 0.42)}" fill="#2a2638"/>
<circle cx="${g.x}" cy="${g.y}" r="${f(g.r)}" fill="none" stroke="#2a2638" stroke-width=".35"/>`,
        mono: glyph(MONO),
    })
}

// Pass 1 · E Two tone
{
    const g = geo(55, 38, 12)
    add({
        id: 'twotone', pass: 1, name: 'Two tone', note: 'Nothing but the comma in one gradient, coma mint to ion blue, on deep teal.',
        bg: `<rect width="108" height="108" fill="#0f2c35"/>`,
        fg: `<defs><linearGradient id="t" gradientUnits="userSpaceOnUse" x1="${g.x + 5}" y1="${g.y - 10}" x2="${f(g.tip[0])}" y2="${f(g.tip[1])}"><stop offset="0" stop-color="#e2fff4"/><stop offset=".35" stop-color="#7cf0cf"/><stop offset="1" stop-color="#3b82f0"/></linearGradient></defs>
<path d="${g.d}" fill="url(#t)"/>`,
        mono: glyph(MONO),
    })
}

// Pass 1 · F Perihelion
{
    const g = geo(60, 44, 21, { rot: 20 })
    const strands = [0.05, 0.18, 0.31, 0.45, 0.6, 0.74, 0.88].map((k, i) => `<path d="${g.strand(k, 0.08, 0.99)}" stroke-width="${[0.6, 0.4, 0.7, 0.35, 0.6, 0.4, 0.5][i]}" opacity="${[0.55, 0.3, 0.5, 0.3, 0.45, 0.3, 0.4][i]}"/>`).join('')
    add({
        id: 'perihelion', pass: 1, name: 'Perihelion', note: 'A close crop: the coma fills the icon and the tail sweeps out of the frame.',
        bg: `<defs><radialGradient id="sky" cx=".6" cy=".4" r=".8"><stop offset="0" stop-color="#0d2b3a"/><stop offset="1" stop-color="#02070c"/></radialGradient></defs>
<rect width="108" height="108" fill="url(#sky)"/><g fill="#dfeaff">${starfield(3, 160, { rmax: 0.3, avoid: near(g, 2) })}</g>${grain('gr', { dark: 0.16, light: 0.07, freq: 1.1 })}`,
        fg: `<defs>${blur('g6', 7)}${blur('g1', 1)}${blur('g0', 0.35)}
<linearGradient id="tl" gradientUnits="userSpaceOnUse" x1="${g.x}" y1="${g.y}" x2="${f(g.tip[0])}" y2="${f(g.tip[1])}"><stop offset="0" stop-color="#c9fff0"/><stop offset=".4" stop-color="#7fc4ff" stop-opacity=".8"/><stop offset="1" stop-color="#3d6fff" stop-opacity=".35"/></linearGradient>
<radialGradient id="hd" gradientUnits="userSpaceOnUse" cx="${g.x}" cy="${g.y}" r="${f(g.r * 1.5)}"><stop offset="0" stop-color="#fff"/><stop offset=".1" stop-color="#f4fffb"/><stop offset=".35" stop-color="#a6f8da" stop-opacity=".85"/><stop offset=".66" stop-color="#2fd0a0" stop-opacity=".3"/><stop offset="1" stop-color="#1aa88a" stop-opacity="0"/></radialGradient></defs>
<path d="${g.d}" fill="#38e0b4" opacity=".3" filter="url(#g6)"/>
<path d="${g.d}" fill="url(#tl)" filter="url(#g1)"/>
<g fill="none" stroke="#f0fdff" stroke-linecap="round" filter="url(#g0)">${strands}</g>
<circle cx="${g.x}" cy="${g.y}" r="${f(g.r * 1.5)}" fill="url(#hd)"/>
<circle cx="${g.x}" cy="${g.y}" r="${f(g.r * 0.22)}" fill="#fff" filter="url(#g1)"/>`,
        mono: glyph(MONO),
    })
}

// Pass 1 · G Orbit
{
    const g = geo(52, 47, 10)
    const sun = [70, 20]
    const e = 0.82, a = 50, b = a * Math.sqrt(1 - e * e)
    const ang = (112 * Math.PI) / 180
    const u = [Math.cos(ang), Math.sin(ang)], v = [-Math.sin(ang), Math.cos(ang)]
    const C = [sun[0] + u[0] * a * e, sun[1] + u[1] * a * e]
    const pt = (E) => [C[0] - u[0] * a * Math.cos(E) + v[0] * b * Math.sin(E), C[1] - u[1] * a * Math.cos(E) + v[1] * b * Math.sin(E)]
    let orbit = ''
    for (let i = 0; i <= 120; i++) orbit += (i ? 'L' : 'M') + pt((i / 120) * Math.PI * 2).map(f).join(' ')
    let ticks = ''
    for (let i = 1; i < 12; i++) {
        const M = (i / 12) * Math.PI * 2
        let E = M
        for (let j = 0; j < 30; j++) E = M + e * Math.sin(E)
        const [x, y] = pt(E)
        ticks += `<circle cx="${f(x)}" cy="${f(y)}" r=".7"/>`
    }
    add({
        id: 'orbit', pass: 1, name: 'Orbit', note: 'A top-down orbit diagram: the comet near the sun, tail pointing away, ticks at equal times along its return.',
        bg: `<defs><linearGradient id="bp" x1="0" y1="0" x2="1" y2="1"><stop offset="0" stop-color="#0f2443"/><stop offset="1" stop-color="#081428"/></linearGradient>
<pattern id="gd" width="6" height="6" patternUnits="userSpaceOnUse"><path d="M6 0V6H0" fill="none" stroke="#2a4a74" stroke-width=".2"/></pattern>
<radialGradient id="sun" cx=".5" cy=".5" r=".5"><stop offset="0" stop-color="#fff4d6"/><stop offset=".25" stop-color="#ffd27a"/><stop offset="1" stop-color="#ffb347" stop-opacity="0"/></radialGradient></defs>
<rect width="108" height="108" fill="url(#bp)"/><rect width="108" height="108" fill="url(#gd)" opacity=".7"/>
<path d="${orbit}Z" fill="none" stroke="#9cc2e8" stroke-width=".5" opacity=".7"/><g fill="#cfe2f6">${ticks}</g>
<circle cx="${sun[0]}" cy="${sun[1]}" r="9" fill="url(#sun)"/><circle cx="${sun[0]}" cy="${sun[1]}" r="2.2" fill="#fff6e0"/>`,
        fg: `<defs>${blur('g3', 3)}<linearGradient id="t" gradientUnits="userSpaceOnUse" x1="${g.x}" y1="${g.y}" x2="${f(g.tip[0])}" y2="${f(g.tip[1])}"><stop offset="0" stop-color="#e6fff6"/><stop offset=".4" stop-color="#8eead4"/><stop offset="1" stop-color="#5a9cf0" stop-opacity=".75"/></linearGradient></defs>
<path d="${g.d}" fill="#5ff0c8" opacity=".3" filter="url(#g3)"/><path d="${g.d}" fill="url(#t)"/><circle cx="${g.x}" cy="${g.y}" r="${f(g.r * 0.36)}" fill="#fff"/>`,
        mono: `${glyph(MONO)}<path d="M28 82C24 66 30 48 44 36" fill="none" stroke="currentColor" stroke-width="1.6" stroke-linecap="round" opacity=".7"/>`,
    })
}

// Pass 1 · H Horizon
{
    const g = geo(56, 33, 10)
    const strands = [0.08, 0.3, 0.52, 0.74, 0.92].map((k, i) => `<path d="${g.strand(k, 0.12, 0.98)}" stroke-width="${[0.35, 0.3, 0.38, 0.28, 0.3][i]}" opacity=".5"/>`).join('')
    add({
        id: 'horizon', pass: 1, name: 'Horizon', note: 'A comet over dark hills at dusk, as everyone saw Hale-Bopp: the sky doing something rare, on time.',
        bg: `<defs><linearGradient id="sky" x1="0" y1="0" x2="0" y2="1"><stop offset="0" stop-color="#040a16"/><stop offset=".45" stop-color="#0b2235"/><stop offset=".72" stop-color="#1b4b58"/><stop offset=".82" stop-color="#3a7a72"/></linearGradient></defs>
<rect width="108" height="108" fill="url(#sky)"/><g fill="#e6efff">${starfield(13, 90, { rmax: 0.35, box: [0, 0, 108, 70], avoid: near(g, 3) })}</g>
<path d="M0 80C14 76 24 74 36 77C48 80 58 73 72 74C86 75 96 78 108 76V108H0Z" fill="#0a161e"/>
<path d="M0 86C18 82 30 84 44 86C60 88 74 82 90 83C98 84 104 85 108 85V108H0Z" fill="#03070b"/>${grain('gr', { dark: 0.12, light: 0.05, freq: 1.1 })}`,
        fg: `<defs>${blur('g4', 4)}${blur('g1', 0.6)}${blur('g0', 0.2)}
<linearGradient id="tl" gradientUnits="userSpaceOnUse" x1="${g.x}" y1="${g.y}" x2="${f(g.tip[0])}" y2="${f(g.tip[1])}"><stop offset="0" stop-color="#d6fff2"/><stop offset=".5" stop-color="#a9d9ff" stop-opacity=".8"/><stop offset="1" stop-color="#6c9cff" stop-opacity=".45"/></linearGradient>
<radialGradient id="hd" gradientUnits="userSpaceOnUse" cx="${g.x}" cy="${g.y}" r="${f(g.r * 1.6)}"><stop offset="0" stop-color="#fff"/><stop offset=".14" stop-color="#effff9"/><stop offset=".38" stop-color="#8ff3cf" stop-opacity=".85"/><stop offset=".66" stop-color="#2fcf9d" stop-opacity=".3"/><stop offset="1" stop-color="#1aa88a" stop-opacity="0"/></radialGradient></defs>
<path d="${g.d}" fill="#3fe2b6" opacity=".32" filter="url(#g4)"/><path d="${g.d}" fill="url(#tl)" filter="url(#g1)"/>
<g fill="none" stroke="#f2fdff" stroke-linecap="round" filter="url(#g0)">${strands}</g>
<circle cx="${g.x}" cy="${g.y}" r="${f(g.r * 1.6)}" fill="url(#hd)"/><circle cx="${g.x}" cy="${g.y}" r="${f(g.r * 0.26)}" fill="#fff" filter="url(#g1)"/>`,
        mono: glyph(MONO),
    })
}

// Pass 1 · I Lantern
{
    const g = geo(55, 37, 12)
    add({
        id: 'lantern', pass: 1, name: 'Lantern', note: 'A comet held inside a glass comma: a small object that glows on a dark shelf.',
        bg: `<defs><linearGradient id="w" x1="0" y1="0" x2="0" y2="1"><stop offset="0" stop-color="#121820"/><stop offset=".68" stop-color="#0a0e13"/><stop offset=".69" stop-color="#161c23"/><stop offset="1" stop-color="#0b0f13"/></linearGradient>
<radialGradient id="pool" cx=".5" cy=".5" r=".5"><stop offset="0" stop-color="#47e6c3" stop-opacity=".45"/><stop offset="1" stop-color="#47e6c3" stop-opacity="0"/></radialGradient></defs>
<rect width="108" height="108" fill="url(#w)"/><ellipse cx="54" cy="80" rx="30" ry="7" fill="url(#pool)"/>${grain('gr', { dark: 0.12, light: 0.04, freq: 1.1 })}`,
        fg: `<defs>${blur('g5', 5)}${blur('g1', 0.8)}
<clipPath id="c"><path d="${g.d}"/></clipPath>
<radialGradient id="in" gradientUnits="userSpaceOnUse" cx="${g.x}" cy="${g.y}" r="${f(g.r * 3.4)}"><stop offset="0" stop-color="#f4fffb"/><stop offset=".12" stop-color="#9ff7dc"/><stop offset=".35" stop-color="#2fc9a6"/><stop offset=".7" stop-color="#1a5f8a"/><stop offset="1" stop-color="#11284a"/></radialGradient>
<linearGradient id="rim" x1="0" y1="0" x2="1" y2="1"><stop offset="0" stop-color="#fff" stop-opacity=".9"/><stop offset=".5" stop-color="#fff" stop-opacity=".1"/><stop offset="1" stop-color="#9ff7dc" stop-opacity=".6"/></linearGradient></defs>
<path d="${g.d}" fill="#3fe2b6" opacity=".35" filter="url(#g5)"/>
<path d="${g.d}" fill="url(#in)"/>
<g clip-path="url(#c)"><path d="${g.d}" fill="none" stroke="#04121a" stroke-width="3" opacity=".5" filter="url(#g1)"/><circle cx="${g.x}" cy="${g.y}" r="${f(g.r * 0.3)}" fill="#fff" filter="url(#g1)"/></g>
<path d="${g.d}" fill="none" stroke="url(#rim)" stroke-width=".6"/>
<path d="M${f(g.x - 8.5)} ${f(g.y - 3)}A${f(g.r * 0.78)} ${f(g.r * 0.78)} 0 0 1 ${f(g.x + 1)} ${f(g.y - 9.5)}" fill="none" stroke="#fff" stroke-width="1.3" stroke-linecap="round" opacity=".75"/>
<path d="${g.strand(0.12, 0.25, 0.7)}" fill="none" stroke="#fff" stroke-width=".7" stroke-linecap="round" opacity=".45"/>`,
        mono: glyph(MONO),
    })
}

// Pass 1 · J Riso
{
    const g = geo(55, 38, 12)
    const cell = 1.55
    let teal = '', blue = ''
    const ctx = typeof OffscreenCanvas !== 'undefined' ? new OffscreenCanvas(1, 1).getContext('2d') : null
    const path = ctx ? new Path2D(g.d) : null
    const samples = Array.from({ length: 61 }, (_, i) => g.at(0.5, i / 60))
    for (let y = 1; y < 108; y += cell) for (let x = 1 + ((Math.round(y / cell) % 2) * cell) / 2; x < 108; x += cell) {
        const dh = Math.hypot(x - g.x, y - g.y)
        let tt = dh < g.r ? 1 : Math.max(0, 1 - (dh - g.r) / (g.r * 1.5)) * 0.55
        let tb = 0
        if (ctx && dh > g.r * 0.9 && ctx.isPointInPath(path, x, y)) {
            let best = 0, bd = 1e9
            samples.forEach((p, i) => { const dd = Math.hypot(x - p[0], y - p[1]); if (dd < bd) { bd = dd; best = i } })
            tb = 1 - (best / 60) * 0.6
        }
        if (tt > 0.04) teal += `<circle cx="${f(x)}" cy="${f(y)}" r="${f(cell * 0.62 * Math.sqrt(tt))}"/>`
        if (tb > 0.04) blue += `<circle cx="${f(x)}" cy="${f(y)}" r="${f(cell * 0.66 * Math.sqrt(tb))}"/>`
    }
    add({
        id: 'riso', pass: 1, name: 'Riso', note: 'Two misregistered riso inks on cream paper: teal for the glowing coma, blue for the tail, in halftone.',
        bg: `<rect width="108" height="108" fill="#f3eee2"/>${grain('gr', { dark: 0.1, light: 0.1, freq: 1.6 })}`,
        fg: `<defs><filter id="ink" x="-10%" y="-10%" width="120%" height="120%"><feTurbulence type="fractalNoise" baseFrequency="1.2" numOctaves="2" seed="7" result="n"/><feColorMatrix in="n" values="0 0 0 0 0 0 0 0 0 0 0 0 0 0 0 0 0 0 -2.2 1.8" result="a"/><feComposite in="SourceGraphic" in2="a" operator="in"/></filter></defs>
<g filter="url(#ink)" style="mix-blend-mode:multiply" fill="#00a58e">${teal}<g>${starfield(19, 16, { rmin: 0.5, rmax: 0.9, omin: 1, omax: 1, avoid: near(g, 8) })}</g></g>
<g filter="url(#ink)" style="mix-blend-mode:multiply" fill="#3150c4" transform="translate(.7 .5)">${blue}</g>`,
        mono: glyph(MONO),
    })
}


const streaked = (g, gaps = [[0.3, 0.42], [0.62, 0.74]], t0 = 0.18, t1 = 0.9) => g.d + gaps.map(([a, b]) => g.band(a, b, t0, t1)).join('')
const monoStreaked = (g, opts) => `<path d="${streaked(g, opts?.gaps, opts?.t0, opts?.t1)}" fill="currentColor" fill-rule="evenodd"/>`
const MONO_S = geo(53.5, 44, 11.5)

// Pass 3 · Perihelion, polished
{
    const g = geo(60, 43, 21, { rot: 22 })
    const ion = [0.04, 0.13, 0.22, 0.32, 0.43, 0.54, 0.66, 0.78, 0.9].map((k, i) => `<path d="${g.strand(k, 0.1, 0.93 + (i % 3) * 0.02)}" stroke-width="${f([0.55, 0.3, 0.7, 0.28, 0.5, 0.32, 0.6, 0.3, 0.45][i])}" opacity="${[0.5, 0.28, 0.5, 0.25, 0.42, 0.26, 0.4, 0.24, 0.32][i]}"/>`).join('')
    const shade = [0.18, 0.37, 0.6, 0.84].map((k) => `<path d="${g.strand(k, 0.22, 0.97)}"/>`).join('')
    const sun = g.W([0.42, -0.9])
    add({
        id: 'perihelion-final', pass: 3, name: 'Perihelion v1', note: 'The coma fills the icon, nucleus forward toward the sun, a striated ion tail sweeping out of the frame, grain over everything.',
        why: 'Shipped as v1, replaced by Perihelion · glow in pass 5. Pass 3: comma proportions from Times, a smaller rotation so the tail hooks instead of sweeping, the nucleus moved sunward, a faint warm dust tail outside the blue ion tail, shaded striations, photographic grain on the comet itself, a quieter star field.',
        bg: `<defs><radialGradient id="sky" cx=".6" cy=".38" r=".85"><stop offset="0" stop-color="#0c2a36"/><stop offset=".55" stop-color="#061520"/><stop offset="1" stop-color="#02060b"/></radialGradient>
<filter id="haze" x="0" y="0" width="100%" height="100%"><feTurbulence type="fractalNoise" baseFrequency=".02" numOctaves="4" seed="8"/><feColorMatrix values="0 0 0 0 .3 0 0 0 0 .5 0 0 0 0 .65 0 0 0 .8 -.32"/></filter>${blur('sg', 0.4, 200)}</defs>
<rect width="108" height="108" fill="url(#sky)"/><rect width="108" height="108" filter="url(#haze)" opacity=".22"/>
<g fill="#dbe7ff">${starfield(3, 320, { rmax: 0.26, omin: 0.15, omax: 0.7, avoid: near(g, 1) })}</g>
<g fill="#f2f7ff" filter="url(#sg)">${starfield(29, 18, { rmin: 0.35, rmax: 0.6, omin: 0.55, omax: 0.95, avoid: near(g, 6) })}</g>${grain('gr', { dark: 0.15, light: 0.06, freq: 1.15 })}`,
        fg: `<defs>${blur('g7', 7)}${blur('g3', 3)}${blur('g1', 0.9)}${blur('g0', 0.3)}
<linearGradient id="tl" gradientUnits="userSpaceOnUse" x1="${g.x}" y1="${g.y}" x2="${f(g.tip[0])}" y2="${f(g.tip[1])}"><stop offset="0" stop-color="#d2fff1"/><stop offset=".3" stop-color="#94e3f2" stop-opacity=".9"/><stop offset=".7" stop-color="#5b9cff" stop-opacity=".55"/><stop offset=".9" stop-color="#4a78f4" stop-opacity=".22"/><stop offset="1" stop-color="#3b62f0" stop-opacity="0"/></linearGradient>
<radialGradient id="hd" gradientUnits="userSpaceOnUse" cx="${g.x}" cy="${g.y}" fx="${f(sun[0] * 0.18 + g.x * 0.82)}" fy="${f(sun[1] * 0.18 + g.y * 0.82)}" r="${f(g.r * 1.42)}"><stop offset="0" stop-color="#ffffff"/><stop offset=".08" stop-color="#f6fffc"/><stop offset=".3" stop-color="#b4fae1" stop-opacity=".94"/><stop offset=".6" stop-color="#4ddcb0" stop-opacity=".6"/><stop offset=".72" stop-color="#28c49c" stop-opacity=".2"/><stop offset=".86" stop-color="#20b48f" stop-opacity=".07"/><stop offset="1" stop-color="#139a7e" stop-opacity="0"/></radialGradient>
<filter id="photo" x="-20%" y="-20%" width="140%" height="140%"><feTurbulence type="fractalNoise" baseFrequency="1.3" numOctaves="2" seed="12" result="n"/><feColorMatrix in="n" values="0 0 0 0 .5 0 0 0 0 .5 0 0 0 0 .5 0 0 0 1.6 -.55" result="m"/><feComposite in="m" in2="SourceAlpha" operator="in" result="k"/><feBlend in="k" in2="SourceGraphic" mode="soft-light"/></filter></defs>
<g filter="url(#photo)">
<path d="${g.strand(-0.12, 0.18, 0.96)}" fill="none" stroke="#fff0d2" stroke-width="7" opacity=".14" filter="url(#g3)"/>
<path d="${g.d}" fill="#36dcae" opacity=".24" filter="url(#g7)"/>
<path d="${g.d}" fill="url(#tl)" filter="url(#g1)"/>
<g fill="none" stroke="#04182a" stroke-width=".9" opacity=".22" filter="url(#g0)">${shade}</g>
<g fill="none" stroke="#effcff" stroke-linecap="round" filter="url(#g0)">${ion}</g>
<circle cx="${g.x}" cy="${g.y}" r="${f(g.r * 1.42)}" fill="url(#hd)"/>
<circle cx="${f(sun[0] * 0.14 + g.x * 0.86)}" cy="${f(sun[1] * 0.14 + g.y * 0.86)}" r="${f(g.r * 0.17)}" fill="#fff" filter="url(#g1)"/></g>`,
        mono: monoStreaked(MONO_S),
    })
}

// Pass 3 · Lantern, polished
{
    const g = geo(53, 38.5, 13.8)
    const streaks = [0.2, 0.45, 0.7].map((k, i) => `<path d="${g.strand(k, 0.3, 0.92)}" stroke-width="${[0.5, 0.4, 0.35][i]}" opacity="${[0.4, 0.3, 0.25][i]}"/>`).join('')
    add({
        id: 'lantern-final', pass: 3, name: 'Lantern', note: 'A glass comma with a comet burning inside it, standing on a dark polished shelf: an object for the bedside.',
        why: 'Runner-up. Pass 3: comma proportions from Times, re-centred optically, the hard shelf line replaced by a glossy floor with a soft reflection and light pool, the comet’s nucleus and three streaks inside the glass, a darker glass edge for thickness, one clean highlight arc.',
        bg: `<defs><linearGradient id="w" x1="0" y1="0" x2="0" y2="1"><stop offset="0" stop-color="#141b23"/><stop offset=".62" stop-color="#0b1016"/><stop offset="1" stop-color="#06090c"/></linearGradient>
<radialGradient id="pool" cx=".5" cy=".5" r=".5"><stop offset="0" stop-color="#4fe7c6" stop-opacity=".4"/><stop offset=".5" stop-color="#2fae9a" stop-opacity=".14"/><stop offset="1" stop-color="#2fae9a" stop-opacity="0"/></radialGradient>
<radialGradient id="halo" cx=".5" cy=".5" r=".5"><stop offset="0" stop-color="#2bd1ac" stop-opacity=".3"/><stop offset="1" stop-color="#2bd1ac" stop-opacity="0"/></radialGradient></defs>
<rect width="108" height="108" fill="url(#w)"/><circle cx="${g.x}" cy="${g.y + 6}" r="44" fill="url(#halo)"/><ellipse cx="50" cy="82" rx="30" ry="6" fill="url(#pool)"/>${grain('gr', { dark: 0.12, light: 0.04, freq: 1.1 })}`,
        fg: `<defs>${blur('g5', 5)}${blur('g2', 2)}${blur('g1', 0.8)}
<clipPath id="c"><path d="${g.d}"/></clipPath>
<radialGradient id="in" gradientUnits="userSpaceOnUse" cx="${f(g.x + 1.5)}" cy="${f(g.y - 1)}" r="${f(g.r * 3.3)}"><stop offset="0" stop-color="#f6fffc"/><stop offset=".1" stop-color="#b3fae4"/><stop offset=".3" stop-color="#36cfac"/><stop offset=".62" stop-color="#1a6c93"/><stop offset="1" stop-color="#13285a"/></radialGradient>
<linearGradient id="rim" x1="0" y1="0" x2="1" y2="1"><stop offset="0" stop-color="#fff" stop-opacity=".95"/><stop offset=".45" stop-color="#fff" stop-opacity=".08"/><stop offset="1" stop-color="#a6f8df" stop-opacity=".7"/></linearGradient>
<linearGradient id="rf" x1="0" y1="0" x2="0" y2="1"><stop offset="0" stop-color="#fff" stop-opacity=".5"/><stop offset="1" stop-color="#fff" stop-opacity="0"/></linearGradient>
<mask id="rm" maskUnits="userSpaceOnUse" x="0" y="0" width="108" height="108"><rect x="0" y="${f(g.tip[1] + 1)}" width="108" height="30" fill="url(#rf)"/></mask></defs>
<g mask="url(#rm)"><g transform="translate(0 ${f(2 * g.tip[1] + 2.4)}) scale(1 -1)" opacity=".35" filter="url(#g2)"><path d="${g.d}" fill="url(#in)"/></g></g>
<path d="${g.d}" fill="#3fe2b6" opacity=".32" filter="url(#g5)"/>
<path d="${g.d}" fill="url(#in)"/>
<g clip-path="url(#c)"><path d="${g.d}" fill="none" stroke="#03101a" stroke-width="3.4" opacity=".55" filter="url(#g1)"/>
<g fill="none" stroke="#e9fff8" stroke-linecap="round" filter="url(#g1)">${streaks}</g>
<circle cx="${f(g.x + 1.5)}" cy="${f(g.y - 1)}" r="${f(g.r * 0.26)}" fill="#fff" filter="url(#g1)"/></g>
<path d="${g.d}" fill="none" stroke="url(#rim)" stroke-width=".55"/>
<path d="M${f(g.x - 9)} ${f(g.y - 2.5)}A${f(g.r * 0.8)} ${f(g.r * 0.8)} 0 0 1 ${f(g.x + 0.5)} ${f(g.y - 10)}" fill="none" stroke="#fff" stroke-width="1.3" stroke-linecap="round" opacity=".8"/>
<path d="${g.strand(0.08, 0.28, 0.66)}" fill="none" stroke="#fff" stroke-width=".6" stroke-linecap="round" opacity=".4"/>`,
        mono: glyph(MONO),
    })
}

// Pass 5 · Perihelion refined, three variants
const STAR_TINTS = ['#cfdcff', '#e8eeff', '#fff4e4', '#ffe0c2', '#dfe9ff', '#ffd6ad', '#f4f7ff']
function sky(seed, g) {
    const r = seeded(seed)
    const avoid = near(g, 3)
    let dim = '', mid = '', bright = ''
    const tint = () => STAR_TINTS[Math.floor(r() * STAR_TINTS.length)]
    for (let i = 0; i < 420; i++) {
        const x = r() * 108, y = r() * 108, a = r(), c = tint()
        if (avoid(x, y)) continue
        if (a < 0.8) dim += `<circle cx="${f(x)}" cy="${f(y)}" r="${f(0.1 + r() * 0.13)}" fill="${c}" opacity="${f(0.08 + r() * 0.3)}"/>`
        else if (a < 0.985) mid += `<circle cx="${f(x)}" cy="${f(y)}" r="${f(0.2 + r() * r() * 0.3)}" fill="${c}" opacity="${f(0.25 + r() * 0.5)}"/>`
        else if (!near(g, 8)(x, y)) bright += `<circle cx="${f(x)}" cy="${f(y)}" r="${f(0.45 + r() * 0.25)}" fill="${c}" opacity="${f(0.7 + r() * 0.25)}"/>`
    }
    return `<defs><linearGradient id="sky" x1=".2" y1="0" x2=".7" y2="1"><stop offset="0" stop-color="#040910"/><stop offset=".5" stop-color="#071520"/><stop offset="1" stop-color="#0a1b24"/></linearGradient>
<radialGradient id="glow" gradientUnits="userSpaceOnUse" cx="${f(g.x)}" cy="${f(g.y + g.r)}" r="60"><stop offset="0" stop-color="#0f3440" stop-opacity=".45"/><stop offset="1" stop-color="#0f3440" stop-opacity="0"/></radialGradient>
<filter id="haze" x="0" y="0" width="100%" height="100%"><feTurbulence type="fractalNoise" baseFrequency=".018" numOctaves="4" seed="${seed}"/><feColorMatrix values="0 0 0 0 .32 0 0 0 0 .45 0 0 0 0 .6 0 0 0 .7 -.3"/></filter>${blur('sb', 0.55, 300)}</defs>
<rect width="108" height="108" fill="url(#sky)"/><rect width="108" height="108" fill="url(#glow)"/><rect width="108" height="108" filter="url(#haze)" opacity=".16"/>
<g>${dim}</g><g>${mid}</g><g filter="url(#sb)">${bright}</g><g>${bright}</g>${grain('gr', { dark: 0.14, light: 0.055, freq: 1.15 })}`
}
const grainIn = (id) => `<filter id="${id}" x="-30%" y="-30%" width="160%" height="160%">
<feTurbulence type="fractalNoise" baseFrequency="1.15" numOctaves="2" seed="2" stitchTiles="stitch" result="n1"/><feColorMatrix in="n1" values="0 0 0 0 0 0 0 0 0 0 0 0 0 0 0 .28 0 0 0 -.14" result="d"/><feComposite in="d" in2="SourceAlpha" operator="in" result="d2"/>
<feTurbulence type="fractalNoise" baseFrequency="1.15" numOctaves="2" seed="7" stitchTiles="stitch" result="n2"/><feColorMatrix in="n2" values="0 0 0 0 1 0 0 0 0 1 0 0 0 0 1 .11 0 0 0 -.055" result="l"/><feComposite in="l" in2="SourceAlpha" operator="in" result="l2"/>
<feMerge><feMergeNode in="SourceGraphic"/><feMergeNode in="d2"/><feMergeNode in="l2"/></feMerge></filter>`

function refined(o) {
    const g = geo(o.x, o.y, o.r, { rot: o.rot, shape: o.shape })
    const N = g.W([0.1, -0.16])
    const end = (k) => { const c = g.curve(k); const a = bez(c, 0.97), b = bez(c, 1); const l = Math.hypot(b[0] - a[0], b[1] - a[1]); return { p: b, t: [(b[0] - a[0]) / l, (b[1] - a[1]) / l] } }
    const filament = (k, t0, ext) => {
        const c = g.curve(k)
        const pts = []
        for (let t = t0; t <= 1.0001; t += 0.04) pts.push(bez(c, t))
        const e = end(k)
        for (let j = 1; j <= 6; j++) pts.push([e.p[0] + e.t[0] * ext * (j / 6), e.p[1] + e.t[1] * ext * (j / 6)])
        return 'M' + pts.map((p) => `${f(p[0])} ${f(p[1])}`).join('L')
    }
    const E = end(0.5)
    const far = [E.p[0] + E.t[0] * o.extend, E.p[1] + E.t[1] * o.extend]
    const rr = seeded(o.seed)
    let fils = ''
    for (let i = 0; i < o.filaments; i++) {
        const k = 0.04 + (0.92 * (i + rr() * 0.6)) / o.filaments
        const col = ['#e2f6ff', '#b4d6ff', '#8fbaff', '#cdebf2'][Math.floor(rr() * 4)]
        fils += `<path d="${filament(k, 0.12 + rr() * 0.12, o.extend * (0.5 + rr() * 0.6))}" stroke="${col}" stroke-width="${f(0.3 + rr() * 0.9)}" opacity="${f(0.12 + rr() * 0.42)}"/>`
    }
    let ion = ''
    if (o.ion) {
        const q0 = g.W([0, 0]), q1 = g.W([o.ion, 1])
        const dl = Math.hypot(q1[0] - q0[0], q1[1] - q0[1])
        const d = [(q1[0] - q0[0]) / dl, (q1[1] - q0[1]) / dl]
        const s0 = g.W([0.62, 0.7])
        const L = g.r * 4.4
        const nrm = [-d[1], d[0]]
        ion = [-0.6, 0, 0.55].map((w, i) => `<path d="M${f(s0[0] + nrm[0] * w)} ${f(s0[1] + nrm[1] * w)}L${f(s0[0] + d[0] * L + nrm[0] * w * 2.6)} ${f(s0[1] + d[1] * L + nrm[1] * w * 2.6)}" stroke="${['#6f9cff', '#9cbcff', '#5f8cff'][i]}" stroke-width="${[2.4, 1.2, 1.8][i]}" opacity="${[0.22, 0.4, 0.18][i]}"/>`).join('')
        ion = `<linearGradient id="ig" gradientUnits="userSpaceOnUse" x1="${f(s0[0])}" y1="${f(s0[1])}" x2="${f(s0[0] + d[0] * L)}" y2="${f(s0[1] + d[1] * L)}"><stop offset="0" stop-color="#fff" stop-opacity=".2"/><stop offset=".15" stop-color="#fff"/><stop offset=".55" stop-color="#fff" stop-opacity=".6"/><stop offset="1" stop-color="#fff" stop-opacity="0"/></linearGradient>
<mask id="im" maskUnits="userSpaceOnUse" x="0" y="0" width="108" height="108"><rect width="108" height="108" fill="url(#ig)"/></mask>
<g mask="url(#im)" filter="url(#ib)" style="mix-blend-mode:screen" fill="none" stroke-linecap="round">${ion}</g>`
    }
    const [c0, c1, c2, c3] = o.tail
    const fg = `<defs>${blur('h6', 6.5)}${blur('envb', 1.4)}<filter id="inner" x="-20%" y="-20%" width="140%" height="140%"><feMorphology operator="erode" radius="${o.erode}"/><feGaussianBlur stdDeviation="${o.edge}"/></filter>${blur('fb', 0.5)}${blur('ib', 1.3)}${grainIn('gi')}
${blur('n1', g.r * 0.32, 300)}${blur('n2', g.r * 0.11, 300)}${blur('n3', g.r * 0.04, 300)}
<linearGradient id="body" gradientUnits="userSpaceOnUse" x1="${f(g.x)}" y1="${f(g.y)}" x2="${f(g.tip[0])}" y2="${f(g.tip[1])}"><stop offset="0" stop-color="${c0}" stop-opacity="${o.dens[0]}"/><stop offset=".32" stop-color="${c0}" stop-opacity="${o.dens[0]}"/><stop offset=".48" stop-color="${c1}" stop-opacity="${o.dens[1]}"/><stop offset=".78" stop-color="${c2}" stop-opacity="${o.dens[2]}"/><stop offset="1" stop-color="${c3}" stop-opacity="${o.dens[3]}"/></linearGradient>
<radialGradient id="lum" gradientUnits="userSpaceOnUse" cx="${f(N[0])}" cy="${f(N[1])}" r="${f(g.r * o.lum)}"><stop offset="0" stop-color="#e2fbf0"/><stop offset=".04" stop-color="#d2f9ea" stop-opacity=".95"/><stop offset=".11" stop-color="#a4f0d8" stop-opacity=".72"/><stop offset=".22" stop-color="#6fe2c0" stop-opacity=".45"/><stop offset=".38" stop-color="#45d2aa" stop-opacity=".24"/><stop offset=".62" stop-color="#2fc39d" stop-opacity=".09"/><stop offset="1" stop-color="#2bbf98" stop-opacity="0"/></radialGradient>
<radialGradient id="halo" gradientUnits="userSpaceOnUse" cx="${f(g.x)}" cy="${f(g.y)}" r="${f(g.r * 2.3)}"><stop offset=".35" stop-color="#3ad8ae" stop-opacity="${o.halo}"/><stop offset="1" stop-color="#3ad8ae" stop-opacity="0"/></radialGradient>
<linearGradient id="bf" gradientUnits="userSpaceOnUse" x1="${f(g.x)}" y1="${f(g.y)}" x2="${f(g.tip[0])}" y2="${f(g.tip[1])}"><stop offset="0" stop-color="#fff"/><stop offset=".7" stop-color="#fff"/><stop offset="1" stop-color="#fff" stop-opacity="${o.tipFade}"/></linearGradient>
<mask id="bm" maskUnits="userSpaceOnUse" x="0" y="0" width="108" height="108"><rect width="108" height="108" fill="url(#bf)"/></mask>
<linearGradient id="ff" gradientUnits="userSpaceOnUse" x1="${f(g.x)}" y1="${f(g.y)}" x2="${f(far[0])}" y2="${f(far[1])}"><stop offset="0" stop-color="#fff" stop-opacity=".3"/><stop offset=".25" stop-color="#fff"/><stop offset=".62" stop-color="#fff" stop-opacity=".8"/><stop offset="1" stop-color="#fff" stop-opacity="0"/></linearGradient>
<mask id="fm" maskUnits="userSpaceOnUse" x="0" y="0" width="108" height="108"><rect width="108" height="108" fill="url(#ff)"/></mask></defs>
<g filter="url(#gi)">
<circle cx="${f(g.x)}" cy="${f(g.y)}" r="${f(g.r * 2.3)}" fill="url(#halo)"/>
<path d="${g.d}" fill="#2fd3a5" opacity="${f(o.halo * 1.4)}" filter="url(#h6)" mask="url(#bm)"/>
${ion}
<g mask="url(#bm)"><path d="${g.d}" fill="url(#body)" opacity="${o.env}" filter="url(#envb)"/><path d="${g.d}" fill="url(#body)" filter="url(#inner)"/></g>
<circle cx="${f(N[0])}" cy="${f(N[1])}" r="${f(g.r * o.lum)}" fill="url(#lum)"/>${o.lumGain ? `<circle cx="${f(N[0])}" cy="${f(N[1])}" r="${f(g.r * o.lum * 0.8)}" fill="url(#lum)" opacity="${o.lumGain}"/>` : ''}
<g mask="url(#fm)" filter="url(#fb)" style="mix-blend-mode:screen" fill="none" stroke-linecap="round">${fils}</g>
<circle cx="${f(N[0])}" cy="${f(N[1])}" r="${f(g.r * 0.7)}" fill="#bff5e0" opacity=".3" filter="url(#n1)"/>
<circle cx="${f(N[0])}" cy="${f(N[1])}" r="${f(g.r * 0.2)}" fill="#d8f8ec" opacity=".8" filter="url(#n2)"/>
<circle cx="${f(N[0])}" cy="${f(N[1])}" r="${f(g.r * 0.075)}" fill="#ecfbf5" filter="url(#n3)"/></g>`
    const m = geo(53.5, 43, 11, { shape: o.shape })
    return { id: o.id, pass: 5, name: o.name, note: o.note, why: o.why, winner: o.winner, bg: sky(o.seed, g), fg, mono: monoStreaked(m), monoD: streaked(m) }
}

add(refined({
    id: 'peri-glow', name: 'Perihelion · glow', seed: 51, x: 57, y: 45, r: 17, rot: 18, shape: 'heavy', extend: 7, filaments: 12, dens: [0.56, 0.78, 0.66, 0.42], env: 0.45, erode: 1.3, lum: 1.9, halo: 0.1, edge: 1.1, tipFade: 0.1,
    tail: ['#6ae6c2', '#8adbd8', '#bcd2ea', '#d6d4e4'],
    note: 'Head smaller, tail root heavier; the coma is light now: a nucleus blooming below white, falling off through a translucent envelope, a faint halo outside a soft but definite comma; pale dust tail with blue ion filaments.',
    why: 'Shipped as v2, replaced by Perihelion · midpoint in pass 6: right at 512px, too dim at 48dp. Pass 5: head 19% smaller and the weight moved into the tail root; luminosity inside the silhouette (eroded inner body plus a soft envelope) and a faint halo outside it; nucleus blooms without a white disc; filaments are blurred light of varied brightness that fade past the tip; pale dust tint in the body, blue in the filaments; a deeper sky with tinted stars of three magnitudes and the same grain on sky and comet.',
}))
add(refined({
    id: 'peri-mid', name: 'Perihelion · midpoint', seed: 51, x: 57.5, y: 44, r: 18.5, rot: 18, shape: 'heavier', extend: 7, filaments: 12, dens: [0.74, 0.9, 0.76, 0.55], env: 0.5, erode: 1.2, lum: 1.9, lumGain: 0.6, halo: 0.11, edge: 0.8, tipFade: 0.3, winner: true,
    tail: ['#7aedca', '#86e4d6', '#93bdf0', '#6a92f4'],
    note: 'Between v1 and v2: v2’s light, sky, filaments and unclipped nucleus, with v1’s presence at 48dp: a brighter, more saturated mint body, a larger head, a heavier tail root and v1’s blue back in the tail tip.',
    why: 'Ships (v3). Pass 6: inner body a quarter of the way back toward v1’s mint and denser, halo unchanged; head 9% larger than v2; tail root wider and brighter so the comma closes at 48dp; blue tail tip for a second colour; inner edge firmer; extra gain on the luminosity core.',
}))
add(refined({
    id: 'peri-tails', name: 'Perihelion · two tails', seed: 52, x: 58, y: 44, r: 16, rot: 16, shape: 'heavy', extend: 5, filaments: 9, dens: [0.46, 0.7, 0.64, 0.45], env: 0.45, erode: 1.2, lum: 1.6, halo: 0.09, edge: 1.1, tipFade: 0.1, ion: 0.12,
    tail: ['#6ae4c2', '#a8e2d6', '#e4e0c8', '#efe2c6'],
    note: 'The comma is the curved pale dust tail; a thin, straighter blue ion tail leaves the head beside it and runs out of frame, as on a real comet.',
    why: 'Cut: physically right and lovely at 512px, but at 48dp the straight ion tail reads as a balloon string or the stem of a 9 under the head.',
}))
add(refined({
    id: 'peri-long', name: 'Perihelion · long tail', seed: 53, x: 58, y: 41, r: 14.5, rot: 22, shape: 'long', extend: 16, filaments: 14, dens: [0.4, 0.62, 0.55, 0.36], env: 0.5, erode: 1.1, lum: 1.8, halo: 0.11, edge: 1.3, tipFade: 0.18,
    tail: ['#64e2be', '#6ad0e0', '#7ea8f2', '#8e9cf4'],
    note: 'The smallest head and the longest tail: filaments keep going past the comma and leave through the corner; the glow is wider and softer.',
    why: 'Cut: the most comet and the least comma; at 48dp the long thin tail drifts toward tadpole and the smaller head loses presence.',
}))

const verdicts = {
    exposure: { kept: false, text: 'Reads as a comma and as a comet, but at 48dp the comma is a small glow in a lot of sky; on a light wallpaper it is a dark disc with a dot. Perihelion is the same photograph, closer, and wins.' },
    nocturne: { text: 'The cream comet turns into a flame or a fried shrimp at 48dp, and the painted sky becomes mud. A paisley risk too.' },
    enamel: { text: 'The gold wire draws the outline of a numeral 9 and makes a jewellery logo, not a night sky.' },
    atlas: { text: 'The engraved head reads as an eye or a sunflower, and a cream plate fights an app whose lock is always dark.' },
    twotone: { text: 'The clearest comma of all, and also the most generic: a quote mark on teal with nothing of a comet. Kept as the proportion reference.' },
    perihelion: { kept: true, text: 'The strongest at 48dp in every mask: the coma is the icon, the tail hooks out of frame, no other app looks like it.' },
    orbit: { text: 'The orbit and ticks vanish below 64dp, leaving a comma and half a sun cut by the mask.' },
    horizon: { text: 'Beautiful at 512px, but the comma is small and the hills take a third of the icon; at 48dp it is a landscape.' },
    lantern: { kept: true, text: 'Bold, legible and a different idea: an object, not a photograph. Glossy like Pebble, so it has to earn its place in pass 4.' },
    riso: { text: 'The halftone head turns into a ring and the comma into a donut 9 at 48dp; a light icon also fights the dark lock.' },
}

const log = [
    ['Pass 1 · ten treatments', '<p>One comet-comma drawn ten ways: <b>Long exposure</b> (astrophotograph, striated ion tail, grain), <b>Nocturne</b> (painted night, warm dust tail), <b>Enamel</b> (cloisonné pin), <b>Star atlas</b> (engraved plate), <b>Two tone</b> (one gradient), <b>Perihelion</b> (close crop, tail out of frame), <b>Orbit</b> (top-down diagram with equal-time ticks), <b>Horizon</b> (comet over dark hills), <b>Lantern</b> (comet in a glass comma) and <b>Riso</b> (two inks, halftone). Colour follows real comets: green-cyan coma, blue ion tail, pale dust; no purple.</p>'],
    ['Pass 2 · 48dp, masks, wallpapers', '<p>Rendered every treatment at 48dp in circle, squircle and rounded square on light, dark and photo wallpapers, and at 512px. The first comma had a tail that dropped straight down before hooking: next to Georgia and Times it read as a <b>9</b>, and in the glowing treatments as a tadpole. Redrawn from Times: the tail leaves the head on the right, runs diagonally down-left, is thick at the root, hooks under the head’s left edge and stops at 3.55 head radii in total height. That fixed every treatment. Then cut eight (reasons on each tile) and kept <b>Perihelion</b> and <b>Lantern</b>: one photograph, one object.</p>'],
    ['Pass 3 · polish', '<p><b>Perihelion</b>: smaller rotation (22°) so the tail hooks and leaves through the bottom-left corner in every mask; nucleus moved toward the sun as in real comets; a faint warm dust tail outside the blue ion tail; dark striations between the bright ones; grain over the comet, not only the sky; quieter star field kept off the comet; head sits inside the 66dp safe circle with the glow bleeding past it. <b>Lantern</b>: optically re-centred; shelf line replaced by a glossy floor with a reflection and a light pool; comet nucleus and streaks inside the glass; darker glass edge for thickness; one highlight arc. Monochrome: Perihelion’s glyph is the comma with two tapering streak cuts in the tail; Lantern’s is the plain comma.</p>'],
    ['Pass 5 · Perihelion refined', '<p>Cold read of v1: the head was a flat mint ball with a clipped white dot, the head too big for a stubby tail, streaks like brush hairs, a flat sky. Three variants (S view): <b>glow</b> (head 17, heavy tail root), <b>two tails</b> (pale dust comma plus a separate straight blue ion tail) and <b>long tail</b> (head 14.5, filaments leaving the frame). All share the new light model: an eroded, softly blurred inner body for a definite comma at 48dp, a translucent envelope, a steep luminosity falloff from a nucleus that blooms below white, a faint halo outside; filaments are blurred light that fade; the sky has a gradient, tinted stars in three magnitudes and the same grain as the comet. <b>Glow ships.</b> Two tails failed at 48dp (the ion tail reads as a balloon string); long tail drifts toward tadpole.</p>'],
    ['Pass 6 · midpoint', '<p>v2 won at 512px and lost at 48dp to v1. <b>Midpoint</b> keeps v2’s light model, sky, filaments and nucleus and takes back v1’s presence: brighter and more saturated mint in the inner body (not the halo), head 9% larger, a heavier, brighter tail root, v1’s blue in the tail tip, a firmer inner edge. Judged at 48dp first against v1 and v2, then at 512px.</p>'],
    ['Pass 4 · the morning after', '<p>Side by side at 48dp with Cookie, Pebble, Sumi and Eclipse. <b>Perihelion ships.</b> It is the only one that is both the name and a picture: a comma you can read at a glance, and a comet, the night sky the lock screen lives in. It is the brightest thing on a dark home screen without being loud, it survives every mask because the head sits in the safe zone and the tail is meant to be cut, and nothing on Play looks like it. Eclipse is the closest rival as an image, but it has no comma. Sumi is the clearest comma and Cookie the most “app”, but both are glyphs on a plate, the first-round trap. <b>Lantern does not beat Cookie or Sumi at 48dp</b>: the dark shelf shrinks it into a small glossy comma, and it sits too near Pebble. It stays the runner-up only because it is a comet; if the comet idea were dropped, Cookie would be the better second.</p>'],
]

window.COMETS = { icons, verdicts, log, streaked, MONO_S, geo, SHAPES, grain, blur, bump, starfield, near, seeded, f, glyph, MONO }
})()
