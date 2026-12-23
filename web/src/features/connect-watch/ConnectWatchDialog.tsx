import { ConnectWatchPresenter, type JsConnectWatchState } from 'bibleplanner-shared'

import { useAction, usePresenter, useWatch } from '@/bridge/usePresenter'
import { useRootSnackbar } from '@/components/RootSnackbar'
import { useMessages } from '@/i18n/I18nProvider'
import { ConnectWatchContent } from './ConnectWatchContent'

/*
 * Why: the connect watch sheet over the shared ConnectWatchViewModel, through its presenter. The sheet closes as the
 * watch is connected, so the message that says so shows on the app's snackbar.
 */
export function ConnectWatchDialog() {
  const { connectWatch: strings } = useMessages()
  const showMessage = useRootSnackbar()
  const presenter = usePresenter(() => new ConnectWatchPresenter())
  const state = useWatch(presenter, (p, onChange: (state: JsConnectWatchState) => void) => p.observeState(onChange))
  useAction<ConnectWatchPresenter, string>(
    presenter,
    (p, onConnected) => p.observeConnected(onConnected),
    (deviceName) => {
      showMessage(strings.connected(deviceName))
    },
  )
  if (!presenter || !state) return null
  return <ConnectWatchContent state={state} events={presenter} />
}
