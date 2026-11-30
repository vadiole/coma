;(() => {
const { f, seeded, grain, poly } = ICONS.helpers
const D = Math.PI / 180
const cx = 53, cy = 52.5, R = 26, RIM = 15
const FX = 44, FY = 42
const AX = -58
const at = (a, r, ox = cx, oy = cy) => [ox + r * Math.cos(a * D), oy + r * Math.sin(a * D)]
const P = ([x, y]) => `${f(x)} ${f(y)}`

const arcPts = (a0, a1, r, step = 2) => {
    const pts = []
    const n = Math.max(2, Math.ceil(Math.abs(a1 - a0) / step))
    for (let i = 0; i <= n; i++) pts.push(at(a0 + (a1 - a0) * i / n, r))
    return pts
}

const AW = 5
const JR0 = R - 1.6, JR1 = R + 4.4, JS = 14
const jawPath = (axis) => {
    const a0 = axis - JS, a1 = axis + JS, w = (JR1 - JR0) / 2
    return `M${P(at(a0, JR1))}A${JR1} ${JR1} 0 0 1 ${P(at(a1, JR1))}A${f(w)} ${f(w)} 0 0 1 ${P(at(a1, JR0))}A${JR0} ${JR0} 0 0 0 ${P(at(a0, JR0))}A${f(w)} ${f(w)} 0 0 1 ${P(at(a0, JR1))}Z`
}
const jawInner = (axis) => {
    const a0 = axis - JS - 4, a1 = axis + JS + 4, r0 = R + 1.4, r1 = JR1 + 2
    return `M${P(at(a0, r1))}A${r1} ${r1} 0 0 1 ${P(at(a1, r1))}L${P(at(a1, r0))}A${r0} ${r0} 0 0 0 ${P(at(a0, r0))}Z`
}
const armPath = (() => {
    const n = [Math.cos((AX + 90) * D), Math.sin((AX + 90) * D)]
    const u = [Math.cos(AX * D), Math.sin(AX * D)]
    const e = R + 1
    const p = (s, w) => [cx + u[0] * s + n[0] * w, cy + u[1] * s + n[1] * w]
    return poly([p(e, -AW * 0.86), p(e, AW * 0.86), p(10, AW * 1.25), p(-10, AW * 1.25), p(-e, AW * 0.86), p(-e, -AW * 0.86), p(-10, -AW * 1.25), p(10, -AW * 1.25)])
})()
const HUB = 12.4
const clampShape = `<path d="${jawPath(AX)}"/><path d="${jawPath(AX + 180)}"/><path d="${armPath}"/><circle cx="${cx}" cy="${cy}" r="${HUB}"/>`

const LX = cx - 0.4, LY = cy - 0.6, LR = 6.4, LD = [1.5, 1.7]

const rnd = seeded(31)
let tread = ''
for (let i = 0; i < 46; i++) {
    const a = 90 + i * (180 / 45)
    const w = 2.2
    const p0 = at(a - w, R + 0.1, cx - 4.2, cy), p1 = at(a + w, R + 0.1, cx - 4.2, cy)
    const p2 = at(a + w, R - 0.4, cx - 0.6, cy), p3 = at(a - w, R - 0.4, cx - 0.6, cy)
    const lit = Math.max(0, Math.cos((a - 200) * D))
    const v = Math.round(28 + 62 * lit + rnd() * 10)
    tread += `<path d="${poly([p0, p1, p2, p3])}" fill="rgb(${v},${v + 1},${v + 3})"/>`
}

let lettering = ''
for (let i = 0; i < 22; i++) {
    const a = 196 + i * 4.6
    const [x, y] = at(a, R - 4.4)
    lettering += `<rect x="${f(x - 0.5)}" y="${f(y - 0.85)}" width="1" height="1.7" rx=".25" fill="#5d6064" opacity="${f(0.35 + rnd() * 0.25)}" transform="rotate(${f(a + 90)} ${f(x)} ${f(y)})"/>`
}

let vents = ''
for (let i = 0; i < 8; i++) {
    const a = i * 45 + 22
    const [x, y] = at(a, RIM - 3.6)
    vents += `<circle cx="${f(x + 0.3)}" cy="${f(y + 0.35)}" r="1.75" fill="#e2e5e7" opacity=".5"/><circle cx="${f(x)}" cy="${f(y)}" r="1.7" fill="#141517"/>`
}

const chipAt = [
    at(AX - 14, R + 3.2), at(AX + 12, R + 2.6), at(AX + 180 + 9, R + 3.4), at(AX + 180 - 16, R + 1.4),
    at(AX, 18.6), at(AX + 180, 20.5), at(AX + 180, 14.6), at(145, HUB - 1.1), at(20, HUB - 0.9), at(AX + 6, 23.5),
    at(AX + 180 + 4, R + 4), at(260, HUB - 0.8),
]
let chips = ''
chipAt.forEach(([x, y], k) => {
    const s = 0.55 + rnd() * 0.85, n = 8, pts = []
    for (let i = 0; i < n; i++) {
        const a = (i / n) * Math.PI * 2, r = s * (0.55 + rnd() * 0.6)
        pts.push([x + r * Math.cos(a) * 1.25, y + r * Math.sin(a)])
    }
    const inner = pts.map(([px, py]) => [x + (px - x) * 0.62 + 0.15, y + (py - y) * 0.62 + 0.15])
    chips += `<path d="${poly(pts)}" fill="#3d3424" opacity=".85"/><path d="${poly(pts.map(([px, py]) => [px + 0.18, py + 0.2]))}" fill="#6f6c66"/><path d="${poly(inner)}" fill="#a3a19b" opacity=".7"/>`
})
let smudges = ''
for (let i = 0; i < 9; i++) {
    const s = rnd() * 2 - 1
    const [x, y] = at(AX + 180 * (i % 2), 6 + rnd() * 20)
    smudges += `<ellipse cx="${f(x + s * 2)}" cy="${f(y)}" rx="${f(1 + rnd() * 2.2)}" ry="${f(0.5 + rnd() * 0.9)}" transform="rotate(${f(AX + 90 * (rnd() < 0.5 ? 0 : 1))} ${f(x)} ${f(y)})" fill="#4a3a12" opacity="${f(0.18 + rnd() * 0.2)}"/>`
}

const bolt = ([x, y]) => {
    const hex = poly([0, 60, 120, 180, 240, 300].map(a => [x + 1.75 * Math.cos((a + 10) * D), y + 1.75 * Math.sin((a + 10) * D)]))
    return `<path d="${poly([0, 60, 120, 180, 240, 300].map(a => [x + 1.3 + 1.75 * Math.cos((a + 10) * D), y + 1.2 + 1.75 * Math.sin((a + 10) * D)]))}" fill="#000" opacity=".75"/><path d="${hex}" fill="url(#booted-steel)"/><circle cx="${f(x)}" cy="${f(y)}" r=".75" fill="#55575a" opacity=".6"/>`
}

const gr = seeded(7)
let glints = ''
for (let i = 0; i < 70; i++) {
    const x = 6 + gr() * 96, y = 74 + gr() * 32
    const d = Math.hypot(x - FX, (y - FY) * 0.9)
    const o = Math.max(0, 1.15 - d / 60) * (0.35 + gr() * 0.65)
    if (o > 0.08) glints += `<circle cx="${f(x)}" cy="${f(y)}" r="${f(0.18 + gr() * 0.42)}" fill="#fbfdff" opacity="${f(Math.min(1, o))}"/>`
}

const SH = [3.6, 3.2]
const shadowTyre = `<circle cx="${cx + SH[0]}" cy="${cy + SH[1]}" r="${R + 0.6}"/>`

ICONS.add({
    slug: 'booted',
    name: 'Booted',
    note: 'A wheel clamp on a tyre that works perfectly well: a blunt, slightly comic penalty you put on yourself until the time is up.',
    style: 'Matte documentary flash photograph · traffic yellow, tyre black, wet asphalt, silver · booted wheel, hard flash shadow',
    bg: `<defs>
<radialGradient id="booted-road" gradientUnits="userSpaceOnUse" cx="${FX}" cy="${FY + 6}" r="70"><stop offset="0" stop-color="#9aa1a5"/><stop offset=".3" stop-color="#737a7f"/><stop offset=".62" stop-color="#454b4f"/><stop offset="1" stop-color="#1c1f22"/></radialGradient>
<filter id="booted-asph" x="0" y="0" width="100%" height="100%"><feTurbulence type="fractalNoise" baseFrequency="1.6" numOctaves="3" seed="11"/><feColorMatrix values="0 0 0 0 .9 0 0 0 0 .92 0 0 0 0 .95 0 0 0 -2.6 1.25"/></filter>
<filter id="booted-stone" x="0" y="0" width="100%" height="100%"><feTurbulence type="fractalNoise" baseFrequency=".7" numOctaves="2" seed="3"/><feColorMatrix values="0 0 0 0 .05 0 0 0 0 .05 0 0 0 0 .06 0 0 0 -2.2 1.1"/></filter>
<filter id="booted-wet" x="0" y="0" width="100%" height="100%"><feTurbulence type="fractalNoise" baseFrequency=".045 .11" numOctaves="3" seed="8"/><feColorMatrix values="0 0 0 0 .1 0 0 0 0 .11 0 0 0 0 .12 0 0 0 -14 6.6"/></filter>
<filter id="booted-hs" x="-10%" y="-10%" width="120%" height="120%"><feGaussianBlur stdDeviation=".35"/></filter>
</defs>
<rect width="108" height="108" fill="url(#booted-road)"/>
<rect width="108" height="108" filter="url(#booted-stone)" opacity=".7"/>
<rect width="108" height="108" filter="url(#booted-asph)" opacity=".14"/>
<rect width="108" height="108" filter="url(#booted-wet)" opacity=".4"/>
${glints}
<g fill="#07080a" opacity=".78" filter="url(#booted-hs)">${shadowTyre}</g>
${grain('booted-grain', { dark: 0.12, light: 0.06, freq: 1.3 })}`,
    fg: `<defs>
<radialGradient id="booted-side" gradientUnits="userSpaceOnUse" cx="${FX - 4}" cy="${FY - 4}" r="44"><stop offset="0" stop-color="#5a5d61"/><stop offset=".4" stop-color="#34363a"/><stop offset=".8" stop-color="#1a1b1d"/><stop offset="1" stop-color="#101112"/></radialGradient>
<radialGradient id="booted-rimg" gradientUnits="userSpaceOnUse" cx="${FX + 2}" cy="${FY + 2}" r="24"><stop offset="0" stop-color="#d4d7d9"/><stop offset=".55" stop-color="#8b9094"/><stop offset="1" stop-color="#3e4245"/></radialGradient>
<radialGradient id="booted-y" gradientUnits="userSpaceOnUse" cx="${FX + 1}" cy="${FY + 1}" r="44"><stop offset="0" stop-color="#fff8cf"/><stop offset=".14" stop-color="#ffe25a"/><stop offset=".38" stop-color="#f7bd00"/><stop offset=".72" stop-color="#b98100"/><stop offset="1" stop-color="#5e3f00"/></radialGradient>
<radialGradient id="booted-yside" gradientUnits="userSpaceOnUse" cx="${FX}" cy="${FY}" r="44"><stop offset="0" stop-color="#c79300"/><stop offset=".5" stop-color="#8a5f00"/><stop offset="1" stop-color="#2f2000"/></radialGradient>
<radialGradient id="booted-steel" gradientUnits="userSpaceOnUse" cx="${FX}" cy="${FY}" r="40"><stop offset="0" stop-color="#eceeef"/><stop offset=".5" stop-color="#9ea2a5"/><stop offset="1" stop-color="#4b4f52"/></radialGradient>
<linearGradient id="booted-barrel" gradientUnits="userSpaceOnUse" x1="${LX - LR}" y1="${LY - LR}" x2="${LX + LR}" y2="${LY + LR}"><stop offset="0" stop-color="#ffffff"/><stop offset=".45" stop-color="#d9dcde"/><stop offset="1" stop-color="#8d9295"/></linearGradient>
<linearGradient id="booted-bside" gradientUnits="userSpaceOnUse" x1="${LX - LR}" y1="${LY - LR}" x2="${LX + LR + 2}" y2="${LY + LR + 2}"><stop offset="0" stop-color="#b4b8bb"/><stop offset=".6" stop-color="#6b7074"/><stop offset="1" stop-color="#2c2f31"/></linearGradient>
<filter id="booted-hard" x="-10%" y="-10%" width="120%" height="120%"><feGaussianBlur stdDeviation=".3"/></filter>
<filter id="booted-powder" x="0" y="0" width="100%" height="100%"><feTurbulence type="fractalNoise" baseFrequency="1.1" numOctaves="3" seed="5"/><feColorMatrix values="0 0 0 0 .35 0 0 0 0 .24 0 0 0 0 .04 0 0 0 -2.4 1.15"/></filter>
<filter id="booted-rub" x="0" y="0" width="100%" height="100%"><feTurbulence type="fractalNoise" baseFrequency="2.2" numOctaves="2" seed="13"/><feColorMatrix values="0 0 0 0 .7 0 0 0 0 .7 0 0 0 0 .72 0 0 0 -3 1.45"/></filter>
<clipPath id="booted-cc">${clampShape}</clipPath>
<clipPath id="booted-tc"><circle cx="${cx}" cy="${cy}" r="${R}"/><circle cx="${cx - 4.2}" cy="${cy}" r="${R}"/></clipPath>
</defs>
<circle cx="${cx - 4.2}" cy="${cy}" r="${R}" fill="#111214"/>
${tread}
<circle cx="${cx}" cy="${cy}" r="${R}" fill="url(#booted-side)"/>
<g clip-path="url(#booted-tc)"><rect x="20" y="20" width="68" height="64" filter="url(#booted-rub)" opacity=".18"/></g>
<circle cx="${cx}" cy="${cy}" r="${R - 1.2}" fill="none" stroke="#5b5e62" stroke-width=".5" opacity=".35"/>
${lettering}
<circle cx="${cx}" cy="${cy}" r="${RIM + 1.8}" fill="#0b0c0d"/>
<circle cx="${cx}" cy="${cy}" r="${RIM}" fill="url(#booted-rimg)"/>
<circle cx="${cx}" cy="${cy}" r="${RIM - 1.4}" fill="none" stroke="#2f3235" stroke-width=".6" opacity=".7"/>
${vents}
<g transform="translate(2.6 2.3)" fill="#000" opacity=".8" filter="url(#booted-hard)">${clampShape}</g>
<g transform="translate(1.1 1.3)" fill="url(#booted-yside)">${clampShape}</g><filter id="booted-soft" x="-20%" y="-20%" width="140%" height="140%"><feGaussianBlur stdDeviation=".9"/></filter><filter id="booted-ao" x="-10%" y="-10%" width="120%" height="120%"><feGaussianBlur stdDeviation="1.1"/></filter>
<g transform="translate(.55 .65)" fill="url(#booted-yside)">${clampShape}</g>
<g fill="url(#booted-y)">${clampShape}</g>
<g clip-path="url(#booted-cc)">
<rect x="18" y="18" width="72" height="72" filter="url(#booted-powder)" opacity=".5"/>
<g filter="url(#booted-soft)"><path d="${jawInner(AX)}" fill="#5a3c00" opacity=".5"/><path d="${jawInner(AX + 180)}" fill="#4a3000" opacity=".6"/></g>
<g fill="none" stroke="#3a2600" stroke-width="2.2" opacity=".45" filter="url(#booted-ao)">${clampShape.replace(/\/>/g, ' transform="translate(1 1.1)"/>')}</g>
<g filter="url(#booted-soft)">${smudges}</g>${chips}
</g>
${bolt(at(AX, 19.5))}${bolt(at(AX + 180, 19.5))}
<circle cx="${LX + 2.6}" cy="${LY + 2.6}" r="${LR + 0.2}" fill="#000" opacity=".75" filter="url(#booted-hard)"/>
<path d="M${P(at(AX - 90 + 0, LR, LX, LY))}L${P(at(AX - 90, LR, LX + LD[0], LY + LD[1]))}A${LR} ${LR} 0 0 0 ${P(at(AX + 90, LR, LX + LD[0], LY + LD[1]))}L${P(at(AX + 90, LR, LX, LY))}Z" fill="url(#booted-bside)"/>
<circle cx="${LX + LD[0]}" cy="${LY + LD[1]}" r="${LR}" fill="url(#booted-bside)"/>
<circle cx="${LX}" cy="${LY}" r="${LR}" fill="url(#booted-barrel)"/>
<circle cx="${LX}" cy="${LY}" r="${LR - 1.3}" fill="#9ea3a6"/>
<circle cx="${LX}" cy="${LY}" r="${LR - 2}" fill="#d3d6d8"/>
<circle cx="${LX}" cy="${LY}" r="3.1" fill="#1a1c1e"/>
<circle cx="${LX + 0.25}" cy="${LY + 0.25}" r="2" fill="#c9ccce"/>
<circle cx="${LX}" cy="${LY}" r="2" fill="#e8eaeb"/>
<rect x="${LX - 0.45}" y="${LY - 3.3}" width=".9" height="1.6" fill="#1a1c1e"/>
<circle cx="${LX}" cy="${LY}" r=".55" fill="#6c7073"/>`,
    mono: `<defs><mask id="booted-m" maskUnits="userSpaceOnUse" x="0" y="0" width="108" height="108">
<rect width="108" height="108" fill="#fff"/>
<circle cx="${cx}" cy="${cy}" r="${RIM + 1.8}" fill="#000"/>
<g fill="#000" stroke="#000" stroke-width="3" stroke-linejoin="round">${clampShape}</g>
</mask>
<mask id="booted-lm" maskUnits="userSpaceOnUse" x="0" y="0" width="108" height="108">
<rect width="108" height="108" fill="#fff"/>
<circle cx="${LX}" cy="${LY}" r="${LR + 1.3}" fill="#000"/>
</mask></defs>
<circle cx="${cx}" cy="${cy}" r="${R}" mask="url(#booted-m)"/>
<circle cx="${cx}" cy="${cy}" r="${RIM - 1.6}" mask="url(#booted-m)" opacity=".45"/>
<g mask="url(#booted-lm)">${clampShape}</g>
<path fill-rule="evenodd" d="M${LX - LR} ${LY}a${LR} ${LR} 0 1 0 ${LR * 2} 0a${LR} ${LR} 0 1 0 -${LR * 2} 0ZM${LX - 3.1} ${LY}a3.1 3.1 0 1 0 6.2 0a3.1 3.1 0 1 0 -6.2 0ZM${LX - 2} ${LY}a2 2 0 1 0 4 0a2 2 0 1 0 -4 0Z"/>`,
})
})()
