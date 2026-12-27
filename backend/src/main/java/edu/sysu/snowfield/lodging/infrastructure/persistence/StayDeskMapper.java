package edu.sysu.snowfield.lodging.infrastructure.persistence;

import edu.sysu.snowfield.lodging.application.StayDeskPort;
import org.apache.ibatis.annotations.*;

@Mapper
public interface StayDeskMapper extends StayDeskPort {
    @Select("""
            SELECT o.order_id FROM customer_order o JOIN order_item i USING (order_id)
            WHERE i.order_item_id = #{itemId} FOR UPDATE OF o
            """)
    Long lockOrder(long itemId);

    @Select("""
            SELECT r.resource_unit_id, r.occupancy_status, i.status AS item_status
            FROM lodging_reservation r JOIN order_item i USING (order_item_id)
            WHERE r.order_item_id = #{itemId} FOR UPDATE OF r
            """)
    Stay lockStay(long itemId);

    @Select("SELECT resource_unit_id FROM resource_unit WHERE resource_unit_id = #{unitId} FOR UPDATE")
    Long lockUnit(long unitId);

    @Select("""
            SELECT EXISTS (SELECT 1 FROM lodging_reservation
                           WHERE resource_unit_id = #{unitId} AND occupancy_status = 'IN_USE')
            """)
    boolean occupied(long unitId);

    @Select("SELECT stay_period @> clock_timestamp() FROM lodging_reservation WHERE order_item_id = #{itemId}")
    boolean withinPeriod(long itemId);

    @Insert("""
            WITH moved AS (
                UPDATE lodging_reservation SET occupancy_status = #{target}, updated_at = now()
                WHERE order_item_id = #{itemId} AND occupancy_status = #{previous}
                RETURNING reservation_id
            )
            INSERT INTO lodging_reservation_status_history (reservation_id, from_status, to_status, reason)
            SELECT reservation_id, #{previous}, #{target}, #{reason} FROM moved
            """)
    int transition(@Param("itemId") long itemId, @Param("previous") String previous,
                   @Param("target") String target, @Param("reason") String reason);
}
