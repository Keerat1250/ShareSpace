const styles = {
  PENDING: 'bg-amber-400/15 text-amber-200',
  APPROVED: 'bg-brand-400/15 text-brand-300',
  RETURNED: 'bg-sky-400/15 text-sky-200',
  REJECTED: 'bg-rose-400/15 text-rose-300',
  CANCELLED: 'bg-white/10 text-slate-300',
  PAID: 'bg-emerald-400/15 text-emerald-300',
  UNPAID: 'bg-orange-400/15 text-orange-300',
  OVERDUE: 'bg-rose-400/15 text-rose-300',
}

export default function StatusBadge({ status }) {
  return (
    <span className={`inline-block rounded-full px-2.5 py-1 text-xs font-semibold ${styles[status]}`}>
      {status[0] + status.slice(1).toLowerCase()}
    </span>
  )
}
