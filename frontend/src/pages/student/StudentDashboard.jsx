import { CalendarClock, Clock, PackageCheck, Wallet } from 'lucide-react'
import { Link } from 'react-router-dom'
import { bookingApi } from '../../api'
import DueNote from '../../components/bookings/DueNote.jsx'
import CountUp from '../../components/motion/CountUp.jsx'
import Button from '../../components/ui/Button.jsx'
import Stat from '../../components/ui/Stat.jsx'
import StatusBadge from '../../components/ui/StatusBadge.jsx'
import { EmptyState, ErrorState, Loading, PageHeader } from '../../components/ui/states.jsx'
import { useAuth } from '../../context/AuthContext.js'
import useAsync from '../../hooks/useAsync.js'
import { daysUntil, formatDate, formatMoney } from '../../utils/format.js'

export default function StudentDashboard() {
  const { user } = useAuth()
  const { data: bookings, error, reload } = useAsync(bookingApi.mine)

  if (error) return <ErrorState error={error} onRetry={reload} />
  if (!bookings) return <Loading />

  const approved = bookings.filter((b) => b.status === 'APPROVED')
  const pending = bookings.filter((b) => b.status === 'PENDING')
  const overdue = approved.filter((b) => daysUntil(b.endDate) < 0)
  const unpaid = approved
    .filter((b) => b.paymentStatus === 'UNPAID')
    .reduce((sum, b) => sum + b.bookingAmount, 0)
  const toReturn = approved.toSorted((a, b) => a.endDate.localeCompare(b.endDate))

  return (
    <>
      <PageHeader title={`Hello, ${user.name}`} subtitle={`${user.rollNumber} · ${user.department}`}>
        <Button to="/student/browse" variant="dark" size="sm">
          Browse resources
        </Button>
      </PageHeader>

      <div className="grid gap-4 sm:grid-cols-2 xl:grid-cols-4">
        <Stat icon={PackageCheck} label={`active borrows of ${user.borrowLimit} allowed`}>
          <CountUp value={approved.length} />
          <span className="text-slate-400">/{user.borrowLimit}</span>
        </Stat>
        <Stat icon={Clock} label="requests awaiting approval" delay={0.05}>
          <CountUp value={pending.length} />
        </Stat>
        <Stat icon={CalendarClock} label="overdue returns" delay={0.1}>
          <span className={overdue.length ? 'text-rose-600' : undefined}>
            <CountUp value={overdue.length} />
          </span>
        </Stat>
        <Stat icon={Wallet} label="cash still to pay" delay={0.15}>
          {formatMoney(unpaid)}
        </Stat>
      </div>

      <div className="mt-8 grid gap-6 lg:grid-cols-2">
        <section>
          <h2 className="mb-3 text-xl font-bold">To return</h2>
          {toReturn.length === 0 ? (
            <EmptyState title="Nothing to return" text="Approved bookings appear here." />
          ) : (
            <ul className="space-y-3">
              {toReturn.map((b) => (
                <li key={b.bookingId} className="rounded-2xl border border-slate-200 bg-white p-4">
                  <p className="font-semibold">{b.resourceName}</p>
                  <p className="text-sm text-slate-500">Return by {formatDate(b.endDate)}</p>
                  <DueNote days={daysUntil(b.endDate)} />
                </li>
              ))}
            </ul>
          )}
        </section>

        <section>
          <div className="mb-3 flex items-center justify-between">
            <h2 className="text-xl font-bold">Recent bookings</h2>
            <Link to="/student/bookings" className="text-brand-700 text-sm font-semibold">
              View all
            </Link>
          </div>
          {bookings.length === 0 ? (
            <EmptyState title="No bookings yet" text="Request a resource to get started." />
          ) : (
            <ul className="divide-y divide-slate-100 rounded-2xl border border-slate-200 bg-white">
              {bookings.slice(0, 5).map((b) => (
                <li key={b.bookingId} className="flex items-center justify-between gap-3 p-4">
                  <div>
                    <p className="font-semibold">{b.resourceName}</p>
                    <p className="text-xs text-slate-500">{formatDate(b.startDate)}</p>
                  </div>
                  <StatusBadge status={b.status} />
                </li>
              ))}
            </ul>
          )}
        </section>
      </div>
    </>
  )
}
