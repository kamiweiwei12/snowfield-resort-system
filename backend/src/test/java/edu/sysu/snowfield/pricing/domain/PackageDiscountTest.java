package edu.sysu.snowfield.pricing.domain;

import java.math.BigDecimal;
import java.util.List;
import org.junit.jupiter.api.Test;
import static org.assertj.core.api.Assertions.assertThat;

class PackageDiscountTest {
    @Test
    void allocateRoundedDiscountWithStableTiesAndZeroPrices() {
        var unit = new BigDecimal("0.05");
        var result = PackageDiscount.calculate(List.of(unit, unit, unit), new BigDecimal("0.10"));
        assertThat(result.shares()).extracting(BigDecimal::toPlainString).containsExactly("0.01","0.01","0.00");
        assertThat(PackageDiscount.calculate(List.of(BigDecimal.ZERO), BigDecimal.ONE).amount()).isZero();
    }
}
