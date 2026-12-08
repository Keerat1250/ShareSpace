import { useState } from 'react'
import { bookingApi } from '../../api'
import BookingCard from '../../components/bookings/BookingCard.jsx'
import Button from '../../components/ui/Button.jsx'
import ConfirmModal from '../../components/ui/ConfirmModal.jsx'
import { EmptyState, ErrorState, Loading, PageHeader } from '../../components/ui/states.jsx'
import useAsync from '../../hooks/useAsync.js'

const DECISIONS = {
  approve: {
    title: 'Approve this request?',
    confirmLabel: 'Approve',
    success: 'Booking approved. Payment stays unpaid until you record the cash.',
    run: bookingApi.approve,
  },
  reject: {
    title: 'Reject this request?',
    confirmLabel: 'Reject',
    success: 'Booking rejected and stock restored.',
    run: bookingApi.reject,
  },
}

export default function Requests() {
  const { data: bookings, error, reload } = useAsync(bookingApi.forOwner)
  const [choice, setChoice] = useState(null) // { type, booking }
  // Oldest request first, as in Booking.findPendingByOwner
  const pending = bookings?.filter((b) => b.status === 'PENDING').reverse()
  const decision = choice && DECISIONS[choice.type]

  return (
    <>
      <PageHeader title="Booking requests" subtitle="Oldest requests are listed first." />

      {error ? (
        <ErrorState error={error} onRetry={reload} />
      ) : !pending ? (
        <Loading />
      ) : pending.length === 0 ? (
        <EmptyState title="No pending requests" text="New requests from students appear here." />
      ) : (
        <div className="space-y-4">
          {pending.map((booking) => (
            <BookingCard key={booking.bookingId} booking={booking} viewer="OWNER">
              <Button
                variant="outline"
                size="sm"
                onClick={() => setChoice({ type: 'reject', booking })}
              >
                Reject
              </Button>
              <Button variant="dark" size="sm" onClick={() => setChoice({ type: 'approve', booking })}>
                Approve
              </Button>
            </BookingCard>
          ))}
        </div>
      )}

      {decision && (
        <ConfirmModal
          title={decision.title}
          confirmLabel={decision.confirmLabel}
          success={decision.success}
          run={() => decision.run(choice.booking.bookingId)}
          onDone={reload}
          onClose={() => setChoice(null)}
        >
          <p>
            {choice.booking.studentName} wants {choice.booking.quantity} ×{' '}
            {choice.booking.resourceName} ({choice.booking.bookingId}).
          </p>
        </ConfirmModal>
      )}
    </>
  )
}
