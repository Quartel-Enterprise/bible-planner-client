import { ChevronRight, Play } from 'lucide-react'
import { useId } from 'react'

import { SkeletonBlock } from '@/components/SkeletonBlock'
import { Button } from '@/components/ui/button'
import { Progress } from '@/components/ui/progress'
import { useMessages } from '@/i18n/I18nProvider'
import { cn, itemHoverTint, stretchedButton } from '@/lib/utils'
import { EpisodeSeriesTile } from './EpisodeArt'
import { EpisodeSeriesCompletedBadge } from './EpisodeSeriesCompleted'
import { continueLabel } from './format'
import type { BookEpisodesSectionEvents, BookEpisodesSectionState } from './model'

interface Props {
  /** null until the presenter's first state. */
  state: BookEpisodesSectionState | null
  events: BookEpisodesSectionEvents
}

/**
 * The card of a book's series of episodes on its page, between its synopsis and its chapters: the series' size, how
 * much was heard and a bar, opening the series, with a tonal button that goes on listening. While the book's series
 * isn't published it says it's coming, and it draws nothing where episodes can't play here.
 */
export function BookEpisodesCard({ state, events }: Props) {
  const strings = useMessages()
  const titleId = useId()
  if (!state || state.status === 'hidden') return null
  if (state.status === 'coming_soon') {
    return (
      <section
        aria-labelledby={titleId}
        className="flex items-center gap-3.5 rounded-xl border bg-card p-4 text-card-foreground shadow-sm"
      >
        <EpisodeSeriesTile className="w-24 opacity-50" />
        <div className="flex min-w-0 flex-1 flex-col gap-1">
          <h2 id={titleId} className="font-medium">
            {strings.episodes.comingSoon}
          </h2>
          <p className="text-xs text-muted-foreground">{strings.episodes.comingSoonBody}</p>
        </div>
      </section>
    )
  }
  if (state.status !== 'loaded') return <SkeletonBlock className="h-[132px] rounded-xl" />
  return (
    <section
      aria-labelledby={titleId}
      className={cn(
        'relative flex flex-col gap-3 overflow-hidden rounded-xl border bg-card p-4 text-card-foreground shadow-sm',
        itemHoverTint,
      )}
    >
      <div className="flex items-center gap-3.5">
        <EpisodeSeriesTile imageUrl={state.coverUrl} className="w-24" />
        <div className="flex min-w-0 flex-1 flex-col gap-1">
          <h2 id={titleId} className="font-medium">
            {/* Why: the card opens the series through its title, stretched over it, so the continue button stays apart. */}
            <button
              type="button"
              className={stretchedButton}
              onClick={() => {
                events.handleCardClick()
              }}
            >
              {strings.bookDetails.episodesSeries(state.episodeCount)}
            </button>
          </h2>
          <p className="text-xs text-muted-foreground tabular-nums">
            {strings.episodes.progress(state.listenedCount, state.episodeCount, state.percent)}
          </p>
          {state.isCompleted && <EpisodeSeriesCompletedBadge />}
        </div>
        <ChevronRight aria-hidden className="size-5 shrink-0 text-muted-foreground" />
      </div>
      <Progress aria-hidden value={state.percent} />
      {state.continueAction && (
        <Button
          variant="secondary"
          className="relative z-[1] w-full bg-primary/12 text-primary shadow-none hover:bg-primary/20"
          onClick={() => {
            events.handleContinueClick()
          }}
        >
          <Play aria-hidden className="fill-current" />
          {continueLabel(state.continueAction.kind, state.continueAction.episodeNumber, strings.episodes)}
        </Button>
      )}
    </section>
  )
}
