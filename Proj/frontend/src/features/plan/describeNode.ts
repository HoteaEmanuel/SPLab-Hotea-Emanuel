import type { TreeNode } from '@/api/types'
import { fmt } from '@/format'

// One line of text for a node, used for the leaves of the tree (items) and for plain labels.
export function describeNode(node: TreeNode): string {
  const data = node.data
  switch (node.type) {
    case 'FUEL':
      return `${fmt(Number(data.kg))} kg fuel`
    case 'DELTA_V':
      return `${fmt(Number(data.mps))} m/s delta-v`
    case 'DURATION':
      return `${fmt(Number(data.hours))} h`
    case 'NOTE':
      return String(data.text ?? '')
    case 'DIAGRAM': {
      const caption = data.caption ? ` - ${String(data.caption)}` : ''
      return `Diagram: ${String(data.kind)}${caption}`
    }
    default:
      return node.name
  }
}
