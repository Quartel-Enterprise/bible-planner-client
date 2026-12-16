import { useRootEpisodeMiniPlayer } from '@/features/episodes/RootEpisodeMiniPlayer'
import { useRootListeningMiniPlayer } from '@/features/listening/RootListeningMiniPlayer'
import { useElementSizeVariable } from '@/lib/useElementSizeVariable'

/*
 * Why: the chapter's and the episode's mini players take turns at the bottom of every screen, so one slot draws at
 * most one of them and measures it as --mini-player-height (two mirroring the variable, the one leaving would remove
 * the value the other had just set). Their ViewModels let only one have a player, but each hears of the audio changing
 * hands on its own, so for a moment both may: the episode's then stays until the chapter's is alone. The slot spans the
 * bottom, but only the bar or the episode's video takes clicks, so the page beside the video stays usable.
 */
export function RootMiniPlayerSlot() {
  const episode = useRootEpisodeMiniPlayer()
  const chapter = useRootListeningMiniPlayer()
  const heightRef = useElementSizeVariable<HTMLDivElement>('--mini-player-height')
  return (
    <div
      ref={heightRef}
      className="pointer-events-none fixed right-0 bottom-[var(--bottom-bar-height,0px)] left-[var(--rail-width,0px)] z-30"
    >
      {episode ?? (chapter && <div className="pointer-events-auto">{chapter}</div>)}
    </div>
  )
}
