import { useState } from 'react'
import { bookingApi } from '../../api'
import Button from '../../components/ui/Button.jsx'
import Field from '../../components/ui/Field.jsx'
import Modal from '../../components/ui/Modal.jsx'
import { useToast } from '../../components/ui/toast.js'
import { addDays, formatDate, formatMoney, toDateString } from '../../utils/format.js'
import { MAX_BOOKING_DAYS } from '../../utils/validation.js'

const emptyForm = () => ({
  quantity: '1',
  startDate: toDateString(),
  durationDays: '1',
  purpose: '',
})

const inRange = (value, max) => Number.isInteger(value) && value >= 1 && value <= max

export default function BookingForm({ resource, onBooked }) {
  const toast = useToast()
  const [form, setForm] = useState(emptyForm)
  const [errors, setErrors] = useState({})
  const [confirming, setConfirming] = useState(false)
  const [sending, setSending] = useState(false)

  const quantity = Number(form.quantity)
  const durationDays = Number(form.durationDays)
  const amount = resource.pricePerDay * (quantity || 0) * (durationDays || 0)

  const set = (key) => (event) => setForm((f) => ({ ...f, [key]: event.target.value }))

  function review(event) {
    event.preventDefault()
    const found = {}
    if (!inRange(quantity, resource.availableQuantity)) {
      found.quantity = `Enter 1 to ${resource.availableQuantity}.`
    }
    if (!inRange(durationDays, MAX_BOOKING_DAYS)) {
      found.durationDays = `Enter 1 to ${MAX_BOOKING_DAYS}.`
    }
    if (!form.startDate || form.startDate < toDateString()) {
      found.startDate = 'Choose today or a later date.'
    }
    if (!form.purpose.trim()) found.purpose = 'Tell the owner why you need it.'
    setErrors(found)
    if (Object.keys(found).length === 0) setConfirming(true)
  }

  async function submit() {
    setSending(true)
    try {
      const booking = await bookingApi.create({
        resourceId: resource.resourceId,
        quantity,
        startDate: form.startDate,
        durationDays,
        purpose: form.purpose,
      })
      toast(`Request ${booking.bookingId} submitted.`)
      onBooked(booking)
    } catch (error) {
      toast(error.message, 'error')
    } finally {
      setSending(false)
      setConfirming(false)
    }
  }

  return (
    <form onSubmit={review} noValidate className="grid gap-4 sm:grid-cols-3">
      <Field
        label="Quantity"
        type="number"
        min="1"
        max={resource.availableQuantity}
        value={form.quantity}
        onChange={set('quantity')}
        error={errors.quantity}
      />
      <Field
        label="Start date"
        type="date"
        min={toDateString()}
        value={form.startDate}
        onChange={set('startDate')}
        error={errors.startDate}
      />
      <Field
        label="Days"
        type="number"
        min="1"
        max={MAX_BOOKING_DAYS}
        value={form.durationDays}
        onChange={set('durationDays')}
        error={errors.durationDays}
        hint={`Maximum ${MAX_BOOKING_DAYS}`}
      />
      <Field
        label="Academic purpose"
        as="textarea"
        rows="3"
        className="sm:col-span-3"
        value={form.purpose}
        onChange={set('purpose')}
        error={errors.purpose}
      />
      <div className="flex flex-wrap items-center justify-between gap-3 sm:col-span-3">
        <p className="text-sm text-slate-600">
          Amount: <strong className="font-display text-lg">{formatMoney(amount)}</strong> (cash,
          offline)
        </p>
        <Button type="submit" variant="dark">
          Review request
        </Button>
      </div>

      {confirming && (
        <Modal title="Confirm booking request" onClose={() => setConfirming(false)}>
          <p className="mt-3 text-sm text-slate-600">
            {quantity} × {resource.name} from {formatDate(form.startDate)} to{' '}
            {formatDate(addDays(form.startDate, durationDays))}. You will pay{' '}
            <strong>{formatMoney(amount)}</strong> in cash. Payment starts as unpaid.
          </p>
          <div className="mt-6 flex justify-end gap-3">
            <Button variant="outline" size="sm" onClick={() => setConfirming(false)}>
              Go back
            </Button>
            <Button size="sm" onClick={submit} disabled={sending}>
              {sending ? 'Sending…' : 'Send request'}
            </Button>
          </div>
        </Modal>
      )}
    </form>
  )
}
