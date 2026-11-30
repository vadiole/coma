;(() => {
const { f, seeded, grain } = ICONS.helpers

const R = [62, 36.5], RR = 11
const B = [45.5, 48.5], BR = 9.6
const SR = 3.5
const P = [R[0] + (B[0] - R[0]) * 0.3, R[1] + (B[1] - R[1]) * 0.3]
const HR = 6.9
const H = [P[0], P[1] + HR - SR]
const ANG = 9
const CT = `translate(${f(H[0])} ${f(H[1])}) rotate(${ANG})`

const NR = 11.4, NW = 11.4, FW = 17.5, BOT = 90
const outline = `M${-NW} 0A${NR} ${NR} 0 0 1 ${NW} 0L${NW} 8C${NW} 13 ${FW} 13.5 ${FW} 19.5L${FW} ${BOT}L${-FW} ${BOT}L${-FW} 19.5C${-FW} 13.5 ${-NW} 13 ${-NW} 8Z`
const hole = (r = HR) => `M${f(-r)} 0A${r} ${r} 0 1 0 ${f(r)} 0A${r} ${r} 0 1 0 ${f(-r)} 0Z`
const body = outline + hole()

const SA = 38 * Math.PI / 180
const s0 = [HR * Math.cos(SA), HR * Math.sin(SA)]
const s1 = [NW + 0.8, s0[1] + (NW + 0.8 - s0[0]) * Math.tan(SA)]
const nx = -Math.sin(SA), ny = Math.cos(SA)
const slitCut = `M${f(s0[0] - 0.4)} ${f(s0[1] - 0.3)}L${f(s1[0] + nx * 0.25)} ${f(s1[1] + ny * 0.25)}L${f(s1[0] - nx * 0.25)} ${f(s1[1] - ny * 0.25)}L${f(s0[0] - nx * 0.6)} ${f(s0[1] - ny * 0.6)}Z`
const slitW = `M${f(s0[0] - 0.4 + nx * 0.55)} ${f(s0[1] - 0.3 + ny * 0.55)}L${f(s1[0] + nx * 0.25)} ${f(s1[1] + ny * 0.25)}L${f(s1[0] - nx * 0.25)} ${f(s1[1] - ny * 0.25)}L${f(s0[0] - nx * 0.6)} ${f(s0[1] - ny * 0.6)}Z`

const circ = (c, r) => `M${f(c[0] - r)} ${f(c[1])}A${r} ${r} 0 1 0 ${f(c[0] + r)} ${f(c[1])}A${r} ${r} 0 1 0 ${f(c[0] - r)} ${f(c[1])}Z`

const dx = B[0] - R[0], dy = B[1] - R[1], dl = Math.hypot(dx, dy)
const px = -dy / dl * SR, py = dx / dl * SR
const shank = (a, b) => `M${f(a[0] + px)} ${f(a[1] + py)}L${f(b[0] + px)} ${f(b[1] + py)}L${f(b[0] - px)} ${f(b[1] - py)}L${f(a[0] - px)} ${f(a[1] - py)}Z`
const mid = [P[0] + dx * 0.28, P[1] + dy * 0.28]

const rnd = seeded(23)
let fibres = ''
for (let i = 0; i < 420; i++) {
    const x = -FW + rnd() * FW * 2, y = -NR + rnd() * (BOT - 40)
    const a = rnd() * Math.PI, l = 0.8 + rnd() * 3, c = (rnd() - 0.5) * 1.1
    const x2 = x + Math.cos(a) * l, y2 = y + Math.sin(a) * l
    const mx = (x + x2) / 2 - Math.sin(a) * c, my = (y + y2) / 2 + Math.cos(a) * c
    const k = rnd()
    const col = k < 0.45 ? '#5a0a10' : k < 0.85 ? '#d4575c' : '#f0a0a0'
    const op = k < 0.45 ? 0.25 + rnd() * 0.25 : k < 0.85 ? 0.14 + rnd() * 0.18 : 0.08 + rnd() * 0.12
    fibres += `<path d="M${f(x)} ${f(y)}Q${f(mx)} ${f(my)} ${f(x2)} ${f(y2)}" fill="none" stroke="${col}" stroke-width="${f(0.06 + rnd() * 0.08)}" opacity="${f(op)}"/>`
}

ICONS.add({
    slug: 'hanger',
    name: 'Hanger',
    note: 'A door hanger is the bluntest sign you hang on yourself: no explanation, nobody comes in.',
    style: 'Die-cut uncoated cardstock photographed on a door · hotel red, brass, charcoal paint · knob and hanger neck, cropped close',
    bg: `<defs>
<linearGradient id="hanger-door" x1="0" y1="0" x2="1" y2="1"><stop offset="0" stop-color="#4a4c50"/><stop offset=".55" stop-color="#2e3033"/><stop offset="1" stop-color="#18191b"/></linearGradient>
<radialGradient id="hanger-pool" cx=".42" cy=".36" r=".55"><stop offset="0" stop-color="#fff2dc" stop-opacity=".16"/><stop offset="1" stop-color="#fff2dc" stop-opacity="0"/></radialGradient>
<filter id="hanger-wood" x="0" y="0" width="100%" height="100%"><feTurbulence type="fractalNoise" baseFrequency=".9 .025" numOctaves="3" seed="9"/><feColorMatrix values="0 0 0 0 .05 0 0 0 0 .05 0 0 0 0 .055 0 0 0 -1.6 1.05"/></filter>
<filter id="hanger-paint" x="0" y="0" width="100%" height="100%"><feTurbulence type="fractalNoise" baseFrequency=".05" numOctaves="3" seed="4"/><feColorMatrix values="0 0 0 0 1 0 0 0 0 1 0 0 0 0 1 0 0 0 .5 -.2"/></filter>
<linearGradient id="hanger-edge" x1="0" y1="0" x2="1" y2="0"><stop offset="0" stop-color="#3c3e42"/><stop offset=".7" stop-color="#55585d"/><stop offset="1" stop-color="#6c7076"/></linearGradient>
<linearGradient id="hanger-latch" x1="0" y1="0" x2="1" y2="0"><stop offset="0" stop-color="#6e5222"/><stop offset=".45" stop-color="#d9b46a"/><stop offset="1" stop-color="#8a6a2e"/></linearGradient>
</defs>
<rect width="108" height="108" fill="url(#hanger-door)"/>
<rect x="30" width="78" height="108" filter="url(#hanger-wood)" opacity=".7"/>
<rect x="30" width="78" height="108" filter="url(#hanger-paint)" opacity=".18"/>
<rect width="108" height="108" fill="url(#hanger-pool)"/>
<rect x="0" width="23" height="108" fill="#0d0d0e"/>
<rect x="17" width="6" height="108" fill="#16120f"/>
<rect x="23" width="7.2" height="108" fill="url(#hanger-edge)"/>
<rect x="23" width="7.2" height="108" filter="url(#hanger-wood)" opacity=".5"/>
<rect x="22.4" width=".9" height="108" fill="#000" opacity=".7"/>
<rect x="29.9" width=".5" height="108" fill="#9da1a7" opacity=".7"/>
<rect x="30.4" width="1.6" height="108" fill="#000" opacity=".18"/>
<rect x="24.6" y="38" width="4" height="19" rx=".5" fill="url(#hanger-latch)"/>
<rect x="24.6" y="38" width="4" height="19" rx=".5" fill="none" stroke="#3a2a10" stroke-width=".3" opacity=".7"/>
<path d="M25.6 44.2h2.1a.6 .6 0 0 1 .6 .6v4.6a.6 .6 0 0 1 -.6 .6h-2.1Z" fill="#4a3612"/>
<path d="M25.6 44.2h1.6v6h-1.6Z" fill="#c8a35a" opacity=".55"/>
<circle cx="26.6" cy="39.8" r=".55" fill="#5a4318"/><circle cx="26.6" cy="55.2" r=".55" fill="#5a4318"/>
${grain('hanger-grain', { freq: 1.2, dark: 0.12, light: 0.05, seed: 6 })}`,
    fg: `<defs>
<radialGradient id="hanger-rose" cx=".38" cy=".32" r=".75"><stop offset="0" stop-color="#ffe7a8"/><stop offset=".35" stop-color="#c99a45"/><stop offset=".75" stop-color="#7a5520"/><stop offset="1" stop-color="#3d2a0e"/></radialGradient>
<radialGradient id="hanger-rosein" cx=".6" cy=".65" r=".6"><stop offset="0" stop-color="#e8c47a"/><stop offset="1" stop-color="#6a4a1a"/></radialGradient>
<radialGradient id="hanger-ball" cx=".36" cy=".3" r=".78"><stop offset="0" stop-color="#fff6d2"/><stop offset=".12" stop-color="#f3d58c"/><stop offset=".45" stop-color="#c08a33"/><stop offset=".8" stop-color="#6a4413"/><stop offset="1" stop-color="#2e1d06"/></radialGradient>
<radialGradient id="hanger-redref" cx=".72" cy=".82" r=".5"><stop offset="0" stop-color="#d0283a" stop-opacity=".75"/><stop offset="1" stop-color="#d0283a" stop-opacity="0"/></radialGradient>
<linearGradient id="hanger-shank" gradientUnits="userSpaceOnUse" x1="${f(mid[0] + px)}" y1="${f(mid[1] + py)}" x2="${f(mid[0] - px)}" y2="${f(mid[1] - py)}"><stop offset="0" stop-color="#4a3210"/><stop offset=".35" stop-color="#f2d38a"/><stop offset=".6" stop-color="#b8862e"/><stop offset="1" stop-color="#3a270a"/></linearGradient>
<linearGradient id="hanger-face" x1="0" y1="0" x2=".7" y2="1"><stop offset="0" stop-color="#c22a33"/><stop offset=".45" stop-color="#a11a24"/><stop offset="1" stop-color="#6e0e16"/></linearGradient>
<linearGradient id="hanger-sheen" x1="0" y1="0" x2="1" y2="0"><stop offset="0" stop-color="#ffd8c8" stop-opacity=".14"/><stop offset=".35" stop-color="#ffd8c8" stop-opacity=".05"/><stop offset=".7" stop-color="#000" stop-opacity="0"/><stop offset="1" stop-color="#1a0003" stop-opacity=".28"/></linearGradient>
<filter id="hanger-blur3" x="-50%" y="-50%" width="200%" height="200%"><feGaussianBlur stdDeviation="2.6"/></filter>
<filter id="hanger-blur1" x="-50%" y="-50%" width="200%" height="200%"><feGaussianBlur stdDeviation=".9"/></filter>
<filter id="hanger-blur05" x="-50%" y="-50%" width="200%" height="200%"><feGaussianBlur stdDeviation=".4"/></filter>
<filter id="hanger-tooth" x="-10%" y="-10%" width="120%" height="120%" color-interpolation-filters="sRGB">
<feTurbulence type="fractalNoise" baseFrequency="2.8" numOctaves="2" seed="17" result="n"/>
<feDiffuseLighting in="n" surfaceScale=".22" diffuseConstant="1.04" lighting-color="#fff" result="lit"><feDistantLight azimuth="225" elevation="52"/></feDiffuseLighting>
<feComposite in="lit" in2="SourceGraphic" operator="arithmetic" k1="1.02" k2="0" k3="0" k4="0" result="m"/>
<feTurbulence type="fractalNoise" baseFrequency=".09" numOctaves="3" seed="31" result="mot"/>
<feColorMatrix in="mot" values="0 0 0 0 .3 0 0 0 0 0 0 0 0 0 .02 0 0 0 .9 -.4" result="motc"/>
<feMerge result="all"><feMergeNode in="m"/><feMergeNode in="motc"/></feMerge>
<feComposite in="all" in2="SourceAlpha" operator="in"/>
</filter>
<filter id="hanger-fuzz" x="-10%" y="-10%" width="120%" height="120%"><feTurbulence type="turbulence" baseFrequency="2.2" numOctaves="2" seed="5" result="t"/><feDisplacementMap in="SourceGraphic" in2="t" scale=".55" xChannelSelector="R" yChannelSelector="G"/></filter>
<mask id="hanger-cut" maskUnits="userSpaceOnUse" x="-40" y="-40" width="80" height="160"><rect x="-40" y="-40" width="80" height="160" fill="#fff"/><path d="${slitCut}" fill="#000"/></mask>
<clipPath id="hanger-ballclip"><circle cx="${B[0]}" cy="${B[1]}" r="${BR}"/></clipPath>
<clipPath id="hanger-clip"><path d="${body}" clip-rule="evenodd"/></clipPath>
<clipPath id="hanger-holeclip"><path d="${hole(HR + 0.05)}"/></clipPath>
<linearGradient id="hanger-lift" x1="0" y1="0" x2="0" y2="1"><stop offset="0" stop-color="#000" stop-opacity=".0"/><stop offset=".25" stop-color="#000" stop-opacity=".5"/><stop offset="1" stop-color="#000" stop-opacity=".75"/></linearGradient>
</defs>
<circle cx="${R[0] + 1.6}" cy="${R[1] + 2.2}" r="${RR}" fill="#000" opacity=".55" filter="url(#hanger-blur1)"/>
<circle cx="${R[0]}" cy="${R[1]}" r="${RR}" fill="url(#hanger-rose)"/>
<circle cx="${R[0]}" cy="${R[1]}" r="${RR - 0.6}" fill="none" stroke="#fff3c8" stroke-width=".35" opacity=".5" stroke-dasharray="14 80" stroke-dashoffset="-38"/>
<circle cx="${R[0] - 1}" cy="${R[1] + 1.4}" r="${RR - 3.6}" fill="url(#hanger-rosein)" opacity=".9"/>
<circle cx="${R[0] - 1}" cy="${R[1] + 1.4}" r="${RR - 3.6}" fill="none" stroke="#3a270a" stroke-width=".4" opacity=".6"/>
<path d="${shank(R, P)}" fill="url(#hanger-shank)"/>
<g transform="translate(2.2 2.4) ${CT}"><path d="${body}" fill-rule="evenodd" transform="matrix(1 0 .07 1.03 0 0)" fill="url(#hanger-lift)" filter="url(#hanger-blur3)"/></g>
<g transform="translate(.7 .8) ${CT}"><path d="${body}" fill-rule="evenodd" fill="#000" opacity=".55" filter="url(#hanger-blur05)" mask="url(#hanger-cut)"/></g>
<g transform="${CT}">
<g mask="url(#hanger-cut)">
<path d="${body}" transform="translate(.45 .55)" fill-rule="evenodd" fill="#4a070d"/>
<g filter="url(#hanger-fuzz)"><path d="${body}" transform="translate(-.18 -.2)" fill-rule="evenodd" fill="#e0767a"/></g>
<g filter="url(#hanger-tooth)"><path d="${body}" fill-rule="evenodd" fill="url(#hanger-face)"/></g>
<g clip-path="url(#hanger-clip)"><rect x="${-FW}" y="${-NR}" width="${FW * 2}" height="${BOT + NR}" fill="url(#hanger-sheen)"/>${fibres}
<path d="${hole(HR + 0.35)}" fill="none" stroke="#2a0306" stroke-width=".6" opacity=".35" transform="translate(.3 .3)" filter="url(#hanger-blur05)"/>
</g>
</g>
<g clip-path="url(#hanger-holeclip)"><path d="${hole(HR + 0.3)}" transform="translate(.5 .6)" fill="none" stroke="#4a070d" stroke-width="1.2"/></g>
<path d="${slitW}" fill="#120708" opacity=".85"/>
<path d="M${f(s0[0] - 0.4 + nx * 0.55)} ${f(s0[1] - 0.3 + ny * 0.55)}L${f(s1[0] + nx * 0.25)} ${f(s1[1] + ny * 0.25)}" stroke="#e98a8c" stroke-width=".22" opacity=".8"/>
</g>
<path d="${shank(P, B)}" fill="url(#hanger-shank)"/>
<ellipse cx="${f(P[0] + dx * 0.12)}" cy="${f(P[1] + dy * 0.12)}" rx="${SR + 0.5}" ry="1.2" transform="rotate(${f(Math.atan2(dy, dx) * 180 / Math.PI + 90)} ${f(P[0] + dx * 0.12)} ${f(P[1] + dy * 0.12)})" fill="#2a1a05" opacity=".5" filter="url(#hanger-blur05)"/>
<circle cx="${B[0] + 3.4}" cy="${B[1] + 4}" r="${BR + 0.4}" fill="#1a0204" opacity=".6" filter="url(#hanger-blur3)"/>
<circle cx="${B[0] + 1.2}" cy="${B[1] + 1.5}" r="${BR}" fill="#1a0204" opacity=".45" filter="url(#hanger-blur1)"/>
<circle cx="${B[0]}" cy="${B[1]}" r="${BR}" fill="url(#hanger-ball)"/>
<circle cx="${B[0]}" cy="${B[1]}" r="${BR}" fill="url(#hanger-redref)"/>
<g clip-path="url(#hanger-ballclip)"><ellipse cx="${B[0] + 1}" cy="${B[1] + 3.2}" rx="${BR * 1.3}" ry="2.2" transform="rotate(-14 ${B[0]} ${B[1]})" fill="#2a1804" opacity=".42" filter="url(#hanger-blur1)"/>
<path d="M${f(B[0] - 6.8)} ${f(B[1] - 4)}C${f(B[0] - 7.6)} ${f(B[1])} ${f(B[0] - 6.2)} ${f(B[1] + 4)} ${f(B[0] - 4.2)} ${f(B[1] + 6.4)}" fill="none" stroke="#1e1306" stroke-width="1.3" opacity=".35" filter="url(#hanger-blur05)"/></g>
<path d="M${f(B[0] - BR + 1.2)} ${f(B[1] + 2)}A${BR - 1.2} ${BR - 1.2} 0 0 0 ${f(B[0] + 2)} ${f(B[1] + BR - 1.2)}" fill="none" stroke="#ffe2a0" stroke-width=".5" opacity=".45" filter="url(#hanger-blur05)"/>
<ellipse cx="${B[0] - 3.8}" cy="${B[1] - 4.4}" rx="3.3" ry="2.1" transform="rotate(-40 ${B[0] - 3.8} ${B[1] - 4.4})" fill="#fffbe8" opacity=".85" filter="url(#hanger-blur05)"/>
<ellipse cx="${B[0] - 4.4}" cy="${B[1] - 5}" rx="1.3" ry=".75" transform="rotate(-40 ${B[0] - 4.4} ${B[1] - 5})" fill="#fff"/>
<path d="M${f(B[0] + 4.5)} ${f(B[1] - 7.5)}a8.5 8.5 0 0 1 3.4 4.2" fill="none" stroke="#fff4d0" stroke-width=".6" stroke-linecap="round" opacity=".55"/>
<circle cx="${B[0]}" cy="${B[1]}" r="${BR - 0.2}" fill="none" stroke="#2a1a05" stroke-width=".4" opacity=".55"/>`,
    mono: `<defs>
<mask id="hanger-mrose" maskUnits="userSpaceOnUse" x="0" y="0" width="108" height="108"><rect width="108" height="108" fill="#fff"/><g transform="${CT}"><path d="${outline}" fill="#000" stroke="#000" stroke-width="2.4"/></g><circle cx="${B[0]}" cy="${B[1]}" r="${BR + 1.6}" fill="#000"/></mask>
<mask id="hanger-mcard" maskUnits="userSpaceOnUse" x="0" y="0" width="108" height="108"><rect width="108" height="108" fill="#fff"/><circle cx="${B[0]}" cy="${B[1]}" r="${BR + 1.6}" fill="#000"/><g transform="${CT}"><path d="${slitW}" fill="#000" stroke="#000" stroke-width=".9"/></g></mask>
</defs>
<g mask="url(#hanger-mrose)"><path d="${circ(R, RR)}${circ([R[0] - 1, R[1] + 1.4], RR - 3.6)}" fill-rule="evenodd" opacity=".55"/></g>
<g mask="url(#hanger-mcard)"><g transform="${CT}"><path d="${body}" fill-rule="evenodd"/></g></g>
<circle cx="${B[0]}" cy="${B[1]}" r="${BR}"/>`,
})
})()
