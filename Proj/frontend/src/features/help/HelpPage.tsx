import type { ReactNode } from 'react'
import { Link } from 'react-router'
import { AppHeader } from '@/components/AppHeader'
import { Card, CardContent, CardHeader, CardTitle } from '@/components/ui/card'

function Section({ title, children }: { title: string; children: ReactNode }) {
  return (
    <Card>
      <CardHeader>
        <CardTitle className="font-num text-2xl">{title}</CardTitle>
      </CardHeader>
      <CardContent className="grid gap-3 text-ink-2">{children}</CardContent>
    </Card>
  )
}

function Term({ name, children }: { name: string; children: ReactNode }) {
  return (
    <li>
      <b className="text-ink">{name}</b> {children}
    </li>
  )
}

export function HelpPage() {
  return (
    <>
      <AppHeader
        crumbs={
          <>
            <Link to="/" className="hover:underline">
              Missions
            </Link>
            <span aria-hidden="true">/</span>
            <b className="font-semibold text-ink">How it works</b>
          </>
        }
      />
      <main className="mx-auto grid max-w-3xl gap-6 px-5 py-8">
        <div className="grid gap-1.5">
          <h1 className="font-num text-4xl font-semibold">How it works</h1>
          <p className="text-ink-2">
            A short guide: what a mission is, how to plan one, and how to replay it.
          </p>
        </div>

        <Section title="The idea">
          <p>
            You plan a space mission, check that it fits in the fuel tank and the delta-v budget, and then replay it
            step by step to see what happens, including random failures.
          </p>
          <p>
            <b className="text-ink">Delta-v</b> is how much the spacecraft can change its speed, in metres per second.
            Every burn spends some of it, and some fuel. If the plan needs more than the budget, the mission is not
            feasible.
          </p>
        </Section>

        <Section title="How a mission is built">
          <p>A mission is a tree, from big to small:</p>
          <ul className="grid gap-1.5 pl-5 [&>li]:list-disc">
            <Term name="Mission">has a fuel capacity (kg) and a delta-v budget (m/s).</Term>
            <Term name="Phase">is one leg of the trip, from one place to another (for example Earth to low Earth orbit).</Term>
            <Term name="Maneuver">is one action inside a phase (for example a burn or a coast).</Term>
            <Term name="Item">is a detail of a maneuver: fuel used, delta-v used, duration, a note or a diagram.</Term>
          </ul>
          <p>Totals are added up the tree, so each phase and the whole mission show their own fuel, delta-v and time.</p>
        </Section>

        <Section title="Plan a mission">
          <ol className="grid gap-1.5 pl-5 [&>li]:list-decimal">
            <li>On the Missions page, create a mission or open one of the demo missions.</li>
            <li>
              In the Plan panel press <b className="text-ink">+ Add phase</b>, then add maneuvers to it, then add items
              to each maneuver.
            </li>
            <li>
              Watch the Summary panel: it shows fuel and delta-v used against the budget. If a budget is passed, it
              names the maneuver where that happens.
            </li>
            <li>
              Made a mistake? <b className="text-ink">Undo</b> and <b className="text-ink">Redo</b> at the top of the
              page step through your changes.
            </li>
          </ol>
          <p>
            The server checks every change. If it is refused (for example more fuel than the tank holds, or two phases
            with the same name) the reason appears next to the form and nothing is changed.
          </p>
        </Section>

        <Section title="Run the simulation">
          <p>The Simulation panel replays the plan one maneuver at a time.</p>
          <ul className="grid gap-1.5 pl-5 [&>li]:list-disc">
            <Term name="Step">moves to the next maneuver.</Term>
            <Term name="Back">goes to the previous one. Fuel used is given back.</Term>
            <Term name="Play / Pause">runs the steps automatically, or stops where it is.</Term>
            <Term name="Click a maneuver">in the strip below the map to jump straight to it.</Term>
            <Term name="Restart">starts the run again from the beginning.</Term>
            <Term name="Stop & reset">ends the run and puts every phase back to planned.</Term>
          </ul>
          <p>
            The map shows the spacecraft travelling between places. Maneuvers turn red once fuel or delta-v goes over
            the budget. The event log lists what happened, live.
          </p>
        </Section>

        <Section title="Incidents">
          <p>
            Things can go wrong during a run. Incidents appear at random, and you can also trigger one yourself with
            the buttons under <b className="text-ink">Inject an incident</b>. You can set how often random ones happen
            (Off, Rare, Normal, Frequent) before the run starts.
          </p>
          <ul className="grid gap-1.5 pl-5 [&>li]:list-disc">
            <Term name="Info and warning">incidents may cost fuel or delta-v, which can push the mission over budget.</Term>
            <Term name="Critical">incidents abort the mission. Use Step back to return to before it, or Restart.</Term>
          </ul>
        </Section>

        <Section title="Good to know">
          <ul className="grid gap-1.5 pl-5 [&>li]:list-disc">
            <li>
              While a run is under way (also after it finished or aborted) editing is locked. Press Stop &amp; reset
              to edit again.
            </li>
            <li>Missions are saved, so they are still there after a restart.</li>
            <li>The Sandbox demo mission is empty: a good place to try planning from scratch.</li>
          </ul>
        </Section>

        <p>
          <Link to="/" className="text-signal hover:underline">
            ← Back to the missions
          </Link>
        </p>
      </main>
    </>
  )
}
