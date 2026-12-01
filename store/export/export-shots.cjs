const { chromium } = require('playwright-core')
const path = require('path')
const out = process.argv[2]
const only = process.argv[3] && process.argv[3] !== 'all' ? new Set(process.argv[3].split(',')) : null
const port = process.argv[4] || '8733'
const fs = require('fs')
const all = ['lock', 'start', 'undo', 'pause', 'early', 'end', 'widgets', 'privacy', 'feature']
let settings = {}
try { settings = JSON.parse(fs.readFileSync(path.join(__dirname, '..', 'shots.json'), 'utf8')) } catch {}
const frames = all.filter((id) => !(settings.frames && settings.frames[id] && settings.frames[id].off))
for (const file of fs.readdirSync(out)) {
    const [, number, id] = file.match(/^coma-en-(\d+)-([a-z]+)\.png$/) || []
    if (!id) continue
    const at = frames.indexOf(id) + 1
    if (!at || !only || only.has(id)) fs.rmSync(path.join(out, file))
    else if (at !== Number(number)) fs.renameSync(path.join(out, file), path.join(out, `coma-en-${at}-${id}.png`))
}
;(async () => {
    const browser = await chromium.launch({ executablePath: process.env.CHROME_PATH })
    for (const [index, id] of frames.entries()) {
        if (only && !only.has(id)) continue
        const wide = id === 'feature'
        const page = await browser.newPage({ viewport: wide ? { width: 1024, height: 500 } : { width: 1080, height: 1920 }, deviceScaleFactor: wide ? 1 : 2 })
        await page.goto(`http://127.0.0.1:${port}/shots.html?plain&frame=${id}`)
        await page.waitForFunction(async () => {
            await Promise.all([document.fonts.load('24px "Material Symbols Rounded"'), document.fonts.load('480 92px "Google Sans Flex"'), document.fonts.load('500 26px "Google Sans Code"')])
            return document.fonts.check('24px "Material Symbols Rounded"') && document.fonts.check('480 92px "Google Sans Flex"') && document.querySelector('.frame')
        }, null, { timeout: 30000 })
        await page.waitForLoadState('networkidle')
        await page.waitForTimeout(400)
        await page.screenshot({ path: path.join(out, wide ? 'coma-feature-graphic.png' : `coma-en-${index + 1}-${id}.png`) })
        await page.close()
    }
    await browser.close()
})()
