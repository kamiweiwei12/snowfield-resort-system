package edu.sysu.snowfield.lodging.application;

import edu.sysu.snowfield.common.web.BusinessException;
import edu.sysu.snowfield.common.web.ErrorCode;
import edu.sysu.snowfield.order.application.OrderFulfillmentService;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

@Service
public class StayDeskService {
    private final StayDeskPort stays;
    private final OrderFulfillmentService orders;

    public StayDeskService(StayDeskPort stays, OrderFulfillmentService orders) {
        this.stays = stays;
        this.orders = orders;
    }

    @Transactional
    public String handle(long itemId, boolean arrival, long operatorId) {
        if (stays.lockOrder(itemId) == null) throw missing();
        var stay = stays.lockStay(itemId);
        if (stay == null) throw missing();
        // These two transitions are irreversible. Cancellation also releases a room, but never fulfills it.
        if ("RELEASED".equals(stay.occupancyStatus()) && "FULFILLED".equals(stay.itemStatus())) return "RELEASED";
        if (arrival && "IN_USE".equals(stay.occupancyStatus()) && "IN_USE".equals(stay.itemStatus())) return "IN_USE";
        String previous = arrival ? "CONFIRMED" : "IN_USE";
        if (!previous.equals(stay.occupancyStatus()) || !previous.equals(stay.itemStatus())) throw invalid();
        if (stays.lockUnit(stay.resourceUnitId()) == null) throw missing();
        if (arrival) {
            if (!stays.withinPeriod(itemId)) {
                throw new BusinessException(ErrorCode.INVALID_TIME_RANGE, "当前不在预订时段内");
            }
            if (stays.occupied(stay.resourceUnitId())) throw invalid();
        }
        String target = arrival ? "IN_USE" : "RELEASED";
        if (stays.transition(itemId, previous, target, arrival ? "CHECK_IN" : "CHECK_OUT") != 1) throw invalid();
        orders.lodging(itemId, arrival, operatorId);
        return target;
    }

    private static BusinessException missing() {
        return new BusinessException(ErrorCode.RESOURCE_NOT_FOUND, "住宿明细不存在");
    }

    private static BusinessException invalid() {
        return new BusinessException(ErrorCode.INVALID_STATE_TRANSITION, "请核对住宿状态及上一位顾客是否已离店");
    }
}
