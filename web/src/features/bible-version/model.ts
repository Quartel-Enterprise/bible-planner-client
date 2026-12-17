/*
 * The shapes of the shared library's Bible version types that the screen reads (JsBibleVersionsState and the rest of
 * BibleVersionPresenter.kt), so the components take plain objects in tests and the real classes in the app.
 */

export interface BibleVersion {
  readonly id: string
  readonly name: string
  readonly isSelected: boolean
  readonly hasPendingUpdate: boolean
  /** "not_started", "downloading", "paused" or "downloaded". */
  readonly downloadStatus: string
  /** The download's share, from 0 to 1. */
  readonly progress: number
  /** The share as the apps write the percentage ("42.5"), empty unless in progress. */
  readonly progressText: string
  readonly sizeInBytes: number | null | undefined
  /** The downloaded part of sizeInBytes, null unless in progress with a size. */
  readonly downloadedBytes: number | null | undefined
}

export interface BibleVersionGroup {
  /** The Language's locale tag ("en", "pt-BR", "es"). */
  readonly language: string
  readonly versions: readonly BibleVersion[]
}

export interface BibleVersionsState {
  /** "loading", "error" or "success". */
  readonly status: string
  /** Only the versions the search and the filters keep; empty while loading, on an error or when nothing matches. */
  readonly groups: readonly BibleVersionGroup[]
  readonly searchQuery: string
  /** Every language there is a version of, as locale tags, the app's language first. */
  readonly languageOptions: readonly string[]
  /** The language filter's locale tag, null while every language shows. */
  readonly selectedLanguage: string | null | undefined
  readonly isDownloadedOnly: boolean
  /** Whether a filter (not the search) hides versions, which the filter button shows. */
  readonly isFiltering: boolean
  /** Nothing matches the search and the filters, so the screen offers to clear them. */
  readonly hasNoResults: boolean
}

/** The events the screen sends: BibleVersionPresenter's handle methods, or a test's fake. */
export interface BibleVersionEvents {
  handleSelect(versionId: string): void
  handleDownload(versionId: string): void
  handlePause(versionId: string): void
  handleResume(versionId: string): void
  handleUpdate(versionId: string): void
  handleDelete(versionId: string): void
  handleSearchQueryChange(query: string): void
  /** languageTag is one of languageOptions, or null for every language. */
  handleLanguageFilterSelect(languageTag: string | null): void
  handleDownloadedFilterToggle(): void
  handleClearFilters(): void
  handleRetry(): void
  handleDismiss(): void
}
