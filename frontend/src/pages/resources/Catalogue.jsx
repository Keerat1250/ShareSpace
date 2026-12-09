import { Search } from 'lucide-react'
import { useCallback, useState } from 'react'
import { resourceApi } from '../../api'
import { CATEGORIES } from '../../components/resources/categories.js'
import ResourceCard from '../../components/resources/ResourceCard.jsx'
import Field from '../../components/ui/Field.jsx'
import { EmptyState, ErrorState, PageHeader, Skeleton } from '../../components/ui/states.jsx'
import useAsync from '../../hooks/useAsync.js'

const initialFilters = { search: '', category: '', sort: '', availableOnly: false }

/** Used by both the public page and the student dashboard. */
export default function Catalogue({ basePath }) {
  const [filters, setFilters] = useState(initialFilters)
  const loader = useCallback(() => resourceApi.list(filters), [filters])
  const { data: resources, error, loading, reload } = useAsync(loader)

  const set = (key) => (event) => {
    const { type, checked, value } = event.target
    setFilters((f) => ({ ...f, [key]: type === 'checkbox' ? checked : value }))
  }

  return (
    <>
      <PageHeader title="Browse resources" subtitle="Search what is available on campus." />

      <div className="grid items-end gap-3 rounded-3xl border border-slate-200 bg-white p-4 sm:grid-cols-2 lg:grid-cols-[2fr_1fr_1fr_auto]">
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
          {Object.entries(CATEGORIES).map(([value, { label }]) => (
            <option key={value} value={value}>
              {label}
            </option>
          ))}
        </Field>
        <Field label="Sort by" as="select" value={filters.sort} onChange={set('sort')}>
          <option value="">Default</option>
          <option value="name">Name</option>
          <option value="price">Price: low to high</option>
          <option value="availability">Availability</option>
        </Field>
        <label className="flex h-11 items-center gap-2 text-sm font-medium">
          <input
            type="checkbox"
            checked={filters.availableOnly}
            onChange={set('availableOnly')}
            className="accent-brand-600 size-4"
          />
          Available only
        </label>
      </div>

      <div className="mt-6" aria-busy={loading}>
        {error ? (
          <ErrorState error={error} onRetry={reload} />
        ) : !resources ? (
          <div className="grid gap-5 sm:grid-cols-2 xl:grid-cols-3">
            {[0, 1, 2].map((i) => (
              <Skeleton key={i} className="h-72" />
            ))}
          </div>
        ) : resources.length === 0 ? (
          <EmptyState title="No resources found" text="Try a different search or category." />
        ) : (
          <div className="grid gap-5 sm:grid-cols-2 xl:grid-cols-3">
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
