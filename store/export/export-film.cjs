const { chromium } = require('playwright-core')
const fs = require('fs')
;(async () => {
    const [, , cfgPath, out, port = '8733'] = process.argv
    if (!cfgPath || !out) { console.error('usage: node export-film.cjs <settings.json> <out.png> [port]'); process.exit(1) }
    const cfg = JSON.parse(fs.readFileSync(cfgPath, 'utf8'))
    const browser = await chromium.launch({ executablePath: process.env.CHROME_PATH })
    const page = await browser.newPage({ viewport: { width: 1400, height: 1100 } })
    const errors = []
    page.on('pageerror', (e) => errors.push(String(e)))
    await page.goto(`http://127.0.0.1:${port}/film-tuner.html#` + new URLSearchParams(cfg).toString())
    await page.waitForTimeout(2500)
    const [w, h, url] = await page.evaluate(() => { const c = document.querySelector('canvas'); return [c.width, c.height, c.toDataURL('image/png')] })
    fs.writeFileSync(out, Buffer.from(url.split(',')[1], 'base64'))
    console.log(out, w, h, errors.join(' | ') || 'no page errors')
    await browser.close()
})()
