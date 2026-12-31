import {
  EpisodeSeriesPresenter,
  loadBookNames,
  type JsEpisodeSeriesRoute,
  type JsEpisodeSeriesState,
} from 'bibleplanner-shared'

import { useBookNames } from '@/bridge/useBookNames'
import { useAction, usePresenter, useWatch } from '@/bridge/usePresenter'
import { useRootSnackbar } from '@/components/RootSnackbar'
import { useMessages } from '@/i18n/I18nProvider'
import type { RenderSeriesCover } from './EpisodeArt'
import { EpisodeSeriesContent } from './EpisodeSeriesContent'
import { EpisodeSeriesCover } from './EpisodeSeriesCover'

const renderCover: RenderSeriesCover = (bookId) => <EpisodeSeriesCover bookId={bookId} />

interface Props {
  route: JsEpisodeSeriesRoute
  /** Whether the main screen draws it beside the Episodes list, rather than as a screen of its own over a book. */
  isPanel: boolean
}

/** A book's series over the shared EpisodeSeriesViewModel, through its presenter; the route is its back stack entry's. */
export function EpisodeSeriesScreen({ route, isPanel }: Props) {
  const { episodes: strings } = useMessages()
  const presenter = usePresenter(() => new EpisodeSeriesPresenter(route))
  const state = useWatch(presenter, (p, onChange: (state: JsEpisodeSeriesState) => void) => p.observeState(onChange))
  const showMessage = useRootSnackbar()
  useAction(
    presenter,
    (p, onFailure) => p.observePlaybackFailure(onFailure),
    () => {
      showMessage(strings.playbackFailed)
    },
  )
  const bookNames = useBookNames(loadBookNames)
  // Why: until the presenter exists there is nothing to send events to; it comes within a frame.
  if (!presenter) return null
  return (
    <EpisodeSeriesContent
      state={state}
      bookName={bookNames.get(route.bookId) ?? ''}
      isPanel={isPanel}
      events={presenter}
      renderCover={renderCover}
    />
  )
}
