import { fireEvent, render, screen } from '@testing-library/react'
import { describe, expect, it } from 'vitest'

import { aPlayer } from '@/components/listening/testData'
import { ListeningPlayerContent } from './ListeningPlayerContent'
import type { ListeningPlayerState } from './model'
import { aPlayerState, fakePlayerEvents } from './testData'

const bookNames: ReadonlyMap<string, string> = new Map([['GEN', 'Genesis']])

function renderPlayer(state: ListeningPlayerState) {
  const events = fakePlayerEvents()
  render(<ListeningPlayerContent state={state} bookNames={bookNames} events={events} />)
  return events
}

describe('ListeningPlayerContent', () => {
  it('titles the sheet by the chapter and says what it is narrated from', () => {
    renderPlayer(aPlayerState())

    expect(screen.getByRole('heading', { name: 'Genesis 1' })).toBeTruthy()
    expect(screen.getByText('ACF version · 31 verses · 4:20')).toBeTruthy()
  })

  it('marks the word being read in the verse', () => {
    renderPlayer(aPlayerState({ player: aPlayer({ wordTarget: 'verse', wordStart: 4, wordEnd: 9 }) }))

    expect(screen.getByText('earth').tagName).toBe('MARK')
  })

  it('leaves the verse plain with the word highlight off', () => {
    renderPlayer(
      aPlayerState({
        isWordHighlightEnabled: false,
        player: aPlayer({ wordTarget: 'verse', wordStart: 4, wordEnd: 9 }),
      }),
    )

    expect(screen.getByText('The earth was without form.')).toBeTruthy()
    expect(screen.queryByText('earth')).toBeNull()
  })

  it('sends the playback controls, with no previous chapter to go to', () => {
    const events = renderPlayer(aPlayerState())

    fireEvent.click(screen.getByRole('button', { name: 'Pause' }))
    fireEvent.click(screen.getByRole('button', { name: 'Previous Verse' }))
    fireEvent.click(screen.getByRole('button', { name: 'Next Verse' }))
    fireEvent.click(screen.getByRole('button', { name: 'Next Chapter' }))

    expect(events.handlePlayPauseClick).toHaveBeenCalledOnce()
    expect(events.handlePreviousVerseClick).toHaveBeenCalledOnce()
    expect(events.handleNextVerseClick).toHaveBeenCalledOnce()
    expect(events.handleNextChapterClick).toHaveBeenCalledOnce()
    expect(screen.getByRole<HTMLButtonElement>('button', { name: 'Previous Chapter' }).disabled).toBe(true)
  })

  it('seeks once the position is let go', () => {
    const events = renderPlayer(aPlayerState())
    const slider = screen.getByRole('slider', { name: 'Position in the Chapter' })

    fireEvent.input(slider, { target: { value: '500' } })
    expect(events.handleSeek).not.toHaveBeenCalled()
    fireEvent.change(slider, { target: { value: '500' } })

    expect(events.handleSeek.mock.calls).toEqual([[0.5]])
  })

  it('sends the speed and the sleep timer picked', () => {
    const events = renderPlayer(aPlayerState())

    fireEvent.click(screen.getByRole('radio', { name: '1.5×' }))
    fireEvent.click(screen.getByRole('radio', { name: '15 min' }))

    expect(events.handleSpeedClick.mock.calls).toEqual([[1.5]])
    expect(events.handleSleepTimerClick.mock.calls).toEqual([['fifteen_minutes']])
  })

  it('says when the sleep timer pauses', () => {
    renderPlayer(aPlayerState({ sleepTimerOption: 'fifteen_minutes', sleepTimerRemaining: '12:30' }))

    expect(screen.getByText('Pauses in 12:30')).toBeTruthy()
  })

  it('says which chapter comes next and sends the switches', () => {
    const events = renderPlayer(aPlayerState())

    expect(screen.getByText('When it ends, moves on to Genesis 2')).toBeTruthy()
    fireEvent.click(screen.getByRole('switch', { name: 'Continue to the Next Chapter' }))
    fireEvent.click(screen.getByRole('switch', { name: 'Highlight the Word Being Read' }))

    expect(events.handleAutoNextToggle.mock.calls).toEqual([[false]])
    expect(events.handleWordHighlightToggle.mock.calls).toEqual([[false]])
  })

  it('offers to unlock a locked next chapter instead of playing', () => {
    const events = renderPlayer(
      aPlayerState({ player: aPlayer({ status: 'next_locked', lockedChapter: { bookId: 'GEN', chapterNumber: 2 } }) }),
    )

    expect(screen.getByRole<HTMLButtonElement>('button', { name: 'Play' }).disabled).toBe(true)
    fireEvent.click(screen.getByRole('button', { name: 'Unlock' }))

    expect(events.handleUnlockClick).toHaveBeenCalledOnce()
  })

  it('says why the chapter cannot play, with the way out', () => {
    const events = renderPlayer(aPlayerState({ player: aPlayer({ status: 'needs_connection' }) }))

    expect(screen.getByText('No connection')).toBeTruthy()
    fireEvent.click(screen.getByRole('button', { name: 'Try Again' }))

    expect(events.handleUnavailableActionClick).toHaveBeenCalledOnce()
  })

  it('closes through its ViewModel, once', () => {
    const events = renderPlayer(aPlayerState())

    const close = screen.getAllByRole('button', { name: 'Close' }).at(-1)
    if (!close) throw new Error('Expected the close button')
    fireEvent.click(close)
    fireEvent.click(close)

    expect(events.handleDismiss).toHaveBeenCalledOnce()
  })

  it('skips with the keys a video site uses, and shows the seconds a run adds up to', () => {
    const events = renderPlayer(aPlayerState())
    const sheet = screen.getByRole('dialog')

    fireEvent.keyDown(sheet, { key: 'ArrowLeft' })
    fireEvent.keyDown(sheet, { key: 'ArrowLeft', repeat: true })
    fireEvent.keyDown(sheet, { key: 'j' })
    expect(screen.getByText('-20')).toBeTruthy()

    fireEvent.keyDown(screen.getByRole('slider', { name: 'Position in the Chapter' }), { key: 'ArrowRight' })
    expect(screen.getByText('+5')).toBeTruthy()
    expect(events.handleSkipBy.mock.calls).toEqual([
      [-5, false],
      [-5, true],
      [-10, false],
      [5, false],
    ])
  })

  it('leaves the arrows to a choice in focus', () => {
    const events = renderPlayer(aPlayerState())

    fireEvent.keyDown(screen.getByRole('radio', { name: 'Off' }), { key: 'ArrowRight' })

    expect(events.handleSkipBy).not.toHaveBeenCalled()
  })

  it('skips nowhere while the chapter has no position', () => {
    const events = renderPlayer(aPlayerState({ player: aPlayer({ status: 'preparing', canSkip: false }) }))
    fireEvent.keyDown(screen.getByRole('dialog'), { key: 'ArrowRight' })
    const isLeftToTheSlider = fireEvent.keyDown(screen.getByRole('slider', { name: 'Position in the Chapter' }), {
      key: 'ArrowRight',
    })

    expect(isLeftToTheSlider).toBe(false)
    expect(events.handleSkipBy).not.toHaveBeenCalled()
    expect(screen.queryByText('+5')).toBeNull()
  })

  it('leaves the keys pressed outside the sheet to whoever is there', () => {
    const events = renderPlayer(aPlayerState())

    fireEvent.keyDown(document.body, { key: 'ArrowRight' })

    expect(events.handleSkipBy).not.toHaveBeenCalled()
  })
})
