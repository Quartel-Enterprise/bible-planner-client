import {
  loadBookNames,
  ReadListeningPresenter,
  ReadPresenter,
  type JsReadListeningState,
  type JsReadRoute,
  type JsReadState,
} from 'bibleplanner-shared'
import { useEffect } from 'react'

import { LoadingState } from '@/components/LoadingState'
import { useRootSnackbar } from '@/components/RootSnackbar'
import { usePresenter, useWatch } from '@/bridge/usePresenter'
import { useBookNames } from '@/bridge/useBookNames'
import { useMessages } from '@/i18n/I18nProvider'
import { useIsTopScreen } from '@/navigation/screenVisibility'
import { LoadedNoteMargin } from './LoadedNoteMargin'
import { ReadContent } from './ReadContent'

/**
 * A Bible chapter over the shared ReadViewModel, through its presenter, with listening over the shared
 * ReadListeningViewModel beside it, as on the other UIs; the route is its back stack entry's.
 */
export function ReadScreen({ route }: { route: JsReadRoute }) {
  const presenter = usePresenter(() => new ReadPresenter(route))
  const state = useWatch(presenter, (p, onChange: (state: JsReadState) => void) => p.observeState(onChange))
  const listeningPresenter = usePresenter(() => new ReadListeningPresenter(route))
  const listening = useWatch(listeningPresenter, (p, onChange: (state: JsReadListeningState) => void) =>
    p.observeState(onChange),
  )
  const bookNames = useBookNames(loadBookNames)
  const showMessage = useRootSnackbar()
  const { listening: strings } = useMessages()
  const isTopScreen = useIsTopScreen()
  // Why: whether the reader is on top, from its loading state on, so the root's mini player steps aside at once.
  useEffect(() => {
    listeningPresenter?.handleShownChange(isTopScreen)
  }, [listeningPresenter, isTopScreen])
  // Why: the ViewModel tells only the reader on top that the sleep timer paused the chapter.
  useEffect(() => {
    if (!listeningPresenter || !isTopScreen) return
    const watch = listeningPresenter.observeSleepTimerEnded(() => {
      showMessage(strings.sleepTimerEnded)
    })
    return () => {
      watch.cancel()
    }
  }, [listeningPresenter, isTopScreen, showMessage, strings])
  // Why: until the presenter's first state there is nothing to draw, nor anything to send events to.
  if (!presenter || !state) return <LoadingState />
  return (
    <ReadContent
      state={state}
      bookNames={bookNames}
      events={presenter}
      listening={listening}
      listeningEvents={listeningPresenter}
      Margin={LoadedNoteMargin}
    />
  )
}
