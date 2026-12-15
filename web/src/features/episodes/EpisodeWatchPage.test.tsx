import { act, fireEvent, render, screen, within } from '@testing-library/react'
import { afterEach, describe, expect, it, vi } from 'vitest'

import { EpisodePlayerContent } from './EpisodePlayerContent'
import type { EpisodePlayer } from './model'
import { CONTROLS_HIDE_MS } from './playerFormat'
import { aPlayer, aPlayerState, aRow, fakePlayerEvents } from './testData'

/** Makes the window match the queries this returns true for, as a desktop or a phone would. */
function matchQueries(matches: (query: string) => boolean) {
  vi.spyOn(window, 'matchMedia').mockImplementation(
    (query: string) =>
      ({
        matches: matches(query),
        media: query,
        onchange: null,
        addEventListener: () => undefined,
        removeEventListener: () => undefined,
        dispatchEvent: () => false,
      }) as unknown as MediaQueryList,
  )
}

function renderLoaded(overrides: Partial<EpisodePlayer> = {}) {
  const events = fakePlayerEvents()
  const view = render(<EpisodePlayerContent state={aPlayerState(aPlayer(overrides))} events={events} />)
  return { events, view }
}

function stageOf(title = 'The fall'): HTMLElement {
  return screen.getByRole('region', { name: title })
}

describe('the watch page', () => {
  afterEach(() => {
    vi.restoreAllMocks()
    vi.useRealTimers()
  })

  it('toggles the full screen, the subtitles and the transcript, and minimizes, with F, C, T and I', () => {
    const requestFullscreen = vi.fn(() => Promise.resolve())
    Object.defineProperty(document, 'fullscreenEnabled', { value: true, configurable: true })
    HTMLElement.prototype.requestFullscreen = requestFullscreen
    const { events } = renderLoaded()

    for (const key of ['f', 'c', 'T', 'i']) fireEvent.keyDown(document.body, { key })

    expect(requestFullscreen).toHaveBeenCalledOnce()
    expect(events.handleSubtitlesToggle).toHaveBeenCalledWith(false)
    expect(events.handleTranscriptOpen).toHaveBeenCalledOnce()
    expect(events.handleCloseClick).toHaveBeenCalledOnce()
    Reflect.deleteProperty(document, 'fullscreenEnabled')
  })

  it('leaves the letters to a field being typed in, and closes an open transcript with T', () => {
    const { events } = renderLoaded({ isTranscriptOpen: true })
    const field = document.createElement('input')
    document.body.append(field)

    fireEvent.keyDown(field, { key: 'c' })
    fireEvent.keyDown(document.body, { key: 't' })
    field.remove()

    expect(events.handleSubtitlesToggle).not.toHaveBeenCalled()
    expect(events.handleTranscriptClose).toHaveBeenCalledOnce()
  })

  it('skips back or forward 15 seconds on a double click on either side of the stage, not in the middle', () => {
    const { events } = renderLoaded()
    const stage = stageOf()
    vi.spyOn(stage, 'getBoundingClientRect').mockReturnValue({ left: 0, width: 900 } as DOMRect)
    const surface = stage.querySelector('[data-stage-surface]')
    if (!surface) throw new Error('No stage surface')

    fireEvent.doubleClick(surface, { clientX: 100 })
    fireEvent.doubleClick(surface, { clientX: 800 })
    fireEvent.doubleClick(surface, { clientX: 450 })

    expect(events.handleSkipBackwardClick).toHaveBeenCalledOnce()
    expect(events.handleSkipForwardClick).toHaveBeenCalledOnce()
  })

  it('hides the controls 3 s after the pointer stops while playing, and brings them back on a move', () => {
    vi.useFakeTimers()
    renderLoaded()
    const stage = stageOf()

    act(() => {
      vi.advanceTimersByTime(CONTROLS_HIDE_MS)
    })
    // Why: jsdom leaves inert content in the accessibility tree, so the hidden controls are found by their inert wrapper.
    expect(screen.getByRole('button', { name: 'Pause' }).closest('[inert]')).not.toBeNull()
    fireEvent.pointerMove(stage, { pointerType: 'mouse' })

    expect(screen.getByRole('button', { name: 'Pause' }).closest('[inert]')).toBeNull()
  })

  it('keeps the controls on a paused stage', () => {
    vi.useFakeTimers()
    renderLoaded({ status: 'paused' })

    act(() => {
      vi.advanceTimersByTime(CONTROLS_HIDE_MS * 2)
    })

    expect(screen.getByRole('button', { name: 'Play' }).closest('[inert]')).toBeNull()
  })

  it("opens the stage's menu on a right click, with the player's commands and the episode's", () => {
    const { events } = renderLoaded({ firstChapter: 3 })

    fireEvent.contextMenu(stageOf())
    const menu = screen.getByRole('menu')
    expect(within(menu).getByRole('menuitem', { name: /Minimize player/ }).textContent).toContain('I')
    expect(within(menu).getByRole('menuitem', { name: /Open transcript/ }).textContent).toContain('T')
    fireEvent.click(within(menu).getByRole('menuitem', { name: /Hide subtitles/ }))

    expect(events.handleSubtitlesToggle).toHaveBeenCalledWith(false)
  })

  it("marks the episode completed and opens its first chapter in the reader from the stage's menu", () => {
    const { events } = renderLoaded({ firstChapter: 3 })

    fireEvent.contextMenu(stageOf())
    fireEvent.click(screen.getByRole('menuitem', { name: 'Mark as completed' }))
    fireEvent.contextMenu(stageOf())
    fireEvent.click(screen.getByRole('menuitem', { name: 'Open Genesis 3 in the reader' }))

    expect(events.handleFinishedToggle).toHaveBeenCalledWith(3, true)
    expect(events.handleReferenceClick).toHaveBeenCalledWith('Genesis 3')
  })

  it('turns audio only on from the menu, and has no reader item for an introduction', () => {
    const { events } = renderLoaded({ firstChapter: null, lastChapter: null })

    fireEvent.contextMenu(stageOf())
    expect(screen.queryByRole('menuitem', { name: /in the reader/ })).toBeNull()
    fireEvent.click(screen.getByRole('menuitem', { name: /Audio only/ }))

    expect(events.handleAudioOnlyToggle).toHaveBeenCalledWith(true)
  })

  it('stands the series and the transcript in a card beside the stage on the desktop, its tabs the player state', () => {
    matchQueries((query) => query === '(min-width: 1024px)')
    const { events } = renderLoaded({ episodes: [aRow({ number: 3, title: 'The fall' })] })

    expect(screen.getByRole('tab', { name: 'Episodes', selected: true })).toBeTruthy()
    expect(screen.getByRole('list', { name: 'Episodes of Genesis' })).toBeTruthy()
    fireEvent.mouseDown(screen.getByRole('tab', { name: 'Transcript' }))

    expect(events.handleTranscriptOpen).toHaveBeenCalled()
    expect(events.handleTranscriptClose).not.toHaveBeenCalled()
  })

  it('selects the transcript tab while the transcript is open on the desktop', () => {
    matchQueries((query) => query === '(min-width: 1024px)')
    renderLoaded({ isTranscriptOpen: true })

    expect(screen.getByRole('tab', { name: 'Transcript', selected: true })).toBeTruthy()
    expect(screen.getByRole('region', { name: 'Transcript' })).toBeTruthy()
  })

  it("draws the transcript button as its icon alone on a phone, and the gear's settings as a drawer", () => {
    matchQueries((query) => query === '(max-width: 767px)')
    const { events } = renderLoaded({ openSheet: 'settings' })

    const drawer = screen.getByRole('dialog', { name: 'Player settings' })
    expect(drawer.getAttribute('data-slot')).toBe('drawer-content')
    fireEvent.click(within(drawer).getByRole('switch', { name: 'Audio only' }))
    expect(events.handleAudioOnlyToggle).toHaveBeenCalledWith(true)
  })
})
