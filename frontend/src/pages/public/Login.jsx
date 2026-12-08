import { Eye, EyeOff } from 'lucide-react'
import { useState } from 'react'
import { Link, Navigate, useLocation } from 'react-router-dom'
import Button from '../../components/ui/Button.jsx'
import Field from '../../components/ui/Field.jsx'
import { homeFor, useAuth } from '../../context/AuthContext.js'
import AuthCard from './AuthCard.jsx'

export default function Login() {
  const { user, login } = useAuth()
  const { state } = useLocation()
  const [form, setForm] = useState({ email: '', password: '' })
  const [error, setError] = useState('')
  const [sending, setSending] = useState(false)
  const [showPassword, setShowPassword] = useState(false)
  const EyeIcon = showPassword ? EyeOff : Eye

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
        {/* These autoComplete values ask the browser not to fill in saved logins. */}
        <Field
          label="University email"
          type="email"
          autoComplete="off"
          placeholder="Enter your email"
          value={form.email}
          onChange={set('email')}
        />
        {/* Room for the eye button; Edge's own reveal button is hidden to avoid two. */}
        <div className="relative [&_input]:pr-11 [&_input::-ms-reveal]:hidden">
          <Field
            label="Password"
            type={showPassword ? 'text' : 'password'}
            autoComplete="new-password"
            spellCheck={false}
            placeholder="Enter your password"
            value={form.password}
            onChange={set('password')}
          />
          <button
            type="button"
            onClick={() => setShowPassword((shown) => !shown)}
            aria-label={showPassword ? 'Hide password' : 'Show password'}
            className="hover:text-ink-900 absolute right-1.5 bottom-1.25 cursor-pointer rounded-lg p-2 text-slate-400 transition-colors hover:bg-slate-100"
          >
            <EyeIcon className="size-4" aria-hidden="true" />
          </button>
        </div>
        {error && (
          <p role="alert" className="text-sm font-medium text-rose-600">
            {error}
          </p>
        )}
        <Button type="submit" variant="dark" className="w-full" disabled={sending}>
          {sending ? 'Logging in…' : 'Log in'}
        </Button>
      </form>
    </AuthCard>
  )
}
