import { useMessages } from '@/i18n/I18nProvider'
import { cn } from '@/lib/utils'
import type { EpisodeElement, EpisodeGridRow } from './model'

/*
 * Why: a stage element's identity while it shows, as more of its rows or items appear. Two of a kind starting together
 * are told apart by their order, which an element leaving before them doesn't change.
 */
function elementKeys(elements: readonly EpisodeElement[]): string[] {
  const seen = new Map<string, number>()
  return elements.map((element) => {
    const base = `${element.kind}@${String(element.fromSeconds)}`
    const count = seen.get(base) ?? 0
    seen.set(base, count + 1)
    return `${base}#${String(count)}`
  })
}

/** A reference opens the reader in the person's own version, which the label says for screen readers. */
function ReferenceButton({ reference, onClick }: { reference: string; onClick: (reference: string) => void }) {
  const { episodePlayer: strings } = useMessages()
  return (
    <button
      type="button"
      aria-label={strings.openReference(reference)}
      className="rounded-md px-[1.2cqw] py-[0.6cqw] text-[1.9cqw] font-semibold text-episode-stage-accent outline-none hover:underline focus-visible:ring-[3px] focus-visible:ring-white/60"
      onClick={() => {
        onClick(reference)
      }}
    >
      {reference}
    </button>
  )
}

/*
 * Why: a comparison grid whose rows appear one by one and whose columns light up as the episode talks about them. A row
 * without a label keeps an empty cell where the others have one, so the columns stay aligned.
 */
function StageGrid({ rows, highlightedColumns }: { rows: readonly EpisodeGridRow[]; highlightedColumns: readonly number[] }) {
  const hasLabels = rows.some((row) => row.label != null)
  const columnCount = Math.max(0, ...rows.map((row) => row.cells.length))
  return (
    <table className="w-full border-separate border-spacing-[0.6cqw] text-left">
      <tbody>
        {rows.map((row, rowIndex) => (
          <tr key={rowIndex} className="animate-in fade-in duration-300">
            {hasLabels && (
              <th scope="row" className="text-[1.5cqw] font-medium text-episode-stage-muted">
                {row.label}
              </th>
            )}
            {Array.from({ length: columnCount }, (_, column) => {
              const cell = row.cells[column]
              return (
                <td
                  key={column}
                  className={cn(
                    'rounded-lg p-[0.6cqw] align-top transition-colors duration-300',
                    highlightedColumns.includes(column) && 'bg-white/16',
                  )}
                >
                  {cell?.kicker && (
                    <span className="block text-[1.3cqw] font-semibold text-episode-stage-accent">{cell.kicker}</span>
                  )}
                  {cell && <span className="block text-[1.5cqw] text-white">{cell.text}</span>}
                </td>
              )
            })}
          </tr>
        ))}
      </tbody>
    </table>
  )
}

function StageElementContent({
  element,
  onReferenceClick,
}: {
  element: EpisodeElement
  onReferenceClick: (reference: string) => void
}) {
  const { episodePlayer: strings } = useMessages()
  if (element.kind === 'title') {
    return (
      <div className="flex flex-col items-center gap-[0.6cqw] text-center">
        {element.kicker && (
          <p className="text-[1.5cqw] font-semibold tracking-wide text-episode-stage-accent uppercase">{element.kicker}</p>
        )}
        <p className="font-serif text-[4cqw] leading-tight font-semibold text-white">{element.title}</p>
        {element.reference && <ReferenceButton reference={element.reference} onClick={onReferenceClick} />}
      </div>
    )
  }
  if (element.kind === 'quote') {
    return (
      <div className="flex flex-col items-center gap-[0.6cqw] text-center">
        <p className="font-serif text-[2.8cqw] leading-snug text-white italic">{strings.quote(element.text ?? '')}</p>
        {element.reference && <ReferenceButton reference={element.reference} onClick={onReferenceClick} />}
      </div>
    )
  }
  if (element.kind === 'grid') return <StageGrid rows={element.rows} highlightedColumns={element.highlightedColumns} />
  if (element.kind === 'list') {
    return (
      <div className="flex w-full flex-col gap-[0.6cqw]">
        {element.heading && <p className="font-serif text-[2.4cqw] font-semibold text-white">{element.heading}</p>}
        <ul className="flex list-disc flex-col gap-[0.6cqw] ps-[2.4cqw] marker:text-white">
          {element.items.map((item, index) => (
            <li key={index} className="animate-in fade-in duration-300">
              <span className="block text-[1.9cqw] font-medium text-white">{item.text}</span>
              {item.caption && <span className="block text-[1.5cqw] text-episode-stage-muted">{item.caption}</span>}
            </li>
          ))}
        </ul>
      </div>
    )
  }
  if (element.kind === 'end_card') {
    return (
      <div className="flex flex-col items-center gap-[0.6cqw] text-center">
        <p className="font-serif text-[3.4cqw] font-semibold text-white">{element.title}</p>
        {element.subtitle && <p className="text-[1.9cqw] text-episode-stage-muted">{element.subtitle}</p>}
      </div>
    )
  }
  return null
}

/**
 * What the timeline shows over the scene at this instant: a title, a quote, a grid, a list or the end card. Each one
 * fades in as it shows, and its text scales with the stage, which is a size container.
 */
export function EpisodeStageElements({
  elements,
  onReferenceClick,
}: {
  elements: readonly EpisodeElement[]
  onReferenceClick: (reference: string) => void
}) {
  const keys = elementKeys(elements)
  return (
    <div className="flex w-full flex-col items-center gap-[1.2cqw]">
      {elements.map((element, index) => (
        <div key={keys[index]} className="w-full animate-in fade-in duration-300">
          <StageElementContent element={element} onReferenceClick={onReferenceClick} />
        </div>
      ))}
    </div>
  )
}
