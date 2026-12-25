import { ArrowRightOutlined } from '@ant-design/icons'
import { useSyncExternalStore } from 'react'
import { Link } from 'react-router-dom'
import { formatOrderDate } from '../app/orderRules'
import { authStore } from '../state/authStore'
import '../styles/guide.css'

export function GuidePage() {
  return <main className="field-guide">
    <header><span>SNOWFIELD / FIELD GUIDE</span><h1>关于雪野营地</h1></header>
    <div className="guide-sections">
      <section>
        <h2>准备出发</h2>
        <p>雪野营地是一个度假区预订课程项目。所有支付和退款均为模拟操作，不会实际扣款，也不会产生真实的住宿或游玩预订。</p>
        <nav aria-label="选择旅程">
          <Link to="/stay">夏季住宿 <ArrowRightOutlined /></Link>
          <Link to="/ski">冬季滑雪 <ArrowRightOutlined /></Link>
        </nav>
      </section>
      <section>
        <h2>预订常见问题</h2>
        <details open><summary>不同项目可以一起结算吗？</summary>
          <p>同一营地的住宿、滑雪、缆车和租赁项目可以加入同一行程。请在确认行程时核对时段、数量和押金，时间均为北京时间。</p></details>
        <details><summary>如何继续支付或取消订单？</summary>
          <p>登录后进入「我的订单」，在截止时间前继续模拟支付。打开详情可查看能否取消。已有项目开始或完成履约时无法整单取消。</p></details>
        <details><summary>在哪里查看核销码？</summary>
          <p>滑雪票、课程和缆车的核销码在首次模拟支付成功后显示，请及时保存。刷新或更换设备后无法再次显示，请联系现场管理员核对订单。</p></details>
        <Link to="/me/orders">我的订单 <ArrowRightOutlined /></Link>
      </section>
    </div>
  </main>
}

export function ProfilePage() {
  const { user } = useSyncExternalStore(authStore.subscribe, authStore.getSnapshot, authStore.getSnapshot)
  if (!user) return null
  return <main className="field-guide member-guide">
    <header><span>SNOWFIELD / MEMBER</span><h1>个人资料</h1></header>
    <div className="guide-sections">
      <section>
        <h2>{user.displayName}</h2>
        <nav aria-label="账户操作">
          <Link to="/me/orders">我的订单 <ArrowRightOutlined /></Link>
          <Link to="/checkout">查看行程 <ArrowRightOutlined /></Link>
          {user.roles.includes('ADMIN') && <Link to="/admin">运营管理 <ArrowRightOutlined /></Link>}
        </nav>
      </section>
      <dl>
        <div><dt>登录邮箱</dt><dd>{user.email}</dd></div>
        <div><dt>联系电话</dt><dd>{user.phone || '未填写'}</dd></div>
        <div><dt>账户角色</dt><dd>{user.roles.map(role => role === 'ADMIN' ? '管理员' : '顾客').join('、')}</dd></div>
        <div><dt>注册时间</dt><dd>{formatOrderDate(user.createdAt)}（北京时间）</dd></div>
      </dl>
    </div>
  </main>
}
