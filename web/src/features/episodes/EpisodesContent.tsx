import {
  BookOpenText,
  Circle,
  CircleCheck,
  ChevronRight,
  CloudOff,
  Download,
  FilterX,
  Lock,
  Play,
  ScrollText,
  SearchX,
  Timer,
  type LucideIcon,
} from 'lucide-react'
import { useId } from 'react'

import type { BookTitles } from '@/bridge/useBookTitles'
import { EpisodesFailed, EpisodesMessage } from '@/components/EpisodesMessage'
import { SearchField } from '@/components/SearchField'
import { Button } from '@/components/ui/button'
import { Progress } from '@/components/ui/progress'
import { ListFilterMenu, ListSortMenu } from '@/components/search/ListMenus'
import type { SearchSuggestion } from '@/components/search/model'
import { ReferenceNoticeCard } from '@/components/search/ReferenceNotice'
import { SearchCorrectionCard } from '@/components/search/SearchCorrectionCard'
import { useSearchFieldReplacement } from '@/components/search/useSearchFieldReplacement'
import { VoiceSearchButton } from '@/components/search/VoiceSearchButton'
import { VoiceSearchDialog } from '@/components/search/VoiceSearchDialog'
import { useMessages } from '@/i18n/I18nProvider'
import type { EpisodeFilterKey } from '@/i18n/messages'
import { cn, itemHoverTint, itemOpenTint, stretchedButton } from '@/lib/utils'
import { EpisodeSeriesTile, EpisodeTile, type RenderSeriesCover } from './EpisodeArt'
import { EpisodeSeriesCompletedBadge } from './EpisodeSeriesCompleted'
import { EpisodeRowItem } from './EpisodeRowItem'
import { EpisodesScreenSkeleton, EpisodesSkeleton } from './EpisodesStatus'
import { bookDetails, suggestionAction, suggestionBook, suggestionTitle } from './format'
import {
  isAppCheckFailedStatus,
  isFailedStatus,
  type EpisodeBook,
  type EpisodesContinue,
  type EpisodeSearchEpisode,
  type EpisodesEvents,
  type EpisodesState,
} from './model'
import type { OpenSeries } from './openSeries'

const filterIcons: Record<EpisodeFilterKey, LucideIcon> = {
  old_testament: ScrollText,
  new_testament: BookOpenText,
  not_started: Circle,
  in_progress: Timer,
  completed: CircleCheck,
  downloaded: Download,
}

function SectionTitle({ id, children }: { id: string; children: string }) {
  return (
    <h2 id={id} className="text-sm leading-5 font-semibold text-muted-foreground">
      {children}
    </h2>
  )
}

interface ContinueCardProps {
  episode: EpisodesContinue
  onClick: () => void
  onProContinuationClick: () => void
}

/**
 * The episode to play first: its tile, book, title and what the click does, with a play button's look. Until something
 * is heard it says what the episodes are, and under it goes the Pro episode the last series goes on with.
 */
function ContinueCard({ episode, onClick, onProContinuationClick }: ContinueCardProps) {
  const { episodes: strings } = useMessages()
  const titleId = useId()
  return (
    <section aria-labelledby={titleId} className="flex flex-col gap-2">
      <SectionTitle id={titleId}>{suggestionTitle(episode, strings)}</SectionTitle>
      {!episode.isTabIntroduced && (
        <p className="text-sm text-muted-foreground">
          {episode.isFree ? `${strings.about} ${strings.aboutFree}` : strings.about}
        </p>
      )}
      <div className="flex flex-col overflow-hidden rounded-2xl border bg-card text-card-foreground">
        <div className={cn('relative flex items-center gap-3.5 p-3', itemHoverTint)}>
          <EpisodeTile
            episodeNumber={episode.episodeNumber}
            progressPercent={episode.progressPercent}
            isFinished={episode.isFinished}
            isLocked={episode.isLocked}
            imageUrl={episode.thumbnailUrl}
            className="w-28 sm:w-32"
          />
          <button type="button" className={cn(stretchedButton, 'min-w-0 flex-1')} onClick={onClick}>
            <span className="block text-sm text-muted-foreground">{suggestionBook(episode, strings)}</span>
            <span className="line-clamp-2 font-semibold">{episode.title}</span>
            <span className="block text-xs font-semibold text-primary">
              {suggestionAction(episode, strings)}
              {episode.isLocked && <span className="sr-only">, {strings.statePro}</span>}
            </span>
          </button>
          <span
            aria-hidden
            className="flex size-10 shrink-0 items-center justify-center rounded-full bg-primary text-primary-foreground"
          >
            {episode.isLocked ? <Lock className="size-5" /> : <Play className="size-5 fill-current" />}
          </span>
        </div>
        {episode.proContinuation && (
          <button
            type="button"
            className={cn('flex min-h-14 items-center gap-3.5 border-t px-4 py-2.5 text-start', itemHoverTint)}
            onClick={onProContinuationClick}
          >
            <Lock aria-hidden className="size-5 shrink-0 text-muted-foreground" />
            <span className="min-w-0 flex-1">
              <span className="block text-sm font-medium">{strings.continueBook(episode.proContinuation.bookName)}</span>
              <span className="block truncate text-xs text-muted-foreground">
                {`${strings.episodeNumber(episode.proContinuation.episodeNumber)} · ${episode.proContinuation.title}`}
              </span>
            </span>
            <span className="text-sm font-medium text-primary">{strings.pro}</span>
          </button>
        )}
      </div>
    </section>
  )
}

/** Some series couldn't load beside the ones that did, which would otherwise just be missing. */
function PartialFailureRow({ onRetry }: { onRetry: () => void }) {
  const { episodes: strings } = useMessages()
  return (
    <div className="flex items-center gap-3 rounded-2xl border bg-card py-2 ps-4 pe-2 text-card-foreground">
      <CloudOff aria-hidden className="size-5 shrink-0 text-muted-foreground" />
      <p role="status" className="min-w-0 flex-1 text-sm">
        {strings.partialFailed}
      </p>
      <Button variant="ghost" onClick={onRetry}>
        {strings.retry}
      </Button>
    </div>
  )
}

interface BookRowProps {
  book: EpisodeBook
  isOpen: boolean
  renderCover?: RenderSeriesCover
  onClick: () => void
}

/**
 * A book's series: its tile, name, how much was heard, whether it was all heard, and a bar; the row opens it. A book
 * whose series isn't published yet shows a dimmed tile and "Coming soon", with nothing to open.
 */
function BookRow({ book, isOpen, renderCover, onClick }: BookRowProps) {
  const { episodes: strings } = useMessages()
  if (book.isComingSoon) {
    return (
      <li className="relative flex min-h-[72px] items-center gap-3.5 overflow-hidden border-x border-b bg-card py-2.5 ps-3 pe-2 text-card-foreground first:rounded-t-xl first:border-t last:rounded-b-xl">
        <EpisodeSeriesTile className="w-20 opacity-50 sm:w-22" />
        <div className="flex min-w-0 flex-1 flex-col gap-1">
          <p className="truncate font-semibold text-muted-foreground">{book.name}</p>
          <p className="text-xs text-muted-foreground">{strings.comingSoon}</p>
        </div>
      </li>
    )
  }
  return (
    <li
      className={cn(
        'relative flex min-h-[72px] items-center gap-3.5 overflow-hidden border-x border-b bg-card py-2.5 ps-3 pe-2 text-card-foreground first:rounded-t-xl first:border-t last:rounded-b-xl',
        isOpen ? itemOpenTint : itemHoverTint,
      )}
    >
      <EpisodeSeriesTile
        imageUrl={book.coverUrl}
        movingCover={renderCover?.(book.bookId)}
        className="w-20 sm:w-22"
      />
      <div className="flex min-w-0 flex-1 flex-col gap-1">
        <p className="font-semibold">
          <button
            type="button"
            className={stretchedButton}
            aria-current={isOpen ? 'true' : undefined}
            onClick={onClick}
          >
            <span className="block truncate">{book.name}</span>
          </button>
        </p>
        <p className="text-xs text-muted-foreground tabular-nums">
          {bookDetails(book, strings)}
        </p>
        {book.isCompleted && <EpisodeSeriesCompletedBadge />}
        {book.unstartedAccess == null && <Progress aria-hidden className="mt-0.5 h-1" value={book.percent} />}
      </div>
      <ChevronRight aria-hidden className="size-5 shrink-0 text-muted-foreground" />
    </li>
  )
}

interface BookListProps {
  books: readonly EpisodeBook[]
  openBookId: string | null
  renderCover?: RenderSeriesCover
  onBookClick: (bookId: string) => void
}

function BookList({ books, openBookId, renderCover, onBookClick }: BookListProps) {
  return (
    <ul className="flex flex-col">
      {books.map((book) => (
        <BookRow
          key={book.bookId}
          book={book}
          isOpen={book.bookId === openBookId}
          renderCover={renderCover}
          onClick={() => {
            onBookClick(book.bookId)
          }}
        />
      ))}
    </ul>
  )
}

function BookGroupSection({ title, ...list }: BookListProps & { title: string }) {
  const titleId = useId()
  return (
    <section aria-labelledby={titleId} className="flex flex-col gap-2">
      <SectionTitle id={titleId}>{title}</SectionTitle>
      <BookList {...list} />
    </section>
  )
}

/** The series by name, while an order is picked, in place of the Bible's groups. */
function BookListSection(list: BookListProps) {
  const { tabs } = useMessages()
  return (
    <section aria-label={tabs.episodes}>
      <BookList {...list} />
    </section>
  )
}

/** The episodes a reference in the search points at ("genesis 3"), each named with its book; a click plays it. */
function SearchEpisodesSection({
  episodes,
  onEpisodeClick,
}: {
  episodes: readonly EpisodeSearchEpisode[]
  onEpisodeClick: (episode: EpisodeSearchEpisode) => void
}) {
  const { episodes: strings } = useMessages()
  const titleId = useId()
  return (
    <section aria-labelledby={titleId} className="flex flex-col gap-2">
      <SectionTitle id={titleId}>{strings.searchEpisodes}</SectionTitle>
      <ul className="flex flex-col">
        {episodes.map((episode) => (
          <EpisodeRowItem
            key={`${episode.bookId}-${String(episode.row.number)}`}
            row={episode.row}
            label={`${episode.bookName} · ${strings.episodeNumber(episode.row.number)}`}
            onClick={() => {
              onEpisodeClick(episode)
            }}
          />
        ))}
      </ul>
    </section>
  )
}

function LoadedBody({
  state,
  titles,
  events,
  openSeries,
  renderCover,
  onSuggestionClick,
}: Omit<Props, 'state' | 'titles'> & {
  state: EpisodesState
  titles: BookTitles
  onSuggestionClick: (suggestion: SearchSuggestion) => void
}) {
  const { episodes: strings } = useMessages()
  const renderMovingCover = state.areCoverAnimationsEnabled ? renderCover : undefined
  const openBookId = openSeries?.bookId ?? null
  // Why: the open series' own row does nothing; another one replaces it, which the ViewModel closes first.
  const onBookClick = (bookId: string) => {
    if (bookId === openBookId) return
    events.handleBookClick(bookId, openBookId)
  }
  return (
    <>
      {state.continueListening && (
        <ContinueCard
          episode={state.continueListening}
          onClick={() => {
            events.handleContinueClick()
          }}
          onProContinuationClick={() => {
            events.handleProContinuationClick()
          }}
        />
      )}
      {state.hasFailedSeries && (
        <PartialFailureRow
          onRetry={() => {
            events.handleRetryClick()
          }}
        />
      )}
      {state.searchCorrection && (
        <SearchCorrectionCard correction={state.searchCorrection} onSuggestionClick={onSuggestionClick} />
      )}
      {state.searchNotice && <ReferenceNoticeCard notice={state.searchNotice} />}
      {state.searchEpisodes.length > 0 && (
        <SearchEpisodesSection
          episodes={state.searchEpisodes}
          onEpisodeClick={(episode) => {
            events.handleSearchEpisodeClick(episode.bookId, episode.row.number)
          }}
        />
      )}
      {state.isSearchEmpty && <EpisodesMessage Icon={SearchX} message={strings.emptySearch} />}
      {state.isFilterEmpty && <EpisodesMessage Icon={FilterX} message={strings.emptySearch} />}
      {state.groups.map((group) => (
        <BookGroupSection
          key={group.key}
          title={titles.groups.get(group.key) ?? group.key}
          books={group.books}
          openBookId={openBookId}
          renderCover={renderMovingCover}
          onBookClick={onBookClick}
        />
      ))}
      {state.sortedBooks.length > 0 && (
        <BookListSection
          books={state.sortedBooks}
          openBookId={openBookId}
          renderCover={renderMovingCover}
          onBookClick={onBookClick}
        />
      )}
    </>
  )
}

interface Props {
  /** null until the presenter's first state. */
  state: EpisodesState | null
  /** null until the group titles are read from the shared resources. */
  titles: BookTitles | null
  events: EpisodesEvents
  /** The series the main screen shows beside the list; null while none is open. */
  openSeries: OpenSeries | null
  /** Draws a series' cover in movement; without it the covers are still pictures. */
  renderCover?: RenderSeriesCover
}

/**
 * The Episodes tab: a search over the series, the episode to continue, and the books' series by group, as the Books
 * tab lists the books. The search works as the Books tab's: by voice, with a typo corrected to the closest book, and a
 * reference ("genesis 3") lists the episodes it points at above the series. A series opens through the shared back
 * stack, beside the list on the desktop. It only draws the state and sends events; EpisodesScreen connects it to the
 * shared ViewModel.
 */
export function EpisodesContent({ state, titles, events, openSeries, renderCover }: Props) {
  const { episodes: strings } = useMessages()
  const { replacement, replace } = useSearchFieldReplacement(state)
  if (!state) return <EpisodesScreenSkeleton />
  const onSuggestionClick = (suggestion: SearchSuggestion) => {
    if (events.handleSearchSuggestionClick(suggestion.id)) replace(suggestion.name)
  }
  return (
    <div className="mx-auto flex max-w-4xl flex-col gap-4">
      <div className="sticky top-(--header-height,0px) z-[5] -mx-4 -mt-3 flex items-center gap-2 bg-background/90 px-4 py-3 backdrop-blur">
        {/* Why: the field keeps its own text, so a replaced text mounts a new field that starts from it. */}
        <SearchField
          key={replacement?.version ?? 0}
          initialQuery={replacement?.query ?? state.searchQuery}
          label={strings.search}
          placeholder={strings.search}
          clearLabel={strings.clearSearch}
          emptyAction={
            <VoiceSearchButton
              onClick={() => {
                events.handleVoiceSearchClick()
              }}
            />
          }
          onQueryChange={(query) => {
            events.handleSearchQueryChange(query)
          }}
          onClear={() => {
            events.handleSearchClear()
          }}
          onSubmit={() => {
            events.handleSearchSubmit()
          }}
        />
        {/* Why: the menus only act on a loaded catalog. */}
        {state.status === 'loaded' && (
          <>
            <ListSortMenu
              sortOrder={state.sortOrder}
              onSelect={(sortOrder) => {
                events.handleSortOrderSelect(sortOrder)
              }}
              onOpenChange={(isOpen) => {
                events.handleSortMenuOpenChange(isOpen)
              }}
            />
            <ListFilterMenu
              options={state.filters}
              labels={strings.filterOptions}
              icons={filterIcons}
              groupTitles={{
            testament: strings.filterTestament,
            progress: strings.filterProgress,
            downloads: strings.filterDownloads,
          }}
              onToggle={(type) => {
                events.handleFilterToggle(type)
              }}
              onOpenChange={(isOpen) => {
                events.handleFilterMenuOpenChange(isOpen)
              }}
            />
          </>
        )}
      </div>
      {isFailedStatus(state.status) && (
        <EpisodesFailed
          isAppCheckRejected={isAppCheckFailedStatus(state.status)}
          cause={state.failureCause}
          onRetry={() => {
            events.handleRetryClick()
          }}
        />
      )}
      {state.status === 'loaded' && titles && (
        <LoadedBody
          state={state}
          titles={titles}
          events={events}
          openSeries={openSeries}
          renderCover={renderCover}
          onSuggestionClick={onSuggestionClick}
        />
      )}
      {(state.status === 'loading' || (state.status === 'loaded' && !titles)) && <EpisodesSkeleton />}
      <VoiceSearchDialog state={state} events={events} hint={strings.voiceHint} />
    </div>
  )
}
