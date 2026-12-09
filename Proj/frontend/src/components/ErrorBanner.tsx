import { Alert, AlertAction, AlertDescription } from '@/components/ui/alert'
import { Button } from '@/components/ui/button'
import { useUiStore } from '@/store/ui'

// Shows the one pending notice (set by reportError) until it is dismissed.
export function ErrorBanner() {
  const notice = useUiStore((state) => state.notice)
  const setNotice = useUiStore((state) => state.setNotice)

  if (!notice) return null

  return (
    <Alert variant="destructive" className="mx-4 mt-3 w-auto">
      <AlertDescription>{notice}</AlertDescription>
      <AlertAction>
        <Button size="sm" variant="ghost" onClick={() => setNotice(null)}>
          Dismiss
        </Button>
      </AlertAction>
    </Alert>
  )
}
