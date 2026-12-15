import {
  Captions,
  Gauge,
  Globe,
  LoaderCircle,
  Lock,
  MoonStar,
  Pause,
  Play,
  RotateCcw,
  RotateCw,
  type LucideIcon,
} from 'lucide-react'
import type { ReactNode } from 'react'

import { SeekSlider } from '@/components/SeekSlider'
import { SegmentedSwitch } from '@/components/SegmentedSwitch'
import { Button } from '@/components/ui/button'
import { useMessages } from '@/i18n/I18nProvider'
import type { EpisodeNext, EpisodePlayer, EpisodePlayerEvents, EpisodePlayerSheetKey } from './model'
import { canSkip, clock, headingDetails, nextDetails } from './playerFormat'
import { useLanguageName, useSpeedText } from './usePlayerText'

/** Until the watch page ships, the Video | Podcast switch flips "audio only" (Podcast turns it on). */
export function EpisodeModeToggle({ isAudioOnly, events }: { isAudioOnly: boolean; events: EpisodePlayerEvents }) {
  const { episodePlayer: strings } = useMessages()
  return (
    <SegmentedSwitch
      label={strings.mode}
      value={isAudioOnly ? 'podcast' : 'video'}
      options={[
        { value: 'video', label: strings.modeVideo },
        { value: 'podcast', label: strings.modePodcast },
      ]}
      onChange={(value) => {
        events.handleAudioOnlyToggle(value === 'podcast')
      }}
    />
  )
}

/** The episode's title, the chapters it covers and where it stands in the series. */
export function EpisodeHeading({ player }: { player: EpisodePlayer }) {
  const { episodePlayer: strings } = useMessages()
  return (
    <div className="flex flex-col gap-1">
      <h2 className="line-clamp-2 font-serif text-2xl leading-8 font-semibold">{player.title}</h2>
      <p className="text-sm text-muted-foreground">{headingDetails(player, strings)}</p>
    </div>
  )
}

/** The position in the episode, in whole seconds; a drag belongs to the episode it began on. */
export function EpisodeProgressSlider({ player, events }: { player: EpisodePlayer; events: EpisodePlayerEvents }) {
  const { episodePlayer: strings } = useMessages()
  const duration = Math.max(Math.round(player.durationSeconds), 1)
  const remaining = (shown: number) => clock(player.durationSeconds - shown)
  return (
    <SeekSlider
      label={strings.position}
      value={Math.min(Math.round(player.positionSeconds), duration)}
      max={duration}
      isDisabled={player.status === 'failed' || player.durationSeconds <= 0}
      resetKey={String(player.episodeNumber)}
      valueText={(shown) => strings.positionValue(clock(shown), remaining(shown))}
      onSeek={(seconds) => {
        events.handleSeek(seconds)
      }}
    >
      {(shown) => (
        <div aria-hidden className="flex justify-between text-xs text-muted-foreground tabular-nums">
          <span>{clock(shown)}</span>
          <span>{strings.remaining(remaining(shown))}</span>
        </div>
      )}
    </SeekSlider>
  )
}

function SkipButton({
  label,
  isDisabled,
  onClick,
  children,
}: {
  label: string
  isDisabled: boolean
  onClick: () => void
  children: ReactNode
}) {
  return (
    <Button
      variant="ghost"
      size="icon"
      aria-label={label}
      disabled={isDisabled}
      className="size-13 rounded-full text-primary [&_svg:not([class*='size-'])]:size-7"
      onClick={onClick}
    >
      {children}
    </Button>
  )
}

/** Back 15 seconds, play or pause, forward 15 seconds. */
export function EpisodePlaybackButtons({ status, events }: { status: string; events: EpisodePlayerEvents }) {
  const { episodePlayer: strings } = useMessages()
  const isPlaying = status === 'playing'
  const isSkippable = canSkip(status)
  return (
    <div className="flex items-center justify-center gap-7">
      <SkipButton
        label={strings.skipBackward}
        isDisabled={!isSkippable}
        onClick={() => {
          events.handleSkipBackwardClick()
        }}
      >
        <RotateCcw aria-hidden />
      </SkipButton>
      <Button
        size="icon"
        aria-label={isPlaying ? strings.pause : strings.play}
        aria-busy={status === 'loading'}
        className="size-17 rounded-full [&_svg:not([class*='size-'])]:size-7"
        onClick={() => {
          events.handlePlayPauseClick()
        }}
      >
        {status === 'loading' ? (
          <LoaderCircle aria-hidden className="animate-spin" />
        ) : isPlaying ? (
          <Pause aria-hidden className="fill-current" />
        ) : (
          <Play aria-hidden className="fill-current" />
        )}
      </Button>
      <SkipButton
        label={strings.skipForward}
        isDisabled={!isSkippable}
        onClick={() => {
          events.handleSkipForwardClick()
        }}
      >
        <RotateCw aria-hidden />
      </SkipButton>
    </div>
  )
}

function SheetButton({
  icon: Icon,
  text,
  label,
  onClick,
}: {
  icon: LucideIcon
  text: string
  label: string
  onClick: () => void
}) {
  return (
    <Button
      variant="ghost"
      aria-label={label}
      aria-haspopup="dialog"
      className="h-auto min-h-11 min-w-0 flex-1 flex-col gap-1 px-1 py-1.5 text-primary [&_svg:not([class*='size-'])]:size-5"
      onClick={onClick}
    >
      <Icon aria-hidden />
      <span className="max-w-full truncate text-xs tabular-nums">{text}</span>
    </Button>
  )
}

/** Speed, subtitles, audio language and sleep timer, each opening its sheet; the buttons say what each is set to. */
export function EpisodeSecondaryActions({ player, events }: { player: EpisodePlayer; events: EpisodePlayerEvents }) {
  const { episodePlayer: strings } = useMessages()
  const speedText = useSpeedText()
  const languageName = useLanguageName()
  const open = (sheet: EpisodePlayerSheetKey) => () => {
    events.handleSheetOpen(sheet)
  }
  const speed = speedText(player.speed)
  const language = languageName(player.language)
  const remaining = player.sleepTimerRemainingSeconds
  const sleepText = remaining == null ? strings.sleepTimer : clock(remaining)
  return (
    <div className="flex gap-1">
      <SheetButton icon={Gauge} text={speed} label={`${strings.speed}, ${speed}`} onClick={open('speed')} />
      <SheetButton icon={Captions} text={strings.subtitles} label={strings.subtitles} onClick={open('subtitles')} />
      <SheetButton
        icon={Globe}
        text={language}
        label={`${strings.audioLanguage}, ${language}`}
        onClick={open('audio_language')}
      />
      <SheetButton
        icon={MoonStar}
        text={sleepText}
        label={remaining == null ? strings.sleepTimer : `${strings.sleepTimer}, ${sleepText}`}
        onClick={open('sleep_timer')}
      />
    </div>
  )
}

/** The next episode of the series: a click plays it, or opens the paywall when it's Pro. */
export function EpisodeNextCard({
  next,
  bookName,
  events,
}: {
  next: EpisodeNext
  bookName: string
  events: EpisodePlayerEvents
}) {
  const { episodePlayer: strings, episodes } = useMessages()
  return (
    <section className="flex flex-col gap-2">
      <h2 className="font-semibold">{strings.upNext}</h2>
      <button
        type="button"
        className="flex items-center gap-3.5 rounded-xl border bg-card p-4 text-left text-card-foreground outline-none hover:bg-accent/50 focus-visible:ring-[3px] focus-visible:ring-ring/50"
        onClick={() => {
          events.handleNextEpisodeClick()
        }}
      >
        <span className="text-sm font-semibold text-primary">{episodes.episodeNumber(next.number)}</span>
        <span className="flex min-w-0 flex-1 flex-col gap-0.5">
          <span className="truncate font-semibold">{next.title}</span>
          <span className="text-xs text-muted-foreground">{nextDetails(next, bookName, strings, episodes)}</span>
        </span>
        {next.isLocked && (
          <>
            <Lock aria-hidden className="size-4 text-muted-foreground" />
            <span className="sr-only">{episodes.statePro}</span>
          </>
        )}
      </button>
    </section>
  )
}
