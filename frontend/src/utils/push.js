import { pushApi } from '../api'

export const pushSupported =
  'serviceWorker' in navigator && 'PushManager' in window && 'Notification' in window

const ACCOUNT_KEY = 'sharespace.pushUser'

export function registerServiceWorker() {
  return navigator.serviceWorker.register('/sw.js')
}

async function currentSubscription() {
  const registration = await navigator.serviceWorker.getRegistration()
  return registration?.pushManager.getSubscription()
}

function serverKeyOf(subscription) {
  const bytes = new Uint8Array(subscription.options.applicationServerKey)
  return btoa(String.fromCharCode(...bytes))
    .replaceAll('+', '-')
    .replaceAll('/', '_')
    .replaceAll('=', '')
}

async function subscribe(userId) {
  const { publicKey } = await pushApi.publicKey()
  await registerServiceWorker()
  const registration = await navigator.serviceWorker.ready

  let subscription = await registration.pushManager.getSubscription()
  if (subscription && serverKeyOf(subscription) !== publicKey) {
    await subscription.unsubscribe()
    subscription = null
  }
  subscription ??= await registration.pushManager.subscribe({
    userVisibleOnly: true,
    applicationServerKey: publicKey,
  })

  const { endpoint, keys } = subscription.toJSON()
  await pushApi.subscribe({ endpoint, p256dh: keys.p256dh, auth: keys.auth })
  localStorage.setItem(ACCOUNT_KEY, userId)
}

export async function isPushEnabled(userId) {
  if (!pushSupported || Notification.permission !== 'granted') return false
  return localStorage.getItem(ACCOUNT_KEY) === userId && Boolean(await currentSubscription())
}

export async function enablePush(userId) {
  if ((await Notification.requestPermission()) !== 'granted') return
  await subscribe(userId)
}

export async function disablePush() {
  if (!pushSupported) return
  localStorage.removeItem(ACCOUNT_KEY)
  const subscription = await currentSubscription()
  if (!subscription) return
  await subscription.unsubscribe()
  await pushApi.unsubscribe(subscription.endpoint)
}

export async function syncPush(userId) {
  if (!pushSupported) return
  if (localStorage.getItem(ACCOUNT_KEY) === userId && Notification.permission === 'granted') {
    await subscribe(userId)
  } else {
    const subscription = await currentSubscription()
    await subscription?.unsubscribe()
  }
}
