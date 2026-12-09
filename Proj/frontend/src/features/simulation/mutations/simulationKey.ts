// Every simulation request of one mission shares this key, so the panel can disable itself while one is in flight.
export const simulationKey = (missionId: number) => ['simulation', missionId] as const
