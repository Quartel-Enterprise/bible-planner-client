import {
  BookDetailsPresenter,
  loadBookNames,
  loadBookTitles,
  type JsBookDetailsRoute,
  type JsBookDetailsState,
} from 'bibleplanner-shared'

import { useBookNames } from '@/bridge/useBookNames'
import { useBookTitles } from '@/bridge/useBookTitles'
import { usePresenter, useWatch } from '@/bridge/usePresenter'
import { useLocale } from '@/i18n/I18nProvider'
import { BookEpisodesSection } from '@/features/episodes/BookEpisodesSection'
import { useScreenLabel } from '@/navigation/screenPath'
import { BookDetailsContent } from './BookDetailsContent'

/** A book over the shared BookDetailsViewModel, through its presenter; the route is its back stack entry's. */
export function BookDetailsScreen({ route }: { route: JsBookDetailsRoute }) {
  const presenter = usePresenter(() => new BookDetailsPresenter(route))
  const state = useWatch(presenter, (p, onChange: (state: JsBookDetailsState | null | undefined) => void) =>
    p.observeState(onChange),
  )
  // Why: the synopsis is a text in the app language, so a new language reads it again.
  const synopsis = useWatch(
    presenter,
    (p, onLoaded: (synopsis: string) => void) => p.loadSynopsis(onLoaded),
    useLocale(),
  )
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
      events={presenter}
      episodes={<BookEpisodesSection route={route} />}
    />
  )
}
