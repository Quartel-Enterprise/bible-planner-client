/** The browser's full screen of the stage, where the browser allows it. */
export interface FullScreen {
  readonly isFullScreen: boolean
  readonly isSupported: boolean
  readonly toggle: () => void
}

/** The theater mode's button, where the page has two columns. */
export interface TheaterMode {
  readonly isOn: boolean
  readonly toggle: () => void
}

/** The seconds the last skips added up to, back when negative, shown on their side of the picture until they stop. */
export interface SkipFeedback {
  readonly run: { readonly seconds: number; readonly id: number } | null
  readonly show: (seconds: number) => void
}

/** What the stage offers beyond the player's own events: leaving it for the mini player and the full screen. */
export interface StageActions {
  readonly fullScreen: FullScreen
  /** null where there is nothing to widen: one column, or the full screen. */
  readonly theater: TheaterMode | null
  readonly onMinimize: () => void
  readonly skipFeedback: SkipFeedback
}
