;(() => {
const { f, seeded, grain, smooth } = ICONS.helpers
const INK = '#1d3352', SAND = '#e6d1a1', PAPER = '#ecdfc0', SHALLOW = '#cfe5da', MID = '#a6cfc4', DEEP = '#78b0a8', ROAD = '#a6473a'
const isleCoast = [[-8, 39], [5, 41.5], [14, 38], [24, 42.5], [35, 40.5], [44, 43], [51, 48.5], [59, 48], [65, 43], [72, 41.5], [79, 35.5], [84, 29.5], [88, 24.5], [91, 17], [96, 10], [100, -8]]
const mainCoast = [[-8, 76], [8, 74], [17, 77], [27, 73], [36, 73.5], [42, 69.5], [50, 68.5], [56, 72], [66, 74], [76, 71.5], [86, 75], [97, 72.5], [116, 75]]
const isle = `${smooth(isleCoast)} L-8 -8 Z`
const main = `${smooth(mainCoast)} L116 116 L-8 116 Z`
const shift = (pts, d) => smooth(pts.map(([x, y], i) => {
    const [ax, ay] = pts[Math.max(0, i - 1)], [bx, by] = pts[Math.min(pts.length - 1, i + 1)], l = Math.hypot(bx - ax, by - ay)
    const k = d + Math.sin(i * 1.7) * 0.6
    return [f(x - (by - ay) / l * k), f(y + (bx - ax) / l * k)]
}))
const A = [36, 114], B = [63, 18]
const dx = B[0] - A[0], dy = B[1] - A[1], L = Math.hypot(dx, dy), nx = -dy / L, ny = dx / L, RW = 4.6
const pt = (t, o) => [f(A[0] + dx * t + nx * o), f(A[1] + dy * t + ny * o)]
const roadPoly = `M${pt(0, -RW)} L${pt(1, -RW)} L${pt(1, RW)} L${pt(0, RW)} Z`
const edge = o => `M${pt(0, o)} L${pt(1, o)}`
const rnd = seeded(31)
let stipple = ''
for (let i = 0; i < 420; i++) {
    const x = rnd() * 108, y = 14 + rnd() * 34, big = rnd() < 0.18
    stipple += `<circle cx="${f(x)}" cy="${f(y)}" r="${f(big ? 0.55 + rnd() * 0.2 : 0.25 + rnd() * 0.18)}" fill="${big ? '#7d5d33' : '#9c7e50'}" opacity="${f(0.4 + rnd() * 0.45)}"/>`
}
let hach = ''
for (let i = 0; i < 22; i++) {
    const a = i * Math.PI * 2 / 22
    const cx = 33, cy = 28, r0 = 3.2, r1 = 3.2 + (Math.sin(a) > 0 ? 2.6 : 1.8)
    hach += `<path d="M${f(cx + Math.cos(a) * r0)} ${f(cy + Math.sin(a) * r0 * 0.7)}L${f(cx + Math.cos(a) * r1)} ${f(cy + Math.sin(a) * r1 * 0.7)}" stroke="${INK}" stroke-width=".5" stroke-linecap="round" opacity=".55"/>`
}
const soundings = [[22, 57], [32, 61], [84, 57], [76, 62], [90, 64], [18, 64], [92, 38], [86, 46]].map(([x, y]) => `<circle cx="${x}" cy="${y}" r=".7" fill="${INK}" opacity=".45"/>`).join('')
const rocks = [[80, 54], [26, 55]].map(([x, y]) => `<path d="M${x - 1.3} ${y}h2.6M${x} ${y - 1.3}v2.6" stroke="${INK}" stroke-width=".6" opacity=".6"/>`).join('')
ICONS.add({
    slug: 'causeway', name: 'Causeway',
    note: 'A tidal island: the sea covers its road and gives it back exactly when the tide tables say, like a timed lock.',
    style: 'Vintage nautical chart in bold flat colour · chart beige, pale teal depth tints, ink blue, brick red · island above, flooded causeway across the band',
    bg: `<defs><filter id="causeway-paper" x="0" y="0" width="100%" height="100%"><feTurbulence type="fractalNoise" baseFrequency="0.04" numOctaves="3" seed="5"/><feColorMatrix values="0 0 0 0 .42 0 0 0 0 .35 0 0 0 0 .22 0 0 0 1.5 -.65"/></filter>
<radialGradient id="causeway-age" cx=".5" cy=".5" r=".7"><stop offset=".6" stop-color="#6b5530" stop-opacity="0"/><stop offset="1" stop-color="#6b5530" stop-opacity=".28"/></radialGradient></defs>
<rect width="108" height="108" fill="${DEEP}"/>
<path d="${smooth(isleCoast)}" fill="none" stroke="${MID}" stroke-width="20"/><path d="${smooth(mainCoast)}" fill="none" stroke="${MID}" stroke-width="20"/>
<path d="${smooth(isleCoast)}" fill="none" stroke="${SHALLOW}" stroke-width="9"/><path d="${smooth(mainCoast)}" fill="none" stroke="${SHALLOW}" stroke-width="9"/>
<path d="${shift(isleCoast, 5.5)}" fill="none" stroke="${INK}" stroke-width=".55" stroke-dasharray="1.6 1.2" opacity=".55"/>
<path d="${shift(mainCoast, -5.5)}" fill="none" stroke="${INK}" stroke-width=".55" stroke-dasharray="1.6 1.2" opacity=".55"/>
${soundings}${rocks}
<rect width="108" height="108" filter="url(#causeway-paper)" opacity=".3"/>
<rect width="108" height="108" fill="url(#causeway-age)"/>
${grain('causeway-grain', { dark: 0.11, light: 0.07, freq: 1.1 })}`,
    fg: `<defs><clipPath id="causeway-isl"><path d="${isle}"/></clipPath><clipPath id="causeway-land"><path d="${isle}"/><path d="${main}"/></clipPath>
<filter id="causeway-rough" x="-5%" y="-5%" width="110%" height="110%"><feTurbulence type="fractalNoise" baseFrequency="1.2" numOctaves="2" seed="4"/><feDisplacementMap in="SourceGraphic" scale=".45"/></filter></defs>
<path d="${roadPoly}" fill="${INK}" opacity=".13"/>
<path d="${edge(-RW)}${edge(RW)}" stroke="${INK}" stroke-width=".9" stroke-dasharray="2 1.5" opacity=".7"/>
<g filter="url(#causeway-rough)">
<path d="${main}" fill="${PAPER}"/>
<path d="${isle}" fill="${SAND}"/>
<g clip-path="url(#causeway-isl)"><path d="${smooth(isleCoast)}" fill="none" stroke="#c7a66b" stroke-width="5" opacity=".55"/>${stipple}${hach}</g>
<g clip-path="url(#causeway-land)"><path d="${roadPoly}" fill="${ROAD}"/><path d="${edge(-RW)}${edge(RW)}" stroke="${INK}" stroke-width="1.1"/>
<path d="${edge(0)}" stroke="#f1dcc0" stroke-width=".8" stroke-dasharray="2.2 2" opacity=".6"/></g>
<path d="${smooth(isleCoast)}" fill="none" stroke="${INK}" stroke-width="2.4" stroke-linecap="round"/>
<path d="${smooth(mainCoast)}" fill="none" stroke="${INK}" stroke-width="2.4" stroke-linecap="round"/>
</g>`,
    mono: `<defs><mask id="causeway-mm" maskUnits="userSpaceOnUse" x="0" y="0" width="108" height="108"><rect width="108" height="108" fill="#fff"/><path d="${roadPoly}" fill="#000"/></mask>
<mask id="causeway-mw" maskUnits="userSpaceOnUse" x="0" y="0" width="108" height="108"><rect width="108" height="108" fill="#fff"/><path d="${isle}" fill="#000" stroke="#000" stroke-width="2.4"/><path d="${main}" fill="#000" stroke="#000" stroke-width="2.4"/></mask>
<clipPath id="causeway-safe"><circle cx="54" cy="54" r="33"/></clipPath></defs>
<g clip-path="url(#causeway-safe)"><g mask="url(#causeway-mm)"><path d="${isle}"/><path d="${main}"/></g>
<path d="${roadPoly}" opacity=".4" mask="url(#causeway-mw)"/></g>`,
})
})()
