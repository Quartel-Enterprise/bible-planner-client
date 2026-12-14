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
    artworkUrl: 'https://example.test/garden.webp?grant=abc',
    status: 'playing',
    progress: 0.4,
    remainingText: '12:05',
    ...overrides,
  }
}

function renderMiniPlayer(player: EpisodeMiniPlayerModel) {
  const onEvent = vi.fn<(key: EpisodeMiniPlayerEventKey) => void>()
  const { container } = render(<EpisodeMiniPlayer player={player} onEvent={onEvent} />)
  return { onEvent, container }
}

describe('EpisodeMiniPlayer', () => {
  it('shows the episode, its series with the time left, its picture and progress', () => {
    const { container } = renderMiniPlayer(anEpisode())

    expect(screen.getByText('The garden')).toBeTruthy()
    expect(screen.getByText('Genesis · 12:05 left')).toBeTruthy()
    expect(screen.getByRole('progressbar').getAttribute('aria-valuenow')).toBe('40')
    expect(container.querySelector('img')?.getAttribute('src')).toBe('https://example.test/garden.webp?grant=abc')
  })

  it('draws no picture before the episode files load', () => {
    const { container } = renderMiniPlayer(anEpisode({ artworkUrl: null, status: 'loading' }))

    expect(container.querySelector('img')).toBeNull()
    expect(screen.getByText('Loading episode…')).toBeTruthy()
    expect(screen.queryByRole('button', { name: 'Pause' })).toBeNull()
    expect(screen.queryByRole('button', { name: 'Play' })).toBeNull()
  })

  it('sends its controls', () => {
    const { onEvent } = renderMiniPlayer(anEpisode())

    fireEvent.click(screen.getByRole('button', { name: 'Pause' }))
    fireEvent.click(screen.getByRole('button', { name: 'Forward 15 seconds' }))
    fireEvent.click(screen.getByRole('button', { name: 'Pause, The garden' }))
    fireEvent.click(screen.getByRole('button', { name: 'Stop episode' }))

    expect(onEvent.mock.calls).toEqual([['play_pause'], ['skip_forward'], ['open'], ['close']])
  })

  it('offers to play while paused', () => {
    renderMiniPlayer(anEpisode({ status: 'paused' }))

    expect(screen.getByRole('button', { name: 'Play' })).toBeTruthy()
  })

  it('offers to try again a failed episode, without skipping', () => {
    const { onEvent } = renderMiniPlayer(anEpisode({ status: 'failed', progress: null }))

    expect(screen.getByText("Couldn't load this episode")).toBeTruthy()
    fireEvent.click(screen.getByRole('button', { name: 'Try again' }))

    expect(onEvent.mock.calls).toEqual([['play_pause']])
    expect(screen.queryByRole('button', { name: 'Forward 15 seconds' })).toBeNull()
    expect(screen.queryByRole('progressbar')).toBeNull()
  })

  it('offers to listen again once the episode ended', () => {
    renderMiniPlayer(anEpisode({ status: 'ended', progress: 1 }))

    expect(screen.getByText('Episode finished')).toBeTruthy()
    expect(screen.getByRole('button', { name: 'Listen again' })).toBeTruthy()
  })
})
