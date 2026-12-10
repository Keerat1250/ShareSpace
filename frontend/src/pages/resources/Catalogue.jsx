import { Search } from 'lucide-react'
import { useCallback, useState } from 'react'
import { resourceApi } from '../../api'
import { CATEGORIES } from '../../components/resources/categories.js'
import ResourceCard from '../../components/resources/ResourceCard.jsx'
import Field from '../../components/ui/Field.jsx'
import { EmptyState, ErrorState, Skeleton } from '../../components/ui/states.jsx'
import useAsync from '../../hooks/useAsync.js'

const initialFilters = { search: '', category: '', sort: '', availableOnly: false }
const GRID = 'grid grid-cols-[repeat(auto-fill,minmax(min(19rem,100%),1fr))] gap-8'

/** Used by both the public page and the student dashboard. */
export default function Catalogue({ basePath }) {
  const [filters, setFilters] = useState(initialFilters)
  // Categories that have at least one resource; only these are offered in the filter.
  const [listed, setListed] = useState([])

  const loader = useCallback(async () => {
    const list = await resourceApi.list(filters)
    // An unfiltered answer is the whole catalogue, so it tells us which categories exist.
    if (!filters.search && !filters.category && !filters.availableOnly) {
      setListed([...new Set(list.map((resource) => resource.category))])
    }
    return list
  }, [filters])
  const { data: resources, error, loading, reload } = useAsync(loader)

  const set = (key) => (event) => {
    const { type, checked, value } = event.target
    setFilters((f) => ({ ...f, [key]: type === 'checkbox' ? checked : value }))
  }

  return (
    <>
      <header className="flex flex-wrap items-end justify-between gap-x-8 gap-y-2">
        <h1 className="text-4xl font-extrabold text-white sm:text-5xl">Browse resources</h1>
        <p className="pb-1 text-slate-400" role="status">
          {resources
            ? `${resources.length} ${resources.length === 1 ? 'item' : 'items'} on campus`
            : 'Looking up what is on campus…'}
        </p>
      </header>

      <div className="mt-8 grid items-end gap-x-5 gap-y-4 border-y border-white/10 py-6 sm:grid-cols-2 lg:grid-cols-[2fr_1fr_1fr_auto]">
        <div className="relative">
          <Field
            label="Search"
            type="search"
            placeholder="Name, description or location"
            value={filters.search}
            onChange={set('search')}
          />
          <Search
            className="pointer-events-none absolute right-3 bottom-3 size-4 text-slate-400"
            aria-hidden="true"
          />
        </div>
        <Field label="Category" as="select" value={filters.category} onChange={set('category')}>
          <option value="">All categories</option>
          {/* Object.keys keeps the usual category order */}
          {Object.keys(CATEGORIES)
            .filter((key) => listed.includes(key))
            .map((key) => (
              <option key={key} value={key}>
                {CATEGORIES[key].label}
              </option>
            ))}
        </Field>
        <Field label="Sort by" as="select" value={filters.sort} onChange={set('sort')}>
          <option value="">Default</option>
          <option value="name">Name</option>
          <option value="price">Price: low to high</option>
          <option value="availability">Availability</option>
        </Field>
        <label className="flex h-[2.625rem] cursor-pointer items-center gap-2 text-sm font-medium whitespace-nowrap text-slate-300">
          <input
            type="checkbox"
            checked={filters.availableOnly}
            onChange={set('availableOnly')}
            className="accent-brand-500 size-4"
          />
          Available only
        </label>
      </div>

      <div className="mt-10" aria-busy={loading}>
        {error ? (
          <ErrorState error={error} onRetry={reload} />
        ) : !resources ? (
          <div className={GRID}>
            {[0, 1, 2, 3].map((i) => (
              <Skeleton key={i} className="h-96" />
            ))}
          </div>
        ) : resources.length === 0 ? (
          <EmptyState title="No resources found" text="Try a different search or category." />
        ) : (
          <div className={GRID}>
            {resources.map((resource, index) => (
              <ResourceCard
                key={resource.resourceId}
                resource={resource}
                index={index}
                to={`${basePath}/${resource.resourceId}`}
              />
            ))}
          </div>
        )}
      </div>
    </>
  )
}
