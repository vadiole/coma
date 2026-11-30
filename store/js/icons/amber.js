;(() => {
const { f, seeded, grain, smooth } = ICONS.helpers
const CX = 54, CY = 54, RX = 32.5, RY = 25.5
const TILT = -18
const PW = 34, PH = 17.5, PR = 3.4, PT = 1.6
const PX = CX - PW / 2, PY = CY - PH / 2 - 0.6
const rnd = seeded(41)
const ell = (rx, ry, deg) => [CX + Math.cos(deg * Math.PI / 180) * rx, CY + Math.sin(deg * Math.PI / 180) * ry]
const crescent = (orx, ory, t, a0, a1, p = 0.9) => {
    const out = [], inn = [], n = 36
    for (let i = 0; i <= n; i++) {
        const u = i / n, a = a0 + (a1 - a0) * u, w = t * Math.pow(Math.sin(Math.PI * u), p)
        out.push(ell(orx, ory, a))
        inn.unshift(ell(orx - w, ory - w * 0.85, a))
    }
    return 'M' + out.concat(inn).map(([x, y]) => `${f(x)} ${f(y)}`).join('L') + 'Z'
}
const oval = (extra = '') => `<ellipse cx="${CX}" cy="${CY}" rx="${RX}" ry="${RY}" ${extra}/>`
const slab = (dx = 0, dy = 0, grow = 0, extra = '') => `<rect x="${f(PX - grow + dx)}" y="${f(PY - grow + dy)}" width="${f(PW + grow * 2)}" height="${f(PH + grow * 2)}" rx="${f(PR + grow)}" ${extra}/>`
const ph = s => `<g transform="rotate(${TILT} ${CX} ${CY})">${s}</g>`

const BUBS = [[76.5, 47.5, 1.8], [79.6, 52.4, 1.05], [74.2, 53.6, .7]]
const bubbles = BUBS.map(([x, y, r]) => `
<circle cx="${f(x)}" cy="${f(y)}" r="${f(r)}" fill="url(#amber-bub)"/>
<circle cx="${f(x)}" cy="${f(y)}" r="${f(r - 0.12)}" fill="none" stroke="#4a1a02" stroke-width="${f(r * 0.28)}" opacity=".6"/>
<path d="M${f(x - r * 0.6)} ${f(y + r * 0.1)}A${f(r * 0.62)} ${f(r * 0.62)} 0 0 1 ${f(x + r * 0.1)} ${f(y - r * 0.6)}" fill="none" stroke="#fffbe8" stroke-width="${f(r * 0.26)}" stroke-linecap="round"/>
<path d="M${f(x + r * 0.62)} ${f(y + r * 0.1)}A${f(r * 0.62)} ${f(r * 0.62)} 0 0 1 ${f(x - r * 0.1)} ${f(y + r * 0.62)}" fill="none" stroke="#ffd36a" stroke-width="${f(r * 0.18)}" stroke-linecap="round" opacity=".8"/>`).join('')

let motes = ''
for (let i = 0; i < 70; i++) {
    const a = rnd() * Math.PI * 2, d = Math.sqrt(rnd()) * 0.9
    const x = CX + Math.cos(a) * RX * d, y = CY + Math.sin(a) * RY * d
    const r = 0.1 + rnd() * 0.28, dark = rnd() < 0.55
    motes += `<circle cx="${f(x)}" cy="${f(y)}" r="${f(r)}" fill="${dark ? '#3a1302' : '#ffe39a'}" opacity="${f(0.25 + rnd() * 0.45)}"/>`
}
let flakes = ''
const flake = (x, y, r, rot, o) => {
    const pts = []
    for (let i = 0; i < 10; i++) {
        const a = (i / 10) * Math.PI * 2, k = 0.5 + rnd() * 0.5
        pts.push([x + Math.cos(a) * r * k, y + Math.sin(a) * r * k * 0.38])
    }
    const d = smooth(pts, true)
    flakes += `<g transform="rotate(${rot} ${x} ${y})" opacity="${o}"><path d="${d}" fill="#ffcf62" opacity=".3"/><path d="${d}" fill="none" stroke="#fff1bd" stroke-width=".22" opacity=".8"/><path d="${d}" fill="none" stroke="#7a2e04" stroke-width=".22" opacity=".5" transform="translate(.25 .3)"/></g>`
}
flake(31.5, 58, 2.6, -24, .8)
flake(73, 66, 2.1, 18, .7)
flake(46, 39, 1.4, 34, .55)
flake(80, 52, 1.2, -10, .5)

let streaks = ''
for (let i = 0; i < 9; i++) {
    const y0 = CY - RY + 6 + i * 4.6 + rnd() * 2
    const pts = []
    for (let k = 0; k <= 6; k++) pts.push([CX - RX + k * (RX * 2 / 6), y0 + Math.sin(k * 1.1 + i) * 1.6 - k * 0.35])
    streaks += `<path d="${smooth(pts)}" fill="none" stroke="${i % 3 ? '#ffd27a' : '#8a3604'}" stroke-width="${f(0.25 + rnd() * 0.5)}" opacity="${f(0.05 + rnd() * 0.07)}"/>`
}

const phoneDetail = `
${slab(0.7, 1.6, 0, 'fill="#6e2a03"')}
${slab(0.35, 0.8, 0, 'fill="url(#amber-edge)"')}
${slab(0, 0, 0, 'fill="url(#amber-back)"')}
${slab(0, 0, -0.35, 'fill="none" stroke="#c46a18" stroke-width=".35" opacity=".55"')}
<rect x="${f(PX + 2.2)}" y="${f(PY + 2.1)}" width="9.4" height="9.4" rx="2.6" fill="url(#amber-island)" stroke="#a65a16" stroke-width=".35"/>
${[[4.7, 4.6, 1.75], [4.7, 9.0, 1.75], [9.1, 4.6, 1.2]].map(([dx, dy, r]) => `
<circle cx="${f(PX + dx)}" cy="${f(PY + dy)}" r="${f(r + 0.35)}" fill="#3a1503" stroke="#d48a34" stroke-width=".25"/>
<circle cx="${f(PX + dx)}" cy="${f(PY + dy)}" r="${f(r)}" fill="url(#amber-lens)"/>
<circle cx="${f(PX + dx - r * 0.35)}" cy="${f(PY + dy - r * 0.38)}" r="${f(r * 0.26)}" fill="#ffd88a" opacity=".85"/>`).join('')}
<circle cx="${f(PX + 9.1)}" cy="${f(PY + 9.0)}" r=".7" fill="#ffe2a0" opacity=".9"/>
<rect x="${f(PX + 14)}" y="${f(PY - 0.55)}" width="5.5" height=".75" rx=".35" fill="#3a1503"/>
<rect x="${f(PX + 20.6)}" y="${f(PY - 0.55)}" width="3.4" height=".75" rx=".35" fill="#3a1503"/>
<path d="M${f(PX + PR)} ${f(PY + 0.45)}H${f(PX + PW - PR)}" stroke="#ffc062" stroke-width=".5" stroke-linecap="round" opacity=".55"/>
<path d="M${f(PX + PW - 0.45)} ${f(PY + PR)}V${f(PY + PH - PR)}" stroke="#ffb04a" stroke-width=".45" stroke-linecap="round" opacity=".4"/>`

ICONS.add({
    slug: 'amber',
    name: 'Amber',
    note: 'The phone set in amber like an insect: a specimen, preserved exactly as it was while time passes around it.',
    style: 'Gemological macro photograph of resin · honey amber, black, walnut · one domed cabochon, centred',
    bg: `<defs>
<radialGradient id="amber-wood" cx=".42" cy=".38" r=".85"><stop offset="0" stop-color="#8e5a33"/><stop offset=".5" stop-color="#6c4024"/><stop offset="1" stop-color="#3e2212"/></radialGradient>
<filter id="amber-grainwood" x="0" y="0" width="100%" height="100%"><feTurbulence type="fractalNoise" baseFrequency="0.01 0.36" numOctaves="4" seed="9"/><feColorMatrix values="0 0 0 0 .17 0 0 0 0 .08 0 0 0 0 .03 0 0 0 -2.2 1.2"/></filter>
<filter id="amber-figure" x="0" y="0" width="100%" height="100%"><feTurbulence type="fractalNoise" baseFrequency="0.025 0.7" numOctaves="2" seed="4"/><feColorMatrix values="0 0 0 0 .86 0 0 0 0 .58 0 0 0 0 .34 0 0 0 2.2 -1.25"/></filter>
<linearGradient id="amber-sheenwood" x1="0" y1="0" x2="1" y2="1"><stop offset="0" stop-color="#ffd9a8" stop-opacity=".18"/><stop offset=".45" stop-color="#ffd9a8" stop-opacity="0"/></linearGradient>
</defs>
<rect width="108" height="108" fill="url(#amber-wood)"/>
<g transform="rotate(-8 54 54)"><rect x="-20" y="-20" width="148" height="148" filter="url(#amber-grainwood)" opacity=".7"/><rect x="-20" y="-20" width="148" height="148" filter="url(#amber-figure)" opacity=".28"/></g>
<rect width="108" height="108" fill="url(#amber-sheenwood)"/>
${grain('amber-grain', { dark: 0.12, light: 0.05, freq: 1.2 })}`,
    fg: `<defs>
<radialGradient id="amber-body" gradientUnits="userSpaceOnUse" cx="${CX + 9}" cy="${CY + 11}" r="${RX + 6}" fx="${CX + 12}" fy="${CY + 14}">
<stop offset="0" stop-color="#fff0a0"/><stop offset=".18" stop-color="#ffc63e"/><stop offset=".42" stop-color="#f29014"/><stop offset=".7" stop-color="#bf5806"/><stop offset=".92" stop-color="#7c2d02"/><stop offset="1" stop-color="#5a1c01"/></radialGradient>
<radialGradient id="amber-haze" gradientUnits="userSpaceOnUse" cx="${CX + 2}" cy="${CY + 2}" r="${RX}"><stop offset="0" stop-color="#ffb038" stop-opacity=".04"/><stop offset=".55" stop-color="#e57c0c" stop-opacity=".2"/><stop offset="1" stop-color="#c25a06" stop-opacity=".55"/></radialGradient>
<radialGradient id="amber-glow" gradientUnits="userSpaceOnUse" cx="${CX + 13}" cy="${CY + 15}" r="20"><stop offset="0" stop-color="#fff3b0" stop-opacity=".95"/><stop offset=".35" stop-color="#ffd25a" stop-opacity=".6"/><stop offset="1" stop-color="#ff9d1c" stop-opacity="0"/></radialGradient>
<radialGradient id="amber-rimd" gradientUnits="userSpaceOnUse" cx="${CX + 4}" cy="${CY + 5}" r="${RX + 2}"><stop offset=".78" stop-color="#2a0b00" stop-opacity="0"/><stop offset=".93" stop-color="#2a0b00" stop-opacity=".5"/><stop offset="1" stop-color="#160500" stop-opacity=".85"/></radialGradient>
<linearGradient id="amber-rimside" gradientUnits="userSpaceOnUse" x1="${CX - RX}" y1="${CY - RY}" x2="${CX + RX}" y2="${CY + RY}"><stop offset="0" stop-color="#1c0600" stop-opacity=".55"/><stop offset=".5" stop-color="#1c0600" stop-opacity="0"/></linearGradient>
<radialGradient id="amber-bub" cx=".4" cy=".38" r=".7"><stop offset="0" stop-color="#fff0b8"/><stop offset=".55" stop-color="#ffbf4a"/><stop offset="1" stop-color="#c26308"/></radialGradient>
<linearGradient id="amber-back" gradientUnits="userSpaceOnUse" x1="${PX}" y1="${PY}" x2="${PX + PW}" y2="${PY + PH}"><stop offset="0" stop-color="#1e0b02"/><stop offset=".45" stop-color="#070200"/><stop offset="1" stop-color="#0e0400"/></linearGradient>
<linearGradient id="amber-edge" x1="0" y1="0" x2="0" y2="1"><stop offset="0" stop-color="#3a1604"/><stop offset="1" stop-color="#8a420a"/></linearGradient>
<linearGradient id="amber-island" x1="0" y1="0" x2="1" y2="1"><stop offset="0" stop-color="#3e1a06"/><stop offset="1" stop-color="#1a0800"/></linearGradient>
<radialGradient id="amber-lens" cx=".4" cy=".35" r=".7"><stop offset="0" stop-color="#4a2a10"/><stop offset=".5" stop-color="#120500"/><stop offset="1" stop-color="#050100"/></radialGradient>
<linearGradient id="amber-backsheen" x1="0" y1="0" x2="1" y2="0"><stop offset="0" stop-color="#ffb34a" stop-opacity="0"/><stop offset=".5" stop-color="#ffb34a" stop-opacity=".12"/><stop offset="1" stop-color="#ffb34a" stop-opacity="0"/></linearGradient>
<linearGradient id="amber-spec" gradientUnits="userSpaceOnUse" x1="${CX - RX}" y1="${CY + 4}" x2="${CX + 4}" y2="${CY - RY}"><stop offset="0" stop-color="#fff" stop-opacity=".55"/><stop offset=".35" stop-color="#fff"/><stop offset="1" stop-color="#fff6d8" stop-opacity=".75"/></linearGradient>
<radialGradient id="amber-caustic" cx=".5" cy=".5" r=".5"><stop offset="0" stop-color="#ffd25e" stop-opacity=".95"/><stop offset=".45" stop-color="#f59a22" stop-opacity=".6"/><stop offset="1" stop-color="#d86a08" stop-opacity="0"/></radialGradient>
<filter id="amber-b3" x="-40%" y="-40%" width="180%" height="180%"><feGaussianBlur stdDeviation="3"/></filter>
<filter id="amber-b15" x="-40%" y="-40%" width="180%" height="180%"><feGaussianBlur stdDeviation="1.5"/></filter>
<filter id="amber-b06" x="-30%" y="-30%" width="160%" height="160%"><feGaussianBlur stdDeviation=".6"/></filter>
<filter id="amber-sink" x="-10%" y="-10%" width="120%" height="120%"><feTurbulence type="fractalNoise" baseFrequency="0.09 0.05" numOctaves="2" seed="7" result="n"/><feDisplacementMap in="SourceGraphic" in2="n" scale="0.6" xChannelSelector="R" yChannelSelector="G" result="d"/><feGaussianBlur in="d" stdDeviation=".18"/></filter>
<filter id="amber-flow" x="0" y="0" width="100%" height="100%"><feTurbulence type="fractalNoise" baseFrequency="0.04 0.12" numOctaves="3" seed="12"/><feColorMatrix values="0 0 0 0 1 0 0 0 0 .82 0 0 0 0 .4 0 0 0 1.6 -.85"/></filter>
<clipPath id="amber-clip">${oval()}</clipPath>
<clipPath id="amber-ring"><path fill-rule="evenodd" d="M${CX - RX} ${CY}a${RX} ${RY} 0 1 0 ${RX * 2} 0a${RX} ${RY} 0 1 0 ${-RX * 2} 0ZM${CX - RX + 3.4} ${CY}a${RX - 3.4} ${RY - 3} 0 1 0 ${(RX - 3.4) * 2} 0a${RX - 3.4} ${RY - 3} 0 1 0 ${-(RX - 3.4) * 2} 0Z"/></clipPath>
</defs>
<ellipse cx="${CX + 4.5}" cy="${CY + 6.5}" rx="${RX + 1}" ry="${RY}" fill="#1a0903" opacity=".8" filter="url(#amber-b3)"/>
<ellipse cx="${CX + 9}" cy="${CY + RY + 2.6}" rx="15" ry="4.2" fill="url(#amber-caustic)" filter="url(#amber-b15)"/>
<path d="M${CX - 2} ${CY + RY + 1.4}Q${CX + 10} ${CY + RY + 6.2} ${CX + 24} ${CY + RY - 1.6}" fill="none" stroke="#ffd36a" stroke-width=".7" opacity=".7" filter="url(#amber-b06)"/>
<g clip-path="url(#amber-clip)">
${oval('fill="url(#amber-body)"')}
<rect x="${CX - RX}" y="${CY - RY}" width="${RX * 2}" height="${RY * 2}" filter="url(#amber-flow)" opacity=".22"/>
${streaks}
${flakes}
<g filter="url(#amber-sink)">
${ph(`${slab(2.2, 3.4, 1.2, 'fill="#5a1c00" opacity=".55" filter="url(#amber-b15)"')}`)}
${ph(phoneDetail)}
</g>
${oval('fill="url(#amber-haze)"')}
${motes}
${oval('fill="url(#amber-glow)"')}
${bubbles}
<g clip-path="url(#amber-ring)">
<g transform="translate(0 ${CY + RY - 3.2}) scale(1.05 -.22) translate(0 ${-(CY + RY - 3.2)}) translate(0 ${RY - 12})" opacity=".5" filter="url(#amber-b06)">${ph(slab(0, 0, 0, 'fill="#2a0b00"'))}</g>
</g>
${oval('fill="url(#amber-rimd)"')}
${oval('fill="url(#amber-rimside)"')}
<path d="${crescent(RX, RY, 3.2, 10, 160, 1.1)}" fill="#ffe28a" opacity=".55" filter="url(#amber-b06)"/>
<path d="${crescent(RX - 0.4, RY - 0.4, 1, 20, 140, 1)}" fill="#fff6c8" opacity=".75"/>
</g>
<path d="${crescent(RX - 2.2, RY - 2, 4.2, 186, 262, 0.75)}" fill="url(#amber-spec)"/>
<circle cx="${f(CX + 9)}" cy="${f(CY - RY + 2.7)}" r=".75" fill="#fffaf0" opacity=".9"/>`,
    mono: `<defs><mask id="amber-mmask" maskUnits="userSpaceOnUse" x="0" y="0" width="108" height="108">
<rect width="108" height="108" fill="#000"/>
${oval('fill="#fff"')}
${ph(slab(0, 0, 0, 'fill="#000"'))}
${ph(`<rect x="${f(PX + 2.2)}" y="${f(PY + 2.1)}" width="9.4" height="9.4" rx="2.6" fill="#fff"/>`)}
${ph([[4.7, 4.6, 1.75], [4.7, 9.0, 1.75], [9.1, 4.6, 1.2]].map(([dx, dy, r]) => `<circle cx="${f(PX + dx)}" cy="${f(PY + dy)}" r="${f(r)}" fill="#000"/>`).join(''))}
<path d="${crescent(RX - 2.2, RY - 2, 4.2, 186, 262, 0.75)}" fill="#000"/>
${BUBS.map(([x, y, r]) => `<circle cx="${x}" cy="${y}" r="${r}" fill="#000"/>`).join('')}
</mask></defs><rect width="108" height="108" mask="url(#amber-mmask)"/>`,
})
})()
