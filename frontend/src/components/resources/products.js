// Photos are stored in public/products, all 800x600. Keep this list and
// public/products/CREDITS.md in step: most licences require the credit.
// They are examples of what students can borrow, not the exact items in stock.
export const PRODUCTS = [
  {
    name: 'Laptop',
    src: '/products/laptop.jpg',
    credit: {
      title: 'Lenovo ThinkPad T490.jpg',
      author: 'P2u111',
      licence: 'CC BY 4.0',
      licenceUrl: 'https://creativecommons.org/licenses/by/4.0',
      source: 'https://commons.wikimedia.org/wiki/File:Lenovo_ThinkPad_T490.jpg',
    },
  },
  {
    name: 'DSLR camera',
    src: '/products/camera.jpg',
    credit: {
      title: 'Nikon D3500 (crop filter retouch).jpg',
      author: 'Christian Galán Lenti',
      licence: 'CC BY-SA 4.0',
      licenceUrl: 'https://creativecommons.org/licenses/by-sa/4.0',
      source: 'https://commons.wikimedia.org/wiki/File:Nikon_D3500_(crop_filter_retouch).jpg',
    },
  },
  {
    name: 'Projector',
    src: '/products/projector.jpg',
    credit: {
      title: 'InFocus IN34.jpg',
      author: 'Dave Pape',
      licence: 'Public domain',
      licenceUrl: '',
      source: 'https://commons.wikimedia.org/wiki/File:InFocus_IN34.jpg',
    },
  },
  {
    name: 'Textbooks',
    src: '/products/books.jpg',
    credit: {
      title: 'College Textbooks.jpg',
      author: 'Inayaysad',
      licence: 'CC BY-SA 4.0',
      licenceUrl: 'https://creativecommons.org/licenses/by-sa/4.0',
      source: 'https://commons.wikimedia.org/wiki/File:College_Textbooks.jpg',
    },
  },
  {
    name: 'Microscope',
    src: '/products/microscope.jpg',
    credit: {
      title: 'Dark Cool Optical Microscope.png',
      author: 'Rouibi Dhia Eddine Nadjm',
      licence: 'CC BY-SA 4.0',
      licenceUrl: 'https://creativecommons.org/licenses/by-sa/4.0',
      source: 'https://commons.wikimedia.org/wiki/File:Dark_Cool_Optical_Microscope.png',
    },
  },
  {
    name: 'Badminton rackets',
    src: '/products/badminton.jpg',
    credit: {
      title: 'Rackets - panoramio.jpg',
      author: 'readingblade',
      licence: 'CC BY 3.0',
      licenceUrl: 'https://creativecommons.org/licenses/by/3.0',
      source: 'https://commons.wikimedia.org/wiki/File:Rackets_-_panoramio.jpg',
    },
  },
  {
    name: 'Scientific calculator',
    src: '/products/calculator.jpg',
    credit: {
      title: 'Casio FX-82 Scientific Calculator (51878773081).jpg',
      author: 'Joost J. Bakker IJmuiden',
      licence: 'CC BY 2.0',
      licenceUrl: 'https://creativecommons.org/licenses/by/2.0',
      source: 'https://commons.wikimedia.org/wiki/File:Casio_FX-82_Scientific_Calculator_(51878773081).jpg',
    },
  },
  {
    name: 'Multimeter',
    src: '/products/multimeter.jpg',
    credit: {
      title: 'Aneng AN870 multimeter 01.jpg',
      author: 'Retired electrician',
      licence: 'CC0',
      licenceUrl: 'https://creativecommons.org/publicdomain/zero/1.0/deed.en',
      source: 'https://commons.wikimedia.org/wiki/File:Aneng_AN870_multimeter_01.jpg',
    },
  },
  {
    name: 'Study room',
    src: '/products/study-room.jpg',
    credit: {
      title: 'Leiden University Library, Group Study Room.jpg',
      author: 'Libr',
      licence: 'CC BY 3.0',
      licenceUrl: 'https://creativecommons.org/licenses/by/3.0',
      source: 'https://commons.wikimedia.org/wiki/File:Leiden_University_Library,_Group_Study_Room.jpg',
    },
  },
]

const photo = (file) => `/products/${file}.jpg`

// Which photo suits a listing. The name is checked first, then the category.
const BY_NAME = [
  [/laptop|notebook computer/i, photo('laptop')],
  [/camera|dslr/i, photo('camera')],
  [/projector/i, photo('projector')],
  [/book/i, photo('books')],
  [/microscope/i, photo('microscope')],
  [/badminton|racket/i, photo('badminton')],
  [/calculator/i, photo('calculator')],
  [/multimeter/i, photo('multimeter')],
  [/study room|discussion room/i, photo('study-room')],
]

// Only categories where one photo fairly shows any item in it.
const BY_CATEGORY = {
  LAPTOPS: photo('laptop'),
  CAMERAS: photo('camera'),
  PROJECTORS: photo('projector'),
  BOOKS: photo('books'),
}

// An accessory must not borrow the photo of the thing it belongs to.
const ACCESSORY = /stand|bag|case|tripod|charger|cable|lens|screen|bulb/i

/** Returns a photo address, or null when we have no picture that shows this item. */
export function photoFor({ name, category }) {
  if (ACCESSORY.test(name)) return null
  const match = BY_NAME.find(([pattern]) => pattern.test(name))
  return match ? match[1] : (BY_CATEGORY[category] ?? null)
}
