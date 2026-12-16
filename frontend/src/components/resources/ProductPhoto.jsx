import { useState } from 'react'
import { CATEGORIES } from './categories.js'
import { photoFor } from './products.js'

/**
 * A listing's photo in a fixed 4:3 frame: the owner's own image, else a stock photo
 * that suits it, else its category icon.
 */
export default function ProductPhoto({ resource, src: fixedSrc, className = '' }) {
  const [failed, setFailed] = useState([])
  const choices = fixedSrc ? [fixedSrc] : [resource.imageUrl, photoFor(resource)]
  const src = choices.find((choice) => choice && !failed.includes(choice))
  const { icon: Icon } = CATEGORIES[resource.category] ?? CATEGORIES.OTHER

  return (
    <div className={`bg-raised aspect-4/3 overflow-hidden ${className}`}>
      {src ? (
        <img
          src={src}
          alt={resource.name}
          width="800"
          height="600"
          loading="lazy"
          onError={() => setFailed((list) => [...list, src])}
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
