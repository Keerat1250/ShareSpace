import { ImagePlus } from 'lucide-react'
import { useEffect, useId, useRef, useState } from 'react'
import Button from '../ui/Button.jsx'

const TYPES = ['image/jpeg', 'image/png', 'image/webp']

/** Optional photo with a preview. `onChange` receives the file, or null when it is removed. */
export default function ImagePicker({ label, onChange }) {
  const id = useId()
  const input = useRef(null)
  const [preview, setPreview] = useState(null)
  const [error, setError] = useState('')

  // Frees the previous preview when it is replaced or the form closes.
  useEffect(() => () => preview && URL.revokeObjectURL(preview), [preview])

  function select(file, message = '') {
    setPreview(file && URL.createObjectURL(file))
    setError(message)
    onChange(file)
  }

  function pick(event) {
    const file = event.target.files[0]
    event.target.value = '' // lets the same file be chosen again after removing it
    if (!file) return
    if (TYPES.includes(file.type)) select(file)
    else select(null, 'Choose a JPG, PNG or WebP image.')
  }

  return (
    <div>
      <label htmlFor={id} className="mb-1.5 block text-sm font-semibold text-slate-300">
        {label}
      </label>
      <input
        ref={input}
        id={id}
        type="file"
        accept={TYPES.join(',')}
        onChange={pick}
        // Closing the file window also sends "cancel", which would close the whole form.
        onCancel={(event) => event.stopPropagation()}
        aria-describedby={`${id}-note`}
        tabIndex={-1}
        className="sr-only"
      />
      {preview && (
        <img
          src={preview}
          alt="Preview of the selected image"
          onError={() => select(null, 'This image could not be read. Choose another one.')}
          className="bg-raised mb-3 aspect-4/3 w-full rounded-xl object-cover"
        />
      )}
      <div className="flex flex-wrap gap-2">
        <Button variant="outline" size="sm" onClick={() => input.current.click()}>
          <ImagePlus className="size-3.5" aria-hidden="true" />
          {preview ? 'Change image' : 'Choose image'}
        </Button>
        {preview && (
          <Button variant="outline" size="sm" onClick={() => select(null)}>
            Remove
          </Button>
        )}
      </div>
      <p
        id={`${id}-note`}
        role={error ? 'alert' : undefined}
        className={`mt-1 text-xs ${error ? 'text-rose-400' : 'text-slate-400'}`}
      >
        {error || 'Optional. JPG, PNG or WebP.'}
      </p>
    </div>
  )
}
