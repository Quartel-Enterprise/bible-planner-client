import { ChevronLeft } from 'lucide-react'
import { Dialog as DialogPrimitive } from 'radix-ui'
import { useEffect, useRef, type RefObject } from 'react'

import { useMessages } from '@/i18n/I18nProvider'
import { cn } from '@/lib/utils'
import { useIsTopScreen } from '@/navigation/screenVisibility'
import { EpisodeSheetContent } from './EpisodePlayerSheets'
import type { EpisodePlayer, EpisodePlayerEvents, EpisodePlayerSheetKey } from './model'
import { useSheetTitle } from './useSheetTitle'

/**
 * The gear's settings over the video, above the end of its bar, with a way back from a choice to them. It is drawn
 * inside the stage rather than over the page, so it stays with the video at every width and shows in its full screen.
 * Escape, the gear or a press anywhere else closes it.
 */
export function EpisodeStagePanel({
  sheet,
  player,
  events,
  settingsRef,
  isFocusReturned,
}: {
  sheet: EpisodePlayerSheetKey
  player: EpisodePlayer
  events: EpisodePlayerEvents
  settingsRef: RefObject<HTMLButtonElement | null>
  /** Whether the keyboard opened it, so closing it gives the gear its focus back. */
  isFocusReturned: () => boolean
}) {
  const { episodePlayer: strings } = useMessages()
  const isTop = useIsTopScreen()
  const title = useSheetTitle(sheet)
  const contentRef = useRef<HTMLDivElement>(null)
  const isLeftForOutside = useRef(false)
  // Why: a choice replaces the row that opened it, which takes the focus away with it, so the panel takes it back.
  useEffect(() => {
    contentRef.current?.focus({ preventScroll: true })
  }, [sheet])
  return (
    <DialogPrimitive.Root
      open={isTop}
      modal={false}
      onOpenChange={(isOpen) => {
        if (!isOpen) events.handleSheetDismiss()
      }}
    >
      <DialogPrimitive.Content
        ref={contentRef}
        aria-describedby={undefined}
        data-theme="dark"
        className="absolute right-3 bottom-17 z-10 flex max-h-[calc(100%-5rem)] w-80 max-w-[calc(100%-1.5rem)] cursor-default flex-col overflow-hidden rounded-xl bg-episode-stage text-foreground shadow-lg outline-none animate-in fade-in duration-150 @max-[34rem]:right-2 @max-[34rem]:bottom-13 @max-[34rem]:max-h-[calc(100%-3.75rem)] @max-[26rem]:left-2 @max-[26rem]:w-auto @max-[26rem]:max-w-none"
        onOpenAutoFocus={(event) => {
          event.preventDefault()
          contentRef.current?.focus({ preventScroll: true })
        }}
        onCloseAutoFocus={(event) => {
          event.preventDefault()
          // Why: a press or a Tab somewhere else already chose where the focus goes.
          if (isFocusReturned() && !isLeftForOutside.current) settingsRef.current?.focus()
        }}
        onInteractOutside={(event) => {
          // Why: the gear closes it by its own click, which would open it again after this press closed it.
          if (event.target instanceof Node && settingsRef.current?.contains(event.target)) event.preventDefault()
          else isLeftForOutside.current = true
        }}
        onContextMenu={(event) => {
          event.stopPropagation()
        }}
      >
        <div className="flex flex-none items-center gap-1 border-b border-white/15 p-1.5">
          {sheet !== 'settings' && (
            <button
              type="button"
              aria-label={strings.backToSettings}
              title={strings.backToSettings}
              className="flex size-8 flex-none items-center justify-center rounded-full outline-none hover:bg-white/10 focus-visible:ring-[3px] focus-visible:ring-white/60"
              onClick={() => {
                events.handleSheetOpen('settings')
              }}
            >
              <ChevronLeft aria-hidden className="size-5" />
            </button>
          )}
          <DialogPrimitive.Title className={cn('py-1.5 text-sm font-semibold', sheet === 'settings' && 'pl-2.5')}>
            {title}
          </DialogPrimitive.Title>
        </div>
        <div className={cn('flex min-h-0 flex-col gap-6 overflow-y-auto', sheet === 'settings' ? 'p-1.5' : 'p-3.5')}>
          <EpisodeSheetContent sheet={sheet} player={player} events={events} isInStage />
        </div>
      </DialogPrimitive.Content>
    </DialogPrimitive.Root>
  )
}
