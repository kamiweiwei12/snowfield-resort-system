import { ArrowRightOutlined, CheckCircleFilled } from '@ant-design/icons'
import { Button, Space, Tag, Typography } from 'antd'

const { Paragraph, Text, Title } = Typography
const foundations = ['React + TypeScript', 'Ant Design', 'React Router', 'Axios', 'ECharts']

export function FoundationPage() {
  return (
    <main className="foundation-page">
      <section className="foundation-hero" aria-labelledby="foundation-title">
        <div className="foundation-copy">
          <Text className="foundation-eyebrow">SNOWFIELD RESORT</Text>
          <Title id="foundation-title" level={1}>四季山野，一处抵达</Title>
          <Paragraph className="foundation-lead">
            前端工程地基已经建立。预订、订单与运营页面将在后续任务中严格依据冻结契约逐步实现。
          </Paragraph>
          <Space wrap size={[8, 8]} className="foundation-tags">
            {foundations.map((item) => (
              <Tag key={item} icon={<CheckCircleFilled />}>{item}</Tag>
            ))}
          </Space>
          <div className="foundation-actions">
            <Button type="primary" size="large" disabled icon={<ArrowRightOutlined />}>
              业务页面尚未开放
            </Button>
            <Text type="secondary">当前交付范围：INF-05 工程初始化</Text>
          </div>
        </div>
        <div className="mountain-mark" aria-hidden="true">
          <span className="mountain mountain-back" />
          <span className="mountain mountain-front" />
          <span className="sun-disc" />
        </div>
      </section>
    </main>
  )
}
