import { motion } from 'motion/react'
import { useLocation } from 'react-router-dom'

/** Replays a short entrance animation whenever the route changes. */
export default function PageTransition({ children }) {
  const { pathname } = useLocation()

  return (
    <motion.div
      key={pathname}
      initial={{ opacity: 0, y: 12 }}
      animate={{ opacity: 1, y: 0 }}
      transition={{ duration: 0.35, ease: 'easeOut' }}
    >
      {children}
    </motion.div>
  )
}
