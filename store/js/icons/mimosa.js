;(() => {
const { f, seeded, grain } = ICONS.helpers
const INK = '#14305a', PAPER = '#f2e9d2'
const rnd = seeded(31)
const P = (a) => `${f(a[0])} ${f(a[1])}`
const q = (a, c, b, t) => [(1 - t) ** 2 * a[0] + 2 * (1 - t) * t * c[0] + t * t * b[0], (1 - t) ** 2 * a[1] + 2 * (1 - t) * t * c[1] + t * t * b[1]]
const dq = (a, c, b, t) => {
    const x = 2 * (1 - t) * (c[0] - a[0]) + 2 * t * (b[0] - c[0]), y = 2 * (1 - t) * (c[1] - a[1]) + 2 * t * (b[1] - c[1])
    const l = Math.hypot(x, y)
    return [x / l, y / l]
}
const at = (p, u, nv, x, y) => [p[0] + u[0] * x + nv[0] * y, p[1] + u[1] * x + nv[1] * y]
const mix = (a, b, k) => [a[0] + (b[0] - a[0]) * k, a[1] + (b[1] - a[1]) * k]

const J = [54, 66]
const B = [54, 85.5]
const pinnae = [
    { c: [41, 57], t: [28.5, 38], n: 11, w: 5.2, L: 7.6 },
    { c: [67, 57], t: [79.5, 38], n: 11, w: 5.2, L: 7.6 },
    { c: [53.4, 50], t: [54, 34], n: 10, w: 5.4, L: 7.6, open: true },
]

let ink = '', monoFill = '', monoCut = ''

const folded = (p, u, nv, L, w, lit) => {
    const A = at(p, u, nv, -0.4, 0.15)
    const Q = at(p, u, nv, L, w * 0.42)
    const co = at(p, u, nv, L * 0.3, w * 1.32)
    const ci = at(p, u, nv, L * 0.72, -0.25)
    const d = `M${P(A)}Q${P(co)} ${P(Q)}Q${P(ci)} ${P(A)}Z`
    let s = `<path d="${d}" fill="${INK}" stroke="${PAPER}" stroke-width=".26" stroke-linejoin="round"/>`
    const ks = lit ? [0.62, 0.84] : [0.35, 0.55, 0.75]
    for (const k of ks) {
        const c = mix(ci, co, k), e = mix(A, Q, 0.04)
        s += `<path d="M${P(mix(A, Q, 0.12))}Q${P(c)} ${P(mix(e, Q, 0.92))}" fill="none" stroke="${PAPER}" stroke-width="${lit ? 0.14 : 0.07}" opacity="${lit ? 0.75 : 0.45}"/>`
    }
    ink += s
    monoFill += d
    monoCut += `M${P(A)}Q${P(co)} ${P(Q)}`
}

const openLeaf = (p, dir, L, W, id) => {
    const perp = [-dir[1], dir[0]]
    const A = p, Q = [p[0] + dir[0] * L, p[1] + dir[1] * L]
    const c1 = [p[0] + dir[0] * L * 0.42 + perp[0] * W * 1.55, p[1] + dir[1] * L * 0.42 + perp[1] * W * 1.55]
    const c2 = [p[0] + dir[0] * L * 0.58 - perp[0] * W * 1.25, p[1] + dir[1] * L * 0.58 - perp[1] * W * 1.25]
    const d = `M${P(A)}Q${P(c1)} ${P(Q)}Q${P(c2)} ${P(A)}Z`
    const shadeSide = perp[1] > 0 ? 1 : -1
    let hatch = ''
    for (let k = 0; k < 22; k++) {
        const x = L * (0.06 + k * 0.043)
        const a = [p[0] + dir[0] * x, p[1] + dir[1] * x]
        const b = [a[0] + perp[0] * shadeSide * W * 1.6 + dir[0] * 1.4, a[1] + perp[1] * shadeSide * W * 1.6 + dir[1] * 1.4]
        hatch += `M${P(a)}L${P(b)}`
    }
    let cross = ''
    for (let k = 0; k < 9; k++) {
        const x = L * (0.2 + k * 0.08)
        const a = [p[0] + dir[0] * x + perp[0] * shadeSide * W * 1.5, p[1] + dir[1] * x + perp[1] * shadeSide * W * 1.5]
        const b = [a[0] - perp[0] * shadeSide * W * 1.2 + dir[0] * 2, a[1] - perp[1] * shadeSide * W * 1.2 + dir[1] * 2]
        cross += `M${P(a)}L${P(b)}`
    }
    let lite = ''
    for (let k = 0; k < 4; k++) {
        const x = L * (0.3 + k * 0.14)
        const a = [p[0] + dir[0] * x - perp[0] * shadeSide * 0.6, p[1] + dir[1] * x - perp[1] * shadeSide * 0.6]
        const b = [a[0] - perp[0] * shadeSide * W * 0.55 + dir[0] * 1.2, a[1] - perp[1] * shadeSide * W * 0.55 + dir[1] * 1.2]
        lite += `M${P(a)}L${P(b)}`
    }
    const vein = `M${P(A)}Q${P(mix(mix(A, Q, 0.5), [A[0] + perp[0] * W * 0.3, A[1] + perp[1] * W * 0.3], 0.3))} ${P(mix(A, Q, 0.94))}`
    ink += `<clipPath id="mimosa-${id}"><path d="${d}"/></clipPath>
<path d="${d}" fill="${PAPER}"/>
<g clip-path="url(#mimosa-${id})"><path d="${hatch}" stroke="${INK}" stroke-width=".42" fill="none"/><path d="${cross}" stroke="${INK}" stroke-width=".22" fill="none"/><path d="${lite}" stroke="${INK}" stroke-width=".22" fill="none"/></g>
<path d="${d}" fill="none" stroke="${INK}" stroke-width="1.3" stroke-linejoin="round"/>
<path d="${vein}" fill="none" stroke="${INK}" stroke-width=".7" stroke-linecap="round"/>`
    return { d, vein }
}

let monoOpen = '', monoOpenCut = ''
const drawPinna = (pn, idx) => {
    const { c, t: T, n } = pn
    const end = pn.open ? q(J, c, T, 1) : T
    ink += `<path d="M${P(J)}Q${P(c)} ${P(T)}" fill="none" stroke="${INK}" stroke-width="1.7" stroke-linecap="round"/>`
    const segs = []
    for (let i = 0; i < n; i++) segs.push(0.13 + (0.94 - 0.13) * (i / (n - 1)))
    for (let i = n - 1; i >= 0; i--) {
        const t = segs[i], p = q(J, c, T, t), u = dq(J, c, T, t)
        const k = i / (n - 1)
        const w = pn.w * (k < 0.55 ? 1 - 0.12 * k : 0.934 - 1.0 * (k - 0.55)), L = pn.L * (1 - 0.25 * k)
        for (const side of [1, -1]) {
            const nv = [-u[1] * side, u[0] * side]
            folded(p, u, nv, L, w, nv[0] < 0)
        }
    }
    const tp = q(J, c, T, 0.985), tu = dq(J, c, T, 0.985)
    const seamPts = []
    for (let i = 0; i <= 12; i++) seamPts.push(q(J, c, T, 0.2 + 0.74 * i / 12))
    ink += `<path d="M${seamPts.map(P).join('L')}" fill="none" stroke="${PAPER}" stroke-width=".3" opacity=".7"/>`
    if (pn.open) {
        for (const side of [1, -1]) {
            const ang = 1.24
            const nv = [-tu[1] * side, tu[0] * side]
            const dir = [tu[0] * Math.cos(ang) + nv[0] * Math.sin(ang), tu[1] * Math.cos(ang) + nv[1] * Math.sin(ang)]
            const r = openLeaf(at(tp, tu, nv, 0.4, 0), dir, 16.5, 4.4, `leaf${side > 0 ? 'r' : 'l'}`)
            monoOpen += r.d
            monoOpenCut += r.vein
        }
        ink += `<ellipse cx="${f(tp[0])}" cy="${f(tp[1])}" rx="1.3" ry="1.6" fill="${INK}"/>`
    } else {
        const nn = [-tu[1], tu[0]]
        const tipD = `M${P(at(tp, tu, nn, -1, -1.7))}Q${P(at(tp, tu, nn, 1.2, -1.5))} ${P(at(tp, tu, nn, 3.4, 0))}Q${P(at(tp, tu, nn, 1.2, 1.5))} ${P(at(tp, tu, nn, -1, 1.7))}Z`
        ink += `<path d="${tipD}" fill="${INK}" stroke="${PAPER}" stroke-width=".26"/><path d="M${P(at(tp, tu, nn, -0.6, 0))}L${P(at(tp, tu, nn, 2.6, 0))}" stroke="${PAPER}" stroke-width=".22"/>`
        monoFill += tipD
    }
}

const SC = [53, 76]
let stalk = '', stalkD = ''
{
    const N = 16, left = [], right = []
    const wAt = (t) => 2.5 - 0.8 * t
    for (let i = 0; i <= N; i++) {
        const t = i / N, p = q(B, SC, J, t), u = dq(B, SC, J, t), nv = [-u[1], u[0]]
        left.push(at(p, u, nv, 0, wAt(t))); right.push(at(p, u, nv, 0, -wAt(t)))
    }
    stalkD = `M${P(left[0])}` + left.slice(1).map((a) => `L${P(a)}`).join('') + right.slice().reverse().map((a) => `L${P(a)}`).join('') + 'Z'
    stalk += `<path d="${stalkD}" fill="${INK}"/>`
    for (const k of [0.25, 0.42, 0.58]) {
        const pts = []
        for (let i = 1; i < N; i++) {
            const t = i / N, p = q(B, SC, J, t), u = dq(B, SC, J, t), nv = [-u[1], u[0]]
            pts.push(at(p, u, nv, 0, -wAt(t) * (1 - k * 1.3)))
        }
        stalk += `<path d="M${pts.map(P).join('L')}" fill="none" stroke="${PAPER}" stroke-width="${f(0.32 - k * 0.3)}" opacity=".85"/>`
    }
    for (let i = 0; i < 14; i++) {
        const t = 0.06 + i * 0.065, p = q(B, SC, J, t), u = dq(B, SC, J, t), nv = [-u[1], u[0]]
        const a = at(p, u, nv, 0, -wAt(t) * 0.85), b = at(p, u, nv, 0.7, -wAt(t) * 0.25)
        stalk += `<path d="M${P(a)}L${P(b)}" stroke="${PAPER}" stroke-width=".13" opacity=".7"/>`
    }
    for (let i = 0; i < 5; i++) {
        const t = 0.12 + i * 0.17, p = q(B, SC, J, t), u = dq(B, SC, J, t), nv = [-u[1], u[0]]
        const side = i % 2 ? 1 : -1, w = wAt(t) - 0.1
        const a = at(p, u, nv, -0.45, side * w), b = at(p, u, nv, 0.45, side * w), tip = at(p, u, nv, 1, side * (w + 1.2))
        stalk += `<path d="M${P(a)}L${P(tip)}L${P(b)}Z" fill="${INK}"/>`
        stalkD += `M${P(a)}L${P(tip)}L${P(b)}Z`
    }
    stalk += `<path d="M${f(B[0] - 2.05)} ${f(B[1])}Q${f(B[0])} ${f(B[1] + 0.9)} ${f(B[0] + 2.05)} ${f(B[1])}" fill="none" stroke="${INK}" stroke-width=".5"/>`
}
const pulv = `M${J[0] - 2.5} ${J[1] + 0.6}a2.5 2.9 0 1 0 5 0a2.5 2.9 0 1 0 -5 0Z`
const pulvInk = `<path d="${pulv}" fill="${INK}"/><path d="M${J[0] - 1.5} ${J[1] - 1.2}a1.8 2.2 0 0 0 .1 3.6" fill="none" stroke="${PAPER}" stroke-width=".35"/><path d="M${J[0] - 0.8} ${J[1] - 1.7}a1.6 2.4 0 0 0 0 4.4" fill="none" stroke="${PAPER}" stroke-width=".2" opacity=".8"/>`

pinnae.forEach(drawPinna)

let stip = ''
for (let i = 0; i < 70; i++) {
    const ang = rnd() * Math.PI * 2, r = 3.4 + rnd() * 2.6
    const x = J[0] + Math.cos(ang) * r * 0.9, y = J[1] + 3 + Math.abs(Math.sin(ang)) * r * 0.5
    if (y < J[1] + 1.5) continue
    stip += `<circle cx="${f(x)}" cy="${f(y)}" r="${f(0.12 + rnd() * 0.1)}"/>`
}

const laid = Array.from({ length: 120 }, (_, i) => `M0 ${f(i * 0.9)}H108`).join('')
const chain = Array.from({ length: 7 }, (_, i) => `M${f(6 + i * 16.5)} 0V108`).join('')
ICONS.add({
    slug: 'mimosa', name: 'Touch-me-not',
    note: 'Mimosa pudica folds every leaflet shut at a touch and reopens on its own clock minutes later, with no negotiating.',
    style: 'Copperplate botanical engraving · Prussian-blue ink on ivory laid paper · three zipped pinnae, one open pair',
    bg: `<defs><radialGradient id="mimosa-tone" cx=".5" cy=".45" r=".75"><stop offset="0" stop-color="#f4ecd6"/><stop offset=".7" stop-color="#ece0c2"/><stop offset="1" stop-color="#ddcca6"/></radialGradient>
<filter id="mimosa-fibre" x="0" y="0" width="100%" height="100%"><feTurbulence type="fractalNoise" baseFrequency=".035 .6" numOctaves="3" seed="11"/><feColorMatrix values="0 0 0 0 .55 0 0 0 0 .45 0 0 0 0 .3 0 0 0 -1.6 .9"/></filter>
<filter id="mimosa-fox" x="0" y="0" width="100%" height="100%"><feTurbulence type="fractalNoise" baseFrequency=".05" numOctaves="2" seed="4"/><feColorMatrix values="0 0 0 0 .6 0 0 0 0 .42 0 0 0 0 .2 0 0 0 -3 1.35"/></filter></defs>
<rect width="108" height="108" fill="url(#mimosa-tone)"/>
<rect width="108" height="108" filter="url(#mimosa-fibre)" opacity=".18"/>
<rect width="108" height="108" filter="url(#mimosa-fox)" opacity=".12"/>
<path d="${laid}" stroke="#b9a984" stroke-width=".18" opacity=".1"/>
<path d="${chain}" stroke="#b09f78" stroke-width=".7" opacity=".13"/>
${grain('mimosa-grain', { dark: 0.08, light: 0.06, freq: 1.1 })}`,
    fg: `<g transform="translate(54 58) scale(1.06) translate(-54 -58)">${stalk}${ink}${pulvInk}</g>`,
    mono: `<defs><mask id="mimosa-cut" maskUnits="userSpaceOnUse" x="0" y="0" width="108" height="108">
<path d="${monoFill}${stalkD}${pulv}" fill="#fff"/>
${pinnae.map((pn) => `<path d="M${P(J)}Q${P(pn.c)} ${P(pn.t)}" fill="none" stroke="#fff" stroke-width="1.7" stroke-linecap="round"/>`).join('')}
<path d="${monoCut}" fill="none" stroke="#000" stroke-width=".5"/>
<path d="${monoOpen}" fill="#fff"/>
<path d="${monoOpen}" fill="#000" stroke="#fff" stroke-width="2.6" stroke-linejoin="round"/>
<path d="${monoOpenCut}" fill="none" stroke="#fff" stroke-width=".9" stroke-linecap="round"/>
</mask></defs><rect width="108" height="108" mask="url(#mimosa-cut)" transform="translate(54 58) scale(1.06) translate(-54 -58)"/>`,
})
})()
