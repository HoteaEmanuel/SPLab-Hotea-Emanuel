import type { SimulationState } from '@/api/types'
import { Button } from '@/components/ui/button'
import type { FlatManeuver } from '../plan/tree'
import { AlarmPanel } from './AlarmPanel'
import { BackIcon, RestartIcon, StopIcon } from './icons'

interface Props {
  state: SimulationState
  maneuvers: FlatManeuver[]
  disabled: boolean
  onBack: () => void
  onRestart: () => void
  onStop: () => void
}

// FINISHED and ABORTED runs still count as under way (edits refused) until Stop & reset,
// so the banner says what happened and offers the next step.
export function RunBanner({ state, maneuvers, disabled, onBack, onRestart, onStop }: Props) {
  if (state.mode === 'FINISHED') {
    return (
      <AlarmPanel
        tone="success"
        title="Mission complete"
        actions={
          <>
            <Button disabled={disabled} onClick={onRestart}>
              <RestartIcon /> Restart
            </Button>
            <Button variant="outline" disabled={disabled} onClick={onStop}>
              <StopIcon /> Stop & reset
            </Button>
          </>
        }
      >
        Restart to run it again, or stop and reset to edit the plan.
      </AlarmPanel>
    )
  }
  if (state.mode === 'ABORTED') {
    const critical = [...state.incidents].reverse().find((i) => i.severity === 'CRITICAL')
    const where = maneuvers.find((m) => m.id === critical?.maneuverId)?.name
    return (
      <AlarmPanel
        tone="critical"
        title={`MISSION ABORTED${where ? ` at "${where}"` : ''}`}
        actions={
          <>
            <Button variant="outline" disabled={disabled || state.cursor <= 0} onClick={onBack}>
              <BackIcon /> Step back
            </Button>
            <Button disabled={disabled} onClick={onRestart}>
              <RestartIcon /> Restart
            </Button>
            <Button variant="outline" disabled={disabled} onClick={onStop}>
              <StopIcon /> Stop & reset
            </Button>
          </>
        }
      >
        {critical?.message ?? 'A critical incident ended the run.'}
      </AlarmPanel>
    )
  }
  return null
}
