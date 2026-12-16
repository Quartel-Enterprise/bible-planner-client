import { CircleCheck, CloudOff, Loader2 } from 'lucide-react'
import { useEffect } from 'react'

import { Button } from '@/components/ui/button'
import { useMessages } from '@/i18n/I18nProvider'

/** How long a snackbar stays, as Material's short duration plus time to read it. */
export const SNACKBAR_DURATION_MS = 4000

/** A message to show; a new id is a new message, even with the same text as the one shown. */
export interface SnackbarMessage {
  readonly id: number
  readonly text: string
}

/** The first sync after a sign-in, which the app's snackbar shows between messages. */
export type SyncStatus = 'bringingData' | 'allSet' | 'failed'

interface Props {
  /** The message shown, null when there is none. */
  message: SnackbarMessage | null
  dismissLabel: string
  onDismiss: () => void
  /** Shown while no message is; it has no button and goes away by itself. */
  syncStatus?: SyncStatus | null
}

/*
 * Why: the web's take on the other UIs' snackbar: a polite live region that a screen reader announces without moving
 * focus, gone after a few seconds or when dismissed. The region stays in the page so the announcement isn't lost, and
 * each message replaces the shown one's node, so a repeated text restarts its time and is announced again. It stands
 * on --bottom-overlay-height, so an overlay fixed over the page's bottom (the verse selection panel) never hides it,
 * on --reader-bar-height, the reader's bar of actions at the phone's bottom, which that panel covers when both show,
 * and on --bottom-bar-height, so it never hides the phone's bottom navigation either, nor the mini player that floats
 * on it while a chapter plays (--mini-player-height). It starts after --rail-width, so
 * it centers on the content beside the main screen's rail.
 */
export function Snackbar({ message, dismissLabel, onDismiss, syncStatus = null }: Props) {
  useEffect(() => {
    if (message === null) return
    const timeout = window.setTimeout(onDismiss, SNACKBAR_DURATION_MS)
    return () => {
      window.clearTimeout(timeout)
    }
  }, [message, onDismiss])

  return (
    <div className="pointer-events-none fixed right-0 left-[var(--rail-width,0px)] bottom-[calc(1rem+max(var(--bottom-overlay-height,0px),var(--reader-bar-height,0px))+var(--bottom-bar-height,0px)+var(--mini-player-height,0px))] z-40 grid justify-items-center px-4">
      <div role="status" aria-live="polite" className="flex justify-center [grid-area:1/1] self-end">
        {message !== null && (
          <div
            key={message.id}
            className="pointer-events-auto flex max-w-lg items-center gap-3 rounded-lg bg-foreground py-2 pr-2 pl-4 text-sm text-background shadow-lg"
          >
            <span>{message.text}</span>
            <Button
              variant="ghost"
              size="sm"
              className="text-background hover:bg-background/15 hover:text-background"
              onClick={onDismiss}
            >
              {dismissLabel}
            </Button>
          </div>
        )}
      </div>
      {/*
       * Why: a live region of its own that stays while the sync lasts, only faded under a message, so a message
       * coming and going never makes a screen reader say the status again.
       */}
      {syncStatus !== null && (
        <div
          role="status"
          aria-live="polite"
          className={`flex justify-center [grid-area:1/1] self-end transition-opacity ${message === null ? '' : 'opacity-0'}`}
        >
          <SyncStatusBar status={syncStatus} />
        </div>
      )}
    </div>
  )
}

function SyncStatusBar({ status }: { status: SyncStatus }) {
  const { syncStatus: strings } = useMessages()
  return (
    <div className="flex max-w-lg items-center gap-3 rounded-lg bg-foreground py-3 pr-4 pl-4 text-sm text-background shadow-lg">
      {status === 'bringingData' && <Loader2 aria-hidden className="size-4 shrink-0 animate-spin" />}
      {status === 'allSet' && <CircleCheck aria-hidden className="size-4 shrink-0" />}
      {status === 'failed' && <CloudOff aria-hidden className="size-4 shrink-0" />}
      <span>{strings[status]}</span>
    </div>
  )
}
