;(() => {
const { f, poly } = ICONS.helpers
const INK = '#2b2420', IW = 0.8
const GROUND = '#f5e3ae'
const LEAD = ['#50555b', '#979ca0', '#cbcecf']
const RED = ['#8e2b22', '#c8402f', '#ea8a72'], WHITE = ['#b5ab95', '#efe8d6', '#ffffff']
const rad = (a) => a * Math.PI / 180

const LC = { x: 54, y: 42 }, LR = 18.5, H = 1.75
const D = { x: 54, y: 63.5 }, DR = 13.6, T = 2.8
const EX = [51.2, 56.8], ETOP = 72, EBOT = 87.2
const RING = 7.2, RW = 2.4, CROSS = 2.1

const loopPts = []
for (let a = 116; a <= 424; a += 2) loopPts.push([LC.x + LR * Math.cos(rad(a)), LC.y + LR * Math.sin(rad(a))])
const ends = EX.map((x) => [[x, ETOP], [x, EBOT]])

const resample = (pts, step) => {
    const out = []
    let carry = 0
    for (let i = 1; i < pts.length; i++) {
        const [x0, y0] = pts[i - 1], [x1, y1] = pts[i]
        const d = Math.hypot(x1 - x0, y1 - y0)
        let s = carry
        while (s <= d) {
            out.push({ x: x0 + (x1 - x0) * s / d, y: y0 + (y1 - y0) * s / d, tx: (x1 - x0) / d, ty: (y1 - y0) / d })
            s += step
        }
        carry = s - d
    }
    return out
}

const L = { x: -0.5, y: -0.866 }
const SKEW = Math.tan(rad(38)), STEP = 2.1
const wire = (pts, phase = 0) => {
    const ps = resample(pts, STEP)
    let under = `<path d="${poly(pts, false)}" stroke="${INK}" stroke-width="${f(2 * H + 2 * IW)}" fill="none" stroke-linecap="butt" stroke-linejoin="round"/>`
    let body = '', lines = ''
    const at = (p, u) => [p.x - p.ty * u + p.tx * u * SKEW, p.y + p.tx * u + p.ty * u * SKEW]
    for (let i = 0; i < ps.length - 1; i++) {
        const a = ps[i], b = ps[i + 1]
        const col = (i + phase) % 2 ? WHITE : RED
        const k = (-a.ty) * L.x + a.tx * L.y
        const s = k >= 0 ? 1 : -1, m = Math.min(1, Math.abs(k) * 1.6)
        const band = (u0, u1, c) => {
            const q = [at(a, u0), at(b, u0), at(b, u1), at(a, u1)]
            body += `<path d="${poly(q)}" fill="${c}"/>`
        }
        const ext = 0.12
        band(-H - ext, H + ext, col[1])
        const sh = H * (0.15 + 0.5 * m)
        if (s > 0) band(-H - ext, -H + sh, col[0])
        else band(H - sh, H + ext, col[0])
        const hl0 = H * (0.25 + 0.15 * m), hl1 = H * (0.25 + 0.45 * m)
        if (m > 0.15) {
            if (s > 0) band(hl0, hl1, col[2])
            else band(-hl1, -hl0, col[2])
        }
        if (i > 0) {
            const p0 = at(a, -H), p1 = at(a, H)
            lines += `<path d="M${f(p0[0])} ${f(p0[1])}L${f(p1[0])} ${f(p1[1])}" stroke="${INK}" stroke-width=".55"/>`
        }
    }
    return under + body + lines
}

const BITES = [rad(224), rad(316)], BW = rad(12), BDEP = 3.2
const radius = (t) => {
    let r = DR + 0.38 * Math.sin(3 * t + 1.1) + 0.24 * Math.sin(5 * t + 2.3) + 0.15 * Math.sin(7 * t + 0.4)
    for (const b of BITES) {
        const q = Math.atan2(Math.sin(t - b), Math.cos(t - b)) / BW
        if (Math.abs(q) < 1) r -= BDEP * Math.sqrt(1 - q * q)
    }
    return r
}
const discD = (dx = 0, dy = 0) => {
    const pts = []
    for (let i = 0; i < 360; i++) {
        const t = i / 360 * Math.PI * 2, r = radius(t)
        pts.push([D.x + dx + r * Math.cos(t), D.y + dy + r * Math.sin(t)])
    }
    return poly(pts)
}
let sweep = ''
for (let i = 0; i <= 14; i++) sweep += `<path d="${discD(0, T * i / 14)}"/>`

const mark = (fill, dx = 0, dy = 0) => `<g transform="translate(${dx} ${dy})"><circle cx="${D.x}" cy="${D.y}" r="${RING}" fill="none" stroke="${fill}" stroke-width="${RW}"/><path d="M${D.x} ${f(D.y - RING)}V${f(D.y + RING)}M${f(D.x - RING)} ${D.y}H${f(D.x + RING)}" stroke="${fill}" stroke-width="${CROSS}"/></g>`
const M = (id, body) => `<mask id="${id}" maskUnits="userSpaceOnUse" x="0" y="0" width="108" height="108">${body}</mask>`

const face = `<defs>
<clipPath id="lead-seal-face"><path d="${discD()}"/></clipPath>
${M('lead-seal-mk', mark('#fff'))}
</defs>
<g stroke="${INK}" stroke-width="${2 * IW}" fill="none" stroke-linejoin="round">${sweep}</g>
<g fill="${LEAD[0]}">${sweep}</g>
<g clip-path="url(#lead-seal-face)">
<path d="${discD()}" fill="${LEAD[2]}"/>
<path d="${discD(1, 1.4)}" fill="${LEAD[1]}"/>
<g mask="url(#lead-seal-mk)">
<rect x="${D.x - DR}" y="${D.y - DR}" width="${2 * DR}" height="${2 * DR}" fill="${LEAD[2]}"/>
${mark(LEAD[0], -0.6, -0.8)}
</g>
</g>
<path d="${discD()}" fill="none" stroke="${INK}" stroke-width="${IW}" stroke-linejoin="round"/>`

const fg = `${ends.map((e, i) => wire(e, i)).join('')}
${ends.map(([, [x, y]]) => `<path d="M${f(x - H - IW)} ${f(y)}H${f(x + H + IW)}" stroke="${INK}" stroke-width="${IW}"/>`).join('')}
${wire(loopPts)}
${face}`

const mono = `<defs><mask id="lead-seal-m" maskUnits="userSpaceOnUse" x="0" y="0" width="108" height="108">
<rect width="108" height="108" fill="#fff"/>
<path d="${discD(0, T / 2)}" fill="#000" stroke="#000" stroke-width="${T + 3}" stroke-linejoin="round"/>
</mask><mask id="lead-seal-h" maskUnits="userSpaceOnUse" x="0" y="0" width="108" height="108">
<rect width="108" height="108" fill="#fff"/>
${mark('#000')}
</mask></defs>
<g mask="url(#lead-seal-m)" fill="none" stroke="#000" stroke-width="${2 * H + 0.6}">
<path d="${poly(loopPts, false)}"/>${ends.map((e) => `<path d="${poly(e, false)}"/>`).join('')}
</g>
<g fill="#000" mask="url(#lead-seal-h)">${sweep}</g>`

ICONS.add({
    slug: 'lead-seal', name: 'Seal',
    note: 'A crimped lead seal: you can still cut it, but everyone will see you did, like the emergency pause.',
    style: 'Technical-manual illustration · lead grey, red-and-white wire, butter cream · wire loop, crimped seal at the bottom',
    bg: `<rect width="108" height="108" fill="${GROUND}"/>`,
    fg,
    mono,
})
})()
