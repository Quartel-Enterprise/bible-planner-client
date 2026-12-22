import { act, fireEvent, render, screen, within } from '@testing-library/react'
import { afterEach, beforeEach, describe, expect, it, vi } from 'vitest'

import { EpisodePlayerContent } from './EpisodePlayerContent'
import { getEpisodeVolume, saveEpisodeVolume } from './episodeVolume'
import type { EpisodePlayer } from './model'
import { CONTROLS_HIDE_MS, DOUBLE_CLICK_MS } from './playerFormat'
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

const isWideQuery = (query: string) => query === '(min-width: 1024px)'

/** Lets the browser's full screen work in jsdom, which has none, until the returned function puts it back. */
function fakeFullScreen() {
  let element: Element | null = null
  const change = (next: Element | null) => {
    element = next
    document.dispatchEvent(new Event('fullscreenchange'))
  }
  const request = vi.fn(function (this: Element) {
    change(this)
    return Promise.resolve()
  })
  const exit = vi.fn(() => {
    change(null)
    return Promise.resolve()
  })
  const original = Object.getOwnPropertyDescriptor(HTMLElement.prototype, 'requestFullscreen')
  Object.defineProperty(document, 'fullscreenEnabled', { value: true, configurable: true })
  Object.defineProperty(document, 'fullscreenElement', { get: () => element, configurable: true })
  Object.defineProperty(document, 'exitFullscreen', { value: exit, configurable: true })
  HTMLElement.prototype.requestFullscreen = request
  return {
    request,
    exit,
    restore: () => {
      if (original) Object.defineProperty(HTMLElement.prototype, 'requestFullscreen', original)
      else Reflect.deleteProperty(HTMLElement.prototype, 'requestFullscreen')
      for (const key of ['fullscreenEnabled', 'fullscreenElement', 'exitFullscreen']) {
        Reflect.deleteProperty(document, key)
      }
    },
  }
}

describe('the watch page', () => {
  beforeEach(() => {
    saveEpisodeVolume({ percent: 100, isMuted: false })
  })
  afterEach(() => {
    vi.restoreAllMocks()
    vi.useRealTimers()
  })

  it('toggles the full screen, the subtitles and the transcript, mutes and minimizes, with F, C, R, M and I', () => {
    const fullScreen = fakeFullScreen()
    try {
      const { events } = renderLoaded()

      for (const key of ['f', 'c', 'R', 'm', 'i']) fireEvent.keyDown(document.body, { key })

      expect(fullScreen.request).toHaveBeenCalledOnce()
      expect(events.handleSubtitlesToggle).toHaveBeenCalledWith(false)
      expect(events.handleTranscriptOpen).toHaveBeenCalledOnce()
      expect(events.handleMuteToggle).toHaveBeenCalledWith(true)
      expect(events.handleCloseClick).toHaveBeenCalledOnce()
    } finally {
      fullScreen.restore()
    }
  })

  it('leaves the letters to a field being typed in, and closes an open transcript with R', () => {
    const { events } = renderLoaded({ isTranscriptOpen: true })
    const field = document.createElement('input')
    document.body.append(field)

    fireEvent.keyDown(field, { key: 'c' })
    fireEvent.keyDown(document.body, { key: 'r' })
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
    expect(within(menu).getByRole('menuitem', { name: /Open transcript/ }).textContent).toContain('R')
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

  it('turns the theater mode on and off with its button and with T where the page has two columns', () => {
    matchQueries(isWideQuery)
    const { events, view } = renderLoaded()

    fireEvent.click(screen.getByRole('button', { name: 'Theater mode' }))
    fireEvent.keyDown(document.body, { key: 't' })
    expect(events.handleTheaterModeToggle).toHaveBeenCalledTimes(2)
    expect(events.handleTheaterModeToggle).toHaveBeenLastCalledWith(true)

    view.rerender(<EpisodePlayerContent state={aPlayerState(aPlayer({ isTheaterModeEnabled: true }))} events={events} />)
    fireEvent.click(screen.getByRole('button', { name: 'Default view' }))
    expect(events.handleTheaterModeToggle).toHaveBeenLastCalledWith(false)
    expect(screen.getByRole('tab', { name: 'Episodes', selected: true })).toBeTruthy()
  })

  it("offers the theater mode in the stage's menu too", () => {
    matchQueries(isWideQuery)
    const { events } = renderLoaded()

    fireEvent.contextMenu(stageOf())
    const item = screen.getByRole('menuitem', { name: /Theater mode/ })
    expect(item.textContent).toContain('T')
    fireEvent.click(item)

    expect(events.handleTheaterModeToggle).toHaveBeenCalledWith(true)
  })

  it('has no theater mode in one column, even with it saved on', () => {
    const { events } = renderLoaded({ isTheaterModeEnabled: true })

    fireEvent.keyDown(document.body, { key: 't' })
    fireEvent.contextMenu(stageOf())

    expect(screen.queryByRole('button', { name: 'Default view', hidden: true })).toBeNull()
    expect(screen.queryByRole('menuitem', { name: /Default view/ })).toBeNull()
    expect(events.handleTheaterModeToggle).not.toHaveBeenCalled()
  })

  it('keeps the same stage element when the theater mode turns on, so the full screen is never lost', () => {
    matchQueries(isWideQuery)
    const { events, view } = renderLoaded()
    const stage = stageOf()

    view.rerender(<EpisodePlayerContent state={aPlayerState(aPlayer({ isTheaterModeEnabled: true }))} events={events} />)

    expect(stageOf()).toBe(stage)
  })

  it('keeps the full screen while the settings open inside the stage, without the theater mode there', () => {
    matchQueries(isWideQuery)
    const fullScreen = fakeFullScreen()
    try {
      const { events, view } = renderLoaded()
      fireEvent.click(screen.getByRole('button', { name: 'Full screen' }))
      expect(screen.queryByRole('button', { name: 'Theater mode' })).toBeNull()

      fireEvent.click(screen.getByRole('button', { name: 'Player settings' }))
      expect(events.handleSheetOpen).toHaveBeenCalledWith('settings')
      expect(fullScreen.exit).not.toHaveBeenCalled()
      view.rerender(<EpisodePlayerContent state={aPlayerState(aPlayer({ openSheet: 'settings' }))} events={events} />)

      expect(within(stageOf()).getByRole('dialog', { name: 'Player settings' })).toBeTruthy()
    } finally {
      fullScreen.restore()
    }
  })

  it('goes back from a choice to the settings with the arrow, and the gear closes them', () => {
    const { events } = renderLoaded({ openSheet: 'speed' })
    const panel = within(stageOf()).getByRole('dialog', { name: 'Speed' })

    fireEvent.click(within(panel).getByRole('button', { name: 'Back to settings' }))
    expect(events.handleSheetOpen).toHaveBeenCalledWith('settings')
    fireEvent.click(screen.getByRole('button', { name: 'Player settings', expanded: true }))

    expect(events.handleSheetDismiss).toHaveBeenCalledOnce()
  })

  it('has no way back on the settings themselves, and Escape closes them', () => {
    const { events } = renderLoaded({ openSheet: 'settings' })

    expect(screen.queryByRole('button', { name: 'Back to settings' })).toBeNull()
    fireEvent.keyDown(screen.getByRole('dialog'), { key: 'Escape' })

    expect(events.handleSheetDismiss).toHaveBeenCalledOnce()
  })

  it('gives the gear its focus back after the keyboard closes the settings past the countdown', () => {
    vi.useFakeTimers()
    const { events, view } = renderLoaded()
    fireEvent.click(screen.getByRole('button', { name: 'Player settings' }), { detail: 0 })
    view.rerender(<EpisodePlayerContent state={aPlayerState(aPlayer({ openSheet: 'settings' }))} events={events} />)
    act(() => {
      vi.advanceTimersByTime(CONTROLS_HIDE_MS * 2)
    })

    view.rerender(<EpisodePlayerContent state={aPlayerState(aPlayer())} events={events} />)
    act(() => {
      vi.advanceTimersByTime(1)
    })

    const gear = screen.getByRole('button', { name: 'Player settings' })
    expect(gear.closest('[inert]')).toBeNull()
    expect(document.activeElement).toBe(gear)
  })

  it("plays or pauses on the mouse's click, but not on a double click, which goes full screen in the middle", () => {
    vi.useFakeTimers()
    const fullScreen = fakeFullScreen()
    try {
      const { events } = renderLoaded()
      const stage = stageOf()
      vi.spyOn(stage, 'getBoundingClientRect').mockReturnValue({ left: 0, width: 900 } as DOMRect)
      fireEvent.pointerDown(stage, { pointerType: 'mouse' })
      fireEvent.click(stage, { detail: 1 })
      act(() => {
        vi.advanceTimersByTime(DOUBLE_CLICK_MS)
      })
      expect(events.handlePlayPauseClick).toHaveBeenCalledOnce()

      fireEvent.click(stage, { detail: 1 })
      fireEvent.click(stage, { detail: 2 })
      fireEvent.doubleClick(stage, { clientX: 450 })
      act(() => {
        vi.advanceTimersByTime(DOUBLE_CLICK_MS)
      })

      expect(events.handlePlayPauseClick).toHaveBeenCalledOnce()
      expect(fullScreen.request).toHaveBeenCalledOnce()
    } finally {
      fullScreen.restore()
    }
  })

  it('takes back the play or pause of a double click slower than the wait for its second click', () => {
    vi.useFakeTimers()
    const { events } = renderLoaded()
    const stage = stageOf()
    fireEvent.pointerDown(stage, { pointerType: 'mouse' })
    fireEvent.click(stage, { detail: 1 })
    act(() => {
      vi.advanceTimersByTime(DOUBLE_CLICK_MS + 100)
    })

    fireEvent.click(stage, { detail: 2 })
    act(() => {
      vi.advanceTimersByTime(DOUBLE_CLICK_MS)
    })

    expect(events.handlePlayPauseClick).toHaveBeenCalledTimes(2)
  })

  it('gives Space and the arrows back to the player once the mouse lets the volume slider go', () => {
    vi.useFakeTimers()
    vi.spyOn(HTMLMediaElement.prototype, 'volume', 'get').mockReturnValue(0.5)
    renderLoaded()
    const slider = screen.getByRole('slider', { name: 'Volume' })
    fireEvent.pointerDown(slider, { pointerType: 'mouse' })
    act(() => {
      slider.focus()
    })

    fireEvent.pointerUp(document.body, { pointerType: 'mouse' })
    act(() => {
      vi.advanceTimersByTime(1)
    })

    expect(document.activeElement).not.toBe(slider)
  })

  it('keeps the controls while a slider is dragged, held still or past the edge of the stage', () => {
    vi.useFakeTimers()
    renderLoaded()
    const slider = screen.getByRole('slider', { name: 'Position' })
    const isHidden = () => slider.closest('[inert]') !== null

    fireEvent.pointerDown(slider, { pointerType: 'mouse' })
    fireEvent.pointerLeave(stageOf(), { pointerType: 'mouse' })
    act(() => {
      vi.advanceTimersByTime(CONTROLS_HIDE_MS * 2)
    })
    expect(isHidden()).toBe(false)
    fireEvent.pointerUp(document.body, { pointerType: 'mouse' })
    act(() => {
      vi.advanceTimersByTime(CONTROLS_HIDE_MS)
    })

    expect(isHidden()).toBe(true)
  })

  it('drops the play or pause of a click on the picture when a control is pressed right after it', () => {
    vi.useFakeTimers()
    const { events } = renderLoaded()
    const next = screen.getByRole('button', { name: 'Next episode' })
    fireEvent.pointerDown(stageOf(), { pointerType: 'mouse' })
    fireEvent.click(stageOf(), { detail: 1 })

    fireEvent.pointerDown(next, { pointerType: 'mouse' })
    fireEvent.click(next, { detail: 1 })
    act(() => {
      vi.advanceTimersByTime(DOUBLE_CLICK_MS)
    })

    expect(events.handlePlayPauseClick).not.toHaveBeenCalled()
  })

  it('leaves the focus where leaving the settings put it', () => {
    vi.useFakeTimers()
    const { events, view } = renderLoaded()
    fireEvent.click(screen.getByRole('button', { name: 'Player settings' }), { detail: 0 })
    view.rerender(<EpisodePlayerContent state={aPlayerState(aPlayer({ openSheet: 'settings' }))} events={events} />)
    act(() => {
      vi.advanceTimersByTime(1)
    })

    const share = screen.getByRole('button', { name: 'Share' })
    act(() => {
      share.focus()
    })
    expect(events.handleSheetDismiss).toHaveBeenCalledOnce()
    view.rerender(<EpisodePlayerContent state={aPlayerState(aPlayer())} events={events} />)
    act(() => {
      vi.advanceTimersByTime(1)
    })

    expect(document.activeElement).toBe(share)
  })

  it('does not pause on the click that closes the open settings', () => {
    vi.useFakeTimers()
    const { events } = renderLoaded({ openSheet: 'settings' })
    const stage = stageOf()

    fireEvent.pointerDown(stage, { pointerType: 'mouse' })
    fireEvent.click(stage, { detail: 1 })
    act(() => {
      vi.advanceTimersByTime(DOUBLE_CLICK_MS)
    })

    expect(events.handlePlayPauseClick).not.toHaveBeenCalled()
  })

  it('follows the volume slider as it moves and reports it once it is let go', () => {
    vi.spyOn(HTMLMediaElement.prototype, 'volume', 'get').mockReturnValue(0.5)
    const { events } = renderLoaded()
    const slider = screen.getByRole('slider', { name: 'Volume' })

    fireEvent.input(slider, { target: { value: '40' } })
    expect(getEpisodeVolume()).toEqual({ percent: 40, isMuted: false })
    expect(events.handleVolumeChange).not.toHaveBeenCalled()
    slider.dispatchEvent(new Event('change', { bubbles: true }))

    expect(events.handleVolumeChange).toHaveBeenCalledExactlyOnceWith(40)
  })

  it('mutes and brings the sound back with the volume button', () => {
    const { events } = renderLoaded()

    fireEvent.click(screen.getByRole('button', { name: 'Mute' }))
    fireEvent.click(screen.getByRole('button', { name: 'Unmute' }))

    expect(events.handleMuteToggle.mock.calls).toEqual([[true], [false]])
    expect(getEpisodeVolume().isMuted).toBe(false)
  })

  it('keeps the large buttons of a phone, with the sound button only while the episode is muted', () => {
    matchQueries((query) => query === '(max-width: 767px)')
    renderLoaded()
    expect(screen.queryByRole('button', { name: 'Mute' })).toBeNull()
    expect(screen.queryByRole('slider', { name: 'Volume' })).toBeNull()

    act(() => {
      saveEpisodeVolume({ percent: 100, isMuted: true })
    })

    expect(screen.getByRole('button', { name: 'Unmute' })).toBeTruthy()
  })

  it("keeps the volume in a computer's window as narrow as a phone", () => {
    matchQueries((query) => query === '(max-width: 767px)' || query === '(pointer: fine)')
    renderLoaded()

    expect(screen.getByRole('button', { name: 'Mute' })).toBeTruthy()
  })

  it('does not go full screen on a double click on the card that covers the stage', () => {
    const fullScreen = fakeFullScreen()
    try {
      renderLoaded({ status: 'failed' })
      const stage = stageOf()
      vi.spyOn(stage, 'getBoundingClientRect').mockReturnValue({ left: 0, width: 900 } as DOMRect)

      fireEvent.doubleClick(stage, { clientX: 450 })

      expect(fullScreen.request).not.toHaveBeenCalled()
    } finally {
      fullScreen.restore()
    }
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
