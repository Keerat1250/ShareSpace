const styles = {
  PENDING: 'bg-amber-100 text-amber-800',
  APPROVED: 'bg-teal-100 text-teal-800',
  RETURNED: 'bg-sky-100 text-sky-800',
  REJECTED: 'bg-rose-100 text-rose-800',
  CANCELLED: 'bg-slate-200 text-slate-700',
  PAID: 'bg-emerald-100 text-emerald-800',
  UNPAID: 'bg-orange-100 text-orange-800',
  OVERDUE: 'bg-rose-100 text-rose-800',
}

export default function StatusBadge({ status }) {
  return (
    <span className={`inline-block rounded-full px-2.5 py-1 text-xs font-semibold ${styles[status]}`}>
      {status[0] + status.slice(1).toLowerCase()}
    </span>
  )
}
