import { Button, Form, Input, InputNumber, Select } from 'antd'
import { ArrowRightOutlined, CalendarOutlined, TeamOutlined, HomeOutlined } from '@ant-design/icons'
import { buildLodgingSelection, normalizeStaySearch, type StaySearchValues } from '../../app/staySearch'
import type { CampgroundResponse } from '../../types/api'

const resourceKinds = [
  ['GRASS_SITE', '草地营位'], ['PLATFORM_SITE', '平台营位'], ['RV_SITE', '房车营位'],
  ['HOMESTAY_ROOM', '民宿房间'], ['CABIN', '山地木屋'],
] as const

export function BookingSearch({ values, onSubmit, onEdit, compact = false, home = false, campgrounds = [] }: {
  values: StaySearchValues
  onSubmit: (values: StaySearchValues) => void
  onEdit?: () => void
  compact?: boolean
  home?: boolean
  campgrounds?: CampgroundResponse[]
}) {
  const [form] = Form.useForm<StaySearchValues>()
  const stayMode = Form.useWatch('stayMode', form) ?? values.stayMode

  function submit(fields: StaySearchValues) {
    const nextValues = normalizeStaySearch(fields)
    try {
      buildLodgingSelection('1', nextValues)
      onSubmit(home && campgrounds.length === 1 ? { ...nextValues, campgroundId: campgrounds[0].id } : nextValues)
    } catch (error) {
      form.setFields([{ name: 'departureDate', errors: [error instanceof Error ? error.message : '日期范围无效'] }])
    }
  }

  return (
    <Form className={`booking-search ${compact ? 'booking-search-compact' : ''}`} form={form} layout="vertical" initialValues={values} onValuesChange={onEdit} onFinish={submit} requiredMark={false}>
      {!compact && campgrounds.length > (home ? 1 : 0) && (
        <Form.Item name="campgroundId" label="营地" rules={[{ required: true, message: '请选择营地' }]}>
          <Select options={campgrounds.map((campground) => ({ value: campground.id, label: campground.name }))} />
        </Form.Item>
      )}
      <Form.Item name="stayMode" label={<>{home && <HomeOutlined />}住宿模式</>}>
        <Select options={[{ value: 'OVERNIGHT', label: '过夜住宿' }, { value: 'DAY_PASS', label: '日间营位' }]} />
      </Form.Item>
      <Form.Item name="arrivalDate" label={<>{home && <CalendarOutlined />}{stayMode === 'DAY_PASS' ? '使用日期' : '到店日期'}</>} rules={[{ required: true, message: '请选择日期' }]}>
        <Input type="date" />
      </Form.Item>
      <Form.Item name="departureDate" label={<>{home && <CalendarOutlined />}离店日期</>} dependencies={['stayMode', 'arrivalDate']}
        getValueProps={stayMode === 'DAY_PASS' ? () => ({ value: form.getFieldValue('arrivalDate') }) : undefined}
        rules={[{ required: stayMode === 'OVERNIGHT', message: '请选择离店日期' }]}>
        <Input type="date" disabled={stayMode === 'DAY_PASS'} />
      </Form.Item>
      <Form.Item name="guestCount" label={<>{home && <TeamOutlined />}人数</>} rules={[{ required: true, message: '请输入人数' }]}>
        <InputNumber min={1} max={20} precision={0} />
      </Form.Item>
      {!compact && !home && (
        <Form.Item name="resourceKind" label="资源类型">
          <Select allowClear placeholder="全部类型" options={resourceKinds.map(([value, label]) => ({ value, label }))} />
        </Form.Item>
      )}
      <Form.Item className="booking-search-action" label={compact || home ? undefined : ' '}>
        <Button block type="primary" htmlType="submit">{home ? <>查询住宿 <ArrowRightOutlined /></> : compact ? '更新报价' : '查询住宿'}</Button>
      </Form.Item>
    </Form>
  )
}
