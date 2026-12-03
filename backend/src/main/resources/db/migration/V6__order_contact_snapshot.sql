-- 订单联系人是成交时快照，不随用户资料变化。
ALTER TABLE customer_order
    ADD COLUMN contact_name varchar(64),
    ADD COLUMN contact_phone varchar(32),
    ADD COLUMN remark varchar(500);

-- 已有开发/测试订单用下单用户资料回填；缺少手机号时保留明确的历史占位值。
UPDATE customer_order o
SET contact_name = u.display_name,
    contact_phone = COALESCE(NULLIF(btrim(u.phone), ''), 'UNSPECIFIED')
FROM app_user u
WHERE u.user_id = o.user_id;

ALTER TABLE customer_order
    ALTER COLUMN contact_name SET NOT NULL,
    ALTER COLUMN contact_phone SET NOT NULL,
    ALTER COLUMN contact_name SET DEFAULT 'UNSPECIFIED',
    ALTER COLUMN contact_phone SET DEFAULT 'UNSPECIFIED',
    ADD CONSTRAINT ck_order_contact_name_not_blank CHECK (btrim(contact_name) <> ''),
    ADD CONSTRAINT ck_order_contact_phone_not_blank CHECK (btrim(contact_phone) <> '');
