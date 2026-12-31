import { vi } from 'vitest'

import type { BookDetailsEvents, BookDetailsState } from './model'

export function fakeEvents() {
  return {
    handleBack: vi.fn<() => void>(),
    handleToggleFavorite: vi.fn<() => void>(),
    handleToggleSynopsis: vi.fn<() => void>(),
    handleToggleAllChapters: vi.fn<() => void>(),
    handleUnmarkAllConfirm: vi.fn<() => void>(),
    handleUnmarkAllDismiss: vi.fn<() => void>(),
    handleChapterClick: vi.fn<(chapterNumber: number) => void>(),
    handleCoverPassageClick: vi.fn<(reference: string) => void>(),
    handleFinaleEnd: vi.fn<() => void>(),
    handleCoverFail: vi.fn<() => void>(),
    handleCoverClick: vi.fn<() => void>(),
  } satisfies BookDetailsEvents
}

export function aState(overrides: Partial<BookDetailsState> = {}): BookDetailsState {
  return {
    bookId: 'RUT',
    groupKey: 'history',
    chapters: [
      { number: 1, isRead: true },
      { number: 2, isRead: false },
      { number: 3, isRead: false },
      { number: 4, isRead: false },
    ],
    progress: 0.25,
    readPercentage: 25,
    readChaptersCount: 1,
    totalChaptersCount: 4,
    areAllChaptersRead: false,
    isFavorite: false,
    isSynopsisExpanded: false,
    isConfirmingUnmarkAll: false,
    cover: null,
    areCoverAnimationsEnabled: false,
    coverPassages: [],
    isFinalePlaying: false,
    ...overrides,
  }
}
