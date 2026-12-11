import { Navigate, Outlet, useLocation } from 'react-router-dom'
import { Loading } from '../components/ui/states.jsx'
import { homeFor, useAuth } from '../context/AuthContext.js'

/** Only lets users with the given role (or roles) through. The real check happens on the server. */
export default function ProtectedRoute({ role }) {
  const { user, loading } = useAuth()
  const location = useLocation()

  if (loading) {
    return (
      <div className="mx-auto max-w-3xl p-8">
        <Loading />
      </div>
    )
  }
  if (!user) return <Navigate to="/login" state={{ from: location.pathname }} replace />
  if (![role].flat().includes(user.role)) return <Navigate to={homeFor(user)} replace />
  return <Outlet />
}
