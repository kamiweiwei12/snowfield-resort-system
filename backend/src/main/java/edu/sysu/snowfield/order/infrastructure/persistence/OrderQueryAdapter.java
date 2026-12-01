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
    public List<OrderItem> findItems(long orderId) {
        return mapper.findItems(orderId).stream()
                .map(row -> new OrderItem(row.orderItemId(), row.itemType(), row.itemNameSnapshot(), row.status(),
                        row.quantity(), row.unitPrice().toPlainString(), row.subtotal().toPlainString(),
                        row.priceExplanationJson(), row.resourceUnitId(), row.stayMode(), row.startAt(), row.endAt(),
                        row.guestCount(), row.occupancyStatus(), row.skiSessionId(), row.skiStartAt(), row.skiEndAt(),
                        row.liftSlotId(), row.liftStartAt(), row.liftEndAt()))
                .toList();
    }

    private static OrderHeader header(OrderQueryMapper.OrderHeaderRow row) {
        return new OrderHeader(row.orderId(), row.orderNo(), row.userId(), row.status(), row.currency(),
                row.totalAmount().toPlainString(), row.contactName(), row.contactPhone(), row.remark(),
                row.expiresAt(), row.createdAt(), row.updatedAt());
    }
}
