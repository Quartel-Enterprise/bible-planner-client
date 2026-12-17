import { ArrowDownZA, ArrowUpAZ, ArrowUpDown, ListFilter, type LucideIcon } from 'lucide-react'
import { Fragment, useId } from 'react'

import { Button } from '@/components/ui/button'
import {
  DropdownMenu,
  DropdownMenuCheckboxItem,
  DropdownMenuContent,
  DropdownMenuGroup,
  DropdownMenuLabel,
  DropdownMenuSeparator,
  DropdownMenuTrigger,
} from '@/components/ui/dropdown-menu'
import { useMessages } from '@/i18n/I18nProvider'
import type { NameSortKey } from '@/i18n/messages'
import { useScreenOverlay } from '@/navigation/screenVisibility'

/** One option of a list's filter menu, as a presenter gives it. */
export interface ListFilterOption {
  readonly type: string
  readonly isSelected: boolean
}

/** A titled run of filter options; the ViewModel lets only one option of a group be on at a time, where it says so. */
export interface ListFilterGroup {
  readonly title: string
  readonly types: readonly string[]
}

const sortIcons: Record<NameSortKey, LucideIcon> = {
  alphabetical_ascending: ArrowUpAZ,
  alphabetical_descending: ArrowDownZA,
}

const sortKeys: readonly NameSortKey[] = ['alphabetical_ascending', 'alphabetical_descending']

/**
 * A menu button beside a list's search field, on the secondary surface while what it opens is in effect: its icon
 * alone, or with its name beside it where labelClassName shows it; the name is always its accessible name.
 */
export function ListMenuButton({
  icon: Icon,
  label,
  isActive,
  labelClassName = 'sr-only',
}: {
  icon: LucideIcon
  label: string
  isActive: boolean
  labelClassName?: string
}) {
  return (
    <DropdownMenuTrigger asChild>
      <Button
        variant={isActive ? 'secondary' : 'outline'}
        size={labelClassName === 'sr-only' ? 'icon' : 'default'}
        className={isActive ? undefined : 'bg-background'}
      >
        <Icon aria-hidden />
        <span className={labelClassName}>{label}</span>
      </Button>
    </DropdownMenuTrigger>
  )
}

/** The name orders, under "Sort By"; picking the selected order again goes back to the list's own order. */
export function SortMenuItems({
  sortOrder,
  onSelect,
}: {
  sortOrder: string | null | undefined
  onSelect: (sortOrder: string) => void
}) {
  const strings = useMessages().listOptions
  const labelId = useId()
  return (
    <>
      <DropdownMenuLabel id={labelId}>{strings.sortBy}</DropdownMenuLabel>
      <DropdownMenuGroup aria-labelledby={labelId}>
        {sortKeys.map((key) => {
          const Icon = sortIcons[key]
          return (
            <DropdownMenuCheckboxItem
              key={key}
              checked={sortOrder === key}
              onCheckedChange={() => {
                onSelect(key)
              }}
            >
              <Icon aria-hidden />
              {strings.sortOptions[key]}
            </DropdownMenuCheckboxItem>
          )
        })}
      </DropdownMenuGroup>
    </>
  )
}

/** The sort button of a list whose only view option is its order. */
export function ListSortMenu({
  sortOrder,
  onSelect,
  onOpenChange,
}: {
  sortOrder: string | null | undefined
  onSelect: (sortOrder: string) => void
  /** Reports the menu opening and closing, for its analytics. */
  onOpenChange: (isOpen: boolean) => void
}) {
  const strings = useMessages().listOptions
  const menu = useScreenOverlay(onOpenChange)
  return (
    <DropdownMenu {...menu}>
      <ListMenuButton icon={ArrowUpDown} label={strings.sort} isActive={sortOrder != null} />
      <DropdownMenuContent align="end" className="min-w-52">
        <SortMenuItems sortOrder={sortOrder} onSelect={onSelect} />
      </DropdownMenuContent>
    </DropdownMenu>
  )
}

/** The filter button of a list: each option toggles on its own, in titled groups where the list has them. */
export function ListFilterMenu({
  options,
  labels,
  icons,
  groups,
  labelClassName,
  onToggle,
  onOpenChange,
}: {
  options: readonly ListFilterOption[]
  labels: Readonly<Record<string, string>>
  icons: Readonly<Record<string, LucideIcon>>
  /** Without groups the options show in one run, in the presenter's order. */
  groups?: readonly ListFilterGroup[]
  labelClassName?: string
  onToggle: (type: string) => void
  /** Reports the menu opening and closing, for its analytics. */
  onOpenChange: (isOpen: boolean) => void
}) {
  const strings = useMessages().listOptions
  const isFiltering = options.some((option) => option.isSelected)
  const menu = useScreenOverlay(onOpenChange)
  const shownGroups = (groups ?? [{ title: '', types: options.map((option) => option.type) }])
    .map((group) => ({
      title: group.title,
      options: options.filter((option) => group.types.includes(option.type)),
    }))
    .filter((group) => group.options.length > 0)
  return (
    <DropdownMenu {...menu}>
      <ListMenuButton icon={ListFilter} label={strings.filter} isActive={isFiltering} labelClassName={labelClassName} />
      <DropdownMenuContent align="end" className="min-w-52">
        {shownGroups.map((group, index) => (
          <Fragment key={group.title || index}>
            {index > 0 && <DropdownMenuSeparator />}
            {group.title && <DropdownMenuLabel>{group.title}</DropdownMenuLabel>}
            <DropdownMenuGroup aria-label={group.title || strings.filter}>
              {group.options.map((option) => {
                const Icon = icons[option.type] ?? null
                return (
                  <DropdownMenuCheckboxItem
                    key={option.type}
                    checked={option.isSelected}
                    onCheckedChange={() => {
                      onToggle(option.type)
                    }}
                  >
                    {Icon && <Icon aria-hidden />}
                    {labels[option.type] ?? option.type}
                  </DropdownMenuCheckboxItem>
                )
              })}
            </DropdownMenuGroup>
          </Fragment>
        ))}
      </DropdownMenuContent>
    </DropdownMenu>
  )
}
