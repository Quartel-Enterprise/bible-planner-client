import { EpisodeLinkPresenter, type JsEpisodeLinkState } from 'bibleplanner-shared'
import { useEffect } from 'react'

import { usePresenter, useWatch } from '@/bridge/usePresenter'
import { EpisodeLinkContent, type EpisodeLinkView } from './EpisodeLinkContent'
import type { EpisodeLink } from './link'

interface Props {
  /** The link the address held, null for an /e/ address that can't be one. */
  link: EpisodeLink | null
  /** The link is done: its player opened on the shared back stack. */
  onOpened: () => void
  /** The person left the link for the Episodes tab. */
  onSeeEpisodes: () => void
  /** The link turned out to name no episode that can open. */
  onUnavailable: () => void
}

/**
 * An episode's share link over the shared EpisodeLinkViewModel, through its presenter: it opens the episode's player
 * on the back stack, at the link's point and in its audio, or holds the locked or unavailable state drawn here.
 */
export function EpisodeLinkScreen({ link, onOpened, onSeeEpisodes, onUnavailable }: Props) {
  if (link === null) {
    return (
      <EpisodeLinkContent
        view={{ status: 'unavailable' }}
        onProClick={noop}
        onIntroClick={noop}
        onSeeEpisodes={onSeeEpisodes}
        onRetry={noop}
      />
    )
  }
  return (
    <SharedEpisodeLink link={link} onOpened={onOpened} onSeeEpisodes={onSeeEpisodes} onUnavailable={onUnavailable} />
  )
}

function SharedEpisodeLink({ link, onOpened, onSeeEpisodes, onUnavailable }: Props & { link: EpisodeLink }) {
  const presenter = usePresenter(
    () => new EpisodeLinkPresenter(link.book, link.number, link.startSeconds, link.language),
  )
  const state = useWatch(presenter, (p, onChange: (state: JsEpisodeLinkState) => void) => p.observeState(onChange))
  const status = state?.status
  useEffect(() => {
    if (status === 'opened') onOpened()
    if (status === 'unavailable') onUnavailable()
  }, [status, onOpened, onUnavailable])
  return (
    <EpisodeLinkContent
      view={toView(state)}
      onProClick={() => presenter?.handleProClick()}
      onIntroClick={() => presenter?.handleIntroClick()}
      onSeeEpisodes={onSeeEpisodes}
      onRetry={() => presenter?.handleRetryClick()}
    />
  )
}

function toView(state: JsEpisodeLinkState | null): EpisodeLinkView {
  if (state?.status === 'unavailable') return { status: 'unavailable' }
  if (state?.status === 'failed') return { status: 'failed', isAppCheckRejected: false, cause: state.failureCause }
  if (state?.status === 'app_check_failed') return { status: 'failed', isAppCheckRejected: true }
  if (state?.status === 'locked' && state.episodeNumber != null) {
    return {
      status: 'locked',
      bookName: state.bookName ?? '',
      episodeNumber: state.episodeNumber,
      title: state.title ?? '',
      introEpisodeNumber: state.introEpisodeNumber ?? null,
    }
  }
  return { status: 'loading' }
}

function noop() {
  // An unreadable link has no episode to unlock, introduction to play or series to load again.
}
