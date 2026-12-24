import { flagSvg } from './flags.js?v=167'
import { icon } from './icons.js?v=167'
import { tileSpec } from './tiles.js?v=167'
const LANGS = ['fr', 'en', 'es', 'ca']
const SECTIONS = ['any', ...LANGS]
const SCOPES = ['day', '3d', 'week', '7d', '30d', 'all']
    const I18N = {
      fr: {
        kicker: 'Classement', title: 'Classement complet', back: 'Retour', play: 'Jouer à Verimots',
        day: 'Jour', week: 'Semaine', '3d': '3 derniers jours', '7d': '7 derniers jours', '30d': '30 derniers jours', all: 'Général',
        rule_3d: 'Scores sur les 3 derniers jours, aujourd’hui inclus (fuseau de Paris).',
        rule_7d: 'Scores sur les 7 derniers jours, aujourd’hui inclus (fuseau de Paris).',
        rule_30d: 'Scores sur les 30 derniers jours, aujourd’hui inclus (fuseau de Paris).',
        rule_day: 'Les scores du jour (fuseau de Paris), toutes les entrées publiées.',
        rule_week: 'Les scores de la semaine en cours (fuseau de Paris), toutes les entrées publiées.',
        rule_all: 'Le classement général : toutes les semaines confondues, un rang par joueur et par langue.',
        day_of: (id) => id,
        any: 'Toutes les langues', fr: 'Français', en: 'Anglais', es: 'Espagnol', ca: 'Catalan',
        empty: 'Aucun score pour l’instant.', unavailable: 'Classement indisponible.',
        players: (n) => (n === 1 ? '1 joueur' : `${n} joueurs`),
        plays: (n) => (n === 1 ? '1 partie' : `${n} parties`),
        weeks: (n) => (n === 1 ? '1 semaine' : `${n} semaines`),
        week_of: (id) => `Semaine ${id}`,
        any_short: 'Toutes',
        help: 'Aide', privacy: 'Confidentialité', privacy_href: '/confidentialite.html',
        lang_filter: 'Langue', scope_filter: 'Période',
        me: (rank, pts) => `Votre place : <b>${rank}</b> · ${pts} pts`,
      },
      en: {
        kicker: 'Leaderboard', title: 'Full leaderboard', back: 'Back', play: 'Play Verimots',
        day: 'Day', week: 'Week', '3d': 'Last 3 days', '7d': 'Last 7 days', '30d': 'Last 30 days', all: 'All-time',
        rule_3d: 'Scores over the last 3 days, including today (Paris time).',
        rule_7d: 'Scores over the last 7 days, including today (Paris time).',
        rule_30d: 'Scores over the last 30 days, including today (Paris time).',
        rule_day: 'Today’s scores (Paris time), every published entry.',
        rule_week: 'This week’s scores (Paris time), every published entry.',
        rule_all: 'The all-time board: every week combined, one standing per player per language.',
        day_of: (id) => id,
        any: 'All languages', fr: 'French', en: 'English', es: 'Spanish', ca: 'Catalan',
        empty: 'No scores yet.', unavailable: 'Board unavailable.',
        players: (n) => (n === 1 ? '1 player' : `${n} players`),
        plays: (n) => (n === 1 ? '1 game' : `${n} games`),
        weeks: (n) => (n === 1 ? '1 week' : `${n} weeks`),
        week_of: (id) => `Week ${id}`,
        any_short: 'All',
        help: 'Help', privacy: 'Privacy', privacy_href: '/privacy.html',
        lang_filter: 'Language', scope_filter: 'Period',
        me: (rank, pts) => `Your place: <b>${rank}</b> · ${pts} pts`,
      },
      es: {
        kicker: 'Clasificación', title: 'Clasificación completa', back: 'Volver', play: 'Jugar a Verimots',
        day: 'Día', week: 'Semana', '3d': 'Últimos 3 días', '7d': 'Últimos 7 días', '30d': 'Últimos 30 días', all: 'General',
        rule_3d: 'Puntuaciones de los últimos 3 días, incluido hoy (hora de París).',
        rule_7d: 'Puntuaciones de los últimos 7 días, incluido hoy (hora de París).',
        rule_30d: 'Puntuaciones de los últimos 30 días, incluido hoy (hora de París).',
        rule_day: 'Las puntuaciones de hoy (hora de París), todas las entradas publicadas.',
        rule_week: 'Las puntuaciones de esta semana (hora de París), todas las entradas publicadas.',
        rule_all: 'La clasificación general: todas las semanas juntas, un puesto por jugador e idioma.',
        day_of: (id) => id,
        any: 'Todos los idiomas', fr: 'Francés', en: 'Inglés', es: 'Español', ca: 'Catalán',
        empty: 'Aún no hay puntuaciones.', unavailable: 'Clasificación no disponible.',
        players: (n) => (n === 1 ? '1 jugador' : `${n} jugadores`),
        plays: (n) => (n === 1 ? '1 partida' : `${n} partidas`),
        weeks: (n) => (n === 1 ? '1 semana' : `${n} semanas`),
        week_of: (id) => `Semana ${id}`,
        any_short: 'Todos',
        help: 'Ayuda', privacy: 'Privacidad', privacy_href: '/privacidad.html',
        lang_filter: 'Idioma', scope_filter: 'Periodo',
        me: (rank, pts) => `Tu puesto: <b>${rank}</b> · ${pts} ptos`,
      },
      ca: {
        kicker: 'Classificació', title: 'Classificació completa', back: 'Torna', play: 'Juga a Verimots',
        day: 'Dia', week: 'Setmana', '3d': 'Últims 3 dies', '7d': 'Últims 7 dies', '30d': 'Últims 30 dies', all: 'General',
        rule_3d: 'Puntuacions dels últims 3 dies, inclòs avui (hora de París).',
        rule_7d: 'Puntuacions dels últims 7 dies, inclòs avui (hora de París).',
        rule_30d: 'Puntuacions dels últims 30 dies, inclòs avui (hora de París).',
        rule_day: 'Les puntuacions d’avui (hora de París), totes les entrades publicades.',
        rule_week: 'Les puntuacions d’aquesta setmana (hora de París), totes les entrades publicades.',
        rule_all: 'La classificació general: totes les setmanes juntes, una posició per jugador i idioma.',
        day_of: (id) => id,
        any: 'Totes les llengües', fr: 'Francès', en: 'Anglès', es: 'Espanyol', ca: 'Català',
        empty: 'Encara no hi ha puntuacions.', unavailable: 'Classificació no disponible.',
        players: (n) => (n === 1 ? '1 jugador' : `${n} jugadors`),
        plays: (n) => (n === 1 ? '1 partida' : `${n} partides`),
        weeks: (n) => (n === 1 ? '1 setmana' : `${n} setmanes`),
        week_of: (id) => `Setmana ${id}`,
        any_short: 'Totes',
        help: 'Ajuda', privacy: 'Privadesa', privacy_href: '/privadesa.html',
        lang_filter: 'Llengua', scope_filter: 'Període',
        me: (rank, pts) => `La teva posició: <b>${rank}</b> · ${pts} punts`,
      },
    }


const EXTRA = {
  fr: { categories: 'Catégorie', bingo: 'Bingo', kids: 'Bingo débutant', checks: 'Mots vérifiés', find: 'Trouver un mot', training: 'Combinaisons', refresh: 'Actualiser', loading: 'Chargement du classement…', retry: 'Réessayer', activity: 'Les mots valides comptabilisés depuis cette mise à jour. Les réponses dévoilées ne comptent pas dans les jeux.', checks_rule: 'Nombre de mots valides vérifiés. Les nouvelles recherches sont comptées après une pause dans la saisie.', games_rule: 'Nombre de mots valides trouvés, comptés une fois par tirage. Les réponses dévoilées sont exclues.', words: 'mots', word: 'mot', positions: 'positions', place: 'Votre place', period: 'Période', start: 'Les compteurs de ces catégories démarrent avec cette mise à jour.', empty_play: 'À vous de jouer', published: 'positions publiées' },
  en: { categories: 'Category', bingo: 'Bingo', kids: 'Beginner Bingo', checks: 'Words checked', find: 'Find a word', training: 'Combinations', refresh: 'Refresh', loading: 'Loading leaderboard…', retry: 'Try again', activity: 'Valid words recorded since this update. Revealed game answers do not count.', checks_rule: 'Number of valid words checked. New lookups count after a pause in typing.', games_rule: 'Number of valid words found, counted once per rack. Revealed answers are excluded.', words: 'words', word: 'word', positions: 'standings', place: 'Your place', period: 'Period', start: 'These category counters start with this update.', empty_play: 'Start playing', published: 'published standings' },
  es: { categories: 'Categoría', bingo: 'Bingo', kids: 'Bingo principiante', checks: 'Palabras verificadas', find: 'Palabra oculta', training: 'Combinaciones', refresh: 'Actualizar', loading: 'Cargando clasificación…', retry: 'Reintentar', activity: 'Palabras válidas registradas desde esta actualización. Las respuestas reveladas no cuentan en los juegos.', checks_rule: 'Número de palabras válidas verificadas. Las búsquedas cuentan después de una pausa al escribir.', games_rule: 'Palabras válidas encontradas, una vez por atril. Las respuestas reveladas no cuentan.', words: 'palabras', word: 'palabra', positions: 'posiciones', place: 'Tu puesto', period: 'Periodo', start: 'Los contadores de estas categorías empiezan con esta actualización.', empty_play: 'Empieza a jugar', published: 'posiciones publicadas' },
  ca: { categories: 'Categoria', bingo: 'Bingo', kids: 'Bingo principiant', checks: 'Mots verificats', find: 'Paraula oculta', training: 'Combinacions', refresh: 'Actualitza', loading: 'Carregant la classificació…', retry: 'Torna-ho a provar', activity: 'Mots vàlids registrats des d’aquesta actualització. Les respostes revelades no compten en els jocs.', checks_rule: 'Nombre de mots vàlids verificats. Les cerques compten després d’una pausa en escriure.', games_rule: 'Mots vàlids trobats, un cop per faristol. Les respostes revelades no compten.', words: 'mots', word: 'mot', positions: 'posicions', place: 'La teva posició', period: 'Període', start: 'Els comptadors d’aquestes categories comencen amb aquesta actualització.', empty_play: 'Comença a jugar', published: 'posicions publicades' },
}

const MORE = {
  fr: { combined: 'Toutes les activités', activity: 'activité', activities: 'activités', combined_rule: '1 activité par mot vérifié, mot trouvé ou partie de Bingo.', checks_rule: 'Mots valides vérifiés après la saisie.', games_rule: 'Mots trouvés une fois par tirage, hors réponses dévoilées.', previous: 'Page précédente', next: 'Page suivante', goto: 'Voir ma place dans la liste', page: (p, n, a, b) => `Page ${p} sur ${n}, places ${a} à ${b}`, checks_short: 'Vérifiés', find_short: 'Trouvés', training_short: 'Combinaisons', bingo_short: 'Bingo', kids_short: 'Débutant' },
  en: { combined: 'All activities', activity: 'activity', activities: 'activities', combined_rule: '1 activity per word checked, word found or Bingo game.', checks_rule: 'Valid words checked after typing.', games_rule: 'Words found once per rack, excluding revealed answers.', previous: 'Previous page', next: 'Next page', goto: 'Show my place in the list', page: (p, n, a, b) => `Page ${p} of ${n}, ranks ${a} to ${b}`, checks_short: 'Checked', find_short: 'Found', training_short: 'Combinations', bingo_short: 'Bingo', kids_short: 'Beginner' },
  es: { combined: 'Todas las actividades', activity: 'actividad', activities: 'actividades', combined_rule: '1 actividad por palabra verificada, encontrada o partida de Bingo.', checks_rule: 'Palabras válidas verificadas tras escribir.', games_rule: 'Palabras encontradas una vez por atril, sin respuestas reveladas.', previous: 'Página anterior', next: 'Página siguiente', goto: 'Ver mi puesto en la lista', page: (p, n, a, b) => `Página ${p} de ${n}, puestos ${a} a ${b}`, checks_short: 'Verificadas', find_short: 'Encontradas', training_short: 'Combinaciones', bingo_short: 'Bingo', kids_short: 'Principiante' },
  ca: { combined: 'Totes les activitats', activity: 'activitat', activities: 'activitats', combined_rule: '1 activitat per mot verificat, trobat o partida de Bingo.', checks_rule: 'Mots vàlids verificats després d’escriure.', games_rule: 'Mots trobats un cop per faristol, sense respostes revelades.', previous: 'Pàgina anterior', next: 'Pàgina següent', goto: 'Mostra el meu lloc a la llista', page: (p, n, a, b) => `Pàgina ${p} de ${n}, llocs ${a} a ${b}`, checks_short: 'Verificats', find_short: 'Trobats', training_short: 'Combinacions', bingo_short: 'Bingo', kids_short: 'Principiant' },
}

// 12 Nov 2026: podium, player tiles, "your place" and the name call-out.
const BOARD = {
  fr: { heading: 'Classement', you: 'Vous', updated: 'À jour', rows: (n) => (n === 1 ? '1 joueur classé' : `${n} joueurs classés`), any_rows: (n) => (n === 1 ? '1 position' : `${n} positions`), podium: 'Podium', others: 'Suite du classement', filters: 'Filtres du classement', name_title: 'Vous n’êtes pas encore au classement', name_text: 'Choisissez un nom de joueur, ou connectez-vous avec Google, pour y apparaître.', name_waiting: 'Vos parties sont comptées : elles apparaîtront dès que vous aurez choisi un nom.', numbered_title: 'Vous apparaissez sous un numéro', numbered_text: 'Choisissez le nom de joueur que les autres verront au classement.', name_btn: 'Choisir mon nom', empty_title: 'Personne ici pour l’instant', empty_text: 'Le premier score de cette période prend la tête.', error_text: 'Vérifiez la connexion, puis réessayez.', leader: 'En tête', rank: (n) => `Rang ${n}`, source_apk: 'Application Android', source_mobile: 'Web mobile', source_desktop: 'Web ordinateur' },
  en: { heading: 'Leaderboard', you: 'You', updated: 'Up to date', rows: (n) => (n === 1 ? '1 ranked player' : `${n} ranked players`), any_rows: (n) => (n === 1 ? '1 standing' : `${n} standings`), podium: 'Podium', others: 'Rest of the board', filters: 'Leaderboard filters', name_title: 'You are not on the board yet', name_text: 'Choose a player name, or sign in with Google, to appear here.', name_waiting: 'Your games are counted: they will appear as soon as you choose a name.', numbered_title: 'You appear under a number', numbered_text: 'Choose the player name others will see on the board.', name_btn: 'Choose my name', empty_title: 'Nobody here yet', empty_text: 'The first score of this period takes the lead.', error_text: 'Check your connection, then try again.', leader: 'In the lead', rank: (n) => `Rank ${n}`, source_apk: 'Android app', source_mobile: 'Mobile web', source_desktop: 'Desktop web' },
  es: { heading: 'Clasificación', you: 'Tú', updated: 'Al día', rows: (n) => (n === 1 ? '1 jugador clasificado' : `${n} jugadores clasificados`), any_rows: (n) => (n === 1 ? '1 posición' : `${n} posiciones`), podium: 'Podio', others: 'Resto de la clasificación', filters: 'Filtros de la clasificación', name_title: 'Aún no estás en la clasificación', name_text: 'Elige un nombre de jugador, o inicia sesión con Google, para aparecer aquí.', name_waiting: 'Tus partidas cuentan: aparecerán en cuanto elijas un nombre.', numbered_title: 'Apareces con un número', numbered_text: 'Elige el nombre de jugador que los demás verán en la clasificación.', name_btn: 'Elegir mi nombre', empty_title: 'Aún no hay nadie', empty_text: 'La primera puntuación de este periodo se pone en cabeza.', error_text: 'Revisa la conexión y vuelve a intentarlo.', leader: 'En cabeza', rank: (n) => `Puesto ${n}`, source_apk: 'Aplicación Android', source_mobile: 'Web móvil', source_desktop: 'Web de escritorio' },
  ca: { heading: 'Classificació', you: 'Tu', updated: 'Al dia', rows: (n) => (n === 1 ? '1 jugador classificat' : `${n} jugadors classificats`), any_rows: (n) => (n === 1 ? '1 posició' : `${n} posicions`), podium: 'Podi', others: 'Resta de la classificació', filters: 'Filtres de la classificació', name_title: 'Encara no ets a la classificació', name_text: 'Tria un nom de jugador, o inicia la sessió amb Google, per sortir-hi.', name_waiting: 'Les teves partides compten: sortiran tan bon punt triïs un nom.', numbered_title: 'Surts amb un número', numbered_text: 'Tria el nom de jugador que els altres veuran a la classificació.', name_btn: 'Tria el meu nom', empty_title: 'Encara no hi ha ningú', empty_text: 'La primera puntuació d’aquest període es posa al capdavant.', error_text: 'Revisa la connexió i torna-ho a provar.', leader: 'Al capdavant', rank: (n) => `Posició ${n}`, source_apk: 'Aplicació Android', source_mobile: 'Web mòbil', source_desktop: 'Web d’ordinador' },
}

const CATEGORY_ICON = { combined: 'grid', checks: 'check', bingo: 'trophy', kids: 'star', find: 'search', training: 'book' }
const REFRESH_ICON = '<svg class="ui-icon" viewBox="0 0 24 24" fill="none" stroke="currentColor" stroke-width="1.9" stroke-linecap="round" stroke-linejoin="round" aria-hidden="true" focusable="false"><path d="M20 12a8 8 0 1 1-2.5-5.8M20 4v5h-5"/></svg>'
const PAGE_ICON = '<svg class="ui-icon" viewBox="0 0 24 24" fill="none" stroke="currentColor" stroke-width="2.2" stroke-linecap="round" stroke-linejoin="round" aria-hidden="true" focusable="false"><path d="m9 6 6 6-6 6"/></svg>'
// A row's height at the usual text size, and the rows of a page that scrolls.
const ROW = 48
const SCROLL_ROWS = 6
// Space and borders around the viewer's own rows, as in board.css.
const OWN_GAP = 10

// One answer per filter set, shared by the tab and the page: going back to a
// filter shows what was last seen at once and refreshes it behind.
const FRESH_MS = 20_000
const boardCache = new Map()

function boardKey(category, scope, board) {
  return `${category}|${scope}|${board}`
}

/** Forget every stored board, e.g. after the viewer took a name. */
export function forgetBoards() {
  boardCache.clear()
}

// Both the app tab and the standalone page use this renderer directly. Keeping
// the board in the document avoids framing restrictions and nested scrolling.
export function mountLeaderboard(root, { lang, standalone = false, onPlay, onName } = {}) {
  const params = standalone ? new URLSearchParams(location.search) : new URLSearchParams()
  const askedLang = lang || params.get('lang')
  const navLang = String(navigator.language || 'fr').slice(0, 2).toLowerCase()
  const ui = I18N[askedLang] ? askedLang : I18N[navLang] ? navLang : 'fr'
  const t = { ...I18N[ui], ...EXTRA[ui], ...MORE[ui], ...BOARD[ui] }
  const events = new AbortController()
  const media = window.matchMedia('(max-width: 599px)')
  if (!document.getElementById('lb-source-style')) {
    const style = document.createElement('style')
    style.id = 'lb-source-style'
    style.textContent = `.lb-who{display:inline-flex;align-items:center;gap:.2em;min-width:0}`
      + `.lb-source{display:inline-flex;align-items:center;flex:none;color:currentColor;opacity:.7;margin-inline-start:.15em}`
      + `.lb-source-icon{display:block;width:14px;height:14px}`
      + `.lb-source-icon svg{display:block;width:14px;height:14px}`
      + `.visually-hidden{position:absolute;width:1px;height:1px;padding:0;margin:-1px;overflow:hidden;clip:rect(0,0,0,0);white-space:nowrap;border:0}`
    document.head.appendChild(style)
  }
  root.classList.add('leaderboard-page')
  root.innerHTML = `<article class="lb">
    <div class="lb-head">
      <div class="lb-heading">
        <h2 id="lb-title"></h2>
        <p class="lb-sub" id="lb-sub"></p>
      </div>
      <div class="lb-filters" id="lb-filters" role="group">
        <label class="lb-filter lb-filter-category"><span class="lb-filter-icon" id="lb-category-icon" aria-hidden="true"></span><span class="lb-filter-label" id="lb-category-label"></span><select id="lb-category-select"></select></label>
        <label class="lb-filter lb-filter-lang"><span class="lb-filter-icon" id="lb-board-icon" aria-hidden="true"></span><span class="lb-filter-label" id="lb-board-label"></span><select id="lb-board-select"></select></label>
        <label class="lb-filter lb-filter-period"><span class="lb-filter-label" id="lb-scope-label"></span><select id="lb-scope-select"></select></label>
        <button type="button" class="lb-refresh" id="lb-refresh">${REFRESH_ICON}<span id="lb-refresh-label"></span></button>
      </div>
    </div>
    <div class="lb-callout" id="lb-callout" hidden></div>
    <div class="lb-sections" id="lb-sections" aria-busy="true"></div>
    <p class="lb-sr" id="lb-status" role="status"></p>
    <div class="lb-foot">
      <p class="lb-rule" id="lb-rule"></p>
      <div class="lb-pager" id="lb-pager" role="group" hidden>
        <button type="button" id="lb-prev">${PAGE_ICON}</button>
        <span id="lb-page"></span>
        <button type="button" id="lb-next">${PAGE_ICON}</button>
      </div>
    </div>
    ${standalone ? '<p class="lb-footer"><a href="/" id="lb-play"></a> · <a href="/support.html" id="lb-help"></a> · <a id="lb-privacy"></a></p>' : ''}
  </article>`
  const find = id => root.querySelector(`#${id}`)
  const nf = new Intl.NumberFormat(ui)
  const CATEGORIES = ['combined', 'checks', 'bingo', 'kids', 'find', 'training']
  // The URL wins, then the filters last used on this device (the APK keeps
  // them too), then the inclusive defaults.
  const saved = (() => { try { return JSON.parse(localStorage.getItem('verimots-lb') || '{}') || {} } catch { return {} } })()
  const pick = (key, choices, fallback) => choices.includes(params.get(key)) ? params.get(key) : choices.includes(saved[key]) ? saved[key] : fallback
  let category = pick('category', CATEGORIES, 'combined')
  let scope = pick('scope', SCOPES, '7d')
  let board = pick('board', SECTIONS, 'any')
  let request = 0
  let controller
  let deadline = 0
  // Index of the first listed player (the podium's three are apart).
  let first = 0
  let currentData = null
  let currentAt = 0
  // How many rows and columns fit under the podium: a good guess, then what
  // fit() measures. The page is then turned, never scrolled. "held" rows are
  // kept for the viewer under the list, "own" is the most it shows there.
  let layout = { rows: media.matches ? 7 : 12, cols: 1, held: 0, own: 4 }
  const countMode = () => ['checks', 'find', 'training', 'combined'].includes(category)
  const esc = s => String(s ?? '').replace(/[&<>"']/g, c => ({ '&': '&amp;', '<': '&lt;', '>': '&gt;', '"': '&quot;', "'": '&#39;' }[c]))
  const num = n => Math.max(0, Math.round(Number(n) || 0))
  const value = e => countMode() ? num(e.count) : num(e.points ?? (Number(e.percent) * Math.max(1, Number(e.plays) || 1)))
  const same = (a, b) => a && b && Number(a.rank) === Number(b.rank) && (a.lang || '') === (b.lang || '')
  const unit = n => category === 'combined' ? (n === 1 ? t.activity : t.activities) : countMode() ? (n === 1 ? t.word : t.words) : 'pts'
  const playUrl = () => `/?${new URLSearchParams({lang: board === 'any' ? ui : board, vue: category === 'checks' ? 'check' : 'jeu', ...(['checks','combined'].includes(category) ? {} : {play: category})})}`
  // A player's tile: the first letter of the name, worth what it is worth in
  // the row's own language.
  const tile = (name, rowLang) => {
    const letter = [...String(name ?? '').normalize('NFD').replace(/\p{M}/gu, '').toUpperCase()].find(ch => /[A-Z0-9]/.test(ch)) || '?'
    const points = tileSpec(LANGS.includes(rowLang) ? rowLang : ui).values[letter]
    return `<span class="name-tile" aria-hidden="true">${esc(letter)}<small>${Number.isFinite(points) ? points : ''}</small></span>`
  }

  for (const [id, text] of Object.entries({ 'lb-title': standalone ? t.title : t.heading, 'lb-play': t.play, 'lb-help': t.help, 'lb-privacy': t.privacy, 'lb-refresh-label': t.refresh })) {
    if (find(id)) find(id).textContent = text
  }
  find('lb-refresh').setAttribute('aria-label', t.refresh)
  find('lb-refresh').title = t.refresh
  find('lb-filters').setAttribute('aria-label', t.filters)
  find('lb-pager').setAttribute('aria-label', t.others)
  for (const [id, label] of [['lb-prev', t.previous], ['lb-next', t.next]]) {
    find(id).setAttribute('aria-label', label)
    find(id).title = label
  }
  for (const [id, label] of Object.entries({ 'board': t.lang_filter, 'category': t.categories, 'scope': t.scope_filter })) {
    find(`lb-${id}-label`).textContent = label
    find(`lb-${id}-select`).setAttribute('aria-label', label)
  }
  if (standalone) {
    document.documentElement.lang = ui
    document.title = `${t.title} — Verimots`
    const play = document.getElementById('lb-back')
    if (play) play.textContent = t.play
    find('lb-privacy').href = t.privacy_href
    document.querySelectorAll('.brand-home, .menu-back').forEach(a => { a.href = `/?lang=${ui}` })
  }

  function syncUrl() {
    try { localStorage.setItem('verimots-lb', JSON.stringify({ category, scope, board })) } catch {}
    if (!standalone) return
    const next = new URLSearchParams({lang: ui, category, scope, board})
    history.replaceState(null, '', `${location.pathname}?${next}`)
  }
  function paintControls() {
    // Reuse the controls so keyboard focus survives filter changes.
    // On a phone the language shares its row with the period: "All", beside
    // the globe, where "All languages" would be cut.
    const languages = find('lb-board-select')
    const anyLabel = media.matches ? t.any_short : t.any
    if (!languages.children.length || languages.dataset.any !== anyLabel) {
      languages.dataset.any = anyLabel
      languages.innerHTML = SECTIONS.map(value => `<option value="${value}">${esc(value === 'any' ? anyLabel : t[value])}</option>`).join('')
    }
    languages.value = board
    const cats = find('lb-category-select')
    if (!cats.children.length) cats.innerHTML = CATEGORIES.map(c => `<option value="${c}">${esc(t[c])}</option>`).join('')
    cats.value = category
    const periods = find('lb-scope-select')
    if (!periods.children.length) periods.innerHTML = SCOPES.map(s => `<option value="${s}">${esc(t[s])}</option>`).join('')
    periods.value = scope
    find('lb-category-icon').innerHTML = icon(CATEGORY_ICON[category])
    find('lb-board-icon').innerHTML = flagSvg(board)
    find('lb-rule').textContent = category === 'combined' ? t.combined_rule : countMode() ? t[category === 'checks' ? 'checks_rule' : 'games_rule'] : t[`rule_${scope}`]
    if (find('lb-play')) find('lb-play').href = playUrl()
  }
  function scoreHtml(e) {
    const score = value(e)
    return `<span class="lb-score"><b>${nf.format(score)}</b><em>${esc(unit(score))}</em></span>`
  }
  function detailHtml(e) {
    if (category === 'combined') {
      const parts = ['checks','find','training','bingo','kids'].filter(k => num(e.breakdown?.[k]) > 0).map(k => `${t[k + '_short']} ${nf.format(num(e.breakdown[k]))}`)
      const text = esc(parts.join(' · '))
      return parts.length ? `<span class="lb-breakdown" title="${text}">${text}</span>` : ''
    }
    return countMode() ? '' : `<span class="lb-breakdown">${num(e.percent)} % · ${esc(t.plays(Math.max(1,num(e.plays))))}</span>`
  }
  function sourceBadge(source) {
    const label = source === 'apk' ? t.source_apk : source === 'mobile' ? t.source_mobile : source === 'desktop' ? t.source_desktop : ''
    if (!label) return ''
    const icons = {
      apk: '<svg viewBox="0 0 24 24" aria-hidden="true" focusable="false"><path fill="currentColor" d="M8.2 8h7.6A2.2 2.2 0 0 1 18 10.2v6.6A2.2 2.2 0 0 1 15.8 19H8.2A2.2 2.2 0 0 1 6 16.8v-6.6A2.2 2.2 0 0 1 8.2 8zm.8 2.2a1 1 0 1 0 0 2 1 1 0 0 0 0-2zm6 0a1 1 0 1 0 0 2 1 1 0 0 0 0-2zM9 5.8 10.3 8h3.4L15 5.8"/></svg>',
      mobile: '<svg viewBox="0 0 24 24" aria-hidden="true" focusable="false"><rect x="7" y="3" width="10" height="18" rx="2" fill="none" stroke="currentColor" stroke-width="1.8"/><circle cx="12" cy="18.2" r="0.9" fill="currentColor"/></svg>',
      desktop: '<svg viewBox="0 0 24 24" aria-hidden="true" focusable="false"><rect x="3" y="4" width="18" height="12" rx="1.6" fill="none" stroke="currentColor" stroke-width="1.8"/><path d="M8 20h8M12 16v4" fill="none" stroke="currentColor" stroke-width="1.8" stroke-linecap="round"/></svg>',
    }
    return `<span class="lb-source" title="${esc(label)}"><span class="lb-source-icon">${icons[source]}</span><span class="visually-hidden">${esc(label)}</span></span>`
  }
  function nameHtml(e, mine) {
    const lang = LANGS.includes(e.lang) ? e.lang : ''
    const flag = board === 'any' && lang ? `<span class="lb-flag" role="img" aria-label="${esc(t[lang])}" title="${esc(t[lang])}">${flagSvg(lang)}</span>` : ''
    const you = mine.some(m => same(e,m)) ? `<span class="lb-you">${esc(t.you)}</span>` : ''
    return `<span class="lb-who"><span class="lb-name" title="${esc(e.pseudo)}">${esc(e.pseudo)}</span>${sourceBadge(e.source)}${flag}${you}</span>`
  }
  function podiumHtml(e, mine) {
    const rank = num(e.rank)
    return `<li class="lb-step${mine.some(m => same(e,m)) ? ' is-me' : ''}" data-rank="${rank}">
      <span class="lb-medal" aria-label="${esc(t.rank(rank))}">${rank}</span>
      ${tile(e.pseudo, e.lang)}
      <span class="lb-player">${nameHtml(e, mine)}${detailHtml(e)}</span>
      ${scoreHtml(e)}
    </li>`
  }
  function rowHtml(e, mine, lead, { head = false, foot = false, at = -1 } = {}) {
    const score = value(e)
    return `<li data-rank="${num(e.rank)}" class="lb-row${mine.some(m => same(e,m)) ? ' is-me' : ''}${head ? ' is-head' : ''}${foot ? ' is-foot' : ''}">
      <span class="lb-rank">${num(e.rank)}</span>
      ${tile(e.pseudo, e.lang)}
      <span class="lb-player">${nameHtml(e, mine)}${detailHtml(e)}</span>
      ${scoreHtml(e)}
      <span class="lb-bar" aria-hidden="true" style="--w:${Math.max(2, Math.min(100, 100 * score / lead)).toFixed(1)}%"></span>
      ${at < 0 ? '' : `<button type="button" class="lb-goto" data-goto="${at}" title="${esc(t.goto)}" aria-label="${esc(t.goto)}"></button>`}
    </li>`
  }
  function calloutHtml(data) {
    if (!onName || data.viewer === 'named' || !['none', 'unnamed'].includes(data.viewer)) return ''
    // A numbered guest is either listed under its number, or (ODS9_HIDE_UNNAMED) waiting for a name.
    const numbered = data.viewer === 'unnamed' && !data.needsName
    const text = numbered ? t.numbered_text : data.viewer === 'unnamed' ? t.name_waiting : t.name_text
    return `<span class="name-tile lb-callout-tile" aria-hidden="true">?</span>
      <span class="lb-callout-copy"><strong>${esc(numbered ? t.numbered_title : t.name_title)}</strong><span>${esc(text)}</span></span>
      <button type="button" class="lb-cta" id="lb-name">${esc(t.name_btn)}</button>`
  }
  function summary(data) {
    const total = Number.isFinite(data.total) ? data.total : (data.top || []).length
    const parts = [board === 'any' ? t.any_rows(total) : t.rows(total), t[scope]]
    if (data.date) parts.push(data.date)
    return parts.join(' · ')
  }
  const standings = data => ({
    top: Array.isArray(data.top) ? data.top : [],
    mine: data.mine?.length ? data.mine : data.me ? [data.me] : [],
  })
  function render(data) {
    const { top, mine } = standings(data)
    if (!top.length) {
      first = 0
      paintPager(0, 0)
      return `<section class="lb-section"><div class="lb-empty">${icon(countMode() ? 'search' : 'trophy')}<strong>${esc(t.empty_title)}</strong><p>${esc(t.empty_text)}</p><a class="lb-cta lb-play-link" href="${esc(playUrl())}">${esc(t.empty_play)}</a></div></section>`
    }
    const lead = Math.max(1,...top.map(value))
    const podium = top.slice(0, 3)
    const rest = top.slice(3)
    const size = layout.rows * layout.cols
    const pages = Math.max(1, Math.ceil(rest.length / size))
    // The same player stays on screen in another window; a shorter board
    // takes its last page.
    first = Math.max(0, Math.min(first, rest.length - 1))
    const page = Math.floor(first / size)
    const from = page * size
    const visible = rest.slice(from, from + size)
    // A single page is only as tall as its players; several keep one height,
    // so that the arrows stay under the finger.
    const rows = pages > 1 ? layout.rows : Math.min(layout.rows, Math.ceil(rest.length / layout.cols))
    // The viewer's own rows stay in sight when they are further down.
    const own = mine.filter(m => ![...podium, ...visible].some(e => same(e,m)))
      .sort((a, b) => num(a.rank) - num(b.rank)).slice(0, layout.own)
    // On the page that holds them, the list takes their place: the arrows do
    // not move from one page to the next.
    const spare = pages > 1 ? Math.max(0, layout.held - own.length) : 0
    let html = `<section class="lb-section"><ol class="lb-podium" data-count="${podium.length}" aria-label="${esc(t.podium)}">${podium.map(e => podiumHtml(e,mine)).join('')}</ol>`
    if (visible.length) html += `<ol class="lb-list${board === 'any' ? ' is-any' : ''}" start="${from + 4}" style="--rows:${rows};--cols:${layout.cols};--spare:${spare}${spare && !own.length ? `;--gap:${OWN_GAP}px` : ''}" aria-label="${esc(t.others)}">${visible.map((e, i) => rowHtml(e, mine, lead, { head: i % rows === 0, foot: (i + 1) % rows === 0 })).join('')}</ol>`
    if (own.length) html += `<ol class="lb-list lb-own${board === 'any' ? ' is-any' : ''}" aria-label="${esc(t.place)}">${own.map((e, i) => rowHtml(e, mine, lead, { foot: i === own.length - 1, at: rest.findIndex(r => same(r, e)) })).join('')}</ol>`
    paintPager(page, pages)
    return html + '</section>'
  }
  /** Read out by a screen reader: one short sentence, never the whole list. */
  function announce(text) { find('lb-status').textContent = text }
  function paintPager(page, pages) {
    find('lb-pager').hidden = pages < 2
    find('lb-page').textContent = `${page + 1} / ${pages}`
    // aria-disabled, not disabled: the focus stays on the arrow at either end.
    find('lb-prev').setAttribute('aria-disabled', String(page < 1))
    find('lb-next').setAttribute('aria-disabled', String(page >= pages - 1))
  }
  /**
   * Rows and columns for the room left between the podium and the footer.
   * Worked out from the window and the players only, never from what is
   * drawn now: the same window always gives the same pages.
   */
  function room() {
    const list = root.querySelector('.lb-list:not(.lb-own)')
    const box = list?.getBoundingClientRect?.()
    if (!box?.width) return null
    const card = root.querySelector('.lb'), foot = root.querySelector('.lb-foot'), pager = find('lb-pager')
    // Text enlarged in the browser needs taller rows.
    const tall = Math.max(0, ...[...root.querySelectorAll('.lb-row .lb-player')].map(el => el.offsetHeight))
    const row = Math.max(ROW, tall + 10)
    root.style.setProperty('--row', `${row}px`)
    const was = pager.hidden
    const space = hidden => {
      pager.hidden = hidden
      const below = card.getBoundingClientRect().bottom - foot.getBoundingClientRect().top + 8 + (parseFloat(getComputedStyle(document.body).paddingBottom) || 0)
      return window.innerHeight - (list.getBoundingClientRect().top + window.scrollY) - below - 3
    }
    const alone = space(true), paged = space(false)
    pager.hidden = was
    const { top, mine } = standings(currentData)
    const cols = box.width >= 700 && top.length > 9 ? 2 : 1
    const count = (height, held) => Math.floor((height - (held ? held * row + OWN_GAP : 0)) / row)
    // One player can hold a place in each language. On a short window only the
    // best one is kept under the list; the language filter shows the others.
    const own = Math.max(1, Math.floor(paged / row / 4))
    const apart = mine.filter(m => !top.slice(0, 3).some(e => same(e, m)))
    const unlisted = Math.min(own, apart.filter(m => !top.some(e => same(e, m))).length)
    // Everybody on one page, without the arrows?
    const whole = count(alone, unlisted)
    if (whole >= 1 && top.length - 3 <= whole * cols) return { rows: whole, cols, held: unlisted, own }
    const held = Math.min(own, apart.length)
    const rows = count(paged, held)
    // Too short a window for a list: that one scrolls.
    return { rows: rows < 1 ? SCROLL_ROWS : rows, cols, held, own }
  }
  /** Draw the list again when the window asks for another number of rows. */
  function fit() {
    if (!currentData) return
    const next = room()
    if (!next || Object.keys(next).every(key => next[key] === layout[key])) return
    layout = next
    find('lb-sections').innerHTML = render(currentData)
  }
  function skeleton() {
    const row = '<li class="lb-row lb-ghost" aria-hidden="true"><span></span><span></span><span></span><span></span></li>'
    return `<section class="lb-section" aria-label="${esc(t.loading)}"><ol class="lb-podium lb-ghosts" data-count="3" aria-hidden="true"><li class="lb-step" data-rank="1"></li><li class="lb-step" data-rank="2"></li><li class="lb-step" data-rank="3"></li></ol><ol class="lb-list" style="--rows:${layout.rows}">${row.repeat(layout.rows)}</ol></section>`
  }
  function show(data, at) {
    currentData = data
    currentAt = at
    const box = find('lb-sections')
    box.innerHTML = render(data)
    find('lb-sub').textContent = summary(data)
    announce(summary(data))
    const callout = find('lb-callout')
    callout.innerHTML = calloutHtml(data)
    callout.hidden = !callout.innerHTML
    fit()
    // Once more when the page has settled: a late stylesheet, or the padding
    // of the previous tab, can still be there on the first measure.
    if (typeof requestAnimationFrame === 'function') setTimeout(() => { if (root.isConnected) fit() }, 120)
  }
  async function load(key) {
    // The standalone page starts this request before its modules arrive.
    const early = globalThis.__verimotsBoard
    if (early?.key === key) {
      globalThis.__verimotsBoard = null
      const data = await early.data
      if (data?.ok) return data
    }
    const p = new URLSearchParams({category,scope,lang:board})
    const res = await fetch(`/api/game/board?${p}`, {credentials:'include',headers:{Accept:'application/json'},signal:controller.signal})
    const data = await res.json()
    if (!res.ok || !data?.ok) throw new Error('unavailable')
    return data
  }
  // force: ask the server even when the stored answer is recent.
  async function paint({ force = false } = {}) {
    paintControls()
    const ticket = ++request
    controller?.abort()
    clearTimeout(deadline)
    controller = new AbortController()
    const active = controller
    const key = boardKey(category, scope, board)
    const box = find('lb-sections')
    const stored = boardCache.get(key)
    if (stored) {
      show(stored.data, stored.at)
      if (!force && Date.now() - stored.at < FRESH_MS) {
        box.setAttribute('aria-busy', 'false')
        root.classList.remove('is-loading')
        return
      }
    } else {
      currentData = null
      find('lb-sub').textContent = t[scope]
      box.innerHTML = skeleton()
      // Nothing left from the previous board: its pages, its call-out.
      find('lb-callout').hidden = true
      paintPager(0, 0)
      announce(t.loading)
    }
    box.setAttribute('aria-busy', 'true')
    root.classList.add('is-loading')
    const timeout = deadline = setTimeout(() => active.abort(), 15000)
    try {
      const data = await load(key)
      if (ticket !== request) return
      boardCache.set(key, { data, at: Date.now() })
      show(data, Date.now())
    } catch {
      if (ticket !== request) return
      // What was on screen stays: a failed refresh is not an empty board.
      if (!stored) {
        announce(t.unavailable)
        box.innerHTML = `<div class="lb-empty lb-error">${icon('info')}<strong>${esc(t.unavailable)}</strong><p>${esc(t.error_text)}</p><button type="button" class="lb-cta" id="lb-retry">${esc(t.retry)}</button></div>`
      }
    } finally {
      clearTimeout(timeout)
      if (ticket === request) {
        box.setAttribute('aria-busy','false')
        root.classList.remove('is-loading')
      }
    }
  }
  for (const attr of ['board', 'category', 'scope']) {
    find(`lb-${attr}-select`).addEventListener('change', e => {
      const value = e.target.value
      const choices = attr === 'board' ? SECTIONS : attr === 'category' ? CATEGORIES : SCOPES
      if (!choices.includes(value)) return
      if (attr === 'board') board = value
      else if (attr === 'category') category = value
      else scope = value
      first = 0
      syncUrl(); paint()
    }, { signal: events.signal })
  }
  find('lb-refresh').addEventListener('click', () => paint({ force: true }), { signal: events.signal })
  find('lb-sections').addEventListener('click', e => {
    if (e.target.closest('#lb-retry')) paint({ force: true })
    // The viewer's row, under the list, leads to the page that holds it.
    const place = e.target.closest('button[data-goto]')
    if (place && currentData) {
      first = Number(place.dataset.goto)
      turn()
      find('lb-prev').focus()
    }
  }, { signal: events.signal })
  for (const [id, step] of [['lb-prev', -1], ['lb-next', 1]]) {
    find(id).addEventListener('click', () => {
      if (!currentData || find(id).getAttribute('aria-disabled') === 'true') return
      const size = layout.rows * layout.cols
      first = Math.max(0, (Math.floor(first / size) + step) * size)
      turn()
    }, { signal: events.signal })
  }
  function turn() {
    find('lb-sections').innerHTML = render(currentData)
    const size = layout.rows * layout.cols, page = Math.floor(first / size), count = currentData.top.length
    announce(t.page(page + 1, Math.ceil((count - 3) / size), page * size + 4, Math.min(count, (page + 1) * size + 3)))
    fit()
  }
  // Another window size, or the tab coming into view: count the rows again.
  if (typeof ResizeObserver === 'function') {
    const watcher = new ResizeObserver(() => fit())
    watcher.observe(root)
    window.addEventListener('resize', () => fit(), { signal: events.signal })
    events.signal.addEventListener('abort', () => watcher.disconnect())
  }
  find('lb-callout').addEventListener('click', e => {
    if (e.target.closest('#lb-name')) onName?.()
  }, { signal: events.signal })
  media.addEventListener('change', () => {
    paintControls()
    if (currentData) { find('lb-sections').innerHTML = render(currentData); fit() }
  }, { signal: events.signal })
  // Coming back to the page after a while shows the board as it is now.
  document.addEventListener('visibilitychange', () => {
    if (!document.hidden && currentData && Date.now() - currentAt > 60_000 && root.isConnected && !root.closest('[hidden]')) paint()
  }, { signal: events.signal })
  // A name taken, an account linked or left: the viewer's rows have changed.
  for (const type of ['verimots-auth', 'verimots-signed-out']) {
    document.addEventListener(type, () => { forgetBoards(); if (!root.closest('[hidden]')) paint({ force: true }) }, { signal: events.signal })
  }
  if (onPlay) root.addEventListener('click', e => {
    const link = e.target.closest('a[href]')
    if (!link) return
    const url = new URL(link.href, location.href)
    if (url.origin !== location.origin || url.pathname !== '/') return
    e.preventDefault()
    onPlay({ view: url.searchParams.get('vue'), play: url.searchParams.get('play'), lang: url.searchParams.get('lang') })
  }, { signal: events.signal })
  const ready = paint()
  return {
    ready,
    refresh: () => paint(),
    reload: () => paint({ force: true }),
    dispose() {
      request++
      controller?.abort()
      clearTimeout(deadline)
      events.abort()
    },
  }
}

// Importing from app.js only exposes the mount function; a direct page visit
// initializes its own board and owns its URL, title and standalone navigation.
if (typeof document !== 'undefined' && document.body.classList.contains('leaderboard-page')) {
  // The name dialog (and the session code behind it) loads only when asked for.
  // Reading the board asks nothing of a visitor, so this one can be closed.
  mountLeaderboard(document.querySelector('main'), {
    standalone: true,
    onName: async () => {
      const { openNameDialog } = await import('./player.js?v=167')
      openNameDialog({ mode: 'gate', lang: document.documentElement.lang, dismissable: true })
    },
  })
}
