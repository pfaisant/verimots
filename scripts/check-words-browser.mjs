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
  async 'the score is the one of a real game, on the card and in the message'(page, open, shot) {
    const line = () => text(page, '[data-calc-open]')
    const sent = () => page.$eval('.wa-mini', (el) => decodeURIComponent(el.href))
    // One K in the bag: the other is a joker.
    await open('/?w=KAYAK&lang=fr&dict=ods')
    await page.waitForSelector('#verdict.ok')
    assert.equal(await line(), '5 lettres · 22 pts')
    assert.match(await text(page, '.calc-bag'), /pas assez de K/)
    assert.match(await sent(), /22 pts/)
    await shot('bag')
    // The letters of the word give it back at the same price.
    await open('/?vue=tiroir&w=PIZZA&lang=fr&dict=ods')
    await page.waitForSelector('#rack-out [data-word="PIZZA"]')
    assert.match(await text(page, '#rack-out [data-word="PIZZA"]'), /15$/)
    await page.click('#rack-out [data-word="PIZZA"]')
    await page.waitForSelector('#verdict.ok')
    assert.equal(await line(), '5 lettres · 15 pts')
    assert.match(await text(page, '.calc-bag'), /pas assez de Z/)
    // The rack's own joker, and its bonus.
    await open('/?vue=tiroir&w=JUKEBO%3F&lang=fr&dict=ods')
    await page.waitForSelector('#rack-out [data-word="JUKEBOX"]')
    await page.click('#rack-out [data-word="JUKEBOX"]')
    await page.waitForSelector('#verdict.ok')
    const shown = await line()
    assert.match(shown, /24 \+ 50 = 74\spts/)
    assert.match(await sent(), /24 \+ 50 = 74\spts/)
    // The definition comes after the count: it leaves it alone.
    await page.waitForSelector('#defs h3, #defs .pos, #defs li', { timeout: 6000 }).catch(() => {})
    assert.equal(await line(), shown)
    assert.match(await sent(), /24 \+ 50 = 74\spts/)
    // Six tiles around a letter of the board never earn the 50 points.
    await open('/?vue=tiroir&w=TATIONS&b=S&lang=fr&dict=ods')
    await page.waitForSelector('#rack-out [data-word="STATION"]')
    await page.$eval('#rack-out [data-word="STATION"]', (el) => el.click())
    await page.waitForSelector('#verdict.ok')
    await page.click('[data-calc-open]')
    assert.equal(await page.$('[data-calc-bonus]'), null)
  },
  async 'another place of the board letter keeps the focus on its button'(page, open) {
    await open('/?vue=tiroir&w=AERTINS&b=E&lang=fr&dict=ods')
    await page.waitForSelector('#rack-out [data-word="ARENITES"]')
    await page.$eval('#rack-out [data-word="ARENITES"]', (el) => el.click())
    await page.waitForSelector('#verdict.ok')
    await page.click('[data-calc-i].is-placed')
    const at = () => page.$$eval('[data-calc-i]', (els) => els.findIndex((el) => el.classList.contains('is-placed')))
    const before = await at()
    await page.focus('[data-calc-spot]')
    await page.keyboard.press('Enter')
    assert.notEqual(await at(), before)
    assert.equal(await page.evaluate(() => document.activeElement?.matches('[data-calc-spot]') && document.activeElement.getClientRects().length > 0), true)
    await page.keyboard.press('Enter')
    assert.equal(await at(), before)
  },
  async 'another set of tiles forgets the bonus of the first'(page, open) {
    await open('/?vue=tiroir&w=CHORIZOS&lang=es&dict=rla&ed=fise')
    await page.waitForSelector('#rack-out [data-word="CHORIZOS"]')
    await page.click('#rack-out [data-word="CHORIZOS"]')
    await page.waitForSelector('#verdict.ok')
    assert.match(await text(page, '[data-calc-open]'), /70 ptos/)
    await page.evaluate(() => document.querySelector('.es-edition-opt[data-es-edition="na"]').click())
    await page.waitForFunction(() => /8 fichas · 21 ptos/.test(document.querySelector('[data-calc-open]')?.textContent || ''))
  },
  async 'what is typed slowly means what is pasted'(page, open) {
    const slow = async (value) => {
      await page.click('#q', { count: 3 })
      await page.keyboard.press('Backspace')
      await page.type('#q', value, { delay: 70 })
    }
    await open('/?vue=check&lang=fr&dict=ods')
    await slow('cheval,ex')
    await page.waitForFunction(() => document.querySelectorAll('.play-word.is-ok').length === 2)
    assert.equal(await page.$eval('#q', (el) => el.value), 'CHEVAL EX')
    await open('/?vue=check&lang=ca&dict=disc')
    for (const typed of ['casa col.legi', 'casa col-legi']) {
      await slow(typed)
      await page.waitForFunction(() => document.querySelectorAll('.play-word.is-ok').length === 2)
      assert.equal(await page.$eval('#q', (el) => el.value), 'CASA COL·LEGI')
    }
    // The key of the tile keeps the word before it.
    await slow('casa co')
    await page.click('#q-gem')
    assert.equal(await page.$eval('#q', (el) => el.value), 'CASA COL·L')
    await slow('col-legi')
    await page.waitForFunction(() => document.querySelector('#verdict')?.dataset.shown?.endsWith('COL·LEGI'))
    await slow('collegi')
    await page.waitForFunction(() => document.querySelector('#verdict')?.dataset.shown?.endsWith(':COLLEGI'))
  },
  async 'a late definition does not undo the next answer'(page, open) {
    // Held in the page: Puppeteer's own interception leaves the worker's modules pending now and then.
    await page.evaluateOnNewDocument(() => {
      const fetched = window.fetch
      window.fetch = async (...args) => {
        if (/define/.test(String(args[0]?.url || args[0]))) await new Promise((done) => setTimeout(done, 900))
        return fetched(...args)
      }
    })
    await open('/?w=CHAT&lang=fr&dict=ods')
    await page.waitForSelector('#verdict.ok')
    await page.focus('#q')
    await page.$eval('#q', (el) => el.setSelectionRange(2, 2))
    await page.keyboard.type(' ')
    await page.waitForSelector('#verdict.no .play-words')
    await new Promise((done) => setTimeout(done, 1500))
    assert.equal(await page.$$eval('.play-word.is-no', (els) => els.length), 2)
  },
  async 'a slow list says it is loading'(page, open) {
    await page.evaluateOnNewDocument(() => {
      const Real = window.Worker
      window.Worker = class extends Real { postMessage(...args) { setTimeout(() => super.postMessage(...args), 1500) } }
    })
    await open('/?w=CHAT&lang=fr&dict=ods')
    await page.waitForSelector('#verdict .pending')
    await page.waitForSelector('#verdict.ok')
    await open('/?vue=tiroir&w=CHAT&lang=fr&dict=ods')
    await page.waitForSelector('#rack-out .pending')
    await page.waitForSelector('#rack-out .chip')
  },
  async 'a list holds no word longer than a line of the board'(page, open) {
    await open('/?vue=lists&t=multi&start=ACHA&end=MIENTO&lang=es&dict=rla&ed=na')
    await page.waitForSelector('#lists-find .chip, #lists-find .empty')
    assert.equal((await names(page, '#lists-find')).includes('ACHABACANAMIENTO'), false)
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
    await page.waitForSelector('#clear', { visible: true })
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
  async 'a word is counted as it lies on the board'(page, open, shot) {
    const points = () => text(page, '[data-calc-open]')
    await open('/?w=JOUERONS&lang=fr')
    await page.waitForSelector('#verdict.ok')
    assert.equal(await points(), '8 lettres · 15 pts')
    assert.equal(await visible(page, '#word-calc'), false, 'the verdict stays bare until a tile is touched')
    const tiles = await page.$$eval('.word-tiles .tile', (els) => els.map((el) => { const box = el.getBoundingClientRect(); return { x: box.right, y: box.top } }))
    assert.ok(tiles.every((tile) => tile.x <= page.viewport().width), 'every tile is on the screen')
    await page.click('[data-calc-i="0"]')
    await page.click('[data-calc-sq="L3"]')
    assert.equal(await points(), '31 pts')
    await page.click('[data-calc-i="4"]')
    await page.click('[data-calc-sq="W2"]')
    await page.click('[data-calc-bonus]')
    assert.equal(await points(), '31 × 2 + 50 = 112 pts')
    await shot('calc')
    // A blank on a word square is worth nothing, the square still counts.
    await page.click('[data-calc-blank]')
    assert.equal(await points(), '30 × 2 + 50 = 110 pts')
    assert.match(await page.$eval('[data-calc-i="4"]', (el) => el.getAttribute('aria-label')), /^R, lettre 5 sur 8, 0 point, Joker, mot compte double$/)
    await page.waitForFunction(() => /^30 × 2 \+ 50 = 110\spts$/.test(document.getElementById('live').textContent))
    assert.match(new URL(await page.$eval('#verdict .wa-mini', (a) => a.href)).searchParams.get('text'), /30 × 2 \+ 50 = 110\spts/)
    // The late definition leaves the count alone.
    await page.waitForFunction(() => !document.querySelector('#defs .pending'))
    assert.equal(await points(), '30 × 2 + 50 = 110 pts')
    await page.click('[data-calc-reset]')
    assert.equal(await points(), '15 pts')
    // By keyboard: one stop for the tiles, arrows between them, Escape to leave.
    await page.focus('.word-tiles [tabindex="0"]')
    await page.keyboard.press('Home'); await page.keyboard.press('ArrowRight'); await page.keyboard.press('Enter')
    assert.equal(await page.evaluate(() => document.activeElement.dataset.calcI), '1')
    assert.equal(await page.$$eval('.word-tiles [tabindex="0"]', (els) => els.length), 1)
    await page.keyboard.press('Escape')
    assert.equal(await visible(page, '#word-calc'), false)
    assert.equal(await page.evaluate(() => document.activeElement.hasAttribute('data-calc-open')), true)
    // Another word starts from its own letters.
    await type(page, 'chat')
    await page.waitForFunction(() => document.querySelector('[data-calc-open]')?.textContent.trim() === '4 lettres · 9 pts')
    await open('/?w=KILO&lang=es&ed=fise')
    await page.waitForSelector('#verdict.warn')
    assert.equal(await page.$('[data-calc-open]'), null, 'nothing to count when it cannot be played')
  },
  async 'letters of the board join the rack, and the count follows the word'(page, open, shot) {
    await open('/?vue=tiroir&lang=fr')
    assert.equal(await visible(page, '#on-board'), false, 'no board without a rack')
    await page.type('#q', 'AERTINS')
    await page.waitForSelector('#rack-out .chip')
    await page.type('#q-board', 'e')
    await page.waitForFunction(() => /autour de E/.test(document.querySelector('#rack-out .result-sum')?.textContent || ''))
    assert.match(await text(page, '#rack-out h3'), /^8 lettres · 15 · prime de 50 comprise$/)
    assert.equal(await text(page, '#rack-out [data-word="ARENITES"] .bd'), 'E')
    assert.equal(await page.$eval('#rack-out [data-word="ARENITES"]', (el) => el.getAttribute('aria-label')), 'ARENITES, 58 points, E sur le plateau')
    assert.deepEqual(await page.$$eval('.len-chips button', (els) => els.filter((el) => !el.hidden).map((el) => el.dataset.len)), ['all', '2', '3', '4', '5', '6', '7', '8'])
    assert.equal(new Set(await page.$$eval('.len-chips button', (els) => els.filter((el) => !el.hidden).map((el) => el.offsetTop))).size, 1, 'the lengths hold on one line')
    assert.equal(await page.evaluate(() => document.documentElement.scrollWidth > innerWidth), false)
    await shot('around')
    const link = page.url()
    assert.equal(new URL(link).searchParams.get('b'), 'E')
    await page.$eval('#rack-out [data-word="ARENITES"]', (el) => el.click())
    await page.waitForSelector('#verdict.ok')
    assert.equal(await text(page, '[data-calc-open]'), '8 + 50 = 58 pts')
    // The E of the board has no square left; it could be the other one.
    await page.click('[data-calc-i="2"]')
    assert.equal(await visible(page, '.calc-squares'), false)
    await page.click('[data-calc-spot]')
    // The E it leaves is one of the rack's; the choice stays in view.
    assert.equal(await visible(page, '[data-calc-spot]'), true)
    assert.equal(await text(page, '.calc-placed span'), 'E sur le plateau')
    assert.equal(await visible(page, '.calc-squares'), true)
    assert.deepEqual(await page.$$eval('.word-tiles .is-placed', (els) => els.map((el) => el.dataset.calcI)), ['6'])
    await page.click('[data-calc-sq="W2"]')
    assert.equal(await text(page, '[data-calc-open]'), '8 × 2 + 50 = 66 pts')
    await shot('around-word')
    await page.click('[data-rack-back]')
    await page.waitForFunction(() => document.activeElement?.dataset?.word === 'ARENITES')
    assert.equal(await page.$eval('#q-board', (el) => el.value), 'E')
    // A blank already on the board is written as the letter it stands for.
    await page.click('#board-clear')
    await page.type('#q-board', '?')
    await page.waitForFunction(() => /Joker déjà posé/.test(document.getElementById('board-help').textContent))
    assert.equal(await page.$eval('#q-board', (el) => el.value), '')
    await open(link)
    await page.waitForSelector('#rack-out [data-word="ARENITES"]')
    assert.equal(await page.$eval('#q-board', (el) => el.value), 'E')
    await page.click('#clear')
    await page.waitForFunction(() => /au moins une/.test(document.getElementById('rack-out').textContent))
  },
  async 'the longest sums leave the share button in the card'(page, open, shot) {
    for (const [query, sum] of [['w=ANTICONCEPTIU&lang=ca&dict=disc', '17 × 9 + 50 = 203 punts'], ['w=JUGABAN&lang=es&dict=rla', '17 × 3 + 50 = 101 ptos']]) {
      await open(`/?${query}`)
      await page.waitForSelector('#verdict.ok')
      for (const i of [0, 7]) {
        if (!await page.$(`[data-calc-i="${i}"]`)) continue
        await page.click(`[data-calc-i="${i}"]`)
        await page.click('[data-calc-sq="W3"]')
      }
      await page.click('[data-calc-bonus]')
      assert.equal((await text(page, '[data-calc-open]')).replace(/\s+/g, ' '), sum)
      const [card, share] = await page.evaluate(() => ['#verdict', '#verdict .wa-mini'].map((s) => document.querySelector(s).getBoundingClientRect().right))
      assert.ok(share <= card - 8, `the share button ends at ${share}, the card at ${card}`)
      assert.deepEqual(await page.$$eval('.calc-row button', (els) => els.filter((el) => el.scrollHeight > el.clientHeight).length), 0)
    }
    await shot('long-sum')
  },
  async 'a joker stays a joker when its word is opened'(page, open) {
    await open('/?vue=tiroir&w=JUKEBO%3F&lang=fr')
    await page.waitForSelector('#rack-out [data-word="JUKEBOX"]')
    await page.$eval('#rack-out [data-word="JUKEBOX"]', (el) => el.click())
    await page.waitForSelector('#verdict.ok')
    assert.equal(await text(page, '[data-calc-open]'), '24 + 50 = 74 pts')
    assert.equal(await page.$eval('[data-calc-i="6"]', (el) => el.classList.contains('blank')), true)
    // Looked up on its own, the word has its printed value again.
    await type(page, 'jukebox')
    await page.waitForFunction(() => document.querySelector('[data-calc-open]')?.textContent.trim() === '7 lettres · 34 pts')
  },
  async 'nothing typed is cut, and lengths follow the rack'(page, open) {
    await open('/?vue=check&lang=fr')
    await type(page, 'abandonneraientx')
    await page.waitForSelector('#verdict.no .too-long')
    assert.equal(await page.$eval('#q', (el) => el.value), 'ABANDONNERAIENTX')
    await page.keyboard.press('Backspace')
    await page.waitForSelector('#verdict.ok')
    await open('/?vue=tiroir&w=MAISONS&len=7&lang=fr')
    await page.waitForSelector('#rack-out .chip')
    await page.focus('#q'); await page.keyboard.press('End'); await page.keyboard.press('Backspace')
    await page.waitForFunction(() => /^6 lettres/.test(document.querySelector('#rack-out h3')?.textContent || ''))
    assert.equal(await page.$eval('.len-chips [aria-pressed="true"]', (el) => el.dataset.len), 'all')
    assert.equal(await page.$eval('.len-chips [data-len="7"]', (el) => el.disabled), true)
    // A tile of the rack says what a tap does.
    assert.equal(await page.$eval('#rack-preview .tile', (el) => el.getAttribute('aria-label')), 'Retirer M')
    await page.click('#q-joker')
    await page.waitForFunction(() => document.querySelector('#rack-preview .blank')?.getAttribute('aria-label') === 'Retirer le joker')
    assert.equal(await page.$('#rack-preview [aria-controls]'), null)
  },
  async 'every search has an address and a way back'(page, open) {
    await open('/?vue=check&lang=es&w=KILO&ed=fise')
    await page.waitForSelector('#verdict.warn')
    assert.equal(new URL(page.url()).searchParams.get('ed'), 'fise', 'the same verdict on another phone')
    await open('/?vue=lists&lang=fr')
    await page.click('[data-find="multi"]')
    await page.type('#find-start', 'che'); await page.type('#find-end', 'l'); await page.select('#find-length', '6')
    await page.waitForFunction(() => new URLSearchParams(location.search).get('n') === '6' && document.querySelector('#lists-find [data-word="CHEVAL"]'))
    await page.reload()
    await page.waitForSelector('#lists-find [data-word="CHEVAL"]')
    assert.ok((await names(page, '#lists-find')).every((w) => /^CHE.{2}L$/.test(w)))
    // From a pattern to a word, and back to the pattern.
    await open('/?vue=check&lang=fr')
    await page.type('#q', 'ch')
    await page.click('#q-unknown')
    assert.equal(await page.$eval('#q', (el) => el.value), 'CH?')
    await page.type('#q', 't')
    await page.waitForSelector('#find-out [data-word="CHAT"]')
    await page.$eval('#find-out [data-word="CHAT"]', (el) => el.click())
    await page.waitForSelector('#verdict.ok [data-rack-back]')
    await page.click('[data-rack-back]')
    await page.waitForFunction(() => document.activeElement?.dataset?.word === 'CHAT')
    assert.equal(await page.$eval('#q', (el) => el.value), 'CH?T')
    // Coming back to the field, the last word is selected: the next one replaces it.
    await type(page, 'chat')
    await page.waitForSelector('#verdict.ok')
    await page.evaluate(() => document.activeElement.blur())
    await page.click('#q')
    await page.keyboard.type('os')
    await page.waitForFunction(() => document.querySelector('#verdict')?.dataset.shown?.endsWith(':OS'))
  },
  async 'the Catalan double L is read however it is typed'(page, open) {
    for (const typed of ['COL-LEGI', 'COL.LEGI', 'COL·LEGI']) {
      await open(`/?lang=ca&w=${encodeURIComponent(typed)}`)
      await page.waitForSelector('#verdict.ok')
      assert.equal(await text(page, '[data-calc-open]'), '6 fitxes · 18 punts', typed)
    }
  },
  async 'every word of a play is checked at once'(page, open, shot) {
    await open('/?vue=check&lang=fr')
    await page.type('#q', 'cheval ex, aiz')
    await page.waitForFunction(() => document.querySelectorAll('.play-word').length === 3)
    await page.waitForFunction(() => document.querySelector('.play-word.is-no')?.dataset.word === 'AIZ')
    assert.equal(await page.$eval('#q', (el) => el.value), 'CHEVAL EX AIZ')
    assert.match(await text(page, '#verdict .status'), /^1 mot refusé · ODS9$/)
    assert.equal(await text(page, '.play-word[data-word="CHEVAL"] span'), '14 pts')
    assert.equal(await page.$('#related details'), null, 'no word is given away')
    assert.match(await page.evaluate(() => location.search), /w=CHEVAL\+EX\+AIZ/)
    await shot('several')
    await page.click('.play-word[data-word="CHEVAL"]')
    await page.waitForSelector('#verdict [data-calc-open]')
    assert.equal(await text(page, '#verdict .def-back'), 'CHEVAL EX AIZ')
    await page.click('#verdict .def-back')
    await page.waitForSelector('.play-word.is-no')
    assert.equal(await page.evaluate(() => document.activeElement.dataset.word), 'CHEVAL', 'back on the word that was opened')
    await page.reload()
    await page.waitForSelector('.play-word.is-no')
    await type(page, 'cheval ')
    await page.waitForSelector('#verdict [data-calc-open]')
    assert.equal(await page.$eval('#q', (el) => el.value), 'CHEVAL ', 'a space waits for the next word')
    await page.type('#q', 'e')
    await new Promise((done) => setTimeout(done, 200))
    assert.equal(await page.$eval('#verdict', (el) => el.dataset.shown.split(':').pop()), 'CHEVAL', 'a lone letter is a word being typed')
    await page.type('#q', 'x')
    await page.waitForSelector('.play-word')
    assert.match(await text(page, '#verdict .status'), /^Tous jouables · ODS9$/)
    await type(page, 's abstenir')
    await page.waitForFunction(() => document.querySelector('#verdict')?.dataset.shown?.endsWith(':SABSTENIR'))
  },
  async 'the word list is chosen where the word is checked'(page, open, shot) {
    await open('/?w=QI&lang=en&dict=wow24')
    await page.waitForSelector('#verdict.ok')
    await page.click('#dict-line')
    await page.waitForSelector('#dict-pop:not([hidden])')
    await shot('dict-pop')
    const box = await page.$eval('#dict-pop', (el) => { const r = el.getBoundingClientRect(); return [r.left >= 0, r.right <= innerWidth] })
    assert.deepEqual(box, [true, true])
    await page.keyboard.press('Escape')
    assert.equal(await visible(page, '#dict-pop'), false)
    assert.equal(await page.evaluate(() => document.activeElement.id), 'dict-line')
    await page.click('#dict-line')
    await page.click('#dict-pop [data-dict="csw"]')
    await page.waitForFunction(() => /dict=csw/.test(location.search) && document.querySelector('#verdict.ok'))
    assert.equal(await visible(page, '#panel-check, [data-panel="check"]'), true, 'still on the word')
    assert.equal(await page.$eval('#q', (el) => el.value), 'QI')
  },
  async 'a word opened from combined filters goes back to the lists'(page, open) {
    await open('/?w=CHEVAL&lang=fr')
    await page.waitForSelector('#verdict.ok')
    await page.click('#mode-switch [data-nav="lists"]')
    await page.waitForSelector('[data-find="multi"]')
    await page.click('[data-find="multi"]')
    await page.type('#find-start', 'JUK')
    await page.waitForSelector('#lists-find .chip')
    await page.click('#lists-find .chip')
    await page.waitForSelector('#verdict .def-back')
    assert.equal(await text(page, '#verdict .def-back'), 'Listes')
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
