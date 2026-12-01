-- 缆车价格按具体时段保存；同一缆车可按时段配置不同基础价。
ALTER TABLE lift_slot
    ADD COLUMN base_price numeric(12,2) NOT NULL DEFAULT 0,
    ADD CONSTRAINT ck_lift_slot_price CHECK (base_price >= 0);
