;(() => {
const { f, seeded, grain, poly, smooth } = ICONS.helpers
const rnd = seeded(41)
const strokes = [
    { a: [36.6, 33.4], b: [36.0, 73.6], w: 2.9 },
    { a: [48.0, 32.2], b: [48.4, 74.8], w: 3.0 },
    { a: [59.6, 33.0], b: [59.1, 74.0], w: 2.9 },
    { a: [71.0, 34.2], b: [71.7, 73.2], w: 2.8 },
]
const diag = { a: [28.8, 68.8], b: [79.6, 39.2], w: 3.1 }
const all = [...strokes, diag]
all.forEach(s => { s.a = s.a.map(v => 54 + (v - 54) * 1.1); s.b = s.b.map(v => 54 + (v - 54) * 1.1); s.w *= 1.08 })
const frame = s => {
    const [ax, ay] = s.a, [bx, by] = s.b
    const dx = bx - ax, dy = by - ay, L = Math.hypot(dx, dy)
    return { ax, ay, dx, dy, L, ux: dx / L, uy: dy / L, nx: -dy / L, ny: dx / L }
}
const prof = t => Math.pow(Math.sin(Math.PI * Math.min(1, Math.max(0.0001, t))), 0.28) * (0.84 + 0.16 * t)
const outline = (s, grow, jit, n) => {
    const { ax, ay, dx, dy, ux, uy, nx, ny } = frame(s)
    const l = [], r = []
    for (let i = 1; i < n; i++) {
        const t = i / n, w = s.w * prof(t) + grow
        const cx = ax + dx * t, cy = ay + dy * t
        l.push([cx + nx * (w + (rnd() - 0.5) * jit), cy + ny * (w + (rnd() - 0.5) * jit)])
        r.push([cx - nx * (w + (rnd() - 0.5) * jit), cy - ny * (w + (rnd() - 0.5) * jit)])
    }
    const e0 = grow * 0.9 + 0.2, e1 = grow * 0.9 + 0.6
    const A = [ax - ux * e0, ay - uy * e0], Z = [ax + dx + ux * e1, ay + dy + uy * e1]
    const pts = [A, ...l, Z, ...r.slice().reverse()]
    pts.halves = [[A, ...l, Z], [A, ...r, Z]]
    return pts
}
const groovePts = all.map(s => outline(s, 0, 0.3, 18))
const G = groovePts.map(p => smooth(p, true)).join('')
const D = smooth(groovePts[4], true)
const V = groovePts.slice(0, 4).map(p => smooth(p, true)).join('')
const L3 = (() => { const v = [-0.78, -0.5, 0.42], m = Math.hypot(...v); return v.map(x => x / m) })()
const slope = 0.95
const shadeOf = (sx, sy) => {
    const N = [-sx * Math.sin(slope), -sy * Math.sin(slope), Math.cos(slope)]
    return N[0] * L3[0] + N[1] * L3[1] + N[2] * L3[2]
}
const mix = (a, b, t) => '#' + [0, 1, 2].map(i => Math.round(a[i] + (b[i] - a[i]) * Math.min(1, Math.max(0, t))).toString(16).padStart(2, '0')).join('')
const DARK = [44, 52, 47], LITE = [255, 253, 246]
let facetDefs = ''
const facets = all.map((s, gi) => {
    const fr = frame(s)
    return groovePts[gi].halves.map((h, side) => {
        const sg = side ? -1 : 1, sx = fr.nx * sg, sy = fr.ny * sg
        const d = shadeOf(sx, sy), lit = d > 0.15
        const cx = fr.ax + fr.dx * 0.5, cy = fr.ay + fr.dy * 0.5, w = s.w
        const id = `tally-fa${gi}${side}`
        const edge = lit ? mix(DARK, LITE, 0.25 + d * 0.85) : mix(DARK, LITE, 0.02)
        const crease = lit ? mix(DARK, LITE, 0.1 + d * 0.8) : mix(DARK, LITE, 0.3 + Math.max(-0.2, d) * 0.4)
        facetDefs += `<linearGradient id="${id}" gradientUnits="userSpaceOnUse" x1="${f(cx + sx * w)}" y1="${f(cy + sy * w)}" x2="${f(cx)}" y2="${f(cy)}"><stop offset="0" stop-color="${edge}"/><stop offset="${lit ? 0.5 : 0.35}" stop-color="${lit ? edge : mix(DARK, LITE, 0.1)}"/><stop offset="1" stop-color="${crease}"/></linearGradient>`
        return `<path d="${smooth(h)}Z" fill="url(#${id})"/>`
    }).join('')
})
const cross = (p, r, q, t) => {
    const den = r[0] * t[1] - r[1] * t[0]
    const u = ((q[0] - p[0]) * t[1] - (q[1] - p[1]) * t[0]) / den
    return [p[0] + r[0] * u, p[1] + r[1] * u, u]
}
const fd = frame(diag)
const bowties = strokes.map(v => {
    const fv = frame(v)
    const [ox, oy, u] = cross([fv.ax, fv.ay], [fv.dx, fv.dy], [fd.ax, fd.ay], [fd.dx, fd.dy])
    const td = Math.hypot(ox - fd.ax, oy - fd.ay) / fd.L
    const wv = v.w * prof(u), wd = diag.w * prof(td)
    const rays = [1, -1].map(k => {
        const m = [fd.nx / wd - k * fv.nx / wv, fd.ny / wd - k * fv.ny / wv]
        let r = [-m[1], m[0]], l = Math.hypot(...r)
        r = [r[0] / l, r[1] / l]
        if (r[0] * fd.ux + r[1] * fd.uy < 0) r = [-r[0], -r[1]]
        return r
    })
    const R = 12, O = [ox, oy]
    return poly([O, [ox + rays[0][0] * R, oy + rays[0][1] * R], [ox + rays[1][0] * R, oy + rays[1][1] * R]]) + poly([O, [ox - rays[0][0] * R, oy - rays[0][1] * R], [ox - rays[1][0] * R, oy - rays[1][1] * R]])
}).join('')
const broken = (s, base, amp, n) => {
    const pts = outline(s, base, 0, n)
    let phase = rnd() * 6, phase2 = rnd() * 6
    return pts.map((p, i) => {
        const q = pts[(i + 1) % pts.length], o = pts[(i - 1 + pts.length) % pts.length]
        let tx = q[0] - o[0], ty = q[1] - o[1]
        const tl = Math.hypot(tx, ty) || 1
        const nx = ty / tl, ny = -tx / tl
        const bite = rnd() < 0.12 ? 1.0 + rnd() * 1.6 : 0
        const k = Math.max(-base + 0.25, Math.sin(i * 0.33 + phase) * amp * 0.85 + Math.sin(i * 1.3 + phase2) * amp * 0.3 + (rnd() - 0.5) * amp * 0.6 + bite)
        return [p[0] + nx * k, p[1] + ny * k]
    })
}
const chipPts = all.map(s => broken(s, 1.35, 0.95, 30))
const C = chipPts.map(p => poly(p)).join('')
const coatPts = all.map(s => broken(s, 1.7, 1.2, 24))
const C2 = coatPts.map(p => poly(p)).join('')
let flakes = ''
for (let i = 0; i < 9; i++) {
    const s = all[Math.floor(rnd() * all.length)], fr = frame(s)
    const t = 0.15 + rnd() * 0.7, side = rnd() < 0.5 ? -1 : 1
    const off = s.w + 2.6 + rnd() * 1.4
    const cx = fr.ax + fr.dx * t + fr.nx * off * side, cy = fr.ay + fr.dy * t + fr.ny * off * side
    const r = 0.35 + rnd() * 0.55, k = 5 + Math.floor(rnd() * 3), pts = []
    for (let j = 0; j < k; j++) {
        const a = (j / k) * Math.PI * 2 + rnd() * 0.5, rr = r * (0.6 + rnd() * 0.7)
        pts.push([cx + Math.cos(a) * rr * 1.3, cy + Math.sin(a) * rr])
    }
    flakes += poly(pts)
}
const CF = C + flakes
let dings = ''
for (let i = 0; i < 40; i++) {
    const x = 12 + rnd() * 84, y = 12 + rnd() * 84, r = 0.18 + rnd() * 0.4
    dings += `<circle cx="${f(x)}" cy="${f(y)}" r="${f(r)}" fill="#14281d" opacity="${f(0.22 + rnd() * 0.22)}"/><circle cx="${f(x + r * 0.6)}" cy="${f(y + r * 0.45)}" r="${f(r * 0.7)}" fill="#d8ecd8" opacity=".2"/>`
}
const B = (n, s) => `<filter id="tally-b${n}" x="-10" y="-10" width="128" height="128" filterUnits="userSpaceOnUse"><feGaussianBlur stdDeviation="${s}"/></filter>`
const P = (shape, fill, attrs = '') => shape.split(/(?=M)/).filter(Boolean).map(d => `<path d="${d}" fill="${fill}"/>`).join('').replace(/^/, `<g${attrs}>`) + '</g>'
const Q = shape => shape.split(/(?=M)/).filter(Boolean).map(d => `<path d="${d}"/>`).join('')
const sub = (id, shape, dx, dy, blur) => `<mask id="tally-${id}" maskUnits="userSpaceOnUse" x="0" y="0" width="108" height="108">${P(shape, '#fff')}${P(shape, '#000', ` transform="translate(${dx} ${dy})"${blur ? ` filter="url(#tally-b${blur})"` : ''}`)}</mask>`
const out = (id, shape, dx, dy, blur) => `<mask id="tally-${id}" maskUnits="userSpaceOnUse" x="0" y="0" width="108" height="108">${P(shape, '#fff', ` transform="translate(${dx} ${dy})"${blur ? ` filter="url(#tally-b${blur})"` : ''}`)}${P(shape, '#000')}</mask>`
const R = (fill, op, mask, extra = '') => `<rect width="108" height="108" fill="${fill}" opacity="${op}" mask="url(#tally-${mask})"${extra}/>`
const streaks = (id, seed) => `<filter id="tally-${id}" x="-60" y="-60" width="228" height="228" filterUnits="userSpaceOnUse"><feTurbulence type="fractalNoise" baseFrequency="2.2 .06" numOctaves="2" seed="${seed}"/><feColorMatrix values="0 0 0 0 .42 0 0 0 0 .4 0 0 0 0 .35 0 0 0 2.4 -1.1"/></filter>`
const dn = (() => { const { nx, ny } = frame(diag); return ny > 0 ? [nx, ny] : [-nx, -ny] })()
const dAng = Math.atan2(diag.b[1] - diag.a[1], diag.b[0] - diag.a[0]) * 180 / Math.PI + 90
ICONS.add({
    slug: 'tally',
    name: 'Time served',
    note: 'A prisoner\'s tally gouged into the cell wall: the days you sentenced yourself to, counted the hard way.',
    style: 'Gouged plaster under one raking light from the upper left · institutional green paint, white plaster · one five-bar tally, centred',
    bg: `<defs>
<linearGradient id="tally-rake" x1="0" y1=".15" x2="1" y2=".85"><stop offset="0" stop-color="#5f9c78"/><stop offset=".5" stop-color="#3f7a57"/><stop offset="1" stop-color="#23503a"/></linearGradient>
<radialGradient id="tally-pool" cx=".18" cy=".22" r=".8"><stop offset="0" stop-color="#eef8de" stop-opacity=".2"/><stop offset="1" stop-color="#eef8de" stop-opacity="0"/></radialGradient>
<radialGradient id="tally-vig" cx=".5" cy=".5" r=".5"><stop offset=".55" stop-color="#0e2117" stop-opacity="0"/><stop offset="1" stop-color="#0e2117" stop-opacity=".32"/></radialGradient>
<filter id="tally-mottle" x="0" y="0" width="100%" height="100%"><feTurbulence type="fractalNoise" baseFrequency=".03 .045" numOctaves="3" seed="11"/><feColorMatrix values="0 0 0 0 .1 0 0 0 0 .22 0 0 0 0 .15 0 0 0 1.4 -.7"/></filter>
<filter id="tally-relief" x="0" y="0" width="100%" height="100%"><feTurbulence type="fractalNoise" baseFrequency=".5 .7" numOctaves="3" seed="9" result="n"/><feDiffuseLighting in="n" surfaceScale="1.1" lighting-color="#fff"><feDistantLight azimuth="215" elevation="28"/></feDiffuseLighting></filter>
</defs>
<rect width="108" height="108" fill="url(#tally-rake)"/>
<rect width="108" height="108" filter="url(#tally-mottle)" opacity=".22"/>
<rect width="108" height="108" filter="url(#tally-relief)" opacity=".08" style="mix-blend-mode:overlay"/>
<rect width="108" height="108" fill="url(#tally-pool)"/>
<rect width="108" height="108" fill="url(#tally-vig)"/>
${dings}
${grain('tally-grain', { dark: 0.09, light: 0.05, freq: 1.4 })}`,
    fg: `<defs>
${B(1, 0.3)}${B(2, 0.6)}${B(3, 1.0)}${B(4, 1.6)}
<clipPath id="tally-cc">${Q(CF)}</clipPath>
<clipPath id="tally-gc">${Q(G)}</clipPath>
<clipPath id="tally-vc">${Q(V)}</clipPath>
<clipPath id="tally-dc">${Q(D)}</clipPath>
${out('coat', C2, 0, 0, 0)}
${sub('pshadow', CF, 0.75, 0.4, 1)}
${out('pedgehi', CF, 0.45, 0.25, 0)}
${out('pedgelo', CF, -0.45, -0.25, 0)}
<mask id="tally-dm" maskUnits="userSpaceOnUse" x="0" y="0" width="108" height="108">${P(D, '#fff')}${P(V, '#000')}${P(bowties, '#fff')}</mask>
${facetDefs}
${out('lip', G, -0.45, -0.25, 0)}
${out('ao', G, 0.9, 0.5, 3)}
<linearGradient id="tally-plaster" x1="0" y1="0" x2="1" y2="1"><stop offset="0" stop-color="#e6e1d3"/><stop offset="1" stop-color="#cbc5b5"/></linearGradient>
<linearGradient id="tally-floor" x1="0" y1="0" x2="1" y2="1"><stop offset="0" stop-color="#d9d4c6"/><stop offset="1" stop-color="#bdb7a8"/></linearGradient>
<filter id="tally-pore" x="0" y="0" width="100%" height="100%"><feTurbulence type="fractalNoise" baseFrequency="1.3" numOctaves="3" seed="5"/><feColorMatrix values="0 0 0 0 .38 0 0 0 0 .36 0 0 0 0 .31 0 0 0 2.4 -1.25"/></filter>
${streaks('vs', 3)}${streaks('ds', 7)}
</defs>
${R('#b4cfae', '.95', 'coat')}
${R('#0f2219', '.28', 'pedgelo')}
${P(CF, "url(#tally-plaster)")}
<g clip-path="url(#tally-cc)">
<rect x="18" y="18" width="72" height="72" filter="url(#tally-pore)" opacity=".5"/>
${R('#24372c', '.5', 'pshadow')}
${R('#3a3a30', '.35', 'ao')}
</g>
${R('#e9f6dc', '.7', 'pedgehi')}
${facets.slice(0, 4).join('')}
<g clip-path="url(#tally-vc)"><rect x="18" y="18" width="72" height="72" filter="url(#tally-vs)" opacity=".7"/></g>
<g mask="url(#tally-dm)">
${facets[4]}
<g clip-path="url(#tally-dc)"><g transform="rotate(${f(dAng)} 54 54)"><rect x="-6" y="-6" width="120" height="120" filter="url(#tally-vs)" opacity=".7"/></g></g>
</g>
<g clip-path="url(#tally-gc)"><rect x="18" y="18" width="72" height="72" filter="url(#tally-pore)" opacity=".45"/></g>
${R('#ffffff', '.75', 'lip')}`,
    mono: all.map(s => `<path d="${smooth(outline(s, 1.1, 0.2, 14), true)}"/>`).join(''),
})
})()
