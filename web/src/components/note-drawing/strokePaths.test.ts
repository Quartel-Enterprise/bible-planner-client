import { describe, expect, it } from 'vitest'

import { drawingBounds, strokePaths } from './strokePaths'
import { aDrawing, aStroke } from './testData'

describe('strokePaths', () => {
  it('draws a line of one width as one path through its points', () => {
    expect(strokePaths(aStroke())).toEqual([{ d: 'M10 40L15 45Q20 50 25 45L30 40', width: 2 }])
  })

  it('cuts the line where the pen presses harder, each part starting where the last one ended', () => {
    const paths = strokePaths(aStroke({ x: [0, 10, 20, 30], y: [0, 0, 0, 0], widths: [2, 2, 4, 4] }))

    expect(paths).toEqual([
      { d: 'M0 0L5 0Q10 0 15 0', width: 2 },
      { d: 'M15 0Q20 0 25 0L30 0', width: 4 },
    ])
  })

  it('keeps one path while the width only trembles', () => {
    expect(strokePaths(aStroke({ widths: [2, 2.1, 2.05] }))).toHaveLength(1)
  })

  it('draws a dot, and nothing for a stroke with no points', () => {
    expect(strokePaths(aStroke({ x: [5], y: [6], widths: [3] }))).toEqual([{ d: 'M5 6h0.01', width: 3 }])
    expect(strokePaths(aStroke({ x: [], y: [], widths: [] }))).toEqual([])
  })
})

describe('drawingBounds', () => {
  it('covers what is written, its width and a little room', () => {
    expect(drawingBounds(aDrawing())).toEqual({ x: 1, y: 31, width: 38, height: 28 })
  })

  it('is the whole canvas when nothing is written', () => {
    expect(drawingBounds(aDrawing({ strokes: [] }))).toEqual({ x: 0, y: 0, width: 360, height: 600 })
  })
})
