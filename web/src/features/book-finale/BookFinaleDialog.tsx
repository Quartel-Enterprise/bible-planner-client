import {
  BookFinalePresenter,
  loadBookNames,
  type JsBookFinaleRoute,
  type JsBookFinaleState,
} from 'bibleplanner-shared'

import { useBookNames } from '@/bridge/useBookNames'
import { usePresenter, useWatch } from '@/bridge/usePresenter'
import { useCoverFiles } from '@/components/cover/useCoverFiles'
import { BookFinaleContent } from './BookFinaleContent'

/** The sheet of a book just finished, over the shared BookFinaleViewModel, through its presenter. */
export function BookFinaleDialog({ route }: { route: JsBookFinaleRoute }) {
  const presenter = usePresenter(() => new BookFinalePresenter(route))
  const state = useWatch(presenter, (p, onChange: (state: JsBookFinaleState | null | undefined) => void) =>
    p.observeState(onChange),
  )
  const coverFiles = useCoverFiles(route.bookId, 'BOOK_HEADER')
  const bookName = useBookNames(loadBookNames).get(route.bookId) ?? ''
  // Why: until the presenter exists there is nothing to send events to; it comes within a frame.
  if (!presenter) return null
  return <BookFinaleContent state={state ?? null} bookName={bookName} coverFiles={coverFiles} events={presenter} />
}
