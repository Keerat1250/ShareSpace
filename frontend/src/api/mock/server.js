// TEMPORARY in-browser stand-in for the Javalin API.
// It imitates the rules in the Java backend so the screens behave realistically.
// Nothing here touches MySQL.
import { addDays, toDateString } from '../../utils/format.js'
import { MAX_BOOKING_DAYS, validateAccountFields } from '../../utils/validation.js'
import { ApiError } from '../ApiError.js'
import { buildSeed } from './fixtures.js'

// Bump the version when the sample data changes shape.
const DB_KEY = 'sharespace.sample.db.v2'
const SESSION_KEY = 'sharespace.sample.session'

// Memory copy keeps the app working if browser storage is blocked.
const memory = {}

function load(key) {
  try {
    return JSON.parse(localStorage.getItem(key)) ?? memory[key] ?? null
  } catch {
    return memory[key] ?? null
  }
}

function save(key, value) {
  memory[key] = value
  try {
    if (value === null) localStorage.removeItem(key)
    else localStorage.setItem(key, JSON.stringify(value))
  } catch {
    // storage unavailable: memory copy is enough
  }
}

/** Runs one "request": small delay, then read, act and save. */
async function request(action) {
  await new Promise((resolve) => setTimeout(resolve, 250))
  const db = load(DB_KEY) ?? buildSeed()
  const result = action(db)
  save(DB_KEY, db)
  return structuredClone(result)
}

function currentUser(db, role) {
  const user = db.users.find((u) => u.userId === load(SESSION_KEY))
  if (!user) throw new ApiError('Please log in to continue.', 401)
  if (role && user.role !== role) throw new ApiError('Your account cannot do this.', 403)
  return user
}

/** Never returns the password. */
function profileOf(db, user) {
  const profile = { ...user }
  delete profile.password
  if (user.role === 'STUDENT') {
    profile.activeBookingsCount = db.bookings.filter(
      (b) => b.studentId === user.userId && b.status === 'APPROVED',
    ).length
  } else {
    profile.totalResourcesListed = db.resources.filter((r) => r.ownerId === user.userId).length
  }
  return profile
}

function assertValid(values) {
  const [message] = Object.values(validateAccountFields(values))
  if (message) throw new ApiError(message)
}

function assertEmailFree(db, email, ownUserId) {
  if (db.users.some((u) => u.email === email && u.userId !== ownUserId)) {
    throw new ApiError(`An account already exists with email: ${email}`, 409)
  }
}

const titleCase = (name) =>
  name
    .trim()
    .split(/\s+/)
    .map((word) => word[0].toUpperCase() + word.slice(1).toLowerCase())
    .join(' ')

function nextId(list, key, prefix, floor) {
  const highest = list.reduce((max, item) => {
    const number = Number(item[key].replace(/\D/g, ''))
    return item[key].startsWith(prefix) && number > max ? number : max
  }, floor)
  return `${prefix}${highest + 1}`
}

function register(role, data) {
  return request((db) => {
    assertValid(data)
    const email = data.email.trim().toLowerCase()
    assertEmailFree(db, email)

    const isStudent = role === 'STUDENT'
    const user = {
      userId: nextId(db.users, 'userId', isStudent ? 'STU-' : 'OWN-', 100),
      name: titleCase(data.name),
      email,
      password: data.password.trim(),
      phone: data.phone.trim(),
      role,
      status: 'ACTIVE',
      department: data.department.trim(),
      ...(isStudent && { rollNumber: data.rollNumber.trim().toUpperCase(), borrowLimit: 3 }),
    }
    db.users.push(user)
    return profileOf(db, user)
  })
}

export const authApi = {
  me: () =>
    request((db) => {
      const user = db.users.find((u) => u.userId === load(SESSION_KEY))
      return user ? profileOf(db, user) : null
    }),

  login: ({ email, password }) =>
    request((db) => {
      const normalized = email.trim().toLowerCase()
      const user = db.users.find((u) => u.email === normalized)
      if (!user) throw new ApiError(`No registered account found with email: ${normalized}`, 401)
      if (user.password !== password.trim()) throw new ApiError('Incorrect password.', 401)
      save(SESSION_KEY, user.userId)
      return profileOf(db, user)
    }),

  logout: () => request(() => (save(SESSION_KEY, null), null)),

  registerStudent: (data) => register('STUDENT', data),
  registerOwner: (data) => register('OWNER', data),

  updateProfile: (changes) =>
    request((db) => {
      const user = currentUser(db)
      assertValid(changes)
      const next = {}
      if ('name' in changes) next.name = titleCase(changes.name)
      if ('email' in changes) {
        next.email = changes.email.trim().toLowerCase()
        assertEmailFree(db, next.email, user.userId)
      }
      if ('phone' in changes) next.phone = changes.phone.trim()
      if ('department' in changes) next.department = changes.department.trim()
      if ('rollNumber' in changes) next.rollNumber = changes.rollNumber.trim().toUpperCase()
      Object.assign(user, next)
      return profileOf(db, user)
    }),
}

const sorters = {
  name: (a, b) => a.name.localeCompare(b.name),
  price: (a, b) => a.pricePerDay - b.pricePerDay,
  availability: (a, b) => b.availableQuantity - a.availableQuantity,
}

function findResource(db, resourceId) {
  const resource = db.resources.find((r) => r.resourceId === resourceId)
  if (!resource) throw new ApiError('Resource not found.', 404)
  return resource
}

const withinLimit = (db, student) =>
  student.status === 'ACTIVE' &&
  profileOf(db, student).activeBookingsCount < student.borrowLimit

// Same limits as the console menus in Main.java.
function assertResourceNumbers({ pricePerDay, totalQuantity }, minQuantity) {
  if (pricePerDay !== undefined && !(pricePerDay >= 0 && pricePerDay <= 50000)) {
    throw new ApiError('Daily fee must be between 0 and 50000.')
  }
  if (
    totalQuantity !== undefined &&
    !(Number.isInteger(totalQuantity) && totalQuantity >= minQuantity && totalQuantity <= 500)
  ) {
    throw new ApiError(`Total quantity must be between ${minQuantity} and 500.`)
  }
}

function assertText(fields) {
  for (const [label, value] of Object.entries(fields)) {
    if (!value?.trim()) throw new ApiError(`${label} cannot be empty.`)
  }
}

function ownResource(db, resourceId) {
  const owner = currentUser(db, 'OWNER')
  const resource = db.resources.find(
    (r) => r.resourceId === resourceId && r.ownerId === owner.userId,
  )
  if (!resource) throw new ApiError('Resource not found or not owned by you.', 404)
  return resource
}

export const resourceApi = {
  mine: () =>
    request((db) => {
      const owner = currentUser(db, 'OWNER')
      return db.resources.filter((r) => r.ownerId === owner.userId)
    }),

  create: ({ name, category, description, location, totalQuantity, pricePerDay }) =>
    request((db) => {
      const owner = currentUser(db, 'OWNER')
      assertText({ 'Resource name': name, Description: description, Location: location })
      assertResourceNumbers({ totalQuantity, pricePerDay }, 1)
      const resource = {
        resourceId: nextId(db.resources, 'resourceId', 'RES-', 200),
        name: name.trim(),
        category,
        description: description.trim(),
        ownerId: owner.userId,
        ownerName: owner.name,
        totalQuantity,
        availableQuantity: totalQuantity,
        location: location.trim(),
        pricePerDay,
      }
      db.resources.push(resource)
      return resource
    }),

  updateDetails: (resourceId, { description, location, pricePerDay }) =>
    request((db) => {
      const resource = ownResource(db, resourceId)
      assertText({ Description: description, Location: location })
      assertResourceNumbers({ pricePerDay }, 0)
      return Object.assign(resource, {
        description: description.trim(),
        location: location.trim(),
        pricePerDay,
      })
    }),

  updateQuantity: (resourceId, totalQuantity) =>
    request((db) => {
      const resource = ownResource(db, resourceId)
      assertResourceNumbers({ totalQuantity }, 0)
      const checkedOut = resource.totalQuantity - resource.availableQuantity
      if (totalQuantity < checkedOut) {
        throw new ApiError(`Total quantity cannot be less than borrowed units (${checkedOut}).`, 409)
      }
      return Object.assign(resource, {
        totalQuantity,
        availableQuantity: totalQuantity - checkedOut,
      })
    }),

  remove: (resourceId) =>
    request((db) => {
      ownResource(db, resourceId)
      const history = db.bookings.filter((b) => b.resourceId === resourceId)
      if (history.some((b) => b.status === 'PENDING' || b.status === 'APPROVED')) {
        throw new ApiError('Cannot delete resource with PENDING or APPROVED bookings.', 409)
      }
      if (history.length > 0) {
        throw new ApiError('Cannot delete resource with existing booking history.', 409)
      }
      db.resources = db.resources.filter((r) => r.resourceId !== resourceId)
      return null
    }),

  list: ({ search = '', category = '', availableOnly = false, sort = '' } = {}) =>
    request((db) => {
      const keyword = search.trim().toLowerCase()
      const found = db.resources.filter(
        (r) =>
          (!keyword ||
            [r.name, r.description, r.location].some((v) => v.toLowerCase().includes(keyword))) &&
          (!category || r.category === category) &&
          (!availableOnly || r.availableQuantity > 0),
      )
      return sorters[sort] ? found.toSorted(sorters[sort]) : found
    }),

  get: (resourceId) => request((db) => findResource(db, resourceId)),

  eligibility: (resourceId) =>
    request((db) => {
      const student = currentUser(db, 'STUDENT')
      const resource = findResource(db, resourceId)
      return {
        available: resource.availableQuantity > 0,
        eligible: withinLimit(db, student),
      }
    }),
}

function ownBooking(db, bookingId, requiredStatus, message) {
  const student = currentUser(db, 'STUDENT')
  const booking = db.bookings.find(
    (b) => b.bookingId === bookingId && b.studentId === student.userId,
  )
  if (!booking || booking.status !== requiredStatus) throw new ApiError(message, 409)
  return booking
}

function release(db, booking, status) {
  findResource(db, booking.resourceId).availableQuantity += booking.quantity
  booking.status = status
  return booking
}

function ownersBooking(db, bookingId) {
  const owner = currentUser(db, 'OWNER')
  const booking = db.bookings.find((b) => b.bookingId === bookingId && b.ownerId === owner.userId)
  if (!booking) throw new ApiError(`Booking not found: ${bookingId}`, 404)
  return booking
}

function assertStatus(booking, status, message) {
  if (booking.status !== status) {
    throw new ApiError(`${message} (current: ${booking.status}).`, 409)
  }
}

export const bookingApi = {
  forOwner: () =>
    request((db) => {
      const owner = currentUser(db, 'OWNER')
      return db.bookings
        .filter((b) => b.ownerId === owner.userId)
        .toSorted((a, b) => b.createdAt.localeCompare(a.createdAt))
    }),

  approve: (bookingId) =>
    request((db) => {
      const booking = ownersBooking(db, bookingId)
      assertStatus(booking, 'PENDING', 'Only PENDING bookings can be approved')
      const student = db.users.find((u) => u.userId === booking.studentId)
      if (student.status !== 'ACTIVE') throw new ApiError('Student account is not active.', 409)
      if (!withinLimit(db, student)) {
        const { activeBookingsCount } = profileOf(db, student)
        throw new ApiError(
          `Student reached borrow limit (${activeBookingsCount}/${student.borrowLimit}).`,
          409,
        )
      }
      booking.status = 'APPROVED'
      return booking
    }),

  reject: (bookingId) =>
    request((db) => {
      const booking = ownersBooking(db, bookingId)
      assertStatus(booking, 'PENDING', 'Only PENDING bookings can be rejected')
      return release(db, booking, 'REJECTED')
    }),

  mine: () =>
    request((db) => {
      const student = currentUser(db, 'STUDENT')
      return db.bookings
        .filter((b) => b.studentId === student.userId)
        .toSorted((a, b) => b.createdAt.localeCompare(a.createdAt))
    }),

  create: ({ resourceId, quantity, startDate, durationDays, purpose }) =>
    request((db) => {
      const student = currentUser(db, 'STUDENT')
      const resource = findResource(db, resourceId)
      if (!Number.isInteger(quantity) || quantity <= 0) {
        throw new ApiError('Requested quantity must be greater than zero.')
      }
      if (startDate < toDateString()) throw new ApiError('Start date cannot be in the past.')
      if (!Number.isInteger(durationDays) || durationDays < 1 || durationDays > MAX_BOOKING_DAYS) {
        throw new ApiError(`Duration must be between 1 and ${MAX_BOOKING_DAYS} days.`)
      }
      if (!purpose.trim()) throw new ApiError('Purpose cannot be empty.')
      if (!withinLimit(db, student)) {
        throw new ApiError('You are not eligible to borrow this resource (check limit or status).')
      }
      const duplicate = db.bookings.some(
        (b) =>
          b.studentId === student.userId && b.resourceId === resourceId && b.status === 'PENDING',
      )
      if (duplicate) throw new ApiError('You already have a PENDING request for this resource.', 409)
      if (resource.availableQuantity < quantity) {
        throw new ApiError('Sorry, this resource is no longer available in the requested quantity.', 409)
      }

      resource.availableQuantity -= quantity
      const booking = {
        bookingId: nextId(db.bookings, 'bookingId', 'BKG-', 1000),
        studentId: student.userId,
        studentName: student.name,
        resourceId,
        resourceName: resource.name,
        ownerId: resource.ownerId,
        ownerName: resource.ownerName,
        startDate,
        endDate: addDays(startDate, durationDays),
        durationDays,
        quantity,
        bookingAmount: Math.round(resource.pricePerDay * durationDays * quantity * 100) / 100,
        purpose: purpose.trim(),
        status: 'PENDING',
        paymentStatus: 'UNPAID',
        createdAt: new Date().toISOString(),
      }
      db.bookings.push(booking)
      return booking
    }),

  cancel: (bookingId) =>
    request((db) => {
      const message = 'Only your own PENDING bookings can be cancelled.'
      return release(db, ownBooking(db, bookingId, 'PENDING', message), 'CANCELLED')
    }),

  returnItem: (bookingId) =>
    request((db) => {
      const message = 'Only APPROVED bookings can be returned.'
      return release(db, ownBooking(db, bookingId, 'APPROVED', message), 'RETURNED')
    }),
}

export const paymentApi = {
  record: (bookingId, amount) =>
    request((db) => {
      const booking = ownersBooking(db, bookingId)
      assertStatus(booking, 'APPROVED', 'Cash payment can only be recorded for APPROVED bookings')
      if (booking.paymentStatus === 'PAID') {
        throw new ApiError(`Booking ${bookingId} is already PAID.`, 409)
      }
      if (!(Math.abs(amount - booking.bookingAmount) <= 0.01)) {
        throw new ApiError(
          `Payment amount ₹${Number(amount).toFixed(2)} does not match booking amount ₹${booking.bookingAmount.toFixed(2)}.`,
        )
      }
      const transaction = {
        transactionId: nextId(db.transactions, 'transactionId', 'TXN-', 5000),
        bookingId,
        amount: booking.bookingAmount,
        paymentMethod: 'CASH',
        paymentStatus: 'PAID',
        recordedBy: booking.ownerId,
        createdAt: `${toDateString()}T12:00:00`,
      }
      db.transactions.unshift(transaction)
      booking.paymentStatus = 'PAID'
      return transaction
    }),

  list: () =>
    request((db) => {
      const user = currentUser(db)
      const key = user.role === 'STUDENT' ? 'studentId' : 'ownerId'
      const mine = new Set(
        db.bookings.filter((b) => b[key] === user.userId).map((b) => b.bookingId),
      )
      return db.transactions.filter((t) => mine.has(t.bookingId))
    }),
}

export function resetSampleData() {
  save(DB_KEY, null)
  save(SESSION_KEY, null)
}
