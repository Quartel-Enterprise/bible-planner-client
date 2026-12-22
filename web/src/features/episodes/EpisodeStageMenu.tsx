import {
  AudioLines,
  BookOpen,
  Captions,
  CaptionsOff,
  Check,
  ChevronDown,
  Clock,
  Keyboard,
  Link,
  Maximize,
  Minimize,
  TextQuote,
} from 'lucide-react'
import { useState, type ReactNode } from 'react'

import { useRootSnackbar } from '@/components/RootSnackbar'
import {
  ContextMenu,
  ContextMenuContent,
  ContextMenuGroup,
  ContextMenuItem,
  ContextMenuLabel,
  ContextMenuSeparator,
  ContextMenuShortcut,
  ContextMenuTrigger,
} from '@/components/ui/context-menu'
import { useMessages } from '@/i18n/I18nProvider'
import type { EpisodePlayerShortcutKey } from '@/i18n/messages'
import { copyText } from '@/lib/links'
import { TheaterModeIcon } from './EpisodeStageButtons'
import { exitFullScreen } from './fullScreen'
import type { EpisodePlayer, EpisodePlayerEvents } from './model'
import { chaptersText, clock } from './playerFormat'
import type { StageActions } from './stageActions'
import { useShortcutText } from './useShortcutText'

/** The key that does what the item does; nothing once another shortcut took it. */
function ShortcutKeyText({ shortcut }: { shortcut: EpisodePlayerShortcutKey }) {
  const text = useShortcutText(shortcut)
  return text === undefined ? null : <ContextMenuShortcut>{text}</ContextMenuShortcut>
}

/**
 * The right-click menu of the stage (board desktopMenu): copying the episode's link, as it is or at this moment, then the
 * player's commands with their keys, then the episode's. Outside the stage the browser keeps its own menu.
 */
export function EpisodeStageMenu({
  player,
  events,
  actions,
  children,
  onOpenChange,
}: {
  player: EpisodePlayer
  events: EpisodePlayerEvents
  actions: StageActions
  children: ReactNode
  onOpenChange: (isOpen: boolean) => void
}) {
  const { episodePlayer: strings, episodes } = useMessages()
  const { theater } = actions
  const firstChapter = player.firstChapter
  const reference = firstChapter == null ? null : chaptersText(player.bookName, firstChapter, firstChapter, strings)
  const showMessage = useRootSnackbar()
  // Why: the moment the menu opened on, so its label and the link it copies don't move on while the person reads it.
  const [moment, setMoment] = useState<{ link: string; seconds: number } | null>(null)
  // Why: the menu closes as it copies, so the snackbar says whether the link reached the clipboard.
  const copyLink = (link: string, hasStartTime: boolean) => {
    void copyText(link).then((isDone) => {
      showMessage(isDone ? strings.linkCopied : strings.linkCopyFailed)
      if (isDone) events.handleLinkShare(player.episodeNumber, 'copy', 'context_menu', hasStartTime)
    })
  }
  return (
    <ContextMenu
      onOpenChange={(isOpen) => {
        const link = player.shareLinkAtPosition
        setMoment(isOpen && link != null ? { link, seconds: player.positionSeconds } : null)
        onOpenChange(isOpen)
      }}
    >
      <ContextMenuTrigger asChild>{children}</ContextMenuTrigger>
      {/* Why: in the full screen only the stage is drawn, so the menu opens inside it. */}
      <ContextMenuContent
        className="w-64"
        container={actions.fullScreen.isFullScreen ? document.fullscreenElement : undefined}
      >
        <ContextMenuGroup>
          <ContextMenuLabel className="sr-only">{strings.linkActions}</ContextMenuLabel>
          <ContextMenuItem
            onSelect={() => {
              copyLink(player.shareLink, false)
            }}
          >
            <Link aria-hidden />
            {strings.copyLink}
          </ContextMenuItem>
          {moment !== null && (
            <ContextMenuItem
              onSelect={() => {
                copyLink(moment.link, true)
              }}
            >
              <Clock aria-hidden />
              {strings.copyLinkAt(clock(moment.seconds))}
            </ContextMenuItem>
          )}
        </ContextMenuGroup>
        <ContextMenuSeparator />
        <ContextMenuGroup>
          <ContextMenuLabel className="sr-only">{strings.controlsShortcuts}</ContextMenuLabel>
          <ContextMenuItem
            onSelect={() => {
              exitFullScreen()
              actions.onMinimize()
            }}
          >
            <ChevronDown aria-hidden />
            {strings.minimize}
            <ShortcutKeyText shortcut="minimize" />
          </ContextMenuItem>
          {actions.fullScreen.isSupported && (
            <ContextMenuItem onSelect={actions.fullScreen.toggle}>
              {actions.fullScreen.isFullScreen ? <Minimize aria-hidden /> : <Maximize aria-hidden />}
              {actions.fullScreen.isFullScreen ? strings.exitFullScreen : strings.fullScreen}
              <ShortcutKeyText shortcut="full_screen" />
            </ContextMenuItem>
          )}
          {theater !== null && (
            <ContextMenuItem onSelect={theater.toggle}>
              <TheaterModeIcon isOn={theater.isOn} />
              {theater.isOn ? strings.exitTheaterMode : strings.theaterMode}
              <ShortcutKeyText shortcut="theater_mode" />
            </ContextMenuItem>
          )}
          <ContextMenuItem
            onSelect={() => {
              events.handleAudioOnlyToggle(!player.isAudioOnly)
            }}
          >
            <AudioLines aria-hidden />
            {strings.audioOnly}
            {player.isAudioOnly && (
              <ContextMenuShortcut>
                <Check aria-hidden className="size-4" />
              </ContextMenuShortcut>
            )}
          </ContextMenuItem>
          <ContextMenuItem
            onSelect={() => {
              events.handleSubtitlesToggle(!player.isSubtitlesEnabled)
            }}
          >
            {player.isSubtitlesEnabled ? <CaptionsOff aria-hidden /> : <Captions aria-hidden />}
            {player.isSubtitlesEnabled ? strings.hideSubtitles : strings.showSubtitles}
            <ShortcutKeyText shortcut="subtitles" />
          </ContextMenuItem>
          <ContextMenuItem
            onSelect={() => {
              exitFullScreen()
              if (player.isTranscriptOpen) events.handleTranscriptClose()
              else events.handleTranscriptOpen()
            }}
          >
            <TextQuote aria-hidden />
            {player.isTranscriptOpen ? strings.closeTranscript : strings.openTranscript}
            <ShortcutKeyText shortcut="transcript" />
          </ContextMenuItem>
          <ContextMenuItem
            onSelect={() => {
              events.handleSheetOpen('shortcuts')
            }}
          >
            <Keyboard aria-hidden />
            {strings.shortcuts}
            <ShortcutKeyText shortcut="shortcuts_list" />
          </ContextMenuItem>
        </ContextMenuGroup>
        <ContextMenuSeparator />
        <ContextMenuGroup>
          <ContextMenuLabel className="sr-only">{strings.episodeActions}</ContextMenuLabel>
          <ContextMenuItem
            onSelect={() => {
              events.handleFinishedToggle(player.episodeNumber, !player.isFinished)
            }}
          >
            <Check aria-hidden />
            {player.isFinished ? episodes.markNotListened : episodes.markListened}
          </ContextMenuItem>
          {reference !== null && (
            <ContextMenuItem
              onSelect={() => {
                exitFullScreen()
                events.handleReferenceClick(reference)
              }}
            >
              <BookOpen aria-hidden />
              {strings.openReference(reference)}
            </ContextMenuItem>
          )}
        </ContextMenuGroup>
      </ContextMenuContent>
    </ContextMenu>
  )
}
