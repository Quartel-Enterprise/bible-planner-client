import { CloudOff, ShieldAlert, type LucideIcon } from 'lucide-react'

import { ConnectionFailure } from '@/components/connection/ConnectionFailure'
import { Button } from '@/components/ui/button'
import { useMessages } from '@/i18n/I18nProvider'

interface MessageProps {
  Icon: LucideIcon
  message: string
  /** Shows a retry button that calls it; left out where there is nothing to try again. */
  onRetry?: () => void
}

/** A whole screen's message, centered: the list failed to load, a search found nothing, a series isn't out yet. */
export function EpisodesMessage({ Icon, message, onRetry }: MessageProps) {
  const { episodes: strings } = useMessages()
  return (
    <div role="status" className="flex flex-col items-center gap-3 px-6 pt-16 text-center">
      <Icon aria-hidden className="size-10 text-muted-foreground" strokeWidth={1.6} />
      <p className="text-sm text-muted-foreground">{message}</p>
      {onRetry && (
        <Button variant="outline" onClick={onRetry}>
          {strings.retry}
        </Button>
      )}
    </div>
  )
}

/**
 * The episodes could not load. isAppCheckRejected says App Check refused the app, which has its own message, since
 * checking the connection won't help; cause is the connection's problem, when that is what failed.
 */
export function EpisodesFailed({
  isAppCheckRejected,
  cause,
  onRetry,
}: {
  isAppCheckRejected: boolean
  cause: string | null | undefined
  onRetry: () => void
}) {
  const { episodes: strings } = useMessages()
  if (!isAppCheckRejected && cause != null) {
    return <ConnectionFailure cause={cause} subject="episodes" onRetry={onRetry} />
  }
  return isAppCheckRejected ? (
    <EpisodesMessage Icon={ShieldAlert} message={strings.appCheckFailed} onRetry={onRetry} />
  ) : (
    <EpisodesMessage Icon={CloudOff} message={strings.failed} onRetry={onRetry} />
  )
}
