import { CircleAlert, Inbox } from 'lucide-react'
import Button from './Button.jsx'

export function Skeleton({ className = 'h-24' }) {
  return <div className={`animate-pulse rounded-2xl bg-white/[0.06] ${className}`} />
}

export function Loading({ rows = 3 }) {
  return (
    <div className="space-y-3" role="status" aria-label="Loading">
      {Array.from({ length: rows }, (_, i) => (
        <Skeleton key={i} />
      ))}
    </div>
  )
}

export function EmptyState({ title, text, children }) {
  return (
    <div className="rounded-2xl border border-dashed border-white/15 bg-surface/60 px-6 py-12 text-center">
      <Inbox className="text-gold-300 mx-auto size-8" aria-hidden="true" />
      <h3 className="mt-3 text-lg font-semibold">{title}</h3>
      {text && <p className="mt-1 text-sm text-slate-400">{text}</p>}
      {children && <div className="mt-5">{children}</div>}
    </div>
  )
}

export function ErrorState({ error, onRetry }) {
  return (
    <div role="alert" className="rounded-2xl border border-rose-400/30 bg-rose-500/10 px-6 py-10 text-center">
      <CircleAlert className="mx-auto size-8 text-rose-500" aria-hidden="true" />
      <p className="mt-3 text-sm font-medium text-rose-200">{error.message}</p>
      {onRetry && (
        <Button variant="outline" size="sm" className="mt-4" onClick={onRetry}>
          Try again
        </Button>
      )}
    </div>
  )
}

export function PageHeader({ title, subtitle, children }) {
  return (
    <div className="mb-8 flex flex-wrap items-end justify-between gap-4">
      <div>
        <h1 className="text-3xl font-bold sm:text-4xl">{title}</h1>
        {subtitle && <p className="mt-1 text-sm text-slate-400">{subtitle}</p>}
      </div>
      {children}
    </div>
  )
}
