import { cn } from '@/lib/utils'

const CODE_LENGTH = 6

interface Props {
  label: string
  code: string
  isReadOnly: boolean
  isInvalid: boolean
  /** The id of the text under the cells that says what went wrong, when there is one. */
  messageId: string | undefined
  onChange: (text: string) => void
}

/*
 * Why: one text field over six drawn cells, not six fields: a pasted code fills them all, Backspace walks back through
 * them and a screen reader hears one code instead of six unnamed letters. The field's own text and caret are
 * transparent, and the cell the next character goes in is drawn as focused.
 */
export function WatchCodeField({ label, code, isReadOnly, isInvalid, messageId, onChange }: Props) {
  return (
    <div className="group relative mx-auto w-fit max-w-full">
      <div aria-hidden className="flex justify-center gap-2">
        {Array.from({ length: CODE_LENGTH }, (_, index) => (
          <span
            key={index}
            className={cn(
              'flex h-14 w-11.5 min-w-0 items-center justify-center rounded-xl border border-input text-2xl font-semibold tabular-nums dark:bg-input/30',
              index === Math.min(code.length, CODE_LENGTH - 1) &&
                'group-focus-within:border-ring group-focus-within:ring-[3px] group-focus-within:ring-ring/50',
              isInvalid && 'border-2 border-destructive',
            )}
          >
            {code[index]}
          </span>
        ))}
      </div>
      <input
        type="text"
        aria-label={label}
        aria-invalid={isInvalid}
        aria-describedby={messageId}
        value={code}
        readOnly={isReadOnly}
        autoCapitalize="characters"
        autoComplete="off"
        autoCorrect="off"
        spellCheck={false}
        className="absolute inset-0 w-full cursor-text bg-transparent text-transparent caret-transparent outline-none selection:bg-transparent"
        // Why: the caret can't be seen, so a click on a cell or an arrow key never leaves it in the middle of the code.
        onSelect={({ currentTarget: field }) => {
          const { selectionStart, selectionEnd, value } = field
          if (selectionStart === selectionEnd && selectionEnd !== value.length) {
            field.setSelectionRange(value.length, value.length)
          }
        }}
        // Why: the caret is held at the end, so a code pasted over a full one would be cut off and the old one kept.
        onPaste={(event) => {
          if (isReadOnly || code.length < CODE_LENGTH) return
          event.preventDefault()
          onChange(event.clipboardData.getData('text'))
        }}
        onChange={(event) => {
          onChange(event.target.value)
        }}
      />
    </div>
  )
}
