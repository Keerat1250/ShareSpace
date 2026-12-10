import { useState } from 'react'
import { adminApi } from '../../api'
import BookingCard from '../../components/bookings/BookingCard.jsx'
import Button from '../../components/ui/Button.jsx'
import Field from '../../components/ui/Field.jsx'
import Modal from '../../components/ui/Modal.jsx'
import { EmptyState, ErrorState, Loading, PageHeader } from '../../components/ui/states.jsx'
import Tabs from '../../components/ui/Tabs.jsx'
import useAsync from '../../hooks/useAsync.js'
import { formatDate } from '../../utils/format.js'
import DataTable from './DataTable.jsx'
import Details from './Details.jsx'

const ROLES = [
  ['ALL', 'All'],
  ['STUDENT', 'Students'],
  ['OWNER', 'Owners'],
]

const roleName = (user) => (user.role === 'OWNER' ? 'Owner' : 'Student')

const loadAll = () => Promise.all([adminApi.users(), adminApi.bookings(), adminApi.overdue()])

/** A student's own bookings, or the bookings of an owner's resources. */
const belongsTo = (booking, user) =>
  (user.role === 'OWNER' ? booking.ownerId : booking.studentId) === user.userId

function UserProfile({ user, bookings, overdue, onClose }) {
  const owner = user.role === 'OWNER'
  const history = bookings.filter((booking) => belongsTo(booking, user))
  const late = overdue.filter((row) => belongsTo(row.booking, user))

  const rows = [
    ['User ID', user.userId],
    ['Email', user.email],
    ['Phone', user.phone],
    ['Role', roleName(user)],
    ['Department', user.department],
    ...(owner
      ? [['Resources listed', user.totalResourcesListed]]
      : [
          ['Roll number', user.rollNumber],
          ['Active bookings', `${user.activeBookingsCount} of ${user.borrowLimit}`],
        ]),
    ['Registered', formatDate(user.registeredAt)],
  ]

  return (
    <Modal title={user.name} onClose={onClose}>
      <Details rows={rows} />

      <h3 className="mt-6 mb-2 text-lg font-bold">Overdue records</h3>
      {late.length === 0 ? (
        <p className="text-sm text-slate-400">Nothing is overdue.</p>
      ) : (
        <ul className="space-y-1 text-sm">
          {late.map(({ booking, daysOverdue }) => (
            <li key={booking.bookingId} className="font-medium text-rose-400">
              {booking.bookingId} · {booking.resourceName} · {daysOverdue} day(s) overdue
            </li>
          ))}
        </ul>
      )}

      <h3 className="mt-6 mb-3 text-lg font-bold">
        {owner ? 'Bookings of their resources' : 'Booking history'}
      </h3>
      {history.length === 0 ? (
        <p className="text-sm text-slate-400">No bookings yet.</p>
      ) : (
        <div className="space-y-3">
          {history.map((booking) => (
            <BookingCard
              key={booking.bookingId}
              booking={booking}
              viewer={owner ? 'OWNER' : 'STUDENT'}
            />
          ))}
        </div>
      )}

      <div className="mt-6 flex justify-end">
        <Button variant="outline" size="sm" onClick={onClose}>
          Close
        </Button>
      </div>
    </Modal>
  )
}

export default function UserManagement() {
  const { data, error, reload } = useAsync(loadAll)
  const [search, setSearch] = useState('')
  const [role, setRole] = useState('ALL')
  const [viewing, setViewing] = useState(null)

  const [users, bookings, overdue] = data ?? []
  const text = search.trim().toLowerCase()
  const shown = users?.filter(
    (user) =>
      (role === 'ALL' || user.role === role) &&
      [user.userId, user.name, user.email].some((value) => value.toLowerCase().includes(text)),
  )

  const columns = [
    ['User ID', (user) => <span className="whitespace-nowrap">{user.userId}</span>],
    ['Full name', (user) => <span className="font-semibold">{user.name}</span>],
    ['Email', (user) => <span className="wrap-break-word">{user.email}</span>],
    ['Role', roleName],
    ['Registered', (user) => formatDate(user.registeredAt)],
    [
      '',
      (user) => (
        <div className="flex justify-end">
          <Button variant="outline" size="sm" onClick={() => setViewing(user)}>
            View
          </Button>
        </div>
      ),
    ],
  ]

  return (
    <>
      <PageHeader title="User Management" subtitle="Registered students and owners. View only." />

      <Field
        label="Search by name, email or user ID"
        type="search"
        autoComplete="off"
        value={search}
        onChange={(event) => setSearch(event.target.value)}
        className="mb-4 max-w-md"
      />
      <Tabs options={ROLES} value={role} onChange={setRole} />

      {error ? (
        <ErrorState error={error} onRetry={reload} />
      ) : !shown ? (
        <Loading />
      ) : shown.length === 0 ? (
        <EmptyState title="No users match" />
      ) : (
        <DataTable columns={columns} rows={shown} rowKey={(user) => user.userId} />
      )}

      {viewing && (
        <UserProfile
          user={viewing}
          bookings={bookings}
          overdue={overdue}
          onClose={() => setViewing(null)}
        />
      )}
    </>
  )
}
