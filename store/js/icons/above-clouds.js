;(() => {
const { f, seeded, grain, poly, smooth } = ICONS.helpers
const S = 'above-clouds'
const HZ = 50
const SUNX = 30
const rnd = seeded(41)

const mix = (a, b, t) => {
    const p = s => [1, 3, 5].map(i => parseInt(s.slice(i, i + 2), 16))
    const A = p(a), B = p(b)
    return '#' + A.map((v, i) => Math.round(v + (B[i] - v) * t).toString(16).padStart(2, '0')).join('')
}
const K = 0.0032
const hz = x => HZ + K * (x - 54) * (x - 54)
const horizon = `M-4 ${f(hz(-4))}Q54 ${f(HZ - (hz(-4) - HZ))} 112 ${f(hz(112))}`

let stars = ''
for (let i = 0; i < 38; i++) {
    const x = rnd() * 108, y = 4 + Math.pow(rnd(), 1.3) * 34
    const o = (0.2 + rnd() * 0.6) * Math.max(0, 1 - y / 40)
    stars += `<circle cx="${f(x)}" cy="${f(y)}" r="${f(0.12 + rnd() * rnd() * 0.35)}" fill="#e6ecfa" opacity="${f(o)}"/>`
}

let skyStrokes = ''
for (let i = 0; i < 40; i++) {
    const y = 6 + rnd() * (HZ - 6), x = -10 + rnd() * 110, w = 16 + rnd() * 34
    const t = y / HZ
    const col = t < .5 ? (rnd() < .5 ? '#22305a' : '#141c3c') : t < .82 ? (rnd() < .5 ? '#5c6f98' : '#3e4e7a') : (rnd() < .5 ? '#c9b8c8' : '#9fb2cc')
    skyStrokes += `<ellipse cx="${f(x + w / 2)}" cy="${f(y)}" rx="${f(w / 2)}" ry="${f(0.5 + rnd() * 1.3)}" fill="${col}" opacity="${f(0.08 + rnd() * 0.12)}"/>`
}

let sea = ''
const ROWS = 26
for (let row = 0; row < ROWS; row++) {
    const t = row / (ROWS - 1)
    const y0 = HZ + 1.2 + Math.pow(t, 1.8) * 64
    const sc = 0.5 + t * 6
    const n = Math.round(14 - t * 8)
    for (let i = 0; i < n; i++) {
        const x = -14 + rnd() * 136
        const y = y0 + K * (x - 54) * (x - 54) * (1 - t) + (rnd() - .5) * sc * 0.5
        const toSun = Math.max(0, 1 - Math.abs(x - SUNX) / 60)
        const shade = mix(mix('#8e9abd', '#5a6896', t), '#38447a', t * 0.5)
        const lit = mix(mix('#dfe2ee', '#f3e6e8', toSun * (1 - t * 0.7)), '#c9d1e6', t * 0.3)
        const hl = mix('#fff6f4', '#eef2fa', t)
        const k = 3 + Math.floor(rnd() * 4)
        const fy = 0.42 + t * 0.2
        let sh = '', li = '', h = ''
        let cx = x
        for (let j = 0; j < k; j++) {
            const r = sc * (0.7 + rnd() * 0.9) * (1 - Math.abs(j - (k - 1) / 2) / k * 0.6)
            sh += `<ellipse cx="${f(cx + r * 0.25)}" cy="${f(y - r * fy * 0.2)}" rx="${f(r * 1.15)}" ry="${f(r * fy * 1.1)}"/>`
            li += `<ellipse cx="${f(cx - r * 0.12)}" cy="${f(y - r * fy * 0.55)}" rx="${f(r * 0.95)}" ry="${f(r * fy * 0.85)}"/>`
            if (rnd() < 0.6) h += `<ellipse cx="${f(cx - r * 0.4)}" cy="${f(y - r * fy * 0.95)}" rx="${f(r * 0.5)}" ry="${f(r * fy * 0.4)}"/>`
            cx += r * (1.1 + rnd() * 0.6)
        }
        sea += `<g fill="${shade}" opacity="${f(0.75 + t * 0.2)}">${sh}</g><g fill="${lit}" opacity="${f(0.7 + rnd() * 0.25)}">${li}</g><g fill="${hl}" opacity="${f(0.4 + rnd() * 0.4)}">${h}</g>`
    }
}

const bumps = (x0, x1, y, r0, seed, dy = 0) => {
    const r = seeded(seed)
    let d = `M${f(x0)} ${f(y)}`, x = x0
    while (x < x1) {
        const rr = r0 * (0.35 + Math.pow(r(), 1.5) * 1.3), w = rr * (1.4 + r() * 0.6)
        const ny = y + (r() - .5) * dy
        d += `A${f(rr)} ${f(rr * 0.72)} 0 0 1 ${f(x + w)} ${f(ny)}`
        x += w
    }
    return d
}

const AX = 52, AY = 21
const left = [[AX, AY], [50.4, 23.8], [49.4, 27.4], [48.5, 31.6], [46.6, 35.4], [45.8, 40], [43.6, 44.6], [42.3, 49.6], [39.8, 55], [37.2, 60], [34, 66], [30, 73]]
const right = [[AX, AY], [53.8, 22.6], [55.2, 25.8], [56.2, 30.2], [58.8, 33.4], [59.6, 38], [61.8, 42], [62.8, 46.8], [65.2, 51], [67.4, 56], [70.4, 61], [74.6, 66], [80, 73]]
const ridge = [[AX, AY], [52.5, 26.4], [53.8, 31], [53.5, 35.8], [55, 40.8], [55.3, 46], [57, 51.4], [57.6, 57], [59.4, 63], [60.4, 73]]
const body = poly([...left, ...right.slice(1).reverse()])
const litFace = poly([...left, ...ridge.slice(1).reverse()])
const snow = poly([[AX, AY], [50.4, 23.8], [49.4, 27.4], [50.2, 28.6], [48.5, 31.6], [49.6, 31.8], [50.6, 30.4], [51, 33.6], [52.2, 31.6], [53.1, 34.2], [53.8, 31], [52.5, 26.4]])
const snowDark = poly([[52.5, 26.4], [53.8, 22.4], [55.2, 25.8], [55.6, 28.4], [54.8, 27.6], [54.4, 30.6], [53.8, 31]])
const gullies = [[[51.2, 29], [50, 34], [49.4, 40], [47.6, 46], [46.4, 52], [44, 58]], [[52.8, 38], [52, 44], [51.4, 50], [50.6, 56], [49.6, 62]], [[48.4, 35], [47, 39], [45.2, 44], [43.8, 49]]]
const facets = [[[55.6, 30], [56.8, 34], [58.2, 39], [59.6, 44], [61.6, 50], [63.6, 56]], [[54.4, 36], [56, 42], [57.6, 48], [60, 55], [62, 61]]]
const snowLines = [[[47.2, 36], [50.6, 38.4], [53.2, 37.4]], [[45.4, 42.4], [49.4, 44.6], [53.8, 43.6]], [[56, 36.8], [58.6, 38.6]], [[57.2, 44.6], [60.4, 46.4]], [[42.8, 50.6], [47, 52.6], [55.6, 52]]]

let strata = ''
const sr = seeded(7)
for (let i = 0; i < 30; i++) {
    const y = 27 + sr() * 38
    const xl = AX - (y - AY) * 0.4, xr = AX + (y - AY) * 0.45
    const x = xl + sr() * (xr - xl)
    const len = 1.5 + sr() * 4.5
    const onLit = x < AX + (y - AY) * 0.16
    strata += `<path d="M${f(x)} ${f(y)}l${f(len)} ${f(len * (onLit ? 0.55 : 0.35))}" stroke="${onLit ? (sr() < .3 ? '#e8e0e8' : '#3a4474') : (sr() < .5 ? '#5d6896' : '#1c2346')}" stroke-width="${f(0.25 + sr() * 0.35)}" stroke-linecap="round" opacity="${f(0.25 + sr() * 0.35)}"/>`
}

const bankTop = bumps(4, 108, 64.5, 3.2, 31, 2.4)
const bankHl = bumps(8, 104, 66.2, 2.1, 37, 2)
let bankPuffs = ''
const wr = seeded(19)
for (let i = 0; i < 16; i++) {
    const x = 20 + wr() * 68, y = 63.5 + wr() * 3, s = 1 + wr() * 1.6
    bankPuffs += `<ellipse cx="${f(x)}" cy="${f(y)}" rx="${f(s * 1.6)}" ry="${f(s * 0.7)}" fill="#fbf6f6" opacity="${f(0.3 + wr() * 0.4)}"/>`
}

const peakShadow = `M60 ${HZ + 8}C70 ${HZ + 12} 86 ${HZ + 22} 112 ${HZ + 40}L112 ${HZ + 56}C94 ${HZ + 34} 78 ${HZ + 18} 64 ${HZ + 9}Z`

ICONS.add({
    slug: S,
    name: 'Above the clouds',
    note: 'One cold peak standing out of a sea of cloud at first light, so high that nothing from below reaches it.',
    style: 'atmospheric oil painting · indigo, ice blue, faint rose dawn · lone spire over a curved cloud horizon',
    bg: `<defs>
<linearGradient id="${S}-sky" x1="0" y1="0" x2="0" y2="${HZ + 4}" gradientUnits="userSpaceOnUse">
<stop offset="0" stop-color="#070b1e"/><stop offset=".3" stop-color="#131c3e"/><stop offset=".58" stop-color="#2c3b68"/><stop offset=".78" stop-color="#5d6f9c"/><stop offset=".9" stop-color="#a7b4cc"/><stop offset=".97" stop-color="#e6d6d8"/><stop offset="1" stop-color="#f3e2dc"/></linearGradient>
<radialGradient id="${S}-glow" gradientUnits="userSpaceOnUse" cx="${SUNX}" cy="${HZ}" r="44" gradientTransform="translate(${SUNX} ${HZ}) scale(1 .24) translate(${-SUNX} ${-HZ})"><stop offset="0" stop-color="#fff4ec" stop-opacity=".9"/><stop offset=".18" stop-color="#f0d4d4" stop-opacity=".5"/><stop offset=".55" stop-color="#a8b0d0" stop-opacity=".18"/><stop offset="1" stop-color="#a8b0d0" stop-opacity="0"/></radialGradient>
<linearGradient id="${S}-base" x1="0" y1="${HZ}" x2="0" y2="108" gradientUnits="userSpaceOnUse"><stop offset="0" stop-color="#c3c8dc"/><stop offset=".12" stop-color="#a2abc8"/><stop offset=".45" stop-color="#6a77a2"/><stop offset="1" stop-color="#2e3966"/></linearGradient>
<linearGradient id="${S}-haze" x1="0" y1="${HZ - 3}" x2="0" y2="${HZ + 16}" gradientUnits="userSpaceOnUse"><stop offset="0" stop-color="#e9dfe4" stop-opacity="0"/><stop offset=".25" stop-color="#e9dfe4" stop-opacity=".75"/><stop offset=".55" stop-color="#c8cee2" stop-opacity=".35"/><stop offset="1" stop-color="#c8cee2" stop-opacity="0"/></linearGradient>
<linearGradient id="${S}-low" x1="0" y1="70" x2="0" y2="108" gradientUnits="userSpaceOnUse"><stop offset="0" stop-color="#141a3a" stop-opacity="0"/><stop offset="1" stop-color="#141a3a" stop-opacity=".55"/></linearGradient>
<clipPath id="${S}-below"><path d="${horizon}L112 112L-4 112Z"/></clipPath>
<filter id="${S}-brush" x="-10%" y="-10%" width="120%" height="120%"><feTurbulence type="fractalNoise" baseFrequency="0.05 0.2" numOctaves="3" seed="4"/><feDisplacementMap in="SourceGraphic" scale="3" xChannelSelector="R" yChannelSelector="G"/><feGaussianBlur stdDeviation=".35"/></filter>
<filter id="${S}-puff" x="-10%" y="-10%" width="120%" height="120%"><feTurbulence type="fractalNoise" baseFrequency="0.09 0.16" numOctaves="3" seed="12"/><feDisplacementMap in="SourceGraphic" scale="2.6" xChannelSelector="R" yChannelSelector="G"/><feGaussianBlur stdDeviation=".45"/></filter>
<filter id="${S}-tex" x="0" y="0" width="100%" height="100%"><feTurbulence type="fractalNoise" baseFrequency="0.025 0.09" numOctaves="4" seed="8"/><feColorMatrix values="0 0 0 0 .95 0 0 0 0 .94 0 0 0 0 .98 0 0 0 2.2 -1.15"/></filter>
<filter id="${S}-b2" x="-50%" y="-50%" width="200%" height="200%"><feGaussianBlur stdDeviation="2"/></filter>
<filter id="${S}-b05" x="-20%" y="-200%" width="140%" height="500%"><feGaussianBlur stdDeviation="1.2 .4"/></filter>
<filter id="${S}-canvas" x="0" y="0" width="100%" height="100%"><feTurbulence type="fractalNoise" baseFrequency="0.04 0.6" numOctaves="3" seed="21"/><feColorMatrix values="0 0 0 0 .86 0 0 0 0 .88 0 0 0 0 .96 0 0 0 1.4 -.78"/></filter>
<radialGradient id="${S}-vig" cx=".5" cy=".5" r=".72"><stop offset=".6" stop-color="#05081a" stop-opacity="0"/><stop offset="1" stop-color="#05081a" stop-opacity=".5"/></radialGradient>
</defs>
<rect width="108" height="108" fill="url(#${S}-sky)"/>
<g filter="url(#${S}-brush)">${skyStrokes}</g>
${stars}
<circle cx="22" cy="31" r=".55" fill="#fdf6f0"/><circle cx="22" cy="31" r="2" fill="#fdf0ea" opacity=".25" filter="url(#${S}-b2)"/>
<rect width="108" height="${HZ + 6}" fill="url(#${S}-glow)"/>
<g clip-path="url(#${S}-below)">
<rect width="108" height="108" fill="url(#${S}-base)"/>
<g filter="url(#${S}-puff)">${sea}</g>
<rect y="${HZ - 2}" width="108" height="${110 - HZ}" filter="url(#${S}-tex)" opacity=".1"/>
<path d="${peakShadow}" fill="#26305e" opacity=".5" filter="url(#${S}-b2)"/>
<rect y="70" width="108" height="38" fill="url(#${S}-low)"/>
</g>
<path d="${horizon}" fill="none" stroke="#fff3ee" stroke-width="1.1" opacity=".55" filter="url(#${S}-b05)"/>
<rect y="${HZ - 3}" width="108" height="19" fill="url(#${S}-haze)"/>
<rect width="108" height="108" fill="url(#${S}-vig)"/>
<rect width="108" height="108" filter="url(#${S}-canvas)" opacity=".07"/>
${grain(`${S}-grain`, { dark: 0.1, light: 0.06, freq: 1.3 })}`,
    fg: `<defs>
<linearGradient id="${S}-lit" gradientUnits="userSpaceOnUse" x1="40" y1="26" x2="54" y2="68"><stop offset="0" stop-color="#d9d0dc"/><stop offset=".28" stop-color="#8a8eae"/><stop offset=".68" stop-color="#454f7e"/><stop offset="1" stop-color="#5a6694"/></linearGradient>
<linearGradient id="${S}-dark" gradientUnits="userSpaceOnUse" x1="54" y1="24" x2="74" y2="68"><stop offset="0" stop-color="#2a3260"/><stop offset=".5" stop-color="#151b3e"/><stop offset="1" stop-color="#2c3868"/></linearGradient>
<linearGradient id="${S}-foot" x1="0" y1="50" x2="0" y2="68" gradientUnits="userSpaceOnUse"><stop offset="0" stop-color="#b9c1dc" stop-opacity="0"/><stop offset="1" stop-color="#b9c1dc" stop-opacity=".6"/></linearGradient>
<linearGradient id="${S}-bank" x1="0" y1="61" x2="0" y2="84" gradientUnits="userSpaceOnUse"><stop offset="0" stop-color="#f2eef2"/><stop offset=".2" stop-color="#d2d6e6"/><stop offset=".5" stop-color="#b0b8d2"/><stop offset="1" stop-color="#b4bcd6"/></linearGradient>
<linearGradient id="${S}-bankx" x1="6" y1="0" x2="102" y2="0" gradientUnits="userSpaceOnUse"><stop offset="0" stop-color="#fff" stop-opacity="0"/><stop offset=".22" stop-color="#fff"/><stop offset=".78" stop-color="#fff"/><stop offset="1" stop-color="#fff" stop-opacity="0"/></linearGradient>
<linearGradient id="${S}-banky" x1="0" y1="60" x2="0" y2="84" gradientUnits="userSpaceOnUse"><stop offset=".35" stop-color="#fff"/><stop offset="1" stop-color="#000"/></linearGradient>
<mask id="${S}-by" maskUnits="userSpaceOnUse" x="0" y="0" width="108" height="108"><rect width="108" height="108" fill="url(#${S}-banky)"/></mask><mask id="${S}-bm" maskUnits="userSpaceOnUse" x="0" y="0" width="108" height="108"><rect width="108" height="108" fill="url(#${S}-bankx)" mask="url(#${S}-by)"/></mask>
<filter id="${S}-edge" x="-10%" y="-10%" width="120%" height="120%"><feTurbulence type="fractalNoise" baseFrequency="0.45" numOctaves="2" seed="8"/><feDisplacementMap in="SourceGraphic" scale=".7" xChannelSelector="R" yChannelSelector="G"/><feGaussianBlur stdDeviation=".18"/></filter>
<filter id="${S}-rock" x="0" y="0" width="100%" height="100%"><feTurbulence type="fractalNoise" baseFrequency="0.25 0.7" numOctaves="3" seed="14"/><feColorMatrix values="0 0 0 0 .08 0 0 0 0 .1 0 0 0 0 .22 0 0 0 1.8 -.9"/></filter>
<filter id="${S}-wisp" x="-10%" y="-30%" width="120%" height="160%"><feTurbulence type="fractalNoise" baseFrequency="0.08 0.2" numOctaves="3" seed="3"/><feDisplacementMap in="SourceGraphic" scale="2.2" xChannelSelector="R" yChannelSelector="G"/><feGaussianBlur stdDeviation=".4"/></filter>
<filter id="${S}-halo" x="-50%" y="-50%" width="200%" height="200%"><feGaussianBlur stdDeviation="2.2"/></filter>
<filter id="${S}-sb" x="-50%" y="-50%" width="200%" height="200%"><feGaussianBlur stdDeviation=".35"/></filter>
<clipPath id="${S}-pclip"><path d="${body}"/></clipPath>
<linearGradient id="${S}-pfade" x1="0" y1="64" x2="0" y2="73" gradientUnits="userSpaceOnUse"><stop offset="0" stop-color="#fff"/><stop offset="1" stop-color="#000"/></linearGradient>
<mask id="${S}-pm" maskUnits="userSpaceOnUse" x="0" y="0" width="108" height="108"><rect width="108" height="108" fill="url(#${S}-pfade)"/></mask>
</defs>
<g mask="url(#${S}-pm)"><g filter="url(#${S}-edge)">
<path d="${body}" fill="url(#${S}-dark)"/>
<path d="${litFace}" fill="url(#${S}-lit)"/>
<g clip-path="url(#${S}-pclip)">
<rect x="18" y="18" width="70" height="56" filter="url(#${S}-rock)" opacity=".55"/>
${strata}
<g fill="none" stroke-linecap="round" filter="url(#${S}-sb)">${snowLines.map((l, i) => `<path d="${smooth(l)}" stroke="${l[0][0] > 55 ? '#7280b0' : '#e6e2ec'}" stroke-width="${f(0.45 - i * 0.04)}" stroke-dasharray="${f(2 + i)} ${f(1.2 + i * 0.4)}" opacity=".45"/>`).join('')}</g>
<g fill="none" stroke-linecap="round" filter="url(#${S}-sb)">${gullies.map((l, i) => `<path d="${smooth(l)}" stroke="#2c3462" stroke-width="${f(0.9 - i * 0.2)}" opacity=".4"/>`).join("")}${facets.map((l, i) => `<path d="${smooth(l)}" stroke="#56649a" stroke-width="${f(0.7 - i * 0.2)}" opacity=".55"/>`).join("")}</g>
<rect x="18" y="46" width="70" height="28" fill="url(#${S}-foot)"/>
</g>
<path d="${snow}" fill="#f8f2f2"/>
<path d="${snowDark}" fill="#8d98c4" opacity=".9"/>
<path d="${smooth(left.slice(0, 9))}" fill="none" stroke="#fff4f0" stroke-width=".5" opacity=".75"/>
</g></g>
<g mask="url(#${S}-bm)" filter="url(#${S}-wisp)">
<path d="${bankTop}L108 90L4 90Z" fill="url(#${S}-bank)"/>
<path d="${bankHl}L104 70L8 70Z" fill="#f6f2f4" opacity=".55"/>
${bankPuffs}
</g>`,
    mono: `<defs><linearGradient id="${S}-marc" x1="18" x2="90" y1="0" y2="0" gradientUnits="userSpaceOnUse"><stop offset="0" stop-color="#fff" stop-opacity="0"/><stop offset=".25" stop-color="#fff" stop-opacity=".8"/><stop offset=".75" stop-color="#fff" stop-opacity=".8"/><stop offset="1" stop-color="#fff" stop-opacity="0"/></linearGradient>
<linearGradient id="${S}-mfade" x1="0" y1="64" x2="0" y2="81" gradientUnits="userSpaceOnUse"><stop offset=".25" stop-color="#fff"/><stop offset="1" stop-color="#fff" stop-opacity="0"/></linearGradient>
<mask id="${S}-mm" maskUnits="userSpaceOnUse" x="0" y="0" width="108" height="108">
<rect width="108" height="108" fill="#000"/>
<path d="${horizon}" fill="none" stroke="url(#${S}-marc)" stroke-width="1.3"/>
<path d="${body}" fill="#000" stroke="#000" stroke-width="3"/>
<path d="${body}" fill="#fff"/>
<path d="${poly([[52.5, 26.4], [53.8, 31], [53.5, 35.8], [55, 40.8], [55.3, 46], [57, 51.4], [55.6, 51.6], [54, 46.2], [53.8, 41], [52.4, 36], [52.6, 31.4], [51.7, 27.6]])}" fill="#000"/>
<path d="${bumps(12, 96, 64.5, 4, 31, 2)}L96 90L12 90Z" fill="#000"/>
<path d="${bumps(16, 92, 67.5, 4.2, 31, 2.4)}L92 70L84 81L24 81L16 70Z" fill="url(#${S}-mfade)"/>
</mask></defs><rect width="108" height="108" mask="url(#${S}-mm)"/>`,
})
})()
