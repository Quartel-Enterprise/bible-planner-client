import { ArrowRight, CircleCheck } from 'lucide-react'
import { useId } from 'react'

import { useMessages } from '@/i18n/I18nProvider'
import type { BooksMessages } from '@/i18n/messages'
import { cn } from '@/lib/utils'
import type { BookPassage, BookReferenceNotice } from './model'

function PassageSubtitle({ passage }: { passage: BookPassage }) {
  const strings = useMessages().books
  switch (passage.verseTextState) {
    case 'chapter':
      return (
        <span className="text-sm text-muted-foreground">
          {strings.passageChapter(passage.chapterNumber, passage.chapterCount)}
        </span>
      )
    case 'loaded':
      return <span className="line-clamp-2 font-serif text-sm text-muted-foreground">“{passage.verseText}”</span>
    case 'unavailable':
      return <span className="text-sm text-muted-foreground">{strings.passageNoVersion}</span>
    default:
      return null
  }
}

function noticeText(notice: BookReferenceNotice, strings: BooksMessages): string {
  return notice.kind === 'chapter'
    ? strings.chapterNotFound(notice.bookName, notice.count, notice.chapterNumber)
    : strings.verseNotFound(notice.bookName, notice.chapterNumber, notice.count, notice.verseNumber ?? 0)
}

/*
 * Why: the search text names a passage ("gn 1:13"), so the passages it can mean come first under "Go to", each
 * opening the reader there; a chapter or verse that doesn't exist gets a short notice instead.
 */
export function BooksReferenceSection({
  passages,
  notice,
  onPassageClick,
}: {
  passages: readonly BookPassage[]
  notice: BookReferenceNotice | null | undefined
  onPassageClick: (passage: BookPassage) => void
}) {
  const strings = useMessages().books
  const titleId = useId()
  return (
    <div className="flex flex-col gap-3">
      {notice && (
        <p role="status" className="rounded-xl bg-muted px-4 py-3 text-sm leading-5">
          {noticeText(notice, strings)}
        </p>
      )}
      {passages.length > 0 && (
        <section aria-labelledby={titleId} className="flex flex-col gap-2">
          <h2 id={titleId} className="text-sm leading-5 font-semibold text-muted-foreground">
            {strings.searchGoTo}
          </h2>
          <ul className="flex flex-col overflow-hidden rounded-xl border">
            {passages.map((passage, index) => (
              <li key={`${passage.bookId}-${String(passage.chapterNumber)}`} className={cn(index > 0 && 'border-t')}>
                <button
                  type="button"
                  onClick={() => {
                    onPassageClick(passage)
                  }}
                  className="flex min-h-16 w-full items-center gap-3.5 bg-card px-4 py-2 text-left outline-none hover:bg-accent focus-visible:ring-[3px] focus-visible:ring-ring/50 focus-visible:ring-inset"
                >
                  <span className="flex size-10 shrink-0 items-center justify-center rounded-lg bg-muted text-primary">
                    <ArrowRight aria-hidden className="size-5" />
                  </span>
                  <span className="flex min-w-0 flex-1 flex-col">
                    <span className="font-semibold">{passage.title}</span>
                    <PassageSubtitle passage={passage} />
                  </span>
                  {passage.isChapterRead && (
                    <CircleCheck role="img" aria-label={strings.chapterRead} className="size-5 shrink-0 text-primary" />
                  )}
                </button>
              </li>
            ))}
          </ul>
        </section>
      )}
    </div>
  )
}
