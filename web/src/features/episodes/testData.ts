import { vi } from 'vitest'

import type { BookTitles } from '@/bridge/useBookTitles'
import type {
  BookEpisodesSectionEvents,
  BookEpisodesSectionState,
  EpisodeBook,
  EpisodePart,
  EpisodeRow,
  EpisodesContinue,
  EpisodeSeries,
  EpisodeSeriesEvents,
  EpisodeSeriesState,
  EpisodesEvents,
  EpisodesState,
  EpisodeElement,
  EpisodeNext,
  EpisodePlayer,
  EpisodePlayerEvents,
  EpisodeLinkShareMethod,
  EpisodeVote,
  EpisodeLinkShareSource,
  EpisodePictureInPictureControl,
  EpisodePlayerSheetKey,
  EpisodePlayerShortcut,
  EpisodeSpeedChangeSource,
  EpisodePlayerState,
  EpisodeScene,
} from './model'

/** Builders of the presenters' plain values, so each test states only what it is about. */

export function aBook(overrides: Partial<EpisodeBook> = {}): EpisodeBook {
  return { bookId: 'GEN', name: 'Genesis', coverUrl: null, listenedCount: 3, episodeCount: 12, percent: 25, isCompleted: false, isComingSoon: false, unstartedAccess: null, ...overrides }
}

export function aContinue(overrides: Partial<EpisodesContinue> = {}): EpisodesContinue {
  return {
    bookId: 'GEN',
    bookName: 'Genesis',
    thumbnailUrl: null,
    episodeNumber: 4,
    title: 'The flood',
    progressPercent: 40,
    durationMinutes: 14,
    kind: 'continue',
    reason: 'continue',
    isTabIntroduced: true,
    isFree: false,
    isLocked: false,
    isFinished: false,
    proContinuation: null,
    ...overrides,
  }
}

export function anEpisodesState(overrides: Partial<EpisodesState> = {}): EpisodesState {
  return {
    status: 'loaded',
    searchQuery: '',
    continueListening: aContinue(),
    groups: [
      { key: 'pentateuch', books: [aBook(), aBook({ bookId: 'EXO', name: 'Exodus', listenedCount: 0, percent: 0 })] },
      { key: 'gospels', books: [aBook({ bookId: 'JHN', name: 'John', listenedCount: 10, episodeCount: 10, percent: 100, isCompleted: true })] },
    ],
    searchEpisodes: [],
    searchNotice: null,
    searchCorrection: null,
    isSearchEmpty: false,
    isFilterEmpty: false,
    sortOrder: null,
    sortedBooks: [],
    filters: [
      { type: 'old_testament', isSelected: false, group: 'testament' },
      { type: 'new_testament', isSelected: false, group: 'testament' },
      { type: 'not_started', isSelected: false, group: 'progress' },
      { type: 'in_progress', isSelected: false, group: 'progress' },
      { type: 'completed', isSelected: false, group: 'progress' },
      { type: 'downloaded', isSelected: false, group: 'downloads' },
    ],
    hasFailedSeries: false,
    areCoverAnimationsEnabled: false,
    voiceSearch: 'hidden',
    voiceTranscript: '',
    microphonePicker: null,
    ...overrides,
  }
}

export const titles: BookTitles = {
  groups: new Map([
    ['pentateuch', 'Pentateuch'],
    ['gospels', 'Gospels'],
  ]),
  testaments: new Map(),
}

export function fakeEpisodesEvents() {
  return {
    handleSearchQueryChange: vi.fn<(query: string) => void>(),
    handleSearchClear: vi.fn<() => void>(),
    handleBookClick: vi.fn<(bookId: string, openBookId: string | null) => void>(),
    handleContinueClick: vi.fn<() => void>(),
    handleProContinuationClick: vi.fn<() => void>(),
    handleRetryClick: vi.fn<() => void>(),
    handleSortOrderSelect: vi.fn<(sortOrder: string) => void>(),
    handleSortMenuOpenChange: vi.fn<(isOpen: boolean) => void>(),
    handleFilterToggle: vi.fn<(filter: string) => void>(),
    handleFilterMenuOpenChange: vi.fn<(isOpen: boolean) => void>(),
    handleSearchSuggestionClick: vi.fn<(bookId: string) => boolean>(() => true),
    handleSearchEpisodeClick: vi.fn<(bookId: string, episodeNumber: number) => void>(),
    handleSearchSubmit: vi.fn<() => void>(),
    handleVoiceSearchClick: vi.fn<() => void>(),
    handleVoiceSearchRetry: vi.fn<() => void>(),
    handleVoiceSearchCancel: vi.fn<() => void>(),
    handleMicrophoneDeniedDismiss: vi.fn<() => void>(),
    handleMicrophoneSelect: vi.fn<(microphoneId: string) => void>(),
    handleMicrophoneMenuOpenChange: vi.fn<(isOpen: boolean) => void>(),
  } satisfies EpisodesEvents
}

export function aRow(overrides: Partial<EpisodeRow> = {}): EpisodeRow {
  return {
    number: 1,
    title: 'In the beginning',
    thumbnailUrl: null,
    firstChapter: 1,
    lastChapter: 2,
    durationMinutes: 12,
    progressPercent: 0,
    isFinished: false,
    isLocked: false,
    playback: 'none',
    ...overrides,
  }
}

export function aPart(overrides: Partial<EpisodePart> = {}): EpisodePart {
  return { titleKind: 'named', title: 'The beginnings', firstEpisode: null, lastEpisode: null, rows: [aRow()], ...overrides }
}

export function aSeries(overrides: Partial<EpisodeSeries> = {}): EpisodeSeries {
  return {
    bookId: 'GEN',
    bookName: 'Genesis',
    coverUrl: null,
    areCoverAnimationsEnabled: false,
    listenedCount: 3,
    episodeCount: 12,
    percent: 25,
    isCompleted: false,
    pendingCelebrationEpisodeCount: null,
    continueAction: { episodeNumber: 4, kind: 'continue' },
    parts: [
      aPart({ titleKind: 'introduction', title: null, rows: [aRow({ number: 1, title: 'Before we start', firstChapter: null, lastChapter: null })] }),
      aPart({
        rows: [
          aRow({ number: 2, title: 'Creation', isFinished: true }),
          aRow({ number: 3, title: 'The fall', firstChapter: 3, lastChapter: 3, playback: 'playing', progressPercent: 30 }),
          aRow({ number: 4, title: 'The flood', isLocked: true, isFinished: true }),
        ],
      }),
    ],
    ...overrides,
  }
}

export function aSeriesState(series: EpisodeSeries | null = aSeries()): EpisodeSeriesState {
  return { status: series ? 'loaded' : 'loading', series }
}

export function fakeSeriesEvents() {
  return {
    handleEpisodeClick: vi.fn<(episodeNumber: number) => void>(),
    handleContinueClick: vi.fn<() => void>(),
    handleBack: vi.fn<() => void>(),
    handleClose: vi.fn<() => void>(),
    handleRetry: vi.fn<() => void>(),
    handleListenedToggle: vi.fn<(episodeNumber: number, isListened: boolean) => void>(),
    handleSeriesCompletedShown: vi.fn<(episodeCount: number) => void>(),
  } satisfies EpisodeSeriesEvents
}

export function aSectionState(overrides: Partial<BookEpisodesSectionState> = {}): BookEpisodesSectionState {
  return {
    status: 'loaded',
    bookId: 'GEN',
    coverUrl: null,
    areCoverAnimationsEnabled: false,
    episodeCount: 12,
    listenedCount: 3,
    percent: 25,
    isCompleted: false,
    continueAction: { episodeNumber: 4, kind: 'continue' },
    isContinueLoading: false,
    ...overrides,
  }
}

export function fakeSectionEvents() {
  return {
    handleCardClick: vi.fn<() => void>(),
    handleContinueClick: vi.fn<() => void>(),
  } satisfies BookEpisodesSectionEvents
}

export function aScene(overrides: Partial<EpisodeScene> = {}): EpisodeScene {
  return {
    imageUrl: 'https://cdn.example/scenes/garden.jpg?grant=first',
    imageCacheKey: 'https://cdn.example/scenes/garden.jpg',
    motion: 'zoom_in',
    fromSeconds: 0,
    progress: 0.5,
    ...overrides,
  }
}

export function anElement(overrides: Partial<EpisodeElement> = {}): EpisodeElement {
  return {
    kind: 'title',
    fromSeconds: 0,
    kicker: null,
    title: null,
    text: null,
    reference: null,
    subtitle: null,
    heading: null,
    items: [],
    rows: [],
    highlightedColumns: [],
    ...overrides,
  }
}

export function aNext(overrides: Partial<EpisodeNext> = {}): EpisodeNext {
  return { number: 4, title: 'The flood', firstChapter: 6, lastChapter: 9, durationMinutes: 18, isLocked: false, ...overrides }
}

/** The shared EpisodePlayerShortcut's entries with their default keys, and the ones that can't change. */
const FIXED_SHORTCUTS = new Set(['seek_to_percent', 'volume_up', 'volume_down', 'shortcuts_list'])

const playerShortcuts: readonly EpisodePlayerShortcut[] = [
  { shortcut: 'play_pause', group: 'playback', keys: ['space', 'k'] },
  { shortcut: 'skip_backward_short', group: 'playback', keys: ['left'], skippedSeconds: -5 },
  { shortcut: 'skip_forward_short', group: 'playback', keys: ['right'], skippedSeconds: 5 },
  { shortcut: 'skip_backward', group: 'playback', keys: ['j'], skippedSeconds: -10 },
  { shortcut: 'skip_forward', group: 'playback', keys: ['l'], skippedSeconds: 10 },
  { shortcut: 'seek_to_start', group: 'playback', keys: ['home'] },
  { shortcut: 'seek_to_end', group: 'playback', keys: ['end'] },
  { shortcut: 'seek_to_percent', group: 'playback', keys: ['0', '1', '2', '3', '4', '5', '6', '7', '8', '9'] },
  { shortcut: 'slower', group: 'playback', keys: ['<'] },
  { shortcut: 'faster', group: 'playback', keys: ['>'] },
  { shortcut: 'previous_episode', group: 'playback', keys: ['shift+p'] },
  { shortcut: 'next_episode', group: 'playback', keys: ['shift+n'] },
  { shortcut: 'full_screen', group: 'picture_and_sound', keys: ['f'] },
  { shortcut: 'theater_mode', group: 'picture_and_sound', keys: ['t'] },
  { shortcut: 'minimize', group: 'picture_and_sound', keys: ['i'] },
  { shortcut: 'subtitles', group: 'picture_and_sound', keys: ['c'] },
  { shortcut: 'transcript', group: 'picture_and_sound', keys: ['r'] },
  { shortcut: 'mute', group: 'picture_and_sound', keys: ['m'] },
  { shortcut: 'volume_up', group: 'picture_and_sound', keys: ['up'] },
  { shortcut: 'volume_down', group: 'picture_and_sound', keys: ['down'] },
  { shortcut: 'shortcuts_list', group: 'picture_and_sound', keys: ['?'] },
].map((shortcut) => ({
  ...shortcut,
  isEditable: !FIXED_SHORTCUTS.has(shortcut.shortcut),
  emptySlotCount: 0,
}))

export function aPlayer(overrides: Partial<EpisodePlayer> = {}): EpisodePlayer {
  return {
    bookId: 'GEN',
    bookName: 'Genesis',
    episodeNumber: 3,
    episodeCount: 12,
    finishedCount: 2,
    title: 'The fall',
    firstChapter: 3,
    lastChapter: 3,
    status: 'playing',
    failure: null,
    positionSeconds: 65,
    durationSeconds: 600,
    isAudioOnly: false,
    isTranscriptOpen: false,
    frame: { scenes: [aScene()], elements: [] },
    subtitle: null,
    speakerName: null,
    transcript: [
      { number: 1, speakerId: 'guide', speakerName: 'Ana', startSeconds: 0, text: 'Welcome back.' },
      { number: 2, speakerId: 'curious', speakerName: 'Leo', startSeconds: 12, text: 'Where are we today?' },
      { number: 3, speakerId: 'guide', speakerName: 'Ana', startSeconds: 20, text: 'In the garden.' },
    ],
    currentLineNumber: 2,
    timelineParts: [
      { lineNumber: 1, title: 'Where to begin', startSeconds: 0 },
      { lineNumber: 2, title: 'The garden', startSeconds: 12 },
      { lineNumber: 3, title: 'What it means today', startSeconds: 20 },
    ],
    currentTimelinePartIndex: 1,
    isSubtitlesEnabled: true,
    isSpeakerNameShown: false,
    isAutoPlayNextEnabled: true,
    isTheaterModeEnabled: false,
    language: 'en',
    languages: ['en', 'pt-BR'],
    speed: 1,
    speedPresets: [0.75, 1, 1.25, 1.5, 1.75, 2],
    speedMin: 0.25,
    speedMax: 2,
    speedStep: 0.05,
    speedSlower: 0.95,
    speedFaster: 1.05,
    sleepTimerOption: 'off',
    sleepTimerOptions: ['off', 'fifteen_minutes', 'thirty_minutes', 'end_of_chapter'],
    sleepTimerRemainingSeconds: null,
    openSheet: null,
    nextEpisode: aNext(),
    hasPreviousEpisode: true,
    episodes: [],
    isFinished: false,
    countdownSeconds: null,
    shareLink: 'https://www.bibleplanner.app/e/genesis/1?lang=en',
    vote: null,
    shareLinkAtPosition: 'https://www.bibleplanner.app/e/genesis/1?t=65&lang=en',
    pendingCelebrationEpisodeCount: null,
    shortcuts: playerShortcuts,
    shortcutEdit: null,
    isAnyShortcutChanged: false,
    ...overrides,
  }
}

export function aPlayerState(player: EpisodePlayer = aPlayer()): EpisodePlayerState {
  return { status: 'loaded', stopped: null, player }
}

export function fakePlayerEvents() {
  return {
    handlePlayPauseClick: vi.fn<() => void>(),
    handleSkipForwardClick: vi.fn<() => void>(),
    handleSkipBackwardClick: vi.fn<() => void>(),
    handleSeek: vi.fn<(positionSeconds: number) => void>(),
    handleShortcutPress: vi.fn<(shortcut: string, isRepeat: boolean) => void>(),
    handleShortcutPercentPress: vi.fn<(percent: number) => void>(),
    handleShortcutKeyClick: vi.fn<(shortcut: string, key: string | null) => void>(),
    handleShortcutNewKeyPress: vi.fn<(key: string | null) => void>(),
    handleShortcutReplaceClick: vi.fn<() => void>(),
    handleShortcutEditCancelClick: vi.fn<() => void>(),
    handleShortcutsRestoreClick: vi.fn<() => void>(),
    handleTranscriptLineClick: vi.fn<(lineNumber: number) => void>(),
    handleTimelinePartClick: vi.fn<(lineNumber: number) => void>(),
    handleTimelinePartsToggle: vi.fn<(isExpanded: boolean) => void>(),
    handleRetryClick: vi.fn<() => void>(),
    handleReplayClick: vi.fn<() => void>(),
    handleAudioOnlyToggle: vi.fn<(isEnabled: boolean) => void>(),
    handleTranscriptOpen: vi.fn<() => void>(),
    handleTranscriptClose: vi.fn<() => void>(),
    handleAutoPlayNextToggle: vi.fn<(isEnabled: boolean) => void>(),
    handleTheaterModeToggle: vi.fn<(isEnabled: boolean) => void>(),
    handleVolumeChange: vi.fn<(percent: number) => void>(),
    handleMuteToggle: vi.fn<(isMuted: boolean) => void>(),
    handleEpisodeRowClick: vi.fn<(episodeNumber: number) => void>(),
    handleFinishedToggle: vi.fn<(episodeNumber: number, isFinished: boolean) => void>(),
    handleVoteClick: vi.fn<(vote: EpisodeVote) => void>(),
    handleLinkShare:
      vi.fn<
        (
          episodeNumber: number,
          method: EpisodeLinkShareMethod,
          source: EpisodeLinkShareSource,
          hasStartTime: boolean,
        ) => void
      >(),
    handleSheetOpen: vi.fn<(sheet: EpisodePlayerSheetKey) => void>(),
    handleSheetDismiss: vi.fn<() => void>(),
    handleSubtitlesToggle: vi.fn<(isEnabled: boolean) => void>(),
    handleSpeakerNameToggle: vi.fn<(isEnabled: boolean) => void>(),
    handleLanguageClick: vi.fn<(locale: string) => void>(),
    handleSpeedChange: vi.fn<(speed: number, source: EpisodeSpeedChangeSource) => void>(),
    handleSleepTimerClick: vi.fn<(option: string) => void>(),
    handleNextEpisodeClick: vi.fn<() => void>(),
    handlePreviousEpisodeClick: vi.fn<() => void>(),
    handleCountdownCancelClick: vi.fn<() => void>(),
    handleSeriesCompletedShown: vi.fn<(episodeCount: number) => void>(),
    handleReferenceClick: vi.fn<(reference: string) => void>(),
    handleCloseClick: vi.fn<() => void>(),
    handleShownChange: vi.fn<(isShown: boolean) => void>(),
    handleVisibleChange: vi.fn<(isVisible: boolean) => void>(),
    handlePictureInPictureEnter: vi.fn<() => void>(),
    handlePictureInPictureControlClick: vi.fn<(control: EpisodePictureInPictureControl) => void>(),
  } satisfies EpisodePlayerEvents
}
