import { useState } from 'react'
import { CATEGORIES } from './categories.js'
import { photoFor } from './products.js'

/** A listing's photo in a fixed 4:3 frame, or its category icon if there is none. */
export default function ProductPhoto({ resource, src = photoFor(resource), className = '' }) {
  const [failedSrc, setFailedSrc] = useState(null)
  const { icon: Icon } = CATEGORIES[resource.category] ?? CATEGORIES.OTHER

  return (
    <div className={`bg-raised aspect-4/3 overflow-hidden ${className}`}>
      {src && src !== failedSrc ? (
        <img
          src={src}
          alt={resource.name}
          width="800"
          height="600"
          loading="lazy"
          onError={() => setFailedSrc(src)}
          className="size-full object-cover transition-transform duration-300 group-hover:scale-105"
        />
      ) : (
        <div className="grid size-full place-items-center">
          <Icon className="size-14 text-slate-400" aria-hidden="true" />
        </div>
      )}
    </div>
  )
}
