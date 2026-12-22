\set ON_ERROR_STOP on
-- demo-seed.sql — 本地演示/截图用种子数据（非契约、非迁移）
--
-- 用途：为课程报告截图与主流程演示，在已完成 V1→V10 的干净库中写入
-- 一套最小但完整可成交的目录数据：营地、5 类住宿资源、价格规则、开放规则。
-- 不写入任何订单/支付数据：订单必须由真实 API 调用产生，以保持证据真实。
--
-- 安全边界：
--   1) 仅允许在演示库中执行（防止误写 snowfield_test / snowfield）。
--   2) 幂等：按 code/email 先删后插，可重复执行。
--   3) 不含真实密码；演示账号密码由 API 注册流程产生。
--
-- 用法：
--   docker exec -i -e PGPASSWORD=<pwd> snowfield-db psql -U snowfield -d snowfield_clean_v1v10 < scripts/demo/demo-seed.sql

DO $$
BEGIN
    IF current_database() NOT IN ('snowfield_clean_v1v10', 'snowfield_demo') THEN
        RAISE EXCEPTION 'demo-seed.sql refused: current_database()=% is not a demo database', current_database();
    END IF;
    IF NOT EXISTS (SELECT 1 FROM flyway_schema_history WHERE version = '10' AND success) THEN
        RAISE EXCEPTION 'demo-seed.sql refused: schema is not at V10';
    END IF;
END
$$;

BEGIN;

-- 幂等清理（只清本脚本拥有的 code 空间）
-- 注意：住宿占用表外键 RESTRICT，若演示营地下已有订单占用，必须先清理占用/订单，
-- 否则 DELETE 会被 fk_lodging_reservation_unit 拒绝（这是数据库完整性保护正确生效）。
DELETE FROM lodging_reservation
 WHERE resource_unit_id IN (
    SELECT ru.resource_unit_id FROM resource_unit ru
    JOIN resource_type rt ON rt.resource_type_id = ru.resource_type_id
    JOIN campground c ON c.campground_id = rt.campground_id
    WHERE c.code = 'SNOWFIELD');
DELETE FROM customer_order
 WHERE user_id IN (SELECT user_id FROM app_user WHERE email LIKE 'demo-%@example.com' OR email LIKE 'shot-%@example.com');
DELETE FROM customer_order
 WHERE order_id NOT IN (SELECT order_id FROM order_item);
DELETE FROM price_rule WHERE campground_id IN (SELECT campground_id FROM campground WHERE code = 'SNOWFIELD');
DELETE FROM resource_open_rule
 WHERE resource_unit_id IN (
    SELECT ru.resource_unit_id FROM resource_unit ru
    JOIN resource_type rt ON rt.resource_type_id = ru.resource_type_id
    JOIN campground c ON c.campground_id = rt.campground_id
    WHERE c.code = 'SNOWFIELD');
DELETE FROM resource_unit
 WHERE resource_type_id IN (
    SELECT rt.resource_type_id FROM resource_type rt
    JOIN campground c ON c.campground_id = rt.campground_id
    WHERE c.code = 'SNOWFIELD');
DELETE FROM resource_type_stay_mode
 WHERE resource_type_id IN (
    SELECT rt.resource_type_id FROM resource_type rt
    JOIN campground c ON c.campground_id = rt.campground_id
    WHERE c.code = 'SNOWFIELD');
DELETE FROM resource_type
 WHERE campground_id IN (SELECT campground_id FROM campground WHERE code = 'SNOWFIELD');
DELETE FROM season
 WHERE campground_id IN (SELECT campground_id FROM campground WHERE code = 'SNOWFIELD');
DELETE FROM campground WHERE code = 'SNOWFIELD';

-- 1) 营地
INSERT INTO campground (code, name, timezone, currency, status)
VALUES ('SNOWFIELD', '雪野营地四季度假区', 'Asia/Shanghai', 'CNY', 'ACTIVE');

-- 2) 季节（用于 SEASON 价格规则的可解释性展示）
INSERT INTO season (campground_id, code, name, start_date, end_date)
SELECT campground_id, 'WINTER_2027', '冬季雪季', CURRENT_DATE - 30, CURRENT_DATE + 90
FROM campground WHERE code = 'SNOWFIELD';
INSERT INTO season (campground_id, code, name, start_date, end_date)
SELECT campground_id, 'SUMMER_2027', '夏季营地季', CURRENT_DATE + 91, CURRENT_DATE + 210
FROM campground WHERE code = 'SNOWFIELD';

-- 3) 资源类型：5 类住宿（与前端 resourceKinds 一致）
INSERT INTO resource_type (campground_id, code, name, kind, base_capacity, base_price)
SELECT campground_id, v.code, v.name, v.kind, v.cap, v.price
FROM campground, (VALUES
    ('GRASS_CAMP',    '松林草地营位', 'GRASS_SITE',    4,  280.00),
    ('PLATFORM_CAMP', '观星平台营位', 'PLATFORM_SITE', 4,  420.00),
    ('RV_PARK',       '房车营位',     'RV_SITE',       6,  560.00),
    ('HOMESTAY',      '山居民宿房间', 'HOMESTAY_ROOM', 2,  780.00),
    ('CABIN',         '山地木屋',     'CABIN',         6, 1280.00)
) AS v(code, name, kind, cap, price)
WHERE campground.code = 'SNOWFIELD';

-- 4) 每类资源支持过夜与日间两种模式
INSERT INTO resource_type_stay_mode (resource_type_id, stay_mode)
SELECT resource_type_id, mode
FROM resource_type
CROSS JOIN (VALUES ('OVERNIGHT'), ('DAY_PASS')) AS m(mode)
WHERE campground_id = (SELECT campground_id FROM campground WHERE code = 'SNOWFIELD');

-- 5) 具体资源单元（每类 3 间/间位）
INSERT INTO resource_unit (resource_type_id, code, name, capacity, status)
SELECT rt.resource_type_id, rt.code || '_' || n, rt.name || ' ' || n || ' 号', rt.base_capacity, 'ACTIVE'
FROM resource_type rt
CROSS JOIN generate_series(1, 3) AS n
WHERE rt.campground_id = (SELECT campground_id FROM campground WHERE code = 'SNOWFIELD');

-- 6) 开放规则：2027-01-01 至 2028-12-31 每天 00:00–23:59
INSERT INTO resource_open_rule (resource_unit_id, valid_from, valid_to, weekday, open_time, close_time, is_open, priority)
SELECT ru.resource_unit_id, CURRENT_DATE - 30, CURRENT_DATE + 730, w, TIME '00:00', TIME '23:59', true, 0
FROM resource_unit ru
JOIN resource_type rt ON rt.resource_type_id = ru.resource_type_id
CROSS JOIN generate_series(1, 7) AS w
WHERE rt.campground_id = (SELECT campground_id FROM campground WHERE code = 'SNOWFIELD');

-- 7) 价格规则：周末加价 20%（可解释报价的必要条件）
INSERT INTO price_rule (campground_id, resource_type_id, stay_mode, rule_type, operation, value, priority,
                        valid_from, valid_to, enabled, description)
SELECT c.campground_id, NULL, NULL, 'WEEKEND', 'MULTIPLIER', 1.20, 10,
       CURRENT_DATE - 30, CURRENT_DATE + 730, true, '周末加价 20%'
FROM campground c WHERE c.code = 'SNOWFIELD';

INSERT INTO price_rule_weekday (price_rule_id, weekday)
SELECT price_rule_id, w
FROM price_rule
CROSS JOIN (VALUES (6), (7)) AS d(w)
WHERE campground_id = (SELECT campground_id FROM campground WHERE code = 'SNOWFIELD')
  AND rule_type = 'WEEKEND';

COMMIT;

-- 结果核对
SELECT 'campground' AS entity, count(*) FROM campground
UNION ALL SELECT 'resource_type', count(*) FROM resource_type
UNION ALL SELECT 'resource_unit', count(*) FROM resource_unit
UNION ALL SELECT 'resource_open_rule', count(*) FROM resource_open_rule
UNION ALL SELECT 'price_rule', count(*) FROM price_rule
UNION ALL SELECT 'price_rule_weekday', count(*) FROM price_rule_weekday
UNION ALL SELECT 'season', count(*) FROM season;
