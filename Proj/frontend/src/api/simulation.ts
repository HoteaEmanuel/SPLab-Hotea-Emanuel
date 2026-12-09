import type { IncidentInput } from '@/features/simulation/schemas'
import { api } from './client'
import type { SimulationState } from './types'

const base = (missionId: number) => `/api/missions/${missionId}/simulation`

export const getState = (missionId: number) => api.get<SimulationState>(base(missionId))
export const step = (missionId: number) => api.post<SimulationState>(`${base(missionId)}/step`)
export const back = (missionId: number) => api.post<SimulationState>(`${base(missionId)}/back`)
export const goTo = (missionId: number, maneuverId: number) =>
  api.post<SimulationState>(`${base(missionId)}/goto`, { maneuverId })
export const play = (missionId: number) => api.post<SimulationState>(`${base(missionId)}/play`)
export const pause = (missionId: number) => api.post<SimulationState>(`${base(missionId)}/pause`)
export const inject = (missionId: number, incident: IncidentInput) =>
  api.post<SimulationState>(`${base(missionId)}/incidents`, incident)
// Stop drops the run and resets the phases; it is also the reset after a server restart.
export const stop = (missionId: number) => api.post(`${base(missionId)}/stop`)
