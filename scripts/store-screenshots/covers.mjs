// The pure half of prepare-pictures.mjs: the grey copy of a cover, and where each picture of the captures comes from.
const PAINT_TYPES = new Set(['fl', 'st'])
const PRECISION = 10_000
// The episode the sample reader goes on from.
const NEXT_EPISODE = 'thumbnails/exodus/09.svg'

/**
 * The same Lottie file with every color of a fill and of a line replaced by its luminance, as the app's CoverGreyMaker
 * (core/covers) makes it: the captures give the screens both files ready.
 */
export function greyOf(element) {
  if (Array.isArray(element)) return element.map(greyOf)
  if (element === null || typeof element !== 'object') return element
  const isPainted = PAINT_TYPES.has(element.ty)
  return Object.fromEntries(
    Object.entries(element).map(([key, value]) => [key, isPainted && key === 'c' ? greyProperty(value) : greyOf(value)]),
  )
}

function greyProperty(property) {
  if (!Array.isArray(property?.k)) return property
  const isAnimated = typeof property.k[0] === 'object'
  return { ...property, k: isAnimated ? property.k.map(greyKeyframe) : greyColor(property.k) }
}

function greyKeyframe(keyframe) {
  const grey = { ...keyframe }
  if (grey.s) grey.s = greyColor(grey.s)
  if (grey.e) grey.e = greyColor(grey.e)
  return grey
}

function greyColor(color) {
  // Why: CoverGreyMaker leaves what isn't a color of three channels as it is.
  if (!Array.isArray(color) || color.length < 3) return color
  const [red, green, blue, ...rest] = color
  const luminance = Math.round((0.2126 * red + 0.7152 * green + 0.0722 * blue) * PRECISION) / PRECISION
  return [luminance, luminance, luminance, ...rest]
}

/** The drawings the seed asks for by name (StoreScreenshotsEpisodes), from the media repository's files. */
export function drawingsOf(files) {
  const covers = files
    .filter((file) => /^covers\/[a-z0-9-]+\.svg$/.test(file))
    .map((file) => ({ from: file, to: file.slice('covers/'.length).replace('.svg', '.webp') }))
  const episodes = files
    .filter((file) => /^thumbnails\/genesis\/\d+\.svg$/.test(file))
    .map((file) => ({ from: file, to: `episode_${Number.parseInt(file.split('/').at(-1), 10)}.webp` }))
  const next = files.filter((file) => file === NEXT_EPISODE).map((from) => ({ from, to: 'exodus_9.webp' }))
  return [...covers, ...episodes, ...next]
}
