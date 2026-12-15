import { LoaderCircle } from 'lucide-react'
import type { ReactNode } from 'react'

import { Button } from '@/components/ui/button'
import { useMessages } from '@/i18n/I18nProvider'
import { cn } from '@/lib/utils'
import type { EpisodePlayer, EpisodePlayerEvents } from './model'
import { nextKicker } from './playerFormat'

function StageButton({ isPrimary, onClick, children }: { isPrimary: boolean; onClick: () => void; children: ReactNode }) {
  return (
    <Button
      variant={isPrimary ? 'default' : 'outline'}
      className={cn(
        'rounded-full',
        !isPrimary && 'border-white/40 bg-transparent text-white hover:bg-white/10 hover:text-white dark:bg-transparent',
      )}
      onClick={onClick}
    >
      {children}
    </Button>
  )
}

interface StatusProps {
  player: EpisodePlayer
  events: EpisodePlayerEvents
  /** Runs before a button that may open another screen (the paywall of a locked next episode). */
  onBeforeLeave?: () => void
}

/*
 * Why: a free next episode plays on after a countdown the person can cancel; a locked one offers Pro and listening
 * again instead, and the last episode of the series only offers listening again.
 */
function EndedCard({ player, events, onBeforeLeave }: StatusProps) {
  const { episodePlayer: strings } = useMessages()
  const next = player.nextEpisode
  const replay = () => {
    events.handleReplayClick()
  }
  const playNext = () => {
    // Why: only a locked next episode leaves the player (for its paywall); a free one plays on in the full screen.
    if (next?.isLocked) onBeforeLeave?.()
    events.handleNextEpisodeClick()
  }
  if (!next) {
    return (
      <>
        <h2 className="font-serif text-xl font-semibold text-white">{strings.finished}</h2>
        <StageButton isPrimary onClick={replay}>
          {strings.listenAgain}
        </StageButton>
      </>
    )
  }
  const hasCountdown = player.countdownSeconds != null
  return (
    <>
      <p aria-live="polite" className="text-xs font-semibold tracking-wide text-episode-stage-accent uppercase tabular-nums">
        {nextKicker(next, player.countdownSeconds, strings)}
      </p>
      <h2 className="font-serif text-xl font-semibold text-white">{strings.nextTitle(next.title)}</h2>
      <div className="flex flex-wrap justify-center gap-2.5">
        <StageButton isPrimary onClick={playNext}>
          {next.isLocked ? strings.seePro : strings.listenNow}
        </StageButton>
        {!next.isLocked && hasCountdown ? (
          <StageButton
            isPrimary={false}
            onClick={() => {
              events.handleCountdownCancelClick()
            }}
          >
            {strings.cancel}
          </StageButton>
        ) : (
          <StageButton isPrimary={false} onClick={replay}>
            {strings.listenAgain}
          </StageButton>
        )}
      </div>
    </>
  )
}

function StatusContent({ player, events, onBeforeLeave }: StatusProps) {
  const { episodePlayer: strings } = useMessages()
  if (player.status === 'loading') {
    return (
      <div role="status" className="flex flex-col items-center gap-2.5">
        <LoaderCircle aria-hidden className="size-8 animate-spin text-white" />
        <p className="text-sm text-episode-stage-muted">{strings.loading}</p>
      </div>
    )
  }
  if (player.status === 'failed') {
    const isOffline = player.failure === 'no_connection'
    return (
      <div role="alert" className="flex flex-col items-center gap-2.5">
        <h2 className="font-serif text-xl font-semibold text-white">
          {isOffline ? strings.offlineTitle : strings.failedTitle}
        </h2>
        <p className="text-sm text-episode-stage-muted">{isOffline ? strings.offlineBody : strings.failedBody}</p>
        <StageButton
          isPrimary
          onClick={() => {
            events.handleRetryClick()
          }}
        >
          {strings.retry}
        </StageButton>
      </div>
    )
  }
  if (player.status === 'ended') return <EndedCard player={player} events={events} onBeforeLeave={onBeforeLeave} />
  return null
}

/** Loading before the first frame, a failure and the end of the episode, as a card over the stage or in its place. */
export function EpisodeStatusCard({
  player,
  events,
  onBeforeLeave,
  className,
}: StatusProps & { className?: string }) {
  return (
    <div className={cn('flex flex-col items-center justify-center gap-2.5 p-5 text-center', className)}>
      <StatusContent player={player} events={events} onBeforeLeave={onBeforeLeave} />
    </div>
  )
}

