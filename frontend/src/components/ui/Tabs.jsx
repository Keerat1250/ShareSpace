/** Row of filter buttons. `options` is a list of [value, label] pairs. */
export default function Tabs({ options, value, onChange }) {
  return (
    <div className="mb-5 flex gap-2 overflow-x-auto pb-1">
      {options.map(([option, label]) => (
        <button
          key={option}
          type="button"
          aria-pressed={value === option}
          onClick={() => onChange(option)}
          className={`cursor-pointer rounded-full px-4 py-1.5 text-sm font-semibold whitespace-nowrap transition ${
            value === option ? 'bg-ink-900 text-white' : 'border border-slate-200 bg-white'
          }`}
        >
          {label}
        </button>
      ))}
    </div>
  )
}
