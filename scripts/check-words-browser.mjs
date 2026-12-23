#!/usr/bin/env node
// The checker as a visitor uses it: no name asked, a verdict and what comes
// next, letters with jokers, links that keep their dictionary. Local only.
// usage: node scripts/check-words-browser.mjs [filter]   (SCREENSHOT_DIR=… to keep pictures)
import assert from 'node:assert/strict'
import { existsSync } from 'node:fs'
import { mkdir } from 'node:fs/promises'
import { join } from 'node:path'
import puppeteer from 'puppeteer-core'

const base = new URL(process.env.VERIMOTS_TEST_URL || 'http://127.0.0.1:4174')
assert.ok(['127.0.0.1', 'localhost', '[::1]'].includes(base.hostname), 'Use an isolated local server')
const executablePath = process.env.BROWSER_PATH || [
  'C:/Program Files/Google/Chrome/Application/chrome.exe',
  'C:/Program Files (x86)/Microsoft/Edge/Application/msedge.exe',
  '/Applications/Google Chrome.app/Contents/MacOS/Google Chrome',
  '/usr/bin/chromium', '/usr/bin/google-chrome',
].find(existsSync)
assert.ok(executablePath, 'Set BROWSER_PATH to an installed Chrome/Chromium executable')
const shots = process.env.SCREENSHOT_DIR
if (shots) await mkdir(shots, { recursive: true })

const text = (page, sel) => page.$eval(sel, (el) => el.textContent.replace(/\s+/g, ' ').trim())
const visible = (page, sel) => page.$eval(sel, (el) => el.getClientRects().length > 0).catch(() => false)
const type = async (page, value) => {
  await page.click('#q', { count: 3 })
  await page.keyboard.press('Backspace')
  await page.type('#q', value)
}
const names = (page, sel) => page.$$eval(`${sel} [data-word]`, (els) => els.map((el) => el.dataset.word))

const cases = {
  async 'a shared verdict opens without asking for a name'(page, open, shot) {
    await open('/?w=CHEVAL&lang=fr')
    await page.waitForSelector('#verdict.ok')
    await page.waitForSelector('#related details')
    // The session answer is in: a name dialog would be open by now.
    await new Promise((done) => setTimeout(done, 600))
    assert.equal(await page.$('dialog.pn'), null)
    assert.equal(await page.$eval('#related details', (el) => el.open), false, 'no word is given away with a verdict')
    await shot('verdict')
    await page.click('#related summary')
    assert.deepEqual(await names(page, '#related'), ['CHEVALA', 'CHEVALE'])
    await shot('verdict-open')
    // Unfolded for this word only: the next one is folded, and coming back finds it open.
    await page.click('#related [data-word="CHEVALE"]')
    await page.waitForFunction(() => document.querySelector('#related details')?.dataset.key.endsWith(' CHEVALE'))
    assert.equal(await page.$eval('#related details', (el) => el.open), false, 'the next verdict gives no word away')
    await page.click('#verdict [data-def-back]')
    await page.waitForFunction(() => document.querySelector('#related details')?.dataset.key.endsWith(' CHEVAL'))
    assert.equal(await page.$eval('#related details', (el) => el.open), true, 'coming back finds the words unfolded')
    await type(page, 'chevau')
    await page.waitForFunction(() => document.querySelector('#verdict')?.dataset.shown?.endsWith(':CHEVAU'))
    await type(page, 'cheval')
    await page.waitForFunction(() => document.querySelector('#related details')?.dataset.key.endsWith(' CHEVAL'))
    assert.equal(await page.$eval('#related details', (el) => el.open), false, 'looked up again, it gives nothing away')
    await page.reload()
    await page.waitForSelector('#related details')
    assert.equal(await page.$eval('#related details', (el) => el.open), false, 'a new visit starts folded')
    assert.equal(await page.$eval('#live', (el) => el.getAttribute('aria-live')), 'polite')
    await page.waitForFunction(() => /CHEVAL · Jouable · ODS9 · 6 lettres · 14 pts/.test(document.getElementById('live').textContent))
  },
  async 'a refused word leads somewhere'(page, open, shot) {
    await open('/?vue=check&lang=fr')
    await type(page, 'adrese')
    await page.waitForSelector('#verdict.no')
    await page.waitForSelector('#related details')
    await shot('refused')
    await page.click('#related summary')
    assert.equal((await names(page, '#related'))[0], 'ADRESSE')
    await page.click('#related [data-word="ADRESSE"]')
    await page.waitForSelector('#verdict.ok')
    assert.equal(await page.$eval('#q', (el) => el.value), 'ADRESSE')
    await type(page, 'cheval')
    await page.waitForFunction(() => document.querySelector('#verdict')?.dataset.shown?.endsWith(':CHEVAL'))
    await page.click('[data-letters]')
    await page.waitForSelector('#rack-out .group')
    assert.ok((await names(page, '#rack-out')).includes('LEVA'))
    await page.click('[data-letters-back]')
    await page.waitForFunction(() => document.querySelector('#verdict')?.dataset.shown?.endsWith(':CHEVAL'))
    // The lengths follow the letters: eight of them, and no longer choice than that.
    await open('/?vue=tiroir&w=CHEVALES&len=8&lang=fr')
    await page.waitForFunction(() => /^8 lettres/.test(document.querySelector('#rack-out h3')?.textContent || '') || document.querySelector('#rack-out .empty'))
    assert.deepEqual(await page.$$eval('.len-chips button', (els) => els.filter((el) => !el.hidden).map((el) => el.dataset.len)), ['all', '2', '3', '4', '5', '6', '7', '8'])
    assert.equal(await page.$eval('.len-chips [aria-pressed="true"]', (el) => el.dataset.len), '8')
  },
  async 'a question mark is a letter, then a joker'(page, open, shot) {
    await open('/?vue=check&lang=fr')
    await type(page, 'jukebo?')
    await page.waitForSelector('#find-out [data-word="JUKEBOX"]')
    await shot('pattern')
    await page.click('#find-out [data-letters]')
    await page.waitForSelector('#rack-out [data-word="JUKEBOX"]')
    assert.equal(await text(page, '#rack-out [data-word="JUKEBOX"] .pts'), '74', 'seven letters earn the 50 bonus, as in the games and the app')
    assert.equal(await text(page, '#rack-out [data-word="JUKEBOX"] .jk'), 'X')
  },
  async 'a rack holds two jokers and thousands of words stay usable'(page, open, shot) {
    await open('/?vue=tiroir&lang=fr&w=AERTI%3F%3F%3F')
    await page.waitForSelector('#rack-out .group')
    assert.equal(await page.$eval('#q', (el) => el.value), 'AERTI??')
    const first = await page.$$eval('#rack-out .group', (els) => els.map((el) => el.querySelectorAll('.chip').length))
    assert.ok(first.every((n) => n <= 40), `opening chips: ${first}`)
    await shot('rack')
    await page.click('#rack-out [data-more]')
    assert.ok(await page.$eval('#rack-out .group .words', (el) => el.children.length) > 40)
    const target = await page.$eval('#rack-out .group:nth-of-type(2) .chip:nth-child(30)', (el) => {
      el.scrollIntoView({ block: 'center' })
      return { word: el.dataset.word, y: window.scrollY }
    })
    const opened = await page.$eval('#rack-out .group .words', (el) => el.children.length)
    await page.click(`#rack-out .group:nth-of-type(2) [data-word="${target.word}"]`)
    await page.waitForSelector('#verdict.ok [data-rack-back]')
    await page.click('[data-rack-back]')
    // The old results are still in the page: wait for the new ones to take the focus.
    await page.waitForFunction((word) => document.activeElement?.dataset?.word === word, {}, target.word)
    assert.equal(await page.$eval('#rack-out .group .words', (el) => el.children.length), opened, 'an opened group stays open')
    assert.equal(await page.evaluate(() => document.activeElement?.dataset?.word), target.word, 'the word just read keeps the focus')
    assert.equal(await page.$eval('#q', (el) => el.value), 'AERTI??')
    await page.waitForFunction(() => window.scrollY > 0)
  },
  async 'ligatures, counts and links say what they show'(page, open, shot) {
    await open('/?w=c%C5%93ur&lang=fr')
    await page.waitForSelector('#verdict.ok')
    assert.equal(await page.$eval('#q', (el) => el.value), 'COEUR')
    // A new entry silences the previous verdict; the new result is read out.
    await type(page, 'chat')
    await page.waitForFunction(() => document.querySelector('#verdict')?.dataset.shown?.endsWith(':CHAT'))
    await type(page, 'cha?')
    await page.waitForFunction(() => /^\d+ mots/.test(document.getElementById('live').textContent))
    await type(page, 'a?????????')
    await page.waitForFunction(() => /^5063 mots/.test(document.querySelector('#find-out .result-sum')?.textContent || ''))
    assert.match(await text(page, '#find-out h3'), /5063/)
    await shot('count')
    await type(page, 'x')
    await page.click('#clear')
    await page.waitForFunction(() => new URLSearchParams(location.search).get('vue') === 'check')
    await page.reload()
    await page.waitForSelector('#mode-switch [data-nav="check"][aria-current], #mode-switch [data-nav="check"][aria-pressed="true"]')
    // A link to a list must not filter the rack opened after it.
    await open('/?lang=ca&vue=lists&len=3')
    await page.waitForSelector('#lists-out .grid3 .chip')
    assert.equal(await text(page, '.list-switch [aria-pressed="true"]'), '3 lletres')
    await page.click('#mode-switch [data-nav="rack"]')
    await page.type('#q', 'AETRIS')
    await page.waitForSelector('#rack-out .group:nth-of-type(3)')
  },
  async 'a shared draw opens as it was sent'(page, open) {
    await open('/?vue=jeu&d=CANYES&lang=ca&dict=disc')
    await page.waitForFunction(() => document.querySelectorAll('#game-rack .tile').length === 5)
    await page.waitForFunction(() => /wa\.me/.test(document.querySelector('#game-wa')?.href || ''))
    const link = new URL(new URL(await page.$eval('#game-wa', (a) => a.href)).searchParams.get('text').match(/https?:\S+/)[0])
    assert.deepEqual(['vue', 'd', 'lang', 'dict'].map((key) => link.searchParams.get(key)), ['jeu', 'CANYES', 'ca', 'disc'])
    // Whatever was played before in this tab, the draw of the link is the one on the table.
    await page.evaluate(() => sessionStorage.setItem('verimots-mode', 'training'))
    await open('/?vue=jeu&d=MAISONS&lang=fr')
    await page.waitForFunction(() => [...document.querySelectorAll('#game-rack .tile')].map((el) => el.textContent.trim()[0]).sort().join('') === 'AIMNOSS')
    assert.equal(await page.evaluate(() => document.body.classList.contains('training')), false)
  },
  async 'the lists are searched from Listes, with a way back'(page, open, shot) {
    await open('/?vue=lists&lang=fr')
    await page.waitForSelector('#lists-out .grid2 .chip')
    assert.ok(await visible(page, '#q'), 'the field is on the page, with nothing to switch on')
    await page.type('#q', 'chev')
    await page.waitForSelector('#lists-find [data-word="CHEVAL"]')
    assert.equal(await visible(page, '#lists-out'), false, 'the short words make room')
    await shot('lists-search')
    await page.click('#lists-find [data-word="CHEVAL"]')
    await page.waitForSelector('#verdict.ok [data-rack-back]')
    assert.match(await page.$eval('#verdict [data-rack-back]', (el) => el.getAttribute('aria-label')), /CHEV$/)
    await page.click('[data-rack-back]')
    await page.waitForFunction(() => document.activeElement?.dataset.word === 'CHEVAL')
    assert.equal(await page.$eval('#q', (el) => el.value), 'CHEV')
    await page.click('[data-find="suffix"]')
    await page.waitForSelector('#lists-find .empty')
    assert.deepEqual([new URL(page.url()).searchParams.get('vue'), new URL(page.url()).searchParams.get('t')], ['lists', 'suffix'])
    await page.click('#clear')
    await page.waitForFunction(() => document.querySelector('#lists-out')?.getClientRects().length > 0)
    await page.click('[data-find="multi"]')
    assert.equal(await visible(page, '#q'), false, 'combining has its own fields')
    await page.type('#find-start', 'che'); await page.type('#find-end', 'l'); await page.select('#find-length', '6')
    await page.waitForFunction(() => { const words = [...document.querySelectorAll('#lists-find [data-word]')].map((el) => el.dataset.word); return words.includes('CHEVAL') && words.every((w) => /^CHE.{2}L$/.test(w)) })
    await shot('lists-multi')
    // A search shared from the former advanced mode.
    await open('/?w=TION&t=suffix&adv=1&lang=fr')
    await page.waitForFunction(() => /^\d/.test(document.querySelector('#lists-find .result-sum')?.textContent || ''))
    assert.equal(await page.$eval('#mode-switch [data-nav="lists"]', (el) => el.getAttribute('aria-current')), 'page')
    assert.ok((await names(page, '#lists-find')).every((w) => w.endsWith('TION')))
    assert.equal(await page.$('#adv-toggle'), null)
  },
  async 'a listed word the tiles cannot make is neither green nor red'(page, open, shot) {
    await open('/?w=KILO&lang=es&ed=fise')
    await page.waitForSelector('#verdict.warn')
    await shot('unplayable')
    const link = new URL(new URL(await page.$eval('#verdict .wa-mini', (a) => a.href)).searchParams.get('text').match(/https?:\S+/)[0])
    assert.deepEqual([link.searchParams.get('w'), link.searchParams.get('lang'), link.searchParams.get('dict'), link.searchParams.get('ed')], ['KILO', 'es', 'rla', 'fise'])
    await open('/?w=KILO&lang=es&ed=na')
    await page.waitForSelector('#verdict.ok')
  },
  async 'separate Spanish tiles survive a reload'(page, open) {
    await open('/?vue=tiroir&lang=es&w=L%C2%B7LA')
    await page.waitForSelector('#rack-out .chip')
    const before = await names(page, '#rack-out')
    assert.ok(before.includes('AL') && before.includes('LA'))
    await page.reload()
    await page.waitForSelector('#rack-out .chip')
    assert.deepEqual(await names(page, '#rack-out'), before)
  },
  async 'only a game asks for a name, and takes no for an answer'(page, open, shot) {
    await open('/?lang=fr')
    await page.waitForSelector('#game-menu:not([hidden])')
    for (const tab of ['board', 'info', 'check', 'game']) {
      await page.click(`#tabs [data-tab="${tab}"]`)
      await new Promise((done) => setTimeout(done, 250))
      assert.equal(await page.$('dialog.pn'), null, tab)
    }
    await page.click('[data-game="competitive"]')
    await page.waitForSelector('dialog.pn[open]')
    await shot('name')
    const clipped = await page.$eval('.pn-card', (el) => el.scrollWidth > el.clientWidth)
    assert.equal(clipped, false, 'the name card fits the screen')
    await page.click('#pn-close')
    await page.waitForSelector('#game-menu:not([hidden])')
    assert.equal(await page.$('dialog.pn'), null)
    // Word lists are not a game, and games without a ranking need no name.
    for (const game of ['study', 'training']) {
      await open('/?lang=es')
      await page.waitForSelector('#game-menu:not([hidden])')
      await page.click(`[data-game="${game}"]`)
      await new Promise((done) => setTimeout(done, 500))
      assert.equal(await page.$('dialog.pn'), null, game)
    }
  },
  async 'word, letters and lists are one tap apart in four languages'(page, open, shot) {
    for (const lang of ['fr', 'en', 'es', 'ca']) {
      await open(`/?vue=check&lang=${lang}`)
      await page.waitForSelector('#mode-switch:not([hidden])')
      assert.equal(await page.evaluate(() => document.documentElement.scrollWidth > innerWidth), false, lang)
      const boxes = await page.$$eval('#mode-switch button', (els) => els.map((el) => ({ h: el.offsetHeight, cut: el.scrollWidth > el.clientWidth })))
      assert.ok(boxes.every((box) => box.h >= 44 && !box.cut), `${lang} ${JSON.stringify(boxes)}`)
      await page.click('#mode-switch [data-nav="rack"]')
      assert.equal(await visible(page, '#panel-rack'), true)
      await page.click('#mode-switch [data-nav="lists"]')
      await page.waitForSelector('#lists-out .chip')
      await shot(`lists-${lang}`)
      await page.reload()
      await page.waitForSelector('#lists-out .chip')
    }
  },
  async 'a round is played with taps alone'(page, open, shot) {
    await open('/robots.txt')
    const named = await page.evaluate(async () => (await fetch('/api/auth/pseudo', {
      method: 'POST',
      headers: { 'Content-Type': 'application/json' },
      body: JSON.stringify({ pseudo: 'Tap' + Math.floor(Math.random() * 9e6), lang: 'fr' }),
    })).status)
    assert.equal(named, 200)
    await open('/?vue=jeu&lang=fr&play=bingo')
    await page.waitForSelector('#game-rack [data-rack-i]')
    await page.waitForFunction(() => !document.getElementById('game-shuffle').disabled)
    const letters = () => page.$$eval('#game-rack .tile', (els) => els.map((el) => el.firstChild.textContent))
    const field = () => page.$eval('#game-q', (el) => el.value)
    const dealt = await letters()
    await page.click('#game-shuffle')
    const shuffled = await letters()
    assert.notDeepEqual(shuffled, dealt)
    assert.deepEqual([...shuffled].sort(), [...dealt].sort())
    await page.click('#game-alpha')
    assert.deepEqual(await letters(), [...dealt].sort((a, b) => (a === '?') - (b === '?') || a.localeCompare(b, 'fr')))
    await page.click('#game-alpha')
    assert.deepEqual(await letters(), dealt)
    assert.equal(await page.$eval('#game-undo', (el) => el.disabled), true)
    const plain = await page.$$('#game-rack .tile:not(.blank)')
    await plain[0].click()
    await plain[1].click()
    assert.equal((await field()).length, 2)
    await page.focus('#game-q')
    await page.keyboard.press('Space')
    assert.equal((await field()).length, 2, 'the space bar shuffles, it types nothing')
    await page.click('#game-undo')
    assert.equal((await field()).length, 1)
    assert.ok(await text(page, '#game-goal'))
    await shot('bingo')
    await page.click('#find-giveup')
    assert.equal(await visible(page, '#game-result'), false, 'passing asks once more')
    await shot('bingo-pass')
    await page.click('#find-giveup')
    await page.waitForSelector('#game-result:not([hidden])')
    await shot('bingo-result')
    assert.equal(await visible(page, '#game-goal'), false)
    await open('/?vue=jeu&lang=fr&play=training')
    await page.waitForSelector('#training-reveal:not(:disabled)', { visible: true })
    assert.equal(await visible(page, '#training-reveal-word'), true, 'help is on the table, not in a menu')
  },
}

const wanted = process.argv[2] || ''
const browser = await puppeteer.launch({ executablePath, headless: true, args: ['--no-first-run'] })
const failures = []
let checks = 0
try {
  const jobs = Object.entries(cases).filter(([name]) => name.includes(wanted)).flatMap(([name, run]) => [320, 1280].map((width) => ({ name, run, width })))
  const work = async () => {
    for (let job = jobs.shift(); job; job = jobs.shift()) {
      const { name, run, width } = job
      const context = await browser.createBrowserContext()
      const page = await context.newPage()
      page.setDefaultTimeout(12000)
      const errors = []
      page.on('pageerror', (error) => errors.push(error.message))
      await page.setViewport({ width, height: 844 })
      await page.evaluateOnNewDocument(() => localStorage.setItem('pfa87-consent', 'denied'))
      const open = (path) => page.goto(new URL(path, base).href, { waitUntil: 'load', timeout: 20000 })
      const shot = async (id) => { if (shots) await page.screenshot({ path: join(shots, `${id}-${width}.png`) }) }
      try {
        await run(page, open, shot)
        assert.deepEqual(errors, [])
        checks++
        console.log(`PASS ${width} ${name}`)
      } catch (error) {
        failures.push(`${width} ${name}`)
        if (shots) await page.screenshot({ path: join(shots, `FAIL-${name.slice(0, 24).replace(/\W+/g, '-')}-${width}.png`) }).catch(() => {})
        console.log(`FAIL ${width} ${name}\n     ${String(error.message).split('\n').slice(0, 4).join(' ')}${errors.length ? `\n     page: ${errors.join(' | ')}` : ''}`)
      }
      await context.close()
    }
  }
  await Promise.all(Array.from({ length: 4 }, work))
} finally {
  console.log(`${checks} checks passed, ${failures.length} failed`)
  // Chrome on Windows sometimes never confirms the close: do not wait for it.
  await Promise.race([browser.close(), new Promise((done) => setTimeout(done, 3000))])
  browser.process()?.kill()
}
process.exit(failures.length ? 1 : 0)
