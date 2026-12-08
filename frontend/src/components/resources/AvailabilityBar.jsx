export default function AvailabilityBar({ available, total }) {
  const percent = total > 0 ? (available / total) * 100 : 0

  return (
    <div>
      <p className="mb-1 text-xs font-semibold text-slate-600">
        {available} of {total} available
      </p>
      <div className="h-2 overflow-hidden rounded-full bg-slate-200">
        <div
          className={`h-full rounded-full transition-all duration-500 ${
            percent === 0 ? 'bg-rose-500' : 'bg-brand-500'
          }`}
          style={{ width: `${percent}%` }}
        />
      </div>
    </div>
  )
}
