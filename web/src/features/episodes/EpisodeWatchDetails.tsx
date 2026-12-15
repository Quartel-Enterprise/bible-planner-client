import { Check, TextQuote } from 'lucide-react'

import { Button } from '@/components/ui/button'
import { useMessages } from '@/i18n/I18nProvider'
import type { EpisodePlayer, EpisodePlayerEvents } from './model'
import { EpisodeWatchParts } from './EpisodeWatchParts'
import { watchDetails } from './playerFormat'

/**
 * Under the stage: the episode's title in the serif face, where it sits in the book and the series with its length, its
 * actions as outline buttons, and the episode's named parts under them. On a phone Transcript is its icon alone, and
 * Mark as completed keeps its words. The web has no downloads, and sharing ships in a later part.
 */
export function EpisodeWatchDetails({
  player,
  events,
  isCompact,
}: {
  player: EpisodePlayer
  events: EpisodePlayerEvents
  /** A phone's width: the transcript button shows its icon alone. */
  isCompact: boolean
}) {
  const { episodePlayer: strings, episodes } = useMessages()
  const transcriptLabel = player.isTranscriptOpen ? strings.closeTranscript : strings.transcript
  return (
    <div className="flex flex-col gap-3.5">
      <div className="flex flex-col gap-1">
        <h1 className="font-serif text-2xl leading-tight font-semibold">{player.title}</h1>
        <p className="text-sm text-muted-foreground">{watchDetails(player, strings, episodes)}</p>
      </div>
      <div className="flex flex-wrap gap-2">
        <Button
          variant="outline"
          size={isCompact ? 'icon' : 'sm'}
          aria-label={isCompact ? transcriptLabel : undefined}
          aria-pressed={player.isTranscriptOpen}
          onClick={() => {
            if (player.isTranscriptOpen) events.handleTranscriptClose()
            else events.handleTranscriptOpen()
          }}
        >
          <TextQuote aria-hidden />
          {!isCompact && strings.transcript}
        </Button>
        <Button
          variant="outline"
          size="sm"
          aria-pressed={player.isFinished}
          onClick={() => {
            events.handleFinishedToggle(player.episodeNumber, !player.isFinished)
          }}
        >
          <Check aria-hidden />
          {player.isFinished ? episodes.markNotListened : episodes.markListened}
        </Button>
      </div>
      <EpisodeWatchParts player={player} events={events} />
    </div>
  )
}
