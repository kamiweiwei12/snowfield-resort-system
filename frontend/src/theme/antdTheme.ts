import type { ThemeConfig } from 'antd'

export const alpineTheme: ThemeConfig = {
  token: {
    colorPrimary: '#1F4E5F',
    colorInfo: '#1F4E5F',
    colorSuccess: '#1E7B4F',
    colorWarning: '#9A5B00',
    colorError: '#B42318',
    colorText: '#17313B',
    colorTextSecondary: '#5E7078',
    colorBgBase: '#F4F7F8',
    colorBorder: '#D9E2E6',
    borderRadius: 8,
    fontFamily: 'Inter, "Noto Sans SC", "PingFang SC", "Microsoft YaHei", sans-serif',
  },
  components: {
    Button: { controlHeightLG: 44, primaryShadow: 'none' },
    Card: { borderRadiusLG: 12, boxShadowTertiary: '0 10px 30px rgba(23, 49, 59, 0.08)' },
    Table: { headerBg: '#EDF3F5', headerColor: '#17313B' },
  },
}
