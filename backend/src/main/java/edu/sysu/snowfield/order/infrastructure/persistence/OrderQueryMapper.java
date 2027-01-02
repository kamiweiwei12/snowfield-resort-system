package edu.sysu.snowfield.order.infrastructure.persistence;

import java.math.BigDecimal;
import java.time.OffsetDateTime;
import java.util.List;

import org.apache.ibatis.annotations.Mapper;
import org.apache.ibatis.annotations.Param;
import org.apache.ibatis.annotations.Select;

@Mapper
public interface OrderQueryMapper {

    String FILTER = """
            FROM customer_order
            WHERE (CAST(#{orderNo} AS text) IS NULL OR order_no=#{orderNo})
              AND (CAST(#{status} AS text) IS NULL OR status=#{status})
              AND (CAST(#{stayFilter} AS text) IS NULL OR EXISTS (
                  SELECT 1 FROM order_item i JOIN lodging_reservation r USING (order_item_id)
                  WHERE i.order_id = customer_order.order_id AND (
                      (#{stayFilter} = 'ARRIVALS' AND r.occupancy_status = 'CONFIRMED'
                       AND (lower(r.stay_period) AT TIME ZONE 'Asia/Shanghai')::date
                           = (now() AT TIME ZONE 'Asia/Shanghai')::date)
                      OR (r.occupancy_status = 'IN_USE' AND (#{stayFilter} = 'IN_HOUSE'
                          OR (#{stayFilter} = 'DEPARTURES' AND (upper(r.stay_period) AT TIME ZONE 'Asia/Shanghai')::date
                              = (now() AT TIME ZONE 'Asia/Shanghai')::date)))
                  )
              ))
            """;

    @Select("SELECT count(*) " + FILTER)
    long countFiltered(@Param("orderNo") String orderNo, @Param("status") String status, @Param("stayFilter") String stayFilter);

    @Select("""
            SELECT order_id, order_no, user_id, status, currency, total_amount,
                   contact_name, contact_phone, remark, expires_at, created_at, updated_at
            """ + FILTER + " ORDER BY created_at DESC, order_id DESC LIMIT #{limit} OFFSET #{offset}")
    List<OrderHeaderRow> findFiltered(@Param("orderNo") String orderNo, @Param("status") String status, @Param("stayFilter") String stayFilter,
                                      @Param("limit") int limit, @Param("offset") long offset);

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
            SELECT oi.order_item_id, oi.order_package_id, oi.item_type, oi.item_name_snapshot, oi.status,
                   oi.quantity, oi.unit_price, oi.subtotal, oi.price_explanation::text AS price_explanation_json,
                   lr.resource_unit_id, lr.stay_mode,
                   lower(lr.stay_period) AS start_at, upper(lr.stay_period) AS end_at,
                   lr.guest_count, lr.occupancy_status,
                   sb.ski_session_id, ss.start_at AS ski_start_at, ss.end_at AS ski_end_at,
                   lb.lift_slot_id, ls.start_at AS lift_start_at, ls.end_at AS lift_end_at,
                   er.rental_id, er.model_id AS rental_model_id, em.code AS rental_model_code,
                   em.name AS rental_model_name, em.tracking_mode AS rental_tracking_mode,
                   lower(er.rental_period) AS rental_start_at, upper(er.rental_period) AS rental_end_at,
                   er.status AS rental_status, er.quantity AS rental_quantity,
                   em.deposit_amount AS rental_deposit_amount,
                   er.picked_up_at AS rental_picked_up_at, er.overdue_at AS rental_overdue_at,
                   er.returned_at AS rental_returned_at,
                   (SELECT string_agg(ea.asset_code, ',' ORDER BY ea.asset_code)
                      FROM equipment_rental_asset era
                      JOIN equipment_asset ea ON ea.asset_id = era.asset_id
                     WHERE era.rental_id = er.rental_id) AS rental_asset_codes
            FROM order_item oi
            LEFT JOIN lodging_reservation lr ON lr.order_item_id = oi.order_item_id
            LEFT JOIN ski_booking sb ON sb.order_item_id = oi.order_item_id
            LEFT JOIN ski_session ss ON ss.ski_session_id = sb.ski_session_id
            LEFT JOIN lift_booking lb ON lb.order_item_id = oi.order_item_id
            LEFT JOIN lift_slot ls ON ls.lift_slot_id = lb.lift_slot_id
            LEFT JOIN equipment_rental er ON er.order_item_id = oi.order_item_id
            LEFT JOIN equipment_model em ON em.model_id = er.model_id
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

    @Select("""
            SELECT order_package_id::text, package_offer_id::text, package_code_snapshot, package_name_snapshot,
                   pricing_mode_snapshot, pricing_value_snapshot::text, discount_amount::text, subtotal_before_discount::text
            FROM order_package WHERE order_id = #{orderId} ORDER BY order_package_id
            """)
    List<edu.sysu.snowfield.order.application.OrderQueryPort.PurchasedPackage> packages(@Param("orderId") long orderId);

    record OrderItemRow(Long orderItemId, Long orderPackageId,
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
                        String occupancyStatus,
                        Long skiSessionId,
                        OffsetDateTime skiStartAt,
                        OffsetDateTime skiEndAt,
                        Long liftSlotId,
                        OffsetDateTime liftStartAt,
                        OffsetDateTime liftEndAt,
                        Long rentalId,
                        Long rentalModelId,
                        String rentalModelCode,
                        String rentalModelName,
                        String rentalTrackingMode,
                        OffsetDateTime rentalStartAt,
                        OffsetDateTime rentalEndAt,
                        String rentalStatus,
                        Integer rentalQuantity,
                        BigDecimal rentalDepositAmount,
                        OffsetDateTime rentalPickedUpAt,
                        OffsetDateTime rentalOverdueAt,
                        OffsetDateTime rentalReturnedAt,
                        String rentalAssetCodes) {
    }
}
