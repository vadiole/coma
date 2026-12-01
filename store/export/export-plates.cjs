const { chromium } = require('playwright-core')
const fs = require('fs')
const path = require('path')
;(async () => {
    const [, , listPath, outDir, only, port = '8732'] = process.argv
    if (!listPath || !outDir) { console.error('usage: node export-plates.cjs <plates.json> <out dir> [name,name] [port]'); process.exit(1) }
    const { base, common = {}, plates } = JSON.parse(fs.readFileSync(listPath, 'utf8'))
    const baseCfg = JSON.parse(fs.readFileSync(path.resolve(path.dirname(listPath), base), 'utf8'))
    const wanted = only && only !== 'all' ? new Set(only.split(',')) : null
    fs.mkdirSync(outDir, { recursive: true })
    const browser = await chromium.launch({ executablePath: process.env.CHROME_PATH })
    const page = await browser.newPage({ viewport: { width: 1400, height: 1100 } })
    page.on('pageerror', (e) => console.error(String(e)))
    for (const plate of plates) {
        if (wanted && !wanted.has(plate.name)) continue
        const cfg = { ...baseCfg, ...common, ...plate.film }
        await page.goto('about:blank')
        await page.goto(`http://127.0.0.1:${port}/film-tuner.html?field=${plate.field || 1024}#` + new URLSearchParams(cfg).toString())
        await page.waitForFunction(() => document.documentElement.dataset.ready === '1', null, { timeout: 60000 })
        const url = await page.evaluate((res) => { render(res); return document.getElementById('gl').toDataURL('image/png') }, plate.res)
        const file = path.join(outDir, `${plate.name}.png`)
        fs.writeFileSync(file, Buffer.from(url.split(',')[1], 'base64'))
        console.log(file, plate.res)
    }
    await browser.close()
})()
