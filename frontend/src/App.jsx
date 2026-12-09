import { MotionConfig } from 'motion/react'
import { useEffect } from 'react'
import { BrowserRouter, useLocation } from 'react-router-dom'
import ToastProvider from './components/ui/ToastProvider.jsx'
import AuthProvider from './context/AuthProvider.jsx'
import AppRoutes from './routes/AppRoutes.jsx'

/** Scrolls to the #section in the URL, or to the top on a new page. */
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
    // reducedMotion="user" follows the operating system's accessibility setting
    <MotionConfig reducedMotion="user">
      <BrowserRouter>
        <AuthProvider>
          <ToastProvider>
            <ScrollManager />
            <AppRoutes />
          </ToastProvider>
        </AuthProvider>
      </BrowserRouter>
    </MotionConfig>
  )
}
