import { fireEvent, render, screen } from '@testing-library/react'
import { afterEach, beforeEach, describe, expect, it, vi } from 'vitest'

import { loadLottie } from '@/components/cover/loadLottie'
import type { DrawableCover } from '@/components/cover/model'
import { I18nProvider } from '@/i18n/I18nProvider'
import type { Locale } from '@/i18n/messages'
import { pass } from '@/test/pass'
import { BookFinaleContent } from './BookFinaleContent'
import type { BookFinaleEvents, BookFinaleState } from './model'

vi.mock('@/components/cover/loadLottie', () => ({ loadLottie: vi.fn() }))

/** An invented file with the three segments, whose copies are told apart by their names. */
const file = (nm: string) =>
  JSON.stringify({
    nm,
    ip: 0,
    op: 600,
    layers: [],
    markers: [
      { cm: 'loop', tm: 0, dr: 240 },
      { cm: 'finale', tm: 240, dr: 120 },
      { cm: 'finished', tm: 360, dr: 240 },
    ],
  })
const files: DrawableCover = { coloredJson: file('colored'), greyJson: file('grey') }
const replayName = "Play the cover's finale again"

const playing: BookFinaleState = {
  bookId: 'RUT',
  cover: { readShare: 1, isCheckVisible: true, isFinaleVisible: false },
  initialReadShare: 0.75,
  isFinalePlaying: true,
  areCoverAnimationsEnabled: true,
  coverPassages: ['1:1–5'],
}
const seen: BookFinaleState = {
  ...playing,
  cover: { ...playing.cover, isFinaleVisible: true },
  isFinalePlaying: false,
  coverPassages: ['1:1–5', '2:2'],
}

/** The colored copy of the cover, cut at the share it shows. */
let colored: HTMLElement | undefined
let frame = 0

interface Options {
  coverFiles?: DrawableCover | null
  bookName?: string
  locale?: Locale
}

function renderSheet(state: BookFinaleState | null, options: Options = {}) {
  const events = {
    handleFinaleEnd: vi.fn<() => void>(),
    handleCoverFail: vi.fn<() => void>(),
    handleCoverClick: vi.fn<() => void>(),
    handleContinue: vi.fn<() => void>(),
    handleDismiss: vi.fn<() => void>(),
  } satisfies BookFinaleEvents
  const content = (shown: BookFinaleState | null) => (
    <I18nProvider locale={options.locale ?? 'en'}>
      <BookFinaleContent
        state={shown}
        bookName={options.bookName ?? 'Ruth'}
        coverFiles={'coverFiles' in options ? options.coverFiles : files}
        events={events}
      />
    </I18nProvider>
  )
  const view = render(content(state))
  return {
    events,
    update: (next: BookFinaleState | null) => {
      view.rerender(content(next))
    },
  }
}

describe('BookFinaleContent', () => {
  beforeEach(() => {
    vi.useFakeTimers()
    vi.mocked(loadLottie).mockResolvedValue({
      loadAnimation: ({ animationData, container }: { animationData: { nm: string }; container: HTMLElement }) => {
        if (animationData.nm === 'colored') colored = container
        return {
          goToAndStop: (next: number) => {
            frame = next
          },
          destroy: vi.fn(),
        }
      },
    } as never)
  })

  afterEach(() => {
    vi.useRealTimers()
    vi.restoreAllMocks()
    colored = undefined
    frame = 0
  })

  it.each<[Locale, string, string, string, string]>([
    ['en', 'Ruth', 'You finished Ruth', 'Inspired by Ruth 1:1–5 and 2:2', 'Continue'],
    ['pt-BR', 'Rute', 'Você terminou Rute', 'Inspirada em Rute 1:1–5 e 2:2', 'Continuar'],
    ['es', 'Rut', 'Terminaste Rut', 'Inspirada en Rut 1:1–5 y 2:2', 'Continuar'],
  ])('says in %s which book was finished, its passages as plain text', async (locale, bookName, title, line, button) => {
    const { events } = renderSheet(seen, { locale, bookName })
    await pass(100)

    expect(screen.getByRole('dialog', { name: title })).toBeTruthy()
    const shown = screen.getByText((_, element) => element?.tagName === 'P' && element.textContent === line)
    expect(shown.querySelector('button')).toBeNull()
    fireEvent.click(screen.getByRole('button', { name: button }))
    expect(events.handleContinue).toHaveBeenCalledOnce()
    expect(events.handleDismiss).not.toHaveBeenCalled()
  })

  it('raises the color from where the last chapter found it, and tells the end only once the finale played', async () => {
    const { events } = renderSheet(playing)
    await pass(100)
    expect(colored?.style.clipPath).toMatch(/^inset\(2\d/)
    await pass(4000)
    expect(colored?.style.clipPath).toBe('')
    expect(events.handleFinaleEnd).not.toHaveBeenCalled()
    await pass(8000)

    expect(events.handleFinaleEnd).toHaveBeenCalledOnce()
  })

  it('shows the finished picture at once with the animations off', async () => {
    const { events } = renderSheet({ ...playing, areCoverAnimationsEnabled: false })
    await pass(0)

    expect(frame).toBe(360)
    expect(colored?.style.clipPath).toBe('')
    expect(events.handleFinaleEnd).toHaveBeenCalledOnce()
  })

  it('tells nothing of the finale before it was seen, and plays it again from the cover after', async () => {
    const { events, update } = renderSheet(playing)
    await pass(100)
    expect(screen.getAllByRole('button').map((button) => button.getAttribute('aria-label') ?? button.textContent)).toEqual([
      'Close',
      'Continue',
    ])

    update(seen)
    fireEvent.click(screen.getByRole('button', { name: replayName }))

    expect(events.handleCoverClick).toHaveBeenCalledOnce()
  })

  it.each([
    ['were not looked for yet', undefined],
    ['are not there', null],
  ])('does not count the finale as seen while its files %s', async (_, coverFiles) => {
    const { events } = renderSheet(playing, { coverFiles })
    await pass(12_000)

    expect(screen.getByRole('dialog', { name: 'You finished Ruth' })).toBeTruthy()
    expect(events.handleFinaleEnd).not.toHaveBeenCalled()
  })

  it('goes without the cover and its line when it cannot be drawn, and tells it', async () => {
    vi.spyOn(console, 'warn').mockImplementation(() => undefined)
    vi.mocked(loadLottie).mockRejectedValue(new Error('offline'))
    const { events } = renderSheet(playing)
    await pass(100)

    expect(screen.queryByText(/Inspired by/)).toBeNull()
    expect(screen.getByRole('button', { name: 'Continue' })).toBeTruthy()
    expect(events.handleCoverFail).toHaveBeenCalledOnce()
    expect(events.handleFinaleEnd).not.toHaveBeenCalled()
  })

  it('has a name before the one of the book loads', async () => {
    renderSheet(playing, { bookName: '' })
    await pass(100)

    expect(screen.getByRole('dialog', { name: 'Loading' })).toBeTruthy()
  })

  it('closes with the X and with Escape', async () => {
    const { events } = renderSheet(playing)
    await pass(100)
    fireEvent.click(screen.getByRole('button', { name: 'Close' }))
    fireEvent.keyDown(document.activeElement ?? document.body, { key: 'Escape' })

    expect(events.handleDismiss).toHaveBeenCalledTimes(2)
  })

  it('opens with the focus on itself, so a key meant for the page presses nothing', async () => {
    renderSheet(playing)
    await pass(100)

    expect(document.activeElement).toBe(screen.getByRole('dialog'))
  })
})
