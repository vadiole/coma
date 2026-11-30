;(() => {
const { f, seeded, grain, poly } = ICONS.helpers
const S = 'heaven'
const OX = 54, OY = 39, RX = 8.4, RY = 16.5, HZ = 66
const rnd = seeded(31)

const mix = (A, B, t) => {
    const h = s => [1, 3, 5].map(i => parseInt(s.slice(i, i + 2), 16))
    const x = h(A), y = h(B)
    return '#' + x.map((v, i) => Math.round(v + (y[i] - v) * t).toString(16).padStart(2, '0')).join('')
}

const LAYERS = [
    { s: 1, out: 2, floor: 200, n: 260, sz: [1, 3.4], body: '#fde2b0', shad: '#e0a670', lit: '#fffbec', seed: 3 },
    { s: 1.8, out: 1.5, floor: 200, n: 260, sz: [1.8, 5.2], body: '#eecdc0', shad: '#a88aa2', lit: '#fff2dc', seed: 5 },
    { s: 2.8, out: 1.6, floor: 200, n: 210, sz: [3.5, 9.5], body: '#c9c2d8', shad: '#7a82a8', lit: '#f6e6d6', seed: 7, ho: 0.5, hs: 0.72, lo: 0.5 },
]

const wob = (a, seed) => 1 + 0.07 * Math.sin(3 * a + seed) + 0.05 * Math.sin(7 * a + seed * 2) + 0.03 * Math.sin(13 * a + seed)

const layerPuffs = L => {
    const r = seeded(L.seed), out = []
    let n = 0
    while (out.length < L.n && n < 30000) {
        n++
        const a = r() * Math.PI * 2
        const k = Math.pow(r(), 1.4)
        const e0 = L.s * wob(a, L.seed), e = e0 * (1 + k * (L.out - 1))
        const x = OX + Math.cos(a) * RX * e * 1.25, y = OY + Math.sin(a) * RY * e * 0.92
        if (y > L.floor + 2) continue
        const sz = (L.sz[0] + (L.sz[1] - L.sz[0]) * (0.25 + k * 0.75) * (0.6 + r() * 0.6))
        const inner = OX + Math.cos(a) * RX * e0 * 1.25, innerY = OY + Math.sin(a) * RY * e0 * 0.92
        const back = Math.hypot(x - inner, y - innerY)
        out.push({ x, y, r: Math.min(sz, 0.8 + back * 0.9 + r()), k })
    }
    return out.sort((p, q) => q.k - p.k)
}

const puffSet = (L, id) => {
    const pts = layerPuffs(L)
    let m = ''
    for (const p of pts) {
        const dx = OX - p.x, dy = OY - p.y, d = Math.hypot(dx, dy) || 1
        const ux = dx / d, uy = dy / d
        const t = p.k, ho = L.ho || 0.4, hs = L.hs || 0.62
        m += `<circle cx="${f(p.x - ux * p.r * 0.3)}" cy="${f(p.y - uy * p.r * 0.3 + p.r * 0.15)}" r="${f(p.r * 1.1)}" fill="${L.shad}" opacity="${f(0.55 + t * 0.3)}"/>` +
            `<circle cx="${f(p.x)}" cy="${f(p.y)}" r="${f(p.r)}" fill="${mix(L.body, L.shad, t * 0.35)}"/>` +
            `<circle cx="${f(p.x + ux * p.r * ho)}" cy="${f(p.y + uy * p.r * ho)}" r="${f(p.r * hs)}" fill="url(#${id}-lit)" opacity="${f((L.lo || 1) * (1 - t * 0.5))}"/>`
    }
    return { pts, m, lit: `<radialGradient id="${id}-lit"><stop offset="0" stop-color="${L.lit}"/><stop offset=".55" stop-color="${L.lit}" stop-opacity=".6"/><stop offset="1" stop-color="${L.lit}" stop-opacity="0"/></radialGradient>` }
}
const SETS = LAYERS.map((L, i) => puffSet(L, `${S}-l${i}`))

let sea = ''
{
    const r = seeded(17), rows = []
    for (let i = 0; i < 230; i++) {
        const t = Math.pow(r(), 1.1)
        const y = HZ + 0.5 + t * 46, x = -12 + r() * 132
        const near = Math.pow(Math.max(0, 1 - Math.abs(x - OX) / (3 + t * 26)), 0.8)
        rows.push({ x, y, t, near, w: 1.2 + t * 7 + r() * 2 })
    }
    rows.sort((p, q) => p.y - q.y)
    for (const p of rows) {
        const body = mix(mix('#f0d6c4', '#a9afcc', Math.pow(p.t, 0.6)), '#fff8e4', p.near * 0.9)
        const shad = mix(mix('#d2aa98', '#7b84aa', Math.pow(p.t, 0.6)), '#f2cf94', p.near * 0.7)
        const lit = mix(mix('#fff2e2', '#dcdcec', p.t), '#ffffff', p.near)
        sea += `<ellipse cx="${f(p.x)}" cy="${f(p.y + p.w * 0.18)}" rx="${f(p.w * 2.1)}" ry="${f(p.w * 0.62)}" fill="${shad}" opacity=".8"/>` +
            `<ellipse cx="${f(p.x)}" cy="${f(p.y)}" rx="${f(p.w * 2)}" ry="${f(p.w * 0.55)}" fill="${body}"/>` +
            `<ellipse cx="${f(p.x + (OX - p.x) * 0.05)}" cy="${f(p.y - p.w * 0.25)}" rx="${f(p.w * 1.3)}" ry="${f(p.w * 0.26)}" fill="${lit}" opacity="${f(0.55 + p.near * 0.45)}"/>`
    }
}

let rays = ''
for (let i = 0; i < 11; i++) {
    const u = (i + 0.5) / 11 + (rnd() - 0.5) * 0.05
    const a = Math.PI / 2 + (u - 0.5) * 2.3
    const w = 0.03 + rnd() * 0.045, L = 70, sx = OX, sy = OY + 4
    rays += `<path d="${poly([[sx - 1.5, sy], [sx + Math.cos(a - w) * L, sy + Math.sin(a - w) * L], [sx + Math.cos(a + w) * L, sy + Math.sin(a + w) * L], [sx + 1.5, sy]])}" fill="url(#${S}-ray)" opacity="${f(0.35 + rnd() * 0.5)}"/>`
}

let steps = ''
for (let i = 0; i < 8; i++) {
    const t = Math.pow((i + 0.6) / 8, 1.6)
    const y = HZ + 1 + t * 40, w = 1.6 + t * 15
    steps += `<path d="M${f(OX - w)} ${f(y)}Q${OX} ${f(y - 0.5 - t)} ${f(OX + w)} ${f(y)}Q${OX} ${f(y + 0.5 + t * 1.6)} ${f(OX - w)} ${f(y)}Z" fill="#fffcf0" opacity="${f(0.95 - t * 0.25)}"/>`
}

let strokes = ''
for (let i = 0; i < 120; i++) {
    const x = rnd() * 108, y = rnd() * 108
    const ang = Math.atan2(y - OY, x - OX) * 57.3 + 90 + (rnd() - 0.5) * 40
    strokes += `<ellipse cx="${f(x)}" cy="${f(y)}" rx="${f(1.5 + rnd() * 5)}" ry="${f(0.3 + rnd() * 0.6)}" fill="${rnd() < 0.55 ? '#fffaea' : '#8f8aa8'}" opacity="${f(0.05 + rnd() * 0.1)}" transform="rotate(${f(ang)} ${f(x)} ${f(y)})"/>`
}

const ORX = RX * 1.2, ORY = RY * 0.88
const opening = `M${f(OX - ORX)} ${OY}a${f(ORX)} ${f(ORY)} 0 1 0 ${f(ORX * 2)} 0a${f(ORX)} ${f(ORY)} 0 1 0 ${f(-ORX * 2)} 0Z`

let ring = ''
{
    const r = seeded(41)
    for (let i = 0; i < 26; i++) {
        const a = -Math.PI / 2 + (i / 26) * Math.PI * 2
        const off = Math.abs(((a - Math.PI / 2) % (Math.PI * 2) + Math.PI * 3) % (Math.PI * 2) - Math.PI)
        if (off < 0.42) continue
        const rr = 3.3 + r() * 1.3 + (1 - Math.abs(Math.sin(a))) * 0.8
        const e = 1.5 + (r() - 0.5) * 0.06
        ring += `<circle cx="${f(OX + Math.cos(a) * ORX * e)}" cy="${f(OY + Math.sin(a) * ORY * e)}" r="${f(rr)}" fill="#fff"/>`
    }
}
const monoSteps = (() => {
    let m = ''
    for (let i = 0; i < 5; i++) {
        const t = (i + 0.4) / 5, tt = Math.pow(t, 1.3)
        const y = 62 + tt * 30, w = 2.2 + tt * 14, h = 0.9 + tt * 1.6
        m += `<path d="M${f(OX - w)} ${f(y)}Q${OX} ${f(y - h * 0.9)} ${f(OX + w)} ${f(y)}Q${OX} ${f(y + h * 1.1)} ${f(OX - w)} ${f(y)}Z" fill="#fff"/>`
    }
    return m
})()

ICONS.add({
    slug: S,
    name: 'Heaven',
    note: 'Banks of cloud open one behind another onto a gold distance, and a path of light climbs the cloud sea toward it.',
    style: 'Baroque sky after Tiepolo, Turner light · cream, gold, rose and lilac shadow · receding arches of cloud around a bright opening',
    bg: `<defs>
<radialGradient id="${S}-sky" gradientUnits="userSpaceOnUse" cx="${OX}" cy="${OY + 4}" r="64" gradientTransform="translate(0 ${OY + 4}) scale(1 1.15) translate(0 ${-OY - 4})"><stop offset="0" stop-color="#ffffff"/><stop offset=".12" stop-color="#fff2c4"/><stop offset=".3" stop-color="#fad596"/><stop offset=".55" stop-color="#e8bfa6"/><stop offset=".8" stop-color="#aab4d4"/><stop offset="1" stop-color="#8797c0"/></radialGradient>
${SETS.map(s => s.lit).join('')}
<linearGradient id="${S}-haze" x1="0" y1="${HZ - 5}" x2="0" y2="${HZ + 12}" gradientUnits="userSpaceOnUse"><stop offset="0" stop-color="#fff6dc" stop-opacity="0"/><stop offset=".4" stop-color="#fff6dc" stop-opacity=".8"/><stop offset="1" stop-color="#fff6dc" stop-opacity="0"/></linearGradient>
<filter id="${S}-c0" x="-10%" y="-10%" width="120%" height="120%"><feTurbulence type="fractalNoise" baseFrequency="0.22" numOctaves="3" seed="6"/><feDisplacementMap in="SourceGraphic" scale="1.6" xChannelSelector="R" yChannelSelector="G"/><feGaussianBlur stdDeviation=".55"/></filter>
<filter id="${S}-c1" x="-10%" y="-10%" width="120%" height="120%"><feTurbulence type="fractalNoise" baseFrequency="0.15" numOctaves="3" seed="7"/><feDisplacementMap in="SourceGraphic" scale="2.2" xChannelSelector="R" yChannelSelector="G"/><feGaussianBlur stdDeviation=".45"/></filter>
<filter id="${S}-c2" x="-10%" y="-10%" width="120%" height="120%"><feTurbulence type="fractalNoise" baseFrequency="0.1" numOctaves="3" seed="8"/><feDisplacementMap in="SourceGraphic" scale="3" xChannelSelector="R" yChannelSelector="G"/><feGaussianBlur stdDeviation=".4"/></filter>
<filter id="${S}-sf" x="-10%" y="-10%" width="120%" height="120%"><feTurbulence type="fractalNoise" baseFrequency="0.06 0.3" numOctaves="3" seed="2"/><feDisplacementMap in="SourceGraphic" scale="2.2" xChannelSelector="R" yChannelSelector="G"/><feGaussianBlur stdDeviation=".45"/></filter>
<filter id="${S}-tex" x="0" y="0" width="100%" height="100%"><feTurbulence type="fractalNoise" baseFrequency="0.035" numOctaves="4" seed="8"/><feColorMatrix values="0 0 0 0 1 0 0 0 0 .96 0 0 0 0 .88 0 0 0 2 -.9"/></filter>
<filter id="${S}-br" x="-10%" y="-10%" width="120%" height="120%"><feTurbulence type="fractalNoise" baseFrequency="0.06 0.2" numOctaves="2" seed="12"/><feDisplacementMap in="SourceGraphic" scale="2.5" xChannelSelector="R" yChannelSelector="G"/><feGaussianBlur stdDeviation=".35"/></filter>
<radialGradient id="${S}-vig" gradientUnits="userSpaceOnUse" cx="54" cy="52" r="64"><stop offset=".6" stop-color="#36406c" stop-opacity="0"/><stop offset="1" stop-color="#36406c" stop-opacity=".3"/></radialGradient>
</defs>
<rect width="108" height="108" fill="url(#${S}-sky)"/>
<g filter="url(#${S}-c0)">${SETS[0].m}</g>
<rect y="${HZ - 5}" width="108" height="17" fill="url(#${S}-haze)"/>
<g filter="url(#${S}-c1)">${SETS[1].m}</g>
<g filter="url(#${S}-c2)">${SETS[2].m}</g>
<g filter="url(#${S}-sf)">${sea}</g>
<rect width="108" height="108" filter="url(#${S}-tex)" opacity=".1"/>
<g filter="url(#${S}-br)">${strokes}</g>
<rect width="108" height="108" fill="url(#${S}-vig)"/>
${grain(`${S}-grain`, { freq: 1.3, dark: 0.05, light: 0.04, seed: 3 })}`,
    fg: `<defs>
<radialGradient id="${S}-core" gradientUnits="userSpaceOnUse" cx="${OX}" cy="${OY + 3}" r="${RX * 1.3}" gradientTransform="translate(0 ${OY + 3}) scale(1 1.7) translate(0 ${-OY - 3})"><stop offset="0" stop-color="#ffffff"/><stop offset=".45" stop-color="#fffdf2" stop-opacity=".9"/><stop offset="1" stop-color="#fff4cc" stop-opacity="0"/></radialGradient>
<radialGradient id="${S}-ray" gradientUnits="userSpaceOnUse" cx="${OX}" cy="${OY + 4}" r="60"><stop offset=".05" stop-color="#ffffff" stop-opacity=".7"/><stop offset=".4" stop-color="#fff2c8" stop-opacity=".35"/><stop offset="1" stop-color="#ffe6a8" stop-opacity="0"/></radialGradient>
<filter id="${S}-rb" x="-20%" y="-20%" width="140%" height="140%"><feGaussianBlur stdDeviation="1"/></filter>
<filter id="${S}-sb" x="-30%" y="-100%" width="160%" height="300%"><feGaussianBlur stdDeviation=".35 .2"/></filter>
<filter id="${S}-ob" x="-30%" y="-30%" width="160%" height="160%"><feGaussianBlur stdDeviation=".9"/></filter>
</defs>
<g filter="url(#${S}-rb)">${rays}</g>
<path d="${opening}" fill="#fffdf4" opacity=".55" filter="url(#${S}-ob)"/>
<ellipse cx="${OX}" cy="${OY + 3}" rx="${RX * 1.3}" ry="${RX * 2.2}" fill="url(#${S}-core)"/>
<g filter="url(#${S}-sb)">${steps}</g>`,
    mono: `<defs><radialGradient id="${S}-mcore" gradientUnits="userSpaceOnUse" cx="${OX}" cy="${OY}" r="${f(ORX)}" gradientTransform="translate(0 ${OY}) scale(1 ${f(ORY / ORX)}) translate(0 ${-OY})"><stop offset="0" stop-color="#fff"/><stop offset=".55" stop-color="#fff" stop-opacity=".75"/><stop offset="1" stop-color="#fff" stop-opacity="0"/></radialGradient>
<mask id="${S}-mm" maskUnits="userSpaceOnUse" x="0" y="0" width="108" height="108">
<rect width="108" height="108" fill="#000"/>
${ring}
<path d="${opening}" transform="translate(${OX} ${OY}) scale(1.22) translate(${-OX} ${-OY})" fill="#000"/>
<path d="${opening}" fill="url(#${S}-mcore)"/>
${monoSteps}
</mask></defs><rect width="108" height="108" mask="url(#${S}-mm)" transform="translate(54 54) scale(.84) translate(-54 -50)"/>`,
})
})()
