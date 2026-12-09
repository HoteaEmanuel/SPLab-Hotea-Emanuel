import type { ReactNode } from 'react'
import { Earth } from './Earth'
import { Mars } from './Mars'
import { Moon } from './Moon'
import { Spacecraft } from './Spacecraft'
import { Venus } from './Venus'

function Figure({ name, note, children }: { name: string; note: string; children: ReactNode }) {
  return (
    <figure className="panel grid justify-items-center gap-2 rounded-xl p-5">
      {children}
      <figcaption className="text-center">
        <b className="font-num text-xl">{name}</b>
        <p className="text-sm text-ink-3">{note}</p>
      </figcaption>
    </figure>
  )
}

// Dev-only page (route /gallery) for judging the art on its own and at map sizes.
export function ArtGallery() {
  return (
    <main className="mx-auto grid max-w-6xl gap-6 p-6">
      <h1 className="font-num text-3xl font-semibold">Art gallery</h1>
      <div className="grid gap-4 sm:grid-cols-2 lg:grid-cols-4">
        <Figure name="Earth" note="Ocean, continents, ice caps, drifting clouds">
          <Earth />
        </Figure>
        <Figure name="Moon" note="Maria, craters, Tycho rays">
          <Moon />
        </Figure>
        <Figure name="Mars" note="Dust terrain, canyon, polar caps">
          <Mars />
        </Figure>
        <Figure name="Venus" note="Twisted acid cloud bands">
          <Venus />
        </Figure>
      </div>

      <section className="panel grid gap-4 rounded-xl p-5">
        <h2 className="font-num text-xl">Map sizes</h2>
        <div className="flex flex-wrap items-end gap-6">
          {[64, 96, 128].map((s) => (
            <div key={s} className="flex items-end gap-3">
              <Earth size={s} />
              <Moon size={s} />
              <Mars size={s} />
              <Venus size={s} />
            </div>
          ))}
        </div>
      </section>

      <section className="panel flex flex-wrap items-center gap-10 rounded-xl p-5">
        <Spacecraft size={220} />
        <Spacecraft size={220} burning />
        <Spacecraft size={90} burning />
      </section>
    </main>
  )
}
