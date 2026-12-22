import { Check, ChevronRight, CircleCheck, NotebookPen, Sparkles } from 'lucide-react'
import { memo, useRef, type CSSProperties } from 'react'

import { Button } from '@/components/ui/button'
import { HandwritingIcon } from '@/features/note-drawing/HandwritingIcon'
import { StudyBadge } from '@/features/study/StudyBadge'
import { useLocale, useMessages } from '@/i18n/I18nProvider'
import { bookName } from '@/lib/format'
import { cn } from '@/lib/utils'
import { chapterKey, chapterTitle, highlightBackground, verseElementId } from './format'
import { displayFont, readerFontFamily, readerLineHeight } from './readerFonts'
import { splitAtWord } from '@/features/listening/format'
import type { BookNames, ReadChapter, ReadEvents, ReadVerse, ReaderSettings } from './model'
import type { ListeningMark } from './listeningMarks'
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

/*
 * Why: marks the word being read inside a text, or draws the text as it is when no word of it is being read. A verse's
 * offsets count its trimmed text, as the narration reads it, while the reader draws it untrimmed, so they move past its
 * leading spaces (as the other UIs do); a heading's count the heading as drawn.
 */
function SpokenText({
  text,
  word,
  isTextUntrimmed = false,
}: {
  text: string
  word: { start: number; end: number } | null
  isTextUntrimmed?: boolean
}) {
  const lead = isTextUntrimmed ? text.length - text.trimStart().length : 0
  const parts = word ? splitAtWord(text, word.start + lead, word.end + lead) : null
  if (!parts) return text
  return (
    <>
      {parts[0]}
      <mark className="rounded-sm bg-primary/25 text-inherit">{parts[1]}</mark>
      {parts[2]}
    </>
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
  /** Whether the verse's note is in the margin beside it. */
  hasMargin: boolean
  /** Set while the narration reads this verse: the word being read in it, or null between words. */
  listening: ListeningMark | null
  events: ReadEvents
}

/** Whether the page has text selected, which a click that ends a drag over the text leaves behind. */
function hasTextSelection(): boolean {
  const selection = window.getSelection()
  return selection !== null && !selection.isCollapsed && selection.toString() !== ''
}

/*
 * Why: a click (or Enter or Space) on a verse adds it to the selection the verse selection panel acts on, or takes it
 * out, as a tap does on the other UIs; selected verses get the dotted underline the apps draw. It is a button role on
 * the inline text rather than a button element, which would break the verse out of the text's lines and couldn't hold
 * the note icon's button. A click that ends selecting text to copy it doesn't select the verse, and neither does a
 * double-click that selects a word: its first click can't tell it apart from a plain click, so the second takes back
 * what the first did. Memoized: ReadPresenter keeps an unchanged verse's object, so a state change elsewhere (another
 * verse's highlight, the loading flags) doesn't render every verse of the chapter again.
 */
const VerseRow = memo(function VerseRow({
  bookId,
  chapterNumber,
  verse,
  settings,
  isFlashing,
  hasMargin,
  listening,
  events,
}: VerseProps) {
  const { read: strings, listening: listeningStrings } = useMessages()
  const background = verse.highlight ? highlightBackground(verse.highlight) : null
  const select = () => {
    events.handleVerseClick(bookId, chapterNumber, verse.number)
  }
  // Why: whether the last single click toggled the verse, which the double-click's second click then undoes.
  const hasClickToggled = useRef(false)
  return (
    <div
      id={verseElementId({ bookId, chapterNumber }, verse.number)}
      // Why: a verse a link scrolls to stops under what sticks to the top: the breadcrumb and, wider, the actions too.
      className="scroll-mt-[calc(var(--header-height,3.5rem)+1.5rem)] md:scroll-mt-[calc(var(--header-height,3.5rem)+5rem)]"
    >
      {verse.heading && (
        <h3 className="pt-5 pb-0.5 text-[0.94em] font-semibold text-muted-foreground italic">
          <SpokenText text={verse.heading} word={listening?.word?.target === 'heading' ? listening.word : null} />
        </h3>
      )}
      <p
        className={cn(
          'rounded-lg py-1.5 transition-colors duration-700',
          listening && '-mx-2 bg-primary/[0.08] px-2 duration-300',
          isFlashing && 'bg-primary/20 duration-300',
        )}
      >
        <span
          role="button"
          tabIndex={0}
          aria-pressed={verse.isSelected}
          className="cursor-pointer rounded-sm outline-none focus-visible:ring-[3px] focus-visible:ring-ring/50"
          onClick={(event) => {
            if (event.detail > 1) {
              if (event.detail === 2 && hasClickToggled.current) select()
              hasClickToggled.current = false
              return
            }
            hasClickToggled.current = !hasTextSelection()
            if (hasClickToggled.current) select()
          }}
          onKeyDown={(event) => {
            if (event.key !== 'Enter' && event.key !== ' ') return
            event.preventDefault()
            select()
          }}
        >
          <sup className="font-sans text-[0.62em] font-semibold text-muted-foreground tabular-nums">{verse.number}</sup>{' '}
          <span
            style={background ? { backgroundColor: background } : undefined}
            className={cn(
              'rounded-sm',
              verse.isSelected && 'underline decoration-foreground/70 decoration-dotted decoration-2 underline-offset-4',
            )}
          >
            <SpokenText
              text={verse.text}
              word={listening?.word?.target === 'verse' ? listening.word : null}
              isTextUntrimmed
            />
          </span>
          {listening && <span className="sr-only"> ({listeningStrings.beingRead})</span>}
          {background && <span className="sr-only"> ({strings.highlighted})</span>}
        </span>
        {settings.isNoteIconEnabled && verse.hasNoteIcon && (
          <Button
            variant="ghost"
            size="icon"
            aria-label={verse.isNoteHandwritten ? strings.openHandwrittenNote : strings.openNote}
            // Why: the margin shows the note instead; the mark keeps its place, since the margin gives way while the
            // verse selection panel is beside the text, and the lines must not move under what is being selected.
            className={cn('ml-1 size-7 align-middle text-primary hover:text-primary', hasMargin && 'invisible')}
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
  return (
    <section
      data-chapter-key={chapterKey(chapter)}
      aria-label={chapterTitle(chapter, bookNames, strings)}
      className="relative"
    >
      <ChapterHeader
        chapter={chapter}
        bookNames={bookNames}
        spokenTarget={listeningMark?.word?.target.startsWith('chapter_') ? listeningMark.word.target : null}
      />
      <div style={textStyle}>
        {chapter.verses.map((verse) => (
          <VerseRow
            key={verse.number}
            bookId={chapter.bookId}
            chapterNumber={chapter.chapterNumber}
            verse={verse}
            settings={settings}
            hasMargin={Margin !== null}
            isFlashing={flashingVerses.has(verseElementId(chapter, verse.number))}
            // Why: only the verse being read gets the mark, so a new word draws that verse alone again.
            listening={listeningMark?.verseNumber === verse.number ? listeningMark : null}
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
