const MAX_SIDE = 1600

/**
 * Redraws a photo as a JPEG of a sensible size. This also drops hidden details
 * such as the place a phone photo was taken, because listings are public.
 */
export async function prepareImage(file) {
  const picture = await createImageBitmap(file).catch(() => {
    throw new Error('This image could not be read. Choose another one.')
  })
  const scale = Math.min(1, MAX_SIDE / Math.max(picture.width, picture.height))
  const canvas = document.createElement('canvas')
  canvas.width = Math.max(1, Math.round(picture.width * scale))
  canvas.height = Math.max(1, Math.round(picture.height * scale))

  const context = canvas.getContext('2d')
  context.fillStyle = '#fff' // JPEG has no transparency
  context.fillRect(0, 0, canvas.width, canvas.height)
  context.drawImage(picture, 0, 0, canvas.width, canvas.height)
  picture.close()

  const blob = await new Promise((resolve) => canvas.toBlob(resolve, 'image/jpeg', 0.85))
  if (!blob) throw new Error('This image could not be read. Choose another one.')
  return blob
}
