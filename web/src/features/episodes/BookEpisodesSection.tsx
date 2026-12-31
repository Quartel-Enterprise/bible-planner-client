import { BookEpisodesSectionPresenter, type JsBookDetailsRoute, type JsBookEpisodesSectionState } from 'bibleplanner-shared'

import { useAction, usePresenter, useWatch } from '@/bridge/usePresenter'
import { useRootSnackbar } from '@/components/RootSnackbar'
import { useMessages } from '@/i18n/I18nProvider'
import { BookEpisodesCard, BookEpisodesCardSkeleton } from './BookEpisodesCard'
import type { RenderSeriesCover } from './EpisodeArt'
import { EpisodeSeriesCover } from './EpisodeSeriesCover'

const renderCover: RenderSeriesCover = (bookId) => <EpisodeSeriesCover bookId={bookId} />

/** The series card of a book's page over the shared BookEpisodesSectionViewModel, through its presenter. */
export function BookEpisodesSection({ route }: { route: JsBookDetailsRoute }) {
  const { episodes: strings } = useMessages()
  const presenter = usePresenter(() => new BookEpisodesSectionPresenter(route))
  const state = useWatch(presenter, (p, onChange: (state: JsBookEpisodesSectionState) => void) =>
    p.observeState(onChange),
  )
  const showMessage = useRootSnackbar()
  useAction(
    presenter,
    (p, onFailure) => p.observePlaybackFailure(onFailure),
    () => {
      showMessage(strings.playbackFailed)
    },
  )
  if (!presenter) return <BookEpisodesCardSkeleton />
  return <BookEpisodesCard state={state} events={presenter} renderCover={renderCover} />
}
