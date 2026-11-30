;(() => {
const { f, seeded, grain, poly } = ICONS.helpers
const CX = 52, R = 73, RX = 24.5, H = 28, E = 5.6
const TILT = -11, PX = CX - RX, PY = R
const AX = 54, AY = 49, AR = 25.5, FLOOR = 66, HEARTH = 86
const rnd = seeded(4127)
const rot = `rotate(${TILT} ${PX} ${PY})`
const dome = `M${CX - RX} ${R}A${RX} ${H} 0 0 1 ${CX + RX} ${R}A${RX} ${E} 0 0 1 ${CX - RX} ${R}Z`
const front = `M${CX - RX} ${R}A${RX} ${E} 0 0 0 ${CX + RX} ${R}`
const handle = `M${CX - 3.6} ${R - H + 0.8}C${CX - 5.4} ${R - H - 5} ${CX - 2.4} ${R - H - 9.8} ${CX + 2.2} ${R - H - 9.4}C${CX + 6.8} ${R - H - 9} ${CX + 7.8} ${R - H - 4.2} ${CX + 4.6} ${R - H - 2.8}C${CX + 2.6} ${R - H - 1.9} ${CX + 0.6} ${R - H - 3.4} ${CX + 1.8} ${R - H - 5.2}`
const lat = (z) => {
    const r = RX * Math.sqrt(1 - (z / H) ** 2)
    return { r, cy: R - z, ry: r * E / RX }
}
const holes = []
{
    const L = lat(9.5)
    for (let i = 0; i < 9; i++) {
        const t = -1.25 + i * (2.5 / 8)
        holes.push({ x: CX + L.r * Math.sin(t), y: L.cy + L.ry * Math.cos(t), rx: 1.9 * Math.cos(t) + 0.2, ry: 1.75, lit: i >= 5 })
    }
}
const vent = (() => { const L = lat(22); const t = -0.75; return { x: CX + L.r * Math.sin(t), y: L.cy + L.ry * Math.cos(t) } })()
const band = (z, w, c, o) => { const L = lat(z); return `<path d="M${f(CX - L.r)} ${f(L.cy)}A${f(L.r)} ${f(L.ry)} 0 0 0 ${f(CX + L.r)} ${f(L.cy)}" stroke="${c}" stroke-width="${w}" fill="none" opacity="${o}"/>` }

let facets = ''
for (let i = 0; i < 760; i++) {
    const a = Math.PI * rnd(), rr = Math.sqrt(rnd())
    const x = CX - RX * Math.cos(a) * rr, y = R + 2 - (H + 2) * Math.sin(a) * rr
    const lx = (x - (CX - 11)) / RX, ly = (y - (R - 21)) / H
    const light = Math.max(0, 1 - Math.hypot(lx, ly) * 1.2)
    const ember = Math.max(0, 1 - Math.hypot((x - (CX + RX)) / 16, (y - R) / 10))
    const w = 0.6 + rnd() * 1.1, h = 0.4 + rnd() * 0.5, an = f(-25 + rnd() * 50 + (x - CX) * 1.7)
    if (ember > 0.25 && rnd() < 0.6) facets += `<ellipse cx="${f(x)}" cy="${f(y)}" rx="${f(w)}" ry="${f(h)}" transform="rotate(${an} ${f(x)} ${f(y)})" fill="${ember > 0.6 ? '#ffb45a' : '#e0652a'}" opacity="${f(0.2 + ember * 0.5)}"/>`
    else if (rnd() < 0.1 + light * 0.95) facets += `<ellipse cx="${f(x)}" cy="${f(y)}" rx="${f(w)}" ry="${f(h)}" transform="rotate(${an} ${f(x)} ${f(y)})" fill="${light > 0.6 ? '#ffe2b8' : light > 0.32 ? '#f2a86c' : '#c86c3a'}" opacity="${f(0.08 + light * (0.2 + 0.35 * rnd()))}"/>`
    else facets += `<ellipse cx="${f(x)}" cy="${f(y + 0.4)}" rx="${f(w)}" ry="${f(h * 0.8)}" transform="rotate(${an} ${f(x)} ${f(y)})" fill="${rnd() < 0.5 ? '#7a3a22' : '#22090c'}" opacity="${f(0.12 + rnd() * 0.2)}"/>`
}

const wallStrokes = (() => {
    let s = ''
    for (let i = 0; i < 90; i++) {
        const x = rnd() * 108, y = rnd() * 92, len = 6 + rnd() * 12, ang = -0.3 + rnd() * 0.9
        const lt = Math.max(0, 1 - Math.hypot(x - 14, y - 10) / 85)
        const c = lt > 0.6 ? '#e6c48e' : lt > 0.4 ? '#b88a5c' : lt > 0.22 ? '#7a5446' : '#3e2232'
        s += `<path d="M${f(x)} ${f(y)}q${f(Math.cos(ang) * len / 2)} ${f(Math.sin(ang) * len / 2 - 1)} ${f(Math.cos(ang) * len)} ${f(Math.sin(ang) * len)}" stroke="${c}" stroke-width="${f(2.2 + rnd() * 3.2)}" stroke-linecap="round" fill="none" opacity="${f(0.18 + rnd() * 0.25)}"/>`
    }
    return s
})()

const archOuter = AR + 6
const opening = `M${AX - AR} ${HEARTH}V${AY}A${AR} ${AR} 0 0 1 ${AX + AR} ${AY}V${HEARTH}Z`
const surround = `M${AX - archOuter} ${HEARTH}V${AY}A${archOuter} ${archOuter} 0 0 1 ${AX + archOuter} ${AY}V${HEARTH}Z`
let joints = ''
for (let i = 1; i < 9; i++) {
    const a = Math.PI - i * Math.PI / 9
    joints += `<path d="M${f(AX + AR * Math.cos(a))} ${f(AY - AR * Math.sin(a))}L${f(AX + archOuter * Math.cos(a))} ${f(AY - archOuter * Math.sin(a))}" stroke="#4a2c2c" stroke-width=".6" opacity=".4"/>`
}
for (const y of [58, 66, 74, 82]) joints += `<path d="M${AX - archOuter} ${y}h6M${AX + AR} ${y}h6" stroke="#4a2c2c" stroke-width=".6" opacity=".35"/>`

const chunk = (x, y, s, hot) => {
    const pts = [], n = 5 + Math.floor(rnd() * 3), a0 = rnd() * 6.28
    for (let i = 0; i < n; i++) {
        const a = a0 + i / n * Math.PI * 2, r = s * (0.7 + rnd() * 0.45)
        pts.push([x + Math.cos(a) * r * 1.15, y + Math.sin(a) * r * 0.8])
    }
    return { d: poly(pts), x, y, s, hot }
}
const heap = [[66, 74.5, 2.4, 0], [71, 72, 2.6, 1], [76.5, 70.5, 2.4, 0], [81, 72.6, 2.6, 1], [85.5, 75.2, 2.2, 0], [62.5, 77.5, 2.2, 1], [68.5, 77.6, 2.8, 0], [74.5, 75.6, 2.7, 1], [80, 77.4, 2.6, 0], [86, 79, 2, 1], [72, 80.4, 2.1, 0], [78.5, 80.6, 1.8, 1], [65, 80.6, 1.6, 0]].map(([x, y, sz, h]) => chunk(73 + (x - 74) * 0.84, 73.6 + (y - 75) * 0.8, sz * 0.9, h))
const mound = `M60 ${R + 7.5}C61 ${R + 1} 67 ${R - 5} 74.5 ${R - 5.6}C81 ${R - 5} 85.5 ${R + 1} 86.5 ${R + 7.5}Z`
const coalsBack = heap.slice(0, 5), coalsFront = heap.slice(5)
const drawChunks = (list) => list.map(c => `<path d="${c.d}" fill="url(#${c.hot ? 'curfew-coal' : 'curfew-char'})" stroke="#1a0604" stroke-width=".3" stroke-linejoin="round"/>` + (c.hot ? `<path d="${c.d}" fill="#3a120c" opacity=".55" transform="translate(${f(-c.s * 0.25)} ${f(-c.s * 0.35)}) scale(.7) translate(${f(c.x / 0.7 * 0.3)} ${f(c.y / 0.7 * 0.3)})"/>` : `<path d="M${f(c.x - c.s * 0.8)} ${f(c.y - c.s * 0.35)}l${f(c.s * 0.9)} ${f(-c.s * 0.25)}" stroke="#9a7468" stroke-width=".35" opacity=".5"/>`)).join('')
ICONS.add({
    slug: 'curfew', name: 'Curfew',
    note: 'Couvre-feu: the copper cover laid over the hearth fire at the evening bell so it goes out by rule. Coma lays it over the phone.',
    style: 'Chiaroscuro Dutch still-life oil · hammered copper, bronze, aubergine shadow, ember orange · copper cover over live coals in a stone hearth, window light upper left',
    bg: `<defs>
<linearGradient id="curfew-wall" x1="0" y1="0" x2="1" y2="1"><stop offset="0" stop-color="#d8b07a"/><stop offset=".35" stop-color="#a8774f"/><stop offset=".7" stop-color="#6a4440"/><stop offset="1" stop-color="#3a1f2c"/></linearGradient>
<linearGradient id="curfew-stone" x1="0" y1="0" x2="1" y2="1"><stop offset="0" stop-color="#e6c896"/><stop offset=".45" stop-color="#b08862"/><stop offset="1" stop-color="#5a3a3c"/></linearGradient>
<radialGradient id="curfew-in" cx="72" cy="${R}" r="42" gradientUnits="userSpaceOnUse"><stop offset="0" stop-color="#8a3a1c"/><stop offset=".22" stop-color="#4a1a1c"/><stop offset=".55" stop-color="#22091a"/><stop offset="1" stop-color="#0e040c"/></radialGradient>
<linearGradient id="curfew-floor" x1="0" y1="0" x2="1" y2="0"><stop offset="0" stop-color="#5a3428"/><stop offset=".5" stop-color="#4a2420"/><stop offset="1" stop-color="#2a1018"/></linearGradient>
<radialGradient id="curfew-floorglow" cx="74" cy="${R + 2}" r="24" gradientUnits="userSpaceOnUse"><stop offset="0" stop-color="#ff8a3a" stop-opacity=".75"/><stop offset=".5" stop-color="#c2421a" stop-opacity=".3"/><stop offset="1" stop-color="#c2421a" stop-opacity="0"/></radialGradient>
<linearGradient id="curfew-slab" x1="0" y1="0" x2="1" y2="0"><stop offset="0" stop-color="#c49a6a"/><stop offset=".5" stop-color="#8a5e46"/><stop offset="1" stop-color="#3e2430"/></linearGradient>
<filter id="curfew-soft" x="-20%" y="-20%" width="140%" height="140%"><feGaussianBlur stdDeviation="1.1"/></filter>
<filter id="curfew-canvas" x="0" y="0" width="100%" height="100%"><feTurbulence type="fractalNoise" baseFrequency="0.07" numOctaves="4" seed="11"/><feColorMatrix values="0 0 0 0 .25 0 0 0 0 .14 0 0 0 0 .16 0 0 0 -2.2 1.2"/></filter>
<filter id="curfew-rough" x="-5%" y="-5%" width="110%" height="110%"><feTurbulence type="fractalNoise" baseFrequency="0.35" numOctaves="2" seed="6" result="n"/><feDisplacementMap in="SourceGraphic" in2="n" scale=".9" xChannelSelector="R" yChannelSelector="G"/></filter>
</defs>
<rect width="108" height="108" fill="url(#curfew-wall)"/>
<g filter="url(#curfew-soft)">${wallStrokes}</g>
<rect width="108" height="108" filter="url(#curfew-canvas)" opacity=".22"/>
<g filter="url(#curfew-rough)">
<path d="${surround}" fill="url(#curfew-stone)"/>
${joints}
<path d="M${AX - archOuter} ${HEARTH}V${AY}A${archOuter} ${archOuter} 0 0 1 ${AX - 4} ${AY - archOuter + 0.3}" stroke="#fff0cc" stroke-width=".8" fill="none" opacity=".55"/>
<path d="${opening}" fill="url(#curfew-in)"/>
<path d="M${AX - AR} ${FLOOR}H${AX + AR}V${HEARTH}H${AX - AR}Z" fill="url(#curfew-floor)"/>
<path d="M${AX - AR} ${FLOOR}H${AX + AR}V${HEARTH}H${AX - AR}Z" fill="url(#curfew-floorglow)"/>
<path d="M${AX - AR} ${FLOOR}H${AX + AR}" stroke="#12050c" stroke-width=".8" opacity=".7"/><path d="M${AX - AR} ${FLOOR + 6}H${AX + AR}M${AX - AR} ${FLOOR + 13}H${AX + AR}M${AX - 6} ${FLOOR}L${AX - 9} ${HEARTH}M${AX + 12} ${FLOOR}L${AX + 15} ${HEARTH}" stroke="#14060c" stroke-width=".5" opacity=".45"/>
<path d="M${AX - AR + 1} ${AY}A${AR - 1} ${AR - 1} 0 0 1 ${AX + AR - 1} ${AY}" stroke="#05020a" stroke-width="3" fill="none" opacity=".45" filter="url(#curfew-soft)"/>
<rect x="0" y="${HEARTH}" width="108" height="${108 - HEARTH}" fill="url(#curfew-slab)"/>
<rect x="0" y="${HEARTH}" width="108" height="1.2" fill="#f0d2a0" opacity=".55"/>
<rect x="0" y="${HEARTH + 1.2}" width="108" height="3" fill="#1a0a10" opacity=".25"/>
<ellipse cx="${AX + 18}" cy="${HEARTH + 1}" rx="16" ry="2" fill="#ff9a4a" opacity=".3" filter="url(#curfew-soft)"/>
</g>
${grain('curfew-grain', { dark: 0.14, light: 0.07, freq: 1.0, seed: 5 })}`,
    fg: `<defs>
<radialGradient id="curfew-cu" cx="${CX - 10}" cy="${R - 21}" fx="${CX - 12}" fy="${R - 23}" r="${RX * 1.5}" gradientUnits="userSpaceOnUse"><stop offset="0" stop-color="#ffe0b0"/><stop offset=".12" stop-color="#f4a464"/><stop offset=".3" stop-color="#c0602c"/><stop offset=".5" stop-color="#76321c"/><stop offset=".74" stop-color="#3a1416"/><stop offset="1" stop-color="#1a070c"/></radialGradient>
<linearGradient id="curfew-lip" x1="${CX - RX}" y1="0" x2="${CX + RX}" y2="0" gradientUnits="userSpaceOnUse"><stop offset="0" stop-color="#9a4a26"/><stop offset=".2" stop-color="#ffc98e"/><stop offset=".45" stop-color="#a04e24"/><stop offset=".75" stop-color="#5a1e14"/><stop offset=".92" stop-color="#d0602a"/><stop offset="1" stop-color="#ffae5a"/></linearGradient>
<linearGradient id="curfew-hdl" x1="0" y1="0" x2="1" y2=".4"><stop offset="0" stop-color="#ffc58e"/><stop offset=".45" stop-color="#94442a"/><stop offset="1" stop-color="#2a0f0e"/></linearGradient>
<linearGradient id="curfew-term" x1="${CX - RX}" y1="0" x2="${CX + RX}" y2="0" gradientUnits="userSpaceOnUse"><stop offset=".45" stop-color="#14040c" stop-opacity="0"/><stop offset=".8" stop-color="#14040c" stop-opacity=".45"/><stop offset="1" stop-color="#14040c" stop-opacity=".6"/></linearGradient>
<radialGradient id="curfew-coal" cx=".45" cy=".4" r=".7"><stop offset="0" stop-color="#fff2a8"/><stop offset=".3" stop-color="#ffa236"/><stop offset=".7" stop-color="#d8420e"/><stop offset="1" stop-color="#5a1006"/></radialGradient>
<linearGradient id="curfew-char" x1="0" y1="0" x2=".3" y2="1"><stop offset="0" stop-color="#2a0f0c"/><stop offset=".5" stop-color="#4a160c"/><stop offset=".85" stop-color="#d8501a"/><stop offset="1" stop-color="#ffb04a"/></linearGradient>
<radialGradient id="curfew-mound" cx="74" cy="${R + 2}" r="13" gradientUnits="userSpaceOnUse"><stop offset="0" stop-color="#fff0a0"/><stop offset=".3" stop-color="#ffa030"/><stop offset=".7" stop-color="#d8440e"/><stop offset="1" stop-color="#7a1a08"/></radialGradient>
<radialGradient id="curfew-ember" cx=".5" cy=".5" r=".5"><stop offset="0" stop-color="#fff0a0"/><stop offset=".4" stop-color="#ff9030"/><stop offset=".8" stop-color="#c2380e"/><stop offset="1" stop-color="#5a1008"/></radialGradient>
<radialGradient id="curfew-halo" cx=".5" cy=".5" r=".5"><stop offset="0" stop-color="#ffa040" stop-opacity=".85"/><stop offset=".4" stop-color="#ff6a1e" stop-opacity=".35"/><stop offset="1" stop-color="#ff6a1e" stop-opacity="0"/></radialGradient>
<clipPath id="curfew-clip"><path d="${dome}"/></clipPath>
<filter id="curfew-paint" x="-10%" y="-10%" width="120%" height="120%"><feTurbulence type="fractalNoise" baseFrequency="0.3" numOctaves="2" seed="4" result="n"/><feDisplacementMap in="SourceGraphic" in2="n" scale=".6" xChannelSelector="R" yChannelSelector="G"/></filter>
<filter id="curfew-brush" x="0" y="0" width="100%" height="100%"><feTurbulence type="fractalNoise" baseFrequency="0.9 0.12" numOctaves="3" seed="8" result="n"/><feColorMatrix in="n" values="0 0 0 0 .15 0 0 0 0 .05 0 0 0 0 .04 0 0 0 1.6 -.6" result="d"/><feComposite in="d" in2="SourceGraphic" operator="in" result="dd"/><feMerge><feMergeNode in="SourceGraphic"/><feMergeNode in="dd"/></feMerge></filter>
<filter id="curfew-blur1" x="-50%" y="-50%" width="200%" height="200%"><feGaussianBlur stdDeviation="1"/></filter>
<filter id="curfew-blur3" x="-50%" y="-50%" width="200%" height="200%"><feGaussianBlur stdDeviation="2.6"/></filter>
<filter id="curfew-smoke" x="-60%" y="-20%" width="220%" height="140%"><feTurbulence type="fractalNoise" baseFrequency="0.22" numOctaves="2" seed="3" result="n"/><feDisplacementMap in="SourceGraphic" in2="n" scale="2.4"/><feGaussianBlur stdDeviation=".5"/></filter>
</defs>
<ellipse cx="${CX - 6}" cy="${R + 3.8}" rx="${RX - 2}" ry="3" fill="#0a0306" opacity=".85" filter="url(#curfew-blur3)"/>
<path d="M${PX - 1} ${R + 0.6}Q${CX - 10} ${R + 6.6} ${CX + 2} ${R + 3.8}" stroke="#050203" stroke-width="1.6" fill="none" opacity=".7" filter="url(#curfew-blur1)"/>
<ellipse cx="74" cy="${R}" rx="17" ry="10" fill="url(#curfew-halo)"/>
<g filter="url(#curfew-blur1)"><path d="${mound}" fill="url(#curfew-mound)"/></g>
<g filter="url(#curfew-paint)">${drawChunks(coalsBack)}</g>
<g transform="${rot}">
<path d="M${CX + RX - 16} ${R + 3.6}A${RX} ${E} 0 0 0 ${CX + RX} ${R}A${RX} ${E * 0.6} 0 0 1 ${CX + RX - 16} ${R + 3.6}Z" fill="#3a0e08"/>
<g filter="url(#curfew-paint)">
<path d="${handle}" stroke="#1a0808" stroke-width="4.6" stroke-linecap="round" fill="none" transform="translate(.6 .7)" opacity=".7"/>
<path d="${handle}" stroke="url(#curfew-hdl)" stroke-width="3.6" stroke-linecap="round" fill="none"/>
<path d="M${CX - 4} ${R - H - 1.6}C${CX - 5} ${R - H - 5.8} ${CX - 2.4} ${R - H - 8.8} ${CX + 1.6} ${R - H - 8.6}" stroke="#ffe0b0" stroke-width=".85" stroke-linecap="round" fill="none" opacity=".85"/>
<ellipse cx="${CX}" cy="${R - H + 0.8}" rx="5.6" ry="1.5" fill="#8a3e22"/>
<ellipse cx="${CX - 1.2}" cy="${R - H + 0.4}" rx="3" ry=".6" fill="#ffd2a0" opacity=".6"/>
<path d="${dome}" fill="url(#curfew-cu)"/>
<g clip-path="url(#curfew-clip)">
<g filter="url(#curfew-brush)">${facets}</g>
<path d="${dome}" fill="url(#curfew-term)"/>
<path d="M${CX - RX + 3.4} ${R - 3}C${CX - RX + 2} ${R - 17} ${CX - 16} ${R - H + 2} ${CX - 3} ${R - H + 0.8}" stroke="#ffd8a4" stroke-width="3" stroke-linecap="round" fill="none" opacity=".4" filter="url(#curfew-blur1)"/>
<path d="M${CX - RX + 6.5} ${R - 11}C${CX - RX + 6.5} ${R - 19} ${CX - 15} ${R - 25} ${CX - 8.5} ${R - 26.5}" stroke="#fff4dc" stroke-width="1.2" stroke-linecap="round" fill="none" opacity=".75"/>
<path d="M${CX + RX - 0.6} ${R + 1}A${RX} ${H} 0 0 0 ${CX + 9} ${R - H + 1.2}" stroke="#a65a3e" stroke-width="1.5" fill="none" opacity=".45" filter="url(#curfew-blur1)"/>
<path d="M${CX + RX - 1.5} ${R + 1}C${CX + RX - 1} ${R - 5} ${CX + RX - 3} ${R - 9} ${CX + RX - 6} ${R - 12}" stroke="#ff8a3a" stroke-width="2.2" stroke-linecap="round" fill="none" opacity=".55" filter="url(#curfew-blur1)"/>
${band(5.2, 1.1, '#1c0a0b', 0.55)}
${band(13.6, 0.75, '#1c0a0b', 0.5)}
${band(14.1, 0.45, '#f4aa70', 0.4)}
${band(4.6, 0.45, '#f4aa70', 0.35)}
${holes.map(h => `<ellipse cx="${f(h.x + 0.35)}" cy="${f(h.y + 0.45)}" rx="${f(h.rx + 0.35)}" ry="${f(h.ry + 0.35)}" fill="#f4aa70" opacity="${f(h.x < CX ? 0.5 : 0.18)}"/>`).join('')}
${holes.map(h => `<ellipse cx="${f(h.x)}" cy="${f(h.y)}" rx="${f(h.rx)}" ry="${f(h.ry)}" fill="#0a0306"/>`).join('')}
${holes.filter(h => h.lit).map(h => `<ellipse cx="${f(h.x)}" cy="${f(h.y + 0.25)}" rx="${f(h.rx * 0.82)}" ry="${f(h.ry * 0.82)}" fill="url(#curfew-ember)"/>`).join('')}
<ellipse cx="${f(vent.x + 0.3)}" cy="${f(vent.y + 0.35)}" rx="1.4" ry="1.15" fill="#ffd9a8" opacity=".55"/>
<ellipse cx="${f(vent.x)}" cy="${f(vent.y)}" rx="1.15" ry=".95" fill="#120508"/>
</g>
${[[-12,-22,1.6,.5,-35],[-9.5,-23.6,1.1,.4,-28],[-15.5,-18.5,1.2,.45,-50],[-7,-20,.8,.35,-20],[-14,-15,.9,.35,-60],[-18.5,-12.5,.7,.3,-70],[-11,-17,.6,.3,-40]].map(([x, y, a, b, r]) => `<ellipse cx="${f(CX + x)}" cy="${f(R + y)}" rx="${a}" ry="${b}" transform="rotate(${r} ${f(CX + x)} ${f(R + y)})" fill="#fff4dc" opacity=".8"/>`).join('')}
<path d="${front}" stroke="#1c0809" stroke-width="3.4" fill="none" transform="translate(0 .5)" opacity=".6"/>
<path d="${front}" stroke="url(#curfew-lip)" stroke-width="2.6" fill="none"/>
<path d="M${CX - RX + 0.4} ${R - 0.4}A${RX} ${E} 0 0 0 ${CX - 6} ${R + E - 0.9}" stroke="#ffe2b4" stroke-width=".55" fill="none" opacity=".85"/>
</g>
</g>
<g filter="url(#curfew-paint)">${drawChunks(coalsFront)}</g>
${holes.filter(h => h.lit).map(h => `<ellipse cx="${f(h.x + 1.5)}" cy="${f(h.y + 2.5)}" rx="3.6" ry="3" fill="url(#curfew-halo)" opacity=".7"/>`).join('')}
<ellipse cx="${CX + RX - 1}" cy="${R + 3}" rx="9" ry="4" fill="#ff7a26" opacity=".28" filter="url(#curfew-blur3)"/>
<path d="M${f(vent.x)} ${f(vent.y - 3)}C${f(vent.x - 3)} ${f(vent.y - 7)} ${f(vent.x + 2.6)} ${f(vent.y - 10)} ${f(vent.x - 0.4)} ${f(vent.y - 14)}S${f(vent.x + 1.6)} ${f(vent.y - 20)} ${f(vent.x - 2.4)} ${f(vent.y - 25)}" stroke="#efe0d8" stroke-width="1.3" stroke-linecap="round" fill="none" opacity=".6" filter="url(#curfew-smoke)"/>`,
    mono: `<defs><mask id="curfew-m" maskUnits="userSpaceOnUse" x="0" y="0" width="108" height="108"><rect width="108" height="108" fill="#fff"/><g transform="${rot}">${holes.map(h => `<ellipse cx="${f(h.x)}" cy="${f(h.y)}" rx="${f(h.rx)}" ry="${f(h.ry)}" fill="#000"/>`).join('')}<path d="${front}" stroke="#000" stroke-width="1" fill="none" transform="translate(0 -1.6)"/></g></mask></defs>
<path d="M${AX - AR - 3} ${HEARTH}V${AY}A${AR + 3} ${AR + 3} 0 0 1 ${AX + AR + 3} ${AY}V${HEARTH}" stroke="#000" stroke-width="2.2" fill="none" opacity=".55"/>
<g mask="url(#curfew-m)"><g transform="${rot}"><path d="${dome}"/><path d="${handle}" stroke="#000" stroke-width="3.6" stroke-linecap="round" fill="none"/><ellipse cx="${CX}" cy="${R - H + 0.8}" rx="5.6" ry="1.5"/></g></g>
${heap.filter((c, i) => [1, 3, 6, 7, 8, 5, 9].includes(i)).map(c => `<path d="${c.d}" transform="translate(${f(c.x)} ${f(c.y)}) scale(1.12) translate(${f(-c.x)} ${f(-c.y)})"/>`).join('')}
<circle cx="81" cy="${R - 9}" r="1"/><circle cx="85" cy="${R - 5.5}" r=".8"/><circle cx="77" cy="${R - 12}" r=".7"/>`,
})
})()
