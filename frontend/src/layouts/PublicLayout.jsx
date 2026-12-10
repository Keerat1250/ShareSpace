import { Menu, X } from 'lucide-react'
import { AnimatePresence, motion } from 'motion/react'
import { useState } from 'react'
import { Link, Outlet, useLocation } from 'react-router-dom'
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
  // The Browse pages are wider, so the header and footer line up with them.
  const { pathname } = useLocation()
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
        <nav className="page flex h-18 items-center justify-between">
          <Logo />

          <div className="hidden items-center gap-8 lg:flex xl:gap-11">
            {links.map((link) => {
              // Only "Browse" is a page of its own; the other two scroll the landing page.
              const current = link.to === pathname
              return (
                <Link
                  key={link.to}
                  to={link.to}
                  aria-current={current ? 'page' : undefined}
                  className={`font-display hover:border-brand-400 border-b-2 py-1 text-lg font-semibold tracking-wide transition-colors hover:text-white ${
                    current ? 'border-brand-400 text-white' : 'border-transparent text-slate-200'
                  }`}
                >
                  {link.label}
                </Link>
              )
            })}
          </div>

          <div className="hidden items-center gap-3 lg:flex">
            {!user && (
              <Link to="/login" className="px-3 text-base font-semibold text-white">
                Log in
              </Link>
            )}
            <Button to={account.to} size="sm">
              {account.label}
            </Button>
          </div>

          <button
            type="button"
            className="cursor-pointer p-2 text-white lg:hidden"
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
              className="overflow-hidden lg:hidden"
            >
              <div className="flex flex-col gap-1 px-4 pb-4">
                {[...links, ...(user ? [] : [{ to: '/login', label: 'Log in' }])].map((link) => (
                  <Link
                    key={link.to}
                    to={link.to}
                    onClick={close}
                    className="font-display rounded-lg px-3 py-3 text-xl font-semibold text-white hover:bg-white/5"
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
        <div className="page flex flex-col gap-4 py-8 text-sm sm:flex-row sm:items-center sm:justify-between">
          <Logo />
          <p className="text-slate-400">
            College resource sharing. Payments are collected offline in cash (₹).
          </p>
        </div>
      </footer>
    </div>
  )
}
