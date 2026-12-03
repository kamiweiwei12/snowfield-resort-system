\set ON_ERROR_STOP on

DO $$
BEGIN
    IF current_database() <> 'snowfield_test' THEN
        RAISE EXCEPTION 'create-order-fixture-setup.sql may only run against snowfield_test';
    END IF;
END
$$;

BEGIN;

DELETE FROM customer_order
WHERE user_id = (SELECT user_id FROM app_user WHERE email = 'perf-http-create@example.com');
DELETE FROM resource_open_rule
WHERE resource_unit_id IN (SELECT resource_unit_id FROM resource_unit WHERE code = 'PERF_HTTP_CREATE_UNIT');
DELETE FROM resource_unit WHERE code = 'PERF_HTTP_CREATE_UNIT';
DELETE FROM resource_type_stay_mode
WHERE resource_type_id IN (SELECT resource_type_id FROM resource_type WHERE code = 'PERF_HTTP_CREATE_TYPE');
DELETE FROM resource_type WHERE code = 'PERF_HTTP_CREATE_TYPE';
DELETE FROM campground WHERE code = 'PERF_HTTP_CREATE_CAMP';
DELETE FROM user_role
WHERE user_id = (SELECT user_id FROM app_user WHERE email = 'perf-http-create@example.com');
DELETE FROM app_user WHERE email = 'perf-http-create@example.com';

INSERT INTO app_user (email, password_hash, display_name)
VALUES ('perf-http-create@example.com', 'not-a-real-password-hash', '创建订单压测用户');

INSERT INTO campground (code, name, timezone, currency)
VALUES ('PERF_HTTP_CREATE_CAMP', '创建订单压测营地', 'Asia/Shanghai', 'CNY');

INSERT INTO resource_type (campground_id, code, name, kind, base_capacity, base_price)
SELECT campground_id, 'PERF_HTTP_CREATE_TYPE', '创建订单压测木屋类型', 'CABIN', 4, 1280.00
FROM campground WHERE code = 'PERF_HTTP_CREATE_CAMP';

INSERT INTO resource_type_stay_mode (resource_type_id, stay_mode)
SELECT resource_type_id, 'OVERNIGHT'
FROM resource_type WHERE code = 'PERF_HTTP_CREATE_TYPE';

INSERT INTO resource_unit (resource_type_id, code, name, capacity)
SELECT resource_type_id, 'PERF_HTTP_CREATE_UNIT', '创建订单压测木屋', 4
FROM resource_type WHERE code = 'PERF_HTTP_CREATE_TYPE';

INSERT INTO resource_open_rule
    (resource_unit_id, valid_from, valid_to, weekday, open_time, close_time)
SELECT resource_unit_id, DATE '2027-01-01', DATE '2028-12-31', weekday, TIME '00:00', TIME '23:59'
FROM resource_unit
CROSS JOIN generate_series(1, 7) AS weekday
WHERE code = 'PERF_HTTP_CREATE_UNIT';

COMMIT;

SELECT user_id AS perf_user_id
FROM app_user WHERE email = 'perf-http-create@example.com';
SELECT resource_unit_id AS perf_resource_unit_id
FROM resource_unit WHERE code = 'PERF_HTTP_CREATE_UNIT';
