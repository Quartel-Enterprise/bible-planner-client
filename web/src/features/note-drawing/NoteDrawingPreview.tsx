import { LineSquiggle } from 'lucide-react'
import { use } from 'react'

import { useMessages } from '@/i18n/I18nProvider'
import { cn } from '@/lib/utils'
import type { NoteDrawingState } from './model'
import { NoteDrawingImage } from './NoteDrawingImage'
import { RenderNoteDrawingContext } from './renderNoteDrawing'

/**
 * What is written by hand in a note where there is no room to say more: the drawing, or that there is one while it is
 * on its way or when a newer app wrote it.
 */
export function NoteDrawingPreview({
  state,
  fit,
  className,
}: {
  state: NoteDrawingState | null
  fit?: 'canvas' | 'content'
  className?: string
}) {
  const strings = useMessages().noteDrawing
  if (state?.drawingStatus === 'none') return null
  if (state?.drawing) return <NoteDrawingImage drawing={state.drawing} fit={fit} className={className} />
  return (
    <span className={cn('flex items-center gap-1.5 text-xs text-muted-foreground', className)}>
      <LineSquiggle aria-hidden className="size-3.5 shrink-0" />
      {strings.handwritten}
    </span>
  )
}

/** A note's drawing by its id, brought by the screen; nothing where no screen does. */
export function NoteDrawingById({ noteId }: { noteId: string }) {
  return use(RenderNoteDrawingContext)(noteId)
}
