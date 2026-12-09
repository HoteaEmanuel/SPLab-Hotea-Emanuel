import { Link } from 'react-router'
import { AppHeader } from '@/components/AppHeader'
import { PlanetLoader } from '@/components/PlanetLoader'
import { Card, CardContent, CardFooter, CardHeader, CardTitle } from '@/components/ui/card'
import { fmt } from '@/format'
import { useMissions } from './queries/useMissions'
import { DeleteMissionButton } from './DeleteMissionButton'
import { MissionForm } from './MissionForm'

export function MissionListPage() {
  const { data: missions, isPending, error } = useMissions()

  return (
    <>
      <AppHeader
        crumbs={<b className="font-semibold text-ink">Missions</b>}
        actions={
          <Link to="/help" className="text-sm font-medium text-signal hover:underline">
            How it works
          </Link>
        }
      />
      <main className="mx-auto grid max-w-5xl gap-6 px-5 py-8">
        <div className="grid gap-1.5">
          <h1 className="font-num text-4xl font-semibold">Missions</h1>
          <p className="max-w-2xl text-ink-2">
            Plan a mission as phases, maneuvers and items, check that fuel and delta-v hold, then replay it step by
            step.{' '}
            <Link to="/help" className="text-signal hover:underline">
              New here? Read how it works.
            </Link>
          </p>
        </div>

        <MissionForm />

        {isPending && <PlanetLoader label="Loading missions" />}
        {error && <p className="text-over-ink">Could not load the missions: {error.message}</p>}
        {missions?.length === 0 && (
          <Card className="items-center py-10 text-center">
            <CardContent>
              <b className="block text-lg">No missions yet</b>
              <span className="text-ink-3">Create one above to start planning.</span>
            </CardContent>
          </Card>
        )}

        <section aria-label="Missions" className="grid gap-4 sm:grid-cols-2 lg:grid-cols-3">
          {missions?.map((mission) => (
            <Card key={mission.id} className="mission-card">
              <CardHeader>
                <CardTitle className="font-num text-2xl">
                  <Link to={`/missions/${mission.id}`} className="hover:underline">
                    {mission.name}
                  </Link>
                </CardTitle>
              </CardHeader>
              <CardContent className="grid grid-cols-2 gap-3">
                <div>
                  <b className="block font-num text-xl">{fmt(mission.fuelCapacityKg)}</b>
                  <span className="text-xs text-ink-3">kg fuel capacity</span>
                </div>
                <div>
                  <b className="block font-num text-xl">{fmt(mission.deltaVBudgetMps)}</b>
                  <span className="text-xs text-ink-3">m/s delta-v budget</span>
                </div>
              </CardContent>
              <CardFooter className="justify-between">
                <span className="text-sm text-ink-3">
                  {mission.phaseCount === 0
                    ? 'No phases yet'
                    : `${mission.phaseCount} ${mission.phaseCount === 1 ? 'phase' : 'phases'}`}
                </span>
                <DeleteMissionButton mission={mission} />
              </CardFooter>
            </Card>
          ))}
        </section>
      </main>
    </>
  )
}
