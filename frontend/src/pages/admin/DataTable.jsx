/**
 * A table when there is room, and one card per row on narrow screens.
 * `columns` is a list of [heading, (row) => content] pairs. A blank heading is for buttons.
 */
export default function DataTable({ columns, rows, rowKey }) {
  return (
    <div className="@container">
      <div className="hidden overflow-x-auto rounded-2xl border border-slate-200 bg-white @4xl:block">
        <table className="w-full text-left text-sm">
          <thead className="border-b border-slate-200 text-xs text-slate-500 uppercase">
            <tr>
              {columns.map(([heading]) => (
                <th key={heading} scope="col" className="px-4 py-3 font-semibold">
                  {heading || <span className="sr-only">Actions</span>}
                </th>
              ))}
            </tr>
          </thead>
          <tbody className="divide-y divide-slate-100">
            {rows.map((row) => (
              <tr key={rowKey(row)}>
                {columns.map(([heading, content]) => (
                  <td key={heading} className="px-4 py-3 align-top">
                    {content(row)}
                  </td>
                ))}
              </tr>
            ))}
          </tbody>
        </table>
      </div>

      <ul className="space-y-3 @4xl:hidden">
        {rows.map((row) => (
          <li key={rowKey(row)} className="rounded-2xl border border-slate-200 bg-white p-4 text-sm">
            <dl className="space-y-2">
              {columns.map(([heading, content]) => (
                <div key={heading} className={heading ? 'flex justify-between gap-4' : 'pt-2'}>
                  <dt className={heading ? 'text-slate-500' : 'sr-only'}>{heading || 'Actions'}</dt>
                  <dd className={heading ? 'min-w-0 text-right wrap-break-word' : ''}>
                    {content(row)}
                  </dd>
                </div>
              ))}
            </dl>
          </li>
        ))}
      </ul>
    </div>
  )
}
