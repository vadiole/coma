;(() => {
const { f, seeded, grain, smooth } = ICONS.helpers
const RED = '#c8312a', RED_D = '#94241f', RED_L = '#e2553f'
const WHITE = '#f3ede2', WHITE_D = '#c9bfc4', WHITE_L = '#fff4e6'
const INK = '#2b2631', INK_L = '#4a4352'
const PX = 40, PW = 8, PT = 31, PB = 84
const HY = 57, BH = 15.6, TIP = 86.2, R = BH / 2
const CW = 27
const HORIZON = 77
const LX = 51.5, LY = 36, LR = 5
const rnd = seeded(31)

const boomTop = HY - R, boomBot = HY + R
const boomPath = `M${CW + 6} ${boomTop}H${f(TIP - R)}a${R} ${R} 0 0 1 0 ${BH}H${CW + 6}Z`
const bandX = [PX - 3, 50.5, 62, 73.5, TIP + 1]
let bands = ''
for (let i = 0; i < 4; i++) {
    const w = bandX[i + 1] - bandX[i]
    const col = i % 2 ? WHITE : RED, dk = i % 2 ? WHITE_D : RED_D, lt = i % 2 ? WHITE_L : RED_L
    bands += `<rect x="${bandX[i]}" y="${boomTop}" width="${f(w)}" height="${BH}" fill="${col}"/>`
    bands += `<rect x="${bandX[i]}" y="${f(boomBot - 4.4)}" width="${f(w)}" height="4.4" fill="${dk}"/>`
    bands += `<rect x="${bandX[i]}" y="${f(boomTop + 1.2)}" width="${f(w)}" height="2.2" fill="${lt}" opacity=".85"/>`
}

let dabs = ''
const skyDab = ['#9584ad', '#a08db3', '#8c7ba6']
for (let i = 0; i < 70; i++) {
    const x = rnd() * 112 - 2, y = rnd() * (HORIZON - 14) + 2
    dabs += `<ellipse cx="${f(x)}" cy="${f(y)}" rx="${f(5 + rnd() * 9)}" ry="${f(1.6 + rnd() * 2)}" fill="${skyDab[i % 3]}" opacity="${f(0.12 + rnd() * 0.12)}"/>`
}

const rough = (id, scale, seed) => `<filter id="${id}" x="-15%" y="-15%" width="130%" height="130%"><feTurbulence type="fractalNoise" baseFrequency=".2" numOctaves="2" seed="${seed}" result="w"/><feDisplacementMap in="SourceGraphic" in2="w" scale="${scale}" xChannelSelector="R" yChannelSelector="G" result="d1"/><feTurbulence type="fractalNoise" baseFrequency="1.2" numOctaves="2" seed="${seed + 3}" result="t"/><feDisplacementMap in="d1" in2="t" scale="${f(scale * 0.4)}" xChannelSelector="R" yChannelSelector="G" result="d"/><feTurbulence type="fractalNoise" baseFrequency="1.6 .4" numOctaves="3" seed="${seed + 5}" result="p"/><feColorMatrix in="p" values="0 0 0 0 0  0 0 0 0 0  0 0 0 0 0  0 0 0 -1.6 1" result="pa"/><feComposite in="pa" in2="d" operator="in" result="pm"/><feComposite in="d" in2="pm" operator="arithmetic" k1="0" k2="1" k3="-.12" k4="0"/></filter>`

const horizonEdge = smooth([[-4, HORIZON + 0.4], [20, HORIZON - 0.5], [46, HORIZON + 0.3], [72, HORIZON - 0.4], [112, HORIZON + 0.2]])

ICONS.add({
    slug: 'crossing', name: 'Crossing',
    note: 'A level-crossing barrier comes down, nothing passes, and it lifts the moment the train has gone, never before.',
    style: 'Opaque gouache illustration · signal red, white, dusky lilac sky, asphalt grey · a barrier boom across the frame',
    bg: `<defs>
<filter id="crossing-edge" x="-10%" y="-10%" width="120%" height="120%"><feTurbulence type="fractalNoise" baseFrequency=".25" numOctaves="2" seed="4"/><feDisplacementMap in="SourceGraphic" scale="1.6" xChannelSelector="R" yChannelSelector="G"/></filter>
<filter id="crossing-dab" x="-20%" y="-50%" width="140%" height="200%"><feGaussianBlur stdDeviation="1.4"/></filter>
</defs>
<rect width="108" height="108" fill="#9d8bb2"/>
<g filter="url(#crossing-dab)">${dabs}</g>
<path d="M-4 ${HORIZON - 15}C30 ${HORIZON - 16} 70 ${HORIZON - 14} 112 ${HORIZON - 15.5}V${HORIZON + 2}H-4Z" fill="#b59db6" filter="url(#crossing-edge)"/>
<path d="M-4 ${HORIZON - 7}C30 ${HORIZON - 8} 70 ${HORIZON - 6.5} 112 ${HORIZON - 7.5}V${HORIZON + 2}H-4Z" fill="#d4b0aa" filter="url(#crossing-edge)"/>
<g filter="url(#crossing-edge)"><path d="${horizonEdge}L112 112H-4Z" fill="#45414b"/>
<path d="M-4 ${HORIZON + 9}C40 ${HORIZON + 8} 70 ${HORIZON + 10} 112 ${HORIZON + 9}V112H-4Z" fill="#3b3841"/>
<path d="${horizonEdge}" stroke="#7a6f80" stroke-width="1" fill="none" opacity=".8"/></g>
${grain('crossing-grain', { dark: 0.13, light: 0.09, freq: 1.1 })}`,
    fg: `<defs>
${rough('crossing-paint', 1.2, 7)}
<radialGradient id="crossing-glow" cx="${LX}" cy="${LY}" r="12" gradientUnits="userSpaceOnUse"><stop offset="0" stop-color="#ff7048" stop-opacity=".55"/><stop offset=".5" stop-color="#ff7a55" stop-opacity=".18"/><stop offset="1" stop-color="#ff7a55" stop-opacity="0"/></radialGradient>
<clipPath id="crossing-boom"><path d="${boomPath}"/></clipPath>
<filter id="crossing-soft" x="-50%" y="-50%" width="200%" height="200%"><feGaussianBlur stdDeviation="1.1"/></filter>
</defs>
<path d="M${PX - 9} ${PB + 1.4}C${PX + 10} ${PB - 0.6} ${PX + 30} ${PB + 0.2} ${PX + 40} ${PB + 2}C${PX + 20} ${PB + 3.6} ${PX} ${PB + 3.8} ${PX - 9} ${PB + 2.8}Z" fill="#1d1a22" opacity=".55" filter="url(#crossing-soft)"/>
<circle cx="${LX}" cy="${LY}" r="12" fill="url(#crossing-glow)"/>
<g filter="url(#crossing-paint)">
<rect x="${PX - PW / 2}" y="${PT}" width="${PW}" height="${PB - PT}" rx="1" fill="${WHITE}"/>
<rect x="${PX + PW / 2 - 2.8}" y="${PT}" width="2.8" height="${PB - PT}" fill="${WHITE_D}"/>
<rect x="${PX - PW / 2 + 0.9}" y="${PT + 3}" width="1.4" height="${PB - PT - 6}" fill="${WHITE_L}"/>
<rect x="${PX - PW / 2}" y="${HY + R}" width="${PW}" height="3.4" fill="#7d7186" opacity=".55"/>
<path d="M${PX - PW / 2 - 1.2} ${PT + 0.6}h${PW + 2.4}l-1.2 -2.6h${-PW}z" fill="${INK}"/>
<path d="M${PX - PW / 2 - 3} ${PB + 1}h${PW + 6}l-1.4 -4h${-PW - 3.2}z" fill="${INK}"/>
<path d="M${PX - PW / 2 - 1.6} ${PB - 3}h${PW + 3.2}" stroke="${INK_L}" stroke-width=".8"/>
<path d="M${PX + PW / 2 - 0.4} ${LY - 2}h2.2l3 3v4h-5.2z" fill="${INK}"/><circle cx="${PX + PW / 2 + 1.1}" cy="${LY + 3}" r=".6" fill="#8b8095"/>
<circle cx="${LX}" cy="${LY}" r="${LR + 2.2}" fill="${INK}"/>
<path d="M${LX - LR - 2.8} ${LY - 0.4}a${LR + 2.8} ${LR + 2.8} 0 0 1 ${2 * LR + 5.6} 0h-1.4a${LR + 1.4} ${LR + 1.4} 0 0 0 ${-2 * LR - 2.8} 0z" fill="${INK}"/>
<circle cx="${LX}" cy="${LY}" r="${LR}" fill="${RED}"/>
<circle cx="${f(LX + 0.5)}" cy="${f(LY + 0.7)}" r="${f(LR * 0.68)}" fill="${RED_L}"/>
<circle cx="${f(LX - 1.3)}" cy="${f(LY - 1.3)}" r="${f(LR * 0.36)}" fill="#ffc09c"/>
<g clip-path="url(#crossing-boom)">
<rect x="${CW}" y="${boomTop}" width="${TIP - CW + 2}" height="${BH}" fill="${RED}"/>
${bands}
</g>
<rect x="${CW}" y="${HY - 7}" width="10" height="14" rx="2.2" fill="${INK}"/>
<rect x="${CW}" y="${HY + 3}" width="10" height="4" rx="1.6" fill="#1e1a23"/>
<rect x="${CW + 1.2}" y="${HY - 5.8}" width="7.6" height="1.5" rx=".75" fill="#6a6074"/>
<path d="M${CW + 3.4} ${HY - 7}v14M${CW + 6.6} ${HY - 7}v14" stroke="#1a1720" stroke-width=".7" opacity=".8"/>
<circle cx="${PX}" cy="${HY}" r="4.4" fill="${INK}"/>
<circle cx="${PX}" cy="${HY}" r="2.9" fill="#6f6577"/>
<circle cx="${f(PX - 0.7)}" cy="${f(HY - 0.7)}" r="1" fill="#b3a8b8"/>
</g>`,
    mono: `<defs><mask id="crossing-cut" maskUnits="userSpaceOnUse" x="0" y="0" width="108" height="108"><rect width="108" height="108" fill="#fff"/>
${[1, 3].map(i => `<rect x="${bandX[i] + 1.4}" y="${boomTop + 2.4}" width="${f(bandX[i + 1] - bandX[i] - 2.8)}" height="${BH - 4.8}" fill="#000"/>`).join('')}
<rect x="${CW + 10}" y="${HY - 9}" width="1.6" height="18" fill="#000"/>
<circle cx="${PX}" cy="${HY}" r="2.2" fill="#000"/>
<circle cx="${LX}" cy="${LY}" r="${LR}" fill="#000"/>
</mask></defs>
<g mask="url(#crossing-cut)">
<path d="${boomPath}"/>
<rect x="${PX - PW / 2}" y="${PT}" width="${PW}" height="${PB - PT}" rx="1"/>
<path d="M${PX - PW / 2 - 1.2} ${PT + 0.6}h${PW + 2.4}l-1.2 -2.6h${-PW}z"/>
<path d="M${PX + PW / 2 - 1} ${LY - 2}h2.6l3 3v4h-5.6z"/>
<circle cx="${LX}" cy="${LY}" r="${LR + 2.2}"/>
<rect x="${CW}" y="${HY - 7}" width="10" height="14" rx="2.2"/>
</g>
<path d="M${PX - PW / 2 - 3} ${PB + 1}h${PW + 6}l-1.4 -4h${-PW - 3.2}z"/>
<circle cx="${LX}" cy="${LY}" r="${f(LR - 2)}"/>`,
})
})()
