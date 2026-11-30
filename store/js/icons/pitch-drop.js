;(() => {
const { f, seeded, grain } = ICONS.helpers
const S = 'pitch-drop'
const cx = 54
const rimY = 25.5, rimRx = 15.5, rimRy = 2.7
const coneBot = 41.5, spR = 2.25, spBot = 46.2, t = 0.9
const pitchY = 29.8
const oSlope = (rimRx - spR) / (coneBot - rimY)
const ow = y => rimRx - oSlope * (y - rimY)
const iw = y => ow(y) - t
const thread = 0.85, neckY = 52, bulbY = 63.2, bulbR = 7.7, dropBot = 71.4
const bY = 81.2, bRx = 12.6, bRy = 2.1, bBot = 98
const rodX = 29.6, rodW = 2
const clY = 37.4
const rnd = seeded(41)

const cream = '#f6ead0', hi = '#fff8ea', ink = '#120b06', mid = '#8a6640'

const arc = (y, rx, ry, front, x = cx) => `M${f(x - rx)} ${f(y)}A${f(rx)} ${f(ry)} 0 0 ${front ? 0 : 1} ${f(x + rx)} ${f(y)}`

const glassOuter = `M${f(cx - rimRx)} ${rimY}L${f(cx - spR)} ${coneBot}L${f(cx - spR + 0.15)} ${spBot}H${f(cx + spR - 0.15)}L${f(cx + spR)} ${coneBot}L${f(cx + rimRx)} ${rimY}A${rimRx} ${rimRy} 0 0 1 ${f(cx - rimRx)} ${rimY}Z`

const sp = spR + 0.1
const dropSide = s => {
    const x = d => f(cx + s * d)
    return s < 0
        ? `C${x(sp)} ${spBot + 2} ${x(thread + 0.15)} ${neckY - 2.4} ${x(thread)} ${neckY}C${x(thread - 0.05)} ${neckY + 2.6} ${x(bulbR * 0.86)} ${bulbY - 6.4} ${x(bulbR)} ${bulbY}C${x(bulbR * 1.04)} ${bulbY + 4.6} ${x(bulbR * 0.6)} ${dropBot} ${cx} ${dropBot}`
        : `C${x(bulbR * 0.6)} ${dropBot} ${x(bulbR * 1.04)} ${bulbY + 4.6} ${x(bulbR)} ${bulbY}C${x(bulbR * 0.86)} ${bulbY - 6.4} ${x(thread - 0.05)} ${neckY + 2.6} ${x(thread)} ${neckY}C${x(thread + 0.15)} ${neckY - 2.4} ${x(sp)} ${spBot + 2} ${x(sp)} ${spBot - 0.3}`
}
const drop = `M${f(cx - sp)} ${spBot - 0.3}${dropSide(-1)}${dropSide(1)}Z`

const pitchTopRx = iw(pitchY), pitchTopRy = 1.75
const pitch = `M${f(cx - pitchTopRx)} ${pitchY}L${f(cx - spR + t)} ${coneBot + 0.2}L${f(cx - spR + t + 0.1)} ${spBot}H${f(cx + spR - t - 0.1)}L${f(cx + spR - t)} ${coneBot + 0.2}L${f(cx + pitchTopRx)} ${pitchY}A${f(pitchTopRx)} ${pitchTopRy} 0 0 0 ${f(cx - pitchTopRx)} ${pitchY}Z`
const pitchTop = `<ellipse cx="${cx}" cy="${pitchY}" rx="${f(pitchTopRx)}" ry="${pitchTopRy}"/>`

let grid = ''
for (let i = -1.2; i <= 110; i += 2.2) {
    const n = Math.round((i + 1.2) / 2.2)
    const major = n % 5 === 0
    grid += `<path d="M${f(i)} 0V108M0 ${f(i)}H108" stroke="#5c3d22" stroke-width="${major ? 0.32 : 0.14}" opacity="${major ? 0.36 : 0.16}"/>`
}
let dust = ''
for (let i = 0; i < 26; i++) {
    const x = 18 + rnd() * 72, y = 18 + rnd() * 72, r = 0.1 + rnd() * 0.26
    dust += `<circle cx="${f(x)}" cy="${f(y)}" r="${f(r)}" fill="${rnd() < 0.55 ? '#fbf1dc' : '#1d1209'}" opacity="${f(0.25 + rnd() * 0.4)}"/>`
}
let hair = ''
for (let i = 0; i < 2; i++) {
    const x = 26 + rnd() * 56, y = 24 + rnd() * 52
    hair += `<path d="M${f(x)} ${f(y)}c${f(1 + rnd() * 2)} ${f(-1 - rnd())} ${f(2.5 + rnd() * 2)} ${f(0.5 + rnd())} ${f(4 + rnd() * 2)} ${f(-0.4 - rnd())}" stroke="#fbf1dc" stroke-width=".12" fill="none" opacity=".35"/>`
}

const ticks = [0, 1, 2, 3, 4].map(i => `<path d="M${f(cx + bRx - 1.6 - (i % 2 ? 1.8 : 3.2))} ${f(bY + 3.4 + i * 2.2)}h${i % 2 ? 1.8 : 3.2}" stroke="${cream}" stroke-width=".28" opacity=".55"/>`).join('')

ICONS.add({
    slug: S,
    name: 'Pitch drop',
    note: 'Tar that looks solid falls one drop a decade: a wait nobody can speed up, watched anyway.',
    style: '1930s silver-gelatin lab photograph · sepia, cream and gloss black · clamped funnel, one heavy teardrop, beaker',
    bg: `<defs>
<radialGradient id="${S}-paper" cx=".4" cy=".34" r=".8"><stop offset="0" stop-color="#efdfbf"/><stop offset=".45" stop-color="#d6bb8f"/><stop offset=".8" stop-color="#a7835a"/><stop offset="1" stop-color="#7a5833"/></radialGradient>
<radialGradient id="${S}-vig" cx=".48" cy=".46" r=".7"><stop offset=".55" stop-color="#24140a" stop-opacity="0"/><stop offset=".85" stop-color="#24140a" stop-opacity=".28"/><stop offset="1" stop-color="#160b04" stop-opacity=".6"/></radialGradient>
<radialGradient id="${S}-key" cx=".36" cy=".26" r=".42"><stop offset="0" stop-color="#fff6e2" stop-opacity=".6"/><stop offset="1" stop-color="#fff6e2" stop-opacity="0"/></radialGradient>
<filter id="${S}-dof" x="0" y="0" width="100%" height="100%"><feGaussianBlur stdDeviation=".28"/></filter>
<filter id="${S}-soft" x="-40%" y="-40%" width="180%" height="180%"><feGaussianBlur stdDeviation="2.4"/></filter>
<filter id="${S}-tone" x="0" y="0" width="100%" height="100%"><feTurbulence type="fractalNoise" baseFrequency=".028" numOctaves="3" seed="7"/><feColorMatrix values="0 0 0 0 .22 0 0 0 0 .13 0 0 0 0 .05 0 0 0 -1.8 1"/></filter>
</defs>
<rect width="108" height="108" fill="url(#${S}-paper)"/>
<g filter="url(#${S}-dof)">${grid}</g>
<rect width="108" height="108" filter="url(#${S}-tone)" opacity=".45"/>
<rect width="108" height="108" fill="url(#${S}-key)"/>
<g fill="#2b190c" filter="url(#${S}-soft)" transform="translate(5 3.2)">
<path d="${glassOuter}" opacity=".16"/><path d="${pitch}" opacity=".2"/><path d="${drop}" opacity=".34"/>
<rect x="${rodX}" y="0" width="${rodW}" height="108" opacity=".22"/>
</g>
<rect width="108" height="108" fill="url(#${S}-vig)"/>
${grain(`${S}-grain`, { freq: 1.4, dark: 0.15, light: 0.08, seed: 9 })}`,
    fg: `<defs>
<linearGradient id="${S}-rod" x1="0" y1="0" x2="1" y2="0"><stop offset="0" stop-color="#4a3019"/><stop offset=".28" stop-color="#e9d6b2"/><stop offset=".5" stop-color="#8f6c45"/><stop offset="1" stop-color="#2a190c"/></linearGradient>
<linearGradient id="${S}-metal" x1="0" y1="0" x2="0" y2="1"><stop offset="0" stop-color="#d8c19a"/><stop offset=".45" stop-color="#6e4f30"/><stop offset="1" stop-color="#24150a"/></linearGradient>
<linearGradient id="${S}-pitch" x1="0" y1="0" x2="1" y2="0"><stop offset="0" stop-color="#2c1d10"/><stop offset=".18" stop-color="#0c0704"/><stop offset=".7" stop-color="#070403"/><stop offset=".92" stop-color="#1c120a"/><stop offset="1" stop-color="#3e2b19"/></linearGradient>
<radialGradient id="${S}-top" cx=".35" cy=".4" r=".7"><stop offset="0" stop-color="#4a3420"/><stop offset=".6" stop-color="#140c06"/><stop offset="1" stop-color="#050302"/></radialGradient>
<radialGradient id="${S}-dropg" cx=".4" cy=".62" r=".62"><stop offset="0" stop-color="#22160c"/><stop offset=".55" stop-color="#090503"/><stop offset=".86" stop-color="#050302"/><stop offset="1" stop-color="#3a2817"/></radialGradient>
<linearGradient id="${S}-glass" x1="0" y1="0" x2="1" y2="0"><stop offset="0" stop-color="${cream}" stop-opacity=".55"/><stop offset=".1" stop-color="${cream}" stop-opacity=".1"/><stop offset=".5" stop-color="${cream}" stop-opacity=".04"/><stop offset=".9" stop-color="#3b2614" stop-opacity=".14"/><stop offset="1" stop-color="${cream}" stop-opacity=".4"/></linearGradient>
<linearGradient id="${S}-beaker" x1="0" y1="0" x2="1" y2="0"><stop offset="0" stop-color="${cream}" stop-opacity=".5"/><stop offset=".08" stop-color="${cream}" stop-opacity=".12"/><stop offset=".6" stop-color="${cream}" stop-opacity=".03"/><stop offset=".9" stop-color="#2b190c" stop-opacity=".16"/><stop offset="1" stop-color="${cream}" stop-opacity=".35"/></linearGradient>
<linearGradient id="${S}-bfade" x1="0" y1="0" x2="0" y2="1"><stop offset="0" stop-color="#fff"/><stop offset=".55" stop-color="#fff"/><stop offset="1" stop-color="#fff" stop-opacity=".35"/></linearGradient>
<mask id="${S}-bmask" maskUnits="userSpaceOnUse" x="0" y="0" width="108" height="108"><rect width="108" height="108" fill="url(#${S}-bfade)"/></mask>
<filter id="${S}-b1" x="-50%" y="-50%" width="200%" height="200%"><feGaussianBlur stdDeviation=".5"/></filter>
<filter id="${S}-b2" x="-50%" y="-50%" width="200%" height="200%"><feGaussianBlur stdDeviation=".18"/></filter>
<filter id="${S}-halo" x="-50%" y="-50%" width="200%" height="200%"><feGaussianBlur stdDeviation="1.1"/></filter>
<clipPath id="${S}-dclip"><path d="${drop}"/></clipPath>
<clipPath id="${S}-pclip"><path d="${pitch}"/></clipPath>
<clipPath id="${S}-tclip">${pitchTop}</clipPath>
<clipPath id="${S}-sclip"><path d="${glassOuter}"/><path d="${drop}"/><rect x="${rodX}" y="0" width="${rodW}" height="108"/><rect x="${cx - bRx}" y="${bY - bRy}" width="${bRx * 2}" height="30"/></clipPath>
</defs>
<rect x="${rodX}" y="-2" width="${rodW}" height="112" fill="url(#${S}-rod)"/>
<path d="M${rodX + 0.55} 0V108" stroke="${hi}" stroke-width=".22" opacity=".6"/>
<g mask="url(#${S}-bmask)">
<path d="M${cx - bRx} ${bY}V${bBot}H${cx + bRx}V${bY}Z" fill="url(#${S}-beaker)"/>
<path d="M${cx - bRx + 0.7} 86.4A${bRx - 0.7} 1.6 0 0 0 ${cx + bRx - 0.7} 86.4V${bBot}H${cx - bRx + 0.7}Z" fill="${ink}" opacity=".92"/>
<ellipse cx="${cx}" cy="86.4" rx="${bRx - 0.7}" ry="1.6" fill="url(#${S}-top)"/>
<path d="M${cx - 7.5} 86.6C${cx - 4} 86.4 ${cx - 2.6} 84.2 ${cx} 84.1C${cx + 2.6} 84.2 ${cx + 4} 86.4 ${cx + 7.5} 86.6Z" fill="#0a0603"/>
<path d="M${cx - 5.4} 86.1C${cx - 3.4} 85.6 ${cx - 2.2} 84.6 ${cx - 0.6} 84.45" stroke="#eadab9" stroke-width=".45" fill="none" opacity=".75" filter="url(#${S}-b2)"/>
<path d="M${cx + 3} 86.4Q${cx + 6.5} 86.9 ${cx + 10} 86.5" stroke="#a88760" stroke-width=".35" fill="none" opacity=".6"/>
<path d="M${cx - bRx + 1.3} 87.5V${bBot}" stroke="#d6bf96" stroke-width=".9" opacity=".35" filter="url(#${S}-b1)"/>
<path d="M${cx - bRx} ${bY}V${bBot}" stroke="${hi}" stroke-width=".42" opacity=".85"/>
<path d="M${cx + bRx} ${bY}V${bBot}" stroke="${ink}" stroke-width=".55" opacity=".55"/>
<path d="M${cx + bRx - 0.45} ${bY + 0.6}V${bBot}" stroke="${cream}" stroke-width=".25" opacity=".6"/>
<path d="M${cx - bRx + 1.6} ${bY + 2}V${bY + 9}" stroke="${hi}" stroke-width=".9" opacity=".55" filter="url(#${S}-b2)"/>
${ticks}
</g>
<path d="${arc(bY, bRx, bRy, false)}" stroke="${cream}" stroke-width=".4" fill="none" opacity=".7"/>
<path d="${arc(bY, bRx + 0.25, bRy + 0.15, true)}" stroke="${ink}" stroke-width="1.1" fill="none" opacity=".55"/>
<path d="${arc(bY, bRx, bRy, true)}" stroke="${hi}" stroke-width=".5" fill="none" opacity=".95"/>
<path d="M${cx - bRx - 0.3} ${bY - 0.2}q-.9 -.5 -1.1 -1.2q.9 .1 1.6 .7" fill="${cream}" opacity=".7"/>
<path d="M${cx - 5} ${f(bY + bRy - 0.05)}Q${cx + 2} ${f(bY + bRy + 0.2)} ${cx + 8} ${f(bY + bRy - 0.6)}" stroke="${hi}" stroke-width=".7" fill="none" opacity=".8" filter="url(#${S}-b2)"/>

<path d="${arc(clY, ow(clY) + 0.9, 1.25, false)}" stroke="url(#${S}-metal)" stroke-width="1.3" fill="none"/>
<path d="${glassOuter}" fill="url(#${S}-glass)"/>
<path d="${arc(rimY, rimRx - 0.5, rimRy - 0.35, false)}" stroke="${cream}" stroke-width=".45" fill="none" opacity=".75"/>
<path d="${pitch}" fill="url(#${S}-pitch)"/>
<g fill="url(#${S}-top)">${pitchTop}</g>
<g clip-path="url(#${S}-tclip)">
<ellipse cx="${f(cx - pitchTopRx * 0.3)}" cy="${f(pitchY - 0.6)}" rx="${f(pitchTopRx * 0.5)}" ry=".5" fill="#efdfbf" opacity=".7" filter="url(#${S}-b2)"/>
<path d="M${f(cx - pitchTopRx + 0.8)} ${f(pitchY + 0.2)}A${f(pitchTopRx - 0.8)} ${pitchTopRy - 0.3} 0 0 1 ${f(cx + pitchTopRx - 0.8)} ${f(pitchY + 0.2)}" stroke="#c9ad84" stroke-width=".3" fill="none" opacity=".55"/>
<path d="M${f(cx + pitchTopRx * 0.15)} ${f(pitchY + 1.2)}Q${f(cx + pitchTopRx * 0.6)} ${f(pitchY + 1)} ${f(cx + pitchTopRx * 0.88)} ${f(pitchY + 0.3)}" stroke="#a88760" stroke-width=".4" fill="none" opacity=".6"/>
</g>
<g clip-path="url(#${S}-pclip)">
<path d="M${f(cx - pitchTopRx + 1.6)} ${pitchY + 2}L${f(cx - spR + t + 0.9)} ${coneBot - 0.8}" stroke="#eadab9" stroke-width="1.8" opacity=".38" filter="url(#${S}-b1)"/>
<path d="M${f(cx - pitchTopRx + 2.4)} ${pitchY + 2.2}L${f(cx - pitchTopRx * 0.45)} ${pitchY + 7.6}" stroke="${hi}" stroke-width=".5" opacity=".85" filter="url(#${S}-b2)"/>
<path d="M${f(cx + pitchTopRx - 1.2)} ${pitchY + 1.6}L${f(cx + spR - t - 0.2)} ${coneBot}" stroke="#9a7a55" stroke-width=".7" opacity=".55" filter="url(#${S}-b2)"/>
<path d="M${cx - 0.35} ${coneBot}V${spBot}" stroke="#e2cda6" stroke-width=".35" opacity=".55"/>
</g>

<path d="${drop}" fill="url(#${S}-dropg)"/>
<g clip-path="url(#${S}-dclip)">
<path d="M${f(cx + bulbR - 0.4)} ${f(bulbY - 1.5)}C${f(cx + bulbR)} ${f(bulbY + 4.5)} ${f(cx + 2.5)} ${f(dropBot - 0.2)} ${f(cx - 3)} ${f(dropBot - 0.5)}" stroke="#b8976c" stroke-width="1.3" fill="none" opacity=".7" filter="url(#${S}-b1)"/>
<path d="M${f(cx + bulbR - 0.25)} ${f(bulbY)}C${f(cx + bulbR - 0.2)} ${f(bulbY + 3.6)} ${f(cx + 3.6)} ${f(dropBot - 0.6)} ${f(cx + 0.6)} ${f(dropBot - 0.3)}" stroke="#e4cfa8" stroke-width=".3" fill="none" opacity=".75"/>
<path d="M${f(cx - 4.2)} ${f(bulbY - 3.6)}C${f(cx - 6.2)} ${f(bulbY - 1.6)} ${f(cx - 6.5)} ${f(bulbY + 1.8)} ${f(cx - 5.2)} ${f(bulbY + 3.8)}L${f(cx - 3.9)} ${f(bulbY + 3.2)}C${f(cx - 4.9)} ${f(bulbY + 1.4)} ${f(cx - 4.8)} ${f(bulbY - 1.3)} ${f(cx - 3.2)} ${f(bulbY - 3.1)}Z" fill="#f2e2c2" opacity=".72" filter="url(#${S}-b2)"/>
<ellipse cx="${f(cx - 2.4)}" cy="${f(bulbY - 3.9)}" rx="1.25" ry=".6" transform="rotate(-38 ${f(cx - 2.4)} ${f(bulbY - 3.9)})" fill="${hi}" opacity=".95"/>
<circle cx="${f(cx + 2.6)}" cy="${f(bulbY - 3.4)}" r=".32" fill="${cream}" opacity=".6"/>
<path d="M${cx - 0.55} ${spBot + 0.4}C${cx - 0.75} ${spBot + 2.4} ${cx - 0.3} ${neckY - 1} ${cx - 0.3} ${neckY + 0.6}" stroke="#e6d2ae" stroke-width=".32" fill="none" opacity=".7"/>
</g>

<circle cx="${f(cx - spR + 0.35)}" cy="${spBot - 0.35}" r=".35" fill="${hi}" opacity=".9"/><circle cx="${f(cx + spR - 0.4)}" cy="${spBot - 0.4}" r=".22" fill="${cream}" opacity=".7"/>
<path d="M${f(cx - rimRx + 0.15)} ${rimY + 0.3}L${f(cx - spR + 0.15)} ${coneBot}L${f(cx - spR + 0.25)} ${spBot - 0.3}" stroke="${hi}" stroke-width=".5" fill="none" opacity=".95"/>
<path d="M${f(cx - rimRx + 1.5)} ${rimY + 1.2}L${f(cx - rimRx + 5.2)} ${rimY + 5.6}" stroke="${hi}" stroke-width="1.2" opacity=".5" filter="url(#${S}-b1)"/>
<path d="M${f(cx + rimRx - 0.1)} ${rimY + 0.2}L${f(cx + spR)} ${coneBot}L${f(cx + spR - 0.1)} ${spBot - 0.3}" stroke="${ink}" stroke-width=".55" fill="none" opacity=".75"/>
<path d="M${f(cx + rimRx - 0.75)} ${rimY + 0.6}L${f(cx + spR - 0.55)} ${coneBot + 0.4}" stroke="${cream}" stroke-width=".28" opacity=".7"/>
<path d="${arc(rimY, rimRx + 0.2, rimRy + 0.15, true)}" stroke="${ink}" stroke-width="1.1" fill="none" opacity=".6"/>
<path d="${arc(rimY, rimRx, rimRy, true)}" stroke="${hi}" stroke-width=".55" fill="none"/>
<path d="M${cx - 6} ${f(rimY + rimRy - 0.1)}Q${cx + 2} ${f(rimY + rimRy + 0.25)} ${cx + 9} ${f(rimY + rimRy - 0.8)}" stroke="${hi}" stroke-width=".8" fill="none" opacity=".8" filter="url(#${S}-b2)"/>
<ellipse cx="${f(cx - rimRx + 2.6)}" cy="${f(rimY + 1.9)}" rx="1.6" ry="1.6" fill="${hi}" opacity=".35" filter="url(#${S}-halo)"/>

<path d="M${rodX + rodW} ${clY - 0.75}H${f(cx - ow(clY) - 0.9)}V${clY + 0.75}H${rodX + rodW}Z" fill="url(#${S}-metal)"/>
<path d="M${rodX + rodW} ${clY - 0.7}H${f(cx - ow(clY) - 1)}" stroke="${hi}" stroke-width=".22" opacity=".7"/>
<rect x="${rodX - 1.1}" y="${clY - 2.4}" width="${rodW + 2.2}" height="4.8" rx=".6" fill="url(#${S}-metal)"/>
<path d="M${rodX - 0.8} ${clY - 2.15}H${rodX + rodW + 0.8}" stroke="${hi}" stroke-width=".25" opacity=".8"/>
<path d="M${rodX - 1.1} ${clY}h-2.2" stroke="#3a2513" stroke-width="1"/>
<rect x="${rodX - 4.4}" y="${clY - 1.4}" width="1.3" height="2.8" rx=".3" fill="url(#${S}-metal)"/>
<path d="${arc(clY, ow(clY) + 0.9, 1.25, true)}" stroke="url(#${S}-metal)" stroke-width="1.4" fill="none"/>
<path d="${arc(clY - 0.5, ow(clY) + 0.7, 1.05, true)}" stroke="${hi}" stroke-width=".25" fill="none" opacity=".8"/>
<g clip-path="url(#${S}-sclip)">${grain(`${S}-fgrain`, { freq: 1.6, dark: 0.12, light: 0.07, seed: 4 })}</g>
${dust}${hair}`,
    mono: `<defs>
<mask id="${S}-m" maskUnits="userSpaceOnUse" x="0" y="0" width="108" height="108"><rect width="108" height="108" fill="#fff"/>
<path d="M${f(cx - pitchTopRx + 2.6)} ${pitchY + 2.6}L${f(cx - pitchTopRx * 0.42)} ${pitchY + 7.4}" stroke="#000" stroke-width="1.45" stroke-linecap="round"/>
<path d="M${f(cx - 4.6)} ${f(bulbY - 3)}C${f(cx - 5.9)} ${f(bulbY - 1.2)} ${f(cx - 5.9)} ${f(bulbY + 1.4)} ${f(cx - 4.8)} ${f(bulbY + 3)}" stroke="#000" stroke-width="1.3" fill="none" stroke-linecap="round"/>
</mask>
<linearGradient id="${S}-mfade" gradientUnits="userSpaceOnUse" x1="0" y1="${bY}" x2="0" y2="${bY + 7}"><stop offset="0" stop-color="#fff"/><stop offset="1" stop-color="#fff" stop-opacity="0"/></linearGradient>
</defs>
<g transform="translate(54 53.5) scale(.9) translate(-54 -53.5)">
<g mask="url(#${S}-m)"><path d="${pitch}"/>${pitchTop}<path d="${drop}"/></g>
<path d="M${f(cx - rimRx)} ${rimY}L${f(cx - spR)} ${coneBot}V${spBot - 0.5}M${f(cx + rimRx)} ${rimY}L${f(cx + spR)} ${coneBot}V${spBot - 0.5}" stroke="#000" stroke-width="1.45" stroke-linejoin="round" fill="none"/>
<ellipse cx="${cx}" cy="${rimY}" rx="${rimRx}" ry="${rimRy}" stroke="#000" stroke-width="1.45" fill="none"/>
<path d="M${cx - bRx} ${bY}V${bY + 7}M${cx + bRx} ${bY}V${bY + 7}" stroke="url(#${S}-mfade)" stroke-width="1.45" fill="none"/>
<ellipse cx="${cx}" cy="${bY}" rx="${bRx}" ry="${bRy}" stroke="#000" stroke-width="1.45" fill="none"/>
<path d="M${rodX + 1} 29V${bY - 6}" stroke="#000" stroke-width="1.6" stroke-linecap="round"/>
<path d="M${rodX + 1} ${clY}H${f(cx - ow(clY) - 0.6)}" stroke="#000" stroke-width="1.4"/>
<path d="${arc(clY, ow(clY) + 0.9, 1.25, true)}" stroke="#000" stroke-width="1.4" fill="none"/>
</g>`,
})
})()
