import { useState } from 'react'
import { bookingApi } from '../../api'
import BookingCard from '../../components/bookings/BookingCard.jsx'
import Button from '../../components/ui/Button.jsx'
import Modal from '../../components/ui/Modal.jsx'
import { EmptyState, ErrorState, Loading, PageHeader } from '../../components/ui/states.jsx'
import Tabs from '../../components/ui/Tabs.jsx'
import { useToast } from '../../components/ui/toast.js'
import { useAuth } from '../../context/AuthContext.js'
import useAsync from '../../hooks/useAsync.js'

const TABS = ['ALL', 'PENDING', 'APPROVED', 'RETURNED', 'REJECTED', 'CANCELLED']

const ACTIONS = {
  cancel: {
    title: 'Cancel this request?',
    button: 'Cancel request',
    done: 'Request cancelled.',
    run: bookingApi.cancel,
  },
  return: {
    title: 'Return this item?',
    button: 'Mark as returned',
    done: 'Item marked as returned.',
    run: bookingApi.returnItem,
  },
}

export default function MyBookings() {
  const { refresh } = useAuth()
  const toast = useToast()
  const { data: bookings, error, reload } = useAsync(bookingApi.mine)
  const [tab, setTab] = useState('ALL')
  const [pending, setPending] = useState(null) // { type, booking }
  const [working, setWorking] = useState(false)

  const shown = bookings?.filter((b) => tab === 'ALL' || b.status === tab)
  const action = pending && ACTIONS[pending.type]
  // The backend cannot record payment after a return, so warn first.
  const unpaidReturn =
    pending?.type === 'return' &&
    pending.booking.paymentStatus === 'UNPAID' &&
    pending.booking.bookingAmount > 0

  async function confirm() {
    setWorking(true)
    try {
      await action.run(pending.booking.bookingId)
      toast(action.done)
    } catch (failure) {
      toast(failure.message, 'error')
    } finally {
      setWorking(false)
      setPending(null)
      reload()
      refresh()
    }
  }

  return (
    <>
      <PageHeader title="My bookings" subtitle="Track requests, cancel pending ones and return items." />

      <Tabs
        options={TABS.map((value) => [value, value[0] + value.slice(1).toLowerCase()])}
        value={tab}
        onChange={setTab}
      />

      {error ? (
        <ErrorState error={error} onRetry={reload} />
      ) : !shown ? (
        <Loading />
      ) : shown.length === 0 ? (
        <EmptyState title="No bookings here">
          <Button to="/student/browse" variant="dark" size="sm">
            Browse resources
          </Button>
        </EmptyState>
      ) : (
        <div className="space-y-4">
          {shown.map((booking) => (
            <BookingCard key={booking.bookingId} booking={booking}>
              {booking.status === 'PENDING' && (
                <Button
                  variant="outline"
                  size="sm"
                  onClick={() => setPending({ type: 'cancel', booking })}
                >
                  Cancel request
                </Button>
              )}
              {booking.status === 'APPROVED' && (
                <Button
                  variant="dark"
                  size="sm"
                  onClick={() => setPending({ type: 'return', booking })}
                >
                  Return item
                </Button>
              )}
            </BookingCard>
          ))}
        </div>
      )}

      {action && (
        <Modal title={action.title} onClose={() => setPending(null)}>
          <p className="mt-3 text-sm text-slate-600">
            {pending.booking.resourceName} ({pending.booking.bookingId})
          </p>
          {unpaidReturn && (
            <p className="mt-3 rounded-xl bg-amber-50 p-3 text-sm text-amber-900">
              This booking is still unpaid. Pay the owner and ask them to record it before you return
              the item. A payment cannot be recorded afterwards.
            </p>
          )}
          <div className="mt-6 flex justify-end gap-3">
            <Button variant="outline" size="sm" onClick={() => setPending(null)}>
              Not now
            </Button>
            <Button size="sm" onClick={confirm} disabled={working}>
              {working ? 'Working…' : action.button}
            </Button>
          </div>
        </Modal>
      )}
    </>
  )
}
