import { describe, expect, it } from 'vitest'

import { splitByQuotes } from './quotePieces'

const text = 'God warned Cain: “sin is crouching at your door” (Genesis 4:7).'
const start = text.indexOf('sin')
const end = text.indexOf('”')

describe('splitByQuotes', () => {
  it('leaves a text without quotes in one piece', () => {
    expect(splitByQuotes(text, [])).toEqual([{ text, isQuote: false }])
    expect(splitByQuotes('', [])).toEqual([{ text: '', isQuote: false }])
  })

  it('cuts the text at a quote, keeping every character', () => {
    const pieces = splitByQuotes(text, [{ start, end }])

    expect(pieces).toEqual([
      { text: 'God warned Cain: “', isQuote: false },
      { text: 'sin is crouching at your door', isQuote: true },
      { text: '” (Genesis 4:7).', isQuote: false },
    ])
    expect(pieces.map((piece) => piece.text).join('')).toBe(text)
  })

  it('handles quotes at both ends and next to each other', () => {
    expect(
      splitByQuotes('abcdef', [
        { start: 0, end: 2 },
        { start: 2, end: 4 },
        { start: 4, end: 6 },
      ]),
    ).toEqual([
      { text: 'ab', isQuote: true },
      { text: 'cd', isQuote: true },
      { text: 'ef', isQuote: true },
    ])
  })

  it('skips a quote that does not fit and keeps the text whole', () => {
    const pieces = splitByQuotes('abcdef', [
      { start: 1, end: 3 },
      { start: 2, end: 4 },
      { start: 5, end: 5 },
      { start: 4, end: 9 },
      { start: -1, end: 2 },
    ])

    expect(pieces).toEqual([
      { text: 'a', isQuote: false },
      { text: 'bc', isQuote: true },
      { text: 'def', isQuote: false },
    ])
  })
})
