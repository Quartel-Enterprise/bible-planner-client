import { Trash2 } from 'lucide-react'
import { useId, useState } from 'react'

import { RouteAlertDialog } from '@/components/RouteAlertDialog'
import { Button } from '@/components/ui/button'
import { Dialog, DialogContent, DialogDescription, DialogFooter, DialogHeader, DialogTitle } from '@/components/ui/dialog'
import { Textarea } from '@/components/ui/textarea'
import { useMessages } from '@/i18n/I18nProvider'
import { bookName } from '@/lib/format'
import { useEchoedText } from '@/lib/useEchoedText'
import { useOnce } from '@/lib/useOnce'
import { useIsTopScreen } from '@/navigation/screenVisibility'
import { HandwritingSection } from './HandwritingSection'
import type { BookNames, VerseNoteEvents, VerseNoteState } from './model'

/*
 * Why: the verse note editor, a dialog route over the reader or the annotations, like the other UIs' sheet: the passage
 * and its text, the editor, and the buttons to save or delete the note. It stays open until its ViewModel pops it from
 * the shared back stack, after the note is saved or deleted or on dismiss, so its buttons, Escape and a click outside
 * only send events, the first of those once: a second one before the stack pops would pop the screen below too. The
 * field keeps what the user types and skips the state's echoes of it, so a note that loads late never overwrites it.
 */
export function VerseNoteContent({
  state,
  bookNames,
  events,
}: {
  state: VerseNoteState
  bookNames: BookNames
  events: VerseNoteEvents
}) {
  const strings = useMessages().verseNote
  const isTop = useIsTopScreen()
  const fieldId = useId()
  const answer = useOnce()
  // Why: the answer is spent once Save is sent, so a removal asked meanwhile could never be confirmed.
  const [isSaveSent, setIsSaveSent] = useState(false)
  const [text, setText] = useEchoedText(state, (note) => note.text, (next) => {
    events.handleTextChange(next)
  })
  const reference = `${bookName(state.bookId, bookNames)} ${String(state.chapterNumber)}:${state.verseNumbers}`
  const quoted = state.isPhraseQuote ? strings.phraseReference(reference) : reference
  const hasHandwriting = state.drawingStatus !== 'none'
  const dismiss = () => {
    answer(() => {
      events.handleDismiss()
    })
  }
  return (
    <Dialog
      open={isTop}
      onOpenChange={(open) => {
        if (!open) dismiss()
      }}
    >
      <DialogContent className="max-h-[90svh] overflow-y-auto">
        <DialogHeader>
          <DialogTitle>{state.isExisting ? strings.editTitle : strings.title}</DialogTitle>
          <DialogDescription className="font-medium text-foreground">{quoted}</DialogDescription>
        </DialogHeader>
        {state.quote !== '' && (
          <blockquote className="line-clamp-3 border-l-2 pl-3 font-serif text-sm text-muted-foreground italic">
            {state.quote}
          </blockquote>
        )}
        <HandwritingSection state={state} isDisabled={isSaveSent} events={events} />
        <form
          id={fieldId}
          className="flex flex-col gap-2"
          onSubmit={(event) => {
            event.preventDefault()
            if (!state.isSaveEnabled) return
            answer(() => {
              setIsSaveSent(true)
              events.handleSaveClick()
            })
          }}
        >
          {/* Why: the field stands alone in a note only typed, whose title already names it. */}
          {hasHandwriting && (
            <span aria-hidden className="text-sm font-medium">
              {strings.text}
            </span>
          )}
          <Textarea
            aria-label={state.isExisting ? strings.editTitle : strings.title}
            placeholder={strings.placeholder}
            value={text}
            autoFocus
            className={hasHandwriting ? 'min-h-24' : 'min-h-40'}
            onChange={(event) => {
              setText(event.target.value)
            }}
          />
        </form>
        <DialogFooter className="sm:justify-between">
          {state.isExisting ? (
            <Button
              variant="ghost"
              className="text-destructive hover:text-destructive"
              disabled={isSaveSent}
              onClick={() => {
                events.handleDeleteClick()
              }}
            >
              <Trash2 aria-hidden />
              {strings.delete}
            </Button>
          ) : (
            <span aria-hidden />
          )}
          <div className="flex flex-col-reverse gap-2 sm:flex-row">
            <Button variant="outline" onClick={dismiss}>
              {strings.cancel}
            </Button>
            <Button type="submit" form={fieldId} disabled={!state.isSaveEnabled}>
              {strings.save}
            </Button>
          </div>
        </DialogFooter>
      </DialogContent>
      {state.isDeleteConfirmationVisible && (
        <RouteAlertDialog
          isDestructive
          title={strings.deleteTitle(reference)}
          description={hasHandwriting ? strings.deleteBodyWithHandwriting : strings.deleteBody}
          cancelLabel={strings.cancel}
          confirmLabel={strings.deleteConfirm}
          onCancel={() => {
            events.handleDeleteCancel()
          }}
          onConfirm={() => {
            answer(() => {
              events.handleDeleteConfirm()
            })
          }}
        />
      )}
    </Dialog>
  )
}
