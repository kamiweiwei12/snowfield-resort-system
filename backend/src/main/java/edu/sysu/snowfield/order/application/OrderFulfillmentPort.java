package edu.sysu.snowfield.order.application;

public interface OrderFulfillmentPort {
    record Progress(long orderId, String orderStatus, String itemStatus, int quantity) {}

    Progress progress(long itemId);
    int insertOrderItemTransition(long itemId, String expected, String target, long operatorId, String reason);
    int updateOrderItemStatus(long itemId, String expected, String target);
    boolean allFulfilled(long orderId);
    int advanceOrder(long orderId, String expected, String target, long operatorId, String reason);
}
