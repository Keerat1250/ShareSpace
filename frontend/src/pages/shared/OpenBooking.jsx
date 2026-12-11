import { useCallback } from 'react'
import { Navigate, useParams } from 'react-router-dom'
import { bookingApi } from '../../api'
import Button from '../../components/ui/Button.jsx'
import { ErrorState, Loading } from '../../components/ui/states.jsx'
import { homeFor, useAuth } from '../../context/AuthContext.js'
import useAsync from '../../hooks/useAsync.js'

/**
 * /bookings/:id, the address a notification opens. It sends the student or owner
 * to the page that lists the booking. The server only returns their own bookings.
 */
export default function OpenBooking() {
  const { id } = useParams()
  const { user } = useAuth()
  const load = useCallback(() => bookingApi.get(id), [id])
  const { data: booking, error, reload } = useAsync(load)

  if (booking) {
    const page =
      user.role === 'STUDENT'
        ? '/student/bookings'
        : booking.status === 'PENDING'
          ? '/owner/requests'
          : '/owner/bookings'
    return <Navigate to={`${page}?booking=${encodeURIComponent(booking.bookingId)}`} replace />
  }

  return (
    <div className="mx-auto max-w-3xl space-y-4 p-8">
      {error ? <ErrorState error={error} onRetry={reload} /> : <Loading />}
      {error && <Button to={homeFor(user)}>Go to my dashboard</Button>}
    </div>
  )
}
