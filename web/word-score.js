/* The score of an accepted word as it lies on the board: a square under each
 * letter, blanks, the 50 points of a whole rack. The rules are in board-play.js;
 * this file draws the tiles and the controls of the verdict card.
 */
import { boardScore, formula, spots, rackOf, bagBlanks, RACK_SIZE } from './board-play.js?v=167'

const KEYS = ['L2', 'L3', 'W2', 'W3']
const RESET = '<svg viewBox="0 0 24 24" aria-hidden="true"><path fill="none" stroke="currentColor" stroke-width="2" stroke-linecap="round" stroke-linejoin="round" d="M4 5v5h5M4.6 10A8 8 0 1 1 4 13"/></svg>'
const PENCIL = '<svg viewBox="0 0 24 24" aria-hidden="true"><path fill="none" stroke="currentColor" stroke-width="2" stroke-linejoin="round" d="m4 20 1-4.5L16 4.5l3.5 3.5L8.5 19z"/></svg>'

/**
 * `play` is how the rack wrote the word: { jokers, used, at, spots }.
 * Without one, the word is counted with the tiles of one game: `bag`.
 */
export function createWordScore(root, { t, escapeHtml, announce, onTotal }) {
  let s = null

  const fresh = (codes, glyphs, values, play, bag) => {
    const over = bag ? bagBlanks(codes, bag) : []
    const places = play?.spots?.length ? play.spots : [{ at: play?.at ?? -1, jokers: play?.jokers || over }]
    // The player's own blanks need no explanation.
    const lacking = places[0].jokers.length > (play?.blanks || 0) ? over : []
    const run = play?.at >= 0 ? codes.length - play.used : 0
    return {
      codes, glyphs, values, places, place: 0, run,
      lacking: [...new Set(lacking.map((i) => glyphs[i]))],
      // Around letters of the board, the number of tiles played is known.
      canBonus: run ? play.used === RACK_SIZE : codes.length >= RACK_SIZE,
      squares: [], blanks: new Set(places[0].jokers), bonus: play?.used === RACK_SIZE,
      whole: play?.used === RACK_SIZE, sel: 0, open: false,
    }
  }
  const onBoard = (i) => s.run > 0 && i >= s.places[s.place].at && i < s.places[s.place].at + s.run
  const total = () => boardScore(s.codes, s.values, s.squares, s.blanks, s.bonus)
  const changed = () => s.squares.some(Boolean) || s.bonus !== s.whole || s.place !== 0
    || [...s.blanks].sort().join() !== [...s.places[0].jokers].sort().join()

  /** "6 lettres · 14 pts", then the sum itself once there is one. */
  const line = () => {
    const sum = formula(s.codes, s.values, s.squares, s.blanks, s.bonus)
    // Tiles adding up to 24 over "74 pts": the 50 points are said.
    return s.open || s.bonus || changed() ? t('calc_sum', sum, total()) : t('letters_pts', s.codes.length, total())
  }

  function begin(codes, glyphs, values, play, bag) {
    s = fresh(codes, glyphs, values, play, bag)
  }

  const tilesHtml = () => `<div class="tiles word-tiles" role="group" aria-label="${escapeHtml(t('calc_title'))}" style="--count:${s.codes.length}">${s.glyphs.map((glyph, i) =>
        `<button type="button" class="tile${glyph.length > 1 ? ' tile-digraph' : ''}" data-calc-i="${i}">${escapeHtml(glyph)}<small></small><i></i></button>`).join('')}</div>`

  function panelHtml() {
    const names = t('calc_square_names')
    const short = t('calc_squares')
    return `${s.lacking.length ? `<p class="calc-bag">${escapeHtml(t('calc_bag', s.lacking.join(', ')))}</p>` : ''}<div class="calc" id="word-calc" hidden>
        <div class="calc-squares" role="group" aria-label="${escapeHtml(t('calc_square'))}">${KEYS.map((key) =>
          `<button type="button" class="sq-${key}" data-calc-sq="${key}" aria-label="${escapeHtml(`${short[key]} · ${names[key]}`)}">${short[key]}</button>`).join('')}</div>
        <p class="calc-placed" hidden><span></span> <button type="button" data-calc-spot>${escapeHtml(t('calc_spot'))}</button></p>
        <div class="calc-row">
          <button type="button" data-calc-blank>${escapeHtml(t('calc_blank'))} <b>0</b></button>
          ${s.canBonus ? `<button type="button" data-calc-bonus>${escapeHtml(t('calc_bonus'))} <b>+50</b></button>` : ''}
          <button type="button" class="calc-reset" data-calc-reset aria-label="${escapeHtml(t('calc_reset'))}" title="${escapeHtml(t('calc_reset'))}">${RESET}</button>
        </div>
        <p class="calc-note">${escapeHtml(t('calc_note'))}</p>
      </div>`
  }

  const buttonHtml = () => `<button type="button" class="score-btn" data-calc-open aria-controls="word-calc" title="${escapeHtml(t('calc_title'))}"><span></span>${PENCIL}</button>`

  /** Repaints in place: the button under the finger keeps the focus. */
  function paint() {
    const names = t('calc_square_names')
    const short = t('calc_squares')
    root.classList.toggle('is-counting', s.open)
    root.querySelectorAll('[data-calc-i]').forEach((tile, i) => {
      const blank = s.blanks.has(i)
      const square = s.squares[i] || ''
      const pts = blank ? 0 : s.values[s.codes[i]] || 0
      tile.classList.toggle('blank', blank)
      tile.classList.toggle('is-placed', onBoard(i))
      tile.classList.toggle('is-sel', s.open && s.sel === i)
      tile.dataset.sq = square
      tile.querySelector('small').textContent = String(pts)
      tile.querySelector('i').textContent = square ? short[square] : ''
      tile.tabIndex = s.sel === i ? 0 : -1
      tile.setAttribute('aria-pressed', s.open && s.sel === i ? 'true' : 'false')
      tile.setAttribute('aria-label', t('calc_tile', s.glyphs[i], i + 1, s.codes.length, pts,
        [blank && t('calc_blank'), onBoard(i) && t('onboard_label'), square && names[square]].filter(Boolean).join(', ')))
    })
    const open = root.querySelector('[data-calc-open]')
    open.setAttribute('aria-expanded', String(s.open))
    open.querySelector('span').textContent = line()
    const panel = root.querySelector('#word-calc')
    panel.hidden = !s.open
    const placed = onBoard(s.sel)
    panel.querySelector('.calc-squares').hidden = placed
    // Two places for the board's letters: the choice stays in view, whatever tile is in hand.
    panel.querySelector('.calc-placed').hidden = !placed && s.places.length < 2
    if (s.run) {
      const { at } = s.places[s.place]
      panel.querySelector('.calc-placed span').textContent = placed ? t('calc_on_board') : t('onboard_run', s.glyphs.slice(at, at + s.run).join(''))
    }
    panel.querySelector('[data-calc-spot]').hidden = s.places.length < 2
    panel.querySelectorAll('[data-calc-sq]').forEach((button) => {
      button.setAttribute('aria-pressed', String((s.squares[s.sel] || '') === button.dataset.calcSq))
    })
    const blank = panel.querySelector('[data-calc-blank]')
    blank.setAttribute('aria-pressed', String(s.blanks.has(s.sel)))
    // A game holds two blanks.
    blank.disabled = s.blanks.size >= 2 && !s.blanks.has(s.sel)
    panel.querySelector('[data-calc-bonus]')?.setAttribute('aria-pressed', String(s.bonus))
    panel.querySelector('[data-calc-reset]').disabled = !changed()
  }

  function update() {
    paint()
    announce(line())
    onTotal()
  }

  function setOpen(on, focus = false) {
    s.open = on
    if (!on) s.sel = 0
    paint()
    if (focus) root.querySelector('[data-calc-open]')?.focus()
  }

  root.addEventListener('click', (e) => {
    if (!s) return
    const tile = e.target.closest('[data-calc-i]')
    if (tile) {
      s.sel = Number(tile.dataset.calcI)
      s.open = true
      paint()
      return
    }
    if (e.target.closest('[data-calc-open]')) {
      setOpen(!s.open)
      return
    }
    const square = e.target.closest('[data-calc-sq]')?.dataset.calcSq
    if (square) s.squares[s.sel] = s.squares[s.sel] === square ? '' : square
    else if (e.target.closest('[data-calc-blank]')) s.blanks[s.blanks.has(s.sel) ? 'delete' : 'add'](s.sel)
    else if (e.target.closest('[data-calc-bonus]')) s.bonus = !s.bonus
    else if (e.target.closest('[data-calc-spot]')) {
      s.place = (s.place + 1) % s.places.length
      s.blanks = new Set(s.places[s.place].jokers)
      s.squares = s.squares.map((key, i) => (onBoard(i) ? '' : key))
    } else if (e.target.closest('[data-calc-reset]')) {
      s.place = 0
      s.squares = []
      s.blanks = new Set(s.places[0].jokers)
      s.bonus = s.whole
      root.querySelectorAll('[data-calc-i]')[s.sel]?.focus()
    } else return
    update()
  })

  root.addEventListener('keydown', (e) => {
    if (!s) return
    if (e.key === 'Escape' && s.open) {
      e.stopPropagation()
      setOpen(false, true)
      return
    }
    if (!e.target.closest('[data-calc-i]')) return
    const last = s.codes.length - 1
    const next = { ArrowRight: s.sel + 1, ArrowLeft: s.sel - 1, Home: 0, End: last }[e.key]
    if (next === undefined) return
    e.preventDefault()
    s.sel = Math.max(0, Math.min(last, next))
    paint()
    root.querySelectorAll('[data-calc-i]')[s.sel].focus()
  })

  return {
    begin, tilesHtml, buttonHtml, panelHtml, paint,
    /** Nothing to count: another word, a refusal, an empty field. */
    end() { s = null; root.classList.remove('is-counting') },
    /** The sum, for the message they share; empty when there is only a number of points. */
    shared: () => (s && (s.bonus || changed()) ? line() : ''),
    total: () => (s ? total() : 0),
  }
}

/** How the rack wrote the word, every place of the board letters included. */
export function playOf(word, entry, rack, run, values, bag = null) {
  if (!entry) return null
  const { counts, blanks } = rackOf(rack)
  if (!run) return { jokers: entry.jokers || [], used: word.length, blanks }
  const places = spots(word, run, counts, blanks, values, bag)
  return places.length ? { ...places[0], used: word.length - run.length, blanks, spots: places } : null
}
