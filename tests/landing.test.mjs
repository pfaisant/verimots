// The landing page only shows words, racks and scores that the app would give.
import test from 'node:test'
import assert from 'node:assert/strict'
import { readFileSync } from 'node:fs'
import { gunzipSync } from 'node:zlib'
import { tileSpec, encodeTiles, tileTokens, unplayableWord, scoreTiles } from '../web/tiles.js?v=166'

const read = (path) => readFileSync(new URL(`../landing/${path}`, import.meta.url), 'utf8').replace(/\r\n/g, '\n')
const html = read('index.html')
const js = read('app.js')
const slice = (from, to) => js.slice(js.indexOf(from), js.indexOf(to))
const { STR, EXAMPLES, VALUES, splitTiles } = new Function(`${slice('const STR = {', 'function getLang()')}
return { STR, EXAMPLES, VALUES, splitTiles }`)()
const FILES = { fr: 'ods9', en: 'wow24', es: 'rla-es', ca: 'disc-ca' }
const LANGS = Object.keys(FILES)
const lexicon = (lang) => new Set(gunzipSync(readFileSync(new URL(`../web/data/${FILES[lang]}.txt.gz`, import.meta.url)))
  .toString().split(/\r?\n/).filter(Boolean).map((word) => encodeTiles(word, lang, 'fise')))

test('every example is a playable word with its real score', () => {
  for (const lang of LANGS) {
    const words = lexicon(lang)
    const { values } = tileSpec(lang, 'fise')
    const enc = (word) => encodeTiles(word, lang, 'fise')
    const real = (word) => assert.ok(words.has(enc(word)) && !unplayableWord(enc(word), lang, 'fise'), `${lang} ${word}`)
    const { check, rack: [rack, ...plays], game: [dealt, hidden], twos } = EXAMPLES[lang]
    real(check[0])
    assert.equal(scoreTiles(enc(check[0]), values), check[1], check[0])
    for (const [word, pts] of plays) {
      real(word)
      const pool = [...enc(rack.replaceAll('?', ''))]
      const jokers = []
      ;[...enc(word)].forEach((tile, i) => { const at = pool.indexOf(tile); if (at < 0) jokers.push(i); else pool.splice(at, 1) })
      assert.ok(jokers.length <= rack.split('?').length - 1, `${lang} ${word} from ${rack}`)
      assert.equal(scoreTiles(enc(word), values, jokers) + (enc(word).length === 7 ? 50 : 0), pts, `${lang} ${word}`)
    }
    assert.ok(plays.every(([, pts]) => pts <= plays[0][1]), 'the best word comes first')
    real(hidden)
    assert.equal([...enc(dealt)].sort().join(''), [...enc(hidden)].sort().join(''))
    assert.equal(enc(hidden).length, 7)
    for (const [word, pts] of twos) {
      real(word)
      assert.equal(enc(word).length, 2, word)
      assert.equal(scoreTiles(enc(word), values), pts, word)
    }
  }
})

test('tiles typed on the page match the tiles of the app', () => {
  for (const lang of LANGS) {
    const spec = tileSpec(lang, 'fise')
    const expected = Object.fromEntries(Object.entries(spec.values).map(([code, pts]) => [tileTokens(code, lang, 'fise')[0], pts]))
    assert.deepEqual(VALUES[lang], expected, lang)
  }
  assert.deepEqual(splitTiles('fr', 'élève'), ['E', 'L', 'E', 'V', 'E'])
  assert.deepEqual(splitTiles('fr', 'cœur 12!'), ['C', 'O', 'E', 'U', 'R'])
  assert.deepEqual(splitTiles('es', 'chorro ñu'), ['CH', 'O', 'RR', 'O', 'Ñ', 'U'])
  assert.deepEqual(splitTiles('ca', 'col·legi'), ['C', 'O', 'L·L', 'E', 'G', 'I'])
  assert.deepEqual(splitTiles('ca', 'plaça'), ['P', 'L', 'A', 'Ç', 'A'])
  assert.deepEqual(splitTiles('en', 'jukebo?').at(-1), '?')
  assert.deepEqual(splitTiles('en', ''), [])
})

test('every text exists in the four languages', () => {
  const used = [...html.matchAll(/data-i18n(?:-aria|-placeholder)?="(\w+)"/g)].map((m) => m[1])
  for (const lang of LANGS) {
    assert.deepEqual(Object.keys(STR[lang]).sort(), Object.keys(STR.fr).sort(), lang)
    for (const key of used) assert.ok(STR[lang][key], `${lang}.${key}`)
  }
})

test('the page is written in the text it will show', () => {
  for (const [, key, text] of html.matchAll(/data-i18n="(\w+)"[^>]*>([^<]+)</g)) assert.equal(text, STR.fr[key], key)
})

test('the word field opens the app on its verdict without JavaScript', () => {
  assert.match(html, /<form class="try" id="try" action="https:\/\/s\.hackdict\.com\/" method="get">/)
  assert.match(html, /<input id="try-q" name="w"[^>]* required/)
  assert.match(html, /<input type="hidden" name="lang" id="try-lang" value="fr"/)
})
