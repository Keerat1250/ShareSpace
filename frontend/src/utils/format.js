/** YYYY-MM-DD in local time. toISOString() would use UTC and can give the wrong day. */
export function toDateString(date = new Date()) {
  const month = String(date.getMonth() + 1).padStart(2, '0')
  const day = String(date.getDate()).padStart(2, '0')
  return `${date.getFullYear()}-${month}-${day}`
}

function parseDate(value) {
  const [year, month, day] = value.slice(0, 10).split('-').map(Number)
  return new Date(year, month - 1, day)
}

export function addDays(value, days) {
  const date = parseDate(value)
  date.setDate(date.getDate() + days)
  return toDateString(date)
}

/** Whole days from today to the given date. Negative means it has passed. */
export function daysUntil(value) {
  return Math.round((parseDate(value) - parseDate(toDateString())) / 86_400_000)
}

export function formatDate(value) {
  return parseDate(value).toLocaleDateString('en-IN', {
    day: 'numeric',
    month: 'short',
    year: 'numeric',
  })
}

/** For a server date and time such as 2026-12-11T14:05:00. */
export function formatDateTime(value) {
  return new Date(value).toLocaleString('en-IN', {
    day: 'numeric',
    month: 'short',
    hour: 'numeric',
    minute: '2-digit',
  })
}

export function formatMoney(amount) {
  return `₹${Number(amount).toLocaleString('en-IN', { minimumFractionDigits: 2 })}`
}

export function formatPrice(pricePerDay) {
  return pricePerDay > 0 ? `${formatMoney(pricePerDay)}/day` : 'Free'
}
