import { FILTER_REGION, Sphere, useSvgId } from './Sphere'

// Venus is all cloud: bands of sulphuric acid haze, stretched sideways and twisted by a second noise layer.
export function Venus({ size }: { size?: number }) {
  const id = useSvgId()
  return (
    <Sphere label="Venus" size={size} atmosphere="#ffe2a0" glow={0.95} night={0.7}>
      <defs>
        <filter id={`${id}-bands`} {...FILTER_REGION}>
          <feTurbulence type="fractalNoise" baseFrequency="0.006 0.026" numOctaves="5" seed="8" result="bands" />
          <feTurbulence type="fractalNoise" baseFrequency="0.012" numOctaves="2" seed="19" result="twist" />
          <feDisplacementMap in="bands" in2="twist" scale="46" xChannelSelector="R" yChannelSelector="G" />
          <feColorMatrix values="1 0 0 0 0  1 0 0 0 0  1 0 0 0 0  0 0 0 0 1" />
          <feComponentTransfer>
            <feFuncR type="table" tableValues="0.7 0.82 0.93 1" />
            <feFuncG type="table" tableValues="0.5 0.64 0.8 0.93" />
            <feFuncB type="table" tableValues="0.2 0.3 0.48 0.68" />
          </feComponentTransfer>
        </filter>
        <filter id={`${id}-streaks`} {...FILTER_REGION}>
          <feTurbulence type="fractalNoise" baseFrequency="0.004 0.05" numOctaves="3" seed="27" result="n" />
          <feDisplacementMap in="n" in2="n" scale="30" xChannelSelector="R" yChannelSelector="G" />
          <feColorMatrix values="0 0 0 0 1  0 0 0 0 0.97  0 0 0 0 0.85  3.4 0 0 0 -1.5" />
        </filter>
        <radialGradient id={`${id}-glow`} cx="66" cy="58" r="110" gradientUnits="userSpaceOnUse">
          <stop offset="0" stopColor="#fff6dc" stopOpacity="0.55" />
          <stop offset="1" stopColor="#fff6dc" stopOpacity="0" />
        </radialGradient>
      </defs>

      <rect x="-30" y="-30" width="260" height="260" filter={`url(#${id}-bands)`} />
      <g className="art-drift" style={{ animationDuration: '60s' }}>
        <rect x="-50" y="-30" width="300" height="260" filter={`url(#${id}-streaks)`} opacity="0.55" />
      </g>
      <rect x="-30" y="-30" width="260" height="260" fill={`url(#${id}-glow)`} />
    </Sphere>
  )
}
