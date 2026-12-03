import { CopyOutlined, PrinterOutlined } from '@ant-design/icons'
import { Alert, Button, Space } from 'antd'
import { useState } from 'react'
import type { VerificationCodeResponse } from '../../types/api'
import { formatOrderDate } from '../../app/orderRules'

export function VerificationCodeList({ codes }: { codes: VerificationCodeResponse[] }) {
  const [copied, setCopied] = useState(false)

  async function copyAll() {
    await navigator.clipboard.writeText(codes.map((code) => code.tokenCode).join('\n'))
    setCopied(true)
  }

  return (
    <section className="verification-codes">
      <Alert showIcon type="warning" title="请立即保存核销码" description="明文只在首次成功响应和当前页面会话中显示；刷新或关闭后无法再次获取。" />
      {codes.map((code) => (
        <div className="verification-code" key={code.tokenId}>
          <code>{code.tokenCode}</code>
          <span>{formatOrderDate(code.validFrom)} — {formatOrderDate(code.validUntil)}</span>
        </div>
      ))}
      <Space wrap><Button icon={<CopyOutlined />} onClick={() => void copyAll()}>{copied ? '已复制' : '复制全部'}</Button><Button icon={<PrinterOutlined />} onClick={() => window.print()}>打印</Button></Space>
    </section>
  )
}
