import {
  AudioLines,
  ChevronFirst,
  ChevronLast,
  Highlighter,
  ListEnd,
  LoaderCircle,
  Lock,
  Pause,
  Play,
  SkipBack,
  SkipForward,
} from 'lucide-react'
import { useEffect, useId, useRef, useState, type ReactNode } from 'react'

import { LoadingState } from '@/components/LoadingState'
import { SegmentedSwitch } from '@/components/SegmentedSwitch'
import { SheetDialog } from '@/components/SheetDialog'
import { SwitchCard } from '@/components/SwitchCard'
import { Button } from '@/components/ui/button'
import { useLocale, useMessages } from '@/i18n/I18nProvider'
import type { BookNames } from '@/lib/format'
import { useOnce } from '@/lib/useOnce'
import { chapterKey, chapterTitle } from '@/features/read/format'
import { displayFont, loadReaderFont, readerFontFamily } from '@/features/read/readerFonts'
import {
  isSleepTimerOption,
  sameChapter,
  splitAtWord,
  unavailableActionText,
  unavailableKey,
  verseReference,
} from './format'
import type { ListeningPlayer, ListeningPlayerEvents, ListeningPlayerState } from './model'

/** The steps of the position slider, fine enough to land on any verse of the longest chapter. */
const SLIDER_STEPS = 1000

/** How long after the pointer lets go of the slider a drag that committed no change lets go of its value. */
const RELEASE_DELAY_MS = 300

/** The verse being read, its word marked while the narration reads it, or why the chapter can't play. */
function NowReading({
  state,
  player,
  bookNames,
  events,
}: {
  state: ListeningPlayerState
  player: ListeningPlayer
  bookNames: BookNames
  events: ListeningPlayerEvents
}) {
  const { listening: strings, read } = useMessages()
  const unavailable = unavailableKey(player.status)
  if (unavailable) {
    const copy = strings.unavailable[unavailable]
    const actionText = unavailableActionText(unavailable, strings)
    return (
      <div role="status" className="flex flex-col items-start gap-2 rounded-2xl bg-muted/60 px-4 py-3.5">
        <p className="text-sm font-semibold">{copy.title(player.versionAbbreviation)}</p>
        <p className="text-sm text-muted-foreground">{copy.body}</p>
        {actionText && (
          <Button
            variant="outline"
            size="sm"
            onClick={() => {
              events.handleUnavailableActionClick()
            }}
          >
            {actionText}
          </Button>
        )}
      </div>
    )
  }
  if (player.status === 'next_locked') {
    return (
      <div className="flex flex-col items-start gap-2 rounded-2xl bg-muted/60 px-4 py-3.5">
        <p className="text-sm font-semibold">
          {strings.lockedSheet(chapterTitle(player.lockedChapter ?? player.chapter, bookNames, read))}
        </p>
        <p className="text-sm text-muted-foreground">{strings.lockedBody}</p>
        <Button
          variant="outline"
          size="sm"
          onClick={() => {
            events.handleUnlockClick()
          }}
        >
          <Lock aria-hidden />
          {strings.unlock}
        </Button>
      </div>
    )
  }
  const text = player.verseText
  // Why: without word timings nothing marks the words, so the verse shows plain.
  const parts =
    state.isWordHighlightEnabled && player.hasWordTimings && player.wordTarget === 'verse' && text
      ? splitAtWord(text, player.wordStart, player.wordEnd)
      : null
  return (
    <div className="flex flex-col gap-1.5 rounded-2xl bg-primary/[0.06] px-4 py-3.5 dark:bg-primary/[0.08]">
      <p className="text-xs font-semibold text-primary">
        {player.status === 'preparing' ? strings.preparing : `${strings.beingRead} · ${verseReference(player, bookNames, strings, read)}`}
      </p>
      {text && (
        <p className="text-lg leading-relaxed" style={{ fontFamily: readerFontFamily(displayFont) }}>
          {parts ? (
            <>
              {parts[0]}
              <mark className="rounded-sm bg-primary/20 text-foreground">{parts[1]}</mark>
              {parts[2]}
            </>
          ) : (
            text
          )}
        </p>
      )}
    </div>
  )
}

/*
 * Why: the position follows the playback, except while the person drags it: the drag keeps its value, and the seek is
 * sent once it is let go, so playback doesn't pull the thumb back mid-drag nor seek on every step.
 */
function PositionSlider({ player, events }: { player: ListeningPlayer; events: ListeningPlayerEvents }) {
  const { listening: strings } = useMessages()
  const inputId = useId()
  const inputRef = useRef<HTMLInputElement>(null)
  const [dragged, setDragged] = useState<number | null>(null)
  const eventsRef = useRef(events)
  useEffect(() => {
    eventsRef.current = events
  })
  useEffect(() => {
    const input = inputRef.current
    if (!input) return
    const onRelease = () => {
      eventsRef.current.handleSeek(Number(input.value) / SLIDER_STEPS)
      setDragged(null)
    }
    input.addEventListener('change', onRelease)
    return () => {
      input.removeEventListener('change', onRelease)
    }
  }, [])
  const isSeekable = player.verseCount > 0 && unavailableKey(player.status) === null
  // Why: a drag the browser commits no change for (back where it started, cancelled) or that the chapter outlives
  // lets go of its value, so the slider follows the playback again.
  const playingChapter = chapterKey(player.chapter)
  const [draggedChapter, setDraggedChapter] = useState(playingChapter)
  if (dragged !== null && (!isSeekable || draggedChapter !== playingChapter)) setDragged(null)
  if (draggedChapter !== playingChapter) setDraggedChapter(playingChapter)
  // Why: a moment after letting go, so the change event, which follows and seeks, still reads the dragged value.
  const release = () => {
    window.setTimeout(() => {
      setDragged(null)
    }, RELEASE_DELAY_MS)
  }
  const value = dragged ?? Math.round(player.progress * SLIDER_STEPS)
  return (
    <div className="flex flex-col gap-1.5">
      <label htmlFor={inputId} className="sr-only">
        {strings.position}
      </label>
      <input
        ref={inputRef}
        id={inputId}
        type="range"
        min={0}
        max={SLIDER_STEPS}
        value={value}
        disabled={!isSeekable}
        aria-valuetext={strings.timeRemaining(player.elapsedText, player.remainingText)}
        className="h-2 w-full cursor-pointer accent-primary disabled:cursor-default"
        onChange={(event) => {
          setDragged(Number(event.target.value))
        }}
        onPointerUp={release}
        onPointerCancel={release}
        onBlur={release}
      />
      <div aria-hidden className="flex justify-between text-xs text-muted-foreground tabular-nums">
        <span>{player.elapsedText}</span>
        {player.verseCount > 0 && (
          <span className="text-foreground">{strings.verseOf(player.verseIndex + 1, player.verseCount)}</span>
        )}
        <span>−{player.remainingText}</span>
      </div>
    </div>
  )
}

function ControlButton({
  label,
  disabled,
  onClick,
  children,
}: {
  label: string
  disabled?: boolean
  onClick: () => void
  children: ReactNode
}) {
  return (
    <Button
      variant="ghost"
      size="icon"
      aria-label={label}
      disabled={disabled}
      className="size-11 rounded-full [&_svg:not([class*='size-'])]:size-5"
      onClick={onClick}
    >
      {children}
    </Button>
  )
}

/** The chapters around, the verses around, and play or pause in the middle, the only filled button. */
function PlaybackControls({ state, player, events }: { state: ListeningPlayerState; player: ListeningPlayer; events: ListeningPlayerEvents }) {
  const { listening: strings } = useMessages()
  const isPreparing = player.status === 'preparing'
  const isPlaying = player.status === 'playing'
  const canMoveVerse = player.verseCount > 0 && unavailableKey(player.status) === null
  return (
    <div className="flex items-center justify-center gap-2">
      <ControlButton
        label={strings.previousChapter}
        disabled={!state.previousChapter}
        onClick={() => {
          events.handlePreviousChapterClick()
        }}
      >
        <ChevronFirst aria-hidden />
      </ControlButton>
      <ControlButton
        label={strings.previousVerse}
        disabled={!canMoveVerse}
        onClick={() => {
          events.handlePreviousVerseClick()
        }}
      >
        <SkipBack aria-hidden />
      </ControlButton>
      <Button
        size="icon"
        aria-label={isPlaying || isPreparing ? strings.pause : strings.play}
        // Why: a chapter stopped before a locked one plays again only once it is unlocked, which the card above offers.
        disabled={player.status === 'next_locked'}
        className="size-13 rounded-full [&_svg:not([class*='size-'])]:size-6"
        onClick={() => {
          events.handlePlayPauseClick()
        }}
      >
        {isPreparing ? (
          <LoaderCircle aria-hidden className="animate-spin" />
        ) : isPlaying ? (
          <Pause aria-hidden className="fill-current" />
        ) : (
          <Play aria-hidden className="fill-current" />
        )}
      </Button>
      <ControlButton
        label={strings.nextVerse}
        disabled={!canMoveVerse}
        onClick={() => {
          events.handleNextVerseClick()
        }}
      >
        <SkipForward aria-hidden />
      </ControlButton>
      <ControlButton
        label={strings.nextChapter}
        disabled={!state.nextChapter}
        onClick={() => {
          events.handleNextChapterClick()
        }}
      >
        <ChevronLast aria-hidden />
      </ControlButton>
    </div>
  )
}

/** The speed, the sleep timer, moving on to the next chapter and marking the word being read. */
function PlayerSettings({
  state,
  bookNames,
  events,
}: {
  state: ListeningPlayerState
  bookNames: BookNames
  events: ListeningPlayerEvents
}) {
  const { listening: strings, read } = useMessages()
  const locale = useLocale()
  const speedFormat = new Intl.NumberFormat(locale, { maximumFractionDigits: 2 })
  const sleepCaption = state.sleepTimerRemaining
    ? strings.sleepTimerPausesIn(state.sleepTimerRemaining)
    : state.sleepTimerOption === 'end_of_chapter'
      ? strings.sleepTimerStopsAtEnd
      : null
  return (
    <div className="flex flex-col gap-4">
      <section className="flex flex-col gap-2">
        <h3 className="text-sm font-medium">{strings.speed}</h3>
        <SegmentedSwitch
          label={strings.speed}
          value={String(state.speed)}
          options={state.speedOptions.map((speed) => ({
            value: String(speed),
            label: strings.speedOption(speedFormat.format(speed)),
          }))}
          onChange={(value) => {
            events.handleSpeedClick(Number(value))
          }}
        />
      </section>
      <section className="flex flex-col gap-2">
        <h3 className="text-sm font-medium">{strings.sleepTimer}</h3>
        <SegmentedSwitch
          label={strings.sleepTimer}
          value={state.sleepTimerOption}
          options={state.sleepTimerOptions.filter(isSleepTimerOption).map((option) => ({
            value: option,
            label: strings.sleepTimerOptions[option],
          }))}
          onChange={(value) => {
            events.handleSleepTimerClick(value)
          }}
        />
        {sleepCaption && <p className="text-xs text-muted-foreground">{sleepCaption}</p>}
      </section>
      <div className="flex flex-col gap-2">
        <SwitchCard
          icon={<ListEnd aria-hidden />}
          title={strings.autoNext}
          description={
            state.isAutoNextEnabled && state.nextChapter
              ? strings.autoNextOn(chapterTitle(state.nextChapter, bookNames, read))
              : strings.autoNextOff
          }
          checked={state.isAutoNextEnabled}
          onCheckedChange={(checked) => {
            events.handleAutoNextToggle(checked)
          }}
        />
        <SwitchCard
          icon={<Highlighter aria-hidden />}
          title={strings.wordHighlight}
          description={state.isWordHighlightEnabled ? strings.wordHighlightOn : strings.wordHighlightOff}
          checked={state.isWordHighlightEnabled}
          onCheckedChange={(checked) => {
            events.handleWordHighlightToggle(checked)
          }}
        />
      </div>
    </div>
  )
}

interface Props {
  state: ListeningPlayerState | null
  bookNames: BookNames
  events: ListeningPlayerEvents
}

/**
 * The player sheet over the chapter that plays: where it is in the chapter, the verse being read, the playback controls,
 * and the speed, sleep timer, auto-next and word highlight settings. It only draws the state and sends events; its
 * ViewModel closes it once listening stops, and on its dismiss.
 */
export function ListeningPlayerContent({ state, bookNames, events }: Props) {
  const { listening: strings, read } = useMessages()
  const once = useOnce()
  // Why: the sheet keeps the last chapter while listening stops and the ViewModel pops it.
  // Why: kept per chapter rather than per tick, so the playback's ticks render the sheet once each.
  const [lastPlayer, setLastPlayer] = useState<ListeningPlayer | null>(null)
  const current = state?.player
  if (current && (lastPlayer === null || !sameChapter(current.chapter, lastPlayer.chapter))) setLastPlayer(current)
  useEffect(() => {
    loadReaderFont(displayFont)
  }, [])
  const player = state?.player ?? lastPlayer
  return (
    <SheetDialog
      title={player ? chapterTitle(player.chapter, bookNames, read) : strings.listen}
      doneLabel={strings.closePlayer}
      className="sm:max-w-lg"
      onDismiss={() => {
        once(() => {
          events.handleDismiss()
        })
      }}
    >
      {state && player ? (
        <div className="flex flex-col gap-5">
          {player.verseCount > 0 && (
            <p className="-mt-4 text-sm text-muted-foreground">
              {strings.sheetSubtitle(player.versionAbbreviation, player.verseCount, player.totalText)}
            </p>
          )}
          <NowReading state={state} player={player} bookNames={bookNames} events={events} />
          <PositionSlider player={player} events={events} />
          <PlaybackControls state={state} player={player} events={events} />
          <PlayerSettings state={state} bookNames={bookNames} events={events} />
          <p className="flex items-center justify-center gap-1.5 text-xs text-muted-foreground">
            <AudioLines aria-hidden className="size-3.5" />
            {strings.aiVoice}
          </p>
        </div>
      ) : (
        <LoadingState />
      )}
    </SheetDialog>
  )
}
