import { ArrowLeft, MapPin, UserRound } from 'lucide-react'
import { useCallback, useState } from 'react'
import { Link, useLocation, useParams } from 'react-router-dom'
import { resourceApi } from '../../api'
import { CATEGORIES } from '../../components/resources/categories.js'
import ProductPhoto from '../../components/resources/ProductPhoto.jsx'
import { photoFor } from '../../components/resources/products.js'
import Button from '../../components/ui/Button.jsx'
import { ErrorState, Loading } from '../../components/ui/states.jsx'
import { useAuth } from '../../context/AuthContext.js'
import useAsync from '../../hooks/useAsync.js'
import { formatMoney, formatPrice } from '../../utils/format.js'
import BookingForm from './BookingForm.jsx'

function Notice({ children }) {
  return <p className="rounded-xl bg-white/5 p-5 text-sm text-slate-300">{children}</p>
}

function RequestSent({ booking }) {
  return (
    <div className="bg-brand-400/10 border-brand-400/40 rounded-xl border p-5">
      <h3 className="text-lg font-bold text-white">Request sent</h3>
      <p className="mt-1 text-sm text-slate-300">
        {booking.bookingId} is waiting for {booking.ownerName} to approve it. Amount:{' '}
        <strong>{formatMoney(booking.bookingAmount)}</strong>, payable in cash.
      </p>
      <div className="mt-4 flex flex-wrap items-center gap-4">
        <Button to="/student/bookings" size="sm">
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
      <div className="rounded-xl bg-white/5 p-5">
        <p className="text-sm text-slate-300">Log in as a student to request this resource.</p>
        <Button to="/login" state={{ from: location.pathname }} size="sm" className="mt-3">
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
    <Link to={backPath} className="text-brand-300 mb-5 inline-flex items-center gap-2 text-sm font-semibold">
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

  const { label } = CATEGORIES[resource.category] ?? CATEGORIES.OTHER
  const facts = [
    ['Daily fee', formatPrice(resource.pricePerDay)],
    ['Available', `${resource.availableQuantity} of ${resource.totalQuantity}`],
    ['Location', resource.location, MapPin],
    ['Owner', resource.ownerName, UserRound],
  ]

  return (
    <>
      {back}
      <div className="grid gap-x-12 gap-y-8 lg:grid-cols-[minmax(0,32rem)_1fr]">
        <div className="self-start">
          <ProductPhoto resource={resource} className="rounded-2xl" />
          {!resource.imageUrl && photoFor(resource) && (
            <p className="mt-2 text-xs text-slate-400">
              Representative photo. The item you receive may be a different model.
            </p>
          )}
        </div>

        <div>
          <p className="text-brand-300 text-xs font-semibold tracking-wider uppercase">
            {label} · {resource.resourceId}
          </p>
          <h1 className="mt-1 text-3xl font-extrabold text-white sm:text-4xl">{resource.name}</h1>
          <p className="mt-3 text-lg text-slate-300">{resource.description}</p>

          <dl className="mt-6 grid grid-cols-2 border-t border-white/10 text-sm">
            {facts.map(([term, value, Icon]) => (
              <div key={term} className="border-b border-white/10 py-3">
                <dt className="text-slate-400">{term}</dt>
                <dd className="mt-0.5 flex items-center gap-1.5 text-base font-bold text-white">
                  {Icon && <Icon className="size-4 shrink-0" aria-hidden="true" />}
                  {value}
                </dd>
              </div>
            ))}
          </dl>

          <div className="mt-8">
            <h2 className="mb-4 text-2xl font-bold text-white">Request this resource</h2>
            <RequestPanel resource={resource} onBooked={reload} />
          </div>
        </div>
      </div>
    </>
  )
}
