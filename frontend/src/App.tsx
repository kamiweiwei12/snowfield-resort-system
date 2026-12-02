import { ConfigProvider } from 'antd'
import zhCN from 'antd/locale/zh_CN'
import { Suspense } from 'react'
import { RouterProvider } from 'react-router-dom'
import { appRouter } from './app/router'
import { alpineTheme } from './theme/antdTheme'

function App() {
  return (
    <ConfigProvider locale={zhCN} theme={alpineTheme}>
      <Suspense fallback={<div className="route-loading" role="status">页面加载中…</div>}>
        <RouterProvider router={appRouter} />
      </Suspense>
    </ConfigProvider>
  )
}

export default App
