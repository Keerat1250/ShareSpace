import { Link } from 'react-router-dom'

export default function Logo({ light = false }) {
  return (
    <Link to="/" className="flex items-center gap-2.5" aria-label="ShareSpace home">
      <img src="/favicon.svg" alt="" className="size-8" />
      <span className={`font-display text-xl font-bold ${light ? 'text-white' : 'text-ink-900'}`}>
        ShareSpace
      </span>
    </Link>
  )
}
