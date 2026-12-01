# 前端参考网站研究

状态：`RESEARCH / VERIFIED AND UNIFIED`（2026-12-02）。本文只记录**实际抓取或渲染到的页面内容**与从中提炼的设计判断，不复制任何站点的代码、图片、字体或文案，也不把站点未验证的能力写成事实。

> 统一说明：`docs/design/FRONTEND_DESIGN_RESEARCH.md` 与 `FRONTEND_DESIGN_PROPOSAL.md` 现作为历史研究来源保留；冲突结论已在 `DESIGN_UNIFICATION.md` 裁定，实施只使用 `F-*` 正式编号和主方案路由。

## 0. 证据等级与抓取方法

| 等级 | 含义 |
|---|---|
| `A-FETCHED` | 本次通过网络请求取得真实页面正文/结构，可复核 |
| `A-RENDERED` | 本次通过浏览器实际渲染并观察可见页面，可复核 |
| `B-SEARCH` | 未直接抓取正文，仅通过搜索结果摘要（标题+片段）确认页面存在与内容方向 |
| `C-UNVERIFIED` | 传闻、记忆或推测，本轮已排除，不进入设计依据 |

抓取方式与限制（必须如实记录）：

- 2026-12-01 使用网络抓取工具请求目标 URL，记录 HTTP 状态与正文摘要；2026-12-02 又请求三个公开首页及其 HTML 明确引用的少量核心 CSS，并用浏览器观察 Verbier、Campspot 和 Whistler 当前可见首屏。
- 公开请求只用于分析结构、字体分工、色彩倾向、圆角与间距规律；临时 HTML/CSS 在摘要完成后删除，不进入 Git。未登录、未提交表单、未绕过风控、未保存 Cookie，也未把第三方素材用于 Snowfield。
- `whistlerblackcomb.com` 的网页型页面在抓取时返回站点自身的错误页（`The system cannot process your request ... support ID`），**未取得可读正文**；仅通过搜索索引摘要取得其首页与票务页的结构化片段，标为 `B-SEARCH`。该站点在本次研究中的可信度低于另外两个站点，方案中不以其为唯一依据。
- 未下载或入库任何第三方图片、字体或可执行脚本。方案中所有视觉素材必须为**项目自有、合法授权、自绘或明确占位**。

### 0.1 2026-12-02 公开资源观察摘要

| 站点 | HTTP/渲染 | 可复核观察 | 证据边界 |
|---|---|---|---|
| Whistler Blackcomb | 请求退出 0，但浏览器显示官网错误页 | 只出现预订外壳样式引用与错误页 | 不能声称观察到真实首页构图、颜色或动效 |
| Verbier | HTTP 200；浏览器成功 | 11 个 section、11 个 article；Raleway/Archivo 字体线索；高饱和红、黑白、近零圆角；移动首屏为雪山 + 强字标 + 住宿入口 | 色值和字体仅作研究事实，不复制 |
| Campspot | HTTP 200；浏览器成功 | Where/When/Who/Search 搜索卡；主题色 `#047645`、CSS 品牌绿 `#287645`；KansasNew/Hanken Grotesk 双字体；4px 间距与分级圆角 | 不复制字体文件、品牌绿、图片或营销功能 |

完整比较与统一取舍见 [DESIGN_UNIFICATION.md](./DESIGN_UNIFICATION.md)。

## 1. 概览

| # | 站点 | 官方链接 | 与本项目的对应关系 | 证据等级 |
|---|---|---|---|---|
| R1 | Whistler Blackcomb | <https://www.whistlerblackcomb.com/> | 冬季滑雪度假区整体品牌、缆车票、住宿打包、雪况信息 | `B-SEARCH`（网页正文抓取失败） |
| R2 | Verbier（用户指定 `.com`） | <https://www.verbier.com/> | 内容门户：住宿/餐饮/装备租赁/滑雪票的服务分类与导流 | `A-FETCHED`（2026-12-01 历史轮） |
| R2b | Verbier Tourist Office | <https://www.verbier.ch/en/> | 官方目的地品牌、冬夏活动和住宿分类 | `A-FETCHED + A-RENDERED`（2026-12-02） |
| R2a | Verbier 4Vallées 官方售票站 | <https://verbier4vallees.ch/en/online-shop/tickets> | 滑雪票**定价计算器 + 票种分组 + 在线购买**的后端商店形态 | `A-FETCHED`（导航与首屏，正文截断） |
| R3 | Campspot | <https://www.campspot.com/> | 露营/房车/木屋**搜索、日期选择、筛选项、营地详情、选择具体营位** | `A-FETCHED` |
| R3a | Campspot 管理软件站 | <https://software.campspot.com/> | 露营 PMS 的**运营管理端功能分组**（仅作为 B 端信息架构参考） | `A-FETCHED`（导航），功能细节 `B-SEARCH` |
| R4 | Campspot 营地示例页 | <https://www.campspot.com/park/whispering-hills-rv-park> | 资源详情页 + 站内可用性搜索 + 按营位类型分组的可用列表 | `A-FETCHED` |
| R5 | Campspot 营位选择页 | <https://www.campspot.com/whispering-hills-rv-park/site/3176> | “选具体营位”的二级弹层：先选日期/人数，再选具体位置 | `A-FETCHED` |
| R6 | Tourism Whistler | <https://www.whistler.com/skiing/lift-tickets/> | 滑雪票与住宿**打包销售**的另一种商业模式对照 | `B-SEARCH` |

补充说明：研究中涉及三个不同主体/域名：用户指定的 `verbier.com` 内容门户、官方旅游站 `verbier.ch`、以及缆车公司票价与商店 `verbier4vallees.ch`。**这种多站导流模式本项目不采用**（Snowfield 维持单用户、单订单、单库存体系）。

## 2. R1 Whistler Blackcomb

官方链接：<https://www.whistlerblackcomb.com/>

### 2.1 抓取实况

- 首页、`/plan-your-trip/lift-access/tickets.aspx`、`/plan-your-trip/lodging.aspx`、`/llms.txt` 均返回 HTTP 200，但正文为站点错误页：`The system cannot process your request. We apologize for any inconvenience. ... Please reference the following support ID: ...`。
- 因此**本次没有取得该站可读页面**。下列描述来自搜索索引摘要，仅用于“页面存在与内容方向”，不作为布局或视觉的证据。

### 2.2 可复核的内容方向（`B-SEARCH`）

来源：<https://www.whistlerblackcomb.com/plan-your-trip/lift-access/tickets.aspx>（搜索摘要）、<https://www.whistlerblackcomb.com/the-mountain/mountain-conditions/terrain-and-lift-status.aspx>（搜索摘要）、<https://www.whistler.com/skiing/lift-tickets/>（搜索摘要）。

- **品牌定位句**：标题为 “North America's Largest Ski Resort | Whistler Blackcomb”，即把规模与地形数据当作第一层品牌信息。
- **首页模块**：App 下载（`My Epic App`）、实时雪况/摄像头/缆车排队/交互地图/运营告警、冬季与夏季活动分区（“Winter Activities”“Summer Activities”）、餐厅（9 家山上餐厅 / 170+ 餐饮点）、FAQ。
- **季节切换**：同一站点按季节替换首页活动区（冬季滑雪 vs 夏季山地自行车/徒步），而不是另开站点。
- **票务页结构**：按**年龄分组**（Adult 19-64 / Child 7-12 / Senior 65+）与**天数**（1 天、多天、1-Day Pass）给出并列产品；价格标注 “Per Day”，并用**提前购买折扣**（“Buy online 7 days in advance and save up to 10%”、“Commit early, save up to 56% vs Peak Window Price”）做转化；退款政策写在票种卡片内（“Request a refund before 5 p.m. on the last day of your ticket”）。
- **运营状态区**：独立页面 “Lift and Terrain Status” 用表格列出每部缆车（Gondola / Express / Chair）的 Open/Closed 与营业时间。
- **打包销售**：Tourism Whistler 明确说明缆车票在其站点上**只能与住宿打包**购买，且需提前 7 天。

### 2.3 值得借鉴

1. **季节不是全局开关，而是首页与导航的分区**：与本项目 `FR-B`“系统不进行全站季节切换”一致——我们把“冬/夏”做成**内容与筛选入口**，而不是切换整站数据。
2. **年龄/人群 × 天数 的并列价目表**：适合滑雪票产品列表的表达，用户一屏比较。
3. **在票种卡片内直接说明取消费与核销规则**：与核销码业务贴合，可把“有效期=D-018 场次窗口”写进卡片。
4. **独立运营状态页**：对应本项目“剩余容量快照”的表达位置。
5. **首页用真实数据（雪深、缆车开放数）当卖点**，而不是空泛口号。

### 2.4 不适合本项目

- 多年龄组（成人/儿童/长者）定价：数据库 `sku`/`ski_product` 层面**没有年龄维度**，做出来就是伪造业务。仅记录为后续可能的契约扩展建议（见 §5 问题登记），本阶段不实现。
- 提前购买折扣、Epic 通票、多度假区组合票：本项目无相应价格规则与契约，`PRICE_RULE_TYPE` 只有 `WEEKEND/SEASON/HOLIDAY/SPECIAL_DATE/MANUAL_OVERRIDE`，**不能凭空造“提前购”规则**。
- App 下载、摄像头、实时雪况、警报推送：需要外部数据源，`P2 本次不做`。
- “与住宿绑定才能买票”的强制打包：与本项目“统一订单可自由混合各类项目”冲突，不采用。

## 3. R2 Verbier（vervier.com）+ R2a Verbier 4Vallées

官方链接：<https://www.verbier.com/>、<https://www.verbier.com/ski-passes>、<https://verbier4vallees.ch/en/online-shop/tickets>、<https://verbier4vallees.ch/en/useful-information/faqs>

### 3.1 抓取实况（`A-FETCHED`）

`verbier.com` 首页与 `/ski-passes` 页均完整返回主导航：

```text
In resort      → Chalets / Hotels / Restaurants / Bars & Clubs / Bakeries / Wine & Cheese Shops /
                 Transport / Health and Emergencies / Spas & Wellness / Real Estate Agencies /
                 Childcare / Magazine
Ski & Snow     → Ski Hire / Ski Passes / Sport Shops / Ski Schools / Paragliding /
                 Winter Activities / Lift Status
```

页面同时具备：顶部**购物车计数**（`Cart 0`）、全站**搜索**入口、语言切换（EN/FR/DE）。

首页主视觉区只有一句主张与一个动作：

```text
everything in one place
Book your SKI Hire, Lift PASS, BIKE Hire, LESSONS & MORE
Get everything you need for your perfect ski trip sorted in one easy booking
[Book ski hire]
```

`/ski-passes` 页顶部是**页内锚点目录**：

```text
・ Day & Multi-Day Passes
・ Deals and Discounts & Ski for Free
・ 4Vallées Pass & Prices
・ Verbier Pass & Prices
・ Annual, Mont4Card & Pedestrian Passes
・ Paragliding Passes
・ The 4 Vallées Club Card
・ How do the Ski Passes work? / How to buy your Pass? / Receiving your Pass /
  Ski Season Dates / Ski Pass Offices / Ski Lift Opening Times / Special Rates for Locals /
  Ambassador Offer / Ski Insurance
```

主视觉文案为三个动词循环：`Discover | Prices | Book`。

`verbier4vallees.ch` 商店导航：左侧为**天气温度**（`-1°`）、**运营信息**（`4/68`）、Webcams、交互地图；右侧为 Tickets/Login/Basket。票务页按**类别 + 区域 + 单/多日**分组：

```text
Category 1 & Multiday-passes / Annual pass / Season passes
Sectors: 4 Vallées | Verbier Beginners' sector | Verbier | Le Châble - Verbier
价格示例："CHF 16.00", "CHF 6.40"
```

官方 FAQ 明确：**线上价与柜台价可不同**、多日票连续使用、票价按区域划分（Bruson / La Tzoumaz-Savoleyres / Verbier / 4 Vallées）。

### 3.2 值得借鉴

1. **两段式导航（场景 × 服务）**：`In resort`（住/吃/交通）与 `Ski & Snow`（装备/雪票/学校/缆车状态）把“度假区生活”与“滑雪业务”分开。这直接对应本项目 C 端的 `夏季住宿` 与 `冬季滑雪` 两个业务入口——**用导航分区而非季节开关**。
2. **页内锚点目录**：长页面（票价页）用锚点目录代替多级菜单，降低导航层级。本项目“滑雪票页 + 票价说明”可直接复用。
3. **“一个订单搞定全部”的价值主张**：`Get everything you need ... in one easy booking` 与本项目**统一订单混合购物车**的业务设计高度一致，且是其真实能力，本项目可以真实实现。
4. **常驻购物车计数**：与统一订单入口天然匹配。
5. **价格计算器**：4Vallées 的 “Preisrechner” 让用户先选条件再看价，再到商店购买。这提示我们把“报价解释”作为独立步骤，而不是把价格埋在列表里。
6. **线上/柜台价差异公示**：价格透明。本项目可借鉴为“基础价 + 规则解释”的展示方式——`dailyPrices[]` 已经提供了逐日解释数据，可以直接做成“价格是怎么来的”展开面板。

### 3.2a 住宿与装备入口的实际形态（`A-FETCHED`）

`/chalets`（<https://www.verbier.com/chalets>）返回的列表结构是**极简的“图片 + 名称 + View ›”卡片**：

```text
每一个条目：
  [封面图]
  运营方名称（如 Chatea Swiss SA / The Lodge Verbier）
  [View ›]  → /chalets/chateau-swiss-sa
```

要点：

- 列表页**不在卡片上放价格和库存**，只承担“筛选 + 导流到供应商详情”的职责；价格与日期在供应商详情/外链预订完成。
- 这是“门户 + 供应商导流”模式的必然结果：`verbier.com` 自己不持有库存。**本项目持有全部库存与订单**，因此列表卡片必须直接给出起价与可用性——借鉴其信息层级（大图在前、信息在后），**不借鉴**其“不显示价格”。

`/ski-hire`（<https://www.verbier.com/ski-hire>）返回 **404**，页面提示 `We couldn't find the page you were looking for`。主导航中的 “Ski Hire” 指向 `https://verbier.com#rental`（首页锚点），实际预订跳转到外部站点 `skiservice.com`。

要点：

- 装备租赁在 verbier.com 上只是**外链导流**，没有本地装备型号/库存/押金/取还的概念。
- 本项目的装备租赁是**真实的一等业务**（V10 七张表 + 取还维修闭环），页面设计深度必须**超过**参考站点，不能照搬“一个外链按钮”。

### 3.3 不适合本项目

- 多区域（4 Vallées / Bruson / Printze）票价体系：本项目 `PROJECT_SCOPE` 明确为**单营地**，`lift`/`ski_product` 也按单营地建模。
- 会员卡、季卡、2 日以上连续多日票的年化定价：需要新的价格维度，契约不支持。
- 多语言切换（EN/FR/DE）：课程项目单语言中文即可；引入 i18n 会成倍放大文案与测试成本。
- 天气/运营信息条：依赖外部数据源，`P2 不做`。

## 4. R3 / R4 / R5 Campspot

官方链接：<https://www.campspot.com/>、<https://www.campspot.com/search?campsiteCategory=Lodging>、<https://www.campspot.com/park/whispering-hills-rv-park>、<https://www.campspot.com/whispering-hills-rv-park/site/3176>

### 4.1 首页（`A-FETCHED`）

```text
Header: Rent an RV | List your property | Sign In | My Account | 🛒(购物车)
H1:     Find your Campspot.
Sub:    Discover and book the best campgrounds, RV parks, cabins, glamping, and more.

搜索框（一行三控件）：
  Where  → Search destinations
  When   → Check-in / Check-out  (Add dates)
  Who    → Adults / Children / Pets（每组 − / 数字 / +）
  [Search]
```

首屏之下依次为：三条信任点（`Camping, your way` 3200+ 营地即时预订 / `Serious savings` 免费无会员 / 天气保障）、`Top Campgrounds Near You`、`Featured Parks Near You`、`Ways to Stay`（三张分类卡：Cabins & Lodging / RV Sites / Tent Sites，各自指向 `?campsiteCategory=` 带参搜索）、长住专区、内容博客、App、邮件订阅、按州/省索引的 SEO 链接。

### 4.2 搜索结果页（`A-FETCHED`）

搜索栏固定在列表页顶部，右侧为 `Filter` 抽屉：

```text
Filter by
  Site Types            All Sites / Lodging / RV Sites / Tent Sites
  Starting Nightly Price <$25 / $25-$50 / $50-$75 / >$75 / Custom range(Min-Max)
  Verified Reviews      ★ 及以上（分级）
  Park Features         40+ 项多选（Arcade … Zip Line，Show more 折叠）
  Distance              within 50/100/150 miles
  Site Amenities        30+ 项多选（20-Amp … Wi-Fi，Show more 折叠）
  [Show Results]
排序：Sorted by: Distance / Price(low-high) / Price(high-low) / Rating
```

### 4.3 营地详情页 + 站内可用性搜索（`A-FETCHED`）

```text
面包屑：Campspot / Kentucky / Georgetown / Whispering Hills RV Park
标题区：营地名 + 地址 + "Fantastic! 339 verified ratings" + 奖项徽章 + Save
图集：主图 + 缩略图网格 + "Show all 21 photos"
What to expect（设施图标行）：Fishing / Pool / Basketball / Playground / Pavilion / Showers / Bathrooms / Laundry / Internet Access
About（长描述，Show more 展开）
—— 关键模块 ——
Check Availability
  Dates: Check-in / Check-out
  Guests: Adults / Children / Pets
  [Search Available Sites]   [Filter]   [View Park Map]
Filter by（页内第二套筛选，带数量）：
  Site Types   Cabin & Lodging 0 / RV Sites 128 / Tent Sites 0
  Max Price
  Hook-ups     20-Amp 32 / 30-Amp 127 / 50-Amp 127 / Sewer 127 / Water 127
  Amenities    Back-In 80 / Concrete Pad 4 / Fire Pit 1 / Pet-Friendly 32 / Wi-Fi 128 …
Site Availability   7 Available Sites   排序：Recommended / Price(high-low) / Price(low-high)
  RV Sites
   ├ Back-in       "Starting at $45.00 night"  "61 Available Locations"  [Choose this site type]
   └ Pull Through  "Starting at $55.00 night"  "34 Available Locations"  [Choose this site type]
```

### 4.4 选具体营位的二级页（`A-FETCHED`）

```text
面包屑：logo / Whispering Hills RV Park
[Add to Cart]
Available Sites
  "Select your site location from the interactive map or table below."
  表格：Site Number | Site Amenities |（选择）
  "Load more available sites..."
右侧步骤条：
  1. Trip Details   → Dates(Check In / Check Out), Guests(Add Guests)
  2. Choose your site → Site Location（地图或表格）
```

这是最关键的一条证据：**“按类型汇总 → 选类型 → 再选具体营位”的两级选择**。它把“同一类型的多个可售单位”与“具体编号的具体资源”分开表达。

### 4.5 R3a Campspot 管理软件（`A-FETCHED` 导航 / `B-SEARCH` 细节）

<https://software.campspot.com/> 主导航的 Platform 分组：

```text
Growth and Revenue / Management and Operations / Marketing /
Guest Experience / Integrations / Data and Reporting
```

另有 `The Data Dig`（月度匿名化营地数据洞察）、`Revenue Calculator`、`Revenue Management Hub`、认证培训等资源区。

### 4.6 值得借鉴

1. **搜索栏作为全局组件**：`Where / When / Who + Search` 四段式，在首页与列表页**保持同一结构**，用户在两个页面看到同一套控件。本项目 C 端应把 `BookingSearch` 做成同样的常驻组件，首页与 `/stay` 共用。
2. **人数按角色分组（Adults/Children/Pets）+ 步进器**：本项目 `guestCount` 只有一个总数（契约 `ResourceAvailabilityQuery.guestCount:int`），因此**只做单一“入住人数”步进器**，不伪造成人与儿童。这是对“借鉴交互但服从契约”的典型取舍。
3. **两级选择：类型 → 具体营位**。本项目 `resource_units`（具体资源，有 `code/name/capacity`）正好对应第二级；`resourceTypes` 对应第一级。因此 C 端营地页提供“按类型浏览”（汇总卡片）与“具体单元列表”两种视图，**在同一页用 Tab 切换**，避免多一层页面。
4. **筛选分组 + 每项数量**：`Site Types Cabin 0 / RV Sites 128` 的数量徽标让用户知道筛完还有多少。本项目可在筛选组显示“类型计数”。
5. **抽屉式筛选 + “Show Results”确认**：移动端体验好，避免每次勾选都请求。本项目采用“先改筛选条件 → 点应用 → 再请求”，减少无效请求。
6. **`Starting at $X night`**：用“起价”而不是单一价，符合 `basePrice` + 价格规则的现实。本项目显示“起价 ¥X / 晚”并提示“实际价格按日期规则计算”。
7. **步骤条（Trip Details → Choose your site）**：本项目可映射为“选日期人数 → 选资源 → 选票/装备 → 确认订单”。

### 4.7 不适合本项目

- 多营地市场（3200+ 营地、按州索引、距离筛选、地图、评分与奖项、优惠券、天气保障、App）：本项目单营地、无地图、无评价体系、无第三方支付，全部超范围。
- Pets/Children 分人数：契约只有一个 `guestCount`。
- “Add to Cart”式的平台购物车与 OTA 结算：本项目虽然也有购物车，但落点是**统一订单 + 模拟支付**，不接真实支付。
- Campspot 的 AI 与 P1 付费功能：`P2 不做`。

## 5. 从参考站提炼的取舍清单

| 借鉴点 | 来源 | 本项目如何处理 | 依据 |
|---|---|---|---|
| 搜索栏常驻、结构一致 | R3 | `BookingSearch` 组件在首页与列表页复用 | 组件规划 §C-03 |
| 日期 + 人数一起提交 | R3/R4 | `DateRangePicker` + `InputNumber`，提交到 `/availability/resources` | `ResourceAvailabilityQuery` |
| 人数按角色拆分 | R3 | **不采用**，只做总人数 | `guestCount:int` |
| 类型 → 具体资源两级选择 | R4/R5 | Tab：按类型汇总 / 具体单元 | `resource_type` / `resource_unit` |
| 筛选抽屉 + 计数 | R4 | `ResourceFilter` 抽屉，分组带计数 | 页面 §C-04 |
| 起价展示 | R3/R4 | `PriceDisplay` “起价 + 规则提示” | `basePrice` + `price_rule` |
| 逐日价格解释 | R2a | “价格明细”折叠面板 | `QuoteItemResponse.dailyPrices` |
| 导航分区而非季节开关 | R1/R2 | 顶部导航分区 + `SeasonSwitcher` 仅切换内容与筛选 | `FR-B` |
| 统一预订入口 | R2 | 统一订单 + 购物车抽屉 | `POST /orders` |
| 票种卡片写核销与取消规则 | R1 | `AvailabilityIndicator` + 规则提示文案 | D-016~D-019 |
| 年龄/会员/多日票定价 | R1/R2 | **不采用** | 契约无对应维度 |
| 地图 / 评分 / 天气 / 多语言 | R3/R1/R2 | **不采用** | `P2 本次不做` |

## 6. 未取得或未验证的内容（如实登记）

1. Whistler Blackcomb 全部网页正文：抓取得到站点错误页，仅 `B-SEARCH`。
2. 三个站点的**截图**：本阶段没有浏览器渲染能力，未截图。方案中不以图片作为设计依据。
3. 三站点的**设计令牌**（色值、字体、间距、阴影、圆角）：未测量，也未提取。本项目视觉规范为本项目原创定义，见 [VISUAL_SPEC](./VISUAL_SPEC.md)，不宣称与参考站点一致。
4. Verbier 与 4Vallées 的功能细节（预订流程页面、支付方式页）：正文截断，仅确认入口与部分文案。
5. Campspot 管理端的产品页面：未登录，仅取得营销站的信息架构。
