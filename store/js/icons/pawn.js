;(() => {
const { f, seeded, grain, poly } = ICONS.helpers
const BY = 28, BW = 3.8
const balls = [
    { cx: 40, cy: 51, r: 12 },
    { cx: 68, cy: 51, r: 12 },
    { cx: 54, cy: 72, r: 12.6 },
]
const SC = { x: 72.5, y: BY + 5.4 }
const rnd = seeded(31)

const scrollPts = (x0, w0 = BW, tipW = 1.3) => {
    const c = [], R0 = 5.4, turns = 1.08, n = 90, bend = w0 * 0.78
    for (let x = x0; x < SC.x; x += 1) c.push([x, BY, x < 56 ? w0 : w0 + (bend - w0) * (x - 56) / (SC.x - 56)])
    for (let i = 0; i <= n; i++) {
        const t = i / n, a = -Math.PI / 2 + t * turns * 2 * Math.PI, r = R0 * (1 - 0.7 * Math.pow(t, 0.85))
        c.push([SC.x + r * Math.cos(a), SC.y + r * Math.sin(a), bend + (tipW - bend) * Math.pow(t, 0.7)])
    }
    return c
}
const outline = (c) => {
    const L = [], Rr = []
    for (let i = 0; i < c.length; i++) {
        const p = c[Math.max(0, i - 1)], q = c[Math.min(c.length - 1, i + 1)]
        let dx = q[0] - p[0], dy = q[1] - p[1]
        const d = Math.hypot(dx, dy) || 1
        dx /= d; dy /= d
        const h = c[i][2] / 2
        L.push([c[i][0] - dy * h, c[i][1] + dx * h])
        Rr.push([c[i][0] + dy * h, c[i][1] - dx * h])
    }
    return poly(L.concat(Rr.reverse()))
}
const knob = (pts, extra = 0) => {
    const e = pts[pts.length - 1]
    return { x: e[0], y: e[1], r: 1.15 + extra }
}
const hiLine = (c, k = 0.72) => {
    const pts = []
    for (let i = 0; i < c.length - 6; i++) {
        const p = c[Math.max(0, i - 1)], q = c[i + 1]
        let dx = q[0] - p[0], dy = q[1] - p[1]
        const d = Math.hypot(dx, dy) || 1
        const h = c[i][2] / 2 * k
        pts.push([c[i][0] + dy / d * h, c[i][1] - dx / d * h])
    }
    return poly(pts, false)
}
const barMain = scrollPts(4, BW, 1)
const barOut = scrollPts(4, BW + 1.3, 2.3)
const tip = knob(barMain)

const glint = ({ cx, cy, r }, s = 1) => {
    const hx = cx - r * 0.42, hy = cy - r * 0.42, k = r * s
    return `M${f(hx - k * 0.2)} ${f(hy + k * 0.22)}C${f(hx - k * 0.26)} ${f(hy - k * 0.02)} ${f(hx - k * 0.06)} ${f(hy - k * 0.2)} ${f(hx + k * 0.2)} ${f(hy - k * 0.22)}C${f(hx + k * 0.02)} ${f(hy - k * 0.1)} ${f(hx - k * 0.1)} ${f(hy + k * 0.04)} ${f(hx - k * 0.2)} ${f(hy + k * 0.22)}Z`
}
const dot = ({ cx, cy, r }, s = 1) => `<circle cx="${f(cx - r * 0.16)}" cy="${f(cy - r * 0.6)}" r="${f(r * 0.075 * s)}"/>`

const chain = (x, y1, y2) => {
    let back = '', front = '', i = 0
    for (let y = y1; y < y2 - 1; y += 3.1, i++) {
        if (i % 2 === 0) {
            front += `<ellipse cx="${f(x)}" cy="${f(y + 1.9)}" rx="1.6" ry="2.45" fill="none" stroke="#000" stroke-width="2.1"/>`
            front += `<ellipse cx="${f(x)}" cy="${f(y + 1.9)}" rx="1.6" ry="2.45" fill="none" stroke="#2b2925" stroke-width="1.05"/>`
            front += `<path d="M${f(x - 1.25)} ${f(y + 1.3)}q.35 -1.15 1.2 -1.25" stroke="#a49d90" stroke-width=".5" fill="none" stroke-linecap="round"/>`
        } else {
            back += `<rect x="${f(x - 0.85)}" y="${f(y - 0.6)}" width="1.7" height="4.6" rx=".85" fill="#000"/>`
            back += `<rect x="${f(x - 0.35)}" y="${f(y - 0.1)}" width=".55" height="3.4" rx=".27" fill="#5f5a52"/>`
        }
    }
    return back + front
}

const ball = (b, i) => {
    const { cx, cy, r } = b
    const id = `pawn-b${i}`
    return `
<clipPath id="${id}-c"><circle cx="${cx}" cy="${cy}" r="${r}"/></clipPath>
<mask id="${id}-s1" maskUnits="userSpaceOnUse" x="0" y="0" width="108" height="108"><rect width="108" height="108" fill="#fff"/><circle cx="${f(cx - r * 0.2)}" cy="${f(cy - r * 0.24)}" r="${f(r * 0.98)}" fill="#000"/></mask>
<mask id="${id}-s2" maskUnits="userSpaceOnUse" x="0" y="0" width="108" height="108"><rect width="108" height="108" fill="#fff"/><circle cx="${f(cx - r * 0.34)}" cy="${f(cy - r * 0.4)}" r="${f(r * 1.12)}" fill="#000"/></mask>
<mask id="${id}-bn" maskUnits="userSpaceOnUse" x="0" y="0" width="108" height="108"><rect width="108" height="108" fill="#fff"/><circle cx="${f(cx + r * 0.06)}" cy="${f(cy + r * 0.04)}" r="${f(r * 0.84)}" fill="#000"/></mask>
<mask id="${id}-rf" maskUnits="userSpaceOnUse" x="0" y="0" width="108" height="108"><rect width="108" height="108" fill="#000"/><circle cx="${cx}" cy="${cy}" r="${f(r - 1)}" fill="#fff"/><circle cx="${f(cx - r * 0.08)}" cy="${f(cy - r * 0.1)}" r="${f(r * 0.95)}" fill="#000"/></mask>
<circle cx="${f(cx + 2.6)}" cy="${f(cy + 3)}" r="${f(r + 1)}" fill="#010d07" opacity=".5" filter="url(#pawn-soft)"/>
<circle cx="${f(cx + 1.7)}" cy="${f(cy + 2)}" r="${f(r + 0.9)}" fill="#04170e" opacity=".85"/>
<circle cx="${cx}" cy="${cy}" r="${f(r + 0.95)}" fill="#0b0703"/>
<circle cx="${cx}" cy="${cy}" r="${r}" fill="url(#pawn-gold)"/>
<g clip-path="url(#${id}-c)">
<rect x="${cx - r}" y="${cy - r}" width="${2 * r}" height="${2 * r}" filter="url(#pawn-leaf)" opacity=".22"/>
<circle cx="${f(cx - r * 0.1)}" cy="${f(cy - r * 0.12)}" r="${f(r * 0.84)}" fill="#fff0b4" opacity=".5" mask="url(#${id}-bn)"/>
<circle cx="${cx}" cy="${cy}" r="${r}" fill="#8a5410" opacity=".55" mask="url(#${id}-s2)"/>
<circle cx="${cx}" cy="${cy}" r="${r}" fill="#4a2903" opacity=".78" mask="url(#${id}-s1)"/>
<circle cx="${cx}" cy="${cy}" r="${r}" fill="#b7d68a" opacity=".32" mask="url(#${id}-rf)"/>
<circle cx="${cx}" cy="${cy}" r="${f(r - 0.55)}" fill="none" stroke="#5c3405" stroke-width="1.3" opacity=".9"/>
</g>
<path d="M${f(cx - r * 0.9)} ${f(cy - r * 0.2)}A${f(r - 1.1)} ${f(r - 1.1)} 0 0 1 ${f(cx - r * 0.2)} ${f(cy - r * 0.88)}" stroke="#ffe9a0" stroke-width=".55" fill="none" opacity=".8" stroke-linecap="round"/>
<path d="${glint(b)}" fill="#fffef8"/>
<g fill="#fffef8">${dot(b)}</g>
<path d="M${f(cx - 2.3)} ${f(cy - r + 0.7)}Q${cx} ${f(cy - r - 0.4)} ${f(cx + 2.3)} ${f(cy - r + 0.7)}L${f(cx + 1.7)} ${f(cy - r - 1.3)}H${f(cx - 1.7)}Z" fill="#1c1a17" stroke="#000" stroke-width=".55" stroke-linejoin="round"/>
<path d="M${f(cx - 1.2)} ${f(cy - r - 0.75)}H${f(cx + 0.4)}" stroke="#9a9387" stroke-width=".45" stroke-linecap="round"/>
<circle cx="${cx}" cy="${f(cy - r - 2.4)}" r="1.25" fill="none" stroke="#000" stroke-width="1.7"/>
<circle cx="${cx}" cy="${f(cy - r - 2.4)}" r="1.25" fill="none" stroke="#2f2c28" stroke-width=".8"/>`
}

const twist = (() => {
    let s = ''
    for (let x = 17.5; x < 32; x += 2.1) s += `<path d="M${f(x)} ${f(BY + BW / 2)}L${f(x + 1.4)} ${f(BY - BW / 2)}" stroke="#7d786e" stroke-width=".42" opacity=".9"/><path d="M${f(x + 0.55)} ${f(BY + BW / 2)}L${f(x + 1.95)} ${f(BY - BW / 2)}" stroke="#000" stroke-width=".35" opacity=".8"/>`
    return s
})()
const collar = (x) => `<rect x="${f(x - 1.1)}" y="${f(BY - BW / 2 - 0.7)}" width="2.2" height="${f(BW + 1.4)}" rx=".5" fill="#151412" stroke="#000" stroke-width=".45"/><rect x="${f(x - 0.75)}" y="${f(BY - BW / 2 - 0.35)}" width=".5" height="${f(BW + 0.7)}" rx=".25" fill="#8d877c"/>`
const chips = (() => {
    let s = ''
    const spots = [[14, -0.6], [26.5, 0.9], [36.2, -1], [47.5, 0.7], [61.5, -0.4], [76.8, 31.5 - BY], [70.2, 36.8 - BY]]
    for (const [x, dy] of spots) {
        const rx = 0.35 + rnd() * 0.45, ry = 0.25 + rnd() * 0.2
        s += `<ellipse cx="${f(x)}" cy="${f(BY + dy)}" rx="${f(rx)}" ry="${f(ry)}" transform="rotate(${f(rnd() * 60 - 30)} ${f(x)} ${f(BY + dy)})" fill="#7c3b17" opacity=".8"/>`
        s += `<ellipse cx="${f(x + 0.15)}" cy="${f(BY + dy - 0.1)}" rx="${f(rx * 0.5)}" ry="${f(ry * 0.5)}" fill="#b0632b" opacity=".6"/>`
    }
    return s
})()

const bar = `
<clipPath id="pawn-barc"><path d="${outline(barMain)}"/><circle cx="${f(tip.x)}" cy="${f(tip.y)}" r="${tip.r}"/></clipPath>
<g transform="translate(1.6 2)" opacity=".8" fill="#04170e"><path d="${outline(barOut)}"/><circle cx="${f(tip.x)}" cy="${f(tip.y)}" r="${tip.r + 0.65}"/></g>
<path d="${outline(barOut)}" fill="#000"/>
<circle cx="${f(tip.x)}" cy="${f(tip.y)}" r="${tip.r + 0.65}" fill="#000"/>
<g clip-path="url(#pawn-barc)">
<rect width="108" height="108" fill="#1b1a18"/>
<path d="${hiLine(barMain, 0.45)}" stroke="#3e3b36" stroke-width="1.5" fill="none"/>
<path d="M4 ${f(BY - BW / 2 + 0.55)}H${SC.x}" stroke="#a7a196" stroke-width=".55"/>
<path d="${hiLine(barMain)}" stroke="#a7a196" stroke-width=".55" fill="none" stroke-linecap="round"/>
<path d="M4 ${f(BY + BW / 2 - 0.4)}H${SC.x}" stroke="#060605" stroke-width=".8"/>
${twist}
<rect width="108" height="108" filter="url(#pawn-ironwear)" opacity=".55"/>
${chips}
<circle cx="${f(tip.x - 0.4)}" cy="${f(tip.y - 0.45)}" r=".5" fill="#a7a196"/>
</g>
${collar(16)}${collar(34)}
${balls.map(b => `<rect x="${f(b.cx - 2.1)}" y="${f(BY - BW / 2 - 0.8)}" width="4.2" height="${f(BW + 2.4)}" rx="1" fill="#151412" stroke="#000" stroke-width=".55"/><rect x="${f(b.cx - 1.6)}" y="${f(BY - BW / 2 - 0.4)}" width="3.2" height=".55" rx=".27" fill="#a7a196"/>`).join('')}`

const tops = balls.map(b => b.cy - b.r - 3.4)
const chains = balls.map((b, i) => chain(b.cx, BY + BW / 2 + 0.6, tops[i])).join('')
const disc = (b, d = 0, fill = '') => `<circle cx="${b.cx}" cy="${b.cy}" r="${f(b.r + d)}"${fill ? ` fill="${fill}"` : ''}/>`

ICONS.add({
    slug: 'pawn', name: 'Pawn',
    note: 'The pawnbroker’s three golden balls: hand over what you value, collect it when the time is up.',
    style: 'Old shop-sign painting · gold leaf, black wrought iron, bottle-green ground · three balls hung from a scrolled bracket',
    bg: `<defs>
<radialGradient id="pawn-ground" cx=".45" cy=".42" r=".78"><stop offset="0" stop-color="#22603f"/><stop offset=".55" stop-color="#174a32"/><stop offset="1" stop-color="#0b2a1c"/></radialGradient>
<filter id="pawn-brush" x="0" y="0" width="100%" height="100%"><feTurbulence type="fractalNoise" baseFrequency=".012 .38" numOctaves="3" seed="4"/><feColorMatrix values="0 0 0 0 .02 0 0 0 0 .07 0 0 0 0 .04 0 0 0 -1.9 1.05"/></filter>
<filter id="pawn-brushl" x="0" y="0" width="100%" height="100%"><feTurbulence type="fractalNoise" baseFrequency=".018 .55" numOctaves="2" seed="9"/><feColorMatrix values="0 0 0 0 .55 0 0 0 0 .78 0 0 0 0 .55 0 0 0 2.3 -1.35"/></filter>
<radialGradient id="pawn-varnish" cx=".48" cy=".44" r=".74"><stop offset="0" stop-color="#e9c46a" stop-opacity=".06"/><stop offset=".68" stop-color="#7b5a1c" stop-opacity=".14"/><stop offset="1" stop-color="#3b2609" stop-opacity=".5"/></radialGradient>
</defs>
<rect width="108" height="108" fill="url(#pawn-ground)"/>
<rect width="108" height="108" filter="url(#pawn-brush)" opacity=".42"/>
<rect width="108" height="108" filter="url(#pawn-brushl)" opacity=".16"/>
<rect width="108" height="108" fill="url(#pawn-varnish)"/>
${grain('pawn-grain', { dark: 0.1, light: 0.04, freq: 1.2 })}`,
    fg: `<defs>
<radialGradient id="pawn-gold" cx=".36" cy=".3" r=".78"><stop offset="0" stop-color="#fff6cf"/><stop offset=".14" stop-color="#ffe189"/><stop offset=".38" stop-color="#f0bb3c"/><stop offset=".64" stop-color="#c3801a"/><stop offset="1" stop-color="#7d4a09"/></radialGradient>
<filter id="pawn-soft" x="-40%" y="-40%" width="180%" height="180%"><feGaussianBlur stdDeviation="1.8"/></filter>
<filter id="pawn-leaf" x="0" y="0" width="100%" height="100%"><feTurbulence type="fractalNoise" baseFrequency="1.6 1.6" numOctaves="2" seed="7"/><feColorMatrix values="0 0 0 0 1 0 0 0 0 .93 0 0 0 0 .7 0 0 0 1.4 -.8"/></filter>
<filter id="pawn-ironwear" x="0" y="0" width="100%" height="100%"><feTurbulence type="fractalNoise" baseFrequency="1.4 .5" numOctaves="2" seed="3"/><feColorMatrix values="0 0 0 0 .45 0 0 0 0 .42 0 0 0 0 .36 0 0 0 2.4 -1.5"/></filter>
</defs>
<g transform="translate(0 1.5)">${chains}
${bar}
${ball(balls[0], 0)}${ball(balls[1], 1)}${ball(balls[2], 2)}</g>`,
    mono: `<defs>
<mask id="pawn-mtop" maskUnits="userSpaceOnUse" x="0" y="0" width="108" height="108"><rect width="108" height="108" fill="#fff"/>${balls.map(b => disc(b, 1.6, '#000')).join('')}</mask>
<mask id="pawn-mup" maskUnits="userSpaceOnUse" x="0" y="0" width="108" height="108"><rect width="108" height="108" fill="#fff"/>${disc(balls[2], 1.6, '#000')}<g fill="#000">${balls.slice(0, 2).map(b => `<path d="${glint(b, 1.1)}"/>${dot(b, 1.3)}`).join('')}</g></mask>
<mask id="pawn-mlow" maskUnits="userSpaceOnUse" x="0" y="0" width="108" height="108"><rect width="108" height="108" fill="#fff"/><g fill="#000"><path d="${glint(balls[2], 1.1)}"/>${dot(balls[2], 1.3)}</g></mask>
</defs>
<g transform="translate(0 1.5)"><g mask="url(#pawn-mtop)"><path d="${outline(scrollPts(22, BW + 0.4, 1.8))}"/><circle cx="${f(tip.x)}" cy="${f(tip.y)}" r="${tip.r + 0.3}"/>
${balls.map(b => `<rect x="${b.cx - 1.2}" y="${BY}" width="2.4" height="${f(b.cy - BY)}"/>`).join('')}</g>
<g mask="url(#pawn-mup)">${disc(balls[0])}${disc(balls[1])}</g>
<g mask="url(#pawn-mlow)">${disc(balls[2])}</g></g>`,
})
})()
