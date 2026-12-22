import { act, fireEvent, render, screen, within } from '@testing-library/react'
import { afterEach, beforeEach, describe, expect, it, vi } from 'vitest'

import { ScreenVisibilityContext } from '@/navigation/screenVisibility'
import { EpisodePlayerContent } from './EpisodePlayerContent'
import type { EpisodePlayer } from './model'
import { aNext, aPlayer, aPlayerState, fakePlayerEvents } from './testData'
import { NO_VIDEO_CLOSE_MS } from './useEpisodePictureInPicture'

/** The browser's side, which jsdom has none of: the media session's action and the window it opens, an iframe here. */
function fakeBrowser() {
  const handlers = new Map<string, () => void>()
  const windows: { opened: Window; close: ReturnType<typeof vi.fn<() => void>> }[] = []
  const requestWindow = vi.fn(() => {
    const frame = document.createElement('iframe')
    document.body.append(frame)
    const opened = frame.contentWindow
    if (!opened) throw new Error('The iframe has no window')
    const close = vi.fn(() => {
      opened.dispatchEvent(new Event('pagehide'))
    })
    opened.close = close
    windows.push({ opened, close })
    return Promise.resolve(opened)
  })
  const setActionHandler = vi.fn((action: string, handler: (() => void) | null) => {
    if (handler) handlers.set(action, handler)
    else handlers.delete(action)
  })
  Object.defineProperty(navigator, 'mediaSession', { value: { setActionHandler }, configurable: true })
  Object.defineProperty(window, 'documentPictureInPicture', { value: { requestWindow }, configurable: true })
  return {
    requestWindow,
    setActionHandler,
    isOffered: () => handlers.has('enterpictureinpicture'),
    /** What the browser does once the tab hides. */
    enter: async () => {
      await act(async () => {
        handlers.get('enterpictureinpicture')?.()
        await new Promise((resolve) => setTimeout(resolve, 0))
      })
      const last = windows.at(-1)
      if (!last) throw new Error('No window opened')
      return last
    },
  }
}

function setHidden(isHidden: boolean) {
  Object.defineProperty(document, 'hidden', { value: isHidden, configurable: true })
  act(() => {
    document.dispatchEvent(new Event('visibilitychange'))
  })
}

function renderPlayer(overrides: Partial<EpisodePlayer> = {}) {
  const events = fakePlayerEvents()
  const contentOf = (changes: Partial<EpisodePlayer>, isTop = true) => (
    <ScreenVisibilityContext value={isTop}>
      <EpisodePlayerContent state={aPlayerState(aPlayer(changes))} events={events} />
    </ScreenVisibilityContext>
  )
  const view = render(contentOf(overrides))
  return {
    events,
    view,
    update: (changes: Partial<EpisodePlayer>) => {
      view.rerender(contentOf(changes))
    },
    /** Another screen, such as the reader a reference opens, goes over the player, which stays mounted under it. */
    cover: () => {
      view.rerender(contentOf(overrides, false))
    },
  }
}

describe('the episode in Picture-in-Picture', () => {
  let browser: ReturnType<typeof fakeBrowser>
  beforeEach(() => {
    browser = fakeBrowser()
  })
  afterEach(() => {
    vi.useRealTimers()
    for (const frame of document.querySelectorAll('iframe')) frame.remove()
    for (const sheet of document.head.querySelectorAll('style, link')) sheet.remove()
    Reflect.deleteProperty(document, 'hidden')
    Reflect.deleteProperty(navigator, 'mediaSession')
    Reflect.deleteProperty(window, 'documentPictureInPicture')
  })

  it('is offered only while a video plays', () => {
    const { update, view } = renderPlayer()
    expect(browser.isOffered()).toBe(true)

    update({ status: 'paused' })
    expect(browser.isOffered()).toBe(false)

    update({ isAudioOnly: true })
    expect(browser.isOffered()).toBe(false)

    update({})
    expect(browser.isOffered()).toBe(true)

    view.unmount()
    expect(browser.isOffered()).toBe(false)
  })

  it('leaves a browser without the window, or without the action, as it was', () => {
    Reflect.deleteProperty(window, 'documentPictureInPicture')
    const first = renderPlayer()
    expect(browser.setActionHandler).not.toHaveBeenCalled()
    first.view.unmount()

    browser = fakeBrowser()
    browser.setActionHandler.mockImplementation(() => {
      throw new TypeError('Unknown action')
    })
    renderPlayer()

    expect(screen.getByRole('region', { name: 'The fall' })).toBeTruthy()
  })

  it('draws the stage in the window, dressed as the page and in the dark theme', async () => {
    const sheet = document.createElement('style')
    sheet.textContent = '.stage { color: red }'
    document.head.append(sheet)
    document.documentElement.dataset.theme = 'light'
    document.documentElement.dataset.contrast = 'high'
    document.documentElement.lang = 'pt-BR'
    const { events } = renderPlayer({ subtitle: { text: 'In the garden.', speakerName: null } })

    const { opened } = await browser.enter()

    const stage = within(opened.document.body).getByRole('region', { name: 'The fall' })
    expect(within(stage).getByText('In the garden.')).toBeTruthy()
    expect(opened.document.head.querySelector('style')?.textContent).toBe('.stage { color: red }')
    expect(opened.document.documentElement.dataset.theme).toBe('dark')
    expect(opened.document.documentElement.dataset.contrast).toBe('high')
    expect(opened.document.documentElement.lang).toBe('pt-BR')
    expect(events.handlePictureInPictureEnter).toHaveBeenCalledOnce()
    delete document.documentElement.dataset.theme
    delete document.documentElement.dataset.contrast
    document.documentElement.lang = ''
  })

  it('waits for the style sheets before it draws the stage', async () => {
    const link = document.createElement('link')
    link.rel = 'stylesheet'
    link.href = '/assets/index.css'
    document.head.append(link)
    renderPlayer()

    const { opened } = await browser.enter()
    expect(within(opened.document.body).queryByRole('region')).toBeNull()
    const copy = opened.document.head.querySelector('link')
    expect(copy?.getAttribute('href')).toBe(link.href)
    await act(async () => {
      copy?.dispatchEvent(new Event('load'))
      await Promise.resolve()
    })

    expect(await within(opened.document.body).findByRole('region')).toBeTruthy()
  })

  it('keeps the stage moving with the tab hidden only while the window shows it', async () => {
    const { events } = renderPlayer()

    setHidden(true)
    expect(events.handleVisibleChange).toHaveBeenLastCalledWith(false)

    const { close } = await browser.enter()
    expect(events.handleVisibleChange).toHaveBeenLastCalledWith(true)

    act(() => {
      close()
    })
    expect(events.handleVisibleChange).toHaveBeenLastCalledWith(false)
    // Why: closing the window, or refusing the browser's permission, must not pause what the tab plays.
    expect(events.handlePictureInPictureControlClick).not.toHaveBeenCalled()
    expect(events.handlePlayPauseClick).not.toHaveBeenCalled()
  })

  it('sends its controls, and seeks', async () => {
    const { events } = renderPlayer({ nextEpisode: aNext() })
    const window = within((await browser.enter()).opened.document.body)

    for (const name of ['Back 10 seconds', 'Pause', 'Forward 10 seconds', 'Next episode']) {
      fireEvent.click(window.getByRole('button', { name }))
    }
    const slider = window.getByRole('slider', { name: 'Position' })
    fireEvent.input(slider, { target: { value: '90' } })
    fireEvent.change(slider)

    expect(events.handlePictureInPictureControlClick.mock.calls).toEqual([
      ['skip_backward'],
      ['play_pause'],
      ['skip_forward'],
      ['next'],
    ])
    expect(events.handleSeek).toHaveBeenLastCalledWith(90)
  })

  it('takes the player keys pressed in the window', async () => {
    const { events, update } = renderPlayer()
    const { opened } = await browser.enter()
    const { body } = opened.document

    for (const key of [' ', 'ArrowLeft', 'ArrowRight', 'c']) fireEvent.keyDown(body, { key })
    // Why: Space on a button presses that button, and the full screen, theater, transcript and mini player are the tab's.
    fireEvent.keyDown(within(body).getByRole('button', { name: 'Forward 10 seconds' }), { key: ' ' })
    for (const key of ['f', 't', 'r', 'i']) fireEvent.keyDown(body, { key })

    expect(events.handlePictureInPictureControlClick.mock.calls).toEqual([['play_pause'], ['skip_backward'], ['skip_forward']])
    expect(events.handleSubtitlesToggle).toHaveBeenCalledOnce()
    expect(events.handleTheaterModeToggle).not.toHaveBeenCalled()
    expect(events.handleTranscriptOpen).not.toHaveBeenCalled()
    expect(events.handleCloseClick).not.toHaveBeenCalled()

    update({ status: 'loading' })
    fireEvent.keyDown(body, { key: 'ArrowRight' })
    expect(events.handlePictureInPictureControlClick).toHaveBeenCalledTimes(3)
  })

  it('leaves the hidden page as it was while the window follows the episode, and catches up on the return', async () => {
    const { update } = renderPlayer({ subtitle: { text: 'In the garden.', speakerName: null } })
    setHidden(true)
    const window = within((await browser.enter()).opened.document.body)

    update({ subtitle: { text: 'Where are you?', speakerName: null } })
    expect(window.getByText('Where are you?')).toBeTruthy()
    expect(screen.queryByText('Where are you?')).toBeNull()

    setHidden(false)
    expect(screen.getByText('Where are you?')).toBeTruthy()
  })

  it('offers no next episode when it is locked or there is none', async () => {
    const { update } = renderPlayer({ nextEpisode: aNext({ isLocked: true }) })
    const window = within((await browser.enter()).opened.document.body)
    expect(window.queryByRole('button', { name: 'Next episode' })).toBeNull()

    update({ nextEpisode: null })

    expect(window.queryByRole('button', { name: 'Next episode' })).toBeNull()
  })

  it('plays an ended episode again and retries a failed one from the same button', async () => {
    const { events, update } = renderPlayer()
    const window = within((await browser.enter()).opened.document.body)

    update({ status: 'ended' })
    fireEvent.click(window.getByRole('button', { name: 'Listen again' }))
    expect(events.handleReplayClick).toHaveBeenCalledOnce()

    update({ status: 'failed' })
    fireEvent.click(window.getByRole('button', { name: 'Try again' }))
    expect(events.handleRetryClick).toHaveBeenCalledOnce()
    // Why: the page's own retry and replay, so they aren't counted as a play.
    expect(events.handlePictureInPictureControlClick).not.toHaveBeenCalled()
    expect(window.getByRole('button', { name: 'Forward 10 seconds' }).hasAttribute('disabled')).toBe(true)
  })

  it('stays open while paused and between two episodes, and closes once the video is gone', async () => {
    const { events, update, view } = renderPlayer()
    const { close } = await browser.enter()
    vi.useFakeTimers()
    const wait = (duration: number) => {
      act(() => {
        vi.advanceTimersByTime(duration)
      })
    }

    update({ status: 'paused' })
    wait(NO_VIDEO_CLOSE_MS)
    view.rerender(
      <ScreenVisibilityContext value>
        <EpisodePlayerContent state={{ status: 'loading', stopped: null, player: null }} events={events} />
      </ScreenVisibilityContext>,
    )
    wait(NO_VIDEO_CLOSE_MS - 1)
    update({ episodeNumber: 4 })
    wait(NO_VIDEO_CLOSE_MS)
    expect(close).not.toHaveBeenCalled()

    update({ isAudioOnly: true })
    wait(NO_VIDEO_CLOSE_MS)
    expect(close).toHaveBeenCalled()
  })

  it('is not offered under another screen, which closes the window opened from the tab', async () => {
    const { cover } = renderPlayer()
    const { close } = await browser.enter()

    cover()

    expect(close).toHaveBeenCalled()
    expect(browser.isOffered()).toBe(false)
  })

  it('closes the window with the page', async () => {
    const first = renderPlayer()
    const { close } = await browser.enter()
    first.view.unmount()
    expect(close).toHaveBeenCalled()
  })

  it.each([
    ['the page closes', ({ view }: ReturnType<typeof renderPlayer>) => { view.unmount() }],
    ['another screen covers it', ({ cover }: ReturnType<typeof renderPlayer>) => { cover() }],
    ['the episode turns to audio only', ({ update }: ReturnType<typeof renderPlayer>) => { update({ isAudioOnly: true }) }],
  ])('never shows a window still opening when %s', async (_, leave) => {
    const player = renderPlayer()
    let resolveWindow: (opened: Window) => void = () => undefined
    const { opened, close } = await browser.enter()
    act(() => {
      close()
    })
    close.mockClear()
    player.events.handlePictureInPictureEnter.mockClear()
    browser.requestWindow.mockImplementationOnce(() => new Promise<Window>((resolve) => (resolveWindow = resolve)))
    await browser.enter()

    leave(player)
    await act(async () => {
      resolveWindow(opened)
      await new Promise((resolve) => setTimeout(resolve, 0))
    })

    expect(close).toHaveBeenCalled()
    expect(player.events.handlePictureInPictureEnter).not.toHaveBeenCalled()
  })

  it('plays on when the browser refuses the window', async () => {
    const { events } = renderPlayer()
    browser.requestWindow.mockImplementationOnce(() => Promise.reject(new DOMException('Denied', 'NotAllowedError')))

    await expect(browser.enter()).rejects.toThrow('No window opened')

    expect(events.handlePictureInPictureEnter).not.toHaveBeenCalled()
    expect(browser.isOffered()).toBe(true)
  })
})
