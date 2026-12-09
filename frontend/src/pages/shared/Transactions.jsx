import { paymentApi } from '../../api'
import { EmptyState, ErrorState, Loading, PageHeader } from '../../components/ui/states.jsx'
import StatusBadge from '../../components/ui/StatusBadge.jsx'
import useAsync from '../../hooks/useAsync.js'
import { formatDate, formatMoney } from '../../utils/format.js'

const COLUMNS = ['Transaction', 'Booking', 'Date', 'Method', 'Status', 'Amount']

export default function Transactions({ subtitle }) {
  const { data: rows, error, reload } = useAsync(paymentApi.list)

  return (
    <>
      <PageHeader title="Payments" subtitle={subtitle} />
      {error ? (
        <ErrorState error={error} onRetry={reload} />
      ) : !rows ? (
        <Loading />
      ) : rows.length === 0 ? (
        <EmptyState title="No cash payments yet" />
      ) : (
        <div className="overflow-x-auto rounded-3xl border border-slate-200 bg-white">
          <table className="w-full min-w-150 text-left text-sm whitespace-nowrap">
            <thead className="border-b border-slate-200 text-xs text-slate-500 uppercase">
              <tr>
                {COLUMNS.map((column) => (
                  <th key={column} scope="col" className="px-5 py-3 last:text-right">
                    {column}
                  </th>
                ))}
              </tr>
            </thead>
            <tbody className="divide-y divide-slate-100">
              {rows.map((t) => (
                <tr key={t.transactionId} className="hover:bg-slate-50">
                  <td className="px-5 py-4 font-semibold">{t.transactionId}</td>
                  <td className="px-5 py-4">{t.bookingId}</td>
                  <td className="px-5 py-4">{formatDate(t.createdAt)}</td>
                  <td className="px-5 py-4">{t.paymentMethod}</td>
                  <td className="px-5 py-4">
                    <StatusBadge status={t.paymentStatus} />
                  </td>
                  <td className="font-display px-5 py-4 text-right font-bold">
                    {formatMoney(t.amount)}
                  </td>
                </tr>
              ))}
            </tbody>
          </table>
        </div>
      )}
    </>
  )
}
