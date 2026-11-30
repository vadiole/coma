;(() => {
const f = (n) => +n.toFixed(2)
const seeded = (seed) => () => {
    seed = (seed + 0x6d2b79f5) | 0
    let t = Math.imul(seed ^ (seed >>> 15), 1 | seed)
    t = (t + Math.imul(t ^ (t >>> 7), 61 | t)) ^ t
    return ((t ^ (t >>> 14)) >>> 0) / 4294967296
}

const COMMAS = {
    regular: 'M0 -1A1 1 0 0 1 1 0C1 1.3 .45 2.35 -.8 2.95L-.95 2.75C-.1 2.2 .25 1.6 .15 .99A1 1 0 1 1 0 -1Z',
    thin: 'M0 -1A1 1 0 0 1 1 0C1 1.3 .45 2.35 -.8 2.95L-.86 2.86C.2 2.2 .75 1.4 .68 .73A1 1 0 1 1 0 -1Z',
    fat: 'M0 -1A1 1 0 0 1 1 0C1 1.1 .6 1.9 -.35 2.35C-.6 2.45 -.78 2.2 -.55 2.03C-.1 1.7 .1 1.3 .05 1A1 1 0 1 1 0 -1Z',
}
function comma(x, y, r, { v = 'regular', rot = 0 } = {}) {
    const t = COMMAS[v].match(/[MACLZ]|-?(?:\d+\.?\d*|\.\d+)/g)
    const c = Math.cos((rot * Math.PI) / 180)
    const s = Math.sin((rot * Math.PI) / 180)
    const P = (px, py) => `${f(x + r * (px * c - py * s))} ${f(y + r * (px * s + py * c))}`
    let out = ''
    let i = 0
    while (i < t.length) {
        const cmd = t[i++]
        if (cmd === 'Z') {
            out += 'Z'
            continue
        }
        if (cmd === 'A') {
            const a = t.slice(i, i + 7).map(Number)
            i += 7
            out += `A${f(a[0] * r)} ${f(a[1] * r)} 0 ${a[3]} ${a[4]} ${P(a[5], a[6])}`
            continue
        }
        const n = cmd === 'C' ? 6 : 2
        const a = t.slice(i, i + n).map(Number)
        i += n
        const pairs = []
        for (let j = 0; j < n; j += 2) pairs.push(P(a[j], a[j + 1]))
        out += cmd + pairs.join(' ')
    }
    return out
}

function cookie(cx, cy, R, { n = 9, d = 0.07, rot = 0 } = {}) {
    let out = ''
    for (let i = 0; i < 240; i++) {
        const a = (i / 240) * Math.PI * 2
        const r = R * (1 - d + d * Math.cos(n * a))
        const b = a + (rot * Math.PI) / 180
        out += (i ? 'L' : 'M') + f(cx + r * Math.cos(b)) + ' ' + f(cy + r * Math.sin(b))
    }
    return out + 'Z'
}

const grain = (id, { freq = 0.9, dark = 0.1, light = 0.06, seed = 2 } = {}) => `
<filter id="${id}d" x="0" y="0" width="100%" height="100%"><feTurbulence type="fractalNoise" baseFrequency="${freq}" numOctaves="2" seed="${seed}" stitchTiles="stitch"/><feColorMatrix values="0 0 0 0 0 0 0 0 0 0 0 0 0 0 0 ${2 * dark} 0 0 0 ${-dark}"/></filter>
<filter id="${id}l" x="0" y="0" width="100%" height="100%"><feTurbulence type="fractalNoise" baseFrequency="${freq}" numOctaves="2" seed="${seed + 5}" stitchTiles="stitch"/><feColorMatrix values="0 0 0 0 1 0 0 0 0 1 0 0 0 0 1 ${2 * light} 0 0 0 ${-light}"/></filter>
<rect width="108" height="108" filter="url(#${id}d)"/><rect width="108" height="108" filter="url(#${id}l)"/>`

const bump = (id, { blur = 3, scale = 5, exp = 18, spec = 0.7, light = [24, 14, 60], color = '#fff' } = {}) => `
<filter id="${id}" x="-15%" y="-15%" width="130%" height="130%" color-interpolation-filters="sRGB">
<feGaussianBlur in="SourceAlpha" stdDeviation="${blur}" result="b"/>
<feSpecularLighting in="b" surfaceScale="${scale}" specularConstant="${spec}" specularExponent="${exp}" lighting-color="${color}" result="s"><fePointLight x="${light[0]}" y="${light[1]}" z="${light[2]}"/></feSpecularLighting>
<feComposite in="s" in2="SourceAlpha" operator="in" result="s2"/>
<feComposite in="SourceGraphic" in2="s2" operator="arithmetic" k1="0" k2="1" k3="1" k4="0"/></filter>`

const inner = (id, { dx = 1.5, dy = 2, blur = 2, color = '#000', opacity = 0.35 } = {}) => `
<filter id="${id}" x="-15%" y="-15%" width="130%" height="130%">
<feOffset in="SourceAlpha" dx="${dx}" dy="${dy}"/><feGaussianBlur stdDeviation="${blur}" result="o"/>
<feComposite in="SourceAlpha" in2="o" operator="out" result="i"/>
<feFlood flood-color="${color}" flood-opacity="${opacity}"/><feComposite in2="i" operator="in" result="sh"/>
<feMerge><feMergeNode in="SourceGraphic"/><feMergeNode in="sh"/></feMerge></filter>`

const poly = (points) => points.map(([x, y], i) => (i ? 'L' : 'M') + f(x) + ' ' + f(y)).join('')
const smooth = (points, closed = false) => {
    const p = points
    const n = p.length
    let d = `M${f(p[0][0])} ${f(p[0][1])}`
    const at = (i) => p[closed ? (i + n) % n : Math.max(0, Math.min(n - 1, i))]
    const last = closed ? n : n - 1
    for (let i = 0; i < last; i++) {
        const p0 = at(i - 1), p1 = at(i), p2 = at(i + 1), p3 = at(i + 2)
        d += `C${f(p1[0] + (p2[0] - p0[0]) / 6)} ${f(p1[1] + (p2[1] - p0[1]) / 6)} ${f(p2[0] - (p3[0] - p1[0]) / 6)} ${f(p2[1] - (p3[1] - p1[1]) / 6)} ${f(p2[0])} ${f(p2[1])}`
    }
    return d + (closed ? 'Z' : '')
}

const icons = []
const add = (icon) => icons.push(icon)

// 1 Sumi
{
    const d = comma(53, 41.5, 12.5)
    add({
        id: 'sumi', name: 'Sumi', note: 'One wet brushstroke of ink: the pause written by hand, on rice paper.',
        bg: `<defs><radialGradient id="p" cx=".42" cy=".36" r=".8"><stop offset="0" stop-color="#f7f1e3"/><stop offset=".7" stop-color="#ece2cc"/><stop offset="1" stop-color="#dccdaf"/></radialGradient>
<filter id="fib" x="0" y="0" width="100%" height="100%"><feTurbulence type="fractalNoise" baseFrequency="0.015 0.6" numOctaves="3" seed="9"/><feColorMatrix values="0 0 0 0 .55 0 0 0 0 .47 0 0 0 0 .35 1.2 0 0 0 -.62"/></filter></defs>
<rect width="108" height="108" fill="url(#p)"/><rect width="108" height="108" filter="url(#fib)" opacity=".5"/>${grain('g', { dark: 0.07, light: 0.08 })}`,
        fg: `<defs><filter id="rough" x="-25%" y="-25%" width="150%" height="150%"><feTurbulence type="fractalNoise" baseFrequency="0.55" numOctaves="2" seed="4"/><feDisplacementMap in="SourceGraphic" scale="1.2" xChannelSelector="R" yChannelSelector="G"/></filter>
<filter id="bleed" x="-30%" y="-30%" width="160%" height="160%"><feGaussianBlur stdDeviation="1.3"/></filter>
<radialGradient id="pool" cx=".42" cy=".3" r=".5"><stop offset="0" stop-color="#000"/><stop offset="1" stop-color="#1c1814" stop-opacity="0"/></radialGradient>
<clipPath id="c"><path d="${d}"/></clipPath></defs>
<g filter="url(#bleed)" opacity=".22"><path d="${d}" fill="#3a2f25" transform="translate(.3 .5)"/></g>
<g filter="url(#rough)"><path d="${d}" fill="#1a1612"/>
<g clip-path="url(#c)">
<g fill="none" stroke="#efe6d2" stroke-linecap="round"><path d="M62 58C60.5 67 55 74 46.5 79" stroke-width=".55" opacity=".55"/><path d="M60.4 63.5C58.5 70 53.5 75 47.5 78" stroke-width=".4" opacity=".45"/><path d="M63.6 52C63.4 58 62 62 60 65.5" stroke-width=".35" opacity=".4"/><path d="M58 68C55.5 72.5 51.5 76 47 78.5" stroke-width=".3" opacity=".5"/></g></g></g>
<g fill="#1a1612" filter="url(#rough)"><circle cx="69.5" cy="35" r=".9"/><circle cx="71.4" cy="38.6" r=".45"/><circle cx="38" cy="62" r=".4"/></g>`,
        mono: `<path d="${comma(53, 41.5, 12.5)}" fill="currentColor"/>`,
    })
}

// 2 Didone
{
    const d = comma(57, 39.5, 14.5, { v: 'thin' })
    add({
        id: 'didone', name: 'Didone', note: 'A hairline Didone comma set like a magazine cover: the word as punctuation, nothing else.',
        bg: `<defs><linearGradient id="k" x1="0" y1="0" x2="1" y2="1"><stop offset="0" stop-color="#2a40e0"/><stop offset=".55" stop-color="#1a2cc0"/><stop offset="1" stop-color="#0e1a86"/></linearGradient>
<radialGradient id="h" cx=".3" cy=".22" r=".6"><stop offset="0" stop-color="#7f8cff" stop-opacity=".35"/><stop offset="1" stop-color="#7f8cff" stop-opacity="0"/></radialGradient></defs>
<rect width="108" height="108" fill="url(#k)"/><rect width="108" height="108" fill="url(#h)"/>${grain('g', { dark: 0.08, light: 0.05, freq: 1.1 })}`,
        fg: `<defs><filter id="s" x="-20%" y="-20%" width="140%" height="140%"><feGaussianBlur stdDeviation=".7"/></filter>
<linearGradient id="ink" x1="0" y1="0" x2="0" y2="1"><stop offset="0" stop-color="#fffdf7"/><stop offset="1" stop-color="#ece6d6"/></linearGradient></defs>
<path d="${d}" fill="#070f55" opacity=".55" filter="url(#s)" transform="translate(.9 1.4)"/>
<path d="${d}" fill="url(#ink)"/>`,
        mono: `<path d="${comma(57, 39.5, 14.5, { v: 'thin' })}" fill="currentColor"/>`,
    })
}

// 3 Bauhaus
{
    const tail = 'M67 44A26 26 0 0 1 41 70L41 57A13 13 0 0 0 54 44Z'
    add({
        id: 'bauhaus', name: 'Bauhaus', note: 'A comma built from a circle and a quarter ring, in primaries on mustard: a pause as geometry.',
        bg: `<rect width="108" height="108" fill="#e8b42e"/><circle cx="28" cy="84" r="27" fill="#f1e5c9"/><rect x="63.5" y="62" width="9" height="9" fill="#2453a6"/>${grain('g', { dark: 0.08, light: 0.08, freq: 1.3 })}`,
        fg: `<path d="${tail}" fill="#141414"/><circle cx="54" cy="44" r="13" fill="#d8392b"/>`,
        mono: `<defs><mask id="m"><rect width="108" height="108" fill="#fff"/><circle cx="54" cy="44" r="15" fill="#000"/></mask></defs><path d="${tail}" fill="currentColor" mask="url(#m)"/><circle cx="54" cy="44" r="13" fill="currentColor"/>`,
    })
}

// 4 Pixel
{
    const MAP = ['...######...', '..########..', '.##########.', '.##########.', '.##########.', '.##########.', '..#########.', '...########.', '......#####.', '......####..', '.....####...', '....####....', '..####......', '.##.........']
    const N = 14, cell = 3.4, ox = 33.6, oy = 30.2
    const inside = (x, y) => y >= 0 && y < MAP.length && MAP[y][x] === '#'
    const pal = ['#0f380f', '#306230', '#8bac0f', '#9bbc0f']
    let px = ''
    let mono = ''
    const r = seeded(11)
    for (let y = 0; y < N; y++) for (let x = 0; x < 12; x++) {
        const X = ox + x * cell, Y = oy + y * cell
        if (inside(x, y)) {
            const hi = !inside(x - 1, y) || !inside(x, y - 1)
            const lo = !inside(x + 1, y) || !inside(x, y + 1)
            const c = hi && !lo ? 3 : lo && !hi ? 1 : hi && lo ? 2 : (x === 3 && y === 2) || (x === 2 && y === 3) ? 3 : 2
            px += `<rect x="${X}" y="${Y}" width="${cell}" height="${cell}" fill="${pal[c]}"/>`
            mono += `<rect x="${X}" y="${Y}" width="${cell + 0.05}" height="${cell + 0.05}"/>`
        } else {
            let near = false
            for (let dy = -1; dy <= 1; dy++) for (let dx = -1; dx <= 1; dx++) if (inside(x + dx, y + dy)) near = true
            if (near && (x + y) % 2 === 0) px += `<rect x="${X}" y="${Y}" width="${cell}" height="${cell}" fill="${pal[1]}"/>`
        }
    }
    let stars = ''
    for (let i = 0; i < 26; i++) {
        const x = Math.floor(r() * 30), y = Math.floor(r() * 30)
        const X = 1.5 + x * 3.5, Y = 1.5 + y * 3.5
        if ((X > 24 && X < 84 && Y > 22 && Y < 86) || X < 8 || Y < 8 || X > 96 || Y > 96) continue
        stars += `<rect x="${X}" y="${Y}" width="3.5" height="3.5" fill="${pal[r() > 0.7 ? 2 : 1]}"/>`
    }
    add({
        id: 'pixel', name: 'Pixel', note: 'An 8-bit comma moon on a handheld screen: the pause as a save point.',
        bg: `<defs><pattern id="sl" width="3.5" height="1.75" patternUnits="userSpaceOnUse"><rect width="3.5" height=".35" fill="#000" opacity=".18"/></pattern></defs><rect width="108" height="108" fill="${pal[0]}"/>${stars}`,
        fg: `${px}<rect width="108" height="108" fill="url(#sl)"/>`,
        mono: `<g fill="currentColor">${mono}</g>`,
    })
}

// 5 Fox
{
    const tail = 'M79 57C82 75 64 84 46 80C34 77 27 68 31 57C33 64 40 71 52 72C64 73 74 68 79 57Z'
    const tip = 'M31 57C29 64 33 72 41 77C38 71 37 64 37.5 59C35 58 33 57.5 31 57Z'
    const head = 'M28.5 51C33 44 41 39.5 49 40C57 40.5 61 46 59 52.5C56 58 45 58.5 28.5 51Z'
    add({
        id: 'fox', name: 'Fox', note: 'A fox asleep, curled tail over nose into a perfect comma: alive, warm, unbothered.',
        bg: `<defs><linearGradient id="sky" x1="0" y1="0" x2="0" y2="1"><stop offset="0" stop-color="#4a3a72"/><stop offset="1" stop-color="#271c42"/></linearGradient></defs>
<rect width="108" height="108" fill="url(#sky)"/><ellipse cx="55" cy="83" rx="30" ry="4.5" fill="#1b1330" opacity=".55"/>`,
        fg: `<ellipse cx="58" cy="58" rx="22" ry="17.5" fill="#e0712c"/>
<path d="M38 52C42 42 54 38 66 40C74 42 79 48 80 55C74 47 64 43 54 44C47 45 41 48 38 52Z" fill="#f39b53"/>
<path d="${tail}" fill="#f08a3c"/><path d="M79 57C82 75 64 84 46 80C55 80 68 76 75 66C77 63 78.5 60 79 57Z" fill="#c95a24"/>
<path d="${tip}" fill="#f6ede1"/>
<path d="M42.5 41.5L40.5 29.5L50.5 39Z" fill="#e0712c"/><path d="M43.4 39.5L42.2 32.5L48 38Z" fill="#3b2318"/>
<path d="M50 40L53.5 28.5L57.5 41.5Z" fill="#f08a3c"/><path d="M51.6 39.5L53.7 32L56 40.5Z" fill="#3b2318"/>
<path d="${head}" fill="#f39b53"/>
<path d="M28.5 51C36 53 45 54 54 53.5C50 57 40 57 28.5 51Z" fill="#f6ede1"/>
<path d="M40.5 46.8Q43.5 49 46.8 47" fill="none" stroke="#3b2318" stroke-width="1.1" stroke-linecap="round"/>
<circle cx="29" cy="50.8" r="1.5" fill="#2a1a12"/>`,
        mono: `<g fill="currentColor"><ellipse cx="58" cy="58" rx="22" ry="17.5"/><path d="${tail}"/><path d="M42.5 41.5L40.5 29.5L50.5 39Z"/><path d="M50 40L53.5 28.5L57.5 41.5Z"/><path d="${head}"/></g>
<g fill="none" stroke="#000" stroke-linecap="round" class="cut"><path d="M40.5 46.8Q43.5 49 46.8 47" stroke-width="1.6"/><path d="M31.5 57C35 66 42 72 52 73.5" stroke-width="1.6"/></g>`,
    })
}

// 6 Fiddlehead
{
    const cx = 59, cy = 41
    const pts = []
    const turns = 2.25
    for (let i = 0; i <= 160; i++) {
        const t = i / 160
        const a = Math.PI + t * turns * Math.PI * 2
        const r = 16.5 * Math.pow(1 - t, 1.25) + 1.2
        pts.push([cx + r * Math.cos(a), cy + r * Math.sin(a)])
    }
    const spiral = smooth(pts)
    const stem = `M50 90C51 75 42.5 62 42.5 41`
    const leaf = (x, y, a, s) => `<path transform="translate(${x} ${y}) rotate(${a}) scale(${s})" d="M0 0C2 -2.2 5.5 -2.2 7.5 0C5.5 2.2 2 2.2 0 0Z"/>`
    const leaves = [leaf(48.4, 78, -25, 1), leaf(46.6, 72, 200, 1), leaf(44.6, 65, -35, 0.85), leaf(43.6, 58, 210, 0.8), leaf(43, 52, -45, 0.65)].join('')
    add({
        id: 'fiddlehead', name: 'Fiddlehead', note: 'A fern frond still curled: growth on pause, waiting to unfold.',
        bg: `<defs><radialGradient id="g" cx=".55" cy=".35" r=".85"><stop offset="0" stop-color="#2a5239"/><stop offset="1" stop-color="#112619"/></radialGradient></defs>
<rect width="108" height="108" fill="url(#g)"/>
<g fill="none" stroke="#3d6b4a" stroke-width="2.2" stroke-linecap="round" opacity=".55"><path d="M78 96C76 84 80 74 84 66"/><path d="M84 66C88 58 86 52 80 52C76 52 75 57 79 58"/></g>`,
        fg: `<g fill="none" stroke="#f1e8cc" stroke-width="3" stroke-linecap="round" stroke-linejoin="round"><path d="${stem}"/><path d="${spiral}"/></g>
<g fill="#f1e8cc" opacity=".92">${leaves}</g>`,
        mono: `<g fill="none" stroke="currentColor" stroke-width="3.6" stroke-linecap="round"><path d="${stem}"/><path d="${spiral}"/></g>`,
    })
}

// 7 Butterfly (Polygonia c-album, the comma butterfly)
{
    const outline = [[46, 69], [40.5, 54], [39, 40], [41, 27], [47.5, 30.5], [53, 31], [56.5, 37.5], [61.5, 40], [61, 46.5], [67.5, 46.5], [73, 51], [78.5, 54.5], [75, 60], [78, 66], [71, 68.5], [65, 73]]
    const ragged = (() => {
        let d = `M${outline[0][0]} ${outline[0][1]}`
        d += `C42 64 39.5 58 39 50C38.6 42 39.3 33 41 27`
        for (let i = 4; i < outline.length; i++) {
            const [x0, y0] = outline[i - 1], [x1, y1] = outline[i]
            const mx = (x0 + x1) / 2, my = (y0 + y1) / 2
            const k = 0.32
            d += `Q${f(mx + (56 - mx) * k)} ${f(my + (54 - my) * k)} ${x1} ${y1}`
        }
        return d + 'Q56 72 46 69Z'
    })()
    add({
        id: 'butterfly', name: 'Comma', note: 'The comma butterfly at rest, wings shut, its white comma showing: a real creature named for the mark.',
        bg: `<defs><linearGradient id="s" x1="0" y1="0" x2="0" y2="1"><stop offset="0" stop-color="#dbe4ea"/><stop offset="1" stop-color="#aebfcb"/></linearGradient></defs>
<rect width="108" height="108" fill="url(#s)"/>
<path d="M0 78C20 76 40 77.5 60 76.5C78 75.5 92 76 108 74.5" stroke="#5d4636" stroke-width="2.6" fill="none" stroke-linecap="round"/>
<path d="M80 75.6C83 72 86 71.5 89 72.5" stroke="#5d4636" stroke-width="1.4" fill="none" stroke-linecap="round"/>`,
        fg: `<defs><linearGradient id="w" x1="0" y1="0" x2=".6" y2="1"><stop offset="0" stop-color="#9a7656"/><stop offset=".45" stop-color="#6b4c35"/><stop offset="1" stop-color="#3f2b1f"/></linearGradient>
<clipPath id="wc"><path d="${ragged}"/></clipPath>
<filter id="mot" x="0" y="0" width="100%" height="100%"><feTurbulence type="fractalNoise" baseFrequency=".18" numOctaves="3" seed="6"/><feColorMatrix values="0 0 0 0 .2 0 0 0 0 .13 0 0 0 0 .08 1.6 0 0 0 -.7"/></filter></defs>
<path d="${ragged}" fill="url(#w)"/>
<g clip-path="url(#wc)"><rect x="30" y="20" width="56" height="60" filter="url(#mot)" opacity=".7"/>
<path d="M41 30C48 40 58 44 62 47C68 52 74 56 78 57" fill="none" stroke="#b39373" stroke-width="5" opacity=".35"/>
<g fill="none" stroke="#2c1d14" stroke-width=".4" opacity=".3"><path d="M46 68C45 55 43 42 42.5 29"/><path d="M47 67C49 55 52 42 54 33"/><path d="M48 67C53 58 58 48 61 42"/><path d="M50 68C57 62 64 55 70 49"/><path d="M53 69C61 66 69 62 76 59"/><path d="M56 70C63 70 70 69 76 66"/><path d="M44 52C50 50 56 47 61 44"/></g>
<path d="M46 68.5C48 66 51 66 53 67C56 68.5 60 70 65 72" fill="none" stroke="#2c1d14" stroke-width="2" opacity=".5"/></g>
<path d="${ragged}" fill="none" stroke="#2c1d14" stroke-width=".6" stroke-linejoin="round" opacity=".7"/>
<path d="${comma(63, 55.5, 2.9, { rot: -30 })}" fill="#fbf8f0"/>
<g stroke="#2c1d14" stroke-width=".7" fill="none" stroke-linecap="round"><path d="M42 69L39 77"/><path d="M46 70L46 77"/><path d="M50 70.5L53 77"/></g>
<path d="M38 69C41 67 46 68 52 70.2C57 72 62 73 66 73.4C61 75 54 74.5 48 73C43 72 39.5 71 38 69Z" fill="#3b2a1f"/>
<circle cx="38.6" cy="68.3" r="2.6" fill="#3b2a1f"/><circle cx="37.6" cy="67.7" r=".8" fill="#c9b49a"/>
<g stroke="#3b2a1f" stroke-width=".55" fill="none" stroke-linecap="round"><path d="M37.6 66C34 60 30 55 25.5 51"/><path d="M38.6 65.8C36.5 59 34 53.5 30.5 49"/></g>
<g fill="#3b2a1f"><ellipse cx="25.3" cy="50.8" rx="1.1" ry=".7" transform="rotate(40 25.3 50.8)"/><ellipse cx="30.3" cy="48.8" rx="1.1" ry=".7" transform="rotate(55 30.3 48.8)"/></g>`,
        mono: `<path d="${ragged}" fill="currentColor"/><path d="M38 69C41 67 46 68 52 70.2C57 72 62 73 66 73.4C61 75 54 74.5 48 73C43 72 39.5 71 38 69Z" fill="currentColor"/><circle cx="38.6" cy="68.3" r="2.6" fill="currentColor"/><g stroke="currentColor" stroke-width="1" fill="none" stroke-linecap="round"><path d="M37.6 66C34 60 30 55 25.5 51"/><path d="M38.6 65.8C36.5 59 34 53.5 30.5 49"/></g><path class="cutf" d="${comma(63, 55.5, 3.2, { rot: -30 })}" fill="#000"/>`,
    })
}

// 8 Seed
{
    const bean = 'M-20 -2C-21 9 -11 14 -2 11C2 10 5 10 8 12C15 15 22 8 20 -2C18 -11 9 -15 0 -14C-10 -14 -19 -11 -20 -2Z'
    const at = 'translate(52 40) rotate(-70) scale(.85)'
    const root = 'M59 39C64 49 61 65 43.5 78.5C59.5 70.5 68.5 57 66 41.5Z'
    add({
        id: 'seed', name: 'Seed', note: 'A bean putting out its first root, curled into a comma: resting is how things start growing.',
        bg: `<defs><radialGradient id="a" cx=".4" cy=".3" r=".9"><stop offset="0" stop-color="#fbc59c"/><stop offset="1" stop-color="#ee8f5f"/></radialGradient>
<filter id="sb" x="-50%" y="-50%" width="200%" height="200%"><feGaussianBlur stdDeviation="2.6"/></filter></defs>
<rect width="108" height="108" fill="url(#a)"/><ellipse cx="55" cy="64" rx="18" ry="4.5" fill="#a9431f" opacity=".35" filter="url(#sb)"/>`,
        fg: `<defs><radialGradient id="c" cx=".35" cy=".25" r=".85"><stop offset="0" stop-color="#c25866"/><stop offset=".55" stop-color="#8e2a3a"/><stop offset="1" stop-color="#5a1424"/></radialGradient>
<linearGradient id="r" x1="0" y1="0" x2="0" y2="1"><stop offset="0" stop-color="#fff6e6"/><stop offset="1" stop-color="#ecd7b4"/></linearGradient>
${bump('lit', { blur: 3, scale: 4, exp: 16, spec: 0.55, light: [30, 14, 46] })}
${inner('in', { dx: -1.2, dy: -1.6, blur: 2, color: '#2a0610', opacity: 0.4 })}
<filter id="soft" x="-30%" y="-30%" width="160%" height="160%"><feGaussianBlur stdDeviation="1.4"/></filter>
<filter id="rs" x="-30%" y="-30%" width="160%" height="160%"><feDropShadow dx=".6" dy="1" stdDeviation=".8" flood-color="#8a3315" flood-opacity=".35"/></filter></defs>
<g filter="url(#rs)"><path d="${root}" fill="url(#r)"/></g>
<g fill="none" stroke="#f3e2c4" stroke-width=".45" stroke-linecap="round"><path d="M57 67L54.6 65.6"/><path d="M52.4 72L50.8 74.4"/><path d="M62.6 62L65 63.6"/></g>
<path d="M61.8 46C63 55 60 64 51.5 72" fill="none" stroke="#fff" stroke-width=".8" stroke-linecap="round" opacity=".7"/>
<g transform="${at}"><g filter="url(#in)"><path d="${bean}" fill="url(#c)" filter="url(#lit)"/></g>
<g fill="#f4d9c8" opacity=".55"><ellipse cx="-11" cy="-5" rx="2.2" ry="1"/><ellipse cx="-4" cy="-9" rx="1.6" ry=".8"/><ellipse cx="6" cy="-7" rx="2.4" ry="1"/><ellipse cx="12" cy="1" rx="1.8" ry=".9"/><ellipse cx="-14" cy="4" rx="1.4" ry=".7"/><ellipse cx="-3" cy="2" rx="2" ry=".9"/><ellipse cx="5" cy="5" rx="1.2" ry=".6"/></g>
<ellipse cx="-8" cy="-8" rx="6" ry="2.4" fill="#fff" opacity=".35" filter="url(#soft)"/>
<ellipse cx="3" cy="10" rx="3" ry="1.1" fill="#f1dcc0"/></g>`,
        mono: `<path d="${bean}" fill="currentColor" transform="${at}"/><path d="${root}" fill="currentColor"/>`,
    })
}

// 9 Pebble
{
    const d = comma(53, 44, 13, { v: 'fat', rot: -12 })
    add({
        id: 'pebble', name: 'Pebble', note: 'A smooth river stone shaped like a comma, settling the water around it.',
        bg: `<defs><radialGradient id="w" cx=".5" cy=".45" r=".75"><stop offset="0" stop-color="#4a626a"/><stop offset="1" stop-color="#1a272c"/></radialGradient>
<linearGradient id="sky" x1="0" y1="0" x2="1" y2="1"><stop offset="0" stop-color="#9fc3cc" stop-opacity=".22"/><stop offset=".5" stop-color="#9fc3cc" stop-opacity="0"/></linearGradient></defs>
<rect width="108" height="108" fill="url(#w)"/><rect width="108" height="108" fill="url(#sky)"/>
<g fill="none" stroke="#d8ecef"><ellipse cx="54" cy="55" rx="27" ry="25" stroke-width=".7" opacity=".28"/><ellipse cx="54" cy="55" rx="35" ry="32.5" stroke-width=".55" opacity=".16"/><ellipse cx="54" cy="55" rx="44" ry="41" stroke-width=".45" opacity=".09"/></g>
<g fill="none" stroke="#0b1418"><ellipse cx="54" cy="55.8" rx="27" ry="25" stroke-width=".6" opacity=".3"/><ellipse cx="54" cy="56" rx="35" ry="32.5" stroke-width=".5" opacity=".2"/></g>`,
        fg: `<defs><radialGradient id="st" cx=".35" cy=".25" r=".85"><stop offset="0" stop-color="#b7bec2"/><stop offset=".5" stop-color="#7c868c"/><stop offset="1" stop-color="#3e474d"/></radialGradient>
${bump('lit', { blur: 3.6, scale: 7, exp: 28, spec: 0.85, light: [28, 16, 40] })}
<filter id="sp" x="0" y="0" width="100%" height="100%"><feTurbulence type="fractalNoise" baseFrequency="1.4" numOctaves="2" seed="3"/><feColorMatrix values="0 0 0 0 .1 0 0 0 0 .12 0 0 0 0 .13 2.6 0 0 0 -1.5"/></filter>
<filter id="cs" x="-30%" y="-30%" width="160%" height="160%"><feGaussianBlur stdDeviation="1.8"/></filter>
<clipPath id="c"><path d="${d}"/></clipPath></defs>
<path d="${d}" fill="#05090b" opacity=".6" filter="url(#cs)" transform="translate(1.2 2)"/>
<path d="${d}" fill="url(#st)" filter="url(#lit)"/>
<g clip-path="url(#c)"><rect width="108" height="108" filter="url(#sp)" opacity=".55"/></g>
<path d="M46 36C48.5 33 53 32 56.5 33.5" fill="none" stroke="#fff" stroke-width="1.2" stroke-linecap="round" opacity=".7"/>`,
        mono: `<path d="${comma(53, 44, 13, { v: 'fat', rot: -12 })}" fill="currentColor"/><ellipse cx="54" cy="55" rx="28" ry="26" fill="none" stroke="currentColor" stroke-width="1.6" opacity=".55"/>`,
    })
}

// 10 Breath
{
    const r = seeded(21)
    const cols = ['#ffb35c', '#ff8a4c', '#ffd27a', '#4fd1c5', '#7fb8ff', '#fff2d6']
    let bokeh = ''
    for (let i = 0; i < 34; i++) {
        const x = r() * 108, y = 10 + r() * 90, s = 3 + r() * 7
        bokeh += `<circle cx="${f(x)}" cy="${f(y)}" r="${f(s)}" fill="${cols[Math.floor(r() * cols.length)]}" opacity="${f(0.55 + r() * 0.45)}"/>`
    }
    let lights = ''
    for (let i = 0; i < 60; i++) {
        const x = 40 + r() * 28, y = 28 + r() * 54, s = 0.6 + r() * 1.6
        lights += `<circle cx="${f(x)}" cy="${f(y)}" r="${f(s)}" fill="${cols[Math.floor(r() * cols.length)]}" opacity="${f(0.7 + r() * 0.3)}"/>`
    }
    let drops = ''
    for (let i = 0; i < 70; i++) {
        const x = r() * 108, y = r() * 108, s = 0.25 + r() * 0.75
        drops += `<circle cx="${f(x)}" cy="${f(y)}" r="${f(s)}"/>`
    }
    const tail = 'M59.5 45.5C60.5 56 56 66 46 74'
    add({
        id: 'breath', name: 'Breath', note: 'A comma drawn with a finger on a fogged window at night: one slow breath out.',
        bg: `<defs><linearGradient id="n" x1="0" y1="0" x2="0" y2="1"><stop offset="0" stop-color="#0b1a22"/><stop offset="1" stop-color="#15323b"/></linearGradient>
<filter id="b1" x="-10%" y="-10%" width="120%" height="120%"><feGaussianBlur stdDeviation=".35"/></filter></defs>
<rect width="108" height="108" fill="url(#n)"/><g filter="url(#b1)">${lights}</g>`,
        fg: `<defs><filter id="b2" x="-10%" y="-10%" width="120%" height="120%"><feGaussianBlur stdDeviation="3.2"/></filter>
<filter id="fog" x="0" y="0" width="100%" height="100%"><feTurbulence type="fractalNoise" baseFrequency=".05" numOctaves="3" seed="8"/><feColorMatrix values="0 0 0 0 .8 0 0 0 0 .87 0 0 0 0 .89 0 0 0 .3 .66"/></filter>
<filter id="edge" x="-10%" y="-10%" width="120%" height="120%"><feGaussianBlur stdDeviation=".55"/></filter>
<mask id="m" maskUnits="userSpaceOnUse" x="0" y="0" width="108" height="108"><rect width="108" height="108" fill="#fff"/><g filter="url(#edge)"><circle cx="54" cy="39.5" r="7.4" fill="#000"/><path d="${tail}" stroke="#000" stroke-width="6.6" fill="none" stroke-linecap="round"/><path d="M46 74L46 85" stroke="#000" stroke-width="1.3" stroke-linecap="round"/></g></mask></defs>
<g mask="url(#m)"><rect width="108" height="108" fill="#0f242c"/><g filter="url(#b2)" opacity=".7">${bokeh}</g><rect width="108" height="108" filter="url(#fog)"/><g fill="#fff" opacity=".5">${drops}</g></g>
<circle cx="46" cy="85.6" r="1.4" fill="#eaf4f5" opacity=".75"/>`,
        mono: `<circle cx="54" cy="39.5" r="7.4" fill="currentColor"/><path d="${tail}" stroke="currentColor" stroke-width="6.6" fill="none" stroke-linecap="round"/><path d="M46 74L46 84" stroke="currentColor" stroke-width="1.8" stroke-linecap="round"/>`,
    })
}

// 11 Eclipse
{
    const r = seeded(5)
    let rays = ''
    for (let i = 0; i < 90; i++) {
        const a = r() * Math.PI * 2
        const pole = Math.abs(Math.cos(a))
        const len = 4 + r() * (8 + 14 * pole)
        const r0 = 17.5
        rays += `<path d="M${f(54 + r0 * Math.cos(a))} ${f(54 + r0 * Math.sin(a))}L${f(54 + (r0 + len) * Math.cos(a + (r() - 0.5) * 0.08))} ${f(54 + (r0 + len) * Math.sin(a + (r() - 0.5) * 0.08))}" stroke-width="${f(0.3 + r() * 1.1)}" opacity="${f(0.15 + r() * 0.45)}"/>`
    }
    let stars = ''
    for (let i = 0; i < 18; i++) stars += `<circle cx="${f(r() * 108)}" cy="${f(r() * 108)}" r="${f(0.2 + r() * 0.35)}" opacity="${f(0.3 + r() * 0.5)}"/>`
    const bx = 54 + 17.3 * Math.cos(-0.75), by = 54 + 17.3 * Math.sin(-0.75)
    add({
        id: 'eclipse', name: 'Eclipse', note: 'Totality: the light goes out for a set time, and everyone knows exactly when it comes back.',
        bg: `<defs><radialGradient id="s" cx=".5" cy=".5" r=".7"><stop offset="0" stop-color="#121b3a"/><stop offset="1" stop-color="#03040a"/></radialGradient></defs>
<rect width="108" height="108" fill="url(#s)"/><g fill="#dfe8ff">${stars}</g>`,
        fg: `<defs><radialGradient id="cor" cx=".5" cy=".5" r=".5"><stop offset=".42" stop-color="#f4f8ff" stop-opacity=".95"/><stop offset=".55" stop-color="#cfdcff" stop-opacity=".45"/><stop offset=".75" stop-color="#8ea6e8" stop-opacity=".12"/><stop offset="1" stop-color="#8ea6e8" stop-opacity="0"/></radialGradient>
<filter id="rb" x="-30%" y="-30%" width="160%" height="160%"><feGaussianBlur stdDeviation="1.1"/></filter>
<filter id="gl" x="-200%" y="-200%" width="500%" height="500%"><feGaussianBlur stdDeviation="2.2"/></filter>
<radialGradient id="moon" cx=".4" cy=".35" r=".7"><stop offset="0" stop-color="#0b0c10"/><stop offset="1" stop-color="#020203"/></radialGradient></defs>
<circle cx="54" cy="54" r="42" fill="url(#cor)"/>
<g stroke="#f2f6ff" fill="none" stroke-linecap="round" filter="url(#rb)">${rays}</g>
<circle cx="54" cy="54" r="17.6" fill="none" stroke="#ffffff" stroke-width="1.4" filter="url(#rb)"/>
<circle cx="54" cy="54" r="17" fill="url(#moon)"/>
<circle cx="54" cy="54" r="17.15" fill="none" stroke="#ffd3dc" stroke-width=".35" opacity=".8"/>
<g fill="#ff7f9b"><ellipse cx="${f(54 + 17.4 * Math.cos(2.4))}" cy="${f(54 + 17.4 * Math.sin(2.4))}" rx=".9" ry=".5" transform="rotate(${f((2.4 * 180) / Math.PI + 90)} ${f(54 + 17.4 * Math.cos(2.4))} ${f(54 + 17.4 * Math.sin(2.4))})"/><ellipse cx="${f(54 + 17.4 * Math.cos(1.1))}" cy="${f(54 + 17.4 * Math.sin(1.1))}" rx=".6" ry=".4"/></g>
<circle cx="${f(bx)}" cy="${f(by)}" r="4.5" fill="#fff" filter="url(#gl)"/>
<g stroke="#fff" stroke-linecap="round" opacity=".85"><path d="M${f(bx - 7)} ${f(by)}H${f(bx + 7)}" stroke-width=".35"/><path d="M${f(bx)} ${f(by - 7)}V${f(by + 7)}" stroke-width=".35"/></g>
<circle cx="${f(bx)}" cy="${f(by)}" r="1.5" fill="#fff"/>`,
        mono: `<circle cx="54" cy="54" r="18.5" fill="none" stroke="currentColor" stroke-width="3"/><circle cx="${f(54 + 18.5 * Math.cos(-0.75))}" cy="${f(54 + 18.5 * Math.sin(-0.75))}" r="4" fill="currentColor"/>`,
    })
}

// 12 Neon
{
    const d = comma(54, 40.5, 12)
    add({
        id: 'neon', name: 'Neon', note: 'A pink neon comma glowing softly on concrete after closing time.',
        bg: `<defs><radialGradient id="pool" cx=".5" cy=".46" r=".55"><stop offset="0" stop-color="#ff3d8b" stop-opacity=".32"/><stop offset="1" stop-color="#ff3d8b" stop-opacity="0"/></radialGradient>
<filter id="con" x="0" y="0" width="100%" height="100%"><feTurbulence type="fractalNoise" baseFrequency=".035" numOctaves="4" seed="12"/><feColorMatrix values="0 0 0 0 .55 0 0 0 0 .55 0 0 0 0 .58 1 0 0 0 -.35"/></filter></defs>
<rect width="108" height="108" fill="#212125"/><rect width="108" height="108" filter="url(#con)" opacity=".35"/>${grain('g', { dark: 0.18, light: 0.06, freq: 1.2 })}
<rect width="108" height="108" fill="url(#pool)"/>`,
        fg: `<defs><filter id="g1" x="-50%" y="-50%" width="200%" height="200%"><feGaussianBlur stdDeviation="3.4"/></filter>
<filter id="g2" x="-50%" y="-50%" width="200%" height="200%"><feGaussianBlur stdDeviation="1"/></filter></defs>
<path d="M44.5 76C42 82 44 88 40 96" stroke="#0e0e10" stroke-width=".9" fill="none"/>
<path d="${d}" fill="none" stroke="#000" stroke-width="2.2" opacity=".35" transform="translate(1.2 2.4)" filter="url(#g2)"/>
<path d="${d}" fill="none" stroke="#ff2a78" stroke-width="7" opacity=".55" filter="url(#g1)" stroke-linejoin="round"/>
<path d="${d}" fill="none" stroke="#ff5c9c" stroke-width="3.2" filter="url(#g2)" stroke-linejoin="round"/>
<path d="${d}" fill="none" stroke="#ffe8f2" stroke-width="1.3" stroke-linejoin="round"/>
<g fill="#55555c"><rect x="52.5" y="27" width="3" height="1.6" rx=".4"/><rect x="65.3" y="45" width="1.6" height="3" rx=".4"/><rect x="47" y="70" width="3" height="1.6" rx=".4" transform="rotate(-35 48.5 70.8)"/></g>`,
        mono: `<path d="${comma(54, 40.5, 12)}" fill="none" stroke="currentColor" stroke-width="2.8" stroke-linejoin="round"/>`,
    })
}

// 13 Kintsugi
{
    const d = comma(51, 45, 8.5, { rot: 8 })
    const crack = 'M44.2 69.6L42 72.5L40.5 72.8L38.4 76.2L35.5 77.6L33 80.6'
    const crack2 = 'M50 36.6L49 33L50.2 30.5L48.8 27.5L49.6 25.6'
    add({
        id: 'kintsugi', name: 'Kintsugi', note: 'A celadon bowl mended with gold along a comma: the break is part of the healing.',
        bg: `<defs><radialGradient id="w" cx=".5" cy=".4" r=".8"><stop offset="0" stop-color="#ebe7dd"/><stop offset="1" stop-color="#c9c3b3"/></radialGradient>
<filter id="sh" x="-30%" y="-30%" width="160%" height="160%"><feGaussianBlur stdDeviation="3"/></filter></defs>
<rect width="108" height="108" fill="url(#w)"/><circle cx="55.5" cy="58" r="30" fill="#6d6551" opacity=".45" filter="url(#sh)"/>`,
        fg: `<defs><radialGradient id="rim" cx=".42" cy=".38" r=".7"><stop offset="0" stop-color="#d3e3d2"/><stop offset=".85" stop-color="#a9c6ad"/><stop offset="1" stop-color="#7fa48a"/></radialGradient>
<radialGradient id="well" cx=".55" cy=".6" r=".6"><stop offset="0" stop-color="#a7c8ae"/><stop offset=".7" stop-color="#8fb49a"/><stop offset="1" stop-color="#6f9a7f"/></radialGradient>
<linearGradient id="gold" x1="0" y1="0" x2="1" y2="1"><stop offset="0" stop-color="#7a4b0e"/><stop offset=".3" stop-color="#f3d27a"/><stop offset=".45" stop-color="#fff5cc"/><stop offset=".6" stop-color="#d09a33"/><stop offset="1" stop-color="#6d420c"/></linearGradient>
<filter id="rough" x="-25%" y="-25%" width="150%" height="150%"><feTurbulence type="fractalNoise" baseFrequency=".5" numOctaves="2" seed="2"/><feDisplacementMap in="SourceGraphic" scale="1.6" xChannelSelector="R" yChannelSelector="G"/></filter>
<filter id="cr" x="0" y="0" width="100%" height="100%"><feTurbulence type="fractalNoise" baseFrequency=".9" numOctaves="2" seed="13"/><feColorMatrix values="0 0 0 0 .2 0 0 0 0 .3 0 0 0 0 .25 1.5 0 0 0 -.68"/></filter>
${bump('lit', { blur: 1, scale: 2, exp: 30, spec: 1.1, light: [30, 20, 30] })}
<clipPath id="bowl"><circle cx="54" cy="54" r="30"/></clipPath></defs>
<circle cx="54" cy="54" r="30" fill="url(#rim)"/>
<circle cx="54" cy="54" r="23" fill="url(#well)"/>
<circle cx="54" cy="54" r="23" fill="none" stroke="#e9f3e8" stroke-width=".7" opacity=".7" transform="translate(-.4 -.5)"/>
<g clip-path="url(#bowl)"><rect width="108" height="108" filter="url(#cr)" opacity=".5"/></g>
<ellipse cx="44" cy="38" rx="7" ry="3" fill="#fff" opacity=".35" transform="rotate(-35 44 38)"/>
<g fill="none" stroke-linecap="round" stroke-linejoin="round"><path d="${crack}" stroke="#5a3a0a" stroke-width="1.5" opacity=".35" transform="translate(.3 .4)"/><path d="${crack}" stroke="url(#gold)" stroke-width="1.15"/><path d="${crack2}" stroke="url(#gold)" stroke-width=".8"/><path d="M38.4 76.2L36.6 74.8L35 75.4" stroke="url(#gold)" stroke-width=".5"/></g>
<g filter="url(#rough)"><path d="${d}" fill="#5a3a0a" opacity=".35" transform="translate(.4 .6)"/><path d="${d}" fill="url(#gold)" filter="url(#lit)"/></g>`,
        mono: `<defs><mask id="m"><rect width="108" height="108" fill="#fff"/><path d="${comma(51, 45, 9.6, { rot: 8 })}" fill="#000"/><path d="${crack}" stroke="#000" stroke-width="3" fill="none"/></mask></defs><circle cx="54" cy="54" r="27" fill="none" stroke="currentColor" stroke-width="3" mask="url(#m)"/><path d="${d}" fill="currentColor"/><path d="${crack}" stroke="currentColor" stroke-width="1.4" fill="none" stroke-linejoin="round"/>`,
    })
}

// 14 Incense
{
    const smoke = 'M41.6 63C40.6 57.5 44 53.5 49.5 50.5C56 47 63.5 45.5 66 38C68 31 63.5 24.5 56.5 24.5C50 24.5 46.5 30 48.5 35C50.5 40 57.5 41 60.5 36.5C63 32.5 60.5 28 56 28.5C52.5 29 51.5 33 54 34.5'
    add({
        id: 'incense', name: 'Incense', note: 'Incense was a clock once: a stick burns down, its smoke curls into a comma, time passes quietly.',
        bg: `<defs><radialGradient id="a" cx=".5" cy=".28" r=".85"><stop offset="0" stop-color="#5b2d58"/><stop offset=".6" stop-color="#341a38"/><stop offset="1" stop-color="#1c0e20"/></radialGradient></defs>
<rect width="108" height="108" fill="url(#a)"/>${grain('g', { dark: 0.1, light: 0.03 })}`,
        fg: `<defs><filter id="w" x="-30%" y="-30%" width="160%" height="160%"><feTurbulence type="fractalNoise" baseFrequency=".09" numOctaves="2" seed="3"/><feDisplacementMap in="SourceGraphic" scale="3" xChannelSelector="R" yChannelSelector="G"/><feGaussianBlur stdDeviation=".6"/></filter>
<filter id="w2" x="-30%" y="-30%" width="160%" height="160%"><feGaussianBlur stdDeviation="2"/></filter>
<filter id="em" x="-300%" y="-300%" width="700%" height="700%"><feGaussianBlur stdDeviation="1.6"/></filter>
<linearGradient id="fade" x1="0" y1="1" x2="0" y2="0" gradientUnits="userSpaceOnUse"><stop offset="0" stop-color="#fff" stop-opacity=".95"/><stop offset="1" stop-color="#fff" stop-opacity=".55"/></linearGradient>
<linearGradient id="brass" x1="0" y1="0" x2="1" y2="0"><stop offset="0" stop-color="#7a5320"/><stop offset=".4" stop-color="#e7c27a"/><stop offset="1" stop-color="#6b4517"/></linearGradient></defs>
<circle cx="57" cy="32" r="9" fill="#efe3f3" opacity=".3" filter="url(#w2)"/><path d="${smoke}" fill="none" stroke="#e9dcef" stroke-width="5" opacity=".18" filter="url(#w2)" stroke-linecap="round"/>
<g filter="url(#w)" fill="none" stroke-linecap="round"><path d="${smoke}" stroke="#efe6f2" stroke-width="2.4" opacity=".8"/><path d="${smoke}" stroke="#fff" stroke-width=".9" opacity=".7" transform="translate(.8 -.4)"/></g>
<path d="M41.4 86V66.5" stroke="#8e3f2c" stroke-width="1.5"/><path d="M41.4 66.5V63.8" stroke="#9c9592" stroke-width="1.5"/>
<circle cx="41.4" cy="63.6" r="2.2" fill="#ff7a2e" filter="url(#em)"/><circle cx="41.4" cy="63.7" r=".85" fill="#ffd27a"/>
<ellipse cx="44" cy="86.4" rx="11" ry="2.6" fill="url(#brass)"/><ellipse cx="44" cy="85.8" rx="9" ry="1.6" fill="#3a2414" opacity=".6"/>`,
        mono: `<path d="${smoke}" fill="none" stroke="currentColor" stroke-width="3.2" stroke-linecap="round"/><path d="M41.4 86V66" stroke="currentColor" stroke-width="2.2"/><circle cx="41.4" cy="63" r="2" fill="currentColor"/>`,
    })
}

// 15 Dawn
{
    const h1 = 'M0 62C12 55 22 52 34 56C44 59 50 52 60 50C72 48 82 56 92 54C98 53 104 50 108 49V108H0Z'
    const h2 = 'M0 70C10 66 20 64 30 67C40 70 46 64 56 63C68 62 76 69 88 67C96 66 102 63 108 62V108H0Z'
    const h3 = 'M0 79C14 74 26 76 36 78C48 80 56 73 68 74C80 75 90 80 108 76V108H0Z'
    const h4 = 'M0 88C16 84 28 87 42 88C56 89 66 84 80 85C92 86 100 88 108 86V108H0Z'
    add({
        id: 'dawn', name: 'Dawn', note: 'Paper hills just before sunrise: dark now, and the light already on its way back.',
        bg: `<defs><linearGradient id="sky" x1="0" y1="0" x2="0" y2="1"><stop offset="0" stop-color="#ffe6c8"/><stop offset=".55" stop-color="#ffc19a"/><stop offset="1" stop-color="#ff9a7a"/></linearGradient></defs><rect width="108" height="108" fill="url(#sky)"/>`,
        fg: `<defs><filter id="ds" x="-10%" y="-30%" width="120%" height="160%"><feDropShadow dx="0" dy="-.9" stdDeviation="1.3" flood-color="#3a1630" flood-opacity=".35"/></filter>
<radialGradient id="sun" cx=".5" cy=".5" r=".5"><stop offset=".55" stop-color="#fff6e2"/><stop offset=".7" stop-color="#fff0d6" stop-opacity=".6"/><stop offset="1" stop-color="#ffe2c2" stop-opacity="0"/></radialGradient>
${grain('pg', { dark: 0.06, light: 0.05, freq: 1.4 })}</defs>
<circle cx="54" cy="58" r="20" fill="url(#sun)"/><circle cx="54" cy="58" r="11" fill="#fff7e6"/>
<path d="${h1}" fill="#f2765f" filter="url(#ds)"/><path d="${h2}" fill="#c9504f" filter="url(#ds)"/><path d="${h3}" fill="#7a365a" filter="url(#ds)"/><path d="${h4}" fill="#2e2449" filter="url(#ds)"/>`,
        mono: `<defs><clipPath id="c"><rect width="108" height="57"/></clipPath></defs><circle cx="54" cy="57" r="13" fill="currentColor" clip-path="url(#c)"/><path d="M28 63C36 60 44 61 54 61C64 61 72 60 80 63" stroke="currentColor" stroke-width="3.2" fill="none" stroke-linecap="round"/><path d="M36 71C44 69 64 69 72 71" stroke="currentColor" stroke-width="3.2" fill="none" stroke-linecap="round"/>`,
    })
}

// 16 Globe
{
    const r = seeded(31)
    let flakes = ''
    for (let i = 0; i < 16; i++) {
        const a = r() * Math.PI * 2, d = Math.sqrt(r()) * 19
        const x = 54 + d * Math.cos(a), y = 44 + d * Math.sin(a) * 0.9
        if (y > 56) continue
        flakes += `<circle cx="${f(x)}" cy="${f(y)}" r="${f(0.35 + r() * 0.5)}" opacity="${f(0.6 + r() * 0.4)}"/>`
    }
    add({
        id: 'globe', name: 'Globe', note: 'A phone asleep inside a snow globe: shaken, then still, the snow settling around it.',
        bg: `<defs><linearGradient id="b" x1="0" y1="0" x2="0" y2="1"><stop offset="0" stop-color="#d6e8f1"/><stop offset="1" stop-color="#97bfd4"/></linearGradient>
<filter id="sh" x="-30%" y="-100%" width="160%" height="300%"><feGaussianBlur stdDeviation="2"/></filter></defs>
<rect width="108" height="108" fill="url(#b)"/><ellipse cx="54" cy="81" rx="25" ry="3.2" fill="#2d4a62" opacity=".35" filter="url(#sh)"/>`,
        fg: `<defs><clipPath id="sp"><circle cx="54" cy="46" r="23"/></clipPath>
<radialGradient id="gl" cx=".5" cy=".5" r=".5"><stop offset=".72" stop-color="#e9f6ff" stop-opacity="0"/><stop offset=".95" stop-color="#e9f6ff" stop-opacity=".55"/><stop offset="1" stop-color="#ffffff" stop-opacity=".8"/></radialGradient>
<linearGradient id="in" x1="0" y1="0" x2="0" y2="1"><stop offset="0" stop-color="#bcdcef"/><stop offset="1" stop-color="#7fb0cf"/></linearGradient>
<linearGradient id="base" x1="0" y1="0" x2="1" y2="0"><stop offset="0" stop-color="#1d2f45"/><stop offset=".35" stop-color="#3d5b7c"/><stop offset="1" stop-color="#16263a"/></linearGradient>
<linearGradient id="scr" x1="0" y1="0" x2="1" y2="1"><stop offset="0" stop-color="#2a3442"/><stop offset=".45" stop-color="#0b0f15"/><stop offset="1" stop-color="#05070a"/></linearGradient>
<filter id="bl" x="-50%" y="-50%" width="200%" height="200%"><feGaussianBlur stdDeviation="1.2"/></filter></defs>
<g clip-path="url(#sp)"><rect x="30" y="22" width="48" height="48" fill="url(#in)"/>
<ellipse cx="54" cy="66" rx="26" ry="8" fill="#5f8fb0" opacity=".35"/>
<g transform="rotate(-8 54 46)"><rect x="47" y="31.5" width="14" height="25" rx="3" fill="#56657a"/><rect x="47.8" y="32.3" width="12.4" height="23.4" rx="2.4" fill="url(#scr)"/><circle cx="54" cy="34.4" r=".6" fill="#2b3442"/><path d="M48.6 33.5L56 33.5L49 45Z" fill="#fff" opacity=".12"/>
<path d="M46.6 32.6C48.5 29.8 59 29.6 61.4 32.4C58.5 33.6 49.5 33.8 46.6 32.6Z" fill="#fff"/></g>
<path d="M28 58C36 52 44 54 50 52.5C56 51 62 52.5 68 52C74 51.5 78 54 80 56V72H28Z" fill="#f7fbff"/>
<path d="M28 58C36 52 44 54 50 52.5C56 51 62 52.5 68 52C74 51.5 78 54 80 56" fill="none" stroke="#c3dbe9" stroke-width=".8"/>
<g fill="#fff">${flakes}</g></g>
<circle cx="54" cy="46" r="23" fill="url(#gl)"/>
<path d="M36.5 38C38.5 30.5 44.5 26 51 25" fill="none" stroke="#fff" stroke-width="2.6" stroke-linecap="round" opacity=".75" filter="url(#bl)"/>
<path d="M38.2 35.5C39.5 31.5 42 29 45 27.6" fill="none" stroke="#fff" stroke-width=".9" stroke-linecap="round"/>
<path d="M36 64H72L75 79C70 81 38 81 33 79Z" fill="url(#base)"/><path d="M35 66.5C44 68.5 64 68.5 73 66.5" fill="none" stroke="#7fa3c6" stroke-width=".6" opacity=".7"/>
<ellipse cx="54" cy="64.2" rx="18" ry="2.2" fill="#2b4561"/>`,
        mono: `<defs><mask id="m"><rect width="108" height="108" fill="#fff"/><rect x="45.5" y="30" width="17" height="28" rx="4" fill="#000" transform="rotate(-8 54 46)"/><path d="M28 58C36 52 44 54 50 52.5C56 51 62 52.5 68 52C74 51.5 78 54 80 56V60H28Z" fill="#000"/></mask></defs><circle cx="54" cy="46" r="21.8" fill="none" stroke="currentColor" stroke-width="2.6" mask="url(#m)"/><rect x="47" y="31.5" width="14" height="25" rx="3" fill="currentColor" transform="rotate(-8 54 46)"/><path d="M33 58.5C40 54.5 46 56 52 55C60 54 68 55 75 57.5" fill="none" stroke="currentColor" stroke-width="2.4" stroke-linecap="round"/><path d="M36 65H72L74.5 78H33.5Z" fill="currentColor"/>`,
    })
}

// 17 Hanger
{
    const tag = 'M43 24H65A4 4 0 0 1 69 28V78A4 4 0 0 1 65 82H43A4 4 0 0 1 39 78V28A4 4 0 0 1 43 24Z'
    add({
        id: 'hanger', name: 'Hanger', note: 'A door hanger with only a comma on it: do not disturb, back soon.',
        bg: `<defs><linearGradient id="wd" x1="0" y1="0" x2="1" y2="0"><stop offset="0" stop-color="#4e3020"/><stop offset=".5" stop-color="#6e4630"/><stop offset="1" stop-color="#4a2d1e"/></linearGradient>
<filter id="grainw" x="0" y="0" width="100%" height="100%"><feTurbulence type="fractalNoise" baseFrequency=".9 .02" numOctaves="3" seed="4"/><feColorMatrix values="0 0 0 0 .15 0 0 0 0 .08 0 0 0 0 .04 1.6 0 0 0 -.55"/></filter>
<radialGradient id="lt" cx=".35" cy=".2" r=".8"><stop offset="0" stop-color="#ffd9b0" stop-opacity=".18"/><stop offset="1" stop-color="#ffd9b0" stop-opacity="0"/></radialGradient></defs>
<rect width="108" height="108" fill="url(#wd)"/><rect width="108" height="108" filter="url(#grainw)" opacity=".8"/><rect width="108" height="108" fill="url(#lt)"/>
<path d="M14 0V108M94 0V108" stroke="#2d1a10" stroke-width="1" opacity=".5"/><path d="M15 0V108" stroke="#a37254" stroke-width=".4" opacity=".4"/>`,
        fg: `<defs><filter id="ds" x="-30%" y="-30%" width="160%" height="160%"><feDropShadow dx="1.6" dy="2.4" stdDeviation="1.8" flood-color="#160a04" flood-opacity=".55"/></filter>
<linearGradient id="pp" x1="0" y1="0" x2="1" y2="1"><stop offset="0" stop-color="#f8d8cc"/><stop offset="1" stop-color="#e9b8a8"/></linearGradient>
<radialGradient id="br" cx=".35" cy=".3" r=".75"><stop offset="0" stop-color="#fff2c4"/><stop offset=".45" stop-color="#d4a548"/><stop offset="1" stop-color="#6e4a12"/></radialGradient>
<mask id="hole"><rect width="108" height="108" fill="#fff"/><circle cx="54" cy="31.5" r="5.6" fill="#000"/><path d="M54 31.5L54 24" stroke="#000" stroke-width="1.4"/></mask>
${grain('pg', { dark: 0.05, light: 0.05, freq: 1.5 })}</defs>
<circle cx="54" cy="31.5" r="8" fill="#2d1a10" opacity=".5"/>
<g transform="rotate(-6 54 31.5)"><g filter="url(#ds)"><path d="${tag}" fill="url(#pp)" mask="url(#hole)"/></g>
<path d="${comma(54, 53, 7)}" fill="#7a2735"/>
<rect x="46" y="74" width="16" height="1.3" rx=".65" fill="#7a2735" opacity=".45"/></g>
<circle cx="54" cy="31.5" r="4.2" fill="url(#br)"/><circle cx="52.6" cy="30" r="1.1" fill="#fff" opacity=".6"/>`,
        mono: `<defs><mask id="m"><rect width="108" height="108" fill="#fff"/><circle cx="54" cy="31.5" r="5.6" fill="#000"/><g transform="rotate(-6 54 31.5)"><path d="${comma(54, 53, 7)}" fill="#000"/></g></mask></defs><g transform="rotate(-6 54 31.5)"><path d="${tag}" fill="currentColor" mask="url(#m)"/></g><circle cx="54" cy="31.5" r="3.6" fill="currentColor"/>`,
    })
}

// 18 Nautilus
{
    const c = [53, 52], b = 0.18, R0 = 30.5, a0 = 1.75
    const P = (t) => {
        const r = R0 * Math.exp(-b * t)
        return [c[0] + r * Math.cos(a0 - t), c[1] + r * Math.sin(a0 - t)]
    }
    const run = (t0, t1, n = 80) => Array.from({ length: n + 1 }, (_, i) => P(t0 + ((t1 - t0) * i) / n))
    const outline = poly(run(0, Math.PI * 2, 120)) + 'Z'
    const walls = poly(run(Math.PI * 2, Math.PI * 6.5, 200))
    const tints = ['#ffd6e6', '#d6f5ea', '#e2d9ff', '#fff0cc', '#d4ecff']
    let chambers = ''
    let septa = ''
    const step = 0.42
    for (let k = 0; k < 40; k++) {
        const t = 1.5 + k * step
        if (t > Math.PI * 5.6) break
        const pts = [...run(t, t + step, 6), ...run(t + step + Math.PI * 2, t + Math.PI * 2, 6)]
        chambers += `<path d="${poly(pts)}Z" fill="${tints[k % tints.length]}" opacity=".55"/>`
        const o = P(t), i = P(t + Math.PI * 2), m = P(t + 0.25 + Math.PI)
        const cx = (o[0] + i[0]) / 2 + (m[0] - (o[0] + i[0]) / 2) * 0.12, cy = (o[1] + i[1]) / 2 + (m[1] - (o[1] + i[1]) / 2) * 0.12
        septa += `<path d="M${f(o[0])} ${f(o[1])}Q${f(cx)} ${f(cy)} ${f(i[0])} ${f(i[1])}"/>`
    }
    add({
        id: 'nautilus', name: 'Nautilus', note: 'A nautilus seals each chamber behind it and keeps growing: a pearl spiral, rest built in.',
        bg: `<defs><radialGradient id="t" cx=".45" cy=".35" r=".85"><stop offset="0" stop-color="#8a7868"/><stop offset="1" stop-color="#4f4136"/></radialGradient>
<filter id="sh" x="-30%" y="-30%" width="160%" height="160%"><feGaussianBlur stdDeviation="2.6"/></filter></defs>
<rect width="108" height="108" fill="url(#t)"/><path d="${outline}" fill="#4a3d31" opacity=".45" filter="url(#sh)" transform="translate(1.5 2.5)"/>`,
        fg: `<defs><linearGradient id="n" x1="0" y1="0" x2="1" y2="1"><stop offset="0" stop-color="#fbf6ef"/><stop offset=".5" stop-color="#eadfd2"/><stop offset="1" stop-color="#cdbba8"/></linearGradient>
<linearGradient id="ir" x1="0" y1="1" x2="1" y2="0"><stop offset="0" stop-color="#ffb8d6" stop-opacity=".5"/><stop offset=".35" stop-color="#b8f0dc" stop-opacity=".35"/><stop offset=".65" stop-color="#c9b8ff" stop-opacity=".4"/><stop offset="1" stop-color="#ffe2a8" stop-opacity=".45"/></linearGradient>
<radialGradient id="dk" cx=".5" cy=".5" r=".5"><stop offset="0" stop-color="#3a2c22" stop-opacity=".55"/><stop offset="1" stop-color="#3a2c22" stop-opacity="0"/></radialGradient>
<clipPath id="sc"><path d="${outline}"/></clipPath></defs>
<path d="${outline}" fill="url(#n)"/>
<g clip-path="url(#sc)">${chambers}<rect width="108" height="108" fill="url(#ir)"/>
<circle cx="${c[0]}" cy="${c[1]}" r="9" fill="url(#dk)"/>
<g fill="none" stroke="#9b8470" stroke-width=".55" stroke-linecap="round">${septa}</g>
<path d="${walls}" fill="none" stroke="#8a725e" stroke-width=".9"/></g>
<path d="${outline}" fill="none" stroke="#5e4a3b" stroke-width="1.1" stroke-linejoin="round"/>
<path d="${poly(run(0.3, 2.2, 30))}" fill="none" stroke="#fff" stroke-width="1" opacity=".65" transform="translate(-.6 -.6)"/>`,
        mono: `<path d="${outline}" fill="none" stroke="currentColor" stroke-width="2.6" stroke-linejoin="round"/><path d="${poly(run(Math.PI * 2, Math.PI * 4.6, 100))}" fill="none" stroke="currentColor" stroke-width="2.2"/><g fill="none" stroke="currentColor" stroke-width="1.4">${septa.split('<path').slice(1, 14).map((s) => '<path' + s).join('')}</g>`,
    })
}

// 19 Cookie
{
    const ck = cookie(54, 54, 30, { rot: -10 })
    const cm = comma(54.5, 43.5, 8.6)
    add({
        id: 'cookie', name: 'Cookie', note: 'The end screen’s nine-sided cookie with a comma cut through it: the app’s own shape, at rest.',
        bg: `<defs><radialGradient id="s" cx=".5" cy=".3" r=".9"><stop offset="0" stop-color="#25212d"/><stop offset="1" stop-color="#121016"/></radialGradient></defs><rect width="108" height="108" fill="url(#s)"/>`,
        fg: `<defs><mask id="m"><rect width="108" height="108" fill="#fff"/><path d="${cm}" fill="#000"/></mask>
<linearGradient id="c" x1="0" y1="0" x2="0" y2="1"><stop offset="0" stop-color="#dcccff"/><stop offset="1" stop-color="#c3aef6"/></linearGradient></defs>
<path d="${ck}" fill="url(#c)" mask="url(#m)"/>`,
        mono: `<defs><mask id="m"><rect width="108" height="108" fill="#fff"/><path d="${cm}" fill="#000"/></mask></defs><path d="${cookie(54, 54, 27, { rot: -10 })}" fill="currentColor" mask="url(#m)"/>`,
    })
}

// 20 Stitch
{
    const d = comma(53, 43.5, 10)
    let lines = ''
    for (let i = -40; i < 40; i++) {
        const o = i * 0.95
        lines += `<path d="M${f(30 + o)} 30L${f(70 + o)} 82"/>`
    }
    add({
        id: 'stitch', name: 'Stitch', note: 'A comma embroidered in navy satin stitch, the needle parked: slow, handmade, unhurried.',
        bg: `<defs><pattern id="wv" width="1.3" height="1.3" patternUnits="userSpaceOnUse"><rect width="1.3" height="1.3" fill="#e6d9c1"/><rect width="1.3" height=".5" fill="#d9caae"/><rect width=".5" height="1.3" fill="#eee3cf" opacity=".7"/></pattern>
<filter id="sh" x="-30%" y="-30%" width="160%" height="160%"><feGaussianBlur stdDeviation="2"/></filter></defs>
<rect width="108" height="108" fill="url(#wv)"/>${grain('g', { dark: 0.08, light: 0.05, freq: 0.5 })}
<circle cx="55" cy="56" r="31" fill="none" stroke="#5c4730" stroke-width="5" opacity=".35" filter="url(#sh)"/>`,
        fg: `<defs><clipPath id="c"><path d="${d}"/></clipPath>
<linearGradient id="wood" x1="0" y1="0" x2="1" y2="1"><stop offset="0" stop-color="#e8c38f"/><stop offset=".5" stop-color="#c9975c"/><stop offset="1" stop-color="#9c6c38"/></linearGradient>
<filter id="th" x="-20%" y="-20%" width="140%" height="140%"><feDropShadow dx=".3" dy=".5" stdDeviation=".35" flood-color="#2a1d0e" flood-opacity=".45"/></filter></defs>
<circle cx="54" cy="54" r="27.2" fill="#f1e7d4" opacity=".55"/>
<g filter="url(#th)"><g clip-path="url(#c)"><rect width="108" height="108" fill="#1f3566"/><g stroke="#3d5a9c" stroke-width=".32" opacity=".9">${lines}</g><g stroke="#0f1d3d" stroke-width=".18" opacity=".6" transform="translate(.45 0)">${lines}</g></g></g>
<path d="M44.5 72.5C50 80 60 78 64 72" fill="none" stroke="#1f3566" stroke-width=".6" stroke-dasharray="1.4 .9" filter="url(#th)"/>
<path d="M64 72L74.5 61.5" stroke="#c8ccd2" stroke-width=".9" stroke-linecap="round" filter="url(#th)"/><ellipse cx="73.6" cy="62.4" rx=".9" ry=".35" transform="rotate(-45 73.6 62.4)" fill="#6a6f78"/>
<circle cx="54" cy="54" r="29" fill="none" stroke="url(#wood)" stroke-width="4"/>
<circle cx="54" cy="54" r="26.6" fill="none" stroke="#8a5e30" stroke-width=".9"/>
<circle cx="54" cy="54" r="30.8" fill="none" stroke="#7e5428" stroke-width=".5"/>
<rect x="51.5" y="22.2" width="5" height="3.4" rx=".9" fill="#b9a06a"/><rect x="52.6" y="21" width="2.8" height="1.6" rx=".5" fill="#d8c48e"/>`,
        mono: `<circle cx="54" cy="54" r="28" fill="none" stroke="currentColor" stroke-width="3"/><path d="${d}" fill="currentColor"/><rect x="51.5" y="22.5" width="5" height="3.4" rx=".9" fill="currentColor"/>`,
    })
}

// 21 Island
{
    const base = comma(54, 42, 7.5, { rot: -4 })
    const lvl = (d, fill, line, lw = 0.4) => `<path d="${base}" fill="${line}" stroke="${line}" stroke-width="${f(2 * d + lw)}" stroke-linejoin="round"/><path d="${base}" fill="${fill}" stroke="${fill}" stroke-width="${f(2 * d)}" stroke-linejoin="round"/>`
    add({
        id: 'island', name: 'Island', note: 'A survey map of a comma-shaped island: somewhere offline, with depth soundings all around.',
        bg: `<defs><linearGradient id="sea" x1="0" y1="0" x2="1" y2="1"><stop offset="0" stop-color="#c4e6e1"/><stop offset="1" stop-color="#93c7c4"/></linearGradient></defs>
<rect width="108" height="108" fill="url(#sea)"/>
<g stroke="#ffffff" stroke-width=".35" opacity=".6" stroke-dasharray="1.2 1.2"><path d="M36 0V108M72 0V108M0 36H108M0 72H108"/></g>
<g opacity=".9">${lvl(21, '#a9d7d3', '#7dbab8', 0.35)}${lvl(16.5, '#b4ddd9', '#7dbab8', 0.35)}${lvl(12.5, '#bfe3df', '#7dbab8', 0.4)}</g>`,
        fg: `${lvl(9.5, '#fbf3dc', '#d9c9a0', 0.6)}${lvl(8.2, '#f0e1b8', '#7a6346')}${lvl(6, '#cfe0a6', '#7a6346')}${lvl(4, '#a7cc86', '#7a6346')}${lvl(2.2, '#82b16e', '#7a6346')}${lvl(0.6, '#5f9257', '#7a6346')}
<g transform="translate(75 31)"><path d="M0 -5L1.6 0L0 -1.2L-1.6 0Z" fill="#3c4b52"/><path d="M0 5L1.6 0L0 1.2L-1.6 0Z" fill="#3c4b52" opacity=".4"/></g>
<path d="M52.8 42.6l1.2 -2.2l1.2 2.2z" fill="#2f3d33"/>`,
        mono: (() => { const ring = (d) => `<path d="${base}" fill="none" stroke="currentColor" stroke-width="${2 * d + 1.8}" stroke-linejoin="round"/><path d="${base}" fill="none" class="cut" stroke="#000" stroke-width="${2 * d}" stroke-linejoin="round"/>`; return ring(9) + ring(4.8) + `<path d="${base}" fill="currentColor" stroke="currentColor" stroke-width="1.6" stroke-linejoin="round"/>` })(),
    })
}

// 22 Seal
{
    add({
        id: 'seal', name: 'Seal', note: 'A wax seal pressed with a comma: closed for now, to be opened at the right time.',
        bg: `<defs><linearGradient id="kr" x1="0" y1="0" x2="1" y2="1"><stop offset="0" stop-color="#d6b48a"/><stop offset="1" stop-color="#b48d62"/></linearGradient>
<filter id="fb" x="0" y="0" width="100%" height="100%"><feTurbulence type="fractalNoise" baseFrequency=".6 .1" numOctaves="3" seed="15"/><feColorMatrix values="0 0 0 0 .35 0 0 0 0 .24 0 0 0 0 .13 1.4 0 0 0 -.62"/></filter></defs>
<rect width="108" height="108" fill="url(#kr)"/><rect width="108" height="108" filter="url(#fb)" opacity=".7"/>${grain('g', { dark: 0.1, light: 0.06 })}
<path d="M0 22L54 58L108 22" fill="none" stroke="#8a6640" stroke-width=".8" opacity=".6"/><path d="M0 23.2L54 59.2L108 23.2" fill="none" stroke="#ecd2ac" stroke-width=".5" opacity=".6"/>
<path d="M0 66C30 62 70 64 108 58" fill="none" stroke="#efe4cf" stroke-width="1.6"/><path d="M0 67.4C30 63.4 70 65.4 108 59.4" fill="none" stroke="#8a6a44" stroke-width=".5" opacity=".6"/>`,
        fg: `<defs><filter id="wob" x="-20%" y="-20%" width="140%" height="140%"><feTurbulence type="fractalNoise" baseFrequency=".09" numOctaves="2" seed="9"/><feDisplacementMap in="SourceGraphic" scale="5" xChannelSelector="R" yChannelSelector="G"/></filter>
<radialGradient id="wx" cx=".4" cy=".35" r=".75"><stop offset="0" stop-color="#c13a44"/><stop offset=".6" stop-color="#8d1b26"/><stop offset="1" stop-color="#5a0e16"/></radialGradient>
${bump('lit', { blur: 1.8, scale: 3, exp: 22, spec: 0.8, light: [30, 18, 34] })}
<filter id="ds" x="-30%" y="-30%" width="160%" height="160%"><feDropShadow dx="1" dy="1.8" stdDeviation="1.4" flood-color="#3b2010" flood-opacity=".55"/></filter></defs>
<g filter="url(#ds)"><g filter="url(#wob)"><circle cx="54" cy="56" r="21" fill="url(#wx)" filter="url(#lit)"/></g></g>
<circle cx="54" cy="56" r="14.2" fill="#7c1520"/>
<circle cx="54" cy="56" r="14.2" fill="none" stroke="#4a0910" stroke-width="1.1" transform="translate(-.5 -.6)"/>
<circle cx="54" cy="56" r="14.2" fill="none" stroke="#d9606a" stroke-width=".7" opacity=".7" transform="translate(.5 .6)"/>
<path d="${comma(54, 50.5, 4.6)}" fill="#e46a74" transform="translate(-.45 -.45)" opacity=".85"/>
<path d="${comma(54, 50.5, 4.6)}" fill="#3e070c" transform="translate(.45 .45)" opacity=".8"/>
<path d="${comma(54, 50.5, 4.6)}" fill="#9a2430"/>
<ellipse cx="46" cy="44" rx="3" ry="1.4" fill="#fff" opacity=".35" transform="rotate(-35 46 44)"/>`,
        mono: `<defs><mask id="m"><rect width="108" height="108" fill="#fff"/><circle cx="54" cy="56" r="14.6" fill="#000"/></mask></defs><circle cx="54" cy="56" r="21" fill="currentColor" mask="url(#m)"/><path d="${comma(54, 50.5, 5)}" fill="currentColor"/>`,
    })
}

// 23 Lid
{
    const lid = 'M32 55Q54 75 76 55'
    const lash = (t) => {
        const x = (1 - t) * (1 - t) * 32 + 2 * (1 - t) * t * 54 + t * t * 76
        const y = (1 - t) * (1 - t) * 55 + 2 * (1 - t) * t * 75 + t * t * 55
        const dx = 2 * (1 - t) * (54 - 32) + 2 * t * (76 - 54), dy = 2 * (1 - t) * (75 - 55) + 2 * t * (55 - 75)
        const l = Math.hypot(dx, dy), nx = -dy / l, ny = dx / l
        return `M${f(x + nx * 2)} ${f(y + ny * 2)}L${f(x + nx * 7.5)} ${f(y + ny * 7.5)}`
    }
    const lashes = [0.18, 0.34, 0.5, 0.66, 0.82].map(lash).join('')
    add({
        id: 'lid', name: 'Lid', note: 'A closed eye under an orange sun, printed in two misregistered riso inks: rest, made by hand.',
        bg: `<rect width="108" height="108" fill="#f2ede1"/>${grain('g', { dark: 0.1, light: 0.1, freq: 1.6 })}`,
        fg: `<defs><pattern id="ht" width="2.2" height="2.2" patternUnits="userSpaceOnUse" patternTransform="rotate(20)"><circle cx="1.1" cy="1.1" r=".55" fill="#ff6a3d"/></pattern>
<filter id="ink" x="-10%" y="-10%" width="120%" height="120%"><feTurbulence type="fractalNoise" baseFrequency="1.2" numOctaves="2" seed="7" result="n"/><feColorMatrix in="n" values="0 0 0 0 0 0 0 0 0 0 0 0 0 0 0 0 0 0 -2.2 1.75" result="a"/><feComposite in="SourceGraphic" in2="a" operator="in"/></filter>
<filter id="ink2" x="-10%" y="-10%" width="120%" height="120%"><feTurbulence type="fractalNoise" baseFrequency="1.2" numOctaves="2" seed="17" result="n"/><feColorMatrix in="n" values="0 0 0 0 0 0 0 0 0 0 0 0 0 0 0 0 0 0 -1.6 1.95" result="a"/><feComposite in="SourceGraphic" in2="a" operator="in"/></filter></defs>
<g filter="url(#ink)" style="mix-blend-mode:multiply"><circle cx="46" cy="44" r="21" fill="#ff6a3d"/><circle cx="72" cy="72" r="9" fill="url(#ht)"/></g>
<g filter="url(#ink2)" style="mix-blend-mode:multiply" transform="translate(.8 .6)"><path d="${lid}" fill="none" stroke="#2f5fb3" stroke-width="5.2" stroke-linecap="round"/><path d="${lashes}" fill="none" stroke="#2f5fb3" stroke-width="3" stroke-linecap="round"/></g>`,
        mono: `<path d="${lid}" fill="none" stroke="currentColor" stroke-width="5" stroke-linecap="round"/><path d="${lashes}" fill="none" stroke="currentColor" stroke-width="3" stroke-linecap="round"/>`,
    })
}

// 24 Bubble
{
    add({
        id: 'bubble', name: 'Bubble', note: 'A single held breath rising through still water, in no hurry to reach the surface.',
        bg: `<defs><linearGradient id="o" x1="0" y1="0" x2="0" y2="1"><stop offset="0" stop-color="#3cc4bd"/><stop offset=".5" stop-color="#127a85"/><stop offset="1" stop-color="#05303f"/></linearGradient>
<linearGradient id="ray" x1="0" y1="0" x2="0" y2="1"><stop offset="0" stop-color="#e8fffb" stop-opacity=".4"/><stop offset="1" stop-color="#e8fffb" stop-opacity="0"/></linearGradient>
<filter id="rb" x="-30%" y="-10%" width="160%" height="120%"><feGaussianBlur stdDeviation="1.6"/></filter></defs>
<rect width="108" height="108" fill="url(#o)"/>
<g fill="url(#ray)" filter="url(#rb)"><path d="M30 0L38 0L26 90L20 90Z"/><path d="M52 0L56 0L58 80L50 80Z" opacity=".7"/><path d="M70 0L80 0L92 86L82 86Z" opacity=".8"/><path d="M88 0L92 0L104 70L100 70Z" opacity=".5"/></g>`,
        fg: `<defs><radialGradient id="bb" cx=".5" cy=".5" r=".5"><stop offset=".6" stop-color="#bff7f2" stop-opacity=".04"/><stop offset=".86" stop-color="#d8fffb" stop-opacity=".28"/><stop offset=".97" stop-color="#ffffff" stop-opacity=".85"/><stop offset="1" stop-color="#ffffff" stop-opacity=".2"/></radialGradient>
<radialGradient id="lo" cx=".5" cy=".85" r=".5"><stop offset="0" stop-color="#7ffff0" stop-opacity=".45"/><stop offset="1" stop-color="#7ffff0" stop-opacity="0"/></radialGradient>
<filter id="bl" x="-50%" y="-50%" width="200%" height="200%"><feGaussianBlur stdDeviation=".8"/></filter></defs>
<circle cx="54" cy="50" r="18" fill="url(#bb)"/><circle cx="54" cy="50" r="18" fill="url(#lo)"/>
<path d="M41.5 44C43 38 48 34 54 33.4" fill="none" stroke="#fff" stroke-width="2.6" stroke-linecap="round" filter="url(#bl)" opacity=".9"/>
<path d="M42.6 42.4C43.8 39 46.5 36.5 49.5 35.3" fill="none" stroke="#fff" stroke-width="1" stroke-linecap="round"/>
<ellipse cx="62" cy="61" rx="3" ry="1.3" fill="#fff" opacity=".5" transform="rotate(-40 62 61)" filter="url(#bl)"/>
<g fill="none" stroke="#e9fffc"><circle cx="61" cy="76" r="2.4" stroke-width=".5" opacity=".75"/><circle cx="56.5" cy="84" r="1.4" stroke-width=".4" opacity=".6"/><circle cx="60" cy="90" r=".8" stroke-width=".35" opacity=".5"/></g>
<g fill="#fff"><circle cx="60.2" cy="75.2" r=".6"/><circle cx="56" cy="83.5" r=".35"/></g>`,
        mono: `<circle cx="54" cy="50" r="17" fill="none" stroke="currentColor" stroke-width="3"/><path d="M44 45C45 40.5 48.5 37.5 53 36.8" fill="none" stroke="currentColor" stroke-width="2.4" stroke-linecap="round"/><circle cx="61" cy="76" r="3" fill="currentColor"/><circle cx="56.5" cy="84" r="1.8" fill="currentColor"/>`,
    })
}

const neighbours = [
    {
        name: 'Phone',
        art: `<rect width="108" height="108" fill="#2fbf6a"/><rect width="108" height="108" fill="url(#gl)"/><defs><linearGradient id="gl" x1="0" y1="0" x2="0" y2="1"><stop offset="0" stop-color="#fff" stop-opacity=".18"/><stop offset="1" stop-color="#fff" stop-opacity="0"/></linearGradient></defs><path transform="translate(38 38) scale(1.35)" fill="#fff" d="M6.6 10.8c1.4 2.8 3.8 5.1 6.6 6.6l2.2-2.2c.3-.3.7-.4 1-.2 1.1.4 2.3.6 3.6.6.6 0 1 .4 1 1V20c0 .6-.4 1-1 1-9.4 0-17-7.6-17-17 0-.6.4-1 1-1h3.5c.6 0 1 .4 1 1 0 1.3.2 2.5.6 3.6.1.3 0 .7-.2 1z"/>`,
        mono: `<path transform="translate(38 38) scale(1.35)" fill="currentColor" d="M6.6 10.8c1.4 2.8 3.8 5.1 6.6 6.6l2.2-2.2c.3-.3.7-.4 1-.2 1.1.4 2.3.6 3.6.6.6 0 1 .4 1 1V20c0 .6-.4 1-1 1-9.4 0-17-7.6-17-17 0-.6.4-1 1-1h3.5c.6 0 1 .4 1 1 0 1.3.2 2.5.6 3.6.1.3 0 .7-.2 1z"/>`,
    },
    {
        name: 'Messages',
        art: `<rect width="108" height="108" fill="#d7e3ff"/><path d="M36 38h36a6 6 0 0 1 6 6v18a6 6 0 0 1-6 6H50l-10 8v-8h-4a6 6 0 0 1-6-6V44a6 6 0 0 1 6-6z" fill="#1f5fd6"/><g fill="#d7e3ff"><rect x="40" y="47" width="28" height="3" rx="1.5"/><rect x="40" y="55" width="18" height="3" rx="1.5"/></g>`,
        mono: `<path d="M36 38h36a6 6 0 0 1 6 6v18a6 6 0 0 1-6 6H50l-10 8v-8h-4a6 6 0 0 1-6-6V44a6 6 0 0 1 6-6z" fill="currentColor"/>`,
    },
    {
        name: 'Camera',
        art: `<defs><radialGradient id="l" cx=".4" cy=".35" r=".7"><stop offset="0" stop-color="#5a6a8a"/><stop offset=".5" stop-color="#1b2233"/><stop offset="1" stop-color="#05070c"/></radialGradient></defs><rect width="108" height="108" fill="#e9eaee"/><rect x="31" y="40" width="46" height="32" rx="7" fill="#2a2d33"/><rect x="45" y="35" width="18" height="7" rx="2.5" fill="#2a2d33"/><circle cx="54" cy="56" r="11" fill="#e9eaee"/><circle cx="54" cy="56" r="8.5" fill="url(#l)"/><circle cx="51" cy="53" r="2" fill="#fff" opacity=".6"/>`,
        mono: `<path fill="currentColor" fill-rule="evenodd" d="M38 40h7l2-5h14l2 5h7a7 7 0 0 1 7 7v18a7 7 0 0 1-7 7H38a7 7 0 0 1-7-7V47a7 7 0 0 1 7-7zM54 45a11 11 0 1 0 0 22a11 11 0 1 0 0-22z"/><circle cx="54" cy="56" r="7" fill="currentColor"/>`,
    },
    {
        name: 'Calendar',
        art: `<rect width="108" height="108" fill="#ffffff"/><rect x="32" y="32" width="44" height="44" rx="7" fill="#f3f4f8"/><path d="M32 39a7 7 0 0 1 7-7h30a7 7 0 0 1 7 7v5H32z" fill="#e2483d"/><text x="54" y="69" font-family="Roboto, -apple-system, Helvetica, sans-serif" font-size="22" font-weight="600" text-anchor="middle" fill="#1f2328">30</text>`,
        mono: `<path fill="currentColor" fill-rule="evenodd" d="M39 32h30a7 7 0 0 1 7 7v30a7 7 0 0 1-7 7H39a7 7 0 0 1-7-7V39a7 7 0 0 1 7-7zM36 46v23a3 3 0 0 0 3 3h30a3 3 0 0 0 3-3V46z"/><text x="54" y="67.5" font-family="Roboto, -apple-system, Helvetica, sans-serif" font-size="17" font-weight="700" text-anchor="middle" fill="currentColor">30</text>`,
    },
    {
        name: 'Notes',
        art: `<rect width="108" height="108" fill="#f6c443"/><rect x="34" y="30" width="40" height="48" rx="5" fill="#fffaf0"/><g fill="#e0b13a"><rect x="40" y="42" width="28" height="2.6" rx="1.3"/><rect x="40" y="50" width="28" height="2.6" rx="1.3"/><rect x="40" y="58" width="18" height="2.6" rx="1.3"/></g>`,
        mono: `<path fill="currentColor" fill-rule="evenodd" d="M39 30h30a5 5 0 0 1 5 5v38a5 5 0 0 1-5 5H39a5 5 0 0 1-5-5V35a5 5 0 0 1 5-5zM40 42v3h28v-3zm0 8v3h28v-3zm0 8v3h18v-3z"/>`,
    },
]

const longlist = [
    ['Ink comma', 'one wet brushstroke on rice paper', 'sumi'],
    ['Didone comma', 'a hairline editorial comma, the word as its own punctuation', 'didone'],
    ['Geometric comma', 'circle plus quarter ring in Bauhaus primaries', 'bauhaus'],
    ['Pixel moon', 'an 8-bit comma moon, a save point', 'pixel'],
    ['Sleeping fox', 'tail over nose, curled into a comma', 'fox'],
    ['Fiddlehead', 'a fern frond that has not unfurled yet', 'fiddlehead'],
    ['Comma butterfly', 'Polygonia c-album at rest, its white comma mark showing', 'butterfly'],
    ['Sprouting bean', 'a seed resting, its first shoot curled', 'seed'],
    ['River pebble', 'a comma-shaped stone settling the water', 'pebble'],
    ['Fogged window', 'a comma wiped by finger on breath-fogged glass', 'breath'],
    ['Eclipse', 'light out for a known time, then back', 'eclipse'],
    ['Neon after hours', 'a soft neon comma on concrete', 'neon'],
    ['Kintsugi', 'a bowl mended with gold: the break as healing', 'kintsugi'],
    ['Incense clock', 'a stick burns, smoke curls into a comma', 'incense'],
    ['Papercut dawn', 'hills before sunrise, the light on its way back', 'dawn'],
    ['Snow globe', 'a phone asleep in settling snow', 'globe'],
    ['Door hanger', 'do not disturb, with only a comma', 'hanger'],
    ['Nautilus', 'sealed chambers, still growing, pearl', 'nautilus'],
    ['Cookie cut', 'the end screen’s cookie with a comma cut out', 'cookie'],
    ['Embroidery', 'a comma in satin stitch, needle parked', 'stitch'],
    ['Comma island', 'a survey map of somewhere offline', 'island'],
    ['Wax seal', 'closed now, opened at the right time', 'seal'],
    ['Riso closed eye', 'a sleeping eye under a sun, two inks', 'lid'],
    ['Held breath', 'one air bubble rising slowly underwater', 'bubble'],
    ['Chrysalis', 'jade pupa with gold dots: transformation (cut: same territory as the butterfly)'],
    ['Candle clock', 'a candle with hour notches (cut: too close to incense)'],
    ['Hourglass', 'sand paused mid-fall (cut: generic timer cliché)'],
    ['Sundial', 'the gnomon’s shadow forming a comma (cut: reads as a clock)'],
    ['Dormouse', 'a hibernating dormouse curled tight (cut: a second sleeping creature)'],
    ['Snail', 'retreated into its shell: the slow way out (cut: shell lives in Nautilus)'],
    ['Hedgehog', 'curled into a ball (cut: prickly reads defensive, not calm)'],
    ['Sleep mask', 'a silk eye mask (cut: shares the closed eye with Lid)'],
    ['Tea steam', 'steam over a cup curling into a comma (cut: smoke lives in Incense)'],
    ['Comma moon', 'a crescent whose tip becomes a tail (cut: folded into Pixel)'],
    ['Obsidian slab', 'a black glass phone face with a faint comma reflection (cut: too much like a phone render)'],
    ['Frosted pane', 'glassmorphic panel over colour (cut: generic UI trend)'],
    ['Pause bars', 'two cookie shapes as a media pause (cut: reads as a media player)'],
    ['Padlock', 'a lock with a comma keyhole (cut: lock cliché, and the app avoids lock glyphs)'],
    ['Hammock', 'a tiny figure resting in a hammock strung on a comma (cut: mush at 48dp)'],
    ['Lighthouse off', 'a lighthouse resting by day (cut: lighthouses mean warning)'],
    ['Glow sticker', 'a glow-in-the-dark comma on a ceiling (cut: close to Neon)'],
    ['Topographic eye', 'contour lines of a closed eyelid (cut: contours live in Island)'],
    ['Stained glass', 'a comma in leaded glass (cut: churchy, near a cross)'],
    ['Bookmark', 'a ribbon in a closed book, tail as a comma (cut: shares hanging object with Hanger)'],
    ['Ensō', 'an open brush circle (cut: brush lives in Sumi)'],
    ['Orbit', 'a moon passing behind its planet and back on schedule (cut: astro lives in Eclipse)'],
    ['Cyrillic “кома”', 'the word lettered as a wordmark (cut: unreadable at 48dp for most users)'],
    ['Origami crane', 'a folded paper crane at rest (cut: no tie to the name)'],
]

window.COMA = { icons, neighbours, longlist, comma, cookie }
})()
