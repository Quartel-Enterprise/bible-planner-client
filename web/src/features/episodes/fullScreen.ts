/** Leaves the stage's full screen, where the browser has one open. */
export function exitFullScreen() {
  if (document.fullscreenElement) document.exitFullscreen().catch(() => undefined)
}
