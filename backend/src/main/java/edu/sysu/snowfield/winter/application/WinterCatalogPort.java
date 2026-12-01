package edu.sysu.snowfield.winter.application;

import java.math.BigDecimal;
import java.time.OffsetDateTime;
import java.util.List;

/** 冬季活动公共目录的只读端口。 */
public interface WinterCatalogPort {

    List<SkiProductView> findProducts(long campgroundId, String productKind);

    long countSessions(long campgroundId, String productKind, OffsetDateTime from, OffsetDateTime to);

    List<SkiSessionView> findSessions(long campgroundId, String productKind,
                                      OffsetDateTime from, OffsetDateTime to, long offset, int size);

    long countLiftSlots(long campgroundId, OffsetDateTime from, OffsetDateTime to);

    List<LiftSlotView> findLiftSlots(long campgroundId, OffsetDateTime from, OffsetDateTime to,
                                     long offset, int size);

    record SkiProductView(long id, long campgroundId, String code, String name, String productKind,
                          BigDecimal basePrice, String currency) {
    }

    record SkiSessionView(long id, long productId, String productCode, String productName,
                          String productKind, OffsetDateTime startAt, OffsetDateTime endAt,
                          int capacity, int remainingCapacity, BigDecimal basePrice, String currency) {
    }

    record LiftSlotView(long id, long liftId, String liftCode, String liftName,
                        OffsetDateTime startAt, OffsetDateTime endAt, int capacity,
                        int remainingCapacity, BigDecimal basePrice, String currency) {
    }
}
