import { ConnectionPresenter } from 'bibleplanner-shared'
import { useMemo, useState, type ReactNode } from 'react'

import { usePresenter, useWatch } from '@/bridge/usePresenter'
import { ConnectionActionsContext, type ConnectionActions } from '@/components/connection/connectionActions'
import { RootSnackbarProvider } from '@/components/RootSnackbar'
import type { SyncStatus } from '@/components/Snackbar'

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
        observeFixed: (failure, onFixed) => presenter.observeFixed(failure, onFixed),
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
  const notice = useMemo(
    () =>
      presenter && cause != null && shownFailures === 0
        ? {
            cause,
            onUnderstand: () => {
              presenter.handleNoticeUnderstandClick()
            },
          }
        : null,
    [presenter, cause, shownFailures],
  )
  return (
    <ConnectionActionsContext value={actions}>
      <RootSnackbarProvider syncStatus={syncStatus} connectionNotice={notice}>
        {children}
      </RootSnackbarProvider>
    </ConnectionActionsContext>
  )
}
