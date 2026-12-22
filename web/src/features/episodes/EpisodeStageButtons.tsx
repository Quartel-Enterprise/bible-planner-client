import { LoaderCircle, PanelRight, Pause, Play, RectangleHorizontal, RotateCcw, RotateCw } from 'lucide-react'
import type { ComponentProps, MouseEvent, ReactNode } from 'react'

import { useMessages } from '@/i18n/I18nProvider'
import type { EpisodePlayerShortcutKey } from '@/i18n/messages'
import { cn } from '@/lib/utils'
import type { EpisodePlayerEvents } from './model'
import { ariaKey } from './playerShortcuts'
import { useShortcutKey, useShortcutText } from './useShortcutText'

/*
 * Why: a clicked button keeps the focus, and Space on it would press it again instead of playing or pausing. The stage
 * takes it, as from a click on the picture, so Up and Down change the volume after it.
 */
function releaseFocus(button: HTMLElement) {
  button.blur()
  button.closest<HTMLElement>('[data-episode-stage]')?.focus({ preventScroll: true })
}

/** A round button of the stage. shortcut is the one that does the same, whose key shows with its name under the pointer. */
export function StageIconButton({
  label,
  shortcut,
  isDisabled = false,
  className,
  onClick,
  children,
  ...rest
}: {
  label: string
  shortcut?: EpisodePlayerShortcutKey
  isDisabled?: boolean
  className?: string
  onClick: (event: MouseEvent<HTMLButtonElement>) => void
  children: ReactNode
} & Pick<ComponentProps<'button'>, 'ref' | 'aria-busy' | 'aria-expanded' | 'aria-haspopup'>) {
  const keyShown = useShortcutText(shortcut)
  const key = useShortcutKey(shortcut)
  return (
    <button
      type="button"
      aria-label={label}
      aria-keyshortcuts={key === undefined ? undefined : ariaKey(key)}
      title={keyShown === undefined ? label : `${label} (${keyShown})`}
      disabled={isDisabled}
      className={cn(
        'pointer-events-auto relative flex size-11 flex-none items-center justify-center rounded-full text-white outline-none enabled:hover:bg-white/10 focus-visible:ring-[3px] focus-visible:ring-white/60 disabled:opacity-40 [&_svg]:size-5',
        className,
      )}
      onClick={(event) => {
        if (event.detail > 0) releaseFocus(event.currentTarget)
        onClick(event)
      }}
      {...rest}
    >
      {children}
    </button>
  )
}

/** The episode's play or pause, or a spinner while it loads. */
export function PlayPauseIcon({ status }: { status: string }) {
  if (status === 'loading') return <LoaderCircle aria-hidden className="animate-spin" />
  if (status === 'playing') return <Pause aria-hidden className="fill-current" />
  return <Play aria-hidden className="fill-current" />
}

/** What a small player's one button does: play or pause, try a failed episode again, or replay one that ended. */
export function PlaybackActionIcon({ status }: { status: string }) {
  if (status === 'failed') return <RotateCw aria-hidden />
  if (status === 'ended') return <RotateCcw aria-hidden />
  return <PlayPauseIcon status={status} />
}

/** The video over the full width, or the video with the card beside it, whichever a click goes to. */
export function TheaterModeIcon({ isOn }: { isOn: boolean }) {
  return isOn ? <PanelRight aria-hidden /> : <RectangleHorizontal aria-hidden />
}

/** The previous or next episode in a dark circle, greyed while there is none, as a video app's playlist buttons. */
export function EpisodeStepButton({
  label,
  isEnabled,
  onClick,
  children,
}: {
  label: string
  isEnabled: boolean
  onClick: () => void
  children: ReactNode
}) {
  return (
    <button
      type="button"
      aria-label={label}
      disabled={!isEnabled}
      className="flex size-12 items-center justify-center rounded-full bg-episode-stage/45 text-white outline-none enabled:hover:bg-episode-stage/65 focus-visible:ring-[3px] focus-visible:ring-white/60 disabled:opacity-40 [&_svg]:size-6 [&_svg]:fill-current"
      onClick={(event) => {
        if (event.detail > 0) releaseFocus(event.currentTarget)
        onClick()
      }}
    >
      {children}
    </button>
  )
}

/** Autoplay as a video app's switch over the stage: a track whose knob plays while it is on. */
export function AutoPlaySwitch({
  isOn,
  className,
  onToggle,
}: {
  isOn: boolean
  className?: string
  onToggle: () => void
}) {
  const { episodePlayer: strings } = useMessages()
  return (
    <button
      type="button"
      role="switch"
      aria-checked={isOn}
      aria-label={strings.autoplay}
      title={strings.autoplay}
      className={cn(
        'pointer-events-auto relative flex size-11 flex-none items-center justify-center rounded-full outline-none focus-visible:ring-[3px] focus-visible:ring-white/60',
        className,
      )}
      onClick={(event) => {
        if (event.detail > 0) releaseFocus(event.currentTarget)
        onToggle()
      }}
    >
      <span aria-hidden className={cn('h-4 w-10 rounded-full', isOn ? 'bg-white/55' : 'bg-white/30')} />
      <span
        aria-hidden
        className={cn(
          'absolute top-1/2 flex size-6 -translate-y-1/2 items-center justify-center rounded-full transition-[left] duration-200 [&_svg]:size-3.5 [&_svg]:fill-current',
          isOn ? 'left-[18px] bg-white text-black' : 'left-0.5 bg-neutral-600 text-white',
        )}
      >
        {isOn ? <Play /> : <Pause />}
      </span>
    </button>
  )
}

export function LargePlayPauseButton({ status, events }: { status: string; events: EpisodePlayerEvents }) {
  const { episodePlayer: strings } = useMessages()
  const isPlaying = status === 'playing'
  return (
    <button
      type="button"
      aria-label={isPlaying ? strings.pause : strings.play}
      aria-busy={status === 'loading'}
      className="flex size-18 items-center justify-center rounded-full bg-episode-stage/60 text-white outline-none hover:bg-episode-stage/75 focus-visible:ring-[3px] focus-visible:ring-white/60 [&_svg]:size-8"
      onClick={(event) => {
        if (event.detail > 0) releaseFocus(event.currentTarget)
        events.handlePlayPauseClick()
      }}
    >
      <PlayPauseIcon status={status} />
    </button>
  )
}
