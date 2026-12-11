import { Bell, BellOff, BellRing } from 'lucide-react'
import { useEffect, useState } from 'react'
import { ApiError } from '../../api'
import { useAuth } from '../../context/AuthContext.js'
import { disablePush, enablePush, isPushEnabled, pushSupported } from '../../utils/push.js'
import Button from '../ui/Button.jsx'
import { useToast } from '../ui/toast.js'

const STATES = {
  on: {
    icon: BellRing,
    label: 'On',
    text: 'This browser alerts you about your bookings, even when the ShareSpace tab is closed.',
  },
  off: {
    icon: Bell,
    label: 'Off',
    text: 'Get an alert about booking requests, decisions, due dates and returns. Your browser will ask for permission, which it needs to show alerts.',
  },
  blocked: {
    icon: BellOff,
    label: 'Blocked',
    text: 'Your browser is blocking notifications from ShareSpace. To allow them, select the icon at the left of the address bar, set Notifications to Allow, then reload this page.',
  },
  unsupported: {
    icon: BellOff,
    label: 'Not available',
    text: 'This browser does not support push notifications.',
  },
}

/** Turns push notifications on or off for this browser. */
export default function PushSettings() {
  const { user } = useAuth()
  const toast = useToast()
  const [enabled, setEnabled] = useState(false)
  const [working, setWorking] = useState(false)

  useEffect(() => {
    isPushEnabled(user.userId).then(setEnabled)
  }, [user.userId])

  const state = !pushSupported
    ? 'unsupported'
    : Notification.permission === 'denied'
      ? 'blocked'
      : enabled
        ? 'on'
        : 'off'
  const { icon: Icon, label, text } = STATES[state]

  async function change(action) {
    setWorking(true)
    try {
      await action(user.userId)
    } catch (failure) {
      toast(
        failure instanceof ApiError ? failure.message : 'This browser could not change notifications.',
        'error',
      )
    }
    setEnabled(await isPushEnabled(user.userId))
    setWorking(false)
  }

  return (
    <section className="card flex flex-wrap items-center gap-4 p-6">
      <Icon
        className={`size-6 shrink-0 ${state === 'on' ? 'text-brand-300' : 'text-slate-400'}`}
        aria-hidden="true"
      />
      <div className="min-w-60 flex-1">
        <h2 className="text-lg font-bold">
          Notifications: <span role="status">{label}</span>
        </h2>
        <p className="mt-1 text-sm text-slate-400">{text}</p>
      </div>
      {state === 'off' && (
        <Button size="sm" onClick={() => change(enablePush)} disabled={working}>
          {working ? 'Working…' : 'Enable notifications'}
        </Button>
      )}
      {state === 'on' && (
        <Button variant="outline" size="sm" onClick={() => change(disablePush)} disabled={working}>
          {working ? 'Working…' : 'Turn off'}
        </Button>
      )}
    </section>
  )
}
