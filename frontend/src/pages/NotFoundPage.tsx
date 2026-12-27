import { Link } from 'react-router-dom'

export function NotFoundPage() {
  return <main className="status-page">
    <section>
      <span>SNOWFIELD / 404</span>
      <h1>页面不存在</h1>
      <p>链接可能已失效，请检查地址或返回首页重新选择行程。</p>
      <Link to="/">返回首页</Link>
    </section>
  </main>
}
