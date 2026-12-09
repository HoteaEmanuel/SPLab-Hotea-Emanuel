import { api } from './client'
import type { Location } from './types'

export const listLocations = () => api.get<Location[]>('/api/locations')
