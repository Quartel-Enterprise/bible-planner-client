import { fireEvent, render, screen, within } from '@testing-library/react'
import { afterEach, beforeEach, describe, expect, it, vi } from 'vitest'

import { EpisodePlayerContent } from './EpisodePlayerContent'
import { getEpisodeVolume, saveEpisodeVolume } from './episodeVolume'
import type { EpisodePlayer } from './model'
import { aPlayer, aPlayerState, fakePlayerEvents } from './testData'

function renderLoaded(overrides: Partial<EpisodePlayer> = {}) {
  const events = fakePlayerEvents()
  const view = render(<EpisodePlayerContent state={aPlayerState(aPlayer(overrides))} events={events} />)
  return { events, view }
}

function stage(): HTMLElement {
  return screen.getByRole('region', { name: 'The fall' })
}

describe("the player's keys", () => {
  beforeEach(() => {
    saveEpisodeVolume({ percent: 50, isMuted: false })
  })
  afterEach(() => {
    vi.restoreAllMocks()
  })

  it('sends each key as its shortcut, and says when it is held', () => {
    const { events } = renderLoaded()

    fireEvent.keyDown(document.body, { key: 'k' })
    fireEvent.keyDown(document.body, { key: 'j' })
    fireEvent.keyDown(document.body, { key: 'l', repeat: true })
    fireEvent.keyDown(document.body, { key: 'End' })
    fireEvent.keyDown(document.body, { key: 'N', shiftKey: true })
    fireEvent.keyDown(document.body, { key: '>', shiftKey: true })
    fireEvent.keyDown(document.body, { key: '?', shiftKey: true })

    expect(events.handleShortcutPress.mock.calls).toEqual([
      ['play_pause', false],
      ['skip_backward', false],
      ['skip_forward', true],
      ['seek_to_end', false],
      ['next_episode', false],
      ['faster', false],
      ['shortcuts_list', false],
    ])
  })

  it('goes to the tenth of the episode a digit says, once while it is held', () => {
    const { events } = renderLoaded()

    fireEvent.keyDown(document.body, { key: '3' })
    fireEvent.keyDown(document.body, { key: '3', repeat: true })
    fireEvent.keyDown(document.body, { key: '0' })

    expect(events.handleShortcutPercentPress.mock.calls).toEqual([[30], [0]])
    expect(events.handleShortcutPress).not.toHaveBeenCalled()
  })

  it('adds up the seconds a run of keys skipped, and starts over the other way', () => {
    renderLoaded()

    fireEvent.keyDown(document.body, { key: 'ArrowRight' })
    fireEvent.keyDown(document.body, { key: 'l' })
    expect(screen.getByText('+15')).toBeTruthy()

    fireEvent.keyDown(document.body, { key: 'ArrowLeft' })
    expect(screen.getByText('-5')).toBeTruthy()
  })

  it('skips seconds with an arrow pressed on the position slider, rather than step it', () => {
    const { events } = renderLoaded()

    const isLeftToTheSlider = fireEvent.keyDown(screen.getByRole('slider', { name: 'Position' }), { key: 'ArrowRight' })

    expect(isLeftToTheSlider).toBe(false)
    expect(events.handleShortcutPress).toHaveBeenCalledExactlyOnceWith('skip_forward_short', false)
    expect(screen.getByText('+5')).toBeTruthy()
  })

  it('changes the volume with Up and Down on the video, and counts it once the key is let go', () => {
    const { events } = renderLoaded()

    fireEvent.keyDown(stage(), { key: 'ArrowUp' })
    fireEvent.keyDown(stage(), { key: 'ArrowUp', repeat: true })
    expect(getEpisodeVolume().percent).toBe(60)
    expect(events.handleVolumeChange).not.toHaveBeenCalled()

    fireEvent.keyUp(stage(), { key: 'ArrowUp' })
    expect(events.handleVolumeChange).toHaveBeenCalledExactlyOnceWith(60)
  })

  it('waits for the volume key itself to be let go, not another one', () => {
    const { events } = renderLoaded()

    fireEvent.keyDown(stage(), { key: 'ArrowUp' })
    fireEvent.keyUp(stage(), { key: 'k' })
    expect(events.handleVolumeChange).not.toHaveBeenCalled()

    fireEvent.keyUp(stage(), { key: 'ArrowUp' })
    expect(events.handleVolumeChange).toHaveBeenCalledExactlyOnceWith(55)
  })

  it('keeps the volume to go back to, and counts nothing, when Down is pressed while muted', () => {
    saveEpisodeVolume({ percent: 80, isMuted: true })
    const { events } = renderLoaded()

    fireEvent.keyDown(stage(), { key: 'ArrowDown' })
    fireEvent.keyUp(stage(), { key: 'ArrowDown' })

    expect(getEpisodeVolume()).toEqual({ percent: 80, isMuted: true })
    expect(events.handleVolumeChange).not.toHaveBeenCalled()
  })

  it('leaves Up and Down to the page anywhere but on the video', () => {
    renderLoaded()

    const isLeftToThePage = fireEvent.keyDown(document.body, { key: 'ArrowDown' })

    expect(isLeftToThePage).toBe(true)
    expect(getEpisodeVolume().percent).toBe(50)
  })

  it('lists the keys that work here, in two groups, with no theater mode in one column', () => {
    renderLoaded({ openSheet: 'shortcuts' })

    const list = screen.getByRole('dialog', { name: 'Keyboard shortcuts' })
    expect(within(list).getByRole('button', { name: 'Close' })).toBeTruthy()
    expect(within(list).getAllByRole('heading', { level: 3 }).map((heading) => heading.textContent)).toEqual([
      'Playback',
      'Picture and sound',
    ])
    expect(within(list).getByText('Play or pause').parentElement?.textContent).toBe('Play or pauseSpaceorK')
    expect(within(list).getByText('Go back 5 seconds')).toBeTruthy()
    expect(within(list).queryByText('Theater mode')).toBeNull()
  })

  it('closes the list with Escape or the key that opened it, and plays nothing meanwhile', () => {
    const { events } = renderLoaded({ openSheet: 'shortcuts' })
    const list = screen.getByRole('dialog', { name: 'Keyboard shortcuts' })

    fireEvent.keyDown(list, { key: 'k' })
    expect(events.handleShortcutPress).not.toHaveBeenCalled()

    fireEvent.keyDown(list, { key: '?', shiftKey: true })
    expect(events.handleSheetDismiss).toHaveBeenCalledTimes(1)

    fireEvent.keyDown(list, { key: 'Escape' })
    expect(events.handleSheetDismiss).toHaveBeenCalledTimes(2)
  })

  it("opens the list from the stage's menu", () => {
    const { events } = renderLoaded()

    fireEvent.contextMenu(stage())
    fireEvent.click(screen.getByRole('menuitem', { name: /Keyboard shortcuts/ }))

    expect(events.handleSheetOpen).toHaveBeenCalledWith('shortcuts')
  })
})
