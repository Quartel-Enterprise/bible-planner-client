import { memo, useMemo } from 'react'

import { swatchColor } from '@/features/annotations/format'
import { useMessages } from '@/i18n/I18nProvider'
import { cn } from '@/lib/utils'
import type { NoteDrawing } from './model'
import { drawingBounds, strokePaths } from './strokePaths'

const MARKER_OPACITY = 0.4

interface Props {
  drawing: NoteDrawing
  /** "canvas" keeps the canvas's width, so writing has the size its writer gave it; "content" fills the box with it. */
  fit?: 'canvas' | 'content'
  className?: string
}

/*
 * Why: an SVG rather than a canvas, so it scales with its box and follows the theme by itself: ink without a color of
 * its own is currentColor. The empty paper above and below what is written is left out, since the canvas of a note
 * grows with the sheet it was written on. The marker goes under the pen whatever was drawn first, as on paper, and each
 * of its strokes is see-through as a whole, or its own overlaps would show.
 */
/** What was written by hand in a note, read-only. */
export const NoteDrawingImage = memo(function NoteDrawingImage({ drawing, fit = 'canvas', className }: Props) {
  const strings = useMessages().noteDrawing
  const { viewBox, strokes } = useMemo(() => {
    const bounds = drawingBounds(drawing)
    const { x, width } =
      fit === 'content'
        ? bounds
        : { x: Math.min(0, bounds.x), width: Math.max(drawing.width, bounds.x + bounds.width) - Math.min(0, bounds.x) }
    return {
      viewBox: [x, bounds.y, width, bounds.height].map((value) => value.toFixed(1)).join(' '),
      strokes: drawing.strokes
        .map((stroke) => ({
          isMarker: stroke.isMarker,
          color: stroke.color ? swatchColor(stroke.color) : 'currentColor',
          paths: strokePaths(stroke),
        }))
        .sort((a, b) => Number(b.isMarker) - Number(a.isMarker)),
    }
  }, [drawing, fit])
  return (
    <svg
      role="img"
      aria-label={strings.handwritten}
      viewBox={viewBox}
      preserveAspectRatio="xMinYMin meet"
      className={cn('block text-foreground', className)}
    >
      {strokes.map(({ isMarker, color, paths }, index) => (
        <g
          key={index}
          data-tool={isMarker ? 'marker' : 'pen'}
          fill="none"
          stroke={color}
          strokeLinecap="round"
          strokeLinejoin="round"
          opacity={isMarker ? MARKER_OPACITY : undefined}
        >
          {paths.map(({ d, width }, pathIndex) => (
            <path key={pathIndex} d={d} strokeWidth={width} />
          ))}
        </g>
      ))}
    </svg>
  )
})
