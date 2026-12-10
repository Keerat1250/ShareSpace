import Button from '../../components/ui/Button.jsx'

export default function NotFound() {
  return (
    <section className="px-4 py-40 text-center">
      <p className="font-display text-brand-400 text-7xl font-extrabold">404</p>
      <h1 className="mt-4 text-2xl font-bold text-white">This page does not exist</h1>
      <Button to="/" className="mt-8">
        Back to home
      </Button>
    </section>
  )
}
