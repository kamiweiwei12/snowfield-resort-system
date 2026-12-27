# 雪野营地 · 运行与答辩

中山大学数据库系统原理课程设计　朱承威 24325352

## 启动

在 Windows 上准备 JDK 21、Node.js 24（含 npm）、PowerShell 7.2 或更新版本、已启动的 Docker Desktop（Linux 容器）。首次运行需联网下载 Maven、npm 依赖和 postgres:16-alpine。请提前试跑。使用新解压目录，确保 5188 和 8098 空闲，不要加载其他项目的 Spring 配置。

在解压目录中打开终端，与 backend、frontend 和 scripts 同级，执行

    pwsh -NoProfile -File ./scripts/demo/start-course.ps1

看到 Open 后访问 http://localhost:5188/ 。启动脚本会重新安装前端依赖、构建项目、创建独立的临时库 snowfield_course，由 Flyway 执行 V1 至 V12，再导入脚本旁的 course-demo.sql。建表文件位于 backend/src/main/resources/db/migration。无需导入旧库或准备固定密码。

演示结束在启动终端按 Ctrl+C。临时库及本次注册、订单会随容器停止而销毁。若启动失败，先查看终端和 backend/target/course.log。不要删除同名的未知容器。

## 三分钟演示

1. **前 40 秒**　在 /register 自行注册演示顾客。进入 /stay，选雪野营地、两人、山地木屋和一晚。对比普通工作日、周末和导入日期加七天的模拟节假日。后者优先级最高。进入 /packages 展示双人住滑和两晚优惠。冬季场次从导入次日起提供 60 天。
2. **接下来 60 秒**　任选一间可用木屋，记下编号和日期，填写虚构联系人，提交订单并选择模拟支付成功。在 /me/orders 打开详情，指出订单已付款而住宿仍待入住。
3. **接下来 50 秒**　说明一笔订单对应多条明细，住宿单元与时段由排斥约束保护。展示报告中的第二名顾客冲突反例。页面可能直接隐藏已订房间，409 来自直接提交相同单元和时段的接口实验。
4. **最后 30 秒**　在另一个终端运行下列只读查询。若从空库仅完成上述一笔单房订单和一次成功支付，三项计数均为 1。说明订单、占用、支付分别代表购买意向、资源锁定和交易结果。

    docker exec snowfield-course psql -U postgres -d snowfield_course -c "SELECT (SELECT count(*) FROM customer_order) AS orders, (SELECT count(*) FROM lodging_reservation) AS stays, (SELECT count(*) FROM payment) AS payments;"

## 可选管理端演示

仅在本次一次性容器内操作。先在 /register 另行注册 desk@example.com，退出后在另一终端为这个演示账号增加管理员角色。确认输出 INSERT 0 1 后从 /admin/login 重新登录，打开 /admin/orders。工作人员为顾客办理入住，未到允许时间时按钮禁用。

    docker exec snowfield-course psql -U postgres -d snowfield_course -c "INSERT INTO user_role(user_id,role_id) SELECT u.user_id,r.role_id FROM app_user u CROSS JOIN role r WHERE u.email='desk@example.com' AND r.code='ADMIN' ON CONFLICT DO NOTHING;"

## 答辩要点

- 为何用排斥约束？唯一键只能阻止完全相同的键值，无法表达开始和结束时间不同却重叠的预订。
- 价格为什么要快照？套餐和日期规则可能改变，已成交的账单仍需能逐项解释。
- 重复提交和重复占房有什么区别？同一请求重放依靠幂等处理，不同顾客预订同一时段依靠占用约束。
- 项目边界包括模拟支付、手工配置节假日和本机短时测试。未到店及过期权益未做自动结算。
