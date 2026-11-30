;(() => {
const { f, seeded, grain, smooth } = ICONS.helpers
const CX = 54, CY = 49, R = 10.5
const rnd = seeded(23)

const wobble = (r, amp, n, seed, steps = 48) => {
    const r2 = seeded(seed), ph = [r2() * 6.28, r2() * 6.28, r2() * 6.28]
    const pts = []
    for (let i = 0; i < steps; i++) {
        const a = i / steps * Math.PI * 2
        const k = r + amp * (Math.sin(a * n + ph[0]) * 0.6 + Math.sin(a * (n + 3) + ph[1]) * 0.3 + Math.sin(a * 2 + ph[2]) * 0.4)
        pts.push([CX + Math.cos(a) * k, CY + Math.sin(a) * k])
    }
    return smooth(pts, true)
}

const RAYS = []
{
    const r2 = seeded(7)
    let a = r2() * 0.3
    while (a < Math.PI * 2 - 0.12) {
        const w = 0.05 + r2() * 0.1
        RAYS.push({ a, w, len: 34 + r2() * 30, o: 0.35 + r2() * 0.65 })
        a += w * 2 + 0.16 + r2() * 0.34
    }
}
const ray = ({ a, w, len }, r0 = R * 0.7, grow = 1) => {
    const a0 = a - w * grow, a1 = a + w * grow, b0 = a - w * 0.35, b1 = a + w * 0.35
    return `M${f(CX + Math.cos(b0) * r0)} ${f(CY + Math.sin(b0) * r0)}L${f(CX + Math.cos(a0) * len)} ${f(CY + Math.sin(a0) * len)}L${f(CX + Math.cos(a1) * len)} ${f(CY + Math.sin(a1) * len)}L${f(CX + Math.cos(b1) * r0)} ${f(CY + Math.sin(b1) * r0)}Z`
}

const tone = d => {
    const stops = [[0, [196, 240, 232]], [12, [92, 178, 186]], [24, [30, 104, 122]], [38, [12, 52, 72]], [56, [4, 20, 34]], [80, [2, 8, 16]]]
    for (let i = 1; i < stops.length; i++) {
        if (d <= stops[i][0]) {
            const [d0, c0] = stops[i - 1], [d1, c1] = stops[i], t = (d - d0) / (d1 - d0)
            return `rgb(${c0.map((v, k) => Math.round(v + (c1[k] - v) * t)).join(',')})`
        }
    }
    return 'rgb(2,8,16)'
}

let strokes = ''
for (let i = 0; i < 200; i++) {
    const d = 13 + Math.pow(rnd(), 0.75) * 58, len = 3 + rnd() * (4 + d * 0.18)
    const a = rnd() * Math.PI * 2, bend = (rnd() - 0.5) * 0.06
    const pts = []
    for (let k = 0; k <= 3; k++) {
        const dd = d + len * k / 3, aa = a + bend * k
        pts.push([CX + Math.cos(aa) * dd, CY + Math.sin(aa) * dd])
    }
    const lighter = rnd() < 0.45
    const c = tone(Math.max(0, d + (lighter ? -8 - rnd() * 8 : 4 + rnd() * 10)))
    strokes += `<path d="${smooth(pts)}" fill="none" stroke="${c}" stroke-width="${f(1.2 + rnd() * 3)}" stroke-linecap="round" opacity="${f(0.12 + rnd() * 0.22)}"/>`
}
for (let i = 0; i < 40; i++) {
    const d = 16 + rnd() * 50, a0 = rnd() * Math.PI * 2, span = (0.3 + rnd() * 0.5) * (14 / d)
    const pts = []
    for (let k = 0; k <= 3; k++) pts.push([CX + Math.cos(a0 + span * k / 3) * d, CY + Math.sin(a0 + span * k / 3) * d])
    strokes += `<path d="${smooth(pts)}" fill="none" stroke="${tone(d - 6)}" stroke-width="${f(0.4 + rnd() * 0.9)}" stroke-linecap="round" opacity="${f(0.1 + rnd() * 0.15)}"/>`
}

let dabs = ''
for (let i = 0; i < 70; i++) {
    const d = 14 + rnd() * 58, a = rnd() * Math.PI * 2
    const x = CX + Math.cos(a) * d, y = CY + Math.sin(a) * d
    dabs += `<ellipse cx="${f(x)}" cy="${f(y)}" rx="${f(2 + rnd() * 4)}" ry="${f(0.4 + rnd() * 0.7)}" transform="rotate(${f(a * 180 / Math.PI + 90 + (rnd() - 0.5) * 30)} ${f(x)} ${f(y)})" fill="${tone(d + (rnd() - 0.5) * 14)}" opacity="${f(0.12 + rnd() * 0.2)}"/>`
}

let motes = ''
for (let i = 0; i < 46; i++) {
    const d = 8 + Math.sqrt(rnd()) * 50, a = rnd() * Math.PI * 2
    const x = CX + Math.cos(a) * d, y = CY + Math.sin(a) * d
    const lit = Math.max(0, 1 - d / 55)
    const r = 0.18 + rnd() * 0.32
    motes += `<circle cx="${f(x)}" cy="${f(y)}" r="${f(r)}" fill="#e6fff6" opacity="${f(0.15 + lit * 0.6 * rnd() + 0.1)}"/>`
}
const BOKEH = [[33, 74, 2.6, 0.22], [77, 34, 1.9, 0.2], [72, 76, 1.3, 0.25], [38, 33, 1.0, 0.3]]
const bokeh = BOKEH.map(([x, y, r, o]) => `<circle cx="${x}" cy="${y}" r="${r}" fill="#bfeee6" opacity="${o}" filter="url(#surface-b08)"/>`).join('')

ICONS.add({
    slug: 'surface',
    name: 'Surface',
    note: 'Suspended far beneath still water, looking up at a small circle of daylight: everything is quiet and distant, and the way back is right there above you.',
    style: 'Oil on canvas, loose concentric brushwork · abyssal navy, teal, pale sea-glass light · Snell\'s window centred with fading rays',
    bg: `<defs>
<radialGradient id="surface-deep" gradientUnits="userSpaceOnUse" cx="${CX}" cy="${CY}" r="66"><stop offset="0" stop-color="#7cc9c6"/><stop offset=".14" stop-color="#2f8a98"/><stop offset=".32" stop-color="#11506a"/><stop offset=".58" stop-color="#062338"/><stop offset="1" stop-color="#01070f"/></radialGradient>
<radialGradient id="surface-vig" gradientUnits="userSpaceOnUse" cx="${CX}" cy="${CY - 4}" r="62"><stop offset=".4" stop-color="#010409" stop-opacity="0"/><stop offset=".8" stop-color="#010409" stop-opacity=".55"/><stop offset="1" stop-color="#000" stop-opacity=".85"/></radialGradient>
<radialGradient id="surface-raygrad" gradientUnits="userSpaceOnUse" cx="${CX}" cy="${CY}" r="62"><stop offset="0" stop-color="#e8fff6" stop-opacity=".8"/><stop offset=".3" stop-color="#9fe3dc" stop-opacity=".35"/><stop offset=".75" stop-color="#4fa3b0" stop-opacity="0"/></radialGradient>
<filter id="surface-brush" x="-10%" y="-10%" width="120%" height="120%"><feTurbulence type="fractalNoise" baseFrequency="0.6" numOctaves="2" seed="5" result="n"/><feDisplacementMap in="SourceGraphic" in2="n" scale="1.2" xChannelSelector="R" yChannelSelector="G" result="d"/><feGaussianBlur in="d" stdDeviation=".7"/></filter>
<filter id="surface-raysoft" x="-20%" y="-20%" width="140%" height="140%"><feTurbulence type="fractalNoise" baseFrequency="0.06 0.12" numOctaves="2" seed="3" result="n"/><feDisplacementMap in="SourceGraphic" in2="n" scale="3" xChannelSelector="R" yChannelSelector="G" result="d"/><feGaussianBlur in="d" stdDeviation="1.4"/></filter>
<filter id="surface-murk" x="0" y="0" width="100%" height="100%"><feTurbulence type="fractalNoise" baseFrequency="0.035" numOctaves="4" seed="11"/><feColorMatrix values="0 0 0 0 .01 0 0 0 0 .05 0 0 0 0 .08 0 0 0 1.8 -.7"/></filter>
<filter id="surface-b08" x="-50%" y="-50%" width="200%" height="200%"><feGaussianBlur stdDeviation=".8"/></filter>
</defs>
<rect width="108" height="108" fill="url(#surface-deep)"/>
<rect width="108" height="108" filter="url(#surface-murk)" opacity=".6"/>
<g filter="url(#surface-brush)">${dabs}${strokes}</g>
<g filter="url(#surface-raysoft)" fill="url(#surface-raygrad)">${RAYS.map(r => `<path d="${ray(r, R * 0.7, 1.6)}" opacity="${f(r.o)}"/>`).join('')}</g>
<rect width="108" height="108" fill="url(#surface-vig)"/>
${motes}
${bokeh}
${grain('surface-grain', { dark: 0.14, light: 0.07, freq: 1.1 })}`,
    fg: `<defs>
<radialGradient id="surface-halo" gradientUnits="userSpaceOnUse" cx="${CX}" cy="${CY}" r="${R * 2.4}"><stop offset=".35" stop-color="#e9fff7" stop-opacity=".45"/><stop offset=".6" stop-color="#9fe0d8" stop-opacity=".15"/><stop offset="1" stop-color="#5fb4bc" stop-opacity="0"/></radialGradient>
<radialGradient id="surface-win" gradientUnits="userSpaceOnUse" cx="${CX - 1.5}" cy="${CY - 1.5}" r="${R * 1.1}"><stop offset="0" stop-color="#fffbe6"/><stop offset=".6" stop-color="#f1fdf8"/><stop offset=".9" stop-color="#d4f4ee"/><stop offset="1" stop-color="#eefffb"/></radialGradient>
<radialGradient id="surface-raycore" gradientUnits="userSpaceOnUse" cx="${CX}" cy="${CY}" r="40"><stop offset=".2" stop-color="#f4fffa" stop-opacity=".5"/><stop offset=".6" stop-color="#bdeee6" stop-opacity=".12"/><stop offset="1" stop-color="#bdeee6" stop-opacity="0"/></radialGradient>
<filter id="surface-ripple" x="-30%" y="-30%" width="160%" height="160%"><feTurbulence type="fractalNoise" baseFrequency="0.12" numOctaves="2" seed="8" result="n"/><feDisplacementMap in="SourceGraphic" in2="n" scale="0.7" xChannelSelector="R" yChannelSelector="G" result="d"/><feGaussianBlur in="d" stdDeviation=".35"/></filter>
<filter id="surface-caustic" x="0" y="0" width="100%" height="100%"><feTurbulence type="turbulence" baseFrequency="0.32" numOctaves="2" seed="14"/><feColorMatrix values="0 0 0 0 .5 0 0 0 0 .8 0 0 0 0 .82 0 0 0 -6 1.1"/></filter>
<filter id="surface-b2" x="-60%" y="-60%" width="220%" height="220%"><feGaussianBlur stdDeviation="2"/></filter>
<filter id="surface-b1" x="-30%" y="-30%" width="160%" height="160%"><feGaussianBlur stdDeviation="1"/></filter>
<filter id="surface-waves" x="0" y="0" width="100%" height="100%"><feTurbulence type="turbulence" baseFrequency="0.16 0.2" numOctaves="2" seed="21"/><feColorMatrix values="0 0 0 0 .75 0 0 0 0 .95 0 0 0 0 .92 0 0 0 -5 1.15"/></filter>
<radialGradient id="surface-wmg" gradientUnits="userSpaceOnUse" cx="${CX}" cy="${CY}" r="${R * 3}"><stop offset=".3" stop-color="#fff" stop-opacity="0"/><stop offset=".4" stop-color="#fff" stop-opacity=".8"/><stop offset=".65" stop-color="#fff" stop-opacity=".25"/><stop offset="1" stop-color="#fff" stop-opacity="0"/></radialGradient>
<mask id="surface-wmask" maskUnits="userSpaceOnUse" x="0" y="0" width="108" height="108"><circle cx="${CX}" cy="${CY}" r="${R * 3}" fill="url(#surface-wmg)"/></mask>
<clipPath id="surface-wclip"><path d="${wobble(R, 0.22, 9, 3, 72)}"/></clipPath>
</defs>
<g filter="url(#surface-b1)" fill="url(#surface-raycore)">${RAYS.filter(r => r.o > 0.6).map(r => `<path d="${ray({ ...r, len: r.len * 0.75 }, R * 0.8, 0.7)}"/>`).join('')}</g>
<circle cx="${CX}" cy="${CY}" r="${f(R * 2.4)}" fill="url(#surface-halo)"/>
<rect x="${CX - R * 3}" y="${CY - R * 3}" width="${R * 6}" height="${R * 6}" filter="url(#surface-waves)" mask="url(#surface-wmask)" opacity=".35"/>
<path d="${wobble(R + 1.2, 0.9, 6, 9)}" fill="#c8f3ec" opacity=".35" filter="url(#surface-b2)"/>
<g filter="url(#surface-ripple)">
<path d="${wobble(R, 0.22, 9, 3, 72)}" fill="url(#surface-win)"/>
<g clip-path="url(#surface-wclip)">
<rect x="${CX - R - 2}" y="${CY - R - 2}" width="${R * 2 + 4}" height="${R * 2 + 4}" filter="url(#surface-caustic)" opacity=".45"/>
<path d="${wobble(R * 0.55, 0.6, 5, 4)}" fill="#fffef6" opacity=".7" filter="url(#surface-b1)"/>
${[[0.86, 0.7, 11, "#8fd4d2", 0.45, 0.5], [0.66, 0.7, 8, "#a6dfda", 0.35, 0.4], [0.42, 0.6, 6, "#bfe9e2", 0.3, 0.3]].map(([k, amp, n, c, w, o], i) => `<path d="${wobble(R * k, amp, n, 20 + i, 72)}" fill="none" stroke="${c}" stroke-width="${w}" opacity="${o}"/>`).join('')}
</g>
<path d="${wobble(R + 0.5, 0.22, 9, 3, 72)}" fill="none" stroke="#0d4a5c" stroke-width=".7" opacity=".35"/>
</g>`,
    mono: `<defs>
<radialGradient id="surface-mray" gradientUnits="userSpaceOnUse" cx="${CX}" cy="${CY}" r="32"><stop offset=".3" stop-color="#000" stop-opacity=".9"/><stop offset="1" stop-color="#000" stop-opacity="0"/></radialGradient>
<filter id="surface-mblur" x="-20%" y="-20%" width="140%" height="140%"><feGaussianBlur stdDeviation=".7"/></filter>
</defs>
<g fill="url(#surface-mray)" filter="url(#surface-mblur)">${RAYS.filter(r => r.o > 0.5).map(r => `<path d="${ray({ ...r, len: Math.min(r.len, 32) }, R + 1.8, 0.9)}"/>`).join('')}</g>
<path d="${wobble(R, 0.22, 9, 3, 72)}"/>`,
})
})()
