import { SyncStatusPresenter } from 'bibleplanner-shared'

import { usePresenter, useWatch } from '@/bridge/usePresenter'
import type { SyncStatus } from '@/components/Snackbar'

/*
 * Why: the first sync after a sign-in brings the account's data a piece at a time, so the app's snackbar shows it
 * between messages, as the other UIs' roots do, over the shared SyncStatusViewModel: null while there is none.
 */
export function useRootSyncStatus(): SyncStatus | null {
  const presenter = usePresenter(() => new SyncStatusPresenter())
  const phase = useWatch(presenter, (p, onChange: (phase: string) => void) => p.observePhase(onChange))
  return toSyncStatus(phase)
}

export function toSyncStatus(phase: string | null): SyncStatus | null {
  if (phase === 'BRINGING_DATA') return 'bringingData'
  if (phase === 'ALL_SET') return 'allSet'
  if (phase === 'FAILED') return 'failed'
  return null
}
