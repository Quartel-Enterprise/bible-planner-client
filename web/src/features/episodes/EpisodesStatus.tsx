import { CloudOff, ShieldAlert, type LucideIcon } from 'lucide-react'

import { LoadingState } from '@/components/LoadingState'
import { SkeletonBlock } from '@/components/SkeletonBlock'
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
 * checking the connection won't help.
 */
export function EpisodesFailed({ isAppCheckRejected, onRetry }: { isAppCheckRejected: boolean; onRetry: () => void }) {
  const { episodes: strings } = useMessages()
  return isAppCheckRejected ? (
    <EpisodesMessage Icon={ShieldAlert} message={strings.appCheckFailed} onRetry={onRetry} />
  ) : (
    <EpisodesMessage Icon={CloudOff} message={strings.failed} onRetry={onRetry} />
  )
}

/** A list of episodes or series while it loads: rows as shapes. */
export function EpisodesSkeleton() {
  return (
    <div className="flex flex-col gap-3">
      <LoadingState isVisuallyHidden />
      <SkeletonBlock className="mt-1 h-3 w-32" />
      <SkeletonBlock className="h-24" />
      <SkeletonBlock className="mt-3 h-3 w-24" />
      <SkeletonBlock className="h-[220px]" />
    </div>
  )
}
