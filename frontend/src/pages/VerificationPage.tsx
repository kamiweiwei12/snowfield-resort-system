import { Alert, Button, Card, Form, Input, Space, Typography } from 'antd'
import { useRef, useState } from 'react'
import { AppError } from '../api/client'
import { verify } from '../api/fulfillment'
import { formatOrderDate, validOrderId } from '../app/orderRules'
import { ErrorAlert } from '../components/feedback/ErrorAlert'
import type { VerificationRequest, VerificationResponse } from '../types/api'

export function VerificationPage() {
  const [form] = Form.useForm<VerificationRequest>()
  const [pending, setPending] = useState(false)
  const [result, setResult] = useState<VerificationResponse>()
  const [error, setError] = useState<unknown>()
  const submitting = useRef(false)
  const key = useRef<string | null>(null)
  function reset() {
    key.current = null
    setResult(undefined)
    setError(undefined)
  }
  async function submit(values: VerificationRequest) {
    if (submitting.current) return
    submitting.current = true
    setPending(true)
    setResult(undefined)
    setError(undefined)
    key.current ??= crypto.randomUUID()
    try {
      const response = await verify({ tokenCode: values.tokenCode.trim(), liftSlotId: values.liftSlotId?.trim() || undefined }, key.current)
      key.current = null
      form.resetFields()
      setResult(response)
    } catch (caught) {
      if (!(caught instanceof AppError) || caught.code !== 'NETWORK_ERROR') key.current = null
      setError(caught)
    } finally {
      submitting.current = false
      setPending(false)
    }
  }
  return <main className="verification-desk">
    <Typography.Title level={2}>核销工作台</Typography.Title>
    <Card title="滑雪票、课程与缆车">
      <Alert type="warning" showIcon title="每次核销一人，成功后无法撤销。" />
      <Form layout="vertical" autoComplete="off" disabled={pending} form={form} onValuesChange={reset} onFinish={submit}>
        <Form.Item name="tokenCode" label="核销码" rules={[
          { required: true, whitespace: true, max: 128, message: '请输入单个核销码' },
          { pattern: /^\S+$/, message: '请一次输入一个核销码，不含空格' },
        ]}><Input.Password autoComplete="new-password" placeholder="输入或粘贴一枚核销码" /></Form.Item>
        <Form.Item name="liftSlotId" label="缆车时段 ID（选填）" extra="填入后校验是否匹配该时段，滑雪票和课程请留空。"
          rules={[{ validator: (_, value) => !value || validOrderId(value) ? Promise.resolve() : Promise.reject(new Error('请输入有效时段 ID')) }]}>
          <Input inputMode="numeric" />
        </Form.Item>
        <Space wrap>
          <Button type="primary" htmlType="submit" loading={pending}>{error instanceof AppError && error.code === 'NETWORK_ERROR' ? '重试本次核销' : '确认核销'}</Button>
          <Button onClick={() => { form.resetFields(); reset() }}>清空</Button>
        </Space>
      </Form>
      <div role="status">
        {result && <Alert showIcon type="success" title="核销成功" description={<>
          <div>事件 #{result.verificationEventId} · 订单项 #{result.orderItemId}</div>
          <div>票证 #{result.tokenId}{result.liftSlotId && ` · 缆车时段 #${result.liftSlotId}`}</div>
          <div>{formatOrderDate(result.verifiedAt)}</div>
        </>} />}
        {error ? <ErrorAlert error={error} /> : null}
      </div>
    </Card>
    <aside>
      <h3>现场核对</h3>
      <ol>
        <li>请旅客出示支付成功后取得的核销码。</li>
        <li>核对项目与预约时间，仅在对应时段内核销。</li>
        <li>看到核销成功后放行。网络中断时保留输入，点击重试本次核销。</li>
      </ol>
    </aside>
  </main>
}
