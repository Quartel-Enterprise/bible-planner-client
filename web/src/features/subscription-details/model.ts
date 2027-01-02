export interface FailedPayment {
  /** A local ISO date-time: the last day of Pro, null when the store didn't say it. */
  readonly proEndDate: string | null | undefined
  readonly hasPaymentPage: boolean
}

/*
 * The shape of the shared library's JsSubscriptionDetailsState that the dialog reads, so the components take plain
 * objects in tests and the real class in the app.
 */
export interface SubscriptionDetailsState {
  /** "loading", "loaded", or "free" when there is no Pro subscription. */
  readonly status: string
  /** The ProPlanType key ("monthly", "annual", "unknown"). */
  readonly planType: string | null | undefined
  /** A local ISO date-time ("2026-01-31T07:05"). */
  readonly purchaseDate: string | null | undefined
  readonly expirationDate: string | null | undefined
  /** Whether it was granted for life; there is no expirationDate then. */
  readonly isEndless: boolean
  readonly willRenew: boolean
  /** The PurchaseStore key ("app_store", "play_store", "web"). */
  readonly store: string | null | undefined
  /**
   * The SubscriptionManagement key: "portal" (the website's own, changed and canceled in RevenueCat's portal),
   * "google_play", "app_store_elsewhere", "granted" and the others the native apps see.
   */
  readonly management: string | null | undefined
  /** Whether the store or portal managing it has a page to open from here. */
  readonly hasManagePage: boolean
  /** The plan it can switch to, null when there is none. */
  readonly switchTargetPlan: string | null | undefined
  readonly switchPriceText: string | null | undefined
  readonly switchSavingsPercent: number | null | undefined
  /** The PlanSwitchTiming key ("in_portal" on the website). */
  readonly switchTiming: string | null | undefined
  /** A change waiting for the renewal, null when none. */
  readonly pendingTargetPlan: string | null | undefined
  readonly pendingEffectiveDate: string | null | undefined
  /** A renewal that couldn't be charged; with "free", the one that ended Pro. Null while the renewals are paid. */
  readonly failedPayment: FailedPayment | null | undefined
  readonly isOffline: boolean
  readonly isBusy: boolean
  /** The open confirmation: "confirm_plan_switch" or "confirm_cancel". */
  readonly dialog: string | null | undefined
  /** The ProPerk keys of what Pro gives here ("day_study", "chat", "listening", "ad_free"). */
  readonly perks: readonly string[]
}

/** The events the dialog sends: SubscriptionDetailsPresenter's handle methods, or a test's fake. */
export interface SubscriptionDetailsEvents {
  /** Opens the page of the store or portal that manages the subscription, or reactivates a canceled one. */
  handleManageSubscription(): void
  /** Opens the page where the store or the portal changes the payment. */
  handleUpdatePayment(): void
  handleSwitchPlan(): void
  handleConfirmPlanSwitch(): void
  handleUndoPlanChange(): void
  handleCancelSubscription(): void
  handleConfirmCancel(): void
  handleKeepPro(): void
  handleDialogDismiss(): void
  handleSeePro(): void
  /** Closes the details, which the ViewModel tracks as a dismissal. */
  handleClose(): void
}
