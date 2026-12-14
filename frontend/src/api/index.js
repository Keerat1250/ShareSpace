// The only file the UI imports data from. Each function is one call to the Java API.
import http from './client.js'

export { ApiError } from './ApiError.js'
export { onSessionExpired } from './client.js'

const path = (id) => encodeURIComponent(id)

export const authApi = {
  /** The signed-in user, or null when nobody is logged in. */
  me: () =>
    http.get('/me').catch((error) => {
      if (error.status === 401) return null
      throw error
    }),
  login: (credentials) => http.post('/auth/login', credentials),
  // An empty object makes the request JSON, which the API requires for every change.
  logout: () => http.post('/auth/logout', {}),
  registerStudent: (data) => http.post('/auth/register/student', data),
  registerOwner: (data) => http.post('/auth/register/owner', data),
  updateProfile: (changes) => http.patch('/me', changes),
}

// Only the admin can use these. The server checks every one of them.
export const adminApi = {
  users: () => http.get('/admin/users'),
  bookings: () => http.get('/admin/bookings'),
  overdue: () => http.get('/admin/overdue'),
}

export const resourceApi = {
  list: ({ search, category, availableOnly, sort } = {}) =>
    http.get('/resources', {
      // Empty filters are left out of the address.
      params: {
        search: search || undefined,
        category: category || undefined,
        availableOnly: availableOnly || undefined,
        sort: sort || undefined,
      },
    }),
  get: (id) => http.get(`/resources/${path(id)}`),
  eligibility: (id) => http.get(`/resources/${path(id)}/eligibility`),
  mine: () => http.get('/owner/resources'),
  create: (data) => http.post('/resources', data),
  updateDetails: (id, details) => http.patch(`/resources/${path(id)}`, details),
  updateQuantity: (id, totalQuantity) =>
    http.patch(`/resources/${path(id)}/quantity`, { totalQuantity }),
  remove: (id) => http.delete(`/resources/${path(id)}`),
}

const bookingAction = (id, action) => http.post(`/bookings/${path(id)}/${action}`, {})

export const bookingApi = {
  mine: () => http.get('/bookings/mine'),
  get: (id) => http.get(`/bookings/${path(id)}`),
  create: (request) => http.post('/bookings', request),
  cancel: (id) => bookingAction(id, 'cancel'),
  returnItem: (id) => bookingAction(id, 'return'),
  forOwner: () => http.get('/owner/bookings'),
  approve: (id) => bookingAction(id, 'approve'),
  reject: (id) => bookingAction(id, 'reject'),
  confirmReturn: (id) => bookingAction(id, 'confirm-return'),
}

export const notificationApi = {
  list: () => http.get('/notifications'),
  markRead: (id) => http.post(`/notifications/${path(id)}/read`, {}),
  markAllRead: () => http.post('/notifications/read-all', {}),
}

export const pushApi = {
  publicKey: () => http.get('/push/public-key'),
  subscribe: (subscription) => http.post('/push/subscribe', subscription),
  unsubscribe: (endpoint) => http.post('/push/unsubscribe', { endpoint }),
}

export const paymentApi = {
  list: () => http.get('/transactions'),
  record: (bookingId, amount) => http.post(`/bookings/${path(bookingId)}/payment`, { amount }),
}
