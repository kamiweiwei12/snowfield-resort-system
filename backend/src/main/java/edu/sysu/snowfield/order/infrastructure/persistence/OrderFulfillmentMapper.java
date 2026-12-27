package edu.sysu.snowfield.order.infrastructure.persistence;

import edu.sysu.snowfield.order.application.OrderFulfillmentPort;
import org.apache.ibatis.annotations.*;

@Mapper
public interface OrderFulfillmentMapper extends OrderFulfillmentPort {
    @Select("""
            SELECT o.order_id, o.status AS order_status, i.status AS item_status, i.quantity
            FROM order_item i JOIN customer_order o USING (order_id)
            WHERE i.order_item_id = #{itemId}
            """)
    Progress progress(@Param("itemId") long itemId);

    @Insert("""
            INSERT INTO order_item_status_history
              (order_item_id, from_status, to_status, changed_by, reason)
            SELECT order_item_id, status, #{target}, #{operatorId}, #{reason}
            FROM order_item
            WHERE order_item_id = #{itemId} AND status = #{expected}
            """)
    int insertOrderItemTransition(@Param("itemId") long itemId, @Param("expected") String expected,
                                  @Param("target") String target, @Param("operatorId") long operatorId,
                                  @Param("reason") String reason);

    @Update("""
            UPDATE order_item SET status = #{target}
            WHERE order_item_id = #{itemId} AND status = #{expected}
            """)
    int updateOrderItemStatus(@Param("itemId") long itemId, @Param("expected") String expected,
                              @Param("target") String target);

    @Select("""
            SELECT NOT EXISTS (
                SELECT 1 FROM order_item
                WHERE order_id = #{orderId} AND status NOT IN ('FULFILLED', 'CANCELLED')
            )
            """)
    boolean allFulfilled(@Param("orderId") long orderId);

    @Insert("""
            WITH changed AS (
                UPDATE customer_order SET status = #{target}, version = version + 1, updated_at = now()
                WHERE order_id = #{orderId} AND status = #{expected}
                RETURNING order_id
            )
            INSERT INTO order_status_history (order_id, from_status, to_status, changed_by, reason)
            SELECT order_id, #{expected}, #{target}, #{operatorId}, #{reason} FROM changed
            """)
    int advanceOrder(@Param("orderId") long orderId, @Param("expected") String expected,
                     @Param("target") String target, @Param("operatorId") long operatorId,
                     @Param("reason") String reason);
}
