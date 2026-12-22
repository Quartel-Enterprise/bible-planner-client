import { ALargeSmall, ArrowUpDown, Bookmark, EllipsisVertical, Library, Ruler } from 'lucide-react'

import { Button } from '@/components/ui/button'
import {
  DropdownMenu,
  DropdownMenuCheckboxItem,
  DropdownMenuContent,
  DropdownMenuItem,
  DropdownMenuTrigger,
} from '@/components/ui/dropdown-menu'
import { useMessages } from '@/i18n/I18nProvider'
import { useScreenOverlay } from '@/navigation/screenVisibility'
import type { ReadEvents, ReaderSettings } from './model'

/*
 * Why: the reader's shortcuts, at the end of its header as the apps draw them at the end of their top bar. The
 * ViewModel navigates or flips the setting and tracks both, so an option only names itself by ReaderMoreOption's key.
 * Non-modal, since an option opens the Bible versions dialog while the menu still closes (see useReportedMenu).
 */
export function ReadMoreOptionsMenu({
  settings,
  isAppearanceInMenu,
  events,
}: {
  settings: ReaderSettings
  /** Whether the bar leaves the text's appearance to this menu, as on a phone held upright. */
  isAppearanceInMenu: boolean
  events: ReadEvents
}) {
  const { read: strings } = useMessages()
  const menu = useScreenOverlay((isOpen) => {
    if (isOpen) events.handleMoreOptionsClick()
  })
  return (
    <DropdownMenu {...menu} modal={false}>
      <DropdownMenuTrigger asChild>
        <Button variant="ghost" size="icon" aria-label={strings.moreOptions} className="-me-2 ms-auto shrink-0">
          <EllipsisVertical aria-hidden />
        </Button>
      </DropdownMenuTrigger>
      <DropdownMenuContent align="end">
        {isAppearanceInMenu && (
          <DropdownMenuItem
            inset
            onSelect={() => {
              events.handleMoreOptionSelect('appearance')
            }}
          >
            <ALargeSmall aria-hidden />
            {strings.readerAppearance}
          </DropdownMenuItem>
        )}
        <DropdownMenuItem
          inset
          onSelect={() => {
            events.handleMoreOptionSelect('annotations')
          }}
        >
          <Bookmark aria-hidden />
          {strings.annotations}
        </DropdownMenuItem>
        <DropdownMenuItem
          inset
          onSelect={() => {
            events.handleMoreOptionSelect('bible_versions')
          }}
        >
          <Library aria-hidden />
          {strings.manageBibleVersions}
        </DropdownMenuItem>
        <DropdownMenuCheckboxItem
          checked={settings.isVerticalReadingEnabled}
          onSelect={() => {
            events.handleMoreOptionSelect('vertical_reading')
          }}
        >
          <ArrowUpDown aria-hidden />
          {strings.verticalReading}
        </DropdownMenuCheckboxItem>
        <DropdownMenuCheckboxItem
          checked={settings.isRulerEnabled}
          onSelect={() => {
            events.handleMoreOptionSelect('reading_ruler')
          }}
        >
          <Ruler aria-hidden />
          {strings.readingRuler}
        </DropdownMenuCheckboxItem>
      </DropdownMenuContent>
    </DropdownMenu>
  )
}
