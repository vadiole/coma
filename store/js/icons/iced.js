;(() => {
const { f, seeded, grain, poly, smooth } = ICONS.helpers
const CX = 53, CY = 50, R = 25
const S = R * Math.cos(Math.PI / 6)
const P = (x, y, z) => [CX + (x - y) * S / 2, CY + (x + y) * R / 4 - z * R / 2]
const T = P(-1, -1, 1), UR = P(1, -1, 1), LR = P(1, -1, -1), B = P(1, 1, -1), LL = P(-1, 1, -1), UL = P(-1, 1, 1), C = P(1, 1, 1), BK = P(-1, -1, -1)
const pt = p => `${f(p[0])} ${f(p[1])}`

const rounded = (pts, r) => {
    let d = ''
    const n = pts.length
    for (let i = 0; i < n; i++) {
        const p = pts[i], a = pts[(i + n - 1) % n], b = pts[(i + 1) % n]
        const la = Math.hypot(a[0] - p[0], a[1] - p[1]), lb = Math.hypot(b[0] - p[0], b[1] - p[1])
        const p1 = [p[0] + (a[0] - p[0]) / la * r, p[1] + (a[1] - p[1]) / la * r]
        const p2 = [p[0] + (b[0] - p[0]) / lb * r, p[1] + (b[1] - p[1]) / lb * r]
        d += `${i ? 'L' : 'M'}${pt(p1)}Q${pt(p)} ${pt(p2)}`
    }
    return d + 'Z'
}
const hex = rounded([T, UR, LR, B, LL, UL], 3.6)
const top = poly([T, UR, C, UL]), left = poly([UL, C, B, LL]), right = poly([C, UR, LR, B])

const hull = pts => {
    const p = pts.slice().sort((a, b) => a[0] - b[0] || a[1] - b[1])
    const cr = (o, a, b) => (a[0] - o[0]) * (b[1] - o[1]) - (a[1] - o[1]) * (b[0] - o[0])
    const lo = [], up = []
    for (const q of p) { while (lo.length > 1 && cr(lo[lo.length - 2], lo[lo.length - 1], q) <= 0) lo.pop(); lo.push(q) }
    for (const q of p.reverse()) { while (up.length > 1 && cr(up[up.length - 2], up[up.length - 1], q) <= 0) up.pop(); up.push(q) }
    return lo.slice(0, -1).concat(up.slice(0, -1))
}
const SH = [15, 6.5]
const base = [LL, B, LR, BK]
const shadowD = poly(hull(base.concat(base.map(([x, y]) => [x + SH[0], y + SH[1]]))))

const norm = v => { const l = Math.hypot(...v); return v.map(c => c / l) }
const cross = (a, b) => [a[1] * b[2] - a[2] * b[1], a[2] * b[0] - a[0] * b[2], a[0] * b[1] - a[1] * b[0]]
const n3 = norm([1, 1, 0.9])
const a0 = norm(cross([0, 0, 1], n3)), b0 = cross(n3, a0)
const th = -0.45
const e1 = a0.map((c, i) => c * Math.cos(th) + b0[i] * Math.sin(th))
const e2 = a0.map((c, i) => -c * Math.sin(th) + b0[i] * Math.cos(th))
const c3 = [0.03, 0.03, -0.05]
const scr = v => [(v[0] - v[1]) * S / 2, (v[0] + v[1]) * R / 4 - v[2] * R / 2]
const o = P(...c3), s1 = scr(e1), s2 = scr(e2)
const cardM = (dx = 0, dy = 0, k = 1) => `matrix(${f(-s1[0] * k)} ${f(-s1[1] * k)} ${f(-s2[0] * k)} ${f(-s2[1] * k)} ${f(o[0] + dx)} ${f(o[1] + dy)})`
const W = 0.88, H = 0.555, CR = 0.08
const cardRect = (w, h, r) => `M${-w + r} ${-h}H${w - r}Q${w} ${-h} ${w} ${-h + r}V${h - r}Q${w} ${h} ${w - r} ${h}H${-w + r}Q${-w} ${h} ${-w} ${h - r}V${-h + r}Q${-w} ${-h} ${-w + r} ${-h}Z`
const card = cardRect(W, H, CR)
const chipX = -W + 0.16, chipY = -0.04, chipW = 0.24, chipH = 0.18
const chip = cardRect(chipW / 2, chipH / 2, 0.03)
const thick = scr(n3.map(c => -c * 0.035))

const cardArt = (dx, dy, k, tint) => `<g transform="${cardM(dx, dy, k)}">
<path d="${card}" fill="#7fb3c2" transform="translate(${f(-0.012)} ${f(0.03)})"/>
<path d="${card}" fill="url(#iced-card)"/>
<path d="${card}" fill="url(#iced-sheen)"/>
<path d="M${-W + 0.02} ${-H + 0.25}V${-H + CR}Q${-W + 0.02} ${-H + 0.02} ${-W + CR} ${-H + 0.02}H${W - 0.25}" stroke="#a9cdd6" stroke-width=".018" fill="none" opacity=".55"/>
<g transform="translate(${chipX + chipW / 2} ${chipY})"><path d="${chip}" fill="url(#iced-chip)"/>
<path d="M${-chipW / 2} -.022H-.03V-.075M${chipW / 2} -.022H.03V-.075M${-chipW / 2} .028H-.03V.075M${chipW / 2} .028H.03V.075M-.03 -.022Q0 -.04 .03 -.022M-.03 .028Q0 .045 .03 .028" stroke="#4d5a5f" stroke-width=".011" fill="none"/></g>
${tint ? `<path d="${card}" fill="${tint}"/>` : ''}
</g>`

const rnd = seeded(31)
const bubbles = []
const inCube = p => Math.max(...p.map(Math.abs)) < 0.86
const onCard = p => { const d = p.map((c, i) => c - c3[i]); const u = d[0] * e1[0] + d[1] * e1[1] + d[2] * e1[2], v = d[0] * e2[0] + d[1] * e2[1] + d[2] * e2[2], w = d[0] * n3[0] + d[1] * n3[1] + d[2] * n3[2]; return Math.abs(u) < W + 0.08 && Math.abs(v) < H + 0.08 && w > -0.1 }
const stream = (x, y, z0, n) => { for (let i = 0; i < n; i++) bubbles.push([x + (rnd() - 0.5) * 0.06, y + (rnd() - 0.5) * 0.06, z0 + i * (0.09 + rnd() * 0.05), 0.012 + rnd() * 0.02]) }
stream(-0.55, 0.62, -0.2, 7)
stream(0.6, -0.5, -0.75, 6)
stream(0.35, 0.7, 0.35, 4)
for (let i = 0; i < 28; i++) bubbles.push([rnd() * 1.7 - 0.85, rnd() * 1.7 - 0.85, rnd() * 1.7 - 0.85, 0.01 + rnd() * 0.03])
bubbles.push([0.62, 0.55, 0.55, 0.06], [-0.4, -0.3, 0.72, 0.045], [0.7, -0.62, 0.1, 0.05], [0.5, 0.78, -0.6, 0.055])
const bubbleArt = bubbles.filter(b => inCube(b.slice(0, 3)) && !onCard(b.slice(0, 3))).map(([x, y, z, r]) => {
    const [px, py] = P(x, y, z), rr = r * R * 0.9
    return `<circle cx="${f(px)}" cy="${f(py)}" r="${f(rr)}" fill="#dff8ff" fill-opacity=".14" stroke="#effdff" stroke-width="${f(Math.max(0.12, rr * 0.22))}" stroke-opacity=".75"/>${rr > 0.55 ? `<circle cx="${f(px - rr * 0.35)}" cy="${f(py - rr * 0.38)}" r="${f(rr * 0.3)}" fill="#fff"/>` : ''}`
}).join('')

const cr = seeded(5)
const cells = []
for (let gy = -6; gy <= 6; gy++) for (let gx = -8; gx <= 8; gx++) {
    const sp = 1.9, cx0 = gx * sp + (gy % 2 ? sp / 2 : 0) + (cr() - 0.5) * 1.2, cy0 = gy * sp * 0.87 + (cr() - 0.5) * 1.2
    const pts = []
    for (let k = 0; k < 7; k++) { const a = k / 7 * Math.PI * 2 + cr() * 0.3, rr = sp * (0.44 + cr() * 0.1); pts.push([cx0 + Math.cos(a) * rr, cy0 + Math.sin(a) * rr]) }
    cells.push(`<path d="${smooth(pts, true)}"/>`)
}
const KC = [B[0] + 10, B[1] - 3.2]

const dropX = LL[0] - 0.2, dropY = LL[1] - 3.4
const dropD = `M${f(dropX)} ${f(dropY - 2.6)}C${f(dropX + 0.5)} ${f(dropY - 1.2)} ${f(dropX + 1.5)} ${f(dropY - 0.4)} ${f(dropX + 1.5)} ${f(dropY + 0.7)}A1.5 1.5 0 1 1 ${f(dropX - 1.5)} ${f(dropY + 0.7)}C${f(dropX - 1.5)} ${f(dropY - 0.4)} ${f(dropX - 0.5)} ${f(dropY - 1.2)} ${f(dropX)} ${f(dropY - 2.6)}Z`
const poolPts = [[LL[0] + 4, LL[1] - 2.2], [LL[0] - 2, LL[1] - 2.6], [LL[0] - 6.5, LL[1] - 1.2], [LL[0] - 7.5, LL[1] + 1.2], [LL[0] - 4, LL[1] + 3.2], [LL[0] + 2, LL[1] + 4.6], [LL[0] + 8, LL[1] + 6.4], [LL[0] + 13, LL[1] + 7.2], [LL[0] + 14, LL[1] + 5]]
const poolD = smooth(poolPts, true)
const RP = [LL[0] - 0.6, LL[1] + 2.2]

const edgesD = `${hex}M${pt(UL)}L${pt(C)}L${pt(UR)}M${pt(C)}L${pt(B)}`

const mono = `<defs>
<mask id="iced-mmask" maskUnits="userSpaceOnUse" x="0" y="0" width="108" height="108">
<path d="${hex}" fill="#fff"/>
<path d="M${pt([UL[0] + 3, UL[1] + 1.5])}L${pt(C)}L${pt([UR[0] - 3, UR[1] + 1.5])}M${pt(C)}L${pt([B[0], B[1] - 3])}" stroke="#000" stroke-width="1.2" fill="none" stroke-linecap="round"/>
<g transform="${cardM()}"><path d="${cardRect(W + 0.02, H + 0.02, CR + 0.02)}" fill="#000"/><g transform="translate(${chipX + chipW / 2} ${chipY})"><path d="${cardRect(chipW / 2, chipH / 2, 0.03)}" fill="#fff"/></g></g>
</mask></defs>
<rect width="108" height="108" mask="url(#iced-mmask)"/>
<path d="${dropD}"/>`

ICONS.add({
    slug: 'iced',
    name: 'Iced',
    note: 'The real self-control hack: freeze the credit card in a block of ice, and spending means waiting out the thaw.',
    style: 'translucent 3D render with refraction and caustics · glacier cyan, frost white, dark iron on deep navy · one isometric ice cube holding a tilted card',
    bg: `<defs>
<radialGradient id="iced-sky" cx=".34" cy=".26" r=".9"><stop offset="0" stop-color="#173a63"/><stop offset=".5" stop-color="#0b1d3b"/><stop offset="1" stop-color="#040b1c"/></radialGradient>
<radialGradient id="iced-floorglow" cx=".5" cy=".5" r=".5"><stop offset="0" stop-color="#2a6a8e" stop-opacity=".55"/><stop offset=".6" stop-color="#1a4468" stop-opacity=".2"/><stop offset="1" stop-color="#1a4468" stop-opacity="0"/></radialGradient>
<radialGradient id="iced-key" cx=".5" cy=".5" r=".5"><stop offset="0" stop-color="#6fd6f0" stop-opacity=".22"/><stop offset="1" stop-color="#6fd6f0" stop-opacity="0"/></radialGradient>
</defs>
<rect width="108" height="108" fill="url(#iced-sky)"/>
<ellipse cx="${f(CX + 6)}" cy="${f(B[1] + 1)}" rx="40" ry="13" fill="url(#iced-floorglow)"/>
<ellipse cx="${f(CX - 10)}" cy="${f(CY - 20)}" rx="34" ry="26" fill="url(#iced-key)"/>
${grain('iced-grain', { freq: 1.1, dark: 0.12, light: 0.04, seed: 4 })}`,
    fg: `<defs>
<linearGradient id="iced-card" x1="0" y1="0" x2="1" y2="1"><stop offset="0" stop-color="#34404a"/><stop offset=".45" stop-color="#151b22"/><stop offset="1" stop-color="#05080c"/></linearGradient>
<linearGradient id="iced-sheen" x1="0" y1="0" x2="1" y2=".6"><stop offset=".2" stop-color="#fff" stop-opacity="0"/><stop offset=".38" stop-color="#d8f4fb" stop-opacity=".22"/><stop offset=".46" stop-color="#fff" stop-opacity="0"/></linearGradient>
<linearGradient id="iced-chip" x1="0" y1="0" x2="1" y2="1"><stop offset="0" stop-color="#d9e6ea"/><stop offset=".5" stop-color="#93a6ad"/><stop offset="1" stop-color="#5d6f76"/></linearGradient>
<linearGradient id="iced-top" x1="0" y1="0" x2="1" y2="1"><stop offset="0" stop-color="#f6feff"/><stop offset=".55" stop-color="#cdf1f8"/><stop offset="1" stop-color="#9fe0ee"/></linearGradient>
<linearGradient id="iced-left" x1="0" y1="0" x2=".3" y2="1"><stop offset="0" stop-color="#b9eefa"/><stop offset=".55" stop-color="#5ec8e0"/><stop offset="1" stop-color="#2ea6c4"/></linearGradient>
<linearGradient id="iced-right" x1="0" y1="0" x2="1" y2="1"><stop offset="0" stop-color="#1d7fa3"/><stop offset=".6" stop-color="#0f557a"/><stop offset="1" stop-color="#093a5a"/></linearGradient>
<linearGradient id="iced-core" x1="0" y1="0" x2="0" y2="1"><stop offset="0" stop-color="#c6f2fa"/><stop offset=".6" stop-color="#5ec3db"/><stop offset="1" stop-color="#2fa0bf"/></linearGradient>
<linearGradient id="iced-baseglow" x1="0" y1="0" x2="0" y2="1"><stop offset="0" stop-color="#bff7ff" stop-opacity="0"/><stop offset="1" stop-color="#d4fbff" stop-opacity=".75"/></linearGradient>
<radialGradient id="iced-cfall" cx=".5" cy=".5" r=".5"><stop offset="0" stop-color="#fff"/><stop offset=".45" stop-color="#fff" stop-opacity=".6"/><stop offset="1" stop-color="#fff" stop-opacity="0"/></radialGradient>
<radialGradient id="iced-cast" cx=".5" cy=".5" r=".5"><stop offset="0" stop-color="#4fd2ee" stop-opacity=".7"/><stop offset=".55" stop-color="#2aa6cc" stop-opacity=".3"/><stop offset="1" stop-color="#2aa6cc" stop-opacity="0"/></radialGradient>
<linearGradient id="iced-pool" x1="0" y1="0" x2="0" y2="1"><stop offset="0" stop-color="#0d3352"/><stop offset="1" stop-color="#14496a"/></linearGradient>
<linearGradient id="iced-drop" x1="0" y1="0" x2="1" y2="1"><stop offset="0" stop-color="#e6fdff"/><stop offset=".6" stop-color="#58c6df"/><stop offset="1" stop-color="#1b7c9e"/></linearGradient>
<clipPath id="iced-hex"><path d="${hex}"/></clipPath>
<clipPath id="iced-ct"><path d="${top}"/></clipPath>
<clipPath id="iced-cl"><path d="${left}"/></clipPath>
<clipPath id="iced-cr"><path d="${right}"/></clipPath>
<clipPath id="iced-pc"><path d="${poolD}"/></clipPath>
<filter id="iced-b0" x="-20%" y="-20%" width="140%" height="140%"><feGaussianBlur stdDeviation=".22"/></filter>
<filter id="iced-b1" x="-50%" y="-50%" width="200%" height="200%"><feGaussianBlur stdDeviation=".6"/></filter>
<filter id="iced-b2" x="-50%" y="-50%" width="200%" height="200%"><feGaussianBlur stdDeviation="1.4"/></filter>
<filter id="iced-b3" x="-50%" y="-50%" width="200%" height="200%"><feGaussianBlur stdDeviation="2.4"/></filter>
<filter id="iced-frost" x="0" y="0" width="100%" height="100%"><feTurbulence type="fractalNoise" baseFrequency="1.7" numOctaves="3" seed="12"/><feColorMatrix values="0 0 0 0 1 0 0 0 0 1 0 0 0 0 1 0 0 0 2.2 -.75"/><feGaussianBlur stdDeviation=".18"/></filter>
<mask id="iced-edge" maskUnits="userSpaceOnUse" x="0" y="0" width="108" height="108"><path d="${hex}" fill="none" stroke="#fff" stroke-width="3.4" filter="url(#iced-b1)"/><path d="M${pt(UL)}L${pt(C)}L${pt(UR)}M${pt(C)}L${pt(B)}" fill="none" stroke="#777" stroke-width="1.8" filter="url(#iced-b1)"/></mask>
<mask id="iced-caus" maskUnits="userSpaceOnUse" x="0" y="0" width="108" height="108">
<ellipse cx="${f(KC[0])}" cy="${f(KC[1])}" rx="11" ry="4.6" fill="url(#iced-cfall)" transform="rotate(14 ${f(KC[0])} ${f(KC[1])})"/>
<g transform="translate(${f(KC[0])} ${f(KC[1])}) scale(1 .5) rotate(18)" fill="#000" fill-opacity=".85" filter="url(#iced-b0)">${cells.join('')}</g>
</mask>
</defs>
<path d="${shadowD}" fill="#01050f" opacity=".75" filter="url(#iced-b2)"/>
<g><ellipse cx="${f(KC[0] + 1)}" cy="${f(KC[1] + 0.5)}" rx="16" ry="7" fill="url(#iced-cast)" transform="rotate(14 ${f(KC[0])} ${f(KC[1])})" filter="url(#iced-b2)"/></g>
<rect x="20" y="55" width="80" height="45" fill="#d8fbff" mask="url(#iced-caus)"/>
<path d="${poolD}" fill="url(#iced-pool)" opacity=".75" filter="url(#iced-b0)"/>
<g clip-path="url(#iced-pc)">
<path d="${left}" transform="translate(0 ${f(LL[1] * 2)}) scale(1 -1)" fill="#7fd6ea" opacity=".35" filter="url(#iced-b1)"/>
<ellipse cx="${f(RP[0])}" cy="${f(RP[1])}" rx="1.5" ry=".5" fill="none" stroke="#dffaff" stroke-width=".22" opacity=".5"/>
<ellipse cx="${f(RP[0])}" cy="${f(RP[1])}" rx="3.4" ry="1.15" fill="none" stroke="#dffaff" stroke-width=".18" opacity=".2"/>

</g>
<path d="${smooth(poolPts.slice(3, 7))}" stroke="#bdf3ff" stroke-width=".45" fill="none" opacity=".3" filter="url(#iced-b0)"/>
<g clip-path="url(#iced-hex)">
<path d="${hex}" fill="url(#iced-core)"/>
<g clip-path="url(#iced-ct)">${cardArt(0.2, -1.8, 0.95)}</g>
<g clip-path="url(#iced-cl)">${cardArt(-1.3, -0.2, 1)}</g>
<g clip-path="url(#iced-cr)" filter="url(#iced-b0)">${cardArt(1.5, 1.1, 1.03)}</g>
<path d="${top}" fill="url(#iced-top)" opacity=".82"/>
<path d="${left}" fill="url(#iced-left)" opacity=".14"/>
<path d="${right}" fill="url(#iced-right)" opacity=".36"/>
<path d="${left}" fill="url(#iced-baseglow)" opacity=".55"/>
<path d="${right}" fill="url(#iced-baseglow)" opacity=".2"/>
<g clip-path="url(#iced-ct)"><path d="${top}" fill="none" stroke="#fff" stroke-width="5" opacity=".5" filter="url(#iced-b2)"/></g>
<g clip-path="url(#iced-cl)"><path d="${left}" fill="none" stroke="#e8fcff" stroke-width="4" opacity=".4" filter="url(#iced-b2)"/></g>
<g clip-path="url(#iced-cr)"><path d="${right}" fill="none" stroke="#8fdcef" stroke-width="2.6" opacity=".28" filter="url(#iced-b2)"/></g>
${bubbleArt}
<path d="${hex}" filter="url(#iced-frost)" mask="url(#iced-edge)"/>
<path d="M${pt(UL)}L${pt(C)}L${pt(UR)}M${pt(C)}L${pt(B)}" stroke="#fff" stroke-width="1.6" fill="none" opacity=".35" filter="url(#iced-b1)"/>
<path d="M${pt([UL[0] + 3, UL[1] + 0.9])}L${pt([C[0] - 1.5, C[1] - 0.2])}" stroke="#fff" stroke-width=".7" stroke-linecap="round" opacity=".7" filter="url(#iced-b0)"/>
<path d="M${pt([UL[0] + 2, UL[1] - 0.4])}L${pt([T[0] - 2.5, T[1] + 1.6])}" stroke="#fff" stroke-width="1.1" stroke-linecap="round" opacity=".85" filter="url(#iced-b0)"/>
<path d="M${pt([UL[0] + 0.9, UL[1] + 3])}L${pt([LL[0] + 0.9, LL[1] - 4])}" stroke="#fff" stroke-width=".9" stroke-linecap="round" opacity=".55" filter="url(#iced-b1)"/>
<path d="M${pt([LL[0] + 3, LL[1] + 0.8])}L${pt([B[0] - 1, B[1] - 0.6])}L${pt([LR[0] - 3, LR[1] + 0.8])}" stroke="#e4fdff" stroke-width="1.2" stroke-linecap="round" fill="none" opacity=".6" filter="url(#iced-b1)"/>
<path d="M${pt([UL[0] + 0.7, UL[1] + 6])}C${pt([UL[0] + 0.2, UL[1] + 12])} ${pt([LL[0] + 0.7, LL[1] - 10])} ${pt([LL[0] + 0.4, LL[1] - 5])}" stroke="#e4fdff" stroke-width=".8" fill="none" stroke-linecap="round" opacity=".75"/>
</g>
<path d="${dropD}" fill="url(#iced-drop)"/>
<path d="M${pt([T[0] - 7, T[1] + 6.2])}l.5 -2.2l.5 2.2l2.2 .5l-2.2 .5l-.5 2.2l-.5 -2.2l-2.2 -.5Z" fill="#fff" filter="url(#iced-b0)"/>
<circle cx="${f(T[0] - 6.5)}" cy="${f(T[1] + 6.7)}" r="1.4" fill="#fff" opacity=".35" filter="url(#iced-b1)"/>
<ellipse cx="${f(dropX - 0.5)}" cy="${f(dropY + 0.1)}" rx=".45" ry=".7" fill="#fff"/>
<path d="M${f(RP[0])} ${f(RP[1] - 4.4)}c.25 .6 .75 .95 .75 1.5a.75 .75 0 1 1 -1.5 0c0 -.55 .5 -.9 .75 -1.5Z" fill="url(#iced-drop)" opacity=".95"/>`,
    mono,
})
})()
