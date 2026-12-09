import { useIsMutating } from '@tanstack/react-query'
import { back, goTo, inject, pause, play, step } from '@/api/simulation'
import type { SummaryResponse, TreeNode } from '@/api/types'
import { Badge } from '@/components/ui/badge'
import { Button } from '@/components/ui/button'
import { Card, CardContent, CardHeader, CardTitle } from '@/components/ui/card'
import { fmt } from '@/format'
import { useUiStore } from '@/store/ui'
import { flattenManeuvers } from '../plan/tree'
import { EventLog } from './EventLog'
import { IncidentForm } from './IncidentForm'
import { ManeuverStrip } from './ManeuverStrip'
import { RouteMap } from './RouteMap'
import { useSimulationAction } from './mutations/useSimulationAction'
import { simulationKey } from './mutations/simulationKey'
import { useRestartSimulation } from './mutations/useRestartSimulation'
import { useStopSimulation } from './mutations/useStopSimulation'
import { useSimulation } from './queries/useSimulation'
import { RunBanner } from './RunBanner'
import { redFrom } from './strip'
import { useSimulationStream } from './useSimulationStream'

interface Props {
  missionId: number
  tree: TreeNode
  summary: SummaryResponse
}

export function SimulationPanel({ missionId, tree, summary }: Props) {
  const { data: state } = useSimulation(missionId)
  const busy = useIsMutating({ mutationKey: simulationKey(missionId) }) > 0
  const doStep = useSimulationAction(missionId, () => step(missionId))
  const doBack = useSimulationAction(missionId, () => back(missionId))
  const doPlay = useSimulationAction(missionId, () => play(missionId))
  const doPause = useSimulationAction(missionId, () => pause(missionId))
  const doGoTo = useSimulationAction(missionId, (maneuverId: number) => goTo(missionId, maneuverId))
  const doInject = useSimulationAction(missionId, (input: Parameters<typeof inject>[1]) => inject(missionId, input))
  const doStop = useStopSimulation(missionId)
  const doRestart = useRestartSimulation(missionId)

  const streamStatus = useUiStore((s) => s.streamStatus)
  // The server only streams a run that is under way.
  useSimulationStream(missionId, state !== undefined && state.mode !== 'IDLE')

  const maneuvers = flattenManeuvers(tree)
  if (!state) return <Card><CardContent>Loading simulation...</CardContent></Card>

  const empty = maneuvers.length === 0
  const ended = state.mode === 'FINISHED' || state.mode === 'ABORTED'
  const underWay = state.mode !== 'IDLE'
  // After a server restart phases can stay ACTIVE or COMPLETED with no run: Reset clears them.
  const needsReset = !underWay && tree.children.some((phase) => phase.data.status !== 'PLANNED')
  const off = busy || empty

  return (
    <Card>
      <CardHeader className="flex-row items-center justify-between">
        <CardTitle>Simulation</CardTitle>
        <Badge variant="outline">{state.mode}</Badge>
      </CardHeader>
      <CardContent className="grid gap-4">
        {empty && <p className="text-ink-3">Add a maneuver to simulate.</p>}
        <RouteMap tree={tree} state={state} redFrom={redFrom(summary, maneuvers)} />
        <RunBanner state={state} />
        <div className="flex flex-wrap gap-2">
          <Button size="sm" variant="outline" disabled={off || !underWay || state.cursor <= 0} onClick={() => doBack.mutate()}>
            Back
          </Button>
          <Button size="sm" disabled={off || state.mode === 'PLAYING' || ended} onClick={() => doPlay.mutate()}>
            Play
          </Button>
          <Button size="sm" variant="outline" disabled={off || state.mode !== 'PLAYING'} onClick={() => doPause.mutate()}>
            Pause
          </Button>
          <Button size="sm" variant="outline" disabled={off || ended} onClick={() => doStep.mutate()}>
            Step
          </Button>
          <Button size="sm" variant="outline" disabled={off || !underWay} onClick={() => doRestart.mutate()}>
            Restart
          </Button>
          <Button size="sm" variant="ghost" disabled={busy || (!underWay && !needsReset)} onClick={() => doStop.mutate()}>
            {needsReset ? 'Reset' : 'Stop & reset'}
          </Button>
        </div>
        {!empty && (
          <ManeuverStrip
            maneuvers={maneuvers}
            state={state}
            redFrom={redFrom(summary, maneuvers)}
            disabled={busy}
            onGoTo={(id) => doGoTo.mutate(id)}
          />
        )}
        <dl className="flex flex-wrap gap-6 font-num text-lg">
          <div>
            <dt className="text-xs text-ink-3 uppercase">Fuel left</dt>
            <dd>{fmt(state.fuelRemainingKg)} kg</dd>
          </div>
          <div>
            <dt className="text-xs text-ink-3 uppercase">Delta-v used</dt>
            <dd>{fmt(state.deltaVUsedMps)} m/s</dd>
          </div>
          <div>
            <dt className="text-xs text-ink-3 uppercase">Elapsed</dt>
            <dd>{fmt(state.elapsedHours)} h</dd>
          </div>
        </dl>
        {state.exceeded.length > 0 && (
          <div className="flex gap-2">
            {state.exceeded.map((r) => (
              <Badge key={r} className="bg-over-soft text-over-ink">
                {r === 'FUEL' ? 'Fuel' : 'Delta-v'} budget passed
              </Badge>
            ))}
          </div>
        )}
        {underWay && streamStatus === 'lost' && (
          <p className="text-sm text-active-ink">Live updates lost. The panel shows the last known state.</p>
        )}
        <EventLog tree={tree} />
        <IncidentForm disabled={off || !underWay || ended} onSubmit={(input) => doInject.mutateAsync(input).catch(() => undefined)} />
      </CardContent>
    </Card>
  )
}
