import { ListeningMiniPlayerPresenter, loadBookNames, type JsListeningPlayer } from 'bibleplanner-shared'
import { useEffect, type ReactNode } from 'react'

import { useBookNames } from '@/bridge/useBookNames'
import { usePresenter, useWatch } from '@/bridge/usePresenter'
import { useRootSnackbar } from '@/components/RootSnackbar'
import { useMessages } from '@/i18n/I18nProvider'
import { ListeningMiniPlayer } from '@/components/listening/ListeningMiniPlayer'
import type { MiniPlayerEventKey } from '@/components/listening/model'

/*
 * Why: listening goes on once the reader closes, so the app keeps a mini player over every screen while a chapter
 * plays, as the other UIs' roots do, over the shared ListeningMiniPlayerViewModel. It stands on the phone's bottom
 * navigation and beside the rail, and steps aside while a reader on top draws its own (the ViewModel's player is then
 * null). RootMiniPlayerSlot draws what this returns, and its height pads the page's end and lifts the snackbar.
 */
export function useRootListeningMiniPlayer(): ReactNode {
  const presenter = usePresenter(() => new ListeningMiniPlayerPresenter())
  const player = useWatch(presenter, (p, onChange: (player: JsListeningPlayer | null | undefined) => void) =>
    p.observePlayer(onChange),
  )
  const bookNames = useBookNames(loadBookNames)
  const showMessage = useRootSnackbar()
  const { listening: strings } = useMessages()
  useEffect(() => {
    if (!presenter) return
    const watch = presenter.observeSleepTimerEnded(() => {
      showMessage(strings.sleepTimerEnded)
    })
    return () => {
      watch.cancel()
    }
  }, [presenter, showMessage, strings])
  if (!presenter || !player) return null
  return (
    <ListeningMiniPlayer
      player={player}
      bookNames={bookNames}
      onEvent={(key: MiniPlayerEventKey) => {
        presenter.handleMiniPlayerEvent(key)
      }}
    />
  )
}
