import { mountLeaderboard } from './leaderboard.js?v=20261223-v1'
import { polishIcons, icon } from './icons.js?v=167'
import { activityId, recordActivity } from './activity.js?v=167'
import { initGame, parseRack, readRackAlpha, setRackAlpha, linkifyDef, backBtn, playPoints, tileValues, dailyStudySlice, dailyStudyText, studyListText, studyDateLabel, STUDY_TWOS, STUDY_THREES, lexicalDefinition, defBody, lemmaLine, senseHeader, extractFormOf, isInflectionDef } from './game.js?v=167'
import { loadHistory, rememberWord, mergeHistory, historyLabel, historyDayLabel, clearHistory } from './history.js?v=167'
import { loadFavorites, toggleFavorite, favButtonHtml, paintFavStar } from './favorites.js?v=167'
import { isCompetitive, isKids, isTraining, setGameMode, initGoogleSignIn, checkSession, handleGoogleCallback, logout, getCurrentUser, needsPlayerName, fetchDailyTrail, fetchLeaderboard, getTrailData } from './competitive.js?v=167'
import { openNameDialog, watchPlayerName, nameTile } from './player.js?v=167'
import { initLang, setLang, setDict, getLang, getDict, getEsEdition, setEsEdition, dictSpec, dictLabel, t, DICTS, LANGS } from './i18n.js?v=167'
import { tileSpec, tileGlyph, tileTokens, tileCount, encodeTiles, decodeRack } from './tiles.js?v=167'
import { initReviews } from './review.js?v=167'
import { lengthsAround, boardScore, bagBlanks } from './board-play.js?v=167'
import { createWordScore, playOf } from './word-score.js?v=167'

function letterValues() {
  return tileValues(getLang())
}

/** BCP 47 tag for number and date formatting in the active UI language. */
function uiLocale() {
  return { en: 'en-GB', es: 'es-ES', ca: 'ca-ES' }[getLang()] || 'fr-FR'
}

/** Tile length of a display string (a digraph or NY/QU/L·L counts once). */
function tlen(value) {
  return tileCount(String(value || ''), getLang(), getEsEdition())
}

/**
 * Ranked Bingo always plays with the international Spanish tiles — the
 * server generates and scores the weekly trail with that set.
 */
function effectiveEdition() {
  if (getLang() !== 'es') return 'fise'
  if (nav === 'game' && typeof isCompetitive === 'function' && isCompetitive() && !isKids() && !isTraining()) {
    return 'fise'
  }
  return getEsEdition()
}

const q = document.getElementById('q')
const clearBtn = document.getElementById('clear')
const live = document.getElementById('live')
const qLabel = document.getElementById('q-label')
const brandSub = document.getElementById('brand-sub')
const verdict = document.getElementById('verdict')
const rackOut = document.getElementById('rack-out')
const rackHelp = document.getElementById('rack-help')
const rackPreview = document.getElementById('rack-preview')
const findOut = document.getElementById('find-out')
const listsOut = document.getElementById('lists-out')
const addJoker = document.getElementById('add-joker') || document.getElementById('q-joker')
const qJoker = document.getElementById('q-joker')
const qGem = document.getElementById('q-gem')
const qUnknown = document.getElementById('q-unknown')
const onBoardBox = document.getElementById('on-board')
const boardQ = document.getElementById('q-board')
const boardClear = document.getElementById('board-clear')
const boardHelp = document.getElementById('board-help')
const search = document.getElementById('search')
const listsFind = document.getElementById('lists-find')
const listsShort = document.getElementById('lists-short')
const modeSwitch = document.getElementById('mode-switch')
const relatedEl = document.getElementById('related')
const histBtn = document.getElementById('hist-btn')
const histCount = document.getElementById('hist-count')
const histSheet = document.getElementById('hist-sheet')
const histOut = document.getElementById('hist-out')
const histClose = document.getElementById('hist-close')
const multiTools = document.getElementById('find-multi-tools')
const multiStart = document.getElementById('find-start')
const multiHas = document.getElementById('find-contains')
const multiEnd = document.getElementById('find-end')
const multiLength = document.getElementById('find-length')
const multiInfinitives = document.getElementById('find-infinitives')
const multiHideInflections = document.getElementById('find-hide-inflections')

const inApp = new URLSearchParams(location.search).get('app') === '1'
const worker = new Worker('worker.js?v=167', { type: 'module' })
let seq = 0
const pending = new Map()
let ready = false
let nav = 'game'
let openedPlayThisSession = false
let linkedGame = new URLSearchParams(location.search).get('play')
// A link to a draw opens that draw, whatever was played before in this tab.
// A reload keeps the game it was in.
let linkedDraw = performance.getEntriesByType?.('navigation')[0]?.type === 'navigate'
// How Listes searches. A word to check is always looked up as it is written.
const FIND_MODES = ['prefix', 'suffix', 'has', 'multi']
let findMode = 'prefix'
let listKind = '2'
let rackLen = 'all'
let meta = null
let debounce = 0
let checkActivityTimer = 0
let lastCountedCheck = ''
let lastShare = null
let wordStack = []
// Where to go back to after opening a word from the rack's results.
let rackReturn = null
let rackBack = null
// How the rack wrote the word on screen: its blanks, the board letters it goes around.
let openedPlay = null
// The word whose letters are on the rack, asked for under its verdict.
let lettersFrom = ''
let writingUrl = false
let gameRack = ''
let gameCat = ''

const WA_ICON = `<svg viewBox="0 0 24 24" aria-hidden="true"><path d="M12.04 2C6.58 2 2.15 6.4 2.15 11.83c0 1.73.46 3.41 1.33 4.9L2 22l5.43-1.42a10.1 10.1 0 0 0 4.61 1.11h.01c5.46 0 9.89-4.4 9.89-9.83C21.94 6.4 17.5 2 12.04 2zm5.75 13.99c-.24.68-1.4 1.3-1.94 1.38-.5.08-1.12.11-1.81-.11-.41-.14-.94-.3-1.62-.59-2.85-1.23-4.7-4.1-4.84-4.29-.14-.19-1.15-1.53-1.15-2.92 0-1.39.73-2.07.99-2.36.26-.28.57-.35.76-.35h.55c.17 0 .41-.07.64.49.24.58.82 2 .89 2.15.07.14.12.31.02.5-.09.19-.14.31-.28.48-.14.16-.3.37-.42.49-.14.14-.28.29-.12.56.16.28.72 1.19 1.55 1.93 1.07.95 1.97 1.24 2.25 1.38.28.14.44.12.61-.07.16-.19.7-.81.89-1.09.19-.28.37-.23.64-.14.26.09 1.66.78 1.95.93.28.14.47.21.54.33.07.12.07.68-.17 1.36z"/></svg>`

/** A play counted with one set of tiles says nothing about another one. */
const tileSet = () => `${getDict()}:${getEsEdition()}`

function staleResult(result) {
  return (result.lang && result.lang !== getLang()) || (result.dict && result.dict !== getDict())
    || (result.edition && getLang() === 'es' && result.edition !== effectiveEdition())
}

function ask(type, payload = {}) {
  const id = ++seq
  const lang = getLang()
  const dict = getDict()
  const edition = effectiveEdition()
  return new Promise((resolve, reject) => {
    const timeout = setTimeout(() => {
      pending.delete(id)
      reject(new Error(t('lex_fail')))
    }, 30000)
    pending.set(id, { resolve, reject, lang, dict, timeout })
    try {
      worker.postMessage({ type, id, lang, dict, edition, ...payload })
    } catch (error) {
      clearTimeout(timeout)
      pending.delete(id)
      reject(error)
    }
  })
}

worker.onmessage = (ev) => {
  const msg = ev.data || {}
  const slot = pending.get(msg.id)
  if (!slot) return
  clearTimeout(slot.timeout)
  pending.delete(msg.id)
  if (msg.type === 'error') slot.reject(new Error(msg.error))
  else slot.resolve(msg)
}

worker.onerror = () => {
  ready = false
  for (const slot of pending.values()) {
    clearTimeout(slot.timeout)
    slot.reject(new Error(t('lex_fail')))
  }
  pending.clear()
  setLive(t('lex_fail'))
}

function normalize(value, opts = {}) {
  const nTilde = '\ue000'
  const cCedilla = '\ue001'
  // Ç is its own Catalan tile, so it must survive the accent fold that turns
  // "français" into FRANCAIS everywhere else.
  let s = String(value || '')
    .normalize('NFC')
    .replace(/ñ/gi, nTilde)
    .replace(/ç/gi, getLang() === 'ca' ? cCedilla : 'c')
    // Tiles spell a ligature with two letters: cœur is COEUR.
    .replace(/œ/gi, 'oe')
    .replace(/æ/gi, 'ae')
    .normalize('NFD')
    .replace(/[\u0300-\u036f]/g, '')
    .toUpperCase()
    .replaceAll(nTilde.toUpperCase(), 'Ñ')
    .replaceAll(cCedilla.toUpperCase(), 'Ç')
  if (getLang() === 'ca') {
    // 4/5/6 type NY/QU/L·L directly. '·' is part of the L·L tile and never
    // separates, so nothing here needs a separator: LL is simply two L tiles.
    // Few phones offer the '·': L.L and L-L are the same tile written in haste.
    return s
      .replace(/Ŀ/g, 'L·')
      .replace(/[•‧∙]/g, '·')
      .replace(/L[.-](?=L)/g, 'L·')
      .replace(/[^A-ZÇ456?.*·]/g, '')
  }
  if (getLang() === 'es') {
    // 1/2/3 type CH/LL/RR directly; in a rack, a separator (space, dash, ·)
    // keeps two single tiles apart: L·L is two L tiles, LL is the digraph.
    if (opts.rack) {
      s = s.replace(/[-\s,/]/g, '·').replace(/[^A-ZÑ123?.*·]/g, '').replace(/·+/g, '·').replace(/^·+/, '')
    } else {
      s = s.replace(/[^A-ZÑ123?.*]/g, '')
    }
    return s
  }
  return s.replace(/[^A-ZÑ?.*]/g, '')
}

/** "COL-" on its way to "COL-LEGI": the dash waits for the L that makes it one tile. */
const halfTile = (value) => (getLang() === 'ca' && /L-$/i.test(value) ? '-' : '')

/**
 * What the checker's field holds: a word, or every word a play makes ("CHEVAL EX AI").
 * A lone letter at the end is a word being typed; anywhere else it is one word in pieces.
 */
function splitPlay(value) {
  const typed = String(value || '')
  // After a first word, "L." is not a letter to find but "COL.LEGI" being typed.
  const half = halfTile(typed) || (getLang() === 'ca' && /\S[\s,;/+]+\S*L\.$/i.test(typed) ? '.' : '')
  const body = half ? typed.slice(0, -1) : typed
  const trail = /[^\s,;/+][\s,;/+]+$/.test(typed) ? ' ' : half
  const one = normalize(body)
  const parts = body.split(/[\s,;/+]+/).map((part) => normalize(part)).filter(Boolean)
  if (/[?.*]/.test(one) || parts.length < 2 || parts.slice(0, -1).some((part) => tlen(part) < 2)) return { text: one && one + trail, words: [] }
  return { text: parts.join(' ') + trail, words: parts.filter((part) => tlen(part) >= 2) }
}

/** The word, or the words, the checker is asked for. */
function checkedText() {
  const { words } = splitPlay(q.value)
  return words.length ? words.join(' ') : normalize(q.value)
}

function tilesHtml(word, jokers = [], opts = {}) {
  const jk = new Set(jokers)
  const tap = opts.tap || opts.remove
  // Letter each blank currently stands for, by rack index: the joker shows
  // the letter it is playing rather than a bare '?'.
  const stands = opts.stands instanceof Map ? opts.stands : new Map()
  const codes = [...encodeTiles(String(word || '').toUpperCase(), getLang(), getEsEdition())]
  const tokens = tileTokens(String(word || ''), getLang(), getEsEdition())
  const order = Array.isArray(opts.order) ? opts.order : tokens.map((_, i) => i)
  const values = letterValues()
  return `<div class="tiles" style="--count:${order.length}">${order.map((i) => {
    const token = tokens[i]
    if (token == null) return ''
    const blank = jk.has(i) || token === '?'
    const pts = blank ? 0 : (values[codes[i]] || 0)
    const stood = blank ? stands.get(i) || '' : ''
    const glyph = blank ? stood || '?' : token
    const tag = tap ? 'button' : 'span'
    const label = blank ? (stood ? t('joker_tile_set', stood) : t('joker_tile_free')) : ''
    const extra = opts.remove
      ? ` type="button" data-rack-i="${i}" aria-label="${escapeHtml(blank ? t('rack_remove_blank') : t('rack_remove', token))}"`
      : tap
      ? ` type="button" data-rack-i="${i}"${blank ? ` data-rack-blank="${i}" aria-controls="joker-pick" aria-expanded="false" aria-label="${escapeHtml(label)}"` : ''}`
      : blank ? ` aria-label="${escapeHtml(label)}"` : ''
    const cls = `tile${blank ? ' blank' : ''}${blank && stood ? ' blank-set' : ''}${glyph.length > 1 ? ' tile-digraph' : ''}`
    return `<${tag} class="${cls}"${extra}>${glyph}<small>${pts}</small></${tag}>`
  }).join('')}</div>`
}

function wikiUrl(word, lemma) {
  const title = lemma || String(word || '').toLowerCase()
  const host = {
    en: 'en.wiktionary.org',
    es: 'es.wiktionary.org',
    ca: 'ca.wiktionary.org',
  }[getLang()] || 'fr.wiktionary.org'
  return `https://${host}/wiki/${encodeURIComponent(title)}`
}

function isCompoundLemma(value) {
  return /[-'’]/.test(String(value || ''))
}

const DEF_CACHE_KEY = 'verimots-definitions-v6'
const DEF_CACHE_TTL = 7 * 24 * 60 * 60 * 1000
const DEF_CACHE_MAX = 80
const defCache = new Map()
let defSeq = 0

function readStoredDefinition(key) {
  try {
    const all = JSON.parse(localStorage.getItem(DEF_CACHE_KEY) || '{}')
    const hit = all?.[key]
    if (!hit || Date.now() - Number(hit.at || 0) > DEF_CACHE_TTL) return null
    const value = lexicalDefinition(hit.value)
    if (!value?.found || !value.senses?.length) return null
    return value
  } catch {
    return null
  }
}

function storeDefinition(key, value) {
  if (!value?.ok || !value.found || value.offline) return
  try {
    const all = JSON.parse(localStorage.getItem(DEF_CACHE_KEY) || '{}')
    all[key] = { at: Date.now(), value }
    const ordered = Object.entries(all)
      .sort((a, b) => Number(b[1]?.at || 0) - Number(a[1]?.at || 0))
      .slice(0, DEF_CACHE_MAX)
    localStorage.setItem(DEF_CACHE_KEY, JSON.stringify(Object.fromEntries(ordered)))
  } catch {
    /* private mode or storage quota */
  }
}

function escapeHtml(value) {
  return String(value)
    .replace(/&/g, '&amp;')
    .replace(/</g, '&lt;')
    .replace(/>/g, '&gt;')
    .replace(/"/g, '&quot;')
}

function foldKeyClient(value) {
  const nTilde = '\ue000'
  const cCedilla = '\ue001'
  // Ç is a Catalan letter, so CAÇA and CACA are two words with two
  // definitions; folding them together made one shadow the other in the cache.
  return String(value || '')
    .normalize('NFC')
    .replace(/ñ/gi, nTilde)
    .replace(/ç/gi, getLang() === 'ca' ? cCedilla : 'c')
    .normalize('NFD')
    .replace(/[\u0300-\u036f]/g, '')
    .toLowerCase()
    .replaceAll(nTilde, 'ñ')
    .replaceAll(cCedilla, 'ç')
}

function wordLink(word) {
  // The verdict belongs to one list: the link opens the same one.
  const u = new URL(location.origin + location.pathname)
  u.searchParams.set('w', word)
  u.searchParams.set('lang', getLang())
  u.searchParams.set('dict', getDict())
  if (getLang() === 'es') u.searchParams.set('ed', getEsEdition())
  return u.toString()
}

function shareMessage(share) {
  const link = wordLink(share.word)
  if (share.unplayable) return `Verimots · ${dictLabel()}\n\n*${t('share_unplayable', share.word, dictLabel())}*\n\n${link}`
  if (share.ok) {
    const def = share.def ? `\n${share.def}\n` : '\n'
    return `Verimots · ${dictLabel()}\n\n*${t('share_valid', share.word, dictLabel())}*\n${share.count || t('letters_pts', tlen(share.word), share.score)}\n${def}\n${link}`
  }
  return `Verimots · ${dictLabel()}\n\n*${t('share_invalid', share.word, dictLabel())}*\n\n${link}`
}

function waHref(share) {
  return `https://wa.me/?text=${encodeURIComponent(shareMessage(share))}`
}

function shareHtml(share) {
  if (!share?.word) return ''
  const label = share.ok ? t('share_wa') : t('share_refuse')
  return `<div class="share-row">
    <a class="wa-share" href="${escapeHtml(waHref(share))}" target="_blank" rel="noopener noreferrer">${WA_ICON}${label}</a>
  </div>`
}

function firstDef(payload) {
  return lexicalDefinition(payload)?.senses?.[0]?.defs?.[0] || ''
}

const sourceHtml = (payload) => `<p class="defs-src">${t('def_src')} <a href="${escapeHtml(payload.url || wikiUrl(payload.word, payload.lemma))}" target="_blank" rel="noopener noreferrer">${t('wiki')}</a> ${t('wiki_need_net')}</p>`

function defsHtml(payload) {
  payload = lexicalDefinition(payload)
  if (!payload) return `<div class="defs" id="defs"><p class="pending">${t('def_pending')}</p></div>`
  if (!payload.found || !payload.senses?.length) {
    return `<div class="defs" id="defs">
      <h3>${t('def_heading')}</h3>
      <p class="empty">${payload.unavailable ? t('def_unavailable') : payload.offline ? t('def_need_net') : t('def_missing')}</p>
      ${payload.word ? sourceHtml(payload) : ''}
    </div>`
  }
  const lemma = lemmaLine(payload, escapeHtml, 'lemma')
  // The pos header names the defined word so the reader always knows which
  // entry is open, root navigation included. Merged lemmas (RAPEZ: raper and
  // râper) get up to four blocks with fewer glosses each.
  const headWord = String(payload.word || '').toUpperCase()
  const senses = payload.senses.slice(0, (payload.lemmas || []).length > 1 ? 4 : 2)
  const perSense = senses.length > 2 ? 2 : 4
  const blocks = senses.map((sense) => `
    <div class="sense">
      <div class="pos">${senseHeader(headWord, sense, payload, escapeHtml)}</div>
      <ol>${sense.defs.slice(0, perSense).map((d) => `<li>${linkifyDef(d, escapeHtml)}</li>`).join('')}</ol>
    </div>`).join('')
  return `<div class="defs" id="defs">
    <h3>${t('def_heading')}</h3>
    ${lemma}
    ${blocks}
    ${sourceHtml(payload)}
  </div>`
}

async function loadDefinition(word, opts = {}) {
  const key = String(word || '').trim()
  if (!key) return { ok: true, found: false, word: '' }
  const cacheKey = `${getLang()}:${foldKeyClient(key)}`
  if (defCache.has(cacheKey)) return defCache.get(cacheKey)
  const stored = readStoredDefinition(cacheKey)
  if (stored) {
    defCache.set(cacheKey, stored)
    return stored
  }
  if (typeof navigator !== 'undefined' && navigator.onLine === false) {
    return { ok: true, found: false, offline: true, word: key }
  }
  const mine = opts.stable ? defSeq : ++defSeq
  const controller = new AbortController()
  // Allow the server's 8s search deadline plus its direct-title fallback.
  const timer = setTimeout(() => controller.abort(), 20000)
  try {
    const langQ = `&lang=${encodeURIComponent(getLang())}`
    const res = await fetch(`/api/define?w=${encodeURIComponent(key)}${langQ}`, { signal: controller.signal })
    const data = await res.json()
    if (!opts.stable && mine !== defSeq) return null
    if (!res.ok || !data?.ok || data.unavailable) {
      return { ok: false, found: false, unavailable: true, word: key }
    }
    const cleaned = lexicalDefinition(data)
    if (cleaned?.ok && cleaned.found) {
      defCache.set(cacheKey, cleaned)
      storeDefinition(cacheKey, cleaned)
    }
    return cleaned
  } catch {
    if (!opts.stable && mine !== defSeq) return null
    return { ok: false, found: false, unavailable: true, word: key }
  } finally {
    clearTimeout(timer)
  }
}

function challengeFromUrl() {
  const p = new URLSearchParams(location.search)
  return {
    rack: parseRack(p.get('d') || p.get('tirage') || ''),
    category: p.get('c') || '',
  }
}

function dictsPage() {
  return { en: '/dictionaries.html', es: '/diccionarios.html', ca: '/diccionaris.html' }[getLang()]
    || '/dictionnaires.html'
}

function liveCount(n) {
  const locale = uiLocale()
  return t('word_count', Number(n).toLocaleString(locale), dictLabel())
}

function paintAboutCount(n) {
  const aboutLex = document.getElementById('about-lex')
  if (!aboutLex) return
  if (n == null || n === '') {
    aboutLex.textContent = ''
    return
  }
  if (typeof n === 'string') {
    aboutLex.textContent = n
    return
  }
  const locale = uiLocale()
  aboutLex.innerHTML = `<strong>${Number(n).toLocaleString(locale)}</strong> ${t('about_words')}`
}

function setLive(text) {
  live.textContent = text
}

// The verdict for screen readers, once the player has stopped typing.
let announceTimer = 0
function announce(text = '') {
  clearTimeout(announceTimer)
  if (text) announceTimer = setTimeout(() => setLive(text), 700)
}

function paintHistBtn() {
  const n = loadHistory().length
  if (!histCount) return
  histCount.textContent = String(n)
  histCount.hidden = n === 0
  if (histBtn) histBtn.setAttribute('aria-expanded', histSheet && !histSheet.hidden ? 'true' : 'false')
}

function renderHistory() {
  const rows = loadHistory()
  if (!histOut) return
  const title = document.getElementById('hist-title')
  const sub = document.getElementById('hist-sub')
  const clearBtn = document.getElementById('hist-clear')
  if (title) title.textContent = t('hist_local')
  if (sub) {
    sub.hidden = !getCurrentUser()
    sub.textContent = getCurrentUser() ? t('hist_signed') : ''
  }
  if (clearBtn) {
    clearBtn.hidden = !rows.length
    clearBtn.textContent = t('hist_clear')
  }
  if (!rows.length) {
    histOut.innerHTML = `<p class="empty">${
      getCurrentUser() ? t('hist_empty_user') : t('hist_empty_guest')
    }</p>`
    return
  }
  let lastDay = ''
  const blocks = []
  for (const row of rows) {
    const day = historyDayLabel(row.at)
    if (day && day !== lastDay) {
      lastDay = day
      blocks.push(`<p class="hist-day">${escapeHtml(day)}</p>`)
    }
    blocks.push(`<div class="hist-row">
      <button type="button" class="hist-row-main" data-word="${escapeHtml(row.word)}">
        <span class="hist-row-word">${escapeHtml(row.word)}</span>
        <span class="hist-row-meta">${escapeHtml(historyLabel(row.src))}</span>
        <span class="hist-row-pts">${row.pts}</span>
      </button>
      ${favButtonHtml(row.word, row.pts, escapeHtml)}
    </div>`)
  }
  histOut.innerHTML = blocks.join('')
}

const favSheet = document.getElementById('fav-sheet')
const favOut = document.getElementById('fav-out')

function renderFavorites() {
  if (!favOut) return
  const title = document.getElementById('fav-title')
  if (title) title.textContent = t('fav_title')
  const rows = loadFavorites().slice().sort((a, b) => (b.at || 0) - (a.at || 0))
  if (!rows.length) {
    favOut.innerHTML = `<p class="empty">${t('fav_empty')}</p>`
    return
  }
  favOut.innerHTML = rows
    .map(
      (row) => `<div class="hist-row">
      <button type="button" class="hist-row-main" data-word="${escapeHtml(row.word)}">
        <span class="hist-row-word">${escapeHtml(row.word)}</span>
        <span class="hist-row-meta">${escapeHtml(historyDayLabel(row.at))}</span>
        <span class="hist-row-pts">${row.pts || ''}</span>
      </button>
      ${favButtonHtml(row.word, row.pts, escapeHtml)}
    </div>`
    )
    .join('')
}

function setFavOpen(on) {
  if (!favSheet) return
  favSheet.hidden = !on
  if (on) renderFavorites()
}

function setHistOpen(on) {
  if (!histSheet) return
  histSheet.hidden = !on
  if (on) renderHistory()
  paintHistBtn()
}

function recordWords(entries) {
  for (const entry of entries) {
    if (entry?.word) rememberWord(entry)
  }
  paintHistBtn()
  if (histSheet && !histSheet.hidden) renderHistory()
  const owner = getCurrentUser()?.sub
  if (owner) {
    import('./competitive.js?v=167').then(({ saveHistoryWord }) => {
      if (getCurrentUser()?.sub !== owner || clearingHistory) return
      for (const entry of entries) if (entry?.word) saveHistoryWord(entry, { owner })
    }).catch(() => {})
  }
}

let historyRevision = 0
let clearingHistory = false
async function syncCloudHistory() {
  if (clearingHistory) return
  if (!getCurrentUser()) return
  const owner = getCurrentUser().sub
  const revision = historyRevision
  try {
    const { fetchHistory } = await import('./competitive.js?v=167')
    const remote = await fetchHistory()
    if (!remote.ok || revision !== historyRevision || getCurrentUser()?.sub !== owner) return
    mergeHistory(remote.history)
    paintHistBtn()
    if (histSheet && !histSheet.hidden) renderHistory()
    // Local history has no account owner. Never upload a previous visitor's
    // saved words into the account that happens to sign in next.
  } catch {
    /* offline */
  }
}

let accountSessionRequest = null
let accountHistoryRequest = null
let accountCheckedAt = -Infinity
function refreshAccount() {
  if (accountSessionRequest) return accountSessionRequest
  if (Date.now() - accountCheckedAt < 30000) return Promise.resolve(getCurrentUser())
  accountCheckedAt = Date.now()
  accountSessionRequest = checkSession().then(user => {
    game.setUser(user)
    // Account/history hydration never belongs on the local startup path.
    // A slow history read must not delay the next session refresh either.
    if (user && !accountHistoryRequest) {
      accountHistoryRequest = syncCloudHistory().catch(() => {}).finally(() => { accountHistoryRequest = null })
    }
    return user
  }).catch(() => getCurrentUser()).finally(() => { accountSessionRequest = null })
  return accountSessionRequest
}

document.addEventListener('visibilitychange', () => {
  if (!document.hidden) void refreshAccount()
})
window.addEventListener('pageshow', event => {
  if (event.persisted) void refreshAccount()
})

function boardSplit() {
  // Standings have one dedicated navigation entry on every screen size.
  return false
}

function showPanel(name) {
  document.querySelectorAll('[data-panel]').forEach((el) => {
    el.hidden = el.dataset.panel !== name
  })
  document.body.classList.toggle('game-split', boardSplit())
}

// "Combiner" in the address: the filters travel with the link.
const MULTI_PARAMS = { start: 'start', has: 'has', end: 'end', n: 'length', inf: 'infinitives', flex: 'hideInflections' }

function writeUrl() {
  const p = new URLSearchParams()
  p.set('lang', getLang())
  p.set('dict', getDict())
  // On the rack, a Spanish separator (L·L is two tiles) is part of the letters.
  const word = nav === 'check' ? checkedText() : normalize(q.value, { rack: nav === 'rack' })
  if (nav !== 'game' && word) p.set('w', word)
  else if (nav === 'check') p.set('vue', 'check')
  // The same word can be playable with one Spanish set and not with the other.
  if (getLang() === 'es') p.set('ed', getEsEdition())
  if (inApp) p.set('app', '1')
  if (nav === 'game') {
    p.set('vue', 'jeu')
    if (gameRack) p.set('d', gameRack)
    if (gameCat) p.set('c', gameCat)
  }
  if (nav === 'rack') p.set('vue', 'tiroir')
  if (nav === 'info') p.set('vue', 'info')
  if (nav === 'board') p.set('vue', 'classement')
  if (nav === 'lists') {
    p.set('vue', 'lists')
    if (findMode === 'multi') p.delete('w')
    else if (!word) p.set('len', listKind)
    if (findMode !== 'prefix') p.set('t', findMode)
    if (findMode === 'multi') {
      const filters = multiFilters()
      for (const [name, key] of Object.entries(MULTI_PARAMS)) if (filters[key]) p.set(name, filters[key] === true ? '1' : filters[key])
    }
  }
  if (nav === 'rack' && boardLetters()) p.set('b', boardLetters())
  if (nav === 'rack' && rackLen !== 'all') p.set('len', rackLen)
  const next = p.toString() ? `?${p}` : location.pathname
  const now = location.pathname + location.search
  if (next === now || next === location.pathname && !location.search) {
    if (next === location.pathname && !location.search) return
    if (next === now) return
  }
  writingUrl = true
  history.replaceState(null, '', next)
  writingUrl = false
  document.title =
    nav === 'game' ? t('doc_game') : nav === 'board' ? t('doc_board') : nav === 'rack' ? t('doc_rack') : word ? `${word} · Verimots` : t('title')
}

function readUrl() {
  const p = new URLSearchParams(location.search)
  const vueRack = ['tiroir', 'rack'].includes(p.get('vue'))
  const word = normalize(p.get('w') || p.get('mot') || '', { rack: vueRack })
  const vue = p.get('vue')
  if (word && !vue) {
    nav = 'check'
  } else if (!vue) {
    nav = 'game'
  } else {
    nav =
      vue === 'jeu'
        ? 'game'
        : vue === 'classement'
          ? 'board'
          : vue === 'tiroir'
            ? 'rack'
            : ['check', 'lists', 'info', 'rack', 'game', 'board'].includes(vue)
              ? vue
              : 'game'
  }
  // Searches shared from the former advanced mode (adv=1&t=prefix) open in Listes.
  const find = FIND_MODES.includes(p.get('t')) ? p.get('t') : ''
  if (find && nav === 'check') nav = 'lists'
  if (nav === 'lists') findMode = find || 'prefix'
  // "len" is the list shown on Listes, the word length asked for on the rack.
  const len = p.get('len') || ''
  if (nav === 'lists') listKind = ['2', '3', 'values'].includes(len) ? len : '2'
  else if (nav === 'rack') rackLen = /^(?:[2-9]|1[0-5])$/.test(len) ? len : 'all'
  if (word) q.value = nav === 'check' ? splitPlay(p.get('w') || p.get('mot')).text.trim() : word
  if (nav === 'rack') setBoardLetters(p.get('b') || '')
  if (findMode === 'multi' && nav === 'lists') {
    multiStart.value = normalize(p.get('start') || '')
    multiHas.value = normalize(p.get('has') || '')
    multiEnd.value = normalize(p.get('end') || '')
    multiLength.value = /^(?:[2-9]|1[0-5])$/.test(p.get('n') || '') ? p.get('n') : ''
    multiInfinitives.checked = p.get('inf') === '1'
    multiHideInflections.checked = p.get('flex') === '1'
  }
  return word
}

/** Letters side by side on the board: known tiles only, at least one square left free. */
function boardLetters() {
  const codes = encodeTiles(normalize(boardQ?.value || '', { rack: true }).replace(/[?.*]/g, ''), getLang(), getEsEdition())
  return decodeRack(codes.slice(0, 14), getLang(), getEsEdition())
}

function setBoardLetters(value) {
  if (boardQ) boardQ.value = value
}

/** The board letters go under the rack, once there is a rack to play with. */
function paintBoardField(raw) {
  if (!onBoardBox) return
  const typed = boardQ.value
  const run = boardLetters()
  onBoardBox.hidden = nav !== 'rack' || (!raw && !typed)
  boardClear.hidden = !typed
  const blank = /[?.*]/.test(typed.toUpperCase().replace(/L\.(?=L)/g, ''))
  if (blank || document.activeElement !== boardQ || typed.toUpperCase() !== run) boardHelp.textContent = t(blank ? 'onboard_blank' : 'onboard_help')
  boardHelp.classList.toggle('is-note', blank)
  if (typed !== run) boardQ.value = run + halfTile(typed)
}

function syncChrome() {
  const placeholders = {
    check: t('placeholder'),
    lists: t('placeholder_find'),
    rack: t('placeholder_rack'),
  }
  const keepClosed = nav === 'game' && document.body.classList.contains('game-closed')
  // State classes owned by game.js survive the rebuild.
  const keep = ['auth-gate', 'has-chart'].filter((c) => document.body.classList.contains(c)).map((c) => ` ${c}`).join('')
  document.body.className = `view-${nav}${inApp ? ' in-app' : ''}${keepClosed ? ' game-closed' : ''}${boardSplit() ? ' game-split' : ''}${isKids() ? ' kids' : ''}${isTraining() ? ' training' : ''}${keep}`
  if (brandSub) {
    brandSub.textContent = dictLabel()
    brandSub.setAttribute('aria-label', `${t('dict_open')} · ${dictLabel()}`)
  }
  paintDictPop()
  const dictLine = document.getElementById('dict-line')
  if (dictLine) {
    dictLine.innerHTML = `<strong>${escapeHtml(dictLabel())}</strong> · ${escapeHtml(t(`board_lang_${getLang()}`))}`
    dictLine.setAttribute('aria-label', `${t('dict_open')} · ${dictLabel()}`)
  }
  if (nav === 'board') mountBoardPage(true)
  const brandHome = document.getElementById('brand-home')
  if (brandHome) {
    brandHome.href = `https://verimots.hackdict.com/?lang=${getLang()}`
    brandHome.setAttribute('aria-label', t('home'))
  }
  document.title =
    nav === 'game' ? t('doc_game') : nav === 'board' ? t('doc_board') : nav === 'rack' ? t('doc_rack') : t('title')
  const playLink = document.querySelector('.play-link')
  if (playLink) playLink.hidden = inApp
  document.querySelectorAll('.legal-link').forEach((el) => {
    el.hidden = nav === 'game' || nav === 'board'
    const href = el.getAttribute('href') || ''
    if (el.tagName === 'A' && /confidentialite|privacy|privacidad|privadesa/.test(href)) {
      el.setAttribute('href', { en: '/privacy.html', es: '/privacidad.html', ca: '/privadesa.html' }[getLang()]
        || '/confidentialite.html')
    }
    if (el.tagName === 'A' && (href.includes('dictionnair') || href.includes('diccionari'))) {
      el.setAttribute('href', dictsPage())
    }
  })
  if (modeSwitch) modeSwitch.hidden = nav !== 'check' && nav !== 'rack' && nav !== 'lists'
  // "Combiner" has its own fields.
  search.hidden = nav === 'game' || nav === 'info' || nav === 'board' || (nav === 'lists' && findMode === 'multi')
  document.querySelectorAll('#tabs [data-tab]').forEach((btn) => {
    const key = btn.dataset.tab
    const on =
      key === nav ||
      (nav === 'rack' && key === 'check') ||
      (nav === 'lists' && key === 'check')
    btn.setAttribute('aria-current', on ? 'page' : 'false')
  })
  paintLoginTab()
  paintDicts()
  qLabel.textContent = t({ rack: 'q_label_rack', lists: 'q_label_find' }[nav] || 'q_label')
  q.placeholder = placeholders[nav] || placeholders.check
  // Multi-character tiles need room: the longest 15-tile Catalan word runs to
  // 19 characters, and eight L·L tiles in a rack to 24.
  // A word to check is never cut short: the start of a longer word is another word.
  q.maxLength = nav === 'check'
    ? 40
    : getLang() === 'es'
      ? (nav === 'rack' ? 26 : 17)
      : getLang() === 'ca'
        ? (nav === 'rack' ? 26 : 21)
        : nav === 'rack' ? 16 : 15
  if (qJoker) qJoker.hidden = nav !== 'rack'
  if (qUnknown) qUnknown.hidden = nav !== 'check'
  if (onBoardBox && nav !== 'rack') onBoardBox.hidden = true
  if (qGem) qGem.hidden = getLang() !== 'ca' || (nav !== 'rack' && nav !== 'check' && nav !== 'lists')
  if (multiTools) multiTools.hidden = findMode !== 'multi'
  if (multiInfinitives) {
    const supported = getLang() !== 'en'
    multiInfinitives.disabled = !supported
    if (!supported) multiInfinitives.checked = false
    const label = multiInfinitives.closest('label')
    if (label) label.hidden = !supported
  }
  rackPreview.hidden = nav !== 'rack'
  document.querySelectorAll('#mode-switch [data-nav]').forEach((btn) => {
    btn.setAttribute('aria-current', btn.dataset.nav === nav ? 'page' : 'false')
  })
  document.querySelectorAll('.find-tools [data-find]').forEach((b) => {
    b.setAttribute('aria-pressed', b.dataset.find === findMode ? 'true' : 'false')
  })
  document.querySelectorAll('.len-chips [data-len]').forEach((b) => {
    b.setAttribute('aria-pressed', b.dataset.len === rackLen ? 'true' : 'false')
  })
}

async function paintApkLink() {
  // No-op: Play Store link is now in the HTML
}

function setNav(name) {
  const changed = nav !== name
  nav = name
  syncChrome()
  showPanel(name)
  if (changed) window.scrollTo(0, 0)
  if (name === 'lists') run()
  if (name === 'info') {
    renderStudy()
    void refreshAccount()
  }
  if (name === 'game') enterGame()
  mountBoardPage(name === 'board')
  if (name === 'check' || name === 'rack') {
    renderRackPreview()
    run()
    // Back on a list of results, the keyboard would cover them.
    if (!rackBack) q.focus()
  }
  writeUrl()
}

// Share the Board renderer with the standalone page, preserving the active game.
const boardPageEl = document.getElementById('board-page')
let boardInstance = null
let boardLanguage = null
let boardActive = false
function mountBoardPage(on) {
  const entering = on && !boardActive
  boardActive = on
  if (!on || !boardPageEl) return
  if (!boardInstance || boardLanguage !== getLang()) {
    boardInstance?.dispose()
    boardLanguage = getLang()
    boardInstance = mountLeaderboard(boardPageEl, {
      lang: boardLanguage,
      onName: openPlayerDialog,
      onPlay: async ({ lang, play, view }) => {
        if (LANGS.includes(lang) && lang !== getLang()) await switchLang(lang)
        if (['bingo', 'kids', 'find', 'training', 'revisions'].includes(play)) linkedGame = play
        setNav(view === 'check' ? 'check' : 'game')
      },
    })
  } else if (entering) {
    boardInstance.refresh()
  }
}

function isAccountLinked() {
  const user = getCurrentUser()
  return !!user && !user.guest
}

// Header account button. Strings stay here rather than in i18n.js so the
// shared module graph keeps its version.
const ACCOUNT_BUTTON = {
  fr: { in: 'Se connecter', you: 'Mon compte', edit: 'Modifier' },
  en: { in: 'Sign in', you: 'My account', edit: 'Edit' },
  es: { in: 'Iniciar sesión', you: 'Mi cuenta', edit: 'Editar' },
  ca: { in: 'Inicia la sessió', you: 'El meu compte', edit: 'Edita' },
}
const accountBtn = document.getElementById('acct-btn')

function paintAccountButton() {
  if (!accountBtn) return
  const user = getCurrentUser()
  const named = !!user && !user.needsName
  const linked = !!user && !user.guest
  const words = ACCOUNT_BUTTON[getLang()] || ACCOUNT_BUTTON.en
  const label = named ? `${words.you}${user.name ? ` · ${user.name}` : ''}` : words.in
  accountBtn.setAttribute('aria-label', label)
  accountBtn.title = label
  accountBtn.classList.toggle('is-linked', linked)
  const pic = accountBtn.querySelector('.acct-pic')
  const photo = linked && typeof user.picture === 'string' && /^https:\/\//.test(user.picture) ? user.picture : ''
  if (pic.getAttribute('src') !== photo) {
    if (photo) pic.src = photo
    else pic.removeAttribute('src')
  }
  pic.hidden = !photo
  // No photo: the player's own letter, as on the board.
  const tile = accountBtn.querySelector('.acct-tile')
  const letter = named && !photo ? nameTile(user.name, getLang()) : null
  if (tile) {
    tile.hidden = !letter
    tile.textContent = letter ? letter.letter : ''
  }
  accountBtn.querySelector('svg').style.display = photo || letter ? 'none' : ''
  const rename = document.getElementById('user-rename')
  if (rename) rename.textContent = words.edit
}

accountBtn?.querySelector('.acct-pic')?.addEventListener('error', (event) => {
  event.currentTarget.hidden = true
  accountBtn.querySelector('svg').style.display = ''
})

// One dialog for the player: a name to choose when there is none, otherwise
// rename, link Google or sign out. With no answer from the server yet (offline),
// the Options card and its Google button remain the way in.
function openPlayerDialog() {
  if (needsPlayerName()) return openNameDialog({ mode: 'gate', lang: getLang(), dismissable: true })
  if (getCurrentUser()) return openNameDialog({ mode: 'account', lang: getLang() })
  setNav('info')
  requestAnimationFrame(() => {
    const prompt = document.getElementById('login-prompt')
    const target = prompt && !prompt.hidden ? prompt : document.getElementById('game-user')
    target?.scrollIntoView({ block: 'center', behavior: matchMedia('(prefers-reduced-motion: reduce)').matches ? 'auto' : 'smooth' })
  })
  void refreshAccount()
  return null
}
accountBtn?.addEventListener('click', openPlayerDialog)
document.getElementById('user-rename')?.addEventListener('click', openPlayerDialog)

function paintLoginTab() {
  paintAccountButton()
  const linked = isAccountLinked()
  const button = document.querySelector('#tabs [data-tab="info"]')
  if (!button) return
  const label = button.querySelector('span')
  const key = 'tab_info'
  label.dataset.i18n = key
  label.textContent = t(key)
  button.classList.remove('tab-login')
  button.setAttribute('aria-label', t(key))
  const glyph = button.querySelector('svg')
  if (glyph) glyph.outerHTML = icon('info')
  const prompt = document.getElementById('login-prompt')
  if (prompt) prompt.hidden = linked
  const signin = document.getElementById('account-signin-btn')
  if (linked && signin) delete signin.dataset.lang
  if (!linked && nav === 'info' && signin && signin.dataset.lang !== getLang()) {
    signin.dataset.lang = getLang()
    void game.mountAccountSignIn()
  }
}
document.addEventListener('verimots-account', paintLoginTab)
document.addEventListener('verimots-session', (event) => game.setUser(event.detail))
document.getElementById('login-retry')?.addEventListener('click', () => game.mountAccountSignIn())

function blankCount(raw) {
  return [...raw].filter((c) => c === '?' || c === '.' || c === '*').length
}

/** A bag holds two jokers: typed, pasted and linked racks keep the first two. */
function capBlanks(raw) {
  let blanks = 0
  return [...raw].filter((c) => !(c === '?' || c === '.' || c === '*') || ++blanks <= 2).join('')
}

function multiFilters() {
  return {
    start: normalize(multiStart?.value || '').replace(/[?.*]/g, ''),
    has: normalize(multiHas?.value || '').replace(/[?.*]/g, ''),
    end: normalize(multiEnd?.value || '').replace(/[?.*]/g, ''),
    length: Math.max(0, Math.min(15, Number(multiLength?.value) || 0)),
    infinitives: getLang() !== 'en' && !!multiInfinitives?.checked,
    hideInflections: !!multiHideInflections?.checked,
  }
}

function hasMultiFilter(filters = multiFilters()) {
  return !!(filters.start || filters.has || filters.end || filters.length || filters.infinitives || filters.hideInflections)
}

function addBlankToRack() {
  const raw = normalize(q.value, { rack: nav === 'rack' })
  if (blankCount(raw) >= 2 || tlen(raw) >= 16) return
  q.value = raw + '?'
  q.focus()
  run()
}

/** The ela geminada needs an interpunct no plain keyboard offers on a phone. */
function addGeminateTile() {
  const raw = normalize(q.value, { rack: nav === 'rack' })
  if (tlen(raw) >= 16) return
  // The words before it stay apart.
  q.value = (nav === 'check' ? splitPlay(q.value).text : raw) + 'L·L'
  q.focus()
  run()
}

function renderRackPreview() {
  const raw = capBlanks(normalize(q.value, { rack: true }))
  if (nav !== 'rack') {
    rackPreview.hidden = true
    rackPreview.innerHTML = ''
    return
  }
  rackPreview.hidden = false
  const blanks = blankCount(raw)
  const n = tlen(raw)
  const tiles = raw
    ? tilesHtml(raw, [], { remove: true })
    : `<div class="tiles"></div>`
  rackPreview.innerHTML = `${tiles}
    <p class="preview-cap">${raw ? escapeHtml(t('tiles_n', n)) : escapeHtml(t('rack_empty_hint'))}${blanks ? ` · ${escapeHtml(t('blanks_n', blanks))}` : ''}</p>`
}

const dailyEl = document.getElementById('daily')
let dailySeq = 0
let dailySeen = false

// A word to discover on the empty check page: the day's word first, then a
// random one each time the field is cleared or the shuffle is tapped.
async function renderDaily(random = dailySeen) {
  if (!dailyEl) return
  if (nav !== 'check' || normalize(q.value) || !ready) {
    dailyEl.hidden = true
    return
  }
  const seq = ++dailySeq
  // A word worth discovering has a definition of its own. Inflections
  // ("forme de…", "pluriel de…") and words the dictionary cannot define are
  // skipped — a few steps along the same deterministic pool for the day's
  // word, another random pick otherwise.
  let daily = null
  let payload = null
  for (let attempt = 0; attempt < 4; attempt++) {
    let pick = null
    try {
      pick = await ask('daily', { random, skip: attempt })
    } catch {
      pick = null
    }
    dailySeen = true
    if (seq !== dailySeq) return
    if (!pick?.word || staleResult(pick)) break
    const def = await loadDefinition(pick.word, { stable: true })
    if (seq !== dailySeq) return
    daily = pick
    payload = def
    if (def?.unavailable || def?.offline) break
    if (!def?.found) continue
    const senses = def.senses || []
    const onlyInflections = senses.length > 0 && senses.every((s) => (s.defs || []).every(isInflectionDef))
    if (!onlyInflections) break
  }
  if (!daily?.word) return
  if (nav !== 'check' || normalize(q.value)) return
  const loc = uiLocale()
  const when = new Date().toLocaleDateString(loc, { weekday: 'long', day: 'numeric', month: 'long' })
  dailyEl.hidden = false
  dailyEl.innerHTML = `
    <div class="daily-head">
      <p class="daily-kicker">${escapeHtml(t(daily.random ? 'daily_random_title' : 'daily_title'))}</p>
      <span class="daily-side">
        ${daily.random ? '' : `<span class="daily-date">${escapeHtml(when)}</span>`}
        <button type="button" class="daily-next" id="daily-next" aria-label="${escapeHtml(t('daily_next'))}" title="${escapeHtml(t('daily_next'))}">
          <svg viewBox="0 0 24 24" aria-hidden="true"><path fill="currentColor" d="M17.65 6.35A7.96 7.96 0 0 0 12 4a8 8 0 1 0 7.75 10h-2.08A6 6 0 1 1 12 6c1.66 0 3.14.69 4.22 1.78L13 11h7V4l-2.35 2.35z"/></svg>
        </button>
      </span>
    </div>
    <button type="button" class="daily-word" data-word="${escapeHtml(daily.word)}">
      ${tilesHtml(daily.word)}
      <span class="daily-meta">${t('letters_pts', daily.tiles ?? tlen(daily.word), daily.score)}</span>
      <span class="daily-tap">${escapeHtml(t('daily_tap'))} →</span>
    </button>
    <div class="game-def-body" id="daily-def">${defBody(null, escapeHtml)}</div>`
  if (seq !== dailySeq || dailyEl.hidden) return
  const blob = (payload?.senses || []).flatMap((s) => s.defs).join(' ')
  const formOf = extractFormOf(blob)
  const inflection = payload?.found && (payload.senses || []).every((s) => s.defs.every(isInflectionDef))
  const root = inflection && formOf ? await loadDefinition(formOf, { stable: true }) : null
  if (seq !== dailySeq || dailyEl.hidden) return
  const box = document.getElementById('daily-def')
  if (box) box.innerHTML = defBody(payload, escapeHtml, { formOf, root, word: daily.word })
}

dailyEl?.addEventListener('click', (e) => {
  if (e.target.closest('#daily-next')) {
    e.stopPropagation()
    renderDaily(true)
  }
})

// One tile longer in front or behind, anagrams, or the closest real words.
// The verdict is on screen before this arrives, and stays where it is.
function relatedChip(word, tile = '', front = false) {
  const text = !tile
    ? escapeHtml(word)
    : front
      ? `<b>${escapeHtml(tile)}</b>${escapeHtml(word.slice(tile.length))}`
      : `${escapeHtml(word.slice(0, -tile.length))}<b>${escapeHtml(tile)}</b>`
  return `<button type="button" class="chip" data-word="${escapeHtml(word)}">${text}</button>`
}

function relatedGroup(title, chips) {
  return chips.length ? `<div class="related-group"><h3>${escapeHtml(title)}</h3><div class="words">${chips.join('')}</div></div>` : ''
}

function lettersButton(word) {
  return `<button type="button" class="letters-btn" data-letters="${escapeHtml(word)}">${icon('rack')}<span>${escapeHtml(t('letters_cta'))}</span></button>`
}

function renderRelated(word, related) {
  if (!relatedEl) return
  relatedEl.hidden = !related
  if (!related) {
    relatedEl.innerHTML = ''
    return
  }
  const defs = verdict.querySelector('#defs')
  if (defs) defs.before(relatedEl)
  else verdict.after(relatedEl)
  const count = related.ok ? related.front.length + related.back.length + related.anagrams.length : related.near.length
  const groups = related.ok
    ? [
      relatedGroup(t('hooks_front'), related.front.map((hook) => relatedChip(hook.word, hook.tile, true))),
      relatedGroup(t('hooks_back'), related.back.map((hook) => relatedChip(hook.word, hook.tile))),
      relatedGroup(t('anagrams_title'), related.anagrams.map((other) => relatedChip(other))),
    ].join('')
    : `<div class="words">${related.near.map((other) => relatedChip(other)).join('')}</div>`
  // Folded until asked for: at the table, a verdict must not hand out words.
  relatedEl.innerHTML = (count
    ? `<details class="related-more" data-key="${escapeHtml(relatedKey(word))}"${relatedOpened.has(relatedKey(word)) ? ' open' : ''}>
        <summary>${escapeHtml(t(related.ok ? 'related_title' : 'near_title'))}<span class="related-count">${count}</span></summary>
        <div class="related-body">${groups}</div>
      </details>`
    : `<p class="related-none">${escapeHtml(t(related.ok ? 'related_none' : 'near_none'))}</p>`) + lettersButton(word)
}

// Words unfolded under a verdict are open again on the way back to it, and only
// then: at the table, a word looked up again must not hand out its own.
const relatedOpened = new Set()
const relatedKey = (word) => `${getDict()} ${word}`
relatedEl?.addEventListener('click', (e) => {
  const more = e.target.closest('summary')?.parentElement
  if (more) relatedOpened[more.open ? 'delete' : 'add'](more.dataset.key)
})

function renderCheck(word, result) {
  findOut.hidden = true
  if (!word || !ready) renderRelated('', null)
  if (!word || !ready || !result.ok || result.unplayable) wordScore.end()
  if (!word) {
    announce('')
    verdict.hidden = true
    delete verdict.dataset.shown
    verdict.className = 'verdict idle'
    lastShare = null
    renderDaily()
    return
  }
  if (dailyEl) dailyEl.hidden = true
  verdict.hidden = false
  if (!ready) {
    verdict.className = 'verdict idle'
    verdict.innerHTML = `<p class="pending">${t('loading_lex')}</p>`
    return
  }
  lastShare = {
    word: result.word || word,
    ok: Boolean(result.ok),
    unplayable: Boolean(result.unplayable),
    score: result.score || 0,
    def: firstDef(result.definition),
  }
  // The definition arrives after the verdict: fill it in without rebuilding
  // the card, so that a focused button or an open menu is left alone.
  const shown = `${getDict()}:${getEsEdition()}:${lastShare.word}`
  if (result.definition && verdict.dataset.shown === shown) {
    const defs = document.getElementById('defs')
    if (defs) defs.outerHTML = defsHtml(result.definition)
    shareCount()
    verdict.querySelector('.wa-mini')?.setAttribute('href', waHref(lastShare))
    if (result.definition.url) verdict.querySelector('[data-wiki]')?.setAttribute('href', result.definition.url)
    return
  }
  verdict.dataset.shown = shown
  const counted = lastShare.ok && !lastShare.unplayable
  if (counted) {
    const play = openedPlay?.word === lastShare.word && openedPlay.tiles === tileSet() ? openedPlay.play : null
    wordScore.begin(encodeTiles(lastShare.word, getLang(), getEsEdition()), tileTokens(lastShare.word, getLang(), getEsEdition()), letterValues(), play, tileSpec(getLang(), getEsEdition()).bag)
    shareCount()
  }
  const points = counted ? wordScore.total() : 0
  announce(`${lastShare.word} · ${lastShare.unplayable
    ? t('listed_unplayable', dictLabel())
    : lastShare.ok ? `${t('playable', dictLabel())} · ${t('letters_pts', result.tiles ?? tlen(lastShare.word), points)}` : t('not_in_list', dictLabel())}`)
  const back = wordStack.length
    ? backBtn(wordStack[wordStack.length - 1], escapeHtml)
    : rackReturn
      ? backBtn(rackReturn.letters ? rackReturn.letters + (rackReturn.board ? ` + ${rackReturn.board}` : '') : t('nav_lists'), escapeHtml).replace('data-def-back=', `aria-label="${escapeHtml(rackReturn.letters ? t('rack_back', rackReturn.letters) : t('lists_back'))}" data-rack-back data-def-back=`)
      : ''
  // Tiles already spell the word — no duplicate headline. Star sits top-right,
  // share is a small round WhatsApp icon like in the games.
  const waMini = `<a class="wa-mini" href="${escapeHtml(waHref(lastShare))}" target="_blank" rel="noopener noreferrer" aria-label="${escapeHtml(lastShare.ok ? t('share_wa') : t('share_refuse'))}" title="${escapeHtml(lastShare.ok ? t('share_wa') : t('share_refuse'))}">${WA_ICON}</a>`
  if (result.ok) {
    verdict.className = result.unplayable ? 'verdict warn' : 'verdict ok'
    verdict.innerHTML = `
      ${back}
      <div class="verdict-head">
        <div class="status">${t(result.unplayable ? 'listed_unplayable' : 'playable', dictLabel())}</div>
        ${favButtonHtml(result.word, result.score, escapeHtml)}
      </div>
      ${counted ? wordScore.tilesHtml() : tilesHtml(result.word)}
      <div class="meta-line">
        ${counted ? wordScore.buttonHtml() : `<span>${t('unplayable_kw')}</span>`}
        <span class="meta-actions">
          ${waMini}
          <a data-wiki href="${escapeHtml(result.definition?.url || wikiUrl(result.word, result.definition?.lemma))}" target="_blank" rel="noopener noreferrer">${t('wiki')}</a>
        </span>
      </div>
      ${counted ? wordScore.panelHtml() : ''}
      ${defsHtml(result.definition)}`
    if (counted) wordScore.paint()
  } else {
    verdict.className = 'verdict no'
    verdict.innerHTML = `
      ${back}
      <div class="verdict-head">
        <div class="status">${t('not_in_list', dictLabel())}</div>
        ${waMini}
      </div>
      <p class="word">${escapeHtml((result && result.word) || word)}</p>${tlen(word) > 15 ? `
      <p class="too-long">${escapeHtml(t('too_long', tlen(word)))}</p>` : ''}`
  }
}

/** The message says what the card says: the blanks of the rack, the bonus, the player's own count. */
function shareCount() {
  if (!lastShare?.ok || lastShare.unplayable) return
  lastShare.score = wordScore.total()
  lastShare.count = wordScore.shared()
}

// Points as they lie on the board, opened from the word's own tiles.
const wordScore = createWordScore(verdict, {
  t, escapeHtml, announce,
  onTotal() {
    if (!lastShare) return
    shareCount()
    verdict.querySelector('.wa-mini')?.setAttribute('href', waHref(lastShare))
  },
})

// A rack with two jokers makes thousands of words: each length opens with the
// best few, and the rest on request.
const GROUP_LIMIT = 40
const GROUP_STEP = 400
const groupTotal = (group) => group.total ?? group.words.length
function groupChips(words) {
  return words.map((entry) => {
    const w = typeof entry === 'string' ? { word: entry, score: '', jokers: [] } : entry
    const jokers = new Set(w.jokers || [])
    const glyphs = tileTokens(w.word, getLang(), getEsEdition())
    // Words written around the board's letters: those, underlined, and their own bonus.
    const from = w.used ? w.at : -1
    const to = w.used ? w.at + glyphs.length - w.used : -1
    const letters = glyphs
      .map((glyph, i) => (jokers.has(i) ? `<span class="jk">${escapeHtml(glyph)}</span>` : i >= from && i < to ? `<span class="bd">${escapeHtml(glyph)}</span>` : escapeHtml(glyph)))
      .join('')
    const pts = w.score === '' ? '' : w.used ? w.score : playPoints(w.word, w.score)
    const spoken = jokers.size || w.used
      ? ` aria-label="${escapeHtml(t('play_spoken', w.word, pts, [...jokers].map((i) => glyphs[i]).join(', '), glyphs.slice(Math.max(0, from), Math.max(0, to)).join('')))}"`
      : ''
    return `<button type="button" class="chip" data-word="${escapeHtml(w.word)}"${spoken}>${letters}${pts !== '' ? `<span class="pts">${pts}</span>` : ''}</button>`
  }).join('')
}
function moreButton(group, i, shown) {
  const left = groupTotal(group) - shown
  const step = Math.min(GROUP_STEP, group.words.length - shown)
  if (left <= 0) return ''
  if (step <= 0) return `<p class="more-refine">${escapeHtml(t('more_refine', left))}</p>`
  return `<button type="button" class="more-words" data-more="${i}">${escapeHtml(step < left ? t('more_words_step', step, left) : t('more_words', left))}</button>`
}
const shownGroups = new WeakMap()
function bindMore(target) {
  target.addEventListener('click', (e) => {
    const button = e.target.closest('[data-more]')
    const group = button && shownGroups.get(target)?.[Number(button.dataset.more)]
    if (!group) return
    const box = button.previousElementSibling
    const shown = box.children.length
    // A long list grows in steps, so that no tap freezes the page.
    box.insertAdjacentHTML('beforeend', groupChips(group.words.slice(shown, shown + GROUP_STEP)))
    box.children[shown]?.focus({ preventScroll: true })
    button.outerHTML = moreButton(group, button.dataset.more, box.children.length)
  })
}
bindMore(rackOut)
bindMore(findOut)
bindMore(listsFind)

function renderGroups(target, groups, emptyText, summary, open = {}) {
  shownGroups.set(target, groups || [])
  if (!groups || !groups.length) {
    target.innerHTML = `<p class="empty">${emptyText}</p>`
    return
  }
  const total = groups.reduce((n, g) => n + groupTotal(g), 0)
  target.innerHTML = `<p class="result-sum">${summary || escapeHtml(t('words_n', total))}</p>` +
    groups.map((g, i) => {
      const bonus = (g.words[0]?.used ? g.words[0].bonus : g.len === 7 && typeof g.words[0] === 'object') ? ` · ${escapeHtml(t('bonus_incl'))}` : ''
      // Back from a word, a group is as open as the player left it.
      const shown = Math.max(GROUP_LIMIT, open[g.len] || 0)
      return `
      <div class="group">
        <h3>${escapeHtml(t('tiles_n', g.len))} · ${groupTotal(g)}${bonus}</h3>
        <div class="words" data-len="${g.len}">${groupChips(g.words.slice(0, shown))}</div>${moreButton(g, i, shown)}
      </div>`
    }).join('')
}

function renderFind({ words, counts = {}, total = words.length }, query, open) {
  if (!words.length) {
    listsFind.innerHTML = `<p class="empty">${escapeHtml(t('find_none', query))}</p>`
    announce(t('find_none', query))
    return
  }
  const groups = []
  const by = new Map()
  for (const w of words) {
    const len = tlen(w)
    if (!by.has(len)) by.set(len, [])
    by.get(len).push(w)
  }
  for (const len of [...by.keys()].sort((a, b) => a - b)) {
    groups.push({ len, words: by.get(len), total: counts[len] })
  }
  renderGroups(listsFind, groups, '', escapeHtml(t('find_summary', total, query)), open)
  announce(t('find_summary', total, query))
}

const dictPop = document.getElementById('dict-pop')

function dictPopOpen() {
  return Boolean(dictPop && !dictPop.hidden)
}

// It opens under the button that asked for it: in Options, or beside the word checked.
let dictButton = brandSub
function setDictOpen(on, button = dictButton) {
  if (!dictPop || !button) return
  dictButton?.setAttribute('aria-expanded', 'false')
  dictButton?.classList.remove('is-open')
  dictButton = button
  if (on) button.after(dictPop)
  dictPop.hidden = !on
  button.classList.toggle('is-open', on)
  button.setAttribute('aria-expanded', on ? 'true' : 'false')
  if (on) {
    paintDictPop()
    dictPop.querySelector('[aria-selected="true"]')?.focus()
  }
}

dictPop?.addEventListener('keydown', (event) => {
  const options = [...dictPop.querySelectorAll('[role="option"]')]
  const current = options.indexOf(document.activeElement)
  let next
  if (event.key === 'ArrowDown') next = (current + 1) % options.length
  if (event.key === 'ArrowUp') next = (current - 1 + options.length) % options.length
  if (event.key === 'Home') next = 0
  if (event.key === 'End') next = options.length - 1
  if (next !== undefined) { event.preventDefault(); options[next]?.focus() }
})

function paintDictPop() {
  if (!dictPop) return
  const current = getDict()
  dictPop.innerHTML = DICTS.flatMap((item) => {
    const lang = item.lang.toUpperCase()
    if (item.id === 'rla') {
      // Spanish has two official tile sets — the quick switcher shows both.
      return ['fise', 'na'].map((edition) => {
        const on = item.id === current && getEsEdition() === edition
        const label = t(edition === 'na' ? 'es_edition_na_short' : 'es_edition_fise_short')
        return `<button type="button" role="option" class="dict-pop-item${on ? ' is-on' : ''}" data-dict="${item.id}" data-es-edition="${edition}" aria-selected="${on ? 'true' : 'false'}">
          <span class="dict-pop-lang">${lang}</span>
          <span>${escapeHtml(dictLabel(item.id))} · ${escapeHtml(label)}</span>
        </button>`
      })
    }
    const on = item.id === current
    return [`<button type="button" role="option" class="dict-pop-item${on ? ' is-on' : ''}" data-dict="${item.id}" aria-selected="${on ? 'true' : 'false'}">
      <span class="dict-pop-lang">${lang}</span>
      <span>${escapeHtml(dictLabel(item.id))}</span>
    </button>`]
  }).join('')
}

async function paintDicts() {
  const current = getDict()
  document.querySelectorAll('#settings-dicts [data-dict]').forEach((btn) => {
    const on = btn.dataset.dict === current
    btn.setAttribute('aria-pressed', on ? 'true' : 'false')
    btn.setAttribute('aria-checked', on ? 'true' : 'false')
  })
  const caTiles = document.getElementById('ca-tiles')
  if (caTiles) caTiles.hidden = current !== 'disc'
  const editionBox = document.getElementById('es-edition')
  if (editionBox) {
    editionBox.hidden = current !== 'rla'
    editionBox.querySelectorAll('[data-es-edition]').forEach((btn) => {
      const on = btn.dataset.esEdition === getEsEdition()
      btn.setAttribute('aria-pressed', on ? 'true' : 'false')
      btn.setAttribute('aria-checked', on ? 'true' : 'false')
    })
  }
  paintDictPop()
  const info = await loadDictsInfo()
  const locale = uiLocale()
  document.querySelectorAll('[data-dict-meta]').forEach((el) => {
    const row = info?.[el.dataset.dictMeta]
    if (!row) return
    el.textContent = t('dict_stats', Number(row.count || 0).toLocaleString(locale), statsDate(row.inForce, locale))
  })
}

function waStudyHref(text) {
  return `https://wa.me/?text=${encodeURIComponent(text)}`
}

/** Points with the tiles of one game, as in the checker. */
function tableScore(word) {
  const { values, bag } = tileSpec(getLang(), getEsEdition())
  const codes = encodeTiles(word, getLang(), getEsEdition())
  return boardScore(codes, values, [], bagBlanks(codes, bag))
}

function studyChips(words) {
  return (words || []).map((w) => {
    const pts = tableScore(w)
    return `<button type="button" class="study-tile${pts >= 8 ? ' study-tile-hot' : ''}" data-study-word="${escapeHtml(w)}">
      <span class="study-tile-word">${escapeHtml(w)}</span>
      <span class="study-tile-pts">${pts}</span>
    </button>`
  }).join('')
}

function renderStudy() {
  const when = document.getElementById('study-when')
  const twosEl = document.getElementById('study-twos')
  const threesEl = document.getElementById('study-threes')
  const twosLabel = document.getElementById('study-twos-label')
  const threesLabel = document.getElementById('study-threes-label')
  const studyWa = document.getElementById('study-wa')
  const studyWaTwos = document.getElementById('study-wa-twos')
  if (!twosEl && !threesEl) return
  const twosAll = metaList('letters2')
  const threesAll = metaList('letters3')
  const twos = dailyStudySlice(twosAll, new Date(), STUDY_TWOS)
  const threes = dailyStudySlice(threesAll, new Date(), STUDY_THREES)
  if (when) when.textContent = t('study_today', studyDateLabel())
  if (twosLabel) twosLabel.textContent = `${t('study_twos')} · ${twos.length}`
  if (threesLabel) threesLabel.textContent = `${t('study_threes')} · ${threes.length}`
  if (twosEl) twosEl.innerHTML = studyChips(twos)
  if (threesEl) threesEl.innerHTML = studyChips(threes)
  hideStudyDef()
  if (studyWa) {
    const readyStudy = twos.length || threes.length
    studyWa.hidden = !readyStudy
    studyWa.innerHTML = `${WA_ICON}${t('study_share_short')}`
    if (readyStudy) studyWa.href = waStudyHref(`${dailyStudyText(twos, threes)}\n${location.origin}${location.pathname}`)
    else studyWa.removeAttribute('href')
  }
  if (studyWaTwos) {
    studyWaTwos.hidden = !twos.length
    studyWaTwos.innerHTML = `${WA_ICON}${t('share_study_twos')}`
    if (twos.length) studyWaTwos.href = waStudyHref(`${studyListText(twos, 2)}\n${location.origin}${location.pathname}`)
    else studyWaTwos.removeAttribute('href')
  }
}

// ---- Challenge menu (game picker + level) ----
const gameMenuEl = document.getElementById('game-menu')
const gamePlayEl = document.getElementById('game-play')
const gameStudyEl = document.getElementById('game-study')
const gameReviewEl = document.getElementById('game-review')
// Révisions (review.js) and the game's closed state; set once the game engine exists.
let reviews = null
let gameClosed = () => false
// Asks a player without a name for one; set at start-up (player.js).
let askPlayerName = () => {}

function getLevel() {
  try {
    return localStorage.getItem('verimots-level') === 'beginner' ? 'beginner' : 'confirmed'
  } catch {
    return 'confirmed'
  }
}

function paintLevel() {
  const beginner = getLevel() === 'beginner'
  document.getElementById('level-beginner')?.setAttribute('aria-pressed', beginner ? 'true' : 'false')
  document.getElementById('level-confirmed')?.setAttribute('aria-pressed', beginner ? 'false' : 'true')
}

function setLevel(next) {
  try {
    localStorage.setItem('verimots-level', next === 'beginner' ? 'beginner' : 'confirmed')
  } catch {
    /* private mode */
  }
  paintLevel()
}

function showGameView(view = 'menu') {
  if (gameMenuEl) gameMenuEl.hidden = view !== 'menu'
  if (gamePlayEl) gamePlayEl.hidden = view !== 'play'
  if (view === 'play') askPlayerName()
  if (gameStudyEl) gameStudyEl.hidden = view !== 'study'
  if (gameReviewEl) gameReviewEl.hidden = view !== 'review'
  // The review player reuses the play classes; a closed round must not fold it.
  document.body.classList.toggle('game-closed', view !== 'review' && gameClosed())
  if (view === 'menu') reviews?.paintMenu()
  const dock = document.getElementById('game-dock')
  if (dock) dock.hidden = view !== 'play'
  const actionsPanel = document.getElementById('game-actions-panel')
  if (actionsPanel) actionsPanel.hidden = true
  document.getElementById('game-options')?.setAttribute('aria-expanded', 'false')
  if (view !== 'play') {
    document.body.classList.remove('has-chart')
  }
  document.body.classList.toggle('game-split', boardSplit())
}

function hideStudyDef() {
  const box = document.getElementById('study-def')
  if (box) box.hidden = true
  document.querySelectorAll('.study-tile.is-on').forEach((el) => el.classList.remove('is-on'))
}

// Same definition pipeline as the game result: lexical filtering, "forme de"
// resolution and linkified words, instead of the old raw first line.
async function resolvedStudyDef(word) {
  const payload = await loadDefinition(word, { stable: true })
  const blob = (payload?.senses || []).flatMap((s) => s.defs).join(' ')
  const formOf = extractFormOf(blob)
  const inflection = payload?.found && (payload.senses || []).every((s) => s.defs.every(isInflectionDef))
  let root = null
  if (inflection && formOf) root = await loadDefinition(formOf, { stable: true })
  return { payload, formOf, root }
}

let studySeq = 0
let studyHome = null

async function showStudyDef(word, tile) {
  const box = document.getElementById('study-def')
  const wordEl = document.getElementById('study-def-word')
  const textEl = document.getElementById('study-def-text')
  if (!box || !wordEl || !textEl) return
  if (tile?.classList.contains('is-on')) {
    hideStudyDef()
    return
  }
  hideStudyDef()
  tile?.classList.add('is-on')
  const seq = ++studySeq
  studyHome = null
  wordEl.textContent = word
  const favBtn = document.getElementById('study-def-fav')
  if (favBtn) {
    favBtn.hidden = false
    favBtn.dataset.favWord = word
    favBtn.dataset.favPts = String(tableScore(word))
    paintFavStar(favBtn)
  }
  textEl.innerHTML = defBody(null, escapeHtml)
  box.hidden = false
  const resolved = await resolvedStudyDef(word)
  if (seq !== studySeq || !tile?.classList.contains('is-on')) return
  studyHome = { word, ...resolved }
  textEl.innerHTML = defBody(resolved.payload, escapeHtml, { formOf: resolved.formOf, root: resolved.root, word })
}

document.getElementById('study-def')?.addEventListener('click', async (e) => {
  const textEl = document.getElementById('study-def-text')
  if (!textEl) return
  if (e.target.closest('[data-def-back]')) {
    if (studyHome) {
      textEl.innerHTML = defBody(studyHome.payload, escapeHtml, { formOf: studyHome.formOf, root: studyHome.root, word: studyHome.word })
    }
    return
  }
  const btn = e.target.closest('[data-form-of]')
  if (!btn) return
  const root = btn.dataset.formOf
  if (!root) return
  const seq = ++studySeq
  textEl.innerHTML = `<p class="pending">${t('sense_of', escapeHtml(root))}</p>`
  const resolved = await resolvedStudyDef(root)
  if (seq !== studySeq) return
  textEl.innerHTML = `${backBtn(studyHome?.word || '', escapeHtml)}${defBody(resolved.payload, escapeHtml, { asRoot: true })}`
})

function openReviews() {
  openedPlayThisSession = true
  showGameView('review')
  reviews?.open()
}

async function enterGame() {
  if (linkedGame === 'revisions') {
    linkedGame = null
    openReviews()
    return
  }
  const linkedModes = {bingo: 'competitive', kids: 'kids', find: 'defi', training: 'training'}
  if (Object.hasOwn(linkedModes, linkedGame)) {
    openedPlayThisSession = true
    if (!ready) return
    const mode = linkedModes[linkedGame]
    linkedGame = null
    setGameMode(mode)
    showGameView('play')
    await game.switchMode(mode, {force: true})
    syncChrome()
    showPanel(nav)
    return
  }
  const fromUrl = challengeFromUrl()
  if (parseRack(fromUrl.rack).length >= 2) {
    openedPlayThisSession = true
    if (linkedDraw) {
      setGameMode('defi')
      syncChrome()
    }
    linkedDraw = false
    showGameView('play')
    if (ready) game.open(fromUrl)
    return
  }
  if (gameStudyEl && !gameStudyEl.hidden) return
  if (gameReviewEl && !gameReviewEl.hidden) return
  if (!openedPlayThisSession) {
    // First visit lands on the game menu: pick a game before being dealt into Bingo.
    openedPlayThisSession = true
    showGameView('menu')
    return
  }
  if (gamePlayEl?.hidden) return
  if (ready && isCompetitive()) {
    await game.switchMode('competitive')
    syncChrome()
    showPanel(nav)
  }
}

gameMenuEl?.addEventListener('click', async (e) => {
  const picked = e.target.closest('[data-game]')
  if (!picked) return
  const choice = picked.dataset.game
  if (choice === 'review') {
    openReviews()
    return
  }
  if (choice === 'study') {
    renderStudy()
    showGameView('study')
    return
  }
  const level = getLevel()
  let mode = choice
  if (choice === 'find') mode = level === 'beginner' ? 'kids' : 'defi'
  setGameMode(mode)
  showGameView('play')
  await game.switchMode(mode)
  syncChrome()
  showPanel(nav)
})

document.getElementById('level-beginner')?.addEventListener('click', () => setLevel('beginner'))
document.getElementById('level-confirmed')?.addEventListener('click', () => setLevel('confirmed'))
document.getElementById('game-hub-back')?.addEventListener('click', () => setNav('check'))
document.getElementById('game-menu-back')?.addEventListener('click', () => showGameView('menu'))
document.getElementById('study-back')?.addEventListener('click', () => showGameView('menu'))
// Petits Mots → "Mode défi": the Combinaisons game restricted to 2–3 letter words.
document.getElementById('study-challenge')?.addEventListener('click', async () => {
  setGameMode('training')
  showGameView('play')
  await game.setTrainingPreset('small', { silent: true })
  await game.switchMode('training', { force: true })
  syncChrome()
  showPanel(nav)
})

let dictsInfo = null

async function loadDictsInfo() {
  if (dictsInfo) return dictsInfo
  try {
    dictsInfo = await (await fetch('data/dicts.json', { cache: 'no-cache' })).json()
  } catch {
    dictsInfo = {}
  }
  return dictsInfo
}

function statsDate(iso, locale) {
  if (!iso) return ''
  const [y, m, d] = String(iso).split('-').map(Number)
  if (!y || !m || !d) return String(iso)
  return new Date(Date.UTC(y, m - 1, d)).toLocaleDateString(locale, {
    day: 'numeric',
    month: 'long',
    year: 'numeric',
    timeZone: 'UTC',
  })
}

function metaList(kind) {
  const block = getLang() === 'es' ? meta?.editions?.[getEsEdition()] : null
  return (block || meta || {})[kind] || []
}

function renderLists() {
  document.querySelectorAll('.list-switch [data-list]').forEach((b) => {
    b.setAttribute('aria-pressed', b.dataset.list === listKind ? 'true' : 'false')
  })
  if (listKind === 'values') {
    const spec = tileSpec(getLang(), getEsEdition())
    listsOut.innerHTML = `<div class="values">${spec.order.map((ch) => {
      const glyph = tileGlyph(ch)
      return `
      <div class="val">
        <span class="tile${glyph.length > 1 ? ' tile-digraph' : ''}">${glyph}<small>${spec.values[ch]}</small></span>
        ×${spec.bag[ch]}
      </div>`
    }).join('')}
      <div class="val">
        <span class="tile blank">?<small>0</small></span>
        ×2
      </div>
    </div>
    <p class="empty">${t('values_note')}</p>`
    return
  }
  const list = listKind === '2' ? metaList('letters2') : metaList('letters3')
  const cls = listKind === '2' ? 'grid2' : 'grid3'
  const share = list.length
    ? `<div class="list-share"><a class="wa-share" href="${escapeHtml(waStudyHref(studyListText(list, Number(listKind))))}" target="_blank" rel="noopener noreferrer">${WA_ICON}${t('study_share_list')}</a></div>`
    : ''
  listsOut.innerHTML = `<p class="result-sum">${t('list_count', list.length, listKind)}</p>
    ${share}
    <div class="${cls}">${list.map((w) => `<button type="button" class="chip" data-word="${w}">${w}</button>`).join('')}</div>`
}

function renderRackEmpty() {
  rackHelp.hidden = false
  rackOut.innerHTML = ''
}

async function run() {
  const requestView = nav
  const requestQuery = q.value
  try { await runQuery() }
  catch {
    if (nav !== requestView || normalize(q.value, { rack: nav === 'rack' }) !== normalize(requestQuery, { rack: nav === 'rack' })) return
    setLive(t('lex_fail'))
    const target = nav === 'rack' ? rackOut : nav === 'lists' ? listsFind : verdict
    target.hidden = false
    target.innerHTML = `<p role="alert" class="empty">${escapeHtml(t('lex_fail'))}</p>`
  }
}

async function runQuery() {
  clearTimeout(checkActivityTimer)
  const play = nav === 'check' ? splitPlay(q.value) : null
  const typed = normalize(q.value, { rack: nav === 'rack' })
  const raw = nav === 'rack' ? capBlanks(typed) : play ? checkedText() : typed
  q.value = play ? play.text : raw + halfTile(q.value)
  // The previous answer is no longer on screen: it must not be read out.
  announce()
  clearBtn.hidden = raw.length === 0
  renderRackPreview()
  if (addJoker) addJoker.disabled = blankCount(raw) >= 2 || tlen(raw) >= 16
  if (qJoker) qJoker.disabled = blankCount(raw) >= 2 || tlen(raw) >= 16
  if (qGem) qGem.disabled = tlen(raw) >= 16
  paintBoardField(raw)
  writeUrl()

  if (nav === 'info' || nav === 'game') return

  if (nav === 'check') {
    findOut.hidden = true
    if (/[?.*]/.test(raw)) {
      lastCountedCheck = ''
      await runPattern(raw)
      return
    }
    if (!raw) {
      lastCountedCheck = ''
      renderCheck('', null)
      return
    }
    if (play.words.length > 1) {
      lastCountedCheck = ''
      await runSeveral(play.words, raw)
      return
    }
    if (!ready) {
      renderCheck(raw, { ok: false })
      return
    }
    const result = await ask('check', { word: raw })
    if (staleResult(result)) return
    if (checkedText() !== raw || nav !== 'check') return
    renderCheck(raw, result)
    if (tlen(raw) > 15) renderRelated('', null)
    else void showRelated(raw)
    if (!result.ok) lastCountedCheck = ''
    if (result.ok) {
      const checkLang = getLang()
      const checkDict = getDict()
      const checkTiles = tileSet()
      const checkKey = `${checkLang}:${checkTiles}:${raw}`
      checkActivityTimer = setTimeout(() => {
        if (nav !== 'check' || checkedText() !== raw || tileSet() !== checkTiles || checkKey === lastCountedCheck) return
        lastCountedCheck = checkKey
        recordWords([{word: result.word || raw, pts: result.score || 0, src: 'dico'}])
        void recordActivity({id: activityId(), category: 'checks', lang: checkLang, dict: checkDict, word: result.word || raw})
      }, 900)
      const definition = await loadDefinition(raw)
      if (definition && !staleResult(result) && checkedText() === raw && nav === 'check') {
        renderCheck(raw, { ...result, definition })
      }
    }
    return
  }

  if (nav === 'lists') {
    const mode = findMode
    const filters = mode === 'multi' ? multiFilters() : null
    // Nothing asked for yet: the short words everyone learns first.
    const short = !filters && !raw
    listsShort.hidden = !short
    listsFind.hidden = short
    if (short) {
      listsFind.innerHTML = ''
      renderLists()
      comeBack(listsOut)
      return
    }
    if (filters && !hasMultiFilter(filters)) {
      listsFind.innerHTML = `<p class="empty">${escapeHtml(t('hint_multi'))}</p>`
      return
    }
    if (!ready) {
      listsFind.innerHTML = `<p class="pending">${escapeHtml(t('loading_lex'))}</p>`
      return
    }
    const result = await ask('find', { mode, q: raw, filters })
    if (staleResult(result) || normalize(q.value) !== raw || nav !== 'lists' || findMode !== mode) return
    if (filters && JSON.stringify(filters) !== JSON.stringify(multiFilters())) return
    const summary = filters
      ? [filters.start, filters.has, filters.end, filters.length || ''].filter(Boolean).join(' · ')
      : raw
    renderFind(result, summary, rackBack?.open)
    comeBack(listsFind)
    return
  }

  if (nav === 'rack') {
    const board = boardLetters()
    const onBoard = tlen(board)
    // The lengths these letters can reach; the next ones, up to a full rack, wait greyed.
    const reach = onBoard ? lengthsAround(tlen(raw), onBoard) : { min: 2, max: Math.min(15, tlen(raw)) }
    const shown = { min: reach.min, max: onBoard ? lengthsAround(7, onBoard).max : Math.max(7, reach.max) }
    if (raw && rackLen !== 'all' && (Number(rackLen) > reach.max || Number(rackLen) < reach.min)) {
      rackLen = 'all'
      writeUrl()
    }
    document.querySelector('.len-chips').classList.toggle('is-around', onBoard > 0)
    document.querySelectorAll('.len-chips [data-len]').forEach((b) => {
      const len = Number(b.dataset.len)
      b.hidden = len < shown.min || len > shown.max
      b.disabled = !!raw && len > reach.max
      b.setAttribute('aria-pressed', b.dataset.len === rackLen ? 'true' : 'false')
    })
    if (tlen(raw) < (onBoard ? 1 : 2)) {
      renderRackEmpty()
      if (onBoard) {
        rackHelp.hidden = true
        rackOut.innerHTML = `<p class="empty">${escapeHtml(t('rack_need'))}</p>`
      }
      return
    }
    rackHelp.hidden = true
    if (!ready) {
      rackOut.innerHTML = `<p class="pending">${escapeHtml(t('loading_lex'))}</p>`
      return
    }
    const max = rackLen === 'all' ? reach.max : Number(rackLen)
    const min = rackLen === 'all' ? reach.min : Number(rackLen)
    const result = await ask('anagram', { rack: raw, board, min, max, table: true })
    if (staleResult(result)) return
    if (normalize(q.value, { rack: true }) !== raw || boardLetters() !== board || nav !== 'rack') return
    const n = (result.groups || []).reduce((c, g) => c + g.words.length, 0)
    const none = board ? t('rack_board_none', board) : t('rack_none')
    const some = board ? t('rack_board_summary', n, board) : t('rack_summary', n)
    renderGroups(rackOut, result.groups, escapeHtml(none), escapeHtml(some), rackBack?.open)
    if (lettersFrom) rackOut.insertAdjacentHTML('afterbegin', backBtn(lettersFrom, escapeHtml).replace('data-def-back=', `aria-label="${escapeHtml(t('rack_back', lettersFrom))}" data-letters-back=`))
    announce(n ? some : none)
    comeBack(rackOut)
  }
}

/** Back from a word: the same place in the results, on the word that was opened. */
function comeBack(target) {
  const back = rackBack
  rackBack = null
  if (!back) return
  window.scrollTo(0, back.y)
  target.querySelector(`[data-word="${CSS.escape(back.word)}"]`)?.focus({ preventScroll: true })
}

// The follow-up to a verdict, unless the field has moved on meanwhile.
async function showRelated(raw) {
  const current = () => nav === 'check' && checkedText() === raw
  let related = null
  try { related = await ask('related', { word: raw }) } catch { /* The verdict stands on its own. */ }
  if (current() && !(related && staleResult(related))) renderRelated(raw, related)
}

const YES = '<svg viewBox="0 0 24 24" aria-hidden="true"><path fill="none" stroke="currentColor" stroke-width="2.6" stroke-linecap="round" stroke-linejoin="round" d="m5 12.5 4.5 4.5L19 7.5"/></svg>'
const OPEN = '<svg class="play-open" viewBox="0 0 24 24" aria-hidden="true"><path fill="none" stroke="currentColor" stroke-width="2.2" stroke-linecap="round" stroke-linejoin="round" d="m9 5.5 6.5 6.5L9 18.5"/></svg>'
const NO = '<svg viewBox="0 0 24 24" aria-hidden="true"><path fill="none" stroke="currentColor" stroke-width="2.6" stroke-linecap="round" d="m6.5 6.5 11 11m0-11-11 11"/></svg>'

// Every word one play makes: a single verdict, then each word, a tap away from its page.
async function runSeveral(words, raw) {
  renderRelated('', null)
  wordScore.end()
  if (dailyEl) dailyEl.hidden = true
  verdict.hidden = false
  delete verdict.dataset.shown
  lastShare = null
  if (!ready) {
    verdict.className = 'verdict idle'
    verdict.innerHTML = `<p class="pending">${escapeHtml(t('loading_lex'))}</p>`
    return
  }
  const results = await Promise.all(words.map((word) => ask('check', { word })))
  if (results.some((result) => staleResult(result)) || checkedText() !== raw || nav !== 'check') return
  const fine = results.map((result) => Boolean(result.ok && !result.unplayable))
  const refused = words.filter((_, i) => !fine[i])
  const status = refused.length ? t('several_no', refused.length, dictLabel()) : t('several_ok', dictLabel())
  announce(refused.length ? `${status}: ${refused.join(', ')}` : status)
  verdict.className = `verdict ${refused.length ? 'no' : 'ok'}`
  verdict.innerHTML = `
    <div class="verdict-head"><div class="status">${escapeHtml(status)}</div></div>
    <div class="play-words">${words.map((word, i) => `
      <button type="button" class="play-word ${fine[i] ? 'is-ok' : 'is-no'}" data-word="${escapeHtml(word)}">${fine[i] ? YES : NO}<b>${escapeHtml(word)}</b>
        <span>${escapeHtml(fine[i] ? t('calc_sum', results[i].score, results[i].score) : t(results[i].ok ? 'listed_unplayable' : 'not_in_list', dictLabel()))}</span>${OPEN}</button>`).join('')}
    </div>`
  comeBack(verdict)
}

// "JUKEBO?": each ? is one letter at that place. In any order is the rack's job.
async function runPattern(raw) {
  verdict.hidden = true
  if (dailyEl) dailyEl.hidden = true
  renderRelated('', null)
  findOut.hidden = false
  if (!ready) {
    findOut.innerHTML = `<p class="pending">${escapeHtml(t('loading_lex'))}</p>`
    return
  }
  const letters = tlen(raw) >= 2 && blankCount(raw) <= 2
  if (tlen(raw) < 2 || blankCount(raw) === tlen(raw)) {
    findOut.innerHTML = `<p class="empty">${escapeHtml(t('pattern_hint'))}</p>`
    return
  }
  const result = await ask('find', { mode: 'pattern', q: raw })
  if (staleResult(result) || normalize(q.value) !== raw || nav !== 'check') return
  const n = result.total
  announce(n ? t('pattern_sum', n) : t('pattern_none'))
  if (n) renderGroups(findOut, [{ len: tlen(raw), words: result.words, total: n }], '', escapeHtml(t('pattern_sum', n)), rackBack?.open)
  else findOut.innerHTML = `<p class="empty">${escapeHtml(t('pattern_none'))}</p>`
  if (letters) findOut.insertAdjacentHTML('beforeend', lettersButton(raw))
  comeBack(findOut)
}

function schedule() {
  clearTimeout(debounce)
  debounce = setTimeout(run, nav === 'check' ? 40 : 140)
}

async function showCompoundDef(lemma) {
  const current = checkedText()
  setHistOpen(false)
  setNav('check')
  const definition = await loadDefinition(lemma, { stable: true })
  // Back to the definition this one was opened from, whatever the card shows above it.
  const home = current && backBtn(current, escapeHtml).replace('data-def-back=', `aria-label="${escapeHtml(t('rack_back', current))}" data-def-home=`)
  if (current && ready) {
    const result = await ask('check', { word: current })
    if (staleResult(result)) return
    if (checkedText() !== current || nav !== 'check') return
    if (result.ok) {
      renderCheck(current, { ...result, definition })
      document.getElementById('defs')?.insertAdjacentHTML('afterbegin', home)
      return
    }
  }
  verdict.hidden = false
  verdict.className = 'verdict ok'
  delete verdict.dataset.shown
  wordScore.end()
  const back = current ? home : wordStack.length ? backBtn(wordStack.at(-1), escapeHtml) : ''
  verdict.innerHTML = `
    ${back}
    <div class="status">${t('def_heading')}</div>
    <p class="word">${escapeHtml(lemma)}</p>
    ${defsHtml(definition)}`
}

function openWord(word, opts = {}) {
  const original = String(word || '').trim()
  if (opts.fromDef && isCompoundLemma(original)) {
    showCompoundDef(original)
    return
  }
  const next = normalize(original)
  const current = checkedText()
  // Results come from the rack, a list, a word with letters left open, or the words of a play.
  const source = nav === 'rack' ? rackOut : nav === 'lists' ? listsFind : opts.fromDef ? null : /[?.*]/.test(current) ? findOut : current.includes(' ') ? verdict : null
  const board = nav === 'rack' ? boardLetters() : ''
  if (source) {
    const open = Object.fromEntries([...source.querySelectorAll('.words[data-len]')].map((box) => [box.dataset.len, box.children.length]))
    const entry = nav === 'rack' && (shownGroups.get(rackOut) || []).flatMap((group) => group.words).find((play) => play.word === original)
    // Combined filters have fields of their own: the hidden one says nothing about them.
    const letters = nav === 'check' ? current : nav === 'lists' && findMode === 'multi' ? '' : normalize(q.value, { rack: nav === 'rack' })
    rackReturn = { nav, letters, board, len: rackLen, y: window.scrollY, open, word: next, from: lettersFrom }
    startAfresh()
    if (entry) openedPlay = { word: original, tiles: tileSet(), play: playOf(encodeTiles(original, getLang(), getEsEdition()), entry, encodeTiles(rackReturn.letters, getLang(), getEsEdition()), encodeTiles(board, getLang(), getEsEdition()), letterValues(), tileSpec(getLang(), getEsEdition()).bag) }
  }
  else if (!opts.fromDef) rackReturn = null
  if (opts.fromDef && current && current !== next) wordStack.push(current)
  else if (!opts.fromDef && !source) startAfresh()
  q.value = next
  setHistOpen(false)
  setNav('check')
}

/** Back from a word to the rack or the list it came from, at the same place. */
function backToRack() {
  rackBack = rackReturn
  rackReturn = null
  wordStack = []
  openedPlay = null
  q.value = rackBack.letters
  if (rackBack.nav === 'rack') setBoardLetters(rackBack.board)
  rackLen = rackBack.len
  lettersFrom = rackBack.from
  setNav(rackBack.nav)
}

/** Another lookup: no way back, and nothing left unfolded. */
function startAfresh() {
  wordStack = []
  openedPlay = null
  lettersFrom = ''
  relatedOpened.clear()
}

function popWord() {
  const prev = wordStack.pop()
  if (!prev) return
  q.value = prev
  setNav('check')
}

function applyUrl() {
  readUrl()
  syncChrome()
  showPanel(nav)
  if (nav === 'info') renderStudy()
  if (nav === 'game') enterGame()
  mountBoardPage(nav === 'board')
  if (nav === 'check' || nav === 'rack' || nav === 'lists') run()
}

const feedbackSheet = document.getElementById('feedback-sheet')
const feedbackForm = document.getElementById('feedback-form')
const feedbackMsg = document.getElementById('feedback-msg')
const feedbackEmail = document.getElementById('feedback-email')
const feedbackHp = document.getElementById('feedback-hp')
const feedbackStatus = document.getElementById('feedback-status')
const feedbackSend = document.getElementById('feedback-send')
const feedbackFab = document.getElementById('fab-feedback')

function setFeedbackOpen(on) {
  if (!feedbackSheet) return
  feedbackSheet.hidden = !on
  feedbackFab?.setAttribute('aria-expanded', on ? 'true' : 'false')
  if (on) {
    if (feedbackStatus) {
      feedbackStatus.hidden = true
      feedbackStatus.textContent = ''
    }
    feedbackMsg?.focus()
  }
}

feedbackFab?.addEventListener('click', () => setFeedbackOpen(feedbackSheet?.hidden))
document.getElementById('info-feedback')?.addEventListener('click', () => setFeedbackOpen(true))
document.getElementById('feedback-close')?.addEventListener('click', () => setFeedbackOpen(false))
feedbackSheet?.addEventListener('click', (e) => {
  if (e.target === feedbackSheet) setFeedbackOpen(false)
})
feedbackForm?.addEventListener('submit', async (e) => {
  e.preventDefault()
  const message = String(feedbackMsg?.value || '').trim()
  if (message.length < 4) {
    if (feedbackStatus) {
      feedbackStatus.hidden = false
      feedbackStatus.className = 'feedback-status bad'
      feedbackStatus.textContent = t('feedback_need')
    }
    feedbackMsg?.focus()
    return
  }
  if (feedbackSend) {
    feedbackSend.disabled = true
    feedbackSend.textContent = t('feedback_sending')
  }
  if (feedbackStatus) feedbackStatus.hidden = true
  try {
    const user = getCurrentUser()
    const res = await fetch('/api/game/feedback', {
      method: 'POST',
      credentials: 'include',
      headers: { 'Content-Type': 'application/json' },
      body: JSON.stringify({
        message,
        email: String(feedbackEmail?.value || '').trim(),
        name: user?.name || '',
        lang: getLang(),
        source: inApp ? 'android-web' : 'web',
        website: String(feedbackHp?.value || ''),
      }),
    })
    const data = await res.json().catch(() => ({}))
    if (!res.ok || !data?.ok) throw new Error(data?.error || 'fail')
    if (feedbackStatus) {
      feedbackStatus.hidden = false
      feedbackStatus.className = 'feedback-status ok'
      feedbackStatus.textContent = t('feedback_ok')
    }
    if (feedbackMsg) feedbackMsg.value = ''
    setTimeout(() => setFeedbackOpen(false), 900)
  } catch {
    if (feedbackStatus) {
      feedbackStatus.hidden = false
      feedbackStatus.className = 'feedback-status bad'
      feedbackStatus.textContent = t('feedback_err')
    }
  } finally {
    if (feedbackSend) {
      feedbackSend.disabled = false
      feedbackSend.textContent = t('feedback_send')
    }
  }
})

histBtn?.addEventListener('click', () => setHistOpen(histSheet.hidden))

const trainingHelp = document.getElementById('training-help')
const TRAINING_RULE_KEYS = ['training_rules_all', 'training_rules_seven', 'training_rules_eight', 'training_rules_plus_one', 'training_rules_joker', 'training_rules_hard', 'training_rules_small']
function openTrainingHelp() {
  const body = document.getElementById('training-help-body')
  const title = document.getElementById('training-help-title')
  if (!trainingHelp || !body) return
  if (title) title.textContent = t('training_rules_title')
  body.innerHTML = `<p>${escapeHtml(t('training_rules_goal'))}</p>
    <ul>${TRAINING_RULE_KEYS.map((k) => `<li>${escapeHtml(t(k))}</li>`).join('')}</ul>
    <p>${escapeHtml(t('training_rules_help'))}</p>
    <p>${escapeHtml(t('training_rules_reveal'))}</p>
    <p class="fine">${escapeHtml(t('training_rules_unranked'))}</p>`
  trainingHelp.hidden = false
}
document.getElementById('training-info')?.addEventListener('click', openTrainingHelp)
document.getElementById('training-help-close')?.addEventListener('click', () => {
  if (trainingHelp) trainingHelp.hidden = true
})
trainingHelp?.addEventListener('click', (e) => {
  if (e.target === trainingHelp) trainingHelp.hidden = true
})
histClose?.addEventListener('click', () => setHistOpen(false))
document.getElementById('about-hist')?.addEventListener('click', () => setHistOpen(true))
document.getElementById('about-favs')?.addEventListener('click', () => setFavOpen(true))
document.getElementById('fav-close')?.addEventListener('click', () => setFavOpen(false))
favSheet?.addEventListener('click', (e) => {
  if (e.target === favSheet) setFavOpen(false)
})
favOut?.addEventListener('click', (e) => {
  if (e.target.closest('[data-fav-word]')) return
  if (e.target.closest('[data-word]')) setFavOpen(false)
})
document.getElementById('hist-clear')?.addEventListener('click', async () => {
  if (clearingHistory) return
  if (!loadHistory().length) return
  if (!window.confirm(t('hist_clear_confirm'))) return
  const button = document.getElementById('hist-clear')
  const error = document.getElementById('hist-error')
  const owner = getCurrentUser()?.sub
  clearingHistory = true
  historyRevision++
  button.disabled = true
  if (error) error.hidden = true
  try {
    if (owner) {
      const { clearCloudHistory } = await import('./competitive.js?v=167')
      if (getCurrentUser()?.sub !== owner) return
      const result = await clearCloudHistory({ owner })
      if (!result?.ok || getCurrentUser()?.sub !== owner) throw new Error('clear_failed')
    }
    clearHistory()
    paintHistBtn()
    renderHistory()
  } catch {
    if (error) { error.textContent = t('hist_clear_failed'); error.hidden = false }
  } finally {
    clearingHistory = false
    button.disabled = false
  }
})
histSheet?.addEventListener('click', (e) => {
  if (e.target === histSheet) setHistOpen(false)
})
histOut?.addEventListener('click', (e) => {
  const row = e.target.closest('[data-word]')
  if (!row) return
  openWord(row.dataset.word)
})
document.addEventListener('keydown', (e) => {
  if (e.key === 'Escape' && dictPopOpen()) {
    setDictOpen(false)
    dictButton?.focus()
    return
  }
  if (e.key === 'Escape' && histSheet && !histSheet.hidden) setHistOpen(false)
  if (e.key === 'Escape' && favSheet && !favSheet.hidden) setFavOpen(false)
})
document.addEventListener('click', (e) => {
  if (!dictPopOpen()) return
  if (e.target.closest('#dict-pop')) return
  setDictOpen(false)
})

document.getElementById('brand-home')?.addEventListener('click', (e) => {
  if (e.metaKey || e.ctrlKey || e.shiftKey || e.altKey || e.button) return
  if (!inApp) return
  e.preventDefault()
  if (histSheet && !histSheet.hidden) setHistOpen(false)
  q.value = ''
  setNav('game')
})
document.getElementById('settings-dicts')?.addEventListener('click', (e) => {
  const btn = e.target.closest('[data-dict]')
  if (!btn) return
  const next = btn.dataset.dict
  if (dictSpec(next).id === next) switchDict(next)
})
document.getElementById('es-edition')?.addEventListener('click', (e) => {
  const btn = e.target.closest('[data-es-edition]')
  if (!btn) return
  switchEsEdition(btn.dataset.esEdition)
})
dictPop?.addEventListener('click', (e) => {
  const btn = e.target.closest('[data-dict]')
  if (!btn) return
  const next = btn.dataset.dict
  setDictOpen(false)
  dictButton?.focus()
  if (dictSpec(next).id !== next) return
  const edition = btn.dataset.esEdition
  if (edition && next === getDict()) {
    switchEsEdition(edition)
    return
  }
  if (edition) setEsEdition(edition)
  switchDict(next)
})

document.querySelectorAll('#mode-switch [data-nav]').forEach((btn) => {
  btn.addEventListener('click', () => {
    startAfresh()
    rackReturn = null
    setNav(btn.dataset.nav)
  })
})

document.querySelectorAll('#tabs [data-tab]').forEach((btn) => {
  btn.addEventListener('click', () => {
    const name = btn.dataset.tab
    if (name === 'game' && nav === 'game') {
      showGameView('menu')
      return
    }
    setNav(name)
  })
})

document.querySelectorAll('.find-tools [data-find]').forEach((btn) => {
  btn.addEventListener('click', () => {
    findMode = btn.dataset.find
    syncChrome()
    run()
    // Nothing typed yet: the next thing to do is to write.
    if (findMode === 'multi') multiStart?.focus()
    else if (!q.value) q.focus()
  })
})

multiTools?.querySelectorAll('input, select').forEach((field) => {
  field.addEventListener('input', schedule)
  field.addEventListener('change', run)
})
document.getElementById('find-apply')?.addEventListener('click', run)

document.querySelectorAll('.list-switch [data-list]').forEach((btn) => {
  btn.addEventListener('click', () => {
    listKind = btn.dataset.list
    renderLists()
    writeUrl()
  })
})

document.querySelectorAll('.len-chips [data-len]').forEach((btn) => {
  btn.addEventListener('click', () => {
    rackLen = btn.dataset.len
    document.querySelectorAll('.len-chips [data-len]').forEach((b) => {
      b.setAttribute('aria-pressed', b === btn ? 'true' : 'false')
    })
    run()
  })
})

function onAddJoker(e) {
  e.preventDefault()
  addBlankToRack()
}
qJoker?.addEventListener('click', onAddJoker)
qGem?.addEventListener('click', (e) => {
  e.preventDefault()
  addGeminateTile()
})

document.body.addEventListener('click', (e) => {
  // One handler for every star — game result, check card, study popup, lists.
  const fav = e.target.closest('[data-fav-word]')
  if (fav) {
    toggleFavorite(fav.dataset.favWord, Number(fav.dataset.favPts) || 0)
    paintFavStar(fav)
    return
  }
  if (e.target.closest('[data-letters-back]')) {
    q.value = lettersFrom
    lettersFrom = ''
    setNav('check')
    return
  }
  if (e.target.closest('[data-rack-back]') && nav === 'check' && rackReturn) {
    backToRack()
    return
  }
  const home = e.target.closest('[data-def-home]')
  if (home && nav === 'check') {
    const word = home.dataset.defHome
    if (!verdict.dataset.shown) run()
    else void loadDefinition(word).then((definition) => {
      const defs = document.getElementById('defs')
      if (!defs || nav !== 'check' || checkedText() !== word) return
      defs.outerHTML = defsHtml(definition)
      verdict.querySelector('[data-form-of]')?.focus({ preventScroll: true })
    })
    return
  }
  const back = e.target.closest('[data-def-back]')
  if (back && nav === 'check') {
    popWord()
    return
  }
  const formOf = e.target.closest('[data-form-of]')
  if (formOf && nav === 'check') {
    openWord(formOf.dataset.formOf, { fromDef: true })
    return
  }
  const tile = e.target.closest('[data-rack-i]')
  if (tile && nav === 'rack') {
    const i = Number(tile.dataset.rackI)
    const raw = normalize(q.value, { rack: true })
    const codes = [...encodeTiles(raw, getLang(), getEsEdition())]
    codes.splice(i, 1)
    q.value = decodeRack(codes.join(''), getLang(), getEsEdition())
    run()
    q.focus()
    return
  }
  const letters = e.target.closest('[data-letters]')
  if (letters) {
    wordStack = []
    lettersFrom = nav === 'check' ? normalize(q.value) : ''
    q.value = letters.dataset.letters
    setBoardLetters('')
    rackLen = 'all'
    setNav('rack')
    window.scrollTo(0, 0)
    return
  }
  const ex = e.target.closest('[data-example]')
  if (ex) {
    q.value = ex.dataset.example
    setBoardLetters('')
    setNav('rack')
    return
  }
  const study = e.target.closest('[data-study-word]')
  if (study) {
    showStudyDef(study.dataset.studyWord, study)
    return
  }
  const chip = e.target.closest('[data-word]')
  if (!chip || chip.closest('#panel-game') || chip.hasAttribute('data-def-tab')) return
  // A suggestion under the verdict keeps a way back to the word it came from.
  openWord(chip.dataset.word, { fromDef: !!chip.closest('#related') })
})

document.getElementById('dict-line')?.addEventListener('click', (e) => {
  e.stopPropagation()
  setDictOpen(!dictPopOpen(), e.currentTarget)
})
clearBtn.addEventListener('click', () => {
  startAfresh()
  q.value = ''
  lastCountedCheck = ''
  q.focus()
  run()
})
q.addEventListener('input', () => {
  startAfresh()
  rackReturn = null
  schedule()
})
q.addEventListener('keydown', (e) => {
  if (e.key === 'Enter') {
    e.preventDefault()
    run()
    putKeyboardAway(q)
  }
})
// The answer is under the keyboard on a phone: a word sent puts it away.
function putKeyboardAway(field) {
  if (matchMedia('(pointer: coarse)').matches) field.blur()
}
// Back to the field after a verdict: the word is selected, ready to be replaced.
// A second tap puts the cursor where it lands.
let entering = false
q.addEventListener('pointerdown', () => { entering = document.activeElement !== q })
q.addEventListener('click', () => {
  if (entering && nav === 'check' && !/[?.*]/.test(q.value) && q.selectionStart === q.selectionEnd) q.setSelectionRange(0, q.value.length)
  entering = false
})
// "CHA?": a letter the player does not know, where the cursor is.
qUnknown?.addEventListener('pointerdown', (e) => e.preventDefault())
qUnknown?.addEventListener('click', () => {
  const at = document.activeElement === q ? [q.selectionStart, q.selectionEnd] : [q.value.length, q.value.length]
  q.focus()
  q.setRangeText('?', at[0], at[1], 'end')
  const caret = q.selectionStart
  startAfresh()
  rackReturn = null
  run()
  q.setSelectionRange(caret, caret)
})
boardQ?.addEventListener('input', () => {
  startAfresh()
  rackReturn = null
  schedule()
})
boardQ?.addEventListener('keydown', (e) => {
  if (e.key !== 'Enter') return
  e.preventDefault()
  run()
  putKeyboardAway(boardQ)
})
boardClear?.addEventListener('click', () => {
  setBoardLetters('')
  boardQ.focus()
  run()
})
window.addEventListener('popstate', () => {
  if (writingUrl) return
  applyUrl()
})

const game = initGame({
  ask,
  tilesHtml,
  escapeHtml,
  normalize,
  ready: () => ready,
  define: loadDefinition,
  isCompetitive,
  isKids,
  isTraining,
  onDeal(tiles, cat) {
    gameRack = tiles
    gameCat = cat
    writeUrl()
  },
  onPlayed({ word, pts }) {
    recordWords([{ word, pts, src: 'defi' }])
  },
  onMissed: (miss) => reviews?.record(miss),
})

gameClosed = () => game.isClosed()
reviews = initReviews({
  ask,
  normalize,
  escapeHtml,
  tilesHtml,
  define: loadDefinition,
  onLeave: () => showGameView('menu'),
})
// "Ajouté à tes révisions" under a missed round opens the list.
document.getElementById('game-result')?.addEventListener('click', (e) => {
  if (e.target.closest('[data-open-review]')) openReviews()
})

function metaFile(id = getDict()) {
  if (id === 'csw' || id === 'yawl') return 'data/meta-en.json'
  if (id === 'wow24') return 'data/meta-en-wow24.json'
  if (id === 'rla') return 'data/meta-es.json'
  if (id === 'disc') return 'data/meta-ca.json'
  return 'data/meta.json'
}

async function loadMeta() {
  meta = await (await fetch(metaFile())).json()
  setLive(liveCount(meta.count))
  paintAboutCount(meta.count)
  renderStudy()
}

async function reloadLexicon() {
  ready = false
  setLive(t('loading'))
  const wantedLang = getLang()
  const wantedDict = getDict()
  const result = await ask('load', { lang: wantedLang, dict: wantedDict })
  if (getLang() !== wantedLang || getDict() !== wantedDict) return
  ready = true
  setLive(liveCount(result.count))
  paintAboutCount(result.count)
  reviews?.refresh()
  if (nav === 'check' || nav === 'rack' || nav === 'lists') run()
  else if (nav === 'info') renderStudy()
  else if (nav === 'game') {
    if (linkedGame) await enterGame()
    else await game?.refresh?.()
  }
  else if (nav === 'board') await game?.showBoard?.()
}

async function switchDict(id) {
  if (id === getDict()) return
  setDict(id)
  syncChrome()
  try {
    await loadMeta()
  } catch {
    /* keep previous meta */
  }
  try {
    await reloadLexicon()
  } catch (err) {
    setLive(t('lex_fail'))
    paintAboutCount(t('lex_fail'))
    console.error(err)
  }
}

async function switchEsEdition(next) {
  if (getLang() !== 'es' || next === getEsEdition()) return
  setEsEdition(next)
  paintDicts()
  renderStudy()
  try {
    await reloadLexicon()
  } catch (err) {
    setLive(t('lex_fail'))
    console.error(err)
  }
}

async function switchLang(next) {
  if (next === getLang()) return
  setLang(next)
  syncChrome()
  try {
    await loadMeta()
  } catch {
    /* keep previous meta */
  }
  try {
    await reloadLexicon()
  } catch (err) {
    setLive(t('lex_fail'))
    paintAboutCount(t('lex_fail'))
    console.error(err)
  }
}

function initAlphaBtnOption() {
  const opt = document.getElementById('opt-alpha-btn')
  if (!opt) return
  opt.checked = readRackAlpha()
  opt.addEventListener('change', () => {
    setRackAlpha(opt.checked)
  })
  document.addEventListener('verimots-rack-alpha', (e) => {
    opt.checked = typeof e?.detail?.alpha === 'boolean' ? e.detail.alpha : readRackAlpha()
  })
}

async function boot() {
  initLang()
  polishIcons()
  initAlphaBtnOption()
  for (const code of LANGS) {
    document.getElementById(`lang-${code}`)?.addEventListener('click', () => switchLang(code))
  }
  brandSub?.addEventListener('click', (e) => {
    e.stopPropagation()
    setDictOpen(!dictPopOpen(), brandSub)
  })
  readUrl()
  syncChrome()
  paintApkLink()
  paintHistBtn()
  showPanel(nav)
  if (nav === 'game') enterGame()
  // A player is a name or a Google account. A game with a weekly ranking asks
  // for it once the server has said this device has neither; the solo games,
  // words, racks, lists and boards never do, and offline everything stays open.
  // No name: back to the choice of games.
  if (!inApp) {
    askPlayerName = watchPlayerName({
      lang: getLang,
      wanted: () => nav === 'game' && !!gamePlayEl && !gamePlayEl.hidden && (isCompetitive() || isKids()),
      onDismiss: () => { if (nav === 'game') showGameView('menu') },
    })
  }
  void refreshAccount()
  // A word in the link, a slow network: say that the list is on its way.
  if (q.value && (nav === 'check' || nav === 'rack' || nav === 'lists')) run()
  try {
    await loadMeta()
    renderLists()
    renderStudy()
  } catch {
    setLive(t('lex_fail'))
    paintAboutCount(t('lex_fail'))
  }
  try {
    const result = await ask('load', { lang: getLang() })
    ready = true
    setLive(liveCount(result.count))
    paintAboutCount(result.count)
    if (nav === 'check' || nav === 'rack' || nav === 'lists') run()
    else if (nav === 'info') renderStudy()
    else if (nav === 'game') enterGame()
    else if (nav === 'board') mountBoardPage(true)
  } catch (err) {
    setLive(t('lex_fail'))
    paintAboutCount(t('lex_fail'))
    console.error(err)
  }
  paintLevel()
}

if ('serviceWorker' in navigator && !inApp) {
  navigator.serviceWorker.register('sw.js?v=20261223-v1').catch(() => {})
  // Once the app is idle, complete the word lists for playing offline, the one
  // in use first. A data-saving connection keeps only the lists it opens.
  navigator.serviceWorker.ready.then((registration) => {
    if (navigator.connection?.saveData) return
    const file = { ods: 'ods9', csw: 'yawl', wow24: 'wow24', rla: 'rla-es', disc: 'disc-ca' }[getDict()]
    setTimeout(() => registration.active?.postMessage({ type: 'keep-words', first: `${file}.txt.gz` }), 4000)
  }).catch(() => {})
}

window.addEventListener('resize', () => {
  if (nav === 'game') {
    syncChrome()
    showPanel(nav)
  }
})


document.getElementById('logout-btn')?.addEventListener('click', async () => {
  const button = document.getElementById('logout-btn')
  button.disabled = true
  let result
  try { result = await logout() } finally { button.disabled = false }
  if (!result?.ok) {
    setLive(t('logout_failed'))
    const error = document.getElementById('account-error')
    if (error) { error.textContent = t('logout_failed'); error.hidden = false }
    return
  }
  const error = document.getElementById('account-error')
  if (error) error.hidden = true
  // The device has no player any more: 'verimots-session' brings the name
  // dialog back (player.js), and the next player starts from a fresh round.
  game.setUser(null)
  await game.switchMode(isKids() ? 'kids' : isCompetitive() ? 'competitive' : 'defi', { force: true })
  if (histSheet && !histSheet.hidden) renderHistory()
})

document.addEventListener('verimots-auth', () => {
  syncCloudHistory()
  // A player has just been named or linked: the boards beside the game were
  // read without it.
  if (nav === 'game') void game.showBoard().catch(() => {})
})
// Signed out from the player dialog: same reset as the Options button.
document.addEventListener('verimots-signed-out', async () => {
  game.setUser(null)
  await game.switchMode(isKids() ? 'kids' : isCompetitive() ? 'competitive' : 'defi', { force: true })
  if (histSheet && !histSheet.hidden) renderHistory()
})

boot()

// All sheets behave as modal dialogs, including rules and feedback. Keep
// keyboard focus inside the open sheet and return it to the triggering control.
const modalSheets = [...document.querySelectorAll('.hist-sheet')]
let modalActive = null
let modalReturn = null
let lastOutsideFocus = null
document.addEventListener('focusin', (event) => {
  if (!event.target.closest('.hist-sheet')) lastOutsideFocus = event.target
})
const modalTargets = () => modalActive ? [...modalActive.querySelectorAll('button:not(:disabled), a[href], input:not(:disabled), textarea:not(:disabled), select:not(:disabled), [tabindex="0"]')].filter(el => el.getClientRects().length) : []
function syncModal() {
  const open = modalSheets.find(el => !el.hidden) || null
  if (open === modalActive) return
  const old = modalActive
  modalActive = open
  document.body.classList.toggle('has-dialog', !!open)
  for (const area of document.querySelectorAll('body > .top, body > main, body > .chrome-bar, body > .site-status')) area.inert = !!open
  if (open) {
    if (!old) modalReturn = open.contains(document.activeElement) ? lastOutsideFocus : document.activeElement
    const card = open.querySelector('.hist-card')
    card?.setAttribute('role', 'dialog')
    card?.setAttribute('aria-modal', 'true')
    if (card && !card.hasAttribute('aria-labelledby')) card.setAttribute('aria-labelledby', open.querySelector('h2')?.id || 'feedback-title')
    if (!open.contains(document.activeElement)) modalTargets()[0]?.focus({preventScroll: true})
  } else if (modalReturn?.isConnected && modalReturn.getClientRects().length) {
    modalReturn.focus({preventScroll: true})
    modalReturn = null
  }
}
const modalObserver = new MutationObserver(syncModal)
for (const sheet of modalSheets) modalObserver.observe(sheet, {attributes: true, attributeFilter: ['hidden']})
document.addEventListener('keydown', (event) => {
  if (!modalActive) return
  if (event.key === 'Escape') {
    event.preventDefault()
    event.stopImmediatePropagation()
    modalActive.querySelector('.hist-close')?.click()
  } else if (event.key === 'Tab') {
    const targets = modalTargets()
    const first = targets[0], last = targets.at(-1)
    if (!first) { event.preventDefault(); return }
    if (event.shiftKey && (document.activeElement === first || !modalActive.contains(document.activeElement))) {
      event.preventDefault(); last.focus()
    } else if (!event.shiftKey && (document.activeElement === last || !modalActive.contains(document.activeElement))) {
      event.preventDefault(); first.focus()
    }
  }
}, true)
