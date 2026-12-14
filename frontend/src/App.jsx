import { MotionConfig } from 'motion/react'
import { useEffect } from 'react'
import { BrowserRouter, useLocation } from 'react-router-dom'
import PushSync from './components/notifications/PushSync.jsx'
import ToastProvider from './components/ui/ToastProvider.jsx'
import AuthProvider from './context/AuthProvider.jsx'
import AppRoutes from './routes/AppRoutes.jsx'

function ScrollManager() {
  const { pathname, hash, key } = useLocation()

  useEffect(() => {
    if (hash) {
      document.getElementById(hash.slice(1))?.scrollIntoView()
    } else {
      window.scrollTo({ top: 0, behavior: 'instant' })
    }
  }, [pathname, hash, key])

  return null
}

export default function App() {
  return (
    <MotionConfig reducedMotion="user">
      <BrowserRouter>
        <AuthProvider>
          <ToastProvider>
            <ScrollManager />
            <PushSync />
            <AppRoutes />
          </ToastProvider>
        </AuthProvider>
      </BrowserRouter>
    </MotionConfig>
  )
}
