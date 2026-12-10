import Reveal from '../motion/Reveal.jsx'

/** One number on a dashboard. */
export default function Stat({ icon: Icon, label, delay, children }) {
  return (
    <Reveal delay={delay} className="h-full">
      <div className="card hover:border-gold-300/40 h-full p-5 transition-colors">
        <Icon className="text-gold-300 size-5" aria-hidden="true" />
        <p className="font-display mt-3 text-3xl font-bold text-white">{children}</p>
        <p className="text-sm text-slate-400">{label}</p>
      </div>
    </Reveal>
  )
}
