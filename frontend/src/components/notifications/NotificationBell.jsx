import { Bell, Check } from 'lucide-react'
import { useCallback, useEffect, useRef, useState } from 'react'
import { useLocation, useNavigate } from 'react-router-dom'
import { notificationApi } from '../../api'
import { formatDateTime } from '../../utils/format.js'
import { Loading } from '../ui/states.jsx'
import { useToast } from '../ui/toast.js'

// The same titles as the popups in public/sw.js.
const TITLES = {
  REQUESTED: 'New booking request',
  APPROVED: 'Booking approved',
  REJECTED: 'Booking rejected',
  DUE_SOON: 'Return due soon',
  OVERDUE: 'Booking overdue',
  RETURNED: 'Return confirmed',
}

/**
 * Loads the history, and again on every page change, when the window is focused
 * and when a push arrives. There is no timer.
 */
function useNotifications() {
  const { pathname } = useLocation()
  const [data, setData] = useState(null) // { unread, items }
  const [failed, setFailed] = useState(false)

  const refresh = useCallback(
    () =>
      notificationApi.list().then(
        (result) => {
          setData(result)
          setFailed(false)
        },
        () => setFailed(true),
      ),
    [],
  )

  useEffect(() => {
    refresh()
  }, [refresh, pathname])

  useEffect(() => {
    const pushed = ({ data }) => data?.type === 'new-notification' && refresh()
    window.addEventListener('focus', refresh)
    navigator.serviceWorker?.addEventListener('message', pushed)
    return () => {
      window.removeEventListener('focus', refresh)
      navigator.serviceWorker?.removeEventListener('message', pushed)
    }
  }, [refresh])

  return { data, failed, refresh }
}

function Item({ item, onOpen, onRead }) {
  return (
    <li className={`flex items-start gap-1 ${item.read ? '' : 'bg-raised'}`}>
      <button
        type="button"
        onClick={() => onOpen(item)}
        className="flex min-w-0 flex-1 cursor-pointer gap-3 py-3 pr-2 pl-4 text-left hover:bg-white/5"
      >
        <span
          aria-hidden="true"
          className={`mt-1.5 size-2 shrink-0 rounded-full ${item.read ? '' : 'bg-brand-400'}`}
        />
        <span className="min-w-0">
          <span
            className={`block text-sm ${item.read ? 'font-medium text-slate-300' : 'font-semibold text-white'}`}
          >
            {TITLES[item.type] ?? 'ShareSpace'}
            {!item.read && <span className="sr-only"> (unread)</span>}
          </span>
          <span className="block text-sm wrap-break-word text-slate-400">{item.message}</span>
          <span className="mt-1 block text-xs text-slate-500">
            {formatDateTime(item.createdAt)} · {item.bookingId}
          </span>
        </span>
      </button>
      {!item.read && (
        <button
          type="button"
          onClick={() => onRead(item.id)}
          className="hover:text-brand-300 mt-2 mr-2 shrink-0 cursor-pointer rounded-lg p-2 text-slate-400 hover:bg-white/10"
          aria-label="Mark as read"
          title="Mark as read"
        >
          <Check className="size-4" aria-hidden="true" />
        </button>
      )}
    </li>
  )
}

/** The bell and its history panel, for students and owners. */
export default function NotificationBell() {
  const { data, failed, refresh } = useNotifications()
  const [open, setOpen] = useState(false)
  const area = useRef(null)
  const navigate = useNavigate()
  const toast = useToast()
  const unread = data?.unread ?? 0

  // A click anywhere else, or Escape, closes the panel.
  useEffect(() => {
    if (!open) return
    const outside = (event) => !area.current.contains(event.target) && setOpen(false)
    const escape = (event) => event.key === 'Escape' && setOpen(false)
    document.addEventListener('pointerdown', outside)
    document.addEventListener('keydown', escape)
    return () => {
      document.removeEventListener('pointerdown', outside)
      document.removeEventListener('keydown', escape)
    }
  }, [open])

  /** Saves a change, then shows what the server now says. */
  async function change(action) {
    try {
      await action()
    } catch (failure) {
      toast(failure.message, 'error')
    }
    await refresh()
  }

  async function openBooking(item) {
    setOpen(false)
    if (!item.read) await change(() => notificationApi.markRead(item.id))
    // That page shows a message instead if the booking is not this user's.
    navigate(`/bookings/${encodeURIComponent(item.bookingId)}`)
  }

  return (
    <div ref={area}>
      <button
        type="button"
        onClick={() => {
          if (!open) refresh()
          setOpen(!open)
        }}
        className="relative cursor-pointer rounded-full p-2 text-white hover:bg-white/10"
        aria-label={unread ? `Notifications, ${unread} unread` : 'Notifications'}
        aria-expanded={open}
      >
        <Bell className="size-5.5" aria-hidden="true" />
        {unread > 0 && (
          <span
            aria-hidden="true"
            className="bg-brand-400 text-ink-950 absolute -top-0.5 -right-0.5 grid h-4.5 min-w-4.5 place-items-center rounded-full px-1 text-[0.65rem] font-bold"
          >
            {unread > 99 ? '99+' : unread}
          </span>
        )}
      </button>

      {open && (
        // Placed against the header: full width on phones, a compact panel from sm up.
        <section
          aria-label="Notifications"
          className="card absolute inset-x-2 top-full mt-2 overflow-hidden shadow-2xl sm:right-4 sm:left-auto sm:w-96 lg:right-8"
        >
          <div className="border-line flex items-center justify-between gap-3 border-b px-4 py-3">
            <h2 className="text-base font-bold text-white">Notifications</h2>
            <button
              type="button"
              onClick={() => change(notificationApi.markAllRead)}
              disabled={unread === 0}
              className="text-brand-300 cursor-pointer text-sm font-semibold hover:underline disabled:cursor-default disabled:text-slate-500 disabled:no-underline"
            >
              Mark all as read
            </button>
          </div>

          {failed && (
            <p role="alert" className="flex justify-between gap-3 px-4 py-3 text-sm text-rose-300">
              Could not load notifications.
              <button type="button" onClick={refresh} className="cursor-pointer font-semibold underline">
                Try again
              </button>
            </p>
          )}

          {!data ? (
            !failed && (
              <div className="p-4">
                <Loading rows={2} />
              </div>
            )
          ) : data.items.length === 0 ? (
            <div className="px-4 py-10 text-center">
              <Bell className="text-gold-300 mx-auto size-7" aria-hidden="true" />
              <p className="mt-3 text-sm font-semibold text-white">No notifications yet</p>
              <p className="mt-1 text-sm text-slate-400">Booking updates will appear here.</p>
            </div>
          ) : (
            <ul className="divide-line max-h-[min(28rem,calc(100dvh-10rem))] divide-y overflow-y-auto">
              {data.items.map((item) => (
                <Item
                  key={item.id}
                  item={item}
                  onOpen={openBooking}
                  onRead={(id) => change(() => notificationApi.markRead(id))}
                />
              ))}
            </ul>
          )}
        </section>
      )}
    </div>
  )
}
