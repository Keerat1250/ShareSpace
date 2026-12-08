import Reveal from '../motion/Reveal.jsx'

/** One number on a dashboard. */
export default function Stat({ icon: Icon, label, delay, children }) {
  return (
    <Reveal delay={delay} className="h-full">
      <div className="h-full rounded-3xl border border-slate-200 bg-white p-5 transition-shadow hover:shadow-lg">
        <Icon className="text-brand-600 size-5" aria-hidden="true" />
        <p className="font-display mt-3 text-3xl font-bold">{children}</p>
        <p className="text-sm text-slate-500">{label}</p>
      </div>
    </Reveal>
  )
}
