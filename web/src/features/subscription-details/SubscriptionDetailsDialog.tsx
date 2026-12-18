import {
  SubscriptionDetailsPresenter,
  type JsPlanChangeMessage,
  type JsSubscriptionDetailsState,
} from 'bibleplanner-shared'

import { useAction, usePresenter, useWatch } from '@/bridge/usePresenter'
import { useRootSnackbar } from '@/components/RootSnackbar'
import { useLocale, useMessages } from '@/i18n/I18nProvider'
import { formatLocalDateTime } from '@/lib/format'
import { openExternalLink } from '@/lib/links'
import { SubscriptionDetailsContent } from './SubscriptionDetailsContent'

/**
 * The subscription details over the shared SubscriptionDetailsViewModel, through its presenter. The pages the
 * ViewModel hands over (a store's page, the website's customer portal) open in a new tab, and its messages about a plan
 * change show on the app's snackbar.
 */
export function SubscriptionDetailsDialog() {
  const { subscriptionDetails: strings } = useMessages()
  const locale = useLocale()
  const showMessage = useRootSnackbar()
  const presenter = usePresenter(() => new SubscriptionDetailsPresenter())
  const state = useWatch(presenter, (p, onChange: (state: JsSubscriptionDetailsState) => void) =>
    p.observeState(onChange),
  )
  useAction<SubscriptionDetailsPresenter, string>(
    presenter,
    (p, onOpenLink) => p.observeOpenLink(onOpenLink),
    openExternalLink,
  )
  useAction<SubscriptionDetailsPresenter, JsPlanChangeMessage>(
    presenter,
    (p, onMessage) => p.observeMessage(onMessage),
    (message) => {
      const isAnnual = message.plan === 'annual'
      const date = formatLocalDateTime(message.date, locale, { dateStyle: 'medium' }) ?? ''
      const text = {
        charged_today: strings.messageChargedToday,
        billed_from_renewal: strings.messageBilledFromRenewal(date),
        starts_at_renewal: strings.messageStartsAtRenewal(date),
        switched_to_monthly: strings.messageSwitchedMonthly,
        undone: isAnnual ? strings.messageUndoneAnnual : strings.messageUndoneMonthly,
        failed: strings.messageFailed,
      }[message.message]
      if (text) showMessage(text)
    },
  )
  if (!presenter) return null
  return <SubscriptionDetailsContent state={state} events={presenter} />
}
