import { Check, Copy, Share } from 'lucide-react'
import { useEffect, useState } from 'react'

import { useRootSnackbar } from '@/components/RootSnackbar'
import { Button } from '@/components/ui/button'
import { Checkbox } from '@/components/ui/checkbox'
import { Input } from '@/components/ui/input'
import { Popover, PopoverContent, PopoverTrigger } from '@/components/ui/popover'
import { useMessages } from '@/i18n/I18nProvider'
import { copyText } from '@/lib/links'
import { canShareLink, shareLink } from './episodeShare'
import type { EpisodePlayer, EpisodePlayerEvents } from './model'
import { clock } from './playerFormat'

const COPIED_MS = 2000

/** The moment the popover opened at: its "start at" stays on it while the episode plays on. */
interface ShareMoment {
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
  const [moment, setMoment] = useState<ShareMoment | null>(null)
  return (
    <Popover
      open={moment !== null}
      onOpenChange={(isOpen) => {
        setMoment(
          isOpen
            ? { linkAtPosition: player.shareLinkAtPosition ?? null, seconds: Math.floor(player.positionSeconds) }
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
      <PopoverContent align="start" className="flex w-[min(25rem,calc(100vw-2rem))] flex-col gap-3">
        {moment !== null && <SharePanel player={player} events={events} moment={moment} />}
      </PopoverContent>
    </Popover>
  )
}

function SharePanel({
  player,
  events,
  moment,
}: {
  player: EpisodePlayer
  events: EpisodePlayerEvents
  moment: ShareMoment
}) {
  const { episodePlayer: strings } = useMessages()
  const showMessage = useRootSnackbar()
  const [isAtMoment, setIsAtMoment] = useState(moment.linkAtPosition !== null)
  const [isCopied, setIsCopied] = useState(false)
  const linkAtMoment = isAtMoment ? moment.linkAtPosition : null
  const link = linkAtMoment ?? player.shareLink
  const hasStartTime = linkAtMoment !== null
  useEffect(() => {
    if (!isCopied) return
    const timer = window.setTimeout(() => {
      setIsCopied(false)
    }, COPIED_MS)
    return () => {
      window.clearTimeout(timer)
    }
  }, [isCopied])
  return (
    <>
      <h2 className="text-base font-semibold">{strings.shareEpisode}</h2>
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
              setIsCopied(true)
              events.handleLinkShare(player.episodeNumber, 'copy', 'share_popover', hasStartTime)
            })
          }}
        >
          {isCopied ? <Check aria-hidden /> : <Copy aria-hidden />}
          <span aria-live="polite">{isCopied ? strings.copied : strings.copy}</span>
        </Button>
        {canShareLink() && (
          <Button
            variant="outline"
            size="icon"
            aria-label={strings.shareVia}
            onClick={() => {
              events.handleLinkShare(player.episodeNumber, 'share_sheet', 'share_popover', hasStartTime)
              void shareLink(player.title, link)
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
            }}
          />
          {strings.startAt(clock(moment.seconds))}
        </label>
      )}
    </>
  )
}
