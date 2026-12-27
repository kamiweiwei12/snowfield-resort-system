package edu.sysu.snowfield.order.application;

import java.util.List;

import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

import edu.sysu.snowfield.common.web.BusinessException;
import edu.sysu.snowfield.common.web.ErrorCode;
import edu.sysu.snowfield.order.application.OrderQueryPort.OrderHeader;
import edu.sysu.snowfield.order.application.OrderQueryPort.OrderItem;

@Service
public class OrderQueryApplicationService {

    private final OrderQueryPort orders;

    public OrderQueryApplicationService(OrderQueryPort orders) {
        this.orders = orders;
    }

    @Transactional(readOnly = true)
    public OrderPage findMine(long userId, int page, int size) {
        if (page < 0 || size < 1 || size > 100) {
            throw new BusinessException(ErrorCode.VALIDATION_FAILED,
                    "page必须大于等于0，size必须为1至100");
        }
        long total = orders.countByUser(userId);
        long offset;
        try {
            offset = Math.multiplyExact((long) page, size);
        } catch (ArithmeticException ex) {
            throw new BusinessException(ErrorCode.VALIDATION_FAILED, "分页参数超出范围");
        }
        return new OrderPage(page, size, total, orders.findByUser(userId, size, offset));
    }

    @Transactional(readOnly = true)
    public OrderDetail findDetail(long orderId, long userId, boolean admin) {
        OrderHeader header = orders.findVisibleOrder(orderId, userId, admin)
                .orElseThrow(() -> new BusinessException(ErrorCode.ORDER_NOT_FOUND));
        return new OrderDetail(header, orders.findItems(orderId), orders.findPackages(orderId));
    }

    @Transactional(readOnly = true)
    public OrderPage search(String orderNo, String status, String stayFilter, int page, int size) {
        return new OrderPage(page, size, orders.countFiltered(orderNo, status, stayFilter),
                orders.findFiltered(orderNo, status, stayFilter, size, (long) page * size));
    }

    public record OrderPage(int page, int size, long totalElements, List<OrderHeader> content) {
    }

    public record OrderDetail(OrderHeader header, List<OrderItem> items, List<OrderQueryPort.PurchasedPackage> packages) {
    }
}
