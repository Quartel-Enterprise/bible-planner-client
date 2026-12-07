import { Button } from '@/components/ui/button'
import { useMessages } from '@/i18n/I18nProvider'
import type { BookSearchCorrection, BookSuggestion } from './model'

/*
 * Why: nothing matched the search as typed, so the books shown are those of the closest name; the card says so, and
 * the other names just as close are buttons that put themselves in the search field.
 */
export function BooksSearchCorrectionCard({
  correction,
  onSuggestionClick,
}: {
  correction: BookSearchCorrection
  onSuggestionClick: (suggestion: BookSuggestion) => void
}) {
  const strings = useMessages().books
  return (
    <div className="flex flex-col gap-3">
      <p role="status" className="rounded-xl bg-muted px-4 py-3 text-sm leading-5">
        {strings.searchShowingBefore}
        <strong>{correction.shownName}</strong>
        {strings.searchShowingAfter(correction.typedQuery)}
      </p>
      {correction.suggestions.length > 0 && (
        <div className="flex flex-wrap items-center gap-2 px-1">
          <span className="text-sm text-muted-foreground">{strings.searchDidYouMean}</span>
          {correction.suggestions.map((suggestion) => (
            <Button
              key={suggestion.id}
              type="button"
              variant="outline"
              size="sm"
              onClick={() => {
                onSuggestionClick(suggestion)
              }}
            >
              {suggestion.name}
            </Button>
          ))}
        </div>
      )}
    </div>
  )
}
