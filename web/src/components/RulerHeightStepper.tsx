import { Minus, Plus } from 'lucide-react'

import { Button } from '@/components/ui/button'
import { useMessages } from '@/i18n/I18nProvider'

/** The reading ruler's band height as a stepper: the ruler's own bar and the appearance sheet both draw it. */
export function RulerHeightStepper({
  lines,
  minLines,
  maxLines,
  onStep,
}: {
  lines: number
  minLines: number
  maxLines: number
  onStep: (delta: number) => void
}) {
  const { read: strings } = useMessages()
  return (
    <div role="group" aria-label={strings.rulerHeight} className="flex">
      <Button
        variant="outline"
        size="icon"
        className="size-8 rounded-e-none"
        aria-label={strings.rulerDecreaseHeight}
        disabled={lines <= minLines}
        onClick={() => {
          onStep(-1)
        }}
      >
        <Minus aria-hidden />
      </Button>
      <span
        aria-live="polite"
        className="-ms-px flex h-8 min-w-[4.5rem] items-center justify-center border-y px-2.5 text-sm font-medium whitespace-nowrap"
      >
        {strings.rulerLines(lines)}
      </span>
      <Button
        variant="outline"
        size="icon"
        className="-ms-px size-8 rounded-s-none"
        aria-label={strings.rulerIncreaseHeight}
        disabled={lines >= maxLines}
        onClick={() => {
          onStep(1)
        }}
      >
        <Plus aria-hidden />
      </Button>
    </div>
  )
}
