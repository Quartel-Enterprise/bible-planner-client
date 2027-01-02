import { ConnectionPresenter } from 'bibleplanner-shared'
import { CircleUser, CloudOff } from 'lucide-react'
import { useEffect, useMemo, useState, type ReactNode } from 'react'

import { usePresenter, useWatch } from '@/bridge/usePresenter'
import { ConnectionActionsContext, type ConnectionActions } from '@/components/connection/connectionActions'
import { connectionNoticeText } from '@/components/connection/format'
import { RootSnackbarProvider } from '@/components/RootSnackbar'
import type { SyncStatus } from '@/components/Snackbar'
import { useMessages } from '@/i18n/I18nProvider'

/** The notice's key when the session ended without the person asking. */
const SESSION_LOST = 'session_lost'

/**
 * Gives every screen what its connection failure needs, and the app's snackbar the notice of an outage, which a screen
 * that already tells the failure hides.
 */
export function ConnectionProvider({ syncStatus, children }: { syncStatus: SyncStatus | null; children: ReactNode }) {
  const presenter = usePresenter(() => new ConnectionPresenter())
  const cause = useWatch(presenter, (p, onChange: (cause: string | null | undefined) => void) =>
    p.observeNotice(onChange),
  )
  const [shownFailures, setShownFailures] = useState(0)
  const actions = useMemo<ConnectionActions | null>(
    () =>
      presenter && {
        openTrouble: (failure) => {
          presenter.openTrouble(failure)
        },
        observeFixed: (failure, isCostly, onFixed) => presenter.observeFixed(failure, isCostly, onFixed),
        readAnimation: (failure, isDark) => presenter.readAnimation(failure, isDark),
        addShownFailure: () => {
          setShownFailures((count) => count + 1)
          return () => {
            setShownFailures((count) => count - 1)
          }
        },
      },
    [presenter],
  )
  const isFailureShown = shownFailures > 0
  useEffect(() => {
    presenter?.handleFailureScreenChange(isFailureShown)
  }, [presenter, isFailureShown])
  const { connection: strings } = useMessages()
  const notice = useMemo(() => {
    if (!presenter || cause == null) return null
    if (cause === SESSION_LOST) {
      return {
        Icon: CircleUser,
        text: strings.sessionLost,
        actionLabel: strings.sessionLostLogin,
        onAction: () => {
          presenter.handleNoticeLoginClick()
        },
      }
    }
    return {
      Icon: CloudOff,
      text: connectionNoticeText(cause, strings),
      actionLabel: strings.noticeUnderstand,
      onAction: () => {
        presenter.handleNoticeUnderstandClick()
      },
    }
  }, [presenter, cause, strings])
  return (
    <ConnectionActionsContext value={actions}>
      <RootSnackbarProvider syncStatus={syncStatus} connectionNotice={notice}>
        {children}
      </RootSnackbarProvider>
    </ConnectionActionsContext>
  )
}
