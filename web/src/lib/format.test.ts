import { describe, expect, it } from 'vitest'

import { messages } from '@/i18n/messages'
import { formatLocalDateTime, languageName, parseLocalDateTime, readingLabel, verseReference } from './format'

describe('local date and time', () => {
  it('reads the wall clock time without a time zone moving it', () => {
    expect(parseLocalDateTime('2026-01-31T07:05')?.toISOString()).toBe('2026-01-31T07:05:00.000Z')
    expect(parseLocalDateTime('2026-01-31')).toBeNull()
  })

  it('formats in the locale', () => {
    expect(formatLocalDateTime('2026-01-31T19:05', 'pt-BR', { dateStyle: 'short', timeStyle: 'short' })).toBe(
      '31/01/2026, 19:05',
    )
    expect(formatLocalDateTime(undefined, 'en', { dateStyle: 'short' })).toBeNull()
  })
})

describe('verseReference', () => {
  const bookNames = new Map([['JHN', 'John']])

  it('writes the verses after the chapter', () => {
    expect(verseReference('JHN', 3, '16-17', bookNames)).toBe('John 3:16-17')
  })

  it('writes only the chapter without verses', () => {
    expect(verseReference('JHN', 3, null, bookNames)).toBe('John 3')
  })

  it('falls back to the BookId name before the names load', () => {
    expect(verseReference('GEN', 1, '1', new Map())).toBe('GEN 1:1')
  })
})

describe('readingLabel', () => {
  const bookNames = new Map([
    ['GEN', 'Genesis'],
    ['EXO', 'Exodus'],
  ])

  it('joins the passages with their book names and chapters', () => {
    expect(
      readingLabel(
        [
          { bookId: 'GEN', chapterRanges: '1-3' },
          { bookId: 'EXO', chapterRanges: null },
        ],
        bookNames,
      ),
    ).toBe('Genesis 1-3, Exodus')
  })

  it('falls back to the book id while the names are missing', () => {
    expect(readingLabel([{ bookId: 'PSA', chapterRanges: '23' }], new Map())).toBe('PSA 23')
  })
})

describe('languageName', () => {
  it('names the known languages and shows an unknown one as itself', () => {
    expect(languageName('pt-BR', messages.en.languageNames)).toBe('Portuguese (Brazil)')
    expect(languageName('fr', messages.en.languageNames)).toBe('fr')
  })
})
