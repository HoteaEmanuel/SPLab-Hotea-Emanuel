import { useQuery } from '@tanstack/react-query'
import { listMissions } from '@/api/missions'
import { keys } from '@/queryKeys'

export const useMissions = () => useQuery({ queryKey: keys.list, queryFn: listMissions })
