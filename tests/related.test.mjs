// After a verdict: hooks, anagrams and close words, on the shipped word lists.
import test from 'node:test'
import assert from 'node:assert/strict'
import { readFileSync } from 'node:fs'
import { gunzipSync } from 'node:zlib'
import { tileSpec, encodeTiles, decodeWord, unplayableWord } from '../web/tiles.js?v=167'
import { hooks, anagramsOf, nearWords, NEAR_LIMIT } from '../web/related.js'

const FILES = { fr: 'ods9', en: 'wow24', es: 'rla-es', ca: 'disc-ca' }
const loaded = new Map()
function lexicon(lang) {
  if (!loaded.has(lang)) {
    const text = gunzipSync(readFileSync(new URL(`../web/data/${FILES[lang]}.txt.gz`, import.meta.url))).toString()
    const words = new Set(text.split(/\r?\n/).filter(Boolean).map((w) => encodeTiles(w, lang, 'fise')))
    loaded.set(lang, {
      words,
      has: (w) => words.has(w) && !unplayableWord(w, lang, 'fise'),
      order: tileSpec(lang, 'fise').order,
      enc: (w) => encodeTiles(w, lang, 'fise'),
    })
  }
  return loaded.get(lang)
}
const near = (lang, word) => {
  const lex = lexicon(lang)
  return nearWords(lex.enc(word), lex.has, lex.order).map(decodeWord)
}

test('a refused word leads to the word the player meant', () => {
  assert.equal(near('fr', 'ADRESE')[0], 'ADRESSE')
  assert.equal(near('fr', 'QUOTTIDIEN')[0], 'QUOTIDIEN')
  assert.equal(near('fr', 'ORTOGRAPHE')[0], 'ORTHOGRAPHE')
  assert.equal(near('en', 'RECIEVE')[0], 'RECEIVE')
  assert.equal(near('es', 'HAVER')[0], 'HABER')
  assert.equal(near('ca', 'CAVAL')[0], 'CAVALL')
})

test('close words are real, playable, few and never the word itself', () => {
  for (const [lang, word] of [['fr', 'WU'], ['fr', 'CHEVALX'], ['en', 'TOMATOS'], ['es', 'CALLE'], ['ca', 'QUAN']]) {
    const lex = lexicon(lang)
    const found = nearWords(lex.enc(word), lex.has, lex.order)
    assert.ok(found.length > 0 && found.length <= NEAR_LIMIT, `${lang} ${word}: ${found.length}`)
    assert.equal(new Set(found).size, found.length)
    for (const other of found) assert.ok(lex.has(other) && other !== lex.enc(word))
  }
  assert.deepEqual(near('fr', 'XQZKW'), [])
})

test('hooks work tile by tile, digraphs included', () => {
  const at = (lang, word) => {
    const lex = lexicon(lang)
    const found = hooks(lex.enc(word), lex.has, lex.order)
    return [found.front.map(decodeWord).join(' '), found.back.map(decodeWord).join(' ')]
  }
  assert.deepEqual(at('fr', 'CHEVAL'), ['', 'A E'])
  assert.deepEqual(at('en', 'ZA'), ['', 'G P S X'])
  assert.deepEqual(at('es', 'PERO'), ['A O', 'L S'])
})

test('anagrams use every tile once and leave the word out', () => {
  const lex = lexicon('fr')
  const same = [...lex.words].filter((w) => w.length === 6)
  assert.deepEqual(anagramsOf('AZERTY', same), ['TRAYEZ'])
  const four = [...lex.words].filter((w) => w.length === 4)
  assert.deepEqual(anagramsOf('KIWI', four), ['WIKI'])
})
