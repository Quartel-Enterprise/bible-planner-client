import { fireEvent, render, screen } from '@testing-library/react'
import { afterEach, describe, expect, it, vi } from 'vitest'

import { aDrawing } from '@/components/note-drawing/testData'
import { verseElementId } from './format'
import type { MarginNote } from './model'
import { NoteMargin, type ChapterMargin } from './NoteMargin'
import { ReadContent } from './ReadContent'
import { aChapter, aState, aVerse, bookNames, fakeEvents, someSettings } from './testData'
import { marginWidth } from './useMarginWidth'

function aMarginNote(overrides: Partial<MarginNote> = {}): MarginNote {
  return {
    noteId: 'note-1',
    firstVerseNumber: 1,
    verseNumbers: '1',
    text: 'It was good',
    drawing: null,
    drawingStatus: 'none',
    ...overrides,
  }
}

const chapter = aChapter()

/** The chapter at the page's top 100, its verses 30 apart, and every note 50 high; or none, under another screen. */
function layOut({ width = 600 } = {}) {
  vi.spyOn(HTMLElement.prototype, 'offsetWidth', 'get').mockReturnValue(width)
  vi.spyOn(HTMLElement.prototype, 'offsetHeight', 'get').mockReturnValue(50)
  vi.spyOn(HTMLElement.prototype, 'getBoundingClientRect').mockImplementation(function (this: HTMLElement) {
    const verse = Number(this.closest('[data-top]')?.getAttribute('data-top') ?? 100)
    return new DOMRect(0, verse, 600, 20)
  })
}

function renderMargin(notes: MarginNote[]) {
  const onNoteClick = vi.fn<(noteId: string) => void>()
  render(
    <section aria-label="Genesis 1">
      {[1, 2, 3].map((number) => (
        <div key={number} id={verseElementId(chapter, number)}>
          <p data-top={100 + number * 30}>Verse</p>
        </div>
      ))}
      <NoteMargin chapter={chapter} notes={notes} onNoteClick={onNoteClick} />
    </section>,
  )
  return onNoteClick
}

describe('NoteMargin', () => {
  afterEach(() => {
    vi.restoreAllMocks()
  })

  it('shows what was typed and what was written by hand, and opens the note clicked', () => {
    const onNoteClick = renderMargin([
      aMarginNote(),
      aMarginNote({ noteId: 'note-2', firstVerseNumber: 2, verseNumbers: '2-3', text: '', drawing: aDrawing(), drawingStatus: 'ready' }),
    ])

    expect(screen.getByRole('complementary', { name: 'Margin · read-only' })).toBeTruthy()
    expect(screen.getByRole('button', { name: /v\. 1.*It was good/ })).toBeTruthy()
    fireEvent.click(screen.getByRole('button', { name: /v\. 2-3.*Handwritten/ }))
    expect(onNoteClick.mock.calls).toEqual([['note-2']])
  })

  it('puts a note beside its verse, or under the one before when they would touch', () => {
    layOut()
    renderMargin([
      aMarginNote(),
      aMarginNote({ noteId: 'note-2', firstVerseNumber: 2 }),
      aMarginNote({ noteId: 'note-3', firstVerseNumber: 3 }),
    ])

    expect(screen.getAllByRole('listitem').map((item) => item.style.top)).toEqual(['30px', '96px', '162px'])
    expect(screen.getByRole('region', { name: 'Genesis 1' }).style.minHeight).toBe('228px')
  })

  it('leaves its places alone while another screen covers the reader', () => {
    layOut({ width: 0 })
    renderMargin([aMarginNote()])

    expect(screen.getByRole('listitem').style.top).toBe('')
    expect(screen.getByRole('region', { name: 'Genesis 1' }).style.minHeight).toBe('')
  })

  it.each([
    { place: 'scrolled past', top: -300, scrolls: [40, -40] },
    { place: 'reaching the lower half of the window', top: -20, height: 700, scrolls: [] },
    { place: 'whose start is on screen', top: 10, scrolls: [] },
  ])('scrolls by the room its notes take only for a chapter $place', async ({ top, height = 100, scrolls }) => {
    layOut()
    vi.spyOn(HTMLElement.prototype, 'getBoundingClientRect').mockImplementation(function (this: HTMLElement) {
      return new DOMRect(0, top, 600, this.style.minHeight === '' ? height : height + 40)
    })
    const scrollBy = vi.spyOn(window, 'scrollBy').mockImplementation(() => {})
    const tree = (notes: MarginNote[]) => (
      <section>
        <NoteMargin chapter={chapter} notes={notes} onNoteClick={() => {}} />
      </section>
    )
    const { rerender } = render(tree([aMarginNote()]))
    rerender(tree([aMarginNote({ text: 'Changed' })]))
    rerender(tree([]))
    await Promise.resolve()

    expect(scrollBy.mock.calls).toEqual(scrolls.map((change) => [{ top: change, behavior: 'instant' }]))
  })

  it('leaves the page where it is when its chapter goes away', async () => {
    layOut()
    vi.spyOn(HTMLElement.prototype, 'getBoundingClientRect').mockImplementation(function (this: HTMLElement) {
      return new DOMRect(0, -300, 600, this.style.minHeight === '' ? 100 : 140)
    })
    const scrollBy = vi.spyOn(window, 'scrollBy').mockImplementation(() => {})
    const { unmount } = render(
      <section>
        <NoteMargin chapter={chapter} notes={[aMarginNote()]} onNoteClick={() => {}} />
      </section>,
    )
    scrollBy.mockClear()
    unmount()
    await Promise.resolve()

    expect(scrollBy).not.toHaveBeenCalled()
  })

  it('finds its verses in its own chapter while a covered reader has the same one', () => {
    layOut()
    render(
      <div hidden>
        <div id={verseElementId(chapter, 1)}>
          <p data-top={0}>Covered</p>
        </div>
      </div>,
    )
    renderMargin([aMarginNote()])

    expect(screen.getByRole('listitem').style.top).toBe('30px')
  })

  it('places its notes again when the text reflows in a chapter that keeps its height', () => {
    const observed: Element[] = []
    vi.stubGlobal(
      'ResizeObserver',
      class {
        observe(element: Element) {
          observed.push(element)
        }
        disconnect() {}
      },
    )
    renderMargin([aMarginNote()])
    vi.unstubAllGlobals()

    expect(observed).toContain(document.getElementById(verseElementId(chapter, 1)))
    expect(observed).toContain(screen.getByRole('listitem'))
  })

  it('takes no room in a chapter with no notes', () => {
    renderMargin([])

    expect(screen.queryByRole('complementary')).toBeNull()
  })
})

describe('the reader', () => {
  const Margin = () => <aside data-note-margin>Notes</aside>
  /** Whether the mark's chapter holds a margin with notes, which is what hides it. */
  const isMarkHidden = () => {
    const mark = screen.getByLabelText('Open note')
    expect(mark.className).toContain('group-has-data-note-margin/chapter:invisible')
    return mark.closest('.group\\/chapter')?.querySelector('[data-note-margin]') != null
  }
  const noted = aChapter({ verses: [aVerse({ hasNoteIcon: true })] })

  /** Lays the text's right edge out this far from what holds it. */
  function renderReader(freeRoom: number, settings = someSettings(), ShownMargin: ChapterMargin = Margin) {
    vi.stubGlobal(
      'ResizeObserver',
      class {
        observe() {}
        disconnect() {}
      },
    )
    vi.spyOn(HTMLElement.prototype, 'offsetWidth', 'get').mockReturnValue(1000)
    vi.spyOn(HTMLElement.prototype, 'getBoundingClientRect').mockImplementation(function (this: HTMLElement) {
      return new DOMRect(0, 0, this.tagName === 'MAIN' ? 1000 - freeRoom : 1000, 100)
    })
    render(
      <ReadContent
        state={aState({ chapters: [noted], settings })}
        bookNames={bookNames}
        events={fakeEvents()}
        Margin={ShownMargin}
      />,
    )
  }

  afterEach(() => {
    vi.restoreAllMocks()
    vi.unstubAllGlobals()
  })

  it('shows the notes in the margin instead of behind their marks when there is room beside the text', () => {
    renderReader(260)

    expect(screen.getByText('Notes')).toBeTruthy()
    expect(isMarkHidden()).toBe(true)
  })

  it('keeps the marks until the margin has notes to show', () => {
    renderReader(260, someSettings(), () => null)

    expect(isMarkHidden()).toBe(false)
  })

  it('keeps them behind the marks when there is none', () => {
    renderReader(200)

    expect(screen.queryByText('Notes')).toBeNull()
    expect(isMarkHidden()).toBe(false)
  })

  it('leaves the margin out while the marks are off or the ruler is on', () => {
    renderReader(260, someSettings({ isNoteIconEnabled: false }))
    renderReader(260, someSettings({ isRulerEnabled: true }))

    expect(screen.queryByText('Notes')).toBeNull()
  })
})

describe('marginWidth', () => {
  it('fits from 220 of free room, no wider than a note reads well', () => {
    expect(marginWidth(219)).toBe(0)
    expect(marginWidth(220)).toBe(180)
    expect(marginWidth(900)).toBe(280)
  })
})
