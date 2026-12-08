import {
  BookOpen,
  Camera,
  DoorOpen,
  Dumbbell,
  FlaskConical,
  Laptop,
  Package,
  Projector,
} from 'lucide-react'

// Keys match Resource.Category in Java.
export const CATEGORIES = {
  LAPTOPS: { label: 'Laptops', icon: Laptop, tone: 'from-sky-500 to-indigo-500' },
  CAMERAS: { label: 'Cameras', icon: Camera, tone: 'from-fuchsia-500 to-rose-500' },
  PROJECTORS: { label: 'Projectors', icon: Projector, tone: 'from-amber-500 to-orange-500' },
  BOOKS: { label: 'Books', icon: BookOpen, tone: 'from-emerald-500 to-teal-500' },
  LAB_EQUIPMENT: { label: 'Lab equipment', icon: FlaskConical, tone: 'from-teal-500 to-cyan-500' },
  SPORTS: { label: 'Sports', icon: Dumbbell, tone: 'from-lime-500 to-green-600' },
  STUDY_SPACES: { label: 'Study spaces', icon: DoorOpen, tone: 'from-violet-500 to-indigo-500' },
  OTHER: { label: 'Other', icon: Package, tone: 'from-slate-500 to-slate-700' },
}
