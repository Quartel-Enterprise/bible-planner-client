import { fireEvent, render, screen } from '@testing-library/react'
import { describe, expect, it, vi } from 'vitest'

import { ListeningMiniPlayer } from './ListeningMiniPlayer'
import type { ListeningPlayer, MiniPlayerEventKey } from './model'
import { aPlayer } from './testData'

const bookNames: ReadonlyMap<string, string> = new Map([
  ['GEN', 'Genesis'],
  ['EXO', 'Exodus'],
])

function renderMiniPlayer(player: ListeningPlayer) {
  const onEvent = vi.fn<(key: MiniPlayerEventKey) => void>()
  render(<ListeningMiniPlayer player={player} bookNames={bookNames} onEvent={onEvent} />)
  return onEvent
}

describe('ListeningMiniPlayer', () => {
  it('shows the verse being read and where the chapter stands', () => {
    renderMiniPlayer(aPlayer())

    expect(screen.getByText('Genesis 1:2')).toBeTruthy()
    expect(screen.getByText('ACF · 3:15 left')).toBeTruthy()
    expect(screen.getByRole('progressbar').getAttribute('aria-valuenow')).toBe('25')
  })

  it('sends its controls', () => {
    const onEvent = renderMiniPlayer(aPlayer())

    fireEvent.click(screen.getByRole('button', { name: 'Pause' }))
    fireEvent.click(screen.getByRole('button', { name: 'Next Verse' }))
    fireEvent.click(screen.getByRole('button', { name: 'Open the Player, Genesis 1:2' }))
    fireEvent.click(screen.getByRole('button', { name: 'Stop Listening' }))

    expect(onEvent.mock.calls).toEqual([['play_pause'], ['next_verse'], ['open'], ['close']])
  })

  it('offers to play while paused', () => {
    renderMiniPlayer(aPlayer({ status: 'paused' }))

    expect(screen.getByRole('button', { name: 'Play' })).toBeTruthy()
  })

  it('says why a chapter cannot play, with the way out', () => {
    const onEvent = renderMiniPlayer(aPlayer({ status: 'needs_sign_in' }))

    expect(screen.getByText('Sign in to listen')).toBeTruthy()
    fireEvent.click(screen.getByRole('button', { name: 'Sign In' }))

    expect(onEvent.mock.calls).toEqual([['unavailable_action']])
    expect(screen.queryByRole('button', { name: 'Pause' })).toBeNull()
  })

  it('names the version without narration and offers no action', () => {
    renderMiniPlayer(aPlayer({ status: 'version_unavailable' }))

    expect(screen.getByText('No narration for ACF')).toBeTruthy()
    expect(screen.queryByRole('button', { name: 'Try Again' })).toBeNull()
  })

  it('offers to unlock the next chapter', () => {
    const onEvent = renderMiniPlayer(
      aPlayer({ status: 'next_locked', lockedChapter: { bookId: 'EXO', chapterNumber: 1 } }),
    )

    expect(screen.getByText('Continue in Exodus 1')).toBeTruthy()
    fireEvent.click(screen.getByRole('button', { name: 'Unlock' }))

    expect(onEvent.mock.calls).toEqual([['unlock_next']])
  })

  it('offers to resume an interrupted chapter', () => {
    const onEvent = renderMiniPlayer(aPlayer({ status: 'interrupted' }))

    expect(screen.getByText('Paused at Genesis 1:2')).toBeTruthy()
    fireEvent.click(screen.getByRole('button', { name: 'Resume' }))

    expect(onEvent.mock.calls).toEqual([['play_pause']])
  })
})
