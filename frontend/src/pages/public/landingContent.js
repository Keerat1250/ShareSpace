import {
  BookOpen,
  Boxes,
  Camera,
  ClipboardCheck,
  DoorOpen,
  Dumbbell,
  FlaskConical,
  Laptop,
  Package,
  Projector,
  Search,
  Undo2,
  Wallet,
} from 'lucide-react'

// Everything here must match what the Java backend actually supports.

// Rules from Booking.java, Student.java and Resource.Category
export const stats = [
  { value: 8, label: 'resource categories' },
  { value: 7, label: 'days maximum per booking' },
  { value: 3, label: 'active borrows per student' },
  { value: 2, label: 'roles: Student and Owner' },
]

export const steps = [
  {
    icon: Search,
    title: 'Find what you need',
    text: 'Search by name, description or location and check live availability.',
  },
  {
    icon: ClipboardCheck,
    title: 'Send a request',
    text: 'Pick quantity, start date and duration. The owner approves or rejects it.',
  },
  {
    icon: Wallet,
    title: 'Pay in cash',
    text: 'Hand over the amount offline. The owner records it against your booking.',
  },
  {
    icon: Undo2,
    title: 'Return it',
    text: 'Mark the item returned and it becomes available for the next student.',
  },
]

export const categories = [
  { icon: Laptop, name: 'Laptops' },
  { icon: Camera, name: 'Cameras' },
  { icon: Projector, name: 'Projectors' },
  { icon: BookOpen, name: 'Books' },
  { icon: FlaskConical, name: 'Lab equipment' },
  { icon: Dumbbell, name: 'Sports' },
  { icon: DoorOpen, name: 'Study spaces' },
  { icon: Package, name: 'Other' },
]

export const roles = [
  {
    icon: Search,
    title: 'For students',
    points: [
      'Browse and search resources',
      'Request bookings and track their status',
      'Cancel pending requests and return items',
      'View your cash payment history',
    ],
    cta: 'Register as a student',
  },
  {
    icon: Boxes,
    title: 'For owners',
    points: [
      'List resources with quantity and daily fee',
      'Approve or reject booking requests',
      'See booking history for your items',
      'Record cash payments',
    ],
    cta: 'Register as an owner',
  },
]
