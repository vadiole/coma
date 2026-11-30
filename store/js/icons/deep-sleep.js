;(() => {
const { f, seeded, grain, smooth } = ICONS.helpers
const S = 'deep-sleep'
const SURF = 27
const FLOOR = 69.5
const CX = 55, CY = 65.5
const rnd = seeded(31)

const mix = (a, b, t) => {
    const p = s => [1, 3, 5].map(i => parseInt(s.slice(i, i + 2), 16))
    const A = p(a), B = p(b)
    t = Math.max(0, Math.min(1, t))
    return '#' + A.map((v, i) => Math.round(v + (B[i] - v) * t).toString(16).padStart(2, '0')).join('')
}
const ramp = (stops, t) => {
    for (let i = 1; i < stops.length; i++) if (t <= stops[i][0]) return mix(stops[i - 1][1], stops[i][1], (t - stops[i - 1][0]) / (stops[i][0] - stops[i - 1][0]))
    return stops[stops.length - 1][1]
}
const EARTH = [[0, '#dcae8a'], [0.1, '#b88690'], [0.3, '#82729c'], [0.5, '#56608c'], [0.7, '#3a4472'], [1, '#262e52']]

const HX = 36.4, HY = 65.2, HR = 3.8
const FS = 1.26, FX = 55.5
const FL0 = 70.5
const fx = x => FX + (x - FX) * FS, fy = y => FLOOR + (y - FL0) * FS
const FT = `transform="translate(${FX} ${FLOOR}) scale(${FS}) translate(${-FX} ${-FL0})"`
const TOP0 = [[30, FL0], [33, 64.6], [36.4, 61.4], [39.6, 63], [40.6, 63], [44.4, 60.6], [48, 61.6], [52, 63.6], [55, 63], [59, 60.8], [63, 61.6], [67, 64.2], [71, 65.6], [75, 66.2], [77.6, 65.4], [80, FL0]]
const TOP = TOP0.map(([x, y]) => [fx(x), fy(y)])
const prof = x => {
    if (x <= TOP[0][0] || x >= TOP[TOP.length - 1][0]) return FLOOR
    for (let i = 1; i < TOP.length; i++) if (x <= TOP[i][0]) {
        const [x0, y0] = TOP[i - 1], [x1, y1] = TOP[i]
        return y0 + (y1 - y0) * (x - x0) / (x1 - x0)
    }
}
const lift = (x, sigma) => {
    let s = 0, w = 0
    for (let u = -3; u <= 3; u += 0.5) {
        const k = Math.exp(-u * u / 2)
        s += k * (FLOOR - prof(x + u * sigma))
        w += k
    }
    return s / w
}
const bend = (x, y0) => {
    const d = Math.max(0, FLOOR - 1.6 - y0)
    return y0 - lift(x, 1.4 + d * 0.5) * Math.exp(-d / 16)
}

const body = smooth([[40.2, 64.4], [41, 62.2], [42.4, 61.2], [44.6, 60.8], [47.6, 61.8], [51.4, 63.8], [55, 63.4], [58.8, 61.2], [62.6, 61.8], [66.6, 64.4], [70.8, 65.8], [74.6, 66.4], [77.2, 65.6], [79, 66.9], [78.4, 69], [75.4, 70.3], [66, 70.6], [56, 70.6], [46, 70.6], [40.6, 70.4], [38.2, 69.2], [38.6, 66.4]], true)
const head = `M${HX - HR} ${HY}a${HR} ${HR} 0 1 0 ${HR * 2} 0a${HR} ${HR} 0 1 0 ${-HR * 2} 0Z`
const hand = smooth([[35.4, 69], [37.6, 68.2], [40, 68.6], [41.6, 69.6], [40.4, 70.8], [37.4, 70.8], [35.4, 70.3]], true)
const fold = smooth([[43.4, 62.6], [45.2, 65.4], [45.6, 68.4], [44.6, 70]])
const knee = smooth([[59, 66.6], [64, 67], [70, 67.8], [75.4, 68.2]])

const levels = []
for (let y = SURF + 1; y < FLOOR - 1.4; y += Math.max(1, 3.2 - (y - SURF) * 0.06)) levels.push(y)
const above = levels.length
for (let y = FLOOR + 1.6; y < 116; y += 1.5 + (y - FLOOR) * 0.12) levels.push(y)

let strata = '', seams = '', flecks = '', warm = ''
levels.forEach((y0, i) => {
    const r = seeded(40 + i), pts = []
    for (let x = -6; x <= 114; x += 2.5) pts.push([x, (i < above ? bend(x, y0) : y0 + 1.6 * Math.exp(-(((x - CX) / 26) ** 2)) * Math.exp(-(y0 - FLOOR) / 8)) + Math.sin(x * 0.11 + i) * 0.35 + (r() - 0.5) * 0.35])
    const t = (y0 - SURF) / (108 - SURF)
    const col = mix(ramp(EARTH, t), i % 2 ? '#ecc8aa' : '#181c38', 0.06 + rnd() * 0.12)
    const line = smooth(pts)
    strata += `<path d="${line}L114 116L-6 116Z" fill="${col}"/>`
    seams += `<path d="${line}" fill="none" stroke="${i < above ? '#f4dcc0' : '#0e1228'}" stroke-width="${f(0.2 + rnd() * 0.3)}" opacity="${f(i < above ? 0.08 + 0.2 * (1 - t) : 0.3)}"/>`
    const near = i < above ? Math.exp(-(above - 1 - i) / 3.5) : Math.exp(-(i - above) / 1.5)
    if (near > 0.08) warm += `<path d="${line}" fill="none" stroke="#ffcf98" stroke-width="${f(0.35 + near * 0.7)}" opacity="${f(0.6 * near)}"/>`
    for (let k = 0; k < 8; k++) {
        const j = Math.floor(rnd() * pts.length)
        const [x, yb] = pts[j]
        const yy = yb + 0.5 + rnd() * 1.2
        const w = 2.5 + rnd() * 8
        const light = rnd() < 0.5
        flecks += `<ellipse cx="${f(x)}" cy="${f(yy)}" rx="${f(w)}" ry="${f(0.22 + rnd() * 0.4)}" fill="${light ? mix(col, '#f6dec4', 0.35) : mix(col, '#0a0c1c', 0.4)}" opacity="${f(0.16 + rnd() * 0.2)}"/>`
    }
})

let sky = ''
for (let i = 0; i < 18; i++) {
    const y = 12 + rnd() * (SURF - 13), x = -6 + rnd() * 110, w = 10 + rnd() * 26
    sky += `<ellipse cx="${f(x + w / 2)}" cy="${f(y)}" rx="${f(w / 2)}" ry="${f(0.4 + rnd() * 1.1)}" fill="${rnd() < 0.5 ? '#fff6e0' : '#f0b48e'}" opacity="${f(0.15 + rnd() * 0.25)}"/>`
}

let grass = ''
for (let i = 0; i < 150; i++) {
    const x = -4 + rnd() * 116
    const h = 0.5 + rnd() * rnd() * 2.4
    const lean = (rnd() - 0.4) * 0.6
    grass += `<path d="M${f(x - 0.2)} ${SURF + 0.6}Q${f(x + lean * h * 0.4)} ${f(SURF - h * 0.5)} ${f(x + lean * h)} ${f(SURF - h)}Q${f(x + lean * h * 0.4 + 0.1)} ${f(SURF - h * 0.5)} ${f(x + 0.2)} ${SURF + 0.6}Z" fill="${rnd() < 0.3 ? '#7a5450' : '#45323e'}" opacity=".85"/>`
}

let motes = ''
for (let i = 0; i < 18; i++) {
    const x = 34 + rnd() * 46, y = 57 + rnd() * 13
    if (y < prof(x) - 2.5) motes += `<circle cx="${f(x)}" cy="${f(y)}" r="${f(0.12 + rnd() * 0.22)}" fill="#ffe6c0" opacity="${f(0.25 + rnd() * 0.45)}"/>`
}

let skinStrokes = ''
for (let i = 0; i < 40; i++) {
    const x = fx(32 + rnd() * 46), y = fy(61 + rnd() * 9.5), w = 1.5 + rnd() * 4
    const t = (y - fy(61)) / (fy(70.5) - fy(61))
    skinStrokes += `<ellipse cx="${f(x)}" cy="${f(y)}" rx="${f(w)}" ry="${f(0.25 + rnd() * 0.4)}" fill="${t < 0.45 ? (rnd() < 0.6 ? '#fffaf0' : '#f0b898') : (rnd() < 0.5 ? '#7a5a8a' : '#d89080')}" opacity="${f(0.2 + rnd() * 0.25)}" transform="rotate(${f((rnd() - 0.5) * 10)} ${f(x)} ${f(y)})"/>`
}
const fig = `<g ${FT}><path d="${body}"/><path d="${head}"/><path d="${hand}"/></g>`

ICONS.add({
    slug: S,
    name: 'Deep sleep',
    note: 'A sleeper lying far below the waking world, under strata of night that settle over the body like blankets and hold perfectly still.',
    style: 'tonal oil sketch · dusk-gold surface, violet and indigo sediment, warm glow from the sleeper · strata draped over one reclining figure',
    bg: `<defs>
<linearGradient id="${S}-sky" x1="0" y1="0" x2="0" y2="${SURF + 1}" gradientUnits="userSpaceOnUse"><stop offset="0" stop-color="#e8b690"/><stop offset=".55" stop-color="#fcdcae"/><stop offset="1" stop-color="#fff3d6"/></linearGradient>
<radialGradient id="${S}-glow" gradientUnits="userSpaceOnUse" cx="${CX}" cy="${CY}" r="38" gradientTransform="translate(${CX} ${CY}) scale(1 .55) translate(${-CX} ${-CY})"><stop offset="0" stop-color="#ffcf98" stop-opacity=".6"/><stop offset=".35" stop-color="#e8a07e" stop-opacity=".3"/><stop offset=".7" stop-color="#8a6a9a" stop-opacity=".1"/><stop offset="1" stop-color="#8a6a9a" stop-opacity="0"/></radialGradient>
<linearGradient id="${S}-shaft" x1="0" y1="${SURF}" x2="0" y2="${CY}" gradientUnits="userSpaceOnUse"><stop offset="0" stop-color="#fff0cc" stop-opacity=".3"/><stop offset=".7" stop-color="#ffe0b0" stop-opacity=".07"/><stop offset="1" stop-color="#ffe0b0" stop-opacity="0"/></linearGradient>
<linearGradient id="${S}-surfglow" x1="0" y1="${SURF - 3}" x2="0" y2="${SURF + 10}" gradientUnits="userSpaceOnUse"><stop offset="0" stop-color="#fff0cc" stop-opacity="0"/><stop offset=".3" stop-color="#fff0cc" stop-opacity=".5"/><stop offset="1" stop-color="#fff0cc" stop-opacity="0"/></linearGradient>
<radialGradient id="${S}-vig" cx=".5" cy=".55" r=".75"><stop offset=".6" stop-color="#0a0c1c" stop-opacity="0"/><stop offset="1" stop-color="#0a0c1c" stop-opacity=".35"/></radialGradient>
<filter id="${S}-brush" x="-5%" y="-10%" width="110%" height="120%"><feTurbulence type="fractalNoise" baseFrequency="0.04 0.22" numOctaves="3" seed="4"/><feDisplacementMap in="SourceGraphic" scale="1.6" xChannelSelector="R" yChannelSelector="G"/><feGaussianBlur stdDeviation=".16"/></filter>
<filter id="${S}-fleck" x="-5%" y="-10%" width="110%" height="120%"><feTurbulence type="fractalNoise" baseFrequency="0.08 0.4" numOctaves="2" seed="7"/><feDisplacementMap in="SourceGraphic" scale="1.4" xChannelSelector="R" yChannelSelector="G"/><feGaussianBlur stdDeviation=".22"/></filter>
<filter id="${S}-soft" x="-30%" y="-30%" width="160%" height="160%"><feGaussianBlur stdDeviation="1.1"/></filter>
<filter id="${S}-hollow" x="-30%" y="-60%" width="160%" height="220%"><feMorphology operator="dilate" radius=".8"/><feGaussianBlur stdDeviation="1"/></filter>
<filter id="${S}-wide" x="-30%" y="-30%" width="160%" height="160%"><feGaussianBlur stdDeviation="2.6"/></filter>
<filter id="${S}-canvas" x="0" y="0" width="100%" height="100%"><feTurbulence type="fractalNoise" baseFrequency="0.03 0.5" numOctaves="3" seed="21"/><feColorMatrix values="0 0 0 0 .96 0 0 0 0 .86 0 0 0 0 .74 0 0 0 1.4 -.78"/></filter>
</defs>
<rect width="108" height="108" fill="url(#${S}-sky)"/>
<g filter="url(#${S}-fleck)">${sky}</g>
<g filter="url(#${S}-brush)">
<rect y="${SURF}" width="108" height="82" fill="${EARTH[0][1]}"/>
${strata}
</g>
<g filter="url(#${S}-fleck)">${flecks}</g>
<g filter="url(#${S}-brush)">${seams}</g>
<path d="M${CX - 15} ${SURF}L${CX + 15} ${SURF}L${CX + 9} ${CY - 6}L${CX - 9} ${CY - 6}Z" fill="url(#${S}-shaft)" filter="url(#${S}-wide)"/>
<rect y="${SURF - 3}" width="108" height="13" fill="url(#${S}-surfglow)"/>
<g filter="url(#${S}-soft)">${grass}</g>
<rect width="108" height="108" fill="url(#${S}-glow)"/>
<g filter="url(#${S}-brush)" opacity=".85">${warm}</g>
<g fill="#1c1c40" opacity=".45" filter="url(#${S}-hollow)">${fig}</g>
<ellipse cx="${CX + 2}" cy="${FLOOR + 0.6}" rx="24" ry="1.6" fill="#ffc890" opacity=".35" filter="url(#${S}-soft)"/>
<rect width="108" height="108" fill="url(#${S}-vig)"/>
<rect width="108" height="108" filter="url(#${S}-canvas)" opacity=".07"/>
${grain(`${S}-grain`, { freq: 1.3, dark: 0.11, light: 0.06, seed: 9 })}`,
    fg: `<defs>
<linearGradient id="${S}-skin" gradientUnits="userSpaceOnUse" x1="0" y1="58" x2="0" y2="71"><stop offset="0" stop-color="#fff8ea"/><stop offset=".22" stop-color="#ffe2b8"/><stop offset=".55" stop-color="#e6a888"/><stop offset=".85" stop-color="#9a6a8a"/><stop offset="1" stop-color="#4c3c6c"/></linearGradient>
<filter id="${S}-edge" x="-20%" y="-30%" width="140%" height="160%"><feTurbulence type="fractalNoise" baseFrequency="0.45" numOctaves="2" seed="8"/><feDisplacementMap in="SourceGraphic" scale=".6" xChannelSelector="R" yChannelSelector="G"/><feGaussianBlur stdDeviation=".22"/></filter>
<filter id="${S}-halo" x="-50%" y="-80%" width="200%" height="260%"><feGaussianBlur stdDeviation="1.8"/></filter>
<filter id="${S}-ln" x="-20%" y="-50%" width="140%" height="200%"><feGaussianBlur stdDeviation=".3"/></filter>
<filter id="${S}-tex" x="0" y="0" width="100%" height="100%"><feTurbulence type="fractalNoise" baseFrequency="0.7 0.12" numOctaves="3" seed="17"/><feColorMatrix values="0 0 0 0 1 0 0 0 0 .9 0 0 0 0 .78 0 0 0 1.6 -.85"/></filter>
<clipPath id="${S}-fig">${fig}</clipPath>
</defs>
<g fill="#ffd49c" opacity=".55" filter="url(#${S}-halo)">${fig}</g>
<g filter="url(#${S}-edge)">
<g fill="url(#${S}-skin)">${fig}</g>
<g clip-path="url(#${S}-fig)"><g filter="url(#${S}-ln)">${skinStrokes}</g><rect x="20" y="54" width="70" height="20" filter="url(#${S}-tex)" opacity=".2"/></g>
</g>
<g filter="url(#${S}-ln)" fill="none" stroke-linecap="round"><g ${FT}>
<path d="${fold}" stroke="#8a5878" stroke-width=".5" opacity=".3"/>
<path d="${knee}" stroke="#8a5878" stroke-width=".5" opacity=".3"/>
<path d="M33.2 63.2C34.2 62 35.8 61.5 37.4 61.7" stroke="#fffaf0" stroke-width=".7" opacity=".6"/>
<path d="M42.4 61.3C44 60.6 46 60.9 48.4 62.2M56.4 62.4C58.4 61 61 60.9 63.4 62" stroke="#fffaf0" stroke-width=".7" opacity=".55"/>
</g></g>`,
    mono: `<defs><mask id="${S}-mm" maskUnits="userSpaceOnUse" x="0" y="0" width="108" height="108">
<rect width="108" height="108" fill="#000"/>
${[0, 1, 2].map(i => {
        const y0 = FLOOR - 7 - i * 5, pts = []
        for (let x = 22; x <= 88; x += 2) pts.push([x, bend(x, y0)])
        return `<path d="${smooth(pts)}" fill="none" stroke="#fff" stroke-width="${f(1.5 - i * 0.25)}" stroke-linecap="round" opacity="${f(1 - i * 0.28)}"/>`
    }).join('')}
<g fill="#fff">${fig}</g>
<g ${FT}><path d="${head}" fill="none" stroke="#000" stroke-width=".8"/>
<path d="${head}" fill="#fff"/></g>
</mask></defs><rect width="108" height="108" mask="url(#${S}-mm)"/>`,
})
})()
