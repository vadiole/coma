;(() => {
const { f, seeded, grain, smooth } = ICONS.helpers
const INK = '#1a120c', RED = '#d1391d', MUS = '#e3a52a', PAR = '#f4e6c4', BW = 2.2
const rnd = seeded(41)

const top = 26.4, bot = 75
const hw = y => 4.6 + (y - top) / (bot - top) * 2.6
const mast = `M${f(54 - hw(top))} ${top}L${f(54 + hw(top))} ${top}L${f(54 + hw(bot))} ${bot}L${f(54 - hw(bot))} ${bot}Z`
const cap = `M48.6 ${top - 2}H59.4Q60.4 ${top - 2} 60.4 ${top - 1}V${top + 0.8}H47.6V${top - 1}Q47.6 ${top - 2} 48.6 ${top - 2}Z`
const ball = { cx: 54, cy: top - 4.6, r: 2.8 }
const hull = 'M27 71.5Q54 79.5 81 71.5L75.6 82.6Q54 87.6 32.4 82.6Z'
const rail = 'M27 71.5Q54 79.5 81 71.5L79.6 74.6Q54 82.6 28.4 74.6Z'

const RW = 4.2, OW = RW + BW * 1.5
const wrapsTop = [48.6, 52.4], wrapsBot = [56.2]
const wrap = y => { const h = hw(y) + 1.2; return [[54 - h, y + 0.9], [54 + h, y - 0.9]] }
const xa = [[41.6, 38.6], [66.4, 63.6]], xb = [[66.4, 38.6], [41.6, 63.6]]

const line = ([[x1, y1], [x2, y2]]) => `M${f(x1)} ${f(y1)}L${f(x2)} ${f(y2)}`
const twists = ([[x1, y1], [x2, y2]], step = 2.6) => {
    const len = Math.hypot(x2 - x1, y2 - y1), ux = (x2 - x1) / len, uy = (y2 - y1) / len, nx = -uy, ny = ux
    let d = ''
    for (let s = 1.6; s < len - 1; s += step) {
        const cx = x1 + ux * s, cy = y1 + uy * s, h = RW / 2 - 0.2
        d += `M${f(cx - nx * h - ux * 1.1)} ${f(cy - ny * h - uy * 1.1)}Q${f(cx + ux * 0.2)} ${f(cy + uy * 0.2)} ${f(cx + nx * h + ux * 1.1)} ${f(cy + ny * h + uy * 1.1)}`
    }
    return d
}
const rope = seg => `<path d="${line(seg)}" stroke="${INK}" stroke-width="${OW}" stroke-linecap="round"/>
<path d="${line(seg)}" stroke="${RED}" stroke-width="${RW}" stroke-linecap="round"/>
<path d="${twists(seg)}" stroke="${INK}" stroke-width=".75" fill="none" stroke-linecap="round"/>`

let stip = ''
for (let i = 0; i < 110; i++) {
    const y = top + 1 + rnd() * (bot - top - 2), t = Math.pow(rnd(), 1.8), x = 54 + hw(y) - 2.2 - t * 4.4
    stip += `<circle cx="${f(x)}" cy="${f(y)}" r="${f(0.2 + (1 - t) * 0.22)}"/>`
}
const grainLines = [[-2.6, 0.4], [1.2, -0.5], [3.4, 0.3]].map(([o, w]) => {
    const pts = []
    for (let y = top + 2; y <= bot - 2; y += 6) pts.push([54 + o * hw(y) / 7 + Math.sin(y * 0.4 + o) * 0.5, y])
    return smooth(pts)
}).join('')
const knots = [[51.2, 54.4], [56.4, 31.8], [52, 75]].map(([x, y]) => `<ellipse cx="${x}" cy="${y}" rx="1.1" ry="1.7" fill="none" stroke="${INK}" stroke-width=".7"/>`).join('')

const ends = (seg, mono) => {
    const [[x1, y1], [x2, y2]] = seg, len = Math.hypot(x2 - x1, y2 - y1), ux = (x2 - x1) / len, uy = (y2 - y1) / len, nx = -uy, ny = ux
    return [[x1, y1, -ux, -uy], [x2, y2, ux, uy]].map(([px, py, dx, dy]) => {
        const fr = [-1.4, 0, 1.4].map(o => `M${f(px - dx * 0.6 + nx * o * 0.7)} ${f(py - dy * 0.6 + ny * o * 0.7)}Q${f(px + dx * 2 + nx * o * 0.8)} ${f(py + dy * 2 + ny * o * 0.8)} ${f(px + dx * (3.8 - Math.abs(o) * 0.5) + nx * o * 1.25)} ${f(py + dy * (3.8 - Math.abs(o) * 0.5) + ny * o * 1.25)}`).join('')
        const wx = px - dx * 1.6, wy = py - dy * 1.6, h = OW / 2 - 0.3
        const wh = `M${f(wx + nx * h)} ${f(wy + ny * h)}L${f(wx - nx * h)} ${f(wy - ny * h)}`
        if (mono) return `<path d="${fr}" stroke="#fff" stroke-width="2.4" stroke-linecap="round" fill="none"/>`
        return `<path d="${fr}" stroke="${INK}" stroke-width="2.7" stroke-linecap="round" fill="none"/><path d="${fr}" stroke="${RED}" stroke-width="1.1" stroke-linecap="round" fill="none"/><path d="${wh}" stroke="${INK}" stroke-width="1.6"/>`
    }).join('')
}

const ol = w => `stroke="${INK}" stroke-width="${w}" stroke-linejoin="round" stroke-linecap="round"`

const bg = `<defs><radialGradient id="mast-p" cx=".5" cy=".45" r=".72"><stop offset="0" stop-color="#f4e5bf"/><stop offset=".55" stop-color="#e9d3a0"/><stop offset=".88" stop-color="#d2b27a"/><stop offset="1" stop-color="#b38d54"/></radialGradient>
<filter id="mast-stain" x="0" y="0" width="100%" height="100%"><feTurbulence type="fractalNoise" baseFrequency="0.035" numOctaves="4" seed="17"/><feColorMatrix values="0 0 0 0 .45 0 0 0 0 .3 0 0 0 0 .12 0 0 0 -1.9 1.05"/></filter></defs>
<rect width="108" height="108" fill="url(#mast-p)"/><rect width="108" height="108" filter="url(#mast-stain)" opacity=".45"/>
${grain('mast-grain', { dark: 0.12, light: 0.07, freq: 1.2, seed: 9 })}`

const fg = `<path d="${hull}" fill="${RED}" ${ol(BW)}/>
<path d="M32.4 82.6Q54 87.6 75.6 82.6L77.2 79.2Q54 85.4 30.8 79.2Z" fill="${INK}"/>
${[40, 54, 68].map(x => `<circle cx="${x}" cy="${f(77.6 + (x === 54 ? 1.6 : 0.7))}" r="1.6" fill="${PAR}" ${ol(1.1)}/>`).join('')}
<path d="${mast}" fill="${MUS}" ${ol(BW)}/>
<g fill="${INK}">${stip}</g>
<path d="M${f(54 + hw(top) - 1.6)} ${top + 0.5}L${f(54 + hw(bot) - 1.3)} ${bot - 0.5}" stroke="${INK}" stroke-width="1.5"/>
<path d="${grainLines}" stroke="${INK}" stroke-width=".6" fill="none" stroke-linecap="round" opacity=".75"/>${knots}
<path d="M${f(54 - hw(top) + 1.8)} ${top + 2}L${f(54 - hw(bot) + 1.8)} ${bot - 2}" stroke="${PAR}" stroke-width="1.1" stroke-linecap="round"/>
<path d="${rail}" fill="${MUS}" ${ol(BW)}/>
<path d="${cap}" fill="${MUS}" ${ol(BW)}/>
<circle cx="${ball.cx}" cy="${ball.cy}" r="${ball.r}" fill="${RED}" ${ol(BW)}/>
<path d="M52.2 ${f(ball.cy - 1.2)}a2 2 0 0 1 1.8 -1.3" stroke="${PAR}" stroke-width=".8" fill="none" stroke-linecap="round"/>
${ends(xa)}${ends(xb)}${rope(xa)}${rope(xb)}
${[...wrapsTop, ...wrapsBot].map(y => rope(wrap(y))).join('')}`

const mono = `<defs><mask id="mast-m" maskUnits="userSpaceOnUse" x="0" y="0" width="108" height="108">
<g fill="#fff" stroke="#fff" stroke-width="${BW}" stroke-linejoin="round"><path d="${hull}"/><path d="${mast}"/><path d="${cap}"/><circle cx="${ball.cx}" cy="${ball.cy}" r="${ball.r}"/></g>
<g stroke="#000" stroke-width="1.6" fill="none"><path d="M28 73.8Q54 81.8 80 73.8"/></g>
${[40, 54, 68].map(x => `<circle cx="${x}" cy="${f(77.6 + (x === 54 ? 1.6 : 0.7))}" r="1.6" fill="#000"/>`).join('')}
${[xa, xb].concat([...wrapsTop, ...wrapsBot].map(y => wrap(y))).map(s => `<path d="${line(s)}" stroke="#000" stroke-width="${OW}" stroke-linecap="round"/><path d="${line(s)}" stroke="#fff" stroke-width="${RW}" stroke-linecap="round"/>`).join('')}
${ends(xa, 1)}${ends(xb, 1)}
</mask></defs>
<rect width="108" height="108" fill="#fff" mask="url(#mast-m)"/>`

ICONS.add({
    slug: 'mast',
    name: 'Commit',
    note: 'Ulysses lashed to the mast: a rule you bind yourself to before the Sirens start singing.',
    style: 'Sailor tattoo flash · black line, vermilion, mustard on aged parchment · one lashed mast, centred',
    bg, fg, mono,
})
})()
