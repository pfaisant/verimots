import test from 'node:test'
import assert from 'node:assert/strict'
import { readFileSync } from 'node:fs'
import vm from 'node:vm'

const response = (status, data) => ({ status, ok: status < 400, json: async () => data })
function setup() {
  const events = [], calls = []
  const state = { reply: async () => response(200, { ok: true, user: { sub: 'alice', name: 'Alice' } }) }
  const context = vm.createContext({
    URLSearchParams, AbortController, setTimeout, clearTimeout,
    CustomEvent: class { constructor(type, options) { this.type = type; this.detail = options.detail } },
    document: { dispatchEvent: event => events.push(event) },
    fetch: async (url, options) => { calls.push({ url, options }); return state.reply(url, options) },
  })
  const source = readFileSync(new URL('../web/competitive.js', import.meta.url), 'utf8')
  vm.runInContext(source.replace(/^export /gm, ''), context)
  const api = vm.runInContext('({checkSession, getCurrentUser, ensurePlayer, needsPlayerName, checkPseudo, choosePseudo, submitCompete, logout})', context)
  return { api, state, calls, events }
}

test('transient session errors retain the account; an explicit 401 updates account UI', async () => {
  const { api, state, events } = setup()
  await api.checkSession()
  state.reply = async () => { throw new Error('offline') }
  assert.equal((await api.checkSession()).sub, 'alice')
  state.reply = async () => response(503, { ok: false })
  assert.equal((await api.checkSession()).sub, 'alice')
  state.reply = async () => response(401, { ok: false, error: 'not_logged_in' })
  assert.equal(await api.checkSession(), null)
  assert.equal(api.getCurrentUser(), null)
  assert.equal(events.at(-1).type, 'verimots-session')
  assert.equal(events.at(-1).detail, null)
})

test('a rejected score clears the stale account and does not repeat the write', async () => {
  const { api, state, calls } = setup()
  await api.checkSession()
  state.reply = async () => response(401, { ok: false, error: 'login_required' })
  const result = await api.submitCompete(75, 'PAIN', 'fr', { rack: 'RINPUAM', owner: 'alice' })
  assert.equal(result.error, 'login_required')
  assert.equal(api.getCurrentUser(), null)
  const scores = calls.filter(call => call.url === '/api/game/compete')
  assert.equal(scores.length, 1)
  assert.equal(JSON.parse(scores[0].options.body).owner, 'alice')
})

test('a score from another account never transfers into the new session', async () => {
  const { api, calls } = setup()
  await api.checkSession()
  const result = await api.submitCompete(75, 'PAIN', 'fr', { owner: 'bob' })
  assert.equal(result.error, 'session_changed')
  assert.equal(calls.filter(call => call.url === '/api/game/compete').length, 0)
})

test('a score request times out without retrying or signing the user out', async () => {
  const { api, state, calls } = setup()
  await api.checkSession()
  state.reply = (_, options) => new Promise((resolve, reject) => {
    options.signal.addEventListener('abort', () => reject(new Error('timeout')), { once: true })
  })
  const result = await api.submitCompete(75, 'PAIN', 'fr', { timeoutMs: 10 })
  assert.equal(result.error, 'network_error')
  assert.equal(api.getCurrentUser().sub, 'alice')
  assert.equal(calls.filter(call => call.url === '/api/game/compete').length, 1)
})

test('simultaneous callers share one player lookup', async () => {
  const { api, state, calls } = setup()
  let resolve
  state.reply = () => new Promise(done => { resolve = done })
  const a = api.ensurePlayer(), b = api.ensurePlayer()
  resolve(response(200, { ok: true, user: { sub: 'guest-1', guest: true } }))
  assert.equal((await a).sub, 'guest-1')
  assert.equal((await b).sub, 'guest-1')
  assert.equal(calls.length, 1)
  assert.equal(calls[0].url, '/api/auth/me')
})

test('a device without a player is asked for a name; no numbered guest is created', async () => {
  const { api, state, calls, events } = setup()
  assert.equal(api.needsPlayerName(), false, 'nothing is asked before the server has answered')
  state.reply = async () => response(401, { ok: false, error: 'not_logged_in' })
  assert.equal(await api.ensurePlayer(), null)
  assert.equal(api.needsPlayerName(), true)
  assert.equal(events.at(-1).type, 'verimots-name-needed')
  const score = await api.submitCompete(80, 'PAIN', 'fr')
  assert.equal(score.error, 'session_unavailable', 'a score without a player is dropped, not written under a new identity')
  assert.deepEqual([...new Set(calls.map(call => call.url))], ['/api/auth/me'])
})

test('an unreachable server never asks for a name', async () => {
  const { api, state, events } = setup()
  state.reply = async () => { throw new Error('offline') }
  assert.equal(await api.ensurePlayer(), null)
  assert.equal(api.needsPlayerName(), false)
  state.reply = async () => response(503, { ok: false })
  assert.equal(await api.ensurePlayer(), null)
  assert.equal(api.needsPlayerName(), false)
  assert.equal(events.filter(event => event.type === 'verimots-name-needed').length, 0)
})

test('a numbered guest from an older version keeps its session and is asked for a name', async () => {
  const { api, state, calls } = setup()
  state.reply = async () => response(200, { ok: true, user: { sub: 'guest:1', name: 'user100001', guest: true, needsName: true } })
  assert.equal((await api.ensurePlayer()).sub, 'guest:1')
  assert.equal(api.needsPlayerName(), true)
  state.reply = async (url, options) => {
    assert.equal(url, '/api/auth/pseudo')
    assert.deepEqual(JSON.parse(options.body), { pseudo: 'Lettrée', owner: 'guest:1' })
    return response(200, { ok: true, user: { sub: 'guest:1', name: 'Lettrée', guest: true, needsName: false } })
  }
  const named = await api.choosePseudo('Lettrée')
  assert.equal(named.ok, true)
  assert.equal(api.getCurrentUser().name, 'Lettrée')
  assert.equal(api.needsPlayerName(), false)
  assert.equal(calls.at(-1).options.method, 'POST')
  assert.equal(calls.at(-1).options.credentials, 'include')
})

test('choosing a name on a new device creates the player; a refused name says why', async () => {
  const { api, state, events } = setup()
  state.reply = async () => response(401, { ok: false })
  await api.checkSession()
  state.reply = async (url) => {
    assert.equal(url, '/api/auth/pseudo?name=%C3%89lo%C3%AFse+B')
    return response(200, { ok: true, available: false, error: 'pseudo_taken', suggestions: ['Éloïse B7'] })
  }
  assert.equal(JSON.stringify((await api.checkPseudo('Éloïse B')).suggestions), '["Éloïse B7"]')
  state.reply = async () => response(409, { ok: false, error: 'pseudo_taken', suggestions: ['Éloïse B7'] })
  const taken = await api.choosePseudo('Éloïse B')
  assert.equal(JSON.stringify(taken), '{"ok":false,"error":"pseudo_taken","suggestions":["Éloïse B7"]}')
  assert.equal(api.getCurrentUser(), null)
  assert.equal(api.needsPlayerName(), true)
  state.reply = async (url, options) => {
    assert.equal(JSON.parse(options.body).owner, undefined, 'no owner: the server creates the player')
    return response(200, { ok: true, user: { sub: 'guest:9', name: 'Éloïse B7', guest: true, needsName: false }, sessionToken: 'secret' })
  }
  const created = await api.choosePseudo('Éloïse B7')
  assert.equal(created.user.sub, 'guest:9')
  assert.equal(api.needsPlayerName(), false)
  assert.equal(events.at(-1).type, 'verimots-session')
  assert.equal(events.at(-1).detail.name, 'Éloïse B7')
  // No answer is not a refusal the player can fix.
  state.reply = async () => { throw new Error('offline') }
  assert.equal((await api.choosePseudo('Autre')).error, 'network_error')
  assert.equal((await api.checkPseudo('Autre')).ok, false)
  assert.equal(api.getCurrentUser().name, 'Éloïse B7')
})

test('a connection lost after the gate opened stops the asking until the server answers again', async () => {
  const { api, state, events } = setup()
  state.reply = async () => response(401, { ok: false })
  await api.checkSession()
  assert.equal(api.needsPlayerName(), true)
  state.reply = async () => { throw new Error('offline') }
  assert.equal((await api.choosePseudo('Lettrée')).error, 'network_error')
  assert.equal(api.needsPlayerName(), false, 'offline: the player is let through')
  const before = events.length
  assert.equal(await api.ensurePlayer(), null)
  assert.equal(events.length, before, 'and nothing asks for a name while offline')
  state.reply = async () => response(401, { ok: false })
  assert.equal(await api.ensurePlayer(), null)
  assert.equal(api.needsPlayerName(), true)
  assert.equal(events.at(-1).type, 'verimots-name-needed')
})

test('signing out leaves a device with no player, which is asked for a name again', async () => {
  const { api, state } = setup()
  await api.checkSession()
  assert.equal(api.needsPlayerName(), false)
  state.reply = async () => response(200, { ok: true })
  assert.equal((await api.logout()).ok, true)
  assert.equal(api.needsPlayerName(), true)
})

test('a late session read cannot restore an account after sign-out', async () => {
  const { api, state } = setup()
  await api.checkSession()
  let resolve
  state.reply = url => url === '/api/auth/me' ? new Promise(done => { resolve = done }) : response(200, { ok: true })
  const stale = api.checkSession()
  await api.logout()
  resolve(response(200, { ok: true, user: { sub: 'alice' } }))
  assert.equal(await stale, null)
  assert.equal(api.getCurrentUser(), null)
})
