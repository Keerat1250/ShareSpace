import { motion } from 'motion/react'
import { useEffect, useRef } from 'react'

/** Uses the native <dialog>, which handles focus trapping and the Escape key. */
export default function Modal({ title, onClose, children }) {
  const ref = useRef(null)

  useEffect(() => {
    const dialog = ref.current
    if (!dialog.open) dialog.showModal()
    return () => dialog.close()
  }, [])

  return (
    <dialog
      ref={ref}
      onCancel={(event) => {
        event.preventDefault()
        onClose()
      }}
      className="backdrop:bg-ink-950/60 m-auto w-[min(28rem,calc(100%-2rem))] bg-transparent backdrop:backdrop-blur-sm"
    >
      <motion.div
        initial={{ opacity: 0, scale: 0.95, y: 10 }}
        animate={{ opacity: 1, scale: 1, y: 0 }}
        className="text-ink-900 rounded-3xl bg-white p-6 shadow-2xl"
      >
        <h2 className="text-xl font-bold">{title}</h2>
        {children}
      </motion.div>
    </dialog>
  )
}
