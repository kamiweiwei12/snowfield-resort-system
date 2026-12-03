import { CheckCircleOutlined, ClockCircleOutlined } from '@ant-design/icons'
import { Card, Space, Tag, Typography } from 'antd'

interface RoutePlaceholderPageProps {
  eyebrow: string
  title: string
  description: string
  nextTask: string
  admin?: boolean
}

export function RoutePlaceholderPage({ eyebrow, title, description, nextTask, admin }: RoutePlaceholderPageProps) {
  return (
    <main className={admin ? 'route-page route-page-admin' : 'route-page'}>
      <Card className="route-card" variant="borderless">
        <Space orientation="vertical" size="large">
          <Tag icon={<CheckCircleOutlined />} color="success">路由与权限边界已建立</Tag>
          <div>
            <Typography.Text className="route-eyebrow">{eyebrow}</Typography.Text>
            <Typography.Title level={1}>{title}</Typography.Title>
            <Typography.Paragraph className="route-description">{description}</Typography.Paragraph>
          </div>
          <Tag icon={<ClockCircleOutlined />}>业务实现归属：{nextTask}</Tag>
          <Typography.Text type="secondary">
            当前只交付 INF-06 页面骨架；没有使用 Mock 数据，也不代表对应后端接口已完成联调。
          </Typography.Text>
        </Space>
      </Card>
    </main>
  )
}
