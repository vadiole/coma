;(() => {
const { f, grain } = ICONS.helpers
const P = 'off-hook-'
const CX = 47
const FLOOR = 79.4

let rays = ''
for (let i = 0; i < 18; i++) {
    const a0 = Math.PI + (i / 18) * Math.PI, a1 = a0 + Math.PI / 36
    const r = 120, ox = 54, oy = FLOOR
    rays += `<path d="M${ox} ${oy}L${f(ox + Math.cos(a0) * r)} ${f(oy + Math.sin(a0) * r)}L${f(ox + Math.cos(a1) * r)} ${f(oy + Math.sin(a1) * r)}Z"/>`
}
const arch = (x0, x1, y0, y1) => { const r = (x1 - x0) / 2; return `M${x0} ${y1}V${y0 + r}A${r} ${r} 0 0 1 ${x1} ${y0 + r}V${y1}Z` }

const streak = (x1, y1, x2, y2, w, bend = 0) => {
    const dx = x2 - x1, dy = y2 - y1, l = Math.hypot(dx, dy), nx = -dy / l, ny = dx / l
    const mx = (x1 + x2) / 2 + nx * bend, my = (y1 + y2) / 2 + ny * bend
    return `M${f(x1)} ${f(y1)}Q${f(mx + nx * w)} ${f(my + ny * w)} ${f(x2)} ${f(y2)}Q${f(mx - nx * w)} ${f(my - ny * w)} ${f(x1)} ${f(y1)}Z`
}

const stem = `M43.5 41L50.5 41L51.3 64.6L42.7 64.6Z`
const dome = `M33 76C33.6 70.2 40.6 68 43.4 66.4L50.6 66.4C53.4 68 60.4 70.2 61 76Z`
const plate = `M31.5 76A15.5 2.4 0 0 1 62.5 76V77.8A15.5 2.4 0 0 1 31.5 77.8Z`
const collar = `M42 64H52V67H42Z`
const horn = `M46.9 35.4Q44.6 31.4 43.3 23.5L31.7 34.5Q39.2 35.6 43.5 38.5Z`
const MT = 'translate(37.5 29) rotate(-45)'
const fork = `M50.6 43.6L58.8 42.4M58.8 42.4Q56.4 38.4 55.6 32.4M58.8 42.4Q62.8 39.8 64.6 33.4`
const tips = `<circle cx="55.6" cy="32.2" r="1.95"/><circle cx="64.7" cy="33.2" r="1.95"/><circle cx="58.8" cy="42.4" r="1.8"/>`
const boss = `M48.6 40.6H52.2Q53 40.6 53 41.4V44.4Q53 45.2 52.2 45.2H48.6Z`
const ET = [68.6, 50.4], EA = -10
const earT = `translate(${ET[0]} ${ET[1]}) rotate(${EA})`
const ear = `M-2.8 0H2.8L3.2 13C3.6 15.6 7.6 17.4 7.6 21.6H-7.6C-7.6 17.4 -3.6 15.6 -3.2 13Z`
const cord = `M50.8 50.6C55.4 51 59.8 52.4 60.2 56.8C60.6 61.2 55.4 61.6 54.9 58C54.4 54.4 59.2 52.6 63.2 51.4C65.6 50.7 67.2 49.8 68.2 49`

ICONS.add({
    slug: 'off-hook',
    name: 'Off the hook',
    note: 'Taking the phone off the hook was the old, deliberate way to be unreachable for an evening; Coma does the same to the phone in your pocket.',
    style: 'Art Deco airbrush poster · jet black, nickel silver, coral-to-salmon ground · candlestick phone, receiver hanging free',
    bg: `<defs>
<linearGradient id="${P}sky" x1="0" y1="0" x2="0" y2="1"><stop offset="0" stop-color="#ff917c"/><stop offset=".55" stop-color="#ff7a63"/><stop offset="1" stop-color="#e5533f"/></linearGradient>
<linearGradient id="${P}arch" x1="0" y1="0" x2="0" y2="1"><stop offset="0" stop-color="#ffd2bd"/><stop offset=".7" stop-color="#ffa68b"/><stop offset="1" stop-color="#ff9379"/></linearGradient>
<radialGradient id="${P}halo" cx="${CX + 4}" cy="50" r="26" gradientUnits="userSpaceOnUse"><stop offset="0" stop-color="#fff2e8" stop-opacity=".85"/><stop offset="1" stop-color="#ffe0d0" stop-opacity="0"/></radialGradient>
<linearGradient id="${P}floor" x1="0" y1="0" x2="0" y2="1"><stop offset="0" stop-color="#c8432f"/><stop offset="1" stop-color="#8f2a1f"/></linearGradient>
</defs>
<rect width="108" height="108" fill="url(#${P}sky)"/>
<g fill="#ffc0a8" opacity=".22">${rays}</g>
<path d="${arch(29, 79, 14, FLOOR)}" fill="#e8604a" opacity=".55"/>
<path d="${arch(31, 77, 16, FLOOR)}" fill="url(#${P}arch)"/>
<path d="${arch(34, 74, 19, FLOOR)}" fill="none" stroke="#fff3ea" stroke-width=".5" opacity=".7"/>
<path d="${arch(36.5, 71.5, 21.5, FLOOR)}" fill="none" stroke="#e8604a" stroke-width=".4" opacity=".5"/>
<rect width="108" height="108" fill="url(#${P}halo)"/>
<rect y="${FLOOR}" width="108" height="30" fill="url(#${P}floor)"/>
<path d="M0 82.4H108M0 86.9H108M0 92.4H108" stroke="#7a2017" stroke-width=".5" opacity=".5"/>
<rect y="79" width="108" height=".6" fill="#ffd3c0" opacity=".7"/>
${grain(P + 'grain', { freq: 1.7, dark: 0.07, light: 0.05, seed: 9 })}`,
    fg: `<defs>
<linearGradient id="${P}jet" x1="0" y1="0" x2="1" y2="0"><stop offset="0" stop-color="#2b2a2d"/><stop offset=".14" stop-color="#8d8f95"/><stop offset=".28" stop-color="#18181a"/><stop offset=".7" stop-color="#050506"/><stop offset=".9" stop-color="#b9503f"/><stop offset="1" stop-color="#2a1210"/></linearGradient>
<linearGradient id="${P}domeV" x1="0" y1="0" x2="0" y2="1"><stop offset="0" stop-color="#fff" stop-opacity=".22"/><stop offset=".4" stop-color="#fff" stop-opacity="0"/><stop offset="1" stop-color="#000" stop-opacity=".5"/></linearGradient>
<linearGradient id="${P}nickel" x1="0" y1="0" x2="1" y2="0"><stop offset="0" stop-color="#5d6168"/><stop offset=".25" stop-color="#f6f7f9"/><stop offset=".45" stop-color="#8b9098"/><stop offset=".7" stop-color="#2f3238"/><stop offset=".88" stop-color="#e0c4bc"/><stop offset="1" stop-color="#6c7178"/></linearGradient>
<linearGradient id="${P}nickelV" x1="0" y1="0" x2="0" y2="1"><stop offset="0" stop-color="#f4f5f7"/><stop offset=".5" stop-color="#8a8f97"/><stop offset="1" stop-color="#3a3d43"/></linearGradient>
<linearGradient id="${P}nickelD" x1="0" y1="0" x2="1" y2="1"><stop offset="0" stop-color="#eef0f3"/><stop offset=".45" stop-color="#9aa0a8"/><stop offset=".75" stop-color="#3a3d43"/><stop offset="1" stop-color="#d9bdb5"/></linearGradient>
<radialGradient id="${P}knob" cx=".35" cy=".3" r=".75"><stop offset="0" stop-color="#fff"/><stop offset=".45" stop-color="#9aa0a8"/><stop offset="1" stop-color="#2f3238"/></radialGradient>
<radialGradient id="${P}mouth" cx=".42" cy=".4" r=".7"><stop offset="0" stop-color="#000"/><stop offset=".7" stop-color="#121214"/><stop offset="1" stop-color="#3a3b40"/></radialGradient>
<radialGradient id="${P}cup" cx=".35" cy=".3" r=".8"><stop offset="0" stop-color="#7a7c82"/><stop offset=".35" stop-color="#1a1a1c"/><stop offset=".85" stop-color="#050506"/><stop offset="1" stop-color="#a84a3b"/></radialGradient>
<filter id="${P}soft" x="-50%" y="-50%" width="200%" height="200%"><feGaussianBlur stdDeviation="1.6"/></filter>
<filter id="${P}air" x="-50%" y="-50%" width="200%" height="200%"><feGaussianBlur stdDeviation=".45"/></filter>
<filter id="${P}airW" x="-50%" y="-50%" width="200%" height="200%"><feGaussianBlur stdDeviation="1"/></filter>
</defs>
<g transform="translate(1 0)">
<ellipse cx="${CX}" cy="78.6" rx="19" ry="2.6" fill="#3a0d08" opacity=".55" filter="url(#${P}soft)"/>
<ellipse cx="73" cy="78.4" rx="7" ry="1.4" fill="#3a0d08" opacity=".4" filter="url(#${P}soft)"/>
<path d="${plate}" fill="url(#${P}jet)"/>
<path d="M31.5 76A15.5 2.4 0 0 1 62.5 76" fill="none" stroke="#d9dbe0" stroke-width=".55"/>
<path d="${dome}" fill="url(#${P}jet)"/><path d="${dome}" fill="url(#${P}domeV)"/>
<path d="M36.4 72.4Q47 69.4 57.6 72.4" fill="none" stroke="url(#${P}nickel)" stroke-width=".9"/>
<path d="${collar}" fill="url(#${P}nickel)"/>
<path d="${stem}" fill="url(#${P}jet)"/>
<path d="${cord}" fill="none" stroke="#0b0b0c" stroke-width="2.3" stroke-linecap="round"/>
<path d="${cord}" fill="none" stroke="#9fa3aa" stroke-width=".8" stroke-dasharray=".6 .8" opacity=".65"/>
<path d="${fork}" fill="none" stroke="#141518" stroke-width="4.1" stroke-linecap="round" stroke-linejoin="round"/>
<g fill="#1d1f23" transform="translate(0 0)"><circle cx="55.6" cy="32.2" r="2.35"/><circle cx="64.7" cy="33.2" r="2.35"/></g>
<path d="${fork}" fill="none" stroke="url(#${P}nickelD)" stroke-width="3.2" stroke-linecap="round" stroke-linejoin="round"/>
<g fill="url(#${P}knob)">${tips}</g>
<path d="${boss}" fill="url(#${P}nickel)"/>
<path d="M56.6 39.6Q55.8 36.8 55.4 33.6M60.2 40.8Q62.4 39 63.6 35" fill="none" stroke="#fff" stroke-width=".55" stroke-linecap="round" opacity=".85" filter="url(#${P}air)"/>
<path d="${horn}" fill="url(#${P}jet)"/>
<ellipse cx="${CX}" cy="38.6" rx="5.2" ry="4.1" fill="url(#${P}cup)"/>
<ellipse cx="${CX}" cy="38.6" rx="5.2" ry="4.1" fill="none" stroke="url(#${P}nickel)" stroke-width=".8"/>
<g transform="${MT}">
<ellipse rx="8" ry="3.1" fill="url(#${P}nickelV)"/>
<ellipse rx="6.5" ry="2.2" fill="url(#${P}mouth)"/>
<ellipse rx="3.6" ry="1.15" fill="none" stroke="#3b3c42" stroke-width=".4"/>
</g>
<g transform="${earT}">
<path d="${ear}" fill="url(#${P}jet)"/>
<ellipse cy="21.6" rx="7.6" ry="2" fill="url(#${P}nickel)"/>
<ellipse cy="21.9" rx="5.6" ry="1.2" fill="#0c0c0e"/>
<rect x="-3.3" y="-1.1" width="6.6" height="2.3" rx=".7" fill="url(#${P}nickel)"/>
<rect x="-3.4" y="12.2" width="6.8" height="1.6" rx=".6" fill="url(#${P}nickel)"/>
<path d="${streak(-1.6, 2, -1.9, 12, .5)}" fill="#fff" opacity=".85" filter="url(#${P}air)"/>
<path d="${streak(-3.6, 15.6, -6.6, 20.2, .6, -.3)}" fill="#fff" opacity=".75" filter="url(#${P}air)"/>
</g>
<g fill="#fff" filter="url(#${P}air)">
<path d="${streak(44.9, 43, 44.3, 63, .55)}" opacity=".85"/>
<path d="${streak(49.6, 46, 50.1, 62, .3)}" opacity=".25"/>
<path d="${streak(35.6, 74.2, 43.2, 67.8, .8, -1)}" opacity=".7"/>
<path d="${streak(37, 78.3, 50, 79.3, .35, .4)}" opacity=".55"/>
<path d="${streak(44.6, 35.4, 42.2, 25.4, .7, -.5)}" opacity=".85"/>
<path d="${streak(33.4, 33.6, 40.6, 27, .35, .3)}" opacity=".5"/>
</g>
<ellipse cx="45" cy="37" rx="1.8" ry=".8" transform="rotate(-30 45 37)" fill="#fff" opacity=".55" filter="url(#${P}airW)"/>
</g>`,
    mono: `<defs><mask id="${P}m" maskUnits="userSpaceOnUse" x="0" y="0" width="108" height="108">
<rect width="108" height="108" fill="#000"/>
<g fill="#fff"><path d="${plate}"/><path d="${dome}"/><path d="${collar}"/><path d="${stem}"/><path d="${horn}"/><path d="${boss}"/>${tips}<ellipse cx="${CX}" cy="38.6" rx="5.2" ry="4.1"/>
<g transform="${MT}"><ellipse rx="8" ry="3.1"/></g>
<g transform="${earT}"><path d="${ear}"/><ellipse cy="21.6" rx="7.6" ry="2"/><rect x="-3.3" y="-1.1" width="6.6" height="2.3" rx=".7"/></g></g>
<path d="${cord}" fill="none" stroke="#fff" stroke-width="2.3" stroke-linecap="round"/>
<path d="${fork}" fill="none" stroke="#fff" stroke-width="3.2" stroke-linecap="round" stroke-linejoin="round"/>
<g transform="${MT}"><ellipse rx="6.3" ry="2" fill="#000"/></g>
<path d="M36.4 72.6Q47 69.6 57.6 72.6" fill="none" stroke="#000" stroke-width="1"/>
</mask></defs><rect width="108" height="108" transform="translate(1 0)" mask="url(#${P}m)"/>`,
})
})()
