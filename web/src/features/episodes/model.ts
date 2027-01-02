/*
 * The shapes of the shared library's episodes types that the screens read (JsEpisodesState, JsEpisodeSeriesState,
 * JsBookEpisodesSectionState, JsEpisodePlayerState and the rest of EpisodesPresenter.kt, EpisodeSeriesPresenter.kt,
 * BookEpisodesSectionPresenter.kt and EpisodePlayerJsTypes.kt), so the components take plain objects in tests and the
 * real classes in the app.
 */

import type {
  ReferenceNotice,
  SearchCorrection,
  VoiceSearchEvents,
  VoiceSearchState,
} from '@/components/search/model'
import type { ListFilterOption } from '@/components/search/ListMenus'

/** A thumbs up or down on an episode, as the presenter names it. */
export type EpisodeVote = 'like' | 'dislike'

/** The id of the open series' title, which names the panel the main screen draws it in. One series shows at a time. */
export const SERIES_TITLE_ID = 'open-series-title'

/** The Pro episode the series heard last goes on with, listed under the one the person can play. */
export interface EpisodesProContinuation {
  readonly bookName: string
  readonly episodeNumber: number
  readonly title: string
}

/**
 * The episode the first card plays; kind is "continue", "start" or "listen_again", and reason, which titles the card,
 * "continue", "start", "reading_plan", "up_next" or "listen_again".
 */
export interface EpisodesContinue {
  readonly bookId: string
  readonly bookName: string
  readonly episodeNumber: number
  readonly title: string
  /** The episode's thumbnail in the language it plays; absent keeps the generic tile. */
  readonly thumbnailUrl: string | null | undefined
  readonly progressPercent: number
  readonly durationMinutes: number
  readonly kind: string
  readonly reason: string
  /** False until something was heard, while the card comes with a line on what the episodes are. */
  readonly isTabIntroduced: boolean
  /** A free episode, for someone without Pro. */
  readonly isFree: boolean
  readonly isLocked: boolean
  readonly isFinished: boolean
  readonly proContinuation: EpisodesProContinuation | null | undefined
}

/** A book's series on the Episodes tab: percent is the whole share listened. */
export interface EpisodeBook {
  readonly bookId: string
  readonly name: string
  /** The series' cover, its first episode's thumbnail. */
  readonly coverUrl: string | null | undefined
  readonly listenedCount: number
  readonly episodeCount: number
  readonly percent: number
  /** Whether every published episode was heard to the end. */
  readonly isCompleted: boolean
  /** The book's series isn't published yet: no progress, nothing to open. */
  readonly isComingSoon: boolean
  /** "free_introduction", "pro" or "included" until something of the series is heard, then null. */
  readonly unstartedAccess: string | null | undefined
}

/** A book group of the tab: key is the BookGroup key ("pentateuch"), which loadBookTitles() names. */
export interface EpisodeBookGroup {
  readonly key: string
  readonly books: readonly EpisodeBook[]
}

/** An episode a Bible reference in the search points at ("genesis 3"), with its book. */
export interface EpisodeSearchEpisode {
  readonly bookId: string
  readonly bookName: string
  readonly row: EpisodeRow
}

/**
 * The tab: status is "loading", "failed", "app_check_failed" (App Check refused the app) or "loaded", and the rest is
 * only filled while it is "loaded".
 */
export interface EpisodesState extends VoiceSearchState {
  readonly status: string
  /** The connection's problem behind a failure, null for another reason. */
  readonly failureCause?: string | null
  readonly searchQuery: string
  /** null while searching, and when there is nothing to continue. */
  readonly continueListening: EpisodesContinue | null | undefined
  readonly groups: readonly EpisodeBookGroup[]
  /** The episodes a reference in the search points at, listed above the series. */
  readonly searchEpisodes: readonly EpisodeSearchEpisode[]
  /** The search names a chapter or verse its book doesn't have. */
  readonly searchNotice: ReferenceNotice | null | undefined
  /** Nothing matched the search as typed, so the series shown are the closest name's. */
  readonly searchCorrection: SearchCorrection | null | undefined
  readonly isSearchEmpty: boolean
  /** The filters, with no search, leave no series. */
  readonly isFilterEmpty: boolean
  /** "alphabetical_ascending" or "alphabetical_descending"; null keeps the Bible's groups. */
  readonly sortOrder: string | null | undefined
  /** The series by name while a sortOrder is on, in place of the groups, which are then empty. */
  readonly sortedBooks: readonly EpisodeBook[]
  /** The filter menu's options; "downloaded" only where episodes can be downloaded. */
  readonly filters: readonly ListFilterOption[]
  /** Whether some series couldn't load beside the ones that did. */
  readonly hasFailedSeries: boolean
  /** Whether a cover may move, reduced motion aside; false keeps the picture at coverUrl. */
  readonly areCoverAnimationsEnabled: boolean
}

/** The events the tab sends: EpisodesPresenter's handle methods, or a test's fake. */
export interface EpisodesEvents extends VoiceSearchEvents {
  handleSearchQueryChange(query: string): void
  handleSearchClear(): void
  /** False when the suggestion is no longer current and was ignored. */
  handleSearchSuggestionClick(bookId: string): boolean
  /** Plays an episode a reference in the search points at. */
  handleSearchEpisodeClick(bookId: string, episodeNumber: number): void
  /** Enter in the search field: plays the first episode a reference points at. */
  handleSearchSubmit(): void
  /** openBookId is the series open beside the list, which the ViewModel closes before opening another. */
  handleBookClick(bookId: string, openBookId: string | null): void
  handleContinueClick(): void
  /** The Pro episode under the card, which opens the paywall. */
  handleProContinuationClick(): void
  handleRetryClick(): void
  /** A second pick of the selected order clears it, back to the Bible's order. */
  handleSortOrderSelect(sortOrder: string): void
  handleSortMenuOpenChange(isOpen: boolean): void
  handleFilterToggle(filter: string): void
  handleFilterMenuOpenChange(isOpen: boolean): void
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
  readonly thumbnailUrl: string | null | undefined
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
  readonly coverUrl: string | null | undefined
  /** Whether a cover may move, reduced motion aside; false keeps the picture at coverUrl. */
  readonly areCoverAnimationsEnabled: boolean
  readonly listenedCount: number
  readonly episodeCount: number
  readonly percent: number
  readonly isCompleted: boolean
  /** The episode count to celebrate, until the screen reports the person closed it. */
  readonly pendingCelebrationEpisodeCount: number | null | undefined
  readonly continueAction: SeriesContinue | null | undefined
  readonly parts: readonly EpisodePart[]
}

/**
 * A series: status is "loading", "loaded", "not_published", "failed" or "app_check_failed" (App Check refused the app),
 * and series is set while it is "loaded".
 */
export interface EpisodeSeriesState {
  readonly status: string
  /** The connection's problem behind a failure, null for another reason. */
  readonly failureCause?: string | null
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
  /** Marks the episode as listened, or as not listened (every language, back to the start). */
  handleListenedToggle(episodeNumber: number, isListened: boolean): void
  /** Sent once the person closes the series' celebration. */
  handleSeriesCompletedShown(episodeCount: number): void
}

/** The series card of a book's page: status is "hidden", "loading", "coming_soon" or "loaded". */
export interface BookEpisodesSectionState {
  readonly status: string
  /** Set while it is "loaded", as the rest. */
  readonly bookId: string | null | undefined
  readonly coverUrl: string | null | undefined
  /** Whether a cover may move, reduced motion aside; false keeps the picture at coverUrl. */
  readonly areCoverAnimationsEnabled: boolean
  readonly episodeCount: number
  readonly listenedCount: number
  readonly percent: number
  readonly isCompleted: boolean
  readonly continueAction: SeriesContinue | null | undefined
  /** The tap on the continue button waits for the store to say who is Pro. */
  readonly isContinueLoading: boolean
}

/** The events the card sends: BookEpisodesSectionPresenter's handle methods, or a test's fake. */
export interface BookEpisodesSectionEvents {
  handleCardClick(): void
  handleContinueClick(): void
}

/**
 * The episode playing, for the mini player over every screen (JsEpisodeMiniPlayer): status is "loading", "playing",
 * "paused", "ended" or "failed", scenes the stage's pictures on at the position, empty until the episode's files load
 * and with "Audio only" on.
 */
export interface EpisodeMiniPlayer {
  readonly bookId: string
  readonly episodeNumber: number
  readonly title: string
  readonly seriesTitle: string
  readonly scenes: readonly EpisodeScene[]
  /** "Audio only": the card shows the cover the stage does, in place of the scenes. */
  readonly isAudioOnly: boolean
  /** The playing episode's picture: the lists' drawing, or else its painted thumbnail; null until its files load. */
  readonly thumbnailUrl: string | null | undefined
  readonly status: string
  /** null while the episode can't load. */
  readonly progress: number | null | undefined
}

/** A corner of the room the mini player's video may use; start and end follow the language's direction. */
export type EpisodeMiniPlayerCorner = 'top_start' | 'top_end' | 'bottom_start' | 'bottom_end'

/** Where the mini player's video rests: a corner, or docked at that corner's side as a small tab. */
export interface EpisodeMiniPlayerPlacement {
  readonly corner: EpisodeMiniPlayerCorner
  readonly isDocked: boolean
}

/** A drag of the video let go, in CSS pixels within the room it may use (EpisodeMiniPlayerPresenter.handleDragEnd). */
export interface EpisodeMiniPlayerDrag {
  readonly centerX: number
  readonly centerY: number
  readonly velocityX: number
  readonly velocityY: number
  readonly areaWidth: number
  readonly areaHeight: number
  readonly videoWidth: number
  readonly isRightToLeft: boolean
}

/** The keys EpisodeMiniPlayerPresenter.handleEvent reads. */
export type EpisodeMiniPlayerEventKey = 'open' | 'play_pause' | 'unmute' | 'close' | 'undock'

/** A scene of the stage: motion is "zoom_in", "zoom_out" or "pan", progress runs from 0 to 1 across it. */
export interface EpisodeScene {
  readonly imageUrl: string
  /** The picture's URL without its short-lived grant, so a renewed grant keeps the picture it already shows. */
  readonly imageCacheKey: string
  readonly motion: string
  readonly fromSeconds: number
  readonly progress: number
}

export interface EpisodeListItem {
  readonly text: string
  readonly caption: string | null | undefined
}

export interface EpisodeGridCell {
  readonly kicker: string | null | undefined
  readonly text: string
}

export interface EpisodeGridRow {
  readonly label: string | null | undefined
  readonly cells: readonly EpisodeGridCell[]
}

/**
 * What the timeline shows over the scene: kind is "title" (kicker, title, reference), "quote" (text, reference), "grid"
 * (rows, highlightedColumns), "list" (heading, items) or "end_card" (title, subtitle). rows and items hold only the ones
 * already shown.
 */
export interface EpisodeElement {
  readonly kind: string
  readonly fromSeconds: number
  readonly kicker: string | null | undefined
  readonly title: string | null | undefined
  readonly text: string | null | undefined
  readonly reference: string | null | undefined
  readonly subtitle: string | null | undefined
  readonly heading: string | null | undefined
  readonly items: readonly EpisodeListItem[]
  readonly rows: readonly EpisodeGridRow[]
  readonly highlightedColumns: readonly number[]
}

export interface EpisodeFrame {
  readonly scenes: readonly EpisodeScene[]
  readonly elements: readonly EpisodeElement[]
}

export interface EpisodeSubtitle {
  readonly text: string
  /** Set only when the person asked to see who speaks. */
  readonly speakerName: string | null | undefined
}

/** A row of "In this episode": a named part of the episode, from its line's start until the next part starts. */
export interface EpisodeTimelinePart {
  readonly lineNumber: number
  readonly title: string
  readonly startSeconds: number
}

export interface EpisodeTranscriptLine {
  readonly number: number
  readonly speakerId: string
  readonly speakerName: string
  readonly startSeconds: number
  readonly text: string
}

/** The next episode of the series; a locked one offers Pro instead of playing. */
export interface EpisodeNext {
  readonly number: number
  readonly title: string
  readonly firstChapter: number | null | undefined
  readonly lastChapter: number | null | undefined
  readonly durationMinutes: number
  readonly isLocked: boolean
}

/**
 * The loaded player. status is "loading", "playing", "paused", "ended" or "failed", failure the reason of a failure in
 * lower case ("no_connection"), openSheet "settings", "audio_language", "speed", "sleep_timer" or "shortcuts",
 * language and languages locale tags, and the times are seconds.
 */
export interface EpisodePlayer {
  readonly bookId: string
  readonly bookName: string
  readonly episodeNumber: number
  readonly episodeCount: number | null | undefined
  /** How many of the series' episodes are completed; null until the series loads. */
  readonly finishedCount: number | null | undefined
  readonly title: string
  readonly firstChapter: number | null | undefined
  readonly lastChapter: number | null | undefined
  readonly status: string
  readonly failure: string | null | undefined
  readonly positionSeconds: number
  readonly durationSeconds: number
  /** "Audio only": the episode plays without its video stage. */
  readonly isAudioOnly: boolean
  readonly isTranscriptOpen: boolean
  /** null until the episode's files load. */
  readonly frame: EpisodeFrame | null | undefined
  readonly subtitle: EpisodeSubtitle | null | undefined
  /** The speaker indicator in the corner of the video; null while isSpeakerNameShown is off. */
  readonly speakerName: string | null | undefined
  readonly transcript: readonly EpisodeTranscriptLine[]
  readonly currentLineNumber: number | null | undefined
  /** The episode's named parts, empty when its file names none. */
  readonly timelineParts: readonly EpisodeTimelinePart[]
  /** The part playing, an index into timelineParts; null before the first one starts. */
  readonly currentTimelinePartIndex: number | null | undefined
  readonly isSubtitlesEnabled: boolean
  readonly isSpeakerNameShown: boolean
  /** Autoplay, the switch over the video, kept on the device; off, an episode that ends shows the next one without the countdown. */
  readonly isAutoPlayNextEnabled: boolean
  /** The theater mode, kept on the device: the video over the full width where the page has two columns. */
  readonly isTheaterModeEnabled: boolean
  readonly language: string
  readonly languages: readonly string[]
  readonly speed: number
  readonly speedPresets: readonly number[]
  readonly speedMin: number
  readonly speedMax: number
  readonly speedStep: number
  /** The speeds − and + send, null at either end of speedMin to speedMax. */
  readonly speedSlower: number | null | undefined
  readonly speedFaster: number | null | undefined
  /** A ListeningSleepTimerOption's key ("fifteen_minutes"). */
  readonly sleepTimerOption: string
  readonly sleepTimerOptions: readonly string[]
  readonly sleepTimerRemainingSeconds: number | null | undefined
  readonly openSheet: string | null | undefined
  readonly nextEpisode: EpisodeNext | null | undefined
  /** False on the series' first episode, where the stage's previous button greys out. */
  readonly hasPreviousEpisode: boolean
  /** The whole series, empty until it loads; the row whose number is episodeNumber is the episode on screen. */
  readonly episodes: readonly EpisodeRow[]
  /** Whether the episode on screen is completed. */
  readonly isFinished: boolean
  /** The person's thumbs on the episode on screen ("like" or "dislike"); null with none, signed out, or not known yet. */
  readonly vote: string | null | undefined
  /** Counts down to the next episode once this one ends; null when none plays on by itself. */
  readonly countdownSeconds: number | null | undefined
  /** The episode's link in the app's language, and the same link starting at the position (null at the start). */
  readonly shareLink: string
  readonly shareLinkAtPosition: string | null | undefined
  /** The episode count to celebrate once this episode completed the series, until the person closes it. */
  readonly pendingCelebrationEpisodeCount: number | null | undefined
  /** Every shortcut of the player with its keys; the page picks the ones its layout can do. The same array on each tick. */
  readonly shortcuts: readonly EpisodePlayerShortcut[]
  /** The key being changed in the shortcuts' list; null while none is. */
  readonly shortcutEdit: EpisodePlayerShortcutEdit | null | undefined
  /** Whether any shortcut has other keys than its default ones. */
  readonly isAnyShortcutChanged: boolean
}

/**
 * A shortcut: shortcut is an EpisodePlayerShortcutKey, group "playback" or "picture_and_sound", and keys are named by the
 * character they type ("k", "shift+n", "?") or, for one that types nothing, by its name ("space", "left").
 * skippedSeconds is how far the key skips, back when negative, or null for a key that doesn't. isEditable is whether the
 * person can change its keys, and emptySlotCount how many of them another shortcut took.
 */
export interface EpisodePlayerShortcut {
  readonly shortcut: string
  readonly group: string
  readonly keys: readonly string[]
  readonly skippedSeconds?: number | null
  readonly isEditable: boolean
  readonly emptySlotCount: number
}

/**
 * The key being changed, null for an empty slot of the shortcut. refusal is why the last key pressed wasn't taken:
 * "unsupported", "reserved" or "conflict", the last two with that key and the last with the shortcut that has it.
 */
export interface EpisodePlayerShortcutEdit {
  readonly shortcut: string
  readonly key: string | null | undefined
  readonly refusal: string | null | undefined
  readonly refusedKey: string | null | undefined
  readonly conflictingShortcut: string | null | undefined
}

/** The episode no longer plays; title is null until its series loads. */
export interface EpisodePlayerStopped {
  readonly bookName: string
  readonly episodeNumber: number
  readonly title: string | null | undefined
}

/** The player: status is "loading", "stopped" or "loaded", with stopped or player set for that status. */
export interface EpisodePlayerState {
  readonly status: string
  readonly stopped: EpisodePlayerStopped | null | undefined
  readonly player: EpisodePlayer | null | undefined
}

/** Where a speed change came from, as EpisodeSpeedChangeSource's keys. */
export type EpisodeSpeedChangeSource = 'preset' | 'step' | 'slider'

/** The player's sheets, as EpisodePlayerSheet's keys: the gear's settings, the choices it opens, and the list of keys. */
export type EpisodePlayerSheetKey = 'settings' | 'audio_language' | 'speed' | 'sleep_timer' | 'shortcuts'

/** How a link left the page and where from, as EpisodeLinkShareMethod's and EpisodeLinkShareSource's values. */
export type EpisodeLinkShareMethod = 'share_sheet' | 'copy'
export type EpisodeLinkShareSource = 'share_button' | 'share_popover' | 'context_menu'

/** The buttons of the player's Picture-in-Picture window, as EpisodePictureInPictureControl's keys. */
export type EpisodePictureInPictureControl = 'play_pause' | 'skip_backward' | 'skip_forward' | 'next'

/** The events the player sends: EpisodePlayerPresenter's handle methods, or a test's fake. */
export interface EpisodePlayerEvents {
  handlePlayPauseClick(): void
  handleSkipForwardClick(): void
  handleSkipBackwardClick(): void
  handleSeek(positionSeconds: number): void
  /** A key: the page does the full screen, the mini player and the volume itself, and the shared player all the rest. */
  handleShortcutPress(shortcut: string, isRepeat: boolean): void
  /** A digit's key: percent from 0 to 90. */
  handleShortcutPercentPress(percent: number): void
  /** A key of the shortcuts' list to change; null for an empty slot. */
  handleShortcutKeyClick(shortcut: string, key: string | null): void
  /** The key pressed for the one being changed; null for one the player can't use. */
  handleShortcutNewKeyPress(key: string | null): void
  /** Takes the key from the shortcut it conflicts with. */
  handleShortcutReplaceClick(): void
  handleShortcutEditCancelClick(): void
  handleShortcutsRestoreClick(): void
  handleTranscriptLineClick(lineNumber: number): void
  /** A part of "In this episode": it plays from the start of its line. */
  handleTimelinePartClick(lineNumber: number): void
  /** "In this episode" was opened or closed; it only counts the tap. */
  handleTimelinePartsToggle(isExpanded: boolean): void
  handleRetryClick(): void
  handleReplayClick(): void
  handleAudioOnlyToggle(isEnabled: boolean): void
  handleTranscriptOpen(): void
  handleTranscriptClose(): void
  handleAutoPlayNextToggle(isEnabled: boolean): void
  handleTheaterModeToggle(isEnabled: boolean): void
  /** Only report the volume let go and the mute: the page keeps them itself (episodeVolume.ts). */
  handleVolumeChange(percent: number): void
  handleMuteToggle(isMuted: boolean): void
  /** A row of the series in the player: it plays there, or opens the paywall when locked. */
  handleEpisodeRowClick(episodeNumber: number): void
  /** isFinished is what the episode is marked as. */
  handleFinishedToggle(episodeNumber: number, isFinished: boolean): void
  /** The thumb tapped; tapping the chosen one again clears the vote, and signed out it opens the login. */
  handleVoteClick(vote: EpisodeVote): void
  /** Reports a share the page did itself: method "share_sheet" or "copy", source where it was shared from. */
  handleLinkShare(episodeNumber: number, method: EpisodeLinkShareMethod, source: EpisodeLinkShareSource, hasStartTime: boolean): void
  handleSheetOpen(sheet: EpisodePlayerSheetKey): void
  handleSheetDismiss(): void
  handleSubtitlesToggle(isEnabled: boolean): void
  handleSpeakerNameToggle(isEnabled: boolean): void
  /** A locale tag from the player's languages. */
  handleLanguageClick(locale: string): void
  /** source is "preset", "step" or "slider"; the slider sends it once the drag ends. */
  handleSpeedChange(speed: number, source: EpisodeSpeedChangeSource): void
  handleSleepTimerClick(option: string): void
  handleNextEpisodeClick(): void
  handlePreviousEpisodeClick(): void
  handleCountdownCancelClick(): void
  /** Sent once the person closes the series' celebration; the next episode's countdown waits for it. */
  handleSeriesCompletedShown(episodeCount: number): void
  handleReferenceClick(reference: string): void
  handleCloseClick(): void
  /** Whether the player is the screen on top, which the root's episode mini player steps aside for. */
  handleShownChange(isShown: boolean): void
  /** Whether the stage is seen, in the page or in its window; a hidden tab plays the audio on but draws no stage. */
  handleVisibleChange(isVisible: boolean): void
  /** The Picture-in-Picture window opened. */
  handlePictureInPictureEnter(): void
  handlePictureInPictureControlClick(control: EpisodePictureInPictureControl): void
}

/** Whether a tab's or a series' status is a failure to load, which EpisodesFailed draws. */
export function isFailedStatus(status: string | undefined): boolean {
  return status === 'failed' || isAppCheckFailedStatus(status)
}

/** Whether the failure is App Check refusing the app, which has its own message. */
export function isAppCheckFailedStatus(status: string | undefined): boolean {
  return status === 'app_check_failed'
}
