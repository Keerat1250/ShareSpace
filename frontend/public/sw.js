const TITLES = {
  REQUESTED: 'New booking request',
  APPROVED: 'Booking approved',
  REJECTED: 'Booking rejected',
  DUE_SOON: 'Return due soon',
  OVERDUE: 'Booking overdue',
  RETURNED: 'Return confirmed',
}

self.addEventListener('install', () => self.skipWaiting())

self.addEventListener('push', (event) => {
  let data = {}
  try {
    data = event.data.json()
  } catch {
  }
  const { type, bookingId, message } = data

  const popup = self.registration.showNotification(TITLES[type] ?? 'ShareSpace', {
    body: message,
    tag: bookingId && `${bookingId}-${type}`,
    data: { path: bookingId ? `/bookings/${encodeURIComponent(bookingId)}` : '/' },
  })
  event.waitUntil(Promise.all([popup, tellOpenTabs()]))
})

async function tellOpenTabs() {
  const tabs = await self.clients.matchAll({ type: 'window', includeUncontrolled: true })
  tabs.forEach((tab) => tab.postMessage({ type: 'new-notification' }))
}

self.addEventListener('notificationclick', (event) => {
  event.notification.close()
  event.waitUntil(openPage(event.notification.data.path))
})

async function openPage(path) {
  const [tab] = await self.clients.matchAll({ type: 'window', includeUncontrolled: true })
  if (!tab) return self.clients.openWindow(path)
  tab.postMessage({ type: 'open-page', path })
  return tab.focus()
}
