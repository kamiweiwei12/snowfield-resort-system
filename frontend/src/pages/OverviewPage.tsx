import { useCallback, useEffect, useRef, useState } from 'react'
import { Button, Card, Form, Input, Space, Typography } from 'antd'
import { Link } from 'react-router-dom'
import { init, use as registerCharts } from 'echarts/core'
import { LineChart, BarChart } from 'echarts/charts'
import { GridComponent, LegendComponent, TooltipComponent } from 'echarts/components'
import { CanvasRenderer } from 'echarts/renderers'
import { apiRequest } from '../api/client'
import { rate, summarize } from '../app/reporting'
import { useAdminData } from '../app/useAdminData'
import type { ReportingDay } from '../types/api'

registerCharts([LineChart, BarChart, GridComponent, LegendComponent, TooltipComponent, CanvasRenderer])

function Trend({ days }: { days: ReportingDay[] }) {
  const container = useRef<HTMLDivElement>(null)
  useEffect(() => {
    const node = container.current!
    const chart = init(node)
    chart.setOption({
      color: ['#14766c', '#c87929'],
      tooltip: { trigger: 'axis' },
      legend: { bottom: 0 },
      grid: { left: 12, right: 18, top: 46, bottom: 48, containLabel: true },
      xAxis: { type: 'category', data: days.map(day => day.date) },
      yAxis: [{ type: 'value', name: '元' }, { type: 'value', name: '单', minInterval: 1 }],
      series: [
        { name: '模拟实收', type: 'bar', barMaxWidth: 32, data: days.map(day => Number(day.revenue)) },
        { name: '订单量', type: 'line', yAxisIndex: 1, data: days.map(day => day.orders) },
      ],
    })
    const observer = new ResizeObserver(() => chart.resize())
    observer.observe(node)
    return () => { observer.disconnect(); chart.dispose() }
  }, [days])
  return <div ref={container} style={{ height: 310 }} role="img" aria-label="每日模拟实收及订单量趋势" />
}

function Results({ days }: { days: ReportingDay[] }) {
  const totals = summarize(days)
  return <>
    <p>{days[0].date} 至 {days.at(-1)?.date} · 北京时间 · 全部营地</p>
    <div className="report-metrics">
      {[
        ['模拟实收（含押金）', '¥' + totals.revenue],
        ['新建订单', totals.orders + ' 单'],
        ['过夜预订率', totals.nights],
        ['装备利用率', totals.equipment],
      ].map(([label, value]) => <Card key={label}><Typography.Text type="secondary">{label}</Typography.Text>
        <Typography.Title level={3}>{value}</Typography.Title></Card>)}
    </div>
    <Card title="每日趋势" extra={<Link to="/admin/orders">查询订单</Link>}><Trend days={days} /></Card>
    <Card title="场次预约与核销">
      <table className="report-table"><thead><tr><th>业务</th><th>预约人次</th><th>核销人次</th><th>核销率</th></tr></thead>
        <tbody>{[totals.ski, totals.lift].map(([booked, used], i) =>
          <tr key={i}><th>{i ? '缆车' : '滑雪票及课程'}</th><td>{booked}</td><td>{used}</td><td>{rate(used, booked)}</td></tr>)}</tbody>
      </table>
    </Card>
    <details><summary>统计口径与限制</summary>
      <p>按支付日汇总当前成功且未退款的模拟支付，含押金。退款会改变原支付日的实收。订单按创建日计，包含取消和过期。</p>
      <p>过夜预订率为已确认、使用中或已履约间夜占可售间夜的比例，不计退房日。已订间夜计入供给，其他间夜按当前开放规则与维修记录估算。</p>
      <p>按场次开始日统计当前占用名额（含待支付）和成功核销人次。装备按已取件至归还或当前的件时除以可租件时，分母按完整自然日计算。</p>
      <p>历史运营状态和批量库存缺少完整快照，供给估算随配置变化。分母为零时显示“—”。</p>
    </details>
  </>
}

export function OverviewPage() {
  const [range, setRange] = useState<{ start?: string; end?: string }>({})
  const [form] = Form.useForm()
  const { data, feedback, reload } = useAdminData(useCallback(() =>
    apiRequest<ReportingDay[]>({ url: '/admin/statistics/overview', params: range }), [range]))
  return <main className="report-overview">
    <Typography.Title level={2}>运营概览</Typography.Title>
    <Form form={form} layout="inline" className="admin-filters" onFinish={values => setRange({ start: values.start, end: values.end })}>
      <Form.Item label="开始" name="start" rules={[{ required: true, message: '请选择开始日期' }]}><Input type="date" /></Form.Item>
      <Form.Item label="结束" name="end" dependencies={['start']} rules={[{ required: true, message: '请选择结束日期' }, {
        validator: (_, value) => {
          const length = (Date.parse(value) - Date.parse(form.getFieldValue('start'))) / 86400000
          return length < 0 || length > 365 ? Promise.reject(new Error('请选择 1 至 366 天')) : Promise.resolve()
        },
      }]}><Input type="date" /></Form.Item>
      <Space wrap><Button type="primary" htmlType="submit">查询</Button>
        <Button onClick={() => { form.resetFields(); setRange({}) }}>近 30 天</Button>
        <Button onClick={reload}>刷新</Button></Space>
    </Form>
    {feedback ?? (data?.length ? <Results days={data} /> : <p>暂无数据</p>)}
  </main>
}
