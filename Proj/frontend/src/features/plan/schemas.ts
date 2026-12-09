import { z } from 'zod'

// Shape checks only (required, numeric, amounts > 0). Unique names, from != to and budgets are the server's rules.
const amount = (label: string) =>
  z.number({ error: `${label} must be a number` }).positive(`${label} must be greater than 0`)

export const DIAGRAM_KINDS = ['ORBIT_INSERTION', 'TRANSFER', 'LANDING', 'DOCKING', 'FLYBY'] as const

export const phaseSchema = z.object({
  name: z.string().trim().min(1, 'Name is required'),
  from: z.string().min(1, 'Choose a start location'),
  to: z.string().min(1, 'Choose an end location'),
})
export type PhaseInput = z.infer<typeof phaseSchema>

export const maneuverSchema = z.object({
  name: z.string().trim().min(1, 'Name is required'),
})
export type ManeuverInput = z.infer<typeof maneuverSchema>

export const itemSchema = z.discriminatedUnion('type', [
  z.object({ type: z.literal('note'), text: z.string().trim().min(1, 'Text is required') }),
  z.object({ type: z.literal('diagram'), kind: z.enum(DIAGRAM_KINDS), caption: z.string().trim().optional() }),
  z.object({ type: z.literal('fuel'), kg: amount('Fuel') }),
  z.object({ type: z.literal('delta_v'), mps: amount('Delta-v') }),
  z.object({ type: z.literal('duration'), hours: amount('Duration') }),
])
export type ItemInput = z.infer<typeof itemSchema>
export type ItemType = ItemInput['type']

export const ITEM_TYPES: { value: ItemType; label: string }[] = [
  { value: 'fuel', label: 'Fuel' },
  { value: 'delta_v', label: 'Delta-v' },
  { value: 'duration', label: 'Duration' },
  { value: 'note', label: 'Note' },
  { value: 'diagram', label: 'Diagram' },
]

export interface ItemRequest {
  type: ItemType
  params: Record<string, unknown>
}

// The backend's contract: {type, params}. An empty optional caption is left out.
export function toItemRequest(input: ItemInput): ItemRequest {
  const { type, ...params } = input
  const kept = Object.entries(params).filter(([, value]) => value !== undefined && value !== '')
  return { type, params: Object.fromEntries(kept) }
}
