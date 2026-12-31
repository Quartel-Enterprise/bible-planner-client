import { BooksPresenter, loadBookTitles, type JsBooksState } from 'bibleplanner-shared'
import { use } from 'react'

import { useBookTitles } from '@/bridge/useBookTitles'
import { LoadedCover } from '@/components/cover/LoadedCover'
import { segmentOf } from '@/components/cover/segment'
import { useVoiceSearchActions } from '@/components/search/useVoiceSearchActions'
import { useAction, usePresenter, useWatch } from '@/bridge/usePresenter'
import { scrollBehavior } from '@/lib/utils'
import type { RenderBookCover } from './BookItem'
import { BooksContent, BooksSkeleton } from './BooksContent'
import { OpenBookContext } from './openBook'

/** Shows the books from the top after a search, filter, sort, testament or layout change, as the ViewModel asks. */
function scrollBooksToTop() {
  window.scrollTo({ top: 0, behavior: scrollBehavior() })
}

/** The Books tab over the shared BooksViewModel, through its presenter. */
export function BooksScreen() {
  const presenter = usePresenter(() => new BooksPresenter())
  const state = useWatch(presenter, (p, onChange: (state: JsBooksState | null | undefined) => void) =>
    p.observeState(onChange),
  )
  useAction(presenter, (p, onAction) => p.observeScrollToTop(onAction), scrollBooksToTop)
  useVoiceSearchActions(presenter)
  const titles = useBookTitles(loadBookTitles)
  const openBook = use(OpenBookContext)
  // Why: until the presenter exists there is nothing to send events to, and no state to draw anyway.
  if (!presenter) return <BooksSkeleton />
  const areAnimationsEnabled = state?.areCoverAnimationsEnabled === true
  const renderCover: RenderBookCover = (bookId, cover, { canMove, fallback }) => (
    <LoadedCover
      bookId={bookId}
      kind="BOOK"
      share={cover.readShare}
      segment={segmentOf(cover, false)}
      canMove={canMove && areAnimationsEnabled}
      isOneOfMany
      fallback={fallback}
      className="size-full"
    />
  )
  return <BooksContent state={state} titles={titles} events={presenter} openBook={openBook} renderCover={renderCover} />
}
