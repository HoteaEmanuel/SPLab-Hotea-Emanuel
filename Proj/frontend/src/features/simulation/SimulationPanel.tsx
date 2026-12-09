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
import { BackIcon, PauseIcon, PlayIcon, RestartIcon, StepIcon, StopIcon } from './icons'
import { IncidentPanel } from './IncidentPanel'
import { LatestIncident } from './LatestIncident'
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

// The main transport buttons: tall, with an icon, so they are the first thing the eye finds.
const deckButton = 'h-14 gap-2 text-base'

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
        <RunBanner
          state={state}
          maneuvers={maneuvers}
          disabled={busy}
          onBack={() => doBack.mutate()}
          onRestart={() => doRestart.mutate()}
          onStop={() => doStop.mutate()}
        />
        <LatestIncident state={state} maneuvers={maneuvers} />
        <div className="grid gap-2">
          <div className="grid grid-cols-[1fr_1.6fr_1.6fr_1fr] gap-2">
            <Button className={deckButton} variant="outline" disabled={off || !underWay || state.cursor <= 0} onClick={() => doBack.mutate()}>
              <BackIcon className="size-5" /> Back
            </Button>
            <Button className={deckButton} disabled={off || state.mode === 'PLAYING' || ended} onClick={() => doPlay.mutate()}>
              <PlayIcon className="size-5" /> Play
            </Button>
            <Button className={deckButton} variant="outline" disabled={off || state.mode !== 'PLAYING'} onClick={() => doPause.mutate()}>
              <PauseIcon className="size-5" /> Pause
            </Button>
            <Button className={deckButton} variant="outline" disabled={off || ended} onClick={() => doStep.mutate()}>
              <StepIcon className="size-5" /> Step
            </Button>
          </div>
          <div className="flex gap-2">
            <Button className="h-10 flex-1 gap-2 text-sm" variant="outline" disabled={off || !underWay} onClick={() => doRestart.mutate()}>
              <RestartIcon /> Restart
            </Button>
            <Button className="h-10 flex-1 gap-2 text-sm" variant="outline" disabled={busy || (!underWay && !needsReset)} onClick={() => doStop.mutate()}>
              <StopIcon /> {needsReset ? 'Reset' : 'Stop & reset'}
            </Button>
          </div>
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
        <IncidentPanel
          missionId={missionId}
          state={state}
          maneuvers={maneuvers}
          busy={busy}
          onInject={(input) => doInject.mutateAsync(input).catch(() => undefined)}
        />
        <EventLog tree={tree} />
      </CardContent>
    </Card>
  )
}
