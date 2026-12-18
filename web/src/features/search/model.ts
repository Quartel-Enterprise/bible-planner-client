/*
 * The shapes of the shared library's search types that the Books and Episodes tabs both read (JsSearchCorrection, which
 * the Bible versions read too, JsBookReferenceNotice, JsMicrophonePicker and the voice search fields of JsBooksState
 * and JsEpisodesState), so the components take plain objects in tests and the real classes in the app.
 */

export interface SearchSuggestion {
  readonly id: string
  readonly name: string
}

/** Set when nothing matched the search as typed: what is shown is shownName's instead. */
export interface SearchCorrection {
  readonly shownName: string
  readonly typedQuery: string
  readonly suggestions: readonly SearchSuggestion[]
}

/**
 * A reference to a chapter ("chapter": chapterNumber is past count) or verse ("verse": verseNumber is past count)
 * that doesn't exist.
 */
export interface ReferenceNotice {
  readonly kind: string
  readonly bookName: string
  readonly chapterNumber: number
  readonly verseNumber: number | null | undefined
  readonly count: number
}

export interface Microphone {
  readonly id: string
  readonly name: string
}

export interface MicrophonePicker {
  readonly microphones: readonly Microphone[]
  readonly selectedId: string
}

/** The voice search sheet's part of a tab's state. */
export interface VoiceSearchState {
  /** "hidden", "listening", "not_understood" or "microphone_denied". */
  readonly voiceSearch: string
  /** What the recognizer has understood so far, while listening. */
  readonly voiceTranscript: string
  /** The inputs voice search can listen on; set only when there is more than one to choose from. */
  readonly microphonePicker: MicrophonePicker | null | undefined
}

/** The events the voice search sheet and button send: a presenter's handle methods, or a test's fake. */
export interface VoiceSearchEvents {
  handleVoiceSearchClick(): void
  handleVoiceSearchRetry(): void
  handleVoiceSearchCancel(): void
  handleMicrophoneDeniedDismiss(): void
  handleMicrophoneSelect(microphoneId: string): void
  handleMicrophoneMenuOpenChange(isOpen: boolean): void
}
