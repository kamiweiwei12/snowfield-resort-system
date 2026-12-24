\set ON_ERROR_STOP on
-- Isolated test-only inserts. Re-import fails on unique keys without touching existing data.
BEGIN;
DO $$
DECLARE
    camp bigint;
    model bigint;
    product bigint;
    cable bigint;
    begins timestamptz := date_trunc('minute', now()) + interval '10 minutes';
BEGIN
    IF current_database() <> 'snowfield_test' THEN
        RAISE EXCEPTION 'admin fixture requires snowfield_test';
    END IF;
    INSERT INTO campground(code,name,timezone,currency)
    VALUES ('D033_CAMP','白桦履约测试营地','Asia/Shanghai','CNY') RETURNING campground_id INTO camp;
    INSERT INTO equipment_model(campground_id,code,name,tracking_mode,rental_price,deposit_amount)
    VALUES (camp,'D033_BOARD','练习板','ASSET',100,50) RETURNING model_id INTO model;
    INSERT INTO equipment_asset(model_id,asset_code) VALUES(model,'D033-A'),(model,'D033-B');
    INSERT INTO ski_product(campground_id,code,name,product_kind,base_price)
    VALUES (camp,'D033_SKI','入场票','SKI_TICKET',100) RETURNING ski_product_id INTO product;
    INSERT INTO lift(campground_id,code,name) VALUES(camp,'D033_LIFT','练习坡') RETURNING lift_id INTO cable;
    INSERT INTO ski_session(ski_product_id,start_at,end_at,capacity)
    VALUES(product,begins,begins + interval '2 hours',10);
    INSERT INTO lift_slot(lift_id,start_at,end_at,capacity,base_price)
    VALUES(cable,begins,begins + interval '2 hours',10,50);
END
$$;
SELECT slot.lift_slot_id, slot.start_at AT TIME ZONE 'Asia/Shanghai' AS starts_beijing
FROM lift_slot slot JOIN lift USING(lift_id) WHERE code='D033_LIFT';
COMMIT;
