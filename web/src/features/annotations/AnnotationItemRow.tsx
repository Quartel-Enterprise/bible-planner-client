import { BookOpenText, Bookmark, Highlighter, MoreVertical, NotebookPen, Pencil, Share2, Trash2 } from 'lucide-react'

import { Button } from '@/components/ui/button'
import {
  DropdownMenu,
  DropdownMenuContent,
  DropdownMenuItem,
  DropdownMenuTrigger,
} from '@/components/ui/dropdown-menu'
import { HandwritingIcon } from '@/components/note-drawing/HandwritingIcon'
import { NoteDrawingById } from '@/components/note-drawing/NoteDrawingPreview'
import { useMessages } from '@/i18n/I18nProvider'
import { highlightBackground } from '@/lib/highlightColors'
import { cn } from '@/lib/utils'
import { useReportedMenu } from '@/navigation/useReportedMenu'
import { passageTitle } from './format'
import type { AnnotationItem, AnnotationsEvents, BookNames } from './model'

/** The passage's marks: its highlight color behind an icon for each of highlighted, saved and noted. */
function AnnotationTile({ item }: { item: AnnotationItem }) {
  const color = item.highlightColor ?? item.phrases.at(0)?.color
  const marks = [
    { key: 'highlight', Icon: Highlighter, isShown: color != null },
    { key: 'saved', Icon: Bookmark, isShown: item.isSaved },
    { key: 'note', Icon: item.handwrittenNoteId == null ? NotebookPen : HandwritingIcon, isShown: item.note != null },
  ].filter((mark) => mark.isShown)
  const isHighlighted = color != null
  return (
    <span
      aria-hidden
      style={color ? { backgroundColor: highlightBackground(color) } : undefined}
      className={cn(
        'flex size-9 shrink-0 items-center justify-center gap-px rounded-lg',
        !isHighlighted && 'bg-muted',
      )}
    >
      {marks.map(({ key, Icon }) => (
        <Icon
          key={key}
          className={cn(
            marks.length === 1 ? 'size-5' : 'size-4',
            isHighlighted ? 'text-[#1a1b21]/70' : 'text-muted-foreground',
          )}
        />
      ))}
    </span>
  )
}

function ItemMenu({ item, title, events }: { item: AnnotationItem; title: string; events: AnnotationsEvents }) {
  const strings = useMessages().annotations
  const { pick, ...menu } = useReportedMenu(
    () => {
      events.handleItemMenuOpen(item.key)
    },
    () => {
      events.handleItemMenuDismiss()
    },
  )
  const hasNote = item.note != null
  return (
    <DropdownMenu {...menu}>
      <DropdownMenuTrigger asChild>
        <Button variant="ghost" size="icon" aria-label={`${strings.moreOptions}, ${title}`} className="text-muted-foreground">
          <MoreVertical aria-hidden />
        </Button>
      </DropdownMenuTrigger>
      <DropdownMenuContent align="end">
        <DropdownMenuItem
          onSelect={() => {
            pick(() => {
              events.handleOpenInChapterClick(item.key)
            })
          }}
        >
          <BookOpenText aria-hidden />
          {strings.openInChapter}
        </DropdownMenuItem>
        <DropdownMenuItem
          onSelect={() => {
            pick(() => {
              events.handleNoteClick(item.key)
            })
          }}
        >
          {hasNote ? <Pencil aria-hidden /> : <NotebookPen aria-hidden />}
          {hasNote ? strings.editNote : strings.addNote}
        </DropdownMenuItem>
        <DropdownMenuItem
          onSelect={() => {
            pick(() => {
              events.handleShareClick(item.key)
            })
          }}
        >
          <Share2 aria-hidden />
          {strings.share}
        </DropdownMenuItem>
        <DropdownMenuItem
          variant="destructive"
          onSelect={() => {
            pick(() => {
              events.handleRemoveClick(item.key)
            })
          }}
        >
          <Trash2 aria-hidden />
          {strings.remove}
        </DropdownMenuItem>
      </DropdownMenuContent>
    </DropdownMenu>
  )
}

/** A marked passage: opens its chapter, and its menu opens the note, sharing or the removal. */
export function AnnotationItemRow({
  item,
  bookNames,
  events,
}: {
  item: AnnotationItem
  bookNames: BookNames
  events: AnnotationsEvents
}) {
  const title = passageTitle(item, bookNames)
  return (
    <li className="flex items-start gap-1 pr-1">
      <button
        type="button"
        onClick={() => {
          events.handleItemClick(item.key)
        }}
        className="flex min-w-0 flex-1 items-start gap-3 rounded-lg py-3 pl-3.5 text-left outline-none hover:bg-accent/50 focus-visible:ring-[3px] focus-visible:ring-ring/50"
      >
        <AnnotationTile item={item} />
        <span className="flex min-w-0 flex-1 flex-col">
          <span className="flex items-baseline gap-1.5">
            <span className="min-w-0 truncate text-sm font-semibold">{title}</span>
            <span className="shrink-0 text-xs text-muted-foreground">· {item.versionAbbreviation}</span>
          </span>
          {item.phrases.length === 0 && item.text.trim() !== '' && (
            <span className="mt-0.5 line-clamp-2 font-serif text-sm">{item.text}</span>
          )}
          {item.phrases.map((phrase, index) => (
            // Why: the same words can be highlighted twice in a passage, so the place is what tells phrases apart.
            <span key={index} className="mt-0.5 line-clamp-2 font-serif text-sm">
              <span
                className="rounded-sm box-decoration-clone px-0.5"
                style={{ backgroundColor: highlightBackground(phrase.color) }}
              >
                {phrase.quote}
              </span>
            </span>
          ))}
          {item.note != null && item.note !== '' && (
            <span className="mt-1 line-clamp-3 text-xs text-muted-foreground italic">“{item.note}”</span>
          )}
          {item.handwrittenNoteId != null && <NoteDrawingById noteId={item.handwrittenNoteId} />}
        </span>
      </button>
      <div className="pt-2.5">
        <ItemMenu item={item} title={title} events={events} />
      </div>
    </li>
  )
}
