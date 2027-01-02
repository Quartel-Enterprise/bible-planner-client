import { DialogCloseButton } from '@/components/DialogCloseButton'
import { Button } from '@/components/ui/button'
import { Dialog, DialogContent, DialogDescription, DialogHeader, DialogTitle } from '@/components/ui/dialog'
import { Kbd } from '@/components/ui/kbd'
import { useMessages } from '@/i18n/I18nProvider'
import type { EpisodePlayerShortcutKey } from '@/i18n/messages'
import { pressedKey } from '@/lib/playerKeys'
import { cn } from '@/lib/utils'
import { useIsTopScreen } from '@/navigation/screenVisibility'
import type { EpisodePlayerEvents, EpisodePlayerShortcut, EpisodePlayerShortcutEdit } from './model'
import { keyCaps, keyText, shortcutCaps, type KeyCaps } from './playerShortcuts'
import { EDIT_ACTIONS, useNewShortcutKey } from './useNewShortcutKey'

function KeyCapsText({ caps, spoken }: KeyCaps) {
  return (
    <span className="flex items-center gap-1">
      {spoken !== null && <span className="sr-only">{spoken}</span>}
      <span aria-hidden={spoken !== null} className="flex items-center gap-1">
        {caps.map((cap) => (
          <Kbd key={cap}>{cap}</Kbd>
        ))}
      </span>
    </span>
  )
}

/** A key of the list, or an empty slot, that a click changes. */
function EditableKey({
  shortcut,
  slot,
  isWaiting,
  events,
}: {
  shortcut: EpisodePlayerShortcut
  slot: string | null
  /** The next key pressed takes its place. */
  isWaiting: boolean
  events: EpisodePlayerEvents
}) {
  const { episodePlayer: strings } = useMessages()
  const name = strings.shortcutNames[shortcut.shortcut as EpisodePlayerShortcutKey]
  const text = slot === null ? strings.shortcutEdit.noKey : keyText(slot, strings)
  // Why: one button through the change, so it keeps the focus that the keys and Tab start from.
  return (
    <button
      type="button"
      aria-label={isWaiting ? `${name}: ${strings.shortcutEdit.pressKey}` : strings.shortcutEdit.change(name, text)}
      title={isWaiting ? undefined : strings.shortcutEdit.change(name, text)}
      className={cn(
        'flex min-h-8 min-w-8 cursor-pointer items-center justify-center rounded-md px-1 outline-none hover:bg-accent focus-visible:ring-[3px] focus-visible:ring-ring/50',
        isWaiting && 'border border-primary px-2 font-medium text-primary',
      )}
      onClick={() => {
        if (!isWaiting) events.handleShortcutKeyClick(shortcut.shortcut, slot)
      }}
    >
      {isWaiting ? (
        strings.shortcutEdit.pressKey
      ) : slot === null ? (
        strings.shortcutEdit.noKey
      ) : (
        <KeyCapsText {...keyCaps(slot, strings)} />
      )}
    </button>
  )
}

/** Why the last key wasn't taken, and the way out of the change without a key. */
function EditMessage({ edit, events }: { edit: EpisodePlayerShortcutEdit; events: EpisodePlayerEvents }) {
  const { episodePlayer: strings } = useMessages()
  const key = edit.refusedKey == null ? '' : keyText(edit.refusedKey, strings)
  const isConflict = edit.refusal === 'conflict'
  const message = isConflict
    ? strings.shortcutEdit.conflict(key, strings.shortcutNames[edit.conflictingShortcut as EpisodePlayerShortcutKey])
    : edit.refusal === 'reserved'
      ? strings.shortcutEdit.reserved(key)
      : edit.refusal === 'unsupported'
        ? strings.shortcutEdit.unsupported
        : null
  return (
    <dd className="flex basis-full flex-wrap items-center justify-end gap-2">
      <p role="status" className="flex-1 text-xs text-destructive">
        {message}
      </p>
      <div {...{ [EDIT_ACTIONS]: '' }} className="flex gap-2">
        <Button
          size="sm"
          variant="ghost"
          onClick={() => {
            events.handleShortcutEditCancelClick()
          }}
        >
          {strings.cancel}
        </Button>
        {isConflict && (
          <Button
            size="sm"
            onClick={() => {
              events.handleShortcutReplaceClick()
            }}
          >
            {strings.shortcutEdit.replace}
          </Button>
        )}
      </div>
    </dd>
  )
}

function ShortcutRow({
  shortcut,
  edit,
  events,
}: {
  shortcut: EpisodePlayerShortcut
  edit: EpisodePlayerShortcutEdit | null
  events: EpisodePlayerEvents
}) {
  const { episodePlayer: strings } = useMessages()
  const slots = [...shortcut.keys, ...Array.from({ length: shortcut.emptySlotCount }, () => null)]
  const waiting = edit === null ? -1 : slots.indexOf(edit.key ?? null)
  const keys = shortcut.isEditable
    ? slots.map((slot, index) => (
        <EditableKey key={index} shortcut={shortcut} slot={slot} isWaiting={index === waiting} events={events} />
      ))
    : shortcutCaps(shortcut, strings).map((caps) => (
        <span key={caps.caps.join()} className="px-1">
          <KeyCapsText {...caps} />
        </span>
      ))
  return (
    <div className="flex min-h-9 flex-wrap items-center justify-between gap-x-4 gap-y-1 border-b py-1 last:border-b-0">
      <dt className="text-sm">{strings.shortcutNames[shortcut.shortcut as EpisodePlayerShortcutKey]}</dt>
      <dd className="flex flex-none items-center gap-1.5 text-xs text-muted-foreground">
        {keys.map((key, index) => (
          <span key={index} className="flex items-center gap-1.5">
            {index > 0 && strings.keyOr}
            {key}
          </span>
        ))}
      </dd>
      {edit !== null && <EditMessage edit={edit} events={events} />}
    </div>
  )
}

/**
 * The list of the player's keys, which "?", the settings and the stage's menu open: only the ones that work in the layout
 * on screen. A click on a key changes it to the next one pressed.
 * It shows over the video in the browser's full screen, which draws nothing outside the stage.
 */
export function EpisodeShortcutsDialog({
  shortcuts,
  edit,
  isAnyChanged,
  isFullScreen,
  events,
}: {
  shortcuts: readonly EpisodePlayerShortcut[]
  /** The key being changed; null while none is. */
  edit: EpisodePlayerShortcutEdit | null
  isAnyChanged: boolean
  isFullScreen: boolean
  events: EpisodePlayerEvents
}) {
  const onDismiss = () => {
    events.handleSheetDismiss()
  }
  useNewShortcutKey(edit, events)
  const { episodePlayer: strings } = useMessages()
  const isTop = useIsTopScreen()
  const groups = [
    { title: strings.shortcutGroups.playback, rows: shortcuts.filter(({ group }) => group === 'playback') },
    { title: strings.shortcutGroups.picture_and_sound, rows: shortcuts.filter(({ group }) => group !== 'playback') },
  ]
  const hasVolume = shortcuts.some(({ shortcut }) => shortcut === 'volume_up')
  return (
    <Dialog
      open={isTop}
      onOpenChange={(isOpen) => {
        if (!isOpen) onDismiss()
      }}
    >
      <DialogContent
        container={isFullScreen ? document.fullscreenElement : undefined}
        className="max-h-[calc(100svh-2rem)] grid-rows-[auto_minmax(0,1fr)] text-foreground sm:max-w-3xl"
        onKeyDown={(event) => {
          // Why: the key that opens the list closes it again.
          const key = pressedKey(event.nativeEvent)
          const isListKey = shortcuts.some(({ shortcut, keys }) => shortcut === 'shortcuts_list' && key && keys.includes(key))
          if (!isListKey || event.repeat) return
          event.preventDefault()
          onDismiss()
        }}
      >
        <DialogHeader className="pr-8 text-left">
          <DialogTitle>{strings.shortcuts}</DialogTitle>
          <DialogDescription>{strings.shortcutsHint}</DialogDescription>
          <DialogCloseButton className="absolute top-3 right-3" onClick={onDismiss} />
        </DialogHeader>
        <div className="grid content-start gap-x-10 gap-y-5 overflow-y-auto sm:grid-cols-2">
          {groups.map(({ title, rows }) => (
            <section key={title} className="flex flex-col gap-1">
              <h3 className="text-xs font-semibold text-muted-foreground">{title}</h3>
              <dl>
                {rows.map((row) => (
                  <ShortcutRow
                    key={row.shortcut}
                    shortcut={row}
                    edit={edit?.shortcut === row.shortcut ? edit : null}
                    events={events}
                  />
                ))}
              </dl>
            </section>
          ))}
          {hasVolume && !isFullScreen && (
            <p className="text-xs text-muted-foreground sm:col-span-2">{strings.shortcutsVolumeNote}</p>
          )}
          <Button
            variant="outline"
            size="sm"
            className="justify-self-start sm:col-span-2"
            disabled={!isAnyChanged}
            onClick={() => {
              events.handleShortcutsRestoreClick()
            }}
          >
            {strings.shortcutEdit.restore}
          </Button>
        </div>
      </DialogContent>
    </Dialog>
  )
}
