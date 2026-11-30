;(() => {
const { f, seeded, grain } = ICONS.helpers
const CX = 54, AY = 50, AR = 28, L = CX - AR, R = CX + AR, B = 76, CR = 4
const panel = (i) => {
    const r = AR - i, l = L + i, rr = R - i, b = B - i, c = Math.max(CR - i * 0.6, 1)
    return `M${f(l)} ${f(AY)}A${f(r)} ${f(r)} 0 0 1 ${f(rr)} ${f(AY)}V${f(b - c)}Q${f(rr)} ${f(b)} ${f(rr - c)} ${f(b)}H${f(l + c)}Q${f(l)} ${f(b)} ${f(l)} ${f(b - c)}Z`
}

const SW = 5.4, TY = 48.6, BY = 63.4, ROT = -4
const T1 = 31.6, I1 = T1 + 8.4 + SW + 1.2, L1 = I1 + SW + 1.4, T2 = L1 + 7.3
const word = [
    `M${f(T1)} ${TY}H${f(T1 + 8.4)}M${f(T1 + 4.2)} ${TY}V${BY}`,
    `M${f(I1)} ${TY}V${BY}`,
    `M${f(L1)} ${TY}V${BY}H${f(L1 + 5.4)}`,
    `M${f(T2 + 2.4)} ${TY}H${f(T2 + 10.8)}M${f(T2 + 6.6)} ${TY}V${BY}`,
].join('')
const wordCx = (T1 - SW / 2 + T2 + 10.8 + SW / 2) / 2
const wordT = `translate(${f(CX - wordCx)} 0.6) rotate(${ROT} ${f(wordCx)} 56)`
const W = (attrs) => `<path d="${word}" ${attrs}/>`

const rnd = seeded(41)
const bulbs = []
const BR = AR - 5.2, N = 10, A0 = Math.PI * 200 / 180, A1 = Math.PI * 340 / 180
for (let i = 0; i < N; i++) {
    const a = A0 + ((A1 - A0) * i) / (N - 1)
    bulbs.push([CX + Math.cos(a) * BR, AY + Math.sin(a) * BR])
}
const bulb = ([x, y]) => {
    const dx = x - CX, dy = y - 56, d = Math.hypot(dx, dy), ux = -dx / d, uy = -dy / d
    return `<circle cx="${f(x)}" cy="${f(y + 0.4)}" r="1.85" fill="#000" opacity=".75"/>
<circle cx="${f(x)}" cy="${f(y)}" r="1.7" fill="url(#tilt-socket)"/>
<circle cx="${f(x)}" cy="${f(y)}" r="1.2" fill="url(#tilt-glass)"/>
<circle cx="${f(x + ux * 0.55)}" cy="${f(y + uy * 0.55)}" r=".6" fill="#9a5cff" opacity="${f(0.3 + rnd() * 0.15)}" filter="url(#tilt-b03)"/>
<path d="M${f(x - 0.7)} ${f(y - 0.15)}A.8 .8 0 0 1 ${f(x + 0.05)} ${f(y - 0.85)}" stroke="#fff" stroke-width=".28" stroke-linecap="round" fill="none" opacity=".7"/>
<circle cx="${f(x - 0.42)}" cy="${f(y - 0.5)}" r=".16" fill="#fff"/>`
}
const star = (x, y, s) => `<path d="M${f(x)} ${f(y - s)}Q${f(x + s * 0.18)} ${f(y - s * 0.18)} ${f(x + s)} ${f(y)}Q${f(x + s * 0.18)} ${f(y + s * 0.18)} ${f(x)} ${f(y + s)}Q${f(x - s * 0.18)} ${f(y + s * 0.18)} ${f(x - s)} ${f(y)}Q${f(x - s * 0.18)} ${f(y - s * 0.18)} ${f(x)} ${f(y - s)}Z" fill="url(#tilt-gold)"/>`
const big = (id, sd) => `<filter id="${id}" filterUnits="userSpaceOnUse" x="0" y="0" width="108" height="108"><feGaussianBlur stdDeviation="${sd}"/></filter>`

ICONS.add({
    slug: 'tilt',
    name: 'Tilt',
    note: 'Shake a pinball machine to cheat and it lights TILT and kills the flippers until the ball drains; shake Coma and you get the same.',
    style: 'reverse-painted pinball backglass, lit from behind · electric violet, lacquer black, gold pinstripe · arched panel, one glowing word',
    bg: `<defs>
<radialGradient id="tilt-bgg" cx=".5" cy=".46" r=".7"><stop offset="0" stop-color="#4a1a84"/><stop offset=".45" stop-color="#26104a"/><stop offset="1" stop-color="#07040d"/></radialGradient>
<radialGradient id="tilt-spill" cx=".5" cy=".5" r=".5"><stop offset="0" stop-color="#9b52ff" stop-opacity=".55"/><stop offset=".6" stop-color="#6a2bd9" stop-opacity=".18"/><stop offset="1" stop-color="#6a2bd9" stop-opacity="0"/></radialGradient>
</defs>
<rect width="108" height="108" fill="url(#tilt-bgg)"/>
<ellipse cx="54" cy="52" rx="44" ry="40" fill="url(#tilt-spill)"/>
${grain('tilt-grain', { dark: 0.16, light: 0.05, freq: 1.1 })}`,
    fg: `<defs>
<linearGradient id="tilt-lacq" x1="0" y1="0" x2="0" y2="1"><stop offset="0" stop-color="#17121f"/><stop offset=".5" stop-color="#0b0910"/><stop offset="1" stop-color="#050407"/></linearGradient>
<linearGradient id="tilt-gold" x1="0" y1="0" x2="1" y2="1"><stop offset="0" stop-color="#fff0b8"/><stop offset=".3" stop-color="#e2b04a"/><stop offset=".55" stop-color="#9c6a1c"/><stop offset=".8" stop-color="#f0c766"/><stop offset="1" stop-color="#8a5a16"/></linearGradient>
<linearGradient id="tilt-goldu" gradientUnits="userSpaceOnUse" x1="28" y1="44" x2="80" y2="70"><stop offset="0" stop-color="#fff0b8"/><stop offset=".25" stop-color="#e2b04a"/><stop offset=".5" stop-color="#8a5a16"/><stop offset=".72" stop-color="#f3cf72"/><stop offset="1" stop-color="#7a4c12"/></linearGradient>
<radialGradient id="tilt-lit" gradientUnits="userSpaceOnUse" cx="52" cy="54" r="26"><stop offset="0" stop-color="#fdf8ff"/><stop offset=".22" stop-color="#e6cfff"/><stop offset=".55" stop-color="#b072ff"/><stop offset="1" stop-color="#7d2cff"/></radialGradient>
<linearGradient id="tilt-rim" x1="0" y1="0" x2="1" y2="1"><stop offset="0" stop-color="#6b5a7a"/><stop offset=".5" stop-color="#1a1420"/><stop offset="1" stop-color="#000"/></linearGradient>
<linearGradient id="tilt-gloss" x1="0" y1="0" x2="1" y2="1"><stop offset="0" stop-color="#fff" stop-opacity="0"/><stop offset=".36" stop-color="#fff" stop-opacity="0"/><stop offset=".4" stop-color="#fff" stop-opacity=".09"/><stop offset=".5" stop-color="#fff" stop-opacity=".03"/><stop offset=".54" stop-color="#fff" stop-opacity="0"/></linearGradient>
<radialGradient id="tilt-socket" cx=".4" cy=".35" r=".7"><stop offset="0" stop-color="#f2cf7a"/><stop offset=".6" stop-color="#8d6020"/><stop offset="1" stop-color="#3a2408"/></radialGradient>
<radialGradient id="tilt-glass" cx=".38" cy=".32" r=".75"><stop offset="0" stop-color="#5a5262"/><stop offset=".55" stop-color="#2a2430"/><stop offset="1" stop-color="#0d0a10"/></radialGradient>
${big('tilt-b5', 4.5)}${big('tilt-b2', 1.8)}${big('tilt-b1', 0.7)}${big('tilt-b03', 0.35)}
<filter id="tilt-paint" filterUnits="userSpaceOnUse" x="0" y="0" width="108" height="108"><feTurbulence type="fractalNoise" baseFrequency="2.4" numOctaves="2" seed="7"/><feColorMatrix values="0 0 0 0 .35 0 0 0 0 .1 0 0 0 0 .7 0 0 0 1.6 -.9"/><feComposite in2="SourceGraphic" operator="in"/></filter>
<clipPath id="tilt-clip"><path d="${panel(0)}"/></clipPath>
${grain('tilt-lgrain', { dark: 0.2, light: 0.05, freq: 1.6, seed: 9 })}
</defs>
<path d="${panel(-1.2)}" fill="#000" opacity=".6" transform="translate(0 1.6)" filter="url(#tilt-b2)"/>
<path d="${panel(-0.9)}" fill="url(#tilt-rim)"/>
<path d="${panel(0)}" fill="url(#tilt-lacq)"/>
<g clip-path="url(#tilt-clip)">
<g transform="${wordT}" stroke-linecap="round" stroke-linejoin="round" fill="none">${W(`stroke="#7a2cff" stroke-width="${SW + 12}" opacity=".75" filter="url(#tilt-b5)"`)}${W(`stroke="#9d5cff" stroke-width="${SW + 4}" opacity=".7" filter="url(#tilt-b2)"`)}</g>
<rect width="108" height="108" filter="url(#tilt-lgrain-d)" opacity=".8"/>
<path d="${panel(2.3)}" fill="none" stroke="url(#tilt-gold)" stroke-width=".7"/>
<path d="${panel(3.4)}" fill="none" stroke="url(#tilt-gold)" stroke-width=".28" opacity=".8"/>
${bulbs.map(bulb).join('')}
${star(L + 6.2, B - 6.2, 1.6)}${star(R - 6.2, B - 6.2, 1.6)}${star(L + 8.6, B - 9.6, 0.8)}${star(R - 8.6, B - 9.6, 0.8)}
<g transform="${wordT}" stroke-linecap="round" stroke-linejoin="round" fill="none">
${W(`stroke="#b06bff" stroke-width="${SW + 3.4}" opacity=".7" filter="url(#tilt-b2)"`)}
<g transform="translate(1 1.3)">${W(`stroke="#000" stroke-width="${SW + 2}" opacity=".6" filter="url(#tilt-b1)"`)}</g>
<g transform="translate(.8 1)">${W(`stroke="#3a1170" stroke-width="${SW + 1.7}"`)}</g>
<g transform="translate(.4 .5)">${W(`stroke="#4d1890" stroke-width="${SW + 1.7}"`)}</g>
${W(`stroke="url(#tilt-goldu)" stroke-width="${SW + 1.7}"`)}
${W(`stroke="#16061f" stroke-width="${SW + 0.5}"`)}
${W(`stroke="url(#tilt-lit)" stroke-width="${SW - 0.3}"`)}
${W(`stroke="#fff" stroke-width="${SW - 2.8}" opacity=".45" filter="url(#tilt-b1)"`)}
${W(`stroke="#fff" stroke-width="${SW - 0.3}" filter="url(#tilt-paint)" opacity=".3"`)}
${W(`stroke="#c79bff" stroke-width="${SW + 1.2}" opacity=".28" filter="url(#tilt-b1)"`)}
</g>
<path d="${panel(0)}" fill="url(#tilt-gloss)"/>
<path d="M${f(L + 1.4)} ${f(AY)}A${f(AR - 1.4)} ${f(AR - 1.4)} 0 0 1 ${f(CX + 8)} ${f(AY - AR + 2.6)}" stroke="#fff" stroke-width=".5" fill="none" opacity=".35" stroke-linecap="round"/>
</g>`,
    mono: `<defs><mask id="tilt-m" maskUnits="userSpaceOnUse" x="0" y="0" width="108" height="108"><rect width="108" height="108" fill="#000"/><path d="${panel(0)}" fill="#fff"/><path d="${panel(2.3)}" fill="none" stroke="#000" stroke-width=".9"/><g transform="${wordT}"><path d="${word}" stroke="#000" stroke-width="${SW + 1}" stroke-linecap="round" stroke-linejoin="round" fill="none"/></g></mask></defs>
<rect width="108" height="108" fill="#000" mask="url(#tilt-m)"/>`,
})
})()
