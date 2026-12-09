import { useId, type ReactNode } from 'react'
import './art.css'

// Every body is drawn in the same 200 x 200 box: the disc is centred at (100, 100) with radius 90 and the
// extra margin holds the atmosphere glow. The light always comes from the upper left, so all bodies agree.
export const CX = 100
export const CY = 100
export const R = 90

// ids from useId contain colons, which break url(#...) references in some browsers
export const useSvgId = () => useId().replace(/:/g, '')

interface SphereProps {
  label: string
  size?: number
  // glow colour around the limb and its strength (0 = none)
  atmosphere?: string
  glow?: number
  // how dark the night side gets (0 = flat, 1 = full terminator)
  night?: number
  // surface of the body, drawn inside the disc
  children: ReactNode
}

export function Sphere({ label, size = 220, atmosphere = '#6fb7ff', glow = 0.6, night = 1, children }: SphereProps) {
  const id = useSvgId()
  return (
    <svg width={size} height={size} viewBox="-30 -30 260 260" role="img" aria-label={label} className="shrink-0">
      <defs>
        <clipPath id={`${id}-disc`}>
          <circle cx={CX} cy={CY} r={R} />
        </clipPath>
        <radialGradient id={`${id}-halo`} cx={CX} cy={CY} r="118" gradientUnits="userSpaceOnUse">
          <stop offset="0.74" stopColor={atmosphere} stopOpacity={0.5 * glow} />
          <stop offset="0.78" stopColor={atmosphere} stopOpacity={0.38 * glow} />
          <stop offset="0.88" stopColor={atmosphere} stopOpacity={0.12 * glow} />
          <stop offset="1" stopColor={atmosphere} stopOpacity="0" />
        </radialGradient>
        <radialGradient id={`${id}-limb`} cx={CX} cy={CY} r={R} gradientUnits="userSpaceOnUse">
          <stop offset="0.8" stopColor={atmosphere} stopOpacity="0" />
          <stop offset="1" stopColor={atmosphere} stopOpacity={0.55 * glow} />
        </radialGradient>
        <radialGradient id={`${id}-shade`} cx="68" cy="60" r="152" gradientUnits="userSpaceOnUse">
          <stop offset="0" stopColor="#fff" stopOpacity="0.12" />
          <stop offset="0.3" stopColor="#000" stopOpacity="0" />
          <stop offset="0.6" stopColor="#000" stopOpacity={0.38 * night} />
          <stop offset="0.86" stopColor="#000" stopOpacity={0.86 * night} />
          <stop offset="1" stopColor="#000" stopOpacity={0.96 * night} />
        </radialGradient>
        <linearGradient id={`${id}-rim`} x1="22" y1="22" x2="178" y2="178" gradientUnits="userSpaceOnUse">
          <stop offset="0" stopColor="#fff" stopOpacity="0.55" />
          <stop offset="0.45" stopColor={atmosphere} stopOpacity="0.2" />
          <stop offset="0.7" stopColor={atmosphere} stopOpacity="0" />
        </linearGradient>
      </defs>

      <circle cx={CX} cy={CY} r="118" fill={`url(#${id}-halo)`} />
      <g clipPath={`url(#${id}-disc)`}>
        {children}
        <circle cx={CX} cy={CY} r={R} fill={`url(#${id}-limb)`} />
        <circle cx={CX} cy={CY} r={R} fill={`url(#${id}-shade)`} />
      </g>
      <circle cx={CX} cy={CY} r={R - 0.5} fill="none" stroke={`url(#${id}-rim)`} strokeWidth="1.2" />
    </svg>
  )
}

// Filters need an explicit region, otherwise they are cropped to the bounding box of what they draw.
export const FILTER_REGION = { filterUnits: 'userSpaceOnUse' as const, x: -30, y: -30, width: 260, height: 260 }
