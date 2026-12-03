import { LockOutlined, MailOutlined, PhoneOutlined, UserOutlined } from '@ant-design/icons'
import { Alert, Button, Card, Form, Input, Space, Typography } from 'antd'
import { useState } from 'react'
import { Link, useNavigate, useSearchParams } from 'react-router-dom'
import { login, register } from '../api/auth'
import { AppError } from '../api/client'
import { passwordValidationMessage, sanitizeReturnTo } from '../app/authRules'
import { authStore } from '../state/authStore'
import { getErrorMessage } from '../theme/errorMessages'

type AuthMode = 'login' | 'register' | 'admin'

interface AuthValues {
  email: string
  password: string
  confirmPassword?: string
  displayName?: string
  phone?: string
}

const authFieldNames = new Set<keyof AuthValues>(['email', 'password', 'confirmPassword', 'displayName', 'phone'])

function isAuthField(field: string): field is keyof AuthValues {
  return authFieldNames.has(field as keyof AuthValues)
}

const modeCopy = {
  login: { eyebrow: 'MEMBER ACCESS', title: '欢迎回到雪野', description: '登录后继续查看订单、支付状态与核销信息。' },
  register: { eyebrow: 'JOIN SNOWFIELD', title: '创建度假账户', description: '一个账户即可管理冬季滑雪与夏季营地订单。' },
  admin: { eyebrow: 'OPERATIONS ACCESS', title: '运营人员登录', description: '使用统一账户登录；仅 ADMIN 角色可进入管理工作台。' },
} satisfies Record<AuthMode, { eyebrow: string; title: string; description: string }>

function AuthPage({ mode }: { mode: AuthMode }) {
  const [form] = Form.useForm<AuthValues>()
  const [submitting, setSubmitting] = useState(false)
  const [error, setError] = useState<AppError | null>(null)
  const [searchParams] = useSearchParams()
  const navigate = useNavigate()
  const copy = modeCopy[mode]

  async function handleSubmit(values: AuthValues) {
    setSubmitting(true)
    setError(null)

    try {
      const auth = mode === 'register'
        ? await register({
            email: values.email.trim(),
            password: values.password,
            displayName: values.displayName!.trim(),
            ...(values.phone?.trim() ? { phone: values.phone.trim() } : {}),
          })
        : await login({ email: values.email.trim(), password: values.password })

      if (mode === 'admin' && !auth.user.roles.includes('ADMIN')) {
        authStore.logout()
        throw new AppError('ACCESS_DENIED', '当前账户没有管理员权限')
      }

      authStore.login(auth)
      const fallback = mode === 'admin' ? '/admin' : '/me/orders'
      navigate(sanitizeReturnTo(searchParams.get('returnTo'), fallback), { replace: true })
    } catch (caught) {
      const appError = caught instanceof AppError ? caught : new AppError('UNKNOWN', '操作失败')
      setError(appError)
      if (appError.fieldErrors.length) {
        form.setFields(appError.fieldErrors
          .filter(({ field }) => isAuthField(field))
          .map(({ field, message }) => ({ name: field as keyof AuthValues, errors: [message] })))
      }
    } finally {
      setSubmitting(false)
    }
  }

  const errorCopy = error ? getErrorMessage(error.code, error.traceId) : null

  return (
    <main className={`auth-page ${mode === 'admin' ? 'auth-page-admin' : ''}`}>
      <section className="auth-intro" aria-label="Snowfield Resort 品牌介绍">
        <Link className="auth-brand" to={mode === 'admin' ? '/admin/login' : '/'}>
          <span className="brand-mark" aria-hidden="true">S</span>
          <span>Snowfield Resort</span>
        </Link>
        <div>
          <Typography.Text className="auth-eyebrow">{copy.eyebrow}</Typography.Text>
          <Typography.Title>{copy.title}</Typography.Title>
          <Typography.Paragraph>{copy.description}</Typography.Paragraph>
        </div>
        <Typography.Text className="auth-note">山地假期，从一次清晰可靠的预订开始。</Typography.Text>
      </section>

      <Card className="auth-card" variant="borderless">
        <Typography.Title level={2}>{mode === 'register' ? '注册账户' : '账户登录'}</Typography.Title>
        <Typography.Paragraph type="secondary">
          {mode === 'admin' ? '管理端不会创建第二套账户体系。' : '凭证仅用于 Snowfield Resort 课程项目。'}
        </Typography.Paragraph>

        {errorCopy && (
          <Alert
            className="auth-alert"
            showIcon
            type="error"
            title={errorCopy.message}
            description={errorCopy.action}
          />
        )}

        <Form form={form} layout="vertical" requiredMark={false} onFinish={handleSubmit}>
          {mode === 'register' && (
            <Form.Item name="displayName" label="显示名称" rules={[{ required: true, whitespace: true, message: '请输入显示名称' }, { max: 64, message: '显示名称不能超过 64 个字符' }]}>
              <Input prefix={<UserOutlined />} autoComplete="name" placeholder="例如：雪野旅人" />
            </Form.Item>
          )}

          <Form.Item name="email" label="邮箱" normalize={(value: string) => value.trim()} rules={[{ required: true, message: '请输入邮箱' }, { type: 'email', message: '请输入有效邮箱' }, { max: 256, message: '邮箱不能超过 256 个字符' }]}>
            <Input prefix={<MailOutlined />} autoComplete="email" inputMode="email" placeholder="name@example.com" />
          </Form.Item>

          {mode === 'register' && (
            <Form.Item name="phone" label="手机号（选填）" rules={[{ max: 32, message: '手机号不能超过 32 个字符' }]}>
              <Input prefix={<PhoneOutlined />} autoComplete="tel" placeholder="用于订单联系" />
            </Form.Item>
          )}

          <Form.Item
            name="password"
            label="密码"
            rules={[
              { required: true, message: '请输入密码' },
              { validator: (_, value: string) => {
                if (!value) return Promise.resolve()
                const message = passwordValidationMessage(value)
                return message ? Promise.reject(new Error(message)) : Promise.resolve()
              } },
            ]}
          >
            <Input.Password prefix={<LockOutlined />} autoComplete={mode === 'register' ? 'new-password' : 'current-password'} placeholder="8–64 个字符" />
          </Form.Item>

          {mode === 'register' && (
            <Form.Item
              name="confirmPassword"
              label="确认密码"
              dependencies={['password']}
              rules={[
                { required: true, message: '请再次输入密码' },
                ({ getFieldValue }) => ({ validator: (_, value) => value === getFieldValue('password') ? Promise.resolve() : Promise.reject(new Error('两次输入的密码不一致')) }),
              ]}
            >
              <Input.Password prefix={<LockOutlined />} autoComplete="new-password" placeholder="再次输入密码" />
            </Form.Item>
          )}

          <Button block type="primary" htmlType="submit" size="large" loading={submitting}>
            {mode === 'register' ? '创建账户' : mode === 'admin' ? '进入运营工作台' : '登录'}
          </Button>
        </Form>

        <Space className="auth-switch" size={6}>
          {mode === 'register' ? <><span>已有账户？</span><Link to="/login">直接登录</Link></> : mode === 'login' ? <><span>还没有账户？</span><Link to="/register">立即注册</Link></> : <Link to="/">返回用户端首页</Link>}
        </Space>
      </Card>
    </main>
  )
}

export function LoginPage() {
  return <AuthPage mode="login" />
}

export function RegisterPage() {
  return <AuthPage mode="register" />
}

export function AdminLoginPage() {
  return <AuthPage mode="admin" />
}
