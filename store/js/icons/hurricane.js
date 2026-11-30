;(() => {
const { f, seeded, grain, smooth } = ICONS.helpers
const EX = 57, EY = 64, SQ = 0.6, PK = 0.0065, G = 0.9
const LX = 84, LY = 140, LR = 112
let rnd = seeded(41)

const P = ([u, v]) => {
    const s = Math.max(0.35, 1 + PK * v * G) * G
    return [EX + u * s, EY + v * SQ * s]
}
const pr = pts => pts.map(P)

const spiral = (a0, rIn, rOut, turns, n) => {
    const c = []
    for (let i = 0; i <= n; i++) {
        const t = i / n
        c.push([rIn * Math.pow(rOut / rIn, t), a0 + t * turns * Math.PI * 2, t])
    }
    return c
}

const arm = (a0, rIn, rOut, wIn, wOut, turns, jit = 0.35, n = 40) => {
    const c = spiral(a0, rIn, rOut, turns, n)
    const L = [], R = []
    c.forEach(([r, a, t], i) => {
        const env = Math.min(1, (i + 1) / 4) * (i > n - 10 ? (n - i + 0.6) / 10.6 : 1)
        const hw = (wIn + (wOut - wIn) * Math.pow(t, 0.7)) / 2 * env * (1 - jit / 2 + rnd() * jit)
        L.push([(r - hw * 0.8) * Math.cos(a), (r - hw * 0.8) * Math.sin(a)])
        R.push([(r + hw * 1.2) * Math.cos(a), (r + hw * 1.2) * Math.sin(a)])
    })
    return smooth(pr([...L, ...R.reverse()]), true)
}

const blob = (cu, cv, r, k = 0.12, n = 22) => {
    const pts = []
    const ph = rnd() * 6
    for (let i = 0; i < n; i++) {
        const a = i / n * Math.PI * 2
        const rr = r * (1 + k * Math.sin(a * 3 + ph) + k * 0.6 * Math.sin(a * 5 + ph * 2) + (rnd() - 0.5) * k)
        pts.push([cu + rr * Math.cos(a), cv + rr * Math.sin(a)])
    }
    return smooth(pr(pts), true)
}

const ring = (r, n = 40, k = 0.06) => {
    const pts = []
    for (let i = 0; i < n; i++) {
        const a = i / n * Math.PI * 2
        const rr = r * (1 + k * Math.sin(a * 2 + 0.7) + k * 0.5 * Math.sin(a * 5 + 1.3) + k * 0.35 * Math.sin(a * 13 + 2) + (rnd() - 0.5) * k * 0.6)
        pts.push([rr * Math.cos(a), rr * Math.sin(a)])
    }
    return pts
}

rnd = seeded(7)
const EYE = 8.4
const rimLocal = ring(EYE, 64, 0.06)
const rimPts = pr(rimLocal)
const rim = smooth(rimPts, true)
const floorPts = pr(rimLocal.map(([u, v]) => [u * 0.88, v * 0.7])).map(([x, y]) => [x + 0.4, y + 2])
const floor = smooth(floorPts, true)
rnd = seeded(8)
let terraces = ''
const wallPts = [...rimPts, ...rimPts.map(([x, y]) => [x + 0.35, y])]
wallPts.forEach(([x, y], j) => {
    const i = j % rimPts.length
    const [fx, fy] = floorPts[i]
    const a = i / rimPts.length * Math.PI * 2
    const lit = 0.5 + 0.5 * Math.cos(a + 0.5)
    const g = Math.max(10, Math.min(250, Math.round(25 + lit * lit * 185 + (rnd() - 0.5) * 110)))
    const c = `rgb(${Math.max(0, g - 14)},${Math.max(0, g - 6)},${Math.min(255, g + 22)})`
    terraces += `<path d="M${f(x)} ${f(y - 0.4)}L${f(fx)} ${f(fy)}" stroke="${c}" stroke-width="${f(0.45 + rnd() * 0.6)}" opacity="${f(0.5 + rnd() * 0.45)}"/>`
})

rnd = seeded(41)
const arms = [
    [0.4, 12, 110, 10, 7, 1.2, 0.9],
    [2.5, 13, 90, 8, 4.5, 1.05, 0.75],
    [4.6, 14, 72, 6, 3.5, 0.9, 0.6],
]
const feeders = [
    [1.5, 34, 100, 4, 2.5, 0.55, 0.3],
    [5.7, 38, 96, 3.5, 2, 0.5, 0.25],
]
const armD = arms.map(([a, ri, ro, wi, wo, tu, o]) => [arm(a, ri, ro, wi, wo, tu), o])
const feedD = feeders.map(([a, ri, ro, wi, wo, tu, o]) => [arm(a, ri, ro, wi, wo, tu, 0.5), o])
rnd = seeded(12)
const cdo = blob(0, 0, 16, 0.14)
const monoArms = arms.map(([a, ri, ro, wi, wo, tu]) => `<path d="${arm(a, ri, ro * 0.8, wi * 1.25, wo * 1.6, tu * 0.85, 0)}"/>`).join('')

rnd = seeded(13)
let tops = ''
for (let i = 0; i < 26; i++) {
    const a = rnd() * Math.PI * 2
    const r = EYE + 2 + rnd() * 9
    tops += `<path d="${blob(r * Math.cos(a), r * Math.sin(a), 1 + rnd() * 1.8, 0.2, 10)}" opacity="${f(0.6 + rnd() * 0.4)}"/>`
}
arms.forEach(([a0, ri, , , , tu]) => {
    for (let k = 0; k < 6; k++) {
        const t = 0.05 + rnd() * 0.35
        const r = ri * Math.pow(70 / ri, t), a = a0 + t * tu * Math.PI * 2
        tops += `<path d="${blob(r * Math.cos(a), r * Math.sin(a), 0.8 + rnd() * 1.2, 0.2, 10)}" opacity="${f(0.4 + rnd() * 0.4)}"/>`
    }
})

rnd = seeded(14)
let streaks = ''
arms.forEach(([a0, ri, ro, wi, , tu]) => {
    for (let k = 0; k < 10; k++) {
        const off = (rnd() - 0.5) * 0.35
        const r0 = ri + rnd() * 8
        const pts = spiral(a0 + off, r0, ro * (0.4 + rnd() * 0.5), tu * (0.5 + rnd() * 0.4), 20).map(([r, b]) => [r * Math.cos(b), r * Math.sin(b)])
        streaks += `<path d="${smooth(pr(pts))}" fill="none" stroke="#fff" stroke-width="${f(0.4 + rnd() * 1.2)}" opacity="${f(0.2 + rnd() * 0.4)}"/>`
    }
})
rnd = seeded(15)
let lip = ''
for (let i = 0; i < 22; i++) {
    const a = i / 22 * Math.PI * 2 + (rnd() - 0.5) * 0.2
    const near = Math.sin(a) > 0
    const r = EYE + (near ? 0.4 : 1.2) + rnd() * 1.2
    lip += `<path d="${blob(r * Math.cos(a), r * Math.sin(a), (near ? 1.1 : 0.8) + rnd() * 1.1, 0.25, 10)}" opacity="${f(0.7 + rnd() * 0.3)}"/>`
}
let ot = ''
for (let i = 0; i < 16; i++) {
    const a = rnd() * Math.PI * 2
    const r = EYE + 1.6 + rnd() * 5
    const [x, y] = P([r * Math.cos(a), r * Math.sin(a)])
    const rr = 0.7 + rnd() * 0.9
    ot += `<ellipse cx="${f(x + rr * 0.5)}" cy="${f(y + rr * 0.35)}" rx="${f(rr * 1.15)}" ry="${f(rr * 0.75)}" fill="#1b2d66" opacity=".35" filter="url(#hurricane-feather)"/><ellipse cx="${f(x)}" cy="${f(y)}" rx="${f(rr)}" ry="${f(rr * 0.68)}" fill="url(#hurricane-top)"/>`
}
const wallGlow = smooth(pr(ring(EYE + 4.5, 40, 0.03)), true)
const density = `
<path d="${cdo}" opacity=".85"/>${streaks}
${armD.map(([d, o]) => `<path d="${d}" opacity="${o}"/>`).join('')}
${feedD.map(([d, o]) => `<path d="${d}" opacity="${o}"/>`).join('')}
<path d="${smooth(pr(ring(EYE + 6)), true)}" fill-rule="evenodd" opacity=".9"/>
${tops}`

rnd = seeded(16)
let cirrus = ''
const outflow = [0.6, 2.7, 4.7]
outflow.forEach(a0 => {
    for (let k = 0; k < 14; k++) {
        const a = a0 + (rnd() - 0.5) * 0.9
        const ri = 30 + rnd() * 18
        const pts = spiral(a, ri, ri + 20 + rnd() * 30, 0.16 + rnd() * 0.12, 14).map(([r, b]) => [r * Math.cos(b), r * Math.sin(b)])
        cirrus += `<path d="${smooth(pr(pts))}" stroke-width="${f(0.25 + rnd() * 0.6)}" opacity="${f(0.15 + rnd() * 0.3)}"/>`
    }
})

rnd = seeded(17)
let cumulusField = ''
for (let i = 0; i < 90; i++) {
    const u = (rnd() - 0.5) * 220, v = -90 + rnd() * 170
    const rr = Math.hypot(u, v)
    if (rr < 50) continue
    const [x, y] = P([u, v])
    if (x < 6 || x > 102 || y < 6 || y > 104) continue
    const s = Math.max(0.35, 1 + PK * v)
    cumulusField += `<ellipse cx="${f(x)}" cy="${f(y)}" rx="${f((0.5 + rnd() * 1.6) * s)}" ry="${f((0.3 + rnd() * 0.8) * s * SQ)}" opacity="${f(0.15 + rnd() * 0.3)}"/>`
}

const earth = `<circle cx="${LX}" cy="${LY}" r="${LR}"/>`

const cloudFilter = `<filter id="hurricane-cloud" filterUnits="userSpaceOnUse" x="0" y="0" width="108" height="108" color-interpolation-filters="sRGB">
<feGaussianBlur in="SourceAlpha" stdDeviation="1.2" result="D"/>
<feTurbulence type="fractalNoise" baseFrequency="0.2 0.32" numOctaves="4" seed="3" result="T"/>
<feColorMatrix in="T" values="0 0 0 0 0  0 0 0 0 0  0 0 0 0 0  1.3 0 0 0 -0.15" result="N"/>
<feComposite in="D" in2="N" operator="arithmetic" k1="0.6" k2="0.55" k4="-0.06" result="H"/>
<feGaussianBlur in="H" stdDeviation=".12" result="Hs"/><feDiffuseLighting in="Hs" surfaceScale="2.1" diffuseConstant="1.1" lighting-color="#fff" result="L"><feDistantLight azimuth="215" elevation="56"/></feDiffuseLighting>
<feColorMatrix in="L" values="0.62 0 0 0 0.4  0 0.6 0 0 0.42  0 0 0.5 0 0.5  0 0 0 1 0" result="Lc"/>
<feComponentTransfer in="H" result="C"><feFuncA type="table" tableValues="0 0.2 0.72 0.96 1"/></feComponentTransfer>
<feComposite in="Lc" in2="C" operator="in"/>
</filter>`

ICONS.add({
    slug: 'hurricane',
    name: 'Eye',
    note: 'The eye of a hurricane is still and clear while the storm wheels round it: the quiet you get while the noise goes on without you.',
    style: 'Satellite imagery from orbit · cloud white on deep ultramarine ocean, faint cyan haze · storm seen at an angle under a curved horizon',
    bg: `<defs>
<linearGradient id="hurricane-space" x1="0" y1="0" x2=".6" y2="1"><stop offset="0" stop-color="#010309"/><stop offset="1" stop-color="#040b22"/></linearGradient>
<radialGradient id="hurricane-sea" gradientUnits="userSpaceOnUse" cx="${LX}" cy="${LY}" r="${LR}"><stop offset=".6" stop-color="#0d2f9e"/><stop offset=".86" stop-color="#0a2688"/><stop offset=".95" stop-color="#1a4cae"/><stop offset=".99" stop-color="#58aee2"/><stop offset="1" stop-color="#b5e6ff"/></radialGradient>
<radialGradient id="hurricane-glow" gradientUnits="userSpaceOnUse" cx="${LX}" cy="${LY}" r="${LR + 6}"><stop offset="${f(LR / (LR + 6) - 0.004)}" stop-color="#9fe6ff" stop-opacity=".9"/><stop offset="${f(LR / (LR + 6) + 0.012)}" stop-color="#3f8fe0" stop-opacity=".45"/><stop offset="1" stop-color="#1a3c9a" stop-opacity="0"/></radialGradient>
<radialGradient id="hurricane-vig" cx=".42" cy=".3" r=".85"><stop offset=".55" stop-color="#000418" stop-opacity="0"/><stop offset="1" stop-color="#000418" stop-opacity=".55"/></radialGradient>
<filter id="hurricane-swell" filterUnits="userSpaceOnUse" x="0" y="0" width="108" height="108"><feTurbulence type="fractalNoise" baseFrequency="0.05 0.12" numOctaves="4" seed="9"/><feColorMatrix values="0 0 0 0 .25  0 0 0 0 .55  0 0 0 0 .95  0 0 0 -1.6 1.05"/></filter>
<filter id="hurricane-puff" filterUnits="userSpaceOnUse" x="0" y="0" width="108" height="108"><feGaussianBlur stdDeviation=".35"/></filter>
<radialGradient id="hurricane-cyan"><stop offset="0" stop-color="#4fd2f2" stop-opacity=".28"/><stop offset=".6" stop-color="#36b4e6" stop-opacity=".12"/><stop offset="1" stop-color="#36b4e6" stop-opacity="0"/></radialGradient>
<clipPath id="hurricane-earth-c">${earth}</clipPath>
</defs>
<rect width="108" height="108" fill="url(#hurricane-space)"/>
<circle cx="${LX}" cy="${LY}" r="${LR + 6}" fill="url(#hurricane-glow)"/>
<g clip-path="url(#hurricane-earth-c)">
<rect width="108" height="108" fill="url(#hurricane-sea)"/>
<rect width="108" height="108" filter="url(#hurricane-swell)" opacity=".16"/>
<ellipse cx="${EX}" cy="${EY + 4}" rx="52" ry="30" fill="url(#hurricane-cyan)"/>
<g fill="#e8f4ff" filter="url(#hurricane-puff)">${cumulusField}</g>
<rect width="108" height="108" fill="url(#hurricane-vig)"/>
</g>
${grain('hurricane-grain', { dark: 0.07, light: 0.04, freq: 1.3 })}`,
    fg: `<defs>
${cloudFilter}
<filter id="hurricane-shade" filterUnits="userSpaceOnUse" x="0" y="0" width="108" height="108"><feGaussianBlur stdDeviation="1.6"/></filter>
<filter id="hurricane-wisp" filterUnits="userSpaceOnUse" x="0" y="0" width="108" height="108"><feTurbulence type="fractalNoise" baseFrequency="0.25 0.4" numOctaves="3" seed="6" result="n"/><feDisplacementMap in="SourceGraphic" in2="n" scale="2" xChannelSelector="R" yChannelSelector="G"/><feGaussianBlur stdDeviation=".4"/></filter>
<filter id="hurricane-terrace" filterUnits="userSpaceOnUse" x="0" y="0" width="108" height="108" color-interpolation-filters="sRGB"><feTurbulence type="fractalNoise" baseFrequency="0.9 0.12" numOctaves="3" seed="5" result="n"/><feColorMatrix in="n" values="0 0 0 0 1  0 0 0 0 1  0 0 0 0 1  0 0 0 -1.2 0.75" result="w"/><feComposite in="w" in2="SourceGraphic" operator="in" result="m"/><feBlend in="m" in2="SourceGraphic" mode="multiply"/></filter>
<linearGradient id="hurricane-wall" x1="0" y1=".5" x2="1" y2=".5"><stop offset="0" stop-color="#141e44"/><stop offset=".4" stop-color="#34466e"/><stop offset=".75" stop-color="#b4c2dc"/><stop offset="1" stop-color="#f6f8fc"/></linearGradient>
<radialGradient id="hurricane-floor" cx=".55" cy=".55" r=".6"><stop offset="0" stop-color="#0a2a8c"/><stop offset=".55" stop-color="#061a64"/><stop offset="1" stop-color="#030c3a"/></radialGradient>
<linearGradient id="hurricane-depth" x1="0" y1="0" x2="0" y2="1"><stop offset=".3" stop-color="#0a1440" stop-opacity="0"/><stop offset=".62" stop-color="#050c30" stop-opacity=".5"/></linearGradient>
<radialGradient id="hurricane-top" cx=".35" cy=".3" r=".7"><stop offset="0" stop-color="#fff"/><stop offset=".6" stop-color="#f2f6ff" stop-opacity=".9"/><stop offset="1" stop-color="#dfe7f7" stop-opacity="0"/></radialGradient>
<radialGradient id="hurricane-mist" cx=".35" cy=".4" r=".7"><stop offset="0" stop-color="#7fd8f0" stop-opacity=".22"/><stop offset="1" stop-color="#7fd8f0" stop-opacity="0"/></radialGradient>
<radialGradient id="hurricane-stadium" cx=".5" cy=".5" r=".5"><stop offset=".55" stop-color="#fff" stop-opacity="0"/><stop offset=".78" stop-color="#fff" stop-opacity=".55"/><stop offset="1" stop-color="#fff" stop-opacity="0"/></radialGradient>
<filter id="hurricane-feather" filterUnits="userSpaceOnUse" x="0" y="0" width="108" height="108"><feGaussianBlur stdDeviation=".45"/></filter>
<filter id="hurricane-bloom" filterUnits="userSpaceOnUse" x="0" y="0" width="108" height="108"><feGaussianBlur stdDeviation="1.4"/></filter>
<radialGradient id="hurricane-limbg" gradientUnits="userSpaceOnUse" cx="${EX - 4}" cy="${EY - 8}" r="62"><stop offset=".45" stop-color="#fff"/><stop offset="1" stop-color="#8a8a8a"/></radialGradient>
<mask id="hurricane-limb" maskUnits="userSpaceOnUse" x="0" y="0" width="108" height="108"><rect width="108" height="108" fill="url(#hurricane-limbg)"/></mask>
<clipPath id="hurricane-near-c"><rect x="0" y="${EY + 0.5}" width="108" height="20"/></clipPath>
<clipPath id="hurricane-rim-c"><path d="${rim}"/></clipPath>
<clipPath id="hurricane-earth-f">${earth}</clipPath>
</defs>
<g clip-path="url(#hurricane-earth-f)">
<g fill="#000414" opacity=".55" filter="url(#hurricane-shade)" transform="translate(1.6 2.2)">${density}</g>
<g fill="none" stroke="#eef6ff" stroke-linecap="round" filter="url(#hurricane-wisp)">${cirrus}</g>
<g fill="#fff" filter="url(#hurricane-cloud)" mask="url(#hurricane-limb)">${density}</g>
</g>
<path d="${wallGlow}" fill="#fff" opacity=".65" filter="url(#hurricane-bloom)"/>
<g clip-path="url(#hurricane-rim-c)">
<path d="${rim}" fill="url(#hurricane-wall)"/>
<g stroke-linecap="round" filter="url(#hurricane-feather)">${terraces}</g>
<path d="${rim}" fill="url(#hurricane-depth)"/>
<path d="${floor}" fill="url(#hurricane-floor)"/>
<path d="${floor}" fill="url(#hurricane-mist)"/>
<path d="${floor}" fill="none" stroke="#020822" stroke-width="1.2" opacity=".55" filter="url(#hurricane-feather)"/>
</g>
<g fill="#fff" filter="url(#hurricane-cloud)">${lip}</g>
<g clip-path="url(#hurricane-near-c)"><path d="${rim}" fill="none" stroke="#fbfdff" stroke-width="1.5" opacity=".75" filter="url(#hurricane-feather)"/></g>
`,
    mono: `<defs><mask id="hurricane-m" maskUnits="userSpaceOnUse" x="0" y="0" width="108" height="108"><rect width="108" height="108" fill="#000"/>
<g transform="translate(54 56) scale(.84) translate(-54 -56)">
<g fill="#fff"><path d="${smooth(pr(ring(15.5, 40, 0.05)), true)}"/>${monoArms}</g>
<path d="${smooth(pr(rimLocal.map(([u, v]) => [u * 1.12, v * 1.2])), true)}" fill="#000"/>
<circle cx="${LX}" cy="${LY}" r="${LR + 3}" fill="none" stroke="#000" stroke-width="5"/>
<circle cx="${LX}" cy="${LY}" r="${LR + 3}" fill="none" stroke="#fff" stroke-width="2.2"/>
</g>
<rect x="-1" y="-1" width="110" height="110" fill="#000" mask="url(#hurricane-mc)"/>
</mask><radialGradient id="hurricane-mfade" gradientUnits="userSpaceOnUse" cx="54" cy="54" r="54"><stop offset=".62" stop-color="#000"/><stop offset=".72" stop-color="#fff"/></radialGradient><mask id="hurricane-mc" maskUnits="userSpaceOnUse" x="0" y="0" width="108" height="108"><rect x="-1" y="-1" width="110" height="110" fill="#fff"/><circle cx="54" cy="54" r="54" fill="url(#hurricane-mfade)"/></mask></defs>
<rect width="108" height="108" mask="url(#hurricane-m)"/>`,
})
})()
