import { MapPin } from 'lucide-react'
import { motion } from 'motion/react'
import { Link } from 'react-router-dom'
import { formatPrice } from '../../utils/format.js'
import TiltCard from '../ui/TiltCard.jsx'
import { CATEGORIES } from './categories.js'

export default function ResourceCard({ resource, to, index = 0 }) {
  const { label, icon: Icon, tone } = CATEGORIES[resource.category] ?? CATEGORIES.OTHER
  const available = resource.availableQuantity > 0

  return (
    <motion.div
      initial={{ opacity: 0, y: 18 }}
      animate={{ opacity: 1, y: 0 }}
      transition={{ delay: Math.min(index, 8) * 0.05 }}
    >
      <TiltCard className="h-full">
        <Link
          to={to}
          className="group flex h-full flex-col overflow-hidden rounded-3xl border border-slate-200 bg-white shadow-sm transition-shadow hover:shadow-xl"
        >
          <div className={`grid h-32 place-items-center bg-linear-to-br ${tone}`}>
            <Icon
              className="size-12 text-white transition-transform duration-300 group-hover:scale-115"
              aria-hidden="true"
            />
          </div>
          <div className="flex flex-1 flex-col p-5">
            <p className="text-brand-700 text-xs font-semibold tracking-wider uppercase">{label}</p>
            <h3 className="mt-1 text-lg font-bold">{resource.name}</h3>
            <p className="mt-1 flex items-center gap-1.5 text-sm text-slate-500">
              <MapPin className="size-3.5" aria-hidden="true" />
              {resource.location}
            </p>
            <div className="mt-4 flex items-center justify-between border-t border-slate-100 pt-3">
              <span className="font-display font-bold">{formatPrice(resource.pricePerDay)}</span>
              <span
                className={`text-xs font-semibold ${available ? 'text-teal-700' : 'text-rose-600'}`}
              >
                {available
                  ? `${resource.availableQuantity} of ${resource.totalQuantity} available`
                  : 'Out of stock'}
              </span>
            </div>
          </div>
        </Link>
      </TiltCard>
    </motion.div>
  )
}
