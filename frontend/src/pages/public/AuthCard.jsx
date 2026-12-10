import { motion } from 'motion/react'
import { LogoPlaque } from '../../components/ui/Logo.jsx'

export default function AuthCard({ title, subtitle, children, footer }) {
  return (
    <section className="page-light relative overflow-hidden px-4 pt-28 pb-16">
      <motion.div
        initial={{ opacity: 0, y: 20 }}
        animate={{ opacity: 1, y: 0 }}
        className="relative mx-auto max-w-lg"
      >
        <LogoPlaque className="mx-auto mb-6 w-52" />
        <div className="card p-6 shadow-2xl sm:p-8">
          <h1 className="text-center text-3xl font-bold">{title}</h1>
          <p className="mt-1 text-center text-sm text-slate-400">{subtitle}</p>
          <div className="mt-6">{children}</div>
          <p className="mt-6 text-center text-sm text-slate-400">{footer}</p>
        </div>
      </motion.div>
    </section>
  )
}
