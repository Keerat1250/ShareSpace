import { motion } from 'motion/react'
import SampleDataNotice from '../../components/ui/SampleDataNotice.jsx'

export default function AuthCard({ title, subtitle, children, footer }) {
  return (
    <section className="relative overflow-hidden px-4 pt-28 pb-16">
      <div className="bg-grid pointer-events-none absolute inset-0" />
      <div className="bg-brand-500/20 pointer-events-none absolute -top-32 left-1/2 size-128 -translate-x-1/2 rounded-full blur-3xl" />

      <motion.div
        initial={{ opacity: 0, y: 20 }}
        animate={{ opacity: 1, y: 0 }}
        className="text-ink-900 relative mx-auto max-w-lg rounded-3xl bg-white p-6 shadow-2xl sm:p-8"
      >
        <h1 className="text-3xl font-bold">{title}</h1>
        <p className="mt-1 text-sm text-slate-500">{subtitle}</p>
        <div className="mt-6">{children}</div>
        <p className="mt-6 text-center text-sm text-slate-500">{footer}</p>
        <div className="mt-5">
          <SampleDataNotice />
        </div>
      </motion.div>
    </section>
  )
}
