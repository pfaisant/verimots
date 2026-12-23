const CACHE = 'verimots-v178'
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
  './leaderboard.js?v=20261222-v1',
  './icons.js?v=166',
  './activity.js?v=166',
  './app.css?v=20261222-v1',
  './board.css?v=20261222-v1',
  './analytics.js?v=166',
  './site-status.js?v=3',
  './app.js?v=20261222-v1',
  './competitive.js?v=166',
  './player.js?v=166',
  './game.js?v=166',
  './flags.js?v=166',
  './favorites.js?v=166',
  './history.js?v=166',
  './review.js?v=166',
  './review-core.js?v=166',
  './i18n.js?v=166',
  './worker.js?v=166',
  './related.js?v=166',
  './tiles.js?v=166',
  './fonts/verimots-tiles.woff2',
  './kids.js?v=166',
  './favicon.svg?v=166',
  './apple-touch-icon.png',
  './icon-192.png',
  './icon-512.png',
  './manifest.webmanifest?v=166',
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
  const old = (await caches.keys()).filter((k) => /^verimots-(?:v\d+|words-\w+)$/.test(k) && k !== WORDS_CACHE)
  const paths = [...WORDS].sort((a, b) => Number(b.endsWith(first)) - Number(a.endsWith(first)))
  let missing = 0
  for (const path of paths) {
    if (await store.match(path)) continue
    try {
      let copy
      let from
      for (const key of old.filter((k) => /^verimots-v\d+$/.test(k))) {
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
async function dropOldCaches() {
  const store = await caches.open(WORDS_CACHE)
  for (const key of await caches.keys()) {
    if (!/^verimots-(?:v\d+|words-\w+)$/.test(key) || key === CACHE || key === WORDS_CACHE) continue
    const old = await caches.open(key)
    let moved = true
    if (/^verimots-v/.test(key)) {
      for (const path of WORDS) if (await old.match(path) && !(await store.match(path))) moved = false
    }
    if (moved) await caches.delete(key)
  }
}

self.addEventListener('activate', (event) => {
  event.waitUntil(
    keepWords('', false).catch(() => {}).then(dropOldCaches).catch(() => {}).then(() => self.clients.claim())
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
