\set ON_ERROR_STOP on
-- D-034: isolated demo copy only. Sample dates, not an official holiday calendar.
BEGIN;
DO $$
DECLARE
    camp bigint;
    rid bigint;
BEGIN
    IF current_database() <> 'snowfield_test' OR current_setting('snowfield.preview', true) IS DISTINCT FROM 'on' THEN
        RAISE EXCEPTION 'Requires a snowfield_test preview with SET snowfield.preview = on';
    END IF;
    SELECT campground_id INTO STRICT camp FROM campground WHERE code = 'main' FOR UPDATE;
    IF EXISTS (SELECT FROM price_rule WHERE campground_id = camp AND enabled
               AND valid_from <= DATE '2028-12-31' AND valid_to >= DATE '2026-12-26') THEN
        RAISE EXCEPTION 'Existing prices in demo window, refusing duplicate import';
    END IF;

    INSERT INTO price_rule (campground_id, rule_type, operation, value, priority, valid_from, valid_to, description)
    VALUES (camp, 'WEEKEND', 'MULTIPLIER', 1.15, 10, '2026-12-26', '2028-12-31', '周末价')
    RETURNING price_rule_id INTO rid;
    INSERT INTO price_rule_weekday VALUES (rid, 6), (rid, 7);

    INSERT INTO price_rule (campground_id, rule_type, operation, value, priority, valid_from, valid_to, description)
    VALUES (camp, 'SEASON', 'MULTIPLIER', 1.25, 20, '2027-01-11', '2027-01-17', '旺季价'),
           (camp, 'HOLIDAY', 'MULTIPLIER', 1.60, 30, '2027-01-01', '2027-01-03', '节假日价'),
           (camp, 'SPECIAL_DATE', 'MULTIPLIER', 1.80, 40, '2026-12-31', '2026-12-31', '跨年夜');
    INSERT INTO price_rule_date (price_rule_id, service_date)
    SELECT price_rule_id, valid_from + n
    FROM price_rule CROSS JOIN LATERAL generate_series(0, valid_to - valid_from) AS days(n)
    WHERE campground_id = camp AND enabled AND rule_type IN ('HOLIDAY', 'SPECIAL_DATE')
      AND valid_from BETWEEN DATE '2026-12-31' AND DATE '2027-01-03';
END $$;
COMMIT;
