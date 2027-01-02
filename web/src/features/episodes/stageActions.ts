import type { SkipRunControl } from '@/lib/useSkipRun'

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

/** What the stage offers beyond the player's own events: leaving it for the mini player and the full screen. */
export interface StageActions {
  readonly fullScreen: FullScreen
  /** null where there is nothing to widen: one column, or the full screen. */
  readonly theater: TheaterMode | null
  readonly onMinimize: () => void
  /** The double clicks' skips, shown on their side of the picture. */
  readonly clickSkips: SkipRunControl
  /** The keys' skips, shown over the position bar. */
  readonly keySkips: SkipRunControl
}
