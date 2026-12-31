import { Fragment } from 'react'

import { useMessages } from '@/i18n/I18nProvider'

/** Stands for a passage in the sentence, which is then cut there to put its link in. */
const MARK = '\uE000'

interface Props {
  bookName: string
  /** The passages that inspired the cover, without the book's name: "3:15–17". One to three. */
  references: readonly string[]
  /** Makes each passage a link. Without it the line is plain text. */
  onPassageClick?: (reference: string) => void
  className?: string
}

/** The line under a book's wide cover, "Inspired by Ruth 3:15–17", where each passage may open the reader at its verses. */
export function CoverPassages({ bookName, references, onPassageClick, className }: Props) {
  const { cover: strings } = useMessages()
  const [start, ...rest] = strings
    .passages(MARK, references.length > 1 ? MARK : undefined, references.length > 2 ? MARK : undefined)
    .split(MARK)
  return (
    <p className={className}>
      {start}
      {rest.map((text, index) => {
        const reference = references[index] ?? ''
        const passage = (
          <>
            {index === 0 && `${bookName} `}
            <span className="whitespace-nowrap">{reference}</span>
          </>
        )
        return (
          <Fragment key={reference}>
            {onPassageClick ? (
              <button
                type="button"
                aria-label={`${bookName} ${reference}`}
                className="-my-2 rounded-sm py-2 font-semibold text-primary outline-none hover:underline focus-visible:ring-[3px] focus-visible:ring-ring/50"
                onClick={() => {
                  onPassageClick(reference)
                }}
              >
                {passage}
              </button>
            ) : (
              passage
            )}
            {text}
          </Fragment>
        )
      })}
    </p>
  )
}
