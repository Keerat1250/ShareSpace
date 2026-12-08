import { motion } from 'motion/react'
import { Link } from 'react-router-dom'

const MotionLink = motion.create(Link)

const variants = {
  primary: 'bg-brand-400 text-ink-950 hover:bg-brand-300 shadow-lg shadow-brand-500/25',
  secondary: 'glass text-white hover:bg-white/10',
  dark: 'bg-ink-900 text-white hover:bg-ink-700',
  outline: 'border border-slate-300 bg-white text-ink-900 hover:border-brand-500',
}

const sizes = {
  sm: 'px-4 py-2 text-sm',
  md: 'px-6 py-3 text-sm',
  lg: 'px-7 py-3.5 text-base',
}

/** Animated button. Pass `to` for navigation, otherwise it renders a <button>. */
export default function Button({
  to,
  variant = 'primary',
  size = 'md',
  className = '',
  children,
  ...props
}) {
  const classes = `inline-flex cursor-pointer items-center justify-center gap-2 rounded-full font-semibold transition-colors disabled:cursor-not-allowed disabled:opacity-50 ${variants[variant]} ${sizes[size]} ${className}`
  const motionProps = { whileHover: { y: -2 }, whileTap: { scale: 0.97 } }

  if (to) {
    return (
      <MotionLink to={to} className={classes} {...motionProps} {...props}>
        {children}
      </MotionLink>
    )
  }
  return (
    <motion.button type="button" className={classes} {...motionProps} {...props}>
      {children}
    </motion.button>
  )
}
