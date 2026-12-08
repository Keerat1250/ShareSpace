import { useState } from 'react'
import Button from '../../components/ui/Button.jsx'
import Field from '../../components/ui/Field.jsx'
import { PageHeader } from '../../components/ui/states.jsx'
import { useToast } from '../../components/ui/toast.js'
import { useAuth } from '../../context/AuthContext.js'
import { validateAccountFields } from '../../utils/validation.js'

const LABELS = {
  name: 'Full name',
  email: 'University email',
  phone: 'Phone (10 digits)',
  department: 'Department',
  rollNumber: 'Roll number',
}

export default function Profile() {
  const { user, updateProfile } = useAuth()
  const toast = useToast()
  // Only students have a roll number.
  const fields = Object.entries(LABELS).filter(
    ([key]) => key !== 'rollNumber' || user.role === 'STUDENT',
  )
  const [form, setForm] = useState(() =>
    Object.fromEntries(fields.map(([key]) => [key, user[key] ?? ''])),
  )
  const [errors, setErrors] = useState({})
  const [saving, setSaving] = useState(false)

  const changes = Object.fromEntries(
    Object.entries(form).filter(([key, value]) => value.trim() !== (user[key] ?? '')),
  )
  const unchanged = Object.keys(changes).length === 0

  async function submit(event) {
    event.preventDefault()
    const found = validateAccountFields(changes)
    setErrors(found)
    if (Object.keys(found).length > 0) return

    setSaving(true)
    try {
      await updateProfile(changes)
      toast('Profile updated.')
    } catch (failure) {
      toast(failure.message, 'error')
    } finally {
      setSaving(false)
    }
  }

  return (
    <>
      <PageHeader title="My profile" subtitle={`${user.userId} · ${user.status}`} />
      <form
        onSubmit={submit}
        noValidate
        className="grid max-w-2xl gap-4 rounded-3xl border border-slate-200 bg-white p-6 sm:grid-cols-2"
      >
        {fields.map(([key, label]) => (
          <Field
            key={key}
            label={label}
            value={form[key]}
            error={errors[key]}
            onChange={(event) => setForm((f) => ({ ...f, [key]: event.target.value }))}
          />
        ))}
        <div className="flex items-end justify-end sm:col-span-2">
          <Button type="submit" variant="dark" disabled={unchanged || saving}>
            {saving ? 'Saving…' : 'Save changes'}
          </Button>
        </div>
      </form>
    </>
  )
}
