;(() => {
const { f, seeded, grain } = ICONS.helpers
const W = 30, H = 52, X = 54 - W / 2, Y = 54 - H / 2, R = 5.5, B = 1.9
const sx = X + B, sy = Y + B, sw = W - 2 * B, sh = H - 2 * B
const rnd = seeded(41)
const tones = ['#b5543a', '#a84a33', '#c0603f', '#9c432f', '#b85c3c', '#aa5236', '#c86a48', '#93402d']
const bh = 4.3, bw = 9.4, m = 0.75
let bricks = '', marks = ''
for (let row = 0, y = sy - 0.6; y < sy + sh; row++, y += bh) {
    for (let x = sx - (row % 2 ? bw / 2 : 0) - 0.4; x < sx + sw; x += bw) {
        const c = tones[Math.floor(rnd() * tones.length)]
        const w = bw - m, h = bh - m
        bricks += `<rect x="${f(x + m / 2)}" y="${f(y + m / 2)}" width="${f(w)}" height="${f(h)}" rx=".45" fill="${c}"/>`
        marks += `<rect x="${f(x + m / 2)}" y="${f(y + m / 2)}" width="${f(w)}" height=".55" rx=".25" fill="#f3c2a2" opacity="${f(0.25 + rnd() * 0.2)}"/><rect x="${f(x + m / 2)}" y="${f(y + m / 2 + h - 0.6)}" width="${f(w)}" height=".6" rx=".25" fill="#3d1810" opacity=".45"/>`
        if (rnd() < 0.35) marks += `<circle cx="${f(x + 1.5 + rnd() * (w - 2))}" cy="${f(y + 1.2 + rnd() * (h - 1.8))}" r="${f(0.25 + rnd() * 0.35)}" fill="#5a2516" opacity=".55"/>`
        if (rnd() < 0.18) marks += `<path d="M${f(x + 1 + rnd() * 3)} ${f(y + h - 0.2)}l${f(1 + rnd() * 2)} ${f(-1 - rnd())}" stroke="#4a1e12" stroke-width=".25" opacity=".6"/>`
    }
}
const body = `<rect x="${X}" y="${Y}" width="${W}" height="${H}" rx="${R}"/>`
ICONS.add({
    slug: 'bricked', name: 'Bricked', note: 'The phone, bricked: its glass is laid in real brick and mortar until the lock ends.',
    style: 'Photoreal studio render · terracotta and graphite on pale concrete · one tall object, tilted',
    bg: `<defs><radialGradient id="bricked-c" cx=".45" cy=".35" r=".8"><stop offset="0" stop-color="#eef0f1"/><stop offset=".6" stop-color="#d7dadd"/><stop offset="1" stop-color="#b9bec3"/></radialGradient>
<filter id="bricked-pores" x="0" y="0" width="100%" height="100%"><feTurbulence type="fractalNoise" baseFrequency="0.09" numOctaves="4" seed="7"/><feColorMatrix values="0 0 0 0 .3 0 0 0 0 .32 0 0 0 0 .35 0 0 0 -2.2 1.25"/></filter></defs>
<rect width="108" height="108" fill="url(#bricked-c)"/><rect width="108" height="108" filter="url(#bricked-pores)" opacity=".35"/>${grain('bricked-grain', { dark: 0.12, light: 0.1, freq: 1.4 })}`,
    fg: `<defs>
<linearGradient id="bricked-frame" x1="0" y1="0" x2="1" y2="0"><stop offset="0" stop-color="#5d6268"/><stop offset=".08" stop-color="#2a2d31"/><stop offset=".5" stop-color="#3a3e43"/><stop offset=".92" stop-color="#222427"/><stop offset="1" stop-color="#6b7077"/></linearGradient>
<linearGradient id="bricked-sheen" x1="0" y1="0" x2="1" y2="1"><stop offset="0" stop-color="#fff" stop-opacity=".22"/><stop offset=".35" stop-color="#fff" stop-opacity="0"/></linearGradient>
<radialGradient id="bricked-mortar" cx=".4" cy=".3" r=".9"><stop offset="0" stop-color="#bdb6aa"/><stop offset="1" stop-color="#8f897f"/></radialGradient>
<filter id="bricked-drop" x="-40%" y="-40%" width="180%" height="180%"><feGaussianBlur stdDeviation="3.2"/></filter>
<filter id="bricked-drop2" x="-40%" y="-40%" width="180%" height="180%"><feGaussianBlur stdDeviation=".9"/></filter>
<filter id="bricked-brickTex" x="0" y="0" width="100%" height="100%"><feTurbulence type="fractalNoise" baseFrequency="1.6" numOctaves="3" seed="3" result="n"/><feColorMatrix in="n" values="0 0 0 0 .2 0 0 0 0 .08 0 0 0 0 .04 0 0 0 1.4 -.55" result="d"/><feComposite in="d" in2="SourceGraphic" operator="in" result="dd"/><feMerge><feMergeNode in="SourceGraphic"/><feMergeNode in="dd"/></feMerge></filter>
<clipPath id="bricked-scr"><rect x="${sx}" y="${sy}" width="${sw}" height="${sh}" rx="${R - B + 0.3}"/></clipPath>
</defs>
<g transform="rotate(-9 54 54)">
<rect x="${X + 4}" y="${Y + 5}" width="${W}" height="${H}" rx="${R}" fill="#1c2024" opacity=".38" filter="url(#bricked-drop)"/>
<rect x="${X + 1}" y="${Y + 1.4}" width="${W}" height="${H}" rx="${R}" fill="#15181b" opacity=".45" filter="url(#bricked-drop2)"/>
<rect x="${X + W - 0.3}" y="${Y + 12}" width="1.1" height="7" rx=".5" fill="#2b2e32"/><rect x="${X + W - 0.3}" y="${Y + 22}" width="1.1" height="4" rx=".5" fill="#2b2e32"/>
<g fill="url(#bricked-frame)">${body}</g>
<rect x="${X + 0.35}" y="${Y + 0.35}" width="${W - 0.7}" height="${H - 0.7}" rx="${R - 0.3}" fill="none" stroke="#8d939a" stroke-width=".35" opacity=".8"/>
<rect x="${sx}" y="${sy}" width="${sw}" height="${sh}" rx="${R - B + 0.3}" fill="url(#bricked-mortar)"/>
<g clip-path="url(#bricked-scr)">
<g filter="url(#bricked-brickTex)">${bricks}</g>${marks}
<path d="M${sx} ${sy + 8}c3 1 4 -1 6 .5s2 2 4 1" stroke="#c9c2b6" stroke-width=".9" fill="none" opacity=".7"/>
<rect x="${sx}" y="${sy}" width="${sw}" height="${sh}" fill="none" stroke="#000" stroke-width="1.6" opacity=".35"/>
</g>
<path d="M${sx + sw - 6} ${sy + sh - 0.2}q1.2 2.4 3.4 1.4q.6 -.9 -.2 -1.4z" fill="#a39c90"/><path d="M${sx + 3} ${sy + sh}q.8 1.6 2.3 1.2q.2 -.8 -.4 -1.2z" fill="#a39c90"/>
<circle cx="54" cy="${sy + 3.4}" r="1.35" fill="#0b0c0e"/><circle cx="53.6" cy="${sy + 3}" r=".4" fill="#5a6a80"/>
<rect x="${X}" y="${Y}" width="${W}" height="${H}" rx="${R}" fill="url(#bricked-sheen)"/>
</g>`,
    mono: `<defs><mask id="bricked-courses" maskUnits="userSpaceOnUse" x="0" y="0" width="108" height="108"><rect width="108" height="108" fill="#fff"/><path stroke="#000" stroke-width="1.1" fill="none" d="M${sx} ${sy + 9}H${sx + sw}M${sx} ${sy + 18}H${sx + sw}M${sx} ${sy + 27}H${sx + sw}M${sx} ${sy + 36}H${sx + sw}M54 ${sy}V${sy + 9}M46 ${sy + 9}V${sy + 18}M62 ${sy + 9}V${sy + 18}M54 ${sy + 18}V${sy + 27}M46 ${sy + 27}V${sy + 36}M62 ${sy + 27}V${sy + 36}M54 ${sy + 36}V${sy + sh}"/></mask></defs><g transform="rotate(-9 54 54)"><rect x="${X}" y="${Y}" width="${W}" height="${H}" rx="${R}" mask="url(#bricked-courses)"/></g>`,
})
})()
