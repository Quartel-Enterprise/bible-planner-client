import { Check, Copy, Share } from 'lucide-react'
import { useEffect, useId, useState } from 'react'

import { useRootSnackbar } from '@/components/RootSnackbar'
import { Button } from '@/components/ui/button'
import { Checkbox } from '@/components/ui/checkbox'
import { Input } from '@/components/ui/input'
import { Popover, PopoverContent, PopoverTrigger } from '@/components/ui/popover'
import { useMessages } from '@/i18n/I18nProvider'
import { copyText } from '@/lib/links'
import { canWebShare, webShare } from '@/lib/webShare'
import type { EpisodePlayer, EpisodePlayerEvents } from './model'
import { clock } from './playerFormat'

const COPIED_MS = 2000

/** The moment the popover opened at: its "start at" stays on it while the episode plays on. */
interface ShareMoment {
  readonly episodeNumber: number
  readonly linkAtPosition: string | null
  readonly seconds: number
}

/**
 * The Share action and its popover (board desktopShare): the episode's link, "Start at 8:12" when the episode isn't at
 * its start, Copy with its confirmation, and the browser's own share sheet where it has one. On a phone the button is
 * its icon alone. A Pro episode is shared like any other: the link's page tells a visitor without Pro what it offers.
 */
export function EpisodeSharePopover({
  player,
  events,
  isCompact,
}: {
  player: EpisodePlayer
  events: EpisodePlayerEvents
  isCompact: boolean
}) {
  const { episodePlayer: strings } = useMessages()
  const titleId = useId()
  const [moment, setMoment] = useState<ShareMoment | null>(null)
  /*
   * Why: another episode coming on (the next one playing by itself) closes the popover rather than share the last one,
   * and forgets it, so coming back to that episode later doesn't open it again by itself.
   */
  const isStale = moment !== null && moment.episodeNumber !== player.episodeNumber
  if (isStale) setMoment(null)
  const openMoment = isStale ? null : moment
  return (
    <Popover
      open={openMoment !== null}
      onOpenChange={(isOpen) => {
        setMoment(
          isOpen
            ? {
                episodeNumber: player.episodeNumber,
                linkAtPosition: player.shareLinkAtPosition ?? null,
                seconds: Math.floor(player.positionSeconds),
              }
            : null,
        )
      }}
    >
      <PopoverTrigger asChild>
        <Button variant="outline" size={isCompact ? 'icon' : 'sm'} aria-label={isCompact ? strings.share : undefined}>
          <Share aria-hidden />
          {!isCompact && strings.share}
        </Button>
      </PopoverTrigger>
      <PopoverContent
        align="start"
        aria-labelledby={titleId}
        className="flex w-[min(25rem,calc(100vw-2rem))] flex-col gap-3"
      >
        {openMoment !== null && <SharePanel player={player} events={events} moment={openMoment} titleId={titleId} />}
      </PopoverContent>
    </Popover>
  )
}

function SharePanel({
  player,
  events,
  moment,
  titleId,
}: {
  player: EpisodePlayer
  events: EpisodePlayerEvents
  moment: ShareMoment
  titleId: string
}) {
  const { episodePlayer: strings } = useMessages()
  const showMessage = useRootSnackbar()
  const [isAtMoment, setIsAtMoment] = useState(moment.linkAtPosition !== null)
  // Why: which copy the confirmation belongs to, so a second copy restarts its time and another link clears it.
  const [copiedCount, setCopiedCount] = useState(0)
  const linkAtMoment = isAtMoment ? moment.linkAtPosition : null
  const link = linkAtMoment ?? player.shareLink
  const hasStartTime = linkAtMoment !== null
  const isCopied = copiedCount > 0
  useEffect(() => {
    if (copiedCount === 0) return
    const timer = window.setTimeout(() => {
      setCopiedCount(0)
    }, COPIED_MS)
    return () => {
      window.clearTimeout(timer)
    }
  }, [copiedCount])
  return (
    <>
      <h2 id={titleId} className="text-base font-semibold">
        {strings.shareEpisode}
      </h2>
      <div className="flex gap-2">
        <label className="min-w-0 flex-1">
          <span className="sr-only">{strings.episodeLink}</span>
          <Input
            readOnly
            value={link}
            className="bg-muted"
            onFocus={(event) => {
              event.currentTarget.select()
            }}
          />
        </label>
        <Button
          onClick={() => {
            void copyText(link).then((isDone) => {
              if (!isDone) {
                showMessage(strings.linkCopyFailed)
                return
              }
              setCopiedCount((count) => count + 1)
              events.handleLinkShare(player.episodeNumber, 'copy', 'share_popover', hasStartTime)
            })
          }}
        >
          {isCopied ? <Check aria-hidden /> : <Copy aria-hidden />}
          <span aria-live="polite">{isCopied ? strings.copied : strings.copy}</span>
        </Button>
        {canWebShare() && (
          <Button
            variant="outline"
            size="icon"
            aria-label={strings.shareVia}
            onClick={() => {
              events.handleLinkShare(player.episodeNumber, 'share_sheet', 'share_popover', hasStartTime)
              void webShare({ title: player.title, url: link }, 'the episode link')
            }}
          >
            <Share aria-hidden />
          </Button>
        )}
      </div>
      {moment.linkAtPosition !== null && (
        <label className="flex items-center gap-2.5 text-sm">
          <Checkbox
            checked={isAtMoment}
            onCheckedChange={(checked) => {
              setIsAtMoment(checked === true)
              setCopiedCount(0)
            }}
          />
          {strings.startAt(clock(moment.seconds))}
        </label>
      )}
    </>
  )
}
