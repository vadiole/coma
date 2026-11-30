;(() => {
const { f } = ICONS.helpers
const CX = 52.6, CY = 55.4, R = 15.4
const pt = (a, r) => [CX + Math.cos(a * Math.PI / 180) * r, CY + Math.sin(a * Math.PI / 180) * r]
const clock = h => h * 30 - 90
const streamers = [[10.1, 27, 17, -5], [4.1, 25, 16, -5], [0.7, 17, 13, 4], [7.1, 16, 13, 4], [8.4, 11, 11, -2], [2.6, 10, 10, 2]]
const ray = ([h, len, w, bend], k = 1, wk = 1) => {
    const a = clock(h), L = len * k, W = w * wk, r0 = R - 1.5
    const [x0, y0] = pt(a - W, r0), [x1, y1] = pt(a + W, r0)
    const [p0x, p0y] = pt(a - W * 0.42, R + L * 0.22), [p1x, p1y] = pt(a + W * 0.42, R + L * 0.22)
    const [q0x, q0y] = pt(a + bend * 0.7 - W * 0.1, R + L * 0.7), [q1x, q1y] = pt(a + bend * 0.7 + W * 0.1, R + L * 0.7)
    const [tx, ty] = pt(a + bend, R + L)
    return `M${f(x0)} ${f(y0)}C${f(p0x)} ${f(p0y)} ${f(q0x)} ${f(q0y)} ${f(tx)} ${f(ty)}C${f(q1x)} ${f(q1y)} ${f(p1x)} ${f(p1y)} ${f(x1)} ${f(y1)}Z`
}
const axis = ([h, len, , bend], k = 1) => [pt(clock(h), R - 1), pt(clock(h) + bend, R + len * k)]
const rayGrad = (id, s, k, stops) => {
    const [[x0, y0], [x1, y1]] = axis(s, k)
    return `<linearGradient id="${id}" x1="${f(x0)}" y1="${f(y0)}" x2="${f(x1)}" y2="${f(y1)}" gradientUnits="userSpaceOnUse">${stops.map(([o, c, op]) => `<stop offset="${o}" stop-color="${c}" stop-opacity="${op}"/>`).join('')}</linearGradient>`
}
const soft = [[0, '#f4f6f9', 1], [0.35, '#e1e6ec', 0.75], [0.7, '#bcc4ce', 0.32], [1, '#9aa3ae', 0]]
const hot = [[0, '#ffffff', 1], [0.4, '#f5f7fa', 0.85], [0.8, '#dde3ea', 0.3], [1, '#dde3ea', 0]]
const layer = (tag, k, wk, stops, filter, opacity) => streamers.map((s, i) => `<path d="${ray(s, k, wk)}" fill="url(#totality-${tag}${i})" filter="url(#totality-${filter})" opacity="${opacity}"/>`).join('')
const grads = (tag, k, stops) => streamers.map((s, i) => rayGrad(`totality-${tag}${i}`, s, k, stops)).join('')
const blur = (id, d) => `<filter id="totality-${id}" x="-60%" y="-60%" width="220%" height="220%"><feGaussianBlur stdDeviation="${d}"/></filter>`
const [bx, by] = pt(clock(2), R + 0.1)
const monoRays = [0, 1, 2, 3].map(i => ray(streamers[i], i < 2 ? 0.74 : 0.74, 2.1)).join('')
ICONS.add({
    slug: 'totality', name: 'Totality', note: 'A total eclipse blacks out the sun for a span known to the second, and nobody can stop or shorten it.',
    style: 'Long-exposure astrophotography · pure black, pearl silver, charcoal slate · off-centre disc in a wide corona',
    bg: `<defs><radialGradient id="totality-sky" cx="54" cy="54" r="56" gradientUnits="userSpaceOnUse"><stop offset="0" stop-color="#040506"/><stop offset=".3" stop-color="#0a0c0f"/><stop offset=".48" stop-color="#1c2025"/><stop offset=".64" stop-color="#343b43"/><stop offset=".8" stop-color="#3d444d"/><stop offset="1" stop-color="#4a525c"/></radialGradient></defs>
<rect width="108" height="108" fill="url(#totality-sky)"/>`,
    fg: `<defs>
${grads('o', 1.15, soft)}${grads('m', 1, soft)}${grads('c', 0.8, hot)}
<radialGradient id="totality-wide" cx="${CX}" cy="${CY}" r="40" gradientUnits="userSpaceOnUse"><stop offset=".38" stop-color="#c3cad3" stop-opacity=".26"/><stop offset=".6" stop-color="#8b94a0" stop-opacity=".1"/><stop offset="1" stop-color="#5b636e" stop-opacity="0"/></radialGradient>
<radialGradient id="totality-halo" cx="${CX}" cy="${CY}" r="${R + 11}" gradientUnits="userSpaceOnUse"><stop offset="${f(R / (R + 11))}" stop-color="#fff"/><stop offset="${f((R + 1.6) / (R + 11))}" stop-color="#f2f5f8" stop-opacity=".8"/><stop offset="${f((R + 4) / (R + 11))}" stop-color="#dbe1e8" stop-opacity=".36"/><stop offset="${f((R + 7) / (R + 11))}" stop-color="#b6bec8" stop-opacity=".12"/><stop offset="1" stop-color="#9aa3ae" stop-opacity="0"/></radialGradient>
<radialGradient id="totality-bloom" cx="${f(bx)}" cy="${f(by)}" r="9" gradientUnits="userSpaceOnUse"><stop offset="0" stop-color="#fff"/><stop offset=".18" stop-color="#fff" stop-opacity=".75"/><stop offset=".45" stop-color="#eef2f6" stop-opacity=".25"/><stop offset=".75" stop-color="#dfe5ec" stop-opacity=".07"/><stop offset="1" stop-color="#dfe5ec" stop-opacity="0"/></radialGradient>
${blur('b3', 3)}${blur('b14', 1.4)}${blur('b07', 0.7)}${blur('b04', 0.4)}
</defs>
<circle cx="${CX}" cy="${CY}" r="40" fill="url(#totality-wide)"/>
${layer('o', 1.15, 1.5, soft, 'b3', 0.6)}
${layer('m', 1, 1, soft, 'b14', 0.95)}
${layer('c', 0.8, 0.45, hot, 'b07', 0.85)}
<circle cx="${CX}" cy="${CY}" r="${R + 11}" fill="url(#totality-halo)"/>
<circle cx="${CX}" cy="${CY}" r="${R + 0.7}" fill="#fff" filter="url(#totality-b04)"/>
<circle cx="${CX}" cy="${CY}" r="${R}" fill="#000"/>
<circle cx="${f(bx)}" cy="${f(by)}" r="9" fill="url(#totality-bloom)"/>
<circle cx="${f(bx)}" cy="${f(by)}" r="2.6" fill="#fff" filter="url(#totality-b07)"/>
<circle cx="${f(bx)}" cy="${f(by)}" r="1.5" fill="#fff"/>`,
    mono: `<defs><mask id="totality-cut" maskUnits="userSpaceOnUse" x="0" y="0" width="108" height="108"><rect width="108" height="108" fill="#fff"/><circle cx="${CX}" cy="${CY}" r="${R}" fill="#000"/></mask></defs>
<g mask="url(#totality-cut)"><path d="${monoRays}" stroke="#000" stroke-width="3.2" stroke-linejoin="round"/><circle cx="${CX}" cy="${CY}" r="${R + 4.6}"/></g>
<circle cx="${f(bx)}" cy="${f(by)}" r="4"/>`,
})
})()
