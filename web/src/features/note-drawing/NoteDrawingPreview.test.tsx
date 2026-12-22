import { render, screen } from '@testing-library/react'
import { describe, expect, it } from 'vitest'

import { NoteDrawingImage } from './NoteDrawingImage'
import { NoteDrawingPreview } from './NoteDrawingPreview'
import { aDrawing, aStroke } from './testData'

const teal = { key: 'teal', preset: 'teal', hue: null, saturation: null, lightness: null }

describe('NoteDrawingImage', () => {
  it('keeps the width it was written at and leaves out the empty paper above and below', () => {
    render(<NoteDrawingImage drawing={aDrawing()} />)

    expect(screen.getByRole('img', { name: 'Handwritten' }).getAttribute('viewBox')).toBe('0.0 31.0 360.0 28.0')
  })

  it('fits what is written alone when the box is small', () => {
    render(<NoteDrawingImage drawing={aDrawing()} fit="content" />)

    expect(screen.getByRole('img').getAttribute('viewBox')).toBe('1.0 31.0 38.0 28.0')
  })

  it('shows strokes that went past the canvas', () => {
    render(<NoteDrawingImage drawing={aDrawing({ strokes: [aStroke({ x: [-20, 380], y: [0, 0], widths: [4, 4] })] })} />)

    expect(screen.getByRole('img').getAttribute('viewBox')).toBe('-30.0 -10.0 420.0 20.0')
  })

  it('draws ink in the text color, over a see-through marker in its own', () => {
    const drawing = aDrawing({ strokes: [aStroke(), aStroke({ isMarker: true, color: teal })] })
    const { container } = render(<NoteDrawingImage drawing={drawing} />)

    const [marker, pen] = Array.from(container.querySelectorAll('g'))
    expect(marker?.dataset.tool).toBe('marker')
    expect(marker?.getAttribute('stroke')).toBe('#26C6DA')
    expect(Number(marker?.getAttribute('opacity'))).toBeLessThan(1)
    expect(pen?.getAttribute('stroke')).toBe('currentColor')
    expect(pen?.hasAttribute('opacity')).toBe(false)
  })
})

describe('NoteDrawingPreview', () => {
  it('shows the drawing once it is here', () => {
    render(<NoteDrawingPreview state={{ drawing: aDrawing(), drawingStatus: 'ready' }} />)

    expect(screen.getByRole('img', { name: 'Handwritten' })).toBeTruthy()
  })

  it.each(['not_downloaded', 'unsupported'])('says there is handwriting while it is %s', (drawingStatus) => {
    render(<NoteDrawingPreview state={{ drawing: null, drawingStatus }} />)

    expect(screen.queryByRole('img')).toBeNull()
    expect(screen.getByText('Handwritten')).toBeTruthy()
  })

  it('shows nothing for a note only typed', () => {
    render(<NoteDrawingPreview state={{ drawing: null, drawingStatus: 'none' }} />)

    expect(screen.queryByText('Handwritten')).toBeNull()
  })
})
