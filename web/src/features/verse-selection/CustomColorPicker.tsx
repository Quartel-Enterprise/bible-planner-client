import { useId, useRef, useState, type CSSProperties, type PointerEvent } from 'react'

import { Button } from '@/components/ui/button'
import { Input } from '@/components/ui/input'
import { useMessages } from '@/i18n/I18nProvider'
import type { ColorCodeErrorKey } from '@/i18n/messages'
import { clamp } from '@/lib/clamp'
import { customSwatch } from '@/lib/highlightColors'
import { hasKey } from '@/lib/keyed'
import type { CustomColorPickerState, VerseSelectionEvents } from './model'

const hueTrack = 'linear-gradient(to right, #FF5555, #FFFF55, #55FF55, #55FFFF, #5555FF, #FF55FF, #FF5555)'
const MID_LIGHTNESS = 50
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

interface SquareRanges {
  minSaturation: number
  maxSaturation: number
  minLightness: number
  maxLightness: number
}

// Why: where a value sits in its range, from 0 to 1; an empty range puts it at the start.
function fraction(value: number, min: number, max: number): number {
  return max > min ? clamp((value - min) / (max - min), 0, 1) : 0
}

function overlay(lightness: number): string {
  const distance = (lightness - MID_LIGHTNESS) / (100 - MID_LIGHTNESS)
  return distance >= 0 ? `rgb(255 255 255 / ${String(distance)})` : `rgb(0 0 0 / ${String(-distance)})`
}

/*
 * Why: the square's colors are exact with two gradients: the hue at mid lightness from the least to the most
 * saturated, under white fading out from the top and black fading in to the bottom. Each half fades to its own color at
 * no opacity, since fading white straight into black greys the middle.
 */
function squareBackground(hue: number, ranges: SquareRanges): string {
  const middle = (1 - fraction(MID_LIGHTNESS, ranges.minLightness, ranges.maxLightness)) * 100
  const stops =
    middle > 0 && middle < 100
      ? `${overlay(ranges.maxLightness)}, rgb(255 255 255 / 0) ${String(middle)}%, rgb(0 0 0 / 0) ${String(middle)}%, ${overlay(ranges.minLightness)}`
      : `${overlay(ranges.maxLightness)}, ${overlay(ranges.minLightness)}`
  return `linear-gradient(to bottom, ${stops}), linear-gradient(to right, ${customSwatch(hue, ranges.minSaturation, MID_LIGHTNESS)}, ${customSwatch(hue, ranges.maxSaturation, MID_LIGHTNESS)})`
}

/*
 * Why: the saturation and brightness of the color, picked by pointer: saturation grows to the right and lightness to
 * the top. It shows only the colors the ranges allow, so every point can be kept and the thumb never jumps back. The
 * keyboard and screen readers get the same two values as two range inputs hidden over it, which every assistive
 * technology knows how to adjust; the square shows their focus.
 */
function SaturationLightnessSquare({
  hue,
  saturation,
  lightness,
  ranges,
  onChange,
}: {
  hue: number
  saturation: number
  lightness: number
  ranges: SquareRanges
  onChange: (saturation: number, lightness: number) => void
}) {
  const strings = useMessages().verseSelection
  // Why: the one pointer that is picking, so a second finger on the square doesn't fight it.
  const activePointer = useRef<number | null>(null)
  const pick = (event: PointerEvent<HTMLDivElement>) => {
    const box = event.currentTarget.getBoundingClientRect()
    if (box.width === 0 || box.height === 0) return
    const right = clamp((event.clientX - box.left) / box.width, 0, 1)
    const up = clamp(1 - (event.clientY - box.top) / box.height, 0, 1)
    // Why: sent even when nothing moved, since a press on the thumb after a typed code takes the color back.
    onChange(
      Math.round(ranges.minSaturation + right * (ranges.maxSaturation - ranges.minSaturation)),
      Math.round(ranges.minLightness + up * (ranges.maxLightness - ranges.minLightness)),
    )
  }
  const release = (event: PointerEvent<HTMLDivElement>) => {
    if (event.pointerId === activePointer.current) activePointer.current = null
  }
  // Why: the thumb stays whole inside the square, so at an edge it sits up to half its size off the pointer.
  const thumbStyle: CSSProperties = {
    left: `calc((100% - 1.375rem) * ${String(fraction(saturation, ranges.minSaturation, ranges.maxSaturation))})`,
    top: `calc((100% - 1.375rem) * ${String(1 - fraction(lightness, ranges.minLightness, ranges.maxLightness))})`,
  }
  return (
    <div role="group" aria-label={strings.saturationBrightness} dir="ltr" className="group relative">
      <div
        data-square
        className="relative h-40 w-full cursor-crosshair touch-none rounded-2xl select-none group-has-[:focus-visible]:ring-[3px] group-has-[:focus-visible]:ring-ring/50"
        style={{ background: squareBackground(hue, ranges) }}
        onPointerDown={(event) => {
          // Why: a right or middle click opens a menu or scrolls, it never picks a color.
          if (event.pointerType === 'mouse' && event.button !== 0) return
          if (activePointer.current !== null) return
          activePointer.current = event.pointerId
          event.currentTarget.setPointerCapture(event.pointerId)
          pick(event)
        }}
        onPointerMove={(event) => {
          if (event.pointerId === activePointer.current) pick(event)
        }}
        onPointerUp={release}
        onPointerCancel={release}
      >
        <span
          aria-hidden
          className="pointer-events-none absolute size-[1.375rem] rounded-full border-[3px] border-white ring-1 ring-black"
          style={thumbStyle}
        />
      </div>
      <input
        type="range"
        aria-label={strings.saturation}
        aria-valuetext={`${String(saturation)}%`}
        min={ranges.minSaturation}
        max={ranges.maxSaturation}
        step={1}
        value={saturation}
        className="sr-only"
        onChange={(event) => {
          onChange(Number(event.target.value), lightness)
        }}
      />
      <input
        type="range"
        aria-label={strings.brightness}
        aria-valuetext={`${String(lightness)}%`}
        min={ranges.minLightness}
        max={ranges.maxLightness}
        step={1}
        value={lightness}
        className="sr-only"
        onChange={(event) => {
          onChange(saturation, Number(event.target.value))
        }}
      />
    </div>
  )
}

/*
 * Why: the color as a hex or RGB code, for who has one to paste. The ViewModel reads the code and moves the square and
 * the hue bar to the nearest mix; the field keeps its own text while the user types, so the caret never jumps, and shows the
 * ViewModel's code only after they moved.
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
 * Why: mixes a custom color with a saturation and brightness square, a hue bar and a typed code, the three in step
 * through the ViewModel; only the lightness is limited, to where verse text stays legible. The square and the bar keep
 * what the user drags and send each step to the ViewModel, whose state arrives after the next input event, so they
 * never wait on its echo; the code field keeps what is typed the same way. Whichever spoke last is the one kept, and the
 * other follows the ViewModel: the square and the bar after a code, the code after a drag. The picker opens anew
 * (remounting) on each color.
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
  const [dragged, setDragged] = useState({
    hue: picker.hue,
    saturation: picker.saturation,
    lightness: picker.lightness,
  })
  const [typedCode, setTypedCode] = useState(picker.code)
  const { hue, saturation, lightness } = isTyping ? picker : dragged
  const drag = (next: { hue: number; saturation: number; lightness: number }) => {
    setIsTyping(false)
    setDragged(next)
    events.handleCustomColorChange(next.hue, next.saturation, next.lightness)
  }
  return (
    <div className="flex flex-col gap-3 rounded-2xl bg-muted px-4 py-3.5">
      <SaturationLightnessSquare
        hue={hue}
        saturation={saturation}
        lightness={lightness}
        ranges={picker}
        onChange={(nextSaturation, nextLightness) => {
          drag({ hue, saturation: nextSaturation, lightness: nextLightness })
        }}
      />
      <Slider
        label={strings.hue}
        value={hue}
        min={0}
        max={360}
        track={hueTrack}
        onChange={(next) => {
          drag({ hue: next, saturation, lightness })
        }}
      />
      <div className="flex items-start gap-3">
        <span
          aria-hidden
          className="mt-5 size-11 shrink-0 rounded-full border border-black/10"
          style={{ backgroundColor: customSwatch(hue, saturation, lightness) }}
        />
        <div className="min-w-0 flex-1">
          <CodeField
            value={isTyping ? typedCode : picker.code}
            error={picker.codeError}
            onChange={(code) => {
              setIsTyping(true)
              setTypedCode(code)
              events.handleCustomColorCodeChange(code)
            }}
          />
        </div>
      </div>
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
