import { useQuery } from '@tanstack/react-query'
import { listIncidentTypes } from '@/api/incidents'
import { keys } from '@/queryKeys'

// Static catalog: fetched once.
export const useIncidentTypes = () =>
  useQuery({ queryKey: keys.incidentTypes, queryFn: listIncidentTypes, staleTime: Infinity })
