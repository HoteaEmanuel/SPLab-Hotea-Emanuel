import type { ComponentType } from 'react'
import { Earth } from './Earth'
import { Mars } from './Mars'
import { Moon } from './Moon'
import { Venus } from './Venus'

// Art for the bodies of the location catalog, keyed by the catalog code. A body without art here is
// still drawn on the map (as a plain disc), so adding a body to the backend never breaks the page.
export const BODY_ART: Record<string, ComponentType<{ size?: number }>> = {
  EARTH: Earth,
  MOON: Moon,
  MARS: Mars,
  VENUS: Venus,
}

// Size of each body relative to Earth, softened so the Moon stays readable.
export const BODY_SCALE: Record<string, number> = {
  EARTH: 1,
  VENUS: 0.95,
  MARS: 0.64,
  MOON: 0.5,
}

export const DEFAULT_SCALE = 0.7
