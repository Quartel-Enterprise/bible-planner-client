import type { NoteDrawing, NoteStroke } from './model'

export function aStroke(overrides: Partial<NoteStroke> = {}): NoteStroke {
  return { isMarker: false, color: null, x: [10, 20, 30], y: [40, 50, 40], widths: [2, 2, 2], ...overrides }
}

export function aDrawing(overrides: Partial<NoteDrawing> = {}): NoteDrawing {
  return { width: 360, height: 600, strokes: [aStroke()], ...overrides }
}
