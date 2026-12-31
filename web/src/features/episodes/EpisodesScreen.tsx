import { EpisodesPresenter, loadBookTitles, type JsEpisodesState } from 'bibleplanner-shared'
import { use, useEffect, useRef } from 'react'

import { useBookTitles } from '@/bridge/useBookTitles'
import { useAction, usePresenter, useWatch } from '@/bridge/usePresenter'
import { useRootSnackbar } from '@/components/RootSnackbar'
import { useVoiceSearchActions } from '@/components/search/useVoiceSearchActions'
import { useMessages } from '@/i18n/I18nProvider'
import { scrollBehavior } from '@/lib/utils'
import type { RenderSeriesCover } from './EpisodeArt'
import { EpisodesContent } from './EpisodesContent'
import { EpisodeSeriesCover } from './EpisodeSeriesCover'
import { EpisodesScreenSkeleton } from './EpisodesStatus'
import { OpenSeriesContext } from './openSeries'

const renderCover: RenderSeriesCover = (bookId) => <EpisodeSeriesCover bookId={bookId} isOneOfMany />

/** A new search shows its results from the top; the first query seen (coming back to the tab) keeps the scroll. */
function useScrollToTopOnSearch(query: string | null) {
  const seenQuery = useRef(query)
  useEffect(() => {
    if (query === null) return
    const previous = seenQuery.current
    seenQuery.current = query
    if (previous !== null && previous !== query) window.scrollTo({ top: 0, behavior: scrollBehavior() })
  }, [query])
}

/** The Episodes tab over the shared EpisodesViewModel, through its presenter. */
export function EpisodesScreen() {
  const { episodes: strings } = useMessages()
  const presenter = usePresenter(() => new EpisodesPresenter())
  const state = useWatch(presenter, (p, onChange: (state: JsEpisodesState) => void) => p.observeState(onChange))
  const showMessage = useRootSnackbar()
  useAction(
    presenter,
    (p, onFailure) => p.observePlaybackFailure(onFailure),
    () => {
      showMessage(strings.playbackFailed)
    },
  )
  useVoiceSearchActions(presenter)
  useScrollToTopOnSearch(state?.status === 'loaded' ? state.searchQuery : null)
  const titles = useBookTitles(loadBookTitles)
  const openSeries = use(OpenSeriesContext)
  // Why: until the presenter exists there is nothing to send events to, and no state to draw anyway.
  if (!presenter) return <EpisodesScreenSkeleton />
  return (
    <EpisodesContent
      state={state}
      titles={titles}
      events={presenter}
      openSeries={openSeries}
      renderCover={renderCover}
    />
  )
}
