\set ON_ERROR_STOP on
-- Only for a migrated, isolated main-camp preview. Duplicate codes roll back the entire import.
BEGIN;
DO $$
DECLARE
    camp bigint;
    cabin bigint;
    ticket bigint;
    lesson bigint;
    gear bigint;
    offer bigint;
    item record;
BEGIN
    IF current_database() <> 'snowfield_test' OR current_setting('snowfield.preview', true) IS DISTINCT FROM 'on' THEN
        RAISE EXCEPTION 'Requires a snowfield_test preview with SET snowfield.preview = on';
    END IF;
    SELECT campground_id INTO STRICT camp FROM campground WHERE code='main';
    SELECT resource_type_id INTO STRICT cabin FROM resource_type WHERE campground_id=camp AND code='CABIN';
    SELECT ski_product_id INTO STRICT ticket FROM ski_product WHERE campground_id=camp AND code='TICKET';
    SELECT ski_product_id INTO STRICT lesson FROM ski_product WHERE campground_id=camp AND code='LESSON';
    SELECT model_id INTO STRICT gear FROM equipment_model WHERE campground_id=camp AND code='DEMO_ALPINE_SET';
    FOR item IN SELECT * FROM (VALUES
        ('DUO_SKI', '双人住滑', 1, 0.10, ticket, 'SKI_TICKET', false),
        ('DUO_ESCAPE', '双人两晚住滑', 2, 0.15, ticket, 'SKI_TICKET', true),
        ('DUO_LEARN', '双人入门课', 1, 0.12, lesson, 'SKI_LESSON', true)
    ) AS x(code,name,nights,rate,product,kind,equipment)
    LOOP
        INSERT INTO package_offer(campground_id,code,name,pricing_mode,pricing_value,valid_from,valid_to,stay_nights)
        VALUES(camp,item.code,item.name,'DISCOUNT_RATE',item.rate,'2026-12-26','2027-12-31',item.nights)
        RETURNING package_offer_id INTO offer;
        INSERT INTO package_component(package_offer_id,item_type,quantity,resource_type_id,ski_product_id)
        VALUES(offer,'LODGING',1,cabin,NULL),(offer,item.kind,2,NULL,item.product);
        IF item.equipment THEN
            INSERT INTO package_component(package_offer_id,item_type,quantity,equipment_model_id)
            VALUES(offer,'EQUIPMENT_RENTAL',2,gear);
        END IF;
    END LOOP;
END $$;
COMMIT;
