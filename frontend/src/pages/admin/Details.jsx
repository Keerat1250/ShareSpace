/** Label and value rows used inside the admin's detail windows. Empty values show a dash. */
export default function Details({ rows }) {
  return (
    <dl className="mt-3 space-y-1.5 text-sm">
      {rows.map(([label, value]) => (
        <div key={label} className="flex justify-between gap-4">
          <dt className="text-slate-500">{label}</dt>
          <dd className="min-w-0 text-right font-medium wrap-break-word">
            {value === 0 ? 0 : value || '—'}
          </dd>
        </div>
      ))}
    </dl>
  )
}
