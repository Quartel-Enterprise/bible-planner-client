import { ArrowLeft, Check, Heart, X } from 'lucide-react'
import { useId, useRef, type ReactNode } from 'react'

import { LoadingState } from '@/components/LoadingState'
import { CoverPassages } from '@/components/cover/CoverPassages'
import type { DrawableCover } from '@/components/cover/model'
import { useFinaleNotDrawn } from '@/components/cover/useFinaleNotDrawn'
import { SkeletonBlock } from '@/components/SkeletonBlock'
import {
  AlertDialog,
  AlertDialogAction,
  AlertDialogCancel,
  AlertDialogContent,
  AlertDialogDescription,
  AlertDialogFooter,
  AlertDialogHeader,
  AlertDialogTitle,
} from '@/components/ui/alert-dialog'
import { Badge } from '@/components/ui/badge'
import { Button } from '@/components/ui/button'
import { Card } from '@/components/ui/card'
import { Progress } from '@/components/ui/progress'
import { useLocale, useMessages } from '@/i18n/I18nProvider'
import { useOnce } from '@/lib/useOnce'
import { useLineClampOverflow } from '@/lib/useLineClampOverflow'
import { cn } from '@/lib/utils'
import { useDismissWhenCovered } from '@/navigation/screenVisibility'
import { BookCoverLayer } from './BookCoverLayer'
import { useCoverFold } from './useCoverFold'
import { useFinaleAtTop } from './useFinaleAtTop'
import { useShownCover } from './useShownCover'
import { BOOK_TITLE_ID, type BookChapter, type BookDetailsEvents, type BookDetailsState } from './model'

interface Props {
  /** null while the book loads. */
  state: BookDetailsState | null
  /** The book's name, empty until the names load. */
  bookName: string
  /** The book's group title, empty until the titles load. */
  groupTitle: string
  /** The book's synopsis, null until it loads. */
  synopsis: string | null
  /** The files of the book's wide cover: undefined until the device was looked at, null while there are none. */
  coverFiles: DrawableCover | null | undefined
  events: BookDetailsEvents
  /** Whether the main screen draws it inside its own padded frame. */
  isPanel?: boolean
  /** The card of the book's series of episodes, with a presenter of its own; it draws nothing while there is none. */
  episodes?: ReactNode
}

function useReadPercentage(state: BookDetailsState): string {
  const locale = useLocale()
  return new Intl.NumberFormat(locale, { style: 'percent', maximumFractionDigits: 0 }).format(state.readPercentage / 100)
}

function ProgressSection({ state }: { state: BookDetailsState }) {
  const { bookDetails: strings } = useMessages()
  const headingId = useId()
  const percentage = useReadPercentage(state)
  return (
    <section aria-labelledby={headingId} className="flex flex-col gap-2">
      <h2 id={headingId} className="text-base leading-6 font-semibold">
        {strings.readingProgress}
      </h2>
      <Card className="gap-3 p-4">
        <div className="flex items-baseline justify-between gap-3 tabular-nums">
          <p className="text-lg leading-7 font-semibold">
            {strings.readCount(state.readChaptersCount, state.totalChaptersCount)}
          </p>
          <p className="text-2xl leading-8 font-bold text-primary">{percentage}</p>
        </div>
        <Progress aria-label={strings.readingProgress} value={state.progress * 100} />
      </Card>
    </section>
  )
}

/** What stands by the book's cover: its passages, its name and its progress, under the cover or, by a card, beside it. */
function CoverIntroduction({
  state,
  bookName,
  events,
}: {
  state: BookDetailsState
  bookName: string
  events: BookDetailsEvents
}) {
  const { bookDetails: strings } = useMessages()
  const percentage = useReadPercentage(state)
  return (
    <div className="grid gap-1 @min-[600px]:grid-cols-[var(--card-width)_minmax(0,1fr)] @min-[600px]:gap-x-7 @min-[600px]:gap-y-3">
      {bookName !== '' && state.coverPassages.length > 0 && (
        <CoverPassages
          bookName={bookName}
          references={state.coverPassages}
          onPassageClick={(reference) => {
            events.handleCoverPassageClick(reference)
          }}
          className="text-sm leading-5 text-muted-foreground @min-[600px]:col-span-2 @min-[600px]:row-start-2"
        />
      )}
      <div className="flex min-w-0 flex-col gap-1 @min-[600px]:col-start-2 @min-[600px]:row-start-1 @min-[600px]:min-h-(--cover-height) @min-[600px]:justify-center">
        <h1
          id={BOOK_TITLE_ID}
          data-cover-part="name"
          className="text-3xl leading-10 font-semibold tracking-tight hyphens-auto wrap-anywhere"
        >
          {bookName}
        </h1>
        <section aria-label={strings.readingProgress} className="flex flex-col gap-2.5">
          <div className="flex flex-wrap items-baseline justify-between gap-x-3 tabular-nums">
            <p className="text-muted-foreground">
              {strings.coverReadCount(state.readChaptersCount, state.totalChaptersCount)}
            </p>
            <p className="text-2xl leading-8 font-bold text-primary">{percentage}</p>
          </div>
          <Progress aria-label={strings.readingProgress} className="h-2.5" value={state.progress * 100} />
        </section>
      </div>
    </div>
  )
}

function SynopsisSection({
  state,
  groupTitle,
  synopsis,
  events,
}: {
  state: BookDetailsState
  groupTitle: string
  synopsis: string | null
  events: BookDetailsEvents
}) {
  const { bookDetails: strings } = useMessages()
  const headingId = useId()
  const textId = useId()
  const textRef = useRef<HTMLParagraphElement>(null)
  const hasOverflow = useLineClampOverflow(textRef, !state.isSynopsisExpanded, synopsis)
  return (
    <section aria-labelledby={headingId} className="flex flex-col gap-2">
      <div className="flex min-h-8 items-center justify-between gap-3">
        <h2 id={headingId} className="text-base leading-6 font-semibold">
          {strings.synopsis}
        </h2>
        {groupTitle && <Badge variant="secondary">{groupTitle}</Badge>}
      </div>
      <Card className="items-start gap-1 p-4">
        <p
          ref={textRef}
          id={textId}
          className={cn('text-sm leading-[22px] text-muted-foreground', !state.isSynopsisExpanded && 'line-clamp-4')}
        >
          {synopsis}
        </p>
        {(hasOverflow || state.isSynopsisExpanded) && (
          <Button
            variant="link"
            className="h-8 p-0"
            aria-expanded={state.isSynopsisExpanded}
            aria-controls={textId}
            onClick={() => {
              events.handleToggleSynopsis()
            }}
          >
            {state.isSynopsisExpanded ? strings.showLess : strings.showMore}
          </Button>
        )}
      </Card>
    </section>
  )
}

function ChapterCell({ chapter, events }: { chapter: BookChapter; events: BookDetailsEvents }) {
  const { bookDetails: strings } = useMessages()
  const status = chapter.isRead ? strings.chapterRead : strings.chapterUnread
  return (
    <button
      type="button"
      aria-label={`${String(chapter.number)}, ${status}`}
      className={cn(
        'relative flex aspect-square items-center justify-center rounded-xl text-sm font-medium tabular-nums transition-colors outline-none focus-visible:ring-[3px] focus-visible:ring-ring/50',
        chapter.isRead ? 'bg-primary/15 text-primary hover:bg-primary/25' : 'bg-secondary hover:bg-secondary/70',
      )}
      onClick={() => {
        events.handleChapterClick(chapter.number)
      }}
    >
      {chapter.number}
      {chapter.isRead && <Check aria-hidden className="absolute top-1 right-1 size-3" strokeWidth={3} />}
    </button>
  )
}

/*
 * Why: marking every chapter as read is one click, but the way back loses what was read, chapter by chapter, so only
 * unmarking asks first. The ViewModel owns the question (isConfirmingUnmarkAll): it opens it on a finished book,
 * closes it if the book stops being complete meanwhile (a chapter unmarked on another device) and tracks it, so the
 * screen only draws it and reports the answer.
 */
function ChaptersSection({
  state,
  bookName,
  events,
}: {
  state: BookDetailsState
  bookName: string
  events: BookDetailsEvents
}) {
  const { bookDetails: strings } = useMessages()
  const headingId = useId()
  const isAskingShown = useDismissWhenCovered(state.isConfirmingUnmarkAll, () => {
    events.handleUnmarkAllDismiss()
  })
  return (
    <section aria-labelledby={headingId} className="flex flex-col gap-2">
      <div className="flex min-h-8 items-center justify-between gap-3">
        <h2 id={headingId} className="text-base leading-6 font-semibold">
          {strings.chapters}
        </h2>
        <Button
          variant="link"
          className="h-8 px-0"
          onClick={() => {
            events.handleToggleAllChapters()
          }}
        >
          {state.areAllChaptersRead ? strings.markAllAsUnread : strings.markAllAsRead}
        </Button>
      </div>
      <Card className="grid grid-cols-[repeat(auto-fill,minmax(3rem,1fr))] gap-2 p-4">
        {state.chapters.map((chapter) => (
          <ChapterCell key={chapter.number} chapter={chapter} events={events} />
        ))}
      </Card>
      <AlertDialog
        open={isAskingShown}
        onOpenChange={(isOpen) => {
          // Why: confirming closes the dialog too, and the ViewModel ignores a dismissal of a question already answered.
          if (!isOpen) events.handleUnmarkAllDismiss()
        }}
      >
        <AlertDialogContent>
          <AlertDialogHeader>
            <AlertDialogTitle>{strings.unmarkAllTitle}</AlertDialogTitle>
            <AlertDialogDescription>
              {strings.unmarkAllMessage(state.totalChaptersCount, bookName || state.bookId)}
            </AlertDialogDescription>
          </AlertDialogHeader>
          <AlertDialogFooter>
            <AlertDialogCancel>{strings.unmarkAllCancel}</AlertDialogCancel>
            <AlertDialogAction
              className="bg-destructive text-white hover:bg-destructive/90"
              onClick={() => {
                // Why: a second click during the exit animation would report a second unmark.
                if (isAskingShown) events.handleUnmarkAllConfirm()
              }}
            >
              {strings.unmarkAllConfirm}
            </AlertDialogAction>
          </AlertDialogFooter>
        </AlertDialogContent>
      </AlertDialog>
    </section>
  )
}

/** The book while it loads: its progress, synopsis and chapters as shapes. */
function BookDetailsSkeleton() {
  return (
    <>
      <LoadingState isVisuallyHidden />
      <SkeletonBlock className="h-[108px]" />
      <SkeletonBlock className="h-[180px]" />
      <SkeletonBlock className="h-[240px]" />
    </>
  )
}

/** The bar over the page, or over its cover, where its buttons float on the drawing until the cover folds beside them. */
function PageBar({
  state,
  bookName,
  hasCover,
  isFolded,
  events,
}: {
  state: BookDetailsState | null
  bookName: string
  hasCover: boolean
  isFolded: boolean
  events: BookDetailsEvents
}) {
  const { bookDetails: strings } = useMessages()
  // Why: back pops the route once it lands, so a second click meanwhile would pop the screen below too.
  const once = useOnce()
  const close = () => {
    once(() => {
      events.handleBack()
    })
  }
  const floating =
    hasCover &&
    cn(
      'pointer-events-auto size-10 rounded-full',
      // Why: the art under a button may be of any color, so its icon stands on the page's own.
      !isFolded && '@max-[600px]:bg-background/85 @max-[600px]:shadow-sm @max-[600px]:hover:bg-background',
      // Why: the cover still passes behind the button as it folds, so the surface goes after it.
      isFolded && '@max-[600px]:not-hover:motion-safe:delay-200 motion-reduce:transition-none',
    )
  return (
    <header
      data-cover-part={hasCover ? 'bar' : undefined}
      className={
        hasCover
          ? 'pointer-events-none sticky top-0 z-20 -mb-14 flex h-14 items-center gap-2 px-2 @min-[600px]:px-4'
          : // Why: the bar spans the frame, so it undoes the padding the main screen gives its tab (4, or 6 on a tablet).
            'sticky top-0 z-10 -mx-4 -mt-4 mb-4 flex h-14 items-center gap-2 border-b bg-background/90 px-2 backdrop-blur md:-mx-6 md:-mt-6 md:mb-6 md:px-4 lg:static lg:m-0 lg:mb-5 lg:h-auto lg:border-b-0 lg:bg-transparent lg:px-0 lg:backdrop-blur-none'
      }
    >
      <Button
        key="back"
        variant="ghost"
        size="icon"
        className={cn('lg:hidden', floating)}
        aria-label={strings.back}
        onClick={close}
      >
        <ArrowLeft aria-hidden />
      </Button>
      {hasCover ? (
        <>
          <span aria-hidden data-cover-part="thumbnail" className="h-[36px] w-[64px] shrink-0" />
          {/* Why: the page's name again, for the eyes alone, once the big one is gone. */}
          <div aria-hidden data-cover-part="barTitle" className="min-w-0 flex-1 opacity-0">
            <p className="truncate leading-5 font-semibold">{bookName}</p>
            {state && (
              <p className="truncate text-xs leading-4 text-muted-foreground">
                {strings.coverReadCount(state.readChaptersCount, state.totalChaptersCount)}
              </p>
            )}
          </div>
        </>
      ) : (
        <h1
          id={BOOK_TITLE_ID}
          className="min-w-0 flex-1 truncate text-lg font-semibold lg:text-2xl lg:leading-8 lg:tracking-tight"
        >
          {bookName}
        </h1>
      )}
      {state && (
        <Button
          key="favorite"
          variant="ghost"
          size="icon"
          className={cn(floating)}
          aria-label={strings.favorite}
          aria-pressed={state.isFavorite}
          onClick={() => {
            events.handleToggleFavorite()
          }}
        >
          <Heart aria-hidden className={cn(state.isFavorite ? 'fill-current text-primary' : 'text-muted-foreground')} />
        </Button>
      )}
      <Button
        key="close"
        variant="ghost"
        size="icon"
        className={cn('max-lg:hidden', floating)}
        aria-label={strings.close}
        onClick={close}
      >
        <X aria-hidden />
      </Button>
    </header>
  )
}

/**
 * A book: its reading progress, its synopsis and group, its series of episodes, and its chapters, each opening the
 * reader. The main screen draws it inside its frame: in the tab's place on a phone or a tablet, under a bar with the
 * way back, and beside the books on the desktop, where it is a panel with a close button instead.
 *
 * With a cover, the page starts with it, from edge to edge or as a card in a page from 600 wide, and the progress moves
 * under the name. Without one, the covers off or their files not there, nothing of it shows.
 */
export function BookDetailsContent({
  state,
  bookName,
  groupTitle,
  synopsis,
  coverFiles,
  events,
  isPanel = false,
  episodes,
}: Props) {
  const pageRef = useRef<HTMLDivElement>(null)
  // Why: the state alone says whether there are covers, so a page without them never waits for their files.
  const { cover, isDrawable, hasFailed, onCoverFail } = useShownCover(state === null ? undefined : state.cover ? coverFiles : null, pageRef)
  const bookCover = state?.cover
  const hasCover = cover != null && bookCover != null
  const isFolded = useCoverFold(pageRef, hasCover)
  const isFinalePlaying = state?.isFinalePlaying === true
  useFinaleAtTop(pageRef, isFinalePlaying && isDrawable)
  useFinaleNotDrawn(isFinalePlaying && hasFailed, events)
  // Why: the page would open one way and turn into the other a moment later.
  const isLoading = state === null || cover === undefined
  /*
   * Why: in the main screen's frame the cover reaches the frame's edges, so the page undoes that padding here and not
   * in its bar. On a page of its own there is no padding to undo.
   */
  const page = (
    <div
      className={cn(hasCover && '@container', hasCover && isPanel && '-mx-4 -mt-4 md:-mx-6 md:-mt-6 lg:me-0 lg:mt-0')}
    >
      <div
        ref={pageRef}
        className={cn(
          hasCover &&
            'relative isolate [--card-width:min(400px,calc((100cqw-4.5rem)/2))] [--cover-height:min(75cqw,65svh)] @min-[600px]:[--cover-height:calc(var(--card-width)*9/16)]',
        )}
      >
        <PageBar state={state} bookName={bookName} hasCover={hasCover} isFolded={isFolded} events={events} />
        {hasCover && (
          <BookCoverLayer
            files={cover}
            cover={bookCover}
            canMove={state?.areCoverAnimationsEnabled === true}
            isFolded={isFolded}
            isFinalePlaying={isFinalePlaying}
            onFinaleEnd={() => {
              events.handleFinaleEnd()
            }}
            onReplay={() => {
              events.handleCoverClick()
            }}
            onFail={onCoverFail}
          />
        )}
        <div
          className={cn(
            'mx-auto flex max-w-3xl flex-col gap-6',
            hasCover && 'max-w-[51rem] px-4 pt-3 @min-[600px]:px-6 @min-[600px]:pt-0',
          )}
        >
          {isLoading ? (
            <BookDetailsSkeleton />
          ) : (
            <>
              {hasCover ? (
                <CoverIntroduction state={state} bookName={bookName} events={events} />
              ) : (
                <ProgressSection state={state} />
              )}
              <SynopsisSection state={state} groupTitle={groupTitle} synopsis={synopsis} events={events} />
              {episodes}
              <ChaptersSection state={state} bookName={bookName} events={events} />
            </>
          )}
        </div>
      </div>
    </div>
  )
  // Why: the main screen's frame is a <main> already.
  const Frame = isPanel ? 'div' : 'main'
  return (
    /*
     * Why: without a cover a panel keeps the second padding it always had inside the main screen's, so nothing changes
     * while the covers are off. A cover from edge to edge can't have it around.
     */
    <Frame className={cn(!(isPanel && hasCover) && 'mx-auto w-full max-w-6xl', !hasCover && 'p-4 md:p-6 lg:px-8')}>
      {page}
    </Frame>
  )
}
