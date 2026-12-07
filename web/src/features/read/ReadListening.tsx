import { ArrowDown, ArrowUp, Check, Headphones, X } from 'lucide-react'

import { Button } from '@/components/ui/button'
import { listeningChapterTitle } from '@/features/listening/format'
import { ListeningMiniPlayer } from '@/features/listening/ListeningMiniPlayer'
import type { ReadListeningEvents, ReadListeningState } from '@/features/listening/model'
import { useMessages } from '@/i18n/I18nProvider'
import type { BookNames } from '@/lib/format'
import { cn } from '@/lib/utils'
import type { ReadEvents } from './model'
import type { useListeningFollow } from './listeningMarks'

/** The listen button: labeled in the row over the text, an icon in the phone's bar. */
export function ListenButton({
  isPhoneBar,
  onClick,
}: {
  isPhoneBar: boolean
  onClick: () => void
}) {
  const { listening: strings } = useMessages()
  return (
    <Button
      variant="outline"
      size={isPhoneBar ? 'icon' : 'default'}
      aria-label={strings.listenToChapter}
      onClick={onClick}
    >
      <Headphones aria-hidden />
      {!isPhoneBar && strings.listen}
    </Button>
  )
}

function FinishOfferCard({
  listening,
  bookNames,
  events,
  listeningEvents,
}: {
  listening: ReadListeningState
  bookNames: BookNames
  events: ReadEvents
  listeningEvents: ReadListeningEvents
}) {
  const { listening: strings, read } = useMessages()
  const offer = listening.finishOffer
  if (!offer) return null
  return (
    <div role="status" className="flex items-center gap-3 border-t bg-background px-4 py-2.5 font-sans">
      <span className="flex min-w-0 flex-1 flex-col">
        <span className="truncate text-sm font-semibold">
          {strings.finishOfferTitle(listeningChapterTitle(offer.chapter, bookNames, read))}
        </span>
        <span className="truncate text-xs text-muted-foreground">
          {offer.playingChapter
            ? strings.finishOfferContinuing(listeningChapterTitle(offer.playingChapter, bookNames, read))
            : strings.finishOfferDone}
        </span>
      </span>
      <Button
        size="sm"
        onClick={() => {
          events.handleListeningMarkReadClick(offer.chapter.bookId, offer.chapter.chapterNumber)
        }}
      >
        <Check aria-hidden />
        {strings.markAsRead}
      </Button>
      <Button
        variant="ghost"
        size="icon"
        aria-label={strings.dismiss}
        className="size-8 rounded-full text-muted-foreground"
        onClick={() => {
          listeningEvents.handleFinishOfferDismissClick()
        }}
      >
        <X aria-hidden />
      </Button>
    </div>
  )
}

/*
 * Why: what listening adds at the reader's bottom, over the phone's bar: the offer to mark a chapter heard to its end as
 * read, or the chip back to the verse being read, and the mini player, which plays whichever chapter the session does.
 */
export function ReadListeningStack({
  listening,
  bookNames,
  events,
  listeningEvents,
  follow,
}: {
  listening: ReadListeningState
  bookNames: BookNames
  events: ReadEvents
  listeningEvents: ReadListeningEvents
  follow: ReturnType<typeof useListeningFollow>
}) {
  const { listening: strings } = useMessages()
  const player = listening.player
  return (
    <>
      {!listening.finishOffer && follow.isAway && player?.verseNumber && (
        <div className="pointer-events-none flex justify-center pb-2">
          <Button
            variant="outline"
            size="sm"
            className="pointer-events-auto rounded-full shadow-md"
            onClick={() => {
              listeningEvents.handleBackToVerseClick()
              follow.backToVerse()
            }}
          >
            {follow.isVerseAbove() ? <ArrowUp aria-hidden /> : <ArrowDown aria-hidden />}
            {strings.backToVerse(`${String(player.chapter.chapterNumber)}:${String(player.verseNumber)}`)}
          </Button>
        </div>
      )}
      <FinishOfferCard listening={listening} bookNames={bookNames} events={events} listeningEvents={listeningEvents} />
      {player && (
        <ListeningMiniPlayer
          player={player}
          bookNames={bookNames}
          className={cn(listening.finishOffer && 'border-t-0')}
          onEvent={(key) => {
            listeningEvents.handleMiniPlayerEvent(key)
          }}
        />
      )}
    </>
  )
}
