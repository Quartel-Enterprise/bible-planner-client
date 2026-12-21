import { EllipsisVertical, Trash2 } from 'lucide-react'

import { CalendarEditIcon } from '@/components/CalendarEditIcon'
import { Button } from '@/components/ui/button'
import {
  DropdownMenu,
  DropdownMenuContent,
  DropdownMenuItem,
  DropdownMenuTrigger,
} from '@/components/ui/dropdown-menu'
import { useMessages } from '@/i18n/I18nProvider'
import { useReportedMenu } from '@/navigation/useReportedMenu'
import type { ReadingPlanEvents } from './model'

/* Why: the plan's overflow menu, as the apps draw it at the end of their top bar. */
export function PlanOptionsMenu({ events }: { events: ReadingPlanEvents }) {
  const { readingPlan: strings } = useMessages()
  const { pick, ...menu } = useReportedMenu(
    () => {
      events.handleOverflowClick()
    },
    () => {
      events.handleOverflowDismiss()
    },
  )
  return (
    <DropdownMenu {...menu}>
      <DropdownMenuTrigger asChild>
        <Button variant="ghost" size="icon" aria-label={strings.moreOptions} className="shrink-0">
          <EllipsisVertical aria-hidden />
        </Button>
      </DropdownMenuTrigger>
      <DropdownMenuContent align="end">
        <DropdownMenuItem
          onSelect={() => {
            pick(() => {
              events.handleEditStartDayClick()
            })
          }}
        >
          <CalendarEditIcon aria-hidden />
          {strings.editStartDay}
        </DropdownMenuItem>
        <DropdownMenuItem
          variant="destructive"
          onSelect={() => {
            pick(() => {
              events.handleDeleteProgressClick()
            })
          }}
        >
          <Trash2 aria-hidden />
          {strings.deleteProgress}
        </DropdownMenuItem>
      </DropdownMenuContent>
    </DropdownMenu>
  )
}
