import { Check, ChevronRight, CircleCheck, NotebookPen, Sparkles } from 'lucide-react'
import { memo, type CSSProperties, type PointerEvent } from 'react'

import { Button } from '@/components/ui/button'
import { HandwritingIcon } from '@/components/note-drawing/HandwritingIcon'
import { StudyBadge } from '@/components/study/StudyBadge'
import { useLocale, useMessages } from '@/i18n/I18nProvider'
import { chapterKey, chapterTitle } from '@/lib/chapter'
import { bookName } from '@/lib/format'
import { cn } from '@/lib/utils'
import { displayFont, readerFontFamily, readerLineHeight } from '@/lib/readerFonts'
import { highlightBackground, verseElementId } from './format'
import { SpokenText, VerseText } from './VerseText'
import type { BookNames, ReadChapter, ReadEvents, ReadVerse, ReaderSettings } from './model'
import type { ListeningMark } from './listeningMarks'
import { versePointAt, verseTextSelector } from './versePosition'
import type { ChapterMargin } from './NoteMargin'

/**
 * The chapter's read button, the reader's only filled one: "Mark as Read" until it is read, then a pressed "Read" that
 * marks it unread.
 */
export function ReadStatusButton({
  isRead,
  className,
  onClick,
}: {
  isRead: boolean
  className?: string
  onClick: () => void
}) {
  const { read: strings } = useMessages()
  return (
    <Button
      variant={isRead ? 'secondary' : 'default'}
      aria-pressed={isRead}
      title={isRead ? strings.markAsUnreadHint : undefined}
      className={className}
      onClick={onClick}
    >
      {isRead ? <CircleCheck aria-hidden /> : <Check aria-hidden />}
      <span className="truncate">{isRead ? strings.statusRead : strings.markAsRead}</span>
    </Button>
  )
}

const spokenClass = 'rounded-sm bg-primary/25'

function ChapterHeader({
  chapter,
  bookNames,
  spokenTarget,
}: {
  chapter: ReadChapter
  bookNames: BookNames
  /** "chapter_book" or "chapter_number" while the narration reads that part of the title. */
  spokenTarget: string | null
}) {
  const { read: strings } = useMessages()
  const locale = useLocale()
  return (
    <h2
      data-chapter-header
      className="flex flex-col items-center gap-1 py-8 text-center"
      style={{ fontFamily: readerFontFamily(displayFont) }}
    >
      <span className="sr-only">{chapterTitle(chapter, bookNames, strings)}</span>
      <span
        aria-hidden
        className={cn(
          'text-sm tracking-[0.2em] text-muted-foreground uppercase',
          spokenTarget === 'chapter_book' && spokenClass,
        )}
      >
        {bookName(chapter.bookId, bookNames).toLocaleUpperCase(locale)}
      </span>
      <span aria-hidden className={cn('text-6xl leading-none', spokenTarget === 'chapter_number' && spokenClass)}>
        {chapter.chapterNumber.toLocaleString(locale)}
      </span>
    </h2>
  )
}

interface VerseProps {
  /** The chapter by its parts rather than its object, which changes with any of its verses (a read toggle too). */
  bookId: string
  chapterNumber: number
  verse: ReadVerse
  settings: ReaderSettings
  isFlashing: boolean
  /** Set while the narration reads this verse: the word being read in it, or null between words. */
  listening: ListeningMark | null
  /** Whether the selected phrase starts, or ends, in this verse. */
  hasPhraseStart: boolean
  hasPhraseEnd: boolean
  events: ReadEvents
}

// Why: a finger never marks the verse, so its lift must not unmark the one a mouse or a pen is still over.
function markHovered(event: PointerEvent<HTMLElement>) {
  if (event.pointerType !== 'touch') event.currentTarget.dataset.hovered = ''
}

function unmarkHovered(event: PointerEvent<HTMLElement>) {
  if (event.pointerType !== 'touch') delete event.currentTarget.dataset.hovered
}

/*
 * Why: a click (or Enter or Space) on a verse adds it to the selection the verse selection panel acts on, or takes it
 * out, as a tap does on the other UIs; selected verses get the dotted underline the apps draw. A click on its words says
 * which one, since with a phrase open it moves the phrase's end there; a double-click selects that word, as it does in
 * any text. usePhraseGestures does the rest of a phrase. It is a button role on the inline text rather than a button
 * element, which would break the verse out of the text's lines and couldn't hold the note icon's button. Memoized:
 * ReadPresenter keeps an unchanged verse's object, so a state change elsewhere (another verse's highlight, the loading
 * flags) doesn't render every verse of the chapter again.
 */
const VerseRow = memo(function VerseRow({
  bookId,
  chapterNumber,
  verse,
  settings,
  isFlashing,
  listening,
  hasPhraseStart,
  hasPhraseEnd,
  events,
}: VerseProps) {
  const { read: strings, listening: listeningStrings } = useMessages()
  const isHighlighted = verse.highlight != null && highlightBackground(verse.highlight) !== null
  const select = () => {
    events.handleVerseClick(bookId, chapterNumber, verse.number)
  }
  return (
    <div
      id={verseElementId({ bookId, chapterNumber }, verse.number)}
      data-verse={verse.number}
      data-book={bookId}
      data-chapter={chapterNumber}
      // Why: a verse a link scrolls to stops under what sticks to the top: the breadcrumb and, wider, the actions too.
      className="scroll-mt-[calc(var(--header-height,3.5rem)+1.5rem)] md:scroll-mt-[calc(var(--header-height,3.5rem)+5rem)]"
    >
      {verse.heading && (
        <h3 className="pt-5 pb-0.5 text-[0.94em] font-semibold text-muted-foreground italic">
          <SpokenText text={verse.heading} word={listening?.word?.target === 'heading' ? listening.word : null} />
        </h3>
      )}
      <p
        data-verse-line
        className={cn(
          'any-pointer-coarse:select-none any-pointer-coarse:[-webkit-touch-callout:none]',
          '-mx-2 rounded-lg px-2 py-1.5 transition-colors duration-700',
          // Why: a shadow, so it comes and goes at once, unlike the fading tints, and lies over them.
          'data-hovered:shadow-[inset_0_0_0_100vmax_color-mix(in_oklab,var(--foreground)_5%,transparent)]',
          listening && 'bg-primary/[0.08] duration-300',
          isFlashing && 'bg-primary/20 duration-300',
        )}
        // Why: not :hover, which a finger's tap also sets where the primary pointer is a mouse, and leaves set.
        onPointerEnter={markHovered}
        onPointerLeave={unmarkHovered}
      >
        <span
          role="button"
          tabIndex={0}
          aria-pressed={verse.isSelected}
          className="cursor-text rounded-sm outline-none focus-visible:ring-[3px] focus-visible:ring-ring/50"
          onClick={(event) => {
            // Why: usePhraseGestures takes the double-click, whose first click came through here.
            if (event.detail > 1) return
            const isOnText = event.target instanceof Element && event.target.closest(verseTextSelector) !== null
            // Why: a click with no detail comes from a screen reader or a script, which name the verse and no word.
            const point = isOnText && event.detail === 1 ? versePointAt(event.clientX, event.clientY) : null
            if (point) events.handleVerseTextClick(bookId, chapterNumber, point.verseNumber, point.offset)
            else select()
          }}
          onKeyDown={(event) => {
            if (event.key !== 'Enter' && event.key !== ' ') return
            event.preventDefault()
            select()
          }}
        >
          <sup className="cursor-pointer font-sans text-[0.62em] font-semibold text-muted-foreground tabular-nums">{verse.number}</sup>{' '}
          <VerseText
            verse={verse}
            word={listening?.word?.target === 'verse' ? listening.word : null}
            hasPhraseStart={hasPhraseStart}
            hasPhraseEnd={hasPhraseEnd}
          />
          {listening && <span className="sr-only"> ({listeningStrings.beingRead})</span>}
          {isHighlighted && <span className="sr-only"> ({strings.highlighted})</span>}
          {verse.highlightRanges.length > 0 && <span className="sr-only"> ({strings.phraseHighlighted})</span>}
        </span>
        {settings.isNoteIconEnabled && verse.hasNoteIcon && (
          <Button
            variant="ghost"
            size="icon"
            aria-label={verse.isNoteHandwritten ? strings.openHandwrittenNote : strings.openNote}
            // Why: the margin shows the note instead, once its notes arrive; the mark keeps its place, since the margin
            // gives way while the verse selection panel is beside the text, and the lines must not move under what is
            // being selected.
            className="ml-1 size-7 align-middle text-primary group-has-data-note-margin/chapter:invisible hover:text-primary"
            onClick={() => {
              events.handleNoteClick(bookId, chapterNumber, verse.number)
            }}
          >
            {verse.isNoteHandwritten ? <HandwritingIcon /> : <NotebookPen aria-hidden />}
          </Button>
        )}
      </p>
    </div>
  )
})

/*
 * Why: the study is what the end of a chapter leads to, so its card stands out from the text on a tinted surface, with
 * room before it and what the study costs beside its title (the free analyses left, Pro, or that it is generated
 * already); it stays a card to click, with no filled button of its own next to the read button's.
 */
function StudyCard({ label, badge, onClick }: { label: string | null; badge: string | null; onClick: () => void }) {
  const { read: strings } = useMessages()
  return (
    <button
      type="button"
      onClick={onClick}
      className="mt-10 flex w-full items-center gap-3.5 rounded-xl border bg-primary/[0.06] p-4 text-left font-sans transition-colors outline-none hover:bg-primary/10 focus-visible:ring-[3px] focus-visible:ring-ring/50 dark:bg-primary/[0.08] dark:hover:bg-primary/[0.12]"
    >
      <span
        aria-hidden
        className="flex size-11 shrink-0 items-center justify-center rounded-full bg-background text-primary"
      >
        <Sparkles className="size-5" />
      </span>
      <span className="flex min-w-0 flex-1 flex-col gap-0.5">
        {/*
         * Why: one line, the title giving way, so the card keeps its height with and without the badge. In vertical
         * reading the badge moves to the card of the chapter at the top as the page scrolls, and a card above the
         * window that grew or shrank would move the text being read.
         */}
        <span className="flex items-center gap-2 text-base leading-[22px] font-semibold">
          <span className="min-w-0 truncate">{strings.studyCardTitle}</span>
          {badge !== null && <StudyBadge className="bg-background text-foreground">{badge}</StudyBadge>}
        </span>
        <span className="text-[13px] leading-[18px] text-foreground/85">
          {label ? strings.studyCardSubtitleWithChapter(label) : strings.studyCardSubtitle}
        </span>
      </span>
      <ChevronRight aria-hidden className="size-4 shrink-0 text-muted-foreground" />
    </button>
  )
}

interface Props {
  chapter: ReadChapter
  settings: ReaderSettings
  bookNames: BookNames
  /** The verses a note or study link focused, which flash for a moment. */
  flashingVerses: ReadonlySet<string>
  /** What the chapter's study costs ("3 free"), null when the reader has nothing to say about this chapter's. */
  studyBadge: string | null
  /** Draws the chapter's notes beside its verses, null while there is no room for them. */
  Margin: ChapterMargin | null
  /** The verse and word being read, while this chapter plays. */
  listeningMark: ListeningMark | null
  events: ReadEvents
}

/**
 * One chapter of the text: its header, its verses and how it ends, with the AI study and, in vertical reading, where
 * the reader's actions leave the read button out, its own. Memoized: ReadPresenter keeps an unchanged chapter's object and the
 * settings', so in vertical reading a state change that leaves a chapter alone doesn't render it again.
 */
export const ChapterSection = memo(function ChapterSection({
  chapter,
  settings,
  bookNames,
  flashingVerses,
  studyBadge,
  Margin,
  listeningMark,
  events,
}: Props) {
  const { read: strings } = useMessages()
  const textStyle: CSSProperties = {
    fontFamily: readerFontFamily(settings.font),
    fontSize: `${String(settings.fontSize)}px`,
    lineHeight: readerLineHeight,
  }
  // Why: the phrase's first and last verses get its handles, even past a verse in between that it takes nothing of.
  const phraseIndexes = chapter.verses.flatMap((verse, index) => (verse.selectedPhrase != null ? [index] : []))
  const phraseStartIndex = phraseIndexes.at(0)
  const phraseEndIndex = phraseIndexes.at(-1)
  return (
    <section
      data-chapter-key={chapterKey(chapter)}
      aria-label={chapterTitle(chapter, bookNames, strings)}
      className="group/chapter relative"
    >
      <ChapterHeader
        chapter={chapter}
        bookNames={bookNames}
        spokenTarget={listeningMark?.word?.target.startsWith('chapter_') ? listeningMark.word.target : null}
      />
      <div style={textStyle}>
        {chapter.verses.map((verse, index) => (
          <VerseRow
            key={verse.number}
            bookId={chapter.bookId}
            chapterNumber={chapter.chapterNumber}
            verse={verse}
            settings={settings}
            isFlashing={flashingVerses.has(verseElementId(chapter, verse.number))}
            // Why: only the verse being read gets the mark, so a new word draws that verse alone again.
            listening={listeningMark?.verseNumber === verse.number ? listeningMark : null}
            hasPhraseStart={index === phraseStartIndex}
            hasPhraseEnd={index === phraseEndIndex}
            events={events}
          />
        ))}
      </div>
      {Margin && <Margin chapter={chapter} />}
      <StudyCard
        label={settings.isVerticalReadingEnabled ? chapterTitle(chapter, bookNames, strings) : null}
        badge={studyBadge}
        onClick={() => {
          events.handleChapterStudyClick(chapter.bookId, chapter.chapterNumber, true)
        }}
      />
      {settings.isVerticalReadingEnabled && (
        <div className="flex justify-center py-6">
          <ReadStatusButton
            isRead={chapter.isRead}
            onClick={() => {
              events.handleChapterReadToggle(chapter.bookId, chapter.chapterNumber)
            }}
          />
        </div>
      )}
    </section>
  )
})
