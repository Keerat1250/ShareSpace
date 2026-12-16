import { Pencil, Plus, Trash2 } from 'lucide-react'
import { motion } from 'motion/react'
import { useState } from 'react'
import { bookingApi, resourceApi } from '../../api'
import { CATEGORIES } from '../../components/resources/categories.js'
import InventoryStats from '../../components/resources/InventoryStats.jsx'
import Button from '../../components/ui/Button.jsx'
import ConfirmModal from '../../components/ui/ConfirmModal.jsx'
import { EmptyState, ErrorState, Loading, PageHeader } from '../../components/ui/states.jsx'
import useAsync from '../../hooks/useAsync.js'
import { formatPrice } from '../../utils/format.js'
import { AddResourceForm, EditDetailsForm, QuantityForm } from './ResourceForms.jsx'

// Bookings are needed to split the stock into pending and borrowed units.
const loadInventory = () => Promise.all([resourceApi.mine(), bookingApi.forOwner()])

function ResourceRow({ resource, bookings, onAction }) {
  const { label, icon: Icon, tone } = CATEGORIES[resource.category] ?? CATEGORIES.OTHER
  const [imageFailed, setImageFailed] = useState(false)

  return (
    <motion.li
      layout
      initial={{ opacity: 0, y: 12 }}
      animate={{ opacity: 1, y: 0 }}
      className="card p-5"
    >
      <div className="flex gap-4">
        {resource.imageUrl && !imageFailed ? (
          <img
            src={resource.imageUrl}
            alt=""
            onError={() => setImageFailed(true)}
            className="size-14 shrink-0 rounded-2xl object-cover"
          />
        ) : (
          <div className={`grid size-14 shrink-0 place-items-center rounded-2xl bg-linear-to-br ${tone}`}>
            <Icon className="text-white" aria-hidden="true" />
          </div>
        )}
        <div className="min-w-0 flex-1">
          <p className="text-brand-300 text-xs font-semibold uppercase">
            {label} · {resource.resourceId}
          </p>
          <h3 className="text-lg font-bold">{resource.name}</h3>
          <p className="text-sm text-slate-400">
            {resource.location} · {formatPrice(resource.pricePerDay)}
          </p>
        </div>
      </div>

      <div className="mt-4">
        <InventoryStats resource={resource} bookings={bookings} />
      </div>

      <div className="mt-4 flex flex-wrap gap-2">
        <Button variant="outline" size="sm" onClick={() => onAction('edit', resource)}>
          <Pencil className="size-3.5" aria-hidden="true" />
          Edit
        </Button>
        <Button variant="outline" size="sm" onClick={() => onAction('stock', resource)}>
          Stock
        </Button>
        <Button
          variant="outline"
          size="sm"
          className="ml-auto text-rose-400"
          onClick={() => onAction('delete', resource)}
          aria-label={`Delete ${resource.name}`}
        >
          <Trash2 className="size-3.5" aria-hidden="true" />
        </Button>
      </div>
    </motion.li>
  )
}

export default function MyResources() {
  const { data, error, reload } = useAsync(loadInventory)
  const [resources, bookings] = data ?? []
  const [dialog, setDialog] = useState(null) // { type, resource }
  const close = () => setDialog(null)
  const formProps = { onSaved: reload, onClose: close }

  return (
    <>
      <PageHeader title="My resources" subtitle="Add items and keep stock and fees up to date.">
        <Button size="sm" onClick={() => setDialog({ type: 'add' })}>
          <Plus className="size-4" aria-hidden="true" />
          Add resource
        </Button>
      </PageHeader>

      {error ? (
        <ErrorState error={error} onRetry={reload} />
      ) : !resources ? (
        <Loading />
      ) : resources.length === 0 ? (
        <EmptyState title="No resources listed" text="Add your first item to start sharing." />
      ) : (
        <ul className="grid gap-4 md:grid-cols-2">
          {resources.map((resource) => (
            <ResourceRow
              key={resource.resourceId}
              resource={resource}
              bookings={bookings}
              onAction={(type, item) => setDialog({ type, resource: item })}
            />
          ))}
        </ul>
      )}

      {dialog?.type === 'add' && <AddResourceForm {...formProps} />}
      {dialog?.type === 'edit' && <EditDetailsForm resource={dialog.resource} {...formProps} />}
      {dialog?.type === 'stock' && <QuantityForm resource={dialog.resource} {...formProps} />}
      {dialog?.type === 'delete' && (
        <ConfirmModal
          title="Delete this resource?"
          confirmLabel="Delete"
          success="Resource removed."
          run={() => resourceApi.remove(dialog.resource.resourceId)}
          onDone={reload}
          onClose={close}
        >
          <p>
            {dialog.resource.name} ({dialog.resource.resourceId}) will be removed. Resources with any
            booking history cannot be deleted.
          </p>
        </ConfirmModal>
      )}
    </>
  )
}
