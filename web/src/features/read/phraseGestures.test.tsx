import { act, createEvent, fireEvent, render, screen } from '@testing-library/react'
import { afterEach, beforeEach, describe, expect, it, vi } from 'vitest'

import { ScreenVisibilityContext } from '@/navigation/screenVisibility'
import { setPhraseDragging, useShownAfterPhraseDrag } from '@/lib/phraseDrag'
import { revealSelectedPhrase } from '@/lib/revealPhrase'
import { layOutVerses } from './fakeTextLayout'
import { ReadContent } from './ReadContent'
import { aChapter, aState, aVerse, bookNames, fakeEvents } from './testData'
import type { ReadState } from './model'
import { versePointAt } from './versePosition'

// "In the beginning God created the heavens and the earth." over "The earth was without form."
function renderReader(state: ReadState = aState()) {
  const events = fakeEvents()
  const view = render(<ReadContent state={state} bookNames={bookNames} events={events} />)
  const words = (verse: number): HTMLElement => {
    const text = document.querySelectorAll<HTMLElement>('[data-verse-text]').item(verse - 1)
    return text
  }
  return { events, words, ...view }
}

type PointerType = 'mouse' | 'touch'

function pointer(type: 'pointerDown' | 'pointerMove' | 'pointerUp', at: Element | Window, x: number, y: number, pointerType: PointerType = 'mouse', buttons = 1) {
  const event = createEvent[type](at, { bubbles: true, button: 0 })
  for (const [key, value] of Object.entries({ pointerId: 1, isPrimary: true, pointerType, clientX: x, clientY: y, button: 0, buttons })) {
    Object.defineProperty(event, key, { value })
  }
  fireEvent(at, event)
}

function aPhraseState(start: number, end: number): ReadState {
  return aState({
    chapters: [
      aChapter({
        verses: [
          aVerse({ number: 1, text: 'In the beginning God', selectedPhrase: { start, end } }),
          aVerse({ number: 2, text: 'The earth was' }),
        ],
      }),
    ],
    phraseSelection: {
      bookId: 'GEN',
      chapterNumber: 1,
      startVerseNumber: 1,
      startOffset: start,
      endVerseNumber: 1,
      endOffset: end,
      quote: 'In the beginning God'.slice(start, end),
    },
  })
}

describe('selecting a phrase', () => {
  beforeEach(() => {
    vi.useFakeTimers()
    layOutVerses()
  })
  afterEach(() => {
    vi.useRealTimers()
    vi.restoreAllMocks()
    setPhraseDragging(false)
    window.getSelection()?.removeAllRanges()
  })

  it('reports a mouse drag from where it began, over another verse too, and drops the click that ends it', () => {
    const { events, words } = renderReader()

    pointer('pointerDown', words(1), 8, 1)
    pointer('pointerMove', window, 20, 1)
    pointer('pointerMove', window, 6, 2)
    pointer('pointerUp', window, 6, 2)
    fireEvent.click(words(2), { detail: 1, clientX: 6, clientY: 2 })

    expect(events.handlePhraseDrag.mock.calls).toEqual([
      ['GEN', 1, 1, 8, 1, 20],
      ['GEN', 1, 1, 8, 2, 6],
    ])
    expect(events.handleVerseTextClick).not.toHaveBeenCalled()
  })

  it('takes a press that trembles as a click on the word', () => {
    const { events, words } = renderReader()

    pointer('pointerDown', words(1), 8, 1)
    pointer('pointerMove', window, 10, 1)
    pointer('pointerUp', window, 10, 1)
    fireEvent.click(words(1), { detail: 1, clientX: 10, clientY: 1 })

    expect(events.handlePhraseDrag).not.toHaveBeenCalled()
    expect(events.handleVerseTextClick).toHaveBeenCalledExactlyOnceWith('GEN', 1, 1, 10)
  })

  it('takes a press that left the text and came back to its letter as a click on the word', () => {
    const { events, words } = renderReader()

    pointer('pointerDown', words(1), 8, 1)
    pointer('pointerMove', window, 8, -5)
    pointer('pointerMove', window, 8, 1)
    pointer('pointerUp', window, 8, 1)
    fireEvent.click(words(1), { detail: 1, clientX: 8, clientY: 1 })

    expect(events.handlePhraseDrag).not.toHaveBeenCalled()
    expect(events.handleVerseTextClick).toHaveBeenCalledExactlyOnceWith('GEN', 1, 1, 8)
  })

  it('reads a caret after the words, in the line that holds them, as the end of the text', () => {
    renderReader()
    const line = document.querySelector('[data-verse-line]')
    if (!line) throw new Error('No verse line')
    Object.assign(document, {
      caretRangeFromPoint: () => {
        const range = document.createRange()
        range.setStart(line, line.childNodes.length)
        return range
      },
    })

    expect(versePointAt(900, 1)?.offset).toBe('In the beginning God created the heavens and the earth.'.length)
  })

  it('leaves the drag where it was while the pointer is off the text or in another chapter', () => {
    const { events, words } = renderReader(
      aState({ chapters: [aChapter(), aChapter({ chapterNumber: 2 })] }),
    )

    pointer('pointerDown', words(1), 8, 1)
    pointer('pointerMove', window, 20, 0)
    pointer('pointerMove', window, 20, 3)

    expect(events.handlePhraseDrag).not.toHaveBeenCalled()
  })

  it('opens the word a finger holds and goes on with the finger, which a scroll does not take', () => {
    const { events, words } = renderReader()

    pointer('pointerDown', words(1), 8, 1, 'touch')
    act(() => {
      vi.advanceTimersByTime(500)
    })
    pointer('pointerMove', window, 20, 1, 'touch')

    expect(events.handleVerseTextHold).toHaveBeenCalledExactlyOnceWith('GEN', 1, 1, 8)
    expect(events.handlePhraseDrag).toHaveBeenCalledExactlyOnceWith('GEN', 1, 1, 8, 1, 20)
    expect(fireEvent.touchMove(words(1))).toBe(false)
  })

  it('lets a finger that moves at once scroll the page', () => {
    const { events, words } = renderReader()

    pointer('pointerDown', words(1), 8, 1, 'touch')
    pointer('pointerMove', window, 30, 1, 'touch')
    act(() => {
      vi.advanceTimersByTime(500)
    })

    expect(events.handleVerseTextHold).not.toHaveBeenCalled()
    expect(fireEvent.touchMove(words(1))).toBe(true)
  })

  it('selects the word of a double-click, where the first click was, though the text moved under the second', () => {
    const { events, words } = renderReader()

    fireEvent.click(words(1), { detail: 1, clientX: 8, clientY: 1 })
    fireEvent.click(words(2), { detail: 2, clientX: 40, clientY: 2 })
    fireEvent.doubleClick(words(2), { detail: 2, clientX: 40, clientY: 2 })
    fireEvent.click(words(2), { detail: 3, clientX: 40, clientY: 2 })

    expect(events.handleVerseTextClick).toHaveBeenCalledExactlyOnceWith('GEN', 1, 1, 8)
    expect(events.handleVerseTextHold).toHaveBeenCalledExactlyOnceWith('GEN', 1, 1, 8)
  })

  it('selects the verse from its number', () => {
    const { events } = renderReader()

    fireEvent.click(screen.getByText('2'), { detail: 1, clientX: 0, clientY: 2 })

    expect(events.handleVerseClick).toHaveBeenCalledExactlyOnceWith('GEN', 1, 2)
    expect(events.handleVerseTextClick).not.toHaveBeenCalled()
  })

  it('keeps the selection of the browser out of a press on a verse, and focuses the verse', () => {
    const { words } = renderReader()
    window.getSelection()?.selectAllChildren(words(2))

    const isAllowed = fireEvent.mouseDown(words(1), { button: 0 })

    expect(isAllowed).toBe(false)
    expect(window.getSelection()?.isCollapsed).toBe(true)
    expect(document.activeElement?.contains(words(1))).toBe(true)
  })

  it('moves an end of the phrase by its handle', () => {
    const { events } = renderReader(aPhraseState(3, 16))
    const end = document.querySelector('[data-phrase-handle="end"]')
    const phrase = document.querySelector('[data-selected-phrase]')
    if (!end || !phrase) throw new Error('No end handle')
    // Why: the phrase's last line, whose middle is on the first verse here.
    phrase.getClientRects = () => [new DOMRect(3, 0, 13, 2)] as unknown as DOMRectList

    pointer('pointerDown', end, 16, 30, 'touch')
    pointer('pointerMove', window, 21, 30, 'touch')

    expect(events.handlePhraseHandleMove).toHaveBeenCalledExactlyOnceWith('GEN', 1, false, 1, 20)
  })

  it('leaves the phrase alone on a tap on its handle', () => {
    const { events } = renderReader(aPhraseState(3, 16))
    const end = document.querySelector('[data-phrase-handle="end"]')
    const phrase = document.querySelector('[data-selected-phrase]')
    if (!end || !phrase) throw new Error('No end handle')
    phrase.getClientRects = () => [new DOMRect(3, 0, 13, 2)] as unknown as DOMRectList

    pointer('pointerDown', end, 16, 2, 'touch')
    pointer('pointerUp', window, 16, 2, 'touch')
    fireEvent.click(end, { detail: 1, clientX: 5, clientY: 2 })

    expect(events.handleVerseTextClick).not.toHaveBeenCalled()
    expect(events.handleVerseClick).not.toHaveBeenCalled()
  })

  it('stops dragging once the mouse moves with its button up', () => {
    const { events, words } = renderReader()

    pointer('pointerDown', words(1), 8, 1)
    pointer('pointerMove', window, 20, 1, 'mouse', 0)
    pointer('pointerMove', window, 30, 1)

    expect(events.handlePhraseDrag).not.toHaveBeenCalled()
  })

  describe('from the keyboard', () => {
    it('opens a phrase at the first word of the focused verse, or its last going back', () => {
      const { events } = renderReader()
      const verse = screen.getByRole('button', { name: /^2 The earth/ })

      fireEvent.keyDown(verse, { key: 'ArrowRight', shiftKey: true })
      fireEvent.keyDown(verse, { key: 'ArrowLeft', shiftKey: true })
      fireEvent.keyDown(verse, { key: 'ArrowRight' })

      expect(events.handleVerseTextHold.mock.calls).toEqual([
        ['GEN', 1, 2, 0],
        ['GEN', 1, 2, 22],
      ])
    })

    it('moves the end of the open phrase by a word, into the next verse too, and its start with Alt', () => {
      const { events } = renderReader(aPhraseState(7, 20))
      const verse = screen.getByRole('button', { name: /^1 In the/ })

      fireEvent.keyDown(verse, { key: 'ArrowRight', shiftKey: true })
      fireEvent.keyDown(verse, { key: 'ArrowLeft', shiftKey: true })
      fireEvent.keyDown(verse, { key: 'ArrowLeft', shiftKey: true, altKey: true })
      fireEvent.keyDown(verse, { key: 'ArrowRight', shiftKey: true, altKey: true })

      expect(events.handlePhraseHandleMove.mock.calls).toEqual([
        ['GEN', 1, false, 2, 1],
        ['GEN', 1, false, 1, 8],
        ['GEN', 1, true, 1, 3],
        ['GEN', 1, true, 1, 17],
      ])
    })

    it('leaves a phrase of one word as it is', () => {
      const { events } = renderReader(aPhraseState(7, 16))
      const verse = screen.getByRole('button', { name: /^1 In the/ })

      fireEvent.keyDown(verse, { key: 'ArrowLeft', shiftKey: true })
      fireEvent.keyDown(verse, { key: 'ArrowRight', shiftKey: true, altKey: true })

      expect(events.handlePhraseHandleMove).not.toHaveBeenCalled()
    })
  })

  describe('copying', () => {
    function copy(): { isLeftToBrowser: boolean; text: string | undefined } {
      const setData = vi.fn<(type: string, text: string) => void>()
      const isLeftToBrowser = fireEvent.copy(document.body, { clipboardData: { setData } })
      return { isLeftToBrowser, text: setData.mock.calls[0]?.[1] }
    }

    it('copies the selected phrase', () => {
      renderReader(aPhraseState(3, 16))

      expect(copy()).toEqual({ isLeftToBrowser: false, text: 'the beginning' })
    })

    it('leaves the copy to a dialog over the reader, and to a screen that covers it', () => {
      const state = aPhraseState(3, 16)
      const { unmount } = renderReader(state)
      const dialog = document.createElement('div')
      dialog.setAttribute('role', 'dialog')
      document.body.append(dialog)
      expect(copy().isLeftToBrowser).toBe(true)
      dialog.remove()
      expect(copy().isLeftToBrowser).toBe(false)
      unmount()

      render(
        <ScreenVisibilityContext value={false}>
          <ReadContent state={state} bookNames={bookNames} events={fakeEvents()} />
        </ScreenVisibilityContext>,
      )
      expect(copy().isLeftToBrowser).toBe(true)
    })

    it('leaves the copy to the browser with no phrase, or with a selection of its own', () => {
      const { unmount } = renderReader()
      expect(copy()).toEqual({ isLeftToBrowser: true, text: undefined })
      unmount()

      renderReader(aPhraseState(3, 16))
      window.getSelection()?.selectAllChildren(screen.getByRole('heading', { level: 2 }))
      expect(copy()).toEqual({ isLeftToBrowser: true, text: undefined })
    })
  })

  it('shows a panel once the drag that opened it ends, and keeps it through the next', () => {
    function Panel() {
      return useShownAfterPhraseDrag() ? <p>Panel</p> : null
    }
    setPhraseDragging(true)
    render(<Panel />)
    expect(screen.queryByText('Panel')).toBeNull()

    act(() => {
      setPhraseDragging(false)
    })
    expect(screen.getByText('Panel')).toBeTruthy()
    act(() => {
      setPhraseDragging(true)
    })
    expect(screen.getByText('Panel')).toBeTruthy()
  })
})

describe('drawing a phrase', () => {
  function backgrounds(): (readonly [string, string])[] {
    return [...document.querySelectorAll<HTMLElement>('[data-verse-text] > span')].map(
      (span) => [span.textContent, span.style.backgroundColor] as const,
    )
  }

  it('paints highlighted phrases in place of the color of the verse', () => {
    renderReader(
      aState({
        chapters: [
          aChapter({
            verses: [
              aVerse({
                text: 'In the beginning God',
                highlight: 'yellow',
                highlightRanges: [{ start: 3, end: 6, color: 'teal' }],
              }),
            ],
          }),
        ],
      }),
    )

    const [before, phrase, after] = backgrounds()
    expect([before?.[0], phrase?.[0], after?.[0]]).toEqual(['In ', 'the', ' beginning God'])
    expect(before?.[1]).toBe(after?.[1])
    expect(phrase?.[1]).not.toBe(before?.[1])
    expect(screen.getByRole('button', { name: /\(Highlighted\)\s*\(Phrase highlighted\)$/i })).toBeTruthy()
  })

  it('tints the selected phrase over a highlight, with a handle at each end, and says it', () => {
    const state = aPhraseState(3, 16)
    const [chapter] = state.chapters
    if (!chapter) throw new Error('No chapter')
    const verses = chapter.verses.map((verse, index) =>
      index === 0 ? { ...verse, highlightRanges: [{ start: 0, end: 6, color: 'teal' }] } : verse,
    )
    renderReader({ ...state, chapters: [{ ...chapter, verses }] })

    const selected = [...document.querySelectorAll('[data-selected-phrase]')]
    expect(selected.map((span) => span.textContent)).toEqual(['the', ' beginning'])
    expect(selected[0]?.querySelector('[data-phrase-handle="start"]')).toBeTruthy()
    expect(selected[1]?.querySelector('[data-phrase-handle="end"]')).toBeTruthy()
    expect(document.querySelectorAll('[data-phrase-handle]')).toHaveLength(2)
    expect(screen.getByText('Phrase selected: the beginning')).toBeTruthy()
  })

  it('says a phrase once the drag that selects it ends', () => {
    act(() => {
      setPhraseDragging(true)
    })
    renderReader(aPhraseState(3, 16))
    expect(screen.queryByText('Phrase selected: the beginning')).toBeNull()

    act(() => {
      setPhraseDragging(false)
    })
    expect(screen.getByText('Phrase selected: the beginning')).toBeTruthy()
  })

  it('shows the hint for a mouse until it is dismissed', () => {
    const { events } = renderReader(aState({ isPhraseHintShown: true }))

    expect(screen.getByText('Drag over the text to highlight just a phrase.')).toBeTruthy()
    fireEvent.click(screen.getByRole('button', { name: 'Got it' }))

    expect(events.handlePhraseHintDismissClick).toHaveBeenCalledOnce()
  })
})

describe('a panel opening over the phrase', () => {
  afterEach(() => {
    vi.restoreAllMocks()
  })

  it('scrolls the end of the phrase out from under it, only when it covers it', () => {
    const scrollBy = vi.spyOn(window, 'scrollBy').mockImplementation(() => undefined)
    renderReader(aPhraseState(3, 16))
    vi.spyOn(Element.prototype, 'getBoundingClientRect').mockReturnValue(new DOMRect(0, window.innerHeight - 220, 100, 20))

    revealSelectedPhrase(100)
    expect(scrollBy).not.toHaveBeenCalled()

    revealSelectedPhrase(300)
    expect(scrollBy).toHaveBeenCalledExactlyOnceWith({ top: 148, behavior: 'smooth' })
  })
})
