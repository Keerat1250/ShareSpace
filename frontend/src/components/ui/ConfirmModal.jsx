import { useState } from 'react'
import Button from './Button.jsx'
import Modal from './Modal.jsx'
import { useToast } from './toast.js'

/**
 * Asks before running an action, then reports the result.
 * `onDone` runs after success or failure so the page can reload its data.
 */
export default function ConfirmModal({ title, confirmLabel, success, run, onDone, onClose, children }) {
  const toast = useToast()
  const [working, setWorking] = useState(false)

  async function confirm() {
    setWorking(true)
    try {
      await run()
      toast(success)
    } catch (failure) {
      toast(failure.message, 'error')
    }
    onClose()
    onDone()
  }

  return (
    <Modal title={title} onClose={onClose}>
      <div className="mt-3 space-y-3 text-sm text-slate-600">{children}</div>
      <div className="mt-6 flex justify-end gap-3">
        <Button variant="outline" size="sm" onClick={onClose}>
          Not now
        </Button>
        <Button size="sm" onClick={confirm} disabled={working}>
          {working ? 'Working…' : confirmLabel}
        </Button>
      </div>
    </Modal>
  )
}
