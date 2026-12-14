import { CircleAlert, CircleCheck } from 'lucide-react'
import { useState } from 'react'
import Reveal from '../../components/motion/Reveal.jsx'
import PushSettings from '../../components/notifications/PushSettings.jsx'
import Button from '../../components/ui/Button.jsx'
import Field from '../../components/ui/Field.jsx'
import { PageHeader } from '../../components/ui/states.jsx'
import { useToast } from '../../components/ui/toast.js'
import { useAuth } from '../../context/AuthContext.js'
import { formatDate } from '../../utils/format.js'
import { validateAccountFields } from '../../utils/validation.js'

const LABELS = {
  name: 'Full name',
  email: 'University email',
  phone: 'Phone (10 digits)',
  department: 'Department',
  rollNumber: 'Roll number',
}

/** The first letters of up to two words, for the avatar. */
const initials = (name) =>
  name
    .trim()
    .split(/\s+/)
    .slice(0, 2)
    .map((word) => word[0].toUpperCase())
    .join('')

/** Who is signed in: avatar, name, email, ID and status. */
function ProfileHeader({ user }) {
  const student = user.role === 'STUDENT'
  const facts = [
    student
      ? ['Active bookings', `${user.activeBookingsCount} of ${user.borrowLimit}`]
      : ['Resources listed', user.totalResourcesListed],
    ['Member since', formatDate(user.registeredAt)],
  ]

  return (
    <section className="card overflow-hidden">
      <div className="from-cocoa via-cocoa/30 border-gold-300/30 h-24 border-b bg-linear-to-r to-transparent" />
      <div className="flex flex-wrap items-start gap-x-5 gap-y-4 px-6 pb-6">
        <div
          aria-hidden="true"
          className="logo-ivory text-cocoa font-display ring-surface -mt-10 grid size-20 shrink-0 place-items-center rounded-full text-2xl font-bold ring-4"
        >
          {initials(user.name)}
        </div>
        <div className="min-w-0 flex-1 pt-3">
          <h2 className="text-2xl font-bold wrap-break-word">{user.name}</h2>
          <p className="text-sm wrap-break-word text-slate-400">{user.email}</p>
          <div className="mt-3 flex flex-wrap gap-2 text-xs font-semibold">
            <span className="border-line rounded-full border px-3 py-1 text-slate-200">
              {user.userId}
            </span>
            <span className="border-gold-300/40 text-gold-200 rounded-full border px-3 py-1">
              {student ? 'Student' : 'Owner'}
            </span>
            <span
              className={`rounded-full px-3 py-1 ${
                user.status === 'ACTIVE' ? 'bg-brand-400/15 text-brand-300' : 'bg-rose-400/15 text-rose-300'
              }`}
            >
              {user.status}
            </span>
          </div>
        </div>
        <dl className="flex gap-8 sm:self-end">
          {facts.map(([label, value]) => (
            <div key={label}>
              <dt className="text-xs text-slate-400">{label}</dt>
              <dd className="font-display mt-1 text-lg font-bold text-white">{value}</dd>
            </div>
          ))}
        </dl>
      </div>
    </section>
  )
}

/** A titled block of the form: explanation on the left, fields on the right. */
function Group({ title, text, children }) {
  return (
    <fieldset className="border-line grid gap-4 border-b p-6 md:grid-cols-[14rem_1fr] md:gap-8">
      <legend className="sr-only">{title}</legend>
      <div>
        <h2 className="text-lg font-bold">{title}</h2>
        <p className="mt-1 text-sm text-slate-400">{text}</p>
      </div>
      <div className="grid content-start gap-4 sm:grid-cols-2">{children}</div>
    </fieldset>
  )
}

export default function Profile() {
  const { user, updateProfile } = useAuth()
  const toast = useToast()
  const student = user.role === 'STUDENT'
  // Only students have a roll number.
  const fields = Object.entries(LABELS).filter(([key]) => key !== 'rollNumber' || student)
  const [form, setForm] = useState(() =>
    Object.fromEntries(fields.map(([key]) => [key, user[key] ?? ''])),
  )
  const [errors, setErrors] = useState({})
  const [saving, setSaving] = useState(false)
  const [result, setResult] = useState(null) // what happened to the last save

  const changes = Object.fromEntries(
    Object.entries(form).filter(([key, value]) => value.trim() !== (user[key] ?? '')),
  )
  const unchanged = Object.keys(changes).length === 0

  async function submit(event) {
    event.preventDefault()
    const found = validateAccountFields(changes)
    setErrors(found)
    setResult(null)
    if (Object.keys(found).length > 0) return

    setSaving(true)
    try {
      await updateProfile(changes)
      toast('Profile updated.')
      setResult({ ok: true, message: 'Your changes are saved.' })
    } catch (failure) {
      toast(failure.message, 'error')
      setResult({ ok: false, message: failure.message })
    } finally {
      setSaving(false)
    }
  }

  const input = (key, className) => (
    <Field
      label={LABELS[key]}
      className={className}
      value={form[key]}
      error={errors[key]}
      onChange={(event) => {
        setForm((f) => ({ ...f, [key]: event.target.value }))
        setResult(null)
      }}
    />
  )

  const Icon = result?.ok ? CircleCheck : CircleAlert

  return (
    <div className="mx-auto max-w-4xl">
      <PageHeader title="My profile" subtitle="Your account details and how to reach you." />
      <Reveal>
        <ProfileHeader user={user} />
      </Reveal>

      <Reveal delay={0.04} className="mt-6">
        <PushSettings />
      </Reveal>

      <Reveal delay={0.08} className="mt-6">
        <form onSubmit={submit} noValidate className="card">
          <Group title="Personal information" text="Your name and contact details.">
            {input('name', 'sm:col-span-2')}
            {input('email')}
            {input('phone')}
          </Group>
          <Group
            title={student ? 'Academic details' : 'Department'}
            text={student ? 'Where you study.' : 'Where you work.'}
          >
            {input('department', student ? '' : 'sm:col-span-2')}
            {student && input('rollNumber')}
          </Group>

          <div className="flex flex-wrap items-center justify-between gap-4 px-6 py-4">
            <p
              role="status"
              className={`flex items-center gap-2 text-sm ${
                result ? (result.ok ? 'text-brand-300' : 'text-rose-400') : 'text-slate-400'
              }`}
            >
              {result ? (
                <>
                  <Icon className="size-4 shrink-0" aria-hidden="true" />
                  {result.message}
                </>
              ) : unchanged ? (
                'No unsaved changes.'
              ) : (
                'You have unsaved changes.'
              )}
            </p>
            <Button type="submit" className="ml-auto" disabled={unchanged || saving}>
              {saving ? 'Saving…' : 'Save changes'}
            </Button>
          </div>
        </form>
      </Reveal>
    </div>
  )
}
