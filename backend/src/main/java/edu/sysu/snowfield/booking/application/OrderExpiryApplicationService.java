package edu.sysu.snowfield.booking.application;

import org.springframework.scheduling.annotation.Scheduled;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

import edu.sysu.snowfield.lodging.application.LodgingReservationPort;
import edu.sysu.snowfield.order.application.OrderExpiryPort;
import edu.sysu.snowfield.rental.application.RentalReservationPort;
import edu.sysu.snowfield.winter.application.WinterReservationPort;

/** 待支付订单过期扫描；每批使用行锁与 SKIP LOCKED 支持多实例安全竞争。 */
@Service
public class OrderExpiryApplicationService {

    private static final int DEFAULT_BATCH_SIZE = 100;

    private final OrderExpiryPort orderExpiry;
    private final LodgingReservationPort lodgingReservation;
    private final WinterReservationPort winterReservation;
    private final RentalReservationPort rentalReservation;

    public OrderExpiryApplicationService(OrderExpiryPort orderExpiry,
                                         LodgingReservationPort lodgingReservation,
                                         WinterReservationPort winterReservation,
                                         RentalReservationPort rentalReservation) {
        this.orderExpiry = orderExpiry;
        this.lodgingReservation = lodgingReservation;
        this.winterReservation = winterReservation;
        this.rentalReservation = rentalReservation;
    }

    @Scheduled(initialDelayString = "${snowfield.order-expiry-initial-delay-ms:60000}",
               fixedDelayString = "${snowfield.order-expiry-scan-ms:60000}")
    @Transactional
    public int expireDueOrders() {
        int expired = 0;
        for (long orderId : orderExpiry.lockDueOrderIds(DEFAULT_BATCH_SIZE)) {
            orderExpiry.expireOrderAndItems(orderId);
            lodgingReservation.releaseForOrder(orderId, "ORDER_EXPIRED");
            winterReservation.releaseForOrder(orderId);
            rentalReservation.releaseForOrder(orderId);
            expired++;
        }
        return expired;
    }
}
