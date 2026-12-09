import type { Effect, Severity } from '@/api/types'
import { fmt } from '@/format'

export const severityText: Record<Severity, string> = {
  INFO: 'text-ink-2',
  WARNING: 'text-active-ink',
  CRITICAL: 'text-over-ink',
}

export const severityLabel: Record<Severity, string> = { INFO: 'Info', WARNING: 'Warning', CRITICAL: 'Critical' }

// "-80 kg fuel, +50 m/s delta-v", or null when the incident costs nothing.
export function describeEffect(effect: Effect): string | null {
  const parts = []
  if (effect.fuelLossKg > 0) parts.push(`-${fmt(effect.fuelLossKg)} kg fuel`)
  if (effect.deltaVLossMps > 0) parts.push(`+${fmt(effect.deltaVLossMps)} m/s delta-v`)
  return parts.length === 0 ? null : parts.join(', ')
}
