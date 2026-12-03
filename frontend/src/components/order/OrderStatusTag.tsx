import { Tag } from 'antd'
import { getStatusDefinition } from '../../theme/statusMap'

export function OrderStatusTag({ status }: { status: string }) {
  const definition = getStatusDefinition(status)
  return <Tag color={definition.color}>{definition.label}</Tag>
}
