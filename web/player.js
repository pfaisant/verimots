// The player's name: one dialog, used by the app and by the standalone board.
//   gate    — a device with no named player (first visit, or a "userNNNNNN"
//             guest from before 12 Nov 2026) that starts a game: a name, or a
//             Google sign-in, is what puts a player on the boards. Checking a
//             word, the rack, the lists and the boards never ask for one.
//   account — opened from the header: rename, link Google, sign out.
// Strings live here (as in leaderboard.js) so the page that only shows the
// board does not load the app's dictionary of strings.
import { tileSpec } from './tiles.js?v=166'
import { checkPseudo, choosePseudo, checkSession, getCurrentUser, needsPlayerName, initGoogleSignIn, handleGoogleCallback, logout } from './competitive.js?v=166'

export const PSEUDO_MIN = 3
export const PSEUDO_MAX = 20
const GOOGLE_CLIENT = '617674779621-vu2iv3rjfcs08nrf5m6apn2ivnh9rim7.apps.googleusercontent.com'

const COPY = {
  fr: {
    gate_title: 'Choisissez votre nom de joueur',
    gate_lead: 'C’est le nom affiché au classement. Ni e‑mail ni mot de passe.',
    waiting: (n) => (n === 1 ? 'Votre activité déjà jouée apparaîtra sous ce nom.' : `Vos ${n} activités déjà jouées apparaîtront sous ce nom.`),
    account_title: 'Votre nom de joueur',
    account_lead: 'Il est affiché au classement. Vous pouvez le changer ici.',
    label: 'Nom de joueur', placeholder: 'Ex. Lettré42',
    rules: '3 à 20 caractères : lettres, chiffres, espaces.',
    dice: 'Proposer un nom', checking: 'Vérification…', available: 'Disponible',
    taken: 'Ce nom est déjà pris.', tryone: 'Essayez :',
    short: 'Encore un peu : 3 caractères au moins.', long: '20 caractères au plus.',
    chars: 'Lettres, chiffres, espaces et . _ - ’ seulement, sans signe au début ni à la fin.',
    letters: 'Ajoutez au moins une lettre.',
    reserved: 'Ce nom n’est pas disponible. Choisissez-en un autre.',
    too_many: 'Trop d’essais. Réessayez dans quelques minutes.',
    network: 'Serveur injoignable. Vérifiez la connexion, puis réessayez.',
    start: 'Jouer', save: 'Enregistrer', saving: 'Un instant…', later: 'Continuer hors ligne',
    or: 'ou',
    google_gate: 'Avec Google, vos progrès vous suivent sur tous vos appareils.',
    google_link: 'Connectez-vous avec Google pour retrouver votre nom et vos progrès sur tous vos appareils.',
    google_on: 'Connecté avec Google : vos progrès vous suivent sur tous vos appareils.',
    google_failed: 'Connexion Google indisponible pour le moment.', retry: 'Réessayer',
    signing: 'Connexion…', sign_out: 'Se déconnecter', sign_out_failed: 'Déconnexion impossible. Réessayez.',
    fine: 'Préférez un pseudonyme à votre nom complet. Il se change à tout moment depuis l’icône de compte.',
    privacy: 'Confidentialité', privacy_href: '/confidentialite.html', close: 'Fermer',
    names: [['Joker', 'Bingo', 'Tirage', 'Voyelle', 'Chevalet', 'Anagramme', 'Lexique', 'Pioche', 'Lettre', 'Consonne'], ['Malin', 'Agile', 'Rapide', 'Zen', 'Futé', 'Tenace', 'Vif', 'Joueur', 'Curieux', 'Brillant']],
  },
  en: {
    gate_title: 'Choose your player name',
    gate_lead: 'It is the name shown on the leaderboard. No email, no password.',
    waiting: (n) => (n === 1 ? 'The activity you already played will appear under this name.' : `The ${n} activities you already played will appear under this name.`),
    account_title: 'Your player name',
    account_lead: 'It is shown on the leaderboard. You can change it here.',
    label: 'Player name', placeholder: 'E.g. WordWise42',
    rules: '3 to 20 characters: letters, digits, spaces.',
    dice: 'Suggest a name', checking: 'Checking…', available: 'Available',
    taken: 'That name is already taken.', tryone: 'Try:',
    short: 'A little more: at least 3 characters.', long: '20 characters at most.',
    chars: 'Letters, digits, spaces and . _ - ’ only, with no sign at either end.',
    letters: 'Add at least one letter.',
    reserved: 'That name is not available. Choose another one.',
    too_many: 'Too many attempts. Try again in a few minutes.',
    network: 'The server cannot be reached. Check your connection, then try again.',
    start: 'Start playing', save: 'Save', saving: 'One moment…', later: 'Continue offline',
    or: 'or',
    google_gate: 'With Google, your progress follows you to every device.',
    google_link: 'Sign in with Google to find your name and progress on every device.',
    google_on: 'Signed in with Google: your progress follows you to every device.',
    google_failed: 'Google sign-in is unavailable right now.', retry: 'Try again',
    signing: 'Signing in…', sign_out: 'Sign out', sign_out_failed: 'Could not sign out. Try again.',
    fine: 'A nickname is better than your full name. Change it at any time from the account icon.',
    privacy: 'Privacy', privacy_href: '/privacy.html', close: 'Close',
    names: [['Joker', 'Bingo', 'Rack', 'Vowel', 'Anagram', 'Lexicon', 'Letter', 'Tile', 'Word', 'Riddle'], ['Swift', 'Clever', 'Bold', 'Zen', 'Sharp', 'Lucky', 'Witty', 'Bright', 'Keen', 'Nimble']],
  },
  es: {
    gate_title: 'Elige tu nombre de jugador',
    gate_lead: 'Es el nombre que aparece en la clasificación. Sin correo ni contraseña.',
    waiting: (n) => (n === 1 ? 'La actividad que ya jugaste aparecerá con este nombre.' : `Las ${n} actividades que ya jugaste aparecerán con este nombre.`),
    account_title: 'Tu nombre de jugador',
    account_lead: 'Aparece en la clasificación. Puedes cambiarlo aquí.',
    label: 'Nombre de jugador', placeholder: 'P. ej. Letrado42',
    rules: 'De 3 a 20 caracteres: letras, cifras, espacios.',
    dice: 'Proponer un nombre', checking: 'Comprobando…', available: 'Disponible',
    taken: 'Ese nombre ya está en uso.', tryone: 'Prueba:',
    short: 'Un poco más: 3 caracteres como mínimo.', long: '20 caracteres como máximo.',
    chars: 'Solo letras, cifras, espacios y . _ - ’, sin signos al principio ni al final.',
    letters: 'Añade al menos una letra.',
    reserved: 'Ese nombre no está disponible. Elige otro.',
    too_many: 'Demasiados intentos. Vuelve a probar en unos minutos.',
    network: 'No se puede conectar con el servidor. Revisa la conexión y vuelve a intentarlo.',
    start: 'Jugar', save: 'Guardar', saving: 'Un momento…', later: 'Seguir sin conexión',
    or: 'o',
    google_gate: 'Con Google, tu progreso te sigue en todos tus dispositivos.',
    google_link: 'Inicia sesión con Google para recuperar tu nombre y tu progreso en todos tus dispositivos.',
    google_on: 'Sesión iniciada con Google: tu progreso te sigue en todos tus dispositivos.',
    google_failed: 'El inicio de sesión con Google no está disponible ahora.', retry: 'Reintentar',
    signing: 'Conectando…', sign_out: 'Cerrar sesión', sign_out_failed: 'No se pudo cerrar la sesión. Inténtalo de nuevo.',
    fine: 'Mejor un apodo que tu nombre completo. Puedes cambiarlo cuando quieras desde el icono de cuenta.',
    privacy: 'Privacidad', privacy_href: '/privacidad.html', close: 'Cerrar',
    names: [['Comodín', 'Bingo', 'Atril', 'Vocal', 'Anagrama', 'Léxico', 'Letra', 'Ficha', 'Palabra', 'Acertijo'], ['Veloz', 'Astuto', 'Audaz', 'Zen', 'Agudo', 'Tenaz', 'Vivo', 'Ágil', 'Curioso', 'Brillante']],
  },
  ca: {
    gate_title: 'Tria el teu nom de jugador',
    gate_lead: 'És el nom que surt a la classificació. Sense correu ni contrasenya.',
    waiting: (n) => (n === 1 ? 'L’activitat que ja has jugat sortirà amb aquest nom.' : `Les ${n} activitats que ja has jugat sortiran amb aquest nom.`),
    account_title: 'El teu nom de jugador',
    account_lead: 'Surt a la classificació. El pots canviar aquí.',
    label: 'Nom de jugador', placeholder: 'P. ex. Lletrat42',
    rules: 'De 3 a 20 caràcters: lletres, xifres, espais.',
    dice: 'Proposa un nom', checking: 'Comprovant…', available: 'Disponible',
    taken: 'Aquest nom ja està agafat.', tryone: 'Prova:',
    short: 'Una mica més: 3 caràcters com a mínim.', long: '20 caràcters com a màxim.',
    chars: 'Només lletres, xifres, espais i . _ - ’, sense signes al principi ni al final.',
    letters: 'Afegeix almenys una lletra.',
    reserved: 'Aquest nom no està disponible. Tria’n un altre.',
    too_many: 'Massa intents. Torna-ho a provar d’aquí a uns minuts.',
    network: 'No es pot connectar amb el servidor. Revisa la connexió i torna-ho a provar.',
    start: 'Juga', save: 'Desa', saving: 'Un moment…', later: 'Continua sense connexió',
    or: 'o',
    google_gate: 'Amb Google, el teu progrés et segueix a tots els dispositius.',
    google_link: 'Inicia la sessió amb Google per recuperar el nom i el progrés a tots els dispositius.',
    google_on: 'Sessió iniciada amb Google: el teu progrés et segueix a tots els dispositius.',
    google_failed: 'L’inici de sessió amb Google no està disponible ara.', retry: 'Torna-ho a provar',
    signing: 'Connectant…', sign_out: 'Tanca la sessió', sign_out_failed: 'No s’ha pogut tancar la sessió. Torna-ho a provar.',
    fine: 'Millor un sobrenom que el nom complet. El pots canviar quan vulguis des de la icona de compte.',
    privacy: 'Privadesa', privacy_href: '/privadesa.html', close: 'Tanca',
    names: [['Comodí', 'Bingo', 'Faristol', 'Vocal', 'Anagrama', 'Lèxic', 'Lletra', 'Fitxa', 'Paraula', 'Enigma'], ['Veloç', 'Astut', 'Audaç', 'Zen', 'Agut', 'Tenaç', 'Viu', 'Àgil', 'Curiós', 'Brillant']],
  },
}

const esc = (s) => String(s ?? '').replace(/[&<>"']/g, (c) => ({ '&': '&amp;', '<': '&lt;', '>': '&gt;', '"': '&quot;', "'": '&#39;' })[c])

export function playerCopy(lang) {
  return COPY[lang] || COPY.fr
}

// The same answers as the server's cleanPseudo, so a name it would refuse is
// explained while typing. The server stays the judge (reserved, taken).
export function tidyPseudo(raw) {
  return String(raw ?? '').normalize('NFC').replace(/[‘’ʼ]/g, "'").replace(/[\p{Cc}\p{Cf}]/gu, '').replace(/\s+/gu, ' ').trim()
}

export function pseudoProblem(raw) {
  const pseudo = tidyPseudo(raw)
  const length = [...pseudo].length
  if (!length) return 'empty'
  if (length < PSEUDO_MIN) return 'short'
  if (length > PSEUDO_MAX) return 'long'
  if (!/^[\p{Script=Latin}\p{Nd}](?:[\p{Script=Latin}\p{Nd} ._'·-]*[\p{Script=Latin}\p{Nd}])?$/u.test(pseudo)) return 'chars'
  if (!/\p{L}/u.test(pseudo)) return 'letters'
  return ''
}

// A player's tile: the first letter of the name with its value in the rack of
// the given language. Board rows and the dialog share it.
export function nameTile(name, lang = 'fr') {
  const first = [...String(name ?? '').normalize('NFD').replace(/\p{M}/gu, '').toUpperCase()].find((ch) => /[A-Z0-9]/.test(ch)) || ''
  const value = first ? tileSpec(lang === 'any' ? 'fr' : lang).values[first] : undefined
  return { letter: first || '?', points: Number.isFinite(value) ? value : '' }
}

export function nameTileHtml(name, lang, cls = '') {
  const tile = nameTile(name, lang)
  return `<span class="name-tile${cls ? ` ${cls}` : ''}" aria-hidden="true">${esc(tile.letter)}<small>${esc(tile.points)}</small></span>`
}

// A name nobody is likely to hold: a word of the game, a trait, two digits.
export function proposeName(lang, random = Math.random) {
  const [things, traits] = playerCopy(lang).names
  const pick = (list) => list[Math.floor(random() * list.length)]
  for (let i = 0; i < 20; i++) {
    const name = `${pick(things)}${pick(traits)}${10 + Math.floor(random() * 90)}`
    if (!pseudoProblem(name)) return name
  }
  return `${things[0]}${10 + Math.floor(random() * 90)}`
}

let open = null

// Opens the dialog (one at a time). Resolves `done` with the named user, or
// null when it is closed without a change. A gate has no way out unless
// `dismissable` (the standalone board, where naming oneself is an offer).
export function openNameDialog({ mode = 'gate', lang = 'fr', dismissable = false, onAuth } = {}) {
  if (open) {
    // A gate may replace an account dialog (after signing out), never the reverse.
    if (open.mode === mode || mode === 'account') return open
    open.close(null)
  }
  const t = playerCopy(lang)
  const gate = mode === 'gate'
  const forced = gate && !dismissable
  const user = getCurrentUser()
  const linked = !!user && !user.guest
  const stats = user?.stats || {}
  const waiting = gate && user?.needsName
    ? (Number(stats.checks) || 0) + (Number(stats.findWords) || 0) + (Number(stats.trainingWords) || 0) + (Number(stats.plays) || 0)
    : 0
  const dialog = document.createElement('dialog')
  dialog.className = 'pn'
  dialog.dataset.mode = mode
  dialog.setAttribute('aria-labelledby', 'pn-title')
  dialog.innerHTML = `<form class="pn-card" method="dialog" novalidate>
    ${forced ? '' : `<button type="button" class="pn-close" id="pn-close" aria-label="${esc(t.close)}"><svg viewBox="0 0 24 24" aria-hidden="true"><path d="m6 6 12 12M6 18 18 6" fill="none" stroke="currentColor" stroke-width="2" stroke-linecap="round"/></svg></button>`}
    <div class="pn-hero">
      <span class="name-tile pn-avatar" id="pn-avatar" aria-hidden="true">?<small></small></span>
      <div class="pn-heading">
        <h2 id="pn-title">${esc(gate ? t.gate_title : t.account_title)}</h2>
        <p class="pn-lead">${esc(gate ? t.gate_lead : t.account_lead)}</p>
      </div>
    </div>
    ${waiting > 0 ? `<p class="pn-waiting">${esc(t.waiting(waiting))}</p>` : ''}
    <label class="pn-label" for="pn-input">${esc(t.label)}</label>
    <div class="pn-field">
      <input id="pn-input" name="pseudo" type="text" inputmode="text" maxlength="${PSEUDO_MAX + 4}" autocomplete="nickname" autocapitalize="words" autocorrect="off" spellcheck="false" enterkeyhint="go" placeholder="${esc(t.placeholder)}" aria-describedby="pn-status" />
      <span class="pn-count" id="pn-count" aria-hidden="true">0/${PSEUDO_MAX}</span>
      <button type="button" class="pn-dice" id="pn-dice" aria-label="${esc(t.dice)}" title="${esc(t.dice)}"><svg viewBox="0 0 24 24" aria-hidden="true" fill="none" stroke="currentColor" stroke-width="1.8" stroke-linejoin="round"><rect x="4" y="4" width="16" height="16" rx="3.5"/><g fill="currentColor" stroke="none"><circle cx="8.6" cy="8.6" r="1.25"/><circle cx="15.4" cy="8.6" r="1.25"/><circle cx="12" cy="12" r="1.25"/><circle cx="8.6" cy="15.4" r="1.25"/><circle cx="15.4" cy="15.4" r="1.25"/></g></svg></button>
    </div>
    <p class="pn-status" id="pn-status" role="status" aria-live="polite">${esc(t.rules)}</p>
    <div class="pn-ideas" id="pn-ideas" hidden></div>
    <button type="submit" class="pn-submit" id="pn-submit" disabled>${esc(gate ? t.start : t.save)}</button>
    ${gate ? `<button type="button" class="pn-ghost pn-later" id="pn-later" hidden>${esc(t.later)}</button>` : ''}
    <div class="pn-google" id="pn-google">
      ${linked ? '' : `<p class="pn-or"><span>${esc(t.or)}</span></p>`}
      <div class="google-signin-area pn-google-btn" id="pn-google-btn"${linked ? ' hidden' : ''}></div>
      <p class="pn-google-lead" id="pn-google-lead">${esc(linked ? t.google_on : gate ? t.google_gate : t.google_link)}</p>
      <button type="button" class="pn-ghost" id="pn-google-retry" hidden>${esc(t.retry)}</button>
      ${linked ? `<button type="button" class="pn-ghost" id="pn-signout">${esc(t.sign_out)}</button>` : ''}
    </div>
    <p class="pn-fine">${esc(t.fine)} <a href="${esc(t.privacy_href)}" target="_blank" rel="noopener">${esc(t.privacy)}</a></p>
  </form>`
  document.body.append(dialog)
  const find = (id) => dialog.querySelector(`#${id}`)
  const input = find('pn-input')
  const status = find('pn-status')
  const submit = find('pn-submit')
  const ideas = find('pn-ideas')
  const events = new AbortController()
  const on = (target, type, fn) => target?.addEventListener(type, fn, { signal: events.signal })
  let settle
  const done = new Promise((resolve) => { settle = resolve })
  let ticket = 0
  let timer = 0
  let request = null
  let busy = false
  // The name the server last called free; only that one enables the button.
  let freeName = ''
  const current = !gate && user?.name ? user.name : ''

  function say(text, tone = '') {
    status.textContent = text
    status.dataset.tone = tone
    input.setAttribute('aria-invalid', tone === 'bad' ? 'true' : 'false')
  }
  function offer(list) {
    const names = (Array.isArray(list) ? list : []).filter((name) => typeof name === 'string' && !pseudoProblem(name)).slice(0, 3)
    ideas.hidden = !names.length
    ideas.innerHTML = names.length
      ? `<span>${esc(t.tryone)}</span>${names.map((name) => `<button type="button" data-name="${esc(name)}">${esc(name)}</button>`).join('')}`
      : ''
  }
  function paintTile() {
    const tile = nameTile(input.value, lang)
    const avatar = find('pn-avatar')
    avatar.firstChild.nodeValue = tile.letter
    avatar.querySelector('small').textContent = tile.points
    find('pn-count').textContent = `${[...tidyPseudo(input.value)].length}/${PSEUDO_MAX}`
  }
  function ready() {
    const name = tidyPseudo(input.value)
    submit.disabled = busy || !name || name !== freeName
  }
  function refuse(result) {
    freeName = ''
    if (result.error === 'pseudo_taken') { say(t.taken, 'bad'); offer(result.suggestions) }
    else if (result.error === 'pseudo_reserved') say(t.reserved, 'bad')
    else if (result.error === 'invalid_pseudo') say(t[result.reason] || t.chars, 'bad')
    else if (result.error === 'too_many') say(t.too_many, 'bad')
    else {
      say(t.network, 'bad')
      // The connection went after the gate opened: the checker works offline,
      // so let the player through. The gate returns with the server.
      if (result.error === 'network_error' && find('pn-later')) find('pn-later').hidden = false
    }
    ready()
  }
  // Explain a local problem at once, then ask the server after a pause.
  function review(immediate = false) {
    clearTimeout(timer)
    request?.abort()
    const mine = ++ticket
    paintTile()
    offer([])
    freeName = ''
    const name = tidyPseudo(input.value)
    const problem = pseudoProblem(name)
    if (problem === 'empty') { say(t.rules); ready(); return }
    if (problem && !(problem === 'short' && !immediate)) { say(t[problem], 'bad'); ready(); return }
    if (problem) { say(t.rules); ready(); return }
    if (name === current) { say(t.rules); ready(); return }
    say(t.checking)
    ready()
    timer = setTimeout(async () => {
      request = new AbortController()
      const result = await checkPseudo(name, { signal: request.signal, timeoutMs: 6000 })
      if (mine !== ticket) return
      if (result.ok && result.available) {
        freeName = name
        say(t.available, 'good')
        ready()
      } else if (result.ok) refuse(result)
      else {
        // The check is a courtesy: with no answer, let the player try to save.
        freeName = name
        say(result.error === 'too_many' ? t.rules : t.network, result.error === 'too_many' ? '' : 'bad')
        ready()
      }
    }, immediate ? 0 : 320)
  }
  function fill(name, focus = true) {
    input.value = name
    if (focus) input.focus()
    review(true)
  }
  function close(result) {
    if (open?.dialog !== dialog) return
    open = null
    clearTimeout(timer)
    request?.abort()
    ticket++
    events.abort()
    if (dialog.open) dialog.close()
    dialog.remove()
    document.documentElement.classList.remove('pn-open')
    settle(result || null)
  }
  async function save() {
    const name = tidyPseudo(input.value)
    if (busy || pseudoProblem(name)) { review(true); return }
    busy = true
    ticket++
    clearTimeout(timer)
    submit.textContent = t.saving
    ready()
    const result = await choosePseudo(name, { timeoutMs: 10000 })
    busy = false
    submit.textContent = gate ? t.start : t.save
    if (result.ok) {
      document.dispatchEvent(new CustomEvent('verimots-auth', { detail: result.user }))
      close(result.user)
      return
    }
    refuse(result)
    input.focus()
  }
  async function mountGoogle() {
    const box = find('pn-google-btn')
    const lead = find('pn-google-lead')
    const retry = find('pn-google-retry')
    if (!box || linked) return
    retry.hidden = true
    box.setAttribute('aria-busy', 'true')
    try {
      await initGoogleSignIn()
      if (open?.dialog !== dialog) return
      window.google.accounts.id.initialize({
        client_id: GOOGLE_CLIENT,
        callback: async (response) => {
          lead.textContent = t.signing
          const result = await handleGoogleCallback(response)
          if (result.ok) {
            onAuth?.(result.user)
            document.dispatchEvent(new CustomEvent('verimots-auth', { detail: result.user }))
            close(result.user)
            return
          }
          lead.textContent = t.google_failed
          retry.hidden = false
        },
      })
      box.innerHTML = ''
      window.google.accounts.id.renderButton(box, {
        theme: 'filled_black', shape: 'pill', size: 'large', text: gate ? 'continue_with' : 'signin_with', locale: lang,
        width: Math.min(320, Math.max(220, box.clientWidth || 280)),
      })
    } catch {
      if (open?.dialog !== dialog) return
      lead.textContent = t.google_failed
      retry.hidden = false
    } finally {
      box.setAttribute('aria-busy', 'false')
    }
  }

  on(input, 'input', () => review())
  on(dialog.querySelector('form'), 'submit', (event) => { event.preventDefault(); void save() })
  on(find('pn-dice'), 'click', () => fill(proposeName(lang)))
  on(ideas, 'click', (event) => {
    const name = event.target.closest('button[data-name]')?.dataset.name
    if (name) fill(name)
  })
  on(find('pn-google-retry'), 'click', () => {
    find('pn-google-lead').textContent = gate ? t.google_gate : t.google_link
    void mountGoogle()
  })
  on(find('pn-close'), 'click', () => close(null))
  on(find('pn-later'), 'click', () => close(null))
  on(find('pn-signout'), 'click', async (event) => {
    const button = event.currentTarget
    button.disabled = true
    const result = await logout()
    if (!result.ok) {
      button.disabled = false
      find('pn-google-lead').textContent = t.sign_out_failed
      return
    }
    document.dispatchEvent(new CustomEvent('verimots-signed-out'))
    close(null)
  })
  // Esc and a click outside close the account dialog; the gate stays.
  on(dialog, 'cancel', (event) => { event.preventDefault(); if (!forced) close(null) })
  on(dialog, 'click', (event) => { if (!forced && event.target === dialog) close(null) })
  // Another tab, or the app itself, may name this device meanwhile.
  on(document, 'verimots-session', () => { if (gate && !needsPlayerName()) close(getCurrentUser()) })

  open = { dialog, mode, done, close }
  document.documentElement.classList.add('pn-open')
  if (typeof dialog.showModal === 'function') dialog.showModal()
  else dialog.setAttribute('open', '')
  if (current) {
    input.value = current
    input.select()
  }
  paintTile()
  // On a phone the keyboard would hide Google's button: let the player choose.
  if (matchMedia('(hover: hover) and (pointer: fine)').matches) input.focus()
  void mountGoogle()
  return open
}

export function closeNameDialog() {
  open?.close(null)
}

// Keeps the gate in step with the session: shows it when the server knows no
// named player for this device and `wanted` says a name is needed now (a game
// is on screen). Closing it without a name calls `onDismiss`. `lang` is read
// at the moment the dialog opens.
export function watchPlayerName({ lang = () => 'fr', wanted = () => true, onAuth, onDismiss } = {}) {
  let asked = null
  const check = () => {
    if (!wanted() || !needsPlayerName()) return
    const dialog = openNameDialog({ mode: 'gate', lang: lang(), dismissable: !!onDismiss, onAuth })
    if (dialog === asked) return
    asked = dialog
    void dialog.done.then((user) => {
      if (asked === dialog) asked = null
      if (!user && needsPlayerName()) onDismiss?.()
    })
  }
  document.addEventListener('verimots-session', check)
  document.addEventListener('verimots-name-needed', check)
  document.addEventListener('verimots-signed-out', check)
  // Back online, or back on the tab: ask again if the first try had no answer.
  const retry = () => { if (!document.hidden && !getCurrentUser()) void checkSession().then(check) }
  window.addEventListener('online', retry)
  document.addEventListener('visibilitychange', retry)
  check()
  return check
}
