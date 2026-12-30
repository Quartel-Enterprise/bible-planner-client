import { X } from 'lucide-react'
import { memo } from 'react'

import { CheckDot } from '@/components/CheckDot'
import { Button } from '@/components/ui/button'
import { Tabs, TabsContent, TabsList, TabsTrigger } from '@/components/ui/tabs'
import { useMessages } from '@/i18n/I18nProvider'
import { INTRODUCTION, type EpisodePlayerMessages, type EpisodesMessages } from '@/i18n/messages'
import { cn } from '@/lib/utils'
import { EpisodePlayerTranscript } from './EpisodePlayerTranscript'
import { EpisodeTile } from './EpisodeArt'
import type { EpisodePlayer, EpisodePlayerEvents, EpisodeRow } from './model'
import { chaptersText } from './playerFormat'
import { rowStateText } from './format'

/**
 * "Genesis 3–5 · 15 min", or "Introduction · 4 min". A long book's line wraps in the narrow card, and there the
 * chapters go down whole with the length: left alone, the browser splits "3–5" or "15 min" in two.
 */
function rowDetails(row: EpisodeRow, bookName: string, player: EpisodePlayerMessages, episodes: EpisodesMessages) {
  const chapters = row.number === INTRODUCTION ? null : chaptersText(bookName, row.firstChapter, row.lastChapter, player)
  const passage = chapters ?? episodes.partIntroduction
  const chaptersStart = passage.lastIndexOf(' ') + 1
  return (
    <>
      {passage.slice(0, chaptersStart)}
      <span className="inline-block">
        {`${passage.slice(chaptersStart)} · ${episodes.durationMinutes(row.durationMinutes)}`}
      </span>
    </>
  )
}

/** The three bars of the row that plays, as the board draws "Playing". */
function PlayingBars() {
  return (
    <span aria-hidden className="inline-flex h-2.5 flex-none items-end gap-0.5">
      <span className="h-1.5 w-[3px] rounded-sm bg-current" />
      <span className="h-2.5 w-[3px] rounded-sm bg-current" />
      <span className="h-2 w-[3px] rounded-sm bg-current" />
    </span>
  )
}

const SeriesRow = memo(function SeriesRow({
  row,
  bookName,
  isCurrent,
  events,
}: {
  row: EpisodeRow
  bookName: string
  isCurrent: boolean
  events: EpisodePlayerEvents
}) {
  const { episodePlayer: strings, episodes } = useMessages()
  // Why: the current row says how it plays in its kicker (playing or paused), so its state doesn't say it twice.
  const kicker = !isCurrent ? null : row.playback === 'playing' ? episodes.statePlaying : row.playback === 'paused' ? episodes.statePaused : null
  const state = rowStateText(kicker === null ? row : { ...row, playback: 'none' }, episodes)
  return (
    <li>
      <button
        type="button"
        aria-current={isCurrent ? 'true' : undefined}
        className={cn(
          'flex w-full items-center gap-3 rounded-lg p-2 text-left outline-none hover:bg-accent/50 focus-visible:ring-[3px] focus-visible:ring-ring/50',
          isCurrent && 'bg-muted hover:bg-muted',
        )}
        onClick={() => {
          events.handleEpisodeRowClick(row.number)
        }}
      >
        <EpisodeTile
          episodeNumber={row.number}
          progressPercent={row.isFinished ? 0 : row.progressPercent}
          isFinished={false}
          isLocked={row.isLocked}
          imageUrl={row.thumbnailUrl}
          className="w-26 rounded-md"
        />
        <span className="flex min-w-0 flex-1 flex-col gap-0.5">
          {kicker !== null && (
            <span className="flex items-center gap-1.5 text-[11px] font-bold tracking-wider uppercase">
              {row.playback === 'playing' && <PlayingBars />}
              {kicker}
            </span>
          )}
          <span className="line-clamp-2 text-[15px] leading-5 font-semibold">
            {row.number === INTRODUCTION ? row.title : `${String(row.number)}. ${row.title}`}
          </span>
          <span className="text-[13px] wrap-anywhere text-muted-foreground">
            {rowDetails(row, bookName, strings, episodes)}
          </span>
          {state !== '' && <span className="sr-only">{state}</span>}
        </span>
        {row.isFinished && !row.isLocked && <CheckDot className="size-5" />}
      </button>
    </li>
  )
})

/** The whole series, the episode on screen marked; a row plays where it is, or opens the paywall when it is Pro. */
export function EpisodeSeriesList({
  player,
  events,
  className,
}: {
  player: EpisodePlayer
  events: EpisodePlayerEvents
  className?: string
}) {
  const { episodePlayer: strings } = useMessages()
  return (
    <ol aria-label={strings.episodesOf(player.bookName)} className={cn('flex flex-col gap-0.5', className)}>
      {player.episodes.map((row) => (
        <SeriesRow
          key={row.number}
          row={row}
          bookName={player.bookName}
          isCurrent={row.number === player.episodeNumber}
          events={events}
        />
      ))}
    </ol>
  )
}

/** The desktop's card beside the stage: the series or the transcript, whichever its tabs (the player's state) pick. */
export function EpisodeWatchSideCard({
  player,
  events,
  className,
}: {
  player: EpisodePlayer
  events: EpisodePlayerEvents
  className?: string
}) {
  const { episodePlayer: strings } = useMessages()
  return (
    <Tabs
      value={player.isTranscriptOpen ? 'transcript' : 'episodes'}
      onValueChange={(value) => {
        if (value === 'transcript') events.handleTranscriptOpen()
        else events.handleTranscriptClose()
      }}
      className={cn(
        'sticky top-[calc(var(--header-height,3.5rem)+1.5rem)] flex max-h-[calc(100svh-var(--header-height,3.5rem)-3rem)] min-h-0 min-w-0 flex-col gap-3 rounded-xl border bg-card p-3 shadow-sm',
        className,
      )}
    >
      <TabsList className="grid w-full grid-cols-2">
        <TabsTrigger value="episodes">{strings.episodes}</TabsTrigger>
        <TabsTrigger value="transcript">{strings.transcript}</TabsTrigger>
      </TabsList>
      <TabsContent value="episodes" className="min-h-0 overflow-y-auto">
        <EpisodeSeriesList player={player} events={events} />
      </TabsContent>
      <TabsContent value="transcript" className="flex min-h-0 flex-col">
        <EpisodePlayerTranscript
          lines={player.transcript}
          currentLineNumber={player.currentLineNumber}
          events={events}
          className="min-h-0 flex-1"
        />
      </TabsContent>
    </Tabs>
  )
}

/**
 * The narrow layouts' section under the details: the book with how much of it is completed and the series, or the
 * transcript as a panel over the list while it is open, with the stage playing above.
 */
export function EpisodeWatchSeriesSection({ player, events }: { player: EpisodePlayer; events: EpisodePlayerEvents }) {
  const { episodePlayer: strings } = useMessages()
  if (player.isTranscriptOpen) {
    return (
      <div className="flex flex-col gap-2 rounded-xl border bg-card p-3">
        <div className="flex items-center gap-2">
          <p aria-hidden className="flex-1 font-semibold">
            {strings.transcript}
          </p>
          <Button
            variant="ghost"
            size="icon"
            aria-label={strings.closeTranscript}
            onClick={() => {
              events.handleTranscriptClose()
            }}
          >
            <X aria-hidden />
          </Button>
        </div>
        <EpisodePlayerTranscript
          lines={player.transcript}
          currentLineNumber={player.currentLineNumber}
          events={events}
          className="h-[55svh] min-h-72"
        />
      </div>
    )
  }
  const total = player.episodeCount
  return (
    <section aria-label={strings.episodesOf(player.bookName)} className="flex flex-col gap-2">
      <div className="flex items-baseline gap-2 px-2">
        <h2 className="font-semibold">{player.bookName}</h2>
        {player.finishedCount != null && total != null && (
          <p className="text-sm text-muted-foreground">{strings.finishedCount(player.finishedCount, total)}</p>
        )}
      </div>
      <EpisodeSeriesList player={player} events={events} />
    </section>
  )
}
