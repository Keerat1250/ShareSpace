import { useState } from 'react'
import { Link, Navigate, useLocation } from 'react-router-dom'
// TEMPORARY: sample sign-in buttons, removed in Phase 5
import { SAMPLE_ACCOUNTS, SAMPLE_PASSWORD } from '../../api/mock/fixtures.js'
import Button from '../../components/ui/Button.jsx'
import Field from '../../components/ui/Field.jsx'
import { homeFor, useAuth } from '../../context/AuthContext.js'
import AuthCard from './AuthCard.jsx'

export default function Login() {
  const { user, login } = useAuth()
  const { state } = useLocation()
  const [form, setForm] = useState({ email: state?.email ?? '', password: '' })
  const [error, setError] = useState('')
  const [sending, setSending] = useState(false)

  // Covers both "already logged in" and "just logged in".
  if (user) return <Navigate to={state?.from ?? homeFor(user)} replace />

  const set = (key) => (event) => setForm((f) => ({ ...f, [key]: event.target.value }))

  async function submit(credentials) {
    if (!credentials.email.trim() || !credentials.password) {
      setError('Email and password are required.')
      return
    }
    setSending(true)
    setError('')
    try {
      await login(credentials)
    } catch (failure) {
      setError(failure.message)
      setSending(false)
    }
  }

  return (
    <AuthCard
      title="Welcome back"
      subtitle="Log in to your student or owner account."
      footer={
        <>
          New here?{' '}
          <Link to="/register" className="text-brand-700 font-semibold">
            Create an account
          </Link>
        </>
      }
    >
      {state?.registered && (
        <p className="mb-4 rounded-xl bg-teal-50 px-4 py-3 text-sm text-teal-800">
          Account created. Log in to continue.
        </p>
      )}
      <form
        noValidate
        onSubmit={(event) => {
          event.preventDefault()
          submit(form)
        }}
        className="space-y-4"
      >
        <Field
          label="University email"
          type="email"
          autoComplete="email"
          value={form.email}
          onChange={set('email')}
        />
        <Field
          label="Password"
          type="password"
          autoComplete="current-password"
          value={form.password}
          onChange={set('password')}
        />
        {error && (
          <p role="alert" className="text-sm font-medium text-rose-600">
            {error}
          </p>
        )}
        <Button type="submit" variant="dark" className="w-full" disabled={sending}>
          {sending ? 'Logging in…' : 'Log in'}
        </Button>
      </form>

      <div className="mt-4 grid grid-cols-2 gap-3">
        {Object.entries(SAMPLE_ACCOUNTS).map(([role, email]) => (
          <Button
            key={role}
            variant="outline"
            size="sm"
            disabled={sending}
            onClick={() => submit({ email, password: SAMPLE_PASSWORD })}
          >
            Sample {role}
          </Button>
        ))}
      </div>
    </AuthCard>
  )
}
