import { EpisodePlayerPresenter, type JsEpisodePlayerRoute, type JsEpisodePlayerState } from 'bibleplanner-shared'

import { usePresenter, useWatch } from '@/bridge/usePresenter'
import { EpisodePlayerContent } from './EpisodePlayerContent'

/** The episode player over the shared EpisodePlayerViewModel, through its presenter; the route is its back stack entry's. */
export function EpisodePlayerScreen({ route }: { route: JsEpisodePlayerRoute }) {
  const presenter = usePresenter(() => new EpisodePlayerPresenter(route))
  const state = useWatch(presenter, (p, onChange: (state: JsEpisodePlayerState) => void) => p.observeState(onChange))
  // Why: until the presenter exists there is nothing to send events to; it comes within a frame.
  if (!presenter) return null
  return <EpisodePlayerContent state={state} events={presenter} />
}
