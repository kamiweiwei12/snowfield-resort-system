import { Button, Result } from 'antd'
import { Link } from 'react-router-dom'

export function ForbiddenPage() {
  return (
    <main className="status-page">
      <Result
        status="403"
        title="无管理权限"
        subTitle="当前账号不是管理员，无法进入运营管理端。服务端仍会独立执行权限校验。"
        extra={<Link to="/"><Button type="primary">返回用户端</Button></Link>}
      />
    </main>
  )
}
