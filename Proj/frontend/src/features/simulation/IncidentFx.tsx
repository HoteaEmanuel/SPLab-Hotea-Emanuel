import type { CSSProperties } from "react";
import type { Incident } from "@/api/types";
import "./incidentFx.css";

// Chosen from what the incident does, not from a type code: a critical one is a loss, a fuel cost is a leak,
// a delta-v cost is drift, anything else is a glitch on the instruments.
export type FxKind = "loss" | "leak" | "drift" | "glitch";

export function fxKind(incident: Incident): FxKind {
  if (incident.severity === "CRITICAL") return "loss";
  if (incident.effect.fuelLossKg > 0) return "leak";
  if (incident.effect.deltaVLossMps > 0) return "drift";
  return "glitch";
}

// Class for the craft sprite itself (the wobble and the glitch move the sprite, the rest is drawn around it).
export function craftClass(kind: FxKind | null): string {
  if (kind === "drift") return "fx-wobble";
  if (kind === "glitch") return "fx-flicker";
  if (kind === "loss") return "fx-wreck";
  return "";
}

const fly = (x: number, y: number): CSSProperties =>
  ({ "--x": `${x}px`, "--y": `${y}px` }) as CSSProperties;

const SPARKS = Array.from({ length: 8 }, (_, i) => {
  const angle = (i / 8) * Math.PI * 2;
  return fly(Math.cos(angle) * 34, Math.sin(angle) * 22);
});
const TRAIL = [-3, -1.5, 0, 1.5, 3];
const DEBRIS = [
  { x: -10, y: -14, r: 2.4 },
  { x: 14, y: 12, r: 1.8 },
  { x: 24, y: -8, r: 2.1 },
  { x: -22, y: 10, r: 1.6 },
];

// Drawn in the craft's own frame (origin at its centre, pointing right), so it follows the craft along the route.
// The parent keys it by incident id: a new incident, or coming back to one, plays the effect again.
export function IncidentFx({ kind }: { kind: FxKind }) {
  if (kind === "glitch")
    return (
      <circle
        r="8"
        fill="none"
        stroke="#7fdcff"
        strokeWidth="1.5"
        className="fx-ring"
      />
    );

  if (kind === "drift") {
    return (
      <g>
        <line
          x1="-34"
          y1="0"
          x2="34"
          y2="0"
          stroke="#ffb938"
          strokeOpacity="0.7"
          strokeWidth="1"
          strokeDasharray="3 4"
        />
        <circle
          r="8"
          fill="none"
          stroke="#ffb938"
          strokeWidth="1.5"
          className="fx-ring"
        />
      </g>
    );
  }

  if (kind === "leak") {
    return (
      <g>
        <circle
          r="8"
          fill="none"
          stroke="#ffb938"
          strokeWidth="1.5"
          className="fx-ring"
        />
        {SPARKS.map((style, i) => (
          <circle
            key={i}
            r="1.6"
            fill="#ffd27a"
            className="fx-fly"
            style={style}
          />
        ))}
        {TRAIL.map((y, i) => (
          <circle
            key={i}
            r="1.8"
            fill="#ffd27a"
            className="fx-trail"
            style={{ ...fly(0, y), animationDelay: `${i * 0.24}s` }}
          />
        ))}
      </g>
    );
  }

  return (
    <g>
      <circle r="12" fill="#fff4d6" className="fx-flash" />
      <circle
        r="9"
        fill="#ff7a3d"
        fillOpacity="0.8"
        className="fx-flash"
        style={{ animationDelay: "0.08s" }}
      />
      <circle
        r="8"
        fill="none"
        stroke="#ff5d52"
        strokeWidth="2"
        className="fx-ring"
      />
      {SPARKS.map((style, i) => (
        <rect
          key={i}
          x="-1.5"
          y="-1"
          width="4"
          height="2"
          fill="#ffb27a"
          className="fx-fly"
          style={style}
        />
      ))}
      {DEBRIS.map((d, i) => (
        <circle key={i} cx={d.x} cy={d.y} r={d.r} fill="#6b7488" />
      ))}
    </g>
  );
}
