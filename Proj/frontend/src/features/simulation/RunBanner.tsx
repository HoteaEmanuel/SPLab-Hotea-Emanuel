import type { SimulationState } from '@/api/types'
import { Alert, AlertDescription, AlertTitle } from '@/components/ui/alert'

// FINISHED and ABORTED runs still count as under way (edits refused) until Stop & reset.
export function RunBanner({ state }: { state: SimulationState }) {
  if (state.mode === 'FINISHED') {
    return (
      <Alert>
        <AlertTitle>Mission complete</AlertTitle>
        <AlertDescription>Stop and reset to edit the plan or run it again.</AlertDescription>
      </Alert>
    )
  }
  if (state.mode === 'ABORTED') {
    const critical = [...state.incidents].reverse().find((i) => i.severity === 'CRITICAL')
    return (
      <Alert variant="destructive">
        <AlertTitle>Mission aborted</AlertTitle>
        <AlertDescription>{critical?.message ?? 'A critical incident ended the run.'}</AlertDescription>
      </Alert>
    )
  }
  return null
}
