import { useEffect, useRef, type RefObject } from 'react'

/*
 * Why: React's onChange fires on every step of a drag, while the browser's own change event fires once per drag,
 * wherever the pointer is let go, and once per key step, so what a slider sends is sent once.
 */
export function useRangeCommit(inputRef: RefObject<HTMLInputElement | null>, onCommit: (value: number) => void) {
  const onCommitRef = useRef(onCommit)
  useEffect(() => {
    onCommitRef.current = onCommit
  })
  useEffect(() => {
    const input = inputRef.current
    if (!input) return
    const onRelease = () => {
      onCommitRef.current(Number(input.value))
    }
    input.addEventListener('change', onRelease)
    return () => {
      input.removeEventListener('change', onRelease)
    }
  }, [inputRef])
}
