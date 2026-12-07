/** A CSS variable on <html> in pixels, as useElementSizeVariable sets them; 0 while it isn't set. */
export function cssPixels(variable: string): number {
  return parseFloat(getComputedStyle(document.documentElement).getPropertyValue(variable)) || 0
}
