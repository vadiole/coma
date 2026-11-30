;(() => {
const { f, seeded, grain, poly } = ICONS.helpers

const card = '#1d6a44', cardInk = '#14512f', red = '#d3232c', key = '#16120f', white = '#f3ecd9'
const foil = '#c3c8cd', foilHi = '#eef1f3', foilLo = '#868d95'
const regR = 'translate(.45 .3)', regF = 'translate(-.25 .2)', regW = 'translate(.2 -.25)'

const rr = (x, y, w, h, r) => `M${f(x + r)} ${f(y)}H${f(x + w - r)}Q${f(x + w)} ${f(y)} ${f(x + w)} ${f(y + r)}V${f(y + h - r)}Q${f(x + w)} ${f(y + h)} ${f(x + w - r)} ${f(y + h)}H${f(x + r)}Q${f(x)} ${f(y + h)} ${f(x)} ${f(y + h - r)}V${f(y + r)}Q${f(x)} ${f(y)} ${f(x + r)} ${f(y)}Z`

const L = 34, R = 66, CX = 50, TOP = 20, SH = 33, BOT = 70
const cab = `M${L} ${SH}C${L} 24.5 ${CX - 9} ${TOP} ${CX} ${TOP}C${CX + 9} ${TOP} ${R} 24.5 ${R} ${SH}V${BOT}H${L}Z`
const crownIn = `M38 31.2C38 26.4 43 23.6 ${CX} 23.6C57 23.6 62 26.4 62 31.2Z`
const plinth = rr(31, 70, 38, 6.2, 1.2)
const BZ = [37, 35, 26, 16.4], WN = [39, 37, 22, 12.4]
const rw = (WN[2] - 2) / 3
const reels = [0, 1, 2].map(i => WN[0] + i * (rw + 1))
const COIN = [44.4, 53.8, 11.2, 6]
const TRAY = [39, 62.4, 22, 6]
const HUB = [64.2, 39.6, 7.6, 11.8]

const B0 = [37.4, 86.6], B1 = [67, 81.8], BALL = [72.8, 81], BR = 5.7
const len = Math.hypot(B1[0] - B0[0], B1[1] - B0[1])
const ux = (B1[0] - B0[0]) / len, uy = (B1[1] - B0[1]) / len, nx = -uy, ny = ux, HW = 2.3
const at = (s, t) => [B0[0] + ux * s + nx * t, B0[1] + uy * s + ny * t]
const jag = [[0.9, -HW], [-0.5, -0.9], [0.6, -0.2], [-0.8, 0.5], [0.3, 1.1], [-0.2, HW]]
const shaft = poly([at(len, -HW), ...jag.map(([s, t]) => at(s, t)), at(len, HW)])
const shards = [[at(-2.6, 3.4), at(-0.9, 3.7), at(-1.2, 4.3), at(-2.9, 4.1)], [at(-4.6, -0.6), at(-3.6, -0.2), at(-3.9, 0.9)]].map(p => poly(p))

const hatch = (x0, x1, y0, y1, step, slope = 0) => {
    let d = ''
    for (let y = y0; y <= y1 + 0.01; y += step) d += `M${f(x0)} ${f(y)}L${f(x1)} ${f(y + slope)}`
    return d
}
const vhatch = (x0, x1, y0, y1, step) => {
    let d = ''
    for (let x = x0; x <= x1 + 0.01; x += step) d += `M${f(x)} ${f(y0)}V${f(y1)}`
    return d
}
const rivet = (x, y, r = 0.55) => `<circle cx="${f(x)}" cy="${f(y)}" r="${r}" fill="${foilLo}"/><circle cx="${f(x - r * 0.3)}" cy="${f(y - r * 0.3)}" r="${f(r * 0.45)}" fill="${foilHi}"/>`
const rivetsIn = ([x, y, w, h], m) => [[x + m, y + m], [x + w - m, y + m], [x + m, y + h - m], [x + w - m, y + h - m]]

const rnd = seeded(11)
let fibres = ''
for (let i = 0; i < 320; i++) {
    const x = rnd() * 108, y = rnd() * 108, a = rnd() * Math.PI, l = 0.5 + rnd() * 1.6
    fibres += `<path d="M${f(x)} ${f(y)}l${f(Math.cos(a) * l)} ${f(Math.sin(a) * l)}" stroke="${rnd() < 0.55 ? '#5fa47c' : '#0b3a22'}" stroke-width=".2" opacity="${f(0.25 + rnd() * 0.35)}"/>`
}
let lattice = ''
for (let k = -108; k <= 216; k += 12) lattice += `M${k} 0L${k + 108} 108M${k} 108L${k + 108} 0`
let pips = ''
for (let i = -1; i <= 10; i++) for (let j = -1; j <= 10; j++) {
    const cx = i * 12 + 6, cy = j * 12
    if ((i + j) % 2 === 0) pips += `M${cx} ${f(cy - 1.6)}L${f(cx + 1.1)} ${cy}L${cx} ${f(cy + 1.6)}L${f(cx - 1.1)} ${cy}Z`
}

const foilFill = (d, id) => `<path d="${d}" fill="url(#one-armed-foil)"/><path d="${d}" fill="url(#one-armed-foilgrain)" opacity=".5"/>`

const fg = `<defs>
<linearGradient id="one-armed-foil" x1="0" y1="0" x2="1" y2="1"><stop offset="0" stop-color="${foilHi}"/><stop offset=".34" stop-color="${foil}"/><stop offset=".35" stop-color="${foilLo}"/><stop offset=".55" stop-color="${foil}"/><stop offset=".56" stop-color="${foilHi}"/><stop offset="1" stop-color="${foil}"/></linearGradient>
<pattern id="one-armed-foilgrain" patternUnits="userSpaceOnUse" width="1.1" height="1.1" patternTransform="rotate(-20)"><path d="M0 .3H1.1" stroke="#fff" stroke-width=".22"/><path d="M0 .85H1.1" stroke="${foilLo}" stroke-width=".18"/></pattern>
<filter id="one-armed-ink" filterUnits="userSpaceOnUse" x="0" y="0" width="108" height="108"><feTurbulence type="fractalNoise" baseFrequency="1.6" numOctaves="2" seed="5" result="n"/><feColorMatrix in="n" values="0 0 0 0 0 0 0 0 0 0 0 0 0 0 0 0 0 0 -5 4.6" result="a"/><feComposite in="SourceGraphic" in2="a" operator="in"/></filter>
<clipPath id="one-armed-cabc"><path d="${cab}"/></clipPath>
<clipPath id="one-armed-ballc"><circle cx="${BALL[0]}" cy="${BALL[1]}" r="${BR}"/></clipPath>
<clipPath id="one-armed-reelc">${reels.map(x => `<rect x="${f(x)}" y="${WN[1]}" width="${f(rw)}" height="${WN[3]}"/>`).join('')}</clipPath>
</defs>
<g transform="translate(54 52) scale(.9) translate(-54 -54)" filter="url(#one-armed-ink)">
<g fill="${cardInk}">
<ellipse cx="51" cy="77" rx="22" ry="2.2"/>
<path d="${shaft}" transform="translate(.9 1.7)"/>
<ellipse cx="${f(BALL[0] + 0.8)}" cy="${f(BALL[1] + BR + 0.4)}" rx="${f(BR * 1.05)}" ry="1.4"/>
</g>
<g transform="${regR}">
<path d="${cab}" fill="${red}"/>
${[44, 50, 56].map(x => `<circle cx="${x}" cy="28.2" r="1.75" fill="${red}"/>`).join('')}
<path d="M${WN[0]} ${f(WN[1] + WN[3] / 2)}H${WN[0] + WN[2]}" stroke="${red}" stroke-width=".55"/>
<circle cx="${BALL[0]}" cy="${BALL[1]}" r="${BR}" fill="${red}"/>
</g>
<g transform="${regW}">
${reels.map(x => `<rect x="${f(x)}" y="${WN[1]}" width="${f(rw)}" height="${WN[3]}" fill="${white}"/>`).join('')}
</g>
<g transform="${regF}">
<path d="M${L} 31.2H${R}V33.4H${L}Z" fill="url(#one-armed-foil)"/>
${foilFill(`${rr(...BZ, 2.6)}M${WN[0]} ${WN[1]}V${WN[1] + WN[3]}H${WN[0] + WN[2]}V${WN[1]}Z`)}
${foilFill(rr(...COIN, 0.9))}
${foilFill(rr(...TRAY, 1.2))}
${foilFill(rr(...HUB, 1.6))}
<path d="M${L} 59.4H${R}V60.6H${L}Z" fill="url(#one-armed-foil)"/>
<path d="M32 70.4H68V71.4H32Z" fill="url(#one-armed-foil)"/>
${foilFill(shaft)}
<path d="${poly([at(len - 0.4, -HW - 0.9), at(len + 1.6, -HW - 0.9), at(len + 1.6, HW + 0.9), at(len - 0.4, HW + 0.9)])}" fill="url(#one-armed-foil)"/>
${shards.map(d => `<path d="${d}" fill="${foil}"/>`).join('')}
</g>
<g>
<path d="${cab}" fill="none" stroke="${key}" stroke-width="1.5" stroke-linejoin="round"/>
<g clip-path="url(#one-armed-cabc)">
<path d="${vhatch(61.6, 65.8, 20, 70, 1.05)}" stroke="${key}" stroke-width=".4"/>
<path d="${hatch(34, 66, 66.8, 69.4, 0.9)}" stroke="${key}" stroke-width=".3"/>
</g>
<path d="M36.6 33.8V68.6" stroke="${white}" stroke-width=".9" stroke-linecap="round" transform="${regW}"/>
<path d="M37.6 30.4C38.2 25.8 42.4 22.4 47.6 21.8" stroke="${white}" stroke-width=".7" fill="none" stroke-linecap="round" transform="${regW}"/>
<path d="${crownIn}" fill="${key}"/>
${[44, 50, 56].map(x => `<circle cx="${x}" cy="28.2" r="1.75" fill="none" stroke="${key}" stroke-width=".5"/><circle cx="${f(x - 0.55)}" cy="27.6" r=".45" fill="${white}"/>`).join('')}
<path d="M${L} 31.2H${R}M${L} 33.4H${R}" stroke="${key}" stroke-width=".55"/>
<path d="${rr(...BZ, 2.6)}" fill="none" stroke="${key}" stroke-width=".9"/>
<rect x="${WN[0] - 0.4}" y="${WN[1] - 0.4}" width="${WN[2] + 0.8}" height="${WN[3] + 0.8}" rx=".8" fill="none" stroke="${key}" stroke-width="1"/>
${reels.slice(1).map(x => `<rect x="${f(x - 1)}" y="${WN[1]}" width="1" height="${WN[3]}" fill="${key}"/>`).join('')}
<g clip-path="url(#one-armed-reelc)" stroke="${key}">
<path d="${hatch(39, 61, 37.4, 37.4 + 2.4, 0.6)}" stroke-width=".32"/>
<path d="${hatch(39, 61, 39.4, 40.6, 0.7)}" stroke-width=".16"/>
<path d="${hatch(39, 61, 45.6, 47, 0.7)}" stroke-width=".16"/>
<path d="${hatch(39, 61, 47, 49.4, 0.6)}" stroke-width=".32"/>
</g>
<path d="${rr(...COIN, 0.9)}" fill="none" stroke="${key}" stroke-width=".7"/>
${rivetsIn(COIN, 1.15).map(([x, y]) => rivet(x, y, 0.6) + `<circle cx="${f(x)}" cy="${f(y)}" r=".6" fill="none" stroke="${key}" stroke-width=".25"/>`).join('')}
<path d="M${L} 59.4H${R}M${L} 60.6H${R}" stroke="${key}" stroke-width=".45"/>
<path d="${rr(...TRAY, 1.2)}" fill="none" stroke="${key}" stroke-width=".8"/>
<path d="${rr(41, 64, 18, 3, 0.6)}" fill="${key}"/>
<path d="${rr(...HUB, 1.6)}" fill="none" stroke="${key}" stroke-width=".9"/>
<path d="${hatch(HUB[0] + 0.6, HUB[0] + HUB[2] - 0.6, HUB[1] + HUB[3] - 2.4, HUB[1] + HUB[3] - 0.6, 0.6)}" stroke="${key}" stroke-width=".22"/>
${rivetsIn(HUB, 1.4).map(([x, y]) => rivet(x, y, 0.7) + `<circle cx="${f(x)}" cy="${f(y)}" r=".7" fill="none" stroke="${key}" stroke-width=".28"/>`).join('')}
<circle cx="${f(HUB[0] + HUB[2] / 2)}" cy="${f(HUB[1] + HUB[3] / 2)}" r="1.5" fill="none" stroke="${key}" stroke-width=".5"/>
<path d="M${f(HUB[0] + HUB[2] / 2 - 0.9)} ${f(HUB[1] + HUB[3] / 2 - 0.9)}l1.8 1.8M${f(HUB[0] + HUB[2] / 2 + 0.9)} ${f(HUB[1] + HUB[3] / 2 - 0.9)}l-1.8 1.8" stroke="${key}" stroke-width=".45"/>
<path d="${plinth}" fill="${key}"/>
<path d="M32 70.9H68" stroke="${foil}" stroke-width=".8" transform="${regF}"/>
<path d="M33 74.4H67" stroke="${foilLo}" stroke-width=".3"/>
<path d="${shaft}" fill="none" stroke="${key}" stroke-width=".75" stroke-linejoin="round"/>
<path d="M${f(at(2, -0.7)[0])} ${f(at(2, -0.7)[1])}L${f(at(len - 1, -0.7)[0])} ${f(at(len - 1, -0.7)[1])}" stroke="${white}" stroke-width=".45" stroke-linecap="round" transform="${regW}"/>
<path d="${poly([at(len - 0.4, -HW - 0.9), at(len + 1.6, -HW - 0.9), at(len + 1.6, HW + 0.9), at(len - 0.4, HW + 0.9)])}" fill="none" stroke="${key}" stroke-width=".6"/>
${shards.map(d => `<path d="${d}" fill="none" stroke="${key}" stroke-width=".4"/>`).join('')}
<g clip-path="url(#one-armed-ballc)">
<path d="${hatch(BALL[0] - BR, BALL[0] + BR, BALL[1] - BR, BALL[1] + BR, 0.85, -3)}" stroke="${key}" stroke-width=".38" transform="translate(${f(BR * 0.55)} ${f(BR * 0.7)})"/>
</g>
<circle cx="${BALL[0]}" cy="${BALL[1]}" r="${BR}" fill="none" stroke="${key}" stroke-width="1.2"/>
<path d="M${f(BALL[0] - 3.1)} ${f(BALL[1] - 0.6)}A3.2 3.2 0 0 1 ${f(BALL[0] - 0.4)} ${f(BALL[1] - 3.3)}" stroke="${white}" stroke-width="1.1" fill="none" stroke-linecap="round" transform="${regW}"/>
</g>
</g>`

const mono = `<defs>
<mask id="one-armed-m" maskUnits="userSpaceOnUse" x="-10" y="-10" width="128" height="128">
<rect x="-10" y="-10" width="128" height="128" fill="#fff"/>
<path d="${crownIn}" fill="#000"/>
${[44, 50, 56].map(x => `<circle cx="${x}" cy="28.2" r="1.75" fill="#fff"/>`).join('')}
${reels.map(x => `<rect x="${f(x)}" y="${WN[1]}" width="${f(rw)}" height="${WN[3]}" fill="#000"/>`).join('')}
<path d="${rr(...COIN, 0.9)}" fill="none" stroke="#000" stroke-width=".9"/>
<path d="${rr(41, 64, 18, 3, 0.6)}" fill="#000"/>
<path d="M${L} 31.2H${R}M${L} 33.6H${R}M${L} 70H${R}" stroke="#000" stroke-width=".7"/>
<path d="${rr(HUB[0] - 0.6, HUB[1] - 0.6, HUB[2] + 1.2, HUB[3] + 1.2, 2)}" fill="none" stroke="#000" stroke-width="1"/>
<path d="${shaft}" fill="none" stroke="#000" stroke-width="2.2" stroke-linejoin="round"/>
<circle cx="${BALL[0]}" cy="${BALL[1]}" r="${BR + 1}" fill="#000"/>
<path d="${shaft}" fill="#fff"/>
<circle cx="${BALL[0]}" cy="${BALL[1]}" r="${BR}" fill="#fff"/>
<path d="M${f(BALL[0] - 3.1)} ${f(BALL[1] - 0.6)}A3.2 3.2 0 0 1 ${f(BALL[0] - 0.4)} ${f(BALL[1] - 3.3)}" stroke="#000" stroke-width="1" fill="none" stroke-linecap="round"/>
</mask>
</defs>
<g transform="translate(54 52) scale(.9) translate(-54 -54)" mask="url(#one-armed-m)">
<path d="${cab}"/><path d="${plinth}"/><path d="${rr(...HUB, 1.6)}"/>
<path d="${shaft}"/>
<circle cx="${BALL[0]}" cy="${BALL[1]}" r="${BR}"/>
${shards.map(d => `<path d="${d}"/>`).join('')}
</g>`

ICONS.add({
    slug: 'one-armed',
    name: 'Self-Excluded',
    note: 'Phones get called slot machines in your pocket; this one has had its arm taken off and the socket riveted shut, a self-exclusion you set on yourself.',
    style: '1960s casino matchbook print: spot inks and stamped silver foil on felt-green card · casino red, chrome foil, felt green, black · one-armed bandit with its lever off and lying at its feet',
    bg: `<defs><filter id="one-armed-inkbg" filterUnits="userSpaceOnUse" x="0" y="0" width="108" height="108"><feTurbulence type="fractalNoise" baseFrequency="1.8" numOctaves="2" seed="9" result="n"/><feColorMatrix in="n" values="0 0 0 0 0 0 0 0 0 0 0 0 0 0 0 0 0 0 -5 4.5" result="a"/><feComposite in="SourceGraphic" in2="a" operator="in"/></filter></defs>
<rect width="108" height="108" fill="${card}"/>
<g filter="url(#one-armed-inkbg)"><path d="${lattice}" stroke="${cardInk}" stroke-width=".5"/><path d="${pips}" fill="${cardInk}"/></g>
${fibres}
${grain('one-armed-grain', { freq: 1.3, dark: 0.13, light: 0.07, seed: 6 })}`,
    fg,
    mono,
})
})()
