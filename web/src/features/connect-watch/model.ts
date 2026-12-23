/*
 * The shapes of the shared library's connect watch types that the sheet reads (JsConnectWatchState and
 * ConnectWatchPresenter), so the components take plain objects in tests and the real classes in the app.
 */

export interface ConnectWatchState {
  /** The code typed so far: up to six uppercase letters and digits. */
  readonly code: string
  /**
   * "typing", "sending", "connected", "invalid_code", "too_many_attempts", "account_without_email", "failed" or
   * "offline".
   */
  readonly status: string
  /** The code is on its way or already accepted, so it can't change. */
  readonly isBusy: boolean
  readonly isConnectEnabled: boolean
}

/** The events the sheet sends: ConnectWatchPresenter's methods, or a test's fake. */
export interface ConnectWatchEvents {
  toCode(text: string): string
  handleCodeChange(text: string): void
  handleConnect(): void
  handleDismiss(): void
}
