import { Pencil } from 'lucide-react'
import { useLayoutEffect, useRef, type ComponentType } from 'react'

import { NoteDrawingPreview } from '@/features/note-drawing/NoteDrawingPreview'
import { useMessages } from '@/i18n/I18nProvider'
import { verseElementId } from './format'
import type { MarginNote, ReadChapter } from './model'

/** The room between two notes that would touch, in pixels. */
const NOTE_GAP = 16

/** Draws one chapter's margin, bringing its notes: ReadScreen gives the one over the shared library. */
export type ChapterMargin = ComponentType<{ chapter: ReadChapter }>

/*
 * Why: a note goes beside its verse, whose place only the laid out page knows, and under the note before it when that
 * one is longer than its verse. The places are written straight to the elements, before the page is painted, and again
 * whenever the text or a note changes size (another font, a drawing that arrives). Notes that reach past the chapter's
 * end make it taller, so they never run into the next one's.
 */
function useNotesBesideVerses(chapter: ReadChapter, notes: readonly MarginNote[]) {
  const listRef = useRef<HTMLUListElement>(null)
  const { bookId, chapterNumber } = chapter
  useLayoutEffect(() => {
    const list = listRef.current
    const section = list?.closest('section')
    if (!list || !section) return
    const items = Array.from(list.children).filter((child) => child instanceof HTMLElement)
    const place = () => {
      const sectionTop = section.getBoundingClientRect().top
      let freeFrom = 0
      items.forEach((item, index) => {
        const verseNumber = notes[index]?.firstVerseNumber
        const verse =
          verseNumber === undefined ? null : document.getElementById(verseElementId({ bookId, chapterNumber }, verseNumber))
        // Why: a verse that opens a passage has the passage's title above its text.
        const text = verse?.querySelector('p') ?? verse
        const top = Math.max(freeFrom, text ? text.getBoundingClientRect().top - sectionTop : 0)
        item.style.top = `${String(top)}px`
        freeFrom = top + item.offsetHeight + NOTE_GAP
      })
      section.style.minHeight = `${String(freeFrom)}px`
    }
    place()
    const observer = typeof ResizeObserver === 'function' ? new ResizeObserver(place) : null
    observer?.observe(section)
    items.forEach((item) => observer?.observe(item))
    return () => {
      observer?.disconnect()
      section.style.minHeight = ''
    }
  }, [bookId, chapterNumber, notes])
  return listRef
}

/**
 * A chapter's notes beside its verses, on a window with room for them: what was typed and what was written by hand on
 * another device. Read-only; a click opens the note.
 */
export function NoteMargin({
  chapter,
  notes,
  onNoteClick,
}: {
  chapter: ReadChapter
  notes: readonly MarginNote[]
  onNoteClick: (noteId: string) => void
}) {
  const strings = useMessages().noteDrawing
  const listRef = useNotesBesideVerses(chapter, notes)
  if (notes.length === 0) return null
  return (
    <aside aria-label={strings.margin} className="absolute top-0 left-full ml-6 w-(--note-margin-width) font-sans">
      <p
        aria-hidden
        className="absolute top-12 flex items-center gap-2 text-[11px] font-semibold tracking-wider text-muted-foreground uppercase"
      >
        <Pencil className="size-3" />
        {strings.margin}
      </p>
      <ul ref={listRef}>
        {notes.map((note) => (
          <li key={note.noteId} className="absolute inset-x-0">
            <button
              type="button"
              className="-mx-2 flex w-[calc(100%+1rem)] flex-col gap-1 rounded-lg px-2 py-1.5 text-left outline-none hover:bg-accent/50 focus-visible:ring-[3px] focus-visible:ring-ring/50"
              onClick={() => {
                onNoteClick(note.noteId)
              }}
            >
              <span className="text-[11px] font-semibold text-muted-foreground">
                {strings.marginVerses(note.verseNumbers)}
              </span>
              {note.text !== '' && (
                <span className="line-clamp-6 text-[13px] leading-[18px] whitespace-pre-line text-muted-foreground">
                  {note.text}
                </span>
              )}
              <NoteDrawingPreview state={note} className="max-h-60 w-full" />
            </button>
          </li>
        ))}
      </ul>
    </aside>
  )
}
