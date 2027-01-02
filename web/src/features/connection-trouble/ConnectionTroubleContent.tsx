import { CircleCheck, LoaderCircle, RefreshCw } from 'lucide-react'

import { ConnectionAnimation } from '@/components/connection/ConnectionAnimation'
import { connectionCauseText } from '@/components/connection/format'
import { SheetDialog } from '@/components/SheetDialog'
import { Button } from '@/components/ui/button'
import { useLocale, useMessages } from '@/i18n/I18nProvider'
import { useOnce } from '@/lib/useOnce'

/** The shape of the shared library's JsConnectionTroubleState. */
export interface ConnectionTroubleState {
  /** The cause's key, null once everything works again. */
  readonly cause: string | null | undefined
  readonly isSignedIn: boolean
  readonly lastAttemptAtMillis: number | null | undefined
  readonly isRetrying: boolean
}

/** The events the page sends: ConnectionTroublePresenter's handle methods, or a test's fake. */
export interface ConnectionTroubleEvents {
  handleRetryClick(): void
  handleDismiss(): void
}

function Fact({ title, text }: { title: string; text: string }) {
  return (
    <li>
      <h3 className="text-sm font-semibold">{title}</h3>
      <p className="text-sm text-muted-foreground">{text}</p>
    </li>
  )
}

/** What still works, what is saved and what waits while the connection fails, until everything is back. */
export function ConnectionTroubleContent({
  state,
  events,
}: {
  state: ConnectionTroubleState
  events: ConnectionTroubleEvents
}) {
  const { connection: strings } = useMessages()
  const locale = useLocale()
  const once = useOnce()
  const dismiss = () => {
    once(() => {
      events.handleDismiss()
    })
  }
  if (state.cause == null) {
    return (
      <SheetDialog
        title={strings.resolvedTitle}
        icon={<CircleCheck aria-hidden className="size-5 text-primary" />}
        onDismiss={dismiss}
        className="sm:max-w-sm"
      >
        <Button onClick={dismiss}>{strings.close}</Button>
      </SheetDialog>
    )
  }
  const text = connectionCauseText(state.cause, strings)
  return (
    <SheetDialog title={text.title} onDismiss={dismiss} className="sm:max-w-md">
      <div className="flex flex-col items-center gap-2 text-center">
        <ConnectionAnimation cause={state.cause} className="max-w-50" />
        <p className="text-sm text-muted-foreground">{text.message}</p>
      </div>
      <ul className="flex flex-col gap-3">
        <Fact title={strings.worksTitle} text={strings.works} />
        <Fact title={strings.savedTitle} text={state.isSignedIn ? strings.saved : strings.savedSignedOut} />
        <Fact title={strings.waitsTitle} text={strings.waits} />
        {state.cause === 'unconfirmed' && <Fact title={strings.tipsTitle} text={strings.tips} />}
      </ul>
      <div className="flex flex-col gap-2 text-center">
        <Button
          size="lg"
          disabled={state.isRetrying}
          aria-busy={state.isRetrying}
          onClick={() => {
            events.handleRetryClick()
          }}
        >
          {state.isRetrying ? <LoaderCircle aria-hidden className="animate-spin" /> : <RefreshCw aria-hidden />}
          {state.isRetrying ? strings.retrying : strings.retry}
        </Button>
        {state.lastAttemptAtMillis != null && (
          <p className="text-xs text-muted-foreground">
            {strings.lastAttempt(
              new Date(state.lastAttemptAtMillis).toLocaleTimeString(locale, { hour: '2-digit', minute: '2-digit' }),
            )}
          </p>
        )}
      </div>
    </SheetDialog>
  )
}
