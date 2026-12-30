import { Circle, CircleCheck, Heart, List, SlidersHorizontal, type LucideIcon } from 'lucide-react'
import { useId, type ComponentType, type SVGProps } from 'react'

import { SearchField } from '@/components/SearchField'
import {
  DropdownMenu,
  DropdownMenuContent,
  DropdownMenuLabel,
  DropdownMenuRadioGroup,
  DropdownMenuRadioItem,
  DropdownMenuSeparator,
} from '@/components/ui/dropdown-menu'
import { ListFilterMenu, ListMenuButton, SortMenuItems } from '@/components/search/ListMenus'
import type { SearchFieldReplacement } from '@/components/search/useSearchFieldReplacement'
import { VoiceSearchButton } from '@/components/search/VoiceSearchButton'
import { useScreenOverlay } from '@/navigation/screenVisibility'
import { useMessages } from '@/i18n/I18nProvider'
import type { BookFilterKey, BookLayoutKey } from '@/i18n/messages'
import { DenseGridIcon, MediumGridIcon, SpaciousGridIcon } from './GridDensityIcons'
import { gridLayoutKeys, isGridLayout, narrowGridColumns } from './gridLayout'
import type { BooksEvents, BooksState } from './model'

const filterIcons: Record<BookFilterKey, LucideIcon> = {
  only_read: CircleCheck,
  only_unread: Circle,
  favorites: Heart,
}

const layoutIcons: Record<BookLayoutKey, ComponentType<SVGProps<SVGSVGElement>>> = {
  list: List,
  grid: SpaciousGridIcon,
  grid_medium: MediumGridIcon,
  grid_dense: DenseGridIcon,
}

const layoutKeys: readonly BookLayoutKey[] = ['list', ...gridLayoutKeys]

function BooksSearchField({ initialQuery, events }: { initialQuery: string; events: BooksEvents }) {
  const strings = useMessages().books
  return (
    <SearchField
      emptyAction={
        <VoiceSearchButton
          onClick={() => {
            events.handleVoiceSearchClick()
          }}
        />
      }
      initialQuery={initialQuery}
      label={strings.search}
      placeholder={strings.searchPlaceholder}
      clearLabel={strings.clearSearch}
      onQueryChange={(query) => {
        events.handleSearchQueryChange(query)
      }}
      onClear={() => {
        events.handleClearSearch()
      }}
      onSubmit={() => {
        events.handleSearchSubmit()
      }}
    />
  )
}

/** Read, unread and favorites, each toggled on its own; read and unread exclude each other in the ViewModel. */
function FilterMenu({ state, events }: { state: BooksState; events: BooksEvents }) {
  const strings = useMessages().books
  return (
    <ListFilterMenu
      options={state.filters}
      labels={strings.filterOptions}
      icons={filterIcons}
      labelClassName="sr-only @books:not-sr-only"
      onToggle={(type) => {
        events.handleFilterToggle(type)
      }}
      onOpenChange={(isOpen) => {
        events.handleFilterMenuOpenChange(isOpen)
      }}
    />
  )
}

/** The layout (the list or a grid density) and the sort order; picking the selected order again goes back to the Bible's order. */
function ViewOptionsMenu({ state, events, isWide }: { state: BooksState; events: BooksEvents; isWide: boolean }) {
  const strings = useMessages().books
  const layoutLabelId = useId()
  // Why: while narrow the grids have a fixed count of columns, so their options name it.
  const labelOfLayout = (key: BookLayoutKey) =>
    !isWide && isGridLayout(key) ? strings.gridColumns(narrowGridColumns[key]) : strings.layoutOptions[key]
  const menu = useScreenOverlay((isOpen) => {
    events.handleSortMenuOpenChange(isOpen)
  })
  return (
    <DropdownMenu {...menu}>
      <ListMenuButton icon={SlidersHorizontal} label={strings.viewOptions} isActive={state.sortOrder != null} isIconOnly />
      <DropdownMenuContent align="end" className="min-w-52">
        <DropdownMenuLabel id={layoutLabelId}>{strings.layout}</DropdownMenuLabel>
        <DropdownMenuRadioGroup
          aria-labelledby={layoutLabelId}
          value={state.layout}
          onValueChange={(layout) => {
            if (layout !== state.layout) events.handleLayoutSelect(layout)
          }}
        >
          {layoutKeys.map((key) => {
            const Icon = layoutIcons[key]
            return (
              <DropdownMenuRadioItem key={key} value={key}>
                <Icon aria-hidden />
                {labelOfLayout(key)}
              </DropdownMenuRadioItem>
            )
          })}
        </DropdownMenuRadioGroup>
        <DropdownMenuSeparator />
        <SortMenuItems
          sortOrder={state.sortOrder}
          onSelect={(sortOrder) => {
            events.handleSortOrderSelect(sortOrder)
          }}
        />
      </DropdownMenuContent>
    </DropdownMenu>
  )
}

/** The search field and the filter and view options menus above the books. */
export function BooksToolbar({
  state,
  events,
  searchReplacement,
  isWide,
}: {
  state: BooksState
  events: BooksEvents
  searchReplacement: SearchFieldReplacement | null
  /** Whether the books have a wide screen's room, which changes what the grid options are called. */
  isWide: boolean
}) {
  return (
    <div className="flex items-center gap-2">
      {/* Why: the field keeps its own text, so a replaced text mounts a new field that starts from it. */}
      <BooksSearchField
        key={searchReplacement?.version ?? 0}
        initialQuery={searchReplacement?.query ?? state.searchQuery}
        events={events}
      />
      <FilterMenu state={state} events={events} />
      <ViewOptionsMenu state={state} events={events} isWide={isWide} />
    </div>
  )
}
