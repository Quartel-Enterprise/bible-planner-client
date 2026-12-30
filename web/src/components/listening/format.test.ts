import { describe, expect, it } from 'vitest'

import { messages } from '@/i18n/messages'
import { playbackSubtitle, splitAtWord, unavailableActionText, unavailableKey } from './format'
import { aPlayer } from './testData'

const strings = messages.en.listening

describe('unavailableKey', () => {
  it('names why a chapter cannot play', () => {
    expect(unavailableKey('needs_sign_in')).toBe('needs_sign_in')
    expect(unavailableKey('narration_paused')).toBe('narration_paused')
    expect(unavailableKey('limit_reached')).toBe('limit_reached')
  })

  it('is null while the chapter can play', () => {
    expect(unavailableKey('playing')).toBeNull()
    expect(unavailableKey('next_locked')).toBeNull()
  })
})

describe('unavailableActionText', () => {
  it('offers signing in, trying again, or nothing where neither helps', () => {
    expect(unavailableActionText('needs_sign_in', strings)).toBe('Sign In')
    expect(unavailableActionText('needs_connection', strings)).toBe('Try Again')
    expect(unavailableActionText('audio_unavailable', strings)).toBe('Try Again')
    expect(unavailableActionText('version_unavailable', strings)).toBeNull()
    expect(unavailableActionText('narration_paused', strings)).toBeNull()
    expect(unavailableActionText('limit_reached', strings)).toBeNull()
  })
})

describe('playbackSubtitle', () => {
  it('says the version and the time left while playing', () => {
    expect(playbackSubtitle(aPlayer(), strings)).toBe('ACF · 3:15 left')
  })

  it('says the time left while paused', () => {
    expect(playbackSubtitle(aPlayer({ status: 'paused' }), strings)).toBe('Paused · 3:15 left')
  })

  it('says where the chapter stands in today’s reading', () => {
    expect(playbackSubtitle(aPlayer({ dayChapterIndex: 1, dayChapterCount: 3 }), strings)).toBe(
      'Today’s reading · 2 of 3 chapters · 3:15 left',
    )
  })

  it('says a chapter not loaded yet has to be played first', () => {
    expect(playbackSubtitle(aPlayer({ status: 'paused', verseCount: 0 }), strings)).toBe(
      'Paused · press play to listen',
    )
  })

  it('says a finished chapter can be heard again', () => {
    expect(playbackSubtitle(aPlayer({ status: 'finished' }), strings)).toBe('Chapter finished · play to hear it again')
  })
})

describe('splitAtWord', () => {
  it('splits a text around the word being read', () => {
    expect(splitAtWord('In the beginning God', 7, 16)).toEqual(['In the ', 'beginning', ' God'])
  })

  it('is null when there is no word, or its offsets fall outside the text', () => {
    expect(splitAtWord('In the beginning', null, null)).toBeNull()
    expect(splitAtWord('In the', 3, 20)).toBeNull()
    expect(splitAtWord('In the', 4, 4)).toBeNull()
  })
})
