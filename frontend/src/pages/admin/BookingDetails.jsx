import Button from '../../components/ui/Button.jsx'
import Modal from '../../components/ui/Modal.jsx'
import StatusBadge from '../../components/ui/StatusBadge.jsx'
import { formatDate, formatMoney } from '../../utils/format.js'
import Details from './Details.jsx'

/** Everything about one booking. Read-only: the admin cannot act on bookings. */
export default function BookingDetails({ booking, daysOverdue, studentEmail, onClose }) {
  const rows = [
    ['Status', <StatusBadge key="status" status={booking.status} />],
    ['Payment', <StatusBadge key="payment" status={booking.paymentStatus} />],
    ['Resource', `${booking.resourceName} (${booking.resourceId})`],
    ['Quantity', booking.quantity],
    ['Student', `${booking.studentName} (${booking.studentId})`],
    ...(studentEmail ? [['Student email', studentEmail]] : []),
    ['Owner', `${booking.ownerName} (${booking.ownerId})`],
    ['Booking date', formatDate(booking.createdAt)],
    ['Start date', formatDate(booking.startDate)],
    ['Expected return', formatDate(booking.endDate)],
    ['Duration', `${booking.durationDays} day(s)`],
    ...(daysOverdue ? [['Days overdue', daysOverdue]] : []),
    ['Amount', formatMoney(booking.bookingAmount)],
    ['Purpose', booking.purpose],
  ]

  return (
    <Modal title={`Booking ${booking.bookingId}`} onClose={onClose}>
      <Details rows={rows} />
      <div className="mt-6 flex justify-end">
        <Button variant="outline" size="sm" onClick={onClose}>
          Close
        </Button>
      </div>
    </Modal>
  )
}
