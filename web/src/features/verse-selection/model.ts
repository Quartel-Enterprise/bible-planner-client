/*
 * The shapes of the shared library's verse selection types that the panel reads (JsVerseSelectionState and the rest of
 * VerseSelectionPresenter.kt), so the components take plain objects in tests and the real classes in the app.
 */

/** A preset color, in the palette's order: key is its HighlightColor key ("teal"). */
export interface HighlightPreset {
  readonly key: string
  /** True for a free user on a preset that needs Pro. */
  readonly isLocked: boolean
}

/** A custom color: key is its HighlightColor key ("c:200:60"), hue from 0 to 360, saturation and lightness from 0 to 100. */
export interface CustomHighlightColor {
  readonly key: string
  readonly hue: number | null | undefined
  readonly saturation: number | null | undefined
  readonly lightness: number | null | undefined
}

/** The color the custom color picker mixes before it is applied. */
export interface CustomColorPickerState {
  readonly hue: number
  /** From 0 to 100. */
  readonly saturation: number
  /** The ranges the picker's square moves in: saturation left to right, lightness bottom to top. */
  readonly minSaturation: number
  readonly maxSaturation: number
  readonly minLightness: number
  readonly maxLightness: number
  readonly lightness: number
  /** What the hex or RGB field shows. */
  readonly code: string
  /** Why the typed code names no color: "not_a_code" or "rgb_out_of_range"; null while it does, or is unfinished. */
  readonly codeError: string | null | undefined
  readonly isApplyEnabled: boolean
}

export interface VerseSelectionState {
  /** The BookId name ("GEN"). */
  readonly bookId: string
  readonly chapterNumber: number
  /** The selected verses as the other UIs write them ("1-3, 5"). */
  readonly verseNumbers: string
  readonly presets: readonly HighlightPreset[]
  readonly customColors: readonly CustomHighlightColor[]
  /** The color every selected verse has, null when they differ or have none. */
  readonly activeColorKey: string | null | undefined
  readonly isSelectionSaved: boolean
  readonly hasNote: boolean
  /** null while the picker is closed. */
  readonly customColorPicker: CustomColorPickerState | null | undefined
  readonly isProUser: boolean
  /** The selected phrase's text, null while whole verses are selected. */
  readonly phraseQuote: string | null | undefined
}

/** The events the panel sends: VerseSelectionPresenter's handle methods, or a test's fake. */
export interface VerseSelectionEvents {
  handleClose(): void
  /** Goes from the selected phrase to the whole verses it is in. */
  handleWholeVersesClick(): void
  handleColorClick(colorKey: string): void
  handleLockedColorClick(): void
  handleCustomColorRemoveClick(colorKey: string): void
  handleCustomColorPickerOpen(): void
  handleCustomColorChange(hue: number, saturation: number, lightness: number): void
  handleCustomColorCodeChange(code: string): void
  handleCustomColorApply(): void
  handleCustomColorCancel(): void
  handleToggleSavedClick(): void
  handleNoteClick(): void
  handleShareClick(): void
  handleCopyClick(): void
}

export type { BookNames } from '@/lib/format'
