// From Uiverse.io by maxyme_2567 - https://uiverse.io/maxyme_2567/honest-warthog-95
// MIT License, Copyright (c) maxyme_2567 (maxyme jarrier)
import './PlanetLoader.css'

// Pixel-art planet with orbiting moons, shown while a page waits for the server.
export function PlanetLoader({ label = 'Loading' }: { label?: string }) {
  return (
    <div role="status" className="flex flex-col items-center gap-3 py-10 text-ink-3">
      <div className="planet-loader" aria-hidden="true" />
      <span className="text-sm">{label}</span>
    </div>
  )
}
