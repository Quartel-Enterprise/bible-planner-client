import { Eraser } from 'lucide-react'

import { RouteAlertDialog } from '@/components/RouteAlertDialog'
import { Button } from '@/components/ui/button'
import { NoteDrawingImage } from '@/components/note-drawing/NoteDrawingImage'
import { useMessages } from '@/i18n/I18nProvider'
import type { VerseNoteEvents, VerseNoteState } from './model'

/*
 * Why: a browser shows what another device wrote by hand and can clear it, but nothing here draws. A drawing that is
 * still on its way, or that a newer app wrote, says so and can't be cleared: nobody should erase what they can't see.
 */
/** What the note has written by hand, over its text field. */
export function HandwritingSection({
  state,
  isDisabled,
  events,
}: {
  state: VerseNoteState
  isDisabled: boolean
  events: VerseNoteEvents
}) {
  const strings = useMessages().noteDrawing
  if (state.drawingStatus === 'none') return null
  if (!state.drawing) {
    return (
      <p
        role="status"
        // Why: most drawings arrive at once, so what to do about one that doesn't is said only after a moment.
        className="flex min-h-27 animate-in items-center justify-center rounded-lg bg-muted px-6 py-4 text-center text-sm text-balance text-muted-foreground delay-500 fill-mode-both fade-in"
      >
        {state.drawingStatus === 'unsupported' ? strings.unsupported : strings.notDownloaded}
      </p>
    )
  }
  return (
    <div className="flex flex-col gap-2">
      <div className="rounded-lg bg-muted p-3">
        <NoteDrawingImage drawing={state.drawing} className="max-h-72 w-full" />
      </div>
      <div className="flex flex-col gap-1 sm:flex-row sm:gap-3">
        <p className="flex-1 text-[13px] leading-[18px] text-muted-foreground">{strings.readOnlyHint}</p>
        <Button
          variant="ghost"
          size="sm"
          className="-ml-2.5 self-start text-destructive hover:text-destructive sm:-mr-2 sm:ml-0"
          disabled={isDisabled}
          onClick={() => {
            events.handleClearDrawingClick()
          }}
        >
          <Eraser aria-hidden />
          {strings.clear}
        </Button>
      </div>
      {state.isClearDrawingConfirmationVisible && (
        <RouteAlertDialog
          isDestructive
          title={strings.clearTitle}
          description={strings.clearBody}
          cancelLabel={strings.cancel}
          confirmLabel={strings.clearConfirm}
          onCancel={() => {
            events.handleClearDrawingCancel()
          }}
          onConfirm={() => {
            events.handleClearDrawingConfirm()
          }}
        />
      )}
    </div>
  )
}
