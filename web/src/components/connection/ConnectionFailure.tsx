import { RefreshCw } from 'lucide-react'
import { useEffect, useRef } from 'react'

import { Button } from '@/components/ui/button'
import { useMessages } from '@/i18n/I18nProvider'
import type { ConnectionSubjectKey } from '@/i18n/messages'
import { ConnectionAnimation } from './ConnectionAnimation'
import { useConnectionActions } from './connectionActions'
import { connectionCauseText } from './format'

/**
 * What a screen shows when the connection kept it from loading: subject says what is missing and the cause explains
 * it. It tries again by itself once what failed works, and a button opens the page that explains what still does.
 */
export function ConnectionFailure({
  cause,
  subject,
  onRetry,
}: {
  cause: string
  subject: ConnectionSubjectKey
  onRetry: () => void
}) {
  const { connection: strings } = useMessages()
  const actions = useConnectionActions()
  const onRetryRef = useRef(onRetry)
  useEffect(() => {
    onRetryRef.current = onRetry
  })
  useEffect(() => actions?.addShownFailure(), [actions])
  useEffect(() => {
    const watch = actions?.observeFixed(cause, () => {
      onRetryRef.current()
    })
    return () => {
      watch?.cancel()
    }
  }, [actions, cause])
  const text = connectionCauseText(cause, strings)
  return (
    <section role="status" className="mx-auto flex max-w-sm flex-col items-center gap-3 px-6 py-10 text-center">
      <ConnectionAnimation cause={cause} className="max-w-65" />
      <h2 className="text-xl font-semibold">{text.title}</h2>
      <p className="text-sm text-muted-foreground">
        {strings.subjects[subject]} {text.message}
      </p>
      <Button size="lg" className="mt-3" onClick={onRetry}>
        <RefreshCw aria-hidden />
        {strings.retry}
      </Button>
      {actions && (
        <Button
          variant="ghost"
          onClick={() => {
            actions.openTrouble(cause)
          }}
        >
          {strings.understand}
        </Button>
      )}
      {cause === 'offline' && <p className="text-xs text-muted-foreground">{strings.autoRetry}</p>}
    </section>
  )
}
