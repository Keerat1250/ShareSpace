import { animate, useInView, useReducedMotion } from 'motion/react'
import { useEffect, useRef, useState } from 'react'

/** Counts from 0 to `value` once it becomes visible. */
export default function CountUp({ value, duration = 1.2 }) {
  const ref = useRef(null)
  const inView = useInView(ref, { once: true })
  const reducedMotion = useReducedMotion()
  const [shown, setShown] = useState(0)

  useEffect(() => {
    if (!inView || reducedMotion) return undefined
    const controls = animate(0, value, {
      duration,
      onUpdate: (latest) => setShown(Math.round(latest)),
    })
    return () => controls.stop()
  }, [inView, reducedMotion, value, duration])

  return <span ref={ref}>{reducedMotion ? value : shown}</span>
}
