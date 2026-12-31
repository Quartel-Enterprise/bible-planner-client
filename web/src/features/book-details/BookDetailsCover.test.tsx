import { act, fireEvent, render, screen, within } from '@testing-library/react'
import { afterEach, beforeEach, describe, expect, it, vi } from 'vitest'

import { loadLottie } from '@/components/cover/loadLottie'
import type { DrawableCover } from '@/components/cover/model'
import { I18nProvider } from '@/i18n/I18nProvider'
import type { Locale } from '@/i18n/messages'
import { BookDetailsContent } from './BookDetailsContent'
import { aState, fakeEvents } from './testData'
import type { BookDetailsState } from './model'

vi.mock('@/components/cover/loadLottie', () => ({ loadLottie: vi.fn() }))

/** An invented file: the player is a fake, and only its shape is read. */
const file = JSON.stringify({
  ip: 0,
  op: 600,
  layers: [],
  markers: [
    { cm: 'loop', tm: 0, dr: 240 },
    { cm: 'finale', tm: 240, dr: 120 },
    { cm: 'finished', tm: 360, dr: 240 },
  ],
})
const files: DrawableCover = { coloredJson: file, greyJson: file }

function aCoveredState(overrides: Partial<BookDetailsState> = {}): BookDetailsState {
  return aState({
    cover: { readShare: 0.25, isCheckVisible: false, isFinaleVisible: false },
    coverPassages: ['1:1–5'],
    ...overrides,
  })
}

interface Options {
  coverFiles?: DrawableCover | null
  bookName?: string
  locale?: Locale
}

function renderBook(state: BookDetailsState | null, options: Options = {}) {
  const events = fakeEvents()
  const content = (shown: BookDetailsState | null, { coverFiles, bookName = 'Ruth', locale = 'en' }: Options) => (
    <I18nProvider locale={locale}>
      <BookDetailsContent
        state={shown}
        bookName={bookName}
        groupTitle="History"
        synopsis="Ruth stays with Naomi."
        coverFiles={coverFiles}
        events={events}
        isPanel
      />
    </I18nProvider>
  )
  const view = render(content(state, options))
  return {
    events,
    container: view.container,
    update: (next: BookDetailsState | null, nextOptions: Options) => {
      view.rerender(content(next, nextOptions))
    },
  }
}

const coverOf = (container: HTMLElement) => container.querySelector<HTMLElement>('[data-cover-part="frame"]')

/** Lets the player load, which is a promise. */
async function settle() {
  await act(async () => {
    await Promise.resolve()
  })
}

function scrollWindowTo(top: number) {
  vi.spyOn(window, 'scrollY', 'get').mockReturnValue(top)
  fireEvent.scroll(document)
}

describe('the cover of BookDetailsContent', () => {
  beforeEach(() => {
    vi.mocked(loadLottie).mockResolvedValue({
      loadAnimation: () => ({ goToAndStop: vi.fn(), destroy: vi.fn() }),
    } as never)
  })

  afterEach(() => {
    vi.restoreAllMocks()
    vi.unstubAllGlobals()
  })

  it('takes the place of the progress card, which moves under the name', async () => {
    const { container } = renderBook(aCoveredState(), { coverFiles: files })
    await settle()

    expect(coverOf(container)).toBeTruthy()
    // Why: the main screen's own frame is around it already, and a second one would keep it from the edges.
    expect(screen.queryByRole('main')).toBeNull()
    expect(screen.getAllByRole('heading', { level: 1 }).map(({ textContent }) => textContent)).toEqual(['Ruth'])
    expect(screen.queryByRole('heading', { name: 'Reading Progress' })).toBeNull()
    const progress = screen.getByRole('region', { name: 'Reading Progress' })
    expect(progress.textContent).toContain('1 of 4 read')
    expect(progress.textContent).toContain('25%')
    expect(within(progress).getByRole('progressbar', { name: 'Reading Progress' })).toBeTruthy()
  })

  it('keeps the way back and the favorite toggle over it', async () => {
    const { events } = renderBook(aCoveredState(), { coverFiles: files })
    await settle()

    fireEvent.click(screen.getByRole('button', { name: 'Favorite' }))
    fireEvent.click(screen.getByRole('button', { name: 'Back' }))

    expect(events.handleToggleFavorite).toHaveBeenCalledOnce()
    expect(events.handleBack).toHaveBeenCalledOnce()
  })

  it.each<[Locale, string, string[], string, string[]]>([
    ['en', 'Ruth', ['1:1–5'], 'Inspired by Ruth 1:1–5', ['Ruth 1:1–5']],
    ['pt-BR', 'Rute', ['1:1–5', '2:2'], 'Inspirada em Rute 1:1–5 e 2:2', ['Rute 1:1–5', 'Rute 2:2']],
    ['es', 'Rut', ['1:1', '2:2', '3:3'], 'Inspirada en Rut 1:1, 2:2 y 3:3', ['Rut 1:1', 'Rut 2:2', 'Rut 3:3']],
  ])('names its passages in %s, each a link of its own', async (locale, bookName, coverPassages, sentence, links) => {
    const { events } = renderBook(aCoveredState({ coverPassages }), { coverFiles: files, bookName, locale })
    await settle()

    const line = screen.getByText((_, element) => element?.tagName === 'P' && element.textContent === sentence)
    const buttons = within(line).getAllByRole('button')
    expect(buttons.map((button) => button.getAttribute('aria-label'))).toEqual(links)
    fireEvent.click(buttons.at(-1) as HTMLElement)

    expect(events.handleCoverPassageClick).toHaveBeenCalledExactlyOnceWith(coverPassages.at(-1))
  })

  it('has no line without passages, nor before the name of the book loads', async () => {
    const { update } = renderBook(aCoveredState({ coverPassages: [] }), { coverFiles: files })
    await settle()
    expect(screen.queryByText(/Inspired by/)).toBeNull()

    update(aCoveredState(), { coverFiles: files, bookName: '' })

    expect(screen.queryByText(/Inspired by/)).toBeNull()
  })

  it.each<[string, BookDetailsState, DrawableCover | null]>([
    ['the covers are off', aCoveredState({ cover: null }), files],
    ['its files are not there', aCoveredState(), null],
  ])('leaves the page as it was, line included, while %s', (_, state, coverFiles) => {
    const { container } = renderBook(state, { coverFiles })

    expect(coverOf(container)).toBeNull()
    expect((container.firstElementChild as HTMLElement).className.split(' ')).toContain('p-4')
    expect(screen.queryByText(/Inspired by/)).toBeNull()
    expect(screen.getByRole('heading', { name: 'Reading Progress' })).toBeTruthy()
    expect(screen.getByRole('region', { name: 'Reading Progress' }).textContent).toContain('1 / 4 read')
  })

  it('waits for the files to be looked for, so the page does not open one way and turn into the other', async () => {
    const { container, update } = renderBook(null)
    update(aCoveredState(), { coverFiles: undefined })
    expect(screen.getByRole('status').textContent).toBe('Loading')

    update(aCoveredState(), { coverFiles: files })
    await settle()

    expect(screen.queryByRole('status')).toBeNull()
    expect(coverOf(container)).toBeTruthy()
  })

  it('waits for the top of the page when its files come after the page was drawn without them', async () => {
    const { container, update } = renderBook(aCoveredState(), { coverFiles: null })
    scrollWindowTo(300)
    update(aCoveredState(), { coverFiles: files })
    expect(coverOf(container)).toBeNull()

    scrollWindowTo(0)
    await settle()

    expect(coverOf(container)).toBeTruthy()
  })

  it('minds the scroll of the panel it is in, and not the one of the books beside it', async () => {
    const { container, update } = renderBook(aCoveredState(), { coverFiles: null })
    container.style.overflowY = 'auto'
    container.scrollTop = 80
    scrollWindowTo(300)
    update(aCoveredState(), { coverFiles: files })
    expect(coverOf(container)).toBeNull()

    container.scrollTop = 0
    fireEvent.scroll(container)
    await settle()

    expect(coverOf(container)).toBeTruthy()
  })

  it('comes in when the page shows again at its top, after its files came under another screen', async () => {
    const observers = new Set<() => void>()
    vi.stubGlobal(
      'ResizeObserver',
      class {
        observe = vi.fn()
        disconnect = vi.fn()
        constructor(onResize: () => void) {
          observers.add(onResize)
        }
      },
    )
    const { container, update } = renderBook(aCoveredState(), { coverFiles: null })
    container.hidden = true
    update(aCoveredState(), { coverFiles: files })
    expect(coverOf(container)).toBeNull()

    container.hidden = false
    act(() => {
      for (const onResize of observers) onResize()
    })
    await settle()

    expect(coverOf(container)).toBeTruthy()
  })

  it('goes back to the page without it when it cannot be drawn, until the network is back', async () => {
    vi.spyOn(console, 'warn').mockImplementation(() => undefined)
    vi.mocked(loadLottie).mockRejectedValueOnce(new Error('offline'))
    const { container } = renderBook(aCoveredState(), { coverFiles: files })
    await settle()
    expect(coverOf(container)).toBeNull()
    expect(screen.queryByText(/Inspired by/)).toBeNull()
    expect(screen.getByRole('heading', { name: 'Reading Progress' })).toBeTruthy()

    fireEvent.online(window)
    await settle()

    expect(coverOf(container)).toBeTruthy()
  })

  describe('as its finale plays', () => {
    const finished = { readShare: 1, isCheckVisible: true, isFinaleVisible: false }
    const replayName = "Play the cover's finale again"

    const scrollWindow = vi.fn()

    beforeEach(() => {
      vi.useFakeTimers()
      scrollWindow.mockReset()
      vi.stubGlobal('scrollTo', scrollWindow)
    })

    afterEach(() => {
      vi.useRealTimers()
    })

    async function pass(ms: number) {
      // Why: act draws what changed only as it ends, so the player starts before the time that counts.
      await act(() => vi.advanceTimersByTimeAsync(0))
      await act(() => vi.advanceTimersByTimeAsync(ms))
    }

    it('takes the page back to its top, and tells its end only once it played', async () => {
      const { events, update } = renderBook(aCoveredState({ areCoverAnimationsEnabled: true }), { coverFiles: files })
      await pass(100)
      expect(scrollWindow).not.toHaveBeenCalled()

      update(aCoveredState({ cover: finished, isFinalePlaying: true, areCoverAnimationsEnabled: true }), {
        coverFiles: files,
      })
      await pass(4000)
      expect(scrollWindow).toHaveBeenCalledExactlyOnceWith({ top: 0, behavior: 'smooth' })
      expect(events.handleFinaleEnd).not.toHaveBeenCalled()
      await pass(8000)

      expect(events.handleFinaleEnd).toHaveBeenCalledOnce()
    })

    it('scrolls the panel it is in, and not the books beside it', async () => {
      const { container, update } = renderBook(aCoveredState(), { coverFiles: files })
      container.style.overflowY = 'auto'
      const scrollPanel = vi.fn()
      container.scrollTo = scrollPanel

      update(aCoveredState({ cover: finished, isFinalePlaying: true }), { coverFiles: files })
      await pass(100)

      expect(scrollPanel).toHaveBeenCalledExactlyOnceWith({ top: 0, behavior: 'smooth' })
      expect(scrollWindow).not.toHaveBeenCalled()
    })

    it.each([
      ['are not there', null],
      ['were not looked for yet', undefined],
    ])('neither moves the page nor counts as seen while its files %s', async (_, coverFiles) => {
      const { events } = renderBook(aCoveredState({ cover: finished, isFinalePlaying: true }), { coverFiles })
      await pass(12_000)

      expect(scrollWindow).not.toHaveBeenCalled()
      expect(events.handleFinaleEnd).not.toHaveBeenCalled()
    })

    it('tells that it is not drawn when the cover had failed before', async () => {
      vi.spyOn(console, 'warn').mockImplementation(() => undefined)
      vi.mocked(loadLottie).mockRejectedValue(new Error('offline'))
      const { events, update } = renderBook(aCoveredState(), { coverFiles: files })
      await pass(100)
      expect(events.handleCoverFail).not.toHaveBeenCalled()

      update(aCoveredState({ cover: finished, isFinalePlaying: true }), { coverFiles: files })
      await pass(100)

      expect(events.handleCoverFail).toHaveBeenCalledOnce()
      expect(scrollWindow).not.toHaveBeenCalled()
    })

    it('plays again from the cover, which is no button before it was seen', async () => {
      const state = aCoveredState({ cover: finished, isFinalePlaying: true, areCoverAnimationsEnabled: true })
      const { events, update } = renderBook(state, { coverFiles: files })
      await pass(100)
      expect(screen.queryByRole('button', { name: replayName })).toBeNull()

      update({ ...state, cover: { ...finished, isFinaleVisible: true }, isFinalePlaying: false }, { coverFiles: files })
      fireEvent.click(screen.getByRole('button', { name: replayName }))

      expect(events.handleCoverClick).toHaveBeenCalledOnce()
    })

    it('is no button where nothing moves', async () => {
      renderBook(
        aCoveredState({ cover: { ...finished, isFinaleVisible: true }, areCoverAnimationsEnabled: false }),
        { coverFiles: files },
      )
      await pass(100)

      expect(screen.queryByRole('button', { name: replayName })).toBeNull()
    })
  })

  describe('as the page scrolls', () => {
    /** Lays the parts out as a phone 400 wide does, the page scrolled that far: jsdom has no layout. */
    function layOut(scrolled: number) {
      const boxes: Record<string, [left: number, top: number, width: number, height: number]> = {
        bar: [0, 0, 400, 56],
        thumbnail: [56, 10, 64, 36],
        layer: [0, -Math.min(scrolled, 244), 400, 300],
        rest: [0, -Math.min(scrolled, 244), 400, 300],
        name: [16, 340 - scrolled, 368, 40],
      }
      vi.spyOn(HTMLElement.prototype, 'offsetHeight', 'get').mockReturnValue(300)
      vi.spyOn(HTMLElement.prototype, 'getBoundingClientRect').mockImplementation(function (this: HTMLElement) {
        const [left, top, width, height] = boxes[this.dataset.coverPart ?? ''] ?? [0, -scrolled, 400, 2000]
        return { left, top, width, height, right: left + width, bottom: top + height } as DOMRect
      })
      fireEvent.scroll(document)
    }

    beforeEach(() => {
      vi.spyOn(window, 'matchMedia').mockImplementation(
        (query) => ({ matches: true, media: query, addEventListener: vi.fn(), removeEventListener: vi.fn() }) as never,
      )
    })

    it('scrolls away whole, then folds into the thumbnail of the bar, and unfolds later than it folded', async () => {
      const { container } = renderBook(aCoveredState(), { coverFiles: files })
      await settle()
      const frame = coverOf(container)

      layOut(180)
      expect(frame?.style.width).toBe('')
      layOut(182)
      expect([frame?.style.left, frame?.style.top, frame?.style.width, frame?.style.height]).toEqual([
        '56px',
        '192px',
        '64px',
        '36px',
      ])
      layOut(170)
      expect(frame?.style.width).toBe('64px')
      layOut(160)
      expect(frame?.style.width).toBe('')
    })

    it('shows the name in the bar once the one of the page is gone', async () => {
      const { container } = renderBook(aCoveredState(), { coverFiles: files })
      await settle()
      const title = container.querySelector<HTMLElement>('[data-cover-part="barTitle"]')

      layOut(200)
      expect(title?.style.opacity).toBe('0')
      layOut(400)

      expect(title?.style.opacity).toBe('1')
      expect(title?.getAttribute('aria-hidden')).toBe('true')
    })
  })
})
