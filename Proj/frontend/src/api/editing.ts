import type { ItemRequest, ManeuverInput, PhaseInput } from '@/features/plan/schemas'
import { api } from './client'
import type { HistoryResponse } from './types'

interface Created {
  id: number
}

export const addPhase = (missionId: number, input: PhaseInput) =>
  api.post<Created>(`/api/missions/${missionId}/phases`, input)

export const addManeuver = (phaseId: number, input: ManeuverInput) =>
  api.post<Created>(`/api/phases/${phaseId}/maneuvers`, input)

export const addItem = (maneuverId: number, request: ItemRequest) =>
  api.post<Created>(`/api/maneuvers/${maneuverId}/items`, request)

export const undo = (missionId: number) => api.post(`/api/missions/${missionId}/undo`)

export const redo = (missionId: number) => api.post(`/api/missions/${missionId}/redo`)

export const getHistory = (missionId: number) => api.get<HistoryResponse>(`/api/missions/${missionId}/history`)
