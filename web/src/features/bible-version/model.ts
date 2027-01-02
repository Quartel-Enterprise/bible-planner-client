/*
 * The shapes of the shared library's Bible version types that the screen reads (JsBibleVersionsState and the rest of
 * BibleVersionPresenter.kt), so the components take plain objects in tests and the real classes in the app.
 */

import type { SyncEvents } from '@/components/SyncToggle'
import type { ListFilterOption } from '@/components/search/ListMenus'
import type { SearchCorrection } from '@/components/search/model'

export interface BibleVersion {
  readonly id: string
  readonly name: string
  readonly isSelected: boolean
  /** Picked on another device of the account; it becomes the selected one once it is downloaded here. */
  readonly isWaitingForDownload: boolean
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
  /** The connection's problem behind an error, null for another reason. */
  readonly failureCause?: string | null
  /** Only the versions the search and the filters keep; empty while loading, on an error or when nothing matches. */
  readonly groups: readonly BibleVersionGroup[]
  readonly searchQuery: string
  /** Set when nothing matched the search as typed: the versions shown are those of the closest name. */
  readonly searchCorrection: SearchCorrection | null | undefined
  /**
   * "downloaded" (group "downloads"), then a locale tag for every language there is a version of (group "language"),
   * the app's language first.
   */
  readonly filterOptions: readonly ListFilterOption[]
  /** Whether a filter (not the search) hides versions, which the filter button shows. */
  readonly isFiltering: boolean
  /** Nothing matches the search and the filters, so the screen offers to clear them. */
  readonly hasNoResults: boolean
  /** Whether the version picked here is the one of the account's other devices too. */
  readonly isSyncEnabled: boolean
  readonly isLoggedIn: boolean
}

/** The events the screen sends: BibleVersionPresenter's handle methods, or a test's fake. */
export interface BibleVersionEvents extends SyncEvents {
  handleSelect(versionId: string): void
  handleDownload(versionId: string): void
  handlePause(versionId: string): void
  handleResume(versionId: string): void
  handleUpdate(versionId: string): void
  handleDelete(versionId: string): void
  handleSearchQueryChange(query: string): void
  /** Puts a "Did you mean" version's name in the search; false when it is no longer on screen. */
  handleSearchSuggestionClick(versionId: string): boolean
  /** filter is one of filterOptions' types. */
  handleFilterToggle(filter: string): void
  handleFilterMenuOpenChange(isOpen: boolean): void
  handleClearFilters(): void
  handleRetry(): void
  handleDismiss(): void
}
