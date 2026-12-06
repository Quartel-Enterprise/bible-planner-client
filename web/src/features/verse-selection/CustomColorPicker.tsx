import { useId, useState, type CSSProperties } from 'react'

import { Button } from '@/components/ui/button'
import { Input } from '@/components/ui/input'
import { useMessages } from '@/i18n/I18nProvider'
import type { ColorCodeErrorKey } from '@/i18n/messages'
import { customSwatch, DEFAULT_CUSTOM_SATURATION } from '@/lib/highlightColors'
import { hasKey } from '@/lib/keyed'
import type { CustomColorPickerState, VerseSelectionEvents } from './model'

// Why: the sliders have no saturation control yet, so they mix at the one every custom color had before.
const SATURATION = DEFAULT_CUSTOM_SATURATION
// Why: the other UIs' range: below 30 the text gets hard to read on the color, above 85 the color barely shows.
const MIN_LIGHTNESS = 30
const MAX_LIGHTNESS = 85
// Why: the lightness track runs past the range, so its light end doesn't look washed out at the thumb.
const LIGHTNESS_TRACK_END = 88
const hueTrack = 'linear-gradient(to right, #FF5555, #FFFF55, #55FF55, #55FFFF, #5555FF, #FF55FF, #FF5555)'

const sliderClass =
  'h-3 w-full cursor-pointer appearance-none rounded-full outline-none focus-visible:ring-[3px] focus-visible:ring-ring/50 [&::-moz-range-thumb]:size-6 [&::-moz-range-thumb]:rounded-full [&::-moz-range-thumb]:border-0 [&::-moz-range-thumb]:bg-white [&::-moz-range-thumb]:shadow [&::-webkit-slider-thumb]:size-6 [&::-webkit-slider-thumb]:appearance-none [&::-webkit-slider-thumb]:rounded-full [&::-webkit-slider-thumb]:bg-white [&::-webkit-slider-thumb]:shadow'

function Slider({
  label,
  value,
  min,
  max,
  track,
  onChange,
}: {
  label: string
  value: number
  min: number
  max: number
  track: string
  onChange: (value: number) => void
}) {
  const id = useId()
  const style: CSSProperties = { background: track }
  return (
    <div className="flex flex-col gap-1.5">
      <label htmlFor={id} className="text-xs text-muted-foreground">
        {label}
      </label>
      <input
        id={id}
        type="range"
        min={min}
        max={max}
        step={1}
        value={value}
        className={sliderClass}
        style={style}
        onChange={(event) => {
          onChange(Number(event.target.value))
        }}
      />
    </div>
  )
}

/*
 * Why: the color as a hex or RGB code, for who has one to paste. The ViewModel reads the code and moves the sliders to
 * the nearest mix; the field keeps its own text while the user types, so the caret never jumps, and shows the
 * ViewModel's code only after the sliders moved.
 */
function CodeField({
  value,
  error,
  onChange,
}: {
  value: string
  error: string | null | undefined
  onChange: (code: string) => void
}) {
  const strings = useMessages().verseSelection
  const id = useId()
  const errorId = useId()
  const errors = strings.colorCodeErrors
  const message = hasKey<ColorCodeErrorKey>(errors, error) ? errors[error] : undefined
  return (
    <div className="flex flex-col gap-1.5">
      <label htmlFor={id} className="text-xs text-muted-foreground">
        {strings.colorCode}
      </label>
      <Input
        id={id}
        value={value}
        placeholder="#3A7BD5"
        autoCapitalize="off"
        autoComplete="off"
        autoCorrect="off"
        spellCheck={false}
        aria-invalid={error ? true : undefined}
        aria-describedby={message ? errorId : undefined}
        className="bg-background font-mono"
        onChange={(event) => {
          onChange(event.target.value)
        }}
      />
      {message && (
        <p id={errorId} role="alert" className="text-xs text-destructive">
          {message}
        </p>
      )}
    </div>
  )
}

/*
 * Why: mixes a custom color from a hue and a lightness, or from a typed code. The sliders keep what the user drags and send each step to the ViewModel, whose
 * state arrives after the next input event, so they never wait on its echo; the code field keeps what is typed the same
 * way. Whichever spoke last is the one kept, and the other follows the ViewModel: the sliders after a code, the code
 * after a drag. The picker opens anew (remounting) on each color.
 */
export function CustomColorPicker({
  picker,
  events,
}: {
  picker: CustomColorPickerState
  events: VerseSelectionEvents
}) {
  const strings = useMessages().verseSelection
  const [isTyping, setIsTyping] = useState(false)
  const [draggedHue, setDraggedHue] = useState(picker.hue)
  const [draggedLightness, setDraggedLightness] = useState(picker.lightness)
  // Why: a picker that opens again on a typed color shows its saturation until the sliders mix another.
  const [draggedSaturation, setDraggedSaturation] = useState(picker.saturation)
  const [typedCode, setTypedCode] = useState(picker.code)
  const hue = isTyping ? picker.hue : draggedHue
  const lightness = isTyping ? picker.lightness : draggedLightness
  const drag = (nextHue: number, nextLightness: number) => {
    setIsTyping(false)
    setDraggedHue(nextHue)
    setDraggedLightness(nextLightness)
    setDraggedSaturation(SATURATION)
    events.handleCustomColorChange(nextHue, SATURATION, nextLightness)
  }
  return (
    <div className="flex flex-col gap-3 rounded-2xl bg-muted px-4 py-3.5">
      <div className="flex items-center gap-3.5">
        <span
          aria-hidden
          className="size-12 shrink-0 rounded-full border-2 border-black/10"
          style={{ backgroundColor: customSwatch(hue, isTyping ? picker.saturation : draggedSaturation, lightness) }}
        />
        <div className="flex min-w-0 flex-1 flex-col gap-2">
          <Slider
            label={strings.hue}
            value={hue}
            min={0}
            max={360}
            track={hueTrack}
            onChange={(next) => {
              drag(next, lightness)
            }}
          />
          <Slider
            label={strings.lightness}
            value={lightness}
            min={MIN_LIGHTNESS}
            max={MAX_LIGHTNESS}
            track={`linear-gradient(to right, ${customSwatch(hue, SATURATION, MIN_LIGHTNESS)}, ${customSwatch(hue, SATURATION, LIGHTNESS_TRACK_END)})`}
            onChange={(next) => {
              drag(hue, next)
            }}
          />
        </div>
      </div>
      <CodeField
        value={isTyping ? typedCode : picker.code}
        error={picker.codeError}
        onChange={(code) => {
          setIsTyping(true)
          setTypedCode(code)
          events.handleCustomColorCodeChange(code)
        }}
      />
      <div className="flex gap-2">
        <Button
          variant="outline"
          className="flex-1"
          onClick={() => {
            events.handleCustomColorCancel()
          }}
        >
          {strings.cancel}
        </Button>
        <Button
          className="flex-1"
          disabled={!picker.isApplyEnabled}
          onClick={() => {
            events.handleCustomColorApply()
          }}
        >
          {strings.applyColor}
        </Button>
      </div>
    </div>
  )
}
