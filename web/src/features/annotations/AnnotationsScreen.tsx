import { AnnotationsPresenter, loadBookNames, type JsAnnotationsState } from 'bibleplanner-shared'

import { Snackbar } from '@/components/Snackbar'
import { useBookNames } from '@/bridge/useBookNames'
import { useAction, usePresenter, useWatch } from '@/bridge/usePresenter'
import { LoadedNoteDrawing } from '@/components/note-drawing/LoadedNoteDrawing'
import { RenderNoteDrawingContext } from '@/components/note-drawing/renderNoteDrawing'
import { useMessages } from '@/i18n/I18nProvider'
import { useSnackbarMessage } from '@/lib/useSnackbarMessage'
import { AnnotationsContent } from './AnnotationsContent'

const renderNoteDrawing = (noteId: string) => <LoadedNoteDrawing noteId={noteId} />

/** The annotations route over the shared AnnotationsViewModel, through its presenter. */
export function AnnotationsScreen() {
  const strings = useMessages().annotations
  const presenter = usePresenter(() => new AnnotationsPresenter())
  const state = useWatch(presenter, (p, onChange: (state: JsAnnotationsState) => void) => p.observeState(onChange))
  const bookNames = useBookNames(loadBookNames)
  const [message, showMessage, dismissMessage] = useSnackbarMessage()
  useAction(
    presenter,
    (p, onRemoved) => p.observeAnnotationRemoved(onRemoved),
    () => {
      showMessage(strings.removed)
    },
  )
  return (
    <RenderNoteDrawingContext value={renderNoteDrawing}>
      <AnnotationsContent state={presenter && state ? state : null} bookNames={bookNames} events={presenter} />
      <Snackbar message={message} dismissLabel={strings.ok} onDismiss={dismissMessage} />
    </RenderNoteDrawingContext>
  )
}
