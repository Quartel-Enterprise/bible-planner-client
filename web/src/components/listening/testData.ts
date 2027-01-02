import type { ListeningPlayer } from './model'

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
    canSkip: true,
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
