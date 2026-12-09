import { api } from './client'
import type { IncidentRate, IncidentType } from './types'

export const listIncidentTypes = () => api.get<IncidentType[]>('/api/incident-types')

interface RateBody {
  rate: IncidentRate
}

export const getIncidentRate = (missionId: number) =>
  api.get<RateBody>(`/api/missions/${missionId}/simulation/incident-rate`)

export const setIncidentRate = (missionId: number, rate: IncidentRate) =>
  api.put<RateBody>(`/api/missions/${missionId}/simulation/incident-rate`, { rate })
