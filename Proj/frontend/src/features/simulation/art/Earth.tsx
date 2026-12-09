import { CX, CY, FILTER_REGION, R, Sphere, useSvgId } from './Sphere'

// Atlantic-centred view: North America and Greenland on the left, Europe and Africa in the middle.
// The continents are hand-placed shapes whose coastlines are roughened by a noise filter.
const LAND = [
  // North America
  'M16 54 L34 38 L56 40 L64 56 L58 74 L46 86 L36 92 L28 78 L20 66 Z',
  // Greenland
  'M66 20 L84 17 L88 30 L76 40 L66 34 Z',
  // South America
  'M44 98 L60 90 L72 100 L76 120 L68 142 L58 154 L50 140 L45 118 Z',
  // Europe
  'M90 42 L106 32 L124 36 L130 50 L116 58 L98 60 L88 54 Z',
  // Africa
  'M92 66 L112 62 L128 68 L138 84 L136 100 L126 112 L122 132 L112 150 L102 152 L98 134 L94 116 L86 104 L84 86 Z',
  // Arabia and the east
  'M138 62 L162 58 L172 74 L158 92 L142 88 Z',
]

export function Earth({ size }: { size?: number }) {
  const id = useSvgId()
  return (
    <Sphere label="Earth" size={size} atmosphere="#5cb2ff" glow={0.85}>
      <defs>
        <radialGradient id={`${id}-ocean`} cx="68" cy="60" r="140" gradientUnits="userSpaceOnUse">
          <stop offset="0" stopColor="#2a6cbd" />
          <stop offset="0.5" stopColor="#11407f" />
          <stop offset="1" stopColor="#061b47" />
        </radialGradient>
        <linearGradient id={`${id}-land`} x1="0" y1="30" x2="0" y2="156" gradientUnits="userSpaceOnUse">
          <stop offset="0" stopColor="#4f8a3f" />
          <stop offset="0.3" stopColor="#bfa468" />
          <stop offset="0.5" stopColor="#c9ad6c" />
          <stop offset="0.62" stopColor="#3c7a37" />
          <stop offset="0.85" stopColor="#8f8049" />
          <stop offset="1" stopColor="#a39058" />
        </linearGradient>
        <filter id={`${id}-coast`} {...FILTER_REGION}>
          <feTurbulence type="fractalNoise" baseFrequency="0.05" numOctaves="3" seed="4" result="n" />
          <feDisplacementMap in="SourceGraphic" in2="n" scale="11" xChannelSelector="R" yChannelSelector="G" />
          <feGaussianBlur stdDeviation="0.35" />
        </filter>
        <filter id={`${id}-shelf`} {...FILTER_REGION}>
          <feTurbulence type="fractalNoise" baseFrequency="0.05" numOctaves="3" seed="4" result="n" />
          <feDisplacementMap in="SourceGraphic" in2="n" scale="11" xChannelSelector="R" yChannelSelector="G" />
          <feGaussianBlur stdDeviation="4" />
        </filter>
        <filter id={`${id}-relief`} {...FILTER_REGION}>
          <feTurbulence type="fractalNoise" baseFrequency="0.09" numOctaves="4" seed="9" />
          <feColorMatrix values="0 0 0 0 0  0 0 0 0 0  0 0 0 0 0  1.6 0 0 0 -0.55" />
        </filter>
        <filter id={`${id}-clouds`} {...FILTER_REGION}>
          <feTurbulence type="fractalNoise" baseFrequency="0.014 0.024" numOctaves="5" seed="12" />
          <feColorMatrix values="0 0 0 0 1  0 0 0 0 1  0 0 0 0 1  3.2 0 0 0 -1.3" />
        </filter>
        <filter id={`${id}-wisps`} {...FILTER_REGION}>
          <feTurbulence type="fractalNoise" baseFrequency="0.03 0.06" numOctaves="4" seed="31" />
          <feColorMatrix values="0 0 0 0 1  0 0 0 0 1  0 0 0 0 1  3.6 0 0 0 -1.7" />
        </filter>
        <radialGradient id={`${id}-glint`} cx="72" cy="62" r="34" gradientUnits="userSpaceOnUse">
          <stop offset="0" stopColor="#fff" stopOpacity="0.35" />
          <stop offset="1" stopColor="#fff" stopOpacity="0" />
        </radialGradient>
        <clipPath id={`${id}-landclip`}>
          {LAND.map((d) => (
            <path key={d} d={d} />
          ))}
        </clipPath>
      </defs>

      <circle cx={CX} cy={CY} r={R} fill={`url(#${id}-ocean)`} />
      <ellipse cx="72" cy="62" rx="34" ry="24" fill={`url(#${id}-glint)`} />

      {/* shallow water around the coasts, then the land itself */}
      <g filter={`url(#${id}-shelf)`} opacity="0.55" fill="#5fd0e0">
        {LAND.map((d) => (
          <path key={d} d={d} />
        ))}
      </g>
      <g filter={`url(#${id}-coast)`}>
        {LAND.map((d) => (
          <path key={d} d={d} fill={`url(#${id}-land)`} />
        ))}
        <g clipPath={`url(#${id}-landclip)`}>
          <rect x="-30" y="-30" width="260" height="260" filter={`url(#${id}-relief)`} opacity="0.4" />
        </g>
      </g>

      {/* polar ice */}
      <g filter={`url(#${id}-coast)`} fill="#f2f8ff">
        <ellipse cx="100" cy="8" rx="48" ry="18" />
        <ellipse cx="100" cy="194" rx="52" ry="16" />
      </g>

      {/* clouds drift slowly in two layers */}
      <g className="art-drift">
        <rect x="-50" y="-30" width="300" height="260" filter={`url(#${id}-clouds)`} opacity="0.88" />
      </g>
      <g className="art-drift" style={{ animationDuration: '70s', animationDirection: 'alternate-reverse' }}>
        <rect x="-50" y="-30" width="300" height="260" filter={`url(#${id}-wisps)`} opacity="0.5" />
      </g>
    </Sphere>
  )
}
