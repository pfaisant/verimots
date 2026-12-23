/* What to look at after a verdict: one-letter hooks and anagrams of an
 * accepted word, and the closest real words to a refused one.
 *
 * Pure rules on ENCODED words (one char per tile, see tiles.js), used by the
 * worker. RelatedWords.java is the Android twin: same ranks, same order.
 */

export const NEAR_LIMIT = 8
export const ANAGRAM_LIMIT = 12

const VOWELS = new Set('AEIOUY')
// Letters players most often mistake for one another at the table.
const ALIKE = ['CKQS5', 'SZÇC', 'GJ', 'MN', 'NÑ4', 'BV', 'VW', 'IY', 'FP', 'DT', 'L26', 'R3', 'X1']

function alike(a, b) {
  if (VOWELS.has(a) && VOWELS.has(b)) return true
  return ALIKE.some((group) => group.includes(a) && group.includes(b))
}

export function sortedTiles(word) {
  return [...word].sort().join('')
}

/** Tiles that make another accepted word when set before or after `word`. */
export function hooks(word, has, order) {
  return {
    front: order.filter((tile) => has(tile + word)),
    back: order.filter((tile) => has(word + tile)),
  }
}

/** Other accepted words made of exactly the same tiles. */
export function anagramsOf(word, sameLength, limit = ANAGRAM_LIMIT) {
  const key = sortedTiles(word)
  const out = []
  for (const other of sameLength) {
    if (other !== word && sortedTiles(other) === key) {
      out.push(other)
      if (out.length >= limit) break
    }
  }
  return out
}

/** Accepted words one slip away: a doubled letter, two letters swapped, one
 *  letter changed, missing or in excess. The likeliest slips come first. */
export function nearWords(word, has, order, limit = NEAR_LIMIT) {
  const ranks = new Map()
  const offer = (candidate, rank) => {
    if (candidate === word || candidate.length < 2 || candidate.length > 15) return
    const known = ranks.get(candidate)
    if (known !== undefined ? known <= rank : !has(candidate)) return
    ranks.set(candidate, rank)
  }
  for (let i = 0; i < word.length; i++) {
    const before = word.slice(0, i)
    const after = word.slice(i + 1)
    offer(before + after, word[i] === word[i - 1] ? 0 : i ? 4 : 6)
    if (i) offer(word.slice(0, i - 1) + word[i] + word[i - 1] + after, 1)
    for (const tile of order) offer(before + tile + after, (alike(tile, word[i]) ? 2 : 4) + (i ? 0 : 2))
  }
  for (let i = 0; i <= word.length; i++) {
    for (const tile of order) {
      const twin = tile === word[i] || tile === word[i - 1]
      offer(word.slice(0, i) + tile + word.slice(i), twin ? 0 : i ? 3 : 5)
    }
  }
  return [...ranks]
    .sort((a, b) => a[1] - b[1] || (a[0] < b[0] ? -1 : 1))
    .slice(0, limit)
    .map(([candidate]) => candidate)
}
