import { fireEvent, render, screen } from '@testing-library/react'
import { describe, expect, it, vi } from 'vitest'

import { EpisodeMiniPlayer } from './EpisodeMiniPlayer'
import type { EpisodeMiniPlayer as EpisodeMiniPlayerModel, EpisodeMiniPlayerEventKey } from './model'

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
    status: 'playing',
    progress: 0.4,
    ...overrides,
  }
}

function renderMiniPlayer(player: EpisodeMiniPlayerModel) {
  const onEvent = vi.fn<(key: EpisodeMiniPlayerEventKey) => void>()
  const { container } = render(<EpisodeMiniPlayer player={player} onEvent={onEvent} />)
  return { onEvent, container }
}

describe('EpisodeMiniPlayer', () => {
  it('plays the scene on at the position, with the progress', () => {
    const { container } = renderMiniPlayer(anEpisode())

    expect(screen.getByRole('progressbar').getAttribute('aria-valuenow')).toBe('40')
    expect(container.querySelector('img')?.getAttribute('src')).toBe('https://example.test/garden.webp?grant=abc')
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
})
