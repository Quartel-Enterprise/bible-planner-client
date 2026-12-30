import { vi } from 'vitest'

import { aPlayer } from '@/components/listening/testData'
import type { ListeningPlayerEvents, ListeningPlayerState } from './model'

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
