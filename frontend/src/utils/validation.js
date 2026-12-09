// Mirrors the checks in User.java and Main.java. The server stays the authority.

export const MAX_BOOKING_DAYS = 7

export function isValidEmail(email) {
  const value = email.trim()
  if (value.includes('..')) return false
  return /^[A-Za-z0-9_%+-]+(\.[A-Za-z0-9_%+-]+)*@([A-Za-z0-9]([A-Za-z0-9-]*[A-Za-z0-9])?\.)+[A-Za-z]{2,15}$/.test(
    value,
  )
}

export function isValidPhone(phone) {
  return /^[0-9]{10}$/.test(phone.trim())
}

/** Returns { field: message } for every invalid account field present in `values`. */
export function validateAccountFields(values) {
  const errors = {}
  const blank = (key) => key in values && !values[key].trim()

  if (blank('name')) errors.name = 'Name cannot be empty.'
  if (blank('department')) errors.department = 'Department cannot be empty.'
  if (blank('rollNumber')) errors.rollNumber = 'Roll number cannot be empty.'
  if ('email' in values && !isValidEmail(values.email)) {
    errors.email = 'Enter a valid email, for example name@college.edu.'
  }
  if ('phone' in values && !isValidPhone(values.phone)) {
    errors.phone = 'Phone number must be exactly 10 digits.'
  }
  if ('password' in values && values.password.trim().length < 6) {
    errors.password = 'Password must be at least 6 characters.'
  }
  return errors
}
