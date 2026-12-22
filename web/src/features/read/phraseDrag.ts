import { useState, useSyncExternalStore } from 'react'

/*
 * Why: a phrase opens its panel at its first word, while the pointer still drags or the finger is still down. A panel
 * showing then would cover the text the drag is going to, or move it from under the pointer where it sits beside the
 * text, so it waits for the drag to end. The reader and the panel are two routes, so they share it here.
 */
let isDragging = false
const listeners = new Set<() => void>()

export function setPhraseDragging(next: boolean): void {
  if (isDragging === next) return
  isDragging = next
  listeners.forEach((listener) => {
    listener()
  })
}

function subscribe(listener: () => void): () => void {
  listeners.add(listener)
  return () => {
    listeners.delete(listener)
  }
}

/** True while a pointer that selects a phrase drags or holds. */
export function useIsPhraseDragging(): boolean {
  return useSyncExternalStore(subscribe, () => isDragging)
}

/** False until the drag a panel opened in ends; a panel that already shows stays through the next drags. */
export function useShownAfterPhraseDrag(): boolean {
  const isDraggingNow = useIsPhraseDragging()
  const [hasShown, setHasShown] = useState(!isDraggingNow)
  if (!hasShown && !isDraggingNow) setHasShown(true)
  return hasShown || !isDraggingNow
}
