;(() => {
const { f, seeded, grain, poly, smooth } = ICONS.helpers
const S = 'one-light'
const WL = 64
const rnd = seeded(31)

const K = 1.4
const T = `transform="translate(54 ${WL}) scale(${K}) translate(-54 ${-WL})"`
const HX = 47.6, HW = 13, HT = 47.5, HB = 57.6, RP = 39.2, EV = 48.2
const WX = HX + 2.4, WY = 50.2, WW = 2.7, WH = 3.2
const LX = WX + WW / 2, LY = WY + WH / 2

const island = smooth([[29, WL + 0.4], [33, WL - 2], [38, WL - 3.8], [44, HB + 0.3], [50, HB - 0.4], [59, HB - 0.2], [64, WL - 4], [69, WL - 2], [75, WL - 0.6], [79, WL + 0.4]]) + `L79 ${WL + 1.2}L29 ${WL + 1.2}Z`
const LXs = 54 + (LX - 54) * K
const house = poly([[HX - 0.3, EV], [HX + HW / 2, RP], [HX + HW + 0.3, EV], [HX + HW, EV], [HX + HW, HB + 0.6], [HX, HB + 0.6], [HX, EV]])
const chim = poly([[HX + HW - 3.4, RP + 3.2], [HX + HW - 1.6, RP + 3.2], [HX + HW - 1.6, RP + 6.6], [HX + HW - 3.4, RP + 4.6]])
const tree = (() => {
    const bx = 38.8, by = WL - 3.5
    let d = `M${f(bx - 0.5)} ${f(by + 0.6)}L${f(bx - 0.25)} ${f(by - 10)}L${f(bx + 0.25)} ${f(by - 10)}L${f(bx + 0.5)} ${f(by + 0.6)}Z`
    const r = seeded(9)
    for (let i = 0; i < 7; i++) {
        const y = by - 3 - i * 1.1, side = i % 2 ? 1 : -1, len = 1.6 + r() * 2.2 - i * 0.12
        d += `M${f(bx)} ${f(y)}L${f(bx + side * len)} ${f(y - 1.4 - r())}L${f(bx + side * len * 0.9)} ${f(y - 1.1 - r() * 0.5)}L${f(bx)} ${f(y + 0.5)}Z`
    }
    return d
})()

let skyStrokes = ''
for (let i = 0; i < 70; i++) {
    const y = 6 + rnd() * 54, x = -10 + rnd() * 118, w = 12 + rnd() * 34
    const t = y / 60
    const col = t < .4 ? (rnd() < .5 ? '#1f3350' : '#2b3f5e') : t < .75 ? (rnd() < .5 ? '#4a5f78' : '#5d6f86') : (rnd() < .5 ? '#8a98a6' : '#a7aeb2')
    skyStrokes += `<ellipse cx="${f(x)}" cy="${f(y)}" rx="${f(w / 2)}" ry="${f(0.5 + rnd() * 1.6)}" fill="${col}" opacity="${f(0.08 + rnd() * 0.14)}" transform="rotate(${f(-2 + rnd() * 3)} ${f(x)} ${f(y)})"/>`
}

let waterStrokes = ''
for (let i = 0; i < 110; i++) {
    const t = Math.pow(rnd(), 1.3)
    const y = WL + 1 + t * 44, x = -10 + rnd() * 118
    const w = (5 + rnd() * 16) * (0.5 + t * 1.4), h = 0.18 + t * 0.6 * rnd()
    const col = rnd() < .55 ? (t < .3 ? '#7d8c9a' : '#3d4d62') : '#0a1220'
    waterStrokes += `<ellipse cx="${f(x)}" cy="${f(y)}" rx="${f(w / 2)}" ry="${f(h)}" fill="${col}" opacity="${f(0.1 + rnd() * 0.18)}"/>`
}

let column = ''
for (let i = 0; i < 26; i++) {
    const t = i / 25
    const y = WL + 1.6 + Math.pow(t, 1.15) * 30
    const w = 1.2 + t * 3.6 + rnd() * 1.6
    const dx = (rnd() - .5) * (0.6 + t * 1.6)
    const col = t < .3 ? '#ffe2a8' : t < .65 ? '#f5b46e' : '#d98a52'
    column += `<ellipse cx="${f(LXs + dx)}" cy="${f(y)}" rx="${f(w)}" ry="${f(0.28 + t * 0.32)}" fill="${col}" opacity="${f((0.95 - t * 0.7) * (0.6 + rnd() * 0.4))}"/>`
}

let monoCol = ''
const MC = [[WL + 4.2, 3.4, 1.5], [WL + 8, 4.8, 1.5], [WL + 12, 6, 1.6], [WL + 16.4, 7, 1.6], [WL + 21, 7.6, 1.6]]
MC.forEach(([y, w, h], i) => { monoCol += `<rect x="${f(LXs - w / 2 + (i % 2 ? .5 : -.4))}" y="${f(y)}" width="${f(w)}" height="${h}" rx="${f(h / 2)}" fill="#000"/>` })

ICONS.add({
    slug: S,
    name: 'One light',
    note: 'Across black water in the fog, one house is asleep except for a single window: far away, out of reach, and still on.',
    style: 'Tonalist nocturne after Whistler · slate blue fog, black water, one amber window · small island house centred above its long reflection',
    bg: `<defs>
<linearGradient id="${S}-sky" x1="0" y1="0" x2="0" y2="${WL}" gradientUnits="userSpaceOnUse">
<stop offset="0" stop-color="#0d1828"/><stop offset=".3" stop-color="#1c2c44"/><stop offset=".62" stop-color="#3e5068"/><stop offset=".86" stop-color="#76848f"/><stop offset="1" stop-color="#9aa2a6"/></linearGradient>
<linearGradient id="${S}-water" x1="0" y1="${WL}" x2="0" y2="108" gradientUnits="userSpaceOnUse">
<stop offset="0" stop-color="#5f6c78"/><stop offset=".08" stop-color="#34425a"/><stop offset=".35" stop-color="#18233a"/><stop offset=".7" stop-color="#0b1222"/><stop offset="1" stop-color="#05080f"/></linearGradient>
<radialGradient id="${S}-glow" gradientUnits="userSpaceOnUse" cx="${LX}" cy="${LY + 2}" r="40" gradientTransform="translate(${LX} ${LY}) scale(1.25 .8) translate(${-LX} ${-LY})">
<stop offset="0" stop-color="#e8b47c" stop-opacity=".42"/><stop offset=".25" stop-color="#b08a74" stop-opacity=".2"/><stop offset=".6" stop-color="#6a7080" stop-opacity=".06"/><stop offset="1" stop-color="#6a7080" stop-opacity="0"/></radialGradient>
<filter id="${S}-fog" x="0" y="0" width="100%" height="100%"><feTurbulence type="fractalNoise" baseFrequency="0.018 0.09" numOctaves="4" seed="7"/><feColorMatrix values="0 0 0 0 .7 0 0 0 0 .74 0 0 0 0 .78 0 0 0 2.2 -1.05"/></filter>
<linearGradient id="${S}-fogfade" x1="0" y1="0" x2="0" y2="1"><stop offset="0" stop-color="#fff" stop-opacity=".15"/><stop offset=".35" stop-color="#fff" stop-opacity=".4"/><stop offset=".56" stop-color="#fff" stop-opacity=".95"/><stop offset=".62" stop-color="#fff" stop-opacity=".6"/><stop offset=".75" stop-color="#fff" stop-opacity="0"/></linearGradient>
<mask id="${S}-fogm" maskUnits="userSpaceOnUse" x="0" y="0" width="108" height="108"><rect width="108" height="108" fill="url(#${S}-fogfade)"/></mask>
<linearGradient id="${S}-band" x1="0" y1="${WL - 9}" x2="0" y2="${WL + 4}" gradientUnits="userSpaceOnUse"><stop offset="0" stop-color="#b9bfc0" stop-opacity="0"/><stop offset=".6" stop-color="#b9bfc0" stop-opacity=".4"/><stop offset=".78" stop-color="#c8c8c0" stop-opacity=".42"/><stop offset="1" stop-color="#b9bfc0" stop-opacity="0"/></linearGradient>
<filter id="${S}-brush" x="-10%" y="-10%" width="120%" height="120%"><feTurbulence type="fractalNoise" baseFrequency="0.05 0.2" numOctaves="3" seed="4"/><feDisplacementMap in="SourceGraphic" scale="3" xChannelSelector="R" yChannelSelector="G"/><feGaussianBlur stdDeviation=".4"/></filter>
<filter id="${S}-ripple" x="-10%" y="-10%" width="120%" height="120%"><feTurbulence type="fractalNoise" baseFrequency="0.02 0.5" numOctaves="2" seed="13"/><feDisplacementMap in="SourceGraphic" scale="2.4" xChannelSelector="R" yChannelSelector="G"/><feGaussianBlur stdDeviation=".5 .2"/></filter>
<filter id="${S}-b2" x="-30%" y="-30%" width="160%" height="160%"><feGaussianBlur stdDeviation="1.2 .8"/></filter>
<filter id="${S}-canvas" x="0" y="0" width="100%" height="100%"><feTurbulence type="fractalNoise" baseFrequency="0.04 0.7" numOctaves="3" seed="21"/><feColorMatrix values="0 0 0 0 .8 0 0 0 0 .82 0 0 0 0 .86 0 0 0 1.4 -.78"/></filter>
<radialGradient id="${S}-vig" cx=".5" cy=".5" r=".72"><stop offset=".6" stop-color="#000" stop-opacity="0"/><stop offset="1" stop-color="#000" stop-opacity=".45"/></radialGradient>
</defs>
<rect width="108" height="108" fill="url(#${S}-sky)"/>
<g filter="url(#${S}-brush)">${skyStrokes}</g>
<g mask="url(#${S}-fogm)"><rect width="108" height="${WL + 2}" filter="url(#${S}-fog)" opacity=".55"/></g>
<path d="${smooth([[-4, WL - 1], [10, WL - 3.4], [20, WL - 2.2], [30, WL - 1.4]])}L30 ${WL}L-4 ${WL}Z" fill="#4c5a6a" opacity=".55" filter="url(#${S}-b2)"/>
<path d="${smooth([[80, WL - 0.8], [92, WL - 2.8], [104, WL - 1.8], [112, WL - 2.4]])}L112 ${WL}L80 ${WL}Z" fill="#4c5a6a" opacity=".5" filter="url(#${S}-b2)"/>
<rect y="${WL - 9}" width="108" height="13" fill="url(#${S}-band)"/>
<rect y="${WL}" width="108" height="${108 - WL}" fill="url(#${S}-water)"/>
<g filter="url(#${S}-ripple)">${waterStrokes}</g>
<g filter="url(#${S}-ripple)" transform="translate(0 ${2 * WL}) scale(1 -1)"><g ${T}><path d="${island}" fill="#141c2a" opacity=".35"/><path d="${house}" fill="#0e1420" opacity=".4"/></g></g>
<rect width="108" height="108" fill="url(#${S}-glow)"/>
<rect width="108" height="108" fill="url(#${S}-vig)"/>
<rect width="108" height="108" filter="url(#${S}-canvas)" opacity=".07"/>
${grain(`${S}-grain`, { dark: 0.12, light: 0.06, freq: 1.3, seed: 4 })}`,
    fg: `<defs>
<linearGradient id="${S}-isl" x1="0" y1="${HB - 2}" x2="0" y2="${WL + 1}" gradientUnits="userSpaceOnUse"><stop offset="0" stop-color="#1a2232"/><stop offset="1" stop-color="#2c3646"/></linearGradient>
<linearGradient id="${S}-wall" x1="${HX}" y1="0" x2="${HX + HW}" y2="0" gradientUnits="userSpaceOnUse"><stop offset="0" stop-color="#121926"/><stop offset=".6" stop-color="#1a2232"/><stop offset="1" stop-color="#2a2a32"/></linearGradient>
<radialGradient id="${S}-halo" gradientUnits="userSpaceOnUse" cx="${LX}" cy="${LY}" r="9"><stop offset="0" stop-color="#ffd696" stop-opacity=".75"/><stop offset=".3" stop-color="#f0a860" stop-opacity=".3"/><stop offset="1" stop-color="#f0a860" stop-opacity="0"/></radialGradient>
<radialGradient id="${S}-pane" gradientUnits="userSpaceOnUse" cx="${LX - 0.3}" cy="${LY + 0.4}" r="2.4"><stop offset="0" stop-color="#fff6dc"/><stop offset=".55" stop-color="#ffd48a"/><stop offset="1" stop-color="#f09a4c"/></radialGradient>
<filter id="${S}-edge" x="-20%" y="-20%" width="140%" height="140%"><feTurbulence type="fractalNoise" baseFrequency="0.45" numOctaves="2" seed="8"/><feDisplacementMap in="SourceGraphic" scale=".55" xChannelSelector="R" yChannelSelector="G"/><feGaussianBlur stdDeviation=".22"/></filter>
<filter id="${S}-rip" x="-60%" y="-10%" width="220%" height="120%"><feTurbulence type="fractalNoise" baseFrequency="0.04 0.6" numOctaves="2" seed="17"/><feDisplacementMap in="SourceGraphic" scale="1.6" xChannelSelector="R" yChannelSelector="G"/><feGaussianBlur stdDeviation=".35 .15"/></filter>
<filter id="${S}-bl" x="-60%" y="-60%" width="220%" height="220%"><feGaussianBlur stdDeviation=".35"/></filter>
<filter id="${S}-mist" x="-20%" y="-100%" width="140%" height="300%"><feGaussianBlur stdDeviation="1.4 .7"/></filter>
<linearGradient id="${S}-veil" x1="0" y1="${RP}" x2="0" y2="${WL}" gradientUnits="userSpaceOnUse"><stop offset="0" stop-color="#8e989e" stop-opacity=".12"/><stop offset=".7" stop-color="#8e989e" stop-opacity=".2"/><stop offset="1" stop-color="#b4b8b4" stop-opacity=".3"/></linearGradient>
</defs>
<g ${T}>
<g filter="url(#${S}-edge)">
<path d="${island}" fill="url(#${S}-isl)"/>
<path d="${tree}" fill="#161e2c"/>
<path d="${chim}" fill="#121926"/>
<path d="${house}" fill="url(#${S}-wall)"/>
<path d="M${HX - 0.3} ${EV}L${HX + HW / 2} ${RP}L${HX + HW + 0.3} ${EV}" fill="none" stroke="#6e7886" stroke-width=".35" opacity=".5"/>
</g>
<path d="M26 ${WL - 3}H82V${WL + 1}H26Z" fill="url(#${S}-veil)" filter="url(#${S}-mist)"/>
<circle cx="${LX}" cy="${LY}" r="9" fill="url(#${S}-halo)"/>
<rect x="${WX - 0.35}" y="${WY - 0.35}" width="${WW + 0.7}" height="${WH + 0.7}" fill="#ffc070" opacity=".55" filter="url(#${S}-bl)"/>
<rect x="${WX}" y="${WY}" width="${WW}" height="${WH}" fill="url(#${S}-pane)" filter="url(#${S}-edge)"/>
<path d="M${f(LX)} ${WY + 0.2}V${WY + WH - 0.2}M${WX + 0.2} ${f(LY - 0.2)}H${WX + WW - 0.2}" stroke="#7a4a2c" stroke-width=".28" opacity=".55"/>
<path d="M${WX - 0.2} ${WY + WH + 0.5}H${WX + WW + 0.2}" stroke="#ffc884" stroke-width=".3" opacity=".35"/>
</g>
<g filter="url(#${S}-rip)">${column}</g>`,
    mono: `<defs><mask id="${S}-mm" maskUnits="userSpaceOnUse" x="0" y="0" width="108" height="108">
<rect width="108" height="108" fill="#000"/>
<g ${T}>
<path d="${island}" fill="#fff"/>
<path d="${tree}" fill="#fff"/>
<path d="${chim}" fill="#fff"/>
<path d="${house}" fill="#fff"/>
<rect x="${WX - 0.4}" y="${WY - 0.4}" width="${WW + 0.8}" height="${WH + 0.8}" fill="#000"/>
<rect x="18" y="${WL + 1.2}" width="76" height="3" fill="#000"/>
</g>
${monoCol.replace(/#000/g, '#fff')}
</mask></defs><rect width="108" height="108" mask="url(#${S}-mm)"/>`,
})
})()
