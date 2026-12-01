-- D-019：核销 REJECTED 事件保存失败原因，支持同操作员幂等键重放时重现原错误。
-- 只追加一列；不改 V1~V8、既有约束或部分唯一索引。

ALTER TABLE verification_event
    ADD COLUMN failure_code varchar(64);

COMMENT ON COLUMN verification_event.failure_code IS
    'REJECTED 事件的业务错误码（VERIFICATION_CODE_EXPIRED/VERIFICATION_CODE_VOID/VERIFICATION_SLOT_MISMATCH）；ACCEPTED 为空';
