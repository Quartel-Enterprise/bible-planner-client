import {
  EpisodeMiniPlayerPresenter,
  type JsEpisodeMiniPlayer,
  type JsEpisodeMiniPlayerPlacement,
} from 'bibleplanner-shared'
import type { ReactNode } from 'react'

import { usePresenter, useWatch } from '@/bridge/usePresenter'
import { EpisodeMiniPlayer } from './EpisodeMiniPlayer'
import type { EpisodeMiniPlayerCorner, EpisodeMiniPlayerDrag, EpisodeMiniPlayerEventKey } from './model'

/*
 * Why: an episode goes on once its player closes, so the app keeps its mini player over every screen while it plays,
 * as useRootListeningMiniPlayer does for a chapter, over the shared EpisodeMiniPlayerViewModel. Their ViewModels let at
 * most one show, and RootMiniPlayerSlot draws what this returns. The ViewModel's player is null while the episode
 * player shows; its placement says which corner the video rests in, or that it is docked at a side.
 */
export function useRootEpisodeMiniPlayer(): ReactNode {
  const presenter = usePresenter(() => new EpisodeMiniPlayerPresenter())
  const player = useWatch(presenter, (p, onChange: (player: JsEpisodeMiniPlayer | null | undefined) => void) =>
    p.observePlayer(onChange),
  )
  const placement = useWatch(presenter, (p, onChange: (placement: JsEpisodeMiniPlayerPlacement) => void) =>
    p.observePlacement(onChange),
  )
  if (!presenter || !player) return null
  return (
    <EpisodeMiniPlayer
      player={player}
      placement={{
        corner: (placement?.corner ?? 'bottom_end') as EpisodeMiniPlayerCorner,
        isDocked: placement?.isDocked ?? false,
      }}
      onEvent={(key: EpisodeMiniPlayerEventKey) => {
        presenter.handleEvent(key)
      }}
      onDragEnd={(drag: EpisodeMiniPlayerDrag) => {
        presenter.handleDragEnd(
          drag.centerX,
          drag.centerY,
          drag.velocityX,
          drag.velocityY,
          drag.areaWidth,
          drag.areaHeight,
          drag.videoWidth,
          drag.isRightToLeft,
        )
      }}
    />
  )
}
