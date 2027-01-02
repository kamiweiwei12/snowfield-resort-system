import { Button, Empty, Select, Space, Typography } from 'antd'
import { useState, type ReactNode } from 'react'
import { getCampgrounds } from '../api/catalog'
import { useAdminData } from '../app/useAdminData'

export function CampgroundPanel({ title, children }: { title: string; children: (id: string) => ReactNode }) {
  const { data, feedback, reload } = useAdminData(getCampgrounds)
  const [selected, setSelected] = useState<string>()
  const id = selected ?? data?.[0]?.id
  return <main>
    <div className="management-heading">
      <Typography.Title level={2}>{title}</Typography.Title>
      {id && <Select aria-label="选择营地" value={id} onChange={setSelected} style={{ minWidth: 180 }}
        options={data?.map(camp => ({ label: camp.name, value: camp.id }))} />}
    </div>
    {feedback ?? (id ? <section key={id}>{children(id)}</section> :
      <Empty description="暂无启用的营地"><Button onClick={reload}>刷新营地</Button></Empty>)}
  </main>
}

export function ManagementHeading({ title, children }: { title: string; children: ReactNode }) {
  return <div className="management-heading"><Typography.Title level={3}>{title}</Typography.Title><Space wrap>{children}</Space></div>
}
