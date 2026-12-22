import { NoteDrawingPresenter, type JsNoteDrawingState } from 'bibleplanner-shared'
import { useEffect, useRef, useState } from 'react'

import { usePresenter, useWatch } from '@/bridge/usePresenter'
import { NoteDrawingPreview } from './NoteDrawingPreview'

const previewClass = 'h-14 w-full max-w-64'

function ObservedNoteDrawing({ noteId }: { noteId: string }) {
  const presenter = usePresenter(() => new NoteDrawingPresenter(noteId))
  const state = useWatch(presenter, (p, onChange: (state: JsNoteDrawingState) => void) => p.observeState(onChange))
  return <NoteDrawingPreview state={state} fit="content" className={previewClass} />
}

/**
 * One note's drawing at a list's size. The browser downloads it once its row comes near the screen, and the row keeps
 * its height meanwhile, so the list doesn't move under the reader.
 */
export function LoadedNoteDrawing({ noteId }: { noteId: string }) {
  const ref = useRef<HTMLSpanElement>(null)
  // Why: without IntersectionObserver (jsdom, an old browser) there is no telling, so the drawing loads at once.
  const [isNear, setIsNear] = useState(() => typeof IntersectionObserver === 'undefined')
  useEffect(() => {
    const element = ref.current
    if (!element || isNear) return
    const observer = new IntersectionObserver(
      (entries) => {
        if (entries.some((entry) => entry.isIntersecting)) setIsNear(true)
      },
      { rootMargin: '200px 0px' },
    )
    observer.observe(element)
    return () => {
      observer.disconnect()
    }
  }, [isNear])
  return (
    <span ref={ref} className="mt-1.5 block">
      {isNear ? (
        <ObservedNoteDrawing key={noteId} noteId={noteId} />
      ) : (
        <NoteDrawingPreview state={null} className={previewClass} />
      )}
    </span>
  )
}
