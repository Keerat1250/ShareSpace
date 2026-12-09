import { ArrowLeft, MapPin, UserRound } from 'lucide-react'
import { useCallback, useState } from 'react'
import { Link, useLocation, useParams } from 'react-router-dom'
import { resourceApi } from '../../api'
import { CATEGORIES } from '../../components/resources/categories.js'
import Button from '../../components/ui/Button.jsx'
import { ErrorState, Loading } from '../../components/ui/states.jsx'
import { useAuth } from '../../context/AuthContext.js'
import useAsync from '../../hooks/useAsync.js'
import { formatMoney, formatPrice } from '../../utils/format.js'
import BookingForm from './BookingForm.jsx'

function Notice({ children }) {
  return <p className="rounded-2xl bg-slate-100 p-5 text-sm text-slate-600">{children}</p>
}

function RequestSent({ booking }) {
  return (
    <div className="bg-brand-400/10 border-brand-400/40 rounded-2xl border p-5">
      <h3 className="text-lg font-bold">Request sent</h3>
      <p className="mt-1 text-sm text-slate-600">
        {booking.bookingId} is waiting for {booking.ownerName} to approve it. Amount:{' '}
        <strong>{formatMoney(booking.bookingAmount)}</strong>, payable in cash.
      </p>
      <div className="mt-4 flex flex-wrap items-center gap-4">
        <Button to="/student/bookings" variant="dark" size="sm">
          Track my bookings
        </Button>
        <Link to="/student/browse" className="text-sm font-semibold underline">
          Keep browsing
        </Link>
      </div>
    </div>
  )
}

function RequestPanel({ resource, onBooked }) {
  const { user, refresh } = useAuth()
  const location = useLocation()
  const isStudent = user?.role === 'STUDENT'
  const loader = useCallback(
    () => (isStudent ? resourceApi.eligibility(resource.resourceId) : Promise.resolve(null)),
    [isStudent, resource.resourceId],
  )
  const { data: eligibility, error } = useAsync(loader)
  const [created, setCreated] = useState(null)

  if (created) return <RequestSent booking={created} />

  if (!user) {
    return (
      <div className="rounded-2xl bg-slate-100 p-5">
        <p className="text-sm text-slate-600">Log in as a student to request this resource.</p>
        <Button to="/login" state={{ from: location.pathname }} variant="dark" size="sm" className="mt-3">
          Log in
        </Button>
      </div>
    )
  }
  if (!isStudent) return <Notice>Only student accounts can request bookings.</Notice>
  if (resource.availableQuantity === 0) {
    return <Notice>This resource is out of stock right now.</Notice>
  }
  if (error) return <ErrorState error={error} />
  if (!eligibility) return <Loading rows={1} />
  if (!eligibility.eligible) {
    return <Notice>You are not eligible: borrow limit reached or account inactive.</Notice>
  }
  return (
    <BookingForm
      resource={resource}
      onBooked={(booking) => {
        setCreated(booking)
        onBooked()
        refresh()
      }}
    />
  )
}

export default function ResourceDetails({ backPath }) {
  const { id } = useParams()
  const loader = useCallback(() => resourceApi.get(id), [id])
  const { data: resource, error, reload } = useAsync(loader)

  const back = (
    <Link to={backPath} className="mb-5 inline-flex items-center gap-2 text-sm font-semibold">
      <ArrowLeft className="size-4" aria-hidden="true" />
      All resources
    </Link>
  )

  if (error || !resource) {
    return (
      <>
        {back}
        {error ? <ErrorState error={error} /> : <Loading />}
      </>
    )
  }

  const { label, icon: Icon, tone } = CATEGORIES[resource.category] ?? CATEGORIES.OTHER

  return (
    <>
      {back}
      <div className="grid gap-6 lg:grid-cols-[1fr_1.4fr]">
        <div className="self-start overflow-hidden rounded-3xl border border-slate-200 bg-white">
          <div className={`grid h-48 place-items-center bg-linear-to-br ${tone}`}>
            <Icon className="size-20 text-white" aria-hidden="true" />
          </div>
          <dl className="grid grid-cols-2 gap-4 p-6 text-sm">
            <div>
              <dt className="text-slate-500">Daily fee</dt>
              <dd className="font-bold">{formatPrice(resource.pricePerDay)}</dd>
            </div>
            <div>
              <dt className="text-slate-500">Available</dt>
              <dd className="font-bold">
                {resource.availableQuantity} of {resource.totalQuantity}
              </dd>
            </div>
            <div>
              <dt className="text-slate-500">Location</dt>
              <dd className="flex items-center gap-1 font-bold">
                <MapPin className="size-3.5" aria-hidden="true" />
                {resource.location}
              </dd>
            </div>
            <div>
              <dt className="text-slate-500">Owner</dt>
              <dd className="flex items-center gap-1 font-bold">
                <UserRound className="size-3.5" aria-hidden="true" />
                {resource.ownerName}
              </dd>
            </div>
          </dl>
        </div>

        <div>
          <p className="text-brand-700 text-xs font-semibold tracking-wider uppercase">
            {label} · {resource.resourceId}
          </p>
          <h1 className="mt-1 text-3xl font-bold">{resource.name}</h1>
          <p className="mt-3 text-slate-600">{resource.description}</p>

          <div className="mt-6 rounded-3xl border border-slate-200 bg-white p-6">
            <h2 className="mb-4 text-xl font-bold">Request this resource</h2>
            <RequestPanel resource={resource} onBooked={reload} />
          </div>
        </div>
      </div>
    </>
  )
}
