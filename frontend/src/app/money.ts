export function formatCny(value: string) {
  const amount = Number(value)
  return Number.isFinite(amount)
    ? new Intl.NumberFormat('zh-CN', { style: 'currency', currency: 'CNY', minimumFractionDigits: 2 }).format(amount)
    : `¥${value}`
}
