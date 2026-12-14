import { Link } from 'react-router-dom'
import { BUTTERFLY, SINCE } from './logoPaths.js'

// The official ShareSpace logo. The artwork is brown, so it always sits on ivory.
// The name is real text, so it is always spelled and capitalised the same way.
// public/favicon.svg shows the same butterfly on the same ivory tile.

/** One traced part of the logo, drawn in the current text colour. `bold` firms up thin lines. */
function Art({ part, className, bold = 0 }) {
  return (
    <svg viewBox={part.viewBox} className={className} fill="currentColor" aria-hidden="true">
      <path d={part.d} fillRule="evenodd" stroke="currentColor" strokeWidth={bold} />
    </svg>
  )
}

export function Wordmark({ className = '' }) {
  return <span className={`font-brand leading-none whitespace-nowrap ${className}`}>ShareSpace</span>
}

/** The butterfly on ivory. `since` adds "Since 2026" beneath it, where there is room. */
export function LogoMark({ className = 'size-11 rounded-xl', art = 'w-[86%]', since = false }) {
  return (
    <span className={`logo-ivory flex shrink-0 flex-col items-center justify-center ${className}`}>
      <Art part={BUTTERFLY} className={`text-cocoa ${art}`} />
      {since && <Art part={SINCE} bold={0.7} className="text-bronze mt-[5%] w-[54%]" />}
    </span>
  )
}

/** The complete logo (butterfly, name and year) on an ivory card. */
export function LogoPlaque({ className = '' }) {
  return (
    <Link
      to="/"
      aria-label="ShareSpace home"
      className={`logo-ivory text-cocoa flex flex-col items-center rounded-2xl px-6 py-4 short:py-2 ${className}`}
    >
      <Art part={BUTTERFLY} className="short:w-[32%] w-[56%]" />
      <Wordmark className="short:mt-1 short:text-2xl mt-2.5 text-[1.9rem]" />
      <Art part={SINCE} bold={0.7} className="text-bronze short:hidden mt-2 w-[56%]" />
    </Link>
  )
}

/** Butterfly and name side by side, for the navigation bar. */
export default function Logo() {
  return (
    <Link to="/" className="flex w-fit items-center gap-3" aria-label="ShareSpace home">
      <LogoMark className="h-12 w-15 rounded-xl" art="w-[84%]" />
      <Wordmark className="text-gold-200 text-2xl sm:text-[1.7rem]" />
    </Link>
  )
}
