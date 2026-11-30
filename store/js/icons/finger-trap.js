;(() => {
const { f } = ICONS.helpers
const A = -40, L = 23, R0 = 13.2, RW = 6.8, K = 0.33
const H = Math.PI / 6, AE = 3.4
const r = u => { const s = Math.min(1, Math.abs(u) / L); return RW + (R0 - RW) * (0.7 * (1 - Math.cos(Math.PI * s)) / 2 + 0.3 * s * s) }
const S2 = AE * AE + (R0 * H) ** 2
const a = u => Math.sqrt(S2 - (r(u) * H) ** 2)
const TAB = (() => {
    const t = [[0, 0]]
    let n = 0
    for (let u = 0.05; u <= L + 12; u += 0.05) { n += 0.05 / a(u - 0.025); t.push([u, n]) }
    return t
})()
const U = n => {
    const s = Math.sign(n), m = Math.abs(n)
    let lo = 0, hi = TAB.length - 1
    while (hi - lo > 1) { const mid = (lo + hi) >> 1; if (TAB[mid][1] < m) lo = mid; else hi = mid }
    const [u0, n0] = TAB[lo], [u1, n1] = TAB[hi]
    return s * (u0 + (u1 - u0) * (m - n0) / ((n1 - n0) || 1))
}
const NMAX = TAB[TAB.length - 1][1] - 1
const clampT = t => Math.max(-Math.PI / 2, Math.min(Math.PI / 2, t))
const P = (n, m) => { const u = U(n); return [u, r(u) * Math.sin(clampT(m * H))] }
const d = pts => 'M' + pts.map(p => `${f(p[0])} ${f(p[1])}`).join('L') + 'Z'
const edge = (p, q, k = 6) => {
    const out = []
    for (let i = 0; i < k; i++) { const s = i / k; out.push(P(p[0] + (q[0] - p[0]) * s, p[1] + (q[1] - p[1]) * s)) }
    return out
}
const quad = vs => d(vs.flatMap((v, i) => edge(v, vs[(i + 1) % vs.length])))

const C = {
    ground: '#8e8c93', cast: '#77757d', ink: '#1b1720', hole: '#120e16',
    acid: ['#e4ff5c', '#c4ee14', '#8fb300'],
    mag: ['#ff6cb6', '#f01d8a', '#b5085f', '#7a0441'],
    lime: ['#f8ffd2', '#e2f590', '#b4cc4c', '#7c9020'],
}
const BANDS = [[-1.1, -0.5], [-0.5, 0.3], [0.3, 0.74], [0.74, 1.1]]
const bandPath = ([t0, t1]) => {
    const top = [], bot = []
    for (let k = 0; k <= 60; k++) {
        const u = -L - 6 + (2 * L + 12) * k / 60
        top.push([u, r(u) * t0]); bot.push([u, r(u) * t1])
    }
    return d(top.concat(bot.reverse()))
}
const body = (() => {
    const top = [], bot = []
    for (let k = 0; k <= 60; k++) { const u = -L + 2 * L * k / 60; top.push([u, -r(u)]); bot.push([u, r(u)]) }
    return d(top.concat(bot.reverse()))
})()

const cells = []
const NI = Math.ceil(U(L + 1) > 0 ? TAB.find(e => e[0] >= L + 2)[1] : 8) + 2
for (let n = -NI; n <= NI; n++) {
    for (let m = -4; m <= 4; m++) {
        if ((n + m) % 2) continue
        if (Math.abs(n) > NMAX) continue
        const lime = Math.abs(n) % 2 === 1
        const vs = [[n - 1, m], [n, m - 1], [n + 1, m], [n, m + 1]]
        const k = 0.3
        const tuck = lime
            ? [[[n - 1, m], [n, m - 1], [n - 1 + k, m - k], [n - 1 + k, m]], [[n + 1, m], [n, m + 1], [n + 1 - k, m + k], [n + 1 - k, m]]]
            : [[[n - 1, m], [n, m + 1], [n - 1 + k, m + k], [n - 1 + k, m]], [[n + 1, m], [n, m - 1], [n + 1 - k, m - k], [n + 1 - k, m]]]
        const fib = [-0.27, 0.27].map(o => lime
            ? [P(n - 0.5 + o, m - 0.5 - o), P(n + o, m - o), P(n + 0.5 + o, m + 0.5 - o)]
            : [P(n - 0.5 + o, m + 0.5 + o), P(n + o, m + o), P(n + 0.5 + o, m - 0.5 + o)])
            .map(q => 'M' + q.map(p => `${f(p[0])} ${f(p[1])}`).join('L')).join('')
        cells.push({ lime, full: quad(vs), tuck: tuck.map(quad).join(''), fib })
    }
}
const lattice = band => cells.map(c => {
    const p = c.lime ? C.lime : C.mag
    return `<path d="${c.full}" fill="${p[band]}"/><path d="${c.tuck}" fill="${p[Math.min(3, band + 1)]}"/><path d="${c.fib}" fill="none" stroke="${p[Math.min(3, band + 1)]}" stroke-width=".42" stroke-linecap="round"/>`
}).join('')
const lines = (() => {
    let s = ''
    for (let c = -NI - 6; c <= NI + 6; c++) {
        if (c % 2 === 0) continue
        for (const sg of [1, -1]) {
            const pts = []
            for (let k = 0; k <= 30; k++) {
                const m = -3.2 + 6.4 * k / 30
                const n = c + sg * m
                if (Math.abs(n) > NMAX) continue
                pts.push(P(n, m))
            }
            if (pts.length > 1) s += 'M' + pts.map(p => `${f(p[0])} ${f(p[1])}`).join('L')
        }
    }
    return s
})()

const end = side => {
    const cx = side * L, ro = R0 + 0.6, rx = K * ro
    const ri = ro - 2.4, rxi = K * ri
    const sw = side > 0 ? 1 : 0
    const wall = `M${f(cx)} ${f(-ri)}A${f(rxi)} ${f(ri)} 0 0 ${sw} ${f(cx)} ${f(ri)}A${f(rxi * 0.25)} ${f(ri)} 0 0 ${1 - sw} ${f(cx)} ${f(-ri)}Z`
    const deep = `M${f(cx)} ${f(-ri * 0.62)}A${f(rxi * 0.62)} ${f(ri * 0.62)} 0 0 ${sw} ${f(cx)} ${f(ri * 0.62)}A${f(rxi * 0.12)} ${f(ri * 0.62)} 0 0 ${1 - sw} ${f(cx)} ${f(-ri * 0.62)}Z`
    return `<ellipse cx="${f(cx)}" cy="0" rx="${f(rx + 0.6)}" ry="${f(ro + 0.6)}" fill="${C.ink}"/>
<ellipse cx="${f(cx)}" cy="0" rx="${f(rx)}" ry="${f(ro)}" fill="${C.acid[1]}"/>
<path d="M${f(cx - rx)} 0A${f(rx)} ${f(ro)} 0 0 1 ${f(cx + rx)} 0Z" fill="${C.acid[0]}"/>
<path d="M${f(cx - rx)} 0A${f(rx)} ${f(ro)} 0 0 0 ${f(cx + rx)} 0Z" fill="${C.acid[2]}"/>
<ellipse cx="${f(cx)}" cy="0" rx="${f(rxi + 0.5)}" ry="${f(ri + 0.5)}" fill="${C.ink}"/>
<ellipse cx="${f(cx)}" cy="0" rx="${f(rxi)}" ry="${f(ri)}" fill="${C.hole}"/>
<path d="${wall}" fill="${C.mag[3]}"/><path d="${deep}" fill="#4a0428"/>`
}
const T = `translate(54 54) rotate(${A})`
const shape = fill => `<path d="${body}" fill="${fill}"/><ellipse cx="${-L}" cy="0" rx="${f(K * (R0 + 1.2))}" ry="${f(R0 + 1.2)}" fill="${fill}"/><ellipse cx="${L}" cy="0" rx="${f(K * (R0 + 1.2))}" ry="${f(R0 + 1.2)}" fill="${fill}"/>`

const fg = `<defs><clipPath id="finger-trap-body"><path d="${body}"/></clipPath>${BANDS.map((b, i) => `<clipPath id="finger-trap-b${i}"><path d="${bandPath(b)}"/></clipPath>`).join('')}</defs>
<g transform="translate(2.2 3.2)"><g transform="${T}">${shape(C.cast)}</g></g>
<g transform="${T}">
<path d="${body}" fill="${C.ink}"/>
<g clip-path="url(#finger-trap-body)">${BANDS.map((b, i) => `<g clip-path="url(#finger-trap-b${i})">${lattice(i)}</g>`).join('')}
<path d="${lines}" fill="none" stroke="${C.ink}" stroke-width=".8" stroke-linejoin="round"/></g>
<path d="${body}" fill="none" stroke="${C.ink}" stroke-width="1.3" stroke-linejoin="round"/>
${end(-1)}${end(1)}
</g>`

const monoCut = cells.filter(c => !c.lime).map(c => `<path d="${c.full}"/>`).join('')
const mono = `<defs><clipPath id="finger-trap-mc"><path d="${body}"/></clipPath><mask id="finger-trap-m" maskUnits="userSpaceOnUse" x="0" y="0" width="108" height="108"><rect width="108" height="108" fill="#000"/><g transform="${T}"><path d="${body}" fill="#fff"/><g clip-path="url(#finger-trap-mc)" fill="#000" stroke="#fff" stroke-width="1.25" stroke-linejoin="round">${monoCut}</g><path d="${body}" fill="none" stroke="#fff" stroke-width="2.2"/>${[-1, 1].map(s => `<ellipse cx="${f(s * L)}" cy="0" rx="${f(K * (R0 + 1.2))}" ry="${f(R0 + 1.2)}" fill="#fff"/><ellipse cx="${f(s * L)}" cy="0" rx="${f(K * (R0 - 1.8))}" ry="${f(R0 - 1.8)}" fill="#000"/>`).join('')}</g></mask></defs><rect width="108" height="108" mask="url(#finger-trap-m)"/>`

ICONS.add({
    slug: 'finger-trap', name: 'Finger trap',
    note: 'A finger trap grips harder the more you pull and lets go only when you stop fighting it, like the lock.',
    style: 'Op-art flat vector · hot magenta and acid lime on flat mid grey · one woven tube pulled tight on the diagonal',
    bg: `<rect width="108" height="108" fill="${C.ground}"/>`,
    fg,
    mono,
})
})()
