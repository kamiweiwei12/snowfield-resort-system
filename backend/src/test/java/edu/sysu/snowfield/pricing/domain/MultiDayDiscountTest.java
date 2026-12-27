package edu.sysu.snowfield.pricing.domain;

import java.math.BigDecimal;
import java.time.LocalDate;
import java.util.List;
import java.util.stream.IntStream;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.params.ParameterizedTest;
import org.junit.jupiter.params.provider.CsvSource;
import edu.sysu.snowfield.pricing.domain.MultiDayDiscount.Charge;

import static org.assertj.core.api.Assertions.assertThat;
import static org.assertj.core.api.Assertions.assertThatThrownBy;

class MultiDayDiscountTest {
    private static final LocalDate START = LocalDate.of(2026, 12, 31);

    private static Charge day(int offset, String value) {
        return new Charge(START.plusDays(offset), new BigDecimal(value));
    }

    @ParameterizedTest
    @CsvSource({"1,0.00", "2,10.00", "3,30.00", "4,40.00", "5,75.00", "6,90.00", "7,140.00", "14,280.00"})
    void appliesWholeSpanTierAcrossYearBoundary(int count, String saving) {
        var result = MultiDayDiscount.calculate(IntStream.range(0, count).mapToObj(i -> day(i, "100")).toList());
        assertThat(result.amount()).isEqualTo(new BigDecimal(saving));
        assertThat(result.days()).allMatch(d -> d.consecutiveDays() == count);
    }

    @Test
    void separateSpansUseTheirOwnTierAndActualDailyPrices() {
        var result = MultiDayDiscount.calculate(List.of(day(5,"280"), day(1,"448"), day(0,"504"),
                day(3,"280"), day(4,"280"), day(7,"322")));
        assertThat(result.amount()).isEqualByComparingTo("131.60");
        assertThat(result.days()).extracting(MultiDayDiscount.Day::consecutiveDays)
                .containsExactly(2, 2, 3, 3, 3, 1);
        assertThat(result.days().getFirst().payable()).isEqualByComparingTo("478.80");
    }

    @Test
    void roundedSavingsReconcileToTheCentIncludingFreeDays() {
        var result = MultiDayDiscount.calculate(List.of(day(0,"0.05"), day(1,"0.05"), day(2,"0")));
        assertThat(result.amount()).isEqualByComparingTo("0.01");
        assertThat(result.days().getFirst().saving()).isEqualByComparingTo("0.01");
        assertThat(result.days().stream().map(MultiDayDiscount.Day::payable).reduce(BigDecimal.ZERO, BigDecimal::add))
                .isEqualByComparingTo("0.09");
        assertThat(MultiDayDiscount.calculate(List.of()).amount()).isEqualByComparingTo("0.00");
    }

    @Test
    void choosesTheLargerAbsoluteSavingRatherThanStackingRates() {
        var result = MultiDayDiscount.calculate(List.of(day(0,"1280"), day(1,"1280")));
        assertThat(result.bestSaving(new BigDecimal("470.40"))).isEqualByComparingTo("470.40");
        assertThat(result.bestSaving(new BigDecimal("100.00"))).isEqualByComparingTo("128.00");
        assertThat(result.bestSaving(new BigDecimal("128.00"))).isEqualByComparingTo("128.00");
    }

    @Test
    void rejectsAmbiguousOrInvalidInputs() {
        assertThatThrownBy(() -> MultiDayDiscount.calculate(List.of(day(0,"188"),day(0,"188"))))
                .isInstanceOf(IllegalArgumentException.class);
        assertThatThrownBy(() -> day(0,"-1")).isInstanceOf(IllegalArgumentException.class);
        assertThatThrownBy(() -> day(0,"1.001")).isInstanceOf(ArithmeticException.class);
        assertThatThrownBy(() -> MultiDayDiscount.rateFor(0)).isInstanceOf(IllegalArgumentException.class);
    }
}
