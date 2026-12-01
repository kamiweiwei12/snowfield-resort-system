import { ConfigProvider } from 'antd'
import zhCN from 'antd/locale/zh_CN'
import { RouterProvider } from 'react-router-dom'
import { appRouter } from './app/router'
import { alpineTheme } from './theme/antdTheme'

function App() {
  return (
    <ConfigProvider locale={zhCN} theme={alpineTheme}>
      <RouterProvider router={appRouter} />
    </ConfigProvider>
  )
}

export default App
