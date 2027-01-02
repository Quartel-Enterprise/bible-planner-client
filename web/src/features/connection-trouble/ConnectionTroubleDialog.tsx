import { ConnectionTroublePresenter, type JsConnectionTroubleRoute } from 'bibleplanner-shared'

import { usePresenter, useWatch } from '@/bridge/usePresenter'
import { ConnectionTroubleContent, type ConnectionTroubleState } from './ConnectionTroubleContent'

/** The page about the connection over the shared ConnectionTroubleViewModel, through its presenter. */
export function ConnectionTroubleDialog({ route }: { route: JsConnectionTroubleRoute }) {
  const presenter = usePresenter(() => new ConnectionTroublePresenter(route))
  const state = useWatch(presenter, (p, onChange: (state: ConnectionTroubleState) => void) => p.observeState(onChange))
  if (!presenter || !state) return null
  return <ConnectionTroubleContent state={state} events={presenter} />
}
