-- D-030: global aggregates, never expose customer details or redemption codes.
CREATE VIEW v_report_sales AS
SELECT (created_at AT TIME ZONE 'Asia/Shanghai')::date AS day, 1 AS orders, 0::numeric AS revenue
FROM customer_order
UNION ALL
SELECT (paid_at AT TIME ZONE 'Asia/Shanghai')::date, 0, amount
FROM payment WHERE status='SUCCEEDED';

-- One row per session. An accepted token can contribute only once.
CREATE VIEW v_report_sessions AS
WITH admissions AS (
    SELECT t.order_item_id, count(*) AS used
    FROM verification_token t JOIN verification_event e USING(token_id)
    WHERE e.result='ACCEPTED' GROUP BY t.order_item_id
)
SELECT (s.start_at AT TIME ZONE 'Asia/Shanghai')::date AS day, p.product_kind AS kind,
       s.reserved_quantity AS booked, coalesce(sum(a.used),0)::bigint AS used
FROM ski_session s JOIN ski_product p USING(ski_product_id)
LEFT JOIN ski_booking b USING(ski_session_id) LEFT JOIN admissions a USING(order_item_id)
WHERE s.status <> 'CANCELLED'
GROUP BY s.ski_session_id, p.product_kind
UNION ALL
SELECT (s.start_at AT TIME ZONE 'Asia/Shanghai')::date, 'LIFT_SLOT',
       s.reserved_quantity, coalesce(sum(a.used),0)::bigint
FROM lift_slot s LEFT JOIN lift_booking b USING(lift_slot_id)
LEFT JOIN admissions a USING(order_item_id)
WHERE s.status <> 'CANCELLED'
GROUP BY s.lift_slot_id;

CREATE VIEW v_report_nights AS
SELECT r.resource_unit_id, daterange(
    (lower(r.stay_period) AT TIME ZONE 'Asia/Shanghai')::date,
    (upper(r.stay_period) AT TIME ZONE 'Asia/Shanghai')::date, '[)') AS nights
FROM lodging_reservation r JOIN order_item i USING(order_item_id)
WHERE r.stay_mode='OVERNIGHT' AND i.status IN ('CONFIRMED','IN_USE','FULFILLED');

CREATE VIEW v_report_open AS
SELECT u.resource_unit_id, o.valid_from, o.valid_to, o.weekday, o.priority, o.is_open
FROM resource_unit u JOIN resource_type t USING(resource_type_id)
JOIN campground c USING(campground_id) JOIN resource_type_stay_mode m USING(resource_type_id)
JOIN resource_open_rule o USING(resource_unit_id)
WHERE u.status='ACTIVE' AND t.status='ACTIVE' AND c.status='ACTIVE' AND m.stay_mode='OVERNIGHT';

CREATE VIEW v_report_repairs AS
SELECT resource_unit_id, period FROM resource_maintenance WHERE status <> 'CANCELLED';

CREATE VIEW v_report_rentals AS
SELECT quantity, tstzrange(picked_up_at, coalesce(returned_at, now()), '[)') AS period
FROM equipment_rental WHERE picked_up_at IS NOT NULL AND picked_up_at < coalesce(returned_at, now());

-- Subtract the union of maintenance intervals so overlapping records never double count.
CREATE VIEW v_report_capacity AS
SELECT s.total_quantity - s.maintenance_quantity AS quantity,
       tstzrange(m.created_at, NULL, '[)') AS period
FROM equipment_stock s JOIN equipment_model m USING(model_id)
WHERE m.tracking_mode='BULK' AND m.status='ACTIVE'
UNION ALL
SELECT 1, available.period
FROM equipment_asset a JOIN equipment_model m USING(model_id)
CROSS JOIN LATERAL unnest(
    tstzmultirange(tstzrange(a.acquired_at,a.retired_at,'[)')) -
    coalesce((SELECT range_agg(x.period) FROM equipment_maintenance x
              WHERE x.asset_id=a.asset_id AND x.status <> 'CANCELLED'), '{}'::tstzmultirange)
) AS available(period)
WHERE m.tracking_mode='ASSET' AND m.status='ACTIVE' AND (a.status <> 'RETIRED' OR a.retired_at IS NOT NULL);
