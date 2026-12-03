package edu.sysu.snowfield.winter.infrastructure.persistence;

import java.math.BigDecimal;
import java.time.OffsetDateTime;
import java.util.List;

import org.apache.ibatis.annotations.Mapper;
import org.apache.ibatis.annotations.Param;
import org.apache.ibatis.annotations.Select;

@Mapper
public interface WinterCatalogMapper {

    @Select("""
            SELECT sp.ski_product_id, sp.campground_id, sp.code, sp.name, sp.product_kind,
                   sp.base_price, c.currency
            FROM ski_product sp
            JOIN campground c ON c.campground_id = sp.campground_id
            WHERE sp.campground_id = #{campgroundId}
              AND sp.status = 'ACTIVE' AND c.status = 'ACTIVE'
              AND (CAST(#{productKind} AS varchar) IS NULL
                   OR sp.product_kind = CAST(#{productKind} AS varchar))
            ORDER BY sp.ski_product_id
            """)
    List<SkiProductRow> findProducts(@Param("campgroundId") long campgroundId,
                                     @Param("productKind") String productKind);

    @Select("""
            SELECT count(*)
            FROM ski_session ss
            JOIN ski_product sp ON sp.ski_product_id = ss.ski_product_id
            JOIN campground c ON c.campground_id = sp.campground_id
            WHERE sp.campground_id = #{campgroundId}
              AND sp.status = 'ACTIVE' AND ss.status = 'OPEN' AND c.status = 'ACTIVE'
              AND ss.reserved_quantity < ss.capacity
              AND ss.start_at >= #{from} AND ss.start_at < #{to}
              AND (CAST(#{productKind} AS varchar) IS NULL
                   OR sp.product_kind = CAST(#{productKind} AS varchar))
            """)
    long countSessions(@Param("campgroundId") long campgroundId,
                       @Param("productKind") String productKind,
                       @Param("from") OffsetDateTime from, @Param("to") OffsetDateTime to);

    @Select("""
            SELECT ss.ski_session_id, sp.ski_product_id, sp.code AS product_code,
                   sp.name AS product_name, sp.product_kind, ss.start_at, ss.end_at,
                   ss.capacity, ss.capacity - ss.reserved_quantity AS remaining_capacity,
                   sp.base_price, c.currency
            FROM ski_session ss
            JOIN ski_product sp ON sp.ski_product_id = ss.ski_product_id
            JOIN campground c ON c.campground_id = sp.campground_id
            WHERE sp.campground_id = #{campgroundId}
              AND sp.status = 'ACTIVE' AND ss.status = 'OPEN' AND c.status = 'ACTIVE'
              AND ss.reserved_quantity < ss.capacity
              AND ss.start_at >= #{from} AND ss.start_at < #{to}
              AND (CAST(#{productKind} AS varchar) IS NULL
                   OR sp.product_kind = CAST(#{productKind} AS varchar))
            ORDER BY ss.start_at, ss.ski_session_id
            OFFSET #{offset} LIMIT #{size}
            """)
    List<SkiSessionRow> findSessions(@Param("campgroundId") long campgroundId,
                                     @Param("productKind") String productKind,
                                     @Param("from") OffsetDateTime from, @Param("to") OffsetDateTime to,
                                     @Param("offset") long offset, @Param("size") int size);

    @Select("""
            SELECT count(*)
            FROM lift_slot ls
            JOIN lift l ON l.lift_id = ls.lift_id
            JOIN campground c ON c.campground_id = l.campground_id
            WHERE l.campground_id = #{campgroundId}
              AND l.status = 'ACTIVE' AND ls.status = 'OPEN' AND c.status = 'ACTIVE'
              AND ls.reserved_quantity < ls.capacity
              AND ls.start_at >= #{from} AND ls.start_at < #{to}
            """)
    long countLiftSlots(@Param("campgroundId") long campgroundId,
                        @Param("from") OffsetDateTime from, @Param("to") OffsetDateTime to);

    @Select("""
            SELECT ls.lift_slot_id, l.lift_id, l.code AS lift_code, l.name AS lift_name,
                   ls.start_at, ls.end_at, ls.capacity,
                   ls.capacity - ls.reserved_quantity AS remaining_capacity,
                   ls.base_price, c.currency
            FROM lift_slot ls
            JOIN lift l ON l.lift_id = ls.lift_id
            JOIN campground c ON c.campground_id = l.campground_id
            WHERE l.campground_id = #{campgroundId}
              AND l.status = 'ACTIVE' AND ls.status = 'OPEN' AND c.status = 'ACTIVE'
              AND ls.reserved_quantity < ls.capacity
              AND ls.start_at >= #{from} AND ls.start_at < #{to}
            ORDER BY ls.start_at, ls.lift_slot_id
            OFFSET #{offset} LIMIT #{size}
            """)
    List<LiftSlotRow> findLiftSlots(@Param("campgroundId") long campgroundId,
                                    @Param("from") OffsetDateTime from, @Param("to") OffsetDateTime to,
                                    @Param("offset") long offset, @Param("size") int size);

    record SkiProductRow(Long skiProductId, Long campgroundId, String code, String name,
                         String productKind, BigDecimal basePrice, String currency) {
    }

    record SkiSessionRow(Long skiSessionId, Long skiProductId, String productCode, String productName,
                         String productKind, OffsetDateTime startAt, OffsetDateTime endAt,
                         Integer capacity, Integer remainingCapacity, BigDecimal basePrice, String currency) {
    }

    record LiftSlotRow(Long liftSlotId, Long liftId, String liftCode, String liftName,
                       OffsetDateTime startAt, OffsetDateTime endAt, Integer capacity,
                       Integer remainingCapacity, BigDecimal basePrice, String currency) {
    }
}
