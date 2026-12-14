import { Info } from 'lucide-react'
import { useState } from 'react'
import { useSearchParams } from 'react-router-dom'
import { bookingApi, paymentApi } from '../../api'
import BookingCard from '../../components/bookings/BookingCard.jsx'
import Button from '../../components/ui/Button.jsx'
import ConfirmModal from '../../components/ui/ConfirmModal.jsx'
import Field from '../../components/ui/Field.jsx'
import { EmptyState, ErrorState, Loading, PageHeader } from '../../components/ui/states.jsx'
import Tabs from '../../components/ui/Tabs.jsx'
import useAsync from '../../hooks/useAsync.js'
import { formatMoney } from '../../utils/format.js'

const TABS = [
  ['OUTSTANDING', 'Outstanding returns'],
  ['UNPAID', 'Awaiting payment'],
  ['ALL', 'All history'],
]

const filters = {
  // Approved and not yet returned, most urgent first
  OUTSTANDING: (list) =>
    list.filter((b) => b.status === 'APPROVED').toSorted((a, b) => a.endDate.localeCompare(b.endDate)),
  UNPAID: (list) => list.filter((b) => b.status === 'APPROVED' && b.paymentStatus === 'UNPAID'),
  ALL: (list) => list,
}

function PaymentModal({ booking, onDone, onClose }) {
  const [amount, setAmount] = useState(String(booking.bookingAmount))

  return (
    <ConfirmModal
      title="Record cash payment"
      confirmLabel="Record payment"
      success="Cash payment recorded."
      run={() => paymentApi.record(booking.bookingId, amount.trim() === '' ? NaN : Number(amount))}
      onDone={onDone}
      onClose={onClose}
    >
      <p>
        {booking.studentName} · {booking.resourceName} ({booking.bookingId}). Expected:{' '}
        <strong>{formatMoney(booking.bookingAmount)}</strong>
      </p>
      <Field
        label="Cash received (₹)"
        type="number"
        min="0"
        step="0.01"
        value={amount}
        onChange={(event) => setAmount(event.target.value)}
      />
    </ConfirmModal>
  )
}

function ReturnModal({ booking, onDone, onClose }) {
  return (
    <ConfirmModal
      title="Confirm return?"
      confirmLabel="Confirm return"
      success="Return confirmed and stock updated."
      run={() => bookingApi.confirmReturn(booking.bookingId)}
      onDone={onDone}
      onClose={onClose}
    >
      <p>
        {booking.studentName} · {booking.resourceName} × {booking.quantity} ({booking.bookingId}).
        Confirm only after you have the item back.
      </p>
      {booking.paymentStatus === 'UNPAID' && (
        <p className="rounded-xl bg-amber-400/10 px-4 py-3 text-amber-200">
          This booking is unpaid. Payment cannot be recorded after a return, so record any cash
          first.
        </p>
      )}
    </ConfirmModal>
  )
}

export default function OwnerBookings() {
  const { data: bookings, error, reload } = useAsync(bookingApi.forOwner)
  const [params] = useSearchParams()
  // A booking opened from a notification may already be returned, so show everything.
  const [tab, setTab] = useState(params.has('booking') ? 'ALL' : 'OUTSTANDING')
  const [paying, setPaying] = useState(null)
  const [returning, setReturning] = useState(null)
  const shown = bookings && filters[tab](bookings)

  return (
    <>
      <PageHeader title="Bookings and returns" subtitle="Follow due dates and record cash payments." />

      <p className="mb-5 flex gap-3 rounded-2xl border border-sky-400/30 bg-sky-400/10 p-4 text-sm text-sky-200">
        <Info className="size-5 shrink-0" aria-hidden="true" />
        You or the student can confirm a return. Record the cash first, because it cannot be recorded
        after a return.
      </p>

      <Tabs options={TABS} value={tab} onChange={setTab} />

      {error ? (
        <ErrorState error={error} onRetry={reload} />
      ) : !shown ? (
        <Loading />
      ) : shown.length === 0 ? (
        <EmptyState title="Nothing here" />
      ) : (
        <div className="space-y-4">
          {shown.map((booking) => (
            <BookingCard key={booking.bookingId} booking={booking} viewer="OWNER">
              {booking.status === 'APPROVED' && (
                <>
                  <Button variant="outline" size="sm" onClick={() => setReturning(booking)}>
                    Confirm return
                  </Button>
                  {booking.paymentStatus === 'UNPAID' && (
                    <Button size="sm" onClick={() => setPaying(booking)}>
                      Record payment
                    </Button>
                  )}
                </>
              )}
            </BookingCard>
          ))}
        </div>
      )}

      {paying && <PaymentModal booking={paying} onDone={reload} onClose={() => setPaying(null)} />}
      {returning && (
        <ReturnModal booking={returning} onDone={reload} onClose={() => setReturning(null)} />
      )}
    </>
  )
}
