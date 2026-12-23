#!/usr/bin/env node
// The ranking fits its window: pages are turned, never scrolled. The board is
// a made-up one, answered here; nothing is sent to a server. Local only.
// usage: node scripts/check-board-browser.mjs [filter]   (SCREENSHOT_DIR=… to keep pictures)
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

const board = (total, { viewer = 'named', own = total > 29 ? [30] : [] } = {}) => {
  const top = Array.from({ length: total }, (_, i) => ({ rank: i + 1, lang: ['fr', 'en', 'es', 'ca'][i % 4], count: 300 - i, pseudo: i % 5 ? `Player ${i + 1}` : `AnagrammeCurieux${i + 1}`, source: i % 2 ? 'apk' : 'mobile', breakdown: { checks: 3, find: 40, training: 200, bingo: 57 - i % 50 } }))
  return { ok: true, total, top, mine: own.map((rank) => top[rank - 1]).filter(Boolean), viewer }
}
const state = (page) => page.evaluate(() => {
  const nav = document.querySelector('.chrome-bar'), fixed = nav && getComputedStyle(nav).position === 'fixed' && nav.getClientRects().length
  return {
    ranks: [...document.querySelectorAll('.lb-list:not(.lb-own) .lb-row .lb-rank')].map((el) => Number(el.textContent.replace(/\D/g, ''))),
    podium: document.querySelectorAll('.lb-step[data-rank]').length,
    own: document.querySelectorAll('.lb-own .lb-row').length,
    page: document.getElementById('lb-pager').hidden ? '' : document.getElementById('lb-page').textContent,
    scrolls: document.documentElement.scrollHeight - innerHeight,
    wide: document.documentElement.scrollWidth - innerWidth,
    covered: fixed ? Math.round(document.querySelector('.lb-foot').getBoundingClientRect().bottom - nav.getBoundingClientRect().top) : 0,
    cut: [...document.querySelectorAll('.lb-row')].filter((el) => el.scrollHeight > el.clientHeight + 1).length,
  }
})
const settled = (page) => new Promise((done) => setTimeout(done, 300)).then(() => state(page))
const fits = (seen, label) => {
  assert.ok(seen.scrolls <= 0, `${label}: scrolls by ${seen.scrolls}px`)
  assert.ok(seen.wide <= 0, `${label}: ${seen.wide}px too wide`)
  assert.ok(seen.covered <= 0, `${label}: ${seen.covered}px under the tab bar`)
  assert.equal(seen.cut, 0, `${label}: rows with cut content`)
}

// Name, width, height, path. The page of its own keeps a title: it needs a little more on a small phone.
const app = '/?lang=fr&vue=board', own = '/leaderboard.html?lang=fr'
const sizes = [
  ['app', 1920, 1080, app], ['app', 1366, 768, app], ['app', 1280, 640, app], ['app', 1024, 768, app], ['app', 820, 1100, app],
  ['app', 390, 844, app], ['app', 360, 640, app], ['app', 320, 640, app],
  ['page', 1920, 1080, own], ['page', 1366, 768, own], ['page', 820, 1100, own], ['page', 390, 844, own], ['page', 320, 740, own],
]
// The hard cases, on short windows: an invitation, a place in each language,
// enlarged text, a board that shrinks or fails while its last page is open.
const hard = [
  ['invited', 360, 640, app, { viewer: 'none' }], ['invited', 390, 844, app, { viewer: 'unnamed' }], ['invited', 1280, 640, app, { viewer: 'none' }],
  ['four', 360, 640, app, { own: [20, 40, 60, 80] }], ['four', 1280, 640, app, { own: [20, 40, 60, 80] }], ['four', 1024, 600, app, { own: [30] }],
  ['large', 390, 844, app, { text: 1.5 }], ['large', 1366, 768, app, { text: 1.5 }],
  ['shrinks', 1280, 800, app, {}], ['fails', 1366, 768, app, {}],
]
const filter = process.argv[2] || ''
const queue = [...sizes, ...hard].filter(([kind, w]) => `${kind} ${w}`.includes(filter))
const browser = await puppeteer.launch({ executablePath, headless: true, args: ['--no-first-run'] })
const failures = []
let checks = 0
/** Turn every page: nobody is missed, the arrows stay in place, nothing scrolls. */
async function turn(page, seen, total, own) {
  const all = [...seen.ranks]
  const arrow = () => page.$eval('#lb-next', (el) => Math.round(el.getBoundingClientRect().top))
  const level = await arrow()
  for (let turns = 0; turns < 60 && await page.$eval('#lb-next', (el) => el.getAttribute('aria-disabled')) === 'false'; turns++) {
    await page.click('#lb-next')
    seen = await state(page)
    fits(seen, `page ${seen.page}`)
    assert.equal(await arrow(), level, `the arrows moved on page ${seen.page}`)
    if (own.length === 1) assert.equal(seen.own, seen.ranks.includes(own[0]) ? 0 : 1, 'the viewer is always in sight')
    all.push(...seen.ranks)
  }
  assert.deepEqual(all, Array.from({ length: total - 3 }, (_, i) => i + 4))
  return seen
}
async function run([kind, width, height, path, options = {}]) {
  const context = await browser.createBrowserContext(), page = await context.newPage(), errors = []
  let total = 100, answer = 'ok'
  page.on('pageerror', (error) => errors.push(error.message))
  const phone = width < 700
  await page.setViewport({ width, height, isMobile: phone, hasTouch: phone })
  await page.evaluateOnNewDocument((text) => {
    localStorage.setItem('pfa87-consent', 'denied')
    // As a browser that enlarges the text alone would show the names.
    if (text) addEventListener('DOMContentLoaded', () => document.head.insertAdjacentHTML('beforeend', `<style>.lb-name{font-size:${15 * text}px!important}.lb-row .lb-breakdown{font-size:${11.5 * text}px!important}</style>`))
  }, options.text || 0)
  // The service worker would ask the real server.
  await page.setBypassServiceWorker(true)
  await page.setRequestInterception(true)
  page.on('request', (r) => r.url().includes('/api/game/board') ? answer === 'fails' ? r.respond({ status: 503, body: '{}' }) : r.respond({ contentType: 'application/json', body: JSON.stringify(board(total, options)) }) : r.continue())
  try {
    await page.goto(new URL(path, base), { waitUntil: 'domcontentloaded' })
    await page.waitForSelector('.lb-row:not(.lb-ghost)', { timeout: 10000 })
    let seen = await settled(page)
    fits(seen, 'first page')
    assert.equal(seen.podium, 3)
    assert.equal(seen.ranks[0], 4)
    if (shots) await page.screenshot({ path: join(shots, `board-${kind}-${width}.png`) })
    seen = await turn(page, seen, total, options.own || [30])
    assert.equal(await page.evaluate(() => document.activeElement.id), 'lb-next', 'the arrow keeps the focus')
    // The viewer's row leads to its page.
    let kept = seen.ranks[0]
    const place = kind === 'shrinks' ? null : await page.$('.lb-goto')
    if (place) {
      kept = Number(await page.$eval('.lb-own .lb-rank', (el) => el.textContent))
      await place.click()
      seen = await settled(page)
      fits(seen, 'the viewer page')
      assert.ok(seen.ranks.includes(kept), 'the pinned row opens its page')
    }
    if (kind === 'shrinks') {
      // The last page is open when the board comes back shorter.
      total = 32
      await page.click('#lb-refresh')
      await page.waitForFunction(() => document.getElementById('lb-sub').textContent.startsWith('32'), { timeout: 5000 })
      seen = await settled(page)
      const [now, last] = seen.page.split(' / ').map(Number)
      assert.equal(now, last, 'the shorter board shows its last page')
      await page.click('#lb-prev')
      seen = await settled(page)
      assert.equal(seen.page, `${last - 1} / ${last}`, 'one press on Previous turns one page')
      kept = seen.ranks[0]
    }
    if (kind === 'fails') {
      answer = 'fails'
      await page.select('#lb-scope-select', 'all')
      await page.waitForSelector('#lb-retry', { timeout: 5000 })
      assert.equal(await page.$eval('#lb-pager', (el) => el.hidden), true, 'an error has no pages')
      assert.equal(await page.$eval('#lb-status', (el) => el.textContent.length > 0), true)
      answer = 'ok'
      await page.click('#lb-retry')
      await page.waitForSelector('.lb-row:not(.lb-ghost)', { timeout: 5000 })
      seen = await settled(page)
      kept = seen.ranks[0]
    }
    // Another window: still no scrolling, and the player being looked at stays.
    await page.setViewport({ width, height: height + 160, isMobile: phone, hasTouch: phone })
    const taller = await settled(page)
    fits(taller, 'a taller window')
    assert.ok(taller.ranks.includes(kept), `player ${kept} stays on screen`)
    // Few players: one page, no arrows.
    total = 7
    await page.select('#lb-scope-select', 'day')
    await page.waitForFunction(() => document.getElementById('lb-sub').textContent.startsWith('7'), { timeout: 5000 })
    seen = await settled(page)
    fits(seen, 'seven players')
    if (kind !== 'invited') {
      assert.deepEqual(seen.ranks, [4, 5, 6, 7])
      assert.equal(seen.page, '')
    }
    assert.deepEqual(errors, [])
    checks++
    console.log(`ok   ${kind} ${width}x${height}`)
  } catch (error) {
    failures.push(width)
    if (shots) await page.screenshot({ path: join(shots, `FAIL-board-${kind}-${width}.png`) }).catch(() => {})
    console.log(`FAIL ${kind} ${width}x${height}\n     ${String(error.message).split('\n').slice(0, 6).join(' ')}${errors.length ? `\n     page: ${errors.join(' | ')}` : ''}`)
  }
  await context.close()
}
try {
  await Promise.all(Array.from({ length: 4 }, async () => { while (queue.length) await run(queue.shift()) }))
} finally {
  console.log(`${checks} checks passed, ${failures.length} failed`)
  // Chrome on Windows sometimes never confirms the close: do not wait for it.
  await Promise.race([browser.close(), new Promise((done) => setTimeout(done, 3000))])
  browser.process()?.kill()
}
process.exit(failures.length ? 1 : 0)
