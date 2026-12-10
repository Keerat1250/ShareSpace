import { useState } from 'react'
import { adminApi } from '../../api'
import Button from '../../components/ui/Button.jsx'
import StatusBadge from '../../components/ui/StatusBadge.jsx'
import { EmptyState, ErrorState, Loading, PageHeader } from '../../components/ui/states.jsx'
import Tabs from '../../components/ui/Tabs.jsx'
import useAsync from '../../hooks/useAsync.js'
import { formatDate } from '../../utils/format.js'
import BookingDetails from './BookingDetails.jsx'
import DataTable from './DataTable.jsx'

const FILTERS = [
  ['ALL', 'All'],
  ['PENDING', 'Pending'],
  ['APPROVED', 'Approved'],
  ['REJECTED', 'Rejected'],
  ['RETURNED', 'Returned'],
  ['CANCELLED', 'Cancelled'],
  ['OVERDUE', 'Overdue'],
]

const loadAll = () => Promise.all([adminApi.bookings(), adminApi.overdue()])

export default function BookingManagement() {
  const { data, error, reload } = useAsync(loadAll)
  const [filter, setFilter] = useState('ALL')
  const [viewing, setViewing] = useState(null)

  const [bookings, overdue] = data ?? []
  // The server decides what is overdue; the page only looks the answer up.
  const daysLate = new Map(overdue?.map((row) => [row.booking.bookingId, row.daysOverdue]))
  const shown = bookings?.filter((b) => {
    if (filter === 'ALL') return true
    return filter === 'OVERDUE' ? daysLate.has(b.bookingId) : b.status === filter
  })

  const columns = [
    [
      'Booking',
      (b) => (
        <>
          <p className="font-semibold">{b.resourceName}</p>
          <p className="text-xs whitespace-nowrap text-slate-400">{b.bookingId}</p>
        </>
      ),
    ],
    ['Student', (b) => b.studentName],
    ['Owner', (b) => b.ownerName],
    ['Qty', (b) => b.quantity],
    ['Start', (b) => formatDate(b.startDate)],
    ['Expected return', (b) => formatDate(b.endDate)],
    [
      'Status',
      (b) => (
        <div className="flex flex-col items-end gap-1 @4xl:items-start">
          <StatusBadge status={b.status} />
          {daysLate.has(b.bookingId) && <StatusBadge status="OVERDUE" />}
        </div>
      ),
    ],
    ['Payment', (b) => <StatusBadge status={b.paymentStatus} />],
    [
      '',
      (b) => (
        <div className="flex justify-end">
          <Button variant="outline" size="sm" onClick={() => setViewing(b)}>
            View
          </Button>
        </div>
      ),
    ],
  ]

  return (
    <>
      <PageHeader title="Booking Management" subtitle="All bookings across ShareSpace. View only." />
      <Tabs options={FILTERS} value={filter} onChange={setFilter} />

      {error ? (
        <ErrorState error={error} onRetry={reload} />
      ) : !shown ? (
        <Loading />
      ) : shown.length === 0 ? (
        <EmptyState title="No bookings here" />
      ) : (
        <DataTable columns={columns} rows={shown} rowKey={(b) => b.bookingId} />
      )}

      {viewing && (
        <BookingDetails
          booking={viewing}
          daysOverdue={daysLate.get(viewing.bookingId)}
          onClose={() => setViewing(null)}
        />
      )}
    </>
  )
}
