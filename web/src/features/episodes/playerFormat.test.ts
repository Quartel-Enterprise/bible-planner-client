import { describe, expect, it } from 'vitest'

import { messages } from '@/i18n/messages'
import { chaptersText, clock, headingDetails, isShowingStatusOverlay, sceneTransform } from './playerFormat'
import { aPlayer } from './testData'

const { episodePlayer: strings } = messages.en

describe('clock', () => {
  it('shows whole minutes and seconds, past an hour too, and never below zero', () => {
    expect(clock(65.9)).toBe('1:05')
    expect(clock(3725)).toBe('62:05')
    expect(clock(-3)).toBe('0:00')
  })
})

describe('chaptersText', () => {
  // The player's rows keep the passage's last word whole and on the length's line, so that word has to be the chapters.
  it('ends with the chapters in every language', () => {
    for (const { episodePlayer } of Object.values(messages)) {
      expect(chaptersText('Genesis', 3, 5, episodePlayer)).toMatch(/ 3–5$/)
      expect(chaptersText('Genesis', 3, 3, episodePlayer)).toMatch(/ 3$/)
    }
  })
})

describe('headingDetails', () => {
  it('names the chapters and where the episode stands in the series', () => {
    expect(headingDetails(aPlayer({ firstChapter: 1, lastChapter: 2 }), strings)).toBe('Genesis 1–2 · Episode 3 of 12')
  })

  it('names an introduction by its name, whatever the count', () => {
    const introduction = aPlayer({ episodeNumber: 0, firstChapter: null, lastChapter: null })
    expect(headingDetails(introduction, strings)).toBe('Introduction')
    expect(headingDetails({ ...introduction, episodeCount: null }, strings)).toBe('Introduction')
    expect(strings.title('Genesis', 0)).toBe('Genesis · Introduction')
  })

  it('names the episode alone when it covers no chapter, and before the series loads its count', () => {
    expect(headingDetails(aPlayer({ firstChapter: null, lastChapter: null, episodeCount: null }), strings)).toBe(
      'Episode 3',
    )
  })
})

describe('isShowingStatusOverlay', () => {
  it('covers the stage while loading before the first frame, after a failure and at the end', () => {
    expect(isShowingStatusOverlay(aPlayer({ status: 'loading', frame: null }))).toBe(true)
    expect(isShowingStatusOverlay(aPlayer({ status: 'loading' }))).toBe(false)
    expect(isShowingStatusOverlay(aPlayer({ status: 'failed' }))).toBe(true)
    expect(isShowingStatusOverlay(aPlayer({ status: 'ended' }))).toBe(true)
    expect(isShowingStatusOverlay(aPlayer({ status: 'paused' }))).toBe(false)
  })
})

describe('sceneTransform', () => {
  it('zooms in, zooms out or pans with the scene', () => {
    expect(sceneTransform('zoom_in', 0)).toBe('scale(1)')
    expect(sceneTransform('zoom_in', 1)).toBe('scale(1.12)')
    expect(sceneTransform('zoom_out', 1)).toBe('scale(1)')
    expect(sceneTransform('pan', 0.5)).toBe('scale(1.12) translateX(0%)')
    expect(sceneTransform('pan', 1)).toBe('scale(1.12) translateX(4%)')
  })
})
