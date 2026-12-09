import type { Severity, SimulationState, TreeNode } from "@/api/types";
import { flattenManeuvers } from "../plan/tree";
import { useLocations } from "../plan/queries/useLocations";
import { BODY_ART } from "./art/bodies";
import { Spacecraft } from "./art/Spacecraft";
import { IncidentFx, craftClass, fxKind } from "./IncidentFx";
import { buildLayout, craftPlace } from "./routeLayout";
import { stripStatus } from "./strip";

interface Props {
  tree: TreeNode;
  state: SimulationState;
  redFrom: number;
}

// A fixed sprinkle of stars behind the map (not random, so it does not change between renders).
const STARS = Array.from({ length: 46 }, (_, i) => ({
  x: (i * 197 + 41) % 640,
  y: (i * 89 + 17) % 260,
  r: 0.5 + ((i * 7) % 5) * 0.22,
  o: 0.25 + ((i * 13) % 6) * 0.1,
}));

// The art draws its disc with a radius of 90 inside a 260 box, so this is the box size for a given disc radius.
const boxFor = (radius: number) => (radius * 260) / 90;
const CRAFT_SIZE = 46;

// The mission as a map: the bodies from the location catalog (only the ones the mission uses), each phase a
// route, each maneuver a marker, and the craft moving to the current maneuver. It only reads the plan and the run state.
export function RouteMap({ tree, state, redFrom }: Props) {
  const { data: locations } = useLocations();
  if (!locations) return null;
  const layout = buildLayout(tree, locations);
  if (layout.routes.length === 0) return null;

  const maneuvers = flattenManeuvers(tree);
  const craft = craftPlace(layout, maneuvers, state);
  // The worst incident per maneuver gets a ring on its marker: grey info, gold warning, red critical.
  const rank: Record<Severity, number> = { INFO: 0, WARNING: 1, CRITICAL: 2 };
  const worst = new Map<number, Severity>();
  for (const incident of state.incidents) {
    if (incident.maneuverId === null) continue;
    const known = worst.get(incident.maneuverId);
    if (!known || rank[incident.severity] > rank[known])
      worst.set(incident.maneuverId, incident.severity);
  }
  const ringStyle: Record<Severity, string> = {
    INFO: "stroke-ink-3",
    WARNING: "stroke-active-ink",
    CRITICAL: "stroke-over-ink",
  };
  const glyph: Partial<Record<Severity, { text: string; fill: string }>> = {
    WARNING: { text: "!", fill: "fill-active-ink" },
    CRITICAL: { text: "×", fill: "fill-over-ink" },
  };
  // The incident that hit the maneuver the craft is on now (the latest one there), which gets the effect.
  const hit = [...state.incidents]
    .reverse()
    .find((i) => i.maneuverId === state.maneuverId);
  const kind = hit ? fxKind(hit) : null;

  return (
    <div className="relative">
      <svg
        viewBox={`0 0 ${layout.width} ${layout.height}`}
        role="img"
        aria-label="Mission route map"
        className="w-full rounded-lg border border-rule-2"
        style={{
          background:
            "radial-gradient(ellipse 80% 90% at 50% 45%, #0f1d38 0%, #070d1b 60%, #04070f 100%)",
        }}
      >
        <defs>
          <filter id="route-glow" x="-10%" y="-200%" width="120%" height="500%">
            <feGaussianBlur stdDeviation="3" />
          </filter>
          <filter
            id="craft-glow"
            x="-100%"
            y="-100%"
            width="300%"
            height="300%"
          >
            <feGaussianBlur stdDeviation="4" />
          </filter>
        </defs>

        {STARS.map((s, i) => (
          <circle
            key={i}
            cx={s.x}
            cy={s.y}
            r={s.r}
            fill="#dbe8ff"
            fillOpacity={s.o}
          />
        ))}

        {layout.orbits.map((o) => (
          <circle
            key={o.code}
            cx={o.x}
            cy={o.y}
            r={o.r}
            fill="none"
            stroke="#7fdcff"
            strokeOpacity="0.4"
            strokeWidth="1"
            strokeDasharray="2 5"
          />
        ))}

        {layout.routes.map((route) => (
          <g key={route.phaseId}>
            <line
              x1={route.from.x}
              y1={route.from.y}
              x2={route.to.x}
              y2={route.to.y}
              stroke="#4fd1ff"
              strokeOpacity="0.35"
              strokeWidth="6"
              strokeLinecap="round"
              filter="url(#route-glow)"
            />
            <line
              x1={route.from.x}
              y1={route.from.y}
              x2={route.to.x}
              y2={route.to.y}
              stroke="#9fe6ff"
              strokeOpacity="0.7"
              strokeWidth="1.2"
              strokeDasharray="1 5"
              strokeLinecap="round"
            />
          </g>
        ))}

        {layout.bodies.map((b) => {
          const Art = BODY_ART[b.code];
          const size = boxFor(b.r);
          return (
            <g key={b.code}>
              {Art ? (
                <g transform={`translate(${b.x - size / 2} ${b.y - size / 2})`}>
                  <Art size={size} />
                </g>
              ) : (
                <circle
                  cx={b.x}
                  cy={b.y}
                  r={b.r}
                  className="fill-cobalt-soft stroke-cobalt"
                  strokeWidth={1.5}
                />
              )}
              <text
                x={b.x}
                y={b.labelY}
                textAnchor="middle"
                className="fill-ink text-[13px] font-semibold"
              >
                {b.label}
              </text>
            </g>
          );
        })}

        {layout.orbits.map((o) => (
          <g key={o.code}>
            <circle cx={o.point.x} cy={o.point.y} r={3} fill="#9fe6ff" />
            <text
              x={o.x}
              y={o.y + o.r + 13}
              textAnchor="middle"
              className="fill-ink-3 text-[10px]"
            >
              {o.label}
            </text>
          </g>
        ))}

        {layout.routes.flatMap((route) =>
          route.markers.map((m) => {
            const status = stripStatus(m.index, state);
            const over = m.index >= redFrom && status !== "upcoming";
            const fill = over
              ? "fill-over-ink"
              : status === "passed"
                ? "fill-done-ink"
                : status === "current"
                  ? "fill-cobalt-ink"
                  : "fill-ink-3";
            return (
              <circle
                key={m.maneuverId}
                cx={m.x}
                cy={m.y}
                r={status === "current" ? 5 : 3.5}
                className={fill}
              />
            );
          }),
        )}
        {layout.routes.flatMap((route) =>
          route.markers.flatMap((m) => {
            const severity = worst.get(m.maneuverId);
            if (!severity) return [];
            const mark = glyph[severity];
            return [
              <circle
                key={`incident-${m.maneuverId}`}
                cx={m.x}
                cy={m.y}
                r={9}
                fill="none"
                strokeWidth={severity === "CRITICAL" ? 2.5 : 1.5}
                className={ringStyle[severity]}
              />,
              ...(mark
                ? [
                    <text
                      key={`glyph-${m.maneuverId}`}
                      x={m.x}
                      y={m.y - 13}
                      textAnchor="middle"
                      className={`${mark.fill} text-[13px] font-bold`}
                    >
                      {mark.text}
                    </text>,
                  ]
                : []),
            ];
          }),
        )}

        {craft && (
          <g
            style={{
              transform: `translate(${craft.x}px, ${craft.y}px) rotate(${craft.angle}deg)`,
              transition: "transform 0.8s ease",
            }}
          >
            <circle
              r="14"
              fill="#4fd1ff"
              fillOpacity="0.28"
              filter="url(#craft-glow)"
            />
            <g className={craftClass(kind)}>
              <g transform={`translate(${-CRAFT_SIZE / 2} ${-CRAFT_SIZE / 4})`}>
                <Spacecraft
                  size={CRAFT_SIZE}
                  burning={state.mode === "PLAYING" && kind !== "loss"}
                />
              </g>
            </g>
            {hit && kind && <IncidentFx key={hit.id} kind={kind} />}
          </g>
        )}
      </svg>
      {hit && kind === "loss" && <div key={hit.id} className="fx-vignette" />}
    </div>
  );
}
