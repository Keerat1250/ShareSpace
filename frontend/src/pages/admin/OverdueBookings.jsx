import { useState } from 'react'
import { adminApi } from '../../api'
import Button from '../../components/ui/Button.jsx'
import { EmptyState, ErrorState, Loading, PageHeader } from '../../components/ui/states.jsx'
import useAsync from '../../hooks/useAsync.js'
import { formatDate } from '../../utils/format.js'
import BookingDetails from './BookingDetails.jsx'
import DataTable from './DataTable.jsx'

export default function OverdueBookings() {
  const { data: rows, error, reload } = useAsync(adminApi.overdue)
  const [viewing, setViewing] = useState(null) // a row

  const columns = [
    [
      'Booking',
      ({ booking }) => (
        <>
          <p className="font-semibold">{booking.resourceName}</p>
          <p className="text-xs whitespace-nowrap text-slate-400">{booking.bookingId}</p>
        </>
      ),
    ],
    [
      'Student',
      ({ student }) => (
        <>
          <p className="font-semibold">{student.name}</p>
          <p className="text-xs wrap-break-word text-slate-400">{student.email}</p>
        </>
      ),
    ],
    ['Owner', ({ booking }) => booking.ownerName],
    ['Qty', ({ booking }) => booking.quantity],
    ['Booked on', ({ booking }) => formatDate(booking.createdAt)],
    [
      'Expected return',
      ({ booking, daysOverdue }) => (
        <>
          <p className="whitespace-nowrap">{formatDate(booking.endDate)}</p>
          <p className="text-xs font-semibold text-rose-400">{daysOverdue} day(s) overdue</p>
        </>
      ),
    ],
    [
      '',
      (row) => (
        <div className="flex justify-end">
          <Button variant="outline" size="sm" onClick={() => setViewing(row)}>
            View
          </Button>
        </div>
      ),
    ],
  ]

  return (
    <>
      <PageHeader
        title="Overdue Bookings"
        subtitle="Approved bookings past their return date and not yet returned."
      />

      {error ? (
        <ErrorState error={error} onRetry={reload} />
      ) : !rows ? (
        <Loading />
      ) : rows.length === 0 ? (
        <EmptyState title="Nothing is overdue" />
      ) : (
        <DataTable columns={columns} rows={rows} rowKey={(row) => row.booking.bookingId} />
      )}

      {viewing && (
        <BookingDetails
          booking={viewing.booking}
          daysOverdue={viewing.daysOverdue}
          studentEmail={viewing.student.email}
          onClose={() => setViewing(null)}
        />
      )}
    </>
  )
}
