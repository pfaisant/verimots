import test from 'node:test'
import assert from 'node:assert/strict'
import { readFileSync } from 'node:fs'
import vm from 'node:vm'
import { flagSvg } from '../web/flags.js'
import { icon } from '../web/icons.js'
import { tileSpec } from '../web/tiles.js'

// Run the production renderer with an inert DOM and controllable network.
// This exercises mounting, filters, stale replies and in-app navigation without
// depending on a browser allowing any iframe or on the live leaderboard data.
function setup(t, opts = {}) {
  const ids = new Map()
  const buttons = []
  function element(attrs = {}) {
    const listeners = new Map()
    const node = {
      attrs, dataset: {}, children: [], classList: { add() {}, remove() {}, toggle() {}, contains: () => false },
      setAttribute(key, value) { this.attrs[key] = value },
      getAttribute(key) { return this.attrs[key] },
      addEventListener(type, fn, options = {}) {
        const list = listeners.get(type) || []
        list.push(fn); listeners.set(type, list)
        options.signal?.addEventListener('abort', () => listeners.set(type, list.filter(f => f !== fn)), { once: true })
      },
      fire(type, target = node) { for (const fn of listeners.get(type) || []) fn({ target, preventDefault() { this.prevented = true } }) },
      closest(selector) {
        const attr = selector.match(/^button\[data-(\w+)\]$/)?.[1]
        return attr && attr in this.dataset || selector === `#${attrs.id}` || selector === 'a[href]' && this.href ? this : null
      },
      querySelector(selector) { return selector.startsWith('#') ? ids.get(selector.slice(1)) : null },
      querySelectorAll(selector) {
        const attr = selector.match(/^\[data-(\w+)\]$/)?.[1]
        return buttons.filter(b => attr in b.dataset)
      },
    }
    let html = ''
    Object.defineProperty(node, 'innerHTML', {
      get: () => html,
      set(value) {
        html = value
        node.children = value ? [{}] : []
        for (const match of value.matchAll(/<(\w+)\b([^>]*)>/g)) {
          const attrs = Object.fromEntries([...match[2].matchAll(/([\w-]+)="([^"]*)"/g)].map(m => [m[1], m[2]]))
          if (!attrs.id && match[1] !== 'button') continue
          const child = element(attrs)
          if (attrs.id) ids.set(attrs.id, child)
          for (const [key, val] of Object.entries(attrs)) if (key.startsWith('data-')) child.dataset[key.slice(5)] = val
          if (match[1] === 'button') buttons.push(child)
        }
      },
    })
    return node
  }
  const root = element()
  const requests = [], urls = []
  const documentEvents = new Map()
  const document = {
    body: element(), documentElement: {}, hidden: false, querySelectorAll: () => [], getElementById: () => element(),
    addEventListener: (type, fn) => documentEvents.set(type, fn),
  }
  const context = vm.createContext({
    root, opts, document, navigator: { language: 'en' }, window: { matchMedia: () => ({ matches: false, addEventListener() {} }) },
    location: new URL('https://s.pfa87.cc/?lang=en&vue=board'), history: { replaceState: (_, __, url) => urls.push(url) },
    localStorage: { getItem: key => opts.storage?.get(key) ?? null, setItem: (key, value) => opts.storage?.set(key, value) },
    URL, URLSearchParams, AbortController, setTimeout, clearTimeout, flagSvg, icon, tileSpec,
    __verimotsBoard: opts.early || null,
    fetch: (url, options) => new Promise((resolve, reject) => requests.push({ url, options, resolve, reject })),
  })
  const source = readFileSync(new URL('../web/leaderboard.js', import.meta.url), 'utf8')
  vm.runInContext(source.replace(/^import .*$/gm, '').replace(/^export /gm, ''), context)
  const api = vm.runInContext('mountLeaderboard(root, opts)', context)
  t.after(api.dispose)
  const reply = (index, data = {}, ok = true) => requests[index].resolve({ ok, json: async () => ({ ok, top: [], ...data }) })
  const button = (attr, value) => buttons.find(b => b.dataset[attr] === value)
  const select = attr => ids.get(`lb-${attr}-select`)
  const change = (attr, value) => { const control = select(attr); control.value = value; control.fire('change') }
  return { api, root, requests, urls, ids, reply, button, select, change, element, document, documentEvents, context }
}
const flush = () => new Promise(resolve => setImmediate(resolve))

test('the app mounts leaderboard rows directly and escapes public player names', async t => {
  const ui = setup(t, { lang: 'en' })
  assert.doesNotMatch(ui.root.innerHTML, /iframe/i)
  // Inclusive defaults since 21 Sep 2026: all activities, all languages, last 7 days.
  assert.equal(ui.requests[0].url, '/api/game/board?category=combined&scope=7d&lang=any')
  assert.equal(ui.requests[0].options.credentials, 'include')
  ui.reply(0, { total: 1, top: [{ rank: 1, lang: 'en', count: 12, pseudo: '<img src=x onerror=alert(1)>' }] })
  await ui.api.ready
  assert.match(ui.ids.get('lb-sections').innerHTML, /&lt;img src=x onerror=alert\(1\)&gt;/)
  assert.doesNotMatch(ui.ids.get('lb-sections').innerHTML, /<img/)
  assert.equal(ui.ids.get('lb-sections').getAttribute('aria-busy'), 'false')
})

test('changing filters keeps app navigation and ignores an older response', async t => {
  const ui = setup(t, { lang: 'en' })
  const control = ui.select('category')
  ui.change('category', 'bingo')
  assert.equal(ui.requests[0].options.signal.aborted, true)
  assert.match(ui.requests[1].url, /category=bingo/)
  ui.reply(1, { top: [{ rank: 1, lang: 'fr', points: 500, percent: 50, plays: 10, pseudo: 'Current player' }] })
  await flush()
  ui.reply(0, { top: [{ rank: 1, count: 99, pseudo: 'Stale player' }] })
  await ui.api.ready
  assert.match(ui.ids.get('lb-sections').innerHTML, /Current player/)
  assert.doesNotMatch(ui.ids.get('lb-sections').innerHTML, /Stale player/)
  assert.equal(ui.select('category'), control)
  assert.equal(control.value, 'bingo')
  assert.equal(control.getAttribute('aria-label'), 'Category')
  ui.change('scope', 'all')
  assert.match(ui.requests[2].url, /category=bingo&scope=all&lang=any/)
  ui.reply(2)
  await flush()
  ui.change('board', 'en')
  ui.change('scope', '30d')
  assert.match(ui.requests[4].url, /category=bingo&scope=30d&lang=en/)
  assert.deepEqual(ui.urls, [])
})

test('filters restore from this device and the period list matches the APK', async t => {
  const store = new Map([['verimots-lb', JSON.stringify({ category: 'find', scope: '30d', board: 'ca' })]])
  const ui = setup(t, { lang: 'en', storage: store })
  assert.equal(ui.requests[0].url, '/api/game/board?category=find&scope=30d&lang=ca')
  const scopes = [...ui.select('scope').innerHTML.matchAll(/value="([^"]+)"/g)].map(m => m[1])
  assert.deepEqual(scopes, ['day', '3d', 'week', '7d', '30d', 'all'])
  ui.change('scope', '7d')
  assert.deepEqual(JSON.parse(store.get('verimots-lb')), { category: 'find', scope: '7d', board: 'ca' })
})

test('an unavailable board offers retry and recovers without a fake empty ranking', async t => {
  const ui = setup(t, { lang: 'en' })
  ui.reply(0, {}, false)
  await ui.api.ready
  assert.match(ui.ids.get('lb-sections').innerHTML, /Board unavailable/)
  assert.doesNotMatch(ui.ids.get('lb-sections').innerHTML, /Nobody here yet/)
  ui.ids.get('lb-sections').fire('click', ui.ids.get('lb-retry'))
  assert.equal(ui.requests.length, 2)
  ui.reply(1)
  await flush()
  assert.match(ui.ids.get('lb-sections').innerHTML, /Nobody here yet/)
  assert.equal(ui.ids.get('lb-sections').getAttribute('aria-busy'), 'false')
})

test('play links stay in the app and disposing a board cancels late writes', async t => {
  const plays = []
  const ui = setup(t, { lang: 'en', onPlay: value => plays.push(value) })
  const link = ui.element()
  link.href = '/?lang=ca&vue=jeu&play=find'
  ui.root.fire('click', link)
  assert.equal(JSON.stringify(plays), '[{"view":"jeu","play":"find","lang":"ca"}]')
  const content = ui.ids.get('lb-sections').innerHTML
  ui.api.dispose()
  assert.equal(ui.requests[0].options.signal.aborted, true)
  ui.reply(0, { top: [{ rank: 1, count: 50, pseudo: 'Too late' }] })
  await ui.api.ready
  assert.equal(ui.ids.get('lb-sections').innerHTML, content)
  ui.root.fire('click', link)
  assert.equal(plays.length, 1)
})

const players = (n, extra = {}) => Array.from({ length: n }, (_, i) => ({ rank: i + 1, lang: 'fr', count: 100 - i, pseudo: `Player ${i + 1}`, ...extra }))
const ranks = html => [...html.matchAll(/data-rank="(\d+)"/g)].map(m => Number(m[1]))

test('the top three stand on a podium, the rest follows, and the viewer stays in sight', async t => {
  const ui = setup(t, { lang: 'en' })
  const top = players(40)
  ui.reply(0, { total: 40, top, mine: [top[29]], viewer: 'named' })
  await ui.api.ready
  const html = ui.ids.get('lb-sections').innerHTML
  // Podium (3) + the first screen of the list (12 on a desktop) + the viewer's own row.
  assert.deepEqual(ranks(html), [...Array.from({ length: 15 }, (_, i) => i + 1), 30])
  assert.match(html, /<ol class="lb-podium" data-count="3"/)
  assert.match(html, /class="lb-list lb-own/)
  assert.equal(html.match(/class="lb-you"/g).length, 1)
  assert.match(html, /class="name-tile" aria-hidden="true">P<small>3<\/small>/, 'the player tile carries the letter value of the row language')
  assert.equal(ui.ids.get('lb-sub').textContent, '40 standings · Last 7 days')
  // A short board is all podium: no empty list, no arrows.
  const few = setup(t, { lang: 'en' })
  few.reply(0, { total: 2, top: players(2) })
  await few.api.ready
  assert.match(few.ids.get('lb-sections').innerHTML, /data-count="2"/)
  assert.doesNotMatch(few.ids.get('lb-sections').innerHTML, /lb-list/)
  assert.equal(few.ids.get('lb-pager').hidden, true)
})

test('the arrows turn the pages of the answer already received', async t => {
  const ui = setup(t, { lang: 'en' })
  const top = players(40)
  ui.reply(0, { total: 40, top, mine: [top[29]] })
  await ui.api.ready
  const box = ui.ids.get('lb-sections'), prev = ui.ids.get('lb-prev'), next = ui.ids.get('lb-next'), page = ui.ids.get('lb-page')
  const range = (from, to) => Array.from({ length: to - from + 1 }, (_, i) => from + i)
  assert.equal(ui.ids.get('lb-pager').hidden, false)
  assert.equal(page.textContent, '1 / 4')
  assert.equal(prev.getAttribute('aria-disabled'), 'true')
  prev.fire('click')
  assert.equal(page.textContent, '1 / 4', 'nothing before the first page')
  next.fire('click')
  assert.deepEqual(ranks(box.innerHTML), [1, 2, 3, ...range(16, 27), 30], 'the podium and the viewer stay')
  assert.match(box.innerHTML, /<ol class="lb-list[^"]*" start="16"/)
  next.fire('click')
  assert.deepEqual(ranks(box.innerHTML), [1, 2, 3, ...range(28, 39)], 'the viewer (30th) is now in the list itself')
  assert.doesNotMatch(box.innerHTML, /lb-own/)
  next.fire('click')
  assert.deepEqual(ranks(box.innerHTML), [1, 2, 3, 40, 30])
  assert.equal(next.getAttribute('aria-disabled'), 'true')
  next.fire('click')
  assert.equal(page.textContent, '4 / 4', 'nothing after the last page')
  assert.equal(ui.requests.length, 1)
  // Another filter starts from its first page, and one page needs no arrows.
  const period = ui.ids.get('lb-scope-select')
  period.value = 'day'; period.fire('change')
  ui.reply(1, { total: 9, top: players(9) })
  await new Promise(done => setImmediate(done))
  assert.deepEqual(ranks(box.innerHTML), range(1, 9))
  assert.equal(ui.ids.get('lb-pager').hidden, true)
})

test('a filter seen a moment ago shows at once; refresh asks the server again', async t => {
  const ui = setup(t, { lang: 'en' })
  ui.reply(0, { top: players(1, { pseudo: 'Seven days' }) })
  await ui.api.ready
  ui.change('scope', '30d')
  ui.reply(1, { top: players(1, { pseudo: 'Thirty days' }) })
  await flush()
  ui.change('scope', '7d')
  assert.match(ui.ids.get('lb-sections').innerHTML, /Seven days/)
  assert.equal(ui.requests.length, 2, 'no request for an answer 20 seconds old or less')
  ui.ids.get('lb-refresh').fire('click')
  assert.equal(ui.requests.length, 3)
  assert.match(ui.ids.get('lb-sections').innerHTML, /Seven days/, 'what was shown stays while the new answer travels')
  // A failed refresh keeps the board that was on screen.
  ui.reply(2, {}, false)
  await flush()
  assert.match(ui.ids.get('lb-sections').innerHTML, /Seven days/)
  assert.doesNotMatch(ui.ids.get('lb-sections').innerHTML, /Board unavailable/)
  // A name taken elsewhere on the page makes every stored board stale: the
  // one on screen is read again, and so is the next one asked for.
  ui.documentEvents.get('verimots-auth')()
  assert.equal(ui.requests.length, 4)
  ui.change('scope', '30d')
  assert.equal(ui.requests.length, 5)
})

test('a visitor without a player name is offered one; a named player is not', async t => {
  const asked = []
  const ui = setup(t, { lang: 'en', onName: () => asked.push('name') })
  ui.reply(0, { top: players(4), viewer: 'none' })
  await ui.api.ready
  const callout = ui.ids.get('lb-callout')
  assert.equal(callout.hidden, false)
  assert.match(callout.innerHTML, /You are not on the board yet/)
  assert.match(callout.innerHTML, /Choose a player name, or sign in with Google/)
  callout.fire('click', ui.ids.get('lb-name'))
  assert.deepEqual(asked, ['name'])
  // A numbered guest from an older version is listed under its number…
  ui.change('scope', '30d')
  ui.reply(1, { top: players(4), viewer: 'unnamed' })
  await flush()
  assert.match(callout.innerHTML, /You appear under a number/)
  assert.doesNotMatch(callout.innerHTML, /not on the board/)
  // …or, when the server hides numbered rows, told its games are waiting.
  ui.change('scope', '3d')
  ui.reply(2, { top: players(4), viewer: 'unnamed', needsName: true })
  await flush()
  assert.match(callout.innerHTML, /Your games are counted/)
  ui.change('scope', 'all')
  ui.reply(3, { top: players(4), viewer: 'named' })
  await flush()
  assert.equal(callout.hidden, true)
  // Without a way to name oneself (an older host page), nothing is offered.
  const plain = setup(t, { lang: 'en' })
  plain.reply(0, { top: players(4), viewer: 'none' })
  await plain.api.ready
  assert.equal(plain.ids.get('lb-callout').hidden, true)
})

test('the standalone page uses the board request it started before its modules loaded', async t => {
  const early = { key: 'combined|7d|any', data: Promise.resolve({ ok: true, total: 1, top: players(1, { pseudo: 'Early bird' }) }) }
  const ui = setup(t, { lang: 'en', early })
  await ui.api.ready
  assert.equal(ui.requests.length, 0)
  assert.match(ui.ids.get('lb-sections').innerHTML, /Early bird/)
  assert.equal(ui.context.__verimotsBoard, null, 'used once')
  // Other filters, or a failed early request, fall back to a normal request.
  const other = setup(t, { lang: 'en', early: { key: 'bingo|7d|any', data: Promise.resolve(null) } })
  assert.equal(other.requests.length, 1)
  const failed = setup(t, { lang: 'en', early: { key: 'combined|7d|any', data: Promise.resolve(null) } })
  await flush()
  assert.equal(failed.requests.length, 1)
})
