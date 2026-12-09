import { useSvgId } from './Sphere'
import './art.css'

interface SpacecraftProps {
  // drawn pointing right; width follows from the 2:1 box
  size?: number
  burning?: boolean
}

// Capsule, gold service module, two solar wings and an engine bell, seen from above.
export function Spacecraft({ size = 120, burning = false }: SpacecraftProps) {
  const id = useSvgId()
  return (
    <svg width={size} height={size / 2} viewBox="0 0 120 60" role="img" aria-label="Spacecraft" className="shrink-0 overflow-visible">
      <defs>
        <linearGradient id={`${id}-gold`} x1="0" y1="0" x2="0" y2="1">
          <stop offset="0" stopColor="#f3d98a" />
          <stop offset="0.5" stopColor="#c99c3e" />
          <stop offset="1" stopColor="#8a6620" />
        </linearGradient>
        <linearGradient id={`${id}-silver`} x1="0" y1="0" x2="0" y2="1">
          <stop offset="0" stopColor="#f7f9fd" />
          <stop offset="0.55" stopColor="#b9c3d6" />
          <stop offset="1" stopColor="#7d899f" />
        </linearGradient>
        <linearGradient id={`${id}-panel`} x1="0" y1="0" x2="1" y2="1">
          <stop offset="0" stopColor="#2c63c0" />
          <stop offset="1" stopColor="#0d2a66" />
        </linearGradient>
        <linearGradient id={`${id}-bell`} x1="0" y1="0" x2="0" y2="1">
          <stop offset="0" stopColor="#59627a" />
          <stop offset="1" stopColor="#262c3a" />
        </linearGradient>
        <linearGradient id={`${id}-flame`} x1="1" y1="0" x2="0" y2="0">
          <stop offset="0" stopColor="#ffffff" />
          <stop offset="0.25" stopColor="#9be8ff" />
          <stop offset="1" stopColor="#3aa6ff" stopOpacity="0" />
        </linearGradient>
        <pattern id={`${id}-cells`} width="5" height="5" patternUnits="userSpaceOnUse">
          <path d="M5 0H0V5" fill="none" stroke="#8fb8ff" strokeOpacity="0.4" strokeWidth="0.4" />
        </pattern>
        <filter id={`${id}-bloom`} x="-50%" y="-50%" width="200%" height="200%">
          <feGaussianBlur stdDeviation="1.6" />
        </filter>
      </defs>

      {burning && (
        <g className="art-flame">
          <path d="M24 24 L-2 30 L24 36 Z" fill={`url(#${id}-flame)`} filter={`url(#${id}-bloom)`} />
          <path d="M24 26.5 L8 30 L24 33.5 Z" fill="#fff" opacity="0.85" />
        </g>
      )}

      {/* solar wings */}
      {[3, 41].map((y) => (
        <g key={y}>
          <rect x="34" y={y} width="30" height="16" rx="1" fill={`url(#${id}-panel)`} stroke="#aac4f0" strokeWidth="0.5" />
          <rect x="34" y={y} width="30" height="16" rx="1" fill={`url(#${id}-cells)`} />
        </g>
      ))}
      <rect x="47" y="19" width="4" height="22" fill="#8591a8" />

      {/* engine bell, service module, capsule */}
      <path d="M36 25 L24 21 L24 39 L36 35 Z" fill={`url(#${id}-bell)`} />
      <rect x="36" y="22" width="34" height="16" rx="2" fill={`url(#${id}-gold)`} />
      <rect x="36" y="22" width="34" height="3" rx="1.5" fill="#fff" opacity="0.28" />
      <path d="M70 22 L94 27 Q101 30 94 33 L70 38 Z" fill={`url(#${id}-silver)`} />
      <circle cx="86" cy="30" r="1.8" fill="#27406e" />
      <line x1="58" y1="22" x2="58" y2="13" stroke="#cfd6e4" strokeWidth="0.7" />
      <circle cx="58" cy="12" r="1.4" fill="#e9eef8" />
    </svg>
  )
}
