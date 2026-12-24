// v178 and before delete every "verimots-v<n>" that is not theirs, a newer version
// waiting its turn included. This name is out of their reach.
const CACHE = 'verimots-app-179'
const SHELL_KEY = /^verimots-(?:v|app-)(\d+)$/
const WORDS_KEY = /^verimots-words-\w+$/
// The word lists (5 MB) change once a year at most, the app every few days:
// they live in their own cache, named after their content, so that an update
// does not download them again and one failed list does not lose the others.
const WORDS_CACHE = 'verimots-words-42530f991b'
const WORDS = [
  './data/ods9.txt.gz',
  './data/yawl.txt.gz',
  './data/wow24.txt.gz',
  './data/rla-es.txt.gz',
  './data/disc-ca.txt.gz',
]
const SHELL = [
  './',
  './index.html',
  './leaderboard.html',
  './leaderboard',
  './leaderboard.js?v=20261223-v1',
  './icons.js?v=167',
  './activity.js?v=167',
  './app.css?v=20261223-v1',
  './board.css?v=20261223-v1',
  './analytics.js?v=167',
  './site-status.js?v=3',
  './app.js?v=20261223-v1',
  './competitive.js?v=167',
  './player.js?v=167',
  './game.js?v=167',
  './flags.js?v=167',
  './favorites.js?v=167',
  './history.js?v=167',
  './review.js?v=167',
  './review-core.js?v=167',
  './i18n.js?v=167',
  './worker.js?v=167',
  './related.js?v=167',
  './board-play.js?v=167',
  './word-score.js?v=167',
  './tiles.js?v=167',
  './fonts/verimots-tiles.woff2',
  './kids.js?v=167',
  './favicon.svg?v=167',
  './apple-touch-icon.png',
  './icon-192.png',
  './icon-512.png',
  './manifest.webmanifest?v=167',
  './data/meta.json',
  './data/dicts.json',
  './data/meta-en.json',
  './data/meta-en-wow24.json',
  './data/meta-es.json',
  './data/meta-ca.json',
  './confidentialite.html',
  './privacy.html',
  './privacidad.html',
  './privadesa.html',
  './support.html',
  './dictionnaires.html',
  './dictionaries.html',
  './diccionarios.html',
  './diccionaris.html',
  './roadmap.html',
]

self.addEventListener('install', (event) => {
  event.waitUntil(caches.open(CACHE).then((cache) => cache.addAll(SHELL)))
  // Let existing games finish with their own shell before activating.
})

const isWords = (url) => WORDS.some((path) => url.pathname.endsWith(path.slice(1)))
const cacheFor = (request) => (isWords(new URL(request.url || request, self.location.origin)) ? WORDS_CACHE : CACHE)

// Lists already on this device (in a previous version's cache) are moved, the
// missing ones fetched one at a time, the open one first. Called again at each
// visit, so an interrupted download resumes instead of leaving a hole.
async function keepWords(first = '', download = true) {
  const store = await caches.open(WORDS_CACHE)
  const old = (await caches.keys()).filter((k) => SHELL_KEY.test(k))
  const paths = [...WORDS].sort((a, b) => Number(b.endsWith(first)) - Number(a.endsWith(first)))
  let missing = 0
  for (const path of paths) {
    if (await store.match(path)) continue
    try {
      let copy
      let from
      for (const key of old) {
        if (copy) break
        from = await caches.open(key)
        copy = await from.match(path)
      }
      if (copy) {
        await store.put(path, copy)
        // Moved, not copied: a nearly full phone never holds two sets of lists.
        await from.delete(path)
      }
      else if (download) await store.add(path)
      else missing++
    } catch { missing++ }
  }
  return missing
}

// A previous version's cache goes once every list it holds is in the new one:
// a copy that failed (full disk) must not cost a player their offline lists.
// A newer version's cache is not ours to touch: it is waiting to take over.
async function dropOldCaches(lists = false) {
  const store = await caches.open(WORDS_CACHE)
  const mine = Number(SHELL_KEY.exec(CACHE)[1])
  for (const key of await caches.keys()) {
    const version = SHELL_KEY.exec(key)?.[1]
    if (version ? Number(version) >= mine : !(lists && WORDS_KEY.test(key) && key !== WORDS_CACHE)) continue
    const old = await caches.open(key)
    let moved = true
    if (version) {
      for (const path of WORDS) if (await old.match(path) && !(await store.match(path))) moved = false
    }
    if (moved) await caches.delete(key)
  }
}

self.addEventListener('activate', (event) => {
  event.waitUntil(
    keepWords('', false).catch(() => {}).then(() => dropOldCaches(true)).catch(() => {}).then(() => self.clients.claim())
  )
})

self.addEventListener('message', (event) => {
  if (event.data?.type !== 'keep-words') return
  event.waitUntil(keepWords(String(event.data.first || '')).then(async (missing) => {
    event.source?.postMessage?.({ type: 'words-kept', missing })
    await dropOldCaches()
  }).catch(() => {}))
})

async function cached(request, options) {
  try { return await (await caches.open(cacheFor(request))).match(request, options) } catch { return undefined }
}

function save(event, request, response) {
  const copy = response.clone()
  // A full/disabled cache must not fail an otherwise successful page load.
  event.waitUntil(caches.open(cacheFor(request)).then((cache) => cache.put(request, copy)).catch(() => {}))
}

self.addEventListener('fetch', (event) => {
  const req = event.request
  if (req.method !== 'GET') return
  const url = new URL(req.url)
  if (url.origin !== self.location.origin) return
  // Edge endpoints (visitor counts, feedback) are live answers, never shell.
  if (url.pathname.startsWith('/api/') || url.pathname.startsWith('/__pfa87/')) {
    event.respondWith(fetch(req))
    return
  }
  if (url.pathname.endsWith('.apk') || url.pathname.endsWith('/apk.json')) {
    event.respondWith(fetch(req))
    return
  }
  const page =
    req.mode === 'navigate' ||
    url.pathname.endsWith('.html') ||
    url.pathname === '/' ||
    url.pathname.endsWith('/s') ||
    url.pathname.endsWith('/s/')
  if (page) {
    event.respondWith(
      fetch(req)
        .then((res) => {
          if (res.ok) {
            const key = new URL(req.url)
            key.search = ''
            save(event, key.href, res)
          }
          if (res.status >= 500) return cached(req, { ignoreSearch: true }).then((hit) => hit || res)
          return res
        })
        .catch(async () => (await cached(req, { ignoreSearch: true })) || (await cached('./index.html')) || new Response('Offline', { status: 503, headers: { 'Content-Type': 'text/plain; charset=utf-8' } }))
    )
    return
  }
  event.respondWith(
    cached(req).then((hit) => {
      if (hit) return hit
      return fetch(req).then((res) => {
        if (res.ok && url.origin === self.location.origin) {
          save(event, req, res)
        }
        return res
      })
    })
  )
})
