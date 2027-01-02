package edu.sysu.snowfield.order.application;

import edu.sysu.snowfield.common.web.BusinessException;
import edu.sysu.snowfield.common.web.ErrorCode;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Propagation;
import org.springframework.transaction.annotation.Transactional;

/** 核销或取还事务已先锁定所属主单，直到业务写入和履约历史一并提交。 */
@Service
@Transactional(propagation = Propagation.MANDATORY)
public class OrderFulfillmentService {
    private final OrderFulfillmentPort orders;

    public OrderFulfillmentService(OrderFulfillmentPort orders) {
        this.orders = orders;
    }

    public void admit(long itemId, long used, long operatorId) {
        var progress = orders.progress(itemId);
        require(progress != null && used > 0 && used <= progress.quantity());
        advance(itemId, progress, used == progress.quantity() ? "FULFILLED" : "IN_USE",
                operatorId, "TICKET_VERIFIED");
    }

    public void lodging(long itemId, boolean arrival, long operatorId) {
        var progress = orders.progress(itemId);
        require(progress != null && (arrival ? "CONFIRMED" : "IN_USE").equals(progress.itemStatus()));
        advance(itemId, progress, arrival ? "IN_USE" : "FULFILLED", operatorId,
                arrival ? "LODGING_CHECK_IN" : "LODGING_CHECK_OUT");
    }

    public void pickup(long itemId, long operatorId) {
        var progress = orders.progress(itemId);
        require(progress != null && "CONFIRMED".equals(progress.itemStatus()));
        advance(itemId, progress, "IN_USE", operatorId, "EQUIPMENT_PICKED_UP");
    }

    public void returned(long itemId, long operatorId) {
        var progress = orders.progress(itemId);
        require(progress != null && "IN_USE".equals(progress.itemStatus()));
        advance(itemId, progress, "FULFILLED", operatorId, "EQUIPMENT_RETURNED");
    }

    private void advance(long itemId, OrderFulfillmentPort.Progress progress, String target,
                         long operatorId, String reason) {
        long orderId = progress.orderId();
        String previous = progress.itemStatus();
        require("CONFIRMED".equals(previous) || "IN_USE".equals(previous));
        require("CONFIRMED".equals(progress.orderStatus()) || "IN_USE".equals(progress.orderStatus()));
        if (!previous.equals(target)) {
            require(orders.insertOrderItemTransition(itemId, previous, target, operatorId, reason) == 1);
            require(orders.updateOrderItemStatus(itemId, previous, target) == 1);
        }
        if ("CONFIRMED".equals(progress.orderStatus())) {
            require(orders.advanceOrder(orderId, "CONFIRMED", "IN_USE", operatorId, reason) == 1);
        }
        if ("FULFILLED".equals(target) && orders.allFulfilled(orderId)) {
            require(orders.advanceOrder(orderId, "IN_USE", "COMPLETED", operatorId, reason) == 1);
        }
    }

    private static void require(boolean valid) {
        if (!valid) throw new BusinessException(ErrorCode.INVALID_STATE_TRANSITION, "订单履约状态不一致");
    }
}
