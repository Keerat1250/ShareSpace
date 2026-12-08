import { LogOut, Menu, X } from 'lucide-react'
import { motion } from 'motion/react'
import { useState } from 'react'
import { NavLink, Outlet, useNavigate } from 'react-router-dom'
import PageTransition from '../components/motion/PageTransition.jsx'
import Logo from '../components/ui/Logo.jsx'
import SampleDataNotice from '../components/ui/SampleDataNotice.jsx'
import { useAuth } from '../context/AuthContext.js'

function Sidebar({ role, items, onNavigate }) {
  const { user, logout } = useAuth()
  const navigate = useNavigate()

  async function handleLogout() {
    // Leave the protected area first, so we land on home rather than the login page.
    navigate('/')
    await logout()
  }

  return (
    <div className="bg-ink-900 flex h-full w-64 flex-col p-4 text-slate-300">
      <div className="px-2 py-2">
        <Logo light />
      </div>
      <p className="text-brand-300 mt-6 px-3 text-xs font-semibold tracking-widest uppercase">
        {role} area
      </p>

      <nav className="mt-3 flex flex-1 flex-col gap-1">
        {items.map(({ path, label, icon: Icon }) => (
          <NavLink
            key={path}
            to={path}
            // The dashboard link must not stay highlighted on its sub-pages.
            end={path.split('/').length === 2}
            onClick={onNavigate}
            className={({ isActive }) =>
              `flex items-center gap-3 rounded-xl px-3 py-2.5 text-sm font-medium transition-colors ${
                isActive ? 'bg-brand-400/15 text-white' : 'hover:bg-white/5 hover:text-white'
              }`
            }
          >
            <Icon className="size-4.5" aria-hidden="true" />
            {label}
          </NavLink>
        ))}
      </nav>

      <div className="border-t border-white/10 pt-3">
        <p className="truncate px-3 text-sm font-semibold text-white">{user?.name}</p>
        <p className="truncate px-3 text-xs text-slate-400">{user?.email}</p>
        <button
          type="button"
          onClick={handleLogout}
          className="mt-2 flex w-full cursor-pointer items-center gap-3 rounded-xl px-3 py-2.5 text-sm font-medium hover:bg-white/5"
        >
          <LogOut className="size-4.5" aria-hidden="true" />
          Log out
        </button>
      </div>
    </div>
  )
}

export default function DashboardLayout({ role, items }) {
  const [open, setOpen] = useState(false)

  return (
    <div className="bg-paper min-h-screen lg:pl-64">
      <aside className="fixed inset-y-0 left-0 hidden lg:block">
        <Sidebar role={role} items={items} />
      </aside>

      <header className="sticky top-0 z-30 flex h-16 items-center justify-between border-b border-slate-200 bg-white/85 px-4 backdrop-blur lg:hidden">
        <Logo />
        <button
          type="button"
          className="cursor-pointer p-2"
          onClick={() => setOpen(true)}
          aria-label="Open menu"
        >
          <Menu />
        </button>
      </header>

      {open && (
        <div className="fixed inset-0 z-40 lg:hidden">
          <button
            type="button"
            className="bg-ink-950/60 absolute inset-0"
            onClick={() => setOpen(false)}
            aria-label="Close menu"
          />
          <motion.aside
            initial={{ x: -264 }}
            animate={{ x: 0 }}
            transition={{ type: 'spring', stiffness: 320, damping: 32 }}
            className="relative flex h-full w-fit"
          >
            <Sidebar role={role} items={items} onNavigate={() => setOpen(false)} />
            <button
              type="button"
              className="h-fit cursor-pointer p-3 text-white"
              onClick={() => setOpen(false)}
              aria-label="Close menu"
            >
              <X />
            </button>
          </motion.aside>
        </div>
      )}

      <main className="mx-auto max-w-6xl p-4 sm:p-8">
        <div className="mb-5">
          <SampleDataNotice />
        </div>
        <PageTransition>
          <Outlet />
        </PageTransition>
      </main>
    </div>
  )
}
