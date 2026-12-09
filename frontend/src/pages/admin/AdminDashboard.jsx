import { Boxes, CalendarClock, ClockAlert, Users } from 'lucide-react'
import { Link } from 'react-router-dom'
import { adminApi, resourceApi } from '../../api'
import CountUp from '../../components/motion/CountUp.jsx'
import Stat from '../../components/ui/Stat.jsx'
import StatusBadge from '../../components/ui/StatusBadge.jsx'
import { ErrorState, Loading, PageHeader } from '../../components/ui/states.jsx'
import useAsync from '../../hooks/useAsync.js'
import { formatDate } from '../../utils/format.js'

const loadAll = () =>
  Promise.all([
    adminApi.users(),
    resourceApi.list(),
    adminApi.bookings(),
    adminApi.overdue(),
  ])

/** The five newest by the given date text. */
const latest = (list, dateOf) =>
  list.toSorted((a, b) => dateOf(b).localeCompare(dateOf(a))).slice(0, 5)

function Recent({ title, to, items }) {
  return (
    <section>
      <div className="mb-3 flex items-center justify-between gap-3">
        <h2 className="text-xl font-bold">{title}</h2>
        <Link to={to} className="text-brand-700 text-sm font-semibold">
          View all
        </Link>
      </div>
      <ul className="divide-y divide-slate-100 rounded-2xl border border-slate-200 bg-white">
        {items.length === 0 && <li className="p-4 text-sm text-slate-500">Nothing to show.</li>}
        {items.map(({ id, main, sub, side }) => (
          <li key={id} className="flex items-center justify-between gap-3 p-4">
            <div className="min-w-0">
              <p className="truncate font-semibold">{main}</p>
              <p className="truncate text-sm text-slate-500">{sub}</p>
            </div>
            <div className="shrink-0">{side}</div>
          </li>
        ))}
      </ul>
    </section>
  )
}

export default function AdminDashboard() {
  const { data, error, reload } = useAsync(loadAll)

  if (error) return <ErrorState error={error} onRetry={reload} />
  if (!data) return <Loading />

  const [users, resources, bookings, overdue] = data
  const stats = [
    [Users, 'Total Users', users.length],
    [Boxes, 'Total Resources', resources.length],
    [CalendarClock, 'Total Bookings', bookings.length],
    [ClockAlert, 'Currently Overdue Bookings', overdue.length],
  ]

  return (
    <>
      <PageHeader title="Dashboard" subtitle="An overview of ShareSpace." />

      <div className="grid gap-4 sm:grid-cols-2 xl:grid-cols-4">
        {stats.map(([icon, label, value], index) => (
          <Stat key={label} icon={icon} label={label} delay={index * 0.05}>
            <CountUp value={value} />
          </Stat>
        ))}
      </div>

      {/* grid-cols-1 lets long lines shorten on phones instead of widening the page. */}
      <div className="mt-8 grid grid-cols-1 gap-6 lg:grid-cols-2">
        <Recent
          title="Recently added users"
          to="/admin/users"
          items={latest(users, (u) => u.registeredAt).map((u) => ({
            id: u.userId,
            main: u.name,
            sub: `${u.role === 'OWNER' ? 'Owner' : 'Student'} · ${u.userId}`,
            side: <span className="text-sm text-slate-500">{formatDate(u.registeredAt)}</span>,
          }))}
        />
        <Recent
          title="Recently created bookings"
          to="/admin/bookings"
          items={latest(bookings, (b) => b.createdAt).map((b) => ({
            id: b.bookingId,
            main: b.resourceName,
            sub: `${b.studentName} · ${b.bookingId} · ${formatDate(b.createdAt)}`,
            side: <StatusBadge status={b.status} />,
          }))}
        />
        <Recent
          title="Recently overdue"
          to="/admin/overdue"
          items={latest(overdue, (row) => row.booking.endDate).map(({ booking, daysOverdue }) => ({
            id: booking.bookingId,
            main: booking.resourceName,
            sub: `${booking.studentName} · due ${formatDate(booking.endDate)}`,
            side: <span className="text-sm font-semibold text-rose-600">{daysOverdue} day(s)</span>,
          }))}
        />
      </div>
    </>
  )
}
