import { Button, Form, Input, InputNumber, Select } from 'antd'
import { buildLodgingSelection, type StaySearchValues } from '../../app/staySearch'
import type { CampgroundResponse } from '../../types/api'

const resourceKinds = [
  ['GRASS_SITE', '草地营位'], ['PLATFORM_SITE', '平台营位'], ['RV_SITE', '房车营位'],
  ['HOMESTAY_ROOM', '民宿房间'], ['CABIN', '山地木屋'],
] as const

export function BookingSearch({ values, onSubmit, compact = false, campgrounds = [] }: {
  values: StaySearchValues
  onSubmit: (values: StaySearchValues) => void
  compact?: boolean
  campgrounds?: CampgroundResponse[]
}) {
  const [form] = Form.useForm<StaySearchValues>()
  const stayMode = Form.useWatch('stayMode', form) ?? values.stayMode

  function submit(nextValues: StaySearchValues) {
    try {
      buildLodgingSelection('1', nextValues)
      onSubmit(nextValues)
    } catch (error) {
      form.setFields([{ name: 'departureDate', errors: [error instanceof Error ? error.message : '日期范围无效'] }])
    }
  }

  return (
    <Form className={`booking-search ${compact ? 'booking-search-compact' : ''}`} form={form} layout="vertical" initialValues={values} onFinish={submit} requiredMark={false}>
      {!compact && campgrounds.length > 0 && (
        <Form.Item name="campgroundId" label="营地" rules={[{ required: true, message: '请选择营地' }]}>
          <Select options={campgrounds.map((campground) => ({ value: campground.id, label: campground.name }))} />
        </Form.Item>
      )}
      <Form.Item name="arrivalDate" label={stayMode === 'DAY_PASS' ? '使用日期' : '到店日期'} rules={[{ required: true, message: '请选择日期' }]}>
        <Input type="date" />
      </Form.Item>
      <Form.Item name="departureDate" label="离店日期" rules={[{ required: stayMode === 'OVERNIGHT', message: '请选择离店日期' }]}>
        <Input type="date" disabled={stayMode === 'DAY_PASS'} />
      </Form.Item>
      <Form.Item name="stayMode" label="住宿模式">
        <Select options={[{ value: 'OVERNIGHT', label: '过夜住宿' }, { value: 'DAY_PASS', label: '日间营位' }]} />
      </Form.Item>
      <Form.Item name="guestCount" label="人数" rules={[{ required: true, message: '请输入人数' }]}>
        <InputNumber min={1} max={20} precision={0} />
      </Form.Item>
      {!compact && (
        <Form.Item name="resourceKind" label="资源类型">
          <Select allowClear placeholder="全部类型" options={resourceKinds.map(([value, label]) => ({ value, label }))} />
        </Form.Item>
      )}
      <Form.Item className="booking-search-action" label=" ">
        <Button block type="primary" htmlType="submit">查询可用资源</Button>
      </Form.Item>
    </Form>
  )
}
