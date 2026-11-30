;(() => {
const { f, seeded, grain, poly, smooth } = ICONS.helpers
const W = 33.6, H = 56.4, R = 6.4, DX = 2.4, DY = -2
const X = 54 - (W + DX) / 2, Y = 25
const RX = X + 4.4, RY = Y + 6.8, RW = W - 8.8, RH = H - 16, RR = 2.6
const KI = 2.8
const FX = RX + KI, FY = RY + KI, FW = RW - 2 * KI, FH = RH - 2 * KI, FR = 1.6
const portW = 7, portH = 2.2, portX = X + W / 2 - portW / 2, portY = Y + H - 5.6
const GY = Y + H
const rnd = seeded(23)
const rrp = (x, y, w, h, r) => `M${f(x + r)} ${f(y)}H${f(x + w - r)}A${r} ${r} 0 0 1 ${f(x + w)} ${f(y + r)}V${f(y + h - r)}A${r} ${r} 0 0 1 ${f(x + w - r)} ${f(y + h)}H${f(x + r)}A${r} ${r} 0 0 1 ${f(x)} ${f(y + h - r)}V${f(y + r)}A${r} ${r} 0 0 1 ${f(x + r)} ${f(y)}Z`
const face = rrp(X, Y, W, H, R)

let ext = ''
for (let i = 16; i >= 1; i--) {
    const t = i / 16
    ext += `<path d="${rrp(X + DX * t, Y + DY * t, W, H, R)}"/>`
}

const tlFace = [[X, Y + 11.5], [X + 1.3, Y + 10.2], [X + 1.7, Y + 7.6], [X + 3.4, Y + 6.3], [X + 4, Y + 3.9], [X + 6.4, Y + 2.6], [X + 7.6, Y + 0.9], [X + 10.2, Y]]
const tlSil = [[X, Y + 6.4], [X + 0.4, Y + 5.6], [X + 0.6, Y + 4.4], [X + 1.6, Y + 3.6], [X + 2, Y + 2.3], [X + 3.4, Y + 1.5], [X + 4.6, Y + 0.6], [X + 6, Y + DY + 0.4]]
const brFace = [[X + W, Y + H - 12], [X + W - 1.4, Y + H - 10.6], [X + W - 1.7, Y + H - 7.8], [X + W - 3.5, Y + H - 6.2], [X + W - 3.8, Y + H - 3.4], [X + W - 6.2, Y + H - 2.2], [X + W - 7.4, Y + H]]
const brSil = [[X + W + DX, Y + H - 9.5], [X + W - 0.2, Y + H - 7.4], [X + W - 0.5, Y + H - 5.4], [X + W - 1.6, Y + H - 4.1], [X + W - 1.8, Y + H - 2.1], [X + W - 3.2, Y + H - 1.2], [X + W - 4, Y + H]]
const lFace = [[X, Y + 31], [X + 1.1, Y + 32], [X + 1.5, Y + 33.9], [X + 0.8, Y + 35.4], [X, Y + 36.2]]
const lSil = [[X, Y + 31.8], [X + 0.35, Y + 32.6], [X + 0.5, Y + 34], [X, Y + 35.3]]

const outerTL = [[X + 6, Y - 6], [X - 6, Y - 6], [X - 6, Y + 6.4]]
const outerBR = [[X + W - 4, GY + 6], [X + W + 8, GY + 6], [X + W + 8, Y + H - 9.5]]
const faceCutTL = poly([...tlFace, [X + 10.2, Y - 6], [X - 6, Y - 6], [X - 6, Y + 11.5]])
const faceCutBR = poly([...brFace, [X + W - 7.4, GY + 6], [X + W + 8, GY + 6], [X + W + 8, Y + H - 12]])
const faceCutL = poly([...lFace, [X - 6, Y + 36.2], [X - 6, Y + 31]])
const silCutTL = poly([...tlSil, ...outerTL])
const silCutL = poly([...lSil, [X - 6, Y + 35.3], [X - 6, Y + 31.8]])

const facets = (a, b, tones, seed) => {
    const r = seeded(seed)
    let s = ''
    const n = Math.min(a.length, b.length)
    for (let i = 0; i < n - 1; i++) {
        s += `<path d="${poly([a[i], a[i + 1], b[Math.min(i + 1, n - 1)], b[i]])}" fill="${tones[Math.floor(r() * tones.length)]}"/>`
    }
    return s
}
const resample = (pts, n) => {
    const out = []
    for (let i = 0; i < n; i++) {
        const t = (i / (n - 1)) * (pts.length - 1), k = Math.min(Math.floor(t), pts.length - 2), u = t - k
        out.push([pts[k][0] + (pts[k + 1][0] - pts[k][0]) * u, pts[k][1] + (pts[k + 1][1] - pts[k][1]) * u])
    }
    return out
}
const tlA = resample(tlFace, 8), tlB = resample(tlSil, 8)
const brA = resample(brFace, 7), brB = resample(brSil, 7)
const lA = resample(lFace, 4), lB = resample(lSil, 4)
const coreLit = ['#f0b48a', '#e7a073', '#f5c39c', '#dc915f']
const coreShade = ['#9a4a2b', '#86391f', '#a85634', '#7a331c']

let grains = ''
for (let i = 0; i < 170; i++) {
    const x = X + 1 + rnd() * (W - 2), y = Y + 1 + rnd() * (H - 2), r = 0.14 + rnd() * 0.26
    if (x > RX - 0.4 && x < RX + RW + 0.4 && y > RY - 0.4 && y < RY + RH + 0.4) continue
    if (rnd() < 0.55) {
        grains += `<circle cx="${f(x + r * 0.35)}" cy="${f(y + r * 0.35)}" r="${f(r)}" fill="#2e0e06" opacity=".55"/><circle cx="${f(x - r * 0.2)}" cy="${f(y - r * 0.2)}" r="${f(r * 0.8)}" fill="#f2b58f" opacity=".7"/>`
    } else {
        grains += `<circle cx="${f(x)}" cy="${f(y)}" r="${f(r)}" fill="#2a0b05" opacity=".75"/><circle cx="${f(x + r * 0.3)}" cy="${f(y + r * 0.3)}" r="${f(r * 0.5)}" fill="#e9a27a" opacity=".55"/>`
    }
}
let floorGrains = ''
for (let i = 0; i < 50; i++) {
    const x = FX + 0.5 + rnd() * (FW - 1), y = FY + 0.5 + rnd() * (FH - 1), r = 0.12 + rnd() * 0.2
    floorGrains += `<circle cx="${f(x)}" cy="${f(y)}" r="${f(r)}" fill="#1c0703" opacity=".6"/><circle cx="${f(x - r * 0.3)}" cy="${f(y - r * 0.3)}" r="${f(r * 0.6)}" fill="#c06a44" opacity=".5"/>`
}
let dust = ''
for (let i = 0; i < 80; i++) {
    const x = X + 0.6 + rnd() * (W - 1.2), y = GY - 0.4 - Math.pow(rnd(), 2.4) * 10
    dust += `<circle cx="${f(x)}" cy="${f(y)}" r="${f(0.1 + rnd() * 0.3)}" fill="#cbc6bd" opacity="${f(0.3 + rnd() * 0.5)}"/>`
}
let crumbs = ''
for (let i = 0; i < 22; i++) {
    const side = rnd() < 0.5 ? -1 : 1, x = 54 + side * (W / 2 - 2 + rnd() * 9), y = GY + 0.4 + rnd() * 2.2, r = 0.2 + rnd() * 0.4
    crumbs += `<circle cx="${f(x + r * 0.3)}" cy="${f(y + r * 0.4)}" r="${f(r)}" fill="#1a1e22" opacity=".6"/><circle cx="${f(x)}" cy="${f(y)}" r="${f(r)}" fill="${rnd() < 0.6 ? '#9d978d' : '#b4603b'}"/>`
}
const mortarTop = [[X - 0.3, GY - 2.9], [X + 2.4, GY - 3.8], [X + 4.6, GY - 3], [X + 7.2, GY - 4.2], [X + 9.6, GY - 2.8], [X + 11.4, GY - 1.9], [X + 12.4, GY - 0.6]]
const mortar2 = [[X + W - 15, GY + 0.3], [X + W - 13.6, GY - 1.6], [X + W - 11.8, GY - 2.2], [X + W - 10.2, GY - 1.4], [X + W - 9, GY + 0.3]]

const topWall = poly([[RX, RY], [RX + RW, RY], [FX + FW, FY], [FX, FY]])
const leftWall = poly([[RX, RY], [FX, FY], [FX, FY + FH], [RX, RY + RH]])
const rightWall = poly([[RX + RW, RY], [RX + RW, RY + RH], [FX + FW, FY + FH], [FX + FW, FY]])
const bottomWall = poly([[RX, RY + RH], [FX, FY + FH], [FX + FW, FY + FH], [RX + RW, RY + RH]])
const floor = rrp(FX, FY, FW, FH, FR)
const topFace = poly([[X + 3, Y + 0.05], [X + DX + 3, Y + DY + 0.05], [X + W + DX - 4, Y + DY + 0.05], [X + W - 4, Y + 0.05]])

const monoBody = `${face}${rrp(RX, RY, RW, RH, RR)}${rrp(portX, portY, portW, portH, portH / 2)}`

ICONS.add({
    slug: 'bricked',
    name: 'Bricked',
    note: 'A dead phone is called bricked, and for the length of the lock yours is a brick, by choice.',
    style: 'CGI render of fired terracotta · brick red, mortar grey on lit slate · one upright brick, phone-shaped',
    bg: `<defs>
<radialGradient id="bricked-wall" cx=".4" cy=".3" r=".85"><stop offset="0" stop-color="#8a9198"/><stop offset=".45" stop-color="#5f6870"/><stop offset="1" stop-color="#363d44"/></radialGradient>
<radialGradient id="bricked-warm" cx=".32" cy=".24" r=".55"><stop offset="0" stop-color="#ffd6b0" stop-opacity=".32"/><stop offset="1" stop-color="#ffd6b0" stop-opacity="0"/></radialGradient>
<linearGradient id="bricked-floor" x1="0" y1="0" x2="0" y2="1"><stop offset="0" stop-color="#6d7276"/><stop offset=".35" stop-color="#5b6166"/><stop offset="1" stop-color="#3a4045"/></linearGradient>
<linearGradient id="bricked-horizon" x1="0" y1="0" x2="0" y2="1"><stop offset="0" stop-color="#1f2428" stop-opacity="0"/><stop offset="1" stop-color="#1f2428" stop-opacity=".35"/></linearGradient>
<filter id="bricked-concrete" x="0" y="0" width="100%" height="100%"><feTurbulence type="fractalNoise" baseFrequency="0.08" numOctaves="4" seed="11"/><feColorMatrix values="0 0 0 0 .2 0 0 0 0 .23 0 0 0 0 .26 0 0 0 -1.8 1"/></filter>
</defs>
<rect width="108" height="108" fill="url(#bricked-wall)"/>
<rect width="108" height="108" fill="url(#bricked-warm)"/>
<rect y="72" width="108" height="5" fill="url(#bricked-horizon)"/>
<rect y="77" width="108" height="31" fill="url(#bricked-floor)"/>
<path d="M0 77H108" stroke="#9aa0a5" stroke-width=".35" opacity=".5"/>
<rect width="108" height="108" filter="url(#bricked-concrete)" opacity=".3"/>
${grain('bricked-grain', { dark: 0.12, light: 0.07, freq: 1.2 })}`,
    fg: `<defs>
<linearGradient id="bricked-face" x1="0" y1="0" x2="1" y2="1"><stop offset="0" stop-color="#d9774c"/><stop offset=".42" stop-color="#b04a2c"/><stop offset="1" stop-color="#6c2414"/></linearGradient>
<linearGradient id="bricked-side" x1="0" y1="0" x2="0" y2="1"><stop offset="0" stop-color="#8a3622"/><stop offset=".6" stop-color="#5a1e11"/><stop offset="1" stop-color="#2e0f07"/></linearGradient>
<linearGradient id="bricked-top" x1="0" y1="0" x2="1" y2="0"><stop offset="0" stop-color="#f3ae82"/><stop offset="1" stop-color="#c2633f"/></linearGradient>
<linearGradient id="bricked-floorg" x1="0" y1="0" x2="1" y2="1"><stop offset="0" stop-color="#4a170b"/><stop offset=".6" stop-color="#5e2011"/><stop offset="1" stop-color="#7a321b"/></linearGradient>
<linearGradient id="bricked-lip" x1="0" y1="0" x2="0" y2="1"><stop offset="0" stop-color="#b5593a"/><stop offset="1" stop-color="#eb9f73"/></linearGradient>
<linearGradient id="bricked-bevel" x1="0" y1="0" x2="1" y2="1"><stop offset="0" stop-color="#ffd8b8" stop-opacity=".95"/><stop offset=".38" stop-color="#ffd8b8" stop-opacity="0"/><stop offset=".62" stop-color="#250a04" stop-opacity="0"/><stop offset="1" stop-color="#250a04" stop-opacity=".8"/></linearGradient>
<linearGradient id="bricked-ao" x1="0" y1="0" x2="0" y2="1"><stop offset="0" stop-color="#1a0703" stop-opacity="0"/><stop offset="1" stop-color="#1a0703" stop-opacity=".5"/></linearGradient>
<linearGradient id="bricked-mortar" x1="0" y1="0" x2="0" y2="1"><stop offset="0" stop-color="#bdb7ad"/><stop offset="1" stop-color="#77726a"/></linearGradient>
<radialGradient id="bricked-key" cx=".2" cy=".12" r=".7"><stop offset="0" stop-color="#ffe2c6" stop-opacity=".32"/><stop offset="1" stop-color="#ffe2c6" stop-opacity="0"/></radialGradient>
<radialGradient id="bricked-pool" cx=".5" cy=".5" r=".5"><stop offset="0" stop-color="#0b0d0f" stop-opacity=".75"/><stop offset=".6" stop-color="#0b0d0f" stop-opacity=".3"/><stop offset="1" stop-color="#0b0d0f" stop-opacity="0"/></radialGradient>
<filter id="bricked-soft" x="-60%" y="-200%" width="220%" height="500%"><feGaussianBlur stdDeviation="2.4"/></filter>
<filter id="bricked-tight" x="-30%" y="-300%" width="160%" height="700%"><feGaussianBlur stdDeviation=".45"/></filter>
<filter id="bricked-b1" x="-50%" y="-50%" width="200%" height="200%"><feGaussianBlur stdDeviation="1.6"/></filter>
<filter id="bricked-b2" x="-50%" y="-50%" width="200%" height="200%"><feGaussianBlur stdDeviation=".5"/></filter>
<filter id="bricked-b3" x="-50%" y="-50%" width="200%" height="200%"><feGaussianBlur stdDeviation=".25"/></filter>
<filter id="bricked-clay" x="0" y="0" width="100%" height="100%"><feTurbulence type="fractalNoise" baseFrequency="2.1" numOctaves="2" seed="5" result="n"/><feColorMatrix in="n" values="0 0 0 0 .18 0 0 0 0 .06 0 0 0 0 .03 0 0 0 1.3 -.64" result="d"/><feComposite in="d" in2="SourceAlpha" operator="in" result="dd"/><feTurbulence type="fractalNoise" baseFrequency="2.6" numOctaves="1" seed="9" result="m"/><feColorMatrix in="m" values="0 0 0 0 1 0 0 0 0 .82 0 0 0 0 .64 0 0 0 1.2 -.7" result="l"/><feComposite in="l" in2="SourceAlpha" operator="in" result="ll"/><feTurbulence type="fractalNoise" baseFrequency=".16" numOctaves="3" seed="14" result="b"/><feColorMatrix in="b" values="0 0 0 0 .2 0 0 0 0 .06 0 0 0 0 .07 0 0 0 3 -1.35" result="bb"/><feComposite in="bb" in2="SourceAlpha" operator="in" result="bbb"/><feMerge><feMergeNode in="SourceGraphic"/><feMergeNode in="bbb"/><feMergeNode in="dd"/><feMergeNode in="ll"/></feMerge></filter>
<filter id="bricked-rough" x="0" y="0" width="100%" height="100%"><feTurbulence type="fractalNoise" baseFrequency="3.2" numOctaves="2" seed="21" result="n"/><feColorMatrix in="n" values="0 0 0 0 .25 0 0 0 0 .08 0 0 0 0 .03 0 0 0 1.8 -.8" result="d"/><feComposite in="d" in2="SourceAlpha" operator="in" result="dd"/><feTurbulence type="fractalNoise" baseFrequency="2.4" numOctaves="1" seed="4" result="m"/><feColorMatrix in="m" values="0 0 0 0 1 0 0 0 0 .9 0 0 0 0 .78 0 0 0 1.6 -.85" result="l"/><feComposite in="l" in2="SourceAlpha" operator="in" result="ll"/><feMerge><feMergeNode in="SourceGraphic"/><feMergeNode in="dd"/><feMergeNode in="ll"/></feMerge></filter>
<clipPath id="bricked-front"><path d="${face}"/></clipPath>
<clipPath id="bricked-hole"><path d="${rrp(RX, RY, RW, RH, RR)}"/></clipPath>
<clipPath id="bricked-floorc"><path d="${floor}"/></clipPath>
<linearGradient id="bricked-wr" x1="0" y1="0" x2="1" y2="0"><stop offset="0" stop-color="#d27a50"/><stop offset="1" stop-color="#a24a2b"/></linearGradient>
<linearGradient id="bricked-wt" x1="0" y1="0" x2="0" y2="1"><stop offset="0" stop-color="#1e0703"/><stop offset="1" stop-color="#3a1107"/></linearGradient>
<mask id="bricked-chips" maskUnits="userSpaceOnUse" x="0" y="0" width="108" height="108"><rect width="108" height="108" fill="#fff"/><path d="${faceCutTL}"/><path d="${faceCutBR}"/><path d="${faceCutL}"/></mask>
<mask id="bricked-cuts" maskUnits="userSpaceOnUse" x="0" y="0" width="108" height="108"><rect width="108" height="108" fill="#fff"/><path d="${silCutTL}"/><path d="${poly([...brSil, ...outerBR])}"/><path d="${silCutL}"/></mask>
</defs>
<ellipse cx="55" cy="${f(GY + 0.6)}" rx="${f(W * 0.95)}" ry="4.6" fill="url(#bricked-pool)"/>
<ellipse cx="56.5" cy="${f(GY + 0.8)}" rx="${f(W * 0.72)}" ry="2.8" fill="#000" opacity=".55" filter="url(#bricked-soft)"/>
<path d="M${f(X + 1.5)} ${f(GY - 0.4)}H${f(X + W + DX - 0.5)}L${f(X + W + DX + 1.5)} ${f(GY + 1.1)}H${f(X + 0.5)}Z" fill="#050607" opacity=".9" filter="url(#bricked-tight)"/>
${crumbs}
<g mask="url(#bricked-cuts)">
<g fill="url(#bricked-side)" filter="url(#bricked-clay)">${ext}</g>
<path d="${topFace}" fill="url(#bricked-top)" opacity=".85"/>
<path d="M${f(X + DX + 4)} ${f(Y + DY + 0.15)}H${f(X + W + DX - 4.5)}" stroke="#ffd2ae" stroke-width=".5" stroke-linecap="round" opacity=".8"/>
<path d="M${f(X + W + DX - 0.2)} ${f(Y + DY + 7)}V${f(GY + DY - 9)}" stroke="#9fb0bf" stroke-width=".4" stroke-linecap="round" opacity=".35"/>
<g clip-path="url(#bricked-front)">
<g filter="url(#bricked-rough)">${facets(tlA, tlB, coreLit, 3)}${facets(lA, lB, coreLit, 7)}${facets(brA, brB, coreShade, 5)}</g>
<path d="${poly(tlB, false)}" stroke="#fff0dc" stroke-width=".45" fill="none" stroke-linejoin="round" opacity=".8"/>
<path d="${poly(brB, false)}" stroke="#2a0c05" stroke-width=".5" fill="none" stroke-linejoin="round" opacity=".7"/>
</g>
<g mask="url(#bricked-chips)">
<g filter="url(#bricked-clay)"><path d="${face}" fill="url(#bricked-face)"/></g>
<g clip-path="url(#bricked-front)">
<ellipse cx="${f(X + 3)}" cy="${f(GY - 14)}" rx="7" ry="14" fill="#33100c" opacity=".45" filter="url(#bricked-b1)" transform="rotate(-16 ${f(X + 3)} ${f(GY - 14)})"/>
<ellipse cx="${f(X + W - 2)}" cy="${f(Y + 16)}" rx="4.4" ry="8" fill="#3d1410" opacity=".38" filter="url(#bricked-b1)"/>
<ellipse cx="${f(X + W - 6)}" cy="${f(Y + 3)}" rx="6" ry="2" fill="#2a0d0a" opacity=".3" filter="url(#bricked-b1)"/>
<ellipse cx="${f(X + 6)}" cy="${f(Y + 22)}" rx="2.4" ry="6" fill="#f0a77c" opacity=".22" filter="url(#bricked-b1)"/>
${grains}
<path d="${face}" fill="url(#bricked-key)"/>
<path d="${rrp(X + 0.7, Y + 0.7, W - 1.4, H - 1.4, R - 0.5)}" fill="none" stroke="url(#bricked-bevel)" stroke-width="2.2" filter="url(#bricked-b2)"/>
<path d="M${f(X)} ${f(GY - 7)}C${f(X + 9)} ${f(GY - 4)} ${f(X + 20)} ${f(GY - 6)} ${f(X + W)} ${f(GY - 3)}V${f(GY)}H${f(X)}Z" fill="#c9c3b9" opacity=".22" filter="url(#bricked-b2)"/>
${dust}
<rect x="${f(X)}" y="${f(GY - 7)}" width="${W}" height="7" fill="url(#bricked-ao)"/>
<path d="${smooth([...mortarTop, [X + 12.4, GY + 0.5], [X - 0.5, GY + 0.5]], true)}" fill="url(#bricked-mortar)" filter="url(#bricked-rough)"/>
<path d="${smooth(mortarTop)}" stroke="#e6e0d5" stroke-width=".35" fill="none" opacity=".75"/>
<path d="${smooth([...mortar2, [X + W - 15, GY + 0.3]], true)}" fill="url(#bricked-mortar)" opacity=".92"/>
<g clip-path="url(#bricked-hole)">
<rect x="${f(RX)}" y="${f(RY)}" width="${f(RW)}" height="${f(RH)}" fill="#3a1309"/>
<path d="${topWall}" fill="url(#bricked-wt)"/>
<path d="${leftWall}" fill="#33100a"/>
<path d="${rightWall}" fill="url(#bricked-wr)"/>
<path d="${bottomWall}" fill="url(#bricked-lip)"/>
<path d="${poly([[RX + RW, RY + RH], [FX + FW, FY + FH]], false)}" stroke="#ffcfa6" stroke-width=".3" opacity=".6"/>
<path d="${poly([[RX, RY], [FX, FY]], false)}" stroke="#0e0301" stroke-width=".3" opacity=".6"/>
<path d="${floor}" fill="url(#bricked-floorg)"/>
<g clip-path="url(#bricked-floorc)">
${floorGrains}${grain('bricked-fgrain', { x: f(FX), y: f(FY), w: f(FW), h: f(FH), freq: 1.8, dark: 0.16, light: 0.05, seed: 8 })}
<path d="M${f(FX - 1)} ${f(FY - 1)}H${f(FX + FW + 1)}V${f(FY + 0.6)}L${f(FX + FW - 1.2)} ${f(FY + 3.2)}H${f(FX + 2.2)}V${f(FY + FH - 1.4)}L${f(FX + 0.6)} ${f(FY + FH + 1)}H${f(FX - 1)}Z" fill="#120401" opacity=".78" filter="url(#bricked-b3)"/>
<path d="${rrp(FX + 2.2, FY + 3.2, FW, FH, FR)}" fill="none" stroke="#150502" stroke-width="2.4" opacity=".3" filter="url(#bricked-b1)"/>
<path d="M${f(FX + FW - 0.2)} ${f(FY + 6)}V${f(FY + FH - 0.2)}H${f(FX + 4)}" fill="none" stroke="#c76a43" stroke-width=".8" opacity=".35" filter="url(#bricked-b2)"/>
</g>
</g>
<path d="M${f(RX + RR)} ${f(RY + 0.1)}H${f(RX + RW - RR)}M${f(RX + 0.1)} ${f(RY + RR)}V${f(RY + RH - RR)}" stroke="#1c0703" stroke-width=".6" opacity=".75"/>
<path d="M${f(RX + RR)} ${f(RY + RH + 0.3)}H${f(RX + RW - RR)}M${f(RX + RW + 0.3)} ${f(RY + RR)}V${f(RY + RH - RR)}" stroke="#ffd8b6" stroke-width=".55" opacity=".85"/>
<path d="${rrp(portX, portY, portW, portH, portH / 2)}" fill="#260b05"/>
<path d="${rrp(portX + 0.45, portY + 0.6, portW - 0.6, portH - 0.6, (portH - 0.6) / 2)}" fill="#7e331b"/>
<path d="M${f(portX + 1)} ${f(portY + portH + 0.25)}H${f(portX + portW - 1)}" stroke="#ffd2ae" stroke-width=".4" stroke-linecap="round" opacity=".7"/>
<path d="${rrp(X + 0.25, Y + 0.25, W - 0.5, H - 0.5, R - 0.2)}" fill="none" stroke="url(#bricked-bevel)" stroke-width=".8"/>
</g>
</g>
<path d="${poly(tlA, false)}" stroke="#7a2c17" stroke-width=".45" fill="none" stroke-linejoin="round" opacity=".7"/>
<path d="${poly(brA, false)}" stroke="#ffbf95" stroke-width=".35" fill="none" stroke-linejoin="round" opacity=".55"/>
<path d="${poly(lA, false)}" stroke="#5a1e10" stroke-width=".35" fill="none" stroke-linejoin="round" opacity=".7"/>
</g>`,
    mono: `<defs>
<mask id="bricked-mcut" maskUnits="userSpaceOnUse" x="0" y="0" width="108" height="108"><rect width="108" height="108" fill="#fff"/><path d="${silCutTL}"/><path d="${poly([...brSil, ...outerBR])}"/><path d="${silCutL}"/>
<path d="${poly([[RX, RY], [FX, FY]], false)}M${f(RX + RW)} ${f(RY)}L${f(FX + FW)} ${f(FY)}M${f(RX)} ${f(RY + RH)}L${f(FX)} ${f(FY + FH)}M${f(RX + RW)} ${f(RY + RH)}L${f(FX + FW)} ${f(FY + FH)}" stroke="#000" stroke-width=".9"/>
<path d="${rrp(RX, RY, RW, RH, RR)}" fill="none" stroke="#000" stroke-width="1.1"/>
<path d="${poly(tlA, false)}" fill="none" stroke="#000" stroke-width="1" stroke-linejoin="round"/>
<path d="${poly(brA, false)}" fill="none" stroke="#000" stroke-width="1" stroke-linejoin="round"/>
<path d="${smooth(mortarTop)}" fill="none" stroke="#000" stroke-width="1"/>
<path d="${smooth(mortar2)}" fill="none" stroke="#000" stroke-width="1"/>
</mask>
<clipPath id="bricked-mhole"><path d="${rrp(RX, RY, RW, RH, RR)}"/></clipPath>
</defs>
<g mask="url(#bricked-mcut)">
<g opacity=".42">${ext}</g>
<path fill-rule="evenodd" d="${monoBody}"/>
<g clip-path="url(#bricked-mhole)"><path d="${topWall}" opacity=".7"/><path d="${leftWall}" opacity=".7"/><path d="${rightWall}"/><path d="${bottomWall}"/></g>
</g>`,
})
})()
