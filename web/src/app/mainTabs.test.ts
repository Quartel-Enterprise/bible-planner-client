import { describe, expect, it } from 'vitest'

import { isTabKey, tabOfKind, tabOwning } from './mainTabs'

describe('isTabKey', () => {
  it('knows the tabs the web draws', () => {
    expect(['plans', 'books', 'episodes', 'profile', 'more'].map(isTabKey)).toEqual([true, true, true, true, false])
  })
})

describe('tabOfKind', () => {
  it('gives each panel the tab that lists it', () => {
    expect(tabOfKind('book_details')).toBe('books')
    expect(tabOfKind('episode_series')).toBe('episodes')
    expect(tabOfKind('episode_player')).toBe('episodes')
  })

  it('gives no tab to a kind every tab opens', () => {
    expect(tabOfKind('paywall')).toBeUndefined()
    expect(tabOfKind('main')).toBeUndefined()
  })
})

describe('tabOwning', () => {
  it('belongs to no tab with the main screen alone', () => {
    expect(tabOwning(['main'])).toBeUndefined()
  })

  it('gives a day, and what is pushed over it, to the Plans tab', () => {
    expect(tabOwning(['main', 'day'])).toBe('plans')
    expect(tabOwning(['main', 'day', 'read', 'reader_appearance'])).toBe('plans')
  })

  it('gives a book, and the reader opened from it, to the Books tab', () => {
    expect(tabOwning(['main', 'book_details'])).toBe('books')
    expect(tabOwning(['main', 'book_details', 'read'])).toBe('books')
  })

  it('gives a series, and the paywall a locked episode opens over it, to the Episodes tab', () => {
    expect(tabOwning(['main', 'episode_series'])).toBe('episodes')
    expect(tabOwning(['main', 'episode_series', 'paywall', 'login_warning'])).toBe('episodes')
  })

  it('gives the player opened from the Episodes tab to it, and the one opened over a book to the Books tab', () => {
    expect(tabOwning(['main', 'episode_player'])).toBe('episodes')
    expect(tabOwning(['main', 'book_details', 'episode_series', 'episode_player'])).toBe('books')
  })

  it("keeps a series opened from a book's page in the Books tab", () => {
    expect(tabOwning(['main', 'book_details', 'episode_series'])).toBe('books')
  })

  it('gives the annotations, and the reader opened from one, to the Profile tab', () => {
    expect(tabOwning(['main', 'annotations', 'read'])).toBe('profile')
  })

  it('keeps the annotations the reader opens in the tab the reader was opened from', () => {
    expect(tabOwning(['main', 'day', 'read', 'annotations'])).toBe('plans')
    expect(tabOwning(['main', 'book_details', 'read', 'annotations'])).toBe('books')
    expect(tabOwning(['main', 'read', 'annotations'])).toBe('plans')
  })

  it('gives the release notes to the Profile tab', () => {
    expect(tabOwning(['main', 'release_notes'])).toBe('profile')
  })

  it('gives the reader the hero opens right over the main screen to the Plans tab', () => {
    expect(tabOwning(['main', 'read'])).toBe('plans')
    expect(tabOwning(['main', 'read', 'chapter_study'])).toBe('plans')
  })

  it('belongs to no tab under screens every tab opens', () => {
    expect(tabOwning(['main', 'paywall'])).toBeUndefined()
  })
})
