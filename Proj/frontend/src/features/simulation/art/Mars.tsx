import { FILTER_REGION, Sphere, useSvgId } from './Sphere'

export function Mars({ size }: { size?: number }) {
  const id = useSvgId()
  return (
    <Sphere label="Mars" size={size} atmosphere="#ffb27a" glow={0.4} night={1.05}>
      <defs>
        {/* rusty dust terrain: noise mapped through a dark-to-light ochre ramp */}
        <filter id={`${id}-terrain`} {...FILTER_REGION}>
          <feTurbulence type="fractalNoise" baseFrequency="0.022 0.03" numOctaves="5" seed="14" />
          <feColorMatrix values="1 0 0 0 0  1 0 0 0 0  1 0 0 0 0  0 0 0 0 1" />
          <feComponentTransfer>
            <feFuncR type="table" tableValues="0.5 0.68 0.8 0.9" />
            <feFuncG type="table" tableValues="0.22 0.33 0.43 0.52" />
            <feFuncB type="table" tableValues="0.11 0.17 0.22 0.29" />
          </feComponentTransfer>
        </filter>
        <filter id={`${id}-dark`} {...FILTER_REGION}>
          <feTurbulence type="fractalNoise" baseFrequency="0.045" numOctaves="3" seed="8" result="n" />
          <feDisplacementMap in="SourceGraphic" in2="n" scale="16" xChannelSelector="R" yChannelSelector="G" />
          <feGaussianBlur stdDeviation="2" />
        </filter>
        <filter id={`${id}-scar`} {...FILTER_REGION}>
          <feTurbulence type="fractalNoise" baseFrequency="0.08" numOctaves="2" seed="2" result="n" />
          <feDisplacementMap in="SourceGraphic" in2="n" scale="6" xChannelSelector="R" yChannelSelector="G" />
          <feGaussianBlur stdDeviation="0.8" />
        </filter>
        <filter id={`${id}-cap`} {...FILTER_REGION}>
          <feTurbulence type="fractalNoise" baseFrequency="0.07" numOctaves="3" seed="6" result="n" />
          <feDisplacementMap in="SourceGraphic" in2="n" scale="9" xChannelSelector="R" yChannelSelector="G" />
          <feGaussianBlur stdDeviation="0.9" />
        </filter>
        <filter id={`${id}-haze`} {...FILTER_REGION}>
          <feTurbulence type="fractalNoise" baseFrequency="0.012 0.02" numOctaves="3" seed="40" />
          <feColorMatrix values="0 0 0 0 1  0 0 0 0 0.85  0 0 0 0 0.65  2.4 0 0 0 -1.1" />
        </filter>
        <radialGradient id={`${id}-mound`} cx="0.5" cy="0.5" r="0.5" fx="0.4" fy="0.35">
          <stop offset="0" stopColor="#f0b184" stopOpacity="0.9" />
          <stop offset="1" stopColor="#c46f3f" stopOpacity="0" />
        </radialGradient>
      </defs>

      <rect x="-30" y="-30" width="260" height="260" filter={`url(#${id}-terrain)`} />

      {/* dark volcanic and basalt regions */}
      <g filter={`url(#${id}-dark)`} fill="#4a2214" opacity="0.62">
        <ellipse cx="116" cy="84" rx="13" ry="24" transform="rotate(14 116 84)" />
        <ellipse cx="86" cy="62" rx="20" ry="11" />
        <ellipse cx="140" cy="122" rx="22" ry="12" />
        <ellipse cx="62" cy="134" rx="16" ry="9" />
        <ellipse cx="150" cy="56" rx="12" ry="8" />
      </g>

      {/* Valles Marineris, the long canyon, and Olympus Mons */}
      <path d="M52 108 Q76 100 98 110 T146 112" fill="none" stroke="#3c1a0e" strokeWidth="3.2" strokeLinecap="round" opacity="0.7" filter={`url(#${id}-scar)`} />
      <circle cx="42" cy="82" r="9" fill={`url(#${id}-mound)`} />
      <circle cx="42" cy="82" r="3" fill="#7d3a20" opacity="0.5" />

      {/* polar caps */}
      <g filter={`url(#${id}-cap)`} fill="#f4f1ec">
        <ellipse cx="100" cy="8" rx="30" ry="12" />
        <ellipse cx="100" cy="196" rx="20" ry="7" opacity="0.9" />
      </g>

      {/* thin dust haze */}
      <rect x="-30" y="-30" width="260" height="260" filter={`url(#${id}-haze)`} opacity="0.4" />
    </Sphere>
  )
}
