import {
  Boxes,
  CalendarClock,
  ClockAlert,
  History,
  Inbox,
  LayoutDashboard,
  Receipt,
  Search,
  UserRound,
  Users,
} from 'lucide-react'

// Sidebar entries for each role.
export const adminNav = [
  { path: '/admin/dashboard', label: 'Dashboard', icon: LayoutDashboard },
  { path: '/admin/overdue', label: 'Overdue Bookings', icon: ClockAlert },
  { path: '/admin/users', label: 'User Management', icon: Users },
  { path: '/admin/resources', label: 'Resource Monitoring', icon: Boxes },
  { path: '/admin/bookings', label: 'Booking Management', icon: CalendarClock },
]

export const studentNav = [
  { path: '/student', label: 'Dashboard', icon: LayoutDashboard },
  { path: '/student/browse', label: 'Browse resources', icon: Search },
  { path: '/student/bookings', label: 'My bookings', icon: CalendarClock },
  { path: '/student/transactions', label: 'Payments', icon: Receipt },
  { path: '/student/profile', label: 'Profile', icon: UserRound },
]

export const ownerNav = [
  { path: '/owner', label: 'Dashboard', icon: LayoutDashboard },
  { path: '/owner/resources', label: 'My resources', icon: Boxes },
  { path: '/owner/requests', label: 'Requests', icon: Inbox },
  { path: '/owner/bookings', label: 'Bookings & returns', icon: History },
  { path: '/owner/transactions', label: 'Payments', icon: Receipt },
  { path: '/owner/profile', label: 'Profile', icon: UserRound },
]
