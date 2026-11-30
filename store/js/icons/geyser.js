;(() => {
const { f, seeded, grain, smooth } = ICONS.helpers
const PAPER = '#efe6cc', INK = '#1d1b15', OLIVE = '#67702f'
const VX = 54

const wedge = (x1, y1, x2, y2, w, bend = 0) => {
    const dx = x2 - x1, dy = y2 - y1, L = Math.hypot(dx, dy) || 1
    const nx = -dy / L, ny = dx / L
    const mx = (x1 + x2) / 2 + nx * bend, my = (y1 + y2) / 2 + ny * bend
    return `M${f(x1)} ${f(y1)}Q${f(mx + nx * w)} ${f(my + ny * w)} ${f(x2)} ${f(y2)}Q${f(mx - nx * w)} ${f(my - ny * w)} ${f(x1)} ${f(y1)}Z`
}
const ell = (cx, cy, rx, ry) => `M${f(cx - rx)} ${f(cy)}A${f(rx)} ${f(ry)} 0 1 0 ${f(cx + rx)} ${f(cy)}A${f(rx)} ${f(ry)} 0 1 0 ${f(cx - rx)} ${f(cy)}Z`

const rb = seeded(11)
let wind = ''
for (let i = 0; i < 22; i++) {
    const y = 4 + i * 4.6 + rb() * 2
    if (y > 80) break
    const n = 1 + Math.round(rb())
    for (let k = 0; k < n; k++) {
        const x = rb() * 100 - 4, len = 6 + rb() * 10
        const near = Math.abs(x + len / 2 - VX) < 16 && y > 18 && y < 66
        if (near) continue
        wind += `<path d="${wedge(x, y, x + len, y - len * 0.06, 0.35 + rb() * 0.45, 0.4)}"/>`
    }
}

const tiers = [
    { x: 54, y: 75, w: 46, h: 4.6, seed: 3 },
    { x: 55.2, y: 68, w: 31, h: 4.2, seed: 8 },
    { x: 53.4, y: 62, w: 17, h: 3.6, seed: 13 },
]
const rimPts = (cx, cy, rx, ry, seed, inset = 0) => {
    const r = seeded(seed), pts = [], n = 26
    const bumps = Array.from({ length: n }, () => r())
    for (let i = 0; i < n; i++) {
        const a = (i / n) * Math.PI * 2
        const front = Math.max(0, Math.sin(a))
        const k = 1 + (bumps[i] - 0.5) * 0.07 + (i % 2 ? -0.045 : 0.045) * front
        pts.push([cx + Math.cos(a) * (rx - inset) * k, cy + Math.sin(a) * (ry - inset * 0.72) * k])
    }
    return pts
}
const rt = seeded(91)
let terr = ''
const monoTiers = []
tiers.forEach(({ x: cx, y, w, h, seed }, ti) => {
    const rx = w / 2, ry = w * 0.18
    const rimD = smooth(rimPts(cx, y, rx, ry, seed), true)
    let body = ''
    for (let d = 0; d <= h + 0.01; d += 0.5) body += `<path d="${rimD}" transform="translate(0 ${f(d)})"/>`
    rimPts(cx, y, rx, ry, seed).forEach(([px, py], i) => {
        if (py < y + ry * 0.25 || rt() < 0.45) return
        const dl = 0.5 + rt() * 1.3
        body += `<path d="${wedge(px, py + h - 0.6, px, py + h + dl, 0.55 + rt() * 0.3)}"/>`
    })
    let streaks = ''
    const n = Math.round(w / 2.2)
    for (let i = 0; i < n; i++) {
        const t = (i + 0.5 + (rt() - 0.5) * 0.5) / n
        const a = Math.PI * (1 - t)
        const x = cx + Math.cos(a) * rx * 0.93
        const yTop = y + Math.sin(a) * ry + 1.2
        const len = (h + 0.6) * (0.3 + rt() * 0.6) * (0.45 + Math.sin(a) * 0.65)
        streaks += `<path d="${wedge(x, yTop, x + (x - cx) * 0.02, yTop + len, 0.26 + rt() * 0.2)}"/>`
    }
    const poolD = smooth(rimPts(cx, y + 0.25, rx, ry, seed + 50, 1.8), true)
    let refl = ''
    const rr = seeded(30 + ti)
    const lines = ti === 2 ? 2 : 4
    for (let i = 0; i < lines; i++) {
        const py = y - ry * 0.5 + (i + 0.5) * (ry * 1.5 / lines)
        const span = Math.sqrt(Math.max(0, 1 - ((py - y) / (ry - 1.2)) ** 2)) * (rx - 2.8)
        for (const side of [-1, 1]) {
            const x0 = cx + side * span * (0.4 + rr() * 0.2)
            const x1 = cx + side * span * (0.78 + rr() * 0.18)
            if (span > 2) refl += `<path d="${wedge(Math.min(x0, x1), py, Math.max(x0, x1), py, 0.26 + rr() * 0.12)}"/>`
        }
    }
    terr += `<g fill="${INK}" stroke="${INK}" stroke-width="1.3" stroke-linejoin="round">${body}</g>
<g fill="${PAPER}">${streaks}</g>
<path d="${rimD}" fill="${PAPER}" stroke="${INK}" stroke-width="1"/>
<path d="${poolD}" fill="${OLIVE}" stroke="${INK}" stroke-width=".7"/>
<g fill="${PAPER}" opacity=".9">${refl}</g>`
    monoTiers.push({ body: body + `<path d="${rimD}"/>`, pool: `<path d="${poolD}"/>` })
})

const lean = pts => pts.map(([x, y]) => y < 44 ? [x + (44 - y) * 0.09, y + (44 - y) * 0.06] : [x, y])
const column = smooth(lean([
    [VX - 2.6, 62.5], [VX - 2.9, 56], [VX - 3.4, 49], [VX - 4.2, 42], [VX - 5.2, 37], [VX - 6.6, 33.6],
    [VX - 9.6, 32.6], [VX - 11.2, 30], [VX - 10, 27.6], [VX - 11.4, 25], [VX - 8.6, 22.8], [VX - 5, 22.6],
    [VX - 2.4, 20.2], [VX + 1.6, 19.6], [VX + 4.4, 21.2], [VX + 7.6, 19.8], [VX + 11.4, 20.8], [VX + 13.6, 22.6],
    [VX + 17, 22.2], [VX + 20.6, 23.8], [VX + 24.6, 23.4], [VX + 27.6, 25],
    [VX + 23.4, 26.2], [VX + 19.6, 26.4], [VX + 22.6, 28.4], [VX + 19, 29.8], [VX + 14.4, 29], [VX + 12.6, 31.2],
    [VX + 9.4, 31.4], [VX + 6.8, 33.6], [VX + 5.2, 37], [VX + 4.2, 42], [VX + 3.4, 49], [VX + 2.9, 56], [VX + 2.6, 62.5],
]), true)
const wisps = [
    smooth(lean([[78.6, 31], [81.4, 30], [84.6, 30.4], [87.2, 29.8], [85, 31.8], [81.6, 32.2], [78.6, 31]]), true),
]
const steam = `<path d="${column}"/>${wisps.map(d => `<path d="${d}"/>`).join('')}`

const rc = seeded(5)
let cuts = ''
for (let i = 0; i < 5; i++) {
    const x = VX - 2.2 + i * 1.1
    const y1 = 60 - rc() * 3, y2 = 38 + rc() * 4
    const dx = (x - VX) * 1.6 + (44 - y2) * 0.09
    cuts += `<path d="${wedge(x, y1, x + dx, y2, 0.22 + (i % 2) * 0.08, (i - 2) * 0.25)}"/>`
}
;[[45, 29.6, 51.4, 27.8], [46.6, 25.6, 53, 24], [50.4, 31.6, 55.6, 30], [55.6, 23.4, 64, 23.6], [58.6, 27, 69.6, 26.4], [66, 30, 72, 29.4], [69, 24.2, 77.6, 24.8], [80.6, 31, 85, 30.8]].forEach((q, i) => {
    const [[x1, y1], [x2, y2]] = lean([[q[0], q[1]], [q[2], q[3]]])
    cuts += `<path d="${wedge(x1, y1, x2, y2, 0.3 + (i % 3) * 0.06, -0.5)}"/>`
})

const fall = []
const arc = (x0, y0, cx, cy, x1, y1, segs, w0) => {
    const B = t => [(1 - t) ** 2 * x0 + 2 * (1 - t) * t * cx + t * t * x1, (1 - t) ** 2 * y0 + 2 * (1 - t) * t * cy + t * t * y1]
    for (let i = 0; i < segs; i++) {
        const ta = 0.1 + i * 0.9 / segs, tb = ta + 0.5 * 0.9 / segs
        const [ax, ay] = B(ta), [bx, by] = B(tb)
        fall.push(wedge(ax, ay, bx, by, w0 * (1 - i * 0.14)))
    }
}
arc(VX - 6.5, 35, 40, 33, 37.4, 66, 4, 0.75)
arc(VX - 5, 41, 45.4, 42, 44.6, 62, 3, 0.6)
arc(VX + 7, 35.5, 68.6, 34, 71.6, 66, 4, 0.75)
arc(VX + 5, 41.5, 62.8, 42, 63.8, 62, 3, 0.6)
const drops = fall.map(d => `<path d="${d}"/>`).join('')

const splash = [[37.4, 70.6], [71.6, 70.6], [44.6, 66.4], [63.8, 66.4]].map(([x, y]) =>
    `<path d="${wedge(x - 2.2, y, x + 2.2, y, 0.3, 0.6)}"/>`).join('')

let ground = `<path d="M0 82Q30 80.6 54 81.4T108 81.6V108H0Z"/>`
let groundCarve = ''
for (let i = 0; i < 18; i++) {
    const x = 2 + i * 6 + rt() * 3, y = 85 + rt() * 15
    groundCarve += `<path d="${wedge(x, y, x + 4 + rt() * 5, y + (rt() - 0.5) * 0.6, 0.35 + rt() * 0.3)}"/>`
}

const Z = 'transform="translate(54 56) scale(.9) translate(-54 -56)"'
let monoTerr = '', monoMasks = ''
monoTiers.forEach(({ body, pool }, i) => {
    const up = monoTiers[i + 1]
    monoMasks += `<mask id="geyser-m${i}" maskUnits="userSpaceOnUse" x="0" y="0" width="108" height="108"><rect width="108" height="108" fill="#fff"/><g fill="#000">${pool}</g>${up ? `<g fill="#000" stroke="#000" stroke-width="2.2">${up.body}</g>` : ''}</mask>`
    monoTerr += `<g mask="url(#geyser-m${i})">${body}</g>`
})

const vent = `<ellipse cx="${VX}" cy="62.4" rx="3.6" ry="1"/>`

const inkFilter = id => `<filter id="${id}" x="0" y="0" width="108" height="108" filterUnits="userSpaceOnUse"><feTurbulence type="fractalNoise" baseFrequency="1.2" numOctaves="2" seed="4" result="n"/><feColorMatrix in="n" values="0 0 0 0 0 0 0 0 0 0 0 0 0 0 0 0 0 0 14 -11" result="specks"/><feComposite in="SourceGraphic" in2="specks" operator="out" result="s"/><feTurbulence type="fractalNoise" baseFrequency="0.35" numOctaves="2" seed="9" result="m"/><feDisplacementMap in="s" in2="m" scale="0.6"/></filter>`

ICONS.add({
    slug: 'geyser',
    name: 'Faithful',
    note: 'A geyser that builds up sealed and erupts on schedule: the lock lets go exactly when it said it would.',
    style: 'Hand-carved linocut · cream paper, black and olive inks · one water column over three sinter pools',
    bg: `<defs>${inkFilter('geyser-bgink')}</defs>
<rect width="108" height="108" fill="${PAPER}"/>
<g filter="url(#geyser-bgink)"><rect width="108" height="108" fill="${OLIVE}"/></g>
<g fill="${PAPER}" opacity=".55">${wind}</g>
${grain('geyser-grain', { freq: 1.3, dark: 0.12, light: 0.07, seed: 5 })}`,
    fg: `<defs>${inkFilter('geyser-ink')}</defs>
<g filter="url(#geyser-ink)">
<g fill="${INK}">${ground}</g>
<g fill="${PAPER}" opacity=".7">${groundCarve}</g>
<g ${Z}>
${terr}
<g fill="${PAPER}">${splash}</g>
<g fill="${INK}">${vent}</g>
<g fill="${INK}" stroke="${INK}" stroke-width="2.4" stroke-linejoin="round">${steam}</g>
<g fill="${INK}" stroke="${INK}" stroke-width="1.5" stroke-linejoin="round">${drops}</g>
<g fill="${PAPER}">${steam}${drops}</g>
<g fill="${INK}">${cuts}</g>
</g>
</g>`,
    mono: `<defs>${monoMasks}<mask id="geyser-ms" maskUnits="userSpaceOnUse" x="0" y="0" width="108" height="108"><rect width="108" height="108" fill="#fff"/><g fill="#000">${cuts}</g></mask></defs>
<g ${Z}>${monoTerr}<g mask="url(#geyser-ms)">${steam}${drops}</g></g>`,
})
})()
