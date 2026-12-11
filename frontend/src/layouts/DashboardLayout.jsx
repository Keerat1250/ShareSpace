import { LogOut, Menu, X } from 'lucide-react'
import { motion } from 'motion/react'
import { useState } from 'react'
import { NavLink, Outlet, useNavigate } from 'react-router-dom'
import PageTransition from '../components/motion/PageTransition.jsx'
import NotificationBell from '../components/notifications/NotificationBell.jsx'
import Logo, { LogoPlaque } from '../components/ui/Logo.jsx'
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
    <div className="bg-ink-900 border-line flex h-full w-64 flex-col overflow-y-auto border-r p-4">
      <LogoPlaque className="shrink-0" />
      <p className="text-gold-300 short:mt-3 mt-5 px-3 text-xs font-semibold tracking-widest uppercase">
        {role} area
      </p>

      <nav className="short:py-1 flex min-h-0 flex-1 flex-col justify-evenly gap-1 overflow-y-auto py-3">
        {items.map(({ path, label, icon: Icon }) => (
          <NavLink
            key={path}
            to={path}
            // The dashboard link must not stay highlighted on its sub-pages.
            end={path.split('/').length === 2}
            onClick={onNavigate}
            className={({ isActive }) =>
              `short:min-h-10 flex max-h-16 min-h-11 flex-1 items-center gap-3 rounded-xl px-3 text-[0.95rem] font-medium transition-colors ${
                isActive
                  ? 'bg-brand-400/12 text-white shadow-[inset_3px_0_0_var(--color-brand-400)]'
                  : 'hover:bg-white/5 hover:text-white'
              }`
            }
          >
            <Icon className="size-5" aria-hidden="true" />
            {label}
          </NavLink>
        ))}
      </nav>

      <div className="border-line border-t pt-3">
        <p className="truncate px-3 text-sm font-semibold text-white">{user?.name}</p>
        <p className="truncate px-3 text-xs text-slate-400">{user?.email}</p>
        <button
          type="button"
          onClick={handleLogout}
          className="border-gold-300/45 bg-gold-300/10 text-gold-200 hover:border-gold-300 hover:bg-gold-200 hover:text-ink-950 mt-3 flex w-full cursor-pointer items-center justify-center gap-2 rounded-xl border px-3 py-2.5 text-sm font-semibold transition-colors"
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
  const notifications = role !== 'Admin' // the admin does not receive any

  return (
    <div className="page-light min-h-screen lg:pl-64">
      <aside className="fixed inset-y-0 left-0 hidden lg:block">
        <Sidebar role={role} items={items} />
      </aside>

      {/* Phones: logo, bell and menu. Large screens: only a slim row for the bell. */}
      <header
        className={`border-line bg-ink-900/90 sticky top-0 z-30 flex h-18 items-center justify-between border-b px-4 text-white backdrop-blur ${
          notifications ? 'lg:h-14 lg:justify-end lg:px-8' : 'lg:hidden'
        }`}
      >
        <div className="lg:hidden">
          <Logo />
        </div>
        <div className="flex items-center gap-1">
          {notifications && <NotificationBell />}
          <button
            type="button"
            className="cursor-pointer p-2 lg:hidden"
            onClick={() => setOpen(true)}
            aria-label="Open menu"
          >
            <Menu />
          </button>
        </div>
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

      <main className="mx-auto max-w-[76rem] p-4 sm:p-8">
        <PageTransition>
          <Outlet />
        </PageTransition>
      </main>
    </div>
  )
}
