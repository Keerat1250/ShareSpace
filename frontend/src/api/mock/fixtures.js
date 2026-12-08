// TEMPORARY sample data. Not taken from the real database.
import { addDays, toDateString } from '../../utils/format.js'

/** Test-only password shared by the sample accounts below. */
export const SAMPLE_PASSWORD = 'sample-pass-1'

export const SAMPLE_ACCOUNTS = {
  student: 'demo.student@college.edu',
  owner: 'demo.owner@college.edu',
}

export function buildSeed() {
  const today = toDateString()

  const users = [
    {
      userId: 'STU-901',
      name: 'Demo Student',
      email: SAMPLE_ACCOUNTS.student,
      password: SAMPLE_PASSWORD,
      phone: '9000000001',
      role: 'STUDENT',
      status: 'ACTIVE',
      department: 'Computer Science',
      rollNumber: 'CS-001',
      borrowLimit: 3,
    },
    {
      userId: 'STU-902',
      name: 'Second Student',
      email: 'second.student@college.edu',
      password: SAMPLE_PASSWORD,
      phone: '9000000004',
      role: 'STUDENT',
      status: 'ACTIVE',
      department: 'Electronics',
      rollNumber: 'EC-002',
      borrowLimit: 3,
    },
    {
      userId: 'OWN-901',
      name: 'Demo Owner',
      email: SAMPLE_ACCOUNTS.owner,
      password: SAMPLE_PASSWORD,
      phone: '9000000002',
      role: 'OWNER',
      status: 'ACTIVE',
      department: 'Electronics',
    },
  ]

  const resource = (id, name, category, description, total, available, location, price) => ({
    resourceId: id,
    name,
    category,
    description,
    ownerId: 'OWN-901',
    ownerName: 'Demo Owner',
    totalQuantity: total,
    availableQuantity: available,
    location,
    pricePerDay: price,
  })

  const resources = [
    resource('RES-901', 'Laptop', 'LAPTOPS', 'Laptop for coding and project work.', 3, 2, 'CS Lab 1', 150),
    resource('RES-902', 'DSLR Camera', 'CAMERAS', 'Camera with lens for campus events.', 2, 1, 'Media Room', 250),
    resource('RES-903', 'Projector', 'PROJECTORS', 'Full HD projector with HDMI cable.', 2, 1, 'AV Room', 200),
    resource('RES-904', 'Algorithms Textbook', 'BOOKS', 'Reference book for data structures.', 4, 4, 'Library Desk', 0),
    resource('RES-905', 'Oscilloscope', 'LAB_EQUIPMENT', 'Digital oscilloscope for circuit labs.', 2, 1, 'Electronics Lab', 80),
    resource('RES-906', 'Badminton Kit', 'SPORTS', 'Two rackets and shuttlecocks.', 4, 4, 'Sports Room', 50),
    resource('RES-907', 'Group Study Room', 'STUDY_SPACES', 'Quiet room with a whiteboard, seats six.', 1, 0, 'Library Floor 2', 0),
    resource('RES-908', 'Scientific Calculator', 'OTHER', 'Calculator for exams and labs.', 5, 5, 'Library Desk', 20),
  ]

  const booking = (id, resourceId, offset, days, status, paymentStatus, purpose, studentId = 'STU-901') => {
    const item = resources.find((r) => r.resourceId === resourceId)
    const startDate = addDays(today, offset)
    return {
      bookingId: id,
      studentId,
      studentName: users.find((u) => u.userId === studentId).name,
      resourceId,
      resourceName: item.name,
      ownerId: item.ownerId,
      ownerName: item.ownerName,
      startDate,
      endDate: addDays(startDate, days),
      durationDays: days,
      quantity: 1,
      bookingAmount: item.pricePerDay * days,
      purpose,
      status,
      paymentStatus,
      createdAt: `${addDays(today, Math.min(offset, 0) - 1)}T10:00:00`,
    }
  }

  const bookings = [
    booking('BKG-9007', 'RES-905', 1, 2, 'PENDING', 'UNPAID', 'Signals lab experiment', 'STU-902'),
    booking('BKG-9006', 'RES-907', -1, 3, 'APPROVED', 'UNPAID', 'Group project meeting', 'STU-902'),
    booking('BKG-9005', 'RES-903', 2, 1, 'PENDING', 'UNPAID', 'Seminar presentation'),
    booking('BKG-9004', 'RES-901', -1, 4, 'APPROVED', 'PAID', 'Final year project'),
    booking('BKG-9003', 'RES-902', -5, 3, 'APPROVED', 'UNPAID', 'Cultural fest coverage'),
    booking('BKG-9002', 'RES-906', -14, 2, 'RETURNED', 'PAID', 'Inter-department match'),
    booking('BKG-9001', 'RES-907', -20, 1, 'REJECTED', 'UNPAID', 'Group revision'),
  ]

  const transaction = (id, bookingId) => {
    const paid = bookings.find((b) => b.bookingId === bookingId)
    return {
      transactionId: id,
      bookingId,
      amount: paid.bookingAmount,
      paymentMethod: 'CASH',
      paymentStatus: 'PAID',
      recordedBy: paid.ownerId,
      createdAt: `${paid.startDate}T11:00:00`,
    }
  }

  const transactions = [transaction('TXN-9002', 'BKG-9004'), transaction('TXN-9001', 'BKG-9002')]

  return { users, resources, bookings, transactions }
}
