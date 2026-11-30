;(() => {
const { f, grain, poly } = ICONS.helpers
const X = 25, Y = 30, W = 39, H = 48, R = 9.5
const DX = X + W / 2, DY = 51, DR = 13.6, BZ = 2.6
const BY = 45.6, BH = 11, BX0 = 58, BX1 = 87.4
const collar = { x: X + W - 2.4, y: BY - 3, w: 5.6, h: BH + 6 }
const keeper = { x: 76.4, y: BY - 3.4, w: 4.6, h: BH + 6.8 }
const screws = [[X + 5.2, Y + 5.2], [X + W - 5.2, Y + 5.2], [X + 5.2, Y + H - 5.2], [X + W - 5.2, Y + H - 5.2]]
const ang = -Math.PI / 3
const ux = Math.sin(ang), uy = -Math.cos(ang), nx = -uy, ny = ux
const P = (t, s) => [f(DX + ux * t + nx * s), f(DY + uy * t + ny * s)]
const HL = 12.4, HW = 2.2
const handD = poly([P(HL, 0), P(HL - 3.2, HW), P(1, HW * 0.8), P(-2.6, HW * 0.55), P(-2.6, -HW * 0.55), P(1, -HW * 0.8), P(HL - 3.2, -HW)])
const ticks = [0, 1, 2, 3].map(i => {
    const a = i * Math.PI / 2, s = Math.sin(a), c = -Math.cos(a)
    return `<line x1="${f(DX + s * (DR - 4.6))}" y1="${f(DY + c * (DR - 4.6))}" x2="${f(DX + s * (DR - 0.6))}" y2="${f(DY + c * (DR - 0.6))}"/>`
}).join('')
const minor = Array.from({ length: 12 }, (_, i) => i).filter(i => i % 3).map(i => {
    const a = i * Math.PI / 6
    return `<circle cx="${f(DX + Math.sin(a) * (DR - 2.2))}" cy="${f(DY - Math.cos(a) * (DR - 2.2))}" r=".85"/>`
}).join('')
const rr = (o, r) => `<rect x="${f(o.x)}" y="${f(o.y)}" width="${f(o.w)}" height="${f(o.h)}" rx="${r}"/>`
const caseD = `M${X + R} ${Y}H${X + W - R}A${R} ${R} 0 0 1 ${X + W} ${Y + R}V${Y + H - R}A${R} ${R} 0 0 1 ${X + W - R} ${Y + H}H${X + R}A${R} ${R} 0 0 1 ${X} ${Y + H - R}V${Y + R}A${R} ${R} 0 0 1 ${X + R} ${Y}Z`
const er = BH / 2
const boltD = `M${BX0} ${BY}H${BX1 - er}A${er} ${er} 0 0 1 ${BX1 - er} ${BY + BH}H${BX0}Z`
const KX = 70.4, KY = 38.4, KR = 3.5
const knobD = `M${KX - 1.6} ${BY + 1}V${KY + 1}H${KX + 1.6}V${BY + 1}Z`
const silhouette = `<path d="${caseD}"/><path d="${boltD}"/>${rr(collar, 1.6)}${rr(keeper, 1.4)}<path d="${knobD}"/><circle cx="${KX}" cy="${KY}" r="${KR}"/>`

const fg = `<defs>
<linearGradient id="time-lock-gold" gradientUnits="userSpaceOnUse" x1="22" y1="28" x2="80" y2="80"><stop offset="0" stop-color="#fff6cf"/><stop offset=".16" stop-color="#f0cd63"/><stop offset=".4" stop-color="#b98524"/><stop offset=".58" stop-color="#f6dc88"/><stop offset=".78" stop-color="#c8952f"/><stop offset="1" stop-color="#6f4710"/></linearGradient>
<linearGradient id="time-lock-cream" gradientUnits="userSpaceOnUse" x1="0" y1="${Y}" x2="0" y2="${Y + H}"><stop offset="0" stop-color="#fbf3e2"/><stop offset="1" stop-color="#eadbbb"/></linearGradient>
<radialGradient id="time-lock-face" gradientUnits="userSpaceOnUse" cx="${DX - 4}" cy="${DY - 5}" r="${DR * 1.35}"><stop offset="0" stop-color="#ffffff"/><stop offset=".55" stop-color="#f8f7f3"/><stop offset=".85" stop-color="#ddd8cd"/><stop offset="1" stop-color="#bdb5a5"/></radialGradient>
<radialGradient id="time-lock-casedome" gradientUnits="userSpaceOnUse" cx="${X + 12}" cy="${Y + 10}" r="46"><stop offset="0" stop-color="#fff" stop-opacity=".35"/><stop offset=".45" stop-color="#fff" stop-opacity="0"/><stop offset="1" stop-color="#5a2a08" stop-opacity=".35"/></radialGradient>
<linearGradient id="time-lock-steel" gradientUnits="userSpaceOnUse" x1="0" y1="${BY}" x2="0" y2="${BY + BH}"><stop offset="0" stop-color="#2c55b4"/><stop offset=".16" stop-color="#9cc0ff"/><stop offset=".3" stop-color="#3f74d8"/><stop offset=".62" stop-color="#173a8e"/><stop offset=".86" stop-color="#0a1d4f"/><stop offset="1" stop-color="#1e3f86"/></linearGradient>
<radialGradient id="time-lock-endcap" gradientUnits="userSpaceOnUse" cx="${BX1 - er}" cy="${BY + BH / 2}" r="${er}"><stop offset=".55" stop-color="#000" stop-opacity="0"/><stop offset="1" stop-color="#020a22" stop-opacity=".45"/></radialGradient>
<linearGradient id="time-lock-hand" gradientUnits="userSpaceOnUse" x1="${DX - 9}" y1="${DY - 7}" x2="${DX + 2}" y2="${DY + 3}"><stop offset="0" stop-color="#5a8ef0"/><stop offset=".45" stop-color="#1d48a8"/><stop offset="1" stop-color="#0b1f55"/></linearGradient>
<linearGradient id="time-lock-stem" gradientUnits="userSpaceOnUse" x1="${KX - 1.6}" y1="0" x2="${KX + 1.6}" y2="0"><stop offset="0" stop-color="#2c55b4"/><stop offset=".3" stop-color="#9cc0ff"/><stop offset=".55" stop-color="#2a5cc0"/><stop offset="1" stop-color="#0a1d4f"/></linearGradient>
<radialGradient id="time-lock-boss" cx=".35" cy=".3" r=".8"><stop offset="0" stop-color="#b8d2ff"/><stop offset=".35" stop-color="#3567cc"/><stop offset="1" stop-color="#0b1f55"/></radialGradient>
<linearGradient id="time-lock-spec" gradientUnits="userSpaceOnUse" x1="${X}" y1="${Y}" x2="${X + 24}" y2="${Y + 24}"><stop offset="0" stop-color="#fff" stop-opacity=".95"/><stop offset="1" stop-color="#fff" stop-opacity=".0"/></linearGradient>
<filter id="time-lock-emboss" x="-10%" y="-10%" width="120%" height="120%"><feGaussianBlur in="SourceAlpha" stdDeviation=".45" result="b"/><feSpecularLighting in="b" surfaceScale="2.2" specularConstant="1.1" specularExponent="22" lighting-color="#fff6d8" result="s"><feDistantLight azimuth="225" elevation="48"/></feSpecularLighting><feComposite in="s" in2="SourceAlpha" operator="in" result="sp"/><feOffset in="SourceAlpha" dx=".35" dy=".45" result="o"/><feComposite in="SourceAlpha" in2="o" operator="out" result="edge"/><feFlood flood-color="#fffbe6" flood-opacity=".75"/><feComposite in2="edge" operator="in" result="hi"/><feOffset in="SourceAlpha" dx="-.35" dy="-.45" result="o2"/><feComposite in="SourceAlpha" in2="o2" operator="out" result="edge2"/><feFlood flood-color="#4a2e05" flood-opacity=".6"/><feComposite in2="edge2" operator="in" result="lo"/><feMerge><feMergeNode in="SourceGraphic"/><feMergeNode in="sp"/><feMergeNode in="hi"/><feMergeNode in="lo"/></feMerge></filter>
<filter id="time-lock-drop" x="-30%" y="-30%" width="160%" height="160%"><feGaussianBlur stdDeviation="2.4"/></filter>
<filter id="time-lock-drop2" x="-30%" y="-30%" width="160%" height="160%"><feGaussianBlur stdDeviation=".7"/></filter>
<filter id="time-lock-soft" x="-20%" y="-20%" width="140%" height="140%"><feGaussianBlur stdDeviation=".5"/></filter>
<clipPath id="time-lock-clip">${silhouette}</clipPath>
<clipPath id="time-lock-caseclip"><path d="${caseD}"/></clipPath>
<clipPath id="time-lock-dialclip"><circle cx="${DX}" cy="${DY}" r="${DR}"/></clipPath>
</defs>
<g fill="#140205" opacity=".6" filter="url(#time-lock-drop)" transform="translate(2.2 3.6)">${silhouette}</g>
<g fill="#100204" opacity=".65" filter="url(#time-lock-drop2)" transform="translate(.5 1.2)">${silhouette}</g>
<g fill="#5e3c0b" transform="translate(0 1)">${silhouette}</g>
<path d="${caseD}" fill="url(#time-lock-cream)"/>
<path d="${caseD}" fill="url(#time-lock-casedome)"/>
<path d="${boltD}" fill="url(#time-lock-steel)"/>
<path d="${boltD}" fill="url(#time-lock-endcap)"/>
<path d="${knobD}" fill="url(#time-lock-stem)"/><circle cx="${KX}" cy="${KY}" r="${KR}" fill="url(#time-lock-boss)"/>
<path d="${caseD}" fill="none" stroke="#7a5320" stroke-width="4.2" opacity=".28" filter="url(#time-lock-soft)" clip-path="url(#time-lock-caseclip)"/>
<circle cx="${DX}" cy="${DY}" r="${DR}" fill="url(#time-lock-face)"/>
<g clip-path="url(#time-lock-dialclip)"><circle cx="${DX + 1.2}" cy="${DY + 1.6}" r="${DR}" fill="none" stroke="#6b5a40" stroke-width="1.6" opacity=".25" filter="url(#time-lock-soft)"/></g>
<g fill="#0a1a44" opacity=".35" filter="url(#time-lock-soft)" transform="translate(.7 1)"><path d="${handD}"/><circle cx="${DX}" cy="${DY}" r="3.3"/></g>
<g fill="url(#time-lock-gold)" stroke="url(#time-lock-gold)" filter="url(#time-lock-emboss)">
<path d="${caseD}" fill="none" stroke-width="2.6"/>
<circle cx="${DX}" cy="${DY}" r="${DR + BZ / 2}" fill="none" stroke-width="${BZ}"/>
<g stroke-width="2.7" stroke-linecap="round">${ticks}</g>
<g stroke="none">${minor}</g>
<path d="${boltD}" fill="none" stroke-width="1.1"/>
<circle cx="${KX}" cy="${KY}" r="${KR}" fill="none" stroke-width=".9"/>
${rr(collar, 1.6).replace('/>', ' stroke="none"/>')}
${rr(keeper, 1.4).replace('/>', ' stroke="none"/>')}
${screws.map(([x, y]) => `<circle cx="${x}" cy="${y}" r="1.7" stroke="none"/>`).join('')}
</g>
<path d="${handD}" fill="url(#time-lock-hand)" stroke="#06143a" stroke-width=".35" stroke-linejoin="round"/>
<path d="${poly([P(HL - 0.6, 0), P(HL - 3.2, HW * 0.75), P(1, HW * 0.55)])}" fill="#bcd5ff" opacity=".55"/>
<circle cx="${DX}" cy="${DY}" r="3.3" fill="url(#time-lock-boss)" stroke="#06143a" stroke-width=".35"/>
<circle cx="${DX}" cy="${DY}" r="1.1" fill="url(#time-lock-gold)"/>
<g stroke="#5a3a08" stroke-width=".5" stroke-linecap="round" opacity=".8">
${screws.map(([x, y], i) => { const a = [0.6, -0.4, 1.1, 0.2][i], dx = Math.cos(a) * 1.15, dy = Math.sin(a) * 1.15; return `<line x1="${f(x - dx)}" y1="${f(y - dy)}" x2="${f(x + dx)}" y2="${f(y + dy)}"/>` }).join('')}
</g>
<g stroke="#5a3a08" stroke-width=".35" opacity=".55">
${[0, 1, 2].map(i => `<line x1="${f(collar.x + 1.4 + i * 1.4)}" y1="${f(collar.y + 1.2)}" x2="${f(collar.x + 1.4 + i * 1.4)}" y2="${f(collar.y + collar.h - 1.2)}"/>`).join('')}
${[0, 1].map(i => `<line x1="${f(keeper.x + 1.5 + i * 1.6)}" y1="${f(keeper.y + 1.2)}" x2="${f(keeper.x + 1.5 + i * 1.6)}" y2="${f(keeper.y + keeper.h - 1.2)}"/>`).join('')}
</g>
<g clip-path="url(#time-lock-clip)">
<path d="M${X - 2} ${Y + 30}C${X + 2} ${Y + 12} ${X + 18} ${Y - 2} ${X + 40} ${Y + 4}C${X + 20} ${Y + 4} ${X + 6} ${Y + 14} ${X + 1.5} ${Y + 32}Z" fill="url(#time-lock-spec)" opacity=".75"/>
<path d="M${X + 2.4} ${Y + 20}C${X + 3.6} ${Y + 9} ${X + 10} ${Y + 3} ${X + 22} ${Y + 2.2}" stroke="#fff" stroke-width="1.3" stroke-linecap="round" fill="none"/>
<path d="M${BX0 + 7} ${BY + 2}H${BX1 - 7}" stroke="#fff" stroke-width=".9" stroke-linecap="round" opacity=".8"/>
<path d="M${DX - 9.5} ${DY - 4.5}Q${DX - 6.5} ${DY - 10.5} ${DX} ${DY - 11.2}" stroke="#fff" stroke-width="1.1" stroke-linecap="round" fill="none" opacity=".85"/>
</g>`

const mono = `<defs><mask id="time-lock-m" maskUnits="userSpaceOnUse" x="0" y="0" width="108" height="108"><rect width="108" height="108" fill="#000"/>
<g fill="#fff">${silhouette}</g>
<circle cx="${DX}" cy="${DY}" r="${DR}" fill="#000"/>
${screws.map(([x, y]) => `<circle cx="${x}" cy="${y}" r="1.1" fill="#000"/>`).join('')}
<rect x="${collar.x - 1}" y="${BY + 1.4}" width="1" height="${BH - 2.8}" fill="#000"/>
<rect x="${keeper.x - 1}" y="${BY - 3.4}" width="1" height="${BH + 6.8}" fill="#000"/>
<rect x="${keeper.x + keeper.w}" y="${BY - 3.4}" width="1" height="${BH + 6.8}" fill="#000"/>
<g fill="#fff" stroke="#fff"><g stroke-width="2.7" stroke-linecap="round">${ticks}</g><path d="${handD}" stroke="none"/><circle cx="${DX}" cy="${DY}" r="3.3" stroke="none"/></g>
</mask></defs><rect width="108" height="108" fill="#fff" mask="url(#time-lock-m)"/>`

ICONS.add({
    slug: 'time-lock',
    name: 'Time Lock',
    note: 'A bank-vault time lock keeps the bolt thrown until its clockwork runs down, even for someone who knows the combination.',
    style: 'Hard-enamel pin · gold, cream, blued steel on oxblood · tall lock case, one big dial, bolt thrown right through a keeper',
    bg: `<defs><radialGradient id="time-lock-ground" cx=".42" cy=".36" r=".78"><stop offset="0" stop-color="#7c1c27"/><stop offset=".55" stop-color="#53101a"/><stop offset="1" stop-color="#2a060c"/></radialGradient>
<filter id="time-lock-felt" x="0" y="0" width="100%" height="100%"><feTurbulence type="fractalNoise" baseFrequency="1.1 .35" numOctaves="3" seed="11"/><feColorMatrix values="0 0 0 0 .12 0 0 0 0 .02 0 0 0 0 .03 0 0 0 -1.6 1.05"/></filter></defs>
<rect width="108" height="108" fill="url(#time-lock-ground)"/><rect width="108" height="108" filter="url(#time-lock-felt)" opacity=".5"/>${grain('time-lock-grain', { dark: 0.14, light: 0.05, freq: 1.3 })}`,
    fg: `<g transform="translate(54 54) scale(.92) translate(-56.6 -54)">${fg}</g>`,
    mono: `<g transform="translate(54 54) scale(.92) translate(-56.6 -54)">${mono}</g>`,
})
})()
