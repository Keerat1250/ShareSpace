import { ArrowRight, Check } from 'lucide-react'
import { motion } from 'motion/react'
import CountUp from '../../components/motion/CountUp.jsx'
import Reveal from '../../components/motion/Reveal.jsx'
import HeroVisual from '../../components/three/HeroVisual.jsx'
import Button from '../../components/ui/Button.jsx'
import TiltCard from '../../components/ui/TiltCard.jsx'
import { categories, roles, stats, steps } from './landingContent.js'

const rise = {
  hidden: { opacity: 0, y: 24 },
  show: { opacity: 1, y: 0, transition: { duration: 0.6, ease: [0.22, 1, 0.36, 1] } },
}

function SectionHeading({ eyebrow, title }) {
  return (
    <Reveal className="mx-auto max-w-2xl text-center">
      <p className="text-brand-300 text-xs font-semibold tracking-[0.2em] uppercase">{eyebrow}</p>
      <h2 className="mt-3 text-3xl font-bold text-white sm:text-4xl">{title}</h2>
    </Reveal>
  )
}

function Hero() {
  return (
    <section className="relative overflow-hidden pt-24 lg:pt-28">
      <div className="bg-grid pointer-events-none absolute inset-0" />
      <div className="bg-brand-500/20 pointer-events-none absolute -top-40 -left-32 size-128 rounded-full blur-3xl" />
      <div className="bg-accent-500/10 pointer-events-none absolute top-40 -right-40 size-128 rounded-full blur-3xl" />

      <div className="relative mx-auto grid max-w-7xl items-center gap-6 px-4 pb-16 sm:px-6 lg:grid-cols-[1fr_1.1fr]">
        <motion.div initial="hidden" animate="show" transition={{ staggerChildren: 0.1 }}>
          <motion.p
            variants={rise}
            className="glass inline-block rounded-full px-4 py-1.5 text-xs font-semibold text-white"
          >
            College resource sharing
          </motion.p>
          <motion.h1
            variants={rise}
            className="mt-6 text-5xl leading-[1.05] font-extrabold text-white sm:text-6xl xl:text-7xl"
          >
            Borrow it. <br />
            <span className="text-gradient">Don&apos;t buy it.</span>
          </motion.h1>
          <motion.p variants={rise} className="mt-6 max-w-lg text-lg text-slate-300">
            Laptops, cameras, projectors and lab gear already on campus, requested online and
            approved by the people who own them.
          </motion.p>
          <motion.div variants={rise} className="mt-9 flex flex-wrap gap-3">
            <Button to="/resources" size="lg">
              Browse resources
              <ArrowRight className="size-4" aria-hidden="true" />
            </Button>
            <Button to="/register" variant="secondary" size="lg">
              Share your equipment
            </Button>
          </motion.div>
        </motion.div>

        <HeroVisual />
      </div>
    </section>
  )
}

function Stats() {
  return (
    <section className="mx-auto max-w-6xl px-4 sm:px-6">
      <Reveal>
        <dl className="glass grid grid-cols-2 gap-y-8 rounded-3xl px-4 py-8 lg:grid-cols-4">
          {stats.map((stat) => (
            <div key={stat.label} className="flex flex-col-reverse px-2 text-center">
              <dt className="mt-1 text-sm text-slate-400">{stat.label}</dt>
              <dd className="font-display text-4xl font-bold text-white">
                <CountUp value={stat.value} />
              </dd>
            </div>
          ))}
        </dl>
      </Reveal>
    </section>
  )
}

function HowItWorks() {
  return (
    <section id="how-it-works" className="mx-auto max-w-7xl scroll-mt-16 px-4 py-24 sm:px-6">
      <SectionHeading eyebrow="How it works" title="From request to return" />
      <ol className="mt-12 grid gap-5 sm:grid-cols-2 lg:grid-cols-4">
        {steps.map(({ icon: Icon, title, text }, index) => (
          <li key={title}>
            <Reveal delay={index * 0.08} className="h-full">
              <TiltCard className="glass hover:border-brand-400/40 relative h-full rounded-3xl p-6 transition-colors">
                <span className="font-display absolute top-5 right-6 text-4xl font-bold text-white/10">
                  {index + 1}
                </span>
                <div className="bg-brand-400/15 text-brand-300 grid size-12 place-items-center rounded-2xl">
                  <Icon aria-hidden="true" />
                </div>
                <h3 className="mt-6 text-lg font-semibold text-white">{title}</h3>
                <p className="mt-2 text-sm leading-relaxed text-slate-400">{text}</p>
              </TiltCard>
            </Reveal>
          </li>
        ))}
      </ol>
    </section>
  )
}

function Categories() {
  return (
    <section id="categories" className="mx-auto max-w-6xl scroll-mt-16 px-4 pb-24 sm:px-6">
      <SectionHeading eyebrow="Categories" title="What can be shared" />
      <ul className="mt-12 grid grid-cols-2 gap-4 md:grid-cols-4">
        {categories.map(({ icon: Icon, name }, index) => (
          <li key={name}>
            <Reveal delay={(index % 4) * 0.06}>
              <motion.div
                whileHover={{ y: -6 }}
                className="glass group hover:border-accent-400/40 flex flex-col items-center gap-3 rounded-2xl py-8 transition-colors"
              >
                <Icon
                  className="text-brand-300 group-hover:text-accent-300 size-7 transition-colors"
                  aria-hidden="true"
                />
                <span className="text-sm font-semibold text-white">{name}</span>
              </motion.div>
            </Reveal>
          </li>
        ))}
      </ul>
    </section>
  )
}

function Roles() {
  return (
    <section className="mx-auto max-w-6xl px-4 pb-24 sm:px-6">
      <SectionHeading eyebrow="Two roles" title="Built for borrowers and lenders" />
      <div className="mt-12 grid gap-5 md:grid-cols-2">
        {roles.map(({ icon: Icon, title, points, cta }, index) => (
          <Reveal key={title} delay={index * 0.1}>
            <div className="glass flex h-full flex-col rounded-3xl p-8">
              <Icon className="text-accent-400 size-8" aria-hidden="true" />
              <h3 className="mt-5 text-2xl font-bold text-white">{title}</h3>
              <ul className="mt-5 flex-1 space-y-3">
                {points.map((point) => (
                  <li key={point} className="flex gap-3 text-sm text-slate-300">
                    <Check className="text-brand-400 size-5 shrink-0" aria-hidden="true" />
                    {point}
                  </li>
                ))}
              </ul>
              <Button to="/register" variant="secondary" className="mt-8 self-start">
                {cta}
              </Button>
            </div>
          </Reveal>
        ))}
      </div>
    </section>
  )
}

export default function Landing() {
  return (
    <>
      <Hero />
      <Stats />
      <HowItWorks />
      <Categories />
      <Roles />
    </>
  )
}
