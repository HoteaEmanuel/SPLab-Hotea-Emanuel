import type { MissionInput } from '@/features/missions/schemas'
import { api } from './client'
import type { Mission, SummaryResponse, TreeNode } from './types'

export const listMissions = () => api.get<Mission[]>('/api/missions')

export const createMission = (input: MissionInput) => api.post('/api/missions', input)

export const deleteMission = (id: number) => api.del(`/api/missions/${id}`)

export const getTree = (id: number) => api.get<TreeNode>(`/api/missions/${id}/tree`)

export const getSummary = (id: number) => api.get<SummaryResponse>(`/api/missions/${id}/summary`)
