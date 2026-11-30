;(() => {
const { f, seeded, poly, smooth } = ICONS.helpers
const S = 'velvet-rope'
const rnd = seeded(41)

const INK = '#140b05'
const BR = { rim: '#4e300c', dark: '#8a5c18', mid: '#c48e2c', light: '#eac35c', hi: '#fff3c0', refl: '#a3742a', shade: '#3a2206' }
const VEL = { ink: '#021a22', deep: '#04313f', dark: '#075063', mid: '#0d6e82', light: '#1a909d', sheen: '#4cc0bd', rim: '#a8eadc' }
const WALL = 63

const PROFILE = [
    [2.9, 1.4], [3.6, 3.2], [5.2, 3.2], [5.8, 2.4], [6.5, 2.7], [9.7, 2.7], [10.3, 3.4], [11.5, 3.4], [12.1, 2.55],
    [32.7, 2.55], [33.3, 3.3], [34.6, 3.3], [35.2, 2.7], [36.9, 3.4], [38.3, 5.4], [39.4, 6.3], [39.9, 6.6], [41.7, 6.6],
]
const ELL = 1.5
const BALL = 3.35
const BANDS = [
    [-1, -0.8, BR.dark], [-0.8, -0.52, BR.mid], [-0.52, -0.18, BR.light], [-0.4, -0.26, BR.hi],
    [-0.18, 0.2, BR.mid], [0.2, 0.6, BR.dark], [0.6, 0.86, BR.rim], [0.86, 1, BR.refl],
]

const dots = (n, place, color, rmin, rmax, op = 1) => {
    let s = ''
    for (let i = 0; i < n; i++) {
        const p = place()
        if (!p) continue
        s += `<circle cx="${f(p[0])}" cy="${f(p[1])}" r="${f(rmin + rnd() * (rmax - rmin))}"/>`
    }
    return `<g fill="${color}" opacity="${op}">${s}</g>`
}

const makePost = (cx, by, s) => {
    const top = by - (PROFILE[PROFILE.length - 1][0] + ELL) * s
    const Y = (ly) => top + ly * s
    const hwAt = (ly) => {
        for (let i = 1; i < PROFILE.length; i++) {
            const [y0, w0] = PROFILE[i - 1], [y1, w1] = PROFILE[i]
            if (ly <= y1) return (w0 + (w1 - w0) * (ly - y0) / (y1 - y0)) * s
        }
        return PROFILE[PROFILE.length - 1][1] * s
    }
    const L0 = PROFILE[0][0], LB = PROFILE[PROFILE.length - 1][0]
    const band = (a, b) => {
        const pts = []
        PROFILE.forEach(([y, w]) => pts.push([cx + w * s * a, Y(y)]))
        const wb = PROFILE[PROFILE.length - 1][1] * s
        for (let i = 0; i <= 10; i++) {
            const t = a + (b - a) * i / 10
            pts.push([cx + wb * t, Y(LB) + ELL * s * Math.sqrt(Math.max(0, 1 - t * t))])
        }
        for (let i = PROFILE.length - 1; i >= 0; i--) pts.push([cx + PROFILE[i][1] * s * b, Y(PROFILE[i][0])])
        return poly(pts)
    }
    const outline = band(-1, 1)
    const bc = top, br = BALL * s
    const stip = dots(Math.round(700 * s), () => {
        const ly = L0 + rnd() * (LB - L0), t = -1 + rnd() * 2
        const want = t < -0.82 ? 0.5 : t > 0.05 ? Math.min(1, (t - 0.05) * 1.7) : 0
        return rnd() < want ? [cx + hwAt(ly) * t * 0.96, Y(ly)] : null
    }, BR.shade, 0.12 * s, 0.24 * s, 0.9)
    const gild = dots(Math.round(300 * s), () => {
        const ly = L0 + rnd() * (LB - L0), t = -0.85 + rnd() * 1.1
        return rnd() < Math.max(0, 0.5 - Math.abs(t + 0.36) * 2.6) ? [cx + hwAt(ly) * t, Y(ly)] : null
    }, '#fff6d0', 0.07 * s, 0.14 * s, 0.6)
    const emboss = (ly, w) => {
        const y = Y(ly), hw = hwAt(ly + 0.05)
        return `<path d="M${f(cx - hw)} ${f(y - 0.15 * s)}Q${f(cx)} ${f(y + 0.7 * s)} ${f(cx + hw)} ${f(y - 0.15 * s)}" fill="none" stroke="${BR.hi}" stroke-width="${f(0.45 * s)}"/>
<path d="M${f(cx - hw)} ${f(y + w * s)}Q${f(cx)} ${f(y + (w + 0.85) * s)} ${f(cx + hw)} ${f(y + w * s)}" fill="none" stroke="${BR.rim}" stroke-width="${f(0.5 * s)}"/>`
    }
    const collars = [[3.6, 1.6], [10.3, 1.2], [33.3, 1.3]].map(([a, w]) => emboss(a, w)).join('')
    const bY = Y(39.9), bW = 6.6 * s, bR = 1.25 * s
    const baseTop = `<ellipse cx="${f(cx)}" cy="${f(bY)}" rx="${f(bW)}" ry="${f(bR)}" fill="${BR.light}"/>
<path d="M${f(cx - bW * 0.9)} ${f(bY - bR * 0.1)}A${f(bW * 0.9)} ${f(bR * 0.8)} 0 0 1 ${f(cx + bW * 0.15)} ${f(bY - bR * 0.78)}" fill="none" stroke="${BR.hi}" stroke-width="${f(0.5 * s)}" stroke-linecap="round"/>
<path d="M${f(cx - bW)} ${f(bY)}A${f(bW)} ${f(bR)} 0 0 0 ${f(cx + bW)} ${f(bY)}" fill="none" stroke="${BR.rim}" stroke-width="${f(0.45 * s)}"/>`
    const beads = Array.from({ length: 13 }, (_, i) => {
        const t = -0.92 + i * 0.153, x = cx + bW * t, y = bY + bR * Math.sqrt(1 - t * t) + 0.8 * s
        return `<circle cx="${f(x)}" cy="${f(y)}" r="${f(0.42 * s)}" fill="${t < 0.25 ? BR.light : BR.dark}" stroke="${BR.rim}" stroke-width="${f(0.16 * s)}"/><circle cx="${f(x - 0.13 * s)}" cy="${f(y - 0.14 * s)}" r="${f(0.14 * s)}" fill="${BR.hi}"/>`
    }).join('')
    const flutes = Array.from({ length: 9 }, (_, i) => {
        const t = -0.8 + i * 0.2
        const x0 = cx + 3.4 * s * t * 0.75, y0 = Y(36.9), x1 = cx + bW * t * 0.92, y1 = bY + bR * Math.sqrt(1 - t * t) * 0.9
        return `<path d="M${f(x0)} ${f(y0)}Q${f(x0 + (x1 - x0) * 0.25)} ${f(y0 + (y1 - y0) * 0.75)} ${f(x1)} ${f(y1)}" fill="none" stroke="${t < -0.1 ? BR.hi : BR.rim}" stroke-width="${f(0.28 * s)}" opacity="${t < -0.1 ? 0.8 : 0.7}"/>`
    }).join('')
    const ball = `<circle cx="${f(cx)}" cy="${f(bc)}" r="${f(br)}" fill="${BR.mid}"/>
<path d="M${f(cx - br * 0.2)} ${f(bc - br)}A${f(br)} ${f(br)} 0 0 1 ${f(cx + br * 0.7)} ${f(bc + br * 0.71)}A${f(br * 1.15)} ${f(br * 1.15)} 0 0 0 ${f(cx - br * 0.2)} ${f(bc - br)}Z" fill="${BR.dark}"/>
<path d="M${f(cx + br * 0.92)} ${f(bc + br * 0.3)}A${f(br)} ${f(br)} 0 0 1 ${f(cx - br * 0.3)} ${f(bc + br * 0.95)}" fill="none" stroke="${BR.refl}" stroke-width="${f(0.55 * s)}"/>
<ellipse cx="${f(cx - br * 0.32)}" cy="${f(bc - br * 0.33)}" rx="${f(br * 0.42)}" ry="${f(br * 0.32)}" fill="${BR.light}" transform="rotate(-35 ${f(cx - br * 0.32)} ${f(bc - br * 0.33)})"/>
<ellipse cx="${f(cx - br * 0.4)}" cy="${f(bc - br * 0.42)}" rx="${f(br * 0.19)}" ry="${f(br * 0.13)}" fill="#fff"/>
${dots(Math.round(90 * s), () => { const a = rnd() * Math.PI * 2, r = Math.sqrt(rnd()) * br * 0.95, x = Math.cos(a) * r, y = Math.sin(a) * r; return rnd() < Math.max(0, (x + y) / (br * 1.3)) ? [cx + x, bc + y] : null }, BR.shade, 0.11 * s, 0.22 * s, 0.9)}
<circle cx="${f(cx)}" cy="${f(bc)}" r="${f(br)}" fill="none" stroke="${INK}" stroke-width="${f(0.45 * s)}"/>`
    const body = `<g>${BANDS.map(([a, b, c]) => `<path d="${band(a, b)}" fill="${c}"/>`).join('')}${stip}${gild}${collars}${flutes}${baseTop}${beads}
<path d="M${f(cx - hwAt(13) + 0.4 * s)} ${f(Y(13))}V${f(Y(32))}" stroke="${BR.hi}" stroke-width="${f(0.3 * s)}" opacity=".8"/>
<path d="${outline}" fill="none" stroke="${INK}" stroke-width="${f(0.5 * s)}" stroke-linejoin="round"/></g>${ball}`
    return { cx, by, s, top, Y, hwAt, outline, body, bc, br, bW, bR }
}

const far = makePost(32.5, 71, 0.86)
const near = makePost(68.5, 81, 1.2)

const ringPos = (p, side, ly) => ({ x: p.cx + side * (p.hwAt(ly) + 1.5 * p.s), y: p.Y(ly) })
const ring = (p, side, ly) => {
    const { x, y } = ringPos(p, side, ly)
    const s = p.s, ex = p.cx + side * p.hwAt(ly) * 0.6
    return `<path d="M${f(ex)} ${f(y)}H${f(x - side * 1.1 * s)}" stroke="${INK}" stroke-width="${f(1.5 * s)}"/><path d="M${f(ex)} ${f(y)}H${f(x - side * 1.1 * s)}" stroke="${BR.mid}" stroke-width="${f(0.7 * s)}"/><path d="M${f(ex)} ${f(y - 0.2 * s)}H${f(x - side * 1.1 * s)}" stroke="${BR.hi}" stroke-width="${f(0.25 * s)}"/>
<ellipse cx="${f(x)}" cy="${f(y)}" rx="${f(1.35 * s)}" ry="${f(1.8 * s)}" fill="none" stroke="${INK}" stroke-width="${f(1.4 * s)}"/>
<ellipse cx="${f(x)}" cy="${f(y)}" rx="${f(1.35 * s)}" ry="${f(1.8 * s)}" fill="none" stroke="${BR.mid}" stroke-width="${f(0.8 * s)}"/>
<path d="M${f(x - 1.15 * s)} ${f(y - 0.7 * s)}A${f(1.35 * s)} ${f(1.8 * s)} 0 0 1 ${f(x + 0.3 * s)} ${f(y - 1.75 * s)}" fill="none" stroke="${BR.hi}" stroke-width="${f(0.35 * s)}" stroke-linecap="round"/>`
}
const RL = 10.9
const RF = ringPos(far, 1, RL), RN = ringPos(near, -1, RL)

const A = [RF.x + 1.4, RF.y + 3.4], B = [RN.x - 1.9, RN.y + 3.8]
const N = 40
const cat = []
{
    const P = [A, [A[0] + 0.6, A[1] + 21], [B[0] - 1, B[1] + 22], B]
    for (let i = 0; i <= N; i++) {
        const t = i / N, u = 1 - t
        const w = [u * u * u, 3 * u * u * t, 3 * u * t * t, t * t * t]
        cat.push([0, 1].map((k) => w.reduce((acc, wi, j) => acc + wi * P[j][k], 0)))
    }
}
const HW0 = 3.1, HW1 = 4.5
const hwR = (i) => HW0 + (HW1 - HW0) * Math.pow(i / N, 0.9)
const nrm = cat.map((_, i) => {
    const a = cat[Math.max(0, i - 1)], b = cat[Math.min(N, i + 1)]
    const tx = b[0] - a[0], ty = b[1] - a[1], l = Math.hypot(tx, ty)
    return [-ty / l, tx / l]
})
const at = (i, o) => [cat[i][0] + nrm[i][0] * o * hwR(i), cat[i][1] + nrm[i][1] * o * hwR(i)]
const FL = 7.2
const walk = (from, step, len) => { let i = from, d = 0; while (d < len) { d += Math.hypot(cat[i + step][0] - cat[i][0], cat[i + step][1] - cat[i][1]); i += step } return i }
const FI = walk(0, 1, FL * 0.86 * 1.05), NI = walk(N, -1, FL * 1.1)
const strip = (o1, o2, i0 = FI - 1, i1 = NI + 1) => {
    const a = [], b = []
    for (let i = i0; i <= i1; i++) { a.push(at(i, o1)); b.push(at(i, o2)) }
    return 'M' + smooth(a).slice(1) + 'L' + smooth(b.reverse()).slice(1) + 'Z'
}
const ropeOutline = strip(-1, 1)
const ropeBands = [
    [-1, 1, VEL.mid],
    [-1, -0.62, VEL.light], [-0.92, -0.74, VEL.sheen], [-0.86, -0.8, VEL.rim],
    [-0.35, 0.35, VEL.dark],
    [0.42, 1, VEL.deep], [0.76, 0.86, VEL.mid], [0.86, 0.93, VEL.light], [0.93, 1, VEL.ink],
].map(([a, b, c]) => `<path d="${strip(a, b)}" fill="${c}"/>`).join('')

const along = (pick) => () => {
    const i = Math.floor(rnd() * N), t = rnd()
    const o = pick()
    if (o === null) return null
    const p0 = at(i, o), p1 = at(i + 1, o)
    return [p0[0] + (p1[0] - p0[0]) * t, p0[1] + (p1[1] - p0[1]) * t]
}
const ropeStipple = dots(950, along(() => {
    const o = -1 + rnd() * 2
    const w = Math.max(0, 0.3 - Math.abs(o) * 1.2) + (o > 0.25 ? Math.min(1, (o - 0.25) * 1.6) : 0)
    return rnd() < w ? o : null
}), VEL.ink, 0.1, 0.21, 0.85)
const ropeNap = dots(380, along(() => {
    const o = -1 + rnd() * 2
    const d = Math.min(Math.abs(o + 0.7) * 1.3, Math.abs(o - 0.62) * 2.2)
    return rnd() < Math.max(0, 0.8 - d * 3) ? o : null
}), '#9fe6db', 0.07, 0.15, 0.6)

const tAng = (i) => {
    const a = cat[Math.max(0, i - 1)], b = cat[Math.min(N, i + 1)]
    return Math.atan2(b[1] - a[1], b[0] - a[0]) * 180 / Math.PI
}
const ferrule = (i, dir, s) => {
    const [x, y] = cat[i]
    const ang = tAng(i) + (dir < 0 ? 180 : 0)
    const L = FL * s, H = (dir < 0 ? HW1 : HW0) + 0.35 * s
    return `<g transform="translate(${f(x)} ${f(y)}) rotate(${f(ang)})">
<path d="M${f(-L * 0.15)} ${f(-H)}H${f(L * 0.55)}Q${f(L)} ${f(-H * 0.75)} ${f(L)} 0Q${f(L)} ${f(H * 0.75)} ${f(L * 0.55)} ${f(H)}H${f(-L * 0.15)}Z" fill="${BR.mid}"/>
<path d="M${f(-L * 0.15)} ${f(-H)}H${f(L * 0.55)}Q${f(L * 0.85)} ${f(-H * 0.85)} ${f(L * 0.95)} ${f(-H * 0.45)}H${f(-L * 0.15)}Z" fill="${BR.light}"/>
<path d="M${f(-L * 0.15)} ${f(-H * 0.72)}H${f(L * 0.62)}" stroke="${BR.hi}" stroke-width="${f(0.45 * s)}"/>
<path d="M${f(-L * 0.15)} ${f(H * 0.35)}H${f(L * 0.8)}Q${f(L)} ${f(H * 0.5)} ${f(L * 0.55)} ${f(H)}H${f(-L * 0.15)}Z" fill="${BR.dark}"/>
<path d="M${f(-L * 0.15)} ${f(H * 0.78)}H${f(L * 0.55)}" stroke="${BR.rim}" stroke-width="${f(0.5 * s)}"/>
${[0.1, 0.26, 0.42].map((u) => `<path d="M${f(L * u)} ${f(-H)}V${f(H)}" stroke="${BR.rim}" stroke-width="${f(0.35 * s)}"/><path d="M${f(L * u - 0.4 * s)} ${f(-H)}V${f(H * 0.2)}" stroke="${BR.hi}" stroke-width="${f(0.25 * s)}"/>`).join('')}
<path d="M${f(-L * 0.15)} ${f(-H)}H${f(L * 0.55)}Q${f(L)} ${f(-H * 0.75)} ${f(L)} 0Q${f(L)} ${f(H * 0.75)} ${f(L * 0.55)} ${f(H)}H${f(-L * 0.15)}Z" fill="none" stroke="${INK}" stroke-width="${f(0.5 * s)}" stroke-linejoin="round"/>
</g>`
}
const tipOf = (i, dir, s) => {
    const a = (tAng(i) + (dir < 0 ? 180 : 0)) * Math.PI / 180
    const L = FL * s
    return [cat[i][0] + Math.cos(a) * L, cat[i][1] + Math.sin(a) * L]
}
const hookPath = (tip, r, side) => `M${f(tip[0])} ${f(tip[1])}C${f(tip[0])} ${f(tip[1] - 2.2)} ${f(r.x - side * 2.2)} ${f(r.y - 2.6)} ${f(r.x - side * 0.2)} ${f(r.y - 1.5)}`
const hook = (tip, r, side, s) => {
    const d = hookPath(tip, r, side)
    return `<path d="${d}" fill="none" stroke="${INK}" stroke-width="${f(2.3 * s)}" stroke-linecap="round"/>
<path d="${d}" fill="none" stroke="${BR.mid}" stroke-width="${f(1.3 * s)}" stroke-linecap="round"/>
<path d="${d}" fill="none" stroke="${BR.hi}" stroke-width="${f(0.35 * s)}" stroke-linecap="round" transform="translate(${f(-0.25 * s)} ${f(-0.25 * s)})"/>`
}
const tipF = tipOf(FI, -1, far.s * 1.05), tipN = tipOf(NI, 1, 1.1)

const castShadow = (p, len) => `<ellipse cx="${f(p.cx + p.bW * 0.6)}" cy="${f(p.by + 0.2)}" rx="${f(p.bW * 1.35 + len)}" ry="${f(p.bR * 1.5)}" fill="#050201" opacity=".85"/>`

let wall = ''
{
    const step = 9
    for (let row = -1; row < 9; row++) {
        for (let col = -1; col < 14; col++) {
            const x = col * step + (row % 2 ? step / 2 : 0), y = row * step * 0.9
            if (y > WALL + 2) continue
            wall += `<path d="M${f(x)} ${f(y - 2.6)}C${f(x + 1.7)} ${f(y - 1)} ${f(x + 1.7)} ${f(y + 1)} ${f(x)} ${f(y + 2.6)}C${f(x - 1.7)} ${f(y + 1)} ${f(x - 1.7)} ${f(y - 1)} ${f(x)} ${f(y - 2.6)}Z"/>`
            wall += `<circle cx="${f(x + step / 2)}" cy="${f(y + step * 0.45)}" r=".5"/>`
        }
    }
}
const vignette = dots(2800, () => {
    const x = rnd() * 108, y = rnd() * 108
    const d = Math.hypot((x - 54) / 1.1, (y - 52)) / 40
    return rnd() < Math.max(0, d - 0.5) * 1.5 ? [x, y] : null
}, '#000', 0.16, 0.34, 0.75)
const floorDots = dots(900, () => {
    const x = rnd() * 108, y = WALL + rnd() * (108 - WALL)
    return rnd() < 0.2 + (y - WALL) / 60 ? [x, y] : null
}, '#080402', 0.15, 0.32, 0.8)
const glow = dots(900, () => {
    const a = rnd() * Math.PI * 2, r = Math.pow(rnd(), 0.6) * 32
    const x = 52 + Math.cos(a) * r * 1.2, y = 46 + Math.sin(a) * r * 0.9
    return rnd() < (1 - r / 32) * 0.85 ? [x, y] : null
}, '#6b4720', 0.14, 0.3, 0.55)
const VP = [54, 20]
const boards = Array.from({ length: 17 }, (_, i) => {
    const x = -70 + i * 16
    const t = (WALL + 0.8 - VP[1]) / (140 - VP[1])
    return `<path d="M${f(VP[0] + (x - VP[0]) * t)} ${f(WALL + 0.8)}L${f(x)} 140"/>`
}).join('')
const seams = [68, 75, 85, 99].map((y) => `<path d="M0 ${y}H108"/>`).join('')

const monoPost = (p) => `<path d="${p.outline}"/><circle cx="${f(p.cx)}" cy="${f(p.bc)}" r="${f(p.br)}"/><ellipse cx="${f(p.cx)}" cy="${f(p.Y(39.9))}" rx="${f(p.bW)}" ry="${f(p.bR)}"/>`
const monoRing = (r, s) => `<ellipse cx="${f(r.x)}" cy="${f(r.y)}" rx="${f(1.35 * s)}" ry="${f(1.8 * s)}" fill="none" stroke="#000" stroke-width="${f(1.3 * s)}"/>`
const monoFerrule = (i, dir, s) => {
    const [x, y] = cat[i]
    const ang = tAng(i) + (dir < 0 ? 180 : 0)
    const L = FL * s, H = (dir < 0 ? HW1 : HW0) + 0.35 * s
    return `<g transform="translate(${f(x)} ${f(y)}) rotate(${f(ang)})"><path d="M${f(-L * 0.15)} ${f(-H)}H${f(L * 0.55)}Q${f(L)} ${f(-H * 0.75)} ${f(L)} 0Q${f(L)} ${f(H * 0.75)} ${f(L * 0.55)} ${f(H)}H${f(-L * 0.15)}Z"/></g>`
}

ICONS.add({
    slug: S,
    name: 'Cordon',
    note: 'A velvet rope stops nobody physically: it is a rule you keep because you agreed to it.',
    style: 'Victorian chromolithograph · peacock-blue velvet, polished brass, warm black · two stanchions in three-quarter view, soft catenary swag',
    bg: `<rect width="108" height="108" fill="#1c120a"/>
${glow}
<g fill="#2a1b0f">${wall}</g>
<rect y="${WALL}" width="108" height="${f(108 - WALL)}" fill="#2b190d"/>
<g stroke="#1a0e06" stroke-width=".45">${boards}</g>
<g stroke="#20130a" stroke-width=".3">${seams}</g>
<rect y="${f(WALL - 3.2)}" width="108" height="3.2" fill="#24160c"/>
<path d="M0 ${f(WALL - 3.2)}H108" stroke="#6e4c22" stroke-width=".45"/>
<path d="M0 ${WALL}H108" stroke="#0a0502" stroke-width=".7"/>
<path d="M0 ${f(WALL + 0.7)}H108" stroke="#5a3d1c" stroke-width=".3"/>
${floorDots}${vignette}`,
    fg: `${castShadow(far, 3)}${castShadow(near, 5)}
${far.body}${ring(far, 1, RL)}
${near.body}${ring(near, -1, RL)}
<path d="${ropeOutline}" fill="#000" opacity=".3" transform="translate(2.4 9)"/>
<path d="${ropeOutline}" fill="${VEL.mid}"/>
${ropeBands}${ropeStipple}${ropeNap}
<path d="${ropeOutline}" fill="none" stroke="${INK}" stroke-width=".6" stroke-linejoin="round"/>
${hook(tipF, RF, -1, far.s)}${hook(tipN, RN, 1, near.s)}
${ferrule(FI, -1, far.s * 1.05)}${ferrule(NI, 1, 1.1)}`,
    mono: `<defs><mask id="${S}-mcut" maskUnits="userSpaceOnUse" x="0" y="0" width="108" height="108"><rect width="108" height="108" fill="#fff"/><path d="${ropeOutline}" fill="#000" stroke="#000" stroke-width="2.4" stroke-linejoin="round"/>${monoFerrule(FI, -1, far.s * 1.05).replace('<path ', '<path stroke="#000" stroke-width="2.4" ')}${monoFerrule(NI, 1, 1.1).replace('<path ', '<path stroke="#000" stroke-width="2.4" ')}</mask></defs>
<g opacity=".38"><ellipse cx="${f(far.cx + far.bW * 0.7)}" cy="${f(far.by + 0.4)}" rx="${f(far.bW * 1.5 + 2)}" ry="${f(far.bR * 1.2)}"/><ellipse cx="${f(near.cx + near.bW * 0.7)}" cy="${f(near.by + 0.4)}" rx="${f(near.bW * 1.5 + 3)}" ry="${f(near.bR * 1.2)}"/></g>
<g mask="url(#${S}-mcut)">${monoPost(far)}${monoPost(near)}${monoRing(RF, far.s)}${monoRing(RN, near.s)}</g>
<path d="${ropeOutline}"/>
<path d="${hookPath(tipF, RF, -1)}" fill="none" stroke="#000" stroke-width="${f(1.9 * far.s)}" stroke-linecap="round"/>
<path d="${hookPath(tipN, RN, 1)}" fill="none" stroke="#000" stroke-width="${f(1.9 * near.s)}" stroke-linecap="round"/>
${monoFerrule(FI, -1, far.s * 1.05)}${monoFerrule(NI, 1, 1.1)}`,
})
})()
