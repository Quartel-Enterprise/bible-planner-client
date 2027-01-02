import { RouteAlertDialog } from '@/components/RouteAlertDialog'
import { useLocale, useMessages } from '@/i18n/I18nProvider'
import { formatPlanDate } from '@/lib/format'

/** What the alert says: JsPaymentFailedRoute, or a test's plain object. */
export interface PaymentFailedNotice {
  /** Whether the extra days to pay already ended, and Pro with them. */
  readonly isProEnded: boolean
  /** An ISO date: the last day of Pro, null when the store didn't say it. */
  readonly proEndDate: string | null | undefined
  readonly hasPaymentPage: boolean
}

/** The events the alert sends: PaymentFailedPresenter's handle methods, or a test's fake. */
export interface PaymentFailedEvents {
  handleUpdatePayment(): void
  handleDismiss(): void
}

/*
 * Why: the alert told once about each renewal that couldn't be charged, a dialog route. With no page to change the
 * payment in, its button leads to the subscription's page.
 */
export function PaymentFailedContent({ notice, events }: { notice: PaymentFailedNotice; events: PaymentFailedEvents }) {
  const { paymentFailed: strings } = useMessages()
  const locale = useLocale()
  const endDate = notice.proEndDate ? formatPlanDate(notice.proEndDate, locale, { dateStyle: 'medium' }) : null
  const message = notice.isProEnded ? strings.ended : endDate ? strings.until(endDate) : strings.keep
  return (
    <RouteAlertDialog
      title={strings.title}
      description={message}
      cancelLabel={strings.notNow}
      confirmLabel={notice.hasPaymentPage ? strings.updatePayment : strings.seeSubscription}
      onCancel={() => {
        events.handleDismiss()
      }}
      onConfirm={() => {
        events.handleUpdatePayment()
      }}
    />
  )
}
