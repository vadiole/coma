;(() => {
const { f, grain, poly } = ICONS.helpers

const CX = 51
const leg = (xb, yb, xt, yt, wb, wt) => poly([[xb - wb / 2, yb], [xt - wt / 2, yt], [xt + wt / 2, yt], [xb + wb / 2, yb]])

const TOP = 59.6
const SB = TOP - 1.3
const seat = `M45 ${SB}V54.4Q45 53.2 46.2 53.2H74.6V${SB}Z`
const legs = [
    leg(48, 53.6, 45.6, 27.8, 3.8, 2.8),
    leg(54.8, 53.6, 54.2, 30.8, 3, 2.3),
    leg(65, 53.6, 65.6, 30.8, 3, 2.3),
    leg(71.6, 53.6, 74, 27.8, 3.8, 2.8),
]
const back = `M74.6 53.2C78.6 54.4 80.6 58.4 80.6 64.4C80.6 70 79.6 74.6 78.2 78.6Q77.6 80.2 76.8 79.6Q76.4 79.2 76.6 78.2C77.4 74.2 77.8 70 77.6 64.6C77.4 60.4 76.4 58.4 74.6 ${SB}Z`
const top = `M26.4 ${TOP + 0.6}Q26.4 ${TOP} 27 ${TOP}H74.4Q75 ${TOP} 75 ${TOP + 0.6}V${TOP + 3.2}Q75 ${TOP + 4} 74.2 ${TOP + 4}H27.2Q26.4 ${TOP + 4} 26.4 ${TOP + 3.2}Z`
const apron = `M31.6 ${TOP + 3.6}H70.4L68.4 ${TOP + 6}H33.6Z`
const cr = (pts, n = 8) => {
    const out = []
    for (let i = 0; i < pts.length - 1; i++) {
        const p0 = pts[Math.max(i - 1, 0)], p1 = pts[i], p2 = pts[i + 1], p3 = pts[Math.min(i + 2, pts.length - 1)]
        for (let k = 0; k < n; k++) {
            const t = k / n, t2 = t * t, t3 = t2 * t
            out.push([0, 1].map((j) => 0.5 * (2 * p1[j] + (p2[j] - p0[j]) * t + (2 * p0[j] - 5 * p1[j] + 4 * p2[j] - p3[j]) * t2 + (3 * p1[j] - p0[j] - 3 * p2[j] + p3[j]) * t3)))
        }
    }
    out.push(pts[pts.length - 1])
    return out
}
const profile = cr([[7, TOP + 5.4], [4.4, TOP + 6.8], [3.3, TOP + 8.8], [3.6, 69.4], [5.4, 70.6], [3.6, 71.8], [3, 74.6], [3.2, 77.4], [5, 79.6]])
const column = poly([...profile.map(([x, y]) => [CX + x, y]), ...profile.reverse().map(([x, y]) => [CX - x, y])])
const base = `M${CX - 13.6} 84.8Q${CX - 13.2} 81.4 ${CX - 8} 80.2Q${CX - 4.4} 79.4 ${CX - 4.4} 78.8H${CX + 4.4}Q${CX + 4.4} 79.4 ${CX + 8} 80.2Q${CX + 13.2} 81.4 ${CX + 13.6} 84.8Z`
const floor = 'M14 84.4H94V86H14Z'

const shapes = [...legs, seat, back, top, apron, column, base]
const sil = (fill, extra = []) => `<g fill="${fill}">${[...shapes, ...extra].map((d) => `<path d="${d}"/>`).join('')}</g>`

const cut = `<filter id="closed-cut" x="-20%" y="-20%" width="140%" height="140%" color-interpolation-filters="sRGB">
<feTurbulence type="fractalNoise" baseFrequency=".8" numOctaves="2" seed="11" result="wob"/>
<feDisplacementMap in="SourceGraphic" in2="wob" scale=".4" xChannelSelector="R" yChannelSelector="G" result="knife"/>
<feGaussianBlur in="knife" stdDeviation=".22" result="soft"/>
<feComponentTransfer in="soft" result="edge"><feFuncA type="linear" slope="3" intercept="-1"/></feComponentTransfer>
<feTurbulence type="fractalNoise" baseFrequency="2.2 .9" numOctaves="3" seed="5" result="fib"/>
<feColorMatrix in="fib" type="matrix" values="0 0 0 0 .5 0 0 0 0 .36 0 0 0 0 .5 0 0 0 .22 -.1" result="fibc"/>
<feComposite in="fibc" in2="edge" operator="in" result="tex"/>
<feOffset in="edge" dx=".3" dy=".4" result="up"/>
<feComposite in="edge" in2="up" operator="out" result="rimA"/>
<feFlood flood-color="#f2b9b0" flood-opacity=".42"/><feComposite in2="rimA" operator="in" result="rim"/>
<feGaussianBlur in="edge" stdDeviation=".55" result="sb"/><feOffset in="sb" dx=".55" dy=".9" result="so"/>
<feFlood flood-color="#12040f" flood-opacity=".7"/><feComposite in2="so" operator="in" result="sh"/>
<feMerge><feMergeNode in="sh"/><feMergeNode in="edge"/><feMergeNode in="tex"/><feMergeNode in="rim"/></feMerge>
</filter>`

const bg = `<defs>
<linearGradient id="closed-dusk" gradientUnits="userSpaceOnUse" x1="0" y1="18" x2="0" y2="92"><stop offset="0" stop-color="#d79a86"/><stop offset=".38" stop-color="#a7637a"/><stop offset=".72" stop-color="#7a3f6c"/><stop offset="1" stop-color="#4a2550"/></linearGradient>
<radialGradient id="closed-lamp" gradientUnits="userSpaceOnUse" cx="53" cy="36" r="34"><stop offset="0" stop-color="#ffd7aa" stop-opacity=".7"/><stop offset=".45" stop-color="#f0a98e" stop-opacity=".25"/><stop offset="1" stop-color="#f0a98e" stop-opacity="0"/></radialGradient>
<linearGradient id="closed-ground" x1="0" y1="0" x2="0" y2="1"><stop offset="0" stop-color="#3b1d40"/><stop offset="1" stop-color="#221127"/></linearGradient>
<radialGradient id="closed-pool" gradientUnits="userSpaceOnUse" cx="50" cy="83" r="24" gradientTransform="translate(0 83) scale(1 .25) translate(0 -83)"><stop offset="0" stop-color="#d6889a" stop-opacity=".35"/><stop offset="1" stop-color="#d6889a" stop-opacity="0"/></radialGradient>
${grain('closed-grain', { freq: 1.3, dark: 0.1, light: 0.07, seed: 4 })}
</defs>
<rect width="108" height="108" fill="url(#closed-dusk)"/>
<rect width="108" height="108" fill="url(#closed-lamp)"/>
<rect y="82.6" width="108" height="25.4" fill="url(#closed-ground)"/>
<rect y="76" width="108" height="16" fill="url(#closed-pool)"/>
<rect width="108" height="108" filter="url(#closed-grain-d)"/><rect width="108" height="108" filter="url(#closed-grain-l)"/>`

const fg = `<defs>${cut}</defs>
<g filter="url(#closed-cut)"><g transform="translate(-1.4 -2.4)">${sil('#160a16', [floor])}</g></g>`

const mono = `<g transform="translate(-1.4 -2.4)">${sil('#000')}</g>`

ICONS.add({
    slug: 'closed',
    name: 'Closed',
    note: 'Chairs go up on the tables when the place closes, and nobody sits there until it reopens: the quiet after.',
    style: 'flat two-tone cut paper · ink black on lamplight rose to dusk plum · upturned bentwood chair on a pedestal table',
    bg,
    fg,
    mono,
})
})()
