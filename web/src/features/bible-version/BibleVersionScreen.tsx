import { BibleVersionPresenter, type JsBibleVersionsState } from 'bibleplanner-shared'

import { LoadingState } from '@/components/LoadingState'
import { usePresenter, useWatch } from '@/bridge/usePresenter'
import { BibleVersionContent } from './BibleVersionContent'

/**
 * The Bible versions over the shared BibleVersionViewModel, through its presenter: a screen, or with isDialog a dialog
 * over the screen below; the presenter stays when the window changes between them.
 */
export function BibleVersionScreen({ isDialog }: { isDialog: boolean }) {
  const presenter = usePresenter(() => new BibleVersionPresenter())
  const state = useWatch(presenter, (p, onChange: (state: JsBibleVersionsState) => void) => p.observeState(onChange))
  // Why: until the presenter exists there is nothing to send events to, and no state to draw anyway.
  if (!presenter) return isDialog ? null : <LoadingState />
  return <BibleVersionContent state={state} events={presenter} isDialog={isDialog} />
}
