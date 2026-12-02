import { Card, Skeleton, Space } from 'antd'

export function PageSkeleton() {
  return (
    <div className="page-state" role="status" aria-label="页面加载中">
      <Space orientation="vertical" size="large" style={{ width: '100%' }}>
        <Skeleton active paragraph={{ rows: 1 }} title={{ width: '42%' }} />
        <Card><Skeleton active paragraph={{ rows: 4 }} /></Card>
      </Space>
    </div>
  )
}
