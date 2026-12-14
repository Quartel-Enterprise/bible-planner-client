import { vi } from 'vitest'

import type {
  ListeningPlayer,
  ListeningPlayerEvents,
  ListeningPlayerState,
  MiniPlayerEventKey,
  ReadListeningEvents,
  ReadListeningState,
} from './model'

export function aPlayer(overrides: Partial<ListeningPlayer> = {}): ListeningPlayer {
  return {
    chapter: { bookId: 'GEN', chapterNumber: 1 },
    verseNumber: 2,
    verseText: 'The earth was without form.',
    wordTarget: null,
    wordStart: null,
    wordEnd: null,
    hasWordTimings: true,
    verseIndex: 1,
    verseCount: 31,
    status: 'playing',
    progress: 0.25,
    elapsedText: '1:05',
    remainingText: '3:15',
    totalText: '4:20',
    bibleVersionId: 'acf',
    versionAbbreviation: 'ACF',
    dayChapterCount: null,
    dayChapterIndex: null,
    lockedChapter: null,
    ...overrides,
  }
}

export function aListeningState(overrides: Partial<ReadListeningState> = {}): ReadListeningState {
  const state = { isAvailable: true, player: null, finishOffer: null, ...overrides }
  // Why: the reader draws the mini player of a chapter holding the audio unless a test says an episode holds it.
  return { ...state, miniPlayer: 'miniPlayer' in overrides ? overrides.miniPlayer : state.player }
}

export function aPlayerState(overrides: Partial<ListeningPlayerState> = {}): ListeningPlayerState {
  return {
    player: aPlayer(),
    previousChapter: null,
    nextChapter: { bookId: 'GEN', chapterNumber: 2 },
    speed: 1,
    speedOptions: [0.75, 1, 1.25, 1.5, 2],
    sleepTimerOption: 'off',
    sleepTimerOptions: ['off', 'fifteen_minutes', 'thirty_minutes', 'end_of_chapter'],
    sleepTimerRemaining: null,
    isAutoNextEnabled: true,
    isWordHighlightEnabled: true,
    ...overrides,
  }
}

export function fakeReadListeningEvents() {
  return {
    handleListenClick: vi.fn<(bookId: string, chapterNumber: number, isFromBottomBar: boolean) => void>(),
    handleMiniPlayerEvent: vi.fn<(key: MiniPlayerEventKey) => void>(),
    handleFinishOfferDismissClick: vi.fn<() => void>(),
    handleBackToVerseClick: vi.fn<() => void>(),
    handleShownChange: vi.fn<(isShown: boolean) => void>(),
  } satisfies ReadListeningEvents
}

export function fakePlayerEvents() {
  return {
    handlePlayPauseClick: vi.fn<() => void>(),
    handlePreviousVerseClick: vi.fn<() => void>(),
    handleNextVerseClick: vi.fn<() => void>(),
    handlePreviousChapterClick: vi.fn<() => void>(),
    handleNextChapterClick: vi.fn<() => void>(),
    handleSeek: vi.fn<(fraction: number) => void>(),
    handleSpeedClick: vi.fn<(speed: number) => void>(),
    handleSleepTimerClick: vi.fn<(option: string) => void>(),
    handleAutoNextToggle: vi.fn<(isEnabled: boolean) => void>(),
    handleWordHighlightToggle: vi.fn<(isEnabled: boolean) => void>(),
    handleUnavailableActionClick: vi.fn<() => void>(),
    handleUnlockClick: vi.fn<() => void>(),
    handleDismiss: vi.fn<() => void>(),
  } satisfies ListeningPlayerEvents
}
