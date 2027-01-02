import type { ListeningChapter, ListeningPlayer, MiniPlayerEventKey } from '@/components/listening/model'
import type { NoteDrawingState } from '@/components/note-drawing/model'
import type { ChapterRef } from '@/lib/chapter'

/*
 * The shapes of the shared library's reader types that the screen reads (JsReadState and the rest of
 * ReadPresenter.kt), so the components take plain objects in tests and the real classes in the app.
 */

export type ReadChapterLink = ChapterRef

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
  /** The phrases highlighted over the verse's own color, in order and never overlapping. */
  readonly highlightRanges: readonly ReadHighlightRange[]
  /** What the selected phrase takes of this verse. */
  readonly selectedPhrase: ReadPhraseSpan | null | undefined
}

/** Part of a verse's text: offsets are indexes into the text as given, the end exclusive. */
export interface ReadPhraseSpan {
  readonly start: number
  readonly end: number
}

/** color is a HighlightColor key, as a verse's highlight. */
export interface ReadHighlightRange extends ReadPhraseSpan {
  readonly color: string
}

/** The two ends of the selected phrase, which may go over several verses of its chapter. */
export interface ReadPhraseSelection extends ReadChapterLink {
  readonly startVerseNumber: number
  readonly startOffset: number
  readonly endVerseNumber: number
  readonly endOffset: number
  readonly quote: string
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
  /** What keeps it from downloading: the connection's cause, "no_storage", or null. */
  readonly problem?: string | null
  /** Whether another version already downloaded has the chapter. */
  readonly isReadableInAnotherVersion?: boolean
  /** Whether its failed download goes on by itself; one the person paused or never asked for waits. */
  readonly isResumedWhenFixed?: boolean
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
  /** null while no phrase is selected here. */
  readonly phraseSelection: ReadPhraseSelection | null | undefined
  /** True until the hint on highlighting a phrase is dismissed or a first phrase is selected. */
  readonly isPhraseHintShown: boolean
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
  handleReadInDownloadedVersionClick(): void
  handleConnectionFixed(): void
  handleChapterStudyClick(bookId: string, chapterNumber: number, isFromChapterEnd: boolean): void
  handleNoteClick(bookId: string, chapterNumber: number, verseNumber: number): void
  handleVisibleChapterChange(bookId: string, chapterNumber: number): void
  handleReachedStart(): void
  handleReachedEnd(): void
  handleVerseFocusShown(): void
  handleVerseClick(bookId: string, chapterNumber: number, verseNumber: number): void
  /** A click on a verse's words, at the caret offset under the pointer: it selects the verse, or grows an open phrase. */
  handleVerseTextClick(bookId: string, chapterNumber: number, verseNumber: number, offset: number): void
  /** A word held, or double-clicked: it opens a phrase of that word. */
  handleVerseTextHold(bookId: string, chapterNumber: number, verseNumber: number, offset: number): void
  /** A drag over the text, sent as the pointer moves; the start stays where it began. */
  handlePhraseDrag(
    bookId: string,
    chapterNumber: number,
    startVerseNumber: number,
    startOffset: number,
    endVerseNumber: number,
    endOffset: number,
  ): void
  /** One end of the open phrase moves. */
  handlePhraseHandleMove(
    bookId: string,
    chapterNumber: number,
    isStart: boolean,
    verseNumber: number,
    offset: number,
  ): void
  handlePhraseHintDismissClick(): void
  /** The finish offer's button, for the chapter that finished playing, which may not be the one in view. */
  handleListeningMarkReadClick(bookId: string, chapterNumber: number): void
}

export interface ListeningFinishOffer {
  readonly chapter: ListeningChapter
  /** The chapter that went on playing after it, null when listening stopped there. */
  readonly playingChapter: ListeningChapter | null | undefined
}

export interface ReadListeningState {
  /** The Remote Config switch for the selected version. */
  readonly isAvailable: boolean
  /** The session, whichever chapter it plays, null while nothing plays. */
  readonly player: ListeningPlayer | null | undefined
  /** The player while the chapter holds the audio; null while an episode plays over it, which shows its own. */
  readonly miniPlayer: ListeningPlayer | null | undefined
  readonly finishOffer: ListeningFinishOffer | null | undefined
}

/** What the reader sends about listening: ReadListeningPresenter's handle methods, or a test's fake. */
export interface ReadListeningEvents {
  handleListenClick(bookId: string, chapterNumber: number, isFromBottomBar: boolean): void
  handleMiniPlayerEvent(key: MiniPlayerEventKey): void
  handleFinishOfferDismissClick(): void
  /** The back-to-verse chip was used; the screen scrolls to the verse itself. */
  handleBackToVerseClick(): void
  handleShownChange(isShown: boolean): void
}

export type { BookNames } from '@/lib/format'
