import { Download, Languages, Pause, Play, RefreshCw, SearchX, Trash2, X, type LucideIcon } from 'lucide-react'
import type { ReactNode } from 'react'

import { ConnectionFailure } from '@/components/connection/ConnectionFailure'
import { FrameHeader } from '@/components/FrameHeader'
import { LoadingState } from '@/components/LoadingState'
import { RouteDialog } from '@/components/RouteDialog'
import { ScreenBreadcrumb } from '@/components/ScreenBreadcrumb'
import { SearchField } from '@/components/SearchField'
import { Button } from '@/components/ui/button'
import { DialogContent, DialogTitle } from '@/components/ui/dialog'
import { Progress } from '@/components/ui/progress'
import { RadioGroup, RadioGroupItem } from '@/components/ui/radio-group'
import { SyncToggle } from '@/components/SyncToggle'
import { ListFilterMenu } from '@/components/search/ListMenus'
import type { SearchSuggestion } from '@/components/search/model'
import { SearchCorrectionCard } from '@/components/search/SearchCorrectionCard'
import { type SearchFieldReplacement, useSearchFieldReplacement } from '@/components/search/useSearchFieldReplacement'
import { useMessages } from '@/i18n/I18nProvider'
import { languageName } from '@/lib/format'
import { useOnce } from '@/lib/useOnce'
import { cn } from '@/lib/utils'
import { useScreenLabel } from '@/navigation/screenPath'
import { statusText } from './format'
import type { BibleVersion, BibleVersionEvents, BibleVersionsState } from './model'
import { VersionAbbreviation } from './VersionAbbreviation'

/** The downloaded filter's type; the other filters are the languages' locale tags. */
const DOWNLOADED = 'downloaded'

function ActionButton({ label, onClick, children }: { label: string; onClick: () => void; children: ReactNode }) {
  return (
    <Button variant="ghost" size="icon" aria-label={label} title={label} onClick={onClick}>
      {children}
    </Button>
  )
}

/*
 * Why: the actions follow the download, as on the other UIs: download what isn't on the device, pause or resume what
 * is coming, update or delete what is there. Delete also stops a download, so it shows while one is in progress.
 */
function VersionActions({ version, events }: { version: BibleVersion; events: BibleVersionEvents }) {
  const { bibleVersion: strings } = useMessages()
  const id = version.id
  const deleteButton = (
    <ActionButton
      label={strings.delete}
      onClick={() => {
        events.handleDelete(id)
      }}
    >
      <Trash2 aria-hidden className="text-muted-foreground" />
    </ActionButton>
  )
  switch (version.downloadStatus) {
    case 'not_started':
      return (
        <ActionButton
          label={strings.download}
          onClick={() => {
            events.handleDownload(id)
          }}
        >
          <Download aria-hidden />
        </ActionButton>
      )
    case 'downloaded':
      return version.hasPendingUpdate ? (
        <ActionButton
          label={strings.update}
          onClick={() => {
            events.handleUpdate(id)
          }}
        >
          <RefreshCw aria-hidden />
        </ActionButton>
      ) : (
        deleteButton
      )
    case 'downloading':
      return (
        <>
          {deleteButton}
          <ActionButton
            label={strings.pause}
            onClick={() => {
              events.handlePause(id)
            }}
          >
            <Pause aria-hidden />
          </ActionButton>
        </>
      )
    case 'paused':
      return (
        <>
          {deleteButton}
          <ActionButton
            label={strings.resume}
            onClick={() => {
              events.handleResume(id)
            }}
          >
            <Play aria-hidden />
          </ActionButton>
        </>
      )
    default:
      return null
  }
}

function VersionRow({ version, events }: { version: BibleVersion; events: BibleVersionEvents }) {
  const { bibleVersion: strings } = useMessages()
  const isInProgress = version.downloadStatus === 'downloading' || version.downloadStatus === 'paused'
  const isUpdate = version.downloadStatus === 'downloaded' && version.hasPendingUpdate
  return (
    <div className={cn('flex items-center gap-2 px-3 py-2', version.isSelected && 'bg-primary/10')}>
      <label className="flex min-w-0 flex-1 cursor-pointer items-center gap-3">
        <RadioGroupItem
          value={version.id}
          onClick={() => {
            // Why: the group doesn't report its value again, and the ViewModel decides whether picking the current
            // version changes anything: it keeps it for the account when another device picked a different one.
            if (version.isSelected) events.handleSelect(version.id)
          }}
        />
        <VersionAbbreviation versionId={version.id} isSelected={version.isSelected} />
        <span className="flex min-w-0 flex-1 flex-col gap-0.5">
          <span className={cn(version.isSelected && 'font-semibold')}>{version.name}</span>
          <span className={cn('text-xs', isUpdate ? 'font-semibold text-primary' : 'text-muted-foreground')}>
            {statusText(version, strings)}
          </span>
          {version.isWaitingForDownload && (
            <span className="text-xs font-semibold text-primary">{strings.waitingForDownload}</span>
          )}
          {isInProgress && (
            <Progress
              aria-label={version.name}
              value={version.progress * 100}
              className={cn('mt-1', version.downloadStatus === 'paused' && '[&>*]:bg-muted-foreground')}
            />
          )}
        </span>
      </label>
      <div className="flex shrink-0 items-center">
        <VersionActions version={version} events={events} />
      </div>
    </div>
  )
}

function VersionGroups({ state, events }: { state: BibleVersionsState; events: BibleVersionEvents }) {
  const { bibleVersion: strings, languageNames } = useMessages()
  const selectedId = state.groups.flatMap((group) => group.versions).find((version) => version.isSelected)?.id ?? ''
  return (
    <RadioGroup
      aria-label={strings.title}
      value={selectedId}
      onValueChange={(versionId) => {
        events.handleSelect(versionId)
      }}
      className="gap-4"
    >
      {state.groups.map((group) => (
        <section key={group.language} className="flex flex-col gap-2">
          <h3 className="text-sm font-medium text-muted-foreground">{languageName(group.language, languageNames)}</h3>
          <div className="divide-y overflow-hidden rounded-xl border bg-card text-card-foreground">
            {group.versions.map((version) => (
              <VersionRow key={version.id} version={version} events={events} />
            ))}
          </div>
        </section>
      ))}
    </RadioGroup>
  )
}

/** The shared filter menu: Downloaded, then the languages, which exclude each other, each with its icon. */
function FilterMenu({ state, events }: { state: BibleVersionsState; events: BibleVersionEvents }) {
  const { bibleVersion: strings, languageNames } = useMessages()
  const languageTypes = state.filterOptions.map((option) => option.type).filter((type) => type !== DOWNLOADED)
  const labels: Record<string, string> = { [DOWNLOADED]: strings.filterDownloaded }
  const icons: Record<string, LucideIcon> = { [DOWNLOADED]: Download }
  for (const language of languageTypes) {
    labels[language] = languageName(language, languageNames)
    icons[language] = Languages
  }
  return (
    <ListFilterMenu
      options={state.filterOptions}
      labels={labels}
      icons={icons}
      groupTitles={{ language: strings.filterLanguage }}
      onToggle={(type) => {
        events.handleFilterToggle(type)
      }}
      onOpenChange={(isOpen) => {
        events.handleFilterMenuOpenChange(isOpen)
      }}
    />
  )
}

/*
 * Why: the field keeps what is typed and the ViewModel filters on every keystroke. "Clear filters" drops the query and
 * a tapped suggestion replaces it, so each mounts a new field (searchField) holding that text before the ViewModel's
 * query comes back.
 */
function SearchToolbar({
  state,
  events,
  searchField,
}: {
  state: BibleVersionsState
  events: BibleVersionEvents
  searchField: SearchFieldReplacement | null
}) {
  const { bibleVersion: strings } = useMessages()
  return (
    <div className="flex items-center gap-2">
      <SearchField
        key={searchField?.version ?? 0}
        initialQuery={searchField ? searchField.query : state.searchQuery}
        label={strings.search}
        placeholder={strings.search}
        clearLabel={strings.clearSearch}
        onQueryChange={(query) => {
          events.handleSearchQueryChange(query)
        }}
        onClear={() => {
          events.handleSearchQueryChange('')
        }}
      />
      <FilterMenu state={state} events={events} />
    </div>
  )
}

function NoResults({ state, onClear }: { state: BibleVersionsState; onClear: () => void }) {
  const { bibleVersion: strings } = useMessages()
  const query = state.searchQuery.trim()
  return (
    <div className="flex flex-col items-center gap-2 py-10 text-center">
      <SearchX aria-hidden className="size-8 text-muted-foreground" />
      <p className="font-medium">{strings.noResultsTitle}</p>
      <p className="text-sm text-muted-foreground">
        {query ? strings.noResultsQuery(query) : strings.noResultsFilters}
      </p>
      <Button variant="outline" className="mt-2" onClick={onClear}>
        {strings.clearFilters}
      </Button>
    </div>
  )
}

function BibleVersionBody({
  state,
  events,
  isDialog,
}: {
  state: BibleVersionsState | null
  events: BibleVersionEvents
  isDialog: boolean
}) {
  const { bibleVersion: strings } = useMessages()
  const { replacement: searchField, replace: resetSearchField } = useSearchFieldReplacement(state)
  if (state?.status === 'error' && state.failureCause != null) {
    return (
      <ConnectionFailure
        cause={state.failureCause}
        subject="versions"
        onRetry={() => {
          events.handleRetry()
        }}
      />
    )
  }
  if (state?.status === 'error') {
    return (
      <div className="flex flex-col items-center gap-4 py-4 text-center">
        <p className="text-sm">{strings.loadError}</p>
        <Button
          onClick={() => {
            events.handleRetry()
          }}
        >
          {strings.tryAgain}
        </Button>
      </div>
    )
  }
  if (state?.status !== 'success') return <LoadingState />
  const clear = () => {
    resetSearchField('')
    events.handleClearFilters()
  }
  const onSuggestionClick = (suggestion: SearchSuggestion) => {
    if (events.handleSearchSuggestionClick(suggestion.id)) resetSearchField(suggestion.name)
  }
  return (
    <div className="flex flex-col gap-4">
      {/* Why: the search stays in reach while the list scrolls, under the frame's header (3.5rem) on a phone. */}
      <div className={cn('sticky z-10 -my-2 bg-background py-2', isDialog ? 'top-0' : 'top-14')}>
        <SearchToolbar state={state} events={events} searchField={searchField} />
      </div>
      {state.hasNoResults ? (
        <NoResults state={state} onClear={clear} />
      ) : (
        <>
          {state.searchCorrection && (
            <SearchCorrectionCard correction={state.searchCorrection} onSuggestionClick={onSuggestionClick} />
          )}
          <p className="text-sm text-muted-foreground">{strings.description}</p>
          <SyncToggle
            isOn={state.isSyncEnabled}
            isLoggedIn={state.isLoggedIn}
            description={strings.syncDescription}
            events={events}
          />
          <VersionGroups state={state} events={events} />
        </>
      )}
    </div>
  )
}

/*
 * Why: on a wide window the versions are a dialog over the screen they were opened from. It keeps its height while the
 * search narrows the list, so the dialog doesn't jump on each keystroke; the X, Escape and a click outside dismiss it.
 */
function BibleVersionDialog({ onClose, children }: { onClose: () => void; children: ReactNode }) {
  const { bibleVersion: strings } = useMessages()
  return (
    <RouteDialog onDismiss={onClose}>
      <DialogContent
        aria-describedby={undefined}
        className="flex h-[min(720px,90svh)] flex-col gap-0 overflow-hidden p-0 sm:max-w-xl"
        onEscapeKeyDown={(event) => {
          // Why: Radix hears Escape before the field, so a search with text is cleared instead of closing the dialog.
          const target = event.target
          if (target instanceof HTMLInputElement && target.type === 'search' && target.value) event.preventDefault()
        }}
      >
        <div className="flex items-center justify-between gap-2 px-6 pt-4 pb-2">
          <DialogTitle>{strings.title}</DialogTitle>
          <Button variant="ghost" size="icon" aria-label={strings.close} className="text-muted-foreground" onClick={onClose}>
            <X aria-hidden />
          </Button>
        </div>
        <div className="flex-1 overflow-y-auto px-6 pb-6">{children}</div>
      </DialogContent>
    </RouteDialog>
  )
}

/**
 * The Bible versions: a search by name or abbreviation, filters by download and by language, and the versions by
 * language, the selected one marked, each with its download state and the actions it allows. A screen inside the
 * app's frame, or with isDialog a dialog over the screen below on a wide window. It stays until the ViewModel pops it.
 */
export function BibleVersionContent({
  state,
  events,
  isDialog = false,
}: {
  state: BibleVersionsState | null
  events: BibleVersionEvents
  isDialog?: boolean
}) {
  const { bibleVersion: strings } = useMessages()
  const once = useOnce()
  const close = () => {
    once(() => {
      events.handleDismiss()
    })
  }
  // Why: going back from the breadcrumb sends the screen's own dismiss, which its ViewModel tracks and pops.
  useScreenLabel(strings.title, close)
  const body = <BibleVersionBody state={state} events={events} isDialog={isDialog} />
  if (isDialog) return <BibleVersionDialog onClose={close}>{body}</BibleVersionDialog>
  return (
    <>
      <FrameHeader>
        <ScreenBreadcrumb current={strings.title} />
      </FrameHeader>
      <main className="mx-auto flex w-full max-w-2xl flex-col gap-4 p-4 md:p-6">{body}</main>
    </>
  )
}
