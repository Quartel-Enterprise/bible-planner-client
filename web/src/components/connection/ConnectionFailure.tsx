import { RefreshCw } from 'lucide-react'
import { useEffect } from 'react'

import { Button } from '@/components/ui/button'
import { useMessages } from '@/i18n/I18nProvider'
import type { ConnectionSubjectKey } from '@/i18n/messages'
import { useIsTopScreen } from '@/navigation/screenVisibility'
import { ConnectionAnimation } from './ConnectionAnimation'
import { useConnectionActions } from './connectionActions'
import { connectionCauseText } from './format'
import { useRetryWhenFixed } from './useRetryWhenFixed'

/**
 * What a screen shows when the connection kept it from loading: subject says what is missing and the cause explains
 * it. It tries again by itself once what failed works, and a button opens the page that explains what still does.
 */
export function ConnectionFailure({
  cause,
  subject,
  onRetry,
  retriesByItself = true,
  onFixed = onRetry,
  onReadDownloaded,
}: {
  cause: string
  subject: ConnectionSubjectKey
  onRetry: () => void
  /** False where trying again alone would start a download nobody asked for. */
  retriesByItself?: boolean
  /** What trying again alone does, where it isn't what the button does. */
  onFixed?: () => void
  /** Shows the text in a version already here, in place of the page about the connection. */
  onReadDownloaded?: (() => void) | undefined
}) {
  const { connection: strings } = useMessages()
  const actions = useConnectionActions()
  const isTop = useIsTopScreen()
  useEffect(() => (isTop ? actions?.addShownFailure() : undefined), [actions, isTop])
  useRetryWhenFixed(retriesByItself && isTop ? cause : null, subject === 'study', onFixed)
  const text = connectionCauseText(cause, strings)
  const message = subject === 'chapter' && cause === 'server' ? strings.serverChapterMessage : text.message
  return (
    <section role="status" className="mx-auto flex max-w-sm flex-col items-center gap-3 px-6 py-10 text-center">
      <ConnectionAnimation cause={cause} className="max-w-65" />
      <h2 className="text-xl font-semibold">{text.title}</h2>
      <p className="text-sm text-muted-foreground">
        {strings.subjects[subject]} {message}
      </p>
      <Button size="lg" className="mt-3" onClick={onRetry}>
        <RefreshCw aria-hidden />
        {strings.retry}
      </Button>
      {onReadDownloaded && (
        <Button variant="ghost" onClick={onReadDownloaded}>
          {strings.readDownloaded}
        </Button>
      )}
      {actions && !onReadDownloaded && (
        <Button
          variant="ghost"
          onClick={() => {
            actions.openTrouble(cause)
          }}
        >
          {strings.understand}
        </Button>
      )}
      {/* Why: an AI request that failed alone is not repeated, so the study promises it only for a lost network. */}
      {retriesByItself && (subject !== 'study' || cause === 'offline') && (
        <p className="text-xs text-muted-foreground">{cause === 'offline' ? strings.autoRetry : strings.autoRetryAlone}</p>
      )}
    </section>
  )
}
