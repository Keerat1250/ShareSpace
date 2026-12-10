import { CircleAlert, CircleCheck } from 'lucide-react'
import { AnimatePresence, motion } from 'motion/react'
import { useCallback, useRef, useState } from 'react'
import { ToastContext } from './toast.js'

export default function ToastProvider({ children }) {
  const [toasts, setToasts] = useState([])
  const nextId = useRef(0)

  const show = useCallback((message, type = 'success') => {
    const id = ++nextId.current
    setToasts((list) => [...list, { id, message, type }])
    setTimeout(() => setToasts((list) => list.filter((t) => t.id !== id)), 4500)
  }, [])

  return (
    <ToastContext.Provider value={show}>
      {children}
      <div
        className="pointer-events-none fixed right-4 bottom-4 z-100 flex max-w-sm flex-col gap-2"
        aria-live="polite"
      >
        <AnimatePresence>
          {toasts.map(({ id, message, type }) => (
            <motion.div
              key={id}
              initial={{ opacity: 0, x: 40 }}
              animate={{ opacity: 1, x: 0 }}
              exit={{ opacity: 0, x: 40 }}
              className={`bg-raised flex items-start gap-3 rounded-2xl border px-4 py-3 text-sm text-white shadow-xl ${
                type === 'error' ? 'border-rose-400/40' : 'border-brand-400/40'
              }`}
            >
              {type === 'error' ? (
                <CircleAlert className="size-5 shrink-0 text-rose-400" aria-hidden="true" />
              ) : (
                <CircleCheck className="text-brand-400 size-5 shrink-0" aria-hidden="true" />
              )}
              {message}
            </motion.div>
          ))}
        </AnimatePresence>
      </div>
    </ToastContext.Provider>
  )
}
