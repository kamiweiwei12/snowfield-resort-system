import { Button, Empty } from 'antd'

interface EmptyStateProps {
  title?: string
  description?: string
  actionLabel?: string
  onAction?: () => void
}

export function EmptyState({
  title = '暂时没有内容',
  description = '调整筛选条件后再试试。',
  actionLabel,
  onAction,
}: EmptyStateProps) {
  return (
    <div className="page-state">
      <Empty description={<><strong>{title}</strong><span className="state-description">{description}</span></>}>
        {actionLabel && onAction ? <Button onClick={onAction}>{actionLabel}</Button> : null}
      </Empty>
    </div>
  )
}
