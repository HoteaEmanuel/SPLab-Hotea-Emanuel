import { describe, expect, it } from 'vitest'
import { missionSchema } from './missions/schemas'
import { itemSchema, phaseSchema, toItemRequest } from './plan/schemas'

describe('missionSchema', () => {
  const valid = { name: 'Lunar', fuelCapacityKg: 1000, deltaVBudgetMps: 5000 }

  it('accepts a valid mission', () => {
    expect(missionSchema.safeParse(valid).success).toBe(true)
  })

  it('rejects blank names and non-positive or NaN budgets', () => {
    expect(missionSchema.safeParse({ ...valid, name: '   ' }).success).toBe(false)
    for (const bad of [0, -5, NaN]) {
      expect(missionSchema.safeParse({ ...valid, fuelCapacityKg: bad }).success).toBe(false)
      expect(missionSchema.safeParse({ ...valid, deltaVBudgetMps: bad }).success).toBe(false)
    }
  })
})

describe('plan schemas', () => {
  it('checks the shape of each item type', () => {
    expect(itemSchema.safeParse({ type: 'fuel', kg: 0 }).success).toBe(false)
    expect(itemSchema.safeParse({ type: 'fuel', kg: 300 }).success).toBe(true)
    expect(itemSchema.safeParse({ type: 'note', text: ' ' }).success).toBe(false)
    expect(itemSchema.safeParse({ type: 'engine' }).success).toBe(false)
    expect(itemSchema.safeParse({ type: 'diagram', kind: 'LANDING' }).success).toBe(true)
  })

  it('requires both locations on a phase', () => {
    expect(phaseSchema.safeParse({ name: 'Launch', from: '', to: 'LEO' }).success).toBe(false)
    expect(phaseSchema.safeParse({ name: 'Launch', from: 'EARTH', to: 'LEO' }).success).toBe(true)
  })

  it('maps an item to the backend contract {type, params}', () => {
    expect(toItemRequest({ type: 'fuel', kg: 300 })).toEqual({ type: 'fuel', params: { kg: 300 } })
    expect(toItemRequest({ type: 'delta_v', mps: 1500 })).toEqual({ type: 'delta_v', params: { mps: 1500 } })
    expect(toItemRequest({ type: 'diagram', kind: 'FLYBY', caption: '' })).toEqual({
      type: 'diagram',
      params: { kind: 'FLYBY' },
    })
  })
})
