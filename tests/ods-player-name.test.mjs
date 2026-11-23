// Player names (12 Nov 2026): a player is a name of its own choosing, or a
// Google account. POST /api/auth/pseudo names the session's player or creates
// one. Numbered guests ("user100001") from older clients stay on the boards
// for now; ODS9_HIDE_UNNAMED leaves them out until they choose a name.
import test, { after } from 'node:test'
import assert from 'node:assert/strict'
import { mkdtemp, readFile, rm } from 'node:fs/promises'
import { tmpdir } from 'node:os'
import { join } from 'node:path'
import {
  handleOdsGame, resetGameStatsForTests, seedUserForTests, seedLeaderboardForTests,
  sessionCookieForTests, mergeGoogleUserForTests, adoptGuestForTests, isoWeekTrailId,
  cleanPseudo, foldPseudo, PSEUDO_MAX, hideUnnamedForTests,
} from '../scripts/ods-game.mjs'

const dir = await mkdtemp(join(tmpdir(), 'ods-name-'))
after(() => rm(dir, { recursive: true, force: true }))
let fixture = 0
let authFile

function reset() {
  const prefix = join(dir, String(++fixture))
  authFile = `${prefix}-auth.json`
  resetGameStatsForTests(`${prefix}-stats.json`, `${prefix}-salt`, `${prefix}-boards.json`, authFile)
}

async function request(method, path, cookie = null, body = null, headers = {}) {
  let status, payload, responseHeaders
  const req = {
    method,
    headers: { ...(cookie ? { cookie } : {}), ...headers },
    socket: { remoteAddress: headers.ip || '203.0.113.7' },
    async *[Symbol.asyncIterator]() {
      if (body !== null) yield Buffer.from(JSON.stringify(body))
    },
  }
  const res = {
    writeHead(code, out) { status = code; responseHeaders = out },
    end(raw) { payload = raw ? JSON.parse(raw) : null },
  }
  const json = (target, code, data, out = {}) => {
    target.writeHead(code, out)
    target.end(JSON.stringify(data))
  }
  assert.equal(await handleOdsGame(req, res, new URL(path, 'http://localhost'), { json }), true)
  return { status, body: payload, headers: responseHeaders || {} }
}

const cookieOf = (response) => 'ods9_session=' + response.body.sessionToken
const check = (name, cookie = null) => request('GET', `/api/auth/pseudo?name=${encodeURIComponent(name)}`, cookie)
const choose = (pseudo, cookie = null, extra = {}) => request('POST', '/api/auth/pseudo', cookie, { pseudo, ...extra })
const board = (query, cookie = null) => request('GET', `/api/game/board?${query}`, cookie)
const names = (response) => response.body.top.map((row) => row.pseudo)

test('a name is 3 to 20 Latin letters, digits and plain separators, shown as typed', () => {
  assert.deepEqual(cleanPseudo('  Éloïse   B. 2 '), { ok: true, pseudo: 'Éloïse B. 2' })
  assert.deepEqual(cleanPseudo('Jean-Paul'), { ok: true, pseudo: 'Jean-Paul' })
  assert.deepEqual(cleanPseudo('L’Anagramme'), { ok: true, pseudo: "L'Anagramme" })
  assert.deepEqual(cleanPseudo('COL·LEGI'), { ok: true, pseudo: 'COL·LEGI' })
  assert.deepEqual(cleanPseudo('Niño_7'), { ok: true, pseudo: 'Niño_7' })
  assert.equal(cleanPseudo('x'.repeat(PSEUDO_MAX)).ok, true)
  for (const [raw, reason] of [
    ['', 'empty'], ['   ', 'empty'], [null, 'empty'], [42, 'empty'],
    ['ab', 'short'], ['x'.repeat(PSEUDO_MAX + 1), 'long'],
    ['Zoé 😀', 'chars'], ['<b>Zoe</b>', 'chars'], ['a@b.fr', 'chars'], ['-Zoe', 'chars'], ['Zoe.', 'chars'],
    ['Аlice', 'chars'], // Cyrillic А
    ['12345', 'letters'], ['a..', 'chars'], ['1 2 3', 'letters'],
  ]) {
    assert.deepEqual(cleanPseudo(raw), { ok: false, error: 'invalid_pseudo', reason }, JSON.stringify(raw))
  }
  // Invisible characters cannot make a second "Zoe".
  assert.equal(cleanPseudo('Zo​e‮').pseudo, 'Zoe')
})

test('names that read as the app, an unnamed player or an insult are refused', () => {
  for (const raw of ['user100001', 'User 42', 'USER', 'Anonyme', 'anonymous', 'Admin', 'Administrateur', 'Verimots', 'verimots-team', 'Joueur', 'Player 1', 'Google', 'Putain2000', 'M3rde', 'la pute', 'fdp']) {
    assert.deepEqual(cleanPseudo(raw), { ok: false, error: 'pseudo_reserved' }, raw)
  }
  // Ordinary words that merely contain a short rude one stay available.
  for (const raw of ['Dispute', 'Computadora', 'Unique', 'Habite', 'Réputé', 'Lettré', 'Usera', 'Testarossa', 'Joueur de mots']) {
    assert.equal(cleanPseudo(raw).ok, true, raw)
  }
})

test('one spelling per name: case, accents and separators do not make another player', () => {
  assert.equal(foldPseudo('Éloïse B.'), 'eloiseb')
  assert.equal(foldPseudo('eloise_b'), 'eloiseb')
  assert.equal(foldPseudo('ELOISE-B'), 'eloiseb')
  assert.notEqual(foldPseudo('Eloise C'), 'eloiseb')
})

test('choosing a name on a new device creates the player and its session', async () => {
  reset()
  const free = await check('Lettrée')
  assert.deepEqual(free.body, { ok: true, available: true, pseudo: 'Lettrée' })
  assert.equal(free.headers['Cache-Control'], 'no-store')

  const created = await choose('  Lettrée ')
  assert.equal(created.status, 200)
  assert.equal(created.body.user.name, 'Lettrée')
  assert.equal(created.body.user.guest, true)
  assert.equal(created.body.user.needsName, false)
  assert.ok(created.body.user.sub.startsWith('guest:'))
  assert.match(created.headers['Set-Cookie'], /^ods9_session=[^;]+; HttpOnly; Path=\/; Max-Age=2592000; SameSite=Lax/)
  const cookie = cookieOf(created)

  const me = await request('GET', '/api/auth/me', cookie)
  assert.equal(me.body.user.name, 'Lettrée')
  assert.equal(me.body.user.needsName, false)

  // No numbered name was spent on this player.
  const stored = JSON.parse(await readFile(authFile, 'utf8'))
  assert.equal(stored.guestSeq, undefined)
  assert.equal(stored.users[created.body.user.sub].named, true)

  // The same name again from the same device is not a change, and costs nothing.
  const same = await choose('Lettrée', cookie)
  assert.equal(same.status, 200)
  assert.equal(same.body.sessionToken, undefined)
})

test('a taken name is refused in any spelling, with free names close to it', async () => {
  reset()
  const first = await choose('Éloïse B')
  const cookie = cookieOf(first)
  for (const raw of ['Éloïse B', 'eloise b', 'ELOISE-B', 'Eloise.B', 'eloiseb']) {
    const refused = await choose(raw)
    assert.equal(refused.status, 409, raw)
    assert.equal(refused.body.error, 'pseudo_taken')
    assert.equal(refused.headers['Set-Cookie'], undefined, 'no session for a refused name')
    assert.ok(refused.body.suggestions.length >= 1)
    for (const suggestion of refused.body.suggestions) {
      assert.equal(cleanPseudo(suggestion).ok, true, suggestion)
      assert.equal((await check(suggestion)).body.available, true, suggestion)
    }
  }
  const taken = await check('eloise-b')
  assert.equal(taken.body.available, false)
  assert.equal(taken.body.error, 'pseudo_taken')
  // The owner may respell its own name.
  assert.equal((await check('ELOISE B', cookie)).body.available, true)
  const respelt = await choose('Eloise B', cookie)
  assert.equal(respelt.status, 200)
  assert.equal(respelt.body.user.name, 'Eloise B')
  // A Google account's name is taken too.
  await mergeGoogleUserForTests('google-1', 'Ada Lovelace', '')
  assert.equal((await choose('ada lovelace')).status, 409)
  // A name too long to take a number still gets valid suggestions.
  await choose('x'.repeat(PSEUDO_MAX))
  const long = await choose('X'.repeat(PSEUDO_MAX))
  assert.equal(long.status, 409)
  for (const suggestion of long.body.suggestions) assert.ok([...suggestion].length <= PSEUDO_MAX)
})

test('an invalid name says why and creates nothing', async () => {
  reset()
  for (const [raw, error, reason] of [['ab', 'invalid_pseudo', 'short'], ['Zoé 😀', 'invalid_pseudo', 'chars'], ['user123456', 'pseudo_reserved', undefined]]) {
    const refused = await choose(raw)
    assert.equal(refused.status, 400)
    assert.equal(refused.body.error, error)
    assert.equal(refused.body.reason, reason)
    const checked = await check(raw)
    assert.equal(checked.status, 200)
    assert.equal(checked.body.available, false)
    assert.equal(checked.body.error, error)
  }
  await assert.rejects(readFile(authFile, 'utf8'), { code: 'ENOENT' })
  assert.equal((await request('POST', '/api/auth/pseudo', null, null)).status, 400)
  assert.equal((await request('DELETE', '/api/auth/pseudo')).status, 405)
})

test('numbered guests keep their rows for now, and take the name they choose', async () => {
  reset()
  const guest = await request('POST', '/api/auth/guest')
  const cookie = cookieOf(guest)
  const sub = guest.body.user.sub
  seedUserForTests('google-ada', { name: 'Ada' })
  for (const id of ['g1', 'g2']) await request('POST', '/api/game/activity', cookie, { id, category: 'checks', lang: 'fr', word: id === 'g2' ? 'CHIEN' : 'CHAT' })
  await request('POST', '/api/game/activity', sessionCookieForTests('google-ada'), { id: 'a1', category: 'checks', lang: 'fr', word: 'CHAT' })
  const week = isoWeekTrailId(new Date(), 'fr')
  seedLeaderboardForTests(week, [{ sub, pseudo: guest.body.user.name, plays: 3, sumPercent: 240, percent: 80, word: 'CHAT', pts: 9, timestamp: new Date().toISOString() }])
  for (const query of ['lang=fr', 'lang=any&scope=all', 'category=checks&lang=fr&scope=7d', 'category=combined&lang=any&scope=30d']) {
    const anonymous = await board(query)
    assert.ok(names(anonymous).includes(guest.body.user.name), `${query}: the numbered row is published`)
    assert.equal(anonymous.body.viewer, 'none', query)
    const own = await board(query, cookie)
    assert.equal(own.body.me.pseudo, guest.body.user.name, query)
    assert.equal(own.body.viewer, 'unnamed', `${query}: its client knows a name is still to be chosen`)
    assert.equal(own.body.needsName, undefined, query)
    assert.equal((await board(query, sessionCookieForTests('google-ada'))).body.viewer, 'named', query)
  }
  assert.equal((await choose('Bingo Bob', cookie)).status, 200)
  for (const query of ['lang=fr', 'lang=any&scope=all', 'category=checks&lang=fr&scope=7d', 'category=combined&lang=any&scope=30d']) {
    const own = await board(query, cookie)
    assert.equal(own.body.me.pseudo, 'Bingo Bob', query)
    assert.equal(own.body.viewer, 'named', query)
    assert.ok(!JSON.stringify(own.body).includes(guest.body.user.name), `${query}: the number is gone`)
  }
})

test('with ODS9_HIDE_UNNAMED, numbered guests stay off every board until they choose a name, then appear with their counts', async () => {
  reset()
  hideUnnamedForTests(true)
  const guest = await request('POST', '/api/auth/guest')
  assert.match(guest.body.user.name, /^user1\d{5}$/)
  assert.equal(guest.body.user.needsName, true)
  const cookie = cookieOf(guest)
  const sub = guest.body.user.sub
  seedUserForTests('google-ada', { name: 'Ada' })
  const adaCookie = sessionCookieForTests('google-ada')

  for (const [who, id] of [[cookie, 'g1'], [cookie, 'g2'], [adaCookie, 'a1']]) {
    const sent = await request('POST', '/api/game/activity', who, { id, category: 'checks', lang: 'fr', word: id === 'g2' ? 'CHIEN' : 'CHAT' })
    assert.equal(sent.status, 200, 'an unnamed guest still plays and is counted')
  }
  const week = isoWeekTrailId(new Date(), 'fr')
  const now = new Date().toISOString()
  const today = new Intl.DateTimeFormat('en-CA', { timeZone: 'Europe/Paris' }).format(new Date())
  const games = { plays: 3, sumPercent: 240, percent: 80, word: 'CHAT', pts: 9, timestamp: now }
  seedLeaderboardForTests(week, [
    { sub, pseudo: guest.body.user.name, ...games, days: { [today]: games } },
    { sub: 'google-ada', pseudo: 'Ada', plays: 1, sumPercent: 50, percent: 50, word: 'CHIEN', pts: 8, timestamp: now },
  ])

  const queries = [
    'lang=fr', 'lang=any', 'lang=fr&scope=day', 'lang=any&scope=day', 'lang=fr&scope=all', 'lang=any&scope=all',
    'lang=fr&scope=7d', 'lang=any&scope=30d', 'category=checks&lang=fr&scope=7d', 'category=checks&lang=any&scope=all',
    'category=combined&lang=any&scope=30d', 'category=combined&lang=fr&scope=day',
  ]
  for (const query of queries) {
    const anonymous = await board(query)
    assert.deepEqual(names(anonymous), ['Ada'], query)
    assert.equal(anonymous.body.total, 1, query)
    assert.equal(anonymous.body.top[0].rank, 1, query)
    assert.equal(anonymous.body.needsName, undefined, query)
    const own = await board(query, cookie)
    assert.deepEqual(names(own), ['Ada'], query)
    assert.equal(own.body.me, null, query)
    assert.equal(own.body.needsName, true, `${query}: the guest's client is told why it is missing`)
    assert.equal((await board(query, adaCookie)).body.needsName, undefined, query)
  }

  const named = await choose('Bingo Bob', cookie)
  assert.equal(named.status, 200)
  assert.equal(named.body.user.sub, sub, 'the same player, now named')
  assert.equal(named.body.user.needsName, false)
  assert.equal(named.body.sessionToken, undefined, 'the session it already has stays')
  assert.equal(named.body.user.stats.checks, 2, 'what it played before follows')

  for (const query of queries) {
    const own = await board(query, cookie)
    assert.deepEqual(names(own).sort(), ['Ada', 'Bingo Bob'], query)
    assert.equal(own.body.me.pseudo, 'Bingo Bob', query)
    assert.equal(own.body.needsName, undefined, query)
    assert.ok(!JSON.stringify(own.body).includes(guest.body.user.name), `${query}: the numbered name is gone`)
  }
  assert.equal((await board('lang=fr', cookie)).body.me.rank, 1, 'ranked by its earlier games')
  assert.equal((await board('category=checks&lang=fr&scope=all', cookie)).body.me.count, 2)
})

test('a Google account can take a display name, and keeps it at the next sign-in', async () => {
  reset()
  await mergeGoogleUserForTests('google-9', 'Paul Dupont', 'https://example.test/p.png')
  const cookie = sessionCookieForTests('google-9')
  const week = isoWeekTrailId(new Date(), 'fr')
  seedLeaderboardForTests(week, [{ sub: 'google-9', pseudo: 'Paul Dupont', plays: 1, sumPercent: 70, percent: 70, word: 'CHAT', pts: 9, timestamp: new Date().toISOString() }])
  const before = await request('GET', '/api/auth/me', cookie)
  assert.equal(before.body.user.needsName, false, 'a Google account is never asked')

  const renamed = await choose('Polo', cookie)
  assert.equal(renamed.status, 200)
  assert.equal(renamed.body.user.name, 'Polo')
  assert.equal(renamed.body.user.guest, false)
  assert.equal(renamed.body.user.picture, 'https://example.test/p.png')
  assert.deepEqual(names(await board('lang=fr')), ['Polo'], 'earlier rows carry the new name')

  await mergeGoogleUserForTests('google-9', 'Paul Dupont', 'https://example.test/p2.png')
  const after = await request('GET', '/api/auth/me', cookie)
  assert.equal(after.body.user.name, 'Polo')
  assert.equal(after.body.user.picture, 'https://example.test/p2.png')
  assert.equal((await check('paul dupont')).body.available, true, 'the Google name is free again')
})

test('a name chosen as a guest follows the player into a Google account', async () => {
  reset()
  const guest = await choose('Tirage 7')
  const guestSub = guest.body.user.sub
  const week = isoWeekTrailId(new Date(), 'fr')
  const now = new Date().toISOString()
  seedLeaderboardForTests(week, [
    { sub: guestSub, pseudo: 'Tirage 7', plays: 2, sumPercent: 120, percent: 60, word: 'CHAT', pts: 9, timestamp: now },
    { sub: 'google-5', pseudo: 'Marie Curie', plays: 1, sumPercent: 30, percent: 30, word: 'CHIEN', pts: 8, timestamp: now },
  ])
  await mergeGoogleUserForTests('google-5', 'Marie Curie', '')
  assert.equal(await adoptGuestForTests(guestSub, 'google-5', 'Marie Curie'), true)
  const cookie = sessionCookieForTests('google-5')
  const me = await request('GET', '/api/auth/me', cookie)
  assert.equal(me.body.user.name, 'Tirage 7')
  assert.equal(me.body.user.guest, false)
  const merged = await board('lang=fr', cookie)
  assert.deepEqual(names(merged), ['Tirage 7'], 'one row, under the chosen name')
  assert.equal(merged.body.me.plays, 3)
  assert.equal((await check('Tirage 7')).body.available, false)
  assert.equal((await check('Tirage 7', cookie)).body.available, true)

  // An account that already chose its own name keeps it.
  const other = await choose('Voyelle')
  await mergeGoogleUserForTests('google-6', 'Jean Valjean', '')
  await choose('Monsieur M', sessionCookieForTests('google-6'))
  assert.equal(await adoptGuestForTests(other.body.user.sub, 'google-6', 'Jean Valjean'), true)
  assert.equal((await request('GET', '/api/auth/me', sessionCookieForTests('google-6'))).body.user.name, 'Monsieur M')
  assert.equal((await check('Voyelle')).body.available, true, 'the retired guest frees its name')
})

test('a delayed name change cannot land on another player, and both actions are rate limited', async () => {
  reset()
  const alice = await choose('Alice A')
  const bob = await choose('Bob B')
  const refused = await choose('Mallory', cookieOf(bob), { owner: alice.body.user.sub })
  assert.equal(refused.status, 409)
  assert.equal(refused.body.error, 'session_changed')
  assert.equal((await request('GET', '/api/auth/me', cookieOf(bob))).body.user.name, 'Bob B')
  // With no session, a request that names an owner is stale too.
  assert.equal((await choose('Mallory', null, { owner: alice.body.user.sub })).status, 409)

  // Six renames an hour per player.
  for (let i = 1; i <= 6; i++) assert.equal((await choose(`Bob B${i}`, cookieOf(bob))).status, 200, `rename ${i}`)
  const limited = await choose('Bob B7', cookieOf(bob))
  assert.equal(limited.status, 429)
  assert.equal(limited.headers['Retry-After'], '600')
  // Eight new players per address in ten minutes (two were made above).
  for (let i = 1; i <= 6; i++) assert.equal((await choose(`Nouveau ${i}`)).status, 200, `player ${i}`)
  assert.equal((await choose('Nouveau 7')).status, 429)
  assert.equal((await choose('Ailleurs', null, { })).status, 429)
  assert.equal((await request('POST', '/api/auth/pseudo', null, { pseudo: 'Ailleurs' }, { ip: '198.51.100.9' })).status, 200, 'another address is not held back')
  // A refused name does not use up an attempt.
  reset()
  for (let i = 0; i < 12; i++) assert.equal((await choose('ab')).status, 400)
  assert.equal((await choose('Encore là')).status, 200)
})

test('a cross-site page cannot name or rename a player', async () => {
  reset()
  const blocked = await request('POST', '/api/auth/pseudo', null, { pseudo: 'Intrus' }, { origin: 'https://evil.example', host: 's.hackdict.com' })
  assert.equal(blocked.status, 403)
  assert.equal(blocked.body.error, 'cross_origin_request')
  const allowed = await request('POST', '/api/auth/pseudo', null, { pseudo: 'Maison' }, { origin: 'https://s.hackdict.com', host: 's.hackdict.com' })
  assert.equal(allowed.status, 200)
})
