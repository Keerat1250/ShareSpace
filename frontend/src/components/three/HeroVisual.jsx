import { AnimatePresence, motion, useInView, useReducedMotion } from 'motion/react'
import { Component, lazy, Suspense, useRef, useState } from 'react'

// Three.js is large, so it loads only after the rest of the page.
const HeroScene = lazy(() => import('./HeroScene.jsx'))

function hasWebGL() {
  try {
    return Boolean(document.createElement('canvas').getContext('webgl2'))
  } catch {
    return false
  }
}

/** Shown while loading, and permanently if 3D is not available. */
function Fallback() {
  return (
    <div className="grid h-full place-items-center">
      <div className="from-brand-400/40 to-accent-400/30 size-56 animate-pulse rounded-full bg-linear-to-br blur-2xl" />
    </div>
  )
}

class SceneBoundary extends Component {
  state = { failed: false }

  static getDerivedStateFromError() {
    return { failed: true }
  }

  render() {
    return this.state.failed ? <Fallback /> : this.props.children
  }
}

export default function HeroVisual() {
  const ref = useRef(null)
  const inView = useInView(ref)
  const reducedMotion = useReducedMotion()
  const [supported] = useState(hasWebGL)
  const [label, setLabel] = useState(null)

  return (
    <div
      ref={ref}
      className="relative h-80 w-full sm:h-110 lg:h-140"
      role="img"
      aria-label="Floating 3D models of a laptop, camera, books, projector and lab flask"
    >
      {supported ? (
        <SceneBoundary>
          <Suspense fallback={<Fallback />}>
            <HeroScene active={inView} animated={!reducedMotion} onHover={setLabel} />
          </Suspense>
        </SceneBoundary>
      ) : (
        <Fallback />
      )}

      <div className="pointer-events-none absolute inset-x-0 bottom-1 flex justify-center">
        <AnimatePresence mode="wait">
          {label && (
            <motion.span
              key={label}
              initial={{ opacity: 0, y: 8 }}
              animate={{ opacity: 1, y: 0 }}
              exit={{ opacity: 0, y: -8 }}
              transition={{ duration: 0.18 }}
              className="glass rounded-full px-4 py-1.5 text-sm font-semibold text-white"
            >
              {label}
            </motion.span>
          )}
        </AnimatePresence>
      </div>
    </div>
  )
}
