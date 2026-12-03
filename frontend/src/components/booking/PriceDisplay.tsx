import { Typography } from 'antd'
import { formatCny } from '../../app/money'

export function PriceDisplay({ value, prefix }: { value: string; prefix?: string }) {
  return <Typography.Text className="price-display" strong>{prefix}{formatCny(value)}</Typography.Text>
}
