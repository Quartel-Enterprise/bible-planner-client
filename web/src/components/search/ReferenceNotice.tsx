import { useMessages } from '@/i18n/I18nProvider'
import type { ReferenceNotice } from './model'

/** A search naming a chapter or verse its book doesn't have gets this short notice instead of results. */
export function ReferenceNoticeCard({ notice }: { notice: ReferenceNotice }) {
  const strings = useMessages().books
  const text =
    notice.kind === 'chapter'
      ? strings.chapterNotFound(notice.bookName, notice.count, notice.chapterNumber)
      : strings.verseNotFound(notice.bookName, notice.chapterNumber, notice.count, notice.verseNumber ?? 0)
  return (
    <p role="status" className="rounded-xl bg-muted px-4 py-3 text-sm leading-5">
      {text}
    </p>
  )
}
