import { ArrowLeft, MonitorPlay, Play, X } from 'lucide-react'
import { useId } from 'react'

import { EpisodesFailed, EpisodesMessage } from '@/components/EpisodesMessage'
import { FrameHeader } from '@/components/FrameHeader'
import { ScreenBreadcrumb } from '@/components/ScreenBreadcrumb'
import { Button } from '@/components/ui/button'
import { Progress } from '@/components/ui/progress'
import { useMessages } from '@/i18n/I18nProvider'
import { useOnce } from '@/lib/useOnce'
import { useScreenLabel } from '@/navigation/screenPath'
import { useIsTopScreen } from '@/navigation/screenVisibility'
import { EpisodeSeriesTile, type RenderSeriesCover } from './EpisodeArt'
import { EpisodeRowItem } from './EpisodeRowItem'
import { EpisodeSeriesCompletedBadge, EpisodeSeriesCompletedDialog } from './EpisodeSeriesCompleted'
import { EpisodeSeriesSkeleton } from './EpisodesStatus'
import { continueLabel, partTitle } from './format'
import {
  isAppCheckFailedStatus,
  isFailedStatus,
  SERIES_TITLE_ID,
  type EpisodePart,
  type EpisodeSeries,
  type EpisodeSeriesEvents,
  type EpisodeSeriesState,
} from './model'

interface SeriesHeaderProps {
  series: EpisodeSeries
  events: EpisodeSeriesEvents
  renderCover?: RenderSeriesCover
}

/** The series' size, how much was heard, and the button that plays where the listening goes on. */
function SeriesHeader({ series, events, renderCover }: SeriesHeaderProps) {
  const { episodes: strings } = useMessages()
  return (
    <div className="flex flex-col gap-3">
      <div className="flex items-center gap-4">
        <EpisodeSeriesTile
          imageUrl={series.coverUrl}
          movingCover={series.areCoverAnimationsEnabled && renderCover?.(series.bookId)}
          className="w-32 sm:w-36"
        />
        <div className="flex min-w-0 flex-col gap-1">
          <p className="font-semibold">{strings.episodesCount(series.episodeCount)}</p>
          <p className="text-sm text-muted-foreground tabular-nums">
            {strings.progress(series.listenedCount, series.episodeCount, series.percent)}
          </p>
          {series.isCompleted && <EpisodeSeriesCompletedBadge />}
        </div>
      </div>
      <Progress aria-hidden value={series.percent} />
      {series.continueAction && (
        <Button
          className="w-full"
          onClick={() => {
            events.handleContinueClick()
          }}
        >
          <Play aria-hidden className="fill-current" />
          {continueLabel(series.continueAction.kind, series.continueAction.episodeNumber, strings)}
        </Button>
      )}
    </div>
  )
}

function PartSection({ part, events }: { part: EpisodePart; events: EpisodeSeriesEvents }) {
  const { episodes: strings } = useMessages()
  const titleId = useId()
  return (
    <section aria-labelledby={titleId} className="flex flex-col gap-2">
      <h2 id={titleId} className="text-sm leading-5 font-semibold text-muted-foreground">
        {partTitle(part, strings)}
      </h2>
      <ul className="flex flex-col">
        {part.rows.map((row) => (
          <EpisodeRowItem
            key={row.number}
            row={row}
            label={strings.episodeNumber(row.number)}
            onClick={() => {
              events.handleEpisodeClick(row.number)
            }}
            onListenedToggle={(isListened) => {
              events.handleListenedToggle(row.number, isListened)
            }}
          />
        ))}
      </ul>
    </section>
  )
}

interface SeriesBodyProps {
  state: EpisodeSeriesState | null
  events: EpisodeSeriesEvents
  renderCover?: RenderSeriesCover
}

function SeriesBody({ state, events, renderCover }: SeriesBodyProps) {
  const { episodes: strings } = useMessages()
  // Why: a screen pushed over the series (the player, the paywall) keeps the celebration for when it is back on top.
  const isTop = useIsTopScreen()
  if (isFailedStatus(state?.status)) {
    return (
      <EpisodesFailed
        isAppCheckRejected={isAppCheckFailedStatus(state?.status)}
        cause={state?.failureCause}
        onRetry={() => {
          events.handleRetry()
        }}
      />
    )
  }
  if (state?.status === 'not_published') return <EpisodesMessage Icon={MonitorPlay} message={strings.notPublished} />
  const series = state?.status === 'loaded' ? state.series : null
  if (!series) return <EpisodeSeriesSkeleton />
  return (
    <>
      <SeriesHeader series={series} events={events} renderCover={renderCover} />
      <EpisodeSeriesCompletedDialog
        bookName={series.bookName}
        episodeCount={isTop ? series.pendingCelebrationEpisodeCount : null}
        onDismiss={(episodeCount) => {
          events.handleSeriesCompletedShown(episodeCount)
        }}
      />
      {series.parts.map((part, index) => (
        <PartSection key={`${part.titleKind}-${String(index)}`} part={part} events={events} />
      ))}
    </>
  )
}

interface Props {
  /** null until the presenter's first state. */
  state: EpisodeSeriesState | null
  /** The book's name, which names the series until it loads. */
  bookName: string
  /** Whether the series is drawn inside the main screen, beside the Episodes list, rather than as a screen of its own. */
  isPanel: boolean
  events: EpisodeSeriesEvents
  /** Draws a series' cover in movement; without it the covers are still pictures. */
  renderCover?: RenderSeriesCover
}

/**
 * A book's series of episodes: its progress, the button that goes on listening, and the episodes by part. Opened from
 * the Episodes tab it is a panel of the main screen, like a book of the Books tab: beside the list on the desktop, with
 * a close button, and in the tab's place on a tablet or a phone, under a bar with the way back. Opened from a book's
 * page it is a screen inside the frame, with the breadcrumb back to the book.
 */
export function EpisodeSeriesContent({ state, bookName, isPanel, events, renderCover }: Props) {
  const strings = useMessages()
  // Why: back pops the route once it lands, so a second click meanwhile would pop the screen below too.
  const once = useOnce()
  const back = () => {
    once(() => {
      events.handleBack()
    })
  }
  const close = () => {
    once(() => {
      events.handleClose()
    })
  }
  const name = (state?.status === 'loaded' ? state.series?.bookName : null) ?? bookName
  /*
   * Why: the screens pushed over it (the paywall) name it as where they came from. Over a book, whose name the
   * breadcrumb already shows, it is the book's episodes, and going back one screen from the breadcrumb or a tab sends
   * its own back, which is tracked; a panel is closed by the frame with its tab, as a book is.
   */
  useScreenLabel(isPanel ? name || null : strings.tabs.episodes, isPanel ? undefined : back)
  const body = (
    <div className="mx-auto flex max-w-3xl flex-col gap-6">
      <SeriesBody state={state} events={events} renderCover={renderCover} />
    </div>
  )
  if (!isPanel) {
    return (
      <>
        <FrameHeader>
          <ScreenBreadcrumb current={strings.tabs.episodes} />
        </FrameHeader>
        <main className="mx-auto w-full max-w-3xl p-4 md:p-6 lg:px-8">
          <h1 className="mb-5 text-2xl leading-8 font-semibold tracking-tight">{name}</h1>
          {body}
        </main>
      </>
    )
  }
  return (
    <>
      {/* Why: the bar spans the frame, so it undoes the padding the main screen gives its tab (4, or 6 on a tablet). */}
      <header className="sticky top-0 z-10 -mx-4 -mt-4 mb-4 flex h-14 items-center gap-2 border-b bg-background/90 px-2 backdrop-blur md:-mx-6 md:-mt-6 md:mb-6 md:px-4 lg:static lg:m-0 lg:mb-5 lg:h-auto lg:border-b-0 lg:bg-transparent lg:px-0 lg:backdrop-blur-none">
        <Button variant="ghost" size="icon" className="lg:hidden" aria-label={strings.episodes.back} onClick={back}>
          <ArrowLeft aria-hidden />
        </Button>
        <h1
          id={SERIES_TITLE_ID}
          className="min-w-0 flex-1 truncate text-lg font-semibold lg:text-2xl lg:leading-8 lg:tracking-tight"
        >
          {name}
        </h1>
        <Button variant="ghost" size="icon" className="max-lg:hidden" aria-label={strings.episodes.close} onClick={close}>
          <X aria-hidden />
        </Button>
      </header>
      {body}
    </>
  )
}
