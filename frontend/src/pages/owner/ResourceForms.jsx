import { useState } from 'react'
import { resourceApi } from '../../api'
import { CATEGORIES } from '../../components/resources/categories.js'
import ImagePicker from '../../components/resources/ImagePicker.jsx'
import Button from '../../components/ui/Button.jsx'
import Field from '../../components/ui/Field.jsx'
import Modal from '../../components/ui/Modal.jsx'
import { useToast } from '../../components/ui/toast.js'
import { prepareImage } from '../../utils/image.js'

/** Shared modal form: tracks values, submits, and reports the result. */
function FormModal({ title, initial, submitLabel, success, save, onSaved, onClose, children }) {
  const toast = useToast()
  const [values, setValues] = useState(initial)
  const [failure, setFailure] = useState('')
  const [saving, setSaving] = useState(false)

  const field = (key) => ({
    value: values[key],
    onChange: (event) => setValues((v) => ({ ...v, [key]: event.target.value })),
  })

  async function submit(event) {
    event.preventDefault()
    setSaving(true)
    setFailure('')
    try {
      await save(values)
      toast(success)
      onSaved()
      onClose()
    } catch (error) {
      setFailure(error.message)
      setSaving(false)
    }
  }

  return (
    <Modal title={title} onClose={onClose}>
      <form onSubmit={submit} noValidate className="mt-4 grid gap-4">
        {children(field)}
        {failure && (
          <p role="alert" className="text-sm font-medium text-rose-400">
            {failure}
          </p>
        )}
        <div className="flex justify-end gap-3">
          <Button variant="outline" size="sm" onClick={onClose}>
            Close
          </Button>
          <Button type="submit" size="sm" disabled={saving}>
            {saving ? 'Saving…' : submitLabel}
          </Button>
        </div>
      </form>
    </Modal>
  )
}

// Number('') is 0, so blank inputs are turned into NaN to be rejected.
const toNumber = (value) => (String(value).trim() === '' ? NaN : Number(value))

export function AddResourceForm(props) {
  return (
    <FormModal
      {...props}
      title="Add a resource"
      submitLabel="Add resource"
      success="Resource added."
      initial={{
        name: '',
        category: 'LAPTOPS',
        description: '',
        location: '',
        totalQuantity: '1',
        pricePerDay: '0',
        image: null,
      }}
      save={async (v) =>
        resourceApi.create({
          ...v,
          totalQuantity: toNumber(v.totalQuantity),
          pricePerDay: toNumber(v.pricePerDay),
          image: v.image && (await prepareImage(v.image)),
        })
      }
    >
      {(field) => (
        <>
          <Field label="Resource name" {...field('name')} />
          <Field label="Category" as="select" {...field('category')}>
            {Object.entries(CATEGORIES).map(([value, { label }]) => (
              <option key={value} value={value}>
                {label}
              </option>
            ))}
          </Field>
          <Field label="Short description" as="textarea" rows="2" {...field('description')} />
          <Field label="Location" {...field('location')} />
          <div className="grid grid-cols-2 gap-4">
            <Field label="Total quantity" type="number" min="1" max="500" {...field('totalQuantity')} />
            <Field
              label="Daily fee (₹)"
              type="number"
              min="0"
              max="50000"
              step="0.01"
              hint="0 means free"
              {...field('pricePerDay')}
            />
          </div>
          <ImagePicker
            label="Image"
            onChange={(file) => field('image').onChange({ target: { value: file } })}
          />
        </>
      )}
    </FormModal>
  )
}

export function EditDetailsForm({ resource, ...props }) {
  return (
    <FormModal
      {...props}
      title={`Edit ${resource.name}`}
      submitLabel="Save changes"
      success="Resource updated."
      initial={{
        description: resource.description,
        location: resource.location,
        pricePerDay: String(resource.pricePerDay),
      }}
      save={(v) =>
        resourceApi.updateDetails(resource.resourceId, {
          ...v,
          pricePerDay: toNumber(v.pricePerDay),
        })
      }
    >
      {(field) => (
        <>
          <p className="text-xs text-slate-400">Name and category cannot be changed.</p>
          <Field label="Description" as="textarea" rows="3" {...field('description')} />
          <Field label="Location" {...field('location')} />
          <Field label="Daily fee (₹)" type="number" min="0" step="0.01" {...field('pricePerDay')} />
        </>
      )}
    </FormModal>
  )
}

export function QuantityForm({ resource, ...props }) {
  const borrowed = resource.totalQuantity - resource.availableQuantity

  return (
    <FormModal
      {...props}
      title={`Stock: ${resource.name}`}
      submitLabel="Update stock"
      success="Quantity updated."
      initial={{ totalQuantity: String(resource.totalQuantity) }}
      save={(v) => resourceApi.updateQuantity(resource.resourceId, toNumber(v.totalQuantity))}
    >
      {(field) => (
        <Field
          label="Total quantity"
          type="number"
          min={borrowed}
          max="500"
          hint={`${borrowed} unit(s) are reserved or borrowed.`}
          {...field('totalQuantity')}
        />
      )}
    </FormModal>
  )
}
