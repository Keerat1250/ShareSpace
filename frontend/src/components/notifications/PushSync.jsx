import { useEffect } from 'react'
import { useNavigate } from 'react-router-dom'
import { useAuth } from '../../context/AuthContext.js'
import { pushSupported, registerServiceWorker, syncPush } from '../../utils/push.js'

export default function PushSync() {
  const userId = useAuth().user?.userId
  const navigate = useNavigate()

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
    if (userId) syncPush(userId).catch(() => {})
  }, [userId])

  return null
}
