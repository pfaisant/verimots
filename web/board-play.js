/* A word as it lies on the board: its premium squares, its blanks, and the
 * words a rack makes around letters that are already there.
 *
 * Pure rules on ENCODED words (one char per tile, see tiles.js), used by the
 * page and the worker. BoardPlay.java is the Android twin: same totals, same
 * words, same order.
 */

/** What a square does: [times the letter, times the word]. */
export const SQUARES = { '': [1, 1], L2: [2, 1], L3: [3, 1], W2: [1, 2], W3: [1, 3] }
export const RACK_SIZE = 7
export const RACK_BONUS = 50

/**
 * Points of one word: every letter by its own square, the sum by every word
 * square, then the bonus. A blank is worth nothing, but the word square under
 * it still counts.
 */
export function boardScore(word, values, squares = [], blanks = [], bonus = false) {
  const empty = blanks instanceof Set ? blanks : new Set(blanks)
  let sum = 0
  let times = 1
  for (let i = 0; i < word.length; i++) {
    const [letter, whole] = SQUARES[squares[i] || ''] || SQUARES['']
    if (!empty.has(i)) sum += (values[word[i]] || 0) * letter
    times *= whole
  }
  return sum * times + (bonus ? RACK_BONUS : 0)
}

/** The same count as the player would write it: "14 × 2 + 50". */
export function formula(word, values, squares = [], blanks = [], bonus = false) {
  const times = [...word].reduce((n, _, i) => n * (SQUARES[squares[i] || ''] || SQUARES[''])[1], 1)
  const letters = boardScore(word, values, squares.map((key) => (/^W/.test(key || '') ? '' : key)), blanks)
  return letters + (times > 1 ? ` × ${times}` : '') + (bonus ? ` + ${RACK_BONUS}` : '')
}

/**
 * Every way a rack writes `word` around `run`, letters already on the board
 * side by side: where the run falls and which tiles are blanks. The way that
 * costs the fewest points in blanks comes first. Empty when it cannot, when the
 * rack adds nothing, or when it would take more tiles than a rack holds. With a
 * `bag`, letters it does not hold are blanks too, whatever the rack says.
 */
export function spots(word, run, counts, blanks, values, bag = null) {
  const placed = word.length - run.length
  if (placed < 1 || placed > RACK_SIZE) return []
  const found = []
  for (let at = word.indexOf(run); at >= 0; at = word.indexOf(run, at + 1)) {
    const left = { ...counts }
    const jokers = []
    for (let i = 0; i < word.length && jokers.length <= blanks; i++) {
      if (i >= at && i < at + run.length) continue
      if (left[word[i]] > 0) left[word[i]]--
      else jokers.push(i)
    }
    if (jokers.length > blanks) continue
    const all = bag ? bagBlanks(word, bag, jokers, at, run.length) : jokers
    found.push({ at, jokers: all, lost: all.reduce((sum, i) => sum + (values[word[i]] || 0), 0) })
  }
  return found.sort((x, y) => x.lost - y.lost || x.at - y.at).map(({ at, jokers }) => ({ at, jokers }))
}

/** The best of them, and how many tiles leave the rack. */
export function around(word, run, counts, blanks, values, bag = null) {
  const best = spots(word, run, counts, blanks, values, bag)[0]
  return best ? { ...best, used: word.length - run.length } : null
}

/**
 * The blanks of a word once the bag is counted: `jokers`, and every letter the bag has
 * no tile left for (the second Z of PIZZA in French). The `run` letters from `at` are
 * on the board already: they come out of the bag first.
 */
export function bagBlanks(word, bag, jokers = [], at = -1, run = 0) {
  const left = { ...bag }
  const blanks = new Set(jokers)
  const placed = (i) => i >= at && i < at + run
  for (let i = 0; i < word.length; i++) if (placed(i)) left[word[i]]--
  for (let i = 0; i < word.length; i++) {
    if (placed(i) || blanks.has(i)) continue
    if (left[word[i]] > 0) left[word[i]]--
    else blanks.add(i)
  }
  return [...blanks].sort((a, b) => a - b)
}

/** A rack as the rules want it: real tiles by letter, blanks apart ("?", "." or "*"). */
export function rackOf(rack) {
  const counts = {}
  let blanks = 0
  for (const tile of rack) {
    if (tile === '?' || tile === '.' || tile === '*') blanks++
    else counts[tile] = (counts[tile] || 0) + 1
  }
  return { counts, blanks }
}

/** Final lengths a rack can reach around `run` letters of the board. */
export function lengthsAround(rack, run) {
  return { min: Math.max(2, run + 1), max: Math.min(15, run + Math.min(rack, RACK_SIZE)) }
}

/** Every word of `pools` (words by length) the rack makes around the run,
 *  the longest first, then the best paid. */
export function playsAround(rack, run, pools, values, min = 2, max = 15, bag = null) {
  const { counts, blanks } = rackOf(rack)
  const lengths = lengthsAround(rack.length, run.length)
  const groups = []
  for (let len = Math.min(max, lengths.max); len >= Math.max(min, lengths.min); len--) {
    const words = []
    for (const word of pools[len] || []) {
      if (!word.includes(run)) continue
      const play = around(word, run, counts, blanks, values, bag)
      if (!play) continue
      const bonus = play.used === RACK_SIZE
      words.push({ word, at: play.at, used: play.used, jokers: play.jokers, bonus, score: boardScore(word, values, [], play.jokers, bonus) })
    }
    words.sort((a, b) => b.score - a.score || (a.word < b.word ? -1 : 1))
    if (words.length) groups.push({ len, words })
  }
  return groups
}
