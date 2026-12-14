/*
 * The shapes of the shared library's episodes types that the screens read (JsEpisodesState, JsEpisodeSeriesState,
 * JsBookEpisodesSectionState and the rest of EpisodesPresenter.kt, EpisodeSeriesPresenter.kt and
 * BookEpisodesSectionPresenter.kt), so the components take plain objects in tests and the real classes in the app.
 */

/** The id of the open series' title, which names the panel the main screen draws it in. One series shows at a time. */
export const SERIES_TITLE_ID = 'open-series-title'

/** The episode the Continue card plays; kind is "continue", "start" or "listen_again". */
export interface EpisodesContinue {
  readonly bookId: string
  readonly bookName: string
  readonly episodeNumber: number
  readonly title: string
  readonly progressPercent: number
  readonly kind: string
  readonly isLocked: boolean
  readonly isFinished: boolean
}

/** A book's series on the Episodes tab: percent is the whole share listened. */
export interface EpisodeBook {
  readonly bookId: string
  readonly name: string
  readonly listenedCount: number
  readonly episodeCount: number
  readonly percent: number
}

/** A book group of the tab: key is the BookGroup key ("pentateuch"), which loadBookTitles() names. */
export interface EpisodeBookGroup {
  readonly key: string
  readonly books: readonly EpisodeBook[]
}

/** The tab: status is "loading", "failed" or "loaded", and the rest is only filled while it is "loaded". */
export interface EpisodesState {
  readonly status: string
  readonly searchQuery: string
  /** null while searching, and when there is nothing to continue. */
  readonly continueListening: EpisodesContinue | null | undefined
  readonly groups: readonly EpisodeBookGroup[]
  readonly isSearchEmpty: boolean
  /** Whether some series couldn't load beside the ones that did. */
  readonly hasFailedSeries: boolean
}

/** The events the tab sends: EpisodesPresenter's handle methods, or a test's fake. */
export interface EpisodesEvents {
  handleSearchQueryChange(query: string): void
  handleSearchClear(): void
  /** openBookId is the series open beside the list, which the ViewModel closes before opening another. */
  handleBookClick(bookId: string, openBookId: string | null): void
  handleContinueClick(): void
  handleRetryClick(): void
}

/** The episode a continue button plays; kind is "continue", "start" or "listen_again". */
export interface SeriesContinue {
  readonly episodeNumber: number
  readonly kind: string
}

/**
 * An episode of a series. The chapters are null for one that covers none (an introduction), and playback is "none",
 * "loading", "playing" or "paused".
 */
export interface EpisodeRow {
  readonly number: number
  readonly title: string
  readonly firstChapter: number | null | undefined
  readonly lastChapter: number | null | undefined
  readonly durationMinutes: number
  readonly progressPercent: number
  readonly isFinished: boolean
  readonly isLocked: boolean
  readonly playback: string
}

/**
 * A part of a series: titleKind is "introduction", "named" (with the server's title) or "range" (named by its first
 * and last episodes).
 */
export interface EpisodePart {
  readonly titleKind: string
  readonly title: string | null | undefined
  readonly firstEpisode: number | null | undefined
  readonly lastEpisode: number | null | undefined
  readonly rows: readonly EpisodeRow[]
}

export interface EpisodeSeries {
  readonly bookId: string
  readonly bookName: string
  readonly listenedCount: number
  readonly episodeCount: number
  readonly percent: number
  readonly continueAction: SeriesContinue | null | undefined
  readonly parts: readonly EpisodePart[]
}

/** A series: status is "loading", "loaded", "not_published" or "failed", and series is set while it is "loaded". */
export interface EpisodeSeriesState {
  readonly status: string
  readonly series: EpisodeSeries | null | undefined
}

/** The events the series sends: EpisodeSeriesPresenter's handle methods, or a test's fake. */
export interface EpisodeSeriesEvents {
  handleEpisodeClick(episodeNumber: number): void
  handleContinueClick(): void
  /** The way back of the series in a screen of its own. */
  handleBack(): void
  /** The close button of the series beside the Episodes list. */
  handleClose(): void
  handleRetry(): void
}

/** The series card of a book's page: status is "hidden", "loading" or "loaded". */
export interface BookEpisodesSectionState {
  readonly status: string
  readonly episodeCount: number
  readonly listenedCount: number
  readonly percent: number
  readonly continueAction: SeriesContinue | null | undefined
}

/** The events the card sends: BookEpisodesSectionPresenter's handle methods, or a test's fake. */
export interface BookEpisodesSectionEvents {
  handleCardClick(): void
  handleContinueClick(): void
}

/**
 * The episode playing, for the mini player over every screen (JsEpisodeMiniPlayer): status is "loading", "playing",
 * "paused", "ended" or "failed", remainingText a clock text ("12:05"), artworkUrl null until the episode's files load.
 */
export interface EpisodeMiniPlayer {
  readonly bookId: string
  readonly episodeNumber: number
  readonly title: string
  readonly seriesTitle: string
  readonly artworkUrl: string | null | undefined
  readonly status: string
  readonly progress: number
  readonly remainingText: string
}

/** The keys EpisodeMiniPlayerPresenter.handleEvent reads. */
export type EpisodeMiniPlayerEventKey = 'open' | 'play_pause' | 'skip_forward' | 'close'
