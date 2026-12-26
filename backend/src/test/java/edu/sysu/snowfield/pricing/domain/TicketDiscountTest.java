package edu.sysu.snowfield.pricing.domain;

import java.math.BigDecimal;
import java.time.OffsetDateTime;
import java.util.List;
import org.junit.jupiter.api.Test;
import static org.assertj.core.api.Assertions.assertThat;

class TicketDiscountTest {
    private TicketDiscount.Session ticket(long id, long product, String start, int quantity) {
        return new TicketDiscount.Session(id, product, OffsetDateTime.parse(start), quantity, new BigDecimal("188.00"));
    }

    @Test
    void matchesByShanghaiDateAndSessionTimeWithoutMixingProducts() {
        var result = TicketDiscount.calculate(List.of(
                ticket(1, 9, "2027-01-01T14:00+08:00", 1),
                ticket(2, 9, "2026-12-31T23:00Z", 1),
                ticket(3, 9, "2027-01-02T09:00+08:00", 1),
                ticket(4, 10, "2027-01-03T09:00+08:00", 1)));
        assertThat(result.keySet()).containsExactlyInAnyOrder(2L, 3L);
        assertThat(result.get(2L).getFirst().saving()).isEqualByComparingTo("9.40");
    }

    @Test
    void groupsEqualQuantitiesAndBreaksAtGaps() {
        var result = TicketDiscount.calculate(List.of(
                ticket(1, 9, "2027-01-01T09:00+08:00", 2000),
                ticket(2, 9, "2027-01-02T09:00+08:00", 2000),
                ticket(3, 9, "2027-01-04T09:00+08:00", 2000)));
        assertThat(result.get(1L)).hasSize(1);
        assertThat(result.get(1L).getFirst().saving()).isEqualByComparingTo("18800.00");
        assertThat(result).doesNotContainKey(3L);
    }
}
