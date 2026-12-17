/*
 * The shapes of the shared library's navigation types that the web reads (JsRoute and the rest of
 * NavigationPresenter.kt), so the host takes plain objects in tests and the real classes in the app.
 */

export interface DayRoute {
  readonly weekNumber: number
  readonly dayNumber: number
  readonly readingPlanType: string
}

export interface DeleteNotesRoute {
  readonly weekNumber: number
  readonly dayNumber: number
}

/** One back stack entry: kind is "main", "day", "delete_notes", or "unsupported" for a route the web doesn't draw. */
export interface Route {
  readonly id: string
  readonly kind: string
  /** A page on a phone and a dialog over the screen below on a wide window (the shared WideDialogNavRoute). */
  readonly isWideDialog: boolean
  readonly day: DayRoute | null | undefined
  readonly deleteNotes: DeleteNotesRoute | null | undefined
}

/** What the web asks of the shared back stack, each returning its new size: NavigationPresenter, or a test's fake. */
export interface Navigation {
  navigateBack(): number
  navigateForward(): number
}
