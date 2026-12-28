// The staging script replaces this token with a content-derived build ID so a
// new worker is installed whenever any published app asset changes.
const CACHE = "tango-pro-web-__BUILD_ID__";
const BASE = "/projects/tango-pro/web/";
const APP_SHELL = [BASE, `${BASE}index.html`, `${BASE}manifest.webmanifest`, `${BASE}browser-bridge.js`];
// Content-hashed bundle files are immutable, so they can be served
// cache-first. Everything else (shell, CSVs, fonts, icons) keeps the
// previous network-first behaviour so updates are picked up promptly.
const HASHED_ASSET = /\/[0-9a-f]{16,}\.(?:wasm|js)$/;

async function precacheOne(cache, url) {
  let lastError;
  for (let attempt = 0; attempt < 3; attempt++) {
    try {
      const response = await fetch(url, { cache: "no-store" });
      if (!response.ok) throw new Error(`HTTP ${response.status} for ${url}`);
      await cache.put(url, response);
      return true;
    } catch (error) {
      lastError = error;
      if (attempt < 2) await new Promise(resolve => setTimeout(resolve, 500 * (attempt + 1)));
    }
  }
  console.warn("Offline precache failed for", url, lastError);
  return false;
}

async function precacheAll(cache, urls) {
  // Per-asset precache: one failing asset must not discard the rest
  // (the previous cache.addAll was atomic and fell back to shell-only).
  const queue = [...urls];
  const workers = Array.from({ length: Math.min(6, queue.length) }, async () => {
    while (queue.length) await precacheOne(cache, queue.shift());
  });
  await Promise.all(workers);
}

self.addEventListener("install", event => {
  event.waitUntil((async () => {
    const cache = await caches.open(CACHE);
    let urls = [...APP_SHELL];
    try {
      const response = await fetch(`${BASE}build-info.json`, { cache: "no-store" });
      if (!response.ok) throw new Error(`build-info HTTP ${response.status}`);
      const build = await response.json();
      const assets = Array.isArray(build.assets) ? build.assets.map(path => `${BASE}${path}`) : [];
      const queryAssets = Array.isArray(build.queryAssets) ? build.queryAssets.flatMap(path => [
        `${BASE}${path}?vfs=opfs`,
        `${BASE}${path}?vfs=opfs-wl`
      ]) : [];
      urls = [...new Set([...APP_SHELL, `${BASE}build-info.json`, ...assets, ...queryAssets])];
    } catch (error) {
      console.warn("build-info unavailable; precaching the app shell only.", error);
    }
    await precacheAll(cache, urls);
  })());
  self.skipWaiting();
});

self.addEventListener("activate", event => {
  event.waitUntil(
    // Only remove old Tango pro web caches. Other caches (for example
    // Compose's compose_web_resources_cache) and all OPFS / localStorage
    // user data must survive updates untouched.
    caches.keys()
      .then(keys => Promise.all(
        keys.filter(key => key.startsWith("tango-pro-web-") && key !== CACHE)
          .map(key => caches.delete(key))
      ))
      .then(() => self.clients.claim())
  );
});

self.addEventListener("fetch", event => {
  if (event.request.method !== "GET" || !event.request.url.startsWith(self.location.origin + BASE)) return;
  const pathname = new URL(event.request.url).pathname;
  if (HASHED_ASSET.test(pathname)) {
    event.respondWith(
      caches.match(event.request).then(cached => cached || fetch(event.request).then(response => {
        if (response.ok) caches.open(CACHE).then(cache => cache.put(event.request, response.clone()));
        return response;
      }))
    );
    return;
  }
  event.respondWith(
    fetch(event.request).then(response => {
      if (response.ok) caches.open(CACHE).then(cache => cache.put(event.request, response.clone()));
      return response;
    }).catch(() => caches.match(event.request).then(cached =>
      cached || caches.match(event.request, { ignoreSearch: true }).then(fallback => fallback || caches.match(BASE))
    ))
  );
});
