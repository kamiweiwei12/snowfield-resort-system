\set ON_ERROR_STOP on

DO $$
BEGIN
    IF current_database() <> 'snowfield_test' THEN
        RAISE EXCEPTION 'payment-fixture-setup.sql may only run against snowfield_test';
    END IF;
END
$$;

BEGIN;

-- 只清理由本fixture拥有的稳定业务键；订单级联清理支付、历史、明细和住宿占用。
DELETE FROM customer_order WHERE order_no = 'PERF-HTTP-PAY-ORDER';
DELETE FROM resource_unit WHERE code = 'PERF_HTTP_PAY_UNIT';
DELETE FROM resource_type_stay_mode
WHERE resource_type_id IN (SELECT resource_type_id FROM resource_type WHERE code = 'PERF_HTTP_PAY_TYPE');
DELETE FROM resource_type WHERE code = 'PERF_HTTP_PAY_TYPE';
DELETE FROM campground WHERE code = 'PERF_HTTP_PAY_CAMP';
DELETE FROM app_user WHERE email = 'perf-http-payment@example.com';

INSERT INTO app_user (email, password_hash, display_name)
VALUES ('perf-http-payment@example.com', 'not-a-real-password-hash', '支付压测用户');

INSERT INTO campground (code, name, timezone, currency)
VALUES ('PERF_HTTP_PAY_CAMP', '支付压测营地', 'Asia/Shanghai', 'CNY');

INSERT INTO resource_type (campground_id, code, name, kind, base_capacity, base_price)
SELECT campground_id, 'PERF_HTTP_PAY_TYPE', '支付压测木屋类型', 'CABIN', 4, 1280.00
FROM campground WHERE code = 'PERF_HTTP_PAY_CAMP';

INSERT INTO resource_type_stay_mode (resource_type_id, stay_mode)
SELECT resource_type_id, 'OVERNIGHT'
FROM resource_type WHERE code = 'PERF_HTTP_PAY_TYPE';

INSERT INTO resource_unit (resource_type_id, code, name, capacity)
SELECT resource_type_id, 'PERF_HTTP_PAY_UNIT', '支付压测木屋', 4
FROM resource_type WHERE code = 'PERF_HTTP_PAY_TYPE';

INSERT INTO customer_order
    (order_no, user_id, campground_id, status, total_amount,
     create_idempotency_key, create_request_fingerprint, expires_at)
SELECT 'PERF-HTTP-PAY-ORDER', user_id, campground_id, 'PENDING_PAYMENT', 1280.00,
       'perf-http-payment-create', 'perf-http-payment-fingerprint', now() + interval '1 hour'
FROM app_user CROSS JOIN campground
WHERE app_user.email = 'perf-http-payment@example.com'
  AND campground.code = 'PERF_HTTP_PAY_CAMP';

INSERT INTO order_item
    (order_id, item_type, item_name_snapshot, status, quantity, unit_price, subtotal, price_explanation)
SELECT order_id, 'LODGING', '支付压测木屋', 'HELD', 1, 1280.00, 1280.00, '{}'::jsonb
FROM customer_order WHERE order_no = 'PERF-HTTP-PAY-ORDER';

INSERT INTO lodging_reservation
    (order_item_id, resource_unit_id, stay_mode, stay_period, guest_count, occupancy_status)
SELECT order_item_id, resource_unit_id, 'OVERNIGHT',
       tstzrange('2027-12-28 15:00+08'::timestamptz,
                 '2027-12-29 12:00+08'::timestamptz, '[)'),
       2, 'HELD'
FROM order_item CROSS JOIN resource_unit
WHERE order_item.order_id = (SELECT order_id FROM customer_order WHERE order_no = 'PERF-HTTP-PAY-ORDER')
  AND resource_unit.code = 'PERF_HTTP_PAY_UNIT';

COMMIT;

SELECT user_id AS perf_user_id
FROM app_user WHERE email = 'perf-http-payment@example.com';
SELECT order_id AS perf_order_id
FROM customer_order WHERE order_no = 'PERF-HTTP-PAY-ORDER';
