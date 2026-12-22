import { Volume1, Volume2, VolumeX } from 'lucide-react'
import { useRef, useState } from 'react'

import { useMessages } from '@/i18n/I18nProvider'
import { onPointerRelease } from '@/lib/onPointerRelease'
import { useRangeCommit } from '@/lib/useRangeCommit'
import { StageIconButton } from './EpisodeStageButtons'
import {
  canSetVolume,
  saveEpisodeVolume,
  toggleEpisodeMute,
  useEpisodeVolume,
  volumeAt,
  type EpisodeVolume,
} from './episodeVolume'
import type { EpisodePlayerEvents } from './model'

const VOLUME_STEP = 5
const LOUD_PERCENT = 50

function VolumeIcon({ percent, isMuted }: EpisodeVolume) {
  if (isMuted) return <VolumeX aria-hidden />
  return percent < LOUD_PERCENT ? <Volume1 aria-hidden /> : <Volume2 aria-hidden />
}

export function MuteButton({ events, className }: { events: EpisodePlayerEvents; className?: string }) {
  const { episodePlayer: strings } = useMessages()
  const volume = useEpisodeVolume()
  return (
    <StageIconButton
      label={volume.isMuted ? strings.unmute : strings.mute}
      shortcut="M"
      className={className}
      onClick={() => {
        toggleEpisodeMute(events)
      }}
    >
      <VolumeIcon {...volume} />
    </StageIconButton>
  )
}

/*
 * Why: the sound follows the slider as it moves and is reported once it is let go. The slider opens beside the button
 * under the pointer or the keyboard's focus; a touch screen has its own volume buttons, so there it never opens.
 */
export function StageVolume({ events, className }: { events: EpisodePlayerEvents; className?: string }) {
  const { episodePlayer: strings } = useMessages()
  const { percent, isMuted } = useEpisodeVolume()
  const [isSettable] = useState(canSetVolume)
  const inputRef = useRef<HTMLInputElement>(null)
  useRangeCommit(inputRef, (value) => {
    events.handleVolumeChange(value)
  })
  const shown = isMuted ? 0 : percent
  return (
    <div className="group/volume pointer-events-auto flex flex-none items-center">
      <MuteButton events={events} className={className} />
      {isSettable && (
        <input
          ref={inputRef}
          type="range"
          aria-label={strings.volume}
          aria-valuetext={`${String(shown)}%`}
          min={0}
          max={100}
          step={VOLUME_STEP}
          value={shown}
          // Why: a drag leaves the slider focused, which would hold it open and take Space and the arrows from the player.
          // The button may be let go anywhere, and the slider reports its value right after, so the focus goes after both.
          onPointerDown={(event) => {
            const slider = event.currentTarget
            onPointerRelease(() => {
              window.setTimeout(() => {
                slider.blur()
              })
            })
          }}
          className="h-1 w-0 cursor-pointer accent-white opacity-0 transition-[width,opacity,margin] duration-200 group-focus-within/volume:mr-3 group-focus-within/volume:w-18 group-focus-within/volume:opacity-100 pointer-fine:group-hover/volume:mr-3 pointer-fine:group-hover/volume:w-18 pointer-fine:group-hover/volume:opacity-100"
          onChange={(event) => {
            saveEpisodeVolume(volumeAt(Number(event.target.value)))
          }}
        />
      )}
    </div>
  )
}
