package edu.sysu.snowfield.winter.infrastructure.persistence;

import java.math.BigDecimal;
import java.time.OffsetDateTime;
import java.util.List;

import org.apache.ibatis.annotations.Insert;
import org.apache.ibatis.annotations.Mapper;
import org.apache.ibatis.annotations.Param;
import org.apache.ibatis.annotations.Select;
import org.apache.ibatis.annotations.Update;

@Mapper
public interface WinterReservationMapper {

    @Select("""
            <script>SELECT ss.ski_session_id AS id, sp.campground_id, sp.ski_product_id, sp.product_kind, sp.name AS product_name,
                   ss.start_at, ss.end_at, ss.capacity, ss.reserved_quantity, ss.status, sp.base_price
            FROM ski_session ss JOIN ski_product sp ON sp.ski_product_id = ss.ski_product_id
            JOIN campground c ON c.campground_id = sp.campground_id
            WHERE ss.ski_session_id = #{id} AND sp.status = 'ACTIVE' AND c.status = 'ACTIVE'
            <if test="locking">FOR UPDATE OF ss</if></script>
            """)
    SkiSessionRow findSkiSession(@Param("id") long id, @Param("locking") boolean locking);

    @Select("""
            <script>SELECT ls.lift_slot_id AS id, l.campground_id, l.name AS lift_name,
                   ls.start_at, ls.end_at, ls.capacity, ls.reserved_quantity, ls.status, ls.base_price
            FROM lift_slot ls JOIN lift l ON l.lift_id = ls.lift_id
            JOIN campground c ON c.campground_id = l.campground_id
            WHERE ls.lift_slot_id = #{id} AND l.status = 'ACTIVE' AND c.status = 'ACTIVE'
            <if test="locking">FOR UPDATE OF ls</if></script>
            """)
    LiftSlotRow findLiftSlot(@Param("id") long id, @Param("locking") boolean locking);

    @Update("""
            UPDATE ski_session SET reserved_quantity = reserved_quantity + #{quantity}, updated_at = now()
            WHERE ski_session_id = #{id}
            """)
    int incrementSki(@Param("id") long id, @Param("quantity") int quantity);

    @Insert("INSERT INTO ski_booking (order_item_id, ski_session_id, quantity) VALUES (#{itemId}, #{id}, #{quantity})")
    int insertSkiBooking(@Param("itemId") long itemId, @Param("id") long id,
                         @Param("quantity") int quantity);

    @Update("""
            UPDATE lift_slot SET reserved_quantity = reserved_quantity + #{quantity}, updated_at = now()
            WHERE lift_slot_id = #{id}
            """)
    int incrementLift(@Param("id") long id, @Param("quantity") int quantity);

    @Insert("INSERT INTO lift_booking (order_item_id, lift_slot_id, quantity) VALUES (#{itemId}, #{id}, #{quantity})")
    int insertLiftBooking(@Param("itemId") long itemId, @Param("id") long id,
                          @Param("quantity") int quantity);

    @Select("""
            SELECT sb.ski_session_id AS resource_id, sum(sb.quantity)::integer AS quantity
            FROM ski_booking sb JOIN order_item oi ON oi.order_item_id = sb.order_item_id
            WHERE oi.order_id = #{orderId} GROUP BY sb.ski_session_id ORDER BY sb.ski_session_id
            """)
    List<ReleaseRow> findSkiReleases(@Param("orderId") long orderId);

    @Select("SELECT ski_session_id FROM ski_session WHERE ski_session_id = #{id} FOR UPDATE")
    Long lockSkiForRelease(@Param("id") long id);

    @Update("""
            UPDATE ski_session SET reserved_quantity = reserved_quantity - #{quantity}, updated_at = now()
            WHERE ski_session_id = #{id} AND reserved_quantity >= #{quantity}
            """)
    int decrementSki(@Param("id") long id, @Param("quantity") int quantity);

    @Select("""
            SELECT lb.lift_slot_id AS resource_id, sum(lb.quantity)::integer AS quantity
            FROM lift_booking lb JOIN order_item oi ON oi.order_item_id = lb.order_item_id
            WHERE oi.order_id = #{orderId} GROUP BY lb.lift_slot_id ORDER BY lb.lift_slot_id
            """)
    List<ReleaseRow> findLiftReleases(@Param("orderId") long orderId);

    @Select("SELECT lift_slot_id FROM lift_slot WHERE lift_slot_id = #{id} FOR UPDATE")
    Long lockLiftForRelease(@Param("id") long id);

    @Update("""
            UPDATE lift_slot SET reserved_quantity = reserved_quantity - #{quantity}, updated_at = now()
            WHERE lift_slot_id = #{id} AND reserved_quantity >= #{quantity}
            """)
    int decrementLift(@Param("id") long id, @Param("quantity") int quantity);

    record SkiSessionRow(Long id, Long campgroundId, Long productId, String productKind, String productName,
                         OffsetDateTime startAt, OffsetDateTime endAt, Integer capacity,
                         Integer reservedQuantity, String status, BigDecimal basePrice) {}
    record LiftSlotRow(Long id, Long campgroundId, String liftName, OffsetDateTime startAt,
                       OffsetDateTime endAt, Integer capacity, Integer reservedQuantity,
                       String status, BigDecimal basePrice) {}
    record ReleaseRow(Long resourceId, Integer quantity) {}
}
