import { NoteMarginPresenter, type JsMarginNote } from 'bibleplanner-shared'

import { usePresenter, useWatch } from '@/bridge/usePresenter'
import type { ReadChapter } from './model'
import { NoteMargin } from './NoteMargin'

function ObservedNoteMargin({ chapter }: { chapter: ReadChapter }) {
  const presenter = usePresenter(
    () => new NoteMarginPresenter(chapter.bibleVersionId, chapter.bookId, chapter.chapterNumber),
  )
  const notes = useWatch(presenter, (p, onChange: (notes: JsMarginNote[]) => void) => p.observeNotes(onChange))
  if (!presenter || !notes) return null
  return (
    <NoteMargin
      chapter={chapter}
      notes={notes}
      onNoteClick={(noteId) => {
        presenter.handleNoteClick(noteId)
      }}
    />
  )
}

/** One chapter's margin over the shared NoteMarginViewModel, which downloads the drawings it shows. */
export function LoadedNoteMargin({ chapter }: { chapter: ReadChapter }) {
  // Why: the ViewModel is one chapter's, in one version, for its whole life.
  return <ObservedNoteMargin key={chapter.bibleVersionId} chapter={chapter} />
}
