import { ThumbsDown, ThumbsUp } from 'lucide-react'

import { Button } from '@/components/ui/button'
import { useMessages } from '@/i18n/I18nProvider'
import type { EpisodePlayer, EpisodePlayerEvents, EpisodeVote } from './model'

/**
 * The thumbs up and down in one outline group, as YouTube draws them, with no count: the chosen one is filled. Tapping
 * it again clears the vote; the ViewModel decides that, and opens the login when signed out.
 */
export function EpisodeVoteButtons({ player, events }: { player: EpisodePlayer; events: EpisodePlayerEvents }) {
  const { episodePlayer: strings } = useMessages()
  const thumbs: { vote: EpisodeVote; label: string; Icon: typeof ThumbsUp }[] = [
    { vote: 'like', label: strings.like, Icon: ThumbsUp },
    { vote: 'dislike', label: strings.dislike, Icon: ThumbsDown },
  ]
  return (
    <div role="group" className="flex shrink-0 divide-x rounded-md border shadow-xs">
      {thumbs.map(({ vote, label, Icon }) => {
        const isSelected = player.vote === vote
        return (
          <Button
            key={vote}
            variant="ghost"
            size="icon"
            className="rounded-none first:rounded-l-md last:rounded-r-md"
            aria-label={label}
            title={label}
            aria-pressed={isSelected}
            onClick={() => {
              events.handleVoteClick(vote)
            }}
          >
            <Icon aria-hidden className={isSelected ? 'fill-current' : undefined} />
          </Button>
        )
      })}
    </div>
  )
}
