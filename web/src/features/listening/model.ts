/*
 * The shapes of the shared library's listening types that only the player sheet reads (ListeningJsTypes.kt), so its
 * components take plain objects in tests and the real classes in the app. The player itself, which the mini player
 * draws too, is in components/listening.
 */

import type { ListeningChapter, ListeningPlayer } from '@/components/listening/model'

/** A key that skips, named as pressedKey names it, and its seconds, back when negative. */
export interface ListeningSkipKey {
  readonly key: string
  readonly seconds: number
}

export interface ListeningPlayerState {
  readonly player: ListeningPlayer | null | undefined
  readonly previousChapter: ListeningChapter | null | undefined
  readonly nextChapter: ListeningChapter | null | undefined
  readonly skipKeys: readonly ListeningSkipKey[]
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

/** What the player sheet sends: ListeningPlayerPresenter's handle methods, or a test's fake. */
export interface ListeningPlayerEvents {
  handlePlayPauseClick(): void
  handlePreviousVerseClick(): void
  handleNextVerseClick(): void
  handlePreviousChapterClick(): void
  handleNextChapterClick(): void
  /** A fraction of the chapter, from 0 to 1. */
  handleSeek(fraction: number): void
  /** isRepeat is a held key's. */
  handleSkipBy(seconds: number, isRepeat: boolean): void
  handleSpeedClick(speed: number): void
  handleSleepTimerClick(option: string): void
  handleAutoNextToggle(isEnabled: boolean): void
  handleWordHighlightToggle(isEnabled: boolean): void
  handleUnavailableActionClick(): void
  handleUnlockClick(): void
  handleDismiss(): void
}
