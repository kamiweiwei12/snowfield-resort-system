# 主流程演示步骤（干净库 V1→V10）

录制时间：2026-12-22T06:39:41.459Z
视频：main-flow-clean-db-v1-v10.mp4

| # | 步骤 | 页面 URL |
|---|---|---|
| 1 | 首页 | `/` |
| 2 | 登录页 | `/login` |
| 3 | 填写登录 | `/login` |
| 4 | 登录成功 | `/me/orders` |
| 5 | 住宿搜索 | `/stay` |
| 6 | 报价页 | `/stay/31?arrivalDate=2026-12-23&departureDate=2026-12-24&stayMode=OVERNIGHT&guestCount=2&campgroundId=3` |
| 7 | 服务端报价 | `/stay/31?arrivalDate=2026-12-23&departureDate=2026-12-24&stayMode=OVERNIGHT&guestCount=2&campgroundId=3` |
| 8 | 订单已创建 | `/me/orders` |
| 9 | 订单详情待支付 | `/me/orders/13` |
| 10 | 支付页 | `/orders/13/pay` |
| 11 | 支付成功 | `/me/orders/13` |
| 12 | 取消后详情 | `/me/orders/13` |
| 13 | 订单列表已取消 | `/me/orders` |
| 14 | 权限校验 | `/admin/forbidden` |