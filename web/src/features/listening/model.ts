/*
 * The shapes of the shared library's listening types that the screens read (ListeningJsTypes.kt), so the components
 * take plain objects in tests and the real classes in the app.
 */

export interface ListeningChapter {
  /** The BookId name ("GEN"). */
  readonly bookId: string
  readonly chapterNumber: number
}

export interface ListeningPlayer {
  readonly chapter: ListeningChapter
  readonly verseNumber: number | null | undefined
  readonly verseText: string | null | undefined
  /** What the word being read belongs to: "chapter_book", "chapter_number", "heading" or "verse". */
  readonly wordTarget: string | null | undefined
  /** The word's UTF-16 offsets in its heading's or verse's text. */
  readonly wordStart: number | null | undefined
  readonly wordEnd: number | null | undefined
  readonly hasWordTimings: boolean
  readonly verseIndex: number
  readonly verseCount: number
  /** The ListeningStatusModel in lower case ("playing", "needs_sign_in"). */
  readonly status: string
  /** From 0 to 1. */
  readonly progress: number
  readonly elapsedText: string
  readonly remainingText: string
  readonly totalText: string
  readonly bibleVersionId: string
  readonly versionAbbreviation: string
  /** Where the chapter stands in today's reading, null outside it. */
  readonly dayChapterCount: number | null | undefined
  readonly dayChapterIndex: number | null | undefined
  readonly lockedChapter: ListeningChapter | null | undefined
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

export interface ListeningPlayerState {
  readonly player: ListeningPlayer | null | undefined
  readonly previousChapter: ListeningChapter | null | undefined
  readonly nextChapter: ListeningChapter | null | undefined
  readonly speed: number
  readonly speedOptions: readonly number[]
  /** The selected ListeningSleepTimerOption's key ("fifteen_minutes"). */
  readonly sleepTimerOption: string
  readonly sleepTimerOptions: readonly string[]
  /** The countdown's clock text while one runs. */
  readonly sleepTimerRemaining: string | null | undefined
  readonly isAutoNextEnabled: boolean
  readonly isWordHighlightEnabled: boolean
}

/** The mini player's controls, as the presenters' handleMiniPlayerEvent reads them. */
export type MiniPlayerEventKey = 'open' | 'play_pause' | 'next_verse' | 'close' | 'unavailable_action' | 'unlock_next'

/** What the reader sends about listening: ReadListeningPresenter's handle methods, or a test's fake. */
export interface ReadListeningEvents {
  handleListenClick(bookId: string, chapterNumber: number, isFromBottomBar: boolean): void
  handleMiniPlayerEvent(key: MiniPlayerEventKey): void
  handleFinishOfferDismissClick(): void
  /** The back-to-verse chip was used; the screen scrolls to the verse itself. */
  handleBackToVerseClick(): void
  handleShownChange(isShown: boolean): void
}

/** What the player sheet sends: ListeningPlayerPresenter's handle methods, or a test's fake. */
export interface ListeningPlayerEvents {
  handlePlayPauseClick(): void
  handlePreviousVerseClick(): void
  handleNextVerseClick(): void
  handlePreviousChapterClick(): void
  handleNextChapterClick(): void
  /** A fraction of the chapter, from 0 to 1. */
  handleSeek(fraction: number): void
  handleSpeedClick(speed: number): void
  handleSleepTimerClick(option: string): void
  handleAutoNextToggle(isEnabled: boolean): void
  handleWordHighlightToggle(isEnabled: boolean): void
  handleUnavailableActionClick(): void
  handleUnlockClick(): void
  handleDismiss(): void
}
