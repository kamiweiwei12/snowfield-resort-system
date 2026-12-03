import { ConfigProvider } from 'antd'
import zhCN from 'antd/locale/zh_CN'
import { Suspense } from 'react'
import { RouterProvider } from 'react-router-dom'
import { appRouter } from './app/router'
import { AuthBootstrap } from './app/AuthBootstrap'
import { alpineTheme } from './theme/antdTheme'

function App() {
  return (
    <ConfigProvider locale={zhCN} theme={alpineTheme}>
      <Suspense fallback={<div className="route-loading" role="status">页面加载中…</div>}>
        <AuthBootstrap><RouterProvider router={appRouter} /></AuthBootstrap>
      </Suspense>
    </ConfigProvider>
  )
}

export default App
