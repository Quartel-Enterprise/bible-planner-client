import type { NoteDrawing, NoteStroke } from './model'

/** A run of a stroke drawn at one width, as an SVG path. */
export interface StrokePath {
  readonly d: string
  readonly width: number
}

/** The part of the canvas something is written on, in its units. */
export interface DrawingBounds {
  readonly x: number
  readonly y: number
  readonly width: number
  readonly height: number
}

/** How much wider or thinner, of its width, the line gets before it takes another path: too little for the eye to see. */
const WIDTH_STEP = 0.12
/** The room left around what is written, in canvas units. */
const BOUNDS_PADDING = 8

function at(values: ArrayLike<number>, index: number): number {
  return values[index] ?? 0
}

function rounded(value: number): string {
  return String(Math.round(value * 100) / 100)
}

/*
 * Why: an SVG path has one width while the pen's changes with the pressure, so the line is cut where its width changes.
 * It goes from the middle of one pair of points to the next, curving by the point between them, so a cut falls where
 * both sides already run the same way and the line stays smooth.
 */
/** A stroke's line as paths to draw with round ends, in canvas units. */
export function strokePaths({ x, y, widths }: NoteStroke): StrokePath[] {
  const count = Math.min(x.length, y.length)
  if (count === 0) return []
  const point = (px: number, py: number) => `${rounded(px)} ${rounded(py)}`
  // Why: a line of no length draws nothing in some browsers, and a dot is a stroke of one point.
  if (count === 1) return [{ d: `M${point(at(x, 0), at(y, 0))}h0.01`, width: at(widths, 0) }]
  const paths: StrokePath[] = []
  let from = point(at(x, 0), at(y, 0))
  let d = ''
  let width = 0
  for (let index = 0; index < count; index++) {
    const pointWidth = at(widths, index)
    if (d === '' || Math.abs(pointWidth - width) > width * WIDTH_STEP) {
      if (d !== '') paths.push({ d, width })
      d = `M${from}`
      width = pointWidth
    }
    const isLast = index === count - 1
    const to = isLast
      ? point(at(x, index), at(y, index))
      : point((at(x, index) + at(x, index + 1)) / 2, (at(y, index) + at(y, index + 1)) / 2)
    d += index === 0 || isLast ? `L${to}` : `Q${point(at(x, index), at(y, index))} ${to}`
    from = to
  }
  paths.push({ d, width })
  return paths
}

/** What the strokes cover, or the whole canvas when there are none. */
export function drawingBounds(drawing: NoteDrawing): DrawingBounds {
  let left = Infinity
  let top = Infinity
  let right = -Infinity
  let bottom = -Infinity
  for (const { x, y, widths } of drawing.strokes) {
    for (let index = 0; index < Math.min(x.length, y.length); index++) {
      const reach = at(widths, index) / 2 + BOUNDS_PADDING
      left = Math.min(left, at(x, index) - reach)
      right = Math.max(right, at(x, index) + reach)
      top = Math.min(top, at(y, index) - reach)
      bottom = Math.max(bottom, at(y, index) + reach)
    }
  }
  if (left > right) return { x: 0, y: 0, width: drawing.width, height: drawing.height }
  return { x: left, y: top, width: right - left, height: bottom - top }
}
