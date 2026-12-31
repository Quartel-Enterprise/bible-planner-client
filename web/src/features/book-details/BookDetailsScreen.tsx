import {
  BookDetailsPresenter,
  loadBookNames,
  loadBookSynopsis,
  loadBookTitles,
  type JsBookDetailsRoute,
  type JsBookDetailsState,
} from 'bibleplanner-shared'
import { useCallback, type ReactNode } from 'react'

import { useBookNames } from '@/bridge/useBookNames'
import { useBookTitles } from '@/bridge/useBookTitles'
import { useLoaded, type Loader } from '@/bridge/useLoaded'
import { usePresenter, useWatch } from '@/bridge/usePresenter'
import { useCoverFiles } from '@/components/cover/useCoverFiles'
import { useScreenLabel } from '@/navigation/screenPath'
import { BookDetailsContent } from './BookDetailsContent'

interface Props {
  route: JsBookDetailsRoute
  /** Whether the main screen draws it inside its own frame. */
  isPanel: boolean
  /** The card of the book's series of episodes, which the app draws: it belongs to the episodes. */
  episodes: ReactNode
}

/** A book over the shared BookDetailsViewModel, through its presenter; the route is its back stack entry's. */
export function BookDetailsScreen({ route, isPanel, episodes }: Props) {
  const presenter = usePresenter(() => new BookDetailsPresenter(route))
  const state = useWatch(presenter, (p, onChange: (state: JsBookDetailsState | null | undefined) => void) =>
    p.observeState(onChange),
  )
  const coverFiles = useCoverFiles(route.bookId, 'BOOK_HEADER')
  const loadSynopsis = useCallback<Loader<string>>(
    (locale, onLoaded) => loadBookSynopsis(route.bookId, locale, onLoaded),
    [route.bookId],
  )
  const synopsis = useLoaded(loadSynopsis)
  const bookNames = useBookNames(loadBookNames)
  const titles = useBookTitles(loadBookTitles)
  const bookName = bookNames.get(route.bookId) ?? ''
  // Why: the reader opened from the book names it as where it came from.
  useScreenLabel(bookName === '' ? null : bookName)
  // Why: until the presenter exists there is nothing to send events to; it comes within a frame.
  if (!presenter) return null
  return (
    <BookDetailsContent
      state={state ?? null}
      bookName={bookName}
      groupTitle={state ? (titles?.groups.get(state.groupKey) ?? '') : ''}
      synopsis={synopsis}
      coverFiles={coverFiles}
      events={presenter}
      isPanel={isPanel}
      episodes={episodes}
    />
  )
}
