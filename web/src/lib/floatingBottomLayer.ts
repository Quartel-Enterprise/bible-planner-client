/*
 * Why: the layer of what floats over the page's bottom (the snackbar, the new version banner): above the overlays, the
 * bars and the chat's composer, which set these variables (useElementSizeVariable), centered on the content beside the
 * rail, and letting clicks through around what it holds. One constant, so a new overlay is accounted for in both.
 */
export const FLOATING_BOTTOM_LAYER =
  'pointer-events-none fixed right-0 left-[var(--rail-width,0px)] bottom-[calc(1rem+max(var(--bottom-overlay-height,0px),var(--reader-bar-height,0px))+var(--bottom-bar-height,0px)+var(--composer-height,0px)+var(--mini-player-height,0px))] px-4'
