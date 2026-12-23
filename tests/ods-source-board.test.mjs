import test, { after } from 'node:test'
import assert from 'node:assert/strict'
import { mkdtemp, readFile, rm } from 'node:fs/promises'
import { tmpdir } from 'node:os'
import { join } from 'node:path'
import {
  dominantSource,
  handleOdsGame,
  isoWeekTrailId,
  playerPlatform,
  resetGameStatsForTests,
  seedLeaderboardForTests,
  seedPlayersForTests,
  seedUserForTests,
  sessionCookieForTests,
} from '../scripts/ods-game.mjs'

const dir = await mkdtemp(join(tmpdir(), 'ods-source-'))
after(() => rm(dir, { recursive: true, force: true }))
let fixture = 0

function reset() {
  const prefix = join(dir, String(++fixture))
  resetGameStatsForTests(`${prefix}-stats.json`, `${prefix}-salt`, `${prefix}-boards.json`, `${prefix}-auth.json`)
}

async function request(method, path, { sub = null, body = null, headers = {} } = {}) {
  let status, payload
  const req = {
    method,
    headers: {
      ...(sub ? { cookie: sessionCookieForTests(sub) } : {}),
      ...headers,
    },
    async *[Symbol.asyncIterator]() {
      if (body !== null) yield Buffer.from(JSON.stringify(body))
    },
  }
  const res = {
    writeHead(code) { status = code },
    end(raw) { payload = raw ? JSON.parse(raw) : null },
  }
  const json = (target, code, data) => {
    target.writeHead(code)
    target.end(JSON.stringify(data))
  }
  assert.equal(await handleOdsGame(req, res, new URL(path, 'http://localhost'), { json }), true)
  return { status, body: payload }
}

const parisToday = () => new Date().toLocaleDateString('en-CA', { timeZone: 'Europe/Paris' })

test('playerPlatform prefers the client header, then the body, then the User-Agent', () => {
  assert.equal(playerPlatform({ headers: { 'user-agent': 'Dalvik/2.1.0 (Linux; U; Android 14)' } }), 'apk')
  assert.equal(playerPlatform({ headers: { 'user-agent': 'Mozilla/5.0 (Linux; Android 14) Chrome/140 Mobile Safari/537.36' } }), 'mobile')
  assert.equal(playerPlatform({ headers: { 'user-agent': 'Mozilla/5.0 (Macintosh; Intel Mac OS X 10_15_7) Chrome/140' } }), 'desktop')
  assert.equal(playerPlatform({
    headers: { 'user-agent': 'Mozilla/5.0 (Macintosh) Chrome/140', 'x-verimots-client': 'apk' },
  }), 'apk')
  assert.equal(playerPlatform({
    headers: { 'user-agent': 'Dalvik/2.1.0' },
  }, { client: 'desktop' }), 'desktop')
  assert.equal(playerPlatform({
    headers: { 'user-agent': 'Dalvik/2.1.0', 'x-verimots-client': 'apk' },
  }, { client: 'desktop' }), 'apk', 'the header wins over the body')
  assert.equal(playerPlatform({
    headers: { 'user-agent': 'Dalvik/2.1.0', 'x-verimots-client': 'tablet' },
  }, { client: 'toaster' }), 'apk', 'invalid values fall back to the User-Agent')
  assert.equal(playerPlatform({
    headers: { 'x-verimots-client': 'APK' },
  }), 'apk')
})

test('dominantSource is the platform with most activities, then the most recent, else null', () => {
  assert.equal(dominantSource({ apk: { count: 3, at: '2026-11-01T10:00:00.000Z' }, mobile: { count: 1, at: '2026-11-30T10:00:00.000Z' }, desktop: { count: 0, at: null } }), 'apk')
  assert.equal(dominantSource({ apk: { count: 2, at: '2026-11-01T10:00:00.000Z' }, mobile: { count: 2, at: '2026-11-30T10:00:00.000Z' }, desktop: { count: 0, at: null } }), 'mobile')
  assert.equal(dominantSource({ apk: { count: 2, at: '2026-11-30T10:00:00.000Z' }, mobile: { count: 2, at: '2026-11-30T10:00:00.000Z' }, desktop: { count: 0, at: null } }), null)
  assert.equal(dominantSource({ apk: { count: 0, at: null }, mobile: { count: 0, at: null }, desktop: { count: 0, at: null } }), null)
})

test('activity requests stamp platform on recent events and on the day bucket', async () => {
  reset()
  seedUserForTests('alice')
  const posted = await request('POST', '/api/game/activity', {
    sub: 'alice',
    headers: { 'x-verimots-client': 'apk', 'content-type': 'application/json' },
    body: { id: 'evt-apk', category: 'checks', lang: 'fr', word: 'CHAT' },
  })
  assert.equal(posted.status, 200)
  assert.equal(posted.body.ok, true)
  const auth = JSON.parse(await readFile(`${dir}/${fixture}-auth.json`, 'utf8'))
  const recent = auth.users.alice.activity.recent
  assert.equal(recent.at(-1).platform, 'apk')
  const today = parisToday()
  assert.equal(auth.users.alice.activity.days[today].checks.fr.platforms.apk, 1)
})

test('the combined, activity and bingo boards expose a dominant source', async () => {
  reset()
  const today = parisToday()
  seedUserForTests('alice', {
    name: 'Alice',
    activity: {
      version: 1,
      startedAt: '2026-11-01T00:00:00.000Z',
      totals: { checks: { fr: { count: 5, timestamp: '2026-11-30T10:00:00.000Z', platforms: { apk: 5 } } } },
      days: { [today]: { checks: { fr: { count: 5, timestamp: '2026-11-30T10:00:00.000Z', platforms: { apk: 5 } } } } },
      recent: [],
    },
  })
  seedLeaderboardForTests(isoWeekTrailId(), [{
    sub: 'alice',
    pseudo: 'Alice',
    plays: 3,
    sumPercent: 210,
    percent: 70,
    word: 'CHATON',
    pts: 10,
    timestamp: '2026-11-30T12:00:00.000Z',
    days: {
      [today]: {
        plays: 3,
        sumPercent: 210,
        percent: 70,
        word: 'CHATON',
        pts: 10,
        timestamp: '2026-11-30T12:00:00.000Z',
        platforms: { apk: 3 },
      },
    },
  }])
  const combined = await request('GET', '/api/game/board?category=combined&lang=fr&scope=7d')
  assert.equal(combined.status, 200)
  assert.equal(combined.body.top[0].source, 'apk')
  const checks = await request('GET', '/api/game/board?category=checks&lang=fr&scope=7d')
  assert.equal(checks.body.top[0].source, 'apk')
  const bingo = await request('GET', `/api/game/board?category=bingo&lang=fr&scope=week`)
  assert.equal(bingo.body.top[0].source, 'apk')
})

test('unstamped days take a single ledger platform; mixed or pre-ledger days stay null', async () => {
  reset()
  const today = parisToday()
  const oldDay = '2026-09-10'
  seedPlayersForTests({
    since: '2026-09-24',
    days: { [today]: { alice: ['mobile'] } },
  })
  seedUserForTests('alice', {
    name: 'Alice',
    activity: {
      version: 1,
      startedAt: '2026-09-01T00:00:00.000Z',
      totals: {},
      days: {
        [today]: { checks: { fr: { count: 4, timestamp: `${today}T10:00:00.000Z` } } },
      },
      recent: [],
    },
  })
  seedUserForTests('bob', {
    name: 'Bob',
    activity: {
      version: 1,
      startedAt: '2026-09-01T00:00:00.000Z',
      totals: { checks: { fr: { count: 8, timestamp: `${oldDay}T10:00:00.000Z` } } },
      days: {
        [oldDay]: { checks: { fr: { count: 8, timestamp: `${oldDay}T10:00:00.000Z` } } },
      },
      recent: [],
    },
  })
  const recent = await request('GET', '/api/game/board?category=checks&lang=fr&scope=7d')
  const alice = recent.body.top.find((row) => row.pseudo === 'Alice')
  assert.equal(alice?.source, 'mobile')
  const all = await request('GET', '/api/game/board?category=checks&lang=fr&scope=all')
  const bob = all.body.top.find((row) => row.pseudo === 'Bob')
  assert.equal(bob?.count, 8)
  assert.equal(bob?.source, null)
})

test('a tied source count follows the more recent activity, or is null when timestamps match', async () => {
  reset()
  const today = parisToday()
  seedUserForTests('tie', {
    name: 'Tie',
    activity: {
      version: 1,
      startedAt: '2026-11-01T00:00:00.000Z',
      totals: {},
      days: {
        [today]: {
          checks: {
            fr: {
              count: 4,
              timestamp: `${today}T18:00:00.000Z`,
              platforms: { apk: 2, desktop: 2 },
            },
          },
        },
      },
      recent: [
        { category: 'checks', lang: 'fr', id: 'a', key: 'a', at: `${today}T11:00:00.000Z`, platform: 'apk' },
        { category: 'checks', lang: 'fr', id: 'b', key: 'b', at: `${today}T18:00:00.000Z`, platform: 'desktop' },
        { category: 'checks', lang: 'fr', id: 'c', key: 'c', at: `${today}T10:00:00.000Z`, platform: 'apk' },
        { category: 'checks', lang: 'fr', id: 'd', key: 'd', at: `${today}T12:00:00.000Z`, platform: 'desktop' },
      ],
    },
  })
  // Day platforms are used first; timestamps on the bucket are one value, so
  // recency comes from the tally's per-platform latest stamp. Because we use
  // the day.platforms map, recent timestamps are not consulted. Stamp the
  // more recent platform by splitting days… Use two days instead.
  const yesterday = new Date(Date.now() - 86400_000).toLocaleDateString('en-CA', { timeZone: 'Europe/Paris' })
  seedUserForTests('tie2', {
    name: 'Tie2',
    activity: {
      version: 1,
      startedAt: '2026-11-01T00:00:00.000Z',
      totals: {},
      days: {
        [yesterday]: { checks: { fr: { count: 2, timestamp: `${yesterday}T10:00:00.000Z`, platforms: { apk: 2 } } } },
        [today]: { checks: { fr: { count: 2, timestamp: `${today}T18:00:00.000Z`, platforms: { desktop: 2 } } } },
      },
      recent: [],
    },
  })
  const board = await request('GET', '/api/game/board?category=checks&lang=fr&scope=7d')
  const row = board.body.top.find((item) => item.pseudo === 'Tie2')
  assert.equal(row?.source, 'desktop')

  seedUserForTests('tie3', {
    name: 'Tie3',
    activity: {
      version: 1,
      startedAt: '2026-11-01T00:00:00.000Z',
      totals: {},
      days: {
        [today]: {
          checks: {
            fr: {
              count: 4,
              timestamp: `${today}T12:00:00.000Z`,
              platforms: { apk: 2, desktop: 2 },
            },
          },
        },
      },
      recent: [],
    },
  })
  const tied = await request('GET', '/api/game/board?category=checks&lang=fr&scope=7d')
  const same = tied.body.top.find((item) => item.pseudo === 'Tie3')
  assert.equal(same?.source, null)
})

test('a compete pass stamps the day-slice platform map', async () => {
  reset()
  seedUserForTests('alice', { name: 'Alice' })
  const posted = await request('POST', '/api/game/compete', {
    sub: 'alice',
    headers: { 'x-verimots-client': 'desktop', 'content-type': 'application/json' },
    body: { pass: true, lang: 'fr', owner: 'alice' },
  })
  assert.equal(posted.status, 200, posted.body && JSON.stringify(posted.body))
  assert.equal(posted.body.ok, true)
  const boards = JSON.parse(await readFile(`${dir}/${fixture}-boards.json`, 'utf8'))
  const today = parisToday()
  const trailId = isoWeekTrailId()
  const entry = boards.boards[trailId].entries.find((row) => row.sub === 'alice')
  assert.ok(entry, 'expected a compete row')
  assert.equal(entry.days[today].platforms.desktop, 1)
})
