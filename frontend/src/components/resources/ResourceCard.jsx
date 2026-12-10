import { ArrowRight, MapPin } from 'lucide-react'
import { motion } from 'motion/react'
import { Link } from 'react-router-dom'
import { formatPrice } from '../../utils/format.js'
import { CATEGORIES } from './categories.js'
import ProductPhoto from './ProductPhoto.jsx'

/** A listing: photo, what and where it is, then the price and the way in. */
export default function ResourceCard({ resource, to, index = 0 }) {
  const { label } = CATEGORIES[resource.category] ?? CATEGORIES.OTHER
  const available = resource.availableQuantity > 0

  return (
    <motion.div
      initial={{ opacity: 0, y: 18 }}
      animate={{ opacity: 1, y: 0 }}
      transition={{ delay: Math.min(index, 8) * 0.05 }}
    >
      <Link
        to={to}
        className="group hover:border-brand-400/50 flex h-full flex-col overflow-hidden rounded-2xl border border-white/10 bg-white/[0.03] transition-colors"
      >
        <ProductPhoto resource={resource} />

        <div className="flex flex-1 flex-col p-5">
          <div className="flex items-center justify-between gap-3 text-xs font-semibold">
            <span className="tracking-wider text-slate-400 uppercase">{label}</span>
            <span
              data-stock
              className={`flex items-center gap-1.5 ${available ? 'text-brand-300' : 'text-rose-400'}`}
            >
              <span className="size-1.5 rounded-full bg-current" aria-hidden="true" />
              {available
                ? `${resource.availableQuantity} of ${resource.totalQuantity} available`
                : 'Out of stock'}
            </span>
          </div>
          <h3 className="mt-3 text-xl font-bold text-white">{resource.name}</h3>
          <p className="mt-2 mb-5 flex items-center gap-1.5 text-sm text-slate-400">
            <MapPin className="size-3.5 shrink-0" aria-hidden="true" />
            {resource.location}
          </p>
          <div className="mt-auto flex items-center justify-between gap-3 border-t border-white/10 pt-4">
            <span className="font-display text-lg font-bold text-white">
              {formatPrice(resource.pricePerDay)}
            </span>
            <span className="text-brand-300 flex items-center gap-1.5 text-sm font-semibold">
              {available ? 'View and request' : 'View details'}
              <ArrowRight
                className="size-4 transition-transform group-hover:translate-x-1"
                aria-hidden="true"
              />
            </span>
          </div>
        </div>
      </Link>
    </motion.div>
  )
}
