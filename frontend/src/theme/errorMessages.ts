export interface ErrorMessageDefinition {
  message: string
  action?: string
}

export const errorMessages: Record<string, ErrorMessageDefinition> = {
  VALIDATION_FAILED: { message: '请检查填写内容', action: '修正标记字段后重试' },
  INVALID_TIME_RANGE: { message: '所选时间范围无效', action: '重新选择开始与结束时间' },
  INVALID_STATE_TRANSITION: { message: '当前状态不允许此操作', action: '刷新页面查看最新状态' },
  AUTH_REQUIRED: { message: '请先登录', action: '登录后继续' },
  INVALID_CREDENTIALS: { message: '邮箱或密码不正确', action: '检查后重新登录' },
  TOKEN_INVALID: { message: '登录凭证无效', action: '请重新登录' },
  TOKEN_EXPIRED: { message: '登录已过期', action: '请重新登录' },
  ACCESS_DENIED: { message: '无权执行此操作', action: '联系管理员确认权限' },
  RESOURCE_NOT_FOUND: { message: '资源不存在或已下架' },
  ORDER_NOT_FOUND: { message: '订单不存在' },
  VERIFICATION_CODE_NOT_FOUND: { message: '核销码不存在' },
  BOOKING_CONFLICT: { message: '所选资源已被预订', action: '调整日期或选择其他资源' },
  CAPACITY_EXCEEDED: { message: '所选人数超过容量', action: '减少人数或更换资源' },
  INVENTORY_INSUFFICIENT: { message: '当前库存不足', action: '调整数量后重试' },
  ALREADY_VERIFIED: { message: '该核销码已使用' },
  IDEMPOTENCY_CONFLICT: { message: '重复请求的内容不一致', action: '刷新页面后重新操作' },
  PRICE_CHANGED: { message: '价格已发生变化', action: '确认最新报价后继续' },
  PRICE_RULE_CONFLICT: { message: '价格规则存在冲突', action: '调整规则范围后重试' },
  EMAIL_ALREADY_REGISTERED: { message: '该邮箱已注册', action: '直接登录或更换邮箱' },
  VERIFICATION_CODE_EXPIRED: { message: '当前不在核销有效期内' },
  VERIFICATION_CODE_VOID: { message: '核销码已作废' },
  VERIFICATION_SLOT_MISMATCH: { message: '核销码与时段不符', action: '请核对预约的缆车时段 ID' },
  ORDER_EXPIRED: { message: '订单已过期', action: '重新选择资源并下单' },
  RESOURCE_NOT_OPEN: { message: '资源当前未开放', action: '选择其他日期或资源' },
  PACKAGE_NOT_AVAILABLE: { message: '套餐当前不可用', action: '选择其他产品' },
  INTERNAL_ERROR: { message: '服务暂时异常', action: '稍后重试' },
  NETWORK_ERROR: { message: '网络连接失败', action: '检查网络后重试' },
}

export function getErrorMessage(code: string, traceId?: string): ErrorMessageDefinition {
  return errorMessages[code] ?? {
    message: `操作失败，请稍后重试${traceId ? `（${traceId}）` : ''}`,
  }
}
