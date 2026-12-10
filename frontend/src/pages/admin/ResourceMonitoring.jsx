import { useState } from 'react'
import { adminApi, resourceApi } from '../../api'
import BookingCard from '../../components/bookings/BookingCard.jsx'
import { CATEGORIES } from '../../components/resources/categories.js'
import Button from '../../components/ui/Button.jsx'
import Field from '../../components/ui/Field.jsx'
import Modal from '../../components/ui/Modal.jsx'
import { EmptyState, ErrorState, Loading, PageHeader } from '../../components/ui/states.jsx'
import useAsync from '../../hooks/useAsync.js'
import { formatPrice } from '../../utils/format.js'
import DataTable from './DataTable.jsx'
import Details from './Details.jsx'

const loadAll = () => Promise.all([resourceApi.list(), adminApi.bookings()])

const categoryName = (resource) => (CATEGORIES[resource.category] ?? CATEGORIES.OTHER).label

function ResourceInfo({ resource, bookings, onClose }) {
  const history = bookings.filter((booking) => booking.resourceId === resource.resourceId)

  return (
    <Modal title={resource.name} onClose={onClose}>
      <Details
        rows={[
          ['Resource ID', resource.resourceId],
          ['Category', categoryName(resource)],
          ['Owner', `${resource.ownerName} (${resource.ownerId})`],
          ['Total quantity', resource.totalQuantity],
          ['Available quantity', resource.availableQuantity],
          ['Price', formatPrice(resource.pricePerDay)],
          ['Location', resource.location],
        ]}
      />
      <p className="mt-3 text-sm text-slate-300">{resource.description}</p>

      <h3 className="mt-6 mb-3 text-lg font-bold">Booking history</h3>
      {history.length === 0 ? (
        <p className="text-sm text-slate-400">This resource has never been booked.</p>
      ) : (
        <div className="space-y-3">
          {history.map((booking) => (
            <BookingCard key={booking.bookingId} booking={booking} viewer="OWNER" />
          ))}
        </div>
      )}

      <div className="mt-6 flex justify-end">
        <Button variant="outline" size="sm" onClick={onClose}>
          Close
        </Button>
      </div>
    </Modal>
  )
}

export default function ResourceMonitoring() {
  const { data, error, reload } = useAsync(loadAll)
  const [search, setSearch] = useState('')
  const [category, setCategory] = useState('')
  const [viewing, setViewing] = useState(null)

  const [resources, bookings] = data ?? []
  const text = search.trim().toLowerCase()
  const shown = resources?.filter(
    (r) =>
      (!category || r.category === category) &&
      [r.resourceId, r.name, r.ownerName, r.description].some((value) =>
        value.toLowerCase().includes(text),
      ),
  )

  const columns = [
    [
      'Resource',
      (r) => (
        <>
          <p className="font-semibold">{r.name}</p>
          <p className="text-xs whitespace-nowrap text-slate-400">{r.resourceId}</p>
        </>
      ),
    ],
    ['Category', categoryName],
    ['Owner', (r) => r.ownerName],
    ['Total', (r) => r.totalQuantity],
    ['Available', (r) => r.availableQuantity],
    ['Price', (r) => formatPrice(r.pricePerDay)],
    ['Description', (r) => <p className="line-clamp-2 text-slate-300">{r.description}</p>],
    [
      '',
      (r) => (
        <div className="flex justify-end">
          <Button variant="outline" size="sm" onClick={() => setViewing(r)}>
            View
          </Button>
        </div>
      ),
    ],
  ]

  return (
    <>
      <PageHeader title="Resource Monitoring" subtitle="Everything listed by owners. View only." />

      <div className="mb-5 grid gap-3 sm:grid-cols-[2fr_1fr]">
        <Field
          label="Search by name, ID, owner or description"
          type="search"
          autoComplete="off"
          value={search}
          onChange={(event) => setSearch(event.target.value)}
        />
        <Field
          label="Category"
          as="select"
          value={category}
          onChange={(event) => setCategory(event.target.value)}
        >
          <option value="">All categories</option>
          {Object.entries(CATEGORIES).map(([value, { label }]) => (
            <option key={value} value={value}>
              {label}
            </option>
          ))}
        </Field>
      </div>

      {error ? (
        <ErrorState error={error} onRetry={reload} />
      ) : !shown ? (
        <Loading />
      ) : shown.length === 0 ? (
        <EmptyState title="No resources match" />
      ) : (
        <DataTable columns={columns} rows={shown} rowKey={(r) => r.resourceId} />
      )}

      {viewing && (
        <ResourceInfo resource={viewing} bookings={bookings} onClose={() => setViewing(null)} />
      )}
    </>
  )
}
