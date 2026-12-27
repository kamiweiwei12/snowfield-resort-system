package edu.sysu.snowfield.verification.infrastructure.persistence;

import java.time.OffsetDateTime;
import java.util.List;

import org.apache.ibatis.annotations.Mapper;
import org.apache.ibatis.annotations.Param;
import org.apache.ibatis.annotations.Select;
import org.apache.ibatis.annotations.Update;

import edu.sysu.snowfield.verification.application.VerificationWritePort.IssuableItem;
import edu.sysu.snowfield.verification.application.VerificationWritePort.NewVerificationEvent;
import edu.sysu.snowfield.verification.application.VerificationWritePort.NewVerificationToken;
import edu.sysu.snowfield.verification.application.VerificationWritePort.VerificationEvent;
import edu.sysu.snowfield.verification.application.VerificationWritePort.VerificationToken;

/** 核销令牌与事件的全部 SQL；只在本 Mapper 内访问 verification_* 表。 */
@Mapper
public interface VerificationMapper {

    // Cancellation locks the order before voiding tokens. Use the same order and
    // read the current token in a separate statement after any lock wait.
    @Select("""
            SELECT o.order_id FROM customer_order o
            JOIN order_item i ON i.order_id = o.order_id
            JOIN verification_token t ON t.order_item_id = i.order_item_id
            WHERE t.token_hash = #{hash}
            FOR UPDATE OF o
            """)
    Long lockOrderForToken(@Param("hash") String hash);

    @Select("""
            SELECT vt.token_id, vt.order_item_id, vt.status,
                   CASE WHEN lb.lift_slot_id IS NOT NULL THEN 'LIFT' ELSE 'SKI' END AS item_type,
                   lb.lift_slot_id, vt.valid_from, vt.valid_until
            FROM verification_token vt
            JOIN order_item oi ON oi.order_item_id = vt.order_item_id
            LEFT JOIN lift_booking lb ON lb.order_item_id = oi.order_item_id
            WHERE vt.token_hash = #{hash}
            FOR UPDATE OF vt
            """)
    VerificationTokenRow findTokenByHashForUpdate(@Param("hash") String hash);

    @Select("""
            SELECT e.event_id, e.token_id, t.order_item_id, e.result, e.failure_code,
                   e.request_fingerprint, e.verified_at, e.lift_slot_id
            FROM verification_event e JOIN verification_token t ON t.token_id = e.token_id
            WHERE e.operator_id = #{operatorId} AND e.idempotency_key = #{key}
            """)
    VerificationEventRow findEvent(@Param("operatorId") long operatorId, @Param("key") String key);

    @Select("""
            INSERT INTO verification_event
              (token_id, lift_slot_id, result, operator_id, idempotency_key,
               request_fingerprint, failure_code)
            VALUES (#{e.tokenId}, (SELECT lift_slot_id FROM lift_slot WHERE lift_slot_id = #{e.liftSlotId}),
                    #{e.result}, #{e.operatorId},
                    #{e.idempotencyKey}, #{e.requestFingerprint}, #{e.failureCode})
            RETURNING event_id
            """)
    long insertEvent(@Param("e") NewVerificationEvent event);

    @Update("""
            UPDATE verification_token SET status = #{toStatus}, updated_at = now()
            WHERE token_id = #{tokenId} AND status = #{fromStatus}
            """)
    int markToken(@Param("tokenId") long tokenId, @Param("fromStatus") String fromStatus,
                  @Param("toStatus") String toStatus);

    @Select("""
            SELECT oi.order_item_id,
                   CASE WHEN lb.lift_slot_id IS NOT NULL THEN 'LIFT' ELSE 'SKI' END AS item_type,
                   oi.quantity,
                   COALESCE(ss.start_at, ls.start_at) AS valid_from,
                   COALESCE(ss.end_at, ls.end_at) AS valid_until
            FROM order_item oi
            LEFT JOIN ski_booking sb ON sb.order_item_id = oi.order_item_id
            LEFT JOIN ski_session ss ON ss.ski_session_id = sb.ski_session_id
            LEFT JOIN lift_booking lb ON lb.order_item_id = oi.order_item_id
            LEFT JOIN lift_slot ls ON ls.lift_slot_id = lb.lift_slot_id
            WHERE oi.order_id = #{orderId}
              AND oi.item_type IN ('SKI_TICKET', 'SKI_LESSON', 'LIFT_SLOT')
              AND (ss.ski_session_id IS NOT NULL OR ls.lift_slot_id IS NOT NULL)
            ORDER BY oi.order_item_id
            """)
    List<IssuableItem> findIssuableItems(@Param("orderId") long orderId);

    @Select("""
            SELECT EXISTS (
                SELECT 1 FROM order_item i JOIN verification_token t USING (order_item_id)
                WHERE i.order_id = #{orderId} AND t.status = 'USED'
            )
            """)
    boolean hasUsedToken(@Param("orderId") long orderId);

    @Select("SELECT count(*) FROM verification_token WHERE order_item_id = #{itemId} AND status = 'USED'")
    long usedCount(@Param("itemId") long itemId);

    @Select("SELECT count(*) FROM verification_token WHERE order_item_id = #{orderItemId}")
    long countTokensForItem(@Param("orderItemId") long orderItemId);

    @Select("""
            INSERT INTO verification_token (order_item_id, token_hash, valid_from, valid_until)
            VALUES (#{t.orderItemId}, #{t.tokenHash}, #{t.validFrom}, #{t.validUntil})
            RETURNING token_id
            """)
    long insertToken(@Param("t") NewVerificationToken token);

    @Update("""
            UPDATE verification_token SET status = 'VOID', updated_at = now()
            WHERE status = 'UNUSED'
              AND order_item_id IN (SELECT order_item_id FROM order_item WHERE order_id = #{orderId})
            """)
    int voidUnusedForOrder(@Param("orderId") long orderId);

    record VerificationTokenRow(long tokenId, long orderItemId, String status, String itemType,
                                Long liftSlotId, OffsetDateTime validFrom, OffsetDateTime validUntil) {
    }

    record VerificationEventRow(long eventId, long tokenId, long orderItemId, String result,
                                String failureCode, String requestFingerprint,
                                OffsetDateTime verifiedAt, Long liftSlotId) {
    }
}
