import { Book as BookIcon, Heart } from 'lucide-react'
import { useId, type ReactNode } from 'react'

import { CheckDot } from '@/components/CheckDot'
import type { BookCover } from '@/components/cover/model'
import { Progress } from '@/components/ui/progress'
import { useMessages } from '@/i18n/I18nProvider'
import type { BookGridLayoutKey } from '@/i18n/messages'
import { cn, itemHoverTint, itemOpenTint, stretchedButton } from '@/lib/utils'
import { highlightMatch } from './format'
import type { Book } from './model'

interface Props {
  book: Book
  /** Whether the book is the one open beside the books. */
  isOpen: boolean
  searchQuery: string
  onFavoriteToggle: (bookId: string) => void
  onBookClick: (bookId: string) => void
  renderCover: RenderBookCover
}

/** Draws a book's cover over the box it is given, or the fallback where there are no files for it. */
export type RenderBookCover = (bookId: string, cover: BookCover, options: CoverOptions) => ReactNode

export interface CoverOptions {
  /** Whether the layout has room for a cover that moves. */
  canMove: boolean
  fallback: ReactNode
}

function PlainBookIcon() {
  return <BookIcon aria-hidden className="size-[18px] shrink-0 text-primary" />
}

/** A book in primary, or the check of a completed one. */
function StatusIcon({ isCompleted }: { isCompleted: boolean }) {
  if (isCompleted) return <CheckDot />
  return <PlainBookIcon />
}

/** The book's upright cover, with a small check once every chapter is read. className gives the box its width and corners. */
function CoverThumbnail({
  bookId,
  cover,
  renderCover,
  canMove = true,
  className,
  checkClassName,
}: {
  bookId: string
  cover: BookCover
  renderCover: RenderBookCover
  canMove?: boolean
  className: string
  checkClassName: string
}) {
  const fallback = (
    <span className="absolute inset-0 flex items-center justify-center">
      <PlainBookIcon />
    </span>
  )
  return (
    <span aria-hidden className={cn('relative block aspect-[2/3] shrink-0 overflow-hidden bg-muted', className)}>
      {renderCover(bookId, cover, { canMove, fallback })}
      {cover.isCheckVisible && <CheckDot className={cn('absolute ring-2 ring-card', checkClassName)} />}
    </span>
  )
}

/*
 * The name, with the part the search matched in bold and the primary color, as the other UIs mark it. It is the button
 * that opens the book, stretched over the whole row or card (the item is its positioned ancestor), so the favorite
 * toggle stays a separate button above it instead of one nested inside. Its focus ring is drawn inside the item, which
 * clips it to its own corners. className styles the text itself, so a line clamp holds the name directly.
 */
function BookName({
  id,
  book,
  searchQuery,
  onBookClick,
  weight,
  isOpen,
  className,
}: {
  id: string
  book: Book
  isOpen: boolean
  searchQuery: string
  onBookClick: (bookId: string) => void
  /** The weight of the name: medium in a row, semibold on a card. */
  weight: 'font-medium' | 'font-semibold'
  className?: string
}) {
  return (
    <p id={id} className={cn('text-sm leading-5', weight)}>
      <button
        type="button"
        className={stretchedButton}
        aria-current={isOpen ? 'true' : undefined}
        onClick={() => {
          onBookClick(book.id)
        }}
      >
        <span className={cn('block', className)}>
          {highlightMatch(book.name, searchQuery).map((segment, index) =>
            segment.isMatch ? (
              <mark key={index} className="bg-transparent font-bold text-primary">
                {segment.text}
              </mark>
            ) : (
              segment.text
            ),
          )}
        </span>
      </button>
    </p>
  )
}

/**
 * The chapters read, the percentage and a bar; a screen reader hears one sentence instead of "3 slash 50". A compact
 * one has no room for the chapters beside the percentage, so it draws the percentage alone.
 */
function BookProgress({ book, isCompact = false }: { book: Book; isCompact?: boolean }) {
  const strings = useMessages().books
  return (
    <div className="flex flex-col gap-1">
      <Progress aria-hidden className="h-1" value={book.progress * 100} />
      <div
        aria-hidden
        className="flex flex-wrap justify-between gap-x-2 text-xs leading-4 whitespace-nowrap text-muted-foreground tabular-nums"
      >
        {!isCompact && <span>{book.chapterProgressText}</span>}
        <span>{book.percentageText}</span>
      </div>
      <span className="sr-only">
        {strings.progress(book.chapterProgressText, book.percentageText)}
        {book.isCompleted && `, ${strings.completed}`}
      </span>
    </div>
  )
}

/** A toggle, pressed while the book is a favorite; the book's name describes which one it is. */
function FavoriteButton({
  book,
  nameId,
  onFavoriteToggle,
  className,
}: Pick<Props, 'book' | 'onFavoriteToggle'> & { nameId: string; className?: string }) {
  const strings = useMessages().books
  return (
    <button
      type="button"
      aria-label={strings.favorite}
      aria-describedby={nameId}
      aria-pressed={book.isFavorite}
      onClick={() => {
        onFavoriteToggle(book.id)
      }}
      className={cn(
        'relative z-[1] inline-flex size-9 shrink-0 items-center justify-center rounded-full transition-colors outline-none hover:bg-accent focus-visible:ring-[3px] focus-visible:ring-ring/50',
        className,
      )}
    >
      <Heart
        aria-hidden
        className={cn('size-[18px]', book.isFavorite ? 'fill-current text-primary' : 'text-muted-foreground')}
      />
    </button>
  )
}

/**
 * A book in the list layout: its status, name and chapter progress, and a favorite toggle; the row opens the book.
 * The rows of a list draw one card between them: each has the side borders and its lower one, and the first and last
 * round the card's corners; className adds the corners where a second column starts.
 */
export function BookRow({ className, ...props }: Props & { className?: string }) {
  const nameId = useId()
  return (
    <li
      className={cn(
        'relative flex min-h-[52px] items-center gap-3 overflow-hidden border-x border-b bg-card px-4 py-2 text-card-foreground first:rounded-t-xl first:border-t last:rounded-b-xl',
        props.isOpen ? itemOpenTint : itemHoverTint,
        className,
      )}
    >
      {props.book.cover ? (
        <CoverThumbnail
          bookId={props.book.id}
          cover={props.book.cover}
          renderCover={props.renderCover}
          className="w-10 rounded-md"
          checkClassName="right-0.5 bottom-0.5 size-3.5 [&>svg]:size-2.5"
        />
      ) : (
        <StatusIcon isCompleted={props.book.isCompleted} />
      )}
      <div className="flex min-w-0 flex-1 flex-col gap-1.5">
        <BookName
          id={nameId}
          book={props.book}
          searchQuery={props.searchQuery}
          onBookClick={props.onBookClick}
          isOpen={props.isOpen}
          weight="font-medium"
          className="truncate"
        />
        <BookProgress book={props.book} />
      </div>
      <FavoriteButton {...props} nameId={nameId} />
    </li>
  )
}

const cardPadding: Record<BookGridLayoutKey, string> = { grid: 'p-3.5', grid_medium: 'p-2.5', grid_dense: 'p-2' }

/** Takes the card's padding back, for a cover that reaches its edges. */
const cardBleed: Record<BookGridLayoutKey, string> = {
  grid: '-mx-3.5 -mt-3.5 mb-1',
  grid_medium: '-mx-2.5 -mt-2.5 mb-0.5',
  grid_dense: '-mx-2 -mt-2',
}

// Why: only the roomiest card has room for a name on two lines; on a narrower one a long word would be cut mid-letter.
const nameClassNames: Record<BookGridLayoutKey, string> = {
  grid: 'line-clamp-2 min-h-[2lh]',
  grid_medium: 'truncate',
  grid_dense: 'truncate text-xs leading-4',
}

/** The top of a card: the cover across it with the favorite toggle over its corner, or the status beside the toggle. */
function BookCardHeader({ density, nameId, ...props }: Props & { density: BookGridLayoutKey; nameId: string }) {
  if (!props.book.cover) {
    return (
      <div className="flex min-h-7 items-center justify-between gap-2">
        <StatusIcon isCompleted={props.book.isCompleted} />
        <span className="-m-1.5 flex">
          <FavoriteButton {...props} nameId={nameId} />
        </span>
      </div>
    )
  }
  const isDense = density === 'grid_dense'
  return (
    <div className={cn('relative', cardBleed[density])}>
      <CoverThumbnail
        bookId={props.book.id}
        cover={props.book.cover}
        renderCover={props.renderCover}
        // Why: about 90 wide and dozens at once, the densest grid's covers are too small to be worth moving.
        canMove={!isDense}
        className="w-full"
        checkClassName={isDense ? 'right-1 bottom-1' : 'right-2 bottom-2 size-[22px] [&>svg]:size-3.5'}
      />
      <FavoriteButton
        book={props.book}
        onFavoriteToggle={props.onFavoriteToggle}
        nameId={nameId}
        className={cn(
          'absolute bg-background/80 backdrop-blur-sm hover:bg-background',
          isDense ? 'top-0.5 right-0.5 size-7' : 'top-1.5 right-1.5',
        )}
      />
    </div>
  )
}

/** A book in the grid layout: a card with its cover or status, name and chapter progress, and a favorite toggle; it opens the book. */
export function BookCard({ density, ...props }: Props & { density: BookGridLayoutKey }) {
  const nameId = useId()
  const isCompact = density === 'grid_dense'
  return (
    <li
      className={cn(
        'relative flex flex-col gap-1.5 overflow-hidden rounded-xl border bg-card text-card-foreground shadow-sm',
        cardPadding[density],
        props.isOpen ? itemOpenTint : itemHoverTint,
      )}
    >
      <BookCardHeader {...props} density={density} nameId={nameId} />
      <BookName
        id={nameId}
        book={props.book}
        searchQuery={props.searchQuery}
        onBookClick={props.onBookClick}
        isOpen={props.isOpen}
        weight="font-semibold"
        className={nameClassNames[density]}
      />
      <BookProgress book={props.book} isCompact={isCompact} />
    </li>
  )
}
