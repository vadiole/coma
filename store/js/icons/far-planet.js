;(() => {
const { f, seeded, grain, smooth, poly } = ICONS.helpers
const S = 'far-planet'
const PX = 54, PY = 46.5, PR = 15.5
const TILT = -13
const HZ = 67.5
const rnd = seeded(77)
const rot = s => `<g transform="rotate(${TILT} ${PX} ${PY})">${s}</g>`
const RINGS = [[20.5, 1.2, '#b89a86', .45], [22.6, 2.2, '#e9d2b4', .8], [25, 2.4, '#f6e3c4', .95], [28.6, 2, '#d8b896', .85], [30.2, .8, '#c9a586', .5]]
const ringEll = (rx, sw, col, op, extra = '') => `<ellipse cx="${PX}" cy="${PY}" rx="${rx}" ry="${f(rx * 0.215)}" fill="none" stroke="${col}" stroke-width="${sw}" opacity="${op}" ${extra}/>`
const ringSet = RINGS.map(r => ringEll(...r)).join('')

let stars = ''
for (let i = 0; i < 55; i++) {
    const x = rnd() * 108, y = rnd() * 40
    const r = 0.12 + rnd() * rnd() * 0.45
    stars += `<circle cx="${f(x)}" cy="${f(y)}" r="${f(r)}" fill="#f2eee6" opacity="${f((0.25 + rnd() * 0.6) * (1 - y / 46))}"/>`
}

let skyStrokes = ''
for (let i = 0; i < 46; i++) {
    const y = 4 + rnd() * 62, x = -10 + rnd() * 110, w = 14 + rnd() * 30
    const t = y / 66
    const col = t < .45 ? (rnd() < .5 ? '#2f5868' : '#14304a') : t < .75 ? (rnd() < .5 ? '#6d8a8a' : '#4e6f78') : (rnd() < .5 ? '#f0b48a' : '#d98f78')
    skyStrokes += `<ellipse cx="${f(x + w / 2)}" cy="${f(y)}" rx="${f(w / 2)}" ry="${f(0.5 + rnd() * 1.4)}" fill="${col}" opacity="${f(0.07 + rnd() * 0.12)}" transform="rotate(${f(-3 + rnd() * 4)} ${f(x)} ${f(y)})"/>`
}

const ridge = (base, amp, seed, step) => {
    const r = seeded(seed), pts = [[-4, base]]
    for (let x = -4; x <= 112; x += step) pts.push([x, base - amp * (0.3 + r() * 0.7) * (0.6 + 0.4 * Math.sin(x * 0.11 + seed))])
    pts.push([112, base])
    return smooth(pts) + `L112 ${HZ + 4}L-4 ${HZ + 4}Z`
}

let ground = ''
for (let i = 0; i < 120; i++) {
    const t = Math.pow(rnd(), 1.6)
    const y = HZ + 0.6 + t * 42, x = -10 + rnd() * 118
    const w = (4 + rnd() * 14) * (0.4 + t * 1.6), h = (0.25 + rnd() * 0.5) * (0.4 + t * 2)
    const lit = rnd() < 0.45
    const col = lit ? (t < .3 ? '#e6a982' : '#c98a5e') : (t < .3 ? '#7b5a63' : '#4a2c2a')
    ground += `<ellipse cx="${f(x)}" cy="${f(y)}" rx="${f(w)}" ry="${f(h)}" fill="${col}" opacity="${f(0.08 + rnd() * 0.16)}"/>`
}

let pebbles = ''
for (let i = 0; i < 40; i++) {
    const t = Math.pow(rnd(), 1.3)
    const y = HZ + 2 + t * 38, x = 4 + rnd() * 100
    const s = 0.15 + t * 0.9 * (0.4 + rnd() * 0.6)
    pebbles += `<ellipse cx="${f(x + s * 2.6)}" cy="${f(y + s * 0.15)}" rx="${f(s * 3)}" ry="${f(s * 0.35)}" fill="#2a1418" opacity=".35"/><ellipse cx="${f(x)}" cy="${f(y - s * 0.2)}" rx="${f(s)}" ry="${f(s * 0.6)}" fill="#3d2422" opacity=".8"/><ellipse cx="${f(x - s * 0.35)}" cy="${f(y - s * 0.4)}" rx="${f(s * 0.45)}" ry="${f(s * 0.3)}" fill="#e2a37c" opacity=".55"/>`
}

const rock = (x, y, w, h, seed, shLen) => {
    const r = seeded(seed)
    const prof = [[-1, 0], [-.85, -.35], [-.55, -.5], [-.35, -.95], [-.05, -1], [.12, -.72], [.4, -.62], [.62, -.3], [.9, -.18], [1, 0]]
    const pts = prof.map(([u, v]) => [x + u * w + (r() - .5) * w * .12, y + v * h * (0.85 + r() * 0.3)])
    const d = poly(pts)
    const lit = poly([pts[0], pts[1], pts[2], pts[3], pts[4], [x - w * 0.15, y - h * 0.3], [x - w * 0.3, y]])
    const sh = `M${f(x - w * 0.6)} ${f(y)}L${f(x + w * 1.05)} ${f(y - h * 0.12)}C${f(x + w + shLen * 0.5)} ${f(y - h * 0.16)} ${f(x + w + shLen * 0.85)} ${f(y - h * 0.08)} ${f(x + w + shLen)} ${f(y + h * 0.02)}C${f(x + w + shLen * 0.6)} ${f(y + h * 0.14)} ${f(x + w * 0.3)} ${f(y + h * 0.18)} ${f(x - w * 0.6)} ${f(y)}Z`
    const id = `${S}-rk${seed}`
    return {
        defs: `<linearGradient id="${id}" gradientUnits="userSpaceOnUse" x1="${f(x - w)}" y1="${f(y - h)}" x2="${f(x + w)}" y2="${f(y)}"><stop offset="0" stop-color="#7a4a4a"/><stop offset=".45" stop-color="#3e2430"/><stop offset="1" stop-color="#1a1020"/></linearGradient><linearGradient id="${id}l" gradientUnits="userSpaceOnUse" x1="${f(x - w)}" y1="${f(y)}" x2="${f(x)}" y2="${f(y - h)}"><stop offset="0" stop-color="#c47c5c"/><stop offset="1" stop-color="#ffc898"/></linearGradient>`,
        body: `<path d="${sh}" fill="#1c0e18" opacity=".7" filter="url(#${S}-soft)"/><g filter="url(#${S}-rough)"><path d="${d}" fill="url(#${id})"/><path d="${lit}" fill="url(#${id}l)" opacity=".85"/></g>`,
    }
}
const rocks = [
    rock(30, 88, 7.5, 10, 3, 34),
    rock(72.5, 77.8, 3, 3.6, 5, 18),
    rock(47.5, 72.7, 1.3, 1.6, 8, 9),
    rock(84, 70.7, .8, 1, 11, 6),
    rock(60, 96, 2.4, 2, 13, 16),
]

const range = (() => {
    const pk = [[56, HZ + 1], [62, HZ - 2.5], [66, HZ - 3.2], [69, HZ - 6.5], [71, HZ - 8.6], [73.5, HZ - 6], [77, HZ - 7.4], [80, HZ - 4.6], [84, HZ - 5.6], [88, HZ - 2.8], [94, HZ - 4], [100, HZ - 1.6], [110, HZ - 1]]
    const body = poly([...pk, [110, HZ + 2], [56, HZ + 2]])
    const lit = poly([[62, HZ - 2.5], [66, HZ - 3.2], [69, HZ - 6.5], [71, HZ - 8.6], [70.6, HZ - 4], [68, HZ + 1], [61, HZ + 1]]) + poly([[75, HZ - 6.7], [77, HZ - 7.4], [76.6, HZ - 2], [74, HZ + 1]]) + poly([[82, HZ - 5], [84, HZ - 5.6], [83.6, HZ - 1], [81.5, HZ + 1]])
    return { body, lit }
})()

let bands = ''
const BANDS = [[-16, 5, '#efe2cc'], [-11, 3.2, '#e2bf9c'], [-7.6, 2.4, '#f2e4cc'], [-4.8, 3.6, '#d49f80'], [-1, 2.2, '#ecd6b6'], [1.4, 3, '#c98d74'], [4.5, 2.6, '#eedcbe'], [7.2, 3.8, '#d6a88a'], [11, 2.4, '#ead8bc'], [13.4, 4, '#c9a08e']]
BANDS.forEach(([dy, h, c]) => { bands += `<rect x="${PX - 24}" y="${f(PY + dy)}" width="48" height="${h + 0.6}" fill="${c}"/>` })
let bandFlecks = ''
for (let i = 0; i < 40; i++) {
    const y = PY - 15 + rnd() * 30, x = PX - 17 + rnd() * 34
    bandFlecks += `<ellipse cx="${f(x)}" cy="${f(y)}" rx="${f(1.5 + rnd() * 4)}" ry="${f(0.2 + rnd() * 0.4)}" fill="${rnd() < .5 ? '#fff4de' : '#8a4c40'}" opacity="${f(0.15 + rnd() * 0.25)}"/>`
}

const RT = `transform="rotate(${TILT} ${PX} ${PY})"`
const topHalf = `<rect x="${PX - 40}" y="${PY - 20}" width="80" height="20" ${RT}/>`
const botHalf = `<rect x="${PX - 40}" y="${PY}" width="80" height="20" ${RT}/>`
const annulus = (ro, ri, k = 0.215) => `M${f(PX - ro)} ${PY}a${ro} ${f(ro * k)} 0 1 0 ${f(ro * 2)} 0a${ro} ${f(ro * k)} 0 1 0 ${f(-ro * 2)} 0ZM${f(PX - ri)} ${PY}a${ri} ${f(ri * k)} 0 1 0 ${f(ri * 2)} 0a${ri} ${f(ri * k)} 0 1 0 ${f(-ri * 2)} 0Z`

ICONS.add({
    slug: S,
    name: 'Far planet',
    note: 'An empty plain on another world under a ringed planet: silent, impossibly far from home, and still a place you will come back from.',
    style: 'Mid-century space painting after Bonestell · teal dusk, apricot haze, cream and rust bands · ringed world low over a rocky plain',
    bg: `<defs>
<linearGradient id="${S}-sky" x1="0" y1="0" x2="0" y2="${HZ}" gradientUnits="userSpaceOnUse">
<stop offset="0" stop-color="#081526"/><stop offset=".3" stop-color="#14304a"/><stop offset=".58" stop-color="#2f5a68"/><stop offset=".78" stop-color="#7c8f86"/><stop offset=".9" stop-color="#d9a286"/><stop offset="1" stop-color="#f4c49a"/></linearGradient>
<radialGradient id="${S}-sunglow" cx="24" cy="${HZ - 3}" r="38" gradientUnits="userSpaceOnUse"><stop offset="0" stop-color="#fff2d6" stop-opacity=".95"/><stop offset=".12" stop-color="#ffd7a6" stop-opacity=".55"/><stop offset=".45" stop-color="#f0a080" stop-opacity=".16"/><stop offset="1" stop-color="#f0a080" stop-opacity="0"/></radialGradient>
<linearGradient id="${S}-far" x1="0" y1="${HZ - 6}" x2="0" y2="${HZ + 2}" gradientUnits="userSpaceOnUse"><stop offset="0" stop-color="#b9999e"/><stop offset="1" stop-color="#d9aa94"/></linearGradient>
<linearGradient id="${S}-mid" x1="0" y1="${HZ - 4}" x2="0" y2="${HZ + 3}" gradientUnits="userSpaceOnUse"><stop offset="0" stop-color="#8a6a78"/><stop offset="1" stop-color="#b98478"/></linearGradient>
<linearGradient id="${S}-plain" x1="0" y1="${HZ}" x2="0" y2="108" gradientUnits="userSpaceOnUse"><stop offset="0" stop-color="#d7a088"/><stop offset=".14" stop-color="#ad7260"/><stop offset=".42" stop-color="#6a3c38"/><stop offset=".75" stop-color="#3a2028"/><stop offset="1" stop-color="#1c1018"/></linearGradient>
<linearGradient id="${S}-sheen" x1="0" y1="0" x2="1" y2="0"><stop offset="0" stop-color="#ffcf9e" stop-opacity=".35"/><stop offset=".5" stop-color="#ffcf9e" stop-opacity=".06"/><stop offset="1" stop-color="#ffcf9e" stop-opacity="0"/></linearGradient>
<linearGradient id="${S}-mist" x1="0" y1="${HZ - 3}" x2="0" y2="${HZ + 5}" gradientUnits="userSpaceOnUse"><stop offset="0" stop-color="#f6c9a2" stop-opacity="0"/><stop offset=".5" stop-color="#f6c9a2" stop-opacity=".55"/><stop offset="1" stop-color="#f6c9a2" stop-opacity="0"/></linearGradient>
<filter id="${S}-brush" x="-10%" y="-10%" width="120%" height="120%"><feTurbulence type="fractalNoise" baseFrequency="0.05 0.18" numOctaves="3" seed="4"/><feDisplacementMap in="SourceGraphic" scale="3" xChannelSelector="R" yChannelSelector="G"/><feGaussianBlur stdDeviation=".35"/></filter>
<filter id="${S}-ridgef" x="-5%" y="-30%" width="110%" height="160%"><feTurbulence type="fractalNoise" baseFrequency="0.12 0.3" numOctaves="2" seed="9"/><feDisplacementMap in="SourceGraphic" scale="1.6" xChannelSelector="R" yChannelSelector="G"/><feGaussianBlur stdDeviation=".3"/></filter>
<filter id="${S}-soft" x="-30%" y="-60%" width="160%" height="220%"><feGaussianBlur stdDeviation=".45"/></filter>
<filter id="${S}-blur2" x="-50%" y="-50%" width="200%" height="200%"><feGaussianBlur stdDeviation="1.6"/></filter>
<filter id="${S}-rough" x="-20%" y="-20%" width="140%" height="140%"><feTurbulence type="fractalNoise" baseFrequency="0.5" numOctaves="2" seed="3"/><feDisplacementMap in="SourceGraphic" scale=".9" xChannelSelector="R" yChannelSelector="G"/><feGaussianBlur stdDeviation=".18"/></filter>
<filter id="${S}-canvas" x="0" y="0" width="100%" height="100%"><feTurbulence type="fractalNoise" baseFrequency="0.035 0.6" numOctaves="3" seed="21"/><feColorMatrix values="0 0 0 0 .96 0 0 0 0 .84 0 0 0 0 .7 0 0 0 1.4 -.78"/></filter>
${rocks.map(r => r.defs).join('')}
</defs>
<rect width="108" height="108" fill="url(#${S}-sky)"/>
<g filter="url(#${S}-brush)">${skyStrokes}</g>
${stars}
<rect width="108" height="${HZ + 2}" fill="url(#${S}-sunglow)"/>
<circle cx="24" cy="${HZ - 3.4}" r="1.3" fill="#fffaf0" filter="url(#${S}-soft)"/>
<path d="${ridge(HZ + 0.4, 5.5, 2, 6)}" fill="url(#${S}-far)" opacity=".85" filter="url(#${S}-ridgef)"/>
<g filter="url(#${S}-ridgef)"><path d="${range.body}" fill="#8f7488" opacity=".8"/><path d="${range.lit}" fill="#e8b8a0" opacity=".45"/></g>
<path d="${ridge(HZ + 1.2, 2.2, 6, 4)}" fill="url(#${S}-mid)" opacity=".9" filter="url(#${S}-ridgef)"/>
<rect x="0" y="${HZ - 3}" width="108" height="8" fill="url(#${S}-mist)"/>
<path d="M-2 ${HZ + 1.6}Q54 ${HZ + 0.4} 110 ${HZ + 1.8}V110H-2Z" fill="url(#${S}-plain)"/>
<path d="M-2 ${HZ + 1.6}Q54 ${HZ + 0.4} 110 ${HZ + 1.8}V110H-2Z" fill="url(#${S}-sheen)"/>
<g filter="url(#${S}-brush)">${ground}</g>
${pebbles}
<path d="${smooth([[-4, 89], [18, 86.5], [44, 88.5], [70, 91], [96, 89.5], [112, 88]])}L112 112L-4 112Z" fill="#1a0e16" opacity=".4" filter="url(#${S}-blur2)"/>
${rocks.map(r => r.body).join('')}
<rect width="108" height="108" filter="url(#${S}-canvas)" opacity=".08"/>
${grain(`${S}-grain`, { dark: 0.09, light: 0.05, freq: 1.4 })}`,
    fg: `<defs>
<clipPath id="${S}-disc"><circle cx="${PX}" cy="${PY}" r="${PR}"/></clipPath>
<clipPath id="${S}-top">${topHalf}</clipPath>
<clipPath id="${S}-bot">${botHalf}</clipPath>
<radialGradient id="${S}-shade" gradientUnits="userSpaceOnUse" cx="${PX - 9}" cy="${PY + 4}" r="${PR * 1.9}"><stop offset="0" stop-color="#fff1d6" stop-opacity=".45"/><stop offset=".25" stop-color="#fff1d6" stop-opacity="0"/><stop offset=".45" stop-color="#4a2a44" stop-opacity=".25"/><stop offset=".62" stop-color="#22183a" stop-opacity=".8"/><stop offset=".8" stop-color="#101028" stop-opacity=".95"/></radialGradient>
<radialGradient id="${S}-limb" gradientUnits="userSpaceOnUse" cx="${PX}" cy="${PY}" r="${PR}"><stop offset=".8" stop-color="#2a2040" stop-opacity="0"/><stop offset="1" stop-color="#2a2040" stop-opacity=".4"/></radialGradient>
<linearGradient id="${S}-haze" gradientUnits="userSpaceOnUse" x1="0" y1="${PY - 6}" x2="0" y2="${HZ}"><stop offset="0" stop-color="#e9b08e" stop-opacity="0"/><stop offset=".6" stop-color="#e9b08e" stop-opacity=".3"/><stop offset="1" stop-color="#f4c49a" stop-opacity=".7"/></linearGradient>
<linearGradient id="${S}-ringlight" gradientUnits="userSpaceOnUse" x1="${PX - 30}" y1="0" x2="${PX + 30}" y2="0"><stop offset="0" stop-color="#fff" stop-opacity="0"/><stop offset=".55" stop-color="#1a1430" stop-opacity=".1"/><stop offset="1" stop-color="#1a1430" stop-opacity=".55"/></linearGradient>
<filter id="${S}-wob" x="-10%" y="-10%" width="120%" height="120%"><feTurbulence type="fractalNoise" baseFrequency="0.07 0.35" numOctaves="3" seed="5"/><feDisplacementMap in="SourceGraphic" scale="2.2" xChannelSelector="R" yChannelSelector="G"/><feGaussianBlur stdDeviation=".3"/></filter>
<filter id="${S}-edge" x="-10%" y="-10%" width="120%" height="120%"><feTurbulence type="fractalNoise" baseFrequency="0.6" numOctaves="2" seed="8"/><feDisplacementMap in="SourceGraphic" scale=".35" xChannelSelector="R" yChannelSelector="G"/><feGaussianBlur stdDeviation=".22"/></filter>
<filter id="${S}-ringf" x="-10%" y="-40%" width="120%" height="180%"><feTurbulence type="fractalNoise" baseFrequency="0.9 0.05" numOctaves="2" seed="12"/><feDisplacementMap in="SourceGraphic" scale=".6" xChannelSelector="R" yChannelSelector="G"/><feGaussianBlur stdDeviation=".2"/></filter>
<filter id="${S}-halo" x="-60%" y="-60%" width="220%" height="220%"><feGaussianBlur stdDeviation="2.4"/></filter>
<filter id="${S}-sb" x="-20%" y="-60%" width="140%" height="220%"><feGaussianBlur stdDeviation=".6"/></filter>
</defs>
<circle cx="${PX - 2}" cy="${PY - 1}" r="${PR + 2.5}" fill="#f6d9b8" opacity=".22" filter="url(#${S}-halo)"/>
<g clip-path="url(#${S}-top)"><g filter="url(#${S}-ringf)">${rot(ringSet)}</g><g clip-path="url(#${S}-ringc)">${rot(`<path d="M${PX + 4} ${PY - 8}L${PX + 23} ${PY - 6}L${PX + 24} ${PY + 1}L${PX + 6} ${PY + 1}Z" fill="#120c22" opacity=".6" filter="url(#${S}-sb)"/>`)}</g>${rot(`<ellipse cx="${PX}" cy="${PY}" rx="31" ry="7" fill="url(#${S}-ringlight)"/>`)}</g>
<g filter="url(#${S}-edge)">
<g clip-path="url(#${S}-disc)">
<g filter="url(#${S}-wob)">${rot(bands + bandFlecks)}</g>
<circle cx="${PX}" cy="${PY}" r="${PR}" fill="url(#${S}-shade)"/>
<circle cx="${PX}" cy="${PY}" r="${PR}" fill="url(#${S}-limb)"/>
<g filter="url(#${S}-sb)">${rot(`<ellipse cx="${PX + 1.5}" cy="${PY + 5.2}" rx="27" ry="4.4" fill="none" stroke="#1a1024" stroke-width="3.2" opacity=".55"/>`)}</g>
</g>
</g>
<g clip-path="url(#${S}-bot)"><g filter="url(#${S}-ringf)">${rot(ringSet)}</g>${rot(`<ellipse cx="${PX}" cy="${PY}" rx="31" ry="7" fill="url(#${S}-ringlight)"/>`)}</g>
<path d="M${PX - 40} ${PY - 4}H${PX + 40}V${HZ + 2}H${PX - 40}Z" fill="url(#${S}-haze)" clip-path="url(#${S}-hz)"/>
<g clip-path="url(#${S}-hz)">${grain(`${S}-fgrain`, { dark: 0.12, light: 0.08, freq: 1.4, seed: 5 })}</g>
<clipPath id="${S}-ringc"><path clip-rule="evenodd" d="${annulus(31.4, 19.8)}" ${RT}/></clipPath>
<clipPath id="${S}-hz"><circle cx="${PX}" cy="${PY}" r="${PR}"/><path clip-rule="evenodd" d="${annulus(31.4, 19.8)}" ${RT}/></clipPath>`,
    mono: `<defs><mask id="${S}-mm" maskUnits="userSpaceOnUse" x="0" y="0" width="108" height="108">
<rect width="108" height="108" fill="#000"/>
<path fill-rule="evenodd" d="${annulus(31, 19.6)}" fill="#fff" ${RT}/>
<circle cx="${PX}" cy="${PY}" r="${PR}" fill="#fff"/>
<path fill-rule="evenodd" d="${annulus(32.8, 17.6)}" fill="#000" clip-path="url(#${S}-mbot)" ${RT}/>
<path fill-rule="evenodd" d="${annulus(31, 19.6)}" fill="#fff" clip-path="url(#${S}-mbot)" ${RT}/>
</mask>
<clipPath id="${S}-mbot"><rect x="${PX - 40}" y="${PY}" width="80" height="20"/></clipPath>
</defs><rect width="108" height="108" mask="url(#${S}-mm)"/>`,
})
})()
