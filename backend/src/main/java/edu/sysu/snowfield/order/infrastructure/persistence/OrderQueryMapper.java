package edu.sysu.snowfield.order.infrastructure.persistence;

import java.math.BigDecimal;
import java.time.OffsetDateTime;
import java.util.List;

import org.apache.ibatis.annotations.Mapper;
import org.apache.ibatis.annotations.Param;
import org.apache.ibatis.annotations.Select;

@Mapper
public interface OrderQueryMapper {

    @Select("SELECT count(*) FROM customer_order WHERE user_id = #{userId}")
    long countByUser(@Param("userId") long userId);

    @Select("""
            SELECT order_id, order_no, user_id, status, currency, total_amount,
                   contact_name, contact_phone, remark, expires_at, created_at, updated_at
            FROM customer_order
            WHERE user_id = #{userId}
            ORDER BY created_at DESC, order_id DESC
            LIMIT #{limit} OFFSET #{offset}
            """)
    List<OrderHeaderRow> findByUser(@Param("userId") long userId,
                                    @Param("limit") int limit,
                                    @Param("offset") long offset);

    @Select("""
            SELECT order_id, order_no, user_id, status, currency, total_amount,
                   contact_name, contact_phone, remark, expires_at, created_at, updated_at
            FROM customer_order
            WHERE order_id = #{orderId}
              AND (#{admin} OR user_id = #{userId})
            """)
    OrderHeaderRow findVisibleOrder(@Param("orderId") long orderId,
                                    @Param("userId") long userId,
                                    @Param("admin") boolean admin);

    @Select("""
            SELECT oi.order_item_id, oi.item_type, oi.item_name_snapshot, oi.status,
                   oi.quantity, oi.unit_price, oi.subtotal, oi.price_explanation::text AS price_explanation_json,
                   lr.resource_unit_id, lr.stay_mode,
                   lower(lr.stay_period) AS start_at, upper(lr.stay_period) AS end_at,
                   lr.guest_count, lr.occupancy_status
            FROM order_item oi
            LEFT JOIN lodging_reservation lr ON lr.order_item_id = oi.order_item_id
            WHERE oi.order_id = #{orderId}
            ORDER BY oi.order_item_id
            """)
    List<OrderItemRow> findItems(@Param("orderId") long orderId);

    record OrderHeaderRow(Long orderId,
                          String orderNo,
                          Long userId,
                          String status,
                          String currency,
                          BigDecimal totalAmount,
                          String contactName,
                          String contactPhone,
                          String remark,
                          OffsetDateTime expiresAt,
                          OffsetDateTime createdAt,
                          OffsetDateTime updatedAt) {
    }

    record OrderItemRow(Long orderItemId,
                        String itemType,
                        String itemNameSnapshot,
                        String status,
                        Integer quantity,
                        BigDecimal unitPrice,
                        BigDecimal subtotal,
                        String priceExplanationJson,
                        Long resourceUnitId,
                        String stayMode,
                        OffsetDateTime startAt,
                        OffsetDateTime endAt,
                        Integer guestCount,
                        String occupancyStatus) {
    }
}
