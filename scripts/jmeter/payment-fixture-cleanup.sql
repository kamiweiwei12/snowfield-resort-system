\set ON_ERROR_STOP on

DO $$
BEGIN
    IF current_database() <> 'snowfield_test' THEN
        RAISE EXCEPTION 'payment-fixture-cleanup.sql may only run against snowfield_test';
    END IF;
END
$$;

BEGIN;

DELETE FROM customer_order WHERE order_no = 'PERF-HTTP-PAY-ORDER';
DELETE FROM resource_unit WHERE code = 'PERF_HTTP_PAY_UNIT';
DELETE FROM resource_type_stay_mode
WHERE resource_type_id IN (SELECT resource_type_id FROM resource_type WHERE code = 'PERF_HTTP_PAY_TYPE');
DELETE FROM resource_type WHERE code = 'PERF_HTTP_PAY_TYPE';
DELETE FROM campground WHERE code = 'PERF_HTTP_PAY_CAMP';
DELETE FROM app_user WHERE email = 'perf-http-payment@example.com';

COMMIT;

SELECT
    (SELECT count(*) FROM customer_order WHERE order_no = 'PERF-HTTP-PAY-ORDER') AS remaining_orders,
    (SELECT count(*) FROM app_user WHERE email = 'perf-http-payment@example.com') AS remaining_users,
    (SELECT count(*) FROM resource_unit WHERE code = 'PERF_HTTP_PAY_UNIT') AS remaining_units;
