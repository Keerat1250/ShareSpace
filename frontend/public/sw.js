// Service worker: shows ShareSpace push notifications, even when no ShareSpace tab is open.

const TITLES = {
  REQUESTED: 'New booking request',
  APPROVED: 'Booking approved',
  REJECTED: 'Booking rejected',
  DUE_SOON: 'Return due soon',
  OVERDUE: 'Booking overdue',
  RETURNED: 'Return confirmed',
}

// Use a new version of this file straight away.
self.addEventListener('install', () => self.skipWaiting())

self.addEventListener('push', (event) => {
  let data = {}
  try {
    data = event.data.json()
  } catch {
    // Not from our server (for example a test push from developer tools).
  }
  const { type, bookingId, message } = data

  const popup = self.registration.showNotification(TITLES[type] ?? 'ShareSpace', {
    body: message,
    tag: bookingId && `${bookingId}-${type}`, // one event never appears twice
    data: { path: bookingId ? `/bookings/${encodeURIComponent(bookingId)}` : '/' },
  })
  event.waitUntil(Promise.all([popup, tellOpenTabs()]))
})

/** Lets open ShareSpace tabs update their notification bell. */
async function tellOpenTabs() {
  const tabs = await self.clients.matchAll({ type: 'window', includeUncontrolled: true })
  tabs.forEach((tab) => tab.postMessage({ type: 'new-notification' }))
}

self.addEventListener('notificationclick', (event) => {
  event.notification.close()
  event.waitUntil(openPage(event.notification.data.path))
})

/** Uses an open ShareSpace tab if there is one, otherwise opens a new one. */
async function openPage(path) {
  const [tab] = await self.clients.matchAll({ type: 'window', includeUncontrolled: true })
  if (!tab) return self.clients.openWindow(path)
  tab.postMessage({ type: 'open-page', path }) // the app moves there without reloading
  return tab.focus()
}
