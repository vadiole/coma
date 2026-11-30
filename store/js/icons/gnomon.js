;(() => {
const { f, seeded, poly } = ICONS.helpers
const rnd = seeded(41)

const E = { cx: 54, cy: 63, rx: 29, ry: 14 }
const G = { x: 40, top: 28, base: 63, right: 59 }
const tri = [[G.x, G.base], [G.right, G.base], [G.x, G.top]]
const T = [72, 73.2]
const shade = [[G.x + 0.2, G.base + 0.15], [G.right, G.base + 0.15], T]
const ell = (rx, ry, cx = E.cx, cy = E.cy) => `M${f(cx - rx)} ${f(cy)}A${f(rx)} ${f(ry)} 0 1 0 ${f(cx + rx)} ${f(cy)}A${f(rx)} ${f(ry)} 0 1 0 ${f(cx - rx)} ${f(cy)}Z`

let ticks = ''
let monoTicks = ''
for (let i = 0; i <= 12; i++) {
    const a = Math.PI + (i / 12) * Math.PI
    const major = i % 3 === 0
    const r0 = major ? 0.8 : 0.86, r1 = 0.97
    const p = (r) => [E.cx + Math.cos(a) * E.rx * r, E.cy + Math.sin(a) * E.ry * r]
    const [x0, y0] = p(r0), [x1, y1] = p(r1)
    ticks += `<path d="M${f(x0)} ${f(y0)}L${f(x1)} ${f(y1)}" stroke-width="${major ? 1.1 : 0.6}"/>`
    if (major) monoTicks += `<path d="M${f(x0)} ${f(y0)}L${f(x1)} ${f(y1)}"/>`
}

let fibers = ''
for (let i = 0; i < 120; i++) {
    const x = rnd() * 108, y = rnd() * 108, a = rnd() * Math.PI * 2, l = 2 + rnd() * 5
    const bend = (rnd() - 0.5) * 2.4
    const x2 = x + Math.cos(a) * l, y2 = y + Math.sin(a) * l
    const qx = (x + x2) / 2 + Math.cos(a + Math.PI / 2) * bend, qy = (y + y2) / 2 + Math.sin(a + Math.PI / 2) * bend
    const dark = rnd() < 0.35
    fibers += `<path d="M${f(x)} ${f(y)}Q${f(qx)} ${f(qy)} ${f(x2)} ${f(y2)}" stroke="${dark ? '#8f8a80' : '#ffffff'}" stroke-width="${f(0.12 + rnd() * 0.12)}" opacity="${f(dark ? 0.05 + rnd() * 0.07 : 0.12 + rnd() * 0.18)}" fill="none"/>`
}

const relief = (id, { blur, height, lit = 1, dark = '#3a362f' , invert = false }) => `<filter id="${id}" filterUnits="userSpaceOnUse" x="0" y="0" width="108" height="108" color-interpolation-filters="sRGB">
<feGaussianBlur in="SourceAlpha" stdDeviation="${blur}" result="h"/>
${invert ? '<feComponentTransfer in="h" result="h"><feFuncA type="linear" slope="-1" intercept="1"/></feComponentTransfer>' : ''}
<feDiffuseLighting in="h" surfaceScale="${height}" diffuseConstant="1" lighting-color="#fff" result="d"><feDistantLight azimuth="225" elevation="42"/></feDiffuseLighting>
<feColorMatrix in="d" result="litA" values="0 0 0 0 1 0 0 0 0 1 0 0 0 0 1 ${f(2.4 * lit)} 0 0 0 ${f(-1.75 * lit)}"/>
<feColorMatrix in="d" result="darkA" values="0 0 0 0 0 0 0 0 0 0 0 0 0 0 0 -2.2 0 0 0 1.45"/>
<feFlood flood-color="${dark}"/><feComposite in2="darkA" operator="in" result="S"/>
<feMerge><feMergeNode in="S"/><feMergeNode in="litA"/></feMerge>
</filter>`

ICONS.add({
    slug: 'gnomon',
    name: 'Gnomon',
    note: 'A sundial needs no signal and no screen, and nobody can set it forward: time kept fully offline.',
    style: 'Letterpress on heavy cotton paper · pure white, carbon black · blind-embossed gnomon, debossed ink shadow on a pressed dial',
    bg: `<defs>
<radialGradient id="gnomon-paper" cx=".36" cy=".3" r=".85"><stop offset="0" stop-color="#e9e6df"/><stop offset=".55" stop-color="#d9d4ca"/><stop offset="1" stop-color="#bdb7ab"/></radialGradient>
<filter id="gnomon-cotton" filterUnits="userSpaceOnUse" x="0" y="0" width="108" height="108" color-interpolation-filters="sRGB">
<feTurbulence type="fractalNoise" baseFrequency="2.6" numOctaves="2" seed="7" result="n"/>
<feGaussianBlur in="n" stdDeviation=".12" result="nb"/>
<feDiffuseLighting in="nb" surfaceScale=".7" diffuseConstant="1" lighting-color="#fff" result="d"><feDistantLight azimuth="225" elevation="55"/></feDiffuseLighting>
<feColorMatrix in="d" values="0 0 0 0 .3 0 0 0 0 .29 0 0 0 0 .27 -1.6 0 0 0 1.25"/>
</filter>
<filter id="gnomon-cloud" filterUnits="userSpaceOnUse" x="0" y="0" width="108" height="108">
<feTurbulence type="fractalNoise" baseFrequency=".045" numOctaves="3" seed="12"/>
<feColorMatrix values="0 0 0 0 .5 0 0 0 0 .48 0 0 0 0 .45 0 0 0 1.4 -.62"/>
</filter>
</defs>
<rect width="108" height="108" fill="url(#gnomon-paper)"/>
<rect width="108" height="108" filter="url(#gnomon-cloud)" opacity=".2"/>
<rect width="108" height="108" filter="url(#gnomon-cotton)" opacity=".3"/>
${fibers}`,
    fg: `<defs>
${relief('gnomon-plate', { blur: 0.8, height: 3, lit: 0.8, dark: '#4c483f', invert: true })}
${relief('gnomon-lip', { blur: 0.5, height: 3, lit: 1.3, dark: '#2c2924', invert: true })}
${relief('gnomon-raise', { blur: 0.65, height: 2.6, lit: 1.1, dark: '#6a655b' })}
<filter id="gnomon-cast" filterUnits="userSpaceOnUse" x="0" y="0" width="108" height="108">
<feGaussianBlur in="SourceAlpha" stdDeviation="1.5"/><feOffset dx="1.8" dy="1.5" result="b"/>
<feFlood flood-color="#2c2820" flood-opacity=".42"/><feComposite in2="b" operator="in"/>
</filter>
<filter id="gnomon-ink" filterUnits="userSpaceOnUse" x="0" y="0" width="108" height="108" color-interpolation-filters="sRGB">
<feTurbulence type="fractalNoise" baseFrequency="1.1" numOctaves="2" seed="5" result="n"/>
<feColorMatrix in="n" result="s" values="0 0 0 0 .26 0 0 0 0 .255 0 0 0 0 .25 2.2 0 0 0 -1.55"/>
<feComposite in="s" in2="SourceAlpha" operator="in" result="ss"/>
<feMerge><feMergeNode in="SourceGraphic"/><feMergeNode in="ss"/></feMerge>
</filter>
<linearGradient id="gnomon-face" x1="0" y1="0" x2="1" y2="1"><stop offset="0" stop-color="#ffffff"/><stop offset=".6" stop-color="#f8f6f2"/><stop offset="1" stop-color="#e9e5dd"/></linearGradient>
</defs>
<path d="${ell(E.rx, E.ry)}" fill="#000" filter="url(#gnomon-plate)"/>
<path d="${ell(E.rx, E.ry)}" fill="none" stroke="#141414" stroke-width="1.7" filter="url(#gnomon-ink)"/>
<g stroke="#141414" stroke-linecap="butt" fill="none">${ticks}</g>
<path d="${poly(shade)}" fill="#000" filter="url(#gnomon-lip)"/>
<path d="${poly(shade)}" fill="#121212" filter="url(#gnomon-ink)"/>
<path d="${poly(tri)}" fill="#000" filter="url(#gnomon-cast)"/>
<path d="${poly(tri)}" fill="url(#gnomon-face)"/>
<path d="${poly(tri)}" fill="#000" filter="url(#gnomon-raise)"/>`,
    mono: `<defs><mask id="gnomon-mono-cut"><rect width="108" height="108" fill="#fff"/><path d="${poly(tri)}" stroke="#000" stroke-width="3" stroke-linejoin="round"/><path d="${poly([[G.x, G.base + 1.6], [G.right + 1, G.base + 1.6], T])}" stroke="#000" stroke-width="2.4" stroke-linejoin="round"/></mask></defs>
<g mask="url(#gnomon-mono-cut)"><path d="${ell(E.rx, E.ry)}" fill="none" stroke="#000" stroke-width="2.6"/><g stroke="#000" stroke-width="1.8">${monoTicks}</g></g>
<path d="${poly(tri)}"/><path d="${poly([[G.x, G.base + 1.6], [G.right + 1, G.base + 1.6], T])}"/>`,
})
})()
