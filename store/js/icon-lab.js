;(() => {
const f = (n) => +n.toFixed(2)
const seeded = (seed) => () => {
    seed = (seed + 0x6d2b79f5) | 0
    let t = Math.imul(seed ^ (seed >>> 15), 1 | seed)
    t = (t + Math.imul(t ^ (t >>> 7), 61 | t)) ^ t
    return ((t ^ (t >>> 14)) >>> 0) / 4294967296
}

const grain = (id, { freq = 0.9, dark = 0.1, light = 0.06, seed = 2, w = 108, h = 108, x = 0, y = 0 } = {}) => `
<filter id="${id}-d" x="0" y="0" width="100%" height="100%"><feTurbulence type="fractalNoise" baseFrequency="${freq}" numOctaves="2" seed="${seed}" stitchTiles="stitch"/><feColorMatrix values="0 0 0 0 0 0 0 0 0 0 0 0 0 0 0 ${2 * dark} 0 0 0 ${-dark}"/></filter>
<filter id="${id}-l" x="0" y="0" width="100%" height="100%"><feTurbulence type="fractalNoise" baseFrequency="${freq}" numOctaves="2" seed="${seed + 5}" stitchTiles="stitch"/><feColorMatrix values="0 0 0 0 1 0 0 0 0 1 0 0 0 0 1 ${2 * light} 0 0 0 ${-light}"/></filter>
<rect x="${x}" y="${y}" width="${w}" height="${h}" filter="url(#${id}-d)"/><rect x="${x}" y="${y}" width="${w}" height="${h}" filter="url(#${id}-l)"/>`

const shadow = (id, { dx = 0, dy = 2, blur = 2, color = '#000', opacity = 0.35 } = {}) => `
<filter id="${id}" x="-30%" y="-30%" width="160%" height="160%"><feGaussianBlur in="SourceAlpha" stdDeviation="${blur}"/><feOffset dx="${dx}" dy="${dy}" result="o"/><feFlood flood-color="${color}" flood-opacity="${opacity}"/><feComposite in2="o" operator="in"/><feMerge><feMergeNode/><feMergeNode in="SourceGraphic"/></feMerge></filter>`

const poly = (points, closed = true) => points.map(([x, y], i) => (i ? 'L' : 'M') + f(x) + ' ' + f(y)).join('') + (closed ? 'Z' : '')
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

const FIELDS = ['slug', 'name', 'note', 'style', 'bg', 'fg', 'mono']
const all = []
const problems = {}

const check = (icon) => {
    const errors = []
    for (const k of FIELDS) if (typeof icon[k] !== 'string' || !icon[k].trim()) errors.push(`${k} must be a non-empty string`)
    if (errors.length) return errors
    const ids = new Set()
    for (const layer of ['bg', 'fg', 'mono']) {
        for (const [, id] of icon[layer].matchAll(/\bid="([^"]+)"/g)) {
            if (!id.startsWith(icon.slug + '-')) errors.push(`${layer}: id "${id}" must start with "${icon.slug}-"`)
            if (layer !== 'mono' && ids.has(id)) errors.push(`${layer}: id "${id}" is used twice in bg + fg`)
            if (layer !== 'mono') ids.add(id)
        }
        for (const [, ref] of icon[layer].matchAll(/(?:href|src)="(?!#)([^"]+)"/g)) errors.push(`${layer}: external reference "${ref}"`)
    }
    return errors
}

const add = (icon) => {
    const errors = check(icon)
    if (errors.length) {
        problems[icon.slug || '?'] = errors
        console.error(`icon ${icon.slug}: ${errors.join('; ')}`)
        return
    }
    const i = all.findIndex((x) => x.slug === icon.slug)
    if (i >= 0) all[i] = icon
    else all.push(icon)
}

const neighbours = [
    {
        name: 'Phone',
        art: `<rect width="108" height="108" fill="#2fbf6a"/><rect width="108" height="108" fill="url(#gl)"/><defs><linearGradient id="gl" x1="0" y1="0" x2="0" y2="1"><stop offset="0" stop-color="#fff" stop-opacity=".18"/><stop offset="1" stop-color="#fff" stop-opacity="0"/></linearGradient></defs><path transform="translate(38 38) scale(1.35)" fill="#fff" d="M6.6 10.8c1.4 2.8 3.8 5.1 6.6 6.6l2.2-2.2c.3-.3.7-.4 1-.2 1.1.4 2.3.6 3.6.6.6 0 1 .4 1 1V20c0 .6-.4 1-1 1-9.4 0-17-7.6-17-17 0-.6.4-1 1-1h3.5c.6 0 1 .4 1 1 0 1.3.2 2.5.6 3.6.1.3 0 .7-.2 1z"/>`,
        mono: `<path transform="translate(38 38) scale(1.35)" d="M6.6 10.8c1.4 2.8 3.8 5.1 6.6 6.6l2.2-2.2c.3-.3.7-.4 1-.2 1.1.4 2.3.6 3.6.6.6 0 1 .4 1 1V20c0 .6-.4 1-1 1-9.4 0-17-7.6-17-17 0-.6.4-1 1-1h3.5c.6 0 1 .4 1 1 0 1.3.2 2.5.6 3.6.1.3 0 .7-.2 1z"/>`,
    },
    {
        name: 'Messages',
        art: `<rect width="108" height="108" fill="#d7e3ff"/><path d="M36 38h36a6 6 0 0 1 6 6v18a6 6 0 0 1-6 6H50l-10 8v-8h-4a6 6 0 0 1-6-6V44a6 6 0 0 1 6-6z" fill="#1f5fd6"/><g fill="#d7e3ff"><rect x="40" y="47" width="28" height="3" rx="1.5"/><rect x="40" y="55" width="18" height="3" rx="1.5"/></g>`,
        mono: `<path fill-rule="evenodd" d="M36 38h36a6 6 0 0 1 6 6v18a6 6 0 0 1-6 6H50l-10 8v-8h-4a6 6 0 0 1-6-6V44a6 6 0 0 1 6-6zM41.5 47a1.5 1.5 0 0 0 0 3h25a1.5 1.5 0 0 0 0-3zm0 8a1.5 1.5 0 0 0 0 3h15a1.5 1.5 0 0 0 0-3z"/>`,
    },
    {
        name: 'Camera',
        art: `<defs><radialGradient id="l" cx=".4" cy=".35" r=".7"><stop offset="0" stop-color="#5a6a8a"/><stop offset=".5" stop-color="#1b2233"/><stop offset="1" stop-color="#05070c"/></radialGradient></defs><rect width="108" height="108" fill="#e9eaee"/><rect x="31" y="40" width="46" height="32" rx="7" fill="#2a2d33"/><rect x="45" y="35" width="18" height="7" rx="2.5" fill="#2a2d33"/><circle cx="54" cy="56" r="11" fill="#e9eaee"/><circle cx="54" cy="56" r="8.5" fill="url(#l)"/><circle cx="51" cy="53" r="2" fill="#fff" opacity=".6"/>`,
        mono: `<path fill-rule="evenodd" d="M38 40h7l2-5h14l2 5h7a7 7 0 0 1 7 7v18a7 7 0 0 1-7 7H38a7 7 0 0 1-7-7V47a7 7 0 0 1 7-7zM54 45a11 11 0 1 0 0 22a11 11 0 1 0 0-22z"/><circle cx="54" cy="56" r="7"/>`,
    },
    {
        name: 'Calendar',
        art: `<rect width="108" height="108" fill="#ffffff"/><rect x="32" y="32" width="44" height="44" rx="7" fill="#f3f4f8"/><path d="M32 39a7 7 0 0 1 7-7h30a7 7 0 0 1 7 7v5H32z" fill="#e2483d"/><text x="54" y="69" font-family="Roboto, -apple-system, Helvetica, sans-serif" font-size="22" font-weight="600" text-anchor="middle" fill="#1f2328">30</text>`,
        mono: `<path fill-rule="evenodd" d="M39 32h30a7 7 0 0 1 7 7v30a7 7 0 0 1-7 7H39a7 7 0 0 1-7-7V39a7 7 0 0 1 7-7zM36 46v23a3 3 0 0 0 3 3h30a3 3 0 0 0 3-3V46z"/><text x="54" y="67.5" font-family="Roboto, -apple-system, Helvetica, sans-serif" font-size="17" font-weight="700" text-anchor="middle">30</text>`,
    },
    {
        name: 'Notes',
        art: `<rect width="108" height="108" fill="#f6c443"/><rect x="34" y="30" width="40" height="48" rx="5" fill="#fffaf0"/><g fill="#e0b13a"><rect x="40" y="42" width="28" height="2.6" rx="1.3"/><rect x="40" y="50" width="28" height="2.6" rx="1.3"/><rect x="40" y="58" width="18" height="2.6" rx="1.3"/></g>`,
        mono: `<path fill-rule="evenodd" d="M39 30h30a5 5 0 0 1 5 5v38a5 5 0 0 1-5 5H39a5 5 0 0 1-5-5V35a5 5 0 0 1 5-5zM40 42v3h28v-3zm0 8v3h28v-3zm0 8v3h18v-3z"/>`,
    },
]

window.ICONS = { add, all, problems, neighbours, helpers: { f, seeded, grain, shadow, poly, smooth } }
})()
