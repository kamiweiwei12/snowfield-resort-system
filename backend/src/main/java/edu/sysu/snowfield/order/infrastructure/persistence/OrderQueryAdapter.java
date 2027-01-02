package edu.sysu.snowfield.order.infrastructure.persistence;

import java.util.List;
import java.util.Optional;

import org.springframework.stereotype.Component;

import edu.sysu.snowfield.order.application.OrderQueryPort;

@Component
public class OrderQueryAdapter implements OrderQueryPort {

    private final OrderQueryMapper mapper;

    public OrderQueryAdapter(OrderQueryMapper mapper) {
        this.mapper = mapper;
    }

    @Override
    public long countFiltered(String orderNo, String status, String stayFilter) {
        return mapper.countFiltered(orderNo, status, stayFilter);
    }

    @Override
    public List<OrderHeader> findFiltered(String orderNo, String status, String stayFilter, int limit, long offset) {
        return mapper.findFiltered(orderNo, status, stayFilter, limit, offset).stream().map(OrderQueryAdapter::header).toList();
    }

    @Override
    public long countByUser(long userId) {
        return mapper.countByUser(userId);
    }

    @Override
    public List<OrderHeader> findByUser(long userId, int limit, long offset) {
        return mapper.findByUser(userId, limit, offset).stream().map(OrderQueryAdapter::header).toList();
    }

    @Override
    public Optional<OrderHeader> findVisibleOrder(long orderId, long userId, boolean admin) {
        return Optional.ofNullable(mapper.findVisibleOrder(orderId, userId, admin))
                .map(OrderQueryAdapter::header);
    }

    @Override
    public List<PurchasedPackage> findPackages(long orderId) {
        return mapper.packages(orderId);
    }

    @Override
    public List<OrderItem> findItems(long orderId) {
        return mapper.findItems(orderId).stream()
                .map(row -> new OrderItem(row.orderItemId(), row.orderPackageId(), row.itemType(), row.itemNameSnapshot(), row.status(),
                        row.quantity(), row.unitPrice().toPlainString(), row.subtotal().toPlainString(),
                        row.priceExplanationJson(), row.resourceUnitId(), row.stayMode(), row.startAt(), row.endAt(),
                        row.guestCount(), row.occupancyStatus(), row.skiSessionId(), row.skiStartAt(), row.skiEndAt(),
                        row.liftSlotId(), row.liftStartAt(), row.liftEndAt(),
                        row.rentalId(), row.rentalModelId(), row.rentalModelCode(), row.rentalModelName(),
                        row.rentalTrackingMode(), row.rentalStartAt(), row.rentalEndAt(), row.rentalStatus(),
                        row.rentalQuantity(), row.rentalDepositAmount() == null ? null
                                : row.rentalDepositAmount().toPlainString(),
                        row.rentalPickedUpAt(), row.rentalOverdueAt(), row.rentalReturnedAt(),
                        splitAssetCodes(row.rentalAssetCodes())))
                .toList();
    }

    /** string_agg 以逗号连接；空/未分配时返回空列表，保持与 D-029 契约一致。 */
    private static List<String> splitAssetCodes(String joined) {
        if (joined == null || joined.isBlank()) {
            return List.of();
        }
        return List.of(joined.split(","));
    }

    private static OrderHeader header(OrderQueryMapper.OrderHeaderRow row) {
        return new OrderHeader(row.orderId(), row.orderNo(), row.userId(), row.status(), row.currency(),
                row.totalAmount().toPlainString(), row.contactName(), row.contactPhone(), row.remark(),
                row.expiresAt(), row.createdAt(), row.updatedAt());
    }
}
