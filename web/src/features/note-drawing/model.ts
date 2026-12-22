import type { HighlightColor } from '@/features/annotations/model'

/*
 * The shapes of the shared library's note drawings (NoteDrawingJsTypes.kt), so the components take plain objects in
 * tests and the real classes in the app.
 */

/** A list of numbers: the library's Float64Array, or an array in tests. */
export type Numbers = ArrayLike<number>

export interface NoteStroke {
  readonly isMarker: boolean
  /** null draws in the theme's own ink. */
  readonly color: HighlightColor | null | undefined
  /** One value per point the line goes through, in the canvas units of the drawing. */
  readonly x: Numbers
  readonly y: Numbers
  readonly widths: Numbers
}

export interface NoteDrawing {
  /** The size of the canvas it was written on. */
  readonly width: number
  readonly height: number
  readonly strokes: readonly NoteStroke[]
}

/** What is written by hand in a note and where it stands. */
export interface NoteDrawingState {
  /** Set only while drawingStatus is "ready". */
  readonly drawing: NoteDrawing | null | undefined
  /** "none", "not_downloaded", "ready" or "unsupported" (a newer app wrote it). */
  readonly drawingStatus: string
}
