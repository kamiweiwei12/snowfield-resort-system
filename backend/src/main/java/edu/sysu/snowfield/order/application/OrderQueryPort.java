package edu.sysu.snowfield.order.application;

import java.time.OffsetDateTime;
import java.util.List;
import java.util.Optional;

/** 订单只读模型端口。 */
public interface OrderQueryPort {

    long countFiltered(String orderNo, String status, String stayFilter);

    List<OrderHeader> findFiltered(String orderNo, String status, String stayFilter, int limit, long offset);

    long countByUser(long userId);

    List<OrderHeader> findByUser(long userId, int limit, long offset);

    Optional<OrderHeader> findVisibleOrder(long orderId, long userId, boolean admin);

    List<OrderItem> findItems(long orderId);

    record OrderHeader(long orderId,
                       String orderNo,
                       long userId,
                       String status,
                       String currency,
                       String totalAmount,
                       String contactName,
                       String contactPhone,
                       String remark,
                       OffsetDateTime expiresAt,
                       OffsetDateTime createdAt,
                       OffsetDateTime updatedAt) {
    }

    record PurchasedPackage(String id, String packageOfferId, String code, String name,
                            String pricingMode, String pricingValue, String discountAmount,
                            String subtotalBeforeDiscount) {}

    List<PurchasedPackage> findPackages(long orderId);

    record OrderItem(long orderItemId, Long orderPackageId,
                     String itemType,
                     String itemName,
                     String status,
                     int quantity,
                     String unitPrice,
                     String subtotal,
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
                     String rentalDepositAmount,
                     OffsetDateTime rentalPickedUpAt,
                     OffsetDateTime rentalOverdueAt,
                     OffsetDateTime rentalReturnedAt,
                     List<String> rentalAssetCodes) {
    }
}
