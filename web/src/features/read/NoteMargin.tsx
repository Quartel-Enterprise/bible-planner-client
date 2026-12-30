import { Pencil } from 'lucide-react'
import { useLayoutEffect, useRef, type ComponentType } from 'react'

import { NoteDrawingPreview } from '@/components/note-drawing/NoteDrawingPreview'
import { useMessages } from '@/i18n/I18nProvider'
import { verseElementId } from './format'
import type { MarginNote, ReadChapter } from './model'

/** The room between two notes that would touch, in pixels. */
const NOTE_GAP = 16

/** Draws one chapter's margin, bringing its notes: ReadScreen gives the one over the shared library. */
export type ChapterMargin = ComponentType<{ chapter: ReadChapter }>

/*
 * Why: the text reads on below a chapter's end, so one scrolled past, that ends above the middle of the window, would
 * move what is being read as it grows or shrinks; the page scrolls by as much instead, since the reader turns the
 * browser's own anchoring off. One whose start is still on screen stays put: scrolling would take that start away.
 */
function setSectionMinHeight(section: HTMLElement, minHeight: string) {
  const before = section.getBoundingClientRect()
  section.style.minHeight = minHeight
  const change = section.getBoundingClientRect().height - before.height
  const isScrolledPast = before.top < 0 && before.bottom < window.innerHeight / 2
  if (change !== 0 && isScrolledPast) window.scrollBy({ top: change, behavior: 'instant' })
}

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
      // Why: a screen covered by another has no layout, and must keep its height to come back where it was left.
      if (section.offsetWidth === 0) return
      const sectionTop = section.getBoundingClientRect().top
      // Why: every place is read before any is written, so the page is laid out once rather than once per note.
      const measured = items.map((item, index) => {
        const verseNumber = notes[index]?.firstVerseNumber
        const verse =
          verseNumber === undefined
            ? null
            : // Why: a reader covered by this one may have the same chapter, with the same ids, and no layout.
              section.querySelector(`[id="${verseElementId({ bookId, chapterNumber }, verseNumber)}"]`)
        // Why: a verse that opens a passage has the passage's title above its text.
        const text = verse?.querySelector('p') ?? verse
        return {
          item,
          verseTop: text ? text.getBoundingClientRect().top - sectionTop : 0,
          height: item.offsetHeight,
        }
      })
      let freeFrom = 0
      measured.forEach(({ item, verseTop, height }) => {
        const top = Math.max(freeFrom, verseTop)
        item.style.top = `${String(top)}px`
        freeFrom = top + height + NOTE_GAP
      })
      setSectionMinHeight(section, `${String(freeFrom)}px`)
    }
    place()
    const observer = typeof ResizeObserver === 'function' ? new ResizeObserver(place) : null
    // Why: a chapter as tall as its notes keeps its height when its text reflows, so the text is watched, not the chapter.
    const texts = Array.from(section.children).filter((child) => !child.contains(list))
    ;[...texts, ...items].forEach((element) => observer?.observe(element))
    return () => {
      observer?.disconnect()
    }
  }, [bookId, chapterNumber, notes])

  const hasNotes = notes.length > 0
  // Why: apart from the places, so a note that changes doesn't take the room away and give it back, moving the page.
  useLayoutEffect(() => {
    const section = listRef.current?.closest('section')
    if (!hasNotes || !section) return
    return () => {
      // Why: only once React is done, to tell a margin that went from a chapter that did, which must not move the page.
      queueMicrotask(() => {
        const isMarginGone = section.isConnected && !section.querySelector('[data-note-margin]')
        if (isMarginGone) setSectionMinHeight(section, '')
      })
    }
  }, [hasNotes])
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
    <aside
      data-note-margin
      aria-label={strings.margin}
      className="absolute top-0 left-full ml-6 w-(--note-margin-width) font-sans"
    >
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
