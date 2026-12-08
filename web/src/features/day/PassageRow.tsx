import { ChevronRight } from 'lucide-react'

import { Checkbox } from '@/components/ui/checkbox'
import { useMessages } from '@/i18n/I18nProvider'
import { cn } from '@/lib/utils'
import { rowTitle, versesText } from './format'
import type { BookNames, DayEvents, DayPassageRow } from './model'

interface Props {
  row: DayPassageRow
  rowIndex: number
  bookNames: BookNames
  events: DayEvents
}

/**
 * One chapter of the day, or a whole book: its read checkbox, then the rest of the row, ending in a chevron, which
 * opens it in the reader.
 */
export function PassageRow({ row, rowIndex, bookNames, events }: Props) {
  const { day: strings } = useMessages()
  const title = rowTitle(row, bookNames)
  const verses = versesText(row, strings)
  return (
    <li className="flex min-h-[52px] items-stretch">
      {/* Why: the checkbox's own column, so its click never opens the passage. */}
      <span className="flex items-center ps-4">
        <Checkbox
          className="size-[18px]"
          checked={row.isRead}
          aria-label={row.isRead ? strings.markPassageUnread(title) : strings.markPassageRead(title)}
          onCheckedChange={() => {
            events.handlePassageReadToggle(rowIndex)
          }}
        />
      </span>
      <button
        type="button"
        className="flex min-w-0 flex-1 cursor-pointer items-center gap-3 py-2 ps-3 pe-4 text-start outline-none hover:bg-accent/50 focus-visible:ring-[3px] focus-visible:ring-ring/50 focus-visible:ring-inset"
        onClick={() => {
          events.handlePassageClick(rowIndex)
        }}
      >
        <span className="flex min-w-0 flex-1 flex-col">
          <span className={cn('text-sm font-medium', row.isRead && 'text-muted-foreground')}>{title}</span>
          {verses && <span className="text-[13px] leading-[18px] text-muted-foreground">{verses}</span>}
          <span className="sr-only">, {row.isRead ? strings.statusRead : strings.statusUnread}</span>
        </span>
        <ChevronRight aria-hidden className="size-4 shrink-0 text-muted-foreground rtl:rotate-180" />
      </button>
    </li>
  )
}
