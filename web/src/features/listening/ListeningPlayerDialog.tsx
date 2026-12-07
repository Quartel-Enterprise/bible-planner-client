import { ListeningPlayerPresenter, loadBookNames, type JsListeningPlayerState } from 'bibleplanner-shared'

import { useBookNames } from '@/bridge/useBookNames'
import { usePresenter, useWatch } from '@/bridge/usePresenter'
import { ListeningPlayerContent } from './ListeningPlayerContent'

/** The listening player sheet over the shared ChapterListeningPlayerViewModel, through its presenter. */
export function ListeningPlayerDialog() {
  const presenter = usePresenter(() => new ListeningPlayerPresenter())
  const state = useWatch(presenter, (p, onChange: (state: JsListeningPlayerState) => void) => p.observeState(onChange))
  const bookNames = useBookNames(loadBookNames)
  if (!presenter) return null
  return <ListeningPlayerContent state={state} bookNames={bookNames} events={presenter} />
}
