import { z } from 'zod'

// Shape checks only; the server stays the authority for every real rule.
const amount = (label: string) =>
  z.number({ error: `${label} must be a number` }).positive(`${label} must be greater than 0`)

export const missionSchema = z.object({
  name: z.string().trim().min(1, 'Name is required'),
  fuelCapacityKg: amount('Fuel capacity'),
  deltaVBudgetMps: amount('Delta-v budget'),
})

export type MissionInput = z.infer<typeof missionSchema>
