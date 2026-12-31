import { CheckDot } from '@/components/CheckDot'
import { CoverDrawing } from '@/components/cover/CoverDrawing'
import type { BookCover, DrawableCover } from '@/components/cover/model'
import { cn } from '@/lib/utils'

interface Props {
  files: DrawableCover
  cover: BookCover
  /** The person's switch; the drawing adds the system's own request for less motion. */
  canMove: boolean
  isFolded: boolean
  onFail: () => void
}

/**
 * The wide cover of a book's page and the bar's surface, which useCoverFold moves. The layer scrolls with the page
 * until nothing of the cover is left under the bar, and sticks there, so the thumbnail holds still in the bar. From
 * edge to edge it takes its own room at the top of the page; a card stands under the bar and leaves its room to the row
 * with the name. Nothing in it takes a click, so what is under it still scrolls.
 */
export function BookCoverLayer({ files, cover, canMove, isFolded, onFail }: Props) {
  return (
    <>
      <div
        data-cover-part="backdrop"
        className="pointer-events-none sticky top-0 z-[5] -mb-14 h-14 bg-background opacity-0 @min-[600px]:mb-0 @min-[600px]:opacity-100"
      >
        <span data-cover-part="line" className="absolute inset-x-0 bottom-0 border-b opacity-0" />
      </div>
      <div
        data-cover-part="layer"
        className="pointer-events-none sticky top-[calc(3.5rem-var(--cover-height))] z-[6] h-(--cover-height) @min-[600px]:z-[4] @min-[600px]:mx-auto @min-[600px]:mb-[calc(-1*var(--cover-height))] @min-[600px]:max-w-[51rem] @min-[600px]:px-6"
      >
        <div data-cover-part="rest" className="relative h-full @min-[600px]:w-(--card-width)">
          <div data-cover-part="frame" className="absolute inset-0 overflow-hidden bg-muted @min-[600px]:rounded-3xl">
            <div data-cover-part="drawing" className="absolute inset-x-0 bottom-0 h-full">
              <CoverDrawing
                cover={files}
                share={cover.readShare}
                segment={cover.isFinaleVisible ? 'finished' : 'loop'}
                canMove={canMove}
                isHeld={isFolded}
                onFail={onFail}
              />
            </div>
            {cover.isCheckVisible && (
              <CheckDot
                className={cn(
                  'absolute ring-2 ring-background transition-all duration-200 motion-reduce:transition-none',
                  isFolded
                    ? 'right-[3px] bottom-[3px] size-3.5 [&>svg]:size-2.5'
                    : 'right-3.5 bottom-3.5 size-[34px] [&>svg]:size-5',
                )}
              />
            )}
          </div>
        </div>
      </div>
    </>
  )
}
