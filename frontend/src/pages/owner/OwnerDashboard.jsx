import { Boxes, CalendarClock, Inbox, Wallet } from 'lucide-react'
import { Link } from 'react-router-dom'
import { bookingApi, paymentApi, resourceApi } from '../../api'
import DueNote from '../../components/bookings/DueNote.jsx'
import CountUp from '../../components/motion/CountUp.jsx'
import AvailabilityBar from '../../components/resources/AvailabilityBar.jsx'
import Button from '../../components/ui/Button.jsx'
import Stat from '../../components/ui/Stat.jsx'
import { EmptyState, ErrorState, Loading, PageHeader } from '../../components/ui/states.jsx'
import { useAuth } from '../../context/AuthContext.js'
import useAsync from '../../hooks/useAsync.js'
import { daysUntil, formatDate, formatMoney } from '../../utils/format.js'

const loadAll = () => Promise.all([resourceApi.mine(), bookingApi.forOwner(), paymentApi.list()])

function SectionTitle({ title, to }) {
  return (
    <div className="mb-3 flex items-center justify-between">
      <h2 className="text-xl font-bold">{title}</h2>
      <Link to={to} className="text-brand-700 text-sm font-semibold">
        View all
      </Link>
    </div>
  )
}

export default function OwnerDashboard() {
  const { user } = useAuth()
  const { data, error, reload } = useAsync(loadAll)

  if (error) return <ErrorState error={error} onRetry={reload} />
  if (!data) return <Loading />

  const [resources, bookings, payments] = data
  const pending = bookings.filter((b) => b.status === 'PENDING').reverse()
  const outstanding = bookings
    .filter((b) => b.status === 'APPROVED')
    .toSorted((a, b) => a.endDate.localeCompare(b.endDate))
  const overdue = outstanding.filter((b) => daysUntil(b.endDate) < 0)
  const received = payments.reduce((sum, t) => sum + t.amount, 0)

  return (
    <>
      <PageHeader title={`Hello, ${user.name}`} subtitle={user.department}>
        <Button to="/owner/resources" variant="dark" size="sm">
          Manage resources
        </Button>
      </PageHeader>

      <div className="grid gap-4 sm:grid-cols-2 xl:grid-cols-4">
        <Stat icon={Boxes} label="resources listed">
          <CountUp value={resources.length} />
        </Stat>
        <Stat icon={Inbox} label="requests waiting for you" delay={0.05}>
          <CountUp value={pending.length} />
        </Stat>
        <Stat icon={CalendarClock} label={`items out, ${overdue.length} overdue`} delay={0.1}>
          <CountUp value={outstanding.length} />
        </Stat>
        <Stat icon={Wallet} label="cash received" delay={0.15}>
          {formatMoney(received)}
        </Stat>
      </div>

      <div className="mt-8 grid gap-6 lg:grid-cols-2">
        <section>
          <SectionTitle title="Pending requests" to="/owner/requests" />
          {pending.length === 0 ? (
            <EmptyState title="No pending requests" />
          ) : (
            <ul className="divide-y divide-slate-100 rounded-2xl border border-slate-200 bg-white">
              {pending.slice(0, 4).map((b) => (
                <li key={b.bookingId} className="p-4">
                  <p className="font-semibold">{b.resourceName}</p>
                  <p className="text-sm text-slate-500">
                    {b.studentName} · from {formatDate(b.startDate)}
                  </p>
                </li>
              ))}
            </ul>
          )}
        </section>

        <section>
          <SectionTitle title="Expected returns" to="/owner/bookings" />
          {outstanding.length === 0 ? (
            <EmptyState title="Nothing is out" />
          ) : (
            <ul className="divide-y divide-slate-100 rounded-2xl border border-slate-200 bg-white">
              {outstanding.slice(0, 4).map((b) => (
                <li key={b.bookingId} className="p-4">
                  <p className="font-semibold">{b.resourceName}</p>
                  <p className="text-sm text-slate-500">{b.studentName}</p>
                  <DueNote days={daysUntil(b.endDate)} />
                </li>
              ))}
            </ul>
          )}
        </section>
      </div>

      <section className="mt-8">
        <SectionTitle title="Availability" to="/owner/resources" />
        {resources.length === 0 ? (
          <EmptyState title="No resources listed" />
        ) : (
          <ul className="grid gap-4 rounded-3xl border border-slate-200 bg-white p-5 sm:grid-cols-2">
            {resources.map((r) => (
              <li key={r.resourceId}>
                <p className="mb-1 text-sm font-bold">{r.name}</p>
                <AvailabilityBar available={r.availableQuantity} total={r.totalQuantity} />
              </li>
            ))}
          </ul>
        )}
      </section>
    </>
  )
}
