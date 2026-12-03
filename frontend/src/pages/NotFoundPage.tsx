import { Button, Result } from 'antd'
import { Link } from 'react-router-dom'

export function NotFoundPage() {
  return (
    <main className="status-page">
      <Result
        status="404"
        title="页面不存在"
        subTitle="当前路由尚未开放，或地址已经失效。"
        extra={<Link to="/"><Button type="primary">返回首页</Button></Link>}
      />
    </main>
  )
}
