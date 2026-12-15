import { act, fireEvent, render, screen, waitFor } from '@testing-library/react'
import { afterEach, describe, expect, it, vi } from 'vitest'

import { EpisodePlayerContent } from './EpisodePlayerContent'
import type { EpisodePlayer } from './model'
import { aPlayer, aPlayerState, fakePlayerEvents } from './testData'

const LINK = 'https://www.bibleplanner.app/e/genesis/3?lang=en'
const LINK_AT_POSITION = 'https://www.bibleplanner.app/e/genesis/3?t=65&lang=en'

function renderLoaded(overrides: Partial<EpisodePlayer> = {}) {
  const events = fakePlayerEvents()
  render(
    <EpisodePlayerContent
      state={aPlayerState(aPlayer({ shareLink: LINK, shareLinkAtPosition: LINK_AT_POSITION, ...overrides }))}
      events={events}
    />,
  )
  return events
}

function stubClipboard(isAllowed = true) {
  const writeText = vi.fn<(text: string) => Promise<void>>(() =>
    isAllowed ? Promise.resolve() : Promise.reject(new Error('denied')),
  )
  vi.stubGlobal('navigator', { clipboard: { writeText } })
  return writeText
}

function openPopover() {
  fireEvent.click(screen.getByRole('button', { name: 'Share' }))
  return screen.getByRole('dialog', { name: 'Share episode' })
}

describe('sharing the episode', () => {
  afterEach(() => {
    vi.unstubAllGlobals()
    vi.restoreAllMocks()
  })

  it('shows the link at the moment by default, and the plain link once "Start at" is off', () => {
    renderLoaded()

    openPopover()
    const field = screen.getByRole<HTMLInputElement>('textbox', { name: 'Episode link' })
    expect(field.value).toBe(LINK_AT_POSITION)
    fireEvent.click(screen.getByRole('checkbox', { name: 'Start at 1:05' }))

    expect(field.value).toBe(LINK)
  })

  it('offers no "Start at" at the start of the episode', () => {
    renderLoaded({ positionSeconds: 0, shareLinkAtPosition: null })

    openPopover()

    expect(screen.getByRole<HTMLInputElement>('textbox', { name: 'Episode link' }).value).toBe(LINK)
    expect(screen.queryByRole('checkbox')).toBeNull()
  })

  it('copies the link, says so and reports it', async () => {
    const writeText = stubClipboard()
    const events = renderLoaded()

    openPopover()
    fireEvent.click(screen.getByRole('button', { name: 'Copy' }))

    await screen.findByRole('button', { name: 'Copied' })
    expect(writeText).toHaveBeenCalledWith(LINK_AT_POSITION)
    expect(events.handleLinkShare).toHaveBeenCalledWith(3, 'copy', 'share_popover', true)
  })

  it('reports nothing when the browser refuses the copy', async () => {
    const writeText = stubClipboard(false)
    vi.spyOn(console, 'error').mockImplementation(() => undefined)
    const events = renderLoaded()

    openPopover()
    fireEvent.click(screen.getByRole('button', { name: 'Copy' }))

    await waitFor(() => {
      expect(writeText).toHaveBeenCalledOnce()
    })
    await act(() => Promise.resolve())
    expect(events.handleLinkShare).not.toHaveBeenCalled()
    expect(screen.getByRole('button', { name: 'Copy' })).toBeTruthy()
  })

  it("hands the link to the browser's share sheet where it has one", () => {
    const share = vi.fn<(data: ShareData) => Promise<void>>(() => Promise.resolve())
    vi.stubGlobal('navigator', { share })
    const events = renderLoaded({ title: 'The fall' })

    openPopover()
    fireEvent.click(screen.getByRole('checkbox', { name: 'Start at 1:05' }))
    fireEvent.click(screen.getByRole('button', { name: 'Share via…' }))

    expect(share).toHaveBeenCalledWith({ title: 'The fall', url: LINK })
    expect(events.handleLinkShare).toHaveBeenCalledWith(3, 'share_sheet', 'share_popover', false)
  })

  it('offers no share sheet button where the browser has none', () => {
    renderLoaded()

    openPopover()

    expect(screen.queryByRole('button', { name: 'Share via…' })).toBeNull()
  })

  it('closes the popover when another episode comes on', () => {
    const events = fakePlayerEvents()
    const player = aPlayer({ shareLink: LINK, shareLinkAtPosition: LINK_AT_POSITION })
    const view = render(<EpisodePlayerContent state={aPlayerState(player)} events={events} />)
    openPopover()

    view.rerender(
      <EpisodePlayerContent
        state={aPlayerState({ ...player, episodeNumber: 4, title: 'The flood' })}
        events={events}
      />,
    )

    expect(screen.queryByRole('dialog', { name: 'Share episode' })).toBeNull()
  })

  it('keeps the popover closed when the episode it was opened on comes back', () => {
    const events = fakePlayerEvents()
    const player = aPlayer({ shareLink: LINK, shareLinkAtPosition: LINK_AT_POSITION })
    const view = render(<EpisodePlayerContent state={aPlayerState(player)} events={events} />)
    openPopover()

    view.rerender(
      <EpisodePlayerContent
        state={aPlayerState({ ...player, episodeNumber: 4, title: 'The flood' })}
        events={events}
      />,
    )
    view.rerender(<EpisodePlayerContent state={aPlayerState(player)} events={events} />)

    expect(screen.queryByRole('dialog', { name: 'Share episode' })).toBeNull()
  })

  it("copies the link, or the link at this moment, from the stage's menu", async () => {
    const writeText = stubClipboard()
    const events = renderLoaded()

    fireEvent.contextMenu(screen.getByRole('region', { name: 'The fall' }))
    fireEvent.click(screen.getByRole('menuitem', { name: 'Copy episode link' }))
    await waitFor(() => {
      expect(events.handleLinkShare).toHaveBeenCalledWith(3, 'copy', 'context_menu', false)
    })
    fireEvent.contextMenu(screen.getByRole('region', { name: 'The fall' }))
    fireEvent.click(screen.getByRole('menuitem', { name: 'Copy link at this moment (1:05)' }))

    await waitFor(() => {
      expect(events.handleLinkShare).toHaveBeenCalledWith(3, 'copy', 'context_menu', true)
    })
    expect(writeText.mock.calls).toEqual([[LINK], [LINK_AT_POSITION]])
  })

  it("has no item for the moment in the stage's menu at the start of the episode", () => {
    renderLoaded({ positionSeconds: 0, shareLinkAtPosition: null })

    fireEvent.contextMenu(screen.getByRole('region', { name: 'The fall' }))

    expect(screen.getByRole('menuitem', { name: 'Copy episode link' })).toBeTruthy()
    expect(screen.queryByRole('menuitem', { name: /at this moment/ })).toBeNull()
  })
})
