package edu.sysu.snowfield.rental.application;

import org.springframework.scheduling.annotation.Scheduled;
import org.springframework.stereotype.Component;

/** D-002 逾期扫描触发器；周期来自部署配置，测试直接调用 service.scanOverdue()。 */
@Component
public class RentalOverdueScheduler {

    private final RentalFulfillmentService fulfillmentService;

    public RentalOverdueScheduler(RentalFulfillmentService fulfillmentService) {
        this.fulfillmentService = fulfillmentService;
    }

    @Scheduled(initialDelayString = "${snowfield.rental-overdue-initial-delay-ms:60000}",
               fixedDelayString = "${snowfield.rental-overdue-scan-ms:60000}")
    public void scan() {
        fulfillmentService.scanOverdue();
    }
}
