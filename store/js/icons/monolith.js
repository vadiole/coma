;(() => {
const { f, seeded, grain, poly } = ICONS.helpers
const HY = 63.5
const SW = 9, SD = 1.6, SX = 54 - (SW + SD) / 2, ST = 29, SB = 72.5
const rnd = seeded(77)

const blade = (x, y, h, lean, w, col, o) => {
    const tx = x + lean * h, ty = y - h
    const mx = x + lean * h * 0.35, my = y - h * 0.55
    return `<path d="M${f(x - w)} ${f(y)}Q${f(mx - w * 0.4)} ${f(my)} ${f(tx)} ${f(ty)}Q${f(mx + w * 0.4)} ${f(my)} ${f(x + w)} ${f(y)}Z" fill="${col}" opacity="${f(o)}"/>`
}
const mix = (a, b, t) => {
    const p = s => [1, 3, 5].map(i => parseInt(s.slice(i, i + 2), 16))
    const A = p(a), B = p(b)
    return '#' + A.map((v, i) => Math.round(v + (B[i] - v) * t).toString(16).padStart(2, '0')).join('')
}

let field = ''
for (let row = 0; row < 46; row++) {
    const t = row / 45
    const y = HY + 0.6 + Math.pow(t, 1.7) * 46
    const n = Math.round(60 - t * 26)
    const h = 0.5 + Math.pow(t, 1.5) * 9
    const w = 0.08 + t * 0.42
    for (let i = 0; i < n; i++) {
        const x = -4 + rnd() * 116
        const near = Math.max(0, 1 - Math.abs(x - 54) / 40)
        const far = mix('#3b3442', '#5a4446', near * 0.7)
        const base = mix(far, '#0b0f12', Math.pow(t, 0.6))
        const lean = 0.18 + rnd() * 0.22 + Math.sin(x * 0.09 + row) * 0.08
        field += blade(x, y + rnd() * 1.2, h * (0.6 + rnd() * 0.7), lean, w, base, 0.55 + rnd() * 0.4)
        if (t > 0.15 && rnd() < 0.18) field += blade(x + 0.1, y, h * (0.5 + rnd() * 0.5), lean + 0.05, w * 0.45, mix('#b87a52', '#3a2c2c', t), 0.25 + 0.3 * (1 - t))
    }
}

for (let i = 0; i < 70; i++) {
    const x = -6 + rnd() * 120, y = 87 + rnd() * 16
    const edge = Math.min(1, Math.abs(x - 54) / 30)
    const h = (6 + rnd() * 10) * (0.5 + edge * 0.7)
    const lean = 0.22 + rnd() * 0.2
    field += blade(x, y, h, lean, 0.35 + rnd() * 0.3, rnd() < 0.3 ? '#1a1518' : '#050608', 0.85)
    if (rnd() < 0.35) field += blade(x + 0.15, y, h * 0.92, lean + 0.02, 0.12, '#9a6448', 0.4)
}

let stars = ''
for (let i = 0; i < 46; i++) {
    const x = 10 + rnd() * 88, y = 8 + Math.pow(rnd(), 1.4) * 44
    const o = (0.15 + rnd() * 0.55) * (1 - Math.max(0, (y - 40) / 18))
    stars += `<circle cx="${f(x)}" cy="${f(y)}" r="${f(0.12 + rnd() * 0.22)}" fill="#dfe3f2" opacity="${f(Math.max(0, o))}"/>`
}

let front = ''
for (let i = 0; i < 60; i++) {
    const x = SX - 5 + rnd() * (SW + SD + 10), y = SB + 0.5 + rnd() * 3.5
    front += blade(x, y, 1.5 + rnd() * 3.5, 0.2 + rnd() * 0.25, 0.14 + rnd() * 0.12, rnd() < 0.25 ? '#1a1518' : '#06070a', 0.7 + rnd() * 0.3)
}
for (let i = 0; i < 9; i++) {
    const x = SX - 2 + rnd() * (SW + SD + 4), y = SB + 1.5 + rnd() * 3
    front += blade(x, y, 1.5 + rnd() * 3, 0.3, 0.1, '#c58758', 0.18)
}

const face = poly([[SX, ST + 0.4], [SX + SW, ST], [SX + SW, SB], [SX, SB + 0.2]])
const side = poly([[SX + SW, ST], [SX + SW + SD, ST + 0.9], [SX + SW + SD, SB - 0.4], [SX + SW, SB]])
const top = poly([[SX, ST + 0.4], [SX + SW, ST], [SX + SW + SD, ST + 0.9], [SX + SD * 0.9, ST + 1.15]])

ICONS.add({
    slug: 'monolith',
    name: 'Monolith',
    note: 'A dark standing stone alone in a night field, waiting out the dark with a thin warm dawn behind it.',
    style: 'atmospheric oil painting · indigo night, ember horizon · one tall slab, centred',
    bg: `<defs>
<linearGradient id="monolith-sky" x1="0" y1="0" x2="0" y2="1">
<stop offset="0" stop-color="#0a0e1e"/><stop offset=".25" stop-color="#161c36"/><stop offset=".45" stop-color="#2a2e4c"/><stop offset=".55" stop-color="#4c3c54"/><stop offset=".585" stop-color="#8a5a4c"/><stop offset=".59" stop-color="#2a2430"/><stop offset=".72" stop-color="#14141c"/><stop offset="1" stop-color="#06070a"/></linearGradient>
<radialGradient id="monolith-dawn" gradientUnits="userSpaceOnUse" cx="54" cy="${HY}" r="44" gradientTransform="translate(0 ${HY}) scale(1 .28) translate(0 ${-HY})">
<stop offset="0" stop-color="#ffd59a"/><stop offset=".14" stop-color="#f3a066"/><stop offset=".4" stop-color="#a5584a" stop-opacity=".7"/><stop offset="1" stop-color="#3a2a40" stop-opacity="0"/></radialGradient>
<radialGradient id="monolith-bloom" gradientUnits="userSpaceOnUse" cx="54" cy="${HY - 2}" r="30">
<stop offset="0" stop-color="#e59a6a" stop-opacity=".35"/><stop offset=".5" stop-color="#6a4458" stop-opacity=".18"/><stop offset="1" stop-color="#1a1d33" stop-opacity="0"/></radialGradient>
<filter id="monolith-cloud" x="0" y="0" width="100%" height="100%"><feTurbulence type="fractalNoise" baseFrequency="0.012 0.11" numOctaves="4" seed="5"/><feColorMatrix values="0 0 0 0 .34 0 0 0 0 .3 0 0 0 0 .42 0 0 0 2.4 -1.2"/></filter>
<filter id="monolith-brush" x="0" y="0" width="100%" height="100%"><feTurbulence type="fractalNoise" baseFrequency="0.05 0.6" numOctaves="2" seed="11"/><feColorMatrix values="0 0 0 0 .6 0 0 0 0 .55 0 0 0 0 .7 0 0 0 1.8 -.95"/></filter>
<filter id="monolith-soft" x="-20%" y="-20%" width="140%" height="140%"><feTurbulence type="fractalNoise" baseFrequency="0.35" numOctaves="2" seed="3" result="n"/><feDisplacementMap in="SourceGraphic" in2="n" scale="1.1" xChannelSelector="R" yChannelSelector="G" result="d"/><feGaussianBlur in="d" stdDeviation=".22"/></filter>
<filter id="monolith-b1" x="-30%" y="-200%" width="160%" height="500%"><feGaussianBlur stdDeviation="1.2 .5"/></filter>
<filter id="monolith-b3" x="-30%" y="-30%" width="160%" height="160%"><feGaussianBlur stdDeviation="3"/></filter>
<linearGradient id="monolith-cloudfade" x1="0" y1="0" x2="0" y2="1"><stop offset="0" stop-color="#fff" stop-opacity=".25"/><stop offset=".45" stop-color="#fff" stop-opacity=".9"/><stop offset=".58" stop-color="#fff" stop-opacity=".5"/><stop offset=".6" stop-color="#fff" stop-opacity="0"/></linearGradient>
<mask id="monolith-cmask" maskUnits="userSpaceOnUse" x="0" y="0" width="108" height="108"><rect width="108" height="108" fill="url(#monolith-cloudfade)"/></mask>
<linearGradient id="monolith-fieldhaze" x1="0" y1="0" x2="0" y2="1"><stop offset="0" stop-color="#6a4a50" stop-opacity=".55"/><stop offset=".25" stop-color="#2a2430" stop-opacity=".2"/><stop offset="1" stop-color="#000" stop-opacity="0"/></linearGradient>
<radialGradient id="monolith-vig" cx=".5" cy=".55" r=".72"><stop offset=".55" stop-color="#000" stop-opacity="0"/><stop offset="1" stop-color="#000" stop-opacity=".55"/></radialGradient>
</defs>
<rect width="108" height="108" fill="url(#monolith-sky)"/>
<rect width="108" height="108" fill="url(#monolith-bloom)"/>
<g mask="url(#monolith-cmask)">
<rect width="108" height="${HY}" filter="url(#monolith-cloud)" opacity=".7"/>
<rect width="108" height="${HY}" filter="url(#monolith-brush)" opacity=".18"/>
</g>
${stars}
<g filter="url(#monolith-soft)">
<rect x="-4" y="${HY - 7}" width="116" height="10" fill="url(#monolith-dawn)" opacity=".9"/>
<path d="M-4 ${HY - 1.2}C20 ${HY - 1.8} 40 ${HY - 1.6} 54 ${HY - 1.9}S90 ${HY - 1.4} 112 ${HY - 1}V${HY + 0.6}H-4Z" fill="#f2a46a" opacity=".55" filter="url(#monolith-b1)"/>
<path d="M14 ${HY - 0.5}C34 ${HY - 1.1} 46 ${HY - 1.2} 54 ${HY - 1.25}S78 ${HY - 1} 94 ${HY - 0.5}V${HY + 0.2}H14Z" fill="#ffdcaa" opacity=".9" filter="url(#monolith-b1)"/>
<path d="M-4 ${HY - 0.2}Q20 ${HY - 1.3} 34 ${HY - 0.6}T70 ${HY - 0.9}T112 ${HY - 0.3}V${HY + 1.5}H-4Z" fill="#1c1820" opacity=".85"/>
</g>
<rect y="${HY}" width="108" height="${108 - HY}" fill="url(#monolith-fieldhaze)"/>
<g filter="url(#monolith-soft)">${field}</g>
<rect width="108" height="108" fill="url(#monolith-vig)"/>
${grain('monolith-grain', { freq: 1.1, dark: 0.16, light: 0.07, seed: 6 })}`,
    fg: `<defs>
<linearGradient id="monolith-face" x1="0" y1="0" x2="0" y2="1"><stop offset="0" stop-color="#0d0f18"/><stop offset=".35" stop-color="#08090f"/><stop offset=".8" stop-color="#07080c"/><stop offset="1" stop-color="#050506"/></linearGradient>
<linearGradient id="monolith-side" x1="0" y1="0" x2="0" y2="1"><stop offset="0" stop-color="#1c1f30"/><stop offset=".6" stop-color="#2a1f28"/><stop offset=".86" stop-color="#5a3a36"/><stop offset="1" stop-color="#1a1214"/></linearGradient>
<linearGradient id="monolith-rim" x1="0" y1="0" x2="0" y2="1"><stop offset="0" stop-color="#ffcf98" stop-opacity="0"/><stop offset=".55" stop-color="#ffcf98" stop-opacity=".15"/><stop offset=".83" stop-color="#ffd8a4" stop-opacity=".95"/><stop offset=".9" stop-color="#ffd8a4" stop-opacity=".3"/><stop offset="1" stop-color="#ffd8a4" stop-opacity="0"/></linearGradient>
<linearGradient id="monolith-sheen" x1="0" y1="0" x2="1" y2="0"><stop offset="0" stop-color="#8a90b8" stop-opacity=".0"/><stop offset=".3" stop-color="#8a90b8" stop-opacity=".1"/><stop offset=".6" stop-color="#8a90b8" stop-opacity="0"/></linearGradient>
<linearGradient id="monolith-shadow" x1="0" y1="0" x2="0" y2="1"><stop offset="0" stop-color="#020203" stop-opacity=".85"/><stop offset="1" stop-color="#020203" stop-opacity="0"/></linearGradient>
<filter id="monolith-edge" x="-20%" y="-10%" width="140%" height="120%"><feTurbulence type="fractalNoise" baseFrequency="0.5 0.5" numOctaves="2" seed="8" result="n"/><feDisplacementMap in="SourceGraphic" in2="n" scale=".45" xChannelSelector="R" yChannelSelector="G" result="d"/><feGaussianBlur in="d" stdDeviation=".18"/></filter>
<filter id="monolith-tex" x="0" y="0" width="100%" height="100%"><feTurbulence type="fractalNoise" baseFrequency="0.9 0.06" numOctaves="3" seed="14"/><feColorMatrix values="0 0 0 0 .5 0 0 0 0 .52 0 0 0 0 .66 0 0 0 1.6 -.9"/></filter>
<filter id="monolith-gb" x="-50%" y="-50%" width="200%" height="200%"><feGaussianBlur stdDeviation="1.4"/></filter>
<filter id="monolith-gs" x="-50%" y="-50%" width="200%" height="200%"><feGaussianBlur stdDeviation=".2"/></filter>
<clipPath id="monolith-clip"><path d="${face}"/></clipPath>
</defs>
<path d="M${SX + 1} ${SB}L${SX + SW + SD - 1} ${SB}L${SX + SW + 14} 112L${SX - 12} 112Z" fill="url(#monolith-shadow)" filter="url(#monolith-gb)"/>
<g filter="url(#monolith-edge)">
<path d="${side}" fill="url(#monolith-side)"/>
<path d="${face}" fill="url(#monolith-face)"/>
<g clip-path="url(#monolith-clip)">
<rect x="${SX}" y="${ST}" width="${SW}" height="${SB - ST}" filter="url(#monolith-tex)" opacity=".16"/>
<rect x="${SX}" y="${ST}" width="${SW}" height="${SB - ST}" fill="url(#monolith-sheen)"/>
</g>
<path d="${top}" fill="#3a4060" opacity=".7"/>
<path d="M${SX - 0.05} ${ST + 0.6}V${SB}" stroke="url(#monolith-rim)" stroke-width=".55"/>
<path d="M${SX + SW + SD + 0.05} ${ST + 1}V${SB - 0.5}" stroke="url(#monolith-rim)" stroke-width=".65"/>
</g>
<path d="M${SX - 0.3} ${HY - 6}V${HY + 1}M${SX + SW + SD + 0.3} ${HY - 6}V${HY + 1}" stroke="#ffd2a0" stroke-width=".9" opacity=".28" filter="url(#monolith-gs)"/>
<g filter="url(#monolith-gs)">${front}</g>`,
    mono: `<defs><linearGradient id="monolith-mline" x1="20" x2="88" y1="0" y2="0" gradientUnits="userSpaceOnUse"><stop offset="0" stop-color="#fff" stop-opacity="0"/><stop offset=".3" stop-color="#fff"/><stop offset=".7" stop-color="#fff"/><stop offset="1" stop-color="#fff" stop-opacity="0"/></linearGradient><mask id="monolith-mmask" maskUnits="userSpaceOnUse" x="0" y="0" width="108" height="108">
<rect width="108" height="108" fill="#000"/>
<path d="${face}" fill="#fff"/><path d="${side}" fill="#fff"/><path d="${top}" fill="#fff"/>
<rect x="20" y="${HY - 0.8}" width="68" height="1.6" rx=".8" fill="url(#monolith-mline)"/>
<rect x="${SX - 1.6}" y="${HY - 3}" width="${SW + SD + 3.2}" height="6" fill="#000"/>
<path d="${face}" fill="#fff"/><path d="${side}" fill="#fff"/><path d="${top}" fill="#fff"/>
</mask></defs><rect width="108" height="108" mask="url(#monolith-mmask)"/>`,
})
})()
