package edu.sysu.snowfield.winter.application;

import java.math.BigDecimal;
import java.time.OffsetDateTime;
import java.util.Optional;

/** 冬季活动容量的事务端口；调用方必须按 ID 升序锁定。 */
public interface WinterReservationPort {

    Optional<SkiSession> findSkiSession(long skiSessionId, boolean locking);

    Optional<LiftSlot> findLiftSlot(long liftSlotId, boolean locking);

    void reserveSki(long orderItemId, long skiSessionId, int quantity);

    void reserveLift(long orderItemId, long liftSlotId, int quantity);

    void releaseForOrder(long orderId);

    record SkiSession(long id, long campgroundId, long productId, String productKind, String productName,
                      OffsetDateTime startAt, OffsetDateTime endAt, int capacity,
                      int reservedQuantity, String status, BigDecimal basePrice) {
    }

    record LiftSlot(long id, long campgroundId, String liftName,
                    OffsetDateTime startAt, OffsetDateTime endAt, int capacity,
                    int reservedQuantity, String status, BigDecimal basePrice) {
    }
}
