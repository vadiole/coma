;(() => {
const { f, seeded, grain, smooth, poly } = ICONS.helpers
const S = 'chained'
const HZ = 66
const rnd = seeded(41)

const CX = 54, T = 26, B = 79, W = 11.5, C = 4.2
const slab = [[CX - W + C, T], [CX + W - C, T], [CX + W, T + C], [CX + W, B - C], [CX + W - C, B], [CX - W + C, B], [CX - W, B - C], [CX - W, T + C]]
const slabD = poly(slab)
const facetL = poly([[CX - W, T + C], [CX - W + C, T], [CX - W + C + 2.6, T + 2.6], [CX - W + 2.6, T + C + 1.6], [CX - W + 2.6, B - C - 1.6], [CX - W + C + 2.6, B - 2.6], [CX - W + C, B], [CX - W, B - C]])
const facetR = poly([[CX + W, T + C], [CX + W - C, T], [CX + W - C - 2.6, T + 2.6], [CX + W - 2.6, T + C + 1.6], [CX + W - 2.6, B - C - 1.6], [CX + W - C - 2.6, B - 2.6], [CX + W - C, B], [CX + W, B - C]])
const faceD = poly([[CX - W + C + 2.6, T + 2.6], [CX + W - C - 2.6, T + 2.6], [CX + W - 2.6, T + C + 1.6], [CX + W - 2.6, B - C - 1.6], [CX + W - C - 2.6, B - 2.6], [CX - W + C + 2.6, B - 2.6], [CX - W + 2.6, B - C - 1.6], [CX - W + 2.6, T + C + 1.6]])

const CHAINS = [[[CX - W - 2.5, 31], [CX + W + 2.5, 66]], [[CX + W + 2.5, 31], [CX - W - 2.5, 66]]]
const LL = 9.2, LW = 5.6, LS = 1.95, PITCH = 6.15

const linkFace = (id) => {
    const o = `M${-LL / 2 + LW / 2} ${-LW / 2}H${LL / 2 - LW / 2}A${LW / 2} ${LW / 2} 0 0 1 ${LL / 2 - LW / 2} ${LW / 2}H${-LL / 2 + LW / 2}A${LW / 2} ${LW / 2} 0 0 1 ${-LL / 2 + LW / 2} ${-LW / 2}Z`
    const iw = LW - LS * 2, il = LL - LS * 2
    const i = `M${f(-il / 2 + iw / 2)} ${f(-iw / 2)}H${f(il / 2 - iw / 2)}A${f(iw / 2)} ${f(iw / 2)} 0 0 1 ${f(il / 2 - iw / 2)} ${f(iw / 2)}H${f(-il / 2 + iw / 2)}A${f(iw / 2)} ${f(iw / 2)} 0 0 1 ${f(-il / 2 + iw / 2)} ${f(-iw / 2)}Z`
    return o + i
}
const LINK_O = linkFace()
const EDGE_W = 2.5
const linkEdge = `M${-LL / 2 + EDGE_W / 2} ${-EDGE_W / 2}H${LL / 2 - EDGE_W / 2}A${EDGE_W / 2} ${EDGE_W / 2} 0 0 1 ${LL / 2 - EDGE_W / 2} ${EDGE_W / 2}H${-LL / 2 + EDGE_W / 2}A${EDGE_W / 2} ${EDGE_W / 2} 0 0 1 ${-LL / 2 + EDGE_W / 2} ${-EDGE_W / 2}Z`

const chainLinks = ([a, b], ci) => {
    const dx = b[0] - a[0], dy = b[1] - a[1], len = Math.hypot(dx, dy)
    const ang = Math.atan2(dy, dx) * 180 / Math.PI
    const n = Math.floor(len / PITCH)
    const off = (len - (n - 1) * PITCH) / 2
    const out = []
    for (let i = 0; i < n; i++) {
        const d = off + i * PITCH
        out.push({ x: a[0] + dx / len * d, y: a[1] + dy / len * d, ang, face: (i + 1 - ci) % 2 === 0, end: i === 0 || i === n - 1 })
    }
    return out
}
const links = CHAINS.map(chainLinks)

const drawLink = (l, mode) => {
    const tr = `transform="translate(${f(l.x)} ${f(l.y)}) rotate(${f(l.ang)})"`
    const d = l.face ? LINK_O : linkEdge
    if (mode === 'shadow') return `<path d="${d}" fill-rule="evenodd" fill="#020108" transform="translate(${f(l.x + 0.7)} ${f(l.y + 1.3)}) rotate(${f(l.ang)})"/>`
    if (mode === 'mono') return `<path d="${d}" fill-rule="evenodd" fill="#fff" ${tr}/>`
    if (mode === 'gap') return `<path d="${d}" fill="#000" stroke="#000" stroke-width="1.6" stroke-linejoin="round" ${tr}/>`
    const fill = l.face ? `url(#${S}-iron)` : `url(#${S}-ironE)`
    const dim = l.end ? `<path d="${d}" fill-rule="evenodd" fill="#05040a" opacity=".55" ${tr}/>` : ''
    const hi = l.face
        ? `<path d="M${-LL / 2 + LW / 2} ${f(-LW / 2 + 0.35)}H${LL / 2 - LW / 2 - 0.3}" stroke="#bfe6ee" stroke-width=".38" stroke-linecap="round" opacity=".7" ${tr}/><path d="M${-LL / 2 + LW / 2 + 0.6} ${f(LW / 2 - 0.4)}H${LL / 2 - LW / 2}" stroke="#7fd4e4" stroke-width=".3" stroke-linecap="round" opacity=".45" ${tr}/>`
        : `<path d="M${f(-LL / 2 + 1.3)} -.42H${f(LL / 2 - 1.1)}" stroke="#d6f2f6" stroke-width=".42" stroke-linecap="round" opacity=".75" ${tr}/>`
    const rust = rnd() < 0.6 ? `<ellipse cx="${f((rnd() - 0.5) * 4)}" cy="${f((rnd() - 0.5) * 2)}" rx="${f(0.5 + rnd() * 0.8)}" ry=".4" fill="#7a3e2c" opacity=".45" ${tr}/>` : ''
    return `<path d="${d}" fill-rule="evenodd" fill="${fill}" ${tr}/>${rust}${hi}${dim}`
}

const order = (mode) => {
    const [A, Bc] = links
    const mid = (arr, from, to) => arr.filter(l => (l.y < 48.5) === from).map(l => drawLink(l, mode)).join('')
    return mid(Bc, true) + mid(Bc, false) + mid(A, true) + mid(A, false)
}

let veins = ''
const vr = seeded(9)
for (let i = 0; i < 7; i++) {
    const a0 = vr() * Math.PI * 2, r0 = 2 + vr() * 4, r1 = 9 + vr() * 14
    let x = CX + Math.cos(a0) * r0, y = 48.5 + Math.sin(a0) * r0 * 1.4
    const pts = [[x, y]]
    for (let k = 0; k < 3; k++) { const a1 = a0 + (vr() - 0.5) * 0.9; x += Math.cos(a1) * r1 / 3; y += Math.sin(a1) * r1 / 3 * 1.5; pts.push([x, y]) }
    veins += `<path d="${poly(pts, false)}" fill="none" stroke="${vr() < 0.5 ? '#8eeaf4' : '#dffcff'}" stroke-width="${f(0.22 + vr() * 0.3)}" stroke-linejoin="bevel" stroke-linecap="round" opacity="${f(0.3 + vr() * 0.4)}"/>`
}

let stars = ''
for (let i = 0; i < 50; i++) {
    const x = rnd() * 108, y = Math.pow(rnd(), 1.3) * 46
    stars += `<circle cx="${f(x)}" cy="${f(y)}" r="${f(0.12 + rnd() * rnd() * 0.4)}" fill="#f0e8ff" opacity="${f((0.2 + rnd() * 0.6) * (1 - y / 52))}"/>`
}

let skyStrokes = ''
for (let i = 0; i < 50; i++) {
    const y = 6 + rnd() * 58, x = -10 + rnd() * 110, w = 12 + rnd() * 30, t = y / 64
    const col = t < 0.4 ? (rnd() < 0.5 ? '#3a2a5e' : '#1e1a40') : t < 0.75 ? (rnd() < 0.5 ? '#6a3a6a' : '#3e3a6e') : (rnd() < 0.5 ? '#c86a7a' : '#5ec4b4')
    skyStrokes += `<ellipse cx="${f(x + w / 2)}" cy="${f(y)}" rx="${f(w / 2)}" ry="${f(0.5 + rnd() * 1.5)}" fill="${col}" opacity="${f(0.06 + rnd() * 0.12)}" transform="rotate(${f(-4 + rnd() * 5)} ${f(x)} ${f(y)})"/>`
}

const spire = (x, base, h, w, lean, col, op) => {
    const r = seeded(Math.round(x * 13 + h))
    const pts = [[x - w, base], [x - w * 0.7 + lean * 0.3, base - h * 0.4], [x - w * 0.55 + lean * 0.6 + (r() - 0.5), base - h * 0.75], [x - w * 0.2 + lean, base - h], [x + w * 0.25 + lean, base - h * 0.96], [x + w * 0.45 + lean * 0.6, base - h * 0.7], [x + w * 0.65 + lean * 0.3, base - h * 0.35], [x + w, base]]
    return `<path d="${smooth(pts, true)}" fill="${col}" opacity="${op}"/>`
}
const farSpires = [[12, 9, 2.2, -1], [22, 15, 2.6, 1.5], [30, 6, 1.6, 0], [82, 12, 2.4, -1.2], [91, 18, 2.8, 1], [100, 8, 2, 0.5]].map(([x, h, w, l]) => spire(x, HZ + 1, h, w, l, '#4a3a62', 0.75)).join('')
const nearSpires = [[6, 30, 4.6, 2], [101, 26, 4.2, -2.4], [17, 13, 2.6, 1]].map(([x, h, w, l]) => spire(x, HZ + 6, h, w, l, '#1c1428', 0.95)).join('')

let ground = ''
for (let i = 0; i < 120; i++) {
    const t = Math.pow(rnd(), 1.5)
    const y = HZ + 1 + t * 42, x = -10 + rnd() * 118
    const near = Math.max(0, 1 - Math.abs(x - CX) / 34) * Math.max(0, 1 - Math.abs(y - 82) / 16)
    const w = (3 + rnd() * 12) * (0.4 + t * 1.5), h = (0.25 + rnd() * 0.5) * (0.4 + t * 2)
    const col = near > 0.3 && rnd() < 0.7 ? '#6ad8d8' : rnd() < 0.4 ? '#8a4e78' : '#140e1e'
    ground += `<ellipse cx="${f(x)}" cy="${f(y)}" rx="${f(w)}" ry="${f(h)}" fill="${col}" opacity="${f(0.08 + rnd() * 0.18)}"/>`
}

let shards = ''
const shard = (x, y, h, w, lean, lit) => {
    const pts = [[x - w, y], [x + lean, y - h], [x + w, y]]
    const sid = lit ? '#7fe6ea' : '#2a2238'
    return `<path d="${poly(pts)}" fill="#0c0814"/><path d="${poly([[x - w * 0.2, y], [x + lean, y - h], [x + w, y]])}" fill="${sid}" opacity="${lit ? 0.55 : 0.6}"/>`
}
;[[33, 86, 5, 1.4, -1.6, 1], [36, 84.5, 3, 1, 0.8, 1], [76, 85, 4.5, 1.3, 1.4, 1], [72, 83.5, 2.4, 0.9, -0.5, 1], [14, 96, 8, 2.4, 2, 0], [96, 99, 9, 2.6, -2.2, 0], [60, 101, 3, 1.2, 0.6, 0]].forEach(a => { shards += shard(...a) })

const rock = smooth([[-6, B + 4.5], [10, B + 3.4], [24, B + 2.2], [36, B + 0.4], [44, B - 0.8], [54, B - 1.5], [64, B - 0.9], [72, B + 0.4], [84, B + 2.6], [98, B + 3.2], [114, B + 4.4]]) + 'L114 112L-6 112Z'

ICONS.add({
    slug: S,
    name: 'Chained',
    note: 'On a far world a dark crystal relic stands bound in two heavy chains, still glowing faintly inside, waiting for the hour it is let go.',
    style: 'Sci-fi fantasy concept painting · plum dusk, jade horizon, cold cyan inner light · one chained crystal slab, centred',
    bg: `<defs>
<linearGradient id="${S}-sky" x1="0" y1="0" x2="0" y2="${HZ}" gradientUnits="userSpaceOnUse"><stop offset="0" stop-color="#0b0a1c"/><stop offset=".35" stop-color="#1e1a3e"/><stop offset=".62" stop-color="#3e2c5a"/><stop offset=".8" stop-color="#7a4266"/><stop offset=".92" stop-color="#c47280"/><stop offset="1" stop-color="#8fd2c0"/></linearGradient>
<radialGradient id="${S}-bloom" cx="${CX}" cy="${HZ - 6}" r="44" gradientUnits="userSpaceOnUse"><stop offset="0" stop-color="#7ce2e2" stop-opacity=".42"/><stop offset=".35" stop-color="#5a6aa0" stop-opacity=".2"/><stop offset="1" stop-color="#1e1a3e" stop-opacity="0"/></radialGradient>
<linearGradient id="${S}-plain" x1="0" y1="${HZ}" x2="0" y2="108" gradientUnits="userSpaceOnUse"><stop offset="0" stop-color="#5a4a6e"/><stop offset=".12" stop-color="#2e2240"/><stop offset=".5" stop-color="#150f22"/><stop offset="1" stop-color="#07050c"/></linearGradient>
<radialGradient id="${S}-pool" cx="${CX}" cy="${B + 2}" r="30" gradientUnits="userSpaceOnUse" gradientTransform="translate(0 ${B + 2}) scale(1 .38) translate(0 ${-(B + 2)})"><stop offset="0" stop-color="#9ff0f0" stop-opacity=".7"/><stop offset=".3" stop-color="#4ab0b8" stop-opacity=".35"/><stop offset="1" stop-color="#2a3a5a" stop-opacity="0"/></radialGradient>
<linearGradient id="${S}-mist" x1="0" y1="${HZ - 5}" x2="0" y2="${HZ + 6}" gradientUnits="userSpaceOnUse"><stop offset="0" stop-color="#d8a0b0" stop-opacity="0"/><stop offset=".5" stop-color="#b8d8d0" stop-opacity=".45"/><stop offset="1" stop-color="#7a6a8a" stop-opacity="0"/></linearGradient>
<radialGradient id="${S}-vig" cx=".5" cy=".5" r=".72"><stop offset=".55" stop-color="#000" stop-opacity="0"/><stop offset="1" stop-color="#000" stop-opacity=".55"/></radialGradient>
<radialGradient id="${S}-moon" cx=".35" cy=".35" r=".7"><stop offset="0" stop-color="#f6eef0"/><stop offset=".6" stop-color="#d8b8c8"/><stop offset="1" stop-color="#8a6a8a"/></radialGradient>
<filter id="${S}-brush" x="-10%" y="-10%" width="120%" height="120%"><feTurbulence type="fractalNoise" baseFrequency="0.05 0.2" numOctaves="3" seed="7"/><feDisplacementMap in="SourceGraphic" scale="3" xChannelSelector="R" yChannelSelector="G"/><feGaussianBlur stdDeviation=".35"/></filter>
<filter id="${S}-rough" x="-10%" y="-20%" width="120%" height="140%"><feTurbulence type="fractalNoise" baseFrequency="0.25 0.4" numOctaves="2" seed="4"/><feDisplacementMap in="SourceGraphic" scale="1.6" xChannelSelector="R" yChannelSelector="G"/><feGaussianBlur stdDeviation=".3"/></filter>
<filter id="${S}-haze" x="-20%" y="-20%" width="140%" height="140%"><feGaussianBlur stdDeviation=".9"/></filter>
<filter id="${S}-soft" x="-20%" y="-20%" width="140%" height="140%"><feGaussianBlur stdDeviation=".3"/></filter>
<filter id="${S}-canvas" x="0" y="0" width="100%" height="100%"><feTurbulence type="fractalNoise" baseFrequency="0.04 0.6" numOctaves="3" seed="23"/><feColorMatrix values="0 0 0 0 .8 0 0 0 0 .78 0 0 0 0 .9 0 0 0 1.4 -.78"/></filter>
</defs>
<rect width="108" height="108" fill="url(#${S}-sky)"/>
<g filter="url(#${S}-brush)">${skyStrokes}</g>
${stars}
<circle cx="80" cy="22" r="4.2" fill="url(#${S}-moon)" opacity=".85" filter="url(#${S}-soft)"/>
<circle cx="81.6" cy="21.2" r="3.9" fill="#2a2048" opacity=".75" filter="url(#${S}-soft)"/>
<circle cx="27" cy="31" r="1.4" fill="#cfeee8" opacity=".6" filter="url(#${S}-soft)"/>
<rect width="108" height="108" fill="url(#${S}-bloom)"/>
<g filter="url(#${S}-rough)">${farSpires}
<path d="${smooth([[-4, HZ + 1], [14, HZ - 1.5], [30, HZ - 0.5], [46, HZ - 2.2], [62, HZ - 1], [80, HZ - 2.6], [96, HZ - 0.8], [112, HZ - 1.6]])}L112 ${HZ + 4}L-4 ${HZ + 4}Z" fill="#5a4a72" opacity=".85"/></g>
<rect y="${HZ - 5}" width="108" height="11" fill="url(#${S}-mist)"/>
<path d="M-4 ${HZ + 1.8}Q54 ${HZ + 0.6} 112 ${HZ + 2}V112H-4Z" fill="url(#${S}-plain)"/>
<g filter="url(#${S}-brush)">${ground}</g>
<g filter="url(#${S}-rough)">${nearSpires}</g>
<rect width="108" height="108" fill="url(#${S}-pool)"/>
<g filter="url(#${S}-soft)">${shards}</g>
<rect width="108" height="108" fill="url(#${S}-vig)"/>
<rect width="108" height="108" filter="url(#${S}-canvas)" opacity=".07"/>
${grain(`${S}-grain`, { freq: 1.2, dark: 0.12, light: 0.06, seed: 4 })}`,
    fg: `<defs>
<linearGradient id="${S}-body" x1="0" y1="${T}" x2="0" y2="${B}" gradientUnits="userSpaceOnUse"><stop offset="0" stop-color="#2a2652"/><stop offset=".5" stop-color="#181636"/><stop offset="1" stop-color="#0c0a1a"/></linearGradient>
<radialGradient id="${S}-core" cx="${CX}" cy="48.5" r="27" gradientUnits="userSpaceOnUse" gradientTransform="translate(${CX} 48.5) scale(.75 1.2) translate(${-CX} -48.5)"><stop offset="0" stop-color="#d8fcff"/><stop offset=".12" stop-color="#7ee0ec"/><stop offset=".4" stop-color="#22708e" stop-opacity=".7"/><stop offset=".75" stop-color="#1c2a5a" stop-opacity=".35"/><stop offset="1" stop-color="#140f30" stop-opacity="0"/></radialGradient>
<linearGradient id="${S}-fl" x1="0" y1="0" x2="1" y2="0"><stop offset="0" stop-color="#b48ab8"/><stop offset="1" stop-color="#4a3a6a"/></linearGradient>
<linearGradient id="${S}-fr" x1="0" y1="0" x2="1" y2="0"><stop offset="0" stop-color="#14102a"/><stop offset="1" stop-color="#3a8890"/></linearGradient>
<linearGradient id="${S}-iron" x1="0" y1="0" x2="0" y2="1"><stop offset="0" stop-color="#7a7c92"/><stop offset=".45" stop-color="#34303f"/><stop offset="1" stop-color="#121018"/></linearGradient>
<linearGradient id="${S}-ironE" x1="0" y1="0" x2="0" y2="1"><stop offset="0" stop-color="#8a8ea0"/><stop offset=".5" stop-color="#3a3646"/><stop offset="1" stop-color="#14121a"/></linearGradient>
<linearGradient id="${S}-hill" x1="0" y1="${B - 2}" x2="0" y2="108" gradientUnits="userSpaceOnUse"><stop offset="0" stop-color="#2a2038"/><stop offset=".35" stop-color="#140f20"/><stop offset="1" stop-color="#07050c"/></linearGradient>
<clipPath id="${S}-clip"><path d="${slabD}"/></clipPath>
<filter id="${S}-glow" x="-60%" y="-40%" width="220%" height="180%"><feGaussianBlur stdDeviation="4"/></filter>
<filter id="${S}-leak" x="-40%" y="-40%" width="180%" height="180%"><feGaussianBlur stdDeviation="1.8"/></filter>
<filter id="${S}-rgh" x="-10%" y="-30%" width="120%" height="160%"><feTurbulence type="fractalNoise" baseFrequency="0.3 0.5" numOctaves="2" seed="12"/><feDisplacementMap in="SourceGraphic" scale="2.4" xChannelSelector="R" yChannelSelector="G"/><feGaussianBlur stdDeviation=".35"/></filter>
<filter id="${S}-sh" x="-20%" y="-20%" width="140%" height="140%"><feGaussianBlur stdDeviation=".7"/></filter>
<filter id="${S}-vb" x="-20%" y="-20%" width="140%" height="140%"><feGaussianBlur stdDeviation=".5"/></filter>
<filter id="${S}-edge" x="-10%" y="-10%" width="120%" height="120%"><feTurbulence type="fractalNoise" baseFrequency="0.55" numOctaves="2" seed="6"/><feDisplacementMap in="SourceGraphic" scale=".45" xChannelSelector="R" yChannelSelector="G"/><feGaussianBlur stdDeviation=".16"/></filter>
<filter id="${S}-tex" x="0" y="0" width="100%" height="100%"><feTurbulence type="fractalNoise" baseFrequency="0.12 0.5" numOctaves="3" seed="15"/><feColorMatrix values="0 0 0 0 .5 0 0 0 0 .6 0 0 0 0 .8 0 0 0 1.6 -.9"/></filter>
</defs>
<ellipse cx="${CX}" cy="50" rx="17" ry="27" fill="#5fd8e0" opacity=".32" filter="url(#${S}-glow)"/>
<g filter="url(#${S}-edge)">
<path d="${slabD}" fill="url(#${S}-body)"/>
<g clip-path="url(#${S}-clip)">
<rect x="${CX - W}" y="${T}" width="${W * 2}" height="${B - T}" fill="url(#${S}-core)"/>
<g filter="url(#${S}-vb)">${veins}</g>
${veins}
<rect x="${CX - W}" y="${T}" width="${W * 2}" height="${B - T}" filter="url(#${S}-tex)" opacity=".3"/>
<g filter="url(#${S}-vb)"><path d="${facetL}" fill="url(#${S}-fl)" opacity=".35"/>
<path d="${facetR}" fill="url(#${S}-fr)" opacity=".5"/></g>
<g filter="url(#${S}-sh)" opacity=".85">${order('shadow')}</g>
</g>
<path d="${slabD}" fill="none" stroke="#c8b8e8" stroke-width=".3" opacity=".28"/>
<path d="${poly([[CX - W + C, B - 0.2], [CX - W + 0.2, B - C], [CX - W + 0.2, T + C], [CX - W + C, T + 0.2], [CX + W - C, T + 0.2]], false)}" fill="none" stroke="#e2c8f0" stroke-width=".8" stroke-linejoin="round" opacity=".55" filter="url(#${S}-vb)"/>
<path d="${poly([[CX + W - C, T + 0.2], [CX + W - 0.2, T + C], [CX + W - 0.2, B - C], [CX + W - C, B - 0.2]], false)}" fill="none" stroke="#8ef0f4" stroke-width=".8" stroke-linejoin="round" opacity=".6" filter="url(#${S}-vb)"/>
</g>
<g filter="url(#${S}-rgh)"><path d="${rock}" fill="url(#${S}-hill)"/>
<path d="${smooth([[31, B + 2.4], [40, B - 0.2], [48, B - 1], [54, B - 1.3], [61, B - 0.9], [69, B + 0.1], [78, B + 2.6]])}" fill="none" stroke="#86e6ea" stroke-width=".7" opacity=".6"/></g>
<ellipse cx="${CX}" cy="${B + 0.5}" rx="16" ry="2" fill="#a8e8ec" opacity=".25" filter="url(#${S}-vb)"/>
<ellipse cx="${CX}" cy="${B + 4}" rx="26" ry="6" fill="#4ab8c0" opacity=".22" filter="url(#${S}-glow)"/>
${(() => { const r = seeded(31); let o = ''; for (let i = 0; i < 40; i++) { const x = -4 + r() * 116, y = B + 3 + Math.pow(r(), 1.2) * 26, near = Math.max(0, 1 - Math.abs(x - CX) / 30); o += `<ellipse cx="${f(x)}" cy="${f(y)}" rx="${f(2 + r() * 8)}" ry="${f(0.3 + r() * 0.6)}" fill="${r() < near ? '#6ad0d4' : '#3a2a4a'}" opacity="${f(0.1 + r() * 0.15)}"/>` } return `<g filter="url(#${S}-vb)">${o}</g>` })()}
<g filter="url(#${S}-leak)">${CHAINS.map(([a, b]) => `<path d="M${f(a[0] + (b[0] - a[0]) * 0.12)} ${f(a[1] + (b[1] - a[1]) * 0.12)}L${f(b[0] - (b[0] - a[0]) * 0.12)} ${f(b[1] - (b[1] - a[1]) * 0.12)}" stroke="#bff8ff" stroke-width="7.5" stroke-linecap="round" opacity=".5"/>`).join('')}</g>
<circle cx="${CX}" cy="48.5" r="6" fill="#f0ffff" opacity=".55" filter="url(#${S}-leak)"/>
<g filter="url(#${S}-edge)">${order('paint')}</g>`,
    mono: `<defs><mask id="${S}-mm" maskUnits="userSpaceOnUse" x="0" y="0" width="108" height="108">
<rect width="108" height="108" fill="#000"/>
<path d="${slabD}" fill="#fff"/>
${order('gap')}
${order('mono')}
</mask></defs><rect width="108" height="108" mask="url(#${S}-mm)"/>`,
})
})()
