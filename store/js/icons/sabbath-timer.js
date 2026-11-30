;(() => {
const { f, seeded, grain } = ICONS.helpers
const CX = 54, CY = 53
const RX_O = 56, RY_O = 7.4, RX_I = 47, RY_I = 3
const RX_P = 51.5, RY_P = 5.3
const THICK = 14
const N = 6, STEP = 12
const PUSHED = new Set([2, 3, 4])
const PIN_H = 20, PIN_W = 8.6
const rad = d => d * Math.PI / 180
const rnd = seeded(23)

const ell = (rx, ry, x) => CY + ry * Math.sqrt(Math.max(0, 1 - ((x - CX) / rx) ** 2))
const curve = (rx, ry, x0, x1, dy = 0, n = 40) => {
    const pts = []
    for (let k = 0; k <= n; k++) {
        const x = x0 + (x1 - x0) * k / n
        pts.push([x, ell(rx, ry, x) + dy])
    }
    return pts
}
const line = pts => pts.map(([x, y], k) => `${k ? 'L' : 'M'}${f(x)} ${f(y)}`).join('')
const join = pts => pts.map(([x, y]) => `L${f(x)} ${f(y)}`).join('')

const XL = 4, XR = 104
const topO = curve(RX_O, RY_O, XL, XR)
const topI = curve(RX_I, RY_I, XL + 2, XR - 2)
const bot = curve(RX_O, RY_O, XL, XR, THICK)
const face = `${line(topO)}${join(bot.slice().reverse())}Z`
const strip = `${line(topO)}${join(topI.slice().reverse())}Z`
const body = `${line(topO)}${join(bot.slice().reverse())}Z${line(topI)}${join(topO.slice().reverse())}Z`
const solid = `${line(topI)}${join(topO.slice().reverse()).replace(/^L/, 'L')}${join(bot)}Z`
const MB0 = 20.5, MB1 = 87.5
const mTop = curve(RX_I, RY_I, MB0, MB1), mBot = curve(RX_O, RY_O, MB0, MB1, 7.5)
const monoBar = `${line(mTop)}${join(mBot.slice().reverse())}Z`
const dial = `M${f(CX - RX_I)} ${CY}A${RX_I} ${RY_I} 0 0 1 ${f(CX + RX_I)} ${CY}A${RX_I} ${RY_I} 0 0 1 ${f(CX - RX_I)} ${CY}Z`

const pinsAt = []
for (let i = 0; i < N; i++) {
    const phi = rad((i - (N - 1) / 2) * STEP)
    const x = CX + RX_P * Math.sin(phi)
    const y = CY + RY_P * Math.cos(phi)
    const w = PIN_W * (0.55 + 0.45 * Math.cos(phi) ** 2)
    const lean = Math.sin(phi) * 0.8
    pinsAt.push({ i, x, y, w, lean, phi })
}

let slots = '', pins = '', shadows = '', monoPins = '', monoCut = ''
for (const { i, x, y, w, lean, phi } of pinsAt) {
    const sw = w + 1.6
    slots += `<ellipse cx="${f(x)}" cy="${f(y)}" rx="${f(sw / 2)}" ry="1.8" fill="url(#sabbath-timer-slot)"/>
<path d="M${f(x - sw / 2)} ${f(y)}A${f(sw / 2)} 1.8 0 0 0 ${f(x + sw / 2)} ${f(y)}" fill="none" stroke="#a2704e" stroke-width=".45" opacity=".8"/>`
    const front = `<path d="M${f(x - sw / 2)} ${f(y)}A${f(sw / 2)} 1.8 0 0 0 ${f(x + sw / 2)} ${f(y)}A${f(sw / 2)} .9 0 0 1 ${f(x - sw / 2)} ${f(y)}Z" fill="#3c2012"/>`
    if (PUSHED.has(i)) {
        const h = 4.8, t = y - h
        pins += `<path d="M${f(x - w / 2)} ${f(t + 0.8)}L${f(x - w / 2 + 0.8)} ${f(t)}H${f(x + w / 2 - 0.8)}L${f(x + w / 2)} ${f(t + 0.8)}V${f(y)}A${f(w / 2)} 1.2 0 0 1 ${f(x - w / 2)} ${f(y)}Z" fill="url(#sabbath-timer-ivory-side)"/>
<path d="M${f(x - w / 2 + 0.8)} ${f(t)}H${f(x + w / 2 - 0.8)}L${f(x + w / 2 - 0.3)} ${f(t + 0.7)}H${f(x - w / 2 + 0.3)}Z" fill="#fff"/>
${front}`
        monoCut += `<rect x="${f(x - w / 2)}" y="${f(y - 1.6)}" width="${f(w)}" height="3.4" rx="1.2" fill="#000"/>`
    } else {
        const t = y - PIN_H, tx = x + lean, c = 1.3
        const d = `M${f(tx - w / 2)} ${f(t + c)}L${f(tx - w / 2 + c)} ${f(t)}H${f(tx + w / 2 - c)}L${f(tx + w / 2)} ${f(t + c)}L${f(x + w / 2)} ${f(y)}A${f(w / 2)} 1.2 0 0 1 ${f(x - w / 2)} ${f(y)}Z`
        pins += `<path d="${d}" fill="url(#sabbath-timer-pin)"/>
<path d="M${f(tx - w / 2 + c)} ${f(t)}H${f(tx + w / 2 - c)}L${f(tx + w / 2 - c * 0.4)} ${f(t + c * 0.8)}H${f(tx - w / 2 + c * 0.4)}Z" fill="#d7a47e"/>
<path d="M${f(tx - w / 2 + 0.5)} ${f(t + c + 0.6)}L${f(x - w / 2 + 0.5)} ${f(y - 1)}" stroke="#f4cfb0" stroke-width=".6" stroke-linecap="round" opacity=".7"/>
<path d="${d}" fill="url(#sabbath-timer-pinshade)"/>
<path d="M${f(tx - w / 2 + w * 0.32)} ${f(t + 6.4)}L${f(x - w / 2 + w * 0.32)} ${f(y - 2.4)}" stroke="#ffeede" stroke-width="${f(w * 0.1)}" stroke-linecap="round" opacity=".28"/>
${[3.4, 5].map(o => `<path d="M${f(tx - w / 2 + 0.4 - lean * o / PIN_H)} ${f(t + o)}H${f(tx + w / 2 - 0.4 - lean * o / PIN_H)}" stroke="#140803" stroke-width=".6" opacity=".6"/><path d="M${f(tx - w / 2 + 0.4 - lean * o / PIN_H)} ${f(t + o + 0.55)}H${f(tx + w / 2 - 0.4 - lean * o / PIN_H)}" stroke="#d09a74" stroke-width=".4" opacity=".55"/>`).join('')}
${front}`
        monoPins += `<path d="${d}"/>`
    }
}

let flutes = ''
for (const { x, w, phi } of pinsAt) {
    const yt = ell(RX_O, RY_O, x), fw = w * 0.5
    flutes += `<path d="M${f(x - fw / 2)} ${f(yt + 4)}V${f(yt + THICK - 5)}" stroke="#0e0603" stroke-width=".7" stroke-linecap="round" opacity=".28"/>
<path d="M${f(x + fw / 2)} ${f(yt + 4)}V${f(yt + THICK - 5)}" stroke="#a46e4c" stroke-width=".4" stroke-linecap="round" opacity="${f(0.12 + 0.08 * Math.cos(phi))}"/>`
}

let mottle = ''
for (let k = 0; k < 110; k++) {
    const x = XL + rnd() * (XR - XL)
    const y = ell(RX_O, RY_O, x) + 1 + rnd() * (THICK - 2)
    mottle += `<circle cx="${f(x)}" cy="${f(y)}" r="${f(0.2 + rnd() * 0.4)}" fill="${rnd() < 0.6 ? '#120703' : '#7a4a32'}" opacity="${f(0.06 + rnd() * 0.1)}"/>`
}

const bg = `<defs>
<linearGradient id="sabbath-timer-bg" x1="0" y1="0" x2="0" y2="108" gradientUnits="userSpaceOnUse">
<stop offset="0" stop-color="#f7ecd6"/><stop offset=".5" stop-color="#efe0c0"/><stop offset="1" stop-color="#d8c198"/>
</linearGradient>
<radialGradient id="sabbath-timer-glow" cx="36" cy="24" r="60" gradientUnits="userSpaceOnUse">
<stop offset="0" stop-color="#fffaf0" stop-opacity=".9"/><stop offset="1" stop-color="#fffaf0" stop-opacity="0"/>
</radialGradient>
${grain('sabbath-timer-grain', { freq: 1.3, dark: 0.06, light: 0.05, seed: 11 })}
</defs>
<rect width="108" height="108" fill="url(#sabbath-timer-bg)"/>
<rect width="108" height="108" fill="url(#sabbath-timer-glow)"/>`

const fg = `<defs>
<filter id="sabbath-timer-soft" x="-30%" y="-30%" width="160%" height="160%"><feGaussianBlur stdDeviation="1.6"/></filter>
<filter id="sabbath-timer-blur" x="-30%" y="-30%" width="160%" height="160%"><feGaussianBlur stdDeviation=".7"/></filter>
<linearGradient id="sabbath-timer-pin" x1="0" x2="1" y1="0" y2="0">
<stop offset="0" stop-color="#b07a56"/><stop offset=".1" stop-color="#7a472c"/><stop offset=".13" stop-color="#633821"/><stop offset=".6" stop-color="#55301c"/><stop offset=".87" stop-color="#43241a"/><stop offset=".9" stop-color="#26120a"/><stop offset="1" stop-color="#170a04"/>
</linearGradient>
<linearGradient id="sabbath-timer-pinshade" x1="0" x2="0" y1="0" y2="1">
<stop offset="0" stop-color="#fff" stop-opacity=".14"/><stop offset=".5" stop-color="#fff" stop-opacity="0"/><stop offset=".85" stop-color="#000" stop-opacity=".2"/><stop offset="1" stop-color="#000" stop-opacity=".45"/>
</linearGradient>
<radialGradient id="sabbath-timer-pintop" cx=".35" cy=".35" r=".8">
<stop offset="0" stop-color="#c8936c"/><stop offset=".6" stop-color="#8a5636"/><stop offset="1" stop-color="#5a321c"/>
</radialGradient>
<radialGradient id="sabbath-timer-ivory" cx=".35" cy=".3" r=".9">
<stop offset="0" stop-color="#fffef9"/><stop offset=".6" stop-color="#f7f0e2"/><stop offset="1" stop-color="#d6c7aa"/>
</radialGradient>
<linearGradient id="sabbath-timer-ivory-side" x1="0" x2="1" y1="0" y2="0">
<stop offset="0" stop-color="#fffdf6"/><stop offset=".12" stop-color="#f8f1e2"/><stop offset=".85" stop-color="#ebdfc6"/><stop offset=".88" stop-color="#bfae90"/><stop offset="1" stop-color="#a4916f"/>
</linearGradient>
<radialGradient id="sabbath-timer-slot" cx=".5" cy=".3" r=".7">
<stop offset="0" stop-color="#030100"/><stop offset="1" stop-color="#24120a"/>
</radialGradient>
<linearGradient id="sabbath-timer-face" x1="0" y1="${CY}" x2="0" y2="${CY + RY_O + THICK}" gradientUnits="userSpaceOnUse">
<stop offset="0" stop-color="#7a4a30"/><stop offset=".3" stop-color="#4e2b19"/><stop offset=".62" stop-color="#341b0e"/><stop offset=".86" stop-color="#1c0d06"/><stop offset="1" stop-color="#2e180c"/>
</linearGradient>
<linearGradient id="sabbath-timer-sheen" x1="0" x2="1" y1="0" y2="0">
<stop offset="0" stop-color="#000" stop-opacity=".55"/><stop offset=".22" stop-color="#000" stop-opacity="0"/><stop offset=".4" stop-color="#fff" stop-opacity=".16"/><stop offset=".55" stop-color="#fff" stop-opacity="0"/><stop offset=".8" stop-color="#000" stop-opacity="0"/><stop offset="1" stop-color="#000" stop-opacity=".6"/>
</linearGradient>
<linearGradient id="sabbath-timer-strip" x1="0" y1="${CY - RY_I}" x2="0" y2="${CY + RY_O}" gradientUnits="userSpaceOnUse">
<stop offset="0" stop-color="#5a3420"/><stop offset=".7" stop-color="#8e5c3e"/><stop offset="1" stop-color="#b98260"/>
</linearGradient>
<radialGradient id="sabbath-timer-dial" cx="44" cy="${CY - 4}" r="${RX_I}" gradientUnits="userSpaceOnUse" gradientTransform="translate(0 ${CY}) scale(1 .3) translate(0 ${-CY})">
<stop offset="0" stop-color="#fffaf0"/><stop offset=".7" stop-color="#efe1c2"/><stop offset="1" stop-color="#cdb68c"/>
</radialGradient>
<clipPath id="sabbath-timer-faceclip"><path d="${face}"/></clipPath>
<clipPath id="sabbath-timer-dialclip"><path d="${dial}"/></clipPath>
</defs>
<path d="${face}" fill="#5a3c1e" opacity=".45" filter="url(#sabbath-timer-soft)" transform="translate(1.5 4)"/>
<path d="${dial}" fill="url(#sabbath-timer-dial)"/>
<g clip-path="url(#sabbath-timer-dialclip)">
<path d="${dial}" fill="none" stroke="#6a4a26" stroke-width="5" opacity=".18" filter="url(#sabbath-timer-soft)" transform="translate(0 -2.4)"/>
<g fill="#6a4a26" opacity=".22" filter="url(#sabbath-timer-soft)">${shadows}</g>
</g>
<path d="${face}" fill="url(#sabbath-timer-face)"/>
<g clip-path="url(#sabbath-timer-faceclip)">
<path d="${face}" fill="url(#sabbath-timer-sheen)"/>
${flutes}
${mottle}
<path d="${line(curve(RX_O, RY_O, XL, XR, THICK - 3.4))}" fill="none" stroke="#0c0502" stroke-width="1" opacity=".7"/>
<path d="${line(curve(RX_O, RY_O, XL, XR, THICK - 2.7))}" fill="none" stroke="#a06c4a" stroke-width=".5" opacity=".55"/>
<path d="${line(curve(RX_O, RY_O, 16, 64, 3.6))}" fill="none" stroke="#fff" stroke-width="1.4" stroke-linecap="round" opacity=".42"/>
<path d="${line(curve(RX_O, RY_O, 70, 86, 3.6))}" fill="none" stroke="#fff" stroke-width=".9" stroke-linecap="round" opacity=".25"/>
</g>
<path d="${strip}" fill="url(#sabbath-timer-strip)"/>
<path d="${line(topO)}" fill="none" stroke="#e2b08c" stroke-width=".6" opacity=".9"/>
<path d="${line(topI)}" fill="none" stroke="#1c0d06" stroke-width=".7" opacity=".8"/>
${slots}
${pins}`

const mono = `<defs>
<mask id="sabbath-timer-mono-mask" maskUnits="userSpaceOnUse" x="0" y="0" width="108" height="108">
<rect width="108" height="108" fill="#fff"/>${monoCut}
</mask>
</defs>
<g mask="url(#sabbath-timer-mono-mask)"><path d="${monoBar}"/></g>
${monoPins}`

ICONS.add({
    slug: 'sabbath-timer',
    name: 'Set ahead',
    note: 'The pins of a Shabbat timer: push them in beforehand and the machine keeps the rule for you.',
    style: '1970s appliance product render in moulded Bakelite · cream, chocolate, one ivory accent · a close, low view of raised and pushed-in pins like a comb',
    bg,
    fg,
    mono,
})
})()
