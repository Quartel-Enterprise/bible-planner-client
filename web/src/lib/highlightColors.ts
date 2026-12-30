import type { HighlightPresetKey } from '@/i18n/messages'

// Why: the swatches and background opacities of android/designsystem's HighlightColorExtensions, so highlights match the apps.
const presetHighlights: Record<HighlightPresetKey, { swatch: string; alpha: number }> = {
  teal: { swatch: '#26C6DA', alpha: 0.3 },
  green: { swatch: '#66BB6A', alpha: 0.3 },
  yellow: { swatch: '#E0CC30', alpha: 0.35 },
  pink: { swatch: '#EC6FA8', alpha: 0.3 },
  orange: { swatch: '#FF9E5E', alpha: 0.32 },
  purple: { swatch: '#B388F5', alpha: 0.32 },
}

// Why: the saturation every custom color had before one could be stored, which a key without leading zeros still means.
export const DEFAULT_CUSTOM_SATURATION = 80
const SATURATION_CODES = 101
const CUSTOM_BACKGROUND_ALPHA = 0.35

/** Whether a HighlightColor key or preset names one of the presets. */
export function isHighlightPreset(key: string | null | undefined): key is HighlightPresetKey {
  return key != null && Object.hasOwn(presetHighlights, key)
}

/** A preset's solid swatch, as a hex color. */
export function presetSwatch(preset: HighlightPresetKey): string {
  return presetHighlights[preset].swatch
}

/** The translucent background a passage highlighted with a preset is drawn on. */
export function presetBackground(preset: HighlightPresetKey): string {
  const { swatch, alpha } = presetHighlights[preset]
  const red = parseInt(swatch.slice(1, 3), 16)
  const green = parseInt(swatch.slice(3, 5), 16)
  const blue = parseInt(swatch.slice(5, 7), 16)
  return `rgb(${String(red)} ${String(green)} ${String(blue)} / ${String(alpha)})`
}

/** A custom color's solid swatch, from its hue (0-360), saturation and lightness (0-100). */
export function customSwatch(hue: number, saturation: number, lightness: number): string {
  return `hsl(${String(hue)} ${String(saturation)}% ${String(lightness)}%)`
}

/** The translucent background a passage highlighted with a custom color is drawn on. */
export function customBackground(hue: number, saturation: number, lightness: number): string {
  return `hsl(${String(hue)} ${String(saturation)}% ${String(lightness)}% / ${String(CUSTOM_BACKGROUND_ALPHA)})`
}

/** A highlight color: a preset's key ("teal"), or a custom color's hue (0 to 360), saturation and lightness (0 to 100). */
export interface HighlightColor {
  /** The stored key, which the color filter sends back. */
  readonly key: string
  readonly preset: string | null | undefined
  readonly hue: number | null | undefined
  readonly saturation: number | null | undefined
  readonly lightness: number | null | undefined
}

/** The preset a color is, null for a custom color and for a preset this app doesn't know yet. */
export function presetOf(color: HighlightColor): HighlightPresetKey | null {
  return isHighlightPreset(color.preset) ? color.preset : null
}

/*
 * Why: the same colors the shared UI's HighlightColorExtensions draw, so a highlight looks alike on every platform: a
 * preset's swatch, or a custom color's hue, saturation and lightness. An unknown preset shows as grey.
 */
export function swatchColor(color: HighlightColor): string {
  const preset = presetOf(color)
  if (preset) return presetSwatch(preset)
  if (color.hue != null && color.lightness != null) return customSwatch(color.hue, color.saturation ?? DEFAULT_CUSTOM_SATURATION, color.lightness)
  return 'rgb(128 128 128)'
}

/** The translucent color a highlighted passage's tile is filled with, the tint of its swatch. */
export function highlightBackground(color: HighlightColor): string {
  const preset = presetOf(color)
  if (preset) return presetBackground(preset)
  if (color.hue != null && color.lightness != null) {
    return customBackground(color.hue, color.saturation ?? DEFAULT_CUSTOM_SATURATION, color.lightness)
  }
  return 'rgb(128 128 128 / 0.3)'
}

// Why: the last digit is the number itself, so "000" is a zero with two leading zeros.
function leadingZeros(part: string): number {
  return /^0*/.exec(part.slice(0, -1))?.[0].length ?? 0
}

/*
 * Why: as HighlightColor.fromKey reads it. App versions up to 2.15 only read "c:<int>:<int>", so the saturation is
 * written as leading zeros they ignore: the tens of (saturation - 80) mod 101 before the hue, its units before the
 * lightness. Zeros no version writes mean the default.
 */
export function customKeySaturation(huePart: string, lightnessPart: string): number {
  const units = leadingZeros(lightnessPart)
  const code = leadingZeros(huePart) * 10 + units
  if (units >= 10 || code >= SATURATION_CODES) return DEFAULT_CUSTOM_SATURATION
  return (DEFAULT_CUSTOM_SATURATION + code) % SATURATION_CODES
}
