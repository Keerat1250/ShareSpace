import { Menu, X } from 'lucide-react'
import { AnimatePresence, motion } from 'motion/react'
import { useState } from 'react'
import { Link, Outlet } from 'react-router-dom'
import PageTransition from '../components/motion/PageTransition.jsx'
import Button from '../components/ui/Button.jsx'
import Logo from '../components/ui/Logo.jsx'
import { homeFor, useAuth } from '../context/AuthContext.js'

const links = [
  { to: '/#how-it-works', label: 'How it works' },
  { to: '/#categories', label: 'Categories' },
  { to: '/resources', label: 'Browse' },
]

export default function PublicLayout() {
  const { user } = useAuth()
  const [open, setOpen] = useState(false)
  const close = () => setOpen(false)
  const account = user
    ? { to: homeFor(user), label: 'My dashboard' }
    : { to: '/register', label: 'Get started' }

  return (
    <div className="bg-ink-950 flex min-h-screen flex-col text-slate-300">
      <header
        className={`fixed inset-x-0 top-0 z-50 border-b border-white/5 backdrop-blur-xl ${
          open ? 'bg-ink-950' : 'bg-ink-950/70'
        }`}
      >
        <nav className="mx-auto flex h-16 max-w-7xl items-center justify-between px-4 sm:px-6">
          <Logo light />

          <div className="hidden items-center gap-8 md:flex">
            {links.map((link) => (
              <Link key={link.to} to={link.to} className="text-sm font-medium hover:text-white">
                {link.label}
              </Link>
            ))}
          </div>

          <div className="hidden items-center gap-3 md:flex">
            {!user && (
              <Link to="/login" className="px-3 text-sm font-semibold text-white">
                Log in
              </Link>
            )}
            <Button to={account.to} size="sm">
              {account.label}
            </Button>
          </div>

          <button
            type="button"
            className="cursor-pointer p-2 text-white md:hidden"
            onClick={() => setOpen(!open)}
            aria-expanded={open}
            aria-label="Toggle menu"
          >
            {open ? <X /> : <Menu />}
          </button>
        </nav>

        <AnimatePresence>
          {open && (
            <motion.div
              initial={{ height: 0, opacity: 0 }}
              animate={{ height: 'auto', opacity: 1 }}
              exit={{ height: 0, opacity: 0 }}
              className="overflow-hidden md:hidden"
            >
              <div className="flex flex-col gap-1 px-4 pb-4">
                {[...links, ...(user ? [] : [{ to: '/login', label: 'Log in' }])].map((link) => (
                  <Link
                    key={link.to}
                    to={link.to}
                    onClick={close}
                    className="rounded-lg px-3 py-2.5 font-medium hover:bg-white/5"
                  >
                    {link.label}
                  </Link>
                ))}
                <Button to={account.to} onClick={close} className="mt-2">
                  {account.label}
                </Button>
              </div>
            </motion.div>
          )}
        </AnimatePresence>
      </header>

      <main className="flex-1">
        <PageTransition>
          <Outlet />
        </PageTransition>
      </main>

      <footer className="border-t border-white/10">
        <div className="mx-auto flex max-w-7xl flex-col gap-4 px-4 py-8 text-sm sm:flex-row sm:items-center sm:justify-between sm:px-6">
          <Logo light />
          <p className="text-slate-400">
            College resource sharing. Payments are collected offline in cash (₹).
          </p>
        </div>
      </footer>
    </div>
  )
}
