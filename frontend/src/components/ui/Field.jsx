import { useId } from 'react'

const inputClass =
  'w-full rounded-xl border border-slate-300 bg-white px-3.5 py-2.5 text-sm text-ink-900 outline-none transition focus:border-brand-500 focus:ring-3 focus:ring-brand-400/25 aria-invalid:border-rose-500'

/** Labelled input. Use `as="select"` or `as="textarea"` for other controls. */
export default function Field({ label, error, hint, as: Control = 'input', className = '', ...props }) {
  const id = useId()
  const note = error || hint

  return (
    <div className={className}>
      <label htmlFor={id} className="mb-1.5 block text-sm font-semibold text-slate-700">
        {label}
      </label>
      <Control
        id={id}
        className={inputClass}
        aria-invalid={error ? true : undefined}
        aria-describedby={note ? `${id}-note` : undefined}
        {...props}
      />
      {note && (
        <p id={`${id}-note`} className={`mt-1 text-xs ${error ? 'text-rose-600' : 'text-slate-500'}`}>
          {note}
        </p>
      )}
    </div>
  )
}
