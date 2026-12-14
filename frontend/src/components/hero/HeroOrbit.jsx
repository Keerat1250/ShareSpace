import { useAnimationFrame, useInView, useReducedMotion } from 'motion/react'
import { useEffect, useRef, useState } from 'react'
import ProductPhoto from '../resources/ProductPhoto.jsx'
import { PRODUCTS } from '../resources/products.js'
import { LogoMark } from '../ui/Logo.jsx'

// Photo panels turn around the butterfly like a slow turntable: the front of the
// ring is large and bright, the back is small, dimmed and passes behind the logo.

const ITEMS = [
  ['laptop', 'LAPTOPS'],
  ['camera', 'CAMERAS'],
  ['projector', 'PROJECTORS'],
  ['books', 'BOOKS'],
  ['microscope', 'LAB_EQUIPMENT'],
  ['badminton', 'SPORTS'],
].map(([file, category]) => ({
  ...PRODUCTS.find((product) => product.src === `/products/${file}.jpg`),
  category,
}))

const STEP = (Math.PI * 2) / ITEMS.length
const SPEED = (Math.PI * 2) / 42000 // radians per millisecond: one turn in 42 seconds

export default function HeroOrbit() {
  const stage = useRef(null)
  const ring = useRef(null)
  const panels = useRef([])
  const angle = useRef(0)
  const size = useRef({ x: 0, y: 0 }) // the two radii of the ring, in pixels
  const paused = useRef(false)
  const [front, setFront] = useState(0)
  const inView = useInView(stage)
  const reducedMotion = useReducedMotion()

  /** Puts every panel where the current angle says it belongs. */
  function draw() {
    let nearest = 0
    let best = -1
    panels.current.forEach((panel, index) => {
      const a = angle.current + index * STEP
      const depth = (Math.cos(a) + 1) / 2 // 0 at the back, 1 at the front
      const x = Math.sin(a) * size.current.x
      const y = Math.cos(a) * size.current.y
      panel.style.transform = `translate(-50%, -50%) translate(${x}px, ${y}px) scale(${0.6 + 0.4 * depth})`
      panel.style.zIndex = Math.round(depth * 100) // the logo sits at 50
      panel.style.setProperty('--shade', (1 - depth) * 0.55)
      if (depth > best) [nearest, best] = [index, depth]
    })
    setFront(nearest)
  }

  useEffect(() => {
    const observer = new ResizeObserver(([entry]) => {
      const { width, height } = entry.contentRect
      const panelWidth = panels.current[0].offsetWidth
      size.current = { x: Math.min(250, width / 2 - panelWidth / 2), y: height * 0.29 }
      ring.current.style.width = `${size.current.x * 2}px`
      ring.current.style.height = `${size.current.y * 2}px`
      draw()
    })
    observer.observe(stage.current)
    return () => observer.disconnect()
  }, [])

  useAnimationFrame((_, delta) => {
    if (!inView || reducedMotion || paused.current) return
    angle.current += Math.min(delta, 50) * SPEED
    draw()
  })

  return (
    <div
      ref={stage}
      role="img"
      aria-label="A laptop, camera, projector, books, microscope and badminton rackets turning around the ShareSpace butterfly"
      className="relative mx-auto h-88 w-full max-w-160 select-none sm:h-108"
    >
      {/* Soft champagne light behind the logo, and the line the panels travel on */}
      <div className="absolute top-1/2 left-1/2 size-80 max-w-full -translate-1/2 rounded-full bg-radial from-[#dcc08a2e] to-transparent to-70%" />
      <div
        ref={ring}
        className="border-gold-300/25 absolute top-1/2 left-1/2 -translate-1/2 rounded-[50%] border"
      />

      <div className="absolute top-[46%] left-1/2 z-50 -translate-1/2">
        <LogoMark className="ring-gold-300/20 size-32 rounded-full ring-8 sm:size-44" art="w-[70%]" since />
      </div>

      {ITEMS.map((item, index) => (
        <div
          key={item.name}
          ref={(node) => (panels.current[index] = node)}
          onPointerEnter={() => (paused.current = true)}
          onPointerLeave={() => (paused.current = false)}
          className="absolute top-1/2 left-1/2 w-26 overflow-hidden rounded-xl shadow-[0_18px_35px_-18px_#000] sm:w-40 sm:rounded-2xl"
        >
          <ProductPhoto resource={item} src={item.src} />
          {/* A glass edge, and the shade that makes far panels recede */}
          <div className="absolute inset-0 rounded-[inherit] bg-linear-to-br from-white/15 via-transparent to-black/25 ring-1 ring-white/20 ring-inset" />
          <div className="bg-ink-950 absolute inset-0 opacity-(--shade)" />
        </div>
      ))}

      <p className="text-gold-200 absolute inset-x-0 bottom-0 text-center text-xs font-semibold tracking-[0.25em] uppercase">
        {ITEMS[front].name}
      </p>
    </div>
  )
}
