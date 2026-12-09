import { useQuery } from '@tanstack/react-query'
import { listLocations } from '@/api/locations'
import { keys } from '@/queryKeys'

// The catalog never changes while the app runs, so it is fetched once.
export const useLocations = () =>
  useQuery({ queryKey: keys.locations, queryFn: listLocations, staleTime: Infinity })
