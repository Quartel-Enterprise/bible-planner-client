import { useState } from 'react'

import { CheckDot } from '@/components/CheckDot'
import { CoverDrawing } from '@/components/cover/CoverDrawing'
import { CoverPassages } from '@/components/cover/CoverPassages'
import type { DrawableCover } from '@/components/cover/model'
import { ReplayFinaleButton } from '@/components/cover/ReplayFinaleButton'
import { segmentOf } from '@/components/cover/segment'
import { useFinaleNotDrawn } from '@/components/cover/useFinaleNotDrawn'
import { DialogCloseButton } from '@/components/DialogCloseButton'
import { RouteDialog } from '@/components/RouteDialog'
import { Button } from '@/components/ui/button'
import { DialogContent, DialogTitle } from '@/components/ui/dialog'
import { useMessages } from '@/i18n/I18nProvider'
import { cn } from '@/lib/utils'
import type { BookFinaleEvents, BookFinaleState } from './model'

interface Props {
  /** null while the book loads. */
  state: BookFinaleState | null
  /** The book's name, empty until the names load. */
  bookName: string
  /** The files of the book's wide cover: undefined until the device was looked at, null while there are none. */
  coverFiles: DrawableCover | null | undefined
  events: BookFinaleEvents
}

/** The cover, whose color rises from where the last chapter found it before the finale plays. */
function FinaleCover({
  state,
  files,
  events,
  onFail,
}: {
  state: BookFinaleState
  files: DrawableCover
  events: BookFinaleEvents
  onFail: () => void
}) {
  const { cover, isFinalePlaying, areCoverAnimationsEnabled: canMove } = state
  return (
    <>
      <CoverDrawing
        cover={files}
        share={cover.readShare}
        initialShare={isFinalePlaying ? state.initialReadShare : undefined}
        segment={segmentOf(cover, isFinalePlaying)}
        canMove={canMove}
        onFinaleEnd={() => {
          events.handleFinaleEnd()
        }}
        onFail={onFail}
      />
      {cover.isCheckVisible && (
        <CheckDot className="absolute right-3.5 bottom-3.5 size-[34px] ring-2 ring-background [&>svg]:size-5" />
      )}
      <ReplayFinaleButton
        cover={cover}
        canMove={canMove}
        onClick={() => {
          events.handleCoverClick()
        }}
      />
    </>
  )
}

/**
 * Shown where the last chapter of a book was marked, a dialog route: its wide cover plays the finale. Nothing in it
 * tells that a finale is coming, nor what it brings: the line under the cover gains its passage only afterwards.
 */
export function BookFinaleContent({ state, bookName, coverFiles, events }: Props) {
  const { bookFinale: strings, loading } = useMessages()
  // Why: not tried again here once the network is back: the finale already waits for the book's page by then.
  const [hasFailed, setHasFailed] = useState(false)
  const hasCover = coverFiles !== null && !hasFailed
  useFinaleNotDrawn(state?.isFinalePlaying === true && hasFailed, events)
  const dismiss = () => {
    events.handleDismiss()
  }
  return (
    <RouteDialog onDismiss={dismiss}>
      <DialogContent
        aria-describedby={undefined}
        // Why: it opens by itself, some moments after the mark, so a key meant for the page must not press its button.
        onOpenAutoFocus={(event) => {
          event.preventDefault()
          if (event.currentTarget instanceof HTMLElement) event.currentTarget.focus()
        }}
        className={cn(
          'inset-0 m-auto h-fit max-h-[85svh] translate-none gap-0 overflow-y-auto p-0 outline-none sm:max-w-[26rem]',
          hasCover && 'short-wide:max-w-2xl short-wide:grid-cols-2 short-wide:items-center',
        )}
      >
        {hasCover && (
          // Why: a low window has no height for the whole cover, which is cut from the top then, where it is only ground.
          <div className="relative aspect-[4/3] max-h-[calc(85svh-12rem)] min-h-28 w-full overflow-hidden rounded-t-lg bg-muted short-wide:max-h-[85svh] short-wide:rounded-l-lg short-wide:rounded-tr-none">
            {state && coverFiles && (
              <FinaleCover
                state={state}
                files={coverFiles}
                events={events}
                onFail={() => {
                  setHasFailed(true)
                }}
              />
            )}
          </div>
        )}
        <DialogCloseButton
          onClick={dismiss}
          className="absolute top-2 right-2 rounded-full bg-background/85 hover:bg-background"
        />
        <div className="flex flex-col items-center gap-1.5 px-6 pt-5 pb-6 text-center short-wide:pt-12">
          <DialogTitle className="min-h-8 text-2xl leading-8 text-balance wrap-anywhere">
            {bookName === '' ? <span className="sr-only">{loading}</span> : strings.title(bookName)}
          </DialogTitle>
          {/* Why: the room of the line is kept, so the button under it stays in its place. */}
          <div className="min-h-5 text-sm leading-5 text-balance text-muted-foreground">
            {hasCover && state && bookName !== '' && state.coverPassages.length > 0 && (
              <CoverPassages bookName={bookName} references={state.coverPassages} />
            )}
          </div>
          <Button
            size="lg"
            className="mt-3 w-full"
            onClick={() => {
              events.handleContinue()
            }}
          >
            {strings.continue}
          </Button>
        </div>
      </DialogContent>
    </RouteDialog>
  )
}
