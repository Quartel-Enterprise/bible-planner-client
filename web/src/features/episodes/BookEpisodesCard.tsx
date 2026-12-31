import { ChevronRight, LoaderCircle, Play } from 'lucide-react'
import { useId } from 'react'

import { SkeletonBlock } from '@/components/SkeletonBlock'
import { Button } from '@/components/ui/button'
import { Progress } from '@/components/ui/progress'
import { useMessages } from '@/i18n/I18nProvider'
import { cn, itemHoverTint, stretchedButton } from '@/lib/utils'
import { EpisodeSeriesTile, type RenderSeriesCover } from './EpisodeArt'
import { EpisodeSeriesCompletedBadge } from './EpisodeSeriesCompleted'
import { continueLabel } from './format'
import type { BookEpisodesSectionEvents, BookEpisodesSectionState } from './model'

interface Props {
  /** null until the presenter's first state. */
  state: BookEpisodesSectionState | null
  events: BookEpisodesSectionEvents
  /** Draws a series' cover in movement; without it the covers are still pictures. */
  renderCover?: RenderSeriesCover
}

/** Text drawn as a block: its words are there but unseen, so it wraps, and takes the height, the loaded one will. */
const textBlock = 'w-fit max-w-full animate-pulse rounded-md bg-accent text-transparent select-none motion-reduce:animate-none'

/** Only the length of its texts counts: as long as most books' ones. */
const placeholderEpisodeCount = 10

/** The card while the series loads, each block the size of what it stands for, so the chapters below never move. */
export function BookEpisodesCardSkeleton() {
  const strings = useMessages()
  return (
    <div role="status">
      <span className="sr-only">{strings.loading}</span>
      <div
        data-testid="book-episodes-skeleton"
        aria-hidden
        className="flex flex-col gap-3 rounded-xl border bg-card p-4 shadow-sm"
      >
        <div className="flex items-center gap-3.5">
          <SkeletonBlock className="aspect-video w-24 shrink-0" />
          <div className="flex min-w-0 flex-1 flex-col gap-1">
            <p className={cn('font-medium', textBlock)}>{strings.bookDetails.episodesSeries(placeholderEpisodeCount)}</p>
            <p className={cn('text-xs tabular-nums', textBlock)}>
              {strings.episodes.progress(0, placeholderEpisodeCount, 0)}
            </p>
          </div>
          <SkeletonBlock className="size-5 shrink-0" />
        </div>
        <SkeletonBlock className="h-2 rounded-full" />
        <SkeletonBlock className="h-9 rounded-md" />
      </div>
    </div>
  )
}

/**
 * The card of a book's series of episodes on its page, between its synopsis and its chapters: the series' size, how
 * much was heard and a bar, opening the series, with a tonal button that goes on listening. While the book's series
 * isn't published it says it's coming, and it draws nothing where episodes can't play here.
 */
export function BookEpisodesCard({ state, events, renderCover }: Props) {
  const strings = useMessages()
  const titleId = useId()
  if (!state || state.status === 'loading') return <BookEpisodesCardSkeleton />
  if (state.status !== 'loaded' && state.status !== 'coming_soon') return null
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
  return (
    <section
      aria-labelledby={titleId}
      className={cn(
        'relative flex flex-col gap-3 overflow-hidden rounded-xl border bg-card p-4 text-card-foreground shadow-sm',
        itemHoverTint,
      )}
    >
      <div className="flex items-center gap-3.5">
        <EpisodeSeriesTile
          imageUrl={state.coverUrl}
          movingCover={state.areCoverAnimationsEnabled && state.bookId != null && renderCover?.(state.bookId)}
          className="w-24"
        />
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
          aria-busy={state.isContinueLoading}
          className="relative z-[1] w-full bg-primary/12 text-primary shadow-none hover:bg-primary/20"
          onClick={() => {
            events.handleContinueClick()
          }}
        >
          {state.isContinueLoading ? (
            <LoaderCircle aria-hidden className="animate-spin motion-reduce:animate-none" />
          ) : (
            <Play aria-hidden className="fill-current" />
          )}
          {continueLabel(state.continueAction.kind, state.continueAction.episodeNumber, strings.episodes)}
        </Button>
      )}
      <span role="status" className="sr-only">
        {state.isContinueLoading && strings.loading}
      </span>
    </section>
  )
}
