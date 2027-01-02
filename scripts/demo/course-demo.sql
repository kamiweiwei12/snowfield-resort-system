\set ON_ERROR_STOP on
BEGIN;
SET LOCAL TIME ZONE 'Asia/Shanghai';
DO $$
BEGIN
    IF current_database() <> 'snowfield_course'
       OR NOT EXISTS (SELECT FROM flyway_schema_history WHERE version='12' AND success)
       OR EXISTS (SELECT FROM campground) THEN
        RAISE EXCEPTION 'Requires an empty migrated snowfield_course database';
    END IF;
END $$;
INSERT INTO campground(code,name,timezone,currency) VALUES ('main','雪野营地','Asia/Shanghai','CNY');

INSERT INTO resource_type (campground_id, code, name, kind, base_capacity, base_price)
SELECT campground_id, v.code, v.name, v.kind, v.cap, v.price
FROM campground, (VALUES
    ('GRASS_CAMP',    '松林草地营位', 'GRASS_SITE',    4,  280.00),
    ('PLATFORM_CAMP', '观星平台营位', 'PLATFORM_SITE', 4,  420.00),
    ('RV_PARK',       '房车营位',     'RV_SITE',       6,  560.00),
    ('HOMESTAY',      '山居民宿房间', 'HOMESTAY_ROOM', 2,  780.00),
    ('CABIN',         '山地木屋',     'CABIN',         6, 1280.00)
) AS v(code, name, kind, cap, price)
WHERE campground.code = 'main';

-- 每类资源支持过夜与日间两种模式
INSERT INTO resource_type_stay_mode (resource_type_id, stay_mode)
SELECT resource_type_id, mode
FROM resource_type
CROSS JOIN (VALUES ('OVERNIGHT'), ('DAY_PASS')) AS m(mode)
WHERE campground_id = (SELECT campground_id FROM campground WHERE code = 'main');

-- 具体资源单元（每类 3 间/间位）
INSERT INTO resource_unit (resource_type_id, code, name, capacity, status)
SELECT rt.resource_type_id, rt.code || '_' || n, rt.name || ' ' || n || ' 号', rt.base_capacity, 'ACTIVE'
FROM resource_type rt
CROSS JOIN generate_series(1, 3) AS n
WHERE rt.campground_id = (SELECT campground_id FROM campground WHERE code = 'main');

-- 开放规则：每天 00:00–23:59
INSERT INTO resource_open_rule (resource_unit_id, valid_from, valid_to, weekday, open_time, close_time, is_open, priority)
SELECT ru.resource_unit_id, CURRENT_DATE - 30, CURRENT_DATE + 730, w, TIME '00:00', TIME '23:59', true, 0
FROM resource_unit ru
JOIN resource_type rt ON rt.resource_type_id = ru.resource_type_id
CROSS JOIN generate_series(1, 7) AS w
WHERE rt.campground_id = (SELECT campground_id FROM campground WHERE code = 'main');

-- 价格规则：周末加价 15%（可解释报价的必要条件）
INSERT INTO price_rule (campground_id, resource_type_id, stay_mode, rule_type, operation, value, priority,
                        valid_from, valid_to, enabled, description)
SELECT c.campground_id, NULL, NULL, 'WEEKEND', 'MULTIPLIER', 1.15, 10,
       CURRENT_DATE - 30, CURRENT_DATE + 730, true, '周末加价 15%'
FROM campground c WHERE c.code = 'main';

INSERT INTO price_rule_weekday (price_rule_id, weekday)
SELECT price_rule_id, w
FROM price_rule
CROSS JOIN (VALUES (6), (7)) AS d(w)
WHERE campground_id = (SELECT campground_id FROM campground WHERE code = 'main')
  AND rule_type = 'WEEKEND';

INSERT INTO price_rule(campground_id,rule_type,operation,value,priority,valid_from,valid_to,description)
SELECT campground_id,'HOLIDAY','MULTIPLIER',1.60,30,CURRENT_DATE+7,CURRENT_DATE+7,'模拟节假日'
FROM campground WHERE code='main';
INSERT INTO price_rule_date(price_rule_id,service_date)
SELECT price_rule_id,valid_from FROM price_rule WHERE rule_type='HOLIDAY';

-- 只有最高优先级规则生效，不叠加倍率。日营示例取同日过夜价的 60%。
INSERT INTO price_rule(campground_id,stay_mode,rule_type,operation,value,priority,valid_from,valid_to,description)
SELECT campground_id,'DAY_PASS','SEASON','MULTIPLIER',0.60,5,CURRENT_DATE-30,CURRENT_DATE+730,'日营基础价'
FROM campground WHERE code='main';

WITH weekend AS (
    INSERT INTO price_rule(campground_id,stay_mode,rule_type,operation,value,priority,valid_from,valid_to,description)
    SELECT campground_id,'DAY_PASS','WEEKEND','MULTIPLIER',0.69,11,CURRENT_DATE-30,CURRENT_DATE+730,'日营周末价'
    FROM campground WHERE code='main' RETURNING price_rule_id
)
INSERT INTO price_rule_weekday(price_rule_id,weekday)
SELECT price_rule_id,w FROM weekend CROSS JOIN (VALUES (6),(7)) AS days(w);

WITH holiday AS (
    INSERT INTO price_rule(campground_id,stay_mode,rule_type,operation,value,priority,valid_from,valid_to,description)
    SELECT campground_id,'DAY_PASS','HOLIDAY','MULTIPLIER',0.96,31,CURRENT_DATE+7,CURRENT_DATE+7,'日营模拟节假日价'
    FROM campground WHERE code='main' RETURNING price_rule_id,valid_from
)
INSERT INTO price_rule_date(price_rule_id,service_date)
SELECT price_rule_id,valid_from FROM holiday;

DO $$
DECLARE
    camp bigint;
    cabin bigint;
    ticket bigint;
    lesson bigint;
    gear bigint;
    offer bigint;
    item record;
    cable bigint;
BEGIN
    SELECT campground_id INTO STRICT camp FROM campground WHERE code='main';
    SELECT resource_type_id INTO STRICT cabin FROM resource_type WHERE campground_id=camp AND code='CABIN';
    INSERT INTO ski_product(campground_id,code,name,product_kind,base_price)
    VALUES (camp,'TICKET','全日雪票','SKI_TICKET',100) RETURNING ski_product_id INTO ticket;
    INSERT INTO ski_product(campground_id,code,name,product_kind,base_price)
    VALUES (camp,'LESSON','双板入门课','SKI_LESSON',200) RETURNING ski_product_id INTO lesson;
    INSERT INTO ski_session(ski_product_id,start_at,end_at,capacity)
    SELECT ticket,CURRENT_DATE+n+time '09:00',CURRENT_DATE+n+time '17:00',20 FROM generate_series(1,60) n
    UNION ALL
    SELECT lesson,CURRENT_DATE+n+time '10:00',CURRENT_DATE+n+time '11:30',6 FROM generate_series(1,60) n;
    INSERT INTO lift(campground_id,code,name)
    VALUES (camp,'LIFT','北坡缆车') RETURNING lift_id INTO cable;
    INSERT INTO lift_slot(lift_id,start_at,end_at,capacity,base_price)
    SELECT cable,CURRENT_DATE+n+time '13:00',CURRENT_DATE+n+time '13:30',10,90 FROM generate_series(1,60) n;
    INSERT INTO equipment_model(campground_id,code,name,tracking_mode,rental_price,deposit_amount)
    VALUES (camp,'BOARD','双板套装','BULK',100,50) RETURNING model_id INTO gear;
    INSERT INTO equipment_stock(model_id,total_quantity,maintenance_quantity) VALUES (gear,8,0);
    FOR item IN SELECT * FROM (VALUES
        ('DUO_SKI', '双人住滑', 1, 0.10, ticket, 'SKI_TICKET', false),
        ('DUO_ESCAPE', '双人两晚住滑', 2, 0.15, ticket, 'SKI_TICKET', true),
        ('DUO_LEARN', '双人入门课', 1, 0.12, lesson, 'SKI_LESSON', true)
    ) AS x(code,name,nights,rate,product,kind,equipment)
    LOOP
        INSERT INTO package_offer(campground_id,code,name,pricing_mode,pricing_value,valid_from,valid_to,stay_nights)
        VALUES(camp,item.code,item.name,'DISCOUNT_RATE',item.rate,CURRENT_DATE+1,CURRENT_DATE+60,item.nights)
        RETURNING package_offer_id INTO offer;
        INSERT INTO package_component(package_offer_id,item_type,quantity,resource_type_id,ski_product_id)
        VALUES(offer,'LODGING',1,cabin,NULL),(offer,item.kind,2,NULL,item.product);
        IF item.equipment THEN
            INSERT INTO package_component(package_offer_id,item_type,quantity,equipment_model_id)
            VALUES(offer,'EQUIPMENT_RENTAL',2,gear);
        END IF;
    END LOOP;
END $$;
-- 夏季露营装备及初始库存
WITH summer_equipment(code, name, price, deposit, quantity) AS (
    VALUES
        ('TENT_DOUBLE', '双人露营帐篷', 80.00, 200.00, 15),
        ('TENT_FAMILY', '四人家庭帐篷', 150.00, 300.00, 10),
        ('BBQ_GRILL', '户外烧烤架', 60.00, 100.00, 12),
        ('CAMP_TABLE', '露营桌椅套装', 40.00, 100.00, 20),
        ('SLEEPING_BAG', '户外睡袋', 30.00, 50.00, 30),
        ('CAMP_CANOPY', '户外遮阳天幕', 50.00, 100.00, 10)
),
inserted_models AS (
    INSERT INTO equipment_model (
        campground_id, code, name, tracking_mode,
        rental_price, deposit_amount
    )
    SELECT c.campground_id, s.code, s.name,
           'BULK', s.price, s.deposit
    FROM campground c
    CROSS JOIN summer_equipment s
    WHERE c.code = 'main'
    RETURNING model_id, code
)
INSERT INTO equipment_stock (
    model_id, total_quantity, maintenance_quantity
)
SELECT m.model_id, s.quantity, 0
FROM inserted_models m
JOIN summer_equipment s ON m.code = s.code;
COMMIT;
