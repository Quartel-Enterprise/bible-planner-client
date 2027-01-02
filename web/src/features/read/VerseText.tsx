import { Fragment, type ReactNode } from 'react'

import { splitAtWord } from '@/components/listening/format'
import { cn } from '@/lib/utils'
import { highlightBackground } from './format'
import type { ReadVerse } from './model'

/** Part of a verse's text, in offsets of the whole text; the end is exclusive. */
interface Span {
  readonly start: number
  readonly end: number
}

interface ColoredSpan extends Span {
  readonly background: string | null
}

/** Marks the word being read inside a text, or draws the text as it is when no word of it is being read. */
export function SpokenText({ text, word }: { text: string; word: Span | null }) {
  const parts = word ? splitAtWord(text, word.start, word.end) : null
  if (!parts) return text
  return (
    <>
      {parts[0]}
      <mark className="rounded-sm bg-primary/25 text-inherit">{parts[1]}</mark>
      {parts[2]}
    </>
  )
}

function intersection(a: Span, b: Span | null | undefined): Span | null {
  if (!b) return null
  const start = Math.max(a.start, b.start)
  const end = Math.min(a.end, b.end)
  return start < end ? { start, end } : null
}

/** The verse's text cut where its color changes: a highlighted phrase takes the place of the verse's own color. */
function coloredSpans(verse: ReadVerse): ColoredSpan[] {
  const verseBackground = verse.highlight ? highlightBackground(verse.highlight) : null
  const spans: ColoredSpan[] = []
  let end = 0
  for (const range of verse.highlightRanges) {
    if (range.start > end) spans.push({ start: end, end: range.start, background: verseBackground })
    spans.push({
      start: range.start,
      end: range.end,
      // Why: a color this app doesn't know yet leaves the verse's own.
      background: highlightBackground(range.color) ?? verseBackground,
    })
    end = range.end
  }
  if (end < verse.text.length || end === 0) {
    spans.push({ start: end, end: verse.text.length, background: verseBackground })
  }
  return spans
}

/*
 * Why: the round ends a finger drags to change the phrase, shown where there is a touch screen. They hang from the
 * phrase's first and last letters, and take no part in the text's lines.
 */
function PhraseHandle({ end }: { end: 'start' | 'end' }) {
  return (
    <span
      aria-hidden
      data-phrase-handle={end}
      className={cn(
        'absolute z-[1] hidden size-9 cursor-grab touch-none items-center justify-center any-pointer-coarse:flex',
        end === 'start' ? 'bottom-full left-0 -mb-3 -translate-x-1/2' : 'top-full right-0 -mt-3 translate-x-1/2',
      )}
    >
      <span className="size-3.5 rounded-full bg-primary" />
    </span>
  )
}

/**
 * A verse's words with what is painted on them, from the bottom up: the verse's highlight or that of a phrase of it, the
 * selected phrase, and the word being read. Nothing else is text in it, so an offset in it is one in the verse's text.
 */
export function VerseText({
  verse,
  word,
  hasPhraseStart,
  hasPhraseEnd,
}: {
  verse: ReadVerse
  /** The word being read, in offsets of the trimmed text, as the narration reads it. */
  word: Span | null
  /** Whether the selected phrase starts, or ends, in this verse: it may go over several. */
  hasPhraseStart: boolean
  hasPhraseEnd: boolean
}) {
  const { text, selectedPhrase } = verse
  // Why: the reader draws the text untrimmed, so the word moves past its leading spaces, as on the other UIs.
  const lead = text.length - text.trimStart().length
  const spoken = word && { start: word.start + lead, end: word.end + lead }
  const draw = (span: Span): ReactNode => {
    const spokenPart = intersection(span, spoken)
    return (
      <SpokenText
        text={text.slice(span.start, span.end)}
        word={spokenPart && { start: spokenPart.start - span.start, end: spokenPart.end - span.start }}
      />
    )
  }
  return (
    <span
      data-verse-text
      className={cn(
        verse.isSelected && 'underline decoration-foreground/70 decoration-dotted decoration-2 underline-offset-4',
      )}
    >
      {coloredSpans(verse).map((span) => {
        const selected = intersection(span, selectedPhrase)
        const content = selected ? (
          <>
            {draw({ start: span.start, end: selected.start })}
            <span data-selected-phrase className="relative bg-primary/25">
              {draw(selected)}
              {hasPhraseStart && selected.start === selectedPhrase?.start && <PhraseHandle end="start" />}
              {hasPhraseEnd && selected.end === selectedPhrase?.end && (
                // Why: an empty box after the last word, since WebKit keeps the end of a span that grows over more
                // lines where its first line ended.
                <span className="relative">
                  <PhraseHandle end="end" />
                </span>
              )}
            </span>
            {draw({ start: selected.end, end: span.end })}
          </>
        ) : (
          draw(span)
        )
        return span.background ? (
          <span key={span.start} style={{ backgroundColor: span.background }} className="rounded-sm">
            {content}
          </span>
        ) : (
          <Fragment key={span.start}>{content}</Fragment>
        )
      })}
    </span>
  )
}
