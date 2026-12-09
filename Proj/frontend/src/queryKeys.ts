// One place for every query key. Keys of one mission share the prefix keys.mission(id),
// so invalidating that prefix refreshes everything about the mission.
export const keys = {
  list: ['missions', 'list'] as const,
  mission: (id: number) => ['missions', id] as const,
  tree: (id: number) => ['missions', id, 'tree'] as const,
  summary: (id: number) => ['missions', id, 'summary'] as const,
  history: (id: number) => ['missions', id, 'history'] as const,
  simulation: (id: number) => ['missions', id, 'simulation'] as const,
  incidentRate: (id: number) => ['missions', id, 'incident-rate'] as const,
  incidentTypes: ['incident-types'] as const,
  locations: ['locations'] as const,
}
