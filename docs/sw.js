const ICON = new URL('icon-192.png', self.registration.scope).href

self.addEventListener('install', () => self.skipWaiting())
self.addEventListener('activate', (e) => e.waitUntil(self.clients.claim()))

self.addEventListener('push', (event) => {
  let d = {}
  try { d = event.data ? event.data.json() : {} } catch (e) { d = {} }
  const title = d.title || 'تبادل'
  const body = d.body || 'عندك تحديث جديد.'
  const url = d.url || './'
  event.waitUntil(self.registration.showNotification(title, {
    body,
    icon: ICON,
    badge: ICON,
    tag: d.tag || 'tabadel',
    renotify: true,
    dir: 'rtl',
    lang: 'ar',
    data: { url },
  }))
})

self.addEventListener('notificationclick', (event) => {
  event.notification.close()
  const target = (event.notification.data && event.notification.data.url) || './'
  const abs = new URL(target, self.registration.scope).href
  event.waitUntil((async () => {
    const wins = await self.clients.matchAll({ type: 'window', includeUncontrolled: true })
    for (const w of wins) {
      if (w.url.startsWith(self.registration.scope)) {
        try { await w.focus(); if ('navigate' in w) await w.navigate(abs); return } catch (e) {}
      }
    }
    await self.clients.openWindow(abs)
  })())
})
