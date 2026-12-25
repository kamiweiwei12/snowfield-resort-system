import { Link } from 'react-router-dom'

export function ForbiddenPage() {
  return <main className="status-page">
    <section>
      <span>SNOWFIELD / 403</span>
      <h1>无管理权限</h1>
      <p>当前账户无法进入运营后台。请使用管理员账户登录，或返回雪野营地。</p>
      <Link to="/">返回用户端</Link>
      <Link to="/admin/login">运营登录</Link>
    </section>
  </main>
}
