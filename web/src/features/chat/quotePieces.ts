import type { ChatQuote } from './model'

/** A stretch of a message's text, and whether it quotes Scripture. */
export interface QuotePiece {
  readonly text: string
  readonly isQuote: boolean
}

/*
 * Why: the quotes are offsets into the text, which the bubble can only style by cutting the text at them. The shared
 * mapper already sends them sorted, apart from each other and inside the text; one that still doesn't fit (it starts
 * before the last piece ended, runs backwards or past the end) is skipped, so the text always comes out whole.
 */
export function splitByQuotes(text: string, quotes: readonly ChatQuote[]): QuotePiece[] {
  const pieces: QuotePiece[] = []
  let position = 0
  for (const quote of quotes) {
    if (quote.start < position || quote.start >= quote.end || quote.end > text.length) continue
    if (quote.start > position) pieces.push({ text: text.slice(position, quote.start), isQuote: false })
    pieces.push({ text: text.slice(quote.start, quote.end), isQuote: true })
    position = quote.end
  }
  if (position < text.length || pieces.length === 0) pieces.push({ text: text.slice(position), isQuote: false })
  return pieces
}
