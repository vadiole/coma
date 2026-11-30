const { chromium } = require('playwright-core')
const http = require('http')
const fs = require('fs')
const path = require('path')

const root = path.join(__dirname, '..')
const [slug, dir] = process.argv.slice(2)
const types = { '.html': 'text/html', '.js': 'text/javascript', '.css': 'text/css', '.png': 'image/png', '.svg': 'image/svg+xml' }

if (slug && !dir) {
    console.error('usage: node export-icons.cjs                  contact sheets into store/out\n       node export-icons.cjs <slug> <dir>    one icon into <dir>')
    process.exit(2)
}

const serve = () => new Promise((resolve) => {
    const server = http.createServer((req, res) => {
        const file = path.join(root, decodeURIComponent(new URL(req.url, 'http://x').pathname))
        if (!file.startsWith(root + path.sep) || !fs.existsSync(file) || fs.statSync(file).isDirectory()) {
            res.writeHead(404).end()
            return
        }
        res.writeHead(200, { 'Content-Type': types[path.extname(file)] || 'application/octet-stream', 'Cache-Control': 'no-store' })
        fs.createReadStream(file).pipe(res)
    })
    server.listen(0, '127.0.0.1', () => resolve(server))
})

;(async () => {
    const server = await serve()
    const base = `http://127.0.0.1:${server.address().port}/app-icon.html?plain`
    const browser = await chromium.launch({ executablePath: process.env.CHROME_PATH })
    const logs = []
    const page = async (query, viewport, scale) => {
        const p = await browser.newPage({ viewport, deviceScaleFactor: scale })
        p.on('console', (m) => m.type() === 'error' && !m.text().startsWith('Failed to load resource') && !logs.includes(m.text()) && logs.push(m.text()))
        p.on('pageerror', (e) => !logs.includes(String(e)) && logs.push(String(e)))
        await p.goto(`${base}&${query}`)
        await p.waitForFunction(() => document.documentElement.dataset.ready === '1', null, { timeout: 30000 })
        await p.waitForTimeout(300)
        return p
    }
    const shot = async (p, selector, file) => {
        await p.locator(selector).screenshot({ path: file })
        console.log(file)
    }
    let code = 0
    try {
        if (slug) {
            fs.mkdirSync(dir, { recursive: true })
            const solo = await page(`only=${encodeURIComponent(slug)}&view=solo&open=${encodeURIComponent(slug)}`, { width: 1400, height: 1200 }, 1)
            const [entry] = await solo.evaluate(() => window.LAB.entries)
            if (!entry.drawn) throw new Error(`${slug}: ${entry.missing ? `store/js/icons/${slug}.js not found` : entry.errors.join('; ')}`)
            await shot(solo, '#solo', path.join(dir, `${slug}-512.png`))
            const strip = await page(`only=${encodeURIComponent(slug)}&view=solo&open=${encodeURIComponent(slug)}`, { width: 1400, height: 1200 }, 2)
            await shot(strip, '#strip', path.join(dir, `${slug}-48dp-2x.png`))
            const review = await page(`only=${encodeURIComponent(slug)}&view=focus&open=${encodeURIComponent(slug)}&zone=1&launcher=1&themed=0&mask=circle`, { width: 1400, height: 1400 }, 1)
            await shot(review, '#focus', path.join(dir, `${slug}-review.png`))
        } else {
            const out = path.join(root, 'out')
            const sheet = await page('view=sheet', { width: 3072, height: 2048 }, 1)
            const entries = await sheet.evaluate(() => window.LAB.entries)
            for (const e of entries.filter((x) => !x.drawn)) console.error(`skipped ${e.slug}: ${e.missing ? 'no file' : e.errors.join('; ')}`)
            if (!entries.some((x) => x.drawn)) throw new Error('no icon is drawn yet')
            await shot(sheet, '#sheet', path.join(out, 'coma-icons-512.png'))
            const board = await page('view=board', { width: 1400, height: 1200 }, 2)
            await shot(board, '#board', path.join(out, 'coma-icons-48dp-2x.png'))
            logs.length = 0
        }
        if (logs.length) console.error(logs.join('\n'))
    } catch (e) {
        console.error(e.message)
        if (logs.length) console.error(logs.join('\n'))
        code = 1
    }
    await browser.close()
    server.close()
    process.exit(code)
})()
