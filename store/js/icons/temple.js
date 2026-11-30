;(() => {
const { f, seeded, grain, poly, smooth } = ICONS.helpers
const rnd = seeded(7)

const CX = 54
const BASE = 64.5
const S1 = { x: 34.5, w: 39, y: 62.2, h: 2.6 }
const S2 = { x: 36.5, w: 35, y: 60, h: 2.4 }
const S3 = { x: 38.5, w: 31, y: 58.2, h: 2 }
const COL_TOP = 41.2, COL_BOT = 58.2, COL_W = 3.2
const COLS = [42, 48.6, 59.4, 66]
const ARCH = { x: 38, w: 32, y: 37.6, h: 3.6 }
const PED = [[37, 37.8], [71, 37.8], [54, 28.6]]
const DOOR = { x: 51.6, y: 45.6, w: 4.8, h: 12.6 }
const doorArch = (g = 0) => {
    const x = DOOR.x - g, w = DOOR.w + g * 2, y = DOOR.y - g, h = DOOR.h + g, r = w / 2
    return `M${f(x)} ${f(y + h)}V${f(y + r)}A${f(r)} ${f(r)} 0 0 1 ${f(x + w)} ${f(y + r)}V${f(y + h)}Z`
}
const rect = (o, extra = '') => `<rect x="${f(o.x)}" y="${f(o.y)}" width="${f(o.w)}" height="${f(o.h)}" ${extra}/>`

let stars = ''
for (let i = 0; i < 46; i++) {
    const x = rnd() * 108, y = rnd() * 48
    const r = 0.12 + rnd() * rnd() * 0.45
    stars += `<circle cx="${f(x)}" cy="${f(y)}" r="${f(r)}" fill="#dfe6ff" opacity="${f((0.15 + rnd() * 0.55) * (1 - y / 60))}"/>`
}

let skyStrokes = ''
const skyTones = ['#1b2446', '#253158', '#121a36', '#2d3a63', '#3a4874', '#18213f']
for (let i = 0; i < 150; i++) {
    const y = rnd() * 60, x = -10 + rnd() * 120, len = 6 + rnd() * 16
    const pts = []
    for (let k = 0; k <= 4; k++) pts.push([x + (len * k) / 4, y + Math.sin(k * 1.3 + i) * 0.5 + (k - 2) * (rnd() - 0.5) * 0.6])
    const tone = skyTones[Math.floor(rnd() * skyTones.length)]
    skyStrokes += `<path d="${smooth(pts)}" fill="none" stroke="${y > 40 && rnd() < 0.5 ? '#45557f' : tone}" stroke-width="${f(0.8 + rnd() * 2.2)}" stroke-linecap="round" opacity="${f(0.16 + rnd() * 0.3)}"/>`
}

const ridge = (y0, amp, seed, n = 14) => {
    const r = seeded(seed), pts = []
    for (let i = 0; i <= n; i++) pts.push([-6 + (120 * i) / n, y0 + Math.sin(i * 0.9 + seed) * amp + (r() - 0.5) * amp])
    return smooth(pts) + 'L114 114L-6 114Z'
}

const risePts = [[-6, 70], [10, 69], [24, 66.5], [36, 64.6], [54, 63.6], [72, 64.6], [84, 66.6], [98, 69.4], [114, 70.5]]
const rise = smooth(risePts) + 'L114 114L-6 114Z'

const blades = (n, y0, y1, hMin, hMax, tones, seed, wMin, wMax, oMin, oMax) => {
    const r = seeded(seed)
    let s = ''
    for (let i = 0; i < n; i++) {
        const x = -4 + r() * 116, y = y0 + r() * (y1 - y0)
        const h = hMin + r() * (hMax - hMin), lean = (r() - 0.45) * h * 0.45
        const w = wMin + r() * (wMax - wMin)
        const d = `M${f(x - w)} ${f(y)}Q${f(x + lean * 0.3)} ${f(y - h * 0.6)} ${f(x + lean)} ${f(y - h)}Q${f(x + lean * 0.3 + w * 0.5)} ${f(y - h * 0.55)} ${f(x + w)} ${f(y)}Z`
        s += `<path d="${d}" fill="${tones[Math.floor(r() * tones.length)]}" opacity="${f(oMin + r() * (oMax - oMin))}"/>`
    }
    return s
}

const seedHeads = (() => {
    const r = seeded(44)
    let o = ''
    for (let i = 0; i < 26; i++) {
        const x = r() * 108, y = 66 + r() * 12, h = 2.2 + r() * 2, a = (r() - 0.5) * 30
        o += `<g transform="rotate(${f(a)} ${f(x)} ${f(y + h)})"><path d="M${f(x)} ${f(y + h + 6)}L${f(x)} ${f(y + h)}" stroke="#0c1226" stroke-width=".35"/><ellipse cx="${f(x)}" cy="${f(y + h / 2)}" rx=".55" ry="${f(h / 2)}" fill="#0c1226"/></g>`
    }
    return o
})()

const crestTufts = (() => {
    const r = seeded(52), crest = x => 64.2 + Math.pow(Math.abs(x - 54) / 26, 2) * 6.2
    let o = ''
    for (let i = 0; i < 70; i++) {
        const x = 20 + r() * 68
        if (Math.abs(x - 54) < 18) continue
        const y = crest(x) - 0.4, h = 1.6 + r() * 3, lean = (r() - 0.5) * 1.6
        o += `<path d="M${f(x - 0.3)} ${f(y)}Q${f(x + lean * 0.3)} ${f(y - h * 0.6)} ${f(x + lean)} ${f(y - h)}Q${f(x + lean * 0.3 + 0.15)} ${f(y - h * 0.5)} ${f(x + 0.3)} ${f(y)}Z" fill="#141c38" opacity="${f(0.6 + r() * 0.4)}"/>`
    }
    return o
})()

const warmTips = (() => {
    const r = seeded(31)
    let s = ''
    for (let i = 0; i < 16; i++) {
        const x = 42 + r() * 24, y = 66 + r() * 3
        const h = 1 + r() * 2, lean = (r() - 0.5) * 2
        const dist = Math.abs(x - CX) / 24
        s += `<path d="M${f(x)} ${f(y)}q${f(lean * 0.4)} ${f(-h * 0.6)} ${f(lean)} ${f(-h)}" fill="none" stroke="#d99a5c" stroke-width=".3" stroke-linecap="round" opacity="${f((0.1 + r() * 0.22) * Math.max(0, 1 - dist * 1.3))}"/>`
    }
    return s
})()

const templeShape = (opts = '') => `
<path d="${poly(PED)}" ${opts}/>
${rect(ARCH, opts)}
${COLS.map(cx => `<rect x="${f(cx - COL_W / 2)}" y="${COL_TOP}" width="${COL_W}" height="${f(COL_BOT - COL_TOP)}" ${opts}/>`).join('')}
${rect(S3, opts)}${rect(S2, opts)}${rect(S1, opts)}`

let stone = ''
for (let i = 0; i < 90; i++) {
    const x = 35 + rnd() * 38, y = 29 + rnd() * 35
    stone += `<rect x="${f(x)}" y="${f(y)}" width="${f(0.6 + rnd() * 2)}" height="${f(0.3 + rnd() * 0.5)}" fill="${rnd() < 0.5 ? '#8794bd' : '#0c1124'}" opacity="${f(0.08 + rnd() * 0.14)}"/>`
}

ICONS.add({
    slug: 'temple',
    name: 'Temple',
    note: 'Far off across dark grass, one doorway is lit: the quiet place you go, and the light that says it ends.',
    style: 'Tonal oil sketch, nocturne · ink blue, slate, one amber doorway · small portico on a rise, centred',
    bg: `<defs>
<linearGradient id="temple-sky" x1="0" y1="0" x2="0" y2="1">
<stop offset="0" stop-color="#070a1c"/><stop offset=".35" stop-color="#121a38"/><stop offset=".58" stop-color="#26335c"/><stop offset=".66" stop-color="#3b4a76"/><stop offset=".75" stop-color="#1c2544"/><stop offset="1" stop-color="#090d1c"/></linearGradient>
<radialGradient id="temple-haze" cx="54" cy="60" r="42" gradientUnits="userSpaceOnUse" gradientTransform="translate(0 60) scale(1 .45) translate(0 -60)"><stop offset="0" stop-color="#5a6a98" stop-opacity=".55"/><stop offset="1" stop-color="#5a6a98" stop-opacity="0"/></radialGradient>
<radialGradient id="temple-vig" cx="54" cy="52" r="64" gradientUnits="userSpaceOnUse"><stop offset=".55" stop-color="#03050e" stop-opacity="0"/><stop offset="1" stop-color="#03050e" stop-opacity=".7"/></radialGradient>
<linearGradient id="temple-far" x1="0" y1="0" x2="0" y2="1"><stop offset="0" stop-color="#3e4d78"/><stop offset="1" stop-color="#26315a"/></linearGradient>
<linearGradient id="temple-mid" x1="0" y1="0" x2="0" y2="1"><stop offset="0" stop-color="#28345c"/><stop offset="1" stop-color="#151d3a"/></linearGradient>
<linearGradient id="temple-field" x1="0" y1="0" x2="0" y2="1"><stop offset="0" stop-color="#1a2342"/><stop offset=".4" stop-color="#0f162c"/><stop offset="1" stop-color="#060914"/></linearGradient>
<filter id="temple-paint" x="-5%" y="-5%" width="110%" height="110%"><feTurbulence type="fractalNoise" baseFrequency="0.14 0.3" numOctaves="3" seed="5" result="n"/><feDisplacementMap in="SourceGraphic" in2="n" scale="2.6" xChannelSelector="R" yChannelSelector="G" result="d"/><feGaussianBlur in="d" stdDeviation=".35"/></filter>
<filter id="temple-soft" x="-20%" y="-20%" width="140%" height="140%"><feGaussianBlur stdDeviation="2.2"/></filter>
<filter id="temple-cloud" x="0" y="0" width="100%" height="100%"><feTurbulence type="fractalNoise" baseFrequency="0.018 0.07" numOctaves="4" seed="11"/><feColorMatrix values="0 0 0 0 .42 0 0 0 0 .48 0 0 0 0 .68 0 0 0 1.8 -.95"/></filter>
<filter id="temple-canvas" x="0" y="0" width="100%" height="100%"><feTurbulence type="fractalNoise" baseFrequency="0.5 1.6" numOctaves="2" seed="3"/><feColorMatrix values="0 0 0 0 .5 0 0 0 0 .55 0 0 0 0 .75 0 0 0 1.4 -.7"/></filter>
</defs>
<rect width="108" height="108" fill="url(#temple-sky)"/>
<rect width="108" height="62" filter="url(#temple-cloud)" opacity=".35"/>
<g filter="url(#temple-paint)">${skyStrokes}</g>
${stars}
<rect width="108" height="108" fill="url(#temple-haze)"/>
<g filter="url(#temple-paint)">
<path d="${ridge(60, 1.4, 3, 10)}" fill="url(#temple-far)" opacity=".8"/>
<path d="${ridge(64.5, 1.2, 8, 12)}" fill="url(#temple-mid)"/>
</g>
<ellipse cx="54" cy="70" rx="70" ry="6" fill="#4a5a88" opacity=".45" filter="url(#temple-soft)"/>
<g filter="url(#temple-paint)">
<path d="${ridge(76, 1.5, 14, 10)}" fill="url(#temple-field)"/>
${blades(120, 70, 80, 3, 6, ['#1f2a4e', '#18213f', '#2a3660'], 12, 0.3, 0.7, 0.3, 0.7)}
${blades(150, 80, 104, 8, 22, ['#0b1124', '#101830', '#16203e', '#070b18'], 19, 0.45, 1.1, 0.7, 1)}
</g>
${seedHeads}
<rect width="108" height="108" fill="url(#temple-vig)"/>
<rect width="108" height="108" filter="url(#temple-canvas)" opacity=".05"/>
${grain('temple-grain', { dark: 0.14, light: 0.07, freq: 1.1, seed: 4 })}`,
    fg: `<defs>
<linearGradient id="temple-stone" x1="0" y1="0" x2="0" y2="1"><stop offset="0" stop-color="#4c5a86"/><stop offset=".5" stop-color="#36426b"/><stop offset="1" stop-color="#242e50"/></linearGradient>
<linearGradient id="temple-cella" x1="0" y1="0" x2="0" y2="1"><stop offset="0" stop-color="#121830"/><stop offset="1" stop-color="#1b2342"/></linearGradient>
<radialGradient id="temple-glow" cx="54" cy="54" r="22" gradientUnits="userSpaceOnUse"><stop offset="0" stop-color="#ffb860" stop-opacity=".55"/><stop offset=".3" stop-color="#f08a3a" stop-opacity=".22"/><stop offset="1" stop-color="#c05a2a" stop-opacity="0"/></radialGradient>
<linearGradient id="temple-door" x1="0" y1="0" x2="0" y2="1"><stop offset="0" stop-color="#ffe7b0"/><stop offset=".55" stop-color="#ffc874"/><stop offset="1" stop-color="#ff9d48"/></linearGradient>
<linearGradient id="temple-spill" x1="0" y1="0" x2="0" y2="1"><stop offset="0" stop-color="#ffb35e" stop-opacity=".7"/><stop offset="1" stop-color="#ff8d3a" stop-opacity="0"/></linearGradient>
<filter id="temple-edge" x="-10%" y="-10%" width="120%" height="120%"><feTurbulence type="fractalNoise" baseFrequency="0.35 0.5" numOctaves="2" seed="9" result="n"/><feDisplacementMap in="SourceGraphic" in2="n" scale=".6" xChannelSelector="R" yChannelSelector="G" result="d"/><feGaussianBlur in="d" stdDeviation=".22"/></filter>
<filter id="temple-bloom" x="-60%" y="-60%" width="220%" height="220%"><feGaussianBlur stdDeviation="1.6"/></filter>
<filter id="temple-bloom2" x="-60%" y="-60%" width="220%" height="220%"><feGaussianBlur stdDeviation=".6"/></filter>
<linearGradient id="temple-mound" x1="0" y1="0" x2="0" y2="1"><stop offset="0" stop-color="#1d2748"/><stop offset=".5" stop-color="#141c38" stop-opacity=".9"/><stop offset="1" stop-color="#101830" stop-opacity="0"/></linearGradient>
<filter id="temple-moundf" x="-10%" y="-30%" width="120%" height="160%"><feTurbulence type="fractalNoise" baseFrequency="0.25 0.6" numOctaves="2" seed="21" result="n"/><feDisplacementMap in="SourceGraphic" in2="n" scale="2.2" xChannelSelector="R" yChannelSelector="G" result="d"/><feGaussianBlur in="d" stdDeviation=".45"/></filter>
<filter id="temple-mist" x="-20%" y="-50%" width="140%" height="200%"><feGaussianBlur stdDeviation="1.4"/></filter>
<clipPath id="temple-clip">${templeShape()}<rect x="40" y="${COL_TOP}" width="28" height="${f(COL_BOT - COL_TOP)}"/></clipPath>
</defs>
<circle cx="54" cy="52" r="22" fill="url(#temple-glow)"/>
<g filter="url(#temple-edge)">
<rect x="40.5" y="${COL_TOP}" width="27" height="${f(COL_BOT - COL_TOP)}" fill="url(#temple-cella)"/>
${templeShape('fill="url(#temple-stone)"')}
<g clip-path="url(#temple-clip)">
${stone}
<path d="M37 37.8L54 28.6L71 37.8" fill="none" stroke="#8f9cc8" stroke-width=".7" opacity=".55"/>
<rect x="38" y="${ARCH.y + ARCH.h - 0.7}" width="32" height=".7" fill="#0d1226" opacity=".7"/>
<rect x="38.5" y="${COL_TOP}" width="31" height="1.2" fill="#0d1226" opacity=".55"/>
${COLS.map(cx => `<rect x="${f(cx - COL_W / 2)}" y="${COL_TOP}" width=".9" height="${f(COL_BOT - COL_TOP)}" fill="#8592c0" opacity=".28"/><rect x="${f(cx + COL_W / 2 - 1)}" y="${COL_TOP}" width="1" height="${f(COL_BOT - COL_TOP)}" fill="#0b1022" opacity=".45"/>`).join('')}
<rect x="${f(COLS[1] + COL_W / 2 - 1.1)}" y="${COL_TOP + 3}" width="1.1" height="${f(COL_BOT - COL_TOP - 3)}" fill="#e6964f" opacity=".3"/>
<rect x="${f(COLS[2] - COL_W / 2)}" y="${COL_TOP + 3}" width="1.1" height="${f(COL_BOT - COL_TOP - 3)}" fill="#e6964f" opacity=".3"/>
${[S3, S2, S1].map(s => `<rect x="${f(s.x)}" y="${f(s.y)}" width="${f(s.w)}" height=".55" fill="#7d8ab6" opacity=".45"/>`).join('')}
<path d="M${f(DOOR.x - 0.4)} ${S3.y}L${f(DOOR.x + DOOR.w + 0.4)} ${S3.y}L${f(DOOR.x + DOOR.w + 5)} ${BASE}L${f(DOOR.x - 5)} ${BASE}Z" fill="url(#temple-spill)" opacity=".85"/>
</g>
</g>
<path d="${doorArch(1.4)}" fill="#ff9a44" opacity=".75" filter="url(#temple-bloom)"/>
<path d="${doorArch(0)}" fill="url(#temple-door)" filter="url(#temple-bloom2)"/>
<path d="${doorArch(-1.1)}" fill="#fff6dc" opacity=".8" filter="url(#temple-bloom2)"/>
<path d="${smooth([[16, 76], [28, 70], [38, 65.4], [54, 64.2], [70, 65.4], [80, 70], [92, 76]])}L92 80L16 80Z" fill="url(#temple-mound)" filter="url(#temple-moundf)"/>
<path d="M${f(DOOR.x - 4.6)} ${BASE}L${f(DOOR.x + DOOR.w + 4.6)} ${BASE}L${f(DOOR.x + DOOR.w + 9)} 71L${f(DOOR.x - 9)} 71Z" fill="url(#temple-spill)" opacity=".35" filter="url(#temple-mist)"/>
<ellipse cx="54" cy="64.6" rx="21" ry="1.2" fill="#6272a4" opacity=".35" filter="url(#temple-mist)"/>
<g filter="url(#temple-edge)">${crestTufts}</g>
${warmTips}`,
    mono: `<defs><mask id="temple-mmask" maskUnits="userSpaceOnUse" x="0" y="0" width="108" height="108">
<rect width="108" height="108" fill="#000"/>
${templeShape('fill="#fff"')}
<rect x="40.5" y="${COL_TOP}" width="27" height="${f(COL_BOT - COL_TOP)}" fill="#fff" opacity=".35"/>
<path d="${doorArch(0.8)}" fill="#000"/>
<path d="${doorArch(0)}" fill="#fff"/>
</mask></defs><rect width="108" height="108" mask="url(#temple-mmask)"/>`,
})
})()
