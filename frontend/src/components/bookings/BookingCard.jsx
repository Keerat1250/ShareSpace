import { Check } from 'lucide-react'
import { useEffect, useRef } from 'react'
import { useSearchParams } from 'react-router-dom'
import { daysUntil, formatDate, formatMoney } from '../../utils/format.js'
import StatusBadge from '../ui/StatusBadge.jsx'
import DueNote from './DueNote.jsx'

const STAGES = ['PENDING', 'APPROVED', 'RETURNED']
const STAGE_LABELS = ['Requested', 'Approved', 'Returned']

/** Progress bar for the normal path. Rejected and cancelled show only the badge. */
function Tracker({ status }) {
  const current = STAGES.indexOf(status)
  if (current < 0) return null

  return (
    <ol className="mt-4 flex items-center gap-2 text-xs">
      {STAGE_LABELS.map((label, i) => (
        <li key={label} className="flex flex-1 items-center gap-2 last:flex-none">
          <span
            className={`grid size-5 place-items-center rounded-full ${
              i <= current ? 'bg-brand-500 text-white' : 'bg-white/10 text-slate-400'
            }`}
          >
            {i <= current ? <Check className="size-3" aria-hidden="true" /> : i + 1}
          </span>
          <span className={i <= current ? 'font-semibold' : 'text-slate-400'}>{label}</span>
          {i < STAGE_LABELS.length - 1 && (
            <span className={`h-0.5 flex-1 ${i < current ? 'bg-brand-500' : 'bg-white/10'}`} />
          )}
        </li>
      ))}
    </ol>
  )
}

export default function BookingCard({ booking, viewer = 'STUDENT', children }) {
  // The booking a notification was opened for (?booking=...) is outlined and scrolled to.
  const [params] = useSearchParams()
  const opened = params.get('booking') === booking.bookingId
  const card = useRef(null)
  useEffect(() => {
    if (opened) card.current.scrollIntoView({ block: 'center' })
  }, [opened])

  return (
    <article ref={card} className={`card p-5 ${opened ? 'outline-brand-400 outline-2' : ''}`}>
      <div className="flex flex-wrap items-start justify-between gap-3">
        <div>
          <p className="text-xs font-semibold text-slate-400">{booking.bookingId}</p>
          <h3 className="text-lg font-bold">
            {booking.resourceName}
            {booking.quantity > 1 && ` × ${booking.quantity}`}
          </h3>
          <p className="text-sm text-slate-400">
            {formatDate(booking.startDate)} – {formatDate(booking.endDate)} · {booking.durationDays}{' '}
            day(s) ·{' '}
            {viewer === 'OWNER'
              ? `Student: ${booking.studentName} (${booking.studentId})`
              : `Owner: ${booking.ownerName}`}
          </p>
          <p className="mt-1 text-sm text-slate-300">{booking.purpose}</p>
        </div>
        <div className="ml-auto flex flex-col items-end gap-2">
          <p className="font-display text-lg font-bold">{formatMoney(booking.bookingAmount)}</p>
          <div className="flex gap-2">
            <StatusBadge status={booking.status} />
            {booking.status === 'APPROVED' && <StatusBadge status={booking.paymentStatus} />}
          </div>
        </div>
      </div>

      <Tracker status={booking.status} />
      {booking.status === 'APPROVED' && <DueNote days={daysUntil(booking.endDate)} />}
      {children && <div className="mt-4 flex flex-wrap justify-end gap-3">{children}</div>}
    </article>
  )
}
