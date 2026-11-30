;(() => {
const { f, seeded, grain } = ICONS.helpers
const S = 'dreams'
const CX = 54, CORE = 58, BASE = 81, TOP = 31
const rnd = seeded(41)

const mix = (a, b, t) => {
    const p = s => [1, 3, 5].map(i => parseInt(s.slice(i, i + 2), 16))
    const A = p(a), B = p(b)
    return '#' + A.map((v, i) => Math.round(v + (B[i] - v) * Math.max(0, Math.min(1, t))).toString(16).padStart(2, '0')).join('')
}

let stars = ''
for (let i = 0; i < 90; i++) {
    const x = rnd() * 108, y = Math.pow(rnd(), 1.2) * 72
    const r = 0.1 + rnd() * rnd() * 0.42
    const o = (0.2 + rnd() * 0.7) * (1 - Math.max(0, (y - 50) / 24))
    stars += `<circle cx="${f(x)}" cy="${f(y)}" r="${f(r)}" fill="${rnd() < .3 ? '#ffe2f0' : '#e6ecff'}" opacity="${f(o)}"/>`
}
const bright = [[24, 20, .9], [83, 15, .75], [74, 33, .55], [31, 43, .5], [90, 46, .45], [16, 33, .5]]
let flares = ''
bright.forEach(([x, y, s]) => {
    flares += `<circle cx="${x}" cy="${y}" r="${f(s * 2.4)}" fill="#cfd8ff" opacity=".22" filter="url(#${S}-b1)"/><circle cx="${x}" cy="${y}" r="${f(s * .5)}" fill="#fff"/><path d="M${f(x - s * 3)} ${y}H${f(x + s * 3)}M${x} ${f(y - s * 3)}V${f(y + s * 3)}" stroke="#e8eeff" stroke-width=".18" opacity=".6"/>`
})

let wisps = ''
for (let i = 0; i < 70; i++) {
    const a = rnd() * Math.PI * 2, d = 6 + rnd() * 40
    const x = CX + Math.cos(a) * d * 1.2, y = 30 + Math.sin(a) * d * 0.7
    if (y > 70) continue
    const near = 1 - Math.min(1, d / 46)
    const col = [`#c2479a`, `#7a3fb0`, `#3a8fb8`, `#e27aa8`, `#4a56c8`][Math.floor(rnd() * 5)]
    wisps += `<ellipse cx="${f(x)}" cy="${f(y)}" rx="${f(4 + rnd() * 12)}" ry="${f(1 + rnd() * 3.5)}" fill="${col}" opacity="${f((0.05 + rnd() * 0.12) * (0.4 + near))}" transform="rotate(${f(-35 + rnd() * 70)} ${f(x)} ${f(y)})"/>`
}

const seaRow = (y, n, rmin, rmax, top, bot, op, seed) => {
    const r = seeded(seed)
    let s = ''
    for (let i = 0; i < n; i++) {
        const x = -8 + (i + r() * 0.8) * (124 / n)
        const rr = rmin + r() * (rmax - rmin)
        const yy = y + (r() - 0.5) * rr * 0.6
        const id = `${S}-sea${seed}-${i}`
        const near = Math.max(0, 1 - Math.abs(x - CX) / 46)
        s += `<linearGradient id="${id}" x1="0" y1="0" x2="0" y2="1"><stop offset="0" stop-color="${mix(top, '#ffd8c0', near * 0.6)}"/><stop offset=".3" stop-color="${mix(top, bot, 0.35)}"/><stop offset="1" stop-color="${bot}"/></linearGradient>`
        s += `<ellipse cx="${f(x)}" cy="${f(yy)}" rx="${f(rr * 2.1)}" ry="${f(rr * 0.75)}" fill="url(#${id})" opacity="${op}"/>`
    }
    return s
}
const sea = [
    seaRow(70.5, 18, 1.6, 2.6, '#c47ea2', '#5a3a7a', .85, 3),
    seaRow(74, 15, 2.2, 3.6, '#d08ca2', '#3e2a66', .95, 5),
    seaRow(79, 12, 3, 5, '#d496a2', '#2e2260', 1, 7),
    seaRow(87, 9, 4.5, 7, '#b080a4', '#1e1648', 1, 9),
    seaRow(99, 7, 6.5, 10, '#7a5a96', '#120c30', 1, 11),
].join('')

const billows = []
const prof = t => 10 + Math.sin(t * Math.PI * 1.2) * 2.4 - t * 6
const spine = t => CX + Math.sin(t * 2.6) * 2.2 + t * 2.4
for (let i = 0; i < 110; i++) {
    const t = Math.pow(rnd(), 0.9) * 0.94
    const y = BASE - 3 - t * (BASE - TOP - 6)
    const u = (rnd() * 2 - 1)
    const edge = Math.abs(u)
    const x = spine(t) + u * prof(t) * 0.95
    const r = (5.6 - t * 3.2) * (0.6 + rnd() * 0.5) * (1 - edge * 0.15)
    billows.push({ x, y: y + edge * 1.5, r, t, z: rnd() })
}
[[-1, .12, 7.5], [1, .2, 7], [-1, .42, 5.6], [1, .52, 5.4], [-1, .66, 4.4], [1, .76, 3.8], [0, .86, 3.6], [.4, .93, 2.6]].forEach(([u, t, r]) => {
    billows.push({ x: spine(t) + u * prof(t) * 0.92, y: BASE - 3 - t * (BASE - TOP - 6) - 1, r, t, z: .5 })
})
billows.sort((a, b) => (a.y - a.z * 4) - (b.y - b.z * 4))
const sil = billows.map(b => `<circle cx="${f(b.x)}" cy="${f(b.y)}" r="${f(b.r * 0.95)}"/>`).join('')

let bDefs = '', bBody = ''
billows.forEach((b, i) => {
    const id = `${S}-bl${i}`
    const dx = CX - b.x, dy = CORE - b.y
    const dd = Math.hypot(dx, dy) || 1
    const heat = Math.pow(Math.max(0, 1 - dd / 22), 0.8)
    const neb = Math.max(0, (b.t - 0.45) / 0.55)
    const hi = mix(mix('#e9c6d6', '#ffe4c6', heat), '#eaa6dc', neb)
    const md = mix(mix('#7462aa', '#c88aa8', heat * 0.9), '#8a5ac0', neb)
    const lo = mix(mix('#262058', '#7a4a84', heat), '#4a2c78', neb)
    bDefs += `<linearGradient id="${id}" x1="${f(0.5 - dx / dd * 0.25)}" y1="0" x2="${f(0.5 + dx / dd * 0.25)}" y2="1"><stop offset="0" stop-color="${hi}"/><stop offset=".22" stop-color="${mix(hi, md, .35)}"/><stop offset=".62" stop-color="${md}"/><stop offset="1" stop-color="${mix(md, lo, .7)}"/></linearGradient>`
    bBody += `<ellipse cx="${f(b.x)}" cy="${f(b.y)}" rx="${f(b.r * 1.12)}" ry="${f(b.r * 0.9)}" fill="url(#${id})" opacity="${f(b.t > 0.75 ? 1 - (b.t - 0.75) * 2.4 : 1)}"/>`
})

let dissolve = ''
const plume = [[56, 36], [59, 30], [64, 26], [71, 23], [80, 21], [92, 20]]
const plume2 = [[54, 36], [50, 31], [44, 28], [36, 27], [26, 28]]
const along = (pts, n, cols, wmax, op) => {
    for (let i = 0; i < n; i++) {
        const u = rnd() * (pts.length - 1.001), k = Math.floor(u), q = u - k
        const x = pts[k][0] + (pts[k + 1][0] - pts[k][0]) * q + (rnd() - .5) * 8 * (1 + u * .5)
        const y = pts[k][1] + (pts[k + 1][1] - pts[k][1]) * q + (rnd() - .5) * 6 * (1 + u * .5)
        const ang = Math.atan2(pts[k + 1][1] - pts[k][1], pts[k + 1][0] - pts[k][0]) * 180 / Math.PI
        const fade = 1 - u / (pts.length - 1) * 0.6
        dissolve += `<ellipse cx="${f(x)}" cy="${f(y)}" rx="${f(2 + rnd() * wmax)}" ry="${f(0.6 + rnd() * 1.8)}" fill="${cols[Math.floor(rnd() * cols.length)]}" opacity="${f(op * fade * (0.5 + rnd() * 0.5))}" transform="rotate(${f(ang + (rnd() - .5) * 30)} ${f(x)} ${f(y)})"/>`
    }
}
along(plume, 90, ['#e07ac0', '#b06ae0', '#70b4ea', '#f4b0d4', '#5a6ad8'], 7, .4)
along(plume2, 40, ['#a05ad0', '#5a78d8', '#d070b8'], 6, .22)

let topStars = ''
for (let i = 0; i < 34; i++) {
    const u = rnd() * 4.99, k = Math.floor(u), q = u - k
    const x = plume[k][0] + (plume[k + 1][0] - plume[k][0]) * q + (rnd() - .5) * 9, y = plume[k][1] + (plume[k + 1][1] - plume[k][1]) * q + (rnd() - .5) * 7
    topStars += `<circle cx="${f(x)}" cy="${f(y)}" r="${f(0.12 + rnd() * 0.3)}" fill="#fff6fb" opacity="${f(0.4 + rnd() * 0.6)}"/>`
}

const monoTower = billows.filter(b => b.t < 0.82).map(b => `<ellipse cx="${f(b.x)}" cy="${f(b.y)}" rx="${f(b.r * 1.06)}" ry="${f(b.r * 0.86)}" fill="#fff"/>`).join('')
const spark = (x, y, L, H) => `M${x} ${y - H}Q${x} ${y} ${x + L} ${y}Q${x} ${y} ${x} ${y + H}Q${x} ${y} ${x - L} ${y}Q${x} ${y} ${x} ${y - H}Z`
let monoDust = ''
;[[58.6, 33.4, 2.2], [62.6, 30.4, 1.75], [66.4, 28.4, 1.4], [70, 27.2, 1.1], [73.4, 26.6, .85], [76.6, 26.6, .65]].forEach(([x, y, r]) => { monoDust += `<circle cx="${x}" cy="${y}" r="${r}" fill="#fff"/>` })

ICONS.add({
    slug: S,
    name: 'Dreams',
    note: 'A single cloud glowing from inside, rising out of a sea of clouds until it thins into nebula and stars: drifting somewhere far away.',
    style: 'soft dream painting · indigo space, violet and rose clouds, warm inner glow · one tower of cloud dissolving into cosmos',
    bg: `<defs>
<linearGradient id="${S}-sky" x1="0" y1="0" x2="0" y2="108" gradientUnits="userSpaceOnUse">
<stop offset="0" stop-color="#05061a"/><stop offset=".22" stop-color="#0e1238"/><stop offset=".42" stop-color="#241c58"/><stop offset=".56" stop-color="#4c2a70"/><stop offset=".64" stop-color="#8a4682"/><stop offset=".7" stop-color="#c4708e"/><stop offset=".8" stop-color="#4a3068"/><stop offset="1" stop-color="#140f2c"/></linearGradient>
<radialGradient id="${S}-aura" cx="${CX}" cy="${CORE - 6}" r="44" gradientUnits="userSpaceOnUse"><stop offset="0" stop-color="#ffc8b0" stop-opacity=".35"/><stop offset=".25" stop-color="#d0709e" stop-opacity=".18"/><stop offset=".6" stop-color="#5a3a9a" stop-opacity=".16"/><stop offset="1" stop-color="#1a1a48" stop-opacity="0"/></radialGradient>
<filter id="${S}-neb" x="0" y="0" width="100%" height="100%"><feTurbulence type="fractalNoise" baseFrequency="0.022 0.035" numOctaves="5" seed="7"/><feColorMatrix values="0 0 0 0 .78 0 0 0 0 .3 0 0 0 0 .66 0 0 0 3.2 -1.55"/></filter>
<filter id="${S}-neb2" x="0" y="0" width="100%" height="100%"><feTurbulence type="fractalNoise" baseFrequency="0.03 0.02" numOctaves="5" seed="19"/><feColorMatrix values="0 0 0 0 .22 0 0 0 0 .55 0 0 0 0 .8 0 0 0 3 -1.6"/></filter>
<filter id="${S}-brush" x="-10%" y="-10%" width="120%" height="120%"><feTurbulence type="fractalNoise" baseFrequency="0.06 0.14" numOctaves="3" seed="4"/><feDisplacementMap in="SourceGraphic" scale="3.2" xChannelSelector="R" yChannelSelector="G"/><feGaussianBlur stdDeviation=".55"/></filter>
<filter id="${S}-seaf" x="-10%" y="-10%" width="120%" height="120%"><feTurbulence type="fractalNoise" baseFrequency="0.25" numOctaves="3" seed="12"/><feDisplacementMap in="SourceGraphic" scale="1.6" xChannelSelector="R" yChannelSelector="G"/><feGaussianBlur stdDeviation=".3"/></filter>
<filter id="${S}-b1" x="-100%" y="-100%" width="300%" height="300%"><feGaussianBlur stdDeviation=".9"/></filter>
<filter id="${S}-b4" x="-50%" y="-50%" width="200%" height="200%"><feGaussianBlur stdDeviation="4"/></filter>
<filter id="${S}-canvas" x="0" y="0" width="100%" height="100%"><feTurbulence type="fractalNoise" baseFrequency="0.04 0.7" numOctaves="3" seed="21"/><feColorMatrix values="0 0 0 0 .9 0 0 0 0 .82 0 0 0 0 .95 0 0 0 1.4 -.8"/></filter>
<linearGradient id="${S}-nf" x1="0" y1="0" x2="0" y2="1"><stop offset="0" stop-color="#fff" stop-opacity=".55"/><stop offset=".45" stop-color="#fff" stop-opacity=".9"/><stop offset=".7" stop-color="#fff" stop-opacity=".2"/><stop offset=".8" stop-color="#fff" stop-opacity="0"/></linearGradient>
<mask id="${S}-nm" maskUnits="userSpaceOnUse" x="0" y="0" width="108" height="108"><rect width="108" height="108" fill="url(#${S}-nf)"/></mask>
<linearGradient id="${S}-haze" x1="0" y1="62" x2="0" y2="80" gradientUnits="userSpaceOnUse"><stop offset="0" stop-color="#e6a0b0" stop-opacity="0"/><stop offset=".5" stop-color="#f0b4b4" stop-opacity=".35"/><stop offset="1" stop-color="#f0b4b4" stop-opacity="0"/></linearGradient>
<radialGradient id="${S}-vig" cx=".5" cy=".48" r=".72"><stop offset=".5" stop-color="#000" stop-opacity="0"/><stop offset="1" stop-color="#05031a" stop-opacity=".6"/></radialGradient>
</defs>
<rect width="108" height="108" fill="url(#${S}-sky)"/>
<g mask="url(#${S}-nm)">
<rect width="108" height="80" filter="url(#${S}-neb)" opacity=".75"/>
<rect width="108" height="80" filter="url(#${S}-neb2)" opacity=".6"/>
</g>
<g filter="url(#${S}-brush)">${wisps}</g>
<rect width="108" height="108" fill="url(#${S}-aura)"/>
${stars}
${flares}
<rect y="60" width="108" height="22" fill="url(#${S}-haze)"/>
<g filter="url(#${S}-seaf)">${sea}</g>
<rect width="108" height="108" fill="url(#${S}-vig)"/>
<rect width="108" height="108" filter="url(#${S}-canvas)" opacity=".07"/>
${grain(`${S}-grain`, { freq: 1.2, dark: 0.12, light: 0.06, seed: 3 })}`,
    fg: `<defs>
${bDefs}
<clipPath id="${S}-tc">${sil}</clipPath>
<linearGradient id="${S}-tf" x1="0" y1="${TOP}" x2="0" y2="${BASE}" gradientUnits="userSpaceOnUse"><stop offset="0" stop-color="#7a4ab0" stop-opacity=".3"/><stop offset=".25" stop-color="#8a62b4" stop-opacity=".85"/><stop offset=".55" stop-color="#8a6aac"/><stop offset="1" stop-color="#3a2c6a"/></linearGradient>
<filter id="${S}-sb" x="-50%" y="-50%" width="200%" height="200%"><feGaussianBlur stdDeviation="1.3"/></filter>
<radialGradient id="${S}-core" cx="${CX + 1}" cy="${CORE}" r="17" gradientUnits="userSpaceOnUse" gradientTransform="translate(${CX + 1} ${CORE}) scale(1 1.35) translate(${-CX - 1} ${-CORE})"><stop offset="0" stop-color="#fff6dc" stop-opacity=".95"/><stop offset=".22" stop-color="#ffd2a0" stop-opacity=".7"/><stop offset=".55" stop-color="#f08aa0" stop-opacity=".25"/><stop offset="1" stop-color="#a050a0" stop-opacity="0"/></radialGradient>
<linearGradient id="${S}-foot" x1="0" y1="${BASE - 14}" x2="0" y2="${BASE + 6}" gradientUnits="userSpaceOnUse"><stop offset="0" stop-color="#fff"/><stop offset=".6" stop-color="#fff" stop-opacity=".7"/><stop offset="1" stop-color="#fff" stop-opacity="0"/></linearGradient>
<mask id="${S}-fm" maskUnits="userSpaceOnUse" x="0" y="0" width="108" height="108"><rect width="108" height="108" fill="url(#${S}-foot)"/></mask>
<filter id="${S}-puff" x="-20%" y="-20%" width="140%" height="140%"><feTurbulence type="fractalNoise" baseFrequency="0.3" numOctaves="3" seed="6"/><feDisplacementMap in="SourceGraphic" scale="1.5" xChannelSelector="R" yChannelSelector="G"/><feGaussianBlur stdDeviation=".22"/></filter>
<filter id="${S}-tex" x="0" y="0" width="100%" height="100%"><feTurbulence type="fractalNoise" baseFrequency="0.12 0.45" numOctaves="3" seed="15"/><feColorMatrix values="0 0 0 0 1 0 0 0 0 .92 0 0 0 0 .96 0 0 0 1.6 -.85"/></filter>
<filter id="${S}-glow" x="-60%" y="-60%" width="220%" height="220%"><feGaussianBlur stdDeviation="3.2"/></filter>
<filter id="${S}-fb" x="-50%" y="-50%" width="200%" height="200%"><feGaussianBlur stdDeviation=".7"/></filter><filter id="${S}-pb" x="-50%" y="-50%" width="200%" height="200%"><feGaussianBlur stdDeviation="1.3"/></filter>
</defs>
<ellipse cx="${CX + 1}" cy="${CORE - 2}" rx="17" ry="25" fill="#ffb4a8" opacity=".28" filter="url(#${S}-glow)"/>
<g filter="url(#${S}-pb)" style="mix-blend-mode:screen">${dissolve}</g>
<g mask="url(#${S}-fm)">
<g filter="url(#${S}-puff)">
<g clip-path="url(#${S}-tc)">
<rect x="20" y="10" width="68" height="80" fill="url(#${S}-tf)"/>
</g>
${bBody}
<g clip-path="url(#${S}-tc)">
<rect x="20" y="20" width="68" height="70" fill="url(#${S}-core)" style="mix-blend-mode:screen"/>
<rect x="20" y="10" width="68" height="80" filter="url(#${S}-tex)" opacity=".12"/>
</g>
</g>
</g>

<g filter="url(#${S}-fb)" opacity=".7">${topStars}</g>
<ellipse cx="${CX + 1}" cy="${BASE - 1}" rx="27" ry="4.5" fill="#c88aa6" opacity=".55" filter="url(#${S}-glow)"/>
${topStars}`,
    mono: `<defs><mask id="${S}-mm" maskUnits="userSpaceOnUse" x="0" y="0" width="108" height="108">
<rect width="108" height="108" fill="#000"/>
${monoTower}
<rect x="0" y="${BASE - 3}" width="108" height="40" fill="#000"/>
<path d="${spark(CX + 1, CORE, 4.2, 6.2)}" fill="#000"/>
${monoDust}
</mask></defs><rect width="108" height="108" mask="url(#${S}-mm)"/>`,
})
})()
