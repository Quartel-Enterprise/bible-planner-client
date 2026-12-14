import { EpisodeMiniPlayerPresenter, type JsEpisodeMiniPlayer } from 'bibleplanner-shared'

import { usePresenter, useWatch } from '@/bridge/usePresenter'
import { EpisodeMiniPlayer } from './EpisodeMiniPlayer'
import type { EpisodeMiniPlayerEventKey } from './model'

/*
 * Why: an episode goes on once its player closes, so the app keeps its mini player over every screen while it plays,
 * as RootListeningMiniPlayer does for a chapter, over the shared EpisodeMiniPlayerViewModel. Their ViewModels let at
 * most one show, and both draw in RootMiniPlayerSlot. The ViewModel's player is null while the episode player shows.
 */
export function RootEpisodeMiniPlayer() {
  const presenter = usePresenter(() => new EpisodeMiniPlayerPresenter())
  const player = useWatch(presenter, (p, onChange: (player: JsEpisodeMiniPlayer | null | undefined) => void) =>
    p.observePlayer(onChange),
  )
  if (!presenter || !player) return null
  return (
    <EpisodeMiniPlayer
      player={player}
      onEvent={(key: EpisodeMiniPlayerEventKey) => {
        presenter.handleEvent(key)
      }}
    />
  )
}
