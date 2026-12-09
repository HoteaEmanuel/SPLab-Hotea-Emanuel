import { z } from 'zod'

// An empty loss field means "no loss": the server defaults it to 0.
const loss = (label: string) =>
  z.number({ error: `${label} must be a number` }).min(0, `${label} must be 0 or more`).optional()

export const incidentSchema = z.object({
  severity: z.enum(['INFO', 'WARNING', 'CRITICAL']),
  message: z.string().trim().min(1, 'Message is required'),
  fuelLossKg: loss('Fuel loss'),
  deltaVLossMps: loss('Delta-v loss'),
})
export type IncidentInput = z.infer<typeof incidentSchema>
