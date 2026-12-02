import { Alert, Button } from 'antd'
import { AppError } from '../../api/client'
import { getErrorMessage } from '../../theme/errorMessages'

interface ErrorAlertProps {
  error: unknown
  onRetry?: () => void
}

export function ErrorAlert({ error, onRetry }: ErrorAlertProps) {
  const appError = error instanceof AppError ? error : new AppError('UNKNOWN', '操作失败')
  const definition = getErrorMessage(appError.code, appError.traceId)

  return (
    <div className="page-state">
      <Alert
        showIcon
        type="error"
        message={definition.message}
        description={definition.action}
        action={onRetry ? <Button size="small" onClick={onRetry}>重试</Button> : undefined}
      />
    </div>
  )
}
