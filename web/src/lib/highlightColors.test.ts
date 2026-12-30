import { describe, expect, it } from 'vitest'

import {
  customBackground,
  customKeySaturation,
  customSwatch,
  isHighlightPreset,
  presetBackground,
  presetSwatch,
  swatchColor,
} from './highlightColors'

describe('highlightColors', () => {
  it('recognizes the presets only', () => {
    expect(isHighlightPreset('teal')).toBe(true)
    expect(isHighlightPreset('blue')).toBe(false)
    expect(isHighlightPreset('toString')).toBe(false)
    expect(isHighlightPreset(null)).toBe(false)
  })

  it('draws a preset with its swatch and its background opacity', () => {
    expect(presetSwatch('yellow')).toBe('#E0CC30')
    expect(presetBackground('yellow')).toBe('rgb(224 204 48 / 0.35)')
    expect(presetBackground('teal')).toBe('rgb(38 198 218 / 0.3)')
  })

  it('draws a custom color at its saturation, its background translucent', () => {
    expect(customSwatch(200, 80, 50)).toBe('hsl(200 80% 50%)')
    expect(customBackground(200, 35, 50)).toBe('hsl(200 35% 50% / 0.35)')
  })

  it('draws a color by its preset\'s swatch, or by its own hue, saturation and lightness', () => {
    expect(swatchColor({ key: 'yellow', preset: 'yellow', hue: null, saturation: null, lightness: null })).toBe('#E0CC30')
    expect(swatchColor({ key: 'c:200:50', preset: null, hue: 200, saturation: 80, lightness: 50 })).toBe('hsl(200 80% 50%)')
  })

  it('draws an unknown preset grey', () => {
    expect(swatchColor({ key: 'blue', preset: 'blue', hue: null, saturation: null, lightness: null })).toBe(
      'rgb(128 128 128)',
    )
  })

  it('reads a custom key\'s saturation from its leading zeros, as HighlightColor does', () => {
    expect(customKeySaturation('265', '62')).toBe(80)
    expect(customKeySaturation('00240', '30')).toBe(100)
    expect(customKeySaturation('00210', '050')).toBe(0)
    expect(customKeySaturation('000000265', '00000062')).toBe(45)
    expect(customKeySaturation('00', '000')).toBe(92)
    expect(customKeySaturation('+20', '0150')).toBe(81)
  })

  it('reads zeros no version writes as the default saturation', () => {
    expect(customKeySaturation('00000000000210', '0000000000050')).toBe(80)
  })
})
