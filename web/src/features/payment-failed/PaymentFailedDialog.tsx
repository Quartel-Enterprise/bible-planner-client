import { PaymentFailedPresenter, type JsPaymentFailedRoute } from 'bibleplanner-shared'

import { useAction, usePresenter } from '@/bridge/usePresenter'
import { openExternalLink } from '@/lib/links'
import { PaymentFailedContent } from './PaymentFailedContent'

/** The failed payment's alert over the shared PaymentFailedViewModel, through its presenter. */
export function PaymentFailedDialog({ route }: { route: JsPaymentFailedRoute }) {
  const presenter = usePresenter(() => new PaymentFailedPresenter(route))
  useAction<PaymentFailedPresenter, string>(
    presenter,
    (p, onOpenLink) => p.observeOpenLink(onOpenLink),
    openExternalLink,
  )
  if (!presenter) return null
  return <PaymentFailedContent notice={route} events={presenter} />
}
