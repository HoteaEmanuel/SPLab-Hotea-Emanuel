import { Link, useParams } from 'react-router'
import { ApiError } from '@/api/client'
import { AppHeader } from '@/components/AppHeader'
import { PlanetLoader } from '@/components/PlanetLoader'
import { Card, CardContent, CardHeader, CardTitle } from '@/components/ui/card'
import { SimulationPanel } from '../simulation/SimulationPanel'
import { useSimulation } from '../simulation/queries/useSimulation'
import { useSummary } from './queries/useSummary'
import { useTree } from './queries/useTree'
import { SummaryCard } from './SummaryCard'
import { TreeView } from './TreeView'
import { UndoRedoBar } from './UndoRedoBar'

export function MissionPage() {
  const missionId = Number(useParams().id)
  const tree = useTree(missionId)
  const summary = useSummary(missionId)
  const simulation = useSimulation(missionId)

  if (tree.error || summary.error) {
    const error = tree.error ?? summary.error
    const notFound = error instanceof ApiError && error.status === 404
    return (
      <>
        <AppHeader />
        <main className="mx-auto grid max-w-3xl gap-3 px-5 py-10">
          <h1 className="font-num text-3xl font-semibold">{notFound ? 'Mission not found' : 'Could not load the mission'}</h1>
          {!notFound && <p className="text-over-ink">{error?.message}</p>}
          <Link to="/" className="text-cobalt-ink hover:underline">
            Back to all missions
          </Link>
        </main>
      </>
    )
  }

  if (!tree.data || !summary.data) {
    return (
      <>
        <AppHeader />
        <PlanetLoader label="Loading mission" />
      </>
    )
  }

  return (
    <>
      <AppHeader
        crumbs={
          <>
            <Link to="/" className="text-ink-2 hover:underline">
              Missions
            </Link>
            <span aria-hidden="true">/</span>
            <b className="truncate font-semibold text-ink">{tree.data.name}</b>
          </>
        }
        actions={<UndoRedoBar missionId={missionId} />}
      />
      <main className="grid items-start gap-4 p-4 lg:grid-cols-[minmax(300px,360px)_minmax(0,1fr)_minmax(260px,320px)]">
        <Card className="order-3 lg:order-none">
          <CardHeader>
            <CardTitle>Plan</CardTitle>
          </CardHeader>
          <CardContent>
            <TreeView
              missionId={missionId}
              tree={tree.data}
              phaseStatus={simulation.data && simulation.data.mode !== 'IDLE' ? simulation.data.phaseStatus : undefined}
            />
          </CardContent>
        </Card>
        <div className="order-1 lg:order-none">
          <SimulationPanel missionId={missionId} tree={tree.data} summary={summary.data} />
        </div>
        <div className="order-2 lg:order-none">
          <SummaryCard tree={tree.data} summary={summary.data} />
        </div>
      </main>
    </>
  )
}
