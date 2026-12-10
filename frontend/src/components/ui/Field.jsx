import { useId } from 'react'

const inputClass =
  'w-full rounded-xl border border-line bg-raised px-3.5 py-2.5 text-sm text-white outline-none transition placeholder:text-slate-500 hover:border-white/20 focus:border-brand-400 focus:ring-3 focus:ring-brand-400/20 aria-invalid:border-rose-400'

/** Labelled input. Use `as="select"` or `as="textarea"` for other controls. */
export default function Field({ label, error, hint, as: Control = 'input', className = '', ...props }) {
  const id = useId()
  const note = error || hint

  return (
    <div className={className}>
      <label htmlFor={id} className="mb-1.5 block text-sm font-semibold text-slate-300">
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
        <p id={`${id}-note`} className={`mt-1 text-xs ${error ? 'text-rose-400' : 'text-slate-400'}`}>
          {note}
        </p>
      )}
    </div>
  )
}
