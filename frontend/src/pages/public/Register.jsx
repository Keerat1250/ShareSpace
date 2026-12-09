import { useState } from 'react'
import { Link, Navigate, useNavigate } from 'react-router-dom'
import { authApi } from '../../api'
import Button from '../../components/ui/Button.jsx'
import Field from '../../components/ui/Field.jsx'
import { homeFor, useAuth } from '../../context/AuthContext.js'
import { validateAccountFields } from '../../utils/validation.js'
import AuthCard from './AuthCard.jsx'

const empty = {
  name: '',
  email: '',
  password: '',
  phone: '',
  department: '',
  rollNumber: '',
}

export default function Register() {
  const { user } = useAuth()
  const navigate = useNavigate()
  const [role, setRole] = useState('student')
  const [form, setForm] = useState(empty)
  const [errors, setErrors] = useState({})
  const [failure, setFailure] = useState('')
  const [sending, setSending] = useState(false)

  if (user) return <Navigate to={homeFor(user)} replace />

  const field = (key) => ({
    value: form[key],
    error: errors[key],
    onChange: (event) => setForm((f) => ({ ...f, [key]: event.target.value })),
  })

  async function submit(event) {
    event.preventDefault()
    const { rollNumber, ...common } = form
    const values = role === 'student' ? { ...common, rollNumber } : common
    const found = validateAccountFields(values)
    setErrors(found)
    setFailure('')
    if (Object.keys(found).length > 0) return

    setSending(true)
    try {
      const create = role === 'student' ? authApi.registerStudent : authApi.registerOwner
      const created = await create(values)
      navigate('/login', { state: { registered: true, email: created.email } })
    } catch (error) {
      setFailure(error.message)
      setSending(false)
    }
  }

  return (
    <AuthCard
      title="Create your account"
      subtitle="Borrow as a student, or lend as a resource owner."
      footer={
        <>
          Already registered?{' '}
          <Link to="/login" className="text-brand-700 font-semibold">
            Log in
          </Link>
        </>
      }
    >
      <div className="mb-5 grid grid-cols-2 gap-1 rounded-full bg-slate-100 p-1">
        {[
          ['student', 'Student borrower'],
          ['owner', 'Owner / Faculty'],
        ].map(([value, label]) => (
          <button
            key={value}
            type="button"
            aria-pressed={role === value}
            onClick={() => setRole(value)}
            className={`cursor-pointer rounded-full py-2 text-sm font-semibold transition ${
              role === value ? 'bg-ink-900 text-white shadow' : 'text-slate-600'
            }`}
          >
            {label}
          </button>
        ))}
      </div>

      <form onSubmit={submit} noValidate className="grid gap-4 sm:grid-cols-2">
        <Field label="Full name" autoComplete="name" className="sm:col-span-2" {...field('name')} />
        <Field label="University email" type="email" autoComplete="email" {...field('email')} />
        <Field label="Phone (10 digits)" type="tel" autoComplete="tel" {...field('phone')} />
        <Field
          label="Password"
          type="password"
          autoComplete="new-password"
          hint="At least 6 characters"
          {...field('password')}
        />
        <Field label="Department" {...field('department')} />
        {role === 'student' && (
          <Field label="Roll number" className="sm:col-span-2" {...field('rollNumber')} />
        )}
        {failure && (
          <p role="alert" className="text-sm font-medium text-rose-600 sm:col-span-2">
            {failure}
          </p>
        )}
        <Button type="submit" variant="dark" className="sm:col-span-2" disabled={sending}>
          {sending ? 'Creating…' : 'Create account'}
        </Button>
      </form>
    </AuthCard>
  )
}
