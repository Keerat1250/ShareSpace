export default function InventoryStats({ resource, bookings }) {
  const unitsWithStatus = (status) =>
    bookings
      .filter((b) => b.resourceId === resource.resourceId && b.status === status)
      .reduce((sum, b) => sum + b.quantity, 0)

  const pending = unitsWithStatus('PENDING')
  const borrowed = unitsWithStatus('APPROVED')
  const physicallyAvailable = resource.availableQuantity + pending

  const metrics = [
    ['Total', resource.totalQuantity, 'bg-raised text-slate-200'],
    ['Physically available', physicallyAvailable, 'bg-emerald-400/10 text-emerald-300'],
    ['Pending', pending, 'bg-orange-400/10 text-orange-300'],
    ['Borrowed', borrowed, 'bg-sky-400/10 text-sky-300'],
  ]

  return (
    <div className="@container">
      <dl className="grid grid-cols-2 gap-2 @sm:grid-cols-4">
        {metrics.map(([label, value, tone]) => (
          <div key={label} className={`flex flex-col-reverse justify-end rounded-xl px-2.5 py-2 ${tone}`}>
            <dt className="text-xs leading-tight font-semibold">{label}</dt>
            <dd className="font-display text-2xl font-bold">{value}</dd>
          </div>
        ))}
      </dl>
    </div>
  )
}
