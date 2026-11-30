;(() => {
const { f, seeded, grain, smooth } = ICONS.helpers
const GW = 50, GH = 39, GR = 12, BZ = 4.2
const gx = 54 - GW / 2, gy = 54 - GH / 2
const bx = gx - BZ, by = gy - BZ, BW = GW + 2 * BZ, BH = GH + 2 * BZ, BR = GR + BZ - 0.4
const bulge = (x, y, w, h, r, b) => `M${f(x + r)} ${f(y)}Q${f(x + w / 2)} ${f(y - b)} ${f(x + w - r)} ${f(y)}Q${f(x + w)} ${f(y)} ${f(x + w)} ${f(y + r)}Q${f(x + w + b)} ${f(y + h / 2)} ${f(x + w)} ${f(y + h - r)}Q${f(x + w)} ${f(y + h)} ${f(x + w - r)} ${f(y + h)}Q${f(x + w / 2)} ${f(y + h + b)} ${f(x + r)} ${f(y + h)}Q${f(x)} ${f(y + h)} ${f(x)} ${f(y + h - r)}Q${f(x - b)} ${f(y + h / 2)} ${f(x)} ${f(y + r)}Q${f(x)} ${f(y)} ${f(x + r)} ${f(y)}Z`
const glass = bulge(gx, gy, GW, GH, GR, 1.3)
const bezel = bulge(bx, by, BW, BH, BR, 1.5)
const lip = bulge(gx - 1.2, gy - 1.2, GW + 2.4, GH + 2.4, GR + 1.1, 1.35)

const rw = seeded(31)
let wood = ''
for (let i = 0; i < 90; i++) {
    const y0 = -4 + i * 1.3 + rw() * 0.9
    const pts = []
    const amp = 0.3 + rw() * 0.8, ph = rw() * 6, fr = 0.025 + rw() * 0.03
    for (let x = -6; x <= 114; x += 6) pts.push([x, y0 + Math.sin(x * fr + ph) * amp + Math.sin(x * 0.11 + i * 0.4) * 0.5 + Math.sin((x - 20) * 0.045) * 1.6])
    const dark = rw() < 0.7
    wood += `<path d="${smooth(pts)}" fill="none" stroke="${dark ? '#4a2410' : '#f2bd88'}" stroke-width="${f(0.12 + rw() * (dark ? 0.55 : 0.35))}" opacity="${f(dark ? 0.1 + rw() * 0.25 : 0.06 + rw() * 0.12)}"/>`
}
let pores = ''
for (let i = 0; i < 260; i++) pores += `<rect x="${f(rw() * 108)}" y="${f(rw() * 108)}" width="${f(0.4 + rw() * 1.6)}" height=".18" fill="#3a1a08" opacity="${f(0.12 + rw() * 0.28)}"/>`

let scan = ''
for (let y = gy + 0.5; y < gy + GH; y += 0.85) scan += `<rect x="${gx - 2}" y="${f(y)}" width="${GW + 4}" height=".28" fill="#000"/>`
const rd = seeded(17)
let dust = ''
for (let i = 0; i < 22; i++) dust += `<circle cx="${f(gx + 4 + rd() * (GW - 8))}" cy="${f(gy + 3 + rd() * (GH - 6))}" r="${f(0.12 + rd() * 0.2)}" fill="#d6ece6" opacity="${f(0.05 + rd() * 0.1)}"/>`

const L = gx + 1.5, R = gx + GW - 1.5, cy = 54
const beam = (h, ext, l = L, r = R) => `M${f(l - ext)} ${cy}C${f(54 - 16)} ${f(cy - h * 0.35)} ${f(54 - 9)} ${f(cy - h)} 54 ${f(cy - h)}C${f(54 + 9)} ${f(cy - h)} ${f(54 + 16)} ${f(cy - h * 0.35)} ${f(r + ext)} ${cy}C${f(54 + 16)} ${f(cy + h * 0.35)} ${f(54 + 9)} ${f(cy + h)} 54 ${f(cy + h)}C${f(54 - 9)} ${f(cy + h)} ${f(54 - 16)} ${f(cy + h * 0.35)} ${f(l - ext)} ${cy}Z`

ICONS.add({
    slug: 'closedown', name: 'Closedown',
    note: 'An old TV switching off: the whole picture collapses into one bright line, which is what the phone becomes during the lock.',
    style: 'Close photograph of a CRT tube in a teak cabinet · phosphor blue-white on bottle-green-black glass, gunmetal bezel · one centred screen, one line',
    bg: `<defs>
<linearGradient id="closedown-teak" x1="0" y1="0" x2=".25" y2="1"><stop offset="0" stop-color="#c98a52"/><stop offset=".45" stop-color="#a8683a"/><stop offset="1" stop-color="#7a4422"/></linearGradient>
<radialGradient id="closedown-key" cx=".3" cy=".22" r=".8"><stop offset="0" stop-color="#ffe2b8" stop-opacity=".38"/><stop offset=".55" stop-color="#ffd3a0" stop-opacity=".06"/><stop offset="1" stop-color="#2a1004" stop-opacity=".3"/></radialGradient>
<filter id="closedown-figure" x="0" y="0" width="100%" height="100%"><feTurbulence type="fractalNoise" baseFrequency="0.008 0.22" numOctaves="4" seed="7"/><feColorMatrix values="0 0 0 0 .22 0 0 0 0 .1 0 0 0 0 .03 0 0 0 2.6 -1.1"/></filter>
<linearGradient id="closedown-sheen" x1="0" y1="0" x2="0" y2="1"><stop offset="0" stop-color="#fff" stop-opacity="0"/><stop offset=".14" stop-color="#fff3e0" stop-opacity=".16"/><stop offset=".22" stop-color="#fff" stop-opacity="0"/><stop offset=".9" stop-color="#1a0800" stop-opacity="0"/><stop offset="1" stop-color="#1a0800" stop-opacity=".25"/></linearGradient>
<radialGradient id="closedown-spill" cx=".5" cy=".5" r=".5"><stop offset="0" stop-color="#bfe6ff" stop-opacity=".45"/><stop offset=".5" stop-color="#9fd2ff" stop-opacity=".12"/><stop offset="1" stop-color="#9fd2ff" stop-opacity="0"/></radialGradient>
</defs>
<rect width="108" height="108" fill="url(#closedown-teak)"/>
<rect width="108" height="108" filter="url(#closedown-figure)" opacity=".55"/>
${wood}
${pores}
<rect width="108" height="108" fill="url(#closedown-key)"/>
<rect width="108" height="108" fill="url(#closedown-sheen)"/>
<ellipse cx="54" cy="54" rx="60" ry="9" fill="url(#closedown-spill)"/>
${grain('closedown-grain', { dark: 0.12, light: 0.07, freq: 1.2 })}`,
    fg: `<defs>
<linearGradient id="closedown-metal" x1="0" y1="0" x2=".35" y2="1"><stop offset="0" stop-color="#c3cad0"/><stop offset=".2" stop-color="#7b838a"/><stop offset=".52" stop-color="#4a5057"/><stop offset=".84" stop-color="#2c3136"/><stop offset="1" stop-color="#5f666d"/></linearGradient>
<linearGradient id="closedown-lipg" x1="0" y1="0" x2="0" y2="1"><stop offset="0" stop-color="#030506"/><stop offset=".5" stop-color="#0f1416"/><stop offset="1" stop-color="#4a525a"/></linearGradient>
<radialGradient id="closedown-glass" cx=".46" cy=".44" r=".64"><stop offset="0" stop-color="#0d3d1f"/><stop offset=".5" stop-color="#041d0c"/><stop offset="1" stop-color="#000301"/></radialGradient>
<radialGradient id="closedown-halo" cx=".5" cy=".5" r=".5"><stop offset="0" stop-color="#8fd0ff" stop-opacity=".75"/><stop offset=".4" stop-color="#4a92d4" stop-opacity=".28"/><stop offset="1" stop-color="#2a5a8a" stop-opacity="0"/></radialGradient>
<linearGradient id="closedown-core" x1="0" y1="0" x2="1" y2="0"><stop offset="0" stop-color="#d4eeff" stop-opacity=".2"/><stop offset=".18" stop-color="#e4f4ff" stop-opacity=".85"/><stop offset=".5" stop-color="#ffffff"/><stop offset=".82" stop-color="#e4f4ff" stop-opacity=".85"/><stop offset="1" stop-color="#d4eeff" stop-opacity=".2"/></linearGradient>
<linearGradient id="closedown-glowx" x1="0" y1="0" x2="1" y2="0"><stop offset="0" stop-color="#5fb0ff" stop-opacity=".15"/><stop offset=".25" stop-color="#80c6ff" stop-opacity=".75"/><stop offset=".5" stop-color="#cdeaff"/><stop offset=".75" stop-color="#80c6ff" stop-opacity=".75"/><stop offset="1" stop-color="#5fb0ff" stop-opacity=".15"/></linearGradient>
<linearGradient id="closedown-refl" x1="0" y1="0" x2="1" y2="1"><stop offset="0" stop-color="#eaf6f3" stop-opacity=".4"/><stop offset=".6" stop-color="#eaf6f3" stop-opacity=".07"/><stop offset="1" stop-color="#eaf6f3" stop-opacity="0"/></linearGradient>
<linearGradient id="closedown-rim" x1="0" y1="0" x2=".3" y2="1"><stop offset="0" stop-color="#f4f7f9" stop-opacity=".9"/><stop offset=".35" stop-color="#a7aeb5" stop-opacity=".25"/><stop offset=".75" stop-color="#000" stop-opacity=".3"/><stop offset="1" stop-color="#9aa2aa" stop-opacity=".6"/></linearGradient>
<filter id="closedown-b6" x="-50%" y="-300%" width="200%" height="700%"><feGaussianBlur stdDeviation="4.5"/></filter>
<filter id="closedown-b2" x="-50%" y="-300%" width="200%" height="700%"><feGaussianBlur stdDeviation="1.4"/></filter>
<filter id="closedown-b05" x="-20%" y="-300%" width="140%" height="700%"><feGaussianBlur stdDeviation=".3"/></filter>
<filter id="closedown-drop" x="-30%" y="-30%" width="160%" height="160%"><feGaussianBlur stdDeviation="2.2"/></filter>
<filter id="closedown-soft" x="-20%" y="-20%" width="140%" height="140%"><feGaussianBlur stdDeviation=".6"/></filter>
<filter id="closedown-mbrush" x="0" y="0" width="100%" height="100%"><feTurbulence type="fractalNoise" baseFrequency="0.04 2.2" numOctaves="2" seed="9"/><feColorMatrix values="0 0 0 0 .9 0 0 0 0 .92 0 0 0 0 .94 0 0 0 1.2 -.55"/></filter>
<clipPath id="closedown-bclip"><path d="${bezel}"/></clipPath>
<clipPath id="closedown-clip"><path d="${glass}"/></clipPath>
</defs>
<path d="${bezel}" transform="translate(.8 3)" fill="#1a0a02" opacity=".6" filter="url(#closedown-drop)"/>
<path d="${bezel}" transform="translate(0 .8)" fill="#1a0a02" opacity=".5" filter="url(#closedown-soft)"/>
<path d="${bezel}" fill="url(#closedown-metal)"/>
<g clip-path="url(#closedown-bclip)"><rect x="${bx}" y="${by - 2}" width="${BW}" height="${BH + 4}" filter="url(#closedown-mbrush)" opacity=".2"/>
<path d="${bezel}" fill="none" stroke="url(#closedown-rim)" stroke-width="1.6"/>
<ellipse cx="${f(bx + 15)}" cy="${f(by + 1.6)}" rx="17" ry="2.6" fill="#fff" opacity=".28" filter="url(#closedown-soft)"/>
<ellipse cx="${f(bx + BW - 1)}" cy="54" rx="1.6" ry="9" fill="#9fd4ff" opacity=".22" filter="url(#closedown-soft)"/>
<ellipse cx="${f(bx + 1)}" cy="54" rx="1.6" ry="9" fill="#9fd4ff" opacity=".22" filter="url(#closedown-soft)"/></g>
<path d="M${f(bx + BR)} ${f(by + BH - 0.6)}Q54 ${f(by + BH + 0.9)} ${f(bx + BW - BR)} ${f(by + BH - 0.6)}" stroke="#e6ecf0" stroke-width=".5" stroke-linecap="round" fill="none" opacity=".45" filter="url(#closedown-soft)"/>
<path d="${bezel}" fill="none" stroke="#000" stroke-width=".35" opacity=".55"/>
<path d="${lip}" fill="url(#closedown-lipg)"/>
<ellipse cx="${f(gx - 0.5)}" cy="54" rx="1.2" ry="5" fill="#a6d8ff" opacity=".55" filter="url(#closedown-b2)"/>
<ellipse cx="${f(gx + GW + 0.5)}" cy="54" rx="1.2" ry="5" fill="#a6d8ff" opacity=".55" filter="url(#closedown-b2)"/>
<path d="${glass}" fill="url(#closedown-glass)"/>
<g clip-path="url(#closedown-clip)">
<ellipse cx="54" cy="54" rx="32" ry="11" fill="url(#closedown-halo)" opacity=".85"/>
<g opacity=".5">${scan}</g>
${dust}
<path d="${beam(7, 4)}" fill="url(#closedown-glowx)" opacity=".55" filter="url(#closedown-b6)"/>
<path d="${beam(3.2, 1)}" fill="url(#closedown-glowx)" opacity=".95" filter="url(#closedown-b2)"/>
<path d="${beam(1.7, 0.5)}" fill="url(#closedown-core)" filter="url(#closedown-b05)"/>
<ellipse cx="54" cy="54" rx="16" ry="1" fill="#fff" filter="url(#closedown-b05)"/>
<ellipse cx="54" cy="54" rx="6" ry="2.2" fill="#fff" opacity=".8" filter="url(#closedown-b2)"/>
<ellipse cx="54" cy="54" rx="2.2" ry="1.3" fill="#fff"/>
<path d="M${gx - 2} ${gy - 2}h${GW + 4}v${GH + 4}h${-GW - 4}z${glass}" fill-rule="evenodd" fill="#000" opacity=".75" filter="url(#closedown-soft)"/>
<path d="M${f(gx + 3)} ${f(gy + 15.5)}Q${f(gx + 3.2)} ${f(gy + 2.4)} ${f(gx + 20)} ${f(gy + 1.7)}L${f(gx + 21)} ${f(gy + 3.4)}Q${f(gx + 7.6)} ${f(gy + 4.8)} ${f(gx + 6)} ${f(gy + 16)}Z" fill="url(#closedown-refl)" filter="url(#closedown-soft)"/>
<path d="M${f(gx + 4.6)} ${f(gy + 10.5)}Q${f(gx + 5.6)} ${f(gy + 4.4)} ${f(gx + 11.5)} ${f(gy + 3.4)}" stroke="#f2fbf8" stroke-width=".7" stroke-linecap="round" fill="none" opacity=".28" filter="url(#closedown-soft)"/>
<path d="M${f(gx - 2)} ${f(gy + 9)}Q${f(gx + 18)} ${f(gy - 3)} ${f(gx + GW + 4)} ${f(gy + 4)}L${f(gx + GW + 4)} ${f(gy - 4)}L${f(gx - 2)} ${f(gy - 4)}Z" fill="#dff3ee" opacity=".07"/>
<ellipse cx="${f(gx + GW - 9)}" cy="${f(gy + GH - 5)}" rx="6.5" ry="1.6" transform="rotate(-28 ${f(gx + GW - 9)} ${f(gy + GH - 5)})" fill="#ffd9ad" opacity=".07" filter="url(#closedown-soft)"/>
</g>
<path d="${glass}" fill="none" stroke="#000" stroke-width=".5" opacity=".8"/>
`,
    mono: `<path fill-rule="evenodd" d="${bezel}${bulge(gx - 0.4, gy - 0.4, GW + 0.8, GH + 0.8, GR + 0.3, 1.3)}"/>
<path fill-rule="evenodd" d="${bulge(gx + 1.4, gy + 1.4, GW - 2.8, GH - 2.8, GR - 1.2, 1.2)}${beam(2.6, -1.5, gx + 4, gx + GW - 4)}"/>`,
})
})()
