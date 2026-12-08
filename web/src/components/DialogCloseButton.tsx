import { X } from 'lucide-react'

import { Button } from '@/components/ui/button'
import { useMessages } from '@/i18n/I18nProvider'
import { cn } from '@/lib/utils'

/** The X at the top right of a dialog whose only way out is closing it. */
export function DialogCloseButton({ onClick, className }: { onClick: () => void; className?: string }) {
  const { close } = useMessages()
  return (
    <Button
      type="button"
      variant="ghost"
      size="icon"
      data-dialog-close
      aria-label={close}
      className={cn('shrink-0', className)}
      onClick={onClick}
    >
      <X aria-hidden className="size-5" />
    </Button>
  )
}
