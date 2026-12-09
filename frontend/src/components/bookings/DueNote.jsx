/** `days` is the number of days until the booking's end date. */
export default function DueNote({ days }) {
  const text =
    days < 0
      ? `Overdue by ${-days} day(s)`
      : days === 0
        ? 'Due back today'
        : `Due back in ${days} day(s)`
  const tone = days < 0 ? 'text-rose-600' : days <= 1 ? 'text-amber-700' : 'text-slate-500'

  return <p className={`mt-3 text-sm font-semibold ${tone}`}>{text}</p>
}
