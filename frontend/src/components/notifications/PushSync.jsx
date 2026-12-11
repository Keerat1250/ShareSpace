import { useEffect } from 'react'
import { useNavigate } from 'react-router-dom'
import { useAuth } from '../../context/AuthContext.js'
import { pushSupported, registerServiceWorker, syncPush } from '../../utils/push.js'

/** Connects the app to the service worker. It shows nothing. */
export default function PushSync() {
  const userId = useAuth().user?.userId
  const navigate = useNavigate()

  // A clicked notification asks the open tab to show its booking.
  useEffect(() => {
    if (!pushSupported) return
    const open = ({ data }) => {
      if (data?.type === 'open-page') navigate(data.path)
    }
    navigator.serviceWorker.addEventListener('message', open)
    navigator.serviceWorker.startMessages()
    return () => navigator.serviceWorker.removeEventListener('message', open)
  }, [navigate])

  useEffect(() => {
    if (pushSupported) registerServiceWorker().catch(() => {})
  }, [])

  useEffect(() => {
    // A failure here is not worth a message: the Profile page shows the real state.
    if (userId) syncPush(userId).catch(() => {})
  }, [userId])

  return null
}
