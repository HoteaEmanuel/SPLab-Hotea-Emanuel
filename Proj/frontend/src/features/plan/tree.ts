import type { NodeType, TreeNode } from '@/api/types'

export interface FlatManeuver {
  id: number
  name: string
  phaseId: number
  phaseName: string
}

export function findNode(root: TreeNode, type: NodeType, id: number): TreeNode | undefined {
  if (root.type === type && root.id === id) return root
  for (const child of root.children) {
    const found = findNode(child, type, id)
    if (found) return found
  }
  return undefined
}

// The maneuvers of the mission in tree order: this is the order of the simulation's steps.
// A phase without maneuvers contributes nothing.
export function flattenManeuvers(root: TreeNode): FlatManeuver[] {
  return root.children
    .filter((phase) => phase.type === 'PHASE')
    .flatMap((phase) =>
      phase.children
        .filter((child) => child.type === 'MANEUVER')
        .map((maneuver) => ({ id: maneuver.id, name: maneuver.name, phaseId: phase.id, phaseName: phase.name })),
    )
}
