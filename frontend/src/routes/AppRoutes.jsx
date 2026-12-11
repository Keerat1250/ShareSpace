import { Navigate, Route, Routes } from 'react-router-dom'
import DashboardLayout from '../layouts/DashboardLayout.jsx'
import PublicLayout from '../layouts/PublicLayout.jsx'
import AdminDashboard from '../pages/admin/AdminDashboard.jsx'
import BookingManagement from '../pages/admin/BookingManagement.jsx'
import OverdueBookings from '../pages/admin/OverdueBookings.jsx'
import ResourceMonitoring from '../pages/admin/ResourceMonitoring.jsx'
import UserManagement from '../pages/admin/UserManagement.jsx'
import Landing from '../pages/public/Landing.jsx'
import Login from '../pages/public/Login.jsx'
import NotFound from '../pages/public/NotFound.jsx'
import Register from '../pages/public/Register.jsx'
import Catalogue from '../pages/resources/Catalogue.jsx'
import ResourceDetails from '../pages/resources/ResourceDetails.jsx'
import MyResources from '../pages/owner/MyResources.jsx'
import OwnerBookings from '../pages/owner/OwnerBookings.jsx'
import OwnerDashboard from '../pages/owner/OwnerDashboard.jsx'
import Requests from '../pages/owner/Requests.jsx'
import OpenBooking from '../pages/shared/OpenBooking.jsx'
import Profile from '../pages/shared/Profile.jsx'
import Transactions from '../pages/shared/Transactions.jsx'
import MyBookings from '../pages/student/MyBookings.jsx'
import StudentDashboard from '../pages/student/StudentDashboard.jsx'
import { adminNav, ownerNav, studentNav } from './navigation.js'
import ProtectedRoute from './ProtectedRoute.jsx'

/** Spacing for the Browse pages inside the public layout. */
function BrowsePanel({ children }) {
  return (
    <div className="page-light min-h-screen pt-28 pb-20">
      <div className="page">{children}</div>
    </div>
  )
}

export default function AppRoutes() {
  return (
    <Routes>
      <Route element={<PublicLayout />}>
        <Route index element={<Landing />} />
        <Route
          path="resources"
          element={
            <BrowsePanel>
              <Catalogue basePath="/resources" />
            </BrowsePanel>
          }
        />
        <Route
          path="resources/:id"
          element={
            <BrowsePanel>
              <ResourceDetails backPath="/resources" />
            </BrowsePanel>
          }
        />
        <Route path="login" element={<Login />} />
        <Route path="register" element={<Register />} />
        <Route path="*" element={<NotFound />} />
      </Route>

      <Route element={<ProtectedRoute role={['STUDENT', 'OWNER']} />}>
        <Route path="bookings/:id" element={<OpenBooking />} />
      </Route>

      <Route element={<ProtectedRoute role="ADMIN" />}>
        <Route element={<DashboardLayout role="Admin" items={adminNav} />}>
          <Route path="admin" element={<Navigate to="/admin/dashboard" replace />} />
          <Route path="admin/dashboard" element={<AdminDashboard />} />
          <Route path="admin/overdue" element={<OverdueBookings />} />
          <Route path="admin/users" element={<UserManagement />} />
          <Route path="admin/resources" element={<ResourceMonitoring />} />
          <Route path="admin/bookings" element={<BookingManagement />} />
        </Route>
      </Route>

      <Route element={<ProtectedRoute role="STUDENT" />}>
        <Route element={<DashboardLayout role="Student" items={studentNav} />}>
          <Route path="student" element={<StudentDashboard />} />
          <Route path="student/browse" element={<Catalogue basePath="/student/browse" />} />
          <Route path="student/browse/:id" element={<ResourceDetails backPath="/student/browse" />} />
          <Route path="student/bookings" element={<MyBookings />} />
          <Route
            path="student/transactions"
            element={<Transactions subtitle="Cash payments recorded by resource owners." />}
          />
          <Route path="student/profile" element={<Profile />} />
        </Route>
      </Route>

      <Route element={<ProtectedRoute role="OWNER" />}>
        <Route element={<DashboardLayout role="Owner" items={ownerNav} />}>
          <Route path="owner" element={<OwnerDashboard />} />
          <Route path="owner/resources" element={<MyResources />} />
          <Route path="owner/requests" element={<Requests />} />
          <Route path="owner/bookings" element={<OwnerBookings />} />
          <Route
            path="owner/transactions"
            element={<Transactions subtitle="Cash you have recorded for your resources." />}
          />
          <Route path="owner/profile" element={<Profile />} />
        </Route>
      </Route>
    </Routes>
  )
}
