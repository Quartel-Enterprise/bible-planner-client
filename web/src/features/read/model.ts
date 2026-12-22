import type { NoteDrawingState } from '@/features/note-drawing/model'

/*
 * The shapes of the shared library's reader types that the screen reads (JsReadState and the rest of
 * ReadPresenter.kt), so the components take plain objects in tests and the real classes in the app.
 */

export interface ReadChapterLink {
  readonly bookId: string
  readonly chapterNumber: number
}

export interface ReadVerse {
  readonly number: number
  readonly heading: string | null | undefined
  readonly text: string
  /** A HighlightColor key: a preset ("yellow") or a custom hue and lightness ("c:200:60"), whose leading zeros carry the saturation. */
  readonly highlight: string | null | undefined
  /** True on the first verse a note covers. */
  readonly hasNoteIcon: boolean
  /** Whether that note has something written by hand, which has an icon of its own. */
  readonly isNoteHandwritten: boolean
  /** True while the verse is in the selection the verse selection panel acts on. */
  readonly isSelected: boolean
}

/** A note in the margin beside the verses it is on, with its drawing as the note editor has it. */
export interface MarginNote extends NoteDrawingState {
  readonly noteId: string
  /** The verse it goes beside. */
  readonly firstVerseNumber: number
  /** All it covers, as the other UIs write them ("1-3, 5"). */
  readonly verseNumbers: string
  /** Empty in a note written only by hand. */
  readonly text: string
}

export interface ReadChapter {
  readonly bookId: string
  readonly chapterNumber: number
  /** The version whose text this is, which the narration's word offsets follow only when it reads the same one. */
  readonly bibleVersionId: string
  readonly isRead: boolean
  readonly verses: readonly ReadVerse[]
}

export interface ReadMissingChapter {
  readonly versionName: string
  /** "not_started", "downloading", "paused" or "downloaded". */
  readonly downloadStatus: string
  /** From 0 to 1. */
  readonly progress: number
  readonly versionSizeInBytes: number | null | undefined
}

export interface ReaderSettings {
  /** In sp, drawn as CSS pixels. */
  readonly fontSize: number
  /** The ReaderFont name ("LORA"). */
  readonly font: string
  readonly isVerticalReadingEnabled: boolean
  readonly isNoteIconEnabled: boolean
  readonly isRulerEnabled: boolean
  /** The ruler's band height in lines, between minRulerLines and maxRulerLines. */
  readonly rulerLines: number
  readonly minRulerLines: number
  readonly maxRulerLines: number
}

export interface ReadVerseFocus {
  readonly bookId: string
  readonly chapterNumber: number
  readonly verseNumbers: readonly number[]
}

/** What one chapter's study entry costs: kind is "generated", "pro" or "free" (freeLeft says how many are left). */
export interface ReadStudyBadge {
  readonly bookId: string
  readonly chapterNumber: number
  readonly kind: string
  readonly freeLeft: number
}

// Why: the keys of the shared ReaderMoreOption the web's menu offers, typed so a misspelled one doesn't compile.
export type ReaderMoreOptionKey = 'appearance' | 'annotations' | 'bible_versions' | 'vertical_reading' | 'reading_ruler'

export interface ReadState {
  /** The route's chapter, which the bottom bar acts on. */
  readonly bookId: string
  readonly chapterNumber: number
  readonly isChapterRead: boolean
  readonly previous: ReadChapterLink | null | undefined
  readonly next: ReadChapterLink | null | undefined
  /** null while the selected Bible version loads. */
  readonly versionAbbreviation: string | null | undefined
  /** "loading", "success", "unknown_error" or "chapter_not_found". */
  readonly content: string
  readonly chapters: readonly ReadChapter[]
  readonly missingChapter: ReadMissingChapter | null | undefined
  readonly settings: ReaderSettings
  readonly isLoadingPreviousChapter: boolean
  readonly isLoadingNextChapter: boolean
  readonly verseFocus: ReadVerseFocus | null | undefined
  readonly isOpeningChapterStudy: boolean
  /** What the studies of the chapter in view and of those around it cost; a chapter with nothing known is left out. */
  readonly studyBadges: readonly ReadStudyBadge[]
}

/**
 * The events the screen sends: ReadPresenter's handle methods, or a test's fake. A chapter is named by its bookId and
 * chapterNumber and a verse by its number, never by index: vertical reading adds chapters above the ones drawn.
 */
export interface ReadEvents {
  handleBackClick(): void
  handleRetryClick(): void
  handleReadToggle(): void
  handleChapterReadToggle(bookId: string, chapterNumber: number): void
  handlePreviousClick(): void
  handleNextClick(): void
  handleAppearanceClick(): void
  handleBibleVersionClick(): void
  /** The More options menu opened. */
  handleMoreOptionsClick(): void
  handleMoreOptionSelect(option: ReaderMoreOptionKey): void
  /** The ruler bar's minus (-1) or plus (1): the ViewModel counts from the saved height. */
  handleRulerLinesStep(delta: number): void
  handleRulerDismissClick(): void
  handleDownloadClick(): void
  handleChapterStudyClick(bookId: string, chapterNumber: number, isFromChapterEnd: boolean): void
  handleNoteClick(bookId: string, chapterNumber: number, verseNumber: number): void
  handleVisibleChapterChange(bookId: string, chapterNumber: number): void
  handleReachedStart(): void
  handleReachedEnd(): void
  handleVerseFocusShown(): void
  handleVerseClick(bookId: string, chapterNumber: number, verseNumber: number): void
  /** The finish offer's button, for the chapter that finished playing, which may not be the one in view. */
  handleListeningMarkReadClick(bookId: string, chapterNumber: number): void
}

export type { BookNames } from '@/lib/format'
