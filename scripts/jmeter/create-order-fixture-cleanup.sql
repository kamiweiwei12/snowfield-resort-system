\set ON_ERROR_STOP on

DO $$
BEGIN
    IF current_database() <> 'snowfield_test' THEN
        RAISE EXCEPTION 'create-order-fixture-cleanup.sql may only run against snowfield_test';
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

COMMIT;

SELECT
    (SELECT count(*) FROM app_user WHERE email = 'perf-http-create@example.com') AS remaining_users,
    (SELECT count(*) FROM resource_unit WHERE code = 'PERF_HTTP_CREATE_UNIT') AS remaining_units,
    (SELECT count(*) FROM campground WHERE code = 'PERF_HTTP_CREATE_CAMP') AS remaining_campgrounds;
