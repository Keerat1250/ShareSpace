import { ArrowRight } from 'lucide-react'
import { motion } from 'motion/react'
import { useState } from 'react'
import Reveal from '../../components/motion/Reveal.jsx'
import { CATEGORIES } from '../../components/resources/categories.js'
import ProductPhoto from '../../components/resources/ProductPhoto.jsx'
import HeroOrbit from '../../components/hero/HeroOrbit.jsx'
import Button from '../../components/ui/Button.jsx'
import { Wordmark } from '../../components/ui/Logo.jsx'
import { categories, roles, rules, steps } from './landingContent.js'

const rise = {
  hidden: { opacity: 0, y: 24 },
  show: { opacity: 1, y: 0, transition: { duration: 0.6, ease: [0.22, 1, 0.36, 1] } },
}

function SectionHeading({ title, text }) {
  return (
    <Reveal className="max-w-2xl">
      <h2 className="text-3xl font-extrabold text-white sm:text-4xl">{title}</h2>
      <p className="mt-2 text-slate-400">{text}</p>
    </Reveal>
  )
}

function Hero() {
  return (
    <section className="page pt-28 pb-20">
      <motion.div initial="hidden" animate="show" transition={{ staggerChildren: 0.12 }}>
        {/* Name on the left, what it is on the right, joined by one rule. */}
        <div className="border-gold-300/25 flex flex-col gap-4 border-b pb-7 md:flex-row md:items-end md:justify-between">
          <motion.h1 variants={rise}>
            <Wordmark className="text-gold-200 text-[clamp(3.25rem,8.5vw,7rem)] tracking-normal" />
          </motion.h1>
          <motion.p variants={rise} className="md:pb-3 md:text-right">
            <span className="block text-xs font-semibold tracking-[0.2em] text-slate-200 uppercase sm:text-sm">
              The college lending desk
            </span>
            <span className="mt-1 block text-sm text-slate-400">Students borrow · Owners approve</span>
          </motion.p>
        </div>
      </motion.div>

      <div className="mt-6 grid items-center gap-8 lg:grid-cols-2">
        <motion.div initial="hidden" animate="show" transition={{ staggerChildren: 0.1 }}>
          {/* w-fit keeps the gradient as wide as the words, so both colours show */}
          <motion.h2
            variants={rise}
            className="to-gold-300 via-gold-200 w-fit bg-linear-to-r from-white from-20% bg-clip-text pb-1 text-[clamp(1.5rem,7vw,2.25rem)] leading-tight font-bold text-transparent"
          >
            <span className="block text-balance">Everything You Need.</span>
            <span className="block text-balance">Nothing You Need to Own.</span>
          </motion.h2>
          <motion.p variants={rise} className="mt-4 max-w-lg text-lg leading-relaxed text-slate-300">
            Need a camera for a weekend or a projector for a presentation? Request equipment that
            is already on campus, and the person who owns it says yes or no.
          </motion.p>
          <motion.div variants={rise} className="mt-7 flex flex-wrap gap-3">
            <Button to="/resources">
              Browse resources
              <ArrowRight className="size-4" aria-hidden="true" />
            </Button>
            <Button to="/register" variant="secondary">
              Share your equipment
            </Button>
          </motion.div>
          {/* The booking rules, set as one specification strip */}
          <motion.dl
            variants={rise}
            className="mt-10 grid max-w-lg grid-cols-3 divide-x divide-white/10 border-t border-white/10 pt-5"
          >
            {rules.map((rule) => (
              <div key={rule.label} className="flex flex-col px-4 first:pl-0 last:pr-0">
                <dt className="order-2 mt-1 text-xs leading-snug text-slate-400">{rule.label}</dt>
                <dd className="font-display text-2xl font-bold text-white">
                  {rule.value}
                  {rule.unit && (
                    <span className="text-brand-300 ml-1 text-sm font-semibold">{rule.unit}</span>
                  )}
                </dd>
              </div>
            ))}
          </motion.dl>
        </motion.div>

        <HeroOrbit />
      </div>
    </section>
  )
}

/** The line joining the steps. It draws itself once, when scrolled into view. */
function Connector({ from, className }) {
  return (
    <motion.span
      aria-hidden="true"
      initial={from}
      whileInView={{ scaleX: 1, scaleY: 1 }}
      viewport={{ once: true }}
      transition={{ duration: 1.2, ease: 'easeInOut' }}
      className={`from-brand-400 to-gold-300 absolute ${className}`}
    />
  )
}

/** A timeline: across the page on large screens, down the page on phones. */
function HowItWorks() {
  return (
    <section id="how-it-works" className="page scroll-mt-18 py-20">
      <SectionHeading title="From request to return" text="Follow one booking from start to finish." />

      <div className="relative mt-12">
        <Connector from={{ scaleY: 0 }} className="top-2 bottom-2 left-7 w-0.5 origin-top bg-linear-to-b lg:hidden" />
        <Connector from={{ scaleX: 0 }} className="top-7 right-[calc(25%-3.25rem)] left-7 hidden h-0.5 origin-left bg-linear-to-r lg:block" />

        <ol className="relative grid gap-10 lg:grid-cols-4 lg:gap-8">
          {steps.map(({ icon: Icon, who, title, text, status }, index) => (
            <li key={title}>
              <Reveal delay={index * 0.15} className="flex gap-5 lg:block">
                <span className="bg-ink-950 border-brand-400 text-brand-300 grid size-14 shrink-0 place-items-center rounded-full border-2">
                  <Icon aria-hidden="true" />
                </span>
                <div className="lg:mt-6">
                  <p className="text-sm font-semibold text-slate-400">
                    Step {index + 1} · {who}
                  </p>
                  <h3 className="mt-1 text-xl font-bold text-white">{title}</h3>
                  <p className="mt-2 leading-relaxed text-slate-300">{text}</p>
                  {status && <p className="text-gold-300 mt-3 text-sm font-semibold">{status}</p>}
                </div>
              </Reveal>
            </li>
          ))}
        </ol>
      </div>
    </section>
  )
}

/** One modest photo beside the categories; it follows the pointer or keyboard. */
function Categories() {
  const [active, setActive] = useState(categories[0])
  const photo = (item) => `/products/${item.photo}.jpg`
  const asResource = (item) => ({ name: CATEGORIES[item.key].label, category: item.key })

  return (
    <section id="categories" className="scroll-mt-18 border-y border-white/10 py-20">
      <div className="page">
        <SectionHeading title="What can be shared" text="Eight kinds of things owners can list." />

        <div className="mt-10 grid items-start gap-10 lg:grid-cols-[26rem_1fr]">
          <div className="hidden lg:block">
            <ProductPhoto resource={asResource(active)} src={photo(active)} className="rounded-xl" />
          </div>

          <ul className="grid sm:grid-cols-2 sm:gap-x-8">
            {categories.map((item) => (
              <li key={item.key} className="border-b border-white/10">
                <button
                  type="button"
                  onMouseEnter={() => setActive(item)}
                  onFocus={() => setActive(item)}
                  onClick={() => setActive(item)}
                  aria-pressed={active === item}
                  className="group flex h-full w-full cursor-pointer items-center gap-4 py-4 text-left lg:h-19.5"
                >
                  <ProductPhoto
                    resource={asResource(item)}
                    src={photo(item)}
                    className="w-20 shrink-0 rounded-lg lg:hidden"
                  />
                  <span>
                    <span className="font-display lg:group-aria-pressed:text-brand-300 block text-xl font-bold text-white transition-colors">
                      {CATEGORIES[item.key].label}
                    </span>
                    <span className="mt-0.5 block text-sm text-slate-400">{item.examples}</span>
                  </span>
                </button>
              </li>
            ))}
          </ul>
        </div>
      </div>
    </section>
  )
}

/** The two roles side by side, split by a rule instead of two boxes. */
function Roles() {
  return (
    <section className="page py-20">
      <SectionHeading title="Borrow or lend" text="Pick the account that matches what you want to do." />
      <div className="mt-12 grid divide-y divide-white/10 md:grid-cols-2 md:divide-x md:divide-y-0">
        {roles.map(({ icon: Icon, title, points, cta }, index) => (
          <Reveal
            key={title}
            delay={index * 0.1}
            className="flex flex-col py-8 first:pt-0 last:pb-0 md:px-12 md:py-0 md:first:pl-0 md:last:pr-0"
          >
            <h3 className="flex items-center gap-3 text-2xl font-bold text-white">
              <Icon className="text-gold-300 size-6" aria-hidden="true" />
              {title}
            </h3>
            <ul className="text-slate-300 mt-4 flex-1 list-disc space-y-2 pl-5 marker:text-brand-400">
              {points.map((point) => (
                <li key={point}>{point}</li>
              ))}
            </ul>
            <Button to="/register" variant="secondary" className="mt-8 self-start">
              {cta}
            </Button>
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
      <HowItWorks />
      <Categories />
      <Roles />
    </>
  )
}
