import { FlaskConical } from 'lucide-react'
import { resetSampleData } from '../../api'

/** TEMPORARY: makes it obvious that nothing is saved to MySQL yet. Removed in Phase 5. */
export default function SampleDataNotice() {
  function reset() {
    resetSampleData()
    window.location.assign('/')
  }

  return (
    <div className="flex flex-wrap items-center gap-x-3 gap-y-1 rounded-xl border border-amber-300 bg-amber-50 px-4 py-2 text-xs text-amber-900">
      <FlaskConical className="size-4" aria-hidden="true" />
      <span className="flex-1">Sample data only. Nothing is saved to the database yet.</span>
      <button type="button" onClick={reset} className="cursor-pointer font-semibold underline">
        Reset
      </button>
    </div>
  )
}
