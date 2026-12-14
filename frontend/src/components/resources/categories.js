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
  LAPTOPS: { label: 'Laptops', icon: Laptop },
  CAMERAS: { label: 'Cameras', icon: Camera },
  PROJECTORS: { label: 'Projectors', icon: Projector },
  BOOKS: { label: 'Books', icon: BookOpen },
  LAB_EQUIPMENT: { label: 'Lab equipment', icon: FlaskConical },
  SPORTS: { label: 'Sports', icon: Dumbbell },
  STUDY_SPACES: { label: 'Study spaces', icon: DoorOpen },
  OTHER: { label: 'Other', icon: Package },
}
