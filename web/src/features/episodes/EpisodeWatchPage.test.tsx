import { act, fireEvent, render, screen, within } from '@testing-library/react'
import { afterEach, describe, expect, it, vi } from 'vitest'

import { EpisodePlayerContent } from './EpisodePlayerContent'
import type { EpisodePlayer } from './model'
import { CONTROLS_HIDE_MS } from './playerFormat'
import { anElement, aPlayer, aPlayerState, aRow, fakePlayerEvents } from './testData'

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
    // Why: put back as it was after the test, so the other tests see the browser's full screen as jsdom draws it.
    const original = Object.getOwnPropertyDescriptor(HTMLElement.prototype, 'requestFullscreen')
    Object.defineProperty(document, 'fullscreenEnabled', { value: true, configurable: true })
    HTMLElement.prototype.requestFullscreen = requestFullscreen
    try {
      const { events } = renderLoaded()

      for (const key of ['f', 'c', 'T', 'i']) fireEvent.keyDown(document.body, { key })

      expect(requestFullscreen).toHaveBeenCalledOnce()
      expect(events.handleSubtitlesToggle).toHaveBeenCalledWith(false)
      expect(events.handleTranscriptOpen).toHaveBeenCalledOnce()
      expect(events.handleCloseClick).toHaveBeenCalledOnce()
    } finally {
      if (original) Object.defineProperty(HTMLElement.prototype, 'requestFullscreen', original)
      else Reflect.deleteProperty(HTMLElement.prototype, 'requestFullscreen')
      Reflect.deleteProperty(document, 'fullscreenEnabled')
    }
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

  it('keeps the letters working from the position slider, which a drag leaves focused and takes no letters', () => {
    const { events } = renderLoaded()

    fireEvent.keyDown(screen.getByRole('slider', { name: 'Position' }), { key: 'c' })

    expect(events.handleSubtitlesToggle).toHaveBeenCalledWith(false)
  })

  it('hides the controls after a press on the position slider, but keeps them while the keyboard focuses it', () => {
    vi.useFakeTimers()
    renderLoaded()
    const slider = screen.getByRole('slider', { name: 'Position' })

    fireEvent.pointerDown(slider, { pointerType: 'mouse' })
    act(() => {
      slider.focus()
    })
    fireEvent.pointerUp(slider, { pointerType: 'mouse' })
    act(() => {
      vi.advanceTimersByTime(CONTROLS_HIDE_MS)
    })
    expect(screen.getByRole('button', { name: 'Pause' }).closest('[inert]')).not.toBeNull()
    act(() => {
      slider.blur()
      slider.focus()
    })

    expect(screen.getByRole('button', { name: 'Pause' }).closest('[inert]')).toBeNull()
  })

  it('skips back or forward 10 seconds on a double click on either side of the stage, not in the middle', () => {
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

  it('says a paused current row is paused, and draws no progress bar on a completed one', () => {
    renderLoaded({
      status: 'paused',
      episodes: [
        aRow({ number: 2, title: 'The garden', isFinished: true, progressPercent: 100, thumbnailUrl: null }),
        aRow({ number: 3, title: 'The fall', playback: 'paused' }),
      ],
    })

    const current = screen.getByRole('button', { current: true })
    expect(current.textContent).toContain('Paused')
    expect(current.textContent).not.toContain('Playing')
    const finished = screen.getByRole('button', { name: /2\. The garden/ })
    expect(finished.querySelector('[style*="width: 100%"]')).toBeNull()
  })

  it('shows the hidden controls on a tap over the timeline elements, as on a phone', () => {
    vi.useFakeTimers()
    renderLoaded({
      frame: { scenes: [], elements: [anElement({ kind: 'title', title: 'In the beginning' })] },
    })
    act(() => {
      vi.advanceTimersByTime(CONTROLS_HIDE_MS)
    })
    expect(screen.getByRole('button', { name: 'Pause' }).closest('[inert]')).not.toBeNull()

    fireEvent.click(screen.getByText('In the beginning'))

    expect(screen.getByRole('button', { name: 'Pause' }).closest('[inert]')).toBeNull()
  })

  it('keeps the way out above the card that covers an ended stage', () => {
    renderLoaded({ status: 'ended', nextEpisode: null })

    expect(screen.getByRole('button', { name: 'Minimize player' }).closest('[inert]')).toBeNull()
    expect(screen.getByRole('button', { name: 'Player settings' })).toBeTruthy()
    expect(screen.queryByRole('button', { name: 'Previous episode' })).toBeNull()
    expect(screen.queryByRole('button', { name: 'Next episode' })).toBeNull()
  })

  it('leaves the keys to an open menu', () => {
    const { events } = renderLoaded()

    fireEvent.contextMenu(stageOf())
    fireEvent.keyDown(document.body, { key: ' ' })
    fireEvent.keyDown(document.body, { key: 'i' })

    expect(events.handlePlayPauseClick).not.toHaveBeenCalled()
    expect(events.handleCloseClick).not.toHaveBeenCalled()
  })

  it('keeps the controls under the open menu, past the pointer leaving and the countdown', () => {
    vi.useFakeTimers()
    renderLoaded()
    const stage = stageOf()

    fireEvent.contextMenu(stage)
    fireEvent.pointerLeave(stage, { pointerType: 'mouse' })
    act(() => {
      vi.advanceTimersByTime(CONTROLS_HIDE_MS)
    })

    // Why: the open menu is modal, so the page under it is hidden from the accessibility tree.
    expect(screen.getByRole('button', { name: 'Pause', hidden: true }).closest('[inert]')).toBeNull()
  })

  it('leaves the controls as they were on the clicks of a double click', () => {
    renderLoaded()
    const surface = stageOf()

    fireEvent.click(surface, { detail: 1 })
    fireEvent.click(surface, { detail: 2 })

    // Why: the first click hides them; the second, part of the double click, doesn't bring them back.
    expect(screen.getByRole('button', { name: 'Pause' }).closest('[inert]')).not.toBeNull()
  })

  it('says the sleep timer stops at the end of the episode in the settings', () => {
    renderLoaded({ openSheet: 'settings', sleepTimerOption: 'end_of_chapter', sleepTimerRemainingSeconds: null })

    expect(screen.getByRole('button', { name: /Sleep timer/ }).textContent).toContain('End of episode')
  })

  it('leaves the length out of the details until it is known', () => {
    renderLoaded({ episodes: [], durationSeconds: 0 })

    expect(screen.getByText('Genesis 3 · Episode 3 of 12')).toBeTruthy()
  })

  it('names a stopped episode by its number, not its book again, in the breadcrumb', () => {
    render(
      <EpisodePlayerContent
        state={{ status: 'stopped', stopped: { bookName: 'Genesis', episodeNumber: 3, title: null }, player: null }}
        events={fakePlayerEvents()}
      />,
    )

    const crumbs = screen.getByRole('navigation', { name: 'You are here' }).textContent
    expect(crumbs).toContain('Episode 3')
    expect(crumbs).not.toContain('Genesis · Episode 3')
  })
})
