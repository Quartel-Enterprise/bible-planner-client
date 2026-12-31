import { act, fireEvent, render, screen } from '@testing-library/react'
import { describe, expect, it, vi } from 'vitest'

import { EpisodeMiniPlayer } from './EpisodeMiniPlayer'
import { getEpisodeVolume, saveEpisodeVolume } from './episodeVolume'
import type {
  EpisodeMiniPlayerDrag,
  EpisodeMiniPlayer as EpisodeMiniPlayerModel,
  EpisodeMiniPlayerEventKey,
  EpisodeMiniPlayerPlacement,
} from './model'

function anEpisode(overrides: Partial<EpisodeMiniPlayerModel> = {}): EpisodeMiniPlayerModel {
  return {
    bookId: 'GEN',
    episodeNumber: 3,
    title: 'The garden',
    seriesTitle: 'Genesis',
    scenes: [
      {
        imageUrl: 'https://example.test/garden.webp?grant=abc',
        imageCacheKey: 'episodes/garden.webp',
        motion: 'zoom_in',
        fromSeconds: 0,
        progress: 0.5,
      },
    ],
    isAudioOnly: false,
    thumbnailUrl: 'https://example.test/drawing.webp',
    status: 'playing',
    progress: 0.4,
    ...overrides,
  }
}

const bottomEnd: EpisodeMiniPlayerPlacement = { corner: 'bottom_end', isDocked: false }

function renderMiniPlayer(player: EpisodeMiniPlayerModel, placement: EpisodeMiniPlayerPlacement = bottomEnd) {
  const onEvent = vi.fn<(key: EpisodeMiniPlayerEventKey) => void>()
  const onDragEnd = vi.fn<(drag: EpisodeMiniPlayerDrag) => void>()
  const { container } = render(
    <EpisodeMiniPlayer player={player} placement={placement} onEvent={onEvent} onDragEnd={onDragEnd} />,
  )
  return { onEvent, onDragEnd, container }
}

describe('EpisodeMiniPlayer', () => {
  it('plays the scene on at the position, with the progress', () => {
    const { container } = renderMiniPlayer(anEpisode())

    expect(screen.getByRole('progressbar').getAttribute('aria-valuenow')).toBe('40')
    expect(container.querySelector('img')?.getAttribute('src')).toBe('https://example.test/garden.webp?grant=abc')
    expect(container.querySelectorAll('img')).toHaveLength(1)
    expect(screen.queryByText('Audio only')).toBeNull()
  })

  it('with audio only on, shows the cover under the words saying so, as the stage does', () => {
    const { container } = renderMiniPlayer(anEpisode({ scenes: [], isAudioOnly: true }))

    expect(container.querySelector('img')?.getAttribute('src')).toBe('https://example.test/drawing.webp')
    expect(screen.getByText('Audio only')).toBeTruthy()
    expect(screen.getByRole('button', { name: 'Open the episode player, The garden' })).toBeTruthy()
  })

  it('with audio only on and no cover yet, still says so', () => {
    const { container } = renderMiniPlayer(anEpisode({ scenes: [], isAudioOnly: true, thumbnailUrl: null }))

    expect(container.querySelector('img')).toBeNull()
    expect(screen.getByText('Audio only')).toBeTruthy()
  })

  it('draws no picture before the episode files load, and a spinner instead of play', () => {
    const { container } = renderMiniPlayer(anEpisode({ scenes: [], status: 'loading' }))

    expect(container.querySelector('img')).toBeNull()
    expect(screen.queryByRole('button', { name: 'Pause' })).toBeNull()
    expect(screen.queryByRole('button', { name: 'Play' })).toBeNull()
  })

  it('sends its controls', () => {
    const { onEvent } = renderMiniPlayer(anEpisode())

    fireEvent.click(screen.getByRole('button', { name: 'Pause' }))
    fireEvent.click(screen.getByRole('button', { name: 'Open the episode player, The garden' }))
    fireEvent.click(screen.getByRole('button', { name: 'Stop episode' }))

    expect(onEvent.mock.calls).toEqual([['play_pause'], ['open'], ['close']])
  })

  it('says the episode is muted and brings its sound back', () => {
    const { onEvent } = renderMiniPlayer(anEpisode())
    expect(screen.queryByRole('button', { name: 'Unmute' })).toBeNull()
    act(() => {
      saveEpisodeVolume({ percent: 40, isMuted: true })
    })

    fireEvent.click(screen.getByRole('button', { name: 'Unmute' }))

    expect(getEpisodeVolume()).toEqual({ percent: 40, isMuted: false })
    expect(onEvent.mock.calls).toEqual([['unmute']])
    expect(screen.queryByRole('button', { name: 'Unmute' })).toBeNull()
  })

  it('offers to play while paused', () => {
    renderMiniPlayer(anEpisode({ status: 'paused' }))

    expect(screen.getByRole('button', { name: 'Play' })).toBeTruthy()
  })

  it('offers to try again a failed episode, without progress', () => {
    const { onEvent } = renderMiniPlayer(anEpisode({ status: 'failed', progress: null }))

    fireEvent.click(screen.getByRole('button', { name: 'Try again' }))

    expect(onEvent.mock.calls).toEqual([['play_pause']])
    expect(screen.queryByRole('progressbar')).toBeNull()
  })

  it('offers to listen again once the episode ended', () => {
    renderMiniPlayer(anEpisode({ status: 'ended', progress: 1 }))

    expect(screen.getByRole('button', { name: 'Listen again' })).toBeTruthy()
  })

  it('docked, shows only its tab, which brings the video back', () => {
    const { onEvent } = renderMiniPlayer(anEpisode(), { corner: 'bottom_end', isDocked: true })

    fireEvent.click(screen.getByRole('button', { name: 'Show the mini player' }))

    expect(onEvent.mock.calls).toEqual([['undock']])
    expect(screen.queryByRole('button', { name: 'Stop episode' })).toBeNull()
  })

  it('has no tab while it rests in a corner', () => {
    renderMiniPlayer(anEpisode(), { corner: 'top_start', isDocked: false })

    expect(screen.queryByRole('button', { name: 'Show the mini player' })).toBeNull()
  })

  it('sends where a drag of the video was let go, and swallows the click that ends it', () => {
    const { onEvent, onDragEnd } = renderMiniPlayer(anEpisode())
    const video = screen.getByRole('region', { name: 'Episode playing' })

    fireEvent.pointerDown(video, { pointerId: 1, button: 0, clientX: 100, clientY: 100 })
    fireEvent.pointerMove(video, { pointerId: 1, clientX: 60, clientY: 40 })
    fireEvent.pointerUp(video, { pointerId: 1, clientX: 60, clientY: 40 })
    fireEvent.click(screen.getByRole('button', { name: 'Open the episode player, The garden' }))

    expect(onDragEnd).toHaveBeenCalledTimes(1)
    expect(onEvent).not.toHaveBeenCalled()
  })

  it("takes a press that doesn't move as a click", () => {
    const { onEvent, onDragEnd } = renderMiniPlayer(anEpisode())
    const open = screen.getByRole('button', { name: 'Open the episode player, The garden' })

    fireEvent.pointerDown(open, { pointerId: 1, button: 0, clientX: 100, clientY: 100 })
    fireEvent.pointerUp(open, { pointerId: 1, clientX: 102, clientY: 101 })
    fireEvent.click(open)

    expect(onDragEnd).not.toHaveBeenCalled()
    expect(onEvent.mock.calls).toEqual([['open']])
  })
})
