import { describe, expect, it } from 'vitest'

import { messages } from '@/i18n/messages'
import { bookDetails, continueLabel, partTitle, rowMeta, rowStateText } from './format'
import { aBook, aPart, aRow } from './testData'

const strings = messages.en.episodes

describe('bookDetails', () => {
  it('says what a series nobody started costs, and how much of a started one was heard', () => {
    const book = aBook({ listenedCount: 0, episodeCount: 16, percent: 0 })
    expect(bookDetails({ ...book, unstartedAccess: 'free_introduction' }, strings)).toBe('16 episodes · Free introduction')
    expect(bookDetails({ ...book, unstartedAccess: 'pro' }, strings)).toBe('16 episodes · Pro')
    expect(bookDetails({ ...book, unstartedAccess: 'included' }, strings)).toBe('16 episodes')
    expect(bookDetails(aBook(), strings)).toBe('3 / 12 completed · 25%')
  })
})

describe('continueLabel', () => {
  it('words the button after what the ViewModel picked', () => {
    expect(continueLabel('continue', 3, strings)).toBe('Continue · Ep. 3')
    expect(continueLabel('start', 1, strings)).toBe('Start · Ep. 1')
    expect(continueLabel('continue', 0, strings)).toBe('Continue · Introduction')
    expect(continueLabel('start', 0, strings)).toBe('Start · Introduction')
    expect(continueLabel('listen_again', 1, strings)).toBe('Listen again')
  })

  it('reads like the other UIs in Portuguese', () => {
    expect(continueLabel('start', 1, messages['pt-BR'].episodes)).toBe('Começar · Ep. 1')
    expect(continueLabel('listen_again', 1, messages['pt-BR'].episodes)).toBe('Ouvir de novo')
  })
})

describe('partTitle', () => {
  it('names the introduction, a part the server named, and a part by its episodes', () => {
    expect(partTitle(aPart({ titleKind: 'introduction', title: null }), strings)).toBe('Introduction')
    expect(partTitle(aPart({ titleKind: 'named', title: 'Os patriarcas' }), strings)).toBe('Os patriarcas')
    expect(partTitle(aPart({ titleKind: 'range', title: null, firstEpisode: 2, lastEpisode: 9 }), strings)).toBe(
      'Episodes 2–9',
    )
  })
})

describe('rowMeta', () => {
  it('gives the chapters and the length', () => {
    expect(rowMeta(aRow({ firstChapter: 1, lastChapter: 3, durationMinutes: 14 }), strings)).toBe('Chapters 1–3 · 14 min')
    expect(rowMeta(aRow({ firstChapter: 5, lastChapter: 5, durationMinutes: 9 }), strings)).toBe('Chapter 5 · 9 min')
  })

  it('gives the length alone for an episode that covers no chapter', () => {
    expect(rowMeta(aRow({ firstChapter: null, lastChapter: null, durationMinutes: 6 }), strings)).toBe('6 min')
  })
})

describe('rowStateText', () => {
  it('says what the pictures show', () => {
    expect(rowStateText(aRow(), strings)).toBe('')
    expect(rowStateText(aRow({ isLocked: true, isFinished: true }), strings)).toBe('Pro episode, Completed')
    expect(rowStateText(aRow({ playback: 'playing' }), strings)).toBe('Playing')
    expect(rowStateText(aRow({ playback: 'paused' }), strings)).toBe('Paused')
  })
})
