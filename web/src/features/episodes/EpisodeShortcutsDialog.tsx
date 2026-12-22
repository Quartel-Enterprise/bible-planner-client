import { DialogCloseButton } from '@/components/DialogCloseButton'
import { Dialog, DialogContent, DialogHeader, DialogTitle } from '@/components/ui/dialog'
import { Kbd } from '@/components/ui/kbd'
import { useMessages } from '@/i18n/I18nProvider'
import type { EpisodePlayerMessages, EpisodePlayerShortcutKey } from '@/i18n/messages'
import { useIsTopScreen } from '@/navigation/screenVisibility'
import type { EpisodePlayerShortcut } from './model'
import { pressedKey, shortcutCaps, type KeyCaps } from './playerShortcuts'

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

function ShortcutRow({ shortcut, strings }: { shortcut: EpisodePlayerShortcut; strings: EpisodePlayerMessages }) {
  return (
    <div className="flex min-h-9 items-center justify-between gap-4 border-b py-1.5 last:border-b-0">
      <dt className="text-sm">{strings.shortcutNames[shortcut.shortcut as EpisodePlayerShortcutKey]}</dt>
      <dd className="flex flex-none items-center gap-1.5 text-xs text-muted-foreground">
        {shortcutCaps(shortcut, strings).map((keys, index) => (
          <span key={keys.caps.join()} className="flex items-center gap-1.5">
            {index > 0 && strings.keyOr}
            <KeyCapsText {...keys} />
          </span>
        ))}
      </dd>
    </div>
  )
}

/**
 * The list of the player's keys, which "?" and the stage's menu open: only the ones that work in the layout on screen.
 * It shows over the video in the browser's full screen, which draws nothing outside the stage.
 */
export function EpisodeShortcutsDialog({
  shortcuts,
  isFullScreen,
  onDismiss,
}: {
  shortcuts: readonly EpisodePlayerShortcut[]
  isFullScreen: boolean
  onDismiss: () => void
}) {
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
        aria-describedby={undefined}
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
          <DialogCloseButton className="absolute top-3 right-3" onClick={onDismiss} />
        </DialogHeader>
        <div className="grid content-start gap-x-10 gap-y-5 overflow-y-auto sm:grid-cols-2">
          {groups.map(({ title, rows }) => (
            <section key={title} className="flex flex-col gap-1">
              <h3 className="text-xs font-semibold text-muted-foreground">{title}</h3>
              <dl>
                {rows.map((row) => (
                  <ShortcutRow key={row.shortcut} shortcut={row} strings={strings} />
                ))}
              </dl>
            </section>
          ))}
          {hasVolume && !isFullScreen && (
            <p className="text-xs text-muted-foreground sm:col-span-2">{strings.shortcutsVolumeNote}</p>
          )}
        </div>
      </DialogContent>
    </Dialog>
  )
}
