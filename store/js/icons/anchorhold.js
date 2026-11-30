;(() => {
const { f, seeded, poly, smooth } = ICONS.helpers
const P = 'anchorhold'
const rnd = seeded(4127)
const R = (a, b) => a + rnd() * (b - a)
const CX = 54
const region = `filterUnits="userSpaceOnUse" x="-10" y="-10" width="128" height="128"`
const clamp = (v, a = 0, b = 1) => Math.max(a, Math.min(b, v))

const tooth = (id, { freq = '1.45 1.05', seed = 3, bite = 0.6, rough = 0.7, blur = 0 } = {}) => `
<filter id="${id}" ${region} color-interpolation-filters="sRGB">
<feTurbulence type="fractalNoise" baseFrequency="${freq}" numOctaves="2" seed="${seed}" result="n"/>
<feColorMatrix in="n" values="0 0 0 0 0 0 0 0 0 0 0 0 0 0 0 ${f(bite * 5)} 0 0 0 ${f(1 - bite * 2.6)}" result="na"/>
<feTurbulence type="fractalNoise" baseFrequency=".35" numOctaves="2" seed="${seed + 7}" result="w"/>
<feDisplacementMap in="SourceGraphic" in2="w" scale="${rough}" xChannelSelector="R" yChannelSelector="G" result="d"/>
${blur ? `<feGaussianBlur in="d" stdDeviation="${blur}" result="d"/>` : ''}
<feComposite in="d" in2="na" operator="in"/>
</filter>`

const clip = (px, py, dx, dy, x0, y0, x1, y1) => {
    let t0 = -1e3, t1 = 1e3
    for (const [p, q] of [[-dx, px - x0], [dx, x1 - px], [-dy, py - y0], [dy, y1 - py]]) {
        if (Math.abs(p) < 1e-9) { if (q < 0) return null; continue }
        const r = q / p
        if (p < 0) t0 = Math.max(t0, r); else t1 = Math.min(t1, r)
    }
    return t0 < t1 ? [t0, t1] : null
}
const hatch = (x0, y0, x1, y1, { ang = 62, gap = 1, w = 0.45, op = 0.5, cover = 1, opf = () => 1 } = {}) => {
    const a = ang * Math.PI / 180, dx = Math.cos(a), dy = -Math.sin(a), nx = -dy, ny = dx
    const cx = (x0 + x1) / 2, cy = (y0 + y1) / 2, span = Math.hypot(x1 - x0, y1 - y0) / 2
    let s = ''
    for (let c = -span; c <= span; c += gap * R(0.65, 1.35)) {
        if (rnd() > cover) continue
        const px = cx + nx * c + R(-0.3, 0.3), py = cy + ny * c
        const t = clip(px, py, dx, dy, x0, y0, x1, y1)
        if (!t) continue
        const len = t[1] - t[0]
        if (len < 1.2) continue
        const a0 = t[0] + R(0, len * 0.18), a1 = t[1] - R(0, len * 0.22)
        const sx = px + dx * a0, sy = py + dy * a0, ex = px + dx * a1, ey = py + dy * a1
        const bend = R(-0.5, 0.5)
        const o = op * R(0.6, 1.2) * opf((sx + ex) / 2, (sy + ey) / 2)
        if (o < 0.03) continue
        s += `<path d="M${f(sx)} ${f(sy)}Q${f((sx + ex) / 2 + nx * bend)} ${f((sy + ey) / 2 + ny * bend)} ${f(ex)} ${f(ey)}" stroke-width="${f(w * R(0.7, 1.4))}" opacity="${f(clamp(o))}"/>`
    }
    return s
}

const OW = 11.6, OA = 22.5, OB = 82.5
const IW = 2.9, IA = 32, IB = 75
const K = 0.68
const arch = (w, apex, B) => {
    const r = 1.6 * w, h = w * Math.sqrt(2.2), S = apex + h, beta = Math.acos(0.375)
    return t => {
        const side = t < 0.5 ? -1 : 1, u = t < 0.5 ? t * 2 : (1 - t) * 2
        if (u <= K) return [CX + side * w, B - (B - S) * u / K]
        const phi = beta * (u - K) / (1 - K)
        return [CX + side * (w - r + r * Math.cos(phi)), S - r * Math.sin(phi)]
    }
}
const outer = arch(OW, OA, OB), inner = arch(IW, IA, IB)
const archPath = (fn, n = 80) => {
    const pts = []
    for (let i = 0; i <= n; i++) pts.push(fn(i / n))
    return poly(pts)
}
const tAtY = (y, side) => {
    let lo = 0, hi = 0.5
    for (let i = 0; i < 40; i++) {
        const m = (lo + hi) / 2
        if (outer(m)[1] > y) lo = m; else hi = m
    }
    return side < 0 ? lo : 1 - lo
}

const J = [-1.5, 17.5, 37, 53.5, 74, 91.5, 110]
const jy = (r, x) => J[r] + Math.sin(x * 0.09 + r * 2.1) * 0.45

let chips = '', fills = '', strokes = '', cross = '', shade = '', joints = '', chalkEdge = '', glow = ''
const lightAt = (x, y) => clamp(1 - Math.hypot((x - CX) * 1.15, (y - 54) * 0.8) / 34)
for (let r = 0; r < J.length - 1; r++) {
    let x = -R(4, 22)
    const blocks = []
    while (x < 112) {
        let w = rnd() < 0.3 ? R(16, 22) : R(26, 44)
        blocks.push([x, x + w])
        x += w
    }
    for (const [x0, x1] of blocks) {
        const y0 = jy(r, (x0 + x1) / 2), y1 = jy(r + 1, (x0 + x1) / 2)
        const mx = (x0 + x1) / 2, my = (y0 + y1) / 2
        const L = lightAt(mx, my)
        const d = Math.hypot(mx - CX, (my - 54) * 0.9)
        const t = clamp(0.32 + clamp(d / 52) * 0.42 - L * 0.3 + R(-0.1, 0.1))
        const pts = []
        const g = 0.7
        const n = 5
        for (let i = 0; i <= n; i++) pts.push([x0 + g + (x1 - x0 - 2 * g) * i / n + R(-0.3, 0.3), jy(r, x0 + (x1 - x0) * i / n) + g + R(-0.25, 0.25)])
        pts.push([x1 - g + R(-0.3, 0.3), (y0 + y1) / 2 + R(-1, 1)])
        for (let i = n; i >= 0; i--) pts.push([x0 + g + (x1 - x0 - 2 * g) * i / n + R(-0.3, 0.3), jy(r + 1, x0 + (x1 - x0) * i / n) - g + R(-0.25, 0.25)])
        pts.push([x0 + g + R(-0.3, 0.3), (y0 + y1) / 2 + R(-1, 1)])
        fills += `<path d="${poly(pts)}" opacity="${f(t * 0.72)}"/>`
        const ang = R(42, 74)
        strokes += hatch(x0 + 1, y0 + 1, x1 - 1, y1 - 1, { ang, gap: R(0.8, 1.4) - t * 0.35, w: 0.5, op: 0.12 + t * 0.4, cover: R(0.6, 0.95), opf: (x, y) => 0.5 + clamp((y - y0) / (y1 - y0)) * 0.8 })
        if (t > 0.5) cross += hatch(x0 + 1.5, y0 + 1.5, x1 - 1.5, y1 - 1.5, { ang: ang - 95, gap: 1.6 - t * 0.6, w: 0.42, op: (t - 0.45) * 1.1, cover: 0.85 })
        const towards = mx < CX ? 1 : -1
        const farX = towards > 0 ? x0 : x1
        shade += `<path d="${poly([[x0 + 1, y1 - 4.2], [x1 - 1, y1 - 4.2], [x1 - 0.5, y1 - 0.6], [x0 + 0.5, y1 - 0.6]])}" opacity="${f(0.35 + t * 0.4)}"/>`
        shade += `<path d="${poly(towards > 0 ? [[farX + 0.6, y0 + 1], [farX + 4.5, y0 + 1.5], [farX + 4.5, y1 - 1], [farX + 0.6, y1 - 0.6]] : [[farX - 0.6, y0 + 1], [farX - 4.5, y0 + 1.5], [farX - 4.5, y1 - 1], [farX - 0.6, y1 - 0.6]])}" opacity="${f(0.25 + t * 0.35)}"/>`
        const lt = clamp(L * 1.3 + 0.08)
        if (lt > 0.12) {
            const top = []
            for (let i = 1; i < 6; i++) { const xx = x0 + (x1 - x0) * i / 6; top.push([xx, jy(r, xx) + 1.3 + R(-0.15, 0.15)]) }
            chalkEdge += `<path d="${smooth(top)}" stroke-width="${f(0.55 + lt * 0.5)}" opacity="${f(clamp(lt * 0.95))}"/>`
            const nearX = towards > 0 ? x1 : x0
            chalkEdge += `<path d="M${f(nearX - towards * 1.3)} ${f(y0 + 2)}L${f(nearX - towards * 1.3 + R(-0.3, 0.3))} ${f(y1 - 2)}" stroke-width="${f(0.5 + lt * 0.4)}" opacity="${f(clamp(lt * 0.8))}"/>`
        }
        joints += `<path d="M${f(x1 + R(-0.2, 0.2))} ${f(jy(r, x1) - 0.3)}L${f(x1 + R(-1.2, 1.2))} ${f(jy(r + 1, x1) + 0.3)}" stroke-width="${f(R(1, 1.3))}"/>`
        if (rnd() < 0.55) {
            const cx = rnd() < 0.5 ? x0 + 0.8 : x1 - 0.8, top0 = rnd() < 0.5, cy = top0 ? y0 + 0.8 : y1 - 0.8, sx = cx < mx ? 1 : -1, sy = top0 ? 1 : -1
            const a = R(1.8, 3.2), b = R(1.4, 2.6)
            chips += `<path d="M${f(cx)} ${f(cy + sy * b)}Q${f(cx + sx * a * 0.3)} ${f(cy + sy * b * 0.3)} ${f(cx + sx * a)} ${f(cy)}L${f(cx)} ${f(cy)}Z" opacity="${f(R(0.6, 0.9))}"/>`
        }
    }
    const jp = []
    for (let xx = -6; xx <= 114; xx += 6) jp.push([xx, jy(r, xx) + R(-0.1, 0.1)])
    joints += `<path d="${smooth(jp)}" stroke-width="${f(R(1.1, 1.4))}" fill="none"/>`
}

for (let i = 0; i < 500; i++) {
    const a = R(0, Math.PI * 2), rr = Math.pow(rnd(), 0.8) * 26 + 11
    const x = CX + Math.cos(a) * rr * 0.85, y = 54 + Math.sin(a) * rr * 1.15
    const L = lightAt(x, y)
    if (L < 0.05 || rnd() > L * 1.4) continue
    const ang = R(56, 70) * Math.PI / 180, len = R(1.5, 4.5)
    glow += `<path d="M${f(x)} ${f(y)}l${f(Math.cos(ang) * len)} ${f(-Math.sin(ang) * len)}" stroke-width="${f(R(0.35, 0.7))}" opacity="${f(clamp(L * R(0.35, 0.8)))}"/>`
}

let vign = ''
for (const [cx, cy] of [[10, 10], [98, 10], [10, 98], [98, 98]]) {
    vign += hatch(cx - 26, cy - 26, cx + 26, cy + 26, { ang: R(50, 70), gap: 0.75, w: 0.6, op: 0.7, opf: (x, y) => clamp(1 - Math.hypot(x - cx, y - cy) / 36) })
}

const bg = `<defs>
${tooth(`${P}-tb`, { seed: 3, bite: 0.55 })}
${tooth(`${P}-ts`, { seed: 9, bite: 0.45, rough: 0.4, blur: 0.9 })}
${tooth(`${P}-tk`, { seed: 15, bite: 0.62, rough: 0.5 })}
<filter id="${P}-mottle" ${region}><feTurbulence type="fractalNoise" baseFrequency=".045" numOctaves="3" seed="6"/><feColorMatrix values="0 0 0 0 .12 0 0 0 0 .11 0 0 0 0 .1 0 0 0 1.2 -.5"/></filter>
<filter id="${P}-grain" ${region}><feTurbulence type="fractalNoise" baseFrequency="1.6 1.2" numOctaves="1" seed="21"/><feColorMatrix values="0 0 0 0 1 0 0 0 0 1 0 0 0 0 1 3.4 0 0 0 -2.05"/></filter>
<filter id="${P}-smudge" ${region}><feGaussianBlur stdDeviation="2.2"/></filter>
<filter id="${P}-bleed" ${region} color-interpolation-filters="sRGB"><feTurbulence type="fractalNoise" baseFrequency=".09" numOctaves="3" seed="31" result="n"/><feDisplacementMap in="SourceGraphic" in2="n" scale="14" xChannelSelector="R" yChannelSelector="G" result="d"/><feGaussianBlur in="d" stdDeviation="3.2"/></filter>
</defs>
<rect width="108" height="108" fill="#c3bdb2"/>
<rect width="108" height="108" filter="url(#${P}-mottle)" opacity=".7"/>
<g filter="url(#${P}-ts)" fill="#2b2825">${fills}</g>
<g filter="url(#${P}-smudge)" fill="#24211f" opacity=".75">${shade}</g>
<g filter="url(#${P}-tb)" fill="none" stroke="#211f1d" stroke-linecap="round">${strokes}${cross}</g>
<g filter="url(#${P}-tb)" fill="none" stroke="#1d1b19" stroke-linecap="round">${vign}</g>
<g filter="url(#${P}-smudge)" opacity=".5" fill="none" stroke="#1a1816" stroke-linecap="round">${joints}</g>
<g filter="url(#${P}-tb)" fill="none" stroke="#141312" stroke-linecap="round" opacity=".9">${joints}</g>
<g filter="url(#${P}-ts)" fill="#191715">${chips}</g>
<g filter="url(#${P}-bleed)" fill="#fbfaf6" opacity=".46"><ellipse cx="54" cy="53" rx="19" ry="33"/><ellipse cx="38" cy="62" rx="8" ry="11"/><ellipse cx="70" cy="42" rx="7" ry="9"/><ellipse cx="66" cy="76" rx="6" ry="5"/></g>
<g filter="url(#${P}-tk)" fill="none" stroke="#fbfaf6" stroke-linecap="round">${chalkEdge}${glow}</g>
<rect width="108" height="108" filter="url(#${P}-grain)" opacity=".35"/>`

const N = 70
const pairs = []
for (let i = 0; i <= N; i++) { const t = i / N; pairs.push([t, outer(t), inner(t)]) }
let jambLit = '', jambDark = '', jambChalk = '', jambJoints = '', sillChalk = ''
for (let i = 0; i < 1100; i++) {
    const t = rnd()
    const o = outer(t), n = inner(t)
    const side = t < 0.5 ? -1 : 1
    const u = t < 0.5 ? t * 2 : (1 - t) * 2
    const head = u > K
    const lit = side < 0 ? 1 : 0.72
    if (rnd() < 0.55) {
        const s = R(0, 0.35), e = R(0.55, 1)
        const ax = o[0] + (n[0] - o[0]) * s, ay = o[1] + (n[1] - o[1]) * s
        const bx = o[0] + (n[0] - o[0]) * e, by = o[1] + (n[1] - o[1]) * e
        jambDark += `<path d="M${f(ax)} ${f(ay)}L${f(bx)} ${f(by)}" stroke-width="${f(R(0.4, 0.75))}" opacity="${f(R(0.35, 0.75) * (head ? 1.2 : 1))}"/>`
    } else {
        const len = Math.pow(rnd(), 2.2) * (head ? 0.5 : 0.75) * lit + 0.05
        const ax = n[0] + R(-0.2, 0.2), ay = n[1]
        const bx = n[0] + (o[0] - n[0]) * len, by = n[1] + (o[1] - n[1]) * len
        jambChalk += `<path d="M${f(ax)} ${f(ay)}L${f(bx)} ${f(by)}" stroke-width="${f(R(0.3, 0.6))}" opacity="${f(clamp(R(0.25, 0.7) * lit * (head ? 0.75 : 1)))}"/>`
    }
}
for (const y of J.slice(1, -1)) {
    if (y < OA + 1 || y > OB - 1) continue
    for (const side of [-1, 1]) {
        const t = tAtY(y, side)
        const o = outer(t), n = inner(t)
        const ex = n[0] + (o[0] - n[0]) * 0.06, ey = n[1] + (o[1] - n[1]) * 0.06
        jambJoints += `<path d="M${f(o[0])} ${f(o[1])}L${f(ex)} ${f(ey)}" stroke-width="1"/>`
        jambLit += `<path d="M${f(o[0] - side * 0.6)} ${f(o[1] + 0.9)}L${f(ex)} ${f(ey + 0.9)}" stroke-width=".7" opacity="${side < 0 ? 0.8 : 0.55}"/>`
    }
}
for (const t of [0.5 - 0.06, 0.5 + 0.06]) {
    const o = outer(t), n = inner(t)
    jambJoints += `<path d="M${f(o[0])} ${f(o[1])}L${f(n[0] + (o[0] - n[0]) * 0.1)} ${f(n[1] + (o[1] - n[1]) * 0.1)}" stroke-width="1"/>`
}
for (let i = 0; i < 70; i++) {
    const u = R(0.05, 0.95)
    const ox = CX - OW + 2 * OW * u, ix = CX - IW + 2 * IW * u
    const s = R(0, 0.25), e = R(0.4, 1)
    sillChalk += `<path d="M${f(ix + (ox - ix) * s)} ${f(IB + (OB - IB) * s)}L${f(ix + (ox - ix) * e)} ${f(IB + (OB - IB) * e)}" stroke-width="${f(R(0.4, 0.8))}" opacity="${f(R(0.4, 0.9) * (1 - e * 0.4))}"/>`
}

const outerD = archPath(outer), innerD = archPath(inner)
const lj = poly([...pairs.filter(p => p[0] <= 0.5).map(p => p[1]), ...pairs.filter(p => p[0] <= 0.5).map(p => p[2]).reverse()])
const rj = poly([...pairs.filter(p => p[0] >= 0.5).map(p => p[1]), ...pairs.filter(p => p[0] >= 0.5).map(p => p[2]).reverse()])
const sill = poly([[CX - OW, OB], [CX + OW, OB], [CX + IW, IB], [CX - IW, IB]])

const fg = `<defs>
${tooth(`${P}-fa`, { seed: 41, bite: 0.5, rough: 0.5 })}
${tooth(`${P}-fb`, { seed: 47, bite: 0.6, rough: 0.45 })}
${tooth(`${P}-fs`, { seed: 53, bite: 0.4, rough: 0.6, blur: 1.1 })}
<filter id="${P}-cast" ${region}><feGaussianBlur stdDeviation="1.4"/></filter>
<filter id="${P}-core" ${region}><feGaussianBlur stdDeviation="1.1"/></filter>
<linearGradient id="${P}-lg" x1="${CX - OW}" x2="${CX - IW}" gradientUnits="userSpaceOnUse"><stop offset="0" stop-color="#2c2926"/><stop offset=".6" stop-color="#4a4641"/><stop offset="1" stop-color="#6e6862"/></linearGradient>
<linearGradient id="${P}-rg" x1="${CX + OW}" x2="${CX + IW}" gradientUnits="userSpaceOnUse"><stop offset="0" stop-color="#1b1917"/><stop offset=".6" stop-color="#36322f"/><stop offset="1" stop-color="#57524c"/></linearGradient>
<linearGradient id="${P}-sg" x1="0" y1="${OB}" x2="0" y2="${IB}" gradientUnits="userSpaceOnUse"><stop offset="0" stop-color="#3a3632"/><stop offset="1" stop-color="#8f8981"/></linearGradient>
</defs>
<g filter="url(#${P}-cast)" opacity=".6"><path d="${outerD}" fill="none" stroke="#151413" stroke-width="2.6"/></g>
<g filter="url(#${P}-fs)">
<path d="${lj}" fill="url(#${P}-lg)"/>
<path d="${rj}" fill="url(#${P}-rg)"/>
<path d="${sill}" fill="url(#${P}-sg)"/>
</g>
<g filter="url(#${P}-fa)" fill="none" stroke="#11100f" stroke-linecap="round">${jambDark}${jambJoints}</g>
<g filter="url(#${P}-fs)" fill="none" stroke="#fbfaf6" stroke-linecap="round">${jambChalk}${jambChalk}</g>
<g filter="url(#${P}-fb)" fill="none" stroke="#fbfaf6" stroke-linecap="round" opacity=".45">${jambChalk}</g>
<g filter="url(#${P}-fb)" fill="none" stroke="#fbfaf6" stroke-linecap="round">${sillChalk}${jambLit}</g>
<g filter="url(#${P}-fa)" fill="none" stroke-linejoin="round" stroke-linecap="round">
<path d="${outerD}" stroke="#141312" stroke-width="1.5"/>
<path d="${poly(pairs.filter(p => p[0] <= 0.42).map(p => [p[1][0] - 1.1, p[1][1]]), false)}" stroke="#f3f1ec" stroke-width=".9" opacity=".75"/>
</g>
<g filter="url(#${P}-core)" opacity=".9"><path d="${innerD}" fill="#fff" stroke="#fff" stroke-width="2"/></g>
<g filter="url(#${P}-fb)"><path d="${innerD}" fill="#fff" stroke="#fff" stroke-width=".8"/></g>
<path d="${innerD}" fill="#fff"/>`

const mono = `<path fill-rule="evenodd" d="${outerD}${archPath(arch(OW - 2.6, OA + 3.4, OB - 2.6))}"/>
<path d="${innerD}"/>
<path d="${poly([[CX - OW + 2.6, OB - 2.6], [CX + OW - 2.6, OB - 2.6], [CX + IW + 1.2, IB + 2.2], [CX - IW - 1.2, IB + 2.2]])}"/>`

ICONS.add({
    slug: P,
    name: 'Anchorhold',
    note: 'Anchorites were walled in by their own vow and saw the world through one slit; during the lock the timer is your only slit.',
    style: 'Charcoal and white chalk on toothy limestone-grey paper · charcoal greys, paper white · one lancet arrow slit cut deep into an ashlar wall',
    bg, fg, mono,
})
})()
