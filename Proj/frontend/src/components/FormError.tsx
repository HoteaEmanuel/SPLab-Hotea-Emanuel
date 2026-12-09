import { ApiError } from '@/api/client'
import { Alert, AlertDescription } from '@/components/ui/alert'

// The server's answer to a rejected form: its message, plus the validation rule that refused it (422).
export function FormError({ error }: { error: unknown }) {
  if (!error) return null

  const message = error instanceof Error ? error.message : 'Something went wrong'
  const rule = error instanceof ApiError ? error.rule : null

  return (
    <Alert variant="destructive">
      <AlertDescription>
        {message}
        {rule && <code className="ml-2 rounded bg-destructive/15 px-1.5 py-0.5 text-xs">{rule}</code>}
      </AlertDescription>
    </Alert>
  )
}
