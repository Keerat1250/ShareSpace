import {
  Boxes,
  ClipboardCheck,
  Search,
  Undo2,
  Wallet,
} from 'lucide-react'

// Everything here must match what the Java backend actually supports.

// Rules from Booking.java and Student.java
export const rules = [
  { value: '7', unit: 'days', label: 'Longest single booking' },
  { value: '3', unit: 'items', label: 'Borrowed at one time' },
  { value: 'Cash', label: 'Paid to the owner, offline' },
]

// One booking, start to finish. `status` uses the words shown in the dashboards.
export const steps = [
  {
    icon: Search,
    who: 'Student',
    title: 'Find what you need',
    text: 'Search by name, description or location and check live availability.',
  },
  {
    icon: ClipboardCheck,
    who: 'Student asks, owner decides',
    title: 'Send a request',
    text: 'Pick quantity, start date and duration. The owner approves or rejects it.',
    status: 'Pending → Approved',
  },
  {
    icon: Wallet,
    who: 'Student pays, owner records',
    title: 'Pay in cash',
    text: 'Hand over the amount offline. The owner records it against your booking.',
    status: 'Unpaid → Paid',
  },
  {
    icon: Undo2,
    who: 'Student returns, owner confirms',
    title: 'Return it',
    text: 'Hand the item back offline. The owner confirms the return and it becomes available again.',
    status: 'Returned',
  },
]

// Keys match Resource.Category; the photo is only an example of the category.
export const categories = [
  { key: 'LAPTOPS', examples: 'For coding and project work', photo: 'laptop' },
  { key: 'CAMERAS', examples: 'DSLR and mirrorless cameras', photo: 'camera' },
  { key: 'PROJECTORS', examples: 'For seminars and presentations', photo: 'projector' },
  { key: 'BOOKS', examples: 'Textbooks and reference books', photo: 'books' },
  { key: 'LAB_EQUIPMENT', examples: 'Microscopes and multimeters', photo: 'microscope' },
  { key: 'SPORTS', examples: 'Rackets and playing kits', photo: 'badminton' },
  { key: 'STUDY_SPACES', examples: 'Rooms for group work', photo: 'study-room' },
  { key: 'OTHER', examples: 'Calculators and everything else', photo: 'calculator' },
]

export const roles = [
  {
    icon: Search,
    title: 'For students',
    points: [
      'Browse and search resources',
      'Request bookings and track their status',
      'Cancel pending requests',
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
