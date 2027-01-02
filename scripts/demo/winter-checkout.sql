\set ON_ERROR_STOP on
-- A separate, insert-only campsite. A repeated import fails atomically on its unique code.
BEGIN;
DO $$
DECLARE
    camp bigint;
    cabin bigint;
    unit bigint;
    ticket bigint;
    lesson bigint;
    cable bigint;
    board bigint;
BEGIN
    IF current_database() <> 'snowfield_test' THEN
        RAISE EXCEPTION 'winter fixture requires snowfield_test';
    END IF;
    INSERT INTO campground(code,name,timezone,currency)
    VALUES ('WINTER_D032','雪松谷冬季营地','Asia/Shanghai','CNY') RETURNING campground_id INTO camp;
    INSERT INTO resource_type(campground_id,code,name,kind,base_capacity,base_price)
    VALUES (camp,'D032_CABIN','雪松木屋','CABIN',4,1280) RETURNING resource_type_id INTO cabin;
    INSERT INTO resource_type_stay_mode VALUES (cabin,'OVERNIGHT');
    INSERT INTO resource_unit(resource_type_id,code,name,capacity)
    VALUES (cabin,'D032_ROOM','林间一号',4) RETURNING resource_unit_id INTO unit;
    INSERT INTO resource_open_rule(resource_unit_id,valid_from,valid_to,weekday,open_time,close_time)
    SELECT unit, DATE '2027-12-01', DATE '2027-12-31', n, '00:00', '23:59' FROM generate_series(1,7) n;
    INSERT INTO ski_product(campground_id,code,name,product_kind,base_price)
    VALUES (camp,'D032_TICKET','全日雪票','SKI_TICKET',100) RETURNING ski_product_id INTO ticket;
    INSERT INTO ski_product(campground_id,code,name,product_kind,base_price)
    VALUES (camp,'D032_LESSON','双板入门课','SKI_LESSON',200) RETURNING ski_product_id INTO lesson;
    INSERT INTO ski_session(ski_product_id,start_at,end_at,capacity) VALUES
        (ticket,'2027-12-20 09:00+08','2027-12-20 17:00+08',20),
        (lesson,'2027-12-20 10:00+08','2027-12-20 11:30+08',6);
    INSERT INTO lift(campground_id,code,name)
    VALUES (camp,'D032_LIFT','北坡缆车') RETURNING lift_id INTO cable;
    INSERT INTO lift_slot(lift_id,start_at,end_at,capacity,base_price)
    VALUES (cable,'2027-12-20 13:00+08','2027-12-20 13:30+08',10,90);
    INSERT INTO equipment_model(campground_id,code,name,tracking_mode,rental_price,deposit_amount)
    VALUES (camp,'D032_BOARD','双板套装','BULK',100,50) RETURNING model_id INTO board;
    INSERT INTO equipment_stock(model_id,total_quantity,maintenance_quantity) VALUES (board,8,0);
END
$$;
COMMIT;
