import { ArrowLeftOutlined, ArrowRightOutlined, CheckCircleOutlined } from '@ant-design/icons'
import { Skeleton } from 'antd'
import { useEffect, useState } from 'react'
import { Link, useNavigate } from 'react-router-dom'
import { getCampgrounds } from '../api/catalog'
import { defaultStaySearch, staySearchParams } from '../app/staySearch'
import { BookingSearch } from '../components/booking/BookingSearch'
import { ErrorAlert } from '../components/feedback/ErrorAlert'
import type { CampgroundResponse } from '../types/api'
import '../styles/home.css'

const views = [
  ['lake', '群山与湖畔木屋'],
  ['peak', '云雾中的雪峰'],
  ['camp', '日落时分的帐篷'],
]
const guides = [
  ['camp', '/stay', '山野住宿', '从日间小憩到帐篷过夜'],
  ['ski', '/ski', '滑雪票与课程', '挑选滑雪场次，预约课程'],
  ['peak', '/packages', '双人住滑套餐', '住进山间木屋，搭配日票或双人课程'],
]

function HomeSearch() {
  const navigate = useNavigate()
  const [grounds, setGrounds] = useState<CampgroundResponse[]>()
  const [error, setError] = useState<unknown>()
  const [attempt, setAttempt] = useState(0)

  useEffect(() => {
    let active = true
    getCampgrounds().then(data => {
      if (active) setGrounds(data)
    }).catch(reason => {
      if (active) setError(reason)
    })
    return () => { active = false }
  }, [attempt])

  if (error) return <ErrorAlert error={error} onRetry={() => {
    setError(null)
    setAttempt(value => value + 1)
  }} />
  if (!grounds) return <div role="status" aria-label="正在加载营地"><Skeleton active paragraph={{ rows: 1 }} /></div>
  if (!grounds.length) return <p role="status">营地未开放，请稍后再来。</p>

  return <BookingSearch home campgrounds={grounds} values={{ ...defaultStaySearch(), campgroundId: grounds[0].id }}
    onSubmit={values => navigate('/stay?' + staySearchParams(values))} />
}

export function FoundationPage() {
  const [slide, setSlide] = useState(0)
  const [photo, caption] = views[slide]
  return <main className="alpine-home">
    <section className="alpine-hero" aria-label="雪野营地风光">
      <img src={`/alpine/${photo}.jpg`} alt={caption} fetchPriority="high" />
      <div>
        <div className="alpine-kicker">Snowfield Resort</div>
        <h1>在山与湖之间，<br />住进四季。</h1>
        <p>夏天在湖畔扎营，冬天沿雪道滑下。</p>
        <div className="alpine-seasons">
          <Link to="/stay">夏季营地 <ArrowRightOutlined /></Link>
          <Link to="/ski">冬季滑雪 <ArrowRightOutlined /></Link>
        </div>
      </div>
      <div className="alpine-slider">
        <span aria-live="polite" aria-atomic="true">0{slide + 1}　/　0{views.length}</span>
        <button aria-label="上一张山景" onClick={() => setSlide((slide + views.length - 1) % views.length)}><ArrowLeftOutlined /></button>
        <button aria-label="下一张山景" onClick={() => setSlide((slide + 1) % views.length)}><ArrowRightOutlined /></button>
      </div>
    </section>
    <section className="home-search" aria-label="快速查询住宿"><HomeSearch /></section>
    <section id="experiences" className="alpine-guide">
      <div className="alpine-kicker">Field guide</div>
      <h2>在山里度过假期</h2>
      <div className="guide-grid">
        {guides.map(([image, path, title, detail]) => <Link key={path} to={path}>
          <img src={`/alpine/${image}.jpg`} alt="" loading="lazy" />
          <h3>{title}<ArrowRightOutlined /></h3>
          <p>{detail}</p>
        </Link>)}
      </div>
      <Link to="/ski/lifts">预约雪山缆车 <ArrowRightOutlined /></Link>
      <Link to="/ski/rental">查看装备租赁 <ArrowRightOutlined /></Link>
    </section>
    <ul className="alpine-service">
      {['北京时间', '下单前核对价格', '模拟支付，无真实扣款'].map(text => <li key={text}><CheckCircleOutlined /> {text}</li>)}
    </ul>
  </main>
}
