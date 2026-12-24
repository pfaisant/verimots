// The word on the board: premium squares, blanks, and words around a letter.
import test from 'node:test'
import assert from 'node:assert/strict'
import { readFileSync } from 'node:fs'
import { gunzipSync } from 'node:zlib'
import { tileSpec, encodeTiles, decodeWord, unplayableWord } from '../web/tiles.js?v=167'
import { boardScore, playsAround, around, spots, formula, lengthsAround, rackOf, bagBlanks } from '../web/board-play.js'
import { playOf } from '../web/word-score.js'

const FILES = { fr: 'ods9', en: 'wow24', es: 'rla-es', ca: 'disc-ca' }
const loaded = new Map()
function lexicon(lang) {
  if (!loaded.has(lang)) {
    const text = gunzipSync(readFileSync(new URL(`../web/data/${FILES[lang]}.txt.gz`, import.meta.url))).toString()
    const pools = Array.from({ length: 16 }, () => [])
    for (const w of text.split(/\r?\n/).filter(Boolean)) {
      const e = encodeTiles(w, lang, 'fise')
      if (e.length >= 2 && e.length <= 15 && !unplayableWord(e, lang, 'fise')) pools[e.length].push(e)
    }
    loaded.set(lang, { pools, values: tileSpec(lang, 'fise').values, enc: (w) => encodeTiles(w, lang, 'fise') })
  }
  return loaded.get(lang)
}
const plays = (lang, rack, run, min, max) => {
  const { pools, values, enc } = lexicon(lang)
  return playsAround(enc(rack), enc(run), pools, values, min, max)
}
const flat = (groups) => groups.flatMap((group) => group.words)

test('letter squares first, word squares after, the bonus last', () => {
  const { values } = tileSpec('fr')
  // JOKER: 8 + 1 + 10 + 1 + 1
  assert.equal(boardScore('JOKER', values), 21)
  assert.equal(boardScore('JOKER', values, ['', '', 'L3']), 41)
  assert.equal(boardScore('JOKER', values, ['L2', '', '', '', 'W2']), 58)
  assert.equal(boardScore('JOKER', values, ['W2', '', '', '', 'W3']), 126)
  assert.equal(boardScore('LETTRES', values, ['', '', '', 'W2'], [], true), 64)
})

test('a letter the bag runs out of is a blank', () => {
  const blanks = (word, lang = 'fr', edition = 'fise') => bagBlanks(encodeTiles(word, lang, edition), tileSpec(lang, edition).bag)
  const table = (word, lang = 'fr') => boardScore(encodeTiles(word, lang, 'fise'), tileSpec(lang, 'fise').values, [], blanks(word, lang))
  assert.deepEqual(blanks('CHEVAL'), [])
  assert.deepEqual(blanks('KAYAK'), [4])
  assert.equal(table('KAYAK'), 22)
  assert.equal(table('PIZZA'), 15)
  assert.equal(table('PIZZA', 'en'), 15)
  assert.deepEqual(blanks('BUZZEZ'), [3, 5])
  // Two real tiles are enough here.
  assert.deepEqual(blanks('BABA'), [])
})

// GameTest.java adds up the same lists: the two engines agree on every word.
for (const [lang, edition, worth] of [['fr', 'fise', 6245101], ['en', 'fise', 2842358], ['es', 'fise', 9634362], ['es', 'na', 9454863], ['ca', 'fise', 8973922]]) {
  test(`every ${lang} word is counted with one bag (${edition})`, () => {
    const { values, bag } = tileSpec(lang, edition)
    let sum = 0
    for (const word of gunzipSync(readFileSync(new URL(`../web/data/${FILES[lang]}.txt.gz`, import.meta.url))).toString().split(/\r?\n/)) {
      const codes = encodeTiles(word, lang, edition)
      if (codes.length >= 2 && codes.length <= 15 && !unplayableWord(codes, lang, edition)) sum += boardScore(codes, values, [], bagBlanks(codes, bag))
    }
    assert.equal(sum, worth)
  })
}

// GameTest.java has the same four.
test('a rack holds no more of a letter than the bag', () => {
  const { pools, values, enc } = lexicon('fr')
  const { bag } = tileSpec('fr')
  const [play] = flat(playsAround(enc('KAYA'), 'K', pools, values, 5, 5, bag))
  assert.deepEqual([play.word, play.score, play.jokers], ['KAYAK', 22, [4]])
  assert.deepEqual(bagBlanks('PIZZA', bag), [3])
  assert.deepEqual(bagBlanks('PIZZA', bag, [3]), [3], 'the blank of the player is enough')
  assert.deepEqual(bagBlanks('KAYAK', bag, [], 4, 1), [0], 'the K of the board comes out of the bag first')
})

test('a rack writes its jokers as ?, . or *', () => {
  for (const rack of ['A?TS', 'A.TS', 'A*TS']) assert.deepEqual(rackOf(rack), { counts: { A: 1, T: 1, S: 1 }, blanks: 1 })
})

test('a blank is worth nothing, yet its word square still counts', () => {
  const { values } = tileSpec('fr')
  assert.equal(boardScore('JOKER', values, [], [2]), 11)
  assert.equal(boardScore('JOKER', values, ['', '', 'L3'], [2]), 11)
  assert.equal(boardScore('JOKER', values, ['', '', 'W2'], [2]), 22)
})

test('two-letter tiles count once, on one square', () => {
  const es = lexicon('es')
  // CH·O·RR·O: 5 + 1 + 8 + 1
  assert.equal(es.enc('CHORRO').length, 4)
  assert.equal(boardScore(es.enc('CHORRO'), es.values, ['L3']), 25)
  const ca = lexicon('ca')
  assert.equal(boardScore(ca.enc('CANYA'), ca.values, ['', '', 'L2']), 24)
})

test('words around a letter hold it, use the rack, and never more than it has', () => {
  for (const [lang, rack, run] of [['fr', 'AERTINS', 'K'], ['en', 'RETAINS', 'QU'], ['es', 'CASTÑO?', 'CH'], ['ca', 'PALETS?', 'NY']]) {
    const { enc, values } = lexicon(lang)
    const found = flat(plays(lang, rack, run))
    assert.ok(found.length > 0, `${lang} ${rack} + ${run}`)
    for (const { word, at, jokers, bonus, score } of found) {
      const tiles = enc(run)
      assert.equal(word.slice(at, at + tiles.length), tiles)
      const free = [...enc(rack)]
      for (let i = 0; i < word.length; i++) {
        if (i >= at && i < at + tiles.length) continue
        const take = free.indexOf(jokers.includes(i) ? '?' : word[i])
        assert.ok(take >= 0, `${decodeWord(word)} asks for more than ${rack}`)
        free.splice(take, 1)
      }
      assert.equal(bonus, word.length - tiles.length === 7)
      assert.equal(score, boardScore(word, values, [], jokers, bonus))
    }
  }
})

test('the bonus follows the tiles that leave the rack, not the length of the word', () => {
  const found = flat(plays('fr', 'AERTINS', 'E'))
  const eight = found.find((play) => play.word.length === 8)
  const seven = found.find((play) => play.word.length === 7)
  assert.equal(eight.bonus, true)
  assert.equal(seven.bonus, false)
})

test('a run is one piece, and alone it is not a play', () => {
  const words = flat(plays('fr', 'NAS', 'TION')).map((play) => play.word)
  assert.ok(words.includes('NATION'))
  assert.ok(words.every((word) => word.includes('TION') && word.length > 4))
  assert.equal(around('CHAT', 'CHAT', { S: 1 }, 0, tileSpec('fr').values), null)
})

test('a run found twice keeps the place that wastes no letter in a blank', () => {
  const { values } = tileSpec('fr')
  // KAYAK around K with one K, two A, one Y: either end works, no blank needed.
  assert.deepEqual(around('KAYAK', 'K', { K: 1, A: 2, Y: 1 }, 1, values), { at: 0, jokers: [], used: 4 })
  assert.deepEqual(around('PAPA', 'PA', { A: 1 }, 1, values), { at: 0, jokers: [2], used: 2 })
})

test('the sum is written as a player would write it', () => {
  const { values } = tileSpec('fr')
  assert.equal(formula('JOKER', values), '21')
  assert.equal(formula('JOKER', values, ['L2', '', '', '', 'W2']), '29 × 2')
  assert.equal(formula('LETTRES', values, ['W2', '', '', 'W3'], [1], true), '6 × 6 + 50')
  // Whatever the squares, the sum on screen is the total on screen.
  for (const squares of [[], ['L3'], ['W2', 'L2'], ['W3', '', 'W3', 'L3']]) {
    for (const bonus of [false, true]) {
      const [letters, times = 1] = formula('JOUERAI', values, squares, [2], bonus).split(' + ')[0].split(' × ').map(Number)
      assert.equal(letters * times + (bonus ? 50 : 0), boardScore('JOUERAI', values, squares, [2], bonus))
    }
  }
})

test('one tile is enough around the board, and a play never uses more than seven', () => {
  assert.deepEqual(flat(plays('fr', 'S', 'CHAT')).map((play) => play.word), ['CHATS'])
  const found = flat(plays('fr', 'TATIONS', 'S'))
  assert.equal(found.find((play) => play.word === 'STATION').score, 7)
  assert.equal(found.find((play) => play.word === 'STATIONS').score, 58)
  assert.deepEqual(lengthsAround(7, 4), { min: 5, max: 11 })
  assert.deepEqual(lengthsAround(3, 1), { min: 2, max: 4 })
  assert.deepEqual(lengthsAround(12, 10), { min: 11, max: 15 })
  // Nine letters typed for a search: nobody holds nine tiles.
  assert.ok(flat(plays('fr', 'ABCDEINRT', 'E')).every((play) => play.used <= 7))
})

test('a board tile is a whole tile', () => {
  // LLAMA starts with one LL tile: a single L of the board is not half of it.
  const words = flat(plays('es', 'AMA', 'L')).map((play) => decodeWord(play.word))
  assert.ok(words.length > 0 && !words.includes('LLAMA'))
  assert.ok(flat(plays('es', 'AMA', 'LL')).some((play) => decodeWord(play.word) === 'LLAMA'))
  const ca = flat(plays('ca', 'COEGI', 'L·L')).find((play) => decodeWord(play.word) === 'COL·LEGI')
  assert.equal(ca.score, 18)
  assert.equal(ca.used, 5)
})

test('a word keeps the way the rack wrote it', () => {
  const { values } = tileSpec('fr')
  // No board: the blank of the result, and every tile from the rack.
  assert.deepEqual(playOf('JUKEBOX', { jokers: [6] }, 'JUKEBO?', '', values), { jokers: [6], used: 7, blanks: 1 })
  assert.equal(playOf('JUKEBOX', undefined, 'JUKEBO?', '', values), null)
  // Two E: the board's one can be either, and the player chooses.
  const play = playOf('ARENITES', { jokers: [] }, 'AERTINS', 'E', values)
  assert.deepEqual(play.spots, [{ at: 2, jokers: [] }, { at: 6, jokers: [] }])
  assert.equal(play.used, 7)
  const { counts, blanks } = rackOf('BAN')
  assert.deepEqual(spots('BANANA', 'ANA', counts, blanks, tileSpec('en').values).map((spot) => spot.at), [1, 3])
})

test('every label of the board exists in the four languages, and none twice', () => {
  const source = readFileSync(new URL('../web/i18n.js', import.meta.url), 'utf8').replace(/\r/g, '')
  for (const pack of source.split(/\n  (?:fr|en|es|ca): \{/).slice(1)) {
    const keys = [...pack.split('\n  },')[0].matchAll(/^    (\w+):/gm)].map((m) => m[1])
    assert.deepEqual(keys.filter((key, i) => keys.indexOf(key) !== i), [])
  }
  const used = new Set(['app.js', 'word-score.js'].flatMap((file) =>
    [...readFileSync(new URL(`../web/${file}`, import.meta.url), 'utf8').matchAll(/\b((?:calc|onboard|rack)_[a-z_]+)'/g)].map((m) => m[1])))
  for (const key of used) {
    assert.equal(source.split(`\n    ${key}:`).length - 1, 4, key)
  }
})

test('the widest search answers at once', () => {
  const started = performance.now()
  const found = flat(plays('es', 'AEIORS??', 'A'))
  assert.ok(found.length > 1000)
  assert.ok(performance.now() - started < 4000)
})
