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
} from './model'

/** Builders of the presenters' plain values, so each test states only what it is about. */

export function aBook(overrides: Partial<EpisodeBook> = {}): EpisodeBook {
  return { bookId: 'GEN', name: 'Genesis', listenedCount: 3, episodeCount: 12, percent: 25, ...overrides }
}

export function aContinue(overrides: Partial<EpisodesContinue> = {}): EpisodesContinue {
  return {
    bookId: 'GEN',
    bookName: 'Genesis',
    episodeNumber: 4,
    title: 'The flood',
    progressPercent: 40,
    kind: 'continue',
    isLocked: false,
    isFinished: false,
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
      { key: 'gospels', books: [aBook({ bookId: 'JHN', name: 'John', listenedCount: 10, episodeCount: 10, percent: 100 })] },
    ],
    isSearchEmpty: false,
    hasFailedSeries: false,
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
    handleRetryClick: vi.fn<() => void>(),
  } satisfies EpisodesEvents
}

export function aRow(overrides: Partial<EpisodeRow> = {}): EpisodeRow {
  return {
    number: 1,
    title: 'In the beginning',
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
    listenedCount: 3,
    episodeCount: 12,
    percent: 25,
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
  } satisfies EpisodeSeriesEvents
}

export function aSectionState(overrides: Partial<BookEpisodesSectionState> = {}): BookEpisodesSectionState {
  return {
    status: 'loaded',
    episodeCount: 12,
    listenedCount: 3,
    percent: 25,
    continueAction: { episodeNumber: 4, kind: 'continue' },
    ...overrides,
  }
}

export function fakeSectionEvents() {
  return {
    handleCardClick: vi.fn<() => void>(),
    handleContinueClick: vi.fn<() => void>(),
  } satisfies BookEpisodesSectionEvents
}
