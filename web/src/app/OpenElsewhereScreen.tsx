import { Button } from '@/components/ui/button'
import { useMessages } from '@/i18n/I18nProvider'

/** What a tab shows while another one runs the app, with the way to use it here instead. */
export function OpenElsewhereScreen({ onTakeOver }: { onTakeOver: () => void }) {
  const { openElsewhere } = useMessages()
  return (
    <main className="mx-auto flex min-h-svh max-w-md flex-col items-center justify-center gap-4 px-4 text-center">
      <h1 className="text-lg font-semibold">{openElsewhere.title}</h1>
      <p className="text-muted-foreground">{openElsewhere.message}</p>
      <Button onClick={onTakeOver}>{openElsewhere.takeOver}</Button>
    </main>
  )
}
