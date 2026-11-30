;(() => {
const { f, seeded, grain } = ICONS.helpers
const VX = 54, VY = 50
const rnd = seeded(77)
const RIBS = []
for (let i = 0, r = 66; r > 2.4; i++, r *= 0.74) RIBS.push(r)
const cy = r => VY + r * 0.16
const annulus = (r1, r2, cyv) => `M${f(VX - r1)} ${f(cyv)}a${f(r1)} ${f(r1)} 0 1 0 ${f(r1 * 2)} 0a${f(r1)} ${f(r1)} 0 1 0 ${f(-r1 * 2)} 0ZM${f(VX - r2)} ${f(cyv)}a${f(r2)} ${f(r2)} 0 1 0 ${f(r2 * 2)} 0a${f(r2)} ${f(r2)} 0 1 0 ${f(-r2 * 2)} 0Z`
const arc = (r, c, a0, a1) => {
    const p = a => [VX + Math.cos(a) * r, c + Math.sin(a) * r]
    const [x0, y0] = p(a0), [x1, y1] = p(a1)
    return `M${f(x0)} ${f(y0)}A${f(r)} ${f(r)} 0 ${a1 - a0 > Math.PI ? 1 : 0} 1 ${f(x1)} ${f(y1)}`
}

let nearSoff = '', refl = '', walls = '', ribs = '', soffits = '', joints = '', dabs = '', feet = ''
RIBS.forEach((r, i) => {
    const c = cy(r), depth = i / (RIBS.length - 1)
    const w = r * 0.12
    const inner = r - w
    const sd = r * 0.07
    const inner2 = inner - sd, c2 = c - sd * 0.16
    const dark = 0.95 - depth * 0.6
    const lit = 0.16 + Math.pow(depth, 1.4) * 0.84
    const face = `<path fill-rule="evenodd" d="${annulus(r, inner, c)}" fill="#0c0909" opacity="${f(dark)}"/>`
    const soff = `<path fill-rule="evenodd" d="M${f(VX - inner)} ${f(c)}a${f(inner)} ${f(inner)} 0 1 0 ${f(inner * 2)} 0a${f(inner)} ${f(inner)} 0 1 0 ${f(-inner * 2)} 0ZM${f(VX - inner2)} ${f(c2)}a${f(inner2)} ${f(inner2)} 0 1 0 ${f(inner2 * 2)} 0a${f(inner2)} ${f(inner2)} 0 1 0 ${f(-inner2 * 2)} 0Z" fill="url(#tunnel-soff)" opacity="${f(lit)}"/>
<circle cx="${VX}" cy="${f(c2)}" r="${f(inner2 + 0.15)}" fill="none" stroke="#ffd8a0" stroke-width="${f(Math.max(0.2, sd * 0.18))}" opacity="${f(lit * 0.8)}"/>`
    if (i < 4) { ribs += face; nearSoff += soff } else { soffits += face + soff }
    if (i < 4) {
        const n = 60
        for (let k = 0; k < n; k++) {
            const a = (k / n) * Math.PI * 2 + 0.02
            const x0 = VX + Math.cos(a) * inner2, y0 = c2 + Math.sin(a) * inner2
            const x1 = VX + Math.cos(a) * (r + 0.2), y1 = c + Math.sin(a) * (r + 0.2)
            const major = k % 5 === 0
            joints += `<path d="M${f(x0)} ${f(y0)}L${f(x1)} ${f(y1)}" stroke="#000" stroke-width="${f(major ? w * 0.1 : w * 0.05)}" opacity="${f(major ? 0.8 : 0.5)}"/>`
            const tone = rnd()
            if (tone > 0.3) {
                const rm = inner + w * (0.2 + rnd() * 0.6)
                dabs += `<path d="${arc(rm, c, a + 0.02, a + (Math.PI * 2 / n) - 0.02)}" fill="none" stroke="${tone > 0.75 ? '#5a3a2c' : '#2e201c'}" stroke-width="${f(w * (0.15 + rnd() * 0.3))}" stroke-linecap="round" opacity="${f((0.25 + rnd() * 0.4) * (1 - depth * 0.6))}"/>`
            }
        }
    }
    const fy = VY + r * 0.71, fx = r * 0.835
    refl += `<path d="M${f(VX - fx * 0.9)} ${f(fy + w * 0.6)}Q${VX} ${f(fy + w * 0.2)} ${f(VX + fx * 0.9)} ${f(fy + w * 0.6)}" fill="none" stroke="#e8995a" stroke-width="${f(w * 0.5)}" opacity="${f(lit * 0.22)}"/>`
    feet += `<path d="M${f(VX - fx - w * 0.3)} ${f(fy + w * 0.05)}h${f(w * 1.1)}" stroke="#ffb46a" stroke-width="${f(Math.max(0.2, w * 0.12))}" opacity="${f(lit * 0.45)}" stroke-linecap="round"/><path d="M${f(VX + fx - w * 0.8)} ${f(fy + w * 0.05)}h${f(w * 1.1)}" stroke="#ffb46a" stroke-width="${f(Math.max(0.2, w * 0.12))}" opacity="${f(lit * 0.45)}" stroke-linecap="round"/>`
    if (i < RIBS.length - 1) {
        const rn = RIBS[i + 1]
        for (let k = 0; k < 26; k++) {
            const a = rnd() * Math.PI * 2, rr = rn + (inner2 - rn) * (0.2 + rnd() * 0.7)
            const len = 0.15 + rnd() * 0.35
            walls += `<path d="${arc(rr, cy(rr), a, a + len)}" fill="none" stroke="${rnd() > 0.5 ? '#6a4030' : '#24181a'}" stroke-width="${f(0.3 + (inner2 - rn) * 0.12 * rnd())}" stroke-linecap="round" opacity="${f(0.12 + rnd() * 0.2)}"/>`
        }
    }
})
let fdabs = ''
for (let k = 0; k < 90; k++) {
    const t = Math.pow(rnd(), 0.8), y = VY + 3 + t * 50, hw = (y - VY) * 1.15
    const x = VX + (rnd() - 0.5) * 2 * hw, len = 0.8 + t * 6 * rnd()
    fdabs += `<path d="M${f(x)} ${f(y)}h${f(len)}" stroke="${rnd() > 0.6 ? '#7a4a30' : '#0e0b0e'}" stroke-width="${f(0.3 + t * 0.9 * rnd())}" stroke-linecap="round" opacity="${f(0.15 + rnd() * 0.25)}"/>`
}
const floor = `M${VX - 1.6} ${VY + 1.9}H${VX + 1.6}L${VX + 0.835 * 80} ${VY + 0.71 * 80}H${VX - 0.835 * 80}Z`

let ripples = ''
for (let k = 0; k < 34; k++) {
    const t = rnd()
    const y = VY + 6 + t * t * 36
    const spread = 1 + t * 16
    const x = VX + (rnd() - 0.5) * spread * 0.6
    const len = 0.6 + t * 7 * (0.4 + rnd() * 0.6)
    ripples += `<path d="M${f(x - len / 2)} ${f(y)}q${f(len / 2)} ${f(-0.3 - rnd() * 0.3)} ${f(len)} 0" fill="none" stroke="${t < 0.4 ? '#ffe3a8' : '#f2a55a'}" stroke-width="${f(0.25 + t * 0.6)}" stroke-linecap="round" opacity="${f(0.75 - t * 0.5)}"/>`
}

ICONS.add({
    slug: 'tunnel',
    name: 'Tunnel',
    note: 'Deep inside a long quiet passage, ring after ring falls away toward a small warm light: far off, but there is an end.',
    style: 'Oil painting, chiaroscuro · soot, umber, ember gold · concentric arches receding to a central light',
    bg: `<defs>
<radialGradient id="tunnel-base" gradientUnits="userSpaceOnUse" cx="${VX}" cy="${VY}" r="64">
<stop offset="0" stop-color="#fff0c4"/><stop offset=".035" stop-color="#ffc36c"/><stop offset=".09" stop-color="#d27a36"/><stop offset=".18" stop-color="#7c3f22"/><stop offset=".32" stop-color="#3c2119"/><stop offset=".55" stop-color="#231719"/><stop offset="1" stop-color="#171216"/></radialGradient>
<radialGradient id="tunnel-floor" gradientUnits="userSpaceOnUse" cx="${VX}" cy="${VY + 30}" r="40" gradientTransform="translate(${VX} ${VY + 30}) scale(.55 1) translate(${-VX} ${-(VY + 30)})">
<stop offset="0" stop-color="#ff9e48" stop-opacity=".22"/><stop offset=".6" stop-color="#a0502a" stop-opacity=".12"/><stop offset="1" stop-color="#a0502a" stop-opacity="0"/></radialGradient>
<radialGradient id="tunnel-vig" gradientUnits="userSpaceOnUse" cx="${VX}" cy="${VY}" r="62"><stop offset=".55" stop-color="#05040a" stop-opacity="0"/><stop offset="1" stop-color="#05040a" stop-opacity=".55"/></radialGradient>
<linearGradient id="tunnel-water" gradientUnits="userSpaceOnUse" x1="0" y1="${VY}" x2="0" y2="108"><stop offset="0" stop-color="#b8703c"/><stop offset=".08" stop-color="#6a3a24"/><stop offset=".3" stop-color="#2a1c1c"/><stop offset="1" stop-color="#120f14"/></linearGradient>
<radialGradient id="tunnel-soff" gradientUnits="userSpaceOnUse" cx="${VX}" cy="${VY}" r="60"><stop offset="0" stop-color="#ffd9a0"/><stop offset=".15" stop-color="#e89350"/><stop offset=".4" stop-color="#8a4a2c"/><stop offset="1" stop-color="#4a2c24"/></radialGradient>
<filter id="tunnel-rough" x="-10%" y="-10%" width="120%" height="120%"><feTurbulence type="fractalNoise" baseFrequency=".22" numOctaves="3" seed="5" result="n"/><feDisplacementMap in="SourceGraphic" in2="n" scale="1.6" xChannelSelector="R" yChannelSelector="G" result="d"/><feGaussianBlur in="d" stdDeviation=".22"/></filter>
<filter id="tunnel-soft" x="-20%" y="-20%" width="140%" height="140%"><feTurbulence type="fractalNoise" baseFrequency=".3" numOctaves="2" seed="8" result="n"/><feDisplacementMap in="SourceGraphic" in2="n" scale="1.1" xChannelSelector="R" yChannelSelector="G" result="d"/><feGaussianBlur in="d" stdDeviation=".45"/></filter>
<filter id="tunnel-edge" x="-10%" y="-10%" width="120%" height="120%"><feGaussianBlur stdDeviation=".35"/></filter>
<filter id="tunnel-b1" x="-50%" y="-50%" width="200%" height="200%"><feGaussianBlur stdDeviation="1"/></filter>
<filter id="tunnel-canvas" x="0" y="0" width="100%" height="100%"><feTurbulence type="fractalNoise" baseFrequency=".04 .5" numOctaves="3" seed="3"/><feColorMatrix values="0 0 0 0 .9 0 0 0 0 .6 0 0 0 0 .35 0 0 0 1.4 -.82"/></filter>
</defs>
<rect width="108" height="108" fill="url(#tunnel-base)"/>
<g filter="url(#tunnel-soft)">${walls}</g>
<g filter="url(#tunnel-soft)">${nearSoff}</g><g filter="url(#tunnel-edge)">${soffits}</g>
<g filter="url(#tunnel-rough)">${ribs}${dabs}${joints}</g>
<g filter="url(#tunnel-edge)"><path d="${floor}" fill="url(#tunnel-water)"/>
<path d="${floor}" fill="url(#tunnel-floor)"/></g>
<clipPath id="tunnel-fclip"><path d="${floor}"/></clipPath><g clip-path="url(#tunnel-fclip)"><g filter="url(#tunnel-soft)">${fdabs}</g></g>
<g filter="url(#tunnel-soft)">${refl}</g>
<g filter="url(#tunnel-soft)">${feet}</g>
<g filter="url(#tunnel-b1)" opacity=".9"><ellipse cx="${VX}" cy="${VY + 20}" rx="2.2" ry="16" fill="#ffb55e" opacity=".35"/></g>
<g filter="url(#tunnel-soft)">${ripples}</g>
<rect width="108" height="108" filter="url(#tunnel-canvas)" opacity=".1" transform="rotate(-30 54 54)"/>
<rect width="108" height="108" fill="url(#tunnel-vig)"/>
${grain('tunnel-grain', { dark: 0.14, light: 0.07, freq: 1.1 })}`,
    fg: `<defs>
<radialGradient id="tunnel-halo" gradientUnits="userSpaceOnUse" cx="${VX}" cy="${VY}" r="13"><stop offset="0" stop-color="#fff6d6" stop-opacity=".95"/><stop offset=".2" stop-color="#ffd27e" stop-opacity=".6"/><stop offset=".5" stop-color="#ff9c40" stop-opacity=".2"/><stop offset="1" stop-color="#ff8a2a" stop-opacity="0"/></radialGradient>
<filter id="tunnel-fgb" x="-50%" y="-50%" width="200%" height="200%"><feGaussianBlur stdDeviation=".7"/></filter>
</defs>
<circle cx="${VX}" cy="${VY}" r="13" fill="url(#tunnel-halo)"/>
<circle cx="${VX}" cy="${VY}" r="3.4" fill="#ffe7b0" filter="url(#tunnel-fgb)"/>
<circle cx="${VX}" cy="${VY}" r="2" fill="#fffaf0"/>`,
    mono: (() => {
        const rings = [[30, 2.6], [22, 2.1], [15.6, 1.7], [10.6, 1.4], [7, 1.1]]
        const MY = 47, K = 0.24
        let s = ''
        rings.forEach(([r, w]) => { s += `<circle cx="54" cy="${f(MY + r * K)}" r="${f(r - w / 2)}" fill="none" stroke="#fff" stroke-width="${w}"/>` })
        let cuts = ''
        const oc = MY + 30 * K
        for (let k = 0; k < 12; k++) {
            const t = (k / 12) * Math.PI * 2
            cuts += `<path d="M${f(54 + Math.cos(t) * 26)} ${f(oc + Math.sin(t) * 26)}L${f(54 + Math.cos(t) * 31)} ${f(oc + Math.sin(t) * 31)}" stroke="#000" stroke-width=".8"/>`
        }
        return `<defs><mask id="tunnel-mmask" maskUnits="userSpaceOnUse" x="0" y="0" width="108" height="108"><rect width="108" height="108" fill="#000"/>${s}${cuts}<circle cx="54" cy="${MY}" r="3" fill="#fff"/></mask></defs><rect width="108" height="108" mask="url(#tunnel-mmask)"/>`
    })(),
})
})()
