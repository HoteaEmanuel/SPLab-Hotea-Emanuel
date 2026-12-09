import { CX, CY, FILTER_REGION, Sphere, useSvgId } from './Sphere'

// Small seeded generator, so the craters are the same on every render.
function rng(seed: number) {
  return () => {
    seed = (seed + 0x6d2b79f5) | 0
    let t = Math.imul(seed ^ (seed >>> 15), 1 | seed)
    t = (t + Math.imul(t ^ (t >>> 7), 61 | t)) ^ t
    return ((t ^ (t >>> 14)) >>> 0) / 4294967296
  }
}

interface Crater {
  x: number
  y: number
  r: number
}

// Many small craters, a few big ones; biggest are drawn first so small ones sit on top of them.
const CRATERS: Crater[] = (() => {
  const next = rng(7)
  const list: Crater[] = []
  for (let i = 0; i < 38; i++) {
    const angle = next() * Math.PI * 2
    const dist = Math.sqrt(next()) * 88
    list.push({ x: CX + Math.cos(angle) * dist, y: CY + Math.sin(angle) * dist, r: 1.3 + 8 * next() ** 3 })
  }
  return list.sort((a, b) => b.r - a.r)
})()

// The dark "seas" of the near side.
const MARIA = [
  { cx: 80, cy: 64, rx: 22, ry: 15 }, // Imbrium
  { cx: 112, cy: 62, rx: 11, ry: 10 }, // Serenitatis
  { cx: 130, cy: 86, rx: 17, ry: 12 }, // Tranquillitatis
  { cx: 52, cy: 98, rx: 17, ry: 30 }, // Procellarum
  { cx: 160, cy: 72, rx: 9, ry: 7 }, // Crisium
  { cx: 84, cy: 128, rx: 14, ry: 9 }, // Nubium
  { cx: 148, cy: 106, rx: 10, ry: 9 }, // Fecunditatis
]

const RAYS = [-70, -40, -15, 10, 35, 62, 95, 130, 160, 200, 235, 265]

export function Moon({ size }: { size?: number }) {
  const id = useSvgId()
  return (
    <Sphere label="Moon" size={size} atmosphere="#cfd8ea" glow={0.18} night={1.1}>
      <defs>
        <filter id={`${id}-regolith`} {...FILTER_REGION}>
          <feTurbulence type="fractalNoise" baseFrequency="0.028" numOctaves="5" seed="3" />
          <feColorMatrix values="1 0 0 0 0  1 0 0 0 0  1 0 0 0 0  0 0 0 0 1" />
          <feComponentTransfer>
            <feFuncR type="table" tableValues="0.5 0.64 0.74 0.82" />
            <feFuncG type="table" tableValues="0.49 0.63 0.73 0.8" />
            <feFuncB type="table" tableValues="0.47 0.6 0.69 0.76" />
          </feComponentTransfer>
        </filter>
        <filter id={`${id}-grain`} {...FILTER_REGION}>
          <feTurbulence type="fractalNoise" baseFrequency="0.85" numOctaves="2" seed="5" />
          <feColorMatrix values="0 0 0 0 0  0 0 0 0 0  0 0 0 0 0  1.4 0 0 0 -0.45" />
        </filter>
        <filter id={`${id}-sea`} {...FILTER_REGION}>
          <feTurbulence type="fractalNoise" baseFrequency="0.05" numOctaves="3" seed="21" result="n" />
          <feDisplacementMap in="SourceGraphic" in2="n" scale="12" xChannelSelector="R" yChannelSelector="G" />
          <feGaussianBlur stdDeviation="1.2" />
        </filter>
        <filter id={`${id}-ray`} {...FILTER_REGION}>
          <feGaussianBlur stdDeviation="1.1" />
        </filter>
        <radialGradient id={`${id}-crater`} cx="0.5" cy="0.5" r="0.5" fx="0.72" fy="0.72">
          <stop offset="0" stopColor="#fff" stopOpacity="0.06" />
          <stop offset="0.55" stopColor="#000" stopOpacity="0.05" />
          <stop offset="0.88" stopColor="#000" stopOpacity="0.2" />
          <stop offset="1" stopColor="#000" stopOpacity="0.28" />
        </radialGradient>
        <radialGradient id={`${id}-tycho`} cx="92" cy="160" r="40" gradientUnits="userSpaceOnUse">
          <stop offset="0" stopColor="#fff" stopOpacity="0.5" />
          <stop offset="1" stopColor="#fff" stopOpacity="0" />
        </radialGradient>
      </defs>

      <rect x="-30" y="-30" width="260" height="260" filter={`url(#${id}-regolith)`} />
      <rect x="-30" y="-30" width="260" height="260" filter={`url(#${id}-grain)`} opacity="0.35" />

      <g filter={`url(#${id}-sea)`} fill="#3b4150" opacity="0.62">
        {MARIA.map((m) => (
          <ellipse key={`${m.cx}-${m.cy}`} {...m} />
        ))}
      </g>

      {/* Tycho's bright ray system, in the south */}
      <g filter={`url(#${id}-ray)`} stroke="#fff" strokeLinecap="round" opacity="0.5">
        {RAYS.map((a) => (
          <line
            key={a}
            x1="92"
            y1="160"
            x2={92 + Math.cos((a * Math.PI) / 180) * (40 + (a % 7) * 6)}
            y2={160 + Math.sin((a * Math.PI) / 180) * (40 + (a % 7) * 6)}
            strokeWidth={1 + (a % 3)}
          />
        ))}
      </g>
      <circle cx="92" cy="160" r="40" fill={`url(#${id}-tycho)`} />

      {CRATERS.map((c) => (
        <g key={`${c.x.toFixed(1)}-${c.y.toFixed(1)}`}>
          <circle cx={c.x} cy={c.y} r={c.r} fill={`url(#${id}-crater)`} />
          <circle cx={c.x} cy={c.y} r={c.r} fill="none" stroke="#fff" strokeOpacity="0.12" strokeWidth={Math.max(0.3, c.r * 0.05)} />
        </g>
      ))}
      <circle cx="92" cy="160" r="5" fill="#fff" fillOpacity="0.55" />
    </Sphere>
  )
}
